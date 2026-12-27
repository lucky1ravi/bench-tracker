import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState, type FormEvent } from "react";
import { Link, useNavigate } from "react-router-dom";
import { ApiError, get, post } from "../../api/client";
import type { Position, PositionStatus, Skill } from "../../api/types";
import { Button } from "../../components/Button";
import { Field } from "../../components/Field";
import { SkillPicker } from "./SkillPicker";
import { day, STATUS_NAMES } from "./words";

/** The server holds the rules, so the form checks and cuts nothing: it shows what was refused. */
export function AddPositionPage() {
  const queries = useQueryClient();
  const navigate = useNavigate();
  // One id for this form, so that saving twice adds one position.
  const [id] = useState(() => crypto.randomUUID());
  const [codeName, setCodeName] = useState("");
  const [title, setTitle] = useState("");
  const [skills, setSkills] = useState<Skill[]>([]);
  const [location, setLocation] = useState("");
  const [status, setStatus] = useState<PositionStatus>("OPEN");
  // Undefined until the person changes it: until then it is today.
  const [chosenDate, setChosenDate] = useState<string>();
  const [addingSkill, setAddingSkill] = useState(false);
  // Asked anew for each form, and not again while it is open.
  const today = useQuery({
    queryKey: ["today"],
    queryFn: () => get<{ date: string }>("/api/positions/today"),
    retry: false,
    gcTime: 0,
    staleTime: Infinity,
    refetchOnMount: "always",
  });
  const dateOpened = chosenDate ?? today.data?.date ?? "";
  const save = useMutation({
    mutationFn: () =>
      post<Position>("/api/positions", {
        id,
        codeName,
        title,
        skillIds: skills.map((skill) => skill.id),
        location,
        status,
        dateOpened,
      }),
    onSuccess: async (position) => {
      queries.setQueryData(["positions", position.id], position);
      await navigate(`/positions/${position.id}`, { state: { saved: true } });
    },
    // The reasons are shown above the form, and Save is below it: on a phone they are off screen.
    onError: () => window.scrollTo(0, 0),
  });
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    save.mutate();
  };
  return (
    <div className="max-w-xl space-y-4">
      <h1 className="text-2xl font-semibold">Add position</h1>
      {save.error && <Refusal error={save.error} id={id} />}
      <form
        noValidate
        onSubmit={submit}
        className="space-y-4 rounded border border-line bg-white p-4"
      >
        <Field
          label="Code name"
          hint="At most 60 characters"
          autoComplete="off"
          value={codeName}
          onChange={(event) => setCodeName(event.target.value)}
        />
        <Field
          label="Title"
          hint="At most 100 characters"
          autoComplete="off"
          value={title}
          onChange={(event) => setTitle(event.target.value)}
        />
        <SkillPicker
          chosen={skills}
          onChange={setSkills}
          saving={save.isPending}
          onAdding={setAddingSkill}
        />
        <Field
          label="Location"
          hint="At most 100 characters"
          autoComplete="off"
          value={location}
          onChange={(event) => setLocation(event.target.value)}
        />
        <label className="block space-y-1 font-medium">
          Status
          <select
            value={status}
            onChange={(event) => setStatus(event.target.value as PositionStatus)}
          >
            {Object.entries(STATUS_NAMES).map(([value, name]) => (
              <option key={value} value={value}>
                {name}
              </option>
            ))}
          </select>
        </label>
        <Field
          label="Date opened"
          type="date"
          hint={
            today.data && `Today in India is ${day(today.data.date)}. It can't be later.`
          }
          value={dateOpened}
          onChange={(event) => setChosenDate(event.target.value)}
        />
        {today.error && (
          <p role="alert" className="text-danger">
            Could not load today&apos;s date. {today.error.message}
          </p>
        )}
        <div className="flex flex-wrap items-center gap-4">
          <Button type="submit" disabled={save.isPending || addingSkill}>
            Save
          </Button>
          <button
            type="button"
            className="rounded border border-brand bg-white px-4 py-2 font-medium text-brand"
            onClick={() => void navigate("/positions")}
          >
            Cancel
          </button>
        </div>
      </form>
    </div>
  );
}

/** Why nothing, or perhaps nothing, was saved. */
function Refusal({ error, id }: { error: Error; id: string }) {
  const refused = error instanceof ApiError ? error : undefined;
  const added = refused?.code === "POSITION_ADDED";
  let lines: string[];
  if (refused?.status === 400) {
    lines = refused.errors.length ? refused.errors : [refused.message];
  } else if (added) {
    lines = [refused.message];
  } else {
    lines = [refused ? `Save failed. ${refused.message}` : "Save failed. Try again."];
  }
  return (
    <div role="alert" className="space-y-1 text-danger [overflow-wrap:anywhere]">
      {refused?.status === 400 && <p className="font-semibold">Not saved.</p>}
      <ul>
        {lines.map((line) => (
          <li key={line}>{line}</li>
        ))}
      </ul>
      {added && (
        <Link to={`/positions/${id}`} className="underline">
          Open the saved position
        </Link>
      )}
    </div>
  );
}
