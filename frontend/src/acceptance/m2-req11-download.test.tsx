import { it } from "vitest";
import { benchServer, position, press, sees, start } from "./bench";

it("[REQ-11.d] without a connection the page says the download failed", async () => {
  const server = benchServer({ role: "DELIVERY_MANAGER", positions: [position(1, "Falcon")] });
  await start("#/positions");
  await sees(/Falcon/);
  server.lost = (call) => call.path === "/api/positions/csv";
  await press(/download csv/i);
  await sees(/download(ing)?( has)? failed/i);
}, 60000);
