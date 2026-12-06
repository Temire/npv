/**
 * Google Maps browser key.
 *
 * Supplied through the environment (VITE_GOOGLE_MAPS_KEY) and never committed: a key that lives
 * in the repository is readable by anyone who can read the repository. When it is absent the map
 * components say so instead of rendering an empty panel.
 */
export const GOOGLE_MAPS_API_KEY =
  (import.meta.env.VITE_GOOGLE_MAPS_KEY as string | undefined)?.trim() ?? "";

export const MAPS_KEY_MISSING_MESSAGE =
  "Map unavailable: no Google Maps key is configured for this deployment (VITE_GOOGLE_MAPS_KEY).";
