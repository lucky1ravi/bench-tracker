import { screen } from "@testing-library/react";
import { expect, it } from "vitest";
import { WAIT, ways } from "./app";
import { sees, start, text } from "./bench";
import { LINK, listed, PAGE, roomsServer } from "./rooms";

it("[REQ-10.a] a delivery manager sees today's bookings", async () => {
  roomsServer({ role: "DELIVERY_MANAGER" });
  await start(PAGE);
  await listed("Interview panel");
}, 60000);

it("[REQ-10.b] a member who opens the address is told so, and nothing is asked", async () => {
  const rooms = roomsServer({ role: "MEMBER" });
  await start(PAGE);
  await sees(/you can.t open this page/i);
  expect(ways(LINK)).toHaveLength(0);
  expect(rooms.asked()).toBe(0);
  expect(text()).not.toContain("Standup");
}, 60000);

it("[REQ-10.b] a member has no link to the page on Home", async () => {
  roomsServer({ role: "MEMBER" });
  await start("");
  await screen.findByRole("button", { name: /sign out/i }, WAIT);
  expect(ways(LINK)).toHaveLength(0);
}, 60000);
