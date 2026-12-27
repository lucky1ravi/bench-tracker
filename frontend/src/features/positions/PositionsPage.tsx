import { useQuery } from "@tanstack/react-query";
import { useEffect, type ReactNode } from "react";
import { Link } from "react-router-dom";
import { get } from "../../api/client";
import type { Position, PositionPage as Positions, Role } from "../../api/types";
import { Button } from "../../components/Button";
import { PositionFilters } from "./PositionFilters";
import { PositionsDownload } from "./PositionsDownload";
import { StatusBadge } from "./StatusBadge";
import { filterQuery, query, useView } from "./view";
import { day } from "./words";

// On a phone or a narrow window each position is a card, and each value carries its column's
// name: six columns are too tight there, and the status ran into the date.
const CELL =
  "p-2 align-top [overflow-wrap:anywhere] max-md:flex max-md:gap-3 max-md:py-1 max-md:before:w-24 max-md:before:shrink-0 max-md:before:text-soft max-md:before:content-[attr(data-label)]";

const COLUMNS: [string, string, (position: Position) => ReactNode][] = [
  [
    "Code name",
    "w-[17%]",
    (position) => (
      <Link to={`/positions/${position.id}`} className="min-w-0 font-semibold text-brand underline">
        {position.codeName}
      </Link>
    ),
  ],
  ["Title", "w-[19%]", (position) => position.title],
  ["Skills", "w-[22%]", (position) => position.skills.map((skill) => skill.name).join(", ")],
  ["Location", "w-[16%]", (position) => position.location],
  ["Status", "w-[13%]", (position) => <StatusBadge status={position.status} />],
  ["Date opened", "w-[13%]", (position) => day(position.dateOpened)],
];

export function PositionsPage({ role }: { role: Role }) {
  const [view, setView] = useView();
  const { page } = view;
  const setPage = (next: number) => setView({ ...view, page: next });
  const filters = filterQuery(view);
  const filtered = filters !== "";
  // No repeats: a failure is said at once.
  const list = useQuery({
    queryKey: ["positions", "list", view],
    queryFn: () => get<Positions>(`/api/positions?${query(view)}`),
    retry: false,
  });
  const found = list.data;
  // Positions can leave a filter while someone is on its last page.
  const lastPage = found && !list.isFetching ? Math.max(found.pages, 1) : null;
  useEffect(() => {
    if (lastPage !== null && page > lastPage) {
      setView((now) => ({ ...now, page: lastPage }));
    }
  }, [lastPage, page, setView]);
  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold">Positions</h1>
        <div className="flex flex-wrap items-center gap-3">
          {/* A new filter takes away what was said about the last download. */}
          <PositionsDownload key={filters} filters={filters} />
          {(role === "ADMIN" || role === "RECRUITER") && (
            <Link to="/positions/add" className="rounded bg-brand px-4 py-2 font-semibold text-white">
              Add position
            </Link>
          )}
        </div>
      </div>
      <PositionFilters
        view={view}
        onChange={(changed) => setView({ ...view, ...changed, page: 1 })}
      />
      {list.isPending && <p>Loading…</p>}
      {/* A failed reload keeps the list from before, so the message stands above it. */}
      {list.error && (
        <div role="alert" className="space-y-2">
          <p className="text-danger">Could not load the positions. {list.error.message}</p>
          <button type="button" className="underline" onClick={() => void list.refetch()}>
            Try again
          </button>
        </div>
      )}
      {found?.total === 0 && (
        <p className="rounded border border-line bg-white p-3">
          {filtered ? "No positions match." : "There are no positions yet."}
        </p>
      )}
      {found && found.total > 0 && (
        <>
          <p className="text-sm text-soft">
            {found.total === 1 ? "1 position" : `${found.total} positions`}, newest date opened
            first
          </p>
          <table className="w-full table-fixed border border-line bg-white text-left text-sm max-md:block">
            <thead className="max-md:hidden">
              <tr className="border-b border-line">
                {COLUMNS.map(([name, width]) => (
                  <th key={name} className={`p-2 text-soft ${width}`}>
                    {name}
                  </th>
                ))}
              </tr>
            </thead>
            <tbody className="max-md:block">
              {found.entries.map((position) => (
                <tr key={position.id} className="border-b border-line max-md:block max-md:py-2">
                  {COLUMNS.map(([name, , value]) => (
                    <td key={name} data-label={name} className={CELL}>
                      {value(position)}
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
        {found && found.total > 0 && (
          <span>
            Page {page} of {found.pages}
          </span>
        )}
        {found && page < found.pages && (
          <Button onClick={() => setPage(page + 1)}>Next page</Button>
        )}
      </div>
    </div>
  );
}
