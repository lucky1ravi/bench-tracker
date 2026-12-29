import userEvent from "@testing-library/user-event";
import { expect, it } from "vitest";
import { ways } from "./app";
import { sees, start, text } from "./bench";
import { EXAMPLE, LINK, listed, PAGE, roomsServer } from "./rooms";

const LATER = { room: "Neem", start: "15:00", end: "16:00", title: "Made later", bookedBy: "Asha" };

async function leaveAndComeBack() {
  await userEvent.click(ways(/^home$/i)[0]!);
  await sees(/welcome/i);
  await userEvent.click(ways(LINK)[0]!);
}

it("[REQ-11.a] leaving the page and opening it again shows a booking made since", async () => {
  const rooms = roomsServer();
  await start(PAGE);
  await listed("Interview panel");
  rooms.bookings = [...EXAMPLE, LATER];
  await leaveAndComeBack();
  await listed("Made later");
}, 60000);

it("[REQ-11.b] a page left open keeps its list until it is opened again", async () => {
  const rooms = roomsServer();
  await start(PAGE);
  await listed("Interview panel");
  rooms.bookings = EXAMPLE.slice(0, 2);
  const before = rooms.asked();
  // Coming back to the window, and a connection that returns.
  window.dispatchEvent(new Event("visibilitychange"));
  window.dispatchEvent(new Event("focus"));
  window.dispatchEvent(new Event("offline"));
  window.dispatchEvent(new Event("online"));
  await new Promise((done) => setTimeout(done, 200));
  expect(text()).toContain("Interview panel");
  expect(rooms.asked()).toBe(before);
  await leaveAndComeBack();
  await listed("Review");
  await new Promise((done) => setTimeout(done, 200));
  expect(text()).not.toContain("Interview panel");
}, 60000);
