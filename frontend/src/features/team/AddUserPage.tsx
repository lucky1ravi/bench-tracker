import { useMutation, useQueryClient } from "@tanstack/react-query";
import type { FormEvent } from "react";
import { Link, useNavigate } from "react-router-dom";
import { post } from "../../api/client";
import { Button } from "../../components/Button";
import { Field } from "../../components/Field";
import { ROLE_NAMES } from "./roles";

export function AddUserPage() {
  const queries = useQueryClient();
  const navigate = useNavigate();
  const add = useMutation({
    mutationFn: (user: Record<string, FormDataEntryValue>) => post("/api/team", user),
    onSuccess: async (_, user) => {
      await queries.invalidateQueries({ queryKey: ["team"] });
      await navigate("/team", { state: { added: user.name } });
    },
  });
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    add.mutate(Object.fromEntries(new FormData(event.currentTarget)));
  };
  return (
    <div className="max-w-xl space-y-4">
      <h1 className="text-2xl font-semibold">Add user</h1>
      {add.error && (
        <p role="alert" className="text-danger">
          Could not save. {add.error.message}
        </p>
      )}
      <form onSubmit={submit} className="space-y-4">
        <Field label="Name" name="name" maxLength={100} required />
        <Field label="Work email" name="email" type="email" maxLength={254} autoComplete="off" required />
        <label className="block space-y-1 font-medium">
          Role
          <select name="role" defaultValue="" required>
            <option value="" disabled>
              Choose a role
            </option>
            {(["RECRUITER", "DELIVERY_MANAGER", "ADMIN"] as const).map((role) => (
              <option key={role} value={role}>
                {ROLE_NAMES[role]}
              </option>
            ))}
          </select>
        </label>
        <Field
          label="Temporary password"
          name="temporaryPassword"
          type="password"
          autoComplete="new-password"
          minLength={12}
          hint="At least 12 characters. Give it to the person yourself: no email is sent. They must replace it when they first sign in."
          required
        />
        <div className="flex flex-wrap items-center gap-4">
          <Button type="submit" disabled={add.isPending}>
            Save user
          </Button>
          <Link to="/team" className="underline">
            Cancel
          </Link>
        </div>
      </form>
    </div>
  );
}
