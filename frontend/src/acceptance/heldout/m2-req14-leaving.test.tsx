import { waitFor } from "@testing-library/react";
import { expect, it } from "vitest";
import { WAIT } from "../app";
import { NEW_SKILL, benchServer, button, changes, press, start, write } from "../bench";

it("[REQ-14.c] a skill added on the form stays when the position is not saved", async () => {
  const server = benchServer();
  await start("#/positions/add");
  // Enter adds the skill and does not save the position.
  await write(NEW_SKILL, "Terraform{Enter}");
  await button(/remove.*terraform|terraform.*remove/i);
  expect(changes(server, "POST", /^\/api\/positions$/)).toHaveLength(0);
  await press(/^cancel$/i);
  await waitFor(() => expect(window.location.hash).toBe("#/positions"), WAIT);
  window.location.hash = "#/skills";
  await waitFor(() => {
    const rows = [...document.querySelectorAll("li, tr")].map((row) => row.textContent ?? "");
    expect(rows.some((row) => row.includes("Terraform"))).toBe(true);
  }, WAIT);
}, 60000);
