import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, it } from "vitest";
import { server, start, page, signInShown, WAIT } from "./app";

it("[REQ-5.a] shows the sign-in page and no data of the person", async () => {
  server({ name: "Asha Rao", email: "asha@example.com", role: "RECRUITER" });
  await start();
  await userEvent.click(await screen.findByRole("button", { name: /sign out/i }, WAIT));
  expect(await signInShown()).toBeDefined();
  expect(page()).not.toContain("Asha Rao");
}, 30000);
