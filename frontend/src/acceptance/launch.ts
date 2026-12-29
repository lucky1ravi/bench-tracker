import type { Root } from "react-dom/client";
import { afterEach, vi } from "vitest";

/*
 * Starts the app and takes it down again after each test. The app draws itself outside the
 * testing library, so the usual clean-up leaves it running. A timer of it that fires after
 * the test file's browser is gone ends the run with "window is not defined".
 */

const started: Root[] = [];

afterEach(async () => {
  started.splice(0).forEach((root) => root.unmount());
  // What the app had queued already runs now, while there is still a window.
  await new Promise((done) => setTimeout(done, 20));
});

/** Runs main.tsx afresh and remembers what it draws. */
export async function launch() {
  vi.resetModules();
  vi.doMock("react-dom/client", async (original) => {
    const real = await original<typeof import("react-dom/client")>();
    const createRoot: typeof real.createRoot = (container, options) => {
      const root = real.createRoot(container, options);
      started.push(root);
      return root;
    };
    return { ...real, createRoot };
  });
  await import("../main");
}
