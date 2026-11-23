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
