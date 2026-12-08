import { GoogleMap, Polygon, useJsApiLoader } from "@react-google-maps/api";
import React, { useCallback, useMemo, useState } from "react";
import { NpvDialog } from "../../../../components";
import { calculateCenter } from "../../../../utils";
import { GOOGLE_MAPS_API_KEY, MAPS_KEY_MISSING_MESSAGE } from "../../../../config";

interface Coordinate {
  latitude: number;
  longitude: number;
}

interface OverlapMapModalProps {
  isOpen: boolean;
  onClose: () => void;
  searchCoordinates: Coordinate[];
  overlapCoordinates: Coordinate[][];
}

const DEFAULT_ZOOM = 10;

export const OverlapMapModal: React.FC<OverlapMapModalProps> = ({
  isOpen,
  onClose,
  searchCoordinates,
  overlapCoordinates,
}) => {
  const { isLoaded, loadError } = useJsApiLoader({
    id: "google-map-script",
    googleMapsApiKey: GOOGLE_MAPS_API_KEY,
  });

  const [, setMap] = useState<google.maps.Map | null>(null);

  // Combine all coordinates to find the center/bounds
  const allCoordinates = useMemo(() => {
    const flatoverlaps = overlapCoordinates.flat();
    return [...searchCoordinates, ...flatoverlaps];
  }, [searchCoordinates, overlapCoordinates]);

  const center = useMemo(() => {
    if (allCoordinates.length === 0) return { lat: 0, lng: 0 };
    // calculateCenter expects {lat, lng} or {latitude, longitude}
    // Assuming calculateCenter handles the {latitude, longitude} format or we map it
    return calculateCenter(allCoordinates);
  }, [allCoordinates]);

  const onLoad = useCallback(
    (map: google.maps.Map) => {
      const bounds = new window.google.maps.LatLngBounds();
      allCoordinates.forEach((coord) => {
        bounds.extend({ lat: coord.latitude, lng: coord.longitude });
      });
      map.fitBounds(bounds);
      setMap(map);
    },
    [allCoordinates]
  );

  const onUnmount = useCallback(() => {
    setMap(null);
  }, []);

  const mapContainerStyle = {
    width: "100%",
    height: "500px",
  };

  const formatCoords = (coords: Coordinate[]) =>
    coords.map((c) => ({ lat: c.latitude, lng: c.longitude }));

  return (
    <NpvDialog
      title="Overlap Map View"
      details="Visual representation of the overlapping coordinates."
      dialogProps={{
        open: isOpen,
        onClose: onClose,
        maxWidth: "md",
        fullWidth: true,
      }}
    >
      {!GOOGLE_MAPS_API_KEY ? (
        <div className="h-[500px] w-full flex items-center justify-center bg-gray-100 p-6 text-center text-gray-600" role="status">
          {MAPS_KEY_MISSING_MESSAGE}
        </div>
      ) : loadError ? (
        <div className="h-[500px] w-full flex items-center justify-center bg-gray-100 text-center text-gray-600" role="alert">
          The map could not be loaded. Please check the connection and try again.
        </div>
      ) : isLoaded ? (
        <GoogleMap
          mapContainerStyle={mapContainerStyle}
          center={center}
          zoom={DEFAULT_ZOOM}
          onLoad={onLoad}
          onUnmount={onUnmount}
        >
          {/* Search Coordinates - Blue */}
          <Polygon
            paths={formatCoords(searchCoordinates)}
            options={{
              fillColor: "#2196F3",
              fillOpacity: 0.35,
              strokeColor: "#2196F3",
              strokeOpacity: 1,
              strokeWeight: 2,
            }}
          />

          {/* Overlap Coordinates - Red */}
          {overlapCoordinates.map((coords, index) => (
            <Polygon
              key={index}
              paths={formatCoords(coords)}
              options={{
                fillColor: "#F44336",
                fillOpacity: 0.35,
                strokeColor: "#F44336",
                strokeOpacity: 1,
                strokeWeight: 2,
              }}
            />
          ))}
        </GoogleMap>
      ) : (
        <div className="h-[500px] w-full flex items-center justify-center bg-gray-100">
          Loading Map...
        </div>
      )}
    </NpvDialog>
  );
};
