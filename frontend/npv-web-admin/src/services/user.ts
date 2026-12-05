import { IUser } from "../types";
import { getAxiosInstance } from "./instance";

const serviceName = "user";
// const port = "8592";
const baseUrl = import.meta.env.VITE_API_BASE_URL ?? "https://npv-api.pario.ng/api/v1/";

export const adminLogin = async (data: { username?: string; password?: string; rememberMe?: boolean }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    // url: `${serviceName}/login`,
    url: `${serviceName}/admin/login`,
    method: "POST",
    data
  });

  return response.data;
};

export const createAdmin = async (data: IUser) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `${serviceName}/admin/create`,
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

export const getUserById = async (data: { userId?: string | number }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `${serviceName}/id/${data.userId}`,
    method: "GET"
  });

  return response.data;
};

export const getAllUsers = async (data: { pageSize: number | string; pageNumber: number | string; query?: string; active?: boolean; role?: string; status?: string }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `${serviceName}/all`,
    params: data,
    method: "GET"
  });

  return response.data;
};

export const getAllAdminUsers = async (data: { pageSize: number | string; pageNumber: number | string; query?: string; active?: boolean; role?: string; status?: string }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `${serviceName}/admin/all`,
    params: data,
    method: "GET"
  });

  return response.data;
};

export const getAdminUserById = async (data: { id?: string | number }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `${serviceName}/admin/id/${data?.id}`,
    method: "GET"
  });

  return response.data;
};

export const getAdminUserByEmail = async (data: { email?: string }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `${serviceName}/admin/email/${data?.email}`,
    method: "GET"
  });

  return response.data;
};

export const manageUser = async (data: { userId?: number; activeStatus: boolean }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `${serviceName}/manage`,
    method: "PUT",
    data
  });

  return response.data;
};

export const manageAdminUser = async (data: { userId?: number; activeStatus: boolean }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `${serviceName}/manage-admin`,
    method: "PUT",
    data
  });

  return response.data;
};

export const updateAdminProfile = async (data: { firstName: string; lastName: string; phone: string }) => {
  const response = await getAxiosInstance(baseUrl).put("user/admin/profile", data);
  return response.data;
};

export const changeOwnPassword = async (data: { currentPassword: string; newPassword: string }) => {
  await getAxiosInstance(baseUrl).put("user/admin/password", data);
};
