import { waitFor } from "@testing-library/react";
import { expect, it } from "vitest";
import { WAIT } from "./app";
import { benchServer, sees, start, uuid } from "./bench";

it("[REQ-12.a] a delivery manager sees the skills in order of name", async () => {
  benchServer({
    role: "DELIVERY_MANAGER",
    skills: [
      { id: uuid(1), name: "java" },
      { id: uuid(3), name: "React" },
      { id: uuid(2), name: "AWS" },
    ],
  });
  await start("#/skills");
  await waitFor(() => {
    const names = [...document.querySelectorAll("li, tr")]
      .map((row) => /AWS|java|React/.exec(row.textContent ?? "")?.[0])
      .filter(Boolean);
    expect(names).toEqual(["AWS", "java", "React"]);
  }, WAIT);
}, 30000);

it("[REQ-12.b] with no skills the screen says there are none yet", async () => {
  benchServer({ skills: [] });
  await start("#/skills");
  await sees(/there are no skills yet/i);
}, 30000);

it("[REQ-12.c] without a connection the screen says it could not load", async () => {
  const server = benchServer();
  server.lost = (call) => call.path === "/api/skills";
  await start("#/skills");
  await sees(/could not load/i);
}, 30000);
