import { screen, waitFor } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { expect, vi } from "vitest";
import { WAIT } from "./app";
import { launch } from "./launch";

/*
 * What the tests of positions and skills share: a pretend server that answers as the
 * design says, with made-up data, and ways to use the screens of the prototype.
 */

export type Role = "ADMIN" | "RECRUITER" | "DELIVERY_MANAGER" | "MEMBER";
export interface Skill {
  id: string;
  name: string;
}
export interface Position {
  id: string;
  codeName: string;
  title: string;
  skills: Skill[];
  location: string;
  status: "OPEN" | "ON_HOLD" | "FILLED" | "CANCELLED";
  dateOpened: string;
  version: number;
}

export const uuid = (n: number) => `00000000-0000-4000-8000-${String(n).padStart(12, "0")}`;
export const JAVA: Skill = { id: uuid(1), name: "Java" };
export const AWS: Skill = { id: uuid(2), name: "AWS" };
export const REACT: Skill = { id: uuid(3), name: "React" };

export function position(n: number, codeName: string, more: Partial<Position> = {}): Position {
  return {
    id: uuid(100 + n),
    codeName,
    title: "Java developer",
    skills: [JAVA],
    location: "Pune",
    status: "OPEN",
    dateOpened: "2024-11-01",
    version: 1,
    ...more,
  };
}

interface Sent {
  method: string;
  path: string;
  query: URLSearchParams;
  body: Record<string, unknown>;
}

export function benchServer(
  setup: { role?: Role; skills?: Skill[]; positions?: Position[]; today?: string } = {},
) {
  const state = {
    skills: (setup.skills ?? [JAVA, AWS, REACT]).map((one) => ({ ...one })),
    positions: (setup.positions ?? []).map((one) => ({ ...one })),
    today: setup.today ?? "2025-03-15",
    calls: [] as Sent[],
    /** Calls that find no connection. */
    lost: (_call: Sent): boolean => false,
    /** An answer that takes the place of the usual one. Undefined gives the usual one. */
    instead: (_call: Sent): Response | Promise<Response | undefined> | undefined => undefined,
    made: 500,
  };
  const me = { name: "Priya Nair", email: "priya.nair@example.com", role: setup.role ?? "RECRUITER" };
  const answer = (status: number, body: unknown) =>
    new Response(status === 204 ? null : JSON.stringify(body), { status });
  const byName = (a: Skill, b: Skill) => a.name.toLowerCase().localeCompare(b.name.toLowerCase());
  const key = (text: string) => text.trim().toLowerCase();
  const shown = (one: Position): Position => ({
    ...one,
    skills: one.skills.map((s) => state.skills.find((now) => now.id === s.id) ?? s).sort(byName),
  });
  const matching = (query: URLSearchParams) =>
    state.positions
      .filter((p) => !query.get("status") || p.status === query.get("status"))
      .filter((p) => !query.get("skill") || p.skills.some((s) => s.id === query.get("skill")))
      .filter((p) => !query.get("location") || key(p.location) === key(query.get("location")!))
      .sort((a, b) => b.dateOpened.localeCompare(a.dateOpened))
      .map(shown);
  const stored = (body: Record<string, unknown>, id: string, version: number): Position => ({
    id,
    codeName: String(body.codeName).trim(),
    title: String(body.title).trim(),
    skills: (body.skillIds as string[]).map((one) => state.skills.find((s) => s.id === one)!),
    location: String(body.location).trim(),
    status: body.status as Position["status"],
    dateOpened: String(body.dateOpened),
    version,
  });

  function handle(call: Sent): Response {
    const { method, path, query, body } = call;
    if (path === "/api/sign-in/options") {
      return answer(200, { passwordReset: false, companySignIn: false, next: null });
    }
    if (path === "/api/me") return answer(200, me);
    if (path === "/api/team") return answer(200, []);
    if (path === "/api/history") return answer(200, { entries: [], total: 0, pages: 0 });
    if (path === "/api/skills" && method === "GET") {
      return answer(200, [...state.skills].sort(byName));
    }
    if (path === "/api/skills" && method === "POST") {
      const name = String(body.name).trim();
      const same = state.skills.find((s) => key(s.name) === key(name));
      if (same) {
        return answer(409, {
          code: "SKILL_EXISTS",
          detail: `This skill already exists: ${same.name}.`,
        });
      }
      if (!name || name.length > 50) {
        const detail = name
          ? `A skill name can be at most 50 characters (it has ${name.length}).`
          : "Enter a skill name.";
        return answer(400, { detail, errors: [detail] });
      }
      const skill = { id: uuid(++state.made), name };
      state.skills.push(skill);
      return answer(201, skill);
    }
    const oneSkill = state.skills.find((s) => path === `/api/skills/${s.id}`);
    if (oneSkill && method === "PATCH") {
      if (oneSkill.name !== body.oldName) {
        return answer(409, { code: "SKILL_CHANGED", detail: "Someone else renamed this skill." });
      }
      oneSkill.name = String(body.name).trim();
      return answer(200, oneSkill);
    }
    if (path === "/api/positions/today") return answer(200, { date: state.today });
    if (path === "/api/positions/locations") {
      const found = new Map<string, string>();
      state.positions.forEach((p) => {
        if (!found.has(key(p.location))) found.set(key(p.location), p.location.trim());
      });
      return answer(200, [...found.values()]);
    }
    if (path === "/api/positions/csv") {
      return new Response("Code name,Title,Skills,Location,Status,Date opened\r\n", { status: 200 });
    }
    if (path === "/api/positions" && method === "GET") {
      const all = matching(query);
      const page = Number(query.get("page") ?? "1");
      return answer(200, {
        entries: all.slice((page - 1) * 50, page * 50),
        total: all.length,
        pages: Math.ceil(all.length / 50),
      });
    }
    if (path === "/api/positions" && method === "POST") {
      const id = String(body.id);
      let found = state.positions.find((p) => p.id === id);
      if (!found) {
        found = stored(body, id, 1);
        state.positions.push(found);
      }
      return answer(201, shown(found));
    }
    const index = state.positions.findIndex((p) => path === `/api/positions/${p.id}`);
    const found = state.positions[index];
    if (found && method === "GET") return answer(200, shown(found));
    if (found && method === "PUT") {
      if (body.version !== found.version) {
        return answer(409, {
          code: "POSITION_CHANGED",
          detail: "Someone else changed this position.",
        });
      }
      const next = stored(body, found.id, found.version + 1);
      state.positions[index] = next;
      return answer(200, shown(next));
    }
    return answer(404, { detail: "Not found." });
  }

  vi.stubGlobal(
    "fetch",
    vi.fn(async (input: unknown, init?: RequestInit) => {
      const [path = "", search = ""] = String(input).split("?");
      const call: Sent = {
        method: init?.method ?? "GET",
        path,
        query: new URLSearchParams(search),
        body: init?.body ? JSON.parse(String(init.body)) : {},
      };
      state.calls.push(call);
      if (state.lost(call)) throw new TypeError("offline");
      return (await state.instead(call)) ?? handle(call);
    }),
  );
  // The test environment can't make addresses for files.
  URL.createObjectURL = () => "blob:positions";
  URL.revokeObjectURL = () => {};
  HTMLAnchorElement.prototype.click = function () {};
  return state;
}

