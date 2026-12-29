import { useQueryClient } from "@tanstack/react-query";
import { useCallback, useEffect } from "react";
import { NavLink, Outlet, useLocation } from "react-router-dom";
import type { Me } from "../api/types";
import { ErrorBoundary } from "./ErrorBoundary";

interface Props {
  me: Me;
  onSignOut: () => void;
}

export function Layout({ me, onSignOut }: Props) {
  const link = ({ isActive }: { isActive: boolean }) =>
    isActive ? "font-semibold text-brand underline underline-offset-8" : "text-soft";
  // Some actions load nothing, so ask who is there: the answer to an ended sign-in is a 401.
  const queries = useQueryClient();
  const check = useCallback(() => {
    void queries.refetchQueries({ queryKey: ["me"] }, { cancelRefetch: false });
  }, [queries]);
  const { key: visit } = useLocation();
  useEffect(check, [check, visit]);
  return (
    <>
      <header className="border-b border-line bg-white">
        <nav className="mx-auto flex max-w-4xl flex-wrap items-center gap-6 px-4 py-3">
          <span className="font-bold text-brand">Bench Tracker</span>
          <NavLink to="/" end className={link}>
            Home
          </NavLink>
          {me.role !== "MEMBER" && (
            <>
              <NavLink to="/positions" className={link}>
                Positions
              </NavLink>
              <NavLink to="/skills" className={link}>
                Skills
              </NavLink>
              <NavLink to="/todays-rooms" className={link}>
                Today&apos;s rooms
              </NavLink>
            </>
          )}
          {me.role === "ADMIN" && (
            <>
              <NavLink to="/team" className={link}>
                User management
              </NavLink>
              <NavLink to="/history" className={link}>
                Change log
              </NavLink>
            </>
          )}
          <span className="ml-auto min-w-0 text-soft [overflow-wrap:anywhere]">{me.name}</span>
          <button type="button" onClick={onSignOut} className="underline">
            Sign out
          </button>
        </nav>
      </header>
      <main
        className="mx-auto max-w-4xl px-4 py-8"
        onClickCapture={(event) => {
          // Links change the screen, which is seen above. A button may only open something.
          if ((event.target as Element).closest("button")) {
            check();
          }
        }}
      >
        <ErrorBoundary>
          <Outlet />
        </ErrorBoundary>
      </main>
    </>
  );
}
