import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import { get, post } from "../../api/client";
import type { Member } from "../../api/types";
import { ResetSignIn } from "./ResetSignIn";
import { ROLE_NAMES } from "./roles";

// On a phone each user is a card, and each value carries its column's name.
const CELL =
  "p-3 max-sm:flex max-sm:gap-3 max-sm:py-1 max-sm:before:w-24 max-sm:before:shrink-0 max-sm:before:text-soft max-sm:before:content-[attr(data-label)]";

export function MemberList({ myEmail }: { myEmail: string }) {
  const queries = useQueryClient();
  const team = useQuery({ queryKey: ["team"], queryFn: () => get<Member[]>("/api/team") });
  const deactivate = useMutation({
    mutationFn: (id: string) => post(`/api/team/${id}/deactivate`),
    onSuccess: () => queries.invalidateQueries({ queryKey: ["team"] }),
  });
  if (team.isPending) {
    return <p>Loading…</p>;
  }
  // A failed reload keeps the list from before, so the message stands above it.
  const loadError = team.error && (
    <div role="alert" className="space-y-2">
      <p className="text-danger">Could not load the user list. {team.error.message}</p>
      <button type="button" className="underline" onClick={() => void team.refetch()}>
        Try again
      </button>
    </div>
  );
  if (!team.data) {
    return loadError;
  }
  return (
    <>
      {loadError}
      {deactivate.error && (
        <p role="alert" className="text-danger">
          Could not save. {deactivate.error.message}
        </p>
      )}
      <table className="w-full border border-line bg-white text-left max-sm:block">
        <thead className="max-sm:hidden">
          <tr className="border-b border-line">
            <th className="p-3">Name</th>
            <th className="p-3">Work email</th>
            <th className="p-3">Role</th>
            <th className="p-3">Status</th>
            <th className="p-3">
              <span className="sr-only">Action</span>
            </th>
          </tr>
        </thead>
        <tbody className="max-sm:block">
          {team.data.map((member) => (
            <tr key={member.id} className="border-b border-line max-sm:block max-sm:py-2">
              <td data-label="Name" className={`${CELL} font-medium [overflow-wrap:anywhere]`}>
                {member.name}
              </td>
              <td data-label="Work email" className={`${CELL} [overflow-wrap:anywhere]`}>
                {member.email}
              </td>
              <td data-label="Role" className={CELL}>
                {ROLE_NAMES[member.role]}
              </td>
              <td data-label="Status" className={CELL}>
                {member.active ? "Active" : "Deactivated"}
              </td>
              <td className="p-3 max-sm:block max-sm:py-1">
                <div className="flex flex-wrap gap-3">
                  <Link to={`/team/${member.id}`} className="underline">
                    Edit {member.name}
                  </Link>
                  {member.active && member.email !== myEmail && (
                    <>
                      <button
                        type="button"
                        className="underline"
                        onClick={() => deactivate.mutate(member.id)}
                      >
                        Deactivate {member.name}
                      </button>
                      <ResetSignIn member={member} />
                    </>
                  )}
                </div>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </>
  );
}
