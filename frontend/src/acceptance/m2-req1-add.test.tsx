import { waitFor, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, it } from "vitest";
import { WAIT } from "./app";
import {
  CODE,
  LOCATION,
  SAVE,
  SAVE_FAILED,
  TITLE,
  benchServer,
  button,
  changes,
  fillPosition,
  press,
  sees,
  start,
  write,
} from "./bench";

const ADD = /^\/api\/positions$/;

it("[REQ-1.a] a saved position is shown with its values", async () => {
  const server = benchServer();
  await start("#/positions/add");
  await fillPosition();
  await press(SAVE);
  await waitFor(() => expect(window.location.hash).toMatch(/^#\/positions\/[0-9a-f-]{36}$/), WAIT);
  await sees(/Sagar/);
  await sees(/Cloud engineer/);
  expect(changes(server, "POST", ADD)[0]?.body).toMatchObject({
    codeName: "Sagar",
    title: "Cloud engineer",
    location: "Pune",
    status: "OPEN",
    dateOpened: "2025-03-15",
  });
}, 60000);

it("[REQ-1.c] a refusal lists every problem and keeps what was typed, uncut", async () => {
  const server = benchServer();
  const errors = ["Code name can be at most 60 characters (it has 61).", "Location is missing."];
  server.instead = (call) =>
    call.method === "POST" && call.path === "/api/positions"
      ? new Response(JSON.stringify({ detail: errors[0], errors }), { status: 400 })
      : undefined;
  await start("#/positions/add");
  await fillPosition();
  const long = "N".repeat(61);
  await write(CODE, long);
  await press(SAVE);
  await sees(errors[0]!);
  await sees(errors[1]!);
  expect((screen.getByLabelText(CODE) as HTMLInputElement).value).toBe(long);
  expect((screen.getByLabelText(TITLE) as HTMLInputElement).value).toBe("Cloud engineer");
  expect((screen.getByLabelText(LOCATION) as HTMLInputElement).value).toBe("Pune");
}, 60000);

it("[REQ-1.f] two presses of Save add one position", async () => {
  const server = benchServer();
  let release = () => {};
  const held = new Promise<void>((done) => {
    release = done;
  });
  let first = true;
  server.instead = (call) => {
    if (call.method !== "POST" || call.path !== "/api/positions" || !first) return undefined;
    first = false;
    // The answer is slow, so that the second press comes while the first call runs.
    return held.then(() => undefined);
  };
  await start("#/positions/add");
  await fillPosition();
  await userEvent.dblClick(await button(SAVE));
  release();
  await waitFor(() => expect(window.location.hash).toMatch(/^#\/positions\/[0-9a-f-]{36}$/), WAIT);
  const sent = changes(server, "POST", ADD);
  expect(sent.length).toBeGreaterThan(0);
  expect(new Set(sent.map((call) => call.body.id)).size).toBe(1);
  expect(server.positions).toHaveLength(1);
}, 60000);

it("[REQ-1.g] without a connection the form says the save failed and never sends it later", async () => {
  const server = benchServer();
  await start("#/positions/add");
  await fillPosition();
  server.lost = () => true;
  window.dispatchEvent(new Event("offline"));
  try {
    await press(SAVE);
    await sees(SAVE_FAILED);
    expect((screen.getByLabelText(CODE) as HTMLInputElement).value).toBe("Sagar");
    const tried = changes(server, "POST", ADD).length;
    server.lost = () => false;
    window.dispatchEvent(new Event("online"));
    // A call held back for later would go out at once when the connection is back.
    await new Promise((done) => setTimeout(done, 500));
    expect(changes(server, "POST", ADD)).toHaveLength(tried);
    expect(server.positions).toHaveLength(0);
  } finally {
    window.dispatchEvent(new Event("online"));
  }
}, 60000);
