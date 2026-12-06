/* eslint-disable @typescript-eslint/no-explicit-any */
/* eslint-disable @typescript-eslint/no-unused-vars */
import { getAxiosInstance } from "./instance";

// const port = "8591";
const baseUrl = import.meta.env.VITE_API_BASE_URL ?? "https://npv-api.pario.ng/api/v1/";

export const fetchUsersProperties = async (data: any) => {
  if (data?.userId) {
    const axiosInstance = getAxiosInstance(baseUrl);
    const response = await axiosInstance({
      url: `/property/user/${data?.userId}?pageNumber=${data?.pageNumber}&pageSize=${data?.pageSize}`,
      method: "GET",
    });

    return response.data;
  }
};

export const getSingleProperty = async (data: any) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `/property/${data.propertyId}`,
    method: "GET",
  });

  return response.data;
};

export const getSingleDocument = async (data: any) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `/property/document/${data.documentId}`,
    method: "GET",
  });

  return response.data;
};

/** The certificate of submission as a document: statement, documents listed, stamp code. */
export interface CertificateContentData {
  certificateNo: string;
  propertyId: number;
  registeredDate?: string;
  owner?: string;
  registeredBy?: string;
  location?: string;
  statement: string;
  documentsSubmitted: string[];
  signatory: string;
  verificationCode?: string;
  verificationUrl?: string;
}

/** What anyone holding a certificate may check about it. No property details are returned. */
export interface CertificateCheck {
  claimantName?: string;
  certificateNo?: string;
  registeredDate?: string;
  stampVerified: boolean;
}

/**
 * Checks a certificate number, and the stamp code under its barcode when one is given.
 * Public: whoever is handed a certificate is usually not a customer.
 */
export const verifyCertificate = async (certificateNo: string, code?: string) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `/property/certificate/verify/${encodeURIComponent(certificateNo)}`,
    method: "GET",
    params: code ? { code } : undefined,
  });

  return response.data as CertificateCheck;
};

export const getPropertyCertificateContent = async (data: { propertyId?: string }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `/property/certificate/content/property/${data.propertyId}`,
    method: "GET",
  });

  return response.data as CertificateContentData;
};

export const getPropertyCertificate = async (data: any) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `/property/property/certificate/${data.propertyId}`,
    method: "GET",
  });

  return response.data;
};

export const getPropertyReviewHistory = async (data: any) => {
  const axiosInstance = getAxiosInstance(baseUrl);
  const response = await axiosInstance({
    url: `/property/${data.propertyId}/review-history`,
    method: "GET",
  });
  return response.data;
};

export const setPropertyPublicSearchConsent = async (data: { propertyId: string | number; publicSearchConsent: boolean }) => {
  const axiosInstance = getAxiosInstance(baseUrl);
  await axiosInstance({
    url: `/property/${data.propertyId}/public-search-consent`,
    method: "PUT",
    data: { publicSearchConsent: data.publicSearchConsent },
  });
};
export const getPropertyDocuments = async (data: any) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `/property/document/asset/${data.propertyId}`,
    method: "GET",
  });

  return response.data;
};

export const createProperty = async (data: any) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `/property`,
    method: "POST",
    data,
  });

  return response.data;
};

export const resubmitDocuments = async (data: any) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `/property/resubmit/${data?.propertyId}`,
    method: "POST",
    data: data?.payload,
  });

  return response.data;
};

export const getApprovedProperties = async (data: any) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `/property/approved?pageNumber=${data?.pageNumber}&pageSize=${data?.pageSize}`,
    method: "GET",
  });

  return response.data;
};

/** A survey boundary point as the document service returns it. */
export interface StoredCoordinate {
  latitude: number;
  longitude: number;
}

/** A property's own boundary plus every registered boundary it intersects. */
export interface PropertyOverlapData {
  propertyId: number;
  message: string;
  propertyCoordinates: StoredCoordinate[];
  overlaps: {
    propertyId?: number | null;
    title?: string | null;
    approvalStatus?: string | null;
    coordinates: StoredCoordinate[];
  }[];
}

export const getPropertyOverlaps = async (data: { propertyId?: string | number }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `/property/${data.propertyId}/overlaps`,
    method: "GET",
  });

  return response.data as PropertyOverlapData;
};

export const verifyProperty = async (data: any) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `/property/verify`,
    method: "POST",
    data,
  });

  return response.data;
};

// export const

// export const searchProperty = async (data: any) => {
//   const axiosInstance = getAxiosInstance(baseUrl);

//   const response = await axiosInstance({
//     url: `/property/search?searchQuery=${data?.searchQuery}&propertyTitle=${data?.propertyTitle}&lgaOrProvince=${data?.lgaOrProvince}&city=${data?.city}&state=${data?.state}&country=${data?.country}`,
//     method: "GET"
//   });

//   return response.data;
// };

export const searchProperty = async (data: any) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const filteredEntries: any = Object.entries(data).filter(
    ([_key, value]) => value !== null && value !== ""
  );
  const queryString = new URLSearchParams(filteredEntries).toString();
  const url = `/property/search/minimal?${queryString}`;

  const response = await axiosInstance({
    url,
    method: "GET",
  });

  return response.data;
};
