import { waitFor } from "@testing-library/react";
import { expect, it } from "vitest";
import { EVERYONE, expectListed, openUsers, search, teamServer, text } from "./users";

it("[REQ-2.a] a search that matches nobody says No users match", async () => {
  teamServer();
  await openUsers();
  expect(text()).not.toContain("No users match");
  await search("zzz");
  await expectListed([]);
  await waitFor(() => expect(text()).toContain("No users match"));
}, 30000);

it("[REQ-2.b] emptying the box takes the message away and lists everyone", async () => {
  teamServer();
  await openUsers();
  await search("zzz");
  await waitFor(() => expect(text()).toContain("No users match"));
  await search("");
  await expectListed(EVERYONE);
  expect(text()).not.toContain("No users match");
}, 30000);
