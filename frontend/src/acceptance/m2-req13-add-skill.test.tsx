import { expect, it } from "vitest";
import {
  ADD_SKILL,
  NEW_SKILL,
  SAVE_FAILED,
  benchServer,
  field,
  press,
  sees,
  start,
  write,
} from "./bench";

it("[REQ-13.e] without a connection the screen says the save failed and keeps the name", async () => {
  const server = benchServer({ role: "DELIVERY_MANAGER" });
  await start("#/skills");
  await write(NEW_SKILL, "Kotlin");
  server.lost = () => true;
  window.dispatchEvent(new Event("offline"));
  try {
    await press(ADD_SKILL);
    await sees(SAVE_FAILED);
    expect((await field(NEW_SKILL)).value).toBe("Kotlin");
  } finally {
    window.dispatchEvent(new Event("online"));
  }
}, 60000);
