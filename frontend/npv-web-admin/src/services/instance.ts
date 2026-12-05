import axios from "axios";
import { endSession, ensureSession, readSession } from "./session";

export const getAxiosInstance = (baseUrl: string) => {
  const instance = axios.create({ baseURL: baseUrl, withCredentials: false, headers: { "Content-Type": "application/json" } });
  instance.interceptors.request.use(async config => {
    // Public sign-in/recovery calls must remain usable after a session has ended.
    const publicRequest = /\/(login|registration|recovery)(\/|$)/.test("/" + config.url);
    if (!publicRequest) {
      const hadSession = !!readSession();
      const token = await ensureSession();
      if (hadSession && !token) throw new axios.CanceledError("Your session has ended. Please sign in again.");
      if (token) config.headers.Authorization = `Bearer ${token}`;
    }
    if (config.data instanceof FormData) config.headers["Content-Type"] = "multipart/form-data";
    return config;
  });
  instance.interceptors.response.use(response => response, error => {
    const sentToken = error.config?.headers?.Authorization;
    const currentToken = readSession()?.token;
    const expired = error.response?.status === 401 ||
      (error.response?.status === 500 && error.response?.data?.responseMessage?.startsWith("JWT expired at"));
    if (expired && currentToken && sentToken === `Bearer ${currentToken}`) endSession();
    return Promise.reject(error);
  });
  return instance;
};
