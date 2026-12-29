import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useCallback, useEffect, useState } from "react";
import { HashRouter, Navigate, Route, Routes } from "react-router-dom";
import { ApiError, get, post, whenSignedOut } from "./api/client";
import type { Me } from "./api/types";
import { Layout } from "./components/Layout";
import { NotAllowed } from "./components/NotAllowed";
import { Problem } from "./components/Problem";
import { HistoryPage } from "./features/history/HistoryPage";
import { HomePage } from "./features/home/HomePage";
import { EditPositionPage } from "./features/positions/EditPositionPage";
import { WithPositionId } from "./features/positions/NotFound";
import { PositionForm } from "./features/positions/PositionForm";
import { PositionPage } from "./features/positions/PositionPage";
import { PositionsArea } from "./features/positions/PositionsArea";
import { PositionsPage } from "./features/positions/PositionsPage";
import { TodaysRoomsPage } from "./features/rooms/TodaysRoomsPage";
import { ResetPasswordPage } from "./features/signin/ResetPasswordPage";
import { SignInPage } from "./features/signin/SignInPage";
import { SkillsPage } from "./features/skills/SkillsPage";
import { AddUserPage } from "./features/team/AddUserPage";
import { EditUserPage } from "./features/team/EditUserPage";
import { TeamPage } from "./features/team/TeamPage";

/** So that whoever signs in next starts on their home page, not on the screen left open. */
function toHome() {
  window.history.replaceState(null, "", window.location.pathname);
}

export function App() {
  const queries = useQueryClient();
  const [resetToken, setResetToken] = useState(
    () => window.location.hash.match(/^#reset=(.+)$/)?.[1],
  );
  // Set when the server ended the sign-in, so that the sign-in page can say why.
  const [ended, setEnded] = useState(false);
  const me = useQuery({
    queryKey: ["me"],
    queryFn: () => get<Me>("/api/me"),
    retry: false,
  });
  // Nothing of the person stays behind. Asking again who is there leads to the sign-in page.
  const forget = useCallback(async () => {
    toHome();
    queries.removeQueries({ predicate: (query) => query.queryKey[0] !== "me" });
    queries.getMutationCache().clear();
    await queries.resetQueries({ queryKey: ["me"] });
  }, [queries]);
  useEffect(
    () =>
      whenSignedOut(() => {
        // Only while somebody is shown as signed in, so that this can't repeat itself.
        if (queries.getQueryData(["me"])) {
          setEnded(true);
          void forget();
        }
      }),
    [queries, forget],
  );
  if (resetToken) {
    const leave = () => {
      toHome();
      setResetToken(undefined);
      void queries.resetQueries();
    };
    return <ResetPasswordPage token={resetToken} onDone={leave} />;
  }
  if (me.isPending) {
    return <p className="p-6">Loading…</p>;
  }
  if (me.error instanceof ApiError && me.error.status === 401) {
    const signedIn = () => {
      // Also after a reload, which leaves the old address and nothing to forget.
      toHome();
      setEnded(false);
      void queries.resetQueries();
    };
    return <SignInPage ended={ended} onDone={signedIn} />;
  }
  if (!me.data) {
    return <Problem error={me.error} />;
  }
  const signOut = async () => {
    await post("/api/sign-out");
    // Also when another call was refused while signing out.
    setEnded(false);
    await forget();
  };
  const editsPositions = me.data.role === "ADMIN" || me.data.role === "RECRUITER";
  return (
    <HashRouter>
      <Routes>
        <Route element={<Layout me={me.data} onSignOut={signOut} />}>
          <Route index element={<HomePage me={me.data} />} />
          {me.data.role === "ADMIN" ? (
            <>
              <Route path="team" element={<TeamPage myEmail={me.data.email} />} />
              <Route path="team/add" element={<AddUserPage />} />
              <Route path="team/:id" element={<EditUserPage myEmail={me.data.email} />} />
              <Route path="history" element={<HistoryPage />} />
            </>
          ) : (
            <>
              <Route path="team/*" element={<NotAllowed />} />
              <Route path="history" element={<NotAllowed />} />
            </>
          )}
          <Route
            path="skills"
            element={
              me.data.role === "MEMBER" ? (
                <NotAllowed />
              ) : (
                <SkillsPage canRename={me.data.role === "ADMIN"} />
              )
            }
          />
          <Route
            path="todays-rooms"
            element={me.data.role === "MEMBER" ? <NotAllowed /> : <TodaysRoomsPage />}
          />
          <Route path="positions" element={<PositionsArea />}>
            <Route
              index
              element={
                me.data.role === "MEMBER" ? <NotAllowed /> : <PositionsPage role={me.data.role} />
              }
            />
            <Route path="add" element={editsPositions ? <PositionForm /> : <NotAllowed />} />
            <Route
              path=":id"
              element={
                me.data.role === "MEMBER" ? (
                  <NotAllowed />
                ) : (
                  <WithPositionId>
                    <PositionPage canEdit={editsPositions} />
                  </WithPositionId>
                )
              }
            />
            <Route
              path=":id/edit"
              element={
                editsPositions ? (
                  <WithPositionId>
                    <EditPositionPage />
                  </WithPositionId>
                ) : (
                  <NotAllowed />
                )
              }
            />
          </Route>
          <Route path="*" element={<Navigate to="/" replace />} />
        </Route>
      </Routes>
    </HashRouter>
  );
}
