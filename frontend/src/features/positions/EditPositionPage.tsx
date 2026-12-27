import { useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { useParams } from "react-router-dom";
import { get } from "../../api/client";
import type { Position } from "../../api/types";
import { BackToPositions, isMissing, NotFound } from "./NotFound";
import { PositionForm } from "./PositionForm";

/** Gets the position anew for the form, which then keeps what it got. */
export function EditPositionPage() {
  const { id = "" } = useParams();
  // Counts the loads of new values that were asked for. Each one starts the form again.
  const [loads, setLoads] = useState(0);
  const position = useQuery({
    queryKey: ["positions", id, "edit"],
    queryFn: () => get<Position>(`/api/positions/${encodeURIComponent(id)}`),
    retry: false,
    // Never an older copy from the cache: its version would be refused.
    gcTime: 0,
    staleTime: Infinity,
    refetchOnMount: "always",
  });
  const load = async () => {
    const fresh = await position.refetch();
    if (fresh.isSuccess) setLoads((before) => before + 1);
  };
  // With nothing loaded yet there is no form to replace, and nothing new to tell of.
  const retry = () => (position.data ? load() : position.refetch());
  if (!position.data && isMissing(position.error)) {
    return <NotFound />;
  }
  return (
    <div className="space-y-4">
      <BackToPositions />
      {position.isPending && <p>Loading…</p>}
      {position.error && (
        <div role="alert" className="space-y-2">
          <p className="text-danger">Could not load the position. {position.error.message}</p>
          <button type="button" className="underline" onClick={() => void retry()}>
            Try again
          </button>
        </div>
      )}
      {position.data && (
        <PositionForm
          key={`${id} ${loads}`}
          initial={position.data}
          onLoad={() => void load()}
          reloaded={loads > 0}
        />
      )}
    </div>
  );
}
