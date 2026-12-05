/* eslint-disable @typescript-eslint/no-explicit-any */
import React, { useCallback, useMemo } from "react";
import {
  GoogleMap,
  useJsApiLoader,
  Polygon,
  Marker
} from "@react-google-maps/api";
import { calculateCenter } from "../../../../../utils";
import { Coordinate } from "../../../../../types";

interface MapProps {
  surveyData: google.maps.LatLngLiteral[];
}

const DEFAULT_ZOOM = 10;

const MapView: React.FC<MapProps> = ({ surveyData }) => {
  const { isLoaded } = useJsApiLoader({
    id: "google-map-script",
    googleMapsApiKey:
      import.meta.env.VITE_GOOGLE_MAPS_KEY ||
      "AIzaSyC8eJfjLGjlcoi27RWB-LPd7_UWQL5lMY0"
  });

  const center = useMemo(() => calculateCenter(surveyData), [surveyData]);

  const coordinates = useMemo(
    () =>
      (surveyData || [])
        .map((coord: Coordinate) => ({
          lat: coord.latitude ?? coord.lat,
          lng: coord.longitude ?? coord.lng
        }))
        .filter(
          (coord) =>
            typeof coord.lat === "number" &&
            typeof coord.lng === "number" &&
            Number.isFinite(coord.lat) &&
            Number.isFinite(coord.lng) &&
            coord.lat >= -90 && coord.lat <= 90 &&
            coord.lng >= -180 && coord.lng <= 180
        ),
    [surveyData]
  );

  const onLoad = useCallback(
    (map: google.maps.Map) => {
      if (coordinates.length > 0) {
        const bounds = new window.google.maps.LatLngBounds();
        coordinates.forEach((coord) => bounds.extend(coord as any));
        map.fitBounds(bounds);
      }
    },
    [coordinates]
  );

  const mapContainerStyle = {
    width: "100%",
    height: "500px"
  };

  if (!isLoaded) return null;

  if (coordinates.length === 0) {
    return (
      <div className="flex h-[500px] items-center justify-center rounded-lg bg-gray-50 text-center text-gray-600">
        Survey coordinates are unavailable for this property.
      </div>
    );
  }

  

  return (
    <GoogleMap
      mapContainerStyle={mapContainerStyle}
      center={center}
      zoom={DEFAULT_ZOOM}
      onLoad={onLoad}
      >
      <Polygon
        paths={coordinates as google.maps.LatLngLiteral[]}
        options={{
          fillColor: "#4bb543",
          fillOpacity: 0.35,
          strokeColor: "#4bb543",
          strokeOpacity: 1,
          strokeWeight: 2
        }}
      />
      <Marker position={center} />
    </GoogleMap>
  );
};

export default MapView;
