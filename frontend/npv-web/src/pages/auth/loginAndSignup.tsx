import { Formik } from "formik";
import * as React from "react";
import * as Yup from "yup";
import { NpvInput, NpvSelect } from "../../components/inputs";
import { Button, Checkbox, FormControlLabel, Tab } from "@mui/material";
import google from "../../assets/icons/google.svg";
import { genders } from "../../config/data";
import { DASHBOARD_URL, FORGOT_PASSWORD_URL } from "../../utils/routes.url";
import { useNavigate } from "react-router-dom";
import { useMutation } from "@tanstack/react-query";
import { userLogin, userRegistrationStep1 } from "../../services";
// import { RegistrationStatus } from "../../types/enums";
import { useUser } from "../../context";
import { NpvButton } from "../../components";
import toast from "react-hot-toast";
import { useAuth } from "../../context/auth-context";
import { NpvTabs } from "../../components/tabs/npvTabs";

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

const loginValidationSchema = Yup.object().shape({
  email: Yup.string().required("Email is required"),
  password: Yup.string().required("Password is required")
});

const signupValidationSchema = Yup.object().shape({
  firstName: Yup.string().required("First name is required"),
  lastName: Yup.string().required("Last name is required"),
  email: Yup.string().required("Email is required"),
  // phone: Yup.string().required("Phone number is required"),
  phone: Yup.string()
    .matches(
      /^$|234[0-9]{10,15}/,
      "Phone number must start with 234 as must be at least 11 digits."
    )
    .required("Phone number is required"),
  gender: Yup.string().required("Gender is required"),
  password: Yup.string().required("Password is required"),
  confirmPassword: Yup.string()
    .required("Confirm Password")
    .oneOf([Yup.ref("password")], "Password must match")
});

