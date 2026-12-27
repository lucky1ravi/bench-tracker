import { waitFor } from "@testing-library/react";
import { expect, it } from "vitest";
import { WAIT, ways } from "./app";
import { benchServer, sees, start, text } from "./bench";

it("[REQ-6.a] a delivery manager has links to Positions and Skills", async () => {
  benchServer({ role: "DELIVERY_MANAGER" });
  await start("");
  await waitFor(() => expect(ways(/^positions$/i).length).toBeGreaterThan(0), WAIT);
  expect(ways(/^skills$/i).length).toBeGreaterThan(0);
}, 30000);

it("[REQ-6.b] with no positions the page says there are none yet", async () => {
  benchServer({ role: "DELIVERY_MANAGER" });
  await start("#/positions");
  await sees(/there are no positions yet/i);
}, 30000);

it("[REQ-6.c] without a connection the page says it could not load", async () => {
  const server = benchServer();
  server.lost = (call) => /^\/api\/(positions|skills)/.test(call.path);
  await start("#/positions");
  await sees(/could not load/i);
}, 30000);

it("[REQ-6.d] a Member gets no link to Positions or Skills", async () => {
  benchServer({ role: "MEMBER" });
  await start("");
  await waitFor(() => expect(text()).toContain("Welcome, Priya Nair"), WAIT);
  expect(ways(/^positions$/i)).toHaveLength(0);
  expect(ways(/^skills$/i)).toHaveLength(0);
}, 30000);
