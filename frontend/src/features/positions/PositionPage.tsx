import { useQuery } from "@tanstack/react-query";
import { useLocation, useNavigate, useParams } from "react-router-dom";
import { get } from "../../api/client";
import type { Position } from "../../api/types";
import { Button } from "../../components/Button";
import { BackToPositions, isMissing, NotFound } from "./NotFound";
import { StatusBadge } from "./StatusBadge";
import { day } from "./words";

/** One position with its values. */
export function PositionPage({ canEdit }: { canEdit: boolean }) {
  const { id = "" } = useParams();
  const navigate = useNavigate();
  const saved = (useLocation().state as { saved?: boolean } | null)?.saved;
  // No repeats: a failure is said at once.
  const position = useQuery({
    queryKey: ["positions", id],
    queryFn: () => get<Position>(`/api/positions/${encodeURIComponent(id)}`),
    retry: false,
  });
  if (isMissing(position.error)) {
    return <NotFound />;
  }
  const one = position.data;
  return (
    <div className="space-y-4">
      <BackToPositions />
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
          <div className="flex flex-wrap items-center justify-between gap-3">
            <h1 className="min-w-0 text-2xl font-semibold [overflow-wrap:anywhere]">
              {one.codeName}
            </h1>
            {canEdit && (
              <Button onClick={() => void navigate(`/positions/${one.id}/edit`)}>Edit</Button>
            )}
          </div>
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
