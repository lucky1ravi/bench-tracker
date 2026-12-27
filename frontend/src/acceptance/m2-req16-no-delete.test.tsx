import { screen } from "@testing-library/react";
import { expect, it } from "vitest";
import { benchServer, button, position, sees, start } from "./bench";

const DELETE = /delete|remove/i;

it("[REQ-16.a] an admin is offered no delete on a position or on the Skills screen", async () => {
  const falcon = position(1, "Falcon");
  benchServer({ role: "ADMIN", positions: [falcon] });
  await start(`#/positions/${falcon.id}`);
  await sees(/Falcon/);
  await sees(/Pune/);
  expect(screen.queryByRole("button", { name: DELETE })).toBeNull();
  expect(screen.queryByRole("link", { name: DELETE })).toBeNull();
  window.location.hash = "#/skills";
  await button(/rename.*react/i);
  expect(screen.queryByRole("button", { name: DELETE })).toBeNull();
  expect(screen.queryByRole("link", { name: DELETE })).toBeNull();
}, 60000);
