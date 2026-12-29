import userEvent from "@testing-library/user-event";
import { expect, it } from "vitest";
import { ways } from "./app";
import { sees, start, text } from "./bench";
import { CALL, FAILED, json, LINK, listed, PAGE, roomsServer, unavailable } from "./rooms";

it("[REQ-13.a] after the server gave up waiting the message shows, and Positions opens", async () => {
  const rooms = roomsServer();
  rooms.reply = unavailable;
  await start(PAGE);
  await sees(FAILED);
  await userEvent.click(ways(/^positions$/i)[0]!);
  await sees(/there are no positions yet/i);
}, 60000);

it("[REQ-13.b] a refused list shows only the message, with no earlier booking", async () => {
  const rooms = roomsServer();
  await start(PAGE);
  await listed("Interview panel");
  rooms.reply = unavailable;
  await userEvent.click(ways(/^home$/i)[0]!);
  await sees(/welcome/i);
  await userEvent.click(ways(LINK)[0]!);
  await sees(FAILED);
  expect(text()).not.toMatch(/Standup|Review|Interview panel/);
}, 60000);

it("[REQ-13.c] without a connection the same message shows", async () => {
  const rooms = roomsServer();
  rooms.server.lost = (call) => call.path === CALL;
  await start(PAGE);
  await sees(FAILED);
  expect(text()).not.toContain("Standup");
}, 60000);

it("[REQ-13.c] an answer of the server that can't be read gives the same message", async () => {
  const rooms = roomsServer();
  rooms.reply = () => new Response("<html>Bad gateway</html>", { status: 502 });
  await start(PAGE);
  await sees(FAILED);
}, 60000);

it("[REQ-13.c] a failed answer is not tried again by itself", async () => {
  const rooms = roomsServer();
  rooms.reply = () => json(500, { detail: "That didn't work." });
  await start(PAGE);
  await sees(FAILED);
  // At most the two starts of a strict development build, and no retries.
  expect(rooms.asked()).toBeLessThanOrEqual(2);
}, 60000);
