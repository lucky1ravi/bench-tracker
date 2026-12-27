import { useQuery } from "@tanstack/react-query";
import { Link, useLocation, useParams } from "react-router-dom";
import { ApiError, get } from "../../api/client";
import type { Position } from "../../api/types";
import { StatusBadge } from "./StatusBadge";
import { day } from "./words";

/** One position with its values. */
export function PositionPage() {
  const { id = "" } = useParams();
  const saved = (useLocation().state as { saved?: boolean } | null)?.saved;
  // No repeats: a failure is said at once.
  const position = useQuery({
    queryKey: ["positions", id],
    queryFn: () => get<Position>(`/api/positions/${encodeURIComponent(id)}`),
    retry: false,
  });
  const back = (
    <p>
      <Link to="/positions" className="underline">
        Back to positions
      </Link>
    </p>
  );
  // 400 is an id that can't be read. To the person both mean the same.
  const missing =
    position.error instanceof ApiError && [400, 404].includes(position.error.status);
  if (missing) {
    return (
      <div className="space-y-4">
        {back}
        <h1 className="text-2xl font-semibold">Position not found</h1>
        <p className="rounded border border-line bg-white p-3">
          There is no position at this address.
        </p>
      </div>
    );
  }
  const one = position.data;
  return (
    <div className="space-y-4">
      {back}
      {saved && (
        <p role="status" className="rounded border border-brand bg-white p-3">
          Position saved
        </p>
      )}
      {position.isPending && <p>Loading…</p>}
      {/* A failed reload keeps the values from before, so the message stands above them. */}
      {position.error && (
        <div role="alert" className="space-y-2">
          <p className="text-danger">Could not load the position. {position.error.message}</p>
          <button type="button" className="underline" onClick={() => void position.refetch()}>
            Try again
          </button>
        </div>
      )}
      {one && (
        <>
          <h1 className="text-2xl font-semibold [overflow-wrap:anywhere]">{one.codeName}</h1>
          <dl className="grid gap-x-6 gap-y-1 rounded border border-line bg-white p-4 [overflow-wrap:anywhere] sm:grid-cols-[auto_1fr]">
            {[
              ["Code name", one.codeName],
              ["Title", one.title],
              ["Skills", one.skills.map((skill) => skill.name).join(", ")],
              ["Location", one.location],
              ["Status", <StatusBadge status={one.status} />],
              ["Date opened", day(one.dateOpened)],
            ].map(([label, value], index) => (
              <div key={index} className="contents">
                <dt className="text-soft">{label}</dt>
                <dd className="mb-2 min-w-0 sm:mb-0">{value}</dd>
              </div>
            ))}
          </dl>
        </>
      )}
    </div>
  );
}
