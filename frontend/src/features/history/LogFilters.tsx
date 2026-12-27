import { useQuery } from "@tanstack/react-query";
import type { FormEvent } from "react";
import { get } from "../../api/client";
import type { Member } from "../../api/types";
import { Button } from "../../components/Button";
import { Field } from "../../components/Field";

/** The chosen filters. The days are the viewer's own, as "2026-03-10"; "" filters nothing. */
export interface Filters {
  from: string;
  to: string;
  who: string;
  kind: string;
}

export const NO_FILTERS: Filters = { from: "", to: "", who: "", kind: "" };

const LAST_DAY = "9999-12-31";

/** Why the chosen days can't be used, or null when they can. */
export function datesProblem({ from, to }: Filters): string | null {
  // A date field also takes longer years, which Date can't read as written here.
  if ([from, to].some((day) => day.length > LAST_DAY.length)) return "a year has at most four digits";
  return from !== "" && to !== "" && from > to ? "the from date is after the to date" : null;
}

/** The start of a day where the viewer is, as a moment in UTC. */
function startOfDay(day: string, daysLater = 0): string {
  const start = new Date(`${day}T00:00:00`);
  start.setDate(start.getDate() + daysLater);
  return start.toISOString();
}

/** What the server is asked: from the start of the first day to the end of the last. */
export function query({ from, to, who, kind }: Filters): URLSearchParams {
  const asked = new URLSearchParams();
  if (from) asked.set("from", startOfDay(from));
  if (to) asked.set("before", startOfDay(to, 1));
  if (who) asked.set("who", who);
  if (kind) asked.set("kind", kind);
  return asked;
}

export function LogFilters({ onApply }: { onApply: (filters: Filters) => void }) {
  const team = useQuery({
    queryKey: ["team"],
    queryFn: () => get<Member[]>("/api/team"),
    networkMode: "always",
  });
  const members = team.data ?? [];
  // The email tells two people with one name apart.
  const label = (member: Member) =>
    members.some((other) => other.id !== member.id && other.name === member.name)
      ? `${member.name} (${member.email})`
      : member.name;

  function apply(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const value = (name: keyof Filters) => String(form.get(name) ?? "");
    onApply({ from: value("from"), to: value("to"), who: value("who"), kind: value("kind") });
  }

  return (
    <form
      onSubmit={apply}
      noValidate
      className="grid grid-cols-1 items-end gap-3 rounded border border-line bg-white p-3 sm:grid-cols-2 lg:grid-cols-5"
    >
      <Field label="From date" name="from" type="date" max={LAST_DAY} />
      <Field label="To date" name="to" type="date" max={LAST_DAY} />
      <div className="space-y-1">
        <label htmlFor="who" className="block font-medium">
          Changed by
        </label>
        <select id="who" name="who">
          <option value="">Anyone</option>
          <option value="system">System</option>
          {members.map((member) => (
            <option key={member.id} value={member.id}>
              {label(member)}
            </option>
          ))}
        </select>
      </div>
      <div className="space-y-1">
        <label htmlFor="kind" className="block font-medium">
          Kind of record
        </label>
        <select id="kind" name="kind">
          <option value="">Any kind</option>
          <option>Position</option>
          <option>Skill</option>
          <option>User</option>
        </select>
      </div>
      <Button type="submit">Apply filters</Button>
      {team.error && (
        <p className="text-danger sm:col-span-2 lg:col-span-5">
          Loading the people for “Changed by” failed. {team.error.message}
        </p>
      )}
    </form>
  );
}
