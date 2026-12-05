import React from "react";
import { Route, Routes } from "react-router-dom";
import {
  DASHBOARD_URL,
  LOGIN_PAGE_URL,
  SUBSCRIPTIONS_URL,
  UPLOAD_MGMNT_URL,
  MANAGE_PROPERTY_URL,
  USER_MGMNT_URL,
  SETTINGS_URL,
  MANAGE_USER_URL,
  ROLE_MGMNT_URL,
  UNAUTHORIZED_URL,
  FORGOT_PASSWORD_URL,
  PASSWORD_VERIFY_EMAIL_URL,
  SET_PASSWORD_URL,
} from "../utils/routes.url";
import { RouteGuard } from "../utils";
import {
  Home,
  PropertyManagement,
  Settings,
  UserManagement,
  Subscriptions,
  ManageProperty,
  ManageUser,
  RoleManagement,
} from "../pages/app";
import { Login } from "../pages/auth";
import ForgotPassword from "../pages/auth/forgot-password/forgot-password";
import VerifyEmail from "../pages/auth/forgot-password/verify-email";
import SetNewPassword from "../pages/auth/forgot-password/set-new";
import { AuthLayout, Dashboardlayout } from "../components";
import { UnauthorizedPage } from "../pages/unauthorized";
import { Roles } from "../types/enums";
import { withAuthorization } from "../hoc";
import { useUser } from "../context";

// Keep route component identities stable across session and profile updates.
const RoleManagementWithAuthorization = withAuthorization([
  Roles.SUPER_ADMIN,
])(RoleManagement);

// User
const UserManagementWithAuthorization = withAuthorization([
  Roles.ADMIN_USER_MGT,
  Roles.SUPER_ADMIN,
])(UserManagement);
const ManageUserWithAuthorization = withAuthorization([
  Roles.ADMIN_USER_MGT,
  Roles.SUPER_ADMIN,
])(ManageUser);

// Property
const PropertyManagementWithAuthorization = withAuthorization([
  Roles.ADMIN_PROPERTY_MGT,
  Roles.SUPER_ADMIN,
])(PropertyManagement);
const ManagePropertyWithAuthorization = withAuthorization([
  Roles.ADMIN_PROPERTY_MGT,
  Roles.SUPER_ADMIN,
])(ManageProperty);

const MainRoutes = () => {
  const { user } = useUser();
  const userRole = user?.role;

  return (
    <Routes>
      {/* Login and Sign-up Screens */}
      <Route element={<AuthLayout />}>
        <React.Fragment>
          <Route path={LOGIN_PAGE_URL} element={<Login />} />
          {/* <Route path={SIGNUP_PAGE_URL} element={<SignUp />} /> */}

          {/* Administrator password recovery */}
          <Route path={FORGOT_PASSWORD_URL} element={<ForgotPassword />} />
          <Route path={PASSWORD_VERIFY_EMAIL_URL} element={<VerifyEmail />} />
          <Route path={SET_PASSWORD_URL} element={<SetNewPassword />} />
        </React.Fragment>
      </Route>

      {/* Dashboard Screens */}
      <Route element={<RouteGuard />}>
        <Route element={<Dashboardlayout />}>
          <React.Fragment>
            <Route path={DASHBOARD_URL} element={<Home />} />

            {/* User */}
            <Route
              path={USER_MGMNT_URL}
              element={<UserManagementWithAuthorization userRole={userRole} />}
            />
            <Route
              path={MANAGE_USER_URL}
              element={<ManageUserWithAuthorization userRole={userRole} />}
            />

            {/* Property */}
            <Route
              path={UPLOAD_MGMNT_URL}
              element={
                <PropertyManagementWithAuthorization userRole={userRole} />
              }
            />
            <Route
              path={MANAGE_PROPERTY_URL}
              element={<ManagePropertyWithAuthorization userRole={userRole} />}
            />

            {/* Subscriptions */}
            <Route path={SUBSCRIPTIONS_URL} element={<Subscriptions />} />

            {/* Roles */}
            <Route
              path={ROLE_MGMNT_URL}
              element={<RoleManagementWithAuthorization userRole={userRole} />}
            />

            {/* Settings */}
            <Route path={SETTINGS_URL} element={<Settings />} />
          </React.Fragment>
        </Route>
      </Route>

      {/* Unauthorized */}
      <Route path={UNAUTHORIZED_URL} element={<UnauthorizedPage />} />
    </Routes>
  );
};

export default MainRoutes;
