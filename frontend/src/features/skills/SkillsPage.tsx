import { useQuery } from "@tanstack/react-query";
import { get } from "../../api/client";
import type { Skill } from "../../api/types";
import { AddSkill } from "./AddSkill";
import { SkillList } from "./SkillList";

export function SkillsPage({ canRename }: { canRename: boolean }) {
  // No repeats: a failure is said at once.
  const skills = useQuery({
    queryKey: ["skills"],
    queryFn: () => get<Skill[]>("/api/skills"),
    retry: false,
  });
  return (
    <div className="space-y-4">
      <h1 className="text-2xl font-semibold">Skills</h1>
      <AddSkill />
      {skills.isPending && <p>Loading…</p>}
      {/* A failed reload keeps the list from before, so the message stands above it. */}
      {skills.error && (
        <div role="alert" className="space-y-2">
          <p className="text-danger">Could not load the skills. {skills.error.message}</p>
          <button type="button" className="underline" onClick={() => void skills.refetch()}>
            Try again
          </button>
        </div>
      )}
      {skills.data &&
        (skills.data.length === 0 ? (
          <p className="rounded border border-line bg-white p-3">There are no skills yet</p>
        ) : (
          <SkillList
            skills={skills.data}
            canRename={canRename}
            reload={async () => {
              const fresh = await skills.refetch();
              return fresh.isSuccess ? fresh.data : undefined;
            }}
          />
        ))}
    </div>
  );
}
