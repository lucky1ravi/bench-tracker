import { ApiError } from "../../api/client";

/** A refusal says what to change. Anything else means that nobody knows it was saved. */
export function problem(error: Error): string {
  if (!(error instanceof ApiError)) return "Save failed. Try again.";
  return error.status === 400 || error.status === 409 ? error.message : `Save failed. ${error.message}`;
}
