import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { fireEvent, render, screen } from "@testing-library/react";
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
        JSON.stringify(
          // The "Changed by" filter lists the team.
          path === "/api/team"
            ? []
            : {
                entries: [
                  { ...entry, record: String(path).endsWith("2") ? "Older" : "Lena Fischer" },
                ],
                total: 51,
                pages: 2,
              },
        ),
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

it("filters by whole local days and person, says when nothing matches or a download fails", async () => {
  const asked: string[] = [];
  vi.stubGlobal(
    "fetch",
    vi.fn((path: string) => {
      asked.push(path);
      if (path.startsWith("/api/history/csv")) {
        return Promise.reject(new TypeError("offline"));
      }
      const two = [
        { id: "a1", name: "Asha Rao", email: "asha@example.com" },
        { id: "a2", name: "Asha Rao", email: "rao@example.com" },
      ];
      const body = path === "/api/team" ? two : { entries: [], total: 0, pages: 0 };
      return Promise.resolve(new Response(JSON.stringify(body)));
    }),
  );
  show();
  await screen.findByRole("option", { name: "Asha Rao (rao@example.com)" });
  fireEvent.change(screen.getByLabelText("From date"), { target: { value: "2026-03-10" } });
  fireEvent.change(screen.getByLabelText("To date"), { target: { value: "2026-03-10" } });
  await userEvent.selectOptions(screen.getByLabelText("Changed by"), "a2");
  await userEvent.click(screen.getByRole("button", { name: "Apply filters" }));
  expect(await screen.findByText(/No entries match these filters/)).toBeTruthy();
  const filter = new URLSearchParams({
    from: new Date(2026, 2, 10).toISOString(),
    before: new Date(2026, 2, 11).toISOString(),
    who: "a2",
  });
  expect(asked).toContain(`/api/history?page=1&${filter}`);

  await userEvent.click(screen.getByRole("button", { name: "Download CSV" }));
  expect((await screen.findByRole("alert")).textContent).toContain("The download failed.");
  expect(asked).toContain(`/api/history/csv?${filter}`);

  fireEvent.change(screen.getByLabelText("From date"), { target: { value: "2026-03-11" } });
  await userEvent.click(screen.getByRole("button", { name: "Apply filters" }));
  expect(screen.getByRole("alert").textContent).toContain("The dates are wrong");
  expect(screen.getByRole("button", { name: "Download CSV" })).toHaveProperty("disabled", true);
});

it("says when the change log cannot be loaded", async () => {
  vi.stubGlobal("fetch", vi.fn(() => Promise.reject(new TypeError("offline"))));
  show();
  expect((await screen.findByRole("alert")).textContent).toContain("Loading the change log failed.");
});

it("hides the entries while the dates are wrong, also with a year of five digits", async () => {
  vi.stubGlobal(
    "fetch",
    vi.fn((path: string) => {
      const body = path === "/api/team" ? [] : { entries: [entry], total: 1, pages: 1 };
      return Promise.resolve(new Response(JSON.stringify(body)));
    }),
  );
  show();
  const from = screen.getByLabelText("From date");
  const to = screen.getByLabelText("To date");
  const apply = screen.getByRole("button", { name: "Apply filters" });
  for (const [first, last] of [
    ["2026-03-11", "2026-03-10"],
    ["20266-03-10", ""],
    ["", "20266-03-10"],
  ]) {
    fireEvent.change(from, { target: { value: "" } });
    fireEvent.change(to, { target: { value: "" } });
    await userEvent.click(apply);
    expect(await screen.findByText("User: Lena Fischer")).toBeTruthy();
    fireEvent.change(from, { target: { value: first } });
    fireEvent.change(to, { target: { value: last } });
    await userEvent.click(apply);
    expect(screen.getByRole("alert").textContent).toContain("The dates are wrong");
    expect(screen.queryByRole("table")).toBeNull();
    expect(screen.queryByText(/Page 1 of|no entries|No entries|Loading/)).toBeNull();
  }
});
