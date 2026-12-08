import { SubscriptionPlan } from "../types";
import { getAxiosInstance } from "./instance";

const baseUrl = import.meta.env.VITE_API_BASE_URL ?? "https://npv-api.pario.ng/api/v1/";
const serviceName = "subscription";

type PlanResponse = Pick<SubscriptionPlan, "id" | "name" | "description" | "subscriptionType"> & {
  subscriptionCycles: Array<Pick<SubscriptionPlan, "cycleId" | "amount" | "subscriptionCycle">>;
};
const planPayload = (plan: SubscriptionPlan) => ({
  name: plan.name, description: plan.description, amount: plan.amount,
  subscriptionCycle: plan.subscriptionCycle, subscriptionTypeName: plan.subscriptionType,
  cycleId: plan.cycleId
});

export const getAllSubscriptionPlans = async (data: { pageSize: number; pageNumber: number }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `${serviceName}?pageSize=${data?.pageSize}&pageNumber=${data?.pageNumber}`,
    method: "GET"
  });

  return (response.data as PlanResponse[]).flatMap(plan =>
    plan.subscriptionCycles.length ? plan.subscriptionCycles.map(cycle => ({ ...plan, ...cycle })) : [plan]);
};

export const createSubscriptionPlan = async (data: SubscriptionPlan) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `${serviceName}`,
    method: "POST",
    data: planPayload(data)
  });

  return response.data;
};

export const updateSubscriptionPlan = async (data: SubscriptionPlan & { planId?: number }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `${serviceName}/${data?.planId}`,
    method: "PUT",
    data: planPayload(data)
  });

  return response.data;
};

export const deleteSubscriptionPlan = async (data: { planId?: number }) => {
  const axiosInstance = getAxiosInstance(baseUrl);

  const response = await axiosInstance({
    url: `${serviceName}/${data?.planId}`,
    method: "DELETE"
  });

  return response.data;
};

export interface Refund {
  id: number; userEmail: string; userSubscriptionId: number; amount: number; currency: string;
  status: string; reason: string; adminNote?: string;
}
export const getRefunds = async (pageNumber: number, pending: boolean) =>
  (await getAxiosInstance(baseUrl).get<{content: Refund[]; totalPages: number}>(
    'subscription/admin/refunds' + (pending ? '/pending' : ''), {params: {pageNumber, pageSize: 10}})).data;
export const decideRefund = async (id: number, action: 'process' | 'reject' | 'sync', note: string) =>
  (await getAxiosInstance(baseUrl).post<Refund>('subscription/admin/refunds/' + id + '/' + action, {note})).data;
export const raiseRefund = async (userSubscriptionId: number, amount: number | null, reason: string) =>
  (await getAxiosInstance(baseUrl).post<Refund>('subscription/admin/refunds', {userSubscriptionId, amount, reason})).data;