export const LoginAndSignup = () => {
  const navigate = useNavigate();
  const { user, setUser } = useUser();
  const { setToken, isLoggedIn } = useAuth();
  const [tabView, setTabView] = React.useState<string>("Login");
  const [initialLoginValues] = React.useState<IUserIdentityDetails>({
    email: "",
    password: ""
  });

  const [initialSignupValues] = React.useState<IUserIdentityDetails>({
    firstName: "",
    lastName: "",
    middleName: "",
    email: "",
    gender: "",
    phone: "",
    password: "",
    confirmPassword: ""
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
      console.log(data);
      setUser(data?.user);
      localStorage.setItem("Us_d", JSON.stringify(data?.user));

      const jwtToken = data?.jwt?.token;
      // const expirationDays = 7;

      console.log(jwtToken);

      setToken(jwtToken);

      // checkRegStatus(data.user?.registrationStatus);

      toast.success("Login Successful");

      navigate(DASHBOARD_URL);
    },
    onError(error: any) {
      console.log(error);
      toast.error(error.response?.data?.responseMessage);
    }
  });

  const onRegisterUserStep1 = useMutation({
    mutationKey: ["userRegistrationStep1"],
    mutationFn: userRegistrationStep1,
    onSuccess(data) {
      /*
       * When the first registration step is complete, do the following:
       * -> Show a toast notifier
       * -> Save the user details to local storage/ React context so that the userId and other parameters can be retrieved and used in other api calls.
       * -> Check the response for the next registration step and redirect accordingly
       */

      console.log(data);

      toast.success("Registration Successful; You can now login.");

      localStorage.setItem("S1_d", data);
      setUser({ ...user, id: data?.userId });
      // goToNextRegistrationPage(data.nextStep, "signup");
    },
    onError(error: any) {
      /*
       * In a failure scenario, handle the error as well;
       */

      console.log(error);
      toast.error(error?.response?.data?.responseMessage);
    }
  });

  const handleLoginUser = (values: IUserIdentityDetails) => {
    const payload = { ...values, username: values.email };
    const formattedPayload = { ...payload };
    onLoginUser.mutate(formattedPayload);
  };

  const handleRegisterUser = (values: IUserIdentityDetails) => {
    onRegisterUserStep1.mutate(values);
    // console.log(values);
  };

  const goToForgotPassword = () => {
    navigate(FORGOT_PASSWORD_URL);
  };

  const handleTabViewChange = (
    _event: React.SyntheticEvent,
    newValue: string
  ) => {
    setTabView(newValue);
  };

  // const goToNextRegistrationPage = (nextStep: string, callType: string) => {
  //   switch (nextStep) {
  //     case RegistrationStatus.STEP_1:
  //       break;
  //     case RegistrationStatus.STEP_2:
  //       navigate(REG_PERSONAL_DETAILS_URL);
  //       break;
  //     case RegistrationStatus.LAST_STEP:
  //       navigate(REG_COMPLETE_URL);
  //       break;
  //     case RegistrationStatus.COMPLETED:
  //       if (callType == "login") {
  //         navigate(DASHBOARD_URL);
  //       } else if (callType == "signup") {
  //         navigate(CHOOSE_PLAN_URL);
  //       }
  //       break;
  //     default:
  //       break;
  //   }
  // };

  // const checkRegStatus = (nextStep: string) => {
  //   switch (nextStep) {
  //     case RegistrationStatus.STEP_1:
  //       navigate(REG_PERSONAL_DETAILS_URL);
  //       break;
  //     case RegistrationStatus.STEP_2:
  //       navigate(REG_COMPLETE_URL);
  //       break;
  //     case RegistrationStatus.LAST_STEP:
  //       navigate(DASHBOARD_URL);
  //       break;
  //     case RegistrationStatus.COMPLETED:
  //       navigate(DASHBOARD_URL);
  //       break;
  //     default:
  //       break;
  //   }
  // };

  return (
    <>
      <section className="hidden lg:block">
        <div className="h-full">
          <div className="grid grid-cols-2 divide-x">
            <div className="pr-14">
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
                  values: { email, password }
                }) => (
                  <form onSubmit={handleSubmit}>
                    <div className="mb-10">
                      <h2 className="text-[40px] font-semibold text-npv_bold mb-2">
                        Login
                      </h2>
                      <p className="font-normal text-[#313131] text-[16px]">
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
                        type="password"
                        name="password"
                        placeholder="Password"
                        value={password}
                        onChange={handleChange}
                        onBlur={handleBlur}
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
                      isDisabled={
                        onRegisterUserStep1.isPending || onLoginUser.isPending
                      }
                      loading={onLoginUser.isPending}>
                      Access your vault
                    </NpvButton>

                    <div>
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
                    </div>
                  </form>
                )}
              </Formik>
            </div>
            {/* <div className="w-[1px] h-full bg-npv_black/55" /> */}
            <div className="pl-14">
              <Formik
                initialValues={initialSignupValues}
                validationSchema={signupValidationSchema}
                onSubmit={async (values) => {
                  handleRegisterUser(values);
                }}>
                {({
                  handleBlur,
                  handleSubmit,
                  handleChange,
                  setFieldValue,
                  values: {
                    firstName,
                    lastName,
                    middleName,
                    email,
                    gender,
                    phone,
                    password,
                    confirmPassword
                  }
                }) => (
                  <form onSubmit={handleSubmit}>
                    <div className="mb-10">
                      <h2 className="text-[40px] font-semibold text-npv_bold mb-2">
                        Sign up
                      </h2>
                      <p className="font-normal text-[#313131] text-[16px]">
                        Let’s get you all st up so you can access your personal
                        account.
                      </p>
                    </div>
                    <div className="flex flex-col gap-4">
                      <div className="flex flex-wrap gap-5">
                        <div className="w-[calc(50%-10px)]">
                          <NpvInput
                            fullWidth
                            label="First name"
                            type="text"
                            name="firstName"
                            placeholder="James"
                            value={firstName}
                            onChange={handleChange}
                            onBlur={handleBlur}
                          />
                        </div>
                        <div className="w-[calc(50%-10px)]">
                          <NpvInput
                            fullWidth
                            label="Last name"
                            type="text"
                            name="lastName"
                            placeholder="Okeniyi"
                            value={lastName}
                            onChange={handleChange}
                            onBlur={handleBlur}
                          />
                        </div>
                        <div className="w-[calc(50%-10px)]">
                          <NpvInput
                            fullWidth
                            label="Middle name"
                            type="text"
                            name="middleName"
                            placeholder="Kojo"
                            value={middleName}
                            onChange={handleChange}
                            onBlur={handleBlur}
                          />
                        </div>
                        <div className="w-[calc(50%-10px)]">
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
                        </div>

                        <div className="w-[calc(50%-10px)]">
                          <NpvSelect
                            label="Gender"
                            type="text"
                            name="gender"
                            placeholder="Select gender"
                            value={gender}
                            onChange={handleChange}
                            onBlur={handleBlur}
                            useValue
                            hasObjects
                            selectableObjects={genders}
                          />
                        </div>
                        <div className="w-[calc(50%-10px)]">
                          <NpvInput
                            fullWidth
                            label="Phone number"
                            type="text"
                            name="phone"
                            placeholder="+234-812-3456-789"
                            value={phone}
                            onChange={(e: any) => {
                              const { value } = e.target;
                              const formattedValue = value.replace(/\D/g, "");
                              const newValue = formattedValue.startsWith("234")
                                ? formattedValue
                                : "234" + formattedValue;
                              setFieldValue("phone", newValue);
                              // handleChange();
                            }}
                            onBlur={handleBlur}
                          />
                        </div>
                      </div>
                      {/* <NpvInput
                        fullWidth
                        label="Email"
                        type="text"
                        name="email"
                        placeholder="example@email.com"
                        value={email}
                        onChange={handleChange}
                        onBlur={handleBlur}
                      /> */}
                      <NpvInput
                        fullWidth
                        label="Password"
                        type="password"
                        name="password"
                        placeholder="Password"
                        value={password}
                        onChange={handleChange}
                        onBlur={handleBlur}
                      />
                      <NpvInput
                        fullWidth
                        label="Confirm password"
                        type="password"
                        name="confirmPassword"
                        placeholder="Confirm password"
                        value={confirmPassword}
                        onChange={handleChange}
                        onBlur={handleBlur}
                      />
                    </div>
                    <div className="flex justify-between items-center mb-10">
                      <FormControlLabel
                        control={<Checkbox />}
                        label={
                          <p className="text-[14px] font-medium text-[#313131]">
                            I agree to all the{" "}
                            <a
                              href="#"
                              className="font-semibold text-[#FF8682] no-underline">
                              Terms
                            </a>{" "}
                            and{" "}
                            <a
                              href="#"
                              className="font-semibold text-[#FF8682] no-underline">
                              Privacy Policies
                            </a>{" "}
                          </p>
                        }
                      />
                    </div>

                    <NpvButton
                      isFullWidth
                      type="submit"
                      extraClass="!w-full"
                      isDisabled={
                        onRegisterUserStep1.isPending || onLoginUser.isPending
                      }
                      loading={onRegisterUserStep1.isPending}>
                      Create your vault
                    </NpvButton>

                    <div>
                      <div className="flex items-center gap-5 my-6">
                        <div className="flex-1 w-full h-[0.5px]  bg-npv_grey" />
                        <p className="text-[14px] text-npv_grey">
                          Or sign up with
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
                    </div>
                  </form>
                )}
              </Formik>
            </div>
          </div>
        </div>
      </section>
      <section className="block lg:hidden mt-10">
        <div className="h-full">
          <div>
            <NpvTabs
              value={tabView}
              handleChange={handleTabViewChange}
              label="Mobile Login View"
              centered>
              <Tab value={"Login"} label="Login" />
              <Tab value={"SignUp"} label="Sign up" />
            </NpvTabs>
          </div>
          <div className="mt-6">
            {tabView == "Login" && (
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
                    values: { email, password }
                  }) => (
                    <form onSubmit={handleSubmit}>
                      <div className="">
                        <h2 className="text-[40px] font-semibold text-npv_bold mb-2">
                          Login
                        </h2>
                        <p className="font-normal text-[#313131] text-[16px]">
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
                          type="password"
                          name="password"
                          placeholder="Password"
                          value={password}
                          onChange={handleChange}
                          onBlur={handleBlur}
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
                        isDisabled={
                          onRegisterUserStep1.isPending || onLoginUser.isPending
                        }
                        loading={onLoginUser.isPending}>
                        Access your vault
                      </NpvButton>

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
            )}
            {tabView == "SignUp" && (
              <div className="">
                <Formik
                  initialValues={initialSignupValues}
                  validationSchema={signupValidationSchema}
                  onSubmit={async (values) => {
                    handleRegisterUser(values);
                  }}>
                  {({
                    handleBlur,
                    handleSubmit,
                    handleChange,
                    setFieldValue,
                    values: {
                      firstName,
                      lastName,
                      middleName,
                      email,
                      gender,
                      phone,
                      password,
                      confirmPassword
                    }
                  }) => (
                    <form onSubmit={handleSubmit}>
                      <div className="">
                        <h2 className="text-[40px] font-semibold text-npv_bold mb-2">
                          Sign up
                        </h2>
                        <p className="font-normal text-[#313131] text-[16px]">
                          Let’s get you all st up so you can access your
                          personal account.
                        </p>
                      </div>
                      <div className="flex flex-col gap-4">
                        <div className="flex flex-wrap gap-5">
                          <div className="w-[calc(50%-10px)]">
                            <NpvInput
                              fullWidth
                              label="First name"
                              type="text"
                              name="firstName"
                              placeholder="James"
                              value={firstName}
                              onChange={handleChange}
                              onBlur={handleBlur}
                            />
                          </div>
                          <div className="w-[calc(50%-10px)]">
                            <NpvInput
                              fullWidth
                              label="Last name"
                              type="text"
                              name="lastName"
                              placeholder="Okeniyi"
                              value={lastName}
                              onChange={handleChange}
                              onBlur={handleBlur}
                            />
                          </div>
                          <div className="w-[calc(50%-10px)]">
                            <NpvInput
                              fullWidth
                              label="Middle name"
                              type="text"
                              name="middleName"
                              placeholder="Kojo"
                              value={middleName}
                              onChange={handleChange}
                              onBlur={handleBlur}
                            />
                          </div>
                          <div className="w-[calc(50%-10px)]">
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
                          </div>

                          <div className="w-[calc(50%-10px)]">
                            <NpvSelect
                              label="Gender"
                              type="text"
                              name="gender"
                              placeholder="Select gender"
                              value={gender}
                              onChange={handleChange}
                              onBlur={handleBlur}
                              useValue
                              hasObjects
                              selectableObjects={genders}
                            />
                          </div>
                          <div className="w-[calc(50%-10px)]">
                            <NpvInput
                              fullWidth
                              label="Phone number"
                              type="text"
                              name="phone"
                              placeholder="+234-812-3456-789"
                              value={phone}
                              onChange={(e: any) => {
                                const { value } = e.target;
                                const formattedValue = value.replace(/\D/g, "");
                                const newValue = formattedValue.startsWith(
                                  "234"
                                )
                                  ? formattedValue
                                  : "234" + formattedValue;
                                setFieldValue("phone", newValue);
                                // handleChange();
                              }}
                              onBlur={handleBlur}
                            />
                          </div>
                        </div>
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
                          type="password"
                          name="password"
                          placeholder="Password"
                          value={password}
                          onChange={handleChange}
                          onBlur={handleBlur}
                        />
                        <NpvInput
                          fullWidth
                          label="Confirm password"
                          type="password"
                          name="confirmPassword"
                          placeholder="Confirm password"
                          value={confirmPassword}
                          onChange={handleChange}
                          onBlur={handleBlur}
                        />
                      </div>
                      <div className="flex justify-between items-center mb-10">
                        <FormControlLabel
                          control={<Checkbox />}
                          label={
                            <p className="text-[14px] font-medium text-[#313131]">
                              I agree to all the{" "}
                              <a
                                href="#"
                                className="font-semibold text-[#FF8682] no-underline">
                                Terms
                              </a>{" "}
                              and{" "}
                              <a
                                href="#"
                                className="font-semibold text-[#FF8682] no-underline">
                                Privacy Policies
                              </a>{" "}
                            </p>
                          }
                        />
                      </div>

                      <NpvButton
                        isFullWidth
                        type="submit"
                        extraClass="!w-full"
                        isDisabled={
                          onRegisterUserStep1.isPending || onLoginUser.isPending
                        }
                        loading={onRegisterUserStep1.isPending}>
                        Create your vault
                      </NpvButton>

                      {/* <div>
                        <div className="flex items-center gap-5 my-6">
                          <div className="flex-1 w-full h-[0.5px]  bg-npv_grey" />
                          <p className="text-[14px] text-npv_grey">
                            Or sign up with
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
            )}
          </div>
          <div className="grid grid-cols-2 divide-x"></div>
        </div>
      </section>
    </>
  );
};
