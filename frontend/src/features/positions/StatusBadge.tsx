import type { PositionStatus } from "../../api/types";
import { STATUS_NAMES } from "./words";

const LOOKS: Record<PositionStatus, string> = {
  OPEN: "border-brand font-semibold text-brand",
  ON_HOLD: "border-line bg-page",
  FILLED: "border-line bg-page",
  CANCELLED: "border-line bg-page text-soft line-through",
};

export function StatusBadge({ status }: { status: PositionStatus }) {
  return (
    <span className={`inline-block whitespace-nowrap rounded border px-2 ${LOOKS[status]}`}>
      {STATUS_NAMES[status]}
    </span>
  );
}
