import { Formik } from "formik";
import * as React from "react";
import * as Yup from "yup";
import { NpvInput } from "../../../components/inputs";
import { Button, Checkbox, FormControlLabel, IconButton } from "@mui/material";
import {
  DASHBOARD_URL,
  FORGOT_PASSWORD_URL,
  SIGNUP_PAGE_URL
} from "../../../utils/routes.url";
import { Link, useNavigate } from "react-router-dom";
import { useMutation } from "@tanstack/react-query";
import { userLogin } from "../../../services";
import { useUser } from "../../../context";
import { NpvButton } from "../../../components";
import toast from "react-hot-toast";
import { useAuth } from "../../../context/auth-context";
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
}

const validationSchema = Yup.object().shape({
  email: Yup.string().required("Email is required"),
  password: Yup.string().required("Password is required")
});

export const Login = () => {
  const navigate = useNavigate();
  const { setUser } = useUser();
  const { setToken, isLoggedIn } = useAuth();

  const [showPassword, setShowPassword] = React.useState<boolean>(false);
  const [initialValues] = React.useState<IUserIdentityDetails>({
    email: "",
    password: ""
  });

  React.useEffect(() => {
    if (isLoggedIn) {
      navigate(DASHBOARD_URL);
    }
  }, [isLoggedIn]);

  const onLoginUser = useMutation({
    mutationKey: ["userLogin"],
    mutationFn: userLogin,
    onSuccess(data) {
      /*
       * When the login api call is successful, do the following:
       * -> Log the data
       * -> Save the data local storage and to user context
       * -> Save the token to the cookies
       * -> Save the user details to local storage/ React context so that the userId and other parameters can be retrieved and used in other api calls.
       * -> Check the response for the next registration step and redirect accordingly
       */
      // console.log(data);
      setUser(data?.user);
      localStorage.setItem("Us_d", JSON.stringify(data?.user));
      console.log(data?.jwt?.token)

      const jwtToken = data?.jwt?.token;

      // console.log(jwtToken);

      setToken(jwtToken);

      toast.success("Login Successful");

      navigate(DASHBOARD_URL);
    },
    // eslint-disable-next-line @typescript-eslint/no-explicit-any
    onError(error: any) {
      console.log(error);
      toast.error(error?.response?.data?.responseMessage);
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
              initialValues={initialValues}
              validationSchema={validationSchema}
              onSubmit={async (values) => {
                handleLoginUser(values);
              }}>
              {({
                handleBlur,
                handleSubmit,
                handleChange,
                values: { email, password }
              }) => (
                <form onSubmit={handleSubmit}>
                  <div className="mb-10 text-center">
                    <h2 className="text-[28px] lg:text-[40px] font-semibold text-npv_bold mb-2">
                      Login
                    </h2>
                    <p className="font-medium text-gray-500 text-[14px] lg:text-[16px]">
                      Login to access your vault
                    </p>
                  </div>
                  <div className="flex flex-col gap-4">
                    <NpvInput
                      fullWidth
                      label="Email"
                      type="text"
                      name="email"
                      placeholder="example@email.com"
                      value={email}
                      onChange={handleChange}
                      onBlur={handleBlur}
                    />
                    <NpvInput
                      fullWidth
                      label="Password"
                      type={showPassword ? "text" : "password"}
                      name="password"
                      placeholder="Password"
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
                  <div className="flex justify-between items-center mb-10">
                    <FormControlLabel
                      control={<Checkbox />}
                      label={
                        <p className="text-[14px] font-medium text-[#313131]">
                          Remember me
                        </p>
                      }
                    />
                    <Button
                      variant="text"
                      className="!text-[#FF8682] !normal-case !text-[14px] !font-medium !font-montserrat"
                      onClick={goToForgotPassword}>
                      Forgot Password?
                    </Button>
                  </div>

                  <NpvButton
                    isFullWidth
                    type="submit"
                    extraClass="!w-full"
                    isDisabled={onLoginUser.isPending}
                    loading={onLoginUser.isPending}>
                    Access your vault
                  </NpvButton>
                  <p className="text-[14px] font-medium text-npv_black text-center mt-4">
                    Don't have an account?{" "}
                    <Link
                      className="text-[#FF8682] hover:text-[#FF8682]/75 font-semibold underline"
                      to={SIGNUP_PAGE_URL}>
                      Sign up
                    </Link>
                  </p>

                  {/* <div>
                      <div className="flex items-center gap-5 my-6">
                        <div className="flex-1 w-full h-[0.5px]  bg-npv_grey" />
                        <p className="text-[14px] text-npv_grey">
                          Or login with
                        </p>
                        <div className="flex-1 w-full h-[0.5px]  bg-npv_grey" />
                      </div>

                      <div className="text-center w-full">
                        <div className="flex justify-center">
                          <div className="w-fit min-w-[150px] h-full p-5 border-[0.5px] border-npv_grey rounded-[12px] cursor-pointer flex justify-center gap-5">
                            <img src={google} alt="" className="w-[35px]" />
                          </div>
                        </div>
                      </div>
                    </div> */}
                </form>
              )}
            </Formik>
          </div>
        </div>
      </section>
    </>
  );
};
