import { expect, it } from "vitest";
import { benchServer, field, sees, start } from "../bench";

it("[REQ-9.b] with no positions the location filter offers no location", async () => {
  benchServer();
  await start("#/positions");
  await sees(/there are no positions yet/i);
  const list = await field(/^location/i);
  // Only the choice that filters nothing.
  expect(list.querySelectorAll("option")).toHaveLength(1);
}, 60000);
