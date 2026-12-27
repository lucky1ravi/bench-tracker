import { screen, waitFor } from "@testing-library/react";
import { expect, it } from "vitest";
import { WAIT } from "./app";
import { JAVA, benchServer, press, sees, start, write } from "./bench";

it("[REQ-15.a] the admin renames a skill on the Skills screen", async () => {
  const server = benchServer({ role: "ADMIN" });
  await start("#/skills");
  await press(/rename.*java/i);
  await write(/^new name/i, "Java SE");
  await press(/save name/i);
  await waitFor(() => expect(server.skills[0]?.name).toBe("Java SE"), WAIT);
  await sees(/Java SE/);
}, 60000);

it("[REQ-15.c] a delivery manager is offered no rename", async () => {
  benchServer({ role: "DELIVERY_MANAGER" });
  await start("#/skills");
  await sees(/React/);
  expect(screen.queryByRole("button", { name: /rename/i })).toBeNull();
}, 30000);

it("[REQ-15.e] a rename overtaken by another offers to load the new name", async () => {
  const server = benchServer({ role: "ADMIN", skills: [JAVA] });
  await start("#/skills");
  await press(/rename.*java/i);
  await write(/^new name/i, "Java EE");
  server.skills[0]!.name = "Java SE";
  await press(/save name/i);
  await press(/load the new name/i);
  await sees(/Java SE/);
  expect(server.skills[0]?.name).toBe("Java SE");
}, 60000);
