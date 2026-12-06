import React, { useCallback, useMemo } from "react";
import { GoogleMap, useJsApiLoader, Polygon, Marker } from "@react-google-maps/api";
import { calculateCenter } from "../../../../../utils";
import { Coordinate } from "../../../../../types";
import { GOOGLE_MAPS_API_KEY, MAPS_KEY_MISSING_MESSAGE } from "../../../../../config";

export interface MapOverlap {
  coordinates: Coordinate[];
  title?: string | null;
  propertyId?: number | null;
}

interface MapProps {
  surveyData?: Coordinate[];
  /** Boundaries of already registered properties this one intersects, drawn in red. */
  overlaps?: MapOverlap[];
  overlapMessage?: string;
}

const DEFAULT_ZOOM = 10;
const MAP_HEIGHT = "500px";

const toLatLng = (coordinates?: Coordinate[]) =>
  (coordinates || [])
    .map((coordinate) => ({
      lat: coordinate.latitude ?? coordinate.lat,
      lng: coordinate.longitude ?? coordinate.lng
    }))
    .filter(
      (coordinate): coordinate is google.maps.LatLngLiteral =>
        typeof coordinate.lat === "number" &&
        typeof coordinate.lng === "number" &&
        Number.isFinite(coordinate.lat) &&
        Number.isFinite(coordinate.lng) &&
        coordinate.lat >= -90 &&
        coordinate.lat <= 90 &&
        coordinate.lng >= -180 &&
        coordinate.lng <= 180
    );

const MapNotice = ({ message, failed }: { message: string; failed?: boolean }) => (
  <div
    className="flex items-center justify-center rounded-lg bg-gray-50 p-6 text-center text-gray-600"
    style={{ height: MAP_HEIGHT }}
    role={failed ? "alert" : "status"}>
    {message}
  </div>
);

const MapCanvas: React.FC<{
  boundary: google.maps.LatLngLiteral[];
  overlapPaths: google.maps.LatLngLiteral[][];
}> = ({ boundary, overlapPaths }) => {
  const { isLoaded, loadError } = useJsApiLoader({
    id: "google-map-script",
    googleMapsApiKey: GOOGLE_MAPS_API_KEY
  });

  const center = useMemo(() => calculateCenter(boundary), [boundary]);

  const onLoad = useCallback(
    (map: google.maps.Map) => {
      const bounds = new window.google.maps.LatLngBounds();
      boundary.forEach((coordinate) => bounds.extend(coordinate));
      overlapPaths.forEach((path) => path.forEach((coordinate) => bounds.extend(coordinate)));
      map.fitBounds(bounds);
    },
    [boundary, overlapPaths]
  );

  if (loadError)
    return <MapNotice failed message="The map could not be loaded. Please check the connection and try again." />;
  if (!isLoaded) return <MapNotice message="Loading map…" />;

  return (
    <GoogleMap
      mapContainerStyle={{ width: "100%", height: MAP_HEIGHT }}
      center={center}
      zoom={DEFAULT_ZOOM}
      onLoad={onLoad}>
      <Polygon
        paths={boundary}
        options={{
          fillColor: "#4bb543",
          fillOpacity: 0.35,
          strokeColor: "#4bb543",
          strokeOpacity: 1,
          strokeWeight: 2
        }}
      />
      {overlapPaths.map((path, index) => (
        <Polygon
          key={index}
          paths={path}
          options={{
            fillColor: "#F44336",
            fillOpacity: 0.35,
            strokeColor: "#F44336",
            strokeOpacity: 1,
            strokeWeight: 2
          }}
        />
      ))}
      <Marker position={center} />
    </GoogleMap>
  );
};

/**
 * Shows where the property is and how its surveyed boundary sits against neighbouring
 * registrations: this property in green, every overlapping registration in red.
 *
 * The overlap message and legend are rendered outside the map, so an owner is still told that
 * their boundary collides with a registered property when the map itself cannot be displayed.
 */
const MapView: React.FC<MapProps> = ({ surveyData, overlaps, overlapMessage }) => {
  const boundary = useMemo(() => toLatLng(surveyData), [surveyData]);
  const overlapPaths = useMemo(
    () => (overlaps || []).map((overlap) => toLatLng(overlap.coordinates)).filter((path) => path.length >= 3),
    [overlaps]
  );

  return (
    <div>
      {!GOOGLE_MAPS_API_KEY ? (
        <MapNotice message={MAPS_KEY_MISSING_MESSAGE} />
      ) : boundary.length < 3 ? (
        <MapNotice message="Survey coordinates are unavailable for this property." />
      ) : (
        <MapCanvas boundary={boundary} overlapPaths={overlapPaths} />
      )}
      <div className="mt-3 flex flex-wrap items-center gap-4 text-sm text-gray-700">
        <span className="flex items-center gap-2">
          <span style={{ background: "#4bb543" }} className="inline-block h-3 w-3 rounded-sm" />
          This property
        </span>
        {overlapPaths.length > 0 && (
          <span className="flex items-center gap-2">
            <span style={{ background: "#F44336" }} className="inline-block h-3 w-3 rounded-sm" />
            Overlapping registered property
          </span>
        )}
      </div>
      {overlapMessage && (
        <p
          className={`mt-2 text-sm font-semibold ${overlapPaths.length > 0 ? "text-[#b3261e]" : "text-gray-600"}`}
          role={overlapPaths.length > 0 ? "alert" : "status"}>
          {overlapMessage}
        </p>
      )}
    </div>
  );
};

export default MapView;
