import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { render, screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, it, vi } from "vitest";
import type { Member } from "../../api/types";
import { ResetAuthenticator } from "./ResetAuthenticator";
import { TemporaryPassword } from "./TemporaryPassword";

const member: Member = {
  id: "1",
  name: "Lena Fischer",
  email: "lena@example.com",
  role: "RECRUITER",
  active: true,
  authenticatorSetUp: true,
};

function show(page: React.ReactNode) {
  render(<QueryClientProvider client={new QueryClient()}>{page}</QueryClientProvider>);
}

function offline() {
  const fetch = vi.fn(() => Promise.reject(new TypeError("offline")));
  vi.stubGlobal("fetch", fetch);
  return fetch;
}

// The test environment has no modal dialogs of its own.
HTMLDialogElement.prototype.showModal = function (this: HTMLDialogElement) {
  this.open = true;
};

it("says that a temporary password was not saved without a connection", async () => {
  const fetch = offline();
  show(<TemporaryPassword member={member} own={false} />);
  await userEvent.type(screen.getByLabelText("New temporary password"), "welcome-lena-2026");
  await userEvent.click(screen.getByRole("button", { name: "Set temporary password" }));
  expect((await screen.findByRole("alert")).textContent).toContain("Could not save.");
  expect(fetch).toHaveBeenCalledTimes(1);
});

it("resets the authenticator only after a yes, and says when that fails", async () => {
  const fetch = offline();
  show(<ResetAuthenticator member={member} own={false} />);
  await userEvent.click(screen.getByRole("button", { name: "Reset authenticator" }));
  await userEvent.click(screen.getByRole("button", { name: "Cancel" }));
  expect(fetch).not.toHaveBeenCalled();
  await userEvent.click(screen.getByRole("button", { name: "Reset authenticator" }));
  await userEvent.click(screen.getByRole("button", { name: "Yes, reset" }));
  expect((await screen.findByRole("alert")).textContent).toContain("Could not save.");
  expect(fetch).toHaveBeenCalledTimes(1);
});

it("offers nothing for one's own account", () => {
  show(
    <>
      <TemporaryPassword member={member} own />
      <ResetAuthenticator member={member} own />
    </>,
  );
  expect(screen.queryByRole("button")).toBeNull();
});
