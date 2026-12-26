import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { MemoryRouter, Route, Routes } from "react-router-dom";
import { expect, it, vi } from "vitest";
import { EditUserPage } from "./EditUserPage";

const member = { id: "1", name: "Lena Fischer", email: "lena@example.com", role: "ADMIN", active: true };

function show(...answers: Response[]) {
  const fetch = vi.fn();
  answers.forEach((answer) => fetch.mockResolvedValueOnce(answer));
  fetch.mockImplementation(async () => new Response(JSON.stringify([member])));
  vi.stubGlobal("fetch", fetch);
  render(
    <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
      <MemoryRouter initialEntries={["/team/1"]}>
        <Routes>
          <Route path="/team/:id" element={<EditUserPage myEmail="other@example.com" />} />
        </Routes>
      </MemoryRouter>
    </QueryClientProvider>,
  );
  return fetch;
}

const list = () => new Response(JSON.stringify([member]));

it("sends only the changed field", async () => {
  const fetch = show(list(), new Response(null, { status: 204 }));
  const name = await screen.findByLabelText("Name");
  await userEvent.clear(name);
  await userEvent.type(name, "Lena Weber");
  await userEvent.click(screen.getByRole("button", { name: "Save changes" }));
  expect((await screen.findByRole("status")).textContent).toBe("Saved.");
  expect(fetch.mock.calls[1]?.[1].method).toBe("PATCH");
  expect(fetch.mock.calls[1]?.[1].body).toBe('{"name":"Lena Weber"}');
});

it("sends nothing when nothing was changed", async () => {
  const fetch = show();
  await userEvent.click(await screen.findByRole("button", { name: "Save changes" }));
  expect(screen.getByRole("status").textContent).toBe("There was nothing to change.");
  expect(fetch).toHaveBeenCalledTimes(1);
});

it("shows why a change was refused", async () => {
  show(list(), new Response('{"detail":"The app needs at least one active admin."}', { status: 409 }));
  await userEvent.selectOptions(await screen.findByLabelText("Role"), "Recruiter");
  await userEvent.click(screen.getByRole("button", { name: "Save changes" }));
  expect((await screen.findByRole("alert")).textContent).toBe("The app needs at least one active admin.");
  expect(screen.getByText(/This is the only active admin/)).toBeTruthy();
});

it("reactivates a deactivated user and says so", async () => {
  const off = new Response(JSON.stringify([{ ...member, active: false }]));
  const fetch = show(off, new Response(null, { status: 204 }));
  await userEvent.click(await screen.findByRole("button", { name: "Reactivate user" }));
  expect((await screen.findByRole("status")).textContent).toBe(
    "Lena Fischer is active again and can sign in as before.",
  );
  expect(fetch.mock.calls[1]?.[0]).toBe("/api/team/1/reactivate");
  expect(screen.queryByRole("button", { name: "Reactivate user" })).toBeNull();
});
