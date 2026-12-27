import { waitFor } from "@testing-library/react";
import { expect, it } from "vitest";
import { WAIT } from "./app";
import {
  LOCATION,
  SAVE,
  TITLE,
  benchServer,
  field,
  position,
  press,
  sees,
  start,
  write,
} from "./bench";

/** Opens the edit form, then lets someone else save a new title. */
async function overtaken() {
  const falcon = position(1, "Falcon");
  const server = benchServer({ positions: [falcon] });
  await start(`#/positions/${falcon.id}/edit`);
  await write(LOCATION, "Chennai");
  server.positions[0] = { ...server.positions[0]!, title: "First title", version: 2 };
  return server;
}

it("[REQ-5.a] the second save is refused and offers to load the new values", async () => {
  const server = await overtaken();
  await press(SAVE);
  await sees(/someone else changed/i);
  await sees(/load the new values/i);
  expect(server.positions[0]).toMatchObject({ title: "First title", location: "Pune" });
}, 60000);

it("[REQ-5.b] after loading the new values, a new save succeeds", async () => {
  const server = await overtaken();
  await press(SAVE);
  await press(/load the new values/i);
  const title = await field(TITLE);
  await waitFor(() => expect(title.value).toBe("First title"), WAIT);
  await write(LOCATION, "Chennai");
  await press(SAVE);
  await waitFor(
    () => expect(server.positions[0]).toMatchObject({ title: "First title", location: "Chennai" }),
    WAIT,
  );
}, 60000);
