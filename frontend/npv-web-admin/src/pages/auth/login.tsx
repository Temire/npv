import { AxiosError } from "axios";
import { Formik } from "formik";
import * as React from "react";
import * as Yup from "yup";
import { NpvInput } from "../../components/inputs";
import { DASHBOARD_URL, FORGOT_PASSWORD_URL } from "../../utils/routes.url";
import { useNavigate } from "react-router-dom";
import { useUser, useAuth } from "../../context";
import { NpvButton } from "../../components";
import { useMutation } from "@tanstack/react-query";
import toast from "react-hot-toast";
import { adminLogin } from "../../services";
import { Button, IconButton, Checkbox, FormControlLabel } from "@mui/material";
import { FaEye, FaEyeSlash } from "react-icons/fa6";

interface IUserIdentityDetails {
  firstName?: string;
  lastName?: string;
  middleName?: string;
  email?: string;
  gender?: string;
  phone?: string;
  password?: string;
  confirmPassword?: string;
  rememberMe?: boolean;
}

const loginValidationSchema = Yup.object().shape({
  email: Yup.string().required("Email is required"),
  password: Yup.string().required("Password is required")
});

export const Login = () => {
  const navigate = useNavigate();
  const { setUser } = useUser();
  const { setToken, isLoggedIn } = useAuth();

  const [showPassword, setShowPassword] = React.useState<boolean>(false);
  const [initialLoginValues] = React.useState<IUserIdentityDetails>({
    email: "",
    password: "",
    rememberMe: false
  });

  React.useEffect(() => {
    if (isLoggedIn) {
      navigate(DASHBOARD_URL);
    }
  }, [isLoggedIn, navigate]);

  const onLoginUser = useMutation({
    mutationKey: ["userLogin"],
    mutationFn: adminLogin,
    onSuccess(data) {
      setUser(data?.user);
      localStorage.setItem("Us_d", JSON.stringify(data?.user));

      const jwtToken = data?.jwt?.token;

      setToken(jwtToken);

      toast.success("Login Successful");

      navigate(DASHBOARD_URL);
    },
    onError(error: AxiosError<{ responseMessage: string }>) {
      toast.error(error.response?.data?.responseMessage ?? "Unable to log in. Please try again.");
    }
  });

  const handleLoginUser = (values: IUserIdentityDetails) => {
    const payload = { ...values, username: values.email };
    const formattedPayload = { ...payload };
    onLoginUser.mutate(formattedPayload);
  };

  const goToForgotPassword = () => {
    navigate(FORGOT_PASSWORD_URL);
  };

  const togglePassword = () => {
    setShowPassword(!showPassword);
  };

  return (
    <>
      <section className="">
        <div className="h-full max-w-[600px] mx-auto">
          <div className="">
            <Formik
              initialValues={initialLoginValues}
              validationSchema={loginValidationSchema}
              onSubmit={async (values) => {
                handleLoginUser(values);
              }}>
              {({
                handleBlur,
                handleSubmit,
                handleChange,
                values: { email, password, rememberMe }
              }) => (
                <form onSubmit={handleSubmit}>
                  <div className="npv-admin-auth-heading">
                    <h2 className="text-[28px] font-semibold text-npv_bold mb-2">
                      Welcome back
                    </h2>
                    <p className="font-normal text-[#617166] text-[12px]">
                      Sign in to your Nigeria Property Vault workspace.
                    </p>
                  </div>
                  <div className="npv-admin-auth-fields flex flex-col gap-4">
                    <NpvInput
                      fullWidth
                      label="Email address"
                      type="text"
                      name="email"
                      placeholder="Enter email address"
                      value={email}
                      onChange={handleChange}
                      onBlur={handleBlur}
                    />
                    <NpvInput
                      fullWidth
                      label="Password"
                      type={showPassword ? "text" : "password"}
                      name="password"
                      placeholder="Enter password"
                      value={password}
                      onChange={handleChange}
                      onBlur={handleBlur}
                      endAdornment={
                        <>
                          {showPassword ? (
                            <IconButton onClick={togglePassword}>
                              <FaEye className="w-6 h-6 text-app_black" />
                            </IconButton>
                          ) : (
                            <IconButton onClick={togglePassword}>
                              <FaEyeSlash className="w-6 h-6 text-app_black" />
                            </IconButton>
                          )}
                        </>
                      }
                    />
                  </div>
                  <FormControlLabel control={<Checkbox name="rememberMe" checked={!!rememberMe} onChange={handleChange} />} label="Keep me signed in on this device for 30 days" />

                  <div className="flex justify-end mt-4">
                    <Button
                      variant="text"
                      className="!normal-case !text-[14px] !font-medium !font-montserrat"
                      onClick={goToForgotPassword}>
                      Forgot password?
                    </Button>
                  </div>

                  <NpvButton
                    isFullWidth
                    type="submit"
                    extraClass="!w-full !mt-10"
                    isDisabled={onLoginUser.isPending}
                    loading={onLoginUser.isPending}>
                    Sign in
                  </NpvButton>
                </form>
              )}
            </Formik>
          </div>
        </div>
      </section>
    </>
  );
};
