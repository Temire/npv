import { User } from "../types";
import { getAxiosInstance } from "./instance";

const serviceName = "user";
// const port = "8592";
const baseUrl = import.meta.env.VITE_API_BASE_URL ?? "https://npv-api.pario.ng/api/v1/";

export const userLogin = async (data: { username?: string; password?: string; rememberMe?: boolean }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `${serviceName}/login`,
    method: "POST",
    data
  });

  return response.data;
};

export const userRegistrationStep1 = async (data: { firstName?: string; lastName?: string; middleName?: string; email?: string; gender?: string; dialCode?: string; phone?: string; password?: string; confirmPassword?: string }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `${serviceName}/registration/step1`,
    method: "POST",
    data
  });

  return response.data;
};

export const userRegistrationStep2 = async (data: { userId?: number; idType?: string; idNumber?: string; fileUrl?: string }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `${serviceName}/registration/step2`,
    method: "POST",
    data
  });

  return response.data;
};

export const userRegistrationComplete = async (data: { userId?: number; addressLine1?: string; addressLine2?: string; city?: string; state?: string; country?: string; postalCode?: string }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `${serviceName}/registration/complete`,
    method: "POST",
    data
  });

  return response.data;
};

// Get User
export const getUserByEmail = async (data: { userEmail?: string }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `${serviceName}/email/${data.userEmail}`,
    method: "GET"
  });

  return response.data;
};

export const getUserById = async (data: { userId?: number }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `${serviceName}/id/${data.userId}`,
    method: "GET"
  });

  return response.data;
};

export const updateUserDetails = async (data: User & { userId?: number }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `${serviceName}/${data.userId}`,
    method: "PUT",
    data
  });

  return response.data;
};

export const changeOwnPassword = async (data: { currentPassword: string; newPassword: string }) => {
  await getAxiosInstance(baseUrl).put("user/password", data);
};
