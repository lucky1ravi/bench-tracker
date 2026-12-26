import { useMutation } from "@tanstack/react-query";
import type { FormEvent } from "react";
import { post } from "../../api/client";
import type { SignedIn } from "../../api/types";
import { Button } from "../../components/Button";
import { Field } from "../../components/Field";
import { Problem } from "../../components/Problem";

/** Without the phone: one saved code signs in. */
export function RecoveryStep({ onDone }: { onDone: (answer: SignedIn) => void }) {
  const recover = useMutation({
    mutationFn: (code: string) => post<SignedIn>("/api/sign-in/recovery", { code }),
    onSuccess: onDone,
  });
  const submit = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    recover.mutate(String(new FormData(event.currentTarget).get("code")).trim());
  };
  return (
    <form onSubmit={submit} className="space-y-4">
      <Field
        label="Recovery code"
        name="code"
        autoComplete="off"
        hint="One of the codes you saved when you set up your phone. Each works once."
        required
      />
      <Problem error={recover.error} />
      <Button type="submit" disabled={recover.isPending}>
        Use this code
      </Button>
    </form>
  );
}
