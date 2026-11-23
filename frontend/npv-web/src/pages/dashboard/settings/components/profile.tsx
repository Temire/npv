import { Avatar } from "@mui/material";
import { Formik } from "formik";
import * as React from "react";
import { NpvButton, NpvInput, NpvSelect } from "../../../../components";
import * as Yup from "yup";
import { useUser } from "../../../../context";
import { useMutation, useQuery } from "@tanstack/react-query";
import { getUserByEmail, updateUserDetails } from "../../../../services";
import npvCountries from "countrycitystatejson";
import { dialCodes } from "../../../../config";
import { User } from "../../../../types";
import { StatusPill } from "./components/status-pill";
import toast from "react-hot-toast";

const validationSchema = Yup.object().shape({
  phone: Yup.string().required("Phone number is required"),
  addressLine1: Yup.string().required("Street address is required"),
  city: Yup.string().required("City is required"),
  state: Yup.string().required("State is required"),
  country: Yup.string().required("Country is required")
});

export const Profile = () => {
  const { user } = useUser();

  const [initialValues, setInitialValues] = React.useState<User>({
    fullName: "",
    email: "",
    phone: "",
    addressLine1: "",
    addressLine2: "",
    city: "",
    state: "",
    country: "",
    registrationStatus: null
  });

  const { data: user_data, refetch } = useQuery({
    queryKey: ["userDetails"],
    queryFn: () =>
      getUserByEmail({
        userEmail: user?.email
      }),
    enabled: !!user?.email,
    retry: 2
  });

  React.useEffect(() => {
    if (user_data) {
      setInitialValues({
        ...initialValues,
        fullName: user_data?.fullName,
        email: user_data?.email,
        phone: user_data?.phone,
        addressLine1: user_data?.addressLine1,
        addressLine2: user_data?.addressLine2,
        city: user_data?.city,
        state: user_data?.state,
        country: dialCodes.find((country) => country.name == user_data?.country)
          ?.code,
        registrationStatus: user_data?.registrationStatus
      });
    }
  }, [user_data]);

  const onUpdateUserDetails = useMutation({
    mutationKey: ["updateUserDetails"],
    mutationFn: updateUserDetails,
    onSuccess(data) {
      console.log(data);
      toast.success("User details added successfully!");
      refetch();
      setTimeout(() => {
        refetch();
      }, 2000);
    },
    onError(error: any) {
      console.log(error);
      toast.error(error.response?.data.responseMessage);
    }
  });

  const handleUpdateUser = (values: User) => {
    const countryName = npvCountries.getCountryByShort(values.country).name;
    const payload = { ...values, country: countryName, userId: user?.id };
    console.log(payload);
    onUpdateUserDetails.mutate(payload);
  };

  return (
    <div className="w-full max-w-[811px]">
      <div className="pb-3 mb-5">
        <p className="text-[20px] font-semibold text-black">User information</p>
        <p className="font-inter text-[13px] font-normal">
          Your personal information.
        </p>
      </div>

      <div className="my-6 mb-12 flex items-center gap-4">
        <div className="relative">
          <Avatar
            sx={{ width: "88px", height: "88px" }}
            className="!border !cursor-pointer"
          />
          <div className="absolute"></div>
        </div>
        <div>
          <p className="text-[16px] font-semibold mb-2">{user?.fullName}</p>
          <div className="flex items-center gap-2">
            <p className="text-gray-500 font-semibold text-[13px]">
              Registration status:
            </p>
            <StatusPill registrationStatus={initialValues.registrationStatus} />
          </div>
        </div>
      </div>

      <div>
        <Formik
          enableReinitialize
          initialValues={initialValues}
          validationSchema={validationSchema}
          onSubmit={async (values) => {
            handleUpdateUser(values);
          }}>
          {({
            handleBlur,
            handleSubmit,
            handleChange,
            values: {
              fullName,
              email,
              phone,
              addressLine1,
              addressLine2,
              city,
              state,
              country
            }
          }) => (
            <form onSubmit={handleSubmit}>
              <div className="mb-10 flex flex-wrap gap-5">
                {/* <div className="w-full lg:w-[calc(50%-10px)]">
                  <NpvInput
                    fullWidth
                    label="Full name"
                    type="test"
                    name="fullName"
                    placeholder="James"
                    value={fullName}
                    onChange={handleChange}
                    onBlur={handleBlur}
                    disabled
                  />
                </div>
                <div className="w-full lg:w-[calc(50%-10px)]">
                  <NpvInput
                    fullWidth
                    label="Email"
                    type="text"
                    name="email"
                    placeholder="example@example.com"
                    value={email}
                    onChange={handleChange}
                    onBlur={handleBlur}
                    disabled
                  />
                </div> */}
                <NpvInput
                  fullWidth
                  label="Full name"
                  type="test"
                  name="fullName"
                  placeholder="James"
                  value={fullName}
                  onChange={handleChange}
                  onBlur={handleBlur}
                  disabled
                />
                <div className="w-full lg:w-[calc(50%-10px)]">
                  <NpvInput
                    fullWidth
                    label="Email"
                    type="text"
                    name="email"
                    placeholder="example@example.com"
                    value={email}
                    onChange={handleChange}
                    onBlur={handleBlur}
                    disabled
                  />
                </div>
                <div className="w-full lg:w-[calc(50%-10px)]">
                  <NpvInput
                    fullWidth
                    label="Phone number"
                    type="number"
                    name="phone"
                    placeholder="+(123)-45-6789-012"
                    value={phone}
                    onChange={handleChange}
                    onBlur={handleBlur}
                  />
                </div>
                <div className="flex flex-col gap-4 w-full">
                  <NpvInput
                    fullWidth
                    label="Street address"
                    type="text"
                    name="addressLine1"
                    placeholder="Enter street address"
                    value={addressLine1}
                    onChange={handleChange}
                    onBlur={handleBlur}
                  />
                  <NpvInput
                    fullWidth
                    label="Address 2"
                    type="text"
                    name="addressLine2"
                    placeholder="Enter address 2"
                    value={addressLine2}
                    onChange={handleChange}
                    onBlur={handleBlur}
                  />
                  <NpvSelect
                    fullWidth
                    label="Country"
                    type="text"
                    name="country"
                    placeholder="Choose type"
                    value={country}
                    onChange={handleChange}
                    onBlur={handleBlur}
                    hasObjects
                    useValue
                    selectableObjects={npvCountries
                      .getCountries()
                      ?.map((countryItem: any) => ({
                        name: (
                          <div className="flex">
                            <div className="pr-2">{countryItem.emoji}</div>
                            {countryItem.name}
                          </div>
                        ),
                        value: countryItem.shortName
                      }))}
                  />
                  <div className="flex flex-wrap gap-5 items-start">
                    <div className="w-full lg:w-[calc(50%-10px)]">
                      <NpvSelect
                        fullWidth
                        label="State"
                        type="text"
                        name="state"
                        placeholder="Choose state"
                        value={state}
                        onChange={handleChange}
                        onBlur={handleBlur}
                        hasObjects
                        useValue
                        selectableObjects={npvCountries
                          .getStatesByShort(country)
                          ?.map((state: string) => ({
                            name: <div className="flex">{state}</div>,
                            value: state
                          }))}
                      />
                    </div>
                    <div className="w-full lg:w-[calc(50%-10px)]">
                      <NpvSelect
                        fullWidth
                        label="City"
                        type="text"
                        name="city"
                        placeholder="Choose city"
                        value={city}
                        onChange={handleChange}
                        onBlur={handleBlur}
                        hasObjects
                        useValue
                        selectableObjects={npvCountries
                          .getCities(country, state)
                          ?.map((city: string) => ({
                            name: <div className="flex">{city}</div>,
                            value: city
                          }))}
                      />
                    </div>
                  </div>
                </div>
              </div>
              <NpvButton
                isDisabled={onUpdateUserDetails.isPending}
                loading={onUpdateUserDetails.isPending}
                // className="!text-[#F3F3F3] !normal-case !text-[16px] !font-semibold !font-montserrat !rounded-[12px] !bg-npv_purple !px-8 !py-4 !mb-10 !w-fit"
                type="submit">
                Save changes
              </NpvButton>
            </form>
          )}
        </Formik>
      </div>
    </div>
  );
};
