import { expect, it } from "vitest";
import { ADD_SKILL, NEW_SKILL, benchServer, press, sees, start, write } from "../bench";

it("[REQ-13.b] the Skills screen says that a skill already exists", async () => {
  const server = benchServer({ role: "DELIVERY_MANAGER" });
  await start("#/skills");
  await write(NEW_SKILL, " java ");
  await press(ADD_SKILL);
  await sees(/already exists/i);
  expect(server.skills).toHaveLength(3);
}, 60000);
