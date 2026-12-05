import { getAxiosInstance } from "./instance";

const serviceName = "user";
const baseUrl = import.meta.env.VITE_API_BASE_URL ?? "https://npv-api.pario.ng/api/v1/";

export interface RecoveryChallenge {
  /** Identifies the emailed code. Required by every later step. */
  challengeId: string;
  expiresIn: number;
  resendAfter: number;
}

export interface RecoveryProof {
  /** Single-use proof that the code was verified. Required to set a password. */
  resetToken: string;
}

/**
 * Starts recovery. The service answers the same way whether or not the address
 * has an account, so the response must not be used to tell the caller.
 */
export const requestPasswordRecovery = async (data: {
  email: string;
}): Promise<RecoveryChallenge> => {
  const response = await getAxiosInstance(baseUrl).post(
    `${serviceName}/recovery/request`,
    data
  );
  return response.data;
};

export const verifyPasswordRecovery = async (data: {
  challengeId: string;
  code: string;
}): Promise<RecoveryProof> => {
  const response = await getAxiosInstance(baseUrl).post(
    `${serviceName}/recovery/verify`,
    data
  );
  return response.data;
};

export const resetForgottenPassword = async (data: {
  challengeId: string;
  resetToken: string;
  newPassword: string;
}): Promise<void> => {
  await getAxiosInstance(baseUrl).post(`${serviceName}/recovery/reset`, data);
};
