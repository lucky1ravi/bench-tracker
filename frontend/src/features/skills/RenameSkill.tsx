import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState, type FormEvent } from "react";
import { ApiError, patch } from "../../api/client";
import type { Skill } from "../../api/types";
import { Button } from "../../components/Button";
import { Field } from "../../components/Field";
import { problem } from "./problem";

interface Props {
  skill: Skill;
  /** Gets the list anew and gives this skill from it, or nothing when that failed. */
  reload: () => Promise<Skill | undefined>;
  onRenamed: (skill: Skill) => void;
  onCancel: () => void;
}

export function RenameSkill({ skill, reload, onRenamed, onCancel }: Props) {
  const queries = useQueryClient();
  // Taken when the form opens. A reload in the background must not change it, or this rename
  // would overwrite one that the person has not seen.
  const [oldName, setOldName] = useState(skill.name);
  const [name, setName] = useState(skill.name);
  const [loaded, setLoaded] = useState(false);
  const rename = useMutation({
    mutationFn: () =>
      patch<Skill>(`/api/skills/${encodeURIComponent(skill.id)}`, { name, oldName }),
    onSuccess: async (renamed) => {
      await Promise.all([
        queries.invalidateQueries({ queryKey: ["skills"] }),
        // Positions show the names of their skills.
        queries.invalidateQueries({ queryKey: ["positions"] }),
      ]);
      onRenamed(renamed);
    },
  });
  const overtaken = rename.error instanceof ApiError && rename.error.code === "SKILL_CHANGED";
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setLoaded(false);
    rename.mutate();
  };
  const load = async () => {
    const fresh = await reload();
    if (!fresh) return;
    setOldName(fresh.name);
    setName(fresh.name);
    setLoaded(true);
    rename.reset();
  };
  return (
    <form onSubmit={submit} className="space-y-2">
      {overtaken && (
        <div role="alert" className="space-y-2">
          <p className="text-danger">Someone else renamed this skill. Nothing was saved.</p>
          <button type="button" className="underline" onClick={() => void load()}>
            Load the new name
          </button>
        </div>
      )}
      {loaded && (
        <p role="status">This is the new name. Change it and save again if you still want to.</p>
      )}
      <div className="flex flex-wrap items-end gap-3">
        <div className="min-w-0 flex-1 basis-60">
          <Field
            label="New name"
            autoComplete="off"
            autoFocus
            value={name}
            onChange={(event) => setName(event.target.value)}
          />
        </div>
        <Button type="submit" disabled={rename.isPending}>
          Save name
        </Button>
        <button type="button" className="py-2 underline" onClick={onCancel}>
          Cancel
        </button>
      </div>
      <p className="text-sm text-soft [overflow-wrap:anywhere]">Now called: {skill.name}</p>
      {rename.error && !overtaken && (
        <p role="alert" className="text-danger [overflow-wrap:anywhere]">
          {problem(rename.error)}
        </p>
      )}
    </form>
  );
}
