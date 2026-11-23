/* eslint-disable @typescript-eslint/no-explicit-any */
/* eslint-disable @typescript-eslint/no-unused-vars */
import { getAxiosInstance } from "./instance";

// const port = "8591";
const baseUrl = import.meta.env.VITE_API_BASE_URL ?? "https://npv-api.pario.ng/api/v1/";

export const getSubscriptions = async () => {
  const axiosInstance = getAxiosInstance(baseUrl);
  const response = await axiosInstance({
    url: `/subscription/user/available`,
    method: "GET",
  });

  return response.data;
};
