export const HOME_PAGE_URL = "/";

export const AUTH_PAGE_URL = "/auth";
export const LOGIN_PAGE_URL = "/login";
export const SIGNUP_PAGE_URL = "/signup";

export const COMPLETE_REGISTRATION_URL = "/complete-registration";

export const REG_PERSONAL_DETAILS_URL = `${AUTH_PAGE_URL}/register/user-details`;
export const REG_COMPLETE_URL = `${AUTH_PAGE_URL}/register/complete`;
export const CHOOSE_PLAN_URL = `${AUTH_PAGE_URL}/choose-plan`;

export const FORGOT_PASSWORD_URL = `${AUTH_PAGE_URL}/forgot-password`;
export const PASSWORD_VERIFY_EMAIL_URL = `${FORGOT_PASSWORD_URL}/verify`;
export const SET_PASSWORD_URL = `${FORGOT_PASSWORD_URL}/set`;

export const DASHBOARD_URL = "/dashboard";

export const MY_ASSETS_URL = "/assets";
export const CREATE_ASSET_URL = `${MY_ASSETS_URL}/add`;
export const VIEW_ASSET_URL = `${MY_ASSETS_URL}/view/:propertyId`;
export const RESUBMIT_DOCUMENT_URL = `${MY_ASSETS_URL}/view/:propertyId/resubmit/:documentsToResubmit`;

export const DATA_PORTAL_URL = "/data-portal";

export const SETTINGS_URL = "/settings";

export const SUPPORT_URL = "/support";

// Public: where a certificate of submission's barcode and stamp code are checked. Reachable
// without signing in, because the person checking a certificate is usually not a customer.
export const VERIFY_CERTIFICATE_URL = "/verify-certificate";
