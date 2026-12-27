import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, it } from "vitest";
import { WAIT } from "../../acceptance/app";
import { benchServer, field, pick, position, press, sees, start, text } from "../../acceptance/bench";

const open = async (name: string) =>
  userEvent.click(await screen.findByRole("link", { name }, WAIT));

it("keeps the filter while a position is open, and drops it after leaving Positions", async () => {
  benchServer({
    positions: [position(1, "Falcon"), position(2, "Teak", { status: "CANCELLED" })],
  });
  await start("#/positions");
  await pick(/^status/i, "open");
  await waitFor(() => expect(text()).not.toContain("Teak"), WAIT);

  await open("Falcon");
  await open("Back to positions");
  await sees(/1 position,/);
  expect((await field(/^status/i)).value).toBe("OPEN");

  await open("Skills");
  await open("Positions");
  await sees(/Teak/);
  expect((await field(/^status/i)).value).toBe("");
}, 60000);

it("goes to the last page when the page shown no longer exists", async () => {
  const many = Array.from({ length: 51 }, (_, n) => position(n, `Seat-${n}`));
  const server = benchServer({ positions: many });
  await start("#/positions");
  await sees(/Page 1 of 2/);
  server.positions.pop();
  await press(/next/i);
  await sees(/Page 1 of 1/);
}, 60000);
