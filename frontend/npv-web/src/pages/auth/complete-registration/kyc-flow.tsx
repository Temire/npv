import * as React from "react";
import { Navigate } from "react-router-dom";
import { useAuth, useUser } from "../../../context";
import {
  LOGIN_PAGE_URL,
  REG_COMPLETE_URL,
  REG_PERSONAL_DETAILS_URL
} from "../../../utils/routes.url";
import { kycPathFor } from "./kyc-path";

type KycStep = "identity" | "address";

const ProfilePending = ({ failed }: { failed: boolean }) =>
  failed ? (
    <p role="alert" className="text-center">
      We couldn't load your profile. Refresh the page to try again.
    </p>
  ) : (
    <p aria-busy="true" className="text-center">
      Loading your profile…
    </p>
  );

const stepPath: Record<KycStep, string> = {
  identity: REG_PERSONAL_DETAILS_URL,
  address: REG_COMPLETE_URL
};

/**
 * Shows a KYC form only when it is the customer's current step, so a saved step is
 * never asked for again and a later step cannot be opened before an earlier one.
 */
export const KycStepGate = ({
  step,
  children
}: {
  step: KycStep;
  children: React.ReactNode;
}) => {
  const { isLoggedIn } = useAuth();
  const { user, error_fetching_user } = useUser();

  if (!isLoggedIn) return <Navigate to={LOGIN_PAGE_URL} replace />;

  if (!user?.id) return <ProfilePending failed={!!error_fetching_user} />;

  const target = kycPathFor(user.registrationStatus);
  if (target !== stepPath[step]) return <Navigate to={target} replace />;

  return <>{children}</>;
};

/** Entry point for "complete my profile": sends the customer to their current step. */
export const CompleteRegistration = () => {
  const { isLoggedIn } = useAuth();
  const { user, error_fetching_user } = useUser();

  if (!isLoggedIn) return <Navigate to={LOGIN_PAGE_URL} replace />;
  if (!user?.id) return <ProfilePending failed={!!error_fetching_user} />;
  return <Navigate to={kycPathFor(user.registrationStatus)} replace />;
};
