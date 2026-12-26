import { useMutation } from "@tanstack/react-query";
import { download } from "../../api/client";

export function UserListDownload() {
  const file = useMutation({
    mutationFn: () => download("/api/team/csv", "users.csv"),
    // Offline, say that it failed instead of waiting.
    networkMode: "always",
  });
  return (
    <>
      <button
        type="button"
        className="rounded border border-line bg-white px-4 py-2 font-medium disabled:opacity-60"
        onClick={() => file.mutate()}
        disabled={file.isPending}
      >
        Download CSV
      </button>
      {file.isError && (
        <p role="alert" className="w-full text-danger">
          The download failed. Check your connection and try again.
        </p>
      )}
      {file.isSuccess && (
        <p role="status" className="w-full">
          Saved users.csv with all users: name, work email, role and status, ordered by name.
        </p>
      )}
    </>
  );
}
