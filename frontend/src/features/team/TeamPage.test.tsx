import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter } from "react-router-dom";
import { expect, it, vi } from "vitest";
import { AddUserPage } from "./AddUserPage";
import { TeamPage } from "./TeamPage";

function show(page: React.ReactNode) {
  const client = new QueryClient({ defaultOptions: { queries: { retry: false } } });
  render(
    <QueryClientProvider client={client}>
      <MemoryRouter>{page}</MemoryRouter>
    </QueryClientProvider>,
  );
}

// The test environment has no modal dialogs of its own.
HTMLDialogElement.prototype.showModal = function (this: HTMLDialogElement) {
  this.open = true;
};

it("says when the user list cannot be loaded", async () => {
  vi.stubGlobal("fetch", vi.fn(() => Promise.reject(new TypeError("offline"))));
  show(<TeamPage myEmail="admin@example.com" />);
  expect((await screen.findByRole("alert")).textContent).toContain("Could not load the user list.");
});

it("keeps the list and says so when loading it again fails", async () => {
  const member = { id: "1", name: "Lena Fischer", email: "lena@example.com", role: "RECRUITER", active: true };
  vi.stubGlobal(
    "fetch",
    vi
      .fn()
      .mockResolvedValueOnce(new Response(JSON.stringify([member])))
      .mockResolvedValueOnce(new Response(null, { status: 204 }))
      .mockRejectedValue(new TypeError("offline")),
  );
  show(<TeamPage myEmail="admin@example.com" />);
  await userEvent.click(await screen.findByRole("button", { name: "Deactivate Lena Fischer" }));
  await userEvent.click(screen.getByRole("button", { name: "Deactivate" }));
  expect((await screen.findByRole("alert")).textContent).toContain("Could not load the user list.");
  expect(screen.getByText("lena@example.com")).toBeTruthy();
});

it("says that a new user was not saved without a connection, and sends once", async () => {
  const fetch = vi.fn(() => Promise.reject(new TypeError("offline")));
  vi.stubGlobal("fetch", fetch);
  show(<AddUserPage />);
  await userEvent.type(screen.getByLabelText("Name"), "Lena Fischer");
  await userEvent.type(screen.getByLabelText("Work email"), "lena@example.com");
  await userEvent.selectOptions(screen.getByLabelText("Role"), "Recruiter");
  await userEvent.type(screen.getByLabelText("Temporary password"), "welcome-lena-2026");
  await userEvent.click(screen.getByRole("button", { name: "Save user" }));
  expect((await screen.findByRole("alert")).textContent).toContain("Could not save.");
  expect(fetch).toHaveBeenCalledTimes(1);
});

it("says that the download of the user list failed", async () => {
  vi.stubGlobal(
    "fetch",
    vi.fn(async (path: string) => {
      if (path === "/api/team/csv") {
        throw new TypeError("offline");
      }
      return new Response("[]");
    }),
  );
  show(<TeamPage myEmail="admin@example.com" />);
  await userEvent.click(screen.getByRole("button", { name: "Download CSV" }));
  expect((await screen.findByRole("alert")).textContent).toContain("The download failed.");
});

it("finds a name whose accent is stored as a separate mark, and not without the accent", async () => {
  const name = "Jose\u0301 Lima";
  const member = { id: "1", name, email: "jlima@example.com", role: "RECRUITER", active: true };
  vi.stubGlobal("fetch", vi.fn(async () => new Response(JSON.stringify([member]))));
  show(<TeamPage myEmail="admin@example.com" />);
  const box = await screen.findByLabelText("Search by name or email");
  await userEvent.type(box, "jos\u00e9");
  expect(screen.getByText("jlima@example.com")).toBeTruthy();
  await userEvent.clear(box);
  await userEvent.type(box, "jose");
  expect(screen.getByRole("status").textContent).toBe("No users match");
});
