export const LOGIN_PAGE_URL = "/login";
// export const SIGNUP_PAGE_URL = "/create-account";

export const FORGOT_PASSWORD_URL = "/forgot-password";
export const PASSWORD_VERIFY_EMAIL_URL = `${FORGOT_PASSWORD_URL}/verify`;
export const SET_PASSWORD_URL = `${FORGOT_PASSWORD_URL}/set`;

export const DASHBOARD_URL = "/";
// export const DASHBOARD_URL = "/dashboard";

export const UPLOAD_MGMNT_URL = `${DASHBOARD_URL}upload-management`;
export const MANAGE_PROPERTY_URL = `${DASHBOARD_URL}properties/:propertyId/manage`;

export const USER_MGMNT_URL = `${DASHBOARD_URL}user-management`;
export const MANAGE_USER_URL = `${DASHBOARD_URL}user/:userId/manage`;

export const ROLE_MGMNT_URL = `${DASHBOARD_URL}admin/roles`;

export const SUBSCRIPTIONS_URL = `${DASHBOARD_URL}subscriptions`;

export const SETTINGS_URL = `${DASHBOARD_URL}settings`;

export const UNAUTHORIZED_URL = "/not-authorized";
