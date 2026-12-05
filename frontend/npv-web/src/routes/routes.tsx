import React from "react";
import { Route, Routes } from "react-router-dom";
import { LandingPageLayout } from "../components/layout/landingPageLayout";
import { LandingPage } from "../pages";
import { LoginAndSignup } from "../pages/auth/loginAndSignup";
import MyAssets from "../pages/dashboard/assets/myAssets";
import Dashboard from "../pages/dashboard/dashboard/dashboard";
import DataPortal from "../pages/dashboard/data-portal/dataPortal";
// import Help from "../pages/dashboard/help/help";
import Settings from "../pages/dashboard/settings/settings";
import {
  DASHBOARD_URL,
  MY_ASSETS_URL,
  DATA_PORTAL_URL,
  SETTINGS_URL,
  SUPPORT_URL,
  CREATE_ASSET_URL,
  AUTH_PAGE_URL,
  FORGOT_PASSWORD_URL,
  PASSWORD_VERIFY_EMAIL_URL,
  SET_PASSWORD_URL,
  CHOOSE_PLAN_URL,
  REG_COMPLETE_URL,
  REG_PERSONAL_DETAILS_URL,
  LOGIN_PAGE_URL,
  SIGNUP_PAGE_URL,
  COMPLETE_REGISTRATION_URL,
  VIEW_ASSET_URL,
  RESUBMIT_DOCUMENT_URL,
  VERIFY_CERTIFICATE_URL
} from "../utils/routes.url";
import { AuthLayout } from "../components/layout/authLayout";
import { Dashboardlayout } from "../components/layout/dashboardlayout";
import CreateAsset from "../pages/dashboard/assets/create-asset/createAsset";
import ForgotPassword from "../pages/auth/forgot-password/forgot-password";
import VerifyEmail from "../pages/auth/forgot-password/verify-email";
import SetNewPassword from "../pages/auth/forgot-password/set-new";
import ChoosePlan from "../pages/auth/chooose-plan";
import PersonalDetails from "../pages/auth/register/registration-step2";
// import CompleteRegistration from "../pages/auth/registration-step3";
import { Login } from "../pages/auth/login/login";
import { SignUp } from "../pages/auth/register/signup";
import { CompleteRegistration } from "../pages/auth/complete-registration/complete-registration";
import { RouteGuard } from "../utils";
import ViewAsset from "../pages/dashboard/assets/view-asset/view-asset";
import ResubmitDocuments from "../pages/dashboard/assets/resubmit-documents/resubmit-documents";
import Support from "../pages/dashboard/support/support";
import VerifyCertificate from "../pages/verify-certificate/verify-certificate";

import { ErrorPage } from "../pages/error/error";

const MainRoutes = () => {
  return (
    <Routes>
      <Route path="*" element={<ErrorPage notFound />} />
      {/* Landing page */}
      <Route element={<LandingPageLayout />}>
        <React.Fragment>
          <Route path="/" element={<LandingPage />} />
        </React.Fragment>
      </Route>

      {/* Public certificate check: where the barcode on a certificate leads. No sign-in,
          because whoever is handed a certificate is usually not a customer. */}
      <Route path={VERIFY_CERTIFICATE_URL} element={<VerifyCertificate />} />

      {/* Auth Screens */}
      <Route element={<AuthLayout />}>
        <React.Fragment>
          <Route path={AUTH_PAGE_URL} element={<LoginAndSignup />} />
          <Route path={LOGIN_PAGE_URL} element={<Login />} />
          <Route path={SIGNUP_PAGE_URL} element={<SignUp />} />
          <Route
            path={COMPLETE_REGISTRATION_URL}
            element={<CompleteRegistration />}
          />

          <Route
            path={REG_PERSONAL_DETAILS_URL}
            element={<PersonalDetails />}
          />
          <Route path={REG_COMPLETE_URL} element={<CompleteRegistration />} />

          <Route path={CHOOSE_PLAN_URL} element={<ChoosePlan />} />

          <Route path={FORGOT_PASSWORD_URL} element={<ForgotPassword />} />
          <Route path={PASSWORD_VERIFY_EMAIL_URL} element={<VerifyEmail />} />
          <Route path={SET_PASSWORD_URL} element={<SetNewPassword />} />
        </React.Fragment>
      </Route>

      {/* Dashboard Screens */}
      <Route element={<RouteGuard />}>
        <Route element={<Dashboardlayout />}>
          <React.Fragment>
            <Route path={DASHBOARD_URL} element={<Dashboard />} />

            <Route path={MY_ASSETS_URL} element={<MyAssets />} />
            <Route path={CREATE_ASSET_URL} element={<CreateAsset />} />
            <Route path={`${VIEW_ASSET_URL}`} element={<ViewAsset />} />
            <Route
              path={`${RESUBMIT_DOCUMENT_URL}`}
              element={<ResubmitDocuments />}
            />
            <Route path={DATA_PORTAL_URL} element={<DataPortal />} />

            <Route path={SETTINGS_URL} element={<Settings />} />

            <Route path={SUPPORT_URL} element={<Support />} />
          </React.Fragment>
        </Route>
      </Route>
    </Routes>
  );
};

export default MainRoutes;
