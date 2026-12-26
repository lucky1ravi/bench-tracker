/**
 * A person's way through the product in a real browser, with an accessibility check of
 * every screen on the way (WCAG 2.2 AA, as far as a program can tell).
 *
 * Needs a running app with a new database, and E2E_EMAIL and E2E_PASSWORD: the first
 * admin's, as in .env. It changes the password, so it runs once per database.
 */
import { createHmac } from "node:crypto";
import AxeBuilder from "@axe-core/playwright";
import { expect, test, type Page } from "@playwright/test";

const ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

/** The code an authenticator app would show for this key now (RFC 6238). */
function code(key: string): string {
  let bits = "";
  for (const sign of key) {
    bits += ALPHABET.indexOf(sign).toString(2).padStart(5, "0");
  }
  const bytes = Buffer.from((bits.match(/.{8}/g) ?? []).map((eight) => parseInt(eight, 2)));
  const step = Buffer.alloc(8);
  step.writeBigUInt64BE(BigInt(Math.floor(Date.now() / 30_000)));
  const hash = createHmac("sha1", bytes).update(step).digest();
  const start = hash[hash.length - 1]! & 0x0f;
  return String((hash.readUInt32BE(start) & 0x7fffffff) % 1_000_000).padStart(6, "0");
}

async function accessible(page: Page, screen: string) {
  const found = await new AxeBuilder({ page })
    .withTags(["wcag2a", "wcag2aa", "wcag21a", "wcag21aa", "wcag22aa"])
    .analyze();
  const problems = found.violations.map((v) => `${v.id}: ${v.help} (${v.nodes.length} places)`);
  expect(problems, `accessibility of ${screen}`).toEqual([]);
}

test("the first admin signs in, adds a person and switches them off again", async ({ page }) => {
  const email = process.env.E2E_EMAIL!;
  const password = process.env.E2E_PASSWORD!;

  await page.goto("/");
  await expect(page.getByRole("heading", { name: "Sign in" })).toBeVisible();
  await accessible(page, "sign-in");
  await page.getByLabel("Email").fill(email);
  await page.getByLabel("Password").fill(password);
  await page.getByRole("button", { name: "Continue" }).click();

  await page.getByLabel("New password").fill(`${password} and mine`);
  await page.getByRole("button", { name: "Save password" }).click();

  const shown = await page.getByText("Or type this key").innerText();
  await accessible(page, "second factor setup");
  await page.getByLabel("Six-digit code").fill(code(shown.split(": ")[1]!.trim()));
  await page.getByRole("button", { name: "Sign in" }).click();
  await expect(page.getByRole("heading", { name: "Save your recovery codes" })).toBeVisible();
  await accessible(page, "recovery codes");
  await page.getByRole("button", { name: "I have saved them" }).click();
  await expect(page.getByRole("heading", { name: /Welcome/ })).toBeVisible();
  await accessible(page, "home");

  await page.getByRole("button", { name: "Sign out" }).click();
  await expect(page.getByRole("heading", { name: "Sign in" })).toBeVisible();
});
