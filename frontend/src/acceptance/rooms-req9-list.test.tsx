import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterEach, expect, it } from "vitest";
import { WAIT, ways } from "./app";
import { start, text } from "./bench";
import { entry, EXAMPLE, LINK, listed, PAGE, places, roomsServer } from "./rooms";

const zone = process.env.TZ;
afterEach(() => {
  process.env.TZ = zone;
});

it("[REQ-9.a] a recruiter sees the bookings in order, each with its five values", async () => {
  roomsServer();
  await start(PAGE);
  await listed("Interview panel");
  const second = entry(EXAMPLE[1]!);
  expect(second).not.toMatch(/Neem|Tulsi/);
  const found = places(["Standup", "Review", "Interview panel"]);
  expect(found).toEqual([...found].sort((a, b) => a - b));
}, 60000);

it("[REQ-9.a] the link Today's rooms on the screen leads to the list", async () => {
  roomsServer();
  await start("");
  await screen.findByRole("button", { name: /sign out/i }, WAIT);
  expect(ways(LINK).length).toBeGreaterThan(0);
  await userEvent.click(ways(LINK)[0]!);
  await listed("Interview panel");
}, 60000);

it("[REQ-9.b] on a device set to London time a booking at 10:00 still reads 10:00", async () => {
  process.env.TZ = "Europe/London";
  const booking = { room: "Neem", start: "10:00", end: "11:00", title: "Review", bookedBy: "Ravi" };
  roomsServer({ bookings: [booking] });
  await start(PAGE);
  await listed("Review");
  expect(entry(booking)).toContain("10:00");
  expect(text()).not.toMatch(/04:30|05:30|15:30|16:30/);
}, 60000);

it("[REQ-9.c] a title and a name of 100 characters are shown in full", async () => {
  const title = "Planning ".repeat(11) + "x";
  const bookedBy = "N".repeat(100);
  roomsServer({ bookings: [{ room: "Neem", start: "09:00", end: "09:30", title, bookedBy }] });
  await start(PAGE);
  await listed(title);
  expect(text()).toContain(bookedBy);
}, 60000);

it("[REQ-9.d] a title with HTML in it appears as plain text", async () => {
  const title = '<img src="x" onerror="window.ran = 1"><b>Demo day</b>';
  roomsServer({ bookings: [{ room: "Neem", start: "09:00", end: "09:30", title, bookedBy: "Asha" }] });
  await start(PAGE);
  await listed(title);
  expect(document.querySelector("main img, main b")).toBeNull();
}, 60000);

it("[REQ-9.a] an admin finds the link and the list", async () => {
  roomsServer({ role: "ADMIN" });
  await start("");
  await screen.findByRole("button", { name: /sign out/i }, WAIT);
  await userEvent.click(ways(LINK)[0]!);
  await listed("Interview panel");
}, 60000);
