import { Formik } from "formik";
import * as React from "react";
import * as Yup from "yup";
import { VerificationCode } from "../../../components/inputs/verification-code";
import { Button } from "@mui/material";
import { Navigate, useLocation, useNavigate } from "react-router-dom";
import { FaChevronLeft } from "react-icons/fa6";
import { useMutation } from "@tanstack/react-query";
import {
  requestPasswordRecovery,
  verifyPasswordRecovery
} from "../../../services/recovery";
import { errorMessage } from "../../../utils/error-message";
import {
  FORGOT_PASSWORD_URL,
  LOGIN_PAGE_URL,
  SET_PASSWORD_URL
} from "../../../utils/routes.url";

const validationSchema = Yup.object().shape({
  verification_code: Yup.string()
    .trim()
    .matches(/^[0-9]{6}$/, "Enter the 6-digit code from your email")
    .required("Verification code is required")
});

interface RecoveryState {
  email?: string;
  challengeId?: string;
  resendAfter?: number;
}

const VerifyEmail = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const state = (location.state ?? {}) as RecoveryState;

  const [initialValues] = React.useState({ verification_code: "" });
  const [challengeId, setChallengeId] = React.useState(state.challengeId);
  const [secondsLeft, setSecondsLeft] = React.useState(state.resendAfter ?? 0);

  const verify = useMutation({ mutationFn: verifyPasswordRecovery });
  const resend = useMutation({ mutationFn: requestPasswordRecovery });

  React.useEffect(() => {
    if (secondsLeft <= 0) return;
    const timer = window.setInterval(() => {
      setSecondsLeft((current) => (current <= 1 ? 0 : current - 1));
    }, 1000);
    return () => window.clearInterval(timer);
  }, [secondsLeft]);

  const goBack = () => {
    navigate(LOGIN_PAGE_URL);
  };

  // Reached directly, there is no challenge to verify against.
  if (!state.email || !challengeId) {
    return <Navigate to={FORGOT_PASSWORD_URL} replace />;
  }

  const email = state.email;

  const resendCode = async () => {
    try {
      const challenge = await resend.mutateAsync({ email });
      setChallengeId(challenge.challengeId);
      setSecondsLeft(challenge.resendAfter);
    } catch {
      /* Message rendered from the mutation state below. */
    }
  };

  return (
    <section className="w-full h-[45vh] flex items-center justify-center">
      <div className="w-full max-w-[512px]">
        <Formik
          initialValues={initialValues}
          validationSchema={validationSchema}
          onSubmit={async (values) => {
            try {
              const proof = await verify.mutateAsync({
                challengeId,
                code: values.verification_code.trim()
              });
              navigate(SET_PASSWORD_URL, {
                state: {
                  email,
                  challengeId,
                  resetToken: proof.resetToken
                },
                replace: true
              });
            } catch {
              /* Message rendered from the mutation state below. */
            }
          }}>
          {({ handleSubmit, isSubmitting }) => (
            <form onSubmit={handleSubmit}>
              <Button
                variant="text"
                className="!text-[#313131] !normal-case !text-[14px] !font-medium !font-montserrat !w-fit !mb-4 !flex !items-center !gap-2"
                onClick={goBack}>
                <div>
                  <FaChevronLeft />
                </div>
                Back to login
              </Button>
              <h2 className="font-semibold text-[#313131] text-[24px] lg:text-[40px] mb-4">
                Verify code
              </h2>
              <p className="font-normal text-[#313131] text-[12px] lg:text-[16px] mb-6">
                An authentication code has been sent to {email}.
              </p>
              <VerificationCode name="verification_code" disabled={isSubmitting} />
              {verify.isError && (
                <p role="alert" className="text-[#D32F2F] text-[12px] mt-2">
                  {errorMessage(
                    verify.error,
                    "That code is invalid or expired. Request a new one."
                  )}
                </p>
              )}
              {resend.isError && (
                <p role="alert" className="text-[#D32F2F] text-[12px] mt-2">
                  {errorMessage(
                    resend.error,
                    "We could not send a new code. Please try again."
                  )}
                </p>
              )}
              {resend.isSuccess && !resend.isError && (
                <p role="status" className="text-[#313131] text-[12px] mt-2">
                  A new code has been sent.
                </p>
              )}
              <Button
                className="!text-[#F3F3F3] !normal-case !text-[16px] !font-semibold !font-montserrat !w-full !rounded-[12px] !bg-npv_purple !py-4 !mt-6"
                type="submit"
                disabled={isSubmitting}>
                {isSubmitting ? "Verifying…" : "Submit"}
              </Button>
              <Button
                variant="text"
                className="!text-[#313131] !normal-case !text-[14px] !font-medium !font-montserrat !w-full !mb-10 !mt-2"
                onClick={resendCode}
                disabled={secondsLeft > 0 || resend.isPending}>
                {secondsLeft > 0
                  ? `Resend code in ${secondsLeft}s`
                  : resend.isPending
                    ? "Sending…"
                    : "Resend code"}
              </Button>
            </form>
          )}
        </Formik>
      </div>
    </section>
  );
};

export default VerifyEmail;
