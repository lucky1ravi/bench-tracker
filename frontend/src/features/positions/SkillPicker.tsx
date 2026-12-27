import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useId, useState, type KeyboardEvent } from "react";
import { get, post } from "../../api/client";
import type { Skill } from "../../api/types";
import { Button } from "../../components/Button";
import { problem } from "../skills/problem";

interface Props {
  chosen: Skill[];
  onChange: (change: (chosen: Skill[]) => Skill[]) => void;
  /** While the position is being saved, no skill is added. */
  saving: boolean;
  onAdding: (adding: boolean) => void;
}

const byName = (a: Skill, b: Skill) => a.name.toLowerCase().localeCompare(b.name.toLowerCase());

/** The skills of one position: picked from the shared list, or added to it here and now. */
export function SkillPicker({ chosen, onChange, saving, onAdding }: Props) {
  const queries = useQueryClient();
  const id = useId();
  const [typed, setTyped] = useState("");
  const skills = useQuery({
    queryKey: ["skills"],
    queryFn: () => get<Skill[]>("/api/skills"),
    retry: false,
  });
  const choose = (skill: Skill) => onChange((before) => [...before, skill].sort(byName));
  const add = useMutation({
    mutationFn: (name: string) => post<Skill>("/api/skills", { name }),
    onMutate: () => onAdding(true),
    onSuccess: async (skill, name) => {
      choose(skill);
      setTyped((now) => (now === name ? "" : now));
      // A list still on its way was asked for before this skill, so it must not be used.
      await queries.cancelQueries({ queryKey: ["skills"] });
      // So that it is offered again if it is taken off before the list is loaded anew.
      queries.setQueryData<Skill[]>(["skills"], (list) => list && [...list, skill].sort(byName));
      void queries.invalidateQueries({ queryKey: ["skills"] });
    },
    onSettled: () => onAdding(false),
  });
  const off = saving || add.isPending;
  const enter = (event: KeyboardEvent<HTMLInputElement>) => {
    if (event.key !== "Enter") return;
    // Enter here adds the skill. It must not save the position.
    event.preventDefault();
    if (!off && !event.nativeEvent.isComposing) add.mutate(typed);
  };
  const offered = skills.data?.filter((skill) => !chosen.some((one) => one.id === skill.id)) ?? [];
  return (
    <>
      <div className="space-y-2">
        <label htmlFor={`${id}-pick`} className="block font-medium">
          Required skills
        </label>
        {chosen.length > 0 && (
          <div className="flex flex-wrap gap-2">
            {chosen.map((skill) => (
              <button
                key={skill.id}
                type="button"
                className="rounded border border-line bg-white px-3 py-1 text-left [overflow-wrap:anywhere]"
                onClick={() => onChange((before) => before.filter((one) => one.id !== skill.id))}
              >
                Remove {skill.name} ✕
              </button>
            ))}
          </div>
        )}
        <select
          id={`${id}-pick`}
          aria-describedby={`${id}-limit`}
          value=""
          onChange={(event) => {
            const skill = offered.find((one) => one.id === event.target.value);
            if (skill) choose(skill);
          }}
        >
          <option value="">Choose a skill</option>
          {offered.map((skill) => (
            <option key={skill.id} value={skill.id}>
              {skill.name}
            </option>
          ))}
        </select>
        <p id={`${id}-limit`} className="text-sm text-soft">
          1 to 10 skills
        </p>
        {skills.error && (
          <div role="alert" className="space-y-1">
            <p className="text-danger">Could not load the skills. {skills.error.message}</p>
            <button type="button" className="underline" onClick={() => void skills.refetch()}>
              Try again
            </button>
          </div>
        )}
      </div>
      <div className="space-y-1">
        <label htmlFor={`${id}-new`} className="block font-medium">
          New skill
        </label>
        <div className="flex flex-wrap items-center gap-3">
          <div className="min-w-0 flex-1 basis-60">
            <input
              id={`${id}-new`}
              aria-describedby={`${id}-new-hint`}
              autoComplete="off"
              value={typed}
              onChange={(event) => setTyped(event.target.value)}
              onKeyDown={enter}
            />
          </div>
          <Button type="button" disabled={off} onClick={() => add.mutate(typed)}>
            Add skill
          </Button>
        </div>
        <p id={`${id}-new-hint`} className="text-sm text-soft">
          Not in the list? It is added to the shared list at once.
        </p>
        {add.error && (
          <p role="alert" className="text-danger [overflow-wrap:anywhere]">
            {problem(add.error)}
          </p>
        )}
      </div>
    </>
  );
}
