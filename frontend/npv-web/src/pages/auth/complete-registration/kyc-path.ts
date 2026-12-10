import {
  DASHBOARD_URL,
  REG_COMPLETE_URL,
  REG_PERSONAL_DETAILS_URL
} from "../../../utils/routes.url";

/**
 * Where a customer continues profile setup, from the status user-service stores:
 * STEP_1 = identity still needed, STEP_2 = identity saved and address needed
 * (the step2 response calls that LAST_STEP), COMPLETED = nothing left.
 */
export const kycPathFor = (status?: string | null) => {
  switch (status) {
    case "COMPLETED":
      return DASHBOARD_URL;
    case "STEP_2":
    case "LAST_STEP":
    case "STEP_3":
      return REG_COMPLETE_URL;
    default:
      return REG_PERSONAL_DETAILS_URL;
  }
};
