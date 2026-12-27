import { QueryClient } from "@tanstack/react-query";
import { afterAll, expect, it, vi } from "vitest";
import {
  SAVE,
  TITLE,
  benchServer,
  changes,
  field,
  position,
  press,
  sees,
  start,
  text,
  write,
} from "../../acceptance/bench";

// The apps of earlier tests stay open. Their last updates must run while there is still a window.
afterAll(() => new Promise((done) => setTimeout(done, 100)));

it("keeps its values and version until the new ones are asked for", async () => {
  const refetch = vi.spyOn(QueryClient.prototype, "mount");
  const falcon = position(1, "Falcon");
  const server = benchServer({ positions: [falcon] });
  await start(`#/positions/${falcon.id}/edit`);
  await write(TITLE, "My title");
  server.positions[0] = { ...falcon, title: "Their title", version: 2 };
  // The app's own data is loaded again behind the open form.
  const client = refetch.mock.contexts[0] as QueryClient;
  await client.refetchQueries();

  expect((await field(TITLE)).value).toBe("My title");
  await press(SAVE);
  await sees("Someone else changed this position. Nothing was saved.");
  expect(changes(server, "PUT", /positions/)[0]?.body).toMatchObject({ version: 1 });

  await press(/load the new values/i);
  await sees("These are the new values");
  expect((await field(TITLE)).value).toBe("Their title");
  await write(TITLE, "My title");
  await press(SAVE);
  await sees("Position saved");
  expect(server.positions[0]).toMatchObject({ title: "My title", version: 3 });
}, 60000);

it("speaks of new values only when they were asked for, also after trying again", async () => {
  const falcon = position(1, "Falcon");
  const server = benchServer({ positions: [falcon] });
  server.lost = (call) => call.path === `/api/positions/${falcon.id}`;
  await start(`#/positions/${falcon.id}/edit`);
  await sees("Could not load the position");
  server.lost = () => false;
  await press(/try again/i);
  expect((await field(TITLE)).value).toBe(falcon.title);
  expect(text()).not.toMatch("These are the new values");

  server.positions[0] = { ...falcon, title: "Their title", version: 2 };
  await press(SAVE);
  await sees("Someone else changed this position. Nothing was saved.");
  server.lost = (call) => call.method === "GET" && call.path === `/api/positions/${falcon.id}`;
  await press(/load the new values/i);
  await sees("Could not load the position");
  server.lost = () => false;
  await press(/try again/i);
  await sees("These are the new values");
  expect((await field(TITLE)).value).toBe("Their title");
}, 60000);
