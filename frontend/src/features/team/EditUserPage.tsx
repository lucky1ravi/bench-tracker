import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState, type FormEvent } from "react";
import { Link, useParams } from "react-router-dom";
import { get, patch } from "../../api/client";
import type { Member } from "../../api/types";
import { Button } from "../../components/Button";
import { Field } from "../../components/Field";
import { Problem } from "../../components/Problem";
import { Reactivate } from "./Reactivate";
import { ResetAuthenticator } from "./ResetAuthenticator";
import { ROLE_NAMES } from "./roles";
import { TemporaryPassword } from "./TemporaryPassword";

type Details = Pick<Member, "name" | "email" | "role">;

function DetailsForm({ member }: { member: Member }) {
  const queries = useQueryClient();
  // What the form was filled with. Only what differs from it is sent, so that an old
  // form doesn't undo a newer change by someone else.
  const [start, setStart] = useState<Details>(member);
  const [message, setMessage] = useState("");
  const save = useMutation({
    mutationFn: ({ changes }: { changes: Partial<Details>; next: Details }) =>
      patch(`/api/team/${member.id}`, changes),
    onSuccess: async (_, { changes, next }) => {
      setStart(next);
      setMessage(
        changes.email || changes.role
          ? `Saved. ${next.name} was signed out. No message was sent.`
          : "Saved.",
      );
      // Also who is signed in: the admin may have changed their own account.
      await Promise.all([
        queries.invalidateQueries({ queryKey: ["team"] }),
        queries.invalidateQueries({ queryKey: ["me"] }),
      ]);
    },
  });
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const form = new FormData(event.currentTarget);
    const next: Details = {
      name: String(form.get("name")).trim(),
      email: String(form.get("email")).trim().toLowerCase(),
      role: String(form.get("role")) as Member["role"],
    };
    const changes: Partial<Details> = Object.fromEntries(
      Object.entries(next).filter(([key, value]) => value !== start[key as keyof Details]),
    );
    save.reset();
    if (Object.keys(changes).length === 0) {
      setMessage("There was nothing to change.");
      return;
    }
    setMessage("");
    save.mutate({ changes, next });
  };
  return (
    <section className="space-y-4">
      <h2 className="text-lg font-semibold">Details</h2>
      <form onSubmit={submit} className="space-y-4">
        <Field label="Name" name="name" defaultValue={member.name} maxLength={100} required />
        <Field
          label="Work email"
          name="email"
          type="email"
          defaultValue={member.email}
          maxLength={254}
          autoComplete="off"
          required
        />
        <label className="block space-y-1 font-medium">
          Role
          <select name="role" defaultValue={member.role}>
            {/* MEMBER is from the starter: shown where a user has it, never offered. */}
            {member.role === "MEMBER" && <option value="MEMBER">{ROLE_NAMES.MEMBER}</option>}
            {(["RECRUITER", "DELIVERY_MANAGER", "ADMIN"] as const).map((role) => (
              <option key={role} value={role}>
                {ROLE_NAMES[role]}
              </option>
            ))}
          </select>
        </label>
        <p className="text-sm text-soft">
          Changing the email or role signs this person out at once. Nobody is sent a message.
        </p>
        <Button type="submit" disabled={save.isPending}>
          Save changes
        </Button>
      </form>
      <Problem error={save.error} />
      {message && (
        <p role="status" className="[overflow-wrap:anywhere]">
          {message}
        </p>
      )}
    </section>
  );
}

export function EditUserPage({ myEmail }: { myEmail: string }) {
  const { id } = useParams();
  const team = useQuery({ queryKey: ["team"], queryFn: () => get<Member[]>("/api/team") });
  const member = team.data?.find((one) => one.id === id);
  const lastAdmin =
    member?.role === "ADMIN" &&
    member.active &&
    team.data?.filter((one) => one.role === "ADMIN" && one.active).length === 1;
  return (
    <div className="max-w-xl space-y-4">
      <Link to="/team" className="underline">
        Back to all users
      </Link>
      {team.isPending && <p>Loading…</p>}
      {team.error && (
        <div role="alert" className="space-y-2">
          <p className="text-danger">Could not load the user. {team.error.message}</p>
          <button type="button" className="underline" onClick={() => void team.refetch()}>
            Try again
          </button>
        </div>
      )}
      {team.data && !member && <p role="alert">There is no such user.</p>}
      {member && (
        <>
          <h1 className="text-2xl font-semibold [overflow-wrap:anywhere]">{member.name}</h1>
          <p>
            {member.active ? "Active" : "Deactivated"}
            {member.email === myEmail && ". This is your account."}
          </p>
          {lastAdmin && (
            <p className="rounded border border-line bg-white p-3">
              This is the only active admin. Their role cannot change and they cannot be
              deactivated until there is another active admin.
            </p>
          )}
          <DetailsForm key={member.id} member={member} />
          <TemporaryPassword
            key={`password-${member.id}`}
            member={member}
            own={member.email === myEmail}
          />
          <ResetAuthenticator
            key={`phone-${member.id}`}
            member={member}
            own={member.email === myEmail}
          />
          <Reactivate key={`access-${member.id}`} member={member} />
        </>
      )}
    </div>
  );
}
