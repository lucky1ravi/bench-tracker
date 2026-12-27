import { expect, it } from "vitest";
import {
  ADD_SKILL,
  CODE,
  NEW_SKILL,
  TITLE,
  benchServer,
  button,
  changes,
  field,
  press,
  sees,
  start,
  write,
} from "./bench";

it("[REQ-14.a] a skill added on the form is selected, and what was typed stays", async () => {
  const server = benchServer();
  await start("#/positions/add");
  await write(CODE, "Sagar");
  await write(TITLE, "Cloud engineer");
  await write(NEW_SKILL, "Terraform");
  await press(ADD_SKILL);
  // A selected skill has a button that takes it off again.
  await button(/remove.*terraform|terraform.*remove/i);
  expect((await field(CODE)).value).toBe("Sagar");
  expect((await field(TITLE)).value).toBe("Cloud engineer");
  expect(server.skills.map((s) => s.name)).toContain("Terraform");
  expect(changes(server, "POST", /^\/api\/positions$/)).toHaveLength(0);
}, 60000);

it("[REQ-14.b] a skill that is there already is not made again on the form", async () => {
  const server = benchServer();
  await start("#/positions/add");
  await write(NEW_SKILL, "JAVA");
  await press(ADD_SKILL);
  await sees(/already exists/i);
  expect(server.skills.map((s) => s.name)).toEqual(["Java", "AWS", "React"]);
}, 60000);
