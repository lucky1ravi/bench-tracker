import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, it } from "vitest";
import { WAIT } from "./app";
import {
  ASHA,
  EVERYONE,
  expectListed,
  openUsers,
  row,
  search,
  searchBox,
  teamServer,
} from "./users";

it("[REQ-3.a] after the Edit page the box is empty and everyone is listed", async () => {
  teamServer();
  await openUsers();
  await search("asha");
  await expectListed([ASHA]);
  const edit = [...row(ASHA).querySelectorAll("a")].find((a) => /edit/i.test(a.textContent ?? ""));
  await userEvent.click(edit!);
  await screen.findByLabelText("Work email", {}, WAIT);
  await userEvent.click(screen.getByRole("link", { name: "User management" }));
  await waitFor(async () => expect((await searchBox()).value).toBe(""));
  await expectListed(EVERYONE);
}, 30000);

it("[REQ-3.b] after a reload the box is empty and everyone is listed", async () => {
  teamServer();
  await openUsers();
  await search("asha");
  await expectListed([ASHA]);
  await openUsers();
  expect((await searchBox()).value).toBe("");
  await expectListed(EVERYONE);
}, 30000);
