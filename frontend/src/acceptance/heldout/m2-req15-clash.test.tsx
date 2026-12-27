import { expect, it } from "vitest";
import { benchServer, press, sees, start, write } from "../bench";

it("[REQ-15.b] a rename to another skill's name says that it already exists", async () => {
  const server = benchServer({ role: "ADMIN" });
  server.instead = (call) =>
    call.method === "PATCH"
      ? new Response(
          JSON.stringify({ code: "SKILL_EXISTS", detail: "This skill already exists: AWS." }),
          { status: 409 },
        )
      : undefined;
  await start("#/skills");
  await press(/rename.*react/i);
  await write(/^new name/i, " aws ");
  await press(/save name/i);
  await sees(/already exists/i);
  expect(server.skills.map((s) => s.name)).toEqual(["Java", "AWS", "React"]);
}, 60000);
