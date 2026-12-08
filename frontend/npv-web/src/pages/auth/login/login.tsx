import { AxiosError } from "axios";
import { Formik } from "formik";
import * as React from "react";
import * as Yup from "yup";
import { NpvInput } from "../../../components/inputs";
import { Button, IconButton, Checkbox, FormControlLabel } from "@mui/material";
import { DASHBOARD_URL, FORGOT_PASSWORD_URL, SIGNUP_PAGE_URL } from "../../../utils/routes.url";
import { Link, useNavigate } from "react-router-dom";
import { useMutation } from "@tanstack/react-query";
import { userLogin } from "../../../services";
import { useUser } from "../../../context";
import { NpvButton } from "../../../components";
import toast from "react-hot-toast";
import { useAuth } from "../../../context/auth-context";
import { FaEye, FaEyeSlash } from "react-icons/fa6";

interface IUserIdentityDetails { email?: string; password?: string; rememberMe?: boolean; }
const validationSchema = Yup.object().shape({ email: Yup.string().email("Enter a valid email address").required("Email is required"), password: Yup.string().required("Password is required") });

export const Login = () => {
  const navigate = useNavigate();
  const { setUser } = useUser();
  const { setToken, isLoggedIn } = useAuth();
  const [showPassword, setShowPassword] = React.useState(false);
  const [initialValues] = React.useState<IUserIdentityDetails>({ email: "", password: "", rememberMe: false });

  React.useEffect(() => { if (isLoggedIn) navigate(DASHBOARD_URL); }, [isLoggedIn, navigate]);
  const onLoginUser = useMutation({
    mutationKey: ["userLogin"], mutationFn: userLogin,
    onSuccess(data) {
      setUser(data?.user);
      localStorage.setItem("Us_d", JSON.stringify(data?.user));
      setToken(data?.jwt?.token);
      toast.success("Login successful");
      navigate(DASHBOARD_URL);
    },
    onError(error: AxiosError<{ responseMessage: string }>) { toast.error(error?.response?.data?.responseMessage || "We couldn’t sign you in. Please try again."); }
  });

  return (
    <section className="npv-login-card">
      <div className="npv-login-heading"><span className="npv-auth-kicker">WELCOME BACK</span><h2>Sign in to your vault</h2><p>Access your property records and important documents.</p></div>
      <Formik initialValues={initialValues} validationSchema={validationSchema} onSubmit={(values) => onLoginUser.mutate({ ...values, username: values.email })}>
        {({ handleBlur, handleSubmit, handleChange, values: { email, password, rememberMe } }) => (
          <form onSubmit={handleSubmit} className="npv-login-form">
            <NpvInput fullWidth label="Email address" type="email" name="email" placeholder="you@example.com" value={email} onChange={handleChange} onBlur={handleBlur} autoComplete="username" />
            <NpvInput fullWidth label="Password" type={showPassword ? "text" : "password"} name="password" placeholder="Enter your password" value={password} onChange={handleChange} onBlur={handleBlur} autoComplete="current-password" endAdornment={<IconButton aria-label={showPassword ? "Hide password" : "Show password"} onClick={() => setShowPassword((shown) => !shown)} edge="end">{showPassword ? <FaEye /> : <FaEyeSlash />}</IconButton>} />
            <div className="npv-login-options"><span>Your account is protected with secure sign-in.</span><Button variant="text" className="!normal-case" onClick={() => navigate(FORGOT_PASSWORD_URL)}>Forgot password?</Button></div>
            <FormControlLabel control={<Checkbox name="rememberMe" checked={!!rememberMe} onChange={handleChange} />} label="Keep me signed in on this device for 30 days" />
            <NpvButton isFullWidth type="submit" extraClass="!w-full" isDisabled={onLoginUser.isPending} loading={onLoginUser.isPending}>Sign in</NpvButton>
            <p className="npv-login-signup">New to My Property Vault? <Link to={SIGNUP_PAGE_URL}>Create an account</Link></p>
          </form>
        )}
      </Formik>
      <p className="npv-login-privacy"><span aria-hidden="true">▣</span> Your property information stays private and secure.</p>
    </section>
  );
};
