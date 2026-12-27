import { waitFor } from "@testing-library/react";
import { expect, it } from "vitest";
import { WAIT } from "../app";
import { benchServer, changes, pick, position, press, sees, start, text } from "../bench";

it("[REQ-11.a] the download asks for the filters that are picked", async () => {
  const server = benchServer({
    role: "DELIVERY_MANAGER",
    positions: [position(1, "Falcon"), position(2, "Teak", { status: "CANCELLED" })],
  });
  await start("#/positions");
  await sees(/Teak/);
  await pick(/^status/i, "open");
  await pick(/^location/i, "Pune");
  await waitFor(() => expect(text()).not.toContain("Teak"), WAIT);
  await press(/download csv/i);
  await waitFor(() => {
    const asked = changes(server, "GET", /^\/api\/positions\/csv$/).at(-1);
    expect(asked?.query.get("status")).toBe("OPEN");
    expect(asked?.query.get("location")?.toLowerCase()).toBe("pune");
  }, WAIT);
}, 60000);
