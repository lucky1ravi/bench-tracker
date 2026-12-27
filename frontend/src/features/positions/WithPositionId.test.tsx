import { screen } from "@testing-library/react";
import { expect, it } from "vitest";
import { benchServer, position, sees, start } from "../../acceptance/bench";

it.each(["#/positions/today", "#/positions/locations/edit"])(
  "a typed address that names no position says so (%s)",
  async (address) => {
    benchServer({ role: "ADMIN", positions: [position(1, "Falcon")] });
    await start(address);
    await sees("Position not found");
    expect(screen.queryByText(/has a fault/i)).toBeNull();
  },
  60000,
);

it("a manager at the add address is not told that only the admin may look", async () => {
  benchServer({ role: "DELIVERY_MANAGER", positions: [] });
  await start("#/positions/add");
  await sees("Your role doesn't include this page");
}, 60000);
