import { getAxiosInstance } from "./instance";

const serviceName = "files";
// const port = "8591";
const baseUrl = import.meta.env.VITE_API_BASE_URL ?? "https://npv-api.pario.ng/api/v1/";

export const uploadFile = async (data: { userId?: number; payload: FormData }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `${serviceName}/upload?userId=${data.userId}`,
    method: "POST",
    data: data?.payload
  });

  return response.data;
};

export const getDownloadLink = async (fileUrl: string) => {
  const axiosInstance = getAxiosInstance(baseUrl);
  const fileName = decodeURIComponent(new URL(fileUrl).pathname.split("/").pop() ?? "");
  const response = await axiosInstance({
    url: `${serviceName}/download-link`,
    method: "POST",
    params: { fileName }
  });

  return response.data as { fileName: string; fileUrl: string };
};
