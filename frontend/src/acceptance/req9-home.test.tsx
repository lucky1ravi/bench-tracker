import { screen } from "@testing-library/react";
import { expect, it } from "vitest";
import { server, start, page, WAIT, ways, USERS, LOG } from "./app";

async function signedIn(role: "ADMIN" | "RECRUITER") {
  server({ name: "Asha Rao", email: "asha@example.com", role });
  await start();
  await screen.findByRole("button", { name: /sign out/i }, WAIT);
}

it("[REQ-9.a] a recruiter sees name, role and sign-out, and no admin links", async () => {
  await signedIn("RECRUITER");
  expect(page()).toContain("Asha Rao");
  expect(page()).toMatch(/recruiter/i);
  expect(ways(USERS)).toHaveLength(0);
  expect(ways(LOG)).toHaveLength(0);
}, 30000);

it("[REQ-9.b] an admin also sees links to user management and the change log", async () => {
  await signedIn("ADMIN");
  expect(ways(USERS).length).toBeGreaterThan(0);
  expect(ways(LOG).length).toBeGreaterThan(0);
}, 30000);
