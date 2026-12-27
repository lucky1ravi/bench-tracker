import { it } from "vitest";
import { benchServer, pick, position, sees, start } from "./bench";

it("[REQ-8.b] the filter offers a skill that no position has, and then none match", async () => {
  benchServer({ positions: [position(1, "Falcon")] });
  await start("#/positions");
  await sees(/Falcon/);
  await pick(/^skill/i, "React");
  await sees(/no positions match/i);
}, 60000);
