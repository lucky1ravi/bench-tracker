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
  await addPositions(call, long);
}

/** The id of the position with the longest values, so that its page can be photographed. */
const LONGEST = "00000000-0000-4000-8000-000000000001";

async function addPositions(call, long) {
  const names = ["Java", "AWS", "React", "Kotlin", "Python", "Postgres", "Selenium", "Terraform",
    "Spring Boot", long("Kubernetes", 50)];
  const skillIds = [];
  for (const name of names) {
    skillIds.push((await call("POST", "/api/skills", { name })).id);
  }
  for (const [id, codeName, title, skills, location, status, dateOpened] of [
    [crypto.randomUUID(), "Falcon", "Java developer", skillIds.slice(0, 2), "Pune", "OPEN", "2026-11-01"],
    [crypto.randomUUID(), "Monsoon", "Frontend developer", [skillIds[2]], "Hyderabad", "ON_HOLD", "2026-10-12"],
    [LONGEST, long("Venkatanarasimha", 60), long("Subramanyeswara", 100), skillIds,
      long("Visakhapatnam", 100), "CANCELLED", "2026-09-30"],
  ]) {
    await call("POST", "/api/positions", {
      id,
      codeName,
      title,
      skillIds: skills,
      location,
      status,
      dateOpened,
    });
  }
}

/** Screens that the menu doesn't lead to, such as one record's own page: [address, name]. */
export const moreScreens = [
  ["#/team/add", "Add user"],
  ["#/positions/add", "Add position"],
  [`#/positions/${LONGEST}`, "One position"],
];
