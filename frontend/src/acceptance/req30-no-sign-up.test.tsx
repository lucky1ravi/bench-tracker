import { screen } from "@testing-library/react";
import { expect, it } from "vitest";
import { server, start, signInShown, page } from "./app";

it("[REQ-30.a] has no way to register", async () => {
  server({ name: "Asha Rao", email: "asha@example.com", role: "RECRUITER" }).end();
  await start();
  await signInShown();
  expect(page()).not.toMatch(/register|sign up|create (an )?account/i);
  expect(screen.queryByRole("link", { name: /register|sign up|account/i })).toBeNull();
}, 30000);
