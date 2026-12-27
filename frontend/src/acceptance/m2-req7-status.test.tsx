import { waitFor } from "@testing-library/react";
import { expect, it } from "vitest";
import { WAIT } from "./app";
import { benchServer, pick, position, press, sees, start, text } from "./bench";

it("[REQ-7.b] a status that no position has shows that none match", async () => {
  benchServer({ positions: [position(1, "Falcon")] });
  await start("#/positions");
  await sees(/Falcon/);
  await pick(/^status/i, "filled");
  await sees(/no positions match/i);
  expect(text()).not.toContain("Falcon");
}, 60000);

it("[REQ-7.c] picking a status on page 2 shows page 1 of the matches", async () => {
  const many = Array.from({ length: 60 }, (_, n) =>
    position(n, `Seat-${String(n).padStart(2, "0")}`, {
      dateOpened: n < 30 ? "2024-05-01" : "2024-04-01",
    }),
  );
  benchServer({ positions: many });
  await start("#/positions");
  await sees(/Seat-00/);
  await press(/next/i);
  await sees(/Seat-59/);
  await pick(/^status/i, "open");
  await waitFor(() => {
    expect(text()).toContain("Seat-00");
    expect(text()).not.toContain("Seat-59");
  }, WAIT);
}, 60000);

it("[REQ-7.d] back on all statuses, every status is listed again", async () => {
  benchServer({
    positions: [position(1, "Falcon"), position(2, "Teak", { status: "CANCELLED" })],
  });
  await start("#/positions");
  await sees(/Teak/);
  await pick(/^status/i, "open");
  await waitFor(() => expect(text()).not.toContain("Teak"), WAIT);
  await pick(/^status/i, "All statuses");
  await sees(/Teak/);
  expect(text()).toContain("Falcon");
}, 60000);
