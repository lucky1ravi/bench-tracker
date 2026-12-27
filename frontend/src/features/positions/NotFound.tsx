import type { ReactNode } from "react";
import { Link, useParams } from "react-router-dom";
import { ApiError } from "../../api/client";

/** 400 is an id that can't be read. To the person both mean the same. */
export const isMissing = (error: Error | null) =>
  error instanceof ApiError && [400, 404].includes(error.status);

export function BackToPositions() {
  return (
    <p>
      <Link to="/positions" className="underline">
        Back to positions
      </Link>
    </p>
  );
}

export function NotFound() {
  return (
    <div className="space-y-4">
      <BackToPositions />
      <h1 className="text-2xl font-semibold">Position not found</h1>
      <p className="rounded border border-line bg-white p-3">There is no position at this address.</p>
    </div>
  );
}

const POSITION_ID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

/**
 * A typed address such as #/positions/today names no position. The server has other things at
 * /api/positions/today, so it must not be asked.
 */
export function WithPositionId({ children }: { children: ReactNode }) {
  const { id = "" } = useParams();
  return POSITION_ID.test(id) ? children : <NotFound />;
}
