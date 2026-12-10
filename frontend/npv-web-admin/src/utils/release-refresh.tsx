import * as React from "react";
import { useLocation } from "react-router-dom";

/**
 * A single-page app keeps running the bundle it first loaded: in-app navigation never
 * asks the server for the page again, so a tab left open across a deploy keeps showing
 * the old screens. This watches for a newer release and reloads on the next navigation
 * (never mid-form), so customers always get the deployed version.
 */

const BUNDLE_PATTERN = /\/assets\/index-[\w-]+\.js/;
const CHECK_INTERVAL_MS = 5 * 60 * 1000;

// The hashed entry script this tab is running; absent under the Vite dev server,
// which turns the check off for local development.
const runningBundle = Array.from(
  document.querySelectorAll<HTMLScriptElement>('script[type="module"][src]')
)
  .map((script) => script.getAttribute("src")?.match(BUNDLE_PATTERN)?.[0])
  .find(Boolean);

let newReleaseAvailable = false;

const checkForNewRelease = async () => {
  if (!runningBundle || newReleaseAvailable) return;
  try {
    const response = await fetch("/index.html", { cache: "no-store" });
    if (!response.ok) return;
    const deployedBundle = (await response.text()).match(BUNDLE_PATTERN)?.[0];
    if (deployedBundle && deployedBundle !== runningBundle) {
      newReleaseAvailable = true;
    }
  } catch {
    // Offline or the server is restarting: try again on the next check.
  }
};

export const ReleaseRefresh = () => {
  const { pathname } = useLocation();
  const firstRender = React.useRef(true);

  React.useEffect(() => {
    if (!runningBundle) return;
    const onVisible = () => {
      if (document.visibilityState === "visible") void checkForNewRelease();
    };
    const timer = window.setInterval(checkForNewRelease, CHECK_INTERVAL_MS);
    document.addEventListener("visibilitychange", onVisible);
    window.addEventListener("focus", onVisible);
    return () => {
      window.clearInterval(timer);
      document.removeEventListener("visibilitychange", onVisible);
      window.removeEventListener("focus", onVisible);
    };
  }, []);

  React.useEffect(() => {
    if (firstRender.current) {
      firstRender.current = false;
      return;
    }
    if (newReleaseAvailable) window.location.reload();
    else void checkForNewRelease();
  }, [pathname]);

  return null;
};
