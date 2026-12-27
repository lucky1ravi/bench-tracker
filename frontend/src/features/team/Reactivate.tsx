import { useMutation, useQueryClient } from "@tanstack/react-query";
import { post } from "../../api/client";
import type { Member } from "../../api/types";
import { Button } from "../../components/Button";
import { Problem } from "../../components/Problem";

/** Stays on the page for an active user too, so that the message of success stays. */
export function Reactivate({ member }: { member: Member }) {
  const queries = useQueryClient();
  const reactivate = useMutation({
    mutationFn: () => post(`/api/team/${member.id}/reactivate`),
    onSuccess: () => queries.invalidateQueries({ queryKey: ["team"] }),
    // Offline, say that saving failed instead of waiting.
    networkMode: "always",
  });
  if (member.active && !reactivate.isSuccess) {
    return null;
  }
  return (
    <section className="space-y-4">
      <h2 className="text-lg font-semibold">Access</h2>
      {!member.active && (
        <>
          <p>They can be reactivated with the same role, password and authenticator.</p>
          <Button onClick={() => reactivate.mutate()} disabled={reactivate.isPending}>
            Reactivate user
          </Button>
        </>
      )}
      <Problem error={reactivate.error} />
      {reactivate.isSuccess && member.active && (
        <p role="status" className="[overflow-wrap:anywhere]">
          {member.name} is active again and can sign in as before.
        </p>
      )}
    </section>
  );
}
