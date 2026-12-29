import { onlineManager, QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen } from "@testing-library/react";
import { afterEach, expect, it, vi } from "vitest";
import { TodaysRoomsPage } from "./TodaysRoomsPage";

afterEach(() => {
  onlineManager.setOnline(true);
  vi.restoreAllMocks();
  vi.unstubAllGlobals();
});

const open = () =>
  render(
    <QueryClientProvider client={new QueryClient()}>
      <TodaysRoomsPage />
    </QueryClientProvider>,
  );

it("says so when the browser is offline, and does not stay loading", async () => {
  vi.stubGlobal("fetch", () => Promise.reject(new TypeError("offline")));
  onlineManager.setOnline(false);
  open();
  expect((await screen.findByRole("alert")).textContent).toMatch(/can.t be loaded/);
});

it("gives up after 7 seconds when the server stays silent", async () => {
  const limit = new AbortController();
  const timeout = vi.spyOn(AbortSignal, "timeout").mockReturnValue(limit.signal);
  vi.stubGlobal(
    "fetch",
    (_path: string, init: RequestInit) =>
      new Promise((_answer, fail) => {
        init.signal!.addEventListener("abort", () => fail(new DOMException("", "TimeoutError")));
      }),
  );
  open();
  await vi.waitFor(() => expect(timeout).toHaveBeenCalledWith(7000));
  limit.abort();
  expect((await screen.findByRole("alert")).textContent).toMatch(/can.t be loaded/);
});
