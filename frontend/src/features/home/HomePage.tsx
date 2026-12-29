import { Link } from "react-router-dom";
import type { Me } from "../../api/types";
import { ROLE_NAMES } from "../team/roles";

export function HomePage({ me }: { me: Me }) {
  const tile = "rounded border border-line bg-white px-5 py-4 font-medium text-brand";
  return (
    <div className="space-y-3">
      <h1 className="text-2xl font-semibold [overflow-wrap:anywhere]">Welcome, {me.name}</h1>
      <p className="font-semibold">Your role: {ROLE_NAMES[me.role]}</p>
      {me.role === "MEMBER" ? (
        <p className="text-soft">There is nothing more to do here yet.</p>
      ) : (
        <div className="flex flex-wrap gap-3 pt-2">
          <Link to="/positions" className={tile}>
            Positions
          </Link>
          <Link to="/skills" className={tile}>
            Skills
          </Link>
          <Link to="/todays-rooms" className={tile}>
            Today&apos;s rooms
          </Link>
          {me.role === "ADMIN" && (
            <>
              <Link to="/team" className={tile}>
                User management
              </Link>
              <Link to="/history" className={tile}>
                Change log
              </Link>
            </>
          )}
        </div>
      )}
    </div>
  );
}
