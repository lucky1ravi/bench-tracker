import { screen } from "@testing-library/react";
import { expect, it } from "vitest";
import {
  SAVE,
  SAVE_FAILED,
  TITLE,
  benchServer,
  field,
  position,
  press,
  sees,
  start,
  write,
} from "./bench";

it("[REQ-3.d] without a connection an edit says the save failed and keeps what was typed", async () => {
  const falcon = position(1, "Falcon");
  const server = benchServer({ positions: [falcon] });
  await start(`#/positions/${falcon.id}/edit`);
  await write(TITLE, "Lead developer");
  server.lost = () => true;
  window.dispatchEvent(new Event("offline"));
  try {
    await press(SAVE);
    await sees(SAVE_FAILED);
    expect((await field(TITLE)).value).toBe("Lead developer");
    expect(server.positions[0]?.title).toBe("Java developer");
    expect(screen.queryByText(/position saved/i)).toBeNull();
  } finally {
    window.dispatchEvent(new Event("online"));
  }
}, 60000);
