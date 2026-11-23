import { getAxiosInstance } from "./instance";

const baseUrl = import.meta.env.VITE_API_BASE_URL ?? "https://npv-api.pario.ng/api/v1/";

export const getMySearchStatistics = async () => {
  const axiosInstance = getAxiosInstance(baseUrl);
  const response = await axiosInstance({
    url: "/search/statistics/user",
    method: "GET"
  });
  return response.data;
};
