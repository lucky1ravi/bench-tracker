import { expect, it } from "vitest";
import { SAVE, SAVE_FAILED, TITLE, benchServer, field, position, press, sees, start, write } from "../bench";

it("[REQ-17.d] an answer that is not JSON is shown as a failed save", async () => {
  const falcon = position(1, "Falcon");
  const server = benchServer({ positions: [falcon] });
  server.instead = (call) =>
    call.method === "PUT"
      ? new Response("<html><body>Error</body></html>", { status: 500 })
      : undefined;
  await start(`#/positions/${falcon.id}/edit`);
  await write(TITLE, "Lead developer");
  await press(SAVE);
  await sees(SAVE_FAILED);
  expect((await field(TITLE)).value).toBe("Lead developer");
}, 60000);
