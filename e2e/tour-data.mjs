/**
 * Made-up records for the pictures of the screens, so that lists aren't empty. When you add
 * a screen, add two or three records for it here, through the app's own API. Never use real
 * people or real data: the pictures are kept with the change.
 */
export async function addRecords(call) {
  // The longest name and email there can be, without a space, to check the pages at 360 px.
  const long = (word, length) => word.repeat(length).slice(0, length);
  const longName = long("Venkatanarasimha", 100);
  const longEmail = `${long("venkata", 64)}@${[63, 63, 49].map((n) => long("rao", n)).join(".")}.example.com`;
  for (const [name, email, role] of [
    ["Asha Rao", "asha@example.com", "RECRUITER"],
    ["Tom Becker", "tom.becker@example.com", "DELIVERY_MANAGER"],
    [longName, longEmail, "RECRUITER"],
  ]) {
    await call("POST", "/api/team", {
      name,
      email,
      temporaryPassword: "temporary words 1",
      role,
    });
  }
}

/** Screens that the menu doesn't lead to, such as one record's own page: [address, name]. */
export const moreScreens = [["#/team/add", "Add user"]];
