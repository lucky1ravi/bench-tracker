import { Link, useLocation } from "react-router-dom";
import { MemberList } from "./MemberList";

export function TeamPage({ myEmail }: { myEmail: string }) {
  const added = (useLocation().state as { added?: string } | null)?.added;
  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-semibold">User management</h1>
        <Link
          to="/team/add"
          className="rounded bg-brand px-4 py-2 font-medium text-white hover:bg-brand-dark"
        >
          Add user
        </Link>
      </div>
      {added && (
        <p role="status" className="[overflow-wrap:anywhere]">
          {added} was added. No email was sent: give them the temporary password yourself.
        </p>
      )}
      <p className="text-soft">
        Users are never deleted. To take away someone&apos;s access, deactivate them.
      </p>
      <MemberList myEmail={myEmail} />
    </div>
  );
}
