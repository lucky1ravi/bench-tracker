import { screen, waitFor } from "@testing-library/react";
import { expect, it } from "vitest";
import { WAIT } from "./app";
import {
  ASHA,
  EVERYONE,
  JOSE,
  MEERA,
  VIKRAM,
  expectListed,
  openUsers,
  row,
  search,
  start,
  teamServer,
  text,
} from "./users";

it("[REQ-1.a] part of a name lists only that user, while typing", async () => {
  teamServer();
  await openUsers();
  await search("sha r");
  await expectListed([ASHA]);
}, 30000);

it("[REQ-1.b] part of an email matches, whatever the capitals and the spaces at the ends", async () => {
  teamServer();
  await openUsers();
  await search("  VIKRAM.S@  ");
  await expectListed([VIKRAM]);
}, 30000);

it("[REQ-1.c] accents count: Jose does not find José", async () => {
  teamServer();
  await openUsers();
  // His email has no "jose" in it, so only the name could match.
  await search("Jose");
  await expectListed([]);
  expect(text()).not.toContain(JOSE.name);
}, 30000);

it("[REQ-1.d] a deactivated user is found and shown as Deactivated", async () => {
  teamServer();
  await openUsers();
  await search("meera");
  await expectListed([MEERA]);
  expect(row(MEERA).textContent).toContain("Deactivated");
}, 30000);

it("[REQ-1.e] an emptied box, or one with only spaces, lists everyone again", async () => {
  teamServer();
  await openUsers();
  await search("asha");
  await expectListed([ASHA]);
  await search("");
  await expectListed(EVERYONE);
  await search("asha");
  await expectListed([ASHA]);
  await search("   ");
  await expectListed(EVERYONE);
}, 30000);

it("[REQ-1.g] a recruiter gets no search box and no user", async () => {
  teamServer(EVERYONE, "RECRUITER");
  await start("#/team");
  await screen.findByText("You can't open this page", {}, WAIT);
  expect(screen.queryByLabelText(/search/i)).toBeNull();
  expect(text()).not.toContain(ASHA.email);
}, 30000);

it("[REQ-1.h] without a connection the page says that loading failed", async () => {
  const server = teamServer();
  server.listLost = true;
  await start("#/team");
  await waitFor(() => expect(text()).toMatch(/could not load|loading failed/i), WAIT);
}, 30000);