export type Server = ReturnType<typeof benchServer>;

/** The calls that change something. */
export const changes = (server: Server, method: string, path: RegExp) =>
  server.calls.filter((call) => call.method === method && path.test(call.path));

/** Starts the whole app at this address, as opening it in the browser does. */
export async function start(address: string) {
  window.location.hash = address;
  document.body.innerHTML = '<div id="root"></div>';
  await launch();
}

export const text = () => document.body.textContent ?? "";

export const sees = (what: RegExp | string) =>
  waitFor(() => expect(text()).toMatch(what), WAIT);

export const field = (label: RegExp) =>
  screen.findByLabelText<HTMLInputElement>(label, {}, WAIT);

export const button = (name: RegExp) => screen.findByRole("button", { name }, WAIT);

export async function write(label: RegExp, value: string) {
  const box = await field(label);
  await userEvent.clear(box);
  if (value) await userEvent.type(box, value);
}

/** Picks the option shown with these words, once it is offered. */
export async function pick(label: RegExp, option: string) {
  const list = await field(label);
  await waitFor(() => {
    const names = [...list.querySelectorAll("option")].map((one) => one.textContent);
    expect(names).toContain(option);
  }, WAIT);
  await userEvent.selectOptions(list, option);
}

export const press = async (name: RegExp) => userEvent.click(await button(name));

export const CODE = /^code name/i;
export const TITLE = /^title/i;
export const LOCATION = /^location/i;
export const DATE = /^date opened/i;
export const SKILLS = /^required skills/i;
export const NEW_SKILL = /^new skill/i;
export const SAVE = /^save$/i;
export const ADD_SKILL = /^add skill$/i;
export const SAVE_FAILED = /sav(e|ing)( has)? failed|(could not|couldn.t) (be )?save/i;

/** Fills in a new position that the server would accept. */
export async function fillPosition() {
  await write(CODE, "Sagar");
  await write(TITLE, "Cloud engineer");
  await pick(SKILLS, "AWS");
  await write(LOCATION, "Pune");
}
