import { getAxiosInstance } from "./instance";

export const getDownloadLink = async (storedUrl: string) => {
  const url = new URL(storedUrl, window.location.origin);
  const fileName = decodeURIComponent(url.pathname.split("/").pop() ?? "");
  const client = getAxiosInstance(import.meta.env.VITE_API_BASE_URL ?? "https://npv-api.pario.ng/api/v1/");
  const response = await client.post<{ fileName: string; fileUrl: string }>("files/download-link", null, { params: { fileName } });
  return response.data;
};
