import { Link } from "react-router-dom";

/** For someone who opens an admin's screen. It asks the server for nothing. */
export function NotAllowed() {
  return (
    <div className="space-y-4">
      <h1 className="text-2xl font-semibold">You can&apos;t open this page</h1>
      <p>
        Only the admin can see user management, the change log and their downloads. No data was
        loaded.
      </p>
      <Link to="/" className="underline">
        Go to your home page
      </Link>
    </div>
  );
}
