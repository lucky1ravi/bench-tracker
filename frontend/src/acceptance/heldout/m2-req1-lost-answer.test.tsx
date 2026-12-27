import { waitFor } from "@testing-library/react";
import { expect, it } from "vitest";
import { WAIT } from "../app";
import { SAVE, SAVE_FAILED, benchServer, changes, fillPosition, press, sees, start } from "../bench";

it("[REQ-1.f] saving again after a lost answer does not add a second position", async () => {
  const server = benchServer();
  let first = true;
  server.instead = (call) => {
    if (call.method !== "POST" || call.path !== "/api/positions" || !first) return undefined;
    first = false;
    // The server saves it, but the answer never arrives.
    server.positions.push({
      id: String(call.body.id),
      codeName: "Sagar",
      title: "Cloud engineer",
      skills: [],
      location: "Pune",
      status: "OPEN",
      dateOpened: "2025-03-15",
      version: 1,
    });
    return Promise.reject(new TypeError("lost"));
  };
  await start("#/positions/add");
  await fillPosition();
  await press(SAVE);
  await sees(SAVE_FAILED);
  await press(SAVE);
  await waitFor(() => expect(window.location.hash).toMatch(/^#\/positions\/[0-9a-f-]{36}$/), WAIT);
  const sent = changes(server, "POST", /^\/api\/positions$/);
  expect(new Set(sent.map((call) => call.body.id)).size).toBe(1);
  expect(server.positions).toHaveLength(1);
}, 60000);
