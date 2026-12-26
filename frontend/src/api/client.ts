/** All calls to the server go through here. */

export class ApiError extends Error {
  constructor(
    readonly status: number,
    message: string,
  ) {
    super(message);
  }
}

/** The server puts this value in a cookie, and wants it back with every change. */
function antiForgeryToken(): string {
  const found = document.cookie.match(/(?:^|; )XSRF-TOKEN=([^;]*)/);
  return found?.[1] ? decodeURIComponent(found[1]) : "";
}

let signedOut = () => {};

/** Tells the app when the server says that the sign-in has ended. Returns how to stop. */
export function whenSignedOut(listener: () => void): () => void {
  signedOut = listener;
  return () => {
    signedOut = () => {};
  };
}

async function call(path: string, init: RequestInit): Promise<unknown> {
  let response: Response;
  try {
    response = await fetch(path, { credentials: "same-origin", ...init });
  } catch {
    throw new ApiError(0, "There is no connection. Check it and try again.");
  }
  // At the sign-in steps, 401 means a refused try, which the step shows itself.
  if (response.status === 401 && !path.startsWith("/api/sign-in")) {
    signedOut();
  }
  const text = await response.text();
  const body: unknown = text ? JSON.parse(text) : null;
  if (!response.ok) {
    const detail = (body as { detail?: string } | null)?.detail;
    throw new ApiError(response.status, detail ?? "That didn't work. Try again.");
  }
  return body;
}

export async function get<T>(path: string): Promise<T> {
  return (await call(path, {})) as T;
}

export async function post<T>(path: string, data?: unknown): Promise<T> {
  return send<T>("POST", path, data);
}

export async function patch<T>(path: string, data: unknown): Promise<T> {
  return send<T>("PATCH", path, data);
}

async function send<T>(method: string, path: string, data: unknown): Promise<T> {
  return (await call(path, {
    method,
    headers: {
      "Content-Type": "application/json",
      "X-XSRF-TOKEN": antiForgeryToken(),
    },
    body: data === undefined ? undefined : JSON.stringify(data),
  })) as T;
}
