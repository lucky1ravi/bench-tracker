import { useState } from "react";
import type { Skill } from "../../api/types";
import { RenameSkill } from "./RenameSkill";

interface Props {
  skills: Skill[];
  canRename: boolean;
  /** Gets the list anew, or nothing when that failed. */
  reload: () => Promise<Skill[] | undefined>;
}

export function SkillList({ skills, canRename, reload }: Props) {
  const [renaming, setRenaming] = useState<string | null>(null);
  const [renamed, setRenamed] = useState<string | null>(null);
  const open = (id: string) => {
    setRenaming(id);
    setRenamed(null);
  };
  return (
    <div className="rounded border border-line bg-white p-3">
      {renamed && (
        <p role="status" className="[overflow-wrap:anywhere]">
          Renamed to {renamed}.
        </p>
      )}
      <p className="text-sm text-soft">
        {skills.length === 1 ? "1 skill" : `${skills.length} skills`} in one shared list
      </p>
      <ul className="divide-y divide-line">
        {skills.map((skill) => (
          <li key={skill.id} className="py-3 [overflow-wrap:anywhere]">
            {renaming === skill.id ? (
              <RenameSkill
                skill={skill}
                reload={async () => (await reload())?.find((one) => one.id === skill.id)}
                onRenamed={(saved) => {
                  setRenaming(null);
                  setRenamed(saved.name === skill.name ? null : saved.name);
                }}
                onCancel={() => setRenaming(null)}
              />
            ) : (
              <div className="flex flex-wrap items-center justify-between gap-3">
                <span className="min-w-0">{skill.name}</span>
                {canRename && (
                  <button
                    type="button"
                    className="min-w-0 text-left underline"
                    onClick={() => open(skill.id)}
                  >
                    Rename {skill.name}
                  </button>
                )}
              </div>
            )}
          </li>
        ))}
      </ul>
    </div>
  );
}
