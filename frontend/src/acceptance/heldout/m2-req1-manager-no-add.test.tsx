import { screen } from "@testing-library/react";
import { expect, it } from "vitest";
import { ways } from "../app";
import { benchServer, position, sees, start } from "../bench";

it("[REQ-1.e] a delivery manager is offered no add action, and its address is refused", async () => {
  benchServer({ role: "DELIVERY_MANAGER", positions: [position(1, "Falcon")] });
  await start("#/positions");
  await sees(/Falcon/);
  expect(ways(/add position/i)).toHaveLength(0);
  window.location.hash = "#/positions/add";
  await sees(/can.t open this page/i);
  expect(screen.queryByRole("button", { name: /^save$/i })).toBeNull();
}, 60000);
