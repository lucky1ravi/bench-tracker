import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, it } from "vitest";
import { server, start, signInShown, WAIT, ways, USERS } from "./app";

it("[REQ-6.a] the next action shows the sign-in page", async () => {
  const app = server({ name: "Asha Rao", email: "asha@example.com", role: "ADMIN" });
  await start();
  await screen.findByRole("button", { name: /sign out/i }, WAIT);
  const [way] = ways(USERS);
  app.end();
  await userEvent.click(way!);
  expect(await signInShown()).toBeDefined();
}, 40000);
