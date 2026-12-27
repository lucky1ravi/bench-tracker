import { screen } from "@testing-library/react";
import { expect, it } from "vitest";
import { benchServer, position, sees, start } from "../bench";

it("[REQ-3.c] a delivery manager who opens the edit address gets no form", async () => {
  const falcon = position(1, "Falcon");
  benchServer({ role: "DELIVERY_MANAGER", positions: [falcon] });
  await start(`#/positions/${falcon.id}/edit`);
  await sees(/can.t open this page/i);
  expect(screen.queryByRole("button", { name: /^save$/i })).toBeNull();
}, 30000);
