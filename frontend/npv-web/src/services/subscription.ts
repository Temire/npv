import { isAxiosError } from "axios";
import { getAxiosInstance } from "./instance";

// const port = "8591";
const baseUrl = import.meta.env.VITE_API_BASE_URL ?? "https://npv-api.pario.ng/api/v1/";

export interface AvailableSubscription {
  id: number;
  name: string;
  description: string;
  subscriptionType: string;
  subscriptionCycles: { cycleId: number; subscriptionCycle: string; amount: number }[];
}

export const getSubscriptions = async () => {
  const axiosInstance = getAxiosInstance(baseUrl);
  const response = await axiosInstance({
    url: `/subscription/user/available`,
    method: "GET",
  });

  return response.data as AvailableSubscription[];
};

export interface UserSubscription {
  id: number;
  subscriptionId: number;
  subscriptionCycleId: number;
  subscriptionStartDate: string;
  subscriptionEndDate: string;
  active: boolean;
  status?: string;
  accessEndsAt?: string;
}

export interface SubscriptionPayment {
  checkoutLink?: string;
  transactionRef?: string;
  status: string;
  subscription?: UserSubscription;
}

export const getActiveSubscription = async (userId: number) => {
  try {
    const response = await getAxiosInstance(baseUrl).post<UserSubscription>(`/subscription/user/active/${userId}`);
    return response.data;
  } catch (error) {
    if (isAxiosError(error) && error.response?.status === 404) return null;
    throw error;
  }
};

export const purchaseSubscription = async (data: {
  userId: number; email: string; subscriptionId: number; subscriptionCycleId: number;
}) => (await getAxiosInstance(baseUrl).post<SubscriptionPayment>("/subscription/user/pay", {
  ...data, currency: "NGN", country: "NG"
})).data;

export const verifySubscriptionPayment = async (reference: string) =>
  (await getAxiosInstance(baseUrl).post<SubscriptionPayment>(`/subscription/user/finalize/${encodeURIComponent(reference)}`)).data;

export interface SubscriptionCancellation {
  status: string;
  accessRetainedUntilTermEnd: boolean;
  accessEndsAt: string;
  refundRequested: boolean;
  refundAmount?: number;
  message: string;
}

export const cancelSubscription = async (userId: number) =>
  (await getAxiosInstance(baseUrl).post<SubscriptionCancellation>("/subscription/user/cancel", { userId })).data;

export interface UpgradeQuote {
  creditApplied: number;
  targetPlanAmount: number;
  totalPayable: number;
  surcharge: number;
  targetSearchAllowance: number;
  targetReportAllowance: number;
}

export const getUpgradeQuote = async (userId: number, subscriptionId: number, subscriptionCycleId: number) =>
  (await getAxiosInstance(baseUrl).get<UpgradeQuote>(`/subscription/user/${userId}/upgrade-quote`, {
    params: { subscriptionId, subscriptionCycleId }
  })).data;

export const upgradeSubscription = async (data: {
  userId: number; email: string; subscriptionId: number; subscriptionCycleId: number;
}) => (await getAxiosInstance(baseUrl).post<SubscriptionPayment>("/subscription/user/upgrade", {
  ...data, currency: "NGN", country: "NG"
})).data;
