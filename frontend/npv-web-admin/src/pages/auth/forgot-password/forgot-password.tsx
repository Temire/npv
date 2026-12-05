import { Formik } from "formik";
import * as React from "react";
import * as Yup from "yup";
import { NpvInput } from "../../../components";
import { Button } from "@mui/material";
import { useNavigate } from "react-router-dom";
import { FaChevronLeft } from "react-icons/fa6";
import { useMutation } from "@tanstack/react-query";
import { requestPasswordRecovery } from "../../../services/recovery";
import { errorMessage } from "../../../utils/error-message";
import { PASSWORD_VERIFY_EMAIL_URL } from "../../../utils/routes.url";

const validationSchema = Yup.object().shape({
  email: Yup.string()
    .trim()
    .email("Enter a valid email address")
    .max(100, "Enter a valid email address")
    .required("Email is required")
});

const ForgotPassword = () => {
  const navigate = useNavigate();

  const [initialValues] = React.useState({ email: "" });
  const mutation = useMutation({ mutationFn: requestPasswordRecovery });

  const goBack = () => {
    navigate(-1);
  };
  return (
    <section className="w-full h-[45vh] flex items-center justify-center">
      <div className="w-full max-w-[512px]">
        <Formik
          initialValues={initialValues}
          validationSchema={validationSchema}
          onSubmit={async (values) => {
            const email = values.email.trim().toLowerCase();
            try {
              const challenge = await mutation.mutateAsync({ email });
              // The service answers identically for an unknown address, so the
              // next screen is shown either way and never confirms the account.
              navigate(PASSWORD_VERIFY_EMAIL_URL, {
                state: {
                  email,
                  challengeId: challenge.challengeId,
                  resendAfter: challenge.resendAfter
                }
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
                Forgot your password
              </h2>
              <p className="font-normal text-[#313131] text-[12px] lg:text-[16px] mb-6">
                Don’t worry, happens to all of us. Enter your email below to
                recover your password
              </p>
              <NpvInput
                fullWidth
                label="Email address"
                type="email"
                name="email"
                autoComplete="email"
                placeholder="moyin@gmail.com"
              />
              {mutation.isError && (
                <p role="alert" className="text-[#D32F2F] text-[12px] mt-2">
                  {errorMessage(
                    mutation.error,
                    "We could not start password recovery. Please try again."
                  )}
                </p>
              )}
              <Button
                className="!text-[#F3F3F3] !normal-case !text-[16px] !font-semibold !font-montserrat !w-full !rounded-[12px] !bg-npv_purple !py-4 !mb-10 !mt-6"
                type="submit"
                disabled={isSubmitting}>
                {isSubmitting ? "Sending code…" : "Submit"}
              </Button>
            </form>
          )}
        </Formik>
      </div>
    </section>
  );
};

export default ForgotPassword;
