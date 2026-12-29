import { waitFor } from "@testing-library/react";
import { expect, it } from "vitest";
import { WAIT } from "./app";
import { sees, start, text } from "./bench";
import { EMPTY, PAGE, roomsServer } from "./rooms";

it("[REQ-12.a] with an empty list the page says that there are no bookings", async () => {
  roomsServer({ bookings: [] });
  await start(PAGE);
  await sees(EMPTY);
}, 60000);

it("[REQ-12.b] when Room Booking gives no answer the page does not say there are none", async () => {
  const rooms = roomsServer();
  rooms.server.lost = (call) => call.path === "/api/room-bookings/today";
  await start(PAGE);
  await waitFor(() => expect(rooms.asked()).toBeGreaterThan(0), WAIT);
  await new Promise((done) => setTimeout(done, 500));
  expect(text()).not.toMatch(EMPTY);
}, 60000);
