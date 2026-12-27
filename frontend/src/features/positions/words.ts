import type { PositionStatus } from "../../api/types";

/** What people read for each status, in the order of the list to choose from. */
export const STATUS_NAMES: Record<PositionStatus, string> = {
  OPEN: "open",
  ON_HOLD: "on hold",
  FILLED: "filled",
  CANCELLED: "cancelled",
};

/** 2026-12-27 as "27 Dec 2026". It is a day, so no time zone may move it. */
export function day(date: string): string {
  return new Date(`${date}T00:00:00Z`).toLocaleDateString("en-GB", {
    day: "numeric",
    month: "short",
    year: "numeric",
    timeZone: "UTC",
  });
}
