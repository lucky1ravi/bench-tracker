import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, it } from "vitest";
import { ASHA, expectListed, openUsers, search, teamServer, text } from "./users";

const download = () => userEvent.click(screen.getByRole("button", { name: "Download CSV" }));
const downloads = (calls: string[]) => calls.filter((call) => call.includes("/api/team/csv"));

it("[REQ-4.a] during a search, Download CSV asks for the whole list", async () => {
  const server = teamServer();
  await openUsers();
  await search("asha");
  await expectListed([ASHA]);
  await download();
  // The address without a filter is the one that gives all users.
  await waitFor(() => expect(downloads(server.calls)).toEqual(["GET /api/team/csv"]));
}, 30000);

it("[REQ-4.b] with No users match, Download CSV still asks for the whole list", async () => {
  const server = teamServer();
  await openUsers();
  await search("zzz");
  await expectListed([]);
  await download();
  await waitFor(() => expect(downloads(server.calls)).toEqual(["GET /api/team/csv"]));
  expect(text()).not.toMatch(/download failed/i);
}, 30000);

it("[REQ-4.c] without a connection during a search, the page says the download failed", async () => {
  const server = teamServer();
  await openUsers();
  await search("asha");
  await expectListed([ASHA]);
  server.offline = true;
  await download();
  await waitFor(() => expect(text()).toMatch(/download failed/i));
}, 30000);
