import { screen, waitFor, within } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, vi } from "vitest";
import { WAIT } from "./app";
import { launch } from "./launch";

/*
 * What the tests of User management share. The pretend server answers GET /api/team with
 * every user of the company, as the server does today: the screen does the searching.
 */

// The test environment may have no modal dialogs of its own.
const dialogs = HTMLDialogElement.prototype;
dialogs.showModal ??= function (this: HTMLDialogElement) {
  this.open = true;
};
dialogs.close ??= function (this: HTMLDialogElement) {
  this.open = false;
  this.dispatchEvent(new Event("close"));
};

export interface User {
  id: string;
  name: string;
  email: string;
  role: "ADMIN" | "RECRUITER" | "DELIVERY_MANAGER";
  active: boolean;
  authenticatorSetUp: boolean;
}

export function user(
  id: string,
  name: string,
  email: string,
  role: User["role"] = "RECRUITER",
  active = true,
): User {
  return { id, name, email, role, active, authenticatorSetUp: true };
}

/** The signed-in admin. */
export const PRIYA = user("5", "Priya Menon", "priya.menon@example.com", "ADMIN");
export const ASHA = user("1", "Asha Rao", "asha.rao@example.com");
export const JOSE = user("2", "José Lima", "jlima@example.com", "DELIVERY_MANAGER");
export const MEERA = user("3", "Meera Iyer", "meera.iyer@example.com", "RECRUITER", false);
export const NEIL = user("4", "Neil Dsouza", "neil.dsouza@example.com", "ADMIN");
export const SUNITA = user("6", "Sunita Bose", "sunita.bose@example.com");
export const KIRAN = user("7", "Kiran Das", "kiran.das@example.org");
export const VIKRAM = user("8", "Vikram Shah", "vikram.s@example.com", "DELIVERY_MANAGER");
export const EVERYONE = [ASHA, JOSE, MEERA, NEIL, PRIYA, SUNITA, KIRAN, VIKRAM];

export function teamServer(people: User[] = EVERYONE, role: User["role"] = "ADMIN") {
  const state = {
    offline: false,
    listLost: false,
    users: people.map((one) => ({ ...one })),
    calls: [] as string[],
  };
  const answer = (status: number, body: unknown) =>
    new Response(status === 204 ? null : JSON.stringify(body), { status });
  vi.stubGlobal(
    "fetch",
    vi.fn(async (input: unknown, init?: RequestInit) => {
      const url = String(input);
      const path = url.split("?")[0] ?? "";
      const method = init?.method ?? "GET";
      state.calls.push(`${method} ${url}`);
      if (state.offline || (state.listLost && path === "/api/team")) {
        throw new TypeError("offline");
      }
      if (path === "/api/sign-in/options") {
        return answer(200, { passwordReset: false, companySignIn: false, next: null });
      }
      if (path === "/api/me") {
        return answer(200, { name: PRIYA.name, email: PRIYA.email, role });
      }
      if (path === "/api/team/csv") {
        return new Response("Name,Work email,Role,Status\r\n", { status: 200 });
      }
      if (path === "/api/team" && method === "GET") {
        return answer(200, state.users);
      }
      const off = path.match(/^\/api\/team\/([^/]+)\/deactivate$/);
      const found = state.users.find((one) => one.id === off?.[1]);
      if (method === "POST" && found) {
        found.active = false;
        return answer(204, null);
      }
      return answer(404, { detail: "Not found." });
    }),
  );
  // The test environment can't make addresses for files.
  URL.createObjectURL = () => "blob:users";
  URL.revokeObjectURL = () => {};
  HTMLAnchorElement.prototype.click = function () {};
  return state;
}

/** Starts the whole app at this address, as opening or reloading it in the browser does. */
export async function start(address: string) {
  window.location.hash = address;
  document.body.innerHTML = '<div id="root"></div>';
  await launch();
}

export const text = () => document.body.textContent ?? "";

/** Opens User management as a reload of that address does, and waits for the list. */
export async function openUsers(shown: User = ASHA) {
  await start("#/team");
  await waitFor(() => expect(text()).toContain(shown.email), WAIT);
}

export const searchBox = () =>
  screen.findByLabelText<HTMLInputElement>(/search by name or email/i, {}, { timeout: 3000 });

export async function search(words: string) {
  const box = await searchBox();
  await userEvent.clear(box);
  if (words) {
    await userEvent.type(box, words);
  }
}

/** The names of those users who are on the page. */
export const listed = (people: User[] = EVERYONE) =>
  people.filter((one) => text().includes(one.email)).map((one) => one.name);

export const names = (people: User[]) => people.map((one) => one.name);

export async function expectListed(expected: User[], people: User[] = EVERYONE) {
  await waitFor(() => expect(listed(people)).toEqual(names(expected)));
}

export function row(one: User): HTMLElement {
  const found = [...document.querySelectorAll<HTMLElement>("tr, li")].find((element) =>
    element.textContent?.includes(one.email),
  );
  expect(found, `the row of ${one.name}`).toBeDefined();
  return found as HTMLElement;
}

export const pressDeactivate = (one: User) =>
  userEvent.click(within(row(one)).getByRole("button", { name: /deactivate/i }));

const asking = () => screen.queryByRole("dialog") ?? screen.queryByRole("alertdialog");

export const confirmation = () =>
  waitFor(
    () => {
      const found = asking();
      expect(found, "a confirmation").not.toBeNull();
      return found as HTMLElement;
    },
    { timeout: 3000 },
  );

export const noConfirmation = () => waitFor(() => expect(asking()).toBeNull());

export const button = (inside: HTMLElement, name: "Cancel" | "Deactivate") =>
  within(inside).getByRole("button", { name });

export const deactivations = (state: { calls: string[] }) =>
  state.calls.filter((call) => /\/deactivate$/.test(call));
