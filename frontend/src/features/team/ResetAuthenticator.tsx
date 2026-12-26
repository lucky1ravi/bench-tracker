import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { post } from "../../api/client";
import type { Member } from "../../api/types";
import { Button } from "../../components/Button";

/** For a lost phone. Asks first, because the person is signed out at once. */
export function ResetAuthenticator({ member, own }: { member: Member; own: boolean }) {
  const queries = useQueryClient();
  const [asking, setAsking] = useState(false);
  const reset = useMutation({
    mutationFn: () => post(`/api/team/${member.id}/reset-authenticator`),
    onSuccess: () => queries.invalidateQueries({ queryKey: ["team"] }),
    // Offline, say that saving failed instead of waiting.
    networkMode: "always",
  });
  const title = `Reset the sign-in for ${member.name}?`;
  const confirm = () => {
    setAsking(false);
    reset.mutate();
  };
  return (
    <section className="space-y-4">
      <h2 className="text-lg font-semibold">Lost phone</h2>
      {own && <p>You cannot reset your own authenticator. Another admin does it.</p>}
      {!own && member.authenticatorSetUp && (
        <>
          <p>Resetting removes their authenticator and recovery codes.</p>
          <Button onClick={() => setAsking(true)} disabled={reset.isPending}>
            Reset authenticator
          </Button>
        </>
      )}
      {!own && !member.authenticatorSetUp && (
        <p>No authenticator is set up. This person sets one up at the next sign-in.</p>
      )}
      {asking && (
        <dialog
          ref={(dialog) => {
            if (dialog && !dialog.open) {
              dialog.showModal();
            }
          }}
          aria-label={title}
          onClose={() => setAsking(false)}
          className="m-auto w-[min(28rem,calc(100%-2rem))] space-y-4 rounded border border-line p-4 [overflow-wrap:anywhere] backdrop:bg-black/50"
        >
          <h2 className="text-lg font-semibold">{title}</h2>
          <p>
            Their authenticator and old recovery codes stop working and they are signed out. Their
            password stays. They set up a new authenticator at the next sign-in.
          </p>
          <div className="flex flex-wrap items-center gap-4">
            <Button onClick={confirm}>Yes, reset</Button>
            <button type="button" className="underline" autoFocus onClick={() => setAsking(false)}>
              Cancel
            </button>
          </div>
        </dialog>
      )}
      {reset.error && (
        <p role="alert" className="text-danger">
          Could not save. {reset.error.message}
        </p>
      )}
      {reset.isSuccess && (
        <p role="status" className="[overflow-wrap:anywhere]">
          The sign-in for {member.name} was reset and they were signed out.
        </p>
      )}
    </section>
  );
}
