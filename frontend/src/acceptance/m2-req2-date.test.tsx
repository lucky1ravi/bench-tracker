import { waitFor } from "@testing-library/react";
import { expect, it } from "vitest";
import { WAIT } from "./app";
import { DATE, benchServer, field, start } from "./bench";

it("[REQ-2.a] a new position shows India's date from the server, not the device's", async () => {
  // A day that the machine running the test can't be on.
  benchServer({ today: "2019-12-27" });
  await start("#/positions/add");
  const date = await field(DATE);
  await waitFor(() => expect(date.value).toBe("2019-12-27"), WAIT);
}, 30000);
