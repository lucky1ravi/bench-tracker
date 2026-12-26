import { useMutation, useQuery } from "@tanstack/react-query";
import { useState } from "react";
import { download, get } from "../../api/client";
import type { LogEntry, LogPage } from "../../api/types";
import { Button } from "../../components/Button";
import { datesProblem, type Filters, LogFilters, NO_FILTERS, query } from "./LogFilters";

// On a phone each entry is a card, and each value carries its column's name.
const CELL =
  "p-3 [overflow-wrap:anywhere] max-sm:flex max-sm:gap-3 max-sm:py-1 max-sm:before:w-24 max-sm:before:shrink-0 max-sm:before:text-soft max-sm:before:content-[attr(data-label)]";

/** In the viewer's own time zone. */
function localTime(when: string) {
  return new Date(when).toLocaleString("en-GB", {
    day: "numeric",
    month: "short",
    year: "numeric",
    hour: "2-digit",
    minute: "2-digit",
  });
}

const COLUMNS: [string, (entry: LogEntry) => string][] = [
  ["Time", (entry) => localTime(entry.when)],
  ["Changed by", (entry) => entry.who],
  ["Record", (entry) => (entry.kind ? `${entry.kind}: ${entry.record}` : entry.record)],
  ["Field", (entry) => entry.field],
  ["Old value", (entry) => entry.oldValue || "—"],
  ["New value", (entry) => entry.newValue || "—"],
];

export function HistoryPage() {
  const [page, setPage] = useState(1);
  const [filters, setFilters] = useState(NO_FILTERS);
  const problem = datesProblem(filters);
  const wrong = problem !== null;
  const asked = wrong ? "" : query(filters).toString();
  const log = useQuery({
    // Wrong dates get a key of their own, or the unfiltered log would show from the cache.
    queryKey: ["history", page, wrong ? null : asked],
    queryFn: () => get<LogPage>(`/api/history?page=${page}${asked && `&${asked}`}`),
    enabled: !wrong,
    // Offline, say that loading failed instead of waiting.
    networkMode: "always",
  });
  // The file holds what the applied filters match, not only the page on the screen.
  const file = useMutation({
    mutationFn: () => download(`/api/history/csv${asked && `?${asked}`}`, "change-log.csv"),
    networkMode: "always",
  });

  function apply(chosen: Filters) {
    setFilters(chosen);
    setPage(1);
    file.reset();
  }

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold">Change log</h1>
        <Button onClick={() => file.mutate()} disabled={wrong || file.isPending}>
          Download CSV
        </Button>
      </div>
      {file.isError && (
        <p role="alert" className="text-danger">
          The download failed. Check your connection and try again.
        </p>
      )}
      {file.isSuccess && (
        <p role="status">
          {log.data?.total === 0
            ? "Saved change-log.csv with the header row only, because no entries match."
            : "Saved change-log.csv with all matching entries, newest first, times in UTC."}
        </p>
      )}
      <LogFilters onApply={apply} />
      {wrong && (
        <p role="alert" className="text-danger">
          The dates are wrong: {problem}.
        </p>
      )}
      {log.error && (
        <div role="alert" className="space-y-2">
          <p className="text-danger">Loading the change log failed. {log.error.message}</p>
          <button type="button" className="underline" onClick={() => void log.refetch()}>
            Try again
          </button>
        </div>
      )}
      {!wrong && log.isPending && <p>Loading…</p>}
      {log.data && log.data.total === 0 && (
        <p>
          {asked
            ? "No entries match these filters. Change the filters and apply them again."
            : "There are no entries yet."}
        </p>
      )}
      {log.data && log.data.total > 0 && (
        <>
          <p className="text-soft">Newest first. Times are your local time.</p>
          <table className="w-full border border-line bg-white text-left max-sm:block">
            <thead className="max-sm:hidden">
              <tr className="border-b border-line">
                {COLUMNS.map(([name]) => (
                  <th key={name} className="p-3">
                    {name}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody className="max-sm:block">
              {log.data.entries.map((entry) => (
                <tr key={entry.id} className="border-b border-line max-sm:block max-sm:py-2">
                  {COLUMNS.map(([name, value]) => (
                    <td key={name} data-label={name} className={CELL}>
                      {value(entry)}
                    </td>
                  ))}
                </tr>
              ))}
            </tbody>
          </table>
        </>
      )}
      {/* Also after a page failed to load, so that the way back stays. */}
      <div className="flex flex-wrap items-center gap-3">
        {page > 1 && <Button onClick={() => setPage(page - 1)}>Previous page</Button>}
        {log.data && log.data.total > 0 && (
          <span>
            Page {page} of {log.data.pages}, {log.data.total} entries
          </span>
        )}
        {log.data && page < log.data.pages && (
          <Button onClick={() => setPage(page + 1)}>Next page</Button>
        )}
      </div>
    </div>
  );
}
