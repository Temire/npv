import { isAxiosError } from "axios";

/**
 * Reads the service's own message when there is one, otherwise the supplied
 * fallback. Never surfaces a raw stack or status line to the user.
 */
export const errorMessage = (error: unknown, fallback: string): string => {
  if (isAxiosError<{ responseMessage?: string; message?: string }>(error)) {
    const data = error.response?.data;
    const message = data?.responseMessage ?? data?.message;
    if (typeof message === "string" && message.trim().length > 0) return message;
  }
  return fallback;
};
