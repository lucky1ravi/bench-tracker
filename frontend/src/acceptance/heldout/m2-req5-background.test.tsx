import { expect, it } from "vitest";
import {
  LOCATION,
  SAVE,
  benchServer,
  position,
  press,
  sees,
  start,
  write,
} from "../bench";

it("[REQ-5.a] data loaded again in the background does not let the second save through", async () => {
  const falcon = position(1, "Falcon");
  const server = benchServer({ positions: [falcon] });
  await start(`#/positions/${falcon.id}/edit`);
  await write(LOCATION, "Chennai");
  server.positions[0] = { ...server.positions[0]!, title: "First title", version: 2 };
  // What a person coming back to the tab does: the app may load its data again.
  window.dispatchEvent(new Event("visibilitychange"));
  window.dispatchEvent(new Event("focus"));
  await new Promise((done) => setTimeout(done, 500));
  await press(SAVE);
  await sees(/someone else changed/i);
  expect(server.positions[0]).toMatchObject({ title: "First title", location: "Pune" });
}, 60000);
