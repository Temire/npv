import { getAxiosInstance } from "./instance";
const api = () => getAxiosInstance(import.meta.env.VITE_API_BASE_URL ?? "https://npv-api.pario.ng/api/v1/");
export type Preferences = { news: boolean; research: boolean; reminders: boolean; propertyClicks: boolean; activities: boolean };
export const getSupportSettings = async (): Promise<{ email: string }> => (await api().get("user/support/settings")).data;
export const saveSupportSettings = async (email: string): Promise<{ email: string }> => (await api().put("user/support/settings", { email })).data;
export const sendSupportMessage = async (message: { name: string; email: string; message: string }) => { await api().post("user/support/messages", message); };
export const getPreferences = async (): Promise<Preferences> => (await api().get("user/preferences")).data;
export const savePreferences = async (preferences: Preferences): Promise<Preferences> => (await api().put("user/preferences", preferences)).data;
