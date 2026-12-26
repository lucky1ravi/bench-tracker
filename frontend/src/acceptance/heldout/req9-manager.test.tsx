import { screen } from "@testing-library/react";
import { expect, it } from "vitest";
import { server, start, page, WAIT, ways, USERS, LOG } from "../app";

it("[REQ-9.a] a delivery manager sees their role in words, and no admin links", async () => {
  server({ name: "Ravi Kumar", email: "ravi@example.com", role: "DELIVERY_MANAGER" });
  await start();
  await screen.findByRole("button", { name: /sign out/i }, WAIT);
  expect(page()).toContain("Ravi Kumar");
  expect(page()).toMatch(/delivery manager/i);
  expect([...ways(USERS), ...ways(LOG)]).toHaveLength(0);
}, 30000);
