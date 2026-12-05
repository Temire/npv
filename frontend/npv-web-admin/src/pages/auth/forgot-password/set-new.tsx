import { Formik } from "formik";
import * as React from "react";
import * as Yup from "yup";
import { NpvInput } from "../../../components";
import { Button } from "@mui/material";
import { Navigate, useLocation, useNavigate } from "react-router-dom";
import { FaChevronLeft } from "react-icons/fa6";
import { useMutation } from "@tanstack/react-query";
import { resetForgottenPassword } from "../../../services/recovery";
import { errorMessage } from "../../../utils/error-message";
import { FORGOT_PASSWORD_URL, LOGIN_PAGE_URL } from "../../../utils/routes.url";

const validationSchema = Yup.object().shape({
  password: Yup.string()
    .required("Password is required")
    .min(8, "Use at least 8 characters")
    .max(72, "Use at most 72 characters"),
  confirmPassword: Yup.string()
    .required("Confirm your new password")
    .oneOf([Yup.ref("password")], "Passwords must match")
});

interface ResetState {
  email?: string;
  challengeId?: string;
  resetToken?: string;
}

const SetNewPassword = () => {
  const navigate = useNavigate();
  const location = useLocation();
  const state = (location.state ?? {}) as ResetState;

  const [initialValues] = React.useState({ password: "", confirmPassword: "" });
  const mutation = useMutation({ mutationFn: resetForgottenPassword });

  const goBack = () => {
    navigate(LOGIN_PAGE_URL);
  };

  // The password can only be set with proof that the emailed code was verified.
  if (!state.challengeId || !state.resetToken) {
    return <Navigate to={FORGOT_PASSWORD_URL} replace />;
  }

  const { challengeId, resetToken } = state;

  return (
    <section className="w-full h-[45vh] flex items-center justify-center">
      <div className="w-full max-w-[512px]">
        <Formik
          initialValues={initialValues}
          validationSchema={validationSchema}
          onSubmit={async (values) => {
            try {
              await mutation.mutateAsync({
                challengeId,
                resetToken,
                newPassword: values.password
              });
              navigate(LOGIN_PAGE_URL, {
                replace: true,
                state: { passwordReset: true }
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
                Set a password
              </h2>
              <p className="font-normal text-[#313131] text-[12px] lg:text-[16px] mb-6">
                Your code has been verified. Please set a new password for your
                account.
              </p>
              <div className="flex flex-col gap-4">
                <NpvInput
                  fullWidth
                  label="Password"
                  type="password"
                  name="password"
                  autoComplete="new-password"
                  placeholder="Enter password"
                />
                <NpvInput
                  fullWidth
                  label="Confirm password"
                  type="password"
                  name="confirmPassword"
                  autoComplete="new-password"
                  placeholder="Enter password"
                />
              </div>
              {mutation.isError && (
                <p role="alert" className="text-[#D32F2F] text-[12px] mt-2">
                  {errorMessage(
                    mutation.error,
                    "We could not set your password. Request a new code and try again."
                  )}
                </p>
              )}

              <Button
                className="!text-[#F3F3F3] !normal-case !text-[16px] !font-semibold !font-montserrat !w-full !rounded-[12px] !bg-npv_purple !py-4 !mb-10 !mt-6"
                type="submit"
                disabled={isSubmitting}>
                {isSubmitting ? "Saving…" : "Set password"}
              </Button>
            </form>
          )}
        </Formik>
      </div>
    </section>
  );
};

export default SetNewPassword;
