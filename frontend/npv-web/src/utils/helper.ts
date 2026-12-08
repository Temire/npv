import { Coordinate } from "../types";

export const toBase64 = (file: Blob) => {
  const reader = new FileReader();
  reader.onload = () => {};
  return reader.readAsDataURL(file);
};

// Function to set HTTP-only cookie
export const setHttpOnlyCookie = (
  name: string | number | boolean,
  value: string | number | boolean,
  expirationDays: number
) => {
  console.log(1);
  const expirationDate = new Date();

  console.log(2);

  expirationDate.setDate(expirationDate.getDate() + expirationDays);

  console.log(3);

  const cookieString = `${encodeURIComponent(name)}=${encodeURIComponent(value)}; expires=${expirationDate.toUTCString()}; SameSite=Strict; Secure`;

  console.log(4);

  document.cookie = cookieString;

  console.log(5);
};

export const getFileExtension = (url?: string) => {
  if (!url) return null;

  const allowedExtensions: string[] = [
    "doc",
    "docx",
    "pdf",
    "jpg",
    "jpeg",
    "png"
  ];

  // Remove any query parameters or hash from the URL
  const cleanUrl: string = url.split(/[?#]/)[0];

  // Get the last part of the URL (after the last '/')
  const fileName: string = cleanUrl.split("/").pop() || "";

  // Get the file extension (everything after the last '.')
  const extension: string = fileName.split(".").pop()?.toLowerCase() || "";

  // Check if the extension is in the allowed list
  if (allowedExtensions.includes(extension)) {
    return extension;
  }

  return null;
};

export const getDocumentTypeName = (documentType?: string) => {
  switch (documentType) {
    case "SURVEY_PLAN":
      return "Survey plan";
      break;
    case "PURCHASE_RECEIPT":
      return "Purchase receipt";
      break;
    case "DEED_OF_ASSIGNMENT":
      return "Deed of assignment";
      break;
    case "CERTIFICATE_OF_OCCUPANCY":
      return "Certificate of occupancy";
      break;
    case "CONTRACT_OF_SALE":
      return "Contract of sale";
      break;
    case "OTHER":
      return "Other";
      break;

    default:
      break;
  }
};

export function calculateCenter(
  coordinates: Coordinate[]
): google.maps.LatLngLiteral {
  if (coordinates.length === 0) {
    return { lat: 0, lng: 0 };
  }

  let sumLat = 0;
  let sumLng = 0;
  let count = 0;

  for (const coord of coordinates) {
    const lat = coord.latitude ?? coord.lat;
    const lng = coord.longitude ?? coord.lng;

    if (typeof lat === "number" && typeof lng === "number") {
      sumLat += lat;
      sumLng += lng;
      count++;
    }
  }

  if (count === 0) {
    return { lat: 0, lng: 0 };
  }

  return {
    lat: sumLat / count,
    lng: sumLng / count
  };
}

export const formatImageUrl = (url?: string) => url ?? "";

export const getPropertyTitle = (propertyTitle?: string) => {
  switch (propertyTitle) {
    case "CERTIFICATE_OF_OCCUPANCY":
      return "Certificate of Occupancy";
      break;
    case "DEED_OF_ASSIGNMENT":
      return "Deed of assignment";
      break;
    case "REGISTERED_CONVEYANCE":
      return "Registered conveyance";
      break;
    case "DEED_OF_SUBLEASE":
      return "Deed of sublease";
      break;
    case "GOVERNORS_CONSENT":
      return "Governor's consent";
      break;
    case "STATUTORY_RIGHT_OF_OCCUPANCY":
      return "Statutory right of occupancy";
      break;
    case "MORTGAGE_DEED":
      return "Mortgage deed";
      break;
    case "LAND_USE_ACT_TITLE":
      return "Land use act title";
      break;
    default:
      break;
  }
};
