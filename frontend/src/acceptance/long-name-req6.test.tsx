import { expect, it } from "vitest";
import {
  PRIYA,
  button,
  confirmation,
  openUsers,
  pressDeactivate,
  teamServer,
  user,
} from "./users";

// 100 characters without a space.
const LONG_NAME = "Venkatanarasimharaju".repeat(5);

it("[REQ-6.c] the confirmation shows a very long name in full, with both buttons", async () => {
  const long = user("9", LONG_NAME, "long.name@example.com");
  teamServer([PRIYA, long]);
  await openUsers(long);
  await pressDeactivate(long);
  const asked = await confirmation();
  expect(asked.textContent).toContain(LONG_NAME);
  expect(button(asked, "Cancel")).toBeDefined();
  expect(button(asked, "Deactivate")).toBeDefined();
}, 30000);
