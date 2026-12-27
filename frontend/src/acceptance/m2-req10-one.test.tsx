import { waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, it } from "vitest";
import { WAIT, ways } from "./app";
import { AWS, JAVA, benchServer, position, sees, start, text, uuid } from "./bench";

const FALCON = position(1, "Falcon", { skills: [AWS, JAVA], status: "ON_HOLD" });

it("[REQ-10.a] a delivery manager opens a position, sees six values and no edit action", async () => {
  benchServer({ role: "DELIVERY_MANAGER", positions: [FALCON] });
  await start("#/positions");
  await waitFor(() => expect(ways(/Falcon/).length).toBeGreaterThan(0), WAIT);
  await userEvent.click(ways(/Falcon/)[0]!);
  await waitFor(() => expect(window.location.hash).toBe(`#/positions/${FALCON.id}`), WAIT);
  for (const value of [/Falcon/, /Java developer/, /AWS/, /Java/, /Pune/, /on hold/i]) {
    await sees(value);
  }
  await sees(/1 Nov(ember)? 2024|2024-11-01/);
  expect(ways(/^edit/i)).toHaveLength(0);
}, 60000);

it("[REQ-10.b] an address of no position says it was not found", async () => {
  benchServer({ positions: [FALCON] });
  await start(`#/positions/${uuid(999)}`);
  await sees(/position not found/i);
  expect(text()).not.toContain("Falcon");
}, 30000);

it("[REQ-10.c] without a connection one position says it could not load", async () => {
  const server = benchServer({ positions: [FALCON] });
  server.lost = (call) => call.path.startsWith("/api/positions");
  await start(`#/positions/${FALCON.id}`);
  await sees(/could not load/i);
}, 30000);
