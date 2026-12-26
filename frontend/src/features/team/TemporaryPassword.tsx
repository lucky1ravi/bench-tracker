import { useMutation } from "@tanstack/react-query";
import type { FormEvent } from "react";
import { post } from "../../api/client";
import type { Member } from "../../api/types";
import { Button } from "../../components/Button";
import { Field } from "../../components/Field";

/** For a forgotten password. */
export function TemporaryPassword({ member, own }: { member: Member; own: boolean }) {
  const save = useMutation({
    mutationFn: ({ password }: { password: string; form: HTMLFormElement }) =>
      post(`/api/team/${member.id}/temporary-password`, { temporaryPassword: password }),
    onSuccess: (_, { form }) => form.reset(),
    // Offline, say that saving failed instead of waiting.
    networkMode: "always",
  });
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const form = event.currentTarget;
    save.mutate({ password: String(new FormData(form).get("temporaryPassword")), form });
  };
  return (
    <section className="space-y-4">
      <h2 className="text-lg font-semibold">Temporary password</h2>
      {own ? (
        <p>You cannot set a temporary password for your own account. Another admin does it.</p>
      ) : (
        <form onSubmit={submit} className="space-y-4">
          <Field
            label="New temporary password"
            name="temporaryPassword"
            type="password"
            autoComplete="new-password"
            minLength={12}
            hint="At least 12 characters. It signs the person out, and they must replace it at the next sign-in. A locked account stays locked until its 15 minutes end."
            required
          />
          <Button type="submit" disabled={save.isPending}>
            Set temporary password
          </Button>
        </form>
      )}
      {save.error && (
        <p role="alert" className="text-danger">
          Could not save. {save.error.message}
        </p>
      )}
      {save.isSuccess && (
        <p role="status" className="[overflow-wrap:anywhere]">
          Temporary password set. {member.name} was signed out and must replace it at the next
          sign-in.
        </p>
      )}
    </section>
  );
}
