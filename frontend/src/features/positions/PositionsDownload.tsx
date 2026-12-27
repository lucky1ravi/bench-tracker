import { useMutation } from "@tanstack/react-query";
import { download } from "../../api/client";

interface Props {
  /** The list's filters, without the page: the file holds every page. */
  filters: string;
}

export function PositionsDownload({ filters }: Props) {
  const file = useMutation({
    mutationFn: () => download(`/api/positions/csv?${filters}`, "positions.csv"),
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
          Saved positions.csv with every position that matches the filters, from all pages.
        </p>
      )}
    </>
  );
}
