import { expect, it } from "vitest";
import { start } from "../bench";
import { entry, listed, PAGE, places, roomsServer } from "../rooms";

it("[REQ-9.e] two bookings of rooms named Neem both show, in order, each with its own values", async () => {
  const first = { room: "Neem", start: "10:00", end: "11:00", title: "Hiring sync", bookedBy: "Ravi" };
  const second = { room: "Neem", start: "10:30", end: "11:30", title: "Demo day", bookedBy: "Asha" };
  roomsServer({ bookings: [first, second] });
  await start(PAGE);
  await listed("Demo day");
  expect(entry(first)).not.toContain("Demo day");
  expect(entry(second)).not.toContain("Hiring sync");
  const found = places(["Hiring sync", "Demo day"]);
  expect(found[0]).toBeLessThan(found[1]!);
}, 60000);
