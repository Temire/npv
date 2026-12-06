/**
 * The small part of the Google Maps browser API this application uses.
 *
 * Declared locally on purpose: the admin app draws two kinds of polygon on one map and does not
 * need a map component library or the full published typings for that.
 */
declare namespace google.maps {
  interface LatLngLiteral {
    lat: number;
    lng: number;
  }

  class LatLngBounds {
    extend(point: LatLngLiteral): LatLngBounds;
    isEmpty(): boolean;
  }

  class Map {
    constructor(element: HTMLElement, options?: Record<string, unknown>);
    fitBounds(bounds: LatLngBounds): void;
    setCenter(position: LatLngLiteral): void;
    setZoom(zoom: number): void;
  }

  class Polygon {
    constructor(options?: Record<string, unknown>);
    setMap(map: Map | null): void;
  }

  class Marker {
    constructor(options?: Record<string, unknown>);
    setMap(map: Map | null): void;
  }
}

interface Window {
  google?: typeof google;
}
