import { screen } from "@testing-library/react";
import { vi } from "vitest";
import { launch } from "./launch";

export const WAIT = { timeout: 15000 };

export interface Person {
  name: string;
  email: string;
  role: "ADMIN" | "RECRUITER" | "DELIVERY_MANAGER";
}

/** A server with one signed-in person. `end` stops their sign-in, as the server would. */
export function server(me: Person) {
  const state = { signedIn: true };
  const answer = (status: number, body: unknown) =>
    Promise.resolve(new Response(status === 204 ? null : JSON.stringify(body), { status }));
  vi.stubGlobal(
    "fetch",
    vi.fn((input: unknown) => {
      const path = String(input).split("?")[0];
      if (path === "/api/sign-in/options") {
        return answer(200, { passwordReset: false, companySignIn: false, next: null });
      }
      if (path === "/api/sign-out") {
        state.signedIn = false;
        return answer(204, null);
      }
      if (!state.signedIn) {
        return answer(401, { detail: "Sign in again." });
      }
      return path === "/api/me" ? answer(200, me) : answer(200, []);
    }),
  );
  return {
    end: () => {
      state.signedIn = false;
    },
  };
}

/** Starts the whole app, as the browser does. */
export async function start() {
  window.location.hash = "";
  document.body.innerHTML = '<div id="root"></div>';
  await launch();
}

export const page = () => document.body.textContent ?? "";

export const signInShown = () => screen.findByLabelText("Password", {}, WAIT);

/** The ways to another screen with such a name, whether drawn as links or as buttons. */
export const ways = (name: RegExp) => [
  ...screen.queryAllByRole("link", { name }),
  ...screen.queryAllByRole("button", { name }),
];
export const USERS = /user management|users|team/i;
export const LOG = /change log|history/i;
