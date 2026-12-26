import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, it, vi } from "vitest";
import { server, start, signInShown, WAIT, ways, USERS, type Person } from "./acceptance/app";

const ENDED = "Your sign-in has ended. Please sign in again.";
const ADMIN = { name: "Asha Rao", email: "asha@example.com", role: "ADMIN" } as const;

it("says on the sign-in page that the sign-in has ended", async () => {
  const app = server(ADMIN);
  await start();
  await screen.findByRole("button", { name: /sign out/i }, WAIT);
  app.end();
  await userEvent.click(ways(USERS)[0]!);
  await signInShown();
  expect(screen.getByText(ENDED)).toBeDefined();
}, 40000);

it("says nothing of the kind after signing out", async () => {
  server(ADMIN);
  await start();
  await userEvent.click(await screen.findByRole("button", { name: /sign out/i }, WAIT));
  await signInShown();
  expect(screen.queryByText(ENDED)).toBeNull();
}, 40000);

const RECRUITER = { name: "Ben Ito", email: "ben@example.com", role: "RECRUITER" } as const;

/** Signs in on the shown sign-in page as this person, on the same tab. */
async function signInAs(person: Person) {
  vi.stubGlobal(
    "fetch",
    vi.fn((input: unknown) => {
      const path = String(input);
      const body =
        path === "/api/me"
          ? person
          : path === "/api/sign-in"
            ? { next: "CODE" }
            : { recoveryCodes: [] };
      return Promise.resolve(new Response(JSON.stringify(body)));
    }),
  );
  await userEvent.type(screen.getByLabelText("Email"), person.email);
  await userEvent.type(screen.getByLabelText("Password"), "a made-up password");
  await userEvent.click(screen.getByRole("button", { name: /continue/i }));
  await userEvent.type(await screen.findByLabelText(/six-digit code/i, {}, WAIT), "123456");
  await userEvent.click(screen.getByRole("button", { name: "Sign in" }));
  await screen.findByRole("heading", { name: `Welcome, ${person.name}` }, WAIT);
}

async function onUserManagement() {
  const app = server(ADMIN);
  await start();
  await screen.findByRole("button", { name: /sign out/i }, WAIT);
  await userEvent.click(screen.getAllByRole("link", { name: "User management" })[0]!);
  await screen.findByRole("heading", { name: /user management|team|users/i }, WAIT);
  return app;
}

it("shows the next person their home page after a sign-out on an admin's screen", async () => {
  await onUserManagement();
  await userEvent.click(screen.getByRole("button", { name: /sign out/i }));
  await signInShown();
  expect(window.location.hash).toBe("");
  await signInAs(RECRUITER);
}, 40000);

it("shows the next person their home page after an ended sign-in", async () => {
  const app = await onUserManagement();
  app.end();
  await userEvent.click(screen.getByRole("link", { name: "Change log" }));
  await signInShown();
  await signInAs(RECRUITER);
}, 40000);

it("shows the home page after signing in on an old address", async () => {
  server(ADMIN).end();
  await start();
  window.location.hash = "#/team";
  await signInShown();
  await signInAs(RECRUITER);
}, 40000);

it.each([ADMIN, RECRUITER])(
  "shows the sign-in page when $role goes to a screen that loads nothing",
  async (person) => {
    const app = server(person);
    await start();
    await screen.findByRole("button", { name: /sign out/i }, WAIT);
    app.end();
    await userEvent.click(screen.getByRole("link", { name: "Home" }));
    await signInShown();
    expect(screen.getByText(ENDED)).toBeDefined();
  },
  40000,
);

it("shows the sign-in page on a button that only opens something", async () => {
  const member = { ...RECRUITER, id: "1", active: true, authenticatorSetUp: true };
  // The test environment has no modal dialogs of its own.
  HTMLDialogElement.prototype.showModal = function (this: HTMLDialogElement) {
    this.open = true;
  };
  let ended = false;
  vi.stubGlobal(
    "fetch",
    vi.fn((input: unknown) => {
      const path = String(input);
      const body = path === "/api/me" ? ADMIN : path === "/api/team" ? [member] : {};
      return Promise.resolve(new Response(JSON.stringify(body), { status: ended ? 401 : 200 }));
    }),
  );
  await start();
  const links = await screen.findAllByRole("link", { name: "User management" }, WAIT);
  await userEvent.click(links[0]!);
  await userEvent.click(await screen.findByRole("link", { name: "Edit Ben Ito" }, WAIT));
  const open = await screen.findByRole("button", { name: "Reset authenticator" }, WAIT);
  ended = true;
  await userEvent.click(open);
  await signInShown();
}, 40000);
