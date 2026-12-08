import { getAxiosInstance } from "./instance";

const baseUrl = import.meta.env.VITE_API_BASE_URL ?? "https://npv-api.pario.ng/api/v1/";

export const getMySearchStatistics = async () => {
  const axiosInstance = getAxiosInstance(baseUrl);
  const response = await axiosInstance({
    url: "/search/statistics/user",
    method: "GET"
  });
  return response.data;
};

/** What the customer has paid for. Reading this spends nothing. */
export interface SearchEntitlement {
  source: "SUBSCRIPTION" | "ONE_TIME_PURCHASE" | "NONE";
  searchAvailable: boolean;
  reportAvailable: boolean;
  searchesRemaining: number;
  reportsRemaining: number;
  searchesUnmetered: boolean;
  reportsUnmetered: boolean;
  resultCap: number;
  userSubscriptionId?: number;
  purchaseReference?: string;
  accessEndsAt?: string;
  message?: string;
}

export const getSearchEntitlement = async () =>
  (await getAxiosInstance(baseUrl).get<SearchEntitlement>("/search/entitlement")).data;

export interface PaidSearchResult {
  id: number;
  title?: string;
  /** The certificate of submission number, so a result can be quoted back and verified. */
  certificateNo?: string;
  city?: string;
  lgaOrProvince?: string;
  state?: string;
  country?: string;
  propertyTitle?: string;
  propertyType?: string;
}

export interface PaidSearch {
  searchId: string;
  keyword: string;
  certificateNumber?: string;
  issuedAt?: string;
  resultCap: number;
  resultCount: number;
  entitlementSource?: string;
  purchaseReference?: string;
  reportAvailable: boolean;
  alreadyIssued: boolean;
  message?: string;
  results: PaidSearchResult[];
}

/**
 * Runs one paid search. The same {@code requestKey} must be sent when retrying a search that
 * failed or whose response was lost: it is what stops a retry being charged as a second search.
 */
export const runPaidSearch = async (
  data: { keyword?: string; certificateNumber?: string; requestKey: string }
) =>
  (await getAxiosInstance(baseUrl).post<PaidSearch>("/search/paid", null, { params: data })).data;

export interface SearchReportProperty {
  id: number;
  title?: string;
  certificateNo?: string;
  buyerFirstName?: string;
  buyerLastName?: string;
  buyerAddress?: string;
  sellerFirstName?: string;
  sellerLastName?: string;
  sellerAddress?: string;
  propertyAddress?: string;
  cost?: number;
  city?: string;
  lgaOrProvince?: string;
  state?: string;
  country?: string;
  closestLandmark?: string;
  uploaderName?: string;
  uploaderAddress?: string;
  relationshipToParties?: string;
  dateOfTransaction?: string;
  approvalStatus?: string;
  propertyTitle?: string;
  propertyType?: string;
}

export interface SearchReport {
  searchId: string;
  paymentReference?: string;
  keyword: string;
  certificateNumber?: string;
  issuedAt: string;
  results: SearchReportProperty[];
}

/** The single report of a paid search's results. Re-requesting it returns the issued copy. */
export const getPaidSearchReport = async (searchId: string) =>
  (await getAxiosInstance(baseUrl).get<SearchReport>("/search/report", { params: { searchId } })).data;

export interface SearchPurchase {
  reference: string;
  checkoutUrl?: string;
  status: string;
  paid: boolean;
}

/** Buys one search plus one report of its results. */
export const startSearchPurchase = async () =>
  (await getAxiosInstance(baseUrl).post<SearchPurchase>("/subscription/user/search-payment")).data;

export const verifySearchPurchase = async (reference: string) =>
  (await getAxiosInstance(baseUrl)
    .post<SearchPurchase>(`/subscription/user/search-payment/${encodeURIComponent(reference)}/verify`)).data;
