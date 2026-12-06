import { getAxiosInstance } from "./instance";

// const port = "8591";
const baseUrl = import.meta.env.VITE_API_BASE_URL ?? "https://npv-api.pario.ng/api/v1/";

export const getAllProperties = async (data: { pageSize: number | string; pageNumber: number | string; query?: string; active?: boolean; role?: string; status?: string }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `/property`,
    params: data,
    method: "GET"
  });

  return response.data;
};

export const getApprovedProperties = async () => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `/property/approved`,
    method: "GET"
  });

  return response.data;
};

/** A survey boundary point as the document service returns it. */
export interface StoredCoordinate {
  latitude: number;
  longitude: number;
}

/** A property's own surveyed boundary plus every registered boundary it intersects. */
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
    method: "GET"
  });

  return response.data as PropertyOverlapData;
};

export const getSingleProperty = async (data: { propertyId?: string | number }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `/property/${data.propertyId}`,
    method: "GET"
  });

  return response.data;
};

export const getPropertyDocuments = async (data: { propertyId?: string | number }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `/property/document/asset/${data.propertyId}`,
    method: "GET"
  });

  return response.data;
};

export const propertyApproval = async (data: { propertyId?: string | number; status: string; propertyDocuments: string[]; rejectionReason: string }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `/property/approval`,
    method: "POST",
    data
  });

  return response.data;
};

export const getUserProperties = async (data: { userId?: string | number; pageSize: number | string; pageNumber: number | string }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `/property/user/${data.userId}?pageSize=${data?.pageSize}&pageNumber=${data?.pageNumber}`,
    method: "GET"
  });

  return response.data;
};

export interface PropertyReviewEvent { id: number; status: string; reason?: string; createdAt?: string; }
export const getPropertyReviewHistory = async ({ propertyId }: { propertyId?: string }) => {
  const response = await getAxiosInstance(baseUrl).get<PropertyReviewEvent[]>(`/property/${propertyId}/review-history`);
  return response.data;
};
