import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState, type FormEvent } from "react";
import { ApiError, post } from "../../api/client";
import type { Skill } from "../../api/types";
import { Button } from "../../components/Button";
import { Field } from "../../components/Field";

/** A refusal says what to change. Anything else means that nobody knows it was saved. */
function problem(error: Error): string {
  if (!(error instanceof ApiError)) return "Save failed. Try again.";
  return error.status === 400 || error.status === 409 ? error.message : `Save failed. ${error.message}`;
}

export function AddSkill() {
  const queries = useQueryClient();
  const [name, setName] = useState("");
  const add = useMutation({
    mutationFn: (typed: string) => post<Skill>("/api/skills", { name: typed }),
    onSuccess: async () => {
      setName("");
      await queries.invalidateQueries({ queryKey: ["skills"] });
    },
  });
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    add.mutate(name);
  };
  return (
    <form onSubmit={submit} className="space-y-2 rounded border border-line bg-white p-3">
      <div className="flex flex-wrap items-start gap-3">
        <div className="min-w-0 flex-1 basis-60">
          <Field
            label="New skill"
            hint="At most 50 characters"
            autoComplete="off"
            value={name}
            onChange={(event) => setName(event.target.value)}
          />
        </div>
        <div className="sm:pt-7">
          <Button type="submit" disabled={add.isPending}>
            Add skill
          </Button>
        </div>
      </div>
      {add.error && (
        <p role="alert" className="text-danger [overflow-wrap:anywhere]">
          {problem(add.error)}
        </p>
      )}
      {add.data && (
        <p role="status" className="[overflow-wrap:anywhere]">
          {add.data.name} is added.
        </p>
      )}
    </form>
  );
}
