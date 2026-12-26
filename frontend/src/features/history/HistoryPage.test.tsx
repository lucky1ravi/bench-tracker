import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, it, vi } from "vitest";
import { HistoryPage } from "./HistoryPage";

function show() {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <HistoryPage />
    </QueryClientProvider>,
  );
}

const entry = {
  id: 1,
  who: "System",
  kind: "User",
  record: "Lena Fischer",
  field: "Account",
  oldValue: null,
  newValue: "Locked for 15 minutes",
  when: "2026-03-10T12:00:00Z",
};

it("shows an entry in local time, with a dash for no value, and turns the pages", async () => {
  const fetch = vi.fn((path: unknown) =>
    Promise.resolve(
      new Response(
        JSON.stringify({
          entries: [{ ...entry, record: String(path).endsWith("2") ? "Older" : "Lena Fischer" }],
          total: 51,
          pages: 2,
        }),
      ),
    ),
  );
  vi.stubGlobal("fetch", fetch);
  show();
  expect(await screen.findByText("User: Lena Fischer")).toBeTruthy();
  expect(screen.getByText("—")).toBeTruthy();
  const local = new Date(entry.when).toLocaleString("en-GB", {
    day: "numeric",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
  expect(screen.getByText(local)).toBeTruthy();
  await userEvent.click(screen.getByRole("button", { name: "Next page" }));
  expect(await screen.findByText("User: Older")).toBeTruthy();
  expect(screen.getByText("Page 2 of 2, 51 entries")).toBeTruthy();
  expect(screen.queryByRole("button", { name: "Next page" })).toBeNull();
});

it("says when the change log cannot be loaded", async () => {
  vi.stubGlobal("fetch", vi.fn(() => Promise.reject(new TypeError("offline"))));
  show();
  expect((await screen.findByRole("alert")).textContent).toContain("Loading the change log failed.");
});
