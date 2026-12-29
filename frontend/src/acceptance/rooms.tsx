import { expect } from "vitest";
import { benchServer, sees, type Role } from "./bench";

/* What the tests of "Today's rooms" share. The pretend server is the one of bench.tsx. */

export interface Booking {
  room: string;
  start: string;
  end: string;
  title: string;
  bookedBy: string;
}

/** The example of the agreement. */
export const EXAMPLE: Booking[] = [
  { room: "Neem", start: "09:00", end: "09:30", title: "Standup", bookedBy: "Asha" },
  { room: "Banyan", start: "10:00", end: "11:00", title: "Review", bookedBy: "Ravi" },
  { room: "Tulsi", start: "10:00", end: "10:30", title: "Interview panel", bookedBy: "Farah Sheikh" },
];

export const PAGE = "#/todays-rooms";
export const CALL = "/api/room-bookings/today";
export const LINK = /today.s rooms/i;
export const FAILED = /today.s bookings can.t be loaded/i;
export const EMPTY = /no bookings today/i;

export const json = (status: number, body: unknown) => new Response(JSON.stringify(body), { status });

export const unavailable = () =>
  json(502, {
    status: 502,
    code: "ROOM_BOOKINGS_UNAVAILABLE",
    detail: "Room Booking gave no list.",
  });

/** A server with one signed-in person. Change `bookings`, or `reply`, to change what comes. */
export function roomsServer(setup: { role?: Role; bookings?: Booking[] } = {}) {
  const server = benchServer({ role: setup.role });
  const rooms = {
    server,
    bookings: setup.bookings ?? EXAMPLE,
    reply: undefined as undefined | (() => Response | Promise<Response>),
    asked: () => server.calls.filter((call) => call.path === CALL).length,
  };
  server.instead = (call) => {
    if (call.path !== CALL) return undefined;
    return Promise.resolve(rooms.reply ? rooms.reply() : json(200, { bookings: rooms.bookings }));
  };
  return rooms;
}

const main = () => document.querySelector("main") ?? document.body;

/** The smallest parts of the page that hold these words. */
const holding = (words: string) =>
  [...main().querySelectorAll("*")].filter(
    (element) =>
      element.textContent?.includes(words) &&
      ![...element.children].some((child) => child.textContent?.includes(words)),
  );

/** The row or card of one booking: the smallest part that holds all of its values. */
export function entry(booking: Booking): string {
  let part: Element | null | undefined = holding(booking.title)[0];
  const all = [booking.room, booking.start, booking.end, booking.title, booking.bookedBy];
  while (part && !all.every((value) => part!.textContent?.includes(value))) {
    part = part.parentElement;
  }
  expect(part, `an entry for ${booking.title}`).toBeTruthy();
  return part!.textContent!;
}

/** Waits until this title is on the page. */
export const listed = (title: string) => sees(title);

/** Where each title stands on the page, to see their order. */
export const places = (titles: string[]) =>
  titles.map((title) => (main().textContent ?? "").indexOf(title));
