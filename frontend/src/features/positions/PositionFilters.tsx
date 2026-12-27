import { useQuery } from "@tanstack/react-query";
import { get } from "../../api/client";
import type { PositionStatus, Skill } from "../../api/types";
import type { View } from "./view";
import { STATUS_NAMES } from "./words";

interface Props {
  view: View;
  onChange: (changed: Partial<View>) => void;
}

export function PositionFilters({ view, onChange }: Props) {
  // No repeats: a failure is said at once.
  const skills = useQuery({
    queryKey: ["skills"],
    queryFn: () => get<Skill[]>("/api/skills"),
    retry: false,
  });
  const locations = useQuery({
    queryKey: ["positions", "locations"],
    queryFn: () => get<string[]>("/api/positions/locations"),
    retry: false,
  });
  // The chosen location stays in sight while the list loads, or when its spelling has changed.
  const places = locations.data ?? [];
  const offered = view.location && !places.includes(view.location) ? [...places, view.location] : places;
  return (
    <div className="grid grid-cols-1 gap-3 rounded border border-line bg-white p-3 sm:grid-cols-3">
      <div className="space-y-1">
        <label htmlFor="status" className="block font-medium">
          Status
        </label>
        <select
          id="status"
          value={view.status}
          onChange={(event) => onChange({ status: event.target.value as PositionStatus | "" })}
        >
          <option value="">All statuses</option>
          {Object.entries(STATUS_NAMES).map(([status, name]) => (
            <option key={status} value={status}>
              {name}
            </option>
          ))}
        </select>
      </div>
      <div className="space-y-1">
        <label htmlFor="skill" className="block font-medium">
          Skill
        </label>
        <select
          id="skill"
          value={view.skill}
          onChange={(event) => onChange({ skill: event.target.value })}
        >
          <option value="">All skills</option>
          {skills.data?.map((skill) => (
            <option key={skill.id} value={skill.id}>
              {skill.name}
            </option>
          ))}
        </select>
      </div>
      <div className="space-y-1">
        <label htmlFor="location" className="block font-medium">
          Location
        </label>
        <select
          id="location"
          value={view.location}
          onChange={(event) => onChange({ location: event.target.value })}
        >
          <option value="">All locations</option>
          {offered.map((location) => (
            <option key={location} value={location}>
              {location}
            </option>
          ))}
        </select>
      </div>
      {locations.error && (
        <div role="alert" className="space-y-2 sm:col-span-3">
          <p className="text-danger">Could not load the locations. {locations.error.message}</p>
          <button type="button" className="underline" onClick={() => void locations.refetch()}>
            Try again
          </button>
        </div>
      )}
      {skills.error && (
        <div role="alert" className="space-y-2 sm:col-span-3">
          <p className="text-danger">Could not load the skills. {skills.error.message}</p>
          <button type="button" className="underline" onClick={() => void skills.refetch()}>
            Try again
          </button>
        </div>
      )}
    </div>
  );
}
