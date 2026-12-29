/** All calls to the server go through here. */

export class ApiError extends Error {
  constructor(
    readonly status: number,
    message: string,
    /** A fixed word of the server for this problem, when it has one. */
    readonly code?: string,
    /** Every problem with what was sent, when the server lists them. */
    readonly errors: string[] = [],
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

const NO_CONNECTION = "There is no connection. Check it and try again.";

async function request(path: string, init: RequestInit): Promise<Response> {
  let response: Response;
  try {
    response = await fetch(path, { credentials: "same-origin", ...init });
  } catch {
    throw new ApiError(0, NO_CONNECTION);
  }
  // At the sign-in steps, 401 means a refused try, which the step shows itself.
  if (response.status === 401 && !path.startsWith("/api/sign-in")) {
    signedOut();
  }
  return response;
}

async function call(path: string, init: RequestInit): Promise<unknown> {
  const response = await request(path, init);
  const text = await response.text();
  const body: unknown = text ? JSON.parse(text) : null;
  if (!response.ok) {
    const problem = body as { detail?: string; code?: string; errors?: string[] } | null;
    throw new ApiError(
      response.status,
      problem?.detail ?? "That didn't work. Try again.",
      problem?.code,
      problem?.errors,
    );
  }
  return body;
}

/** Saves a file from the server, and only when all of it has arrived. */
export async function download(path: string, filename: string): Promise<void> {
  const response = await request(path, {});
  if (!response.ok) {
    throw new ApiError(response.status, "That didn't work. Try again.");
  }
  let file: Blob;
  try {
    file = await response.blob();
  } catch {
    throw new ApiError(0, NO_CONNECTION);
  }
  const link = document.createElement("a");
  link.href = URL.createObjectURL(file);
  link.download = filename;
  link.click();
  URL.revokeObjectURL(link.href);
}

export async function get<T>(path: string, signal?: AbortSignal): Promise<T> {
  return (await call(path, { signal })) as T;
}

export async function post<T>(path: string, data?: unknown): Promise<T> {
  return send<T>("POST", path, data);
}

export async function put<T>(path: string, data: unknown): Promise<T> {
  return send<T>("PUT", path, data);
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
