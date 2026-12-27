import { waitFor } from "@testing-library/react";
import { expect, it } from "vitest";
import { WAIT } from "./app";
import { benchServer, field, start } from "./bench";

const offered = (list: HTMLElement) =>
  [...list.querySelectorAll("option")].map((one) => one.textContent);

it("[REQ-17.b] the change log's kind filter offers Position and Skill", async () => {
  benchServer({ role: "ADMIN" });
  await start("#/history");
  const kind = await field(/^kind of record/i);
  await waitFor(() => expect(offered(kind)).toEqual(expect.arrayContaining(["Position", "Skill"])), WAIT);
}, 30000);

it("[REQ-17.b] the change log's kind filter still offers User", async () => {
  benchServer({ role: "ADMIN" });
  await start("#/history");
  expect(offered(await field(/^kind of record/i))).toContain("User");
}, 30000);
