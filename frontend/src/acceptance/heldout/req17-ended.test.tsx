import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, it } from "vitest";
import { server, start, signInShown, WAIT, ways, LOG } from "../app";

it("[REQ-17.a] opening the change log shows the sign-in page", async () => {
  const app = server({ name: "Ravi Kumar", email: "ravi@example.com", role: "ADMIN" });
  await start();
  await screen.findByRole("button", { name: /sign out/i }, WAIT);
  const [way] = ways(LOG);
  app.end();
  await userEvent.click(way!);
  expect(await signInShown()).toBeDefined();
}, 40000);
