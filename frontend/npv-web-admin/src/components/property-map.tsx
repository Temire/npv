import * as React from "react";
import { GOOGLE_MAPS_API_KEY, MAPS_KEY_MISSING_MESSAGE } from "../config";
import { StoredCoordinate } from "../services/property";

const SCRIPT_ID = "google-maps-js-api";

type LoadState = "idle" | "loading" | "ready" | "failed";

/**
 * Loads the Google Maps browser script once per page and reports when it is usable. The script
 * is shared, so a second map on the same screen reuses the first load instead of adding another.
 */
const useGoogleMaps = (enabled: boolean) => {
  const [state, setState] = React.useState<LoadState>(() =>
    typeof window !== "undefined" && window.google?.maps ? "ready" : "idle"
  );

  React.useEffect(() => {
    if (!enabled || state === "ready" || state === "failed") return;
    if (window.google?.maps) {
      setState("ready");
      return;
    }

    const existing = document.getElementById(SCRIPT_ID) as HTMLScriptElement | null;
    const script = existing ?? document.createElement("script");
    const onReady = () => setState(window.google?.maps ? "ready" : "failed");
    const onFailure = () => setState("failed");

    script.addEventListener("load", onReady);
    script.addEventListener("error", onFailure);

    if (!existing) {
      script.id = SCRIPT_ID;
      script.async = true;
      script.src = `https://maps.googleapis.com/maps/api/js?key=${encodeURIComponent(GOOGLE_MAPS_API_KEY)}`;
      document.head.appendChild(script);
      setState("loading");
    }

    return () => {
      script.removeEventListener("load", onReady);
      script.removeEventListener("error", onFailure);
    };
  }, [enabled, state]);

  return state;
};

const toLatLng = (coordinates?: StoredCoordinate[]): google.maps.LatLngLiteral[] =>
  (coordinates ?? [])
    .map((coordinate) => ({ lat: coordinate.latitude, lng: coordinate.longitude }))
    .filter(
      (coordinate) =>
        Number.isFinite(coordinate.lat) &&
        Number.isFinite(coordinate.lng) &&
        coordinate.lat >= -90 &&
        coordinate.lat <= 90 &&
        coordinate.lng >= -180 &&
        coordinate.lng <= 180
    );

export interface PropertyMapOverlap {
  propertyId?: number | null;
  title?: string | null;
  approvalStatus?: string | null;
  coordinates: StoredCoordinate[];
}

/**
 * Shows a reviewer where a property is and how its surveyed boundary sits against the registered
 * boundaries it intersects: the property in green, every overlapping registration in red.
 */
export const PropertyMap = ({
  coordinates,
  overlaps,
  height = 420
}: {
  coordinates?: StoredCoordinate[];
  overlaps?: PropertyMapOverlap[];
  height?: number;
}) => {
  const container = React.useRef<HTMLDivElement | null>(null);
  const boundary = React.useMemo(() => toLatLng(coordinates), [coordinates]);
  const overlapPaths = React.useMemo(
    () => (overlaps ?? []).map((overlap) => toLatLng(overlap.coordinates)).filter((path) => path.length >= 3),
    [overlaps]
  );
  const hasBoundary = boundary.length >= 3;
  const state = useGoogleMaps(!!GOOGLE_MAPS_API_KEY && hasBoundary);

  React.useEffect(() => {
    if (state !== "ready" || !container.current || !hasBoundary || !window.google?.maps) return;
    const maps = window.google.maps;
    const map = new maps.Map(container.current, {
      zoom: 15,
      center: boundary[0],
      mapTypeId: "hybrid"
    });
    const shapes: { setMap: (map: google.maps.Map | null) => void }[] = [];

    shapes.push(
      new maps.Polygon({
        paths: boundary,
        map,
        fillColor: "#2E7D32",
        fillOpacity: 0.35,
        strokeColor: "#2E7D32",
        strokeOpacity: 1,
        strokeWeight: 2
      })
    );
    overlapPaths.forEach((path) =>
      shapes.push(
        new maps.Polygon({
          paths: path,
          map,
          fillColor: "#F44336",
          fillOpacity: 0.35,
          strokeColor: "#F44336",
          strokeOpacity: 1,
          strokeWeight: 2
        })
      )
    );

    const bounds = new maps.LatLngBounds();
    boundary.forEach((point) => bounds.extend(point));
    overlapPaths.forEach((path) => path.forEach((point) => bounds.extend(point)));
    map.fitBounds(bounds);

    return () => shapes.forEach((shape) => shape.setMap(null));
  }, [state, boundary, overlapPaths, hasBoundary]);

  const notice = !GOOGLE_MAPS_API_KEY
    ? MAPS_KEY_MISSING_MESSAGE
    : !hasBoundary
      ? "This property has no survey coordinates, so its boundary cannot be mapped."
      : state === "failed"
        ? "The map could not be loaded. Please check the connection and try again."
        : state !== "ready"
          ? "Loading map…"
          : "";

  return (
    <div>
      <div
        className="rounded-[8px] border border-gray-300 overflow-hidden bg-gray-50"
        style={{ height }}>
        {notice ? (
          <div
            className="w-full h-full flex items-center justify-center p-6 text-center text-gray-600"
            role={state === "failed" ? "alert" : "status"}>
            {notice}
          </div>
        ) : (
          <div ref={container} className="w-full h-full" data-testid="property-map-canvas" />
        )}
      </div>
      <div className="mt-3 flex flex-wrap items-center gap-4 text-sm text-gray-700">
        <span className="flex items-center gap-2">
          <span style={{ background: "#2E7D32" }} className="inline-block h-3 w-3 rounded-sm" />
          This property
        </span>
        {overlapPaths.length > 0 && (
          <span className="flex items-center gap-2">
            <span style={{ background: "#F44336" }} className="inline-block h-3 w-3 rounded-sm" />
            Overlapping registered property
          </span>
        )}
      </div>
    </div>
  );
};
