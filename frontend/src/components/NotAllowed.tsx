import { Link } from "react-router-dom";

/** For someone whose role has no such screen. It asks the server for nothing. */
export function NotAllowed() {
  return (
    <div className="space-y-4">
      <h1 className="text-2xl font-semibold">You can&apos;t open this page</h1>
      <p>Your role doesn&apos;t include this page. No data was loaded.</p>
      <Link to="/" className="underline">
        Go to your home page
      </Link>
    </div>
  );
}
