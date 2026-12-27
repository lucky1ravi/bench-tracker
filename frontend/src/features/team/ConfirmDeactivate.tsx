import { useMutation, useQueryClient } from "@tanstack/react-query";
import { useId } from "react";
import { post } from "../../api/client";
import type { Member } from "../../api/types";
import { Button } from "../../components/Button";

interface Props {
  member: Member;
  onClose: () => void;
}

/** Asks first, because the person is signed out at once. Stays open if saving fails. */
export function ConfirmDeactivate({ member, onClose }: Props) {
  const queries = useQueryClient();
  const question = useId();
  const deactivate = useMutation({
    mutationFn: () => post(`/api/team/${member.id}/deactivate`),
    onSuccess: async () => {
      await queries.invalidateQueries({ queryKey: ["team"] });
      onClose();
    },
    // Offline, say that saving failed instead of waiting.
    networkMode: "always",
  });
  return (
    <dialog
      ref={(dialog) => {
        if (dialog && !dialog.open) {
          dialog.showModal();
        }
      }}
      aria-labelledby={question}
      // Escape must not hide a call that is still on its way, or its failure would go unseen.
      onCancel={(event) => {
        if (deactivate.isPending) {
          event.preventDefault();
        }
      }}
      onClose={onClose}
      className="m-auto w-[min(28rem,calc(100%-2rem))] space-y-4 rounded border border-line p-4 [overflow-wrap:anywhere] backdrop:bg-black/50"
    >
      <p id={question}>
        Deactivate {member.name}? They will be signed out and can&apos;t sign in until reactivated.
      </p>
      {deactivate.error && (
        <p role="alert" className="text-danger">
          Could not save. {deactivate.error.message}
        </p>
      )}
      <div className="flex flex-wrap justify-end gap-3">
        <button
          type="button"
          className="rounded border border-line bg-white px-4 py-2 font-medium disabled:opacity-60"
          onClick={onClose}
          disabled={deactivate.isPending}
        >
          Cancel
        </button>
        <Button onClick={() => deactivate.mutate()} disabled={deactivate.isPending}>
          Deactivate
        </Button>
      </div>
    </dialog>
  );
}
