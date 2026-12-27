import { screen } from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import { afterAll, expect, it, vi } from "vitest";
import {
  ADD_SKILL,
  CODE,
  DATE,
  NEW_SKILL,
  SAVE,
  SKILLS,
  benchServer,
  button,
  changes,
  field,
  fillPosition,
  press,
  sees,
  start,
  text,
  uuid,
  write,
} from "../../acceptance/bench";

const json = (status: number, body: unknown) => new Response(JSON.stringify(body), { status });
const posts = (server: ReturnType<typeof benchServer>) =>
  changes(server, "POST", /^\/api\/positions$/);

// The apps of earlier tests stay open. Their last updates must run while there is still a window.
afterAll(() => new Promise((done) => setTimeout(done, 100)));

it("saves with the server's today and shows the saved position", async () => {
  const server = benchServer({ today: "2025-03-15" });
  await start("#/positions/add");
  await fillPosition();
  await sees("Today in India is 15 Mar 2025");
  await press(SAVE);
  await sees("Position saved");
  await sees("15 Mar 2025");
  expect(posts(server)[0]?.body).toMatchObject({ dateOpened: "2025-03-15", status: "OPEN" });
}, 60000);

it("asks for today again each time the form opens", async () => {
  const server = benchServer({ today: "2025-03-15" });
  await start("#/positions/add");
  await sees("Today in India is 15 Mar 2025");
  window.location.hash = "#/skills";
  await sees("in one shared list");
  server.today = "2025-03-16";
  window.location.hash = "#/positions/add";
  await sees("Today in India is 16 Mar 2025");
  expect((await field(DATE)).value).toBe("2025-03-16");
}, 60000);

it("adds the skill on Enter and does not save the position", async () => {
  const server = benchServer();
  await start("#/positions/add");
  await write(NEW_SKILL, "Terraform");
  await userEvent.type(await field(NEW_SKILL), "{Enter}");
  await button(/remove terraform/i);
  expect((await field(NEW_SKILL)).value).toBe("");
  expect(posts(server)).toHaveLength(0);
}, 60000);

it("keeps everything after a refusal, lists every problem and allows an 11th skill", async () => {
  const skills = Array.from({ length: 11 }, (_, n) => ({ id: uuid(n + 1), name: `Skill ${n + 1}` }));
  const server = benchServer({ skills });
  server.instead = (call) =>
    call.method === "POST" && call.path === "/api/positions"
      ? json(400, { detail: "First.", errors: ["First problem.", "Second problem."] })
      : undefined;
  await start("#/positions/add");
  const scroll = vi.spyOn(window, "scrollTo").mockImplementation(() => {});
  const long = "x".repeat(70);
  await write(CODE, long);
  await sees("Skill 11");
  for (const skill of skills) {
    await userEvent.selectOptions(await field(SKILLS), skill.id);
  }
  await press(SAVE);
  await sees("First problem.");
  await sees("Second problem.");
  // The reasons are above the form, so the view goes to the top, also when refused again.
  expect(scroll).toHaveBeenLastCalledWith(0, 0);
  scroll.mockClear();
  await press(SAVE);
  await vi.waitFor(() => expect(scroll).toHaveBeenCalledWith(0, 0));
  scroll.mockRestore();
  expect((await field(CODE)).value).toBe(long);
  expect(posts(server)[0]?.body.skillIds).toHaveLength(11);
}, 60000);

it("says that a lost save failed, and sends it again only when asked, with the same id", async () => {
  const server = benchServer();
  server.lost = (call) => call.method === "POST";
  await start("#/positions/add");
  await fillPosition();
  await press(SAVE);
  await sees(/save failed/i);
  expect((await field(CODE)).value).toBe("Sagar");
  server.lost = () => false;
  window.dispatchEvent(new Event("online"));
  expect(posts(server)).toHaveLength(1);
  await press(SAVE);
  await sees("Position saved");
  expect(posts(server)[1]?.body.id).toBe(posts(server)[0]?.body.id);
}, 60000);

it("links to the saved position when this form was saved with other values", async () => {
  const server = benchServer();
  server.instead = (call) =>
    call.method === "POST" && call.path === "/api/positions"
      ? json(409, { code: "POSITION_ADDED", detail: "This position is already saved." })
      : undefined;
  await start("#/positions/add");
  await fillPosition();
  await press(SAVE);
  await sees("Open the saved position");
  const link = [...document.querySelectorAll("a")].find((a) => a.textContent === "Open the saved position");
  expect(link?.getAttribute("href")).toBe(`#/positions/${String(posts(server)[0]?.body.id)}`);
}, 60000);

it("does not open the form for a delivery manager", async () => {
  const server = benchServer({ role: "DELIVERY_MANAGER" });
  await start("#/positions/add");
  await sees("You can't open this page");
  expect(server.calls.filter((call) => call.path.startsWith("/api/positions"))).toHaveLength(0);
  expect(text()).not.toMatch("Required skills");
}, 60000);

it("says soon that there is no such position", async () => {
  benchServer({ role: "DELIVERY_MANAGER" });
  await start(`#/positions/${uuid(999)}`);
  await sees("Position not found");
}, 60000);

it("[REQ-14.c] keeps a skill added on the form after Cancel, and saves no position", async () => {
  const server = benchServer();
  await start("#/positions/add");
  await write(NEW_SKILL, "Terraform");
  await press(ADD_SKILL);
  await button(/remove terraform/i);
  await press(/^cancel$/i);
  await sees("There are no positions yet");
  await userEvent.click(await screen.findByRole("link", { name: "Skills" }));
  await sees("4 skills in one shared list");
  await sees("Terraform");
  expect(posts(server)).toHaveLength(0);
}, 60000);

// Last, because it leaves the address on another screen, which the apps of earlier tests follow.
it("[REQ-14.c] has a skill on the Skills screen that was added while the list was loading", async () => {
  const server = benchServer();
  const held: (() => void)[] = [];
  server.instead = (call) => {
    if (call.method !== "GET" || call.path !== "/api/skills") return undefined;
    // Loads from before the skill is added are held back, and answer with the list as it was.
    if (server.skills.some((skill) => skill.name === "Terraform")) return undefined;
    const before = JSON.stringify(server.skills);
    return new Promise<Response>((done) => {
      held.push(() => done(new Response(before)));
    });
  };
  await start("#/positions/add");
  await write(NEW_SKILL, "Terraform");
  await press(ADD_SKILL);
  await button(/remove terraform/i);
  window.location.hash = "#/skills";
  // The Skills screen is open, loading or loaded, before the held answer arrives.
  await sees(/Loading…|in one shared list/);
  held.forEach((release) => release());
  await sees("Terraform");
  expect(posts(server)).toHaveLength(0);
}, 60000);
