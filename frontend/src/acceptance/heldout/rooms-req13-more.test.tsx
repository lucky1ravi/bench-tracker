import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, it } from "vitest";
import { WAIT, ways } from "../app";
import { sees, start, text } from "../bench";
import { CALL, EMPTY, FAILED, LINK, listed, PAGE, roomsServer } from "../rooms";

it("[REQ-13.b] while the list is opened again nothing of the old one shows", async () => {
  const rooms = roomsServer();
  await start(PAGE);
  await listed("Interview panel");
  await userEvent.click(ways(/^home$/i)[0]!);
  await sees(/welcome/i);
  rooms.reply = () => new Promise<Response>(() => {});
  const before = rooms.asked();
  await userEvent.click(ways(LINK)[0]!);
  await waitFor(() => expect(rooms.asked()).toBeGreaterThan(before), WAIT);
  expect(text()).not.toMatch(/Standup|Interview panel/);
  expect(text()).not.toMatch(EMPTY);
}, 60000);

it("[REQ-13.a] a browser whose own call hangs shows the message too, after one try", async () => {
  const rooms = roomsServer();
  await start("");
  await screen.findByRole("button", { name: /sign out/i }, WAIT);
  const usual = globalThis.fetch;
  let tries = 0;
  globalThis.fetch = ((input: RequestInfo | URL, init?: RequestInit) => {
    if (String(input) !== CALL) return usual(input, init);
    tries += 1;
    return new Promise<Response>((_, fail) => {
      init?.signal?.addEventListener("abort", () => fail(new DOMException("gave up", "AbortError")));
    });
  }) as typeof fetch;
  await userEvent.click(ways(LINK)[0]!);
  await sees(FAILED);
  // At most the two starts of a strict development build, and no retries.
  expect(tries).toBeLessThanOrEqual(2);
  expect(rooms.asked()).toBe(0);
}, 60000);
