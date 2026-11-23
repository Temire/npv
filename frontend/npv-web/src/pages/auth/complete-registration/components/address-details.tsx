/* eslint-disable @typescript-eslint/no-explicit-any */
import { Formik } from "formik";
import * as React from "react";
import * as Yup from "yup";
import { useMutation } from "@tanstack/react-query";
import toast from "react-hot-toast";
import { useNavigate } from "react-router-dom";

// eslint-disable-next-line @typescript-eslint/no-var-requires
import npvCountries from "countrycitystatejson";
import { NpvInput, NpvSelect, NpvButton } from "../../../../components";
import { useUser, useAuth } from "../../../../context";
import { userRegistrationComplete } from "../../../../services";
import { DASHBOARD_URL } from "../../../../utils/routes.url";

interface IUserAddress {
  userId?: number;
  addressLine1?: string;
  addressLine2?: string;
  city?: string;
  state?: string;
  country?: string;
  postalCode?: string;
}

const validationSchema = Yup.object().shape({
  addressLine1: Yup.string().required("Street address is required"),
  //   addressLine2: Yup.string().required("Address 2 is required"),
  city: Yup.string().required("City is required"),
  state: Yup.string().required("State is required"),
  country: Yup.string().required("Country is required"),
  postalCode: Yup.string().required("Postal code is required")
});

export const AddressDetails = () => {
  const navigate = useNavigate();
  const { user, setUser } = useUser();
  const { isLoggedIn } = useAuth();
  const [initialValues] = React.useState<IUserAddress>({
    userId: user?.id || 0,
    addressLine1: "",
    addressLine2: "",
    city: "",
    state: "",
    country: "",
    postalCode: ""
  });

  React.useEffect(() => {
    if (isLoggedIn && user?.registrationStatus == "COMPLETED") {
      navigate(DASHBOARD_URL);
    }
  }, [isLoggedIn]);

  const onCompleteRegistration = useMutation({
    mutationKey: ["userAddress"],
    mutationFn: userRegistrationComplete,
    onSuccess(data) {
      console.log(data);
      toast.success("Address details added successfully!");
      navigate(DASHBOARD_URL);
      setUser({ ...user, registrationStatus: data?.step });
    },
    onError(error: any) {
      console.log(error);
      toast.error(error.response?.data.responseMessage);
    }
  });

  const handleCompleteRegistration = (values: IUserAddress) => {
    const countryName = npvCountries.getCountryByShort(values.country).name;
    const payload = { ...values, country: countryName };
    console.log(payload);
    onCompleteRegistration.mutate(payload);
  };

  return (
    <section className="w-full flex items-center justify-center text-center">
      <div className="w-full max-w-[600px]">
        <Formik
          initialValues={initialValues}
          validationSchema={validationSchema}
          enableReinitialize
          onSubmit={async (values: IUserAddress) => {
            handleCompleteRegistration(values);
          }}>
          {({
            handleBlur,
            handleSubmit,
            handleChange,
            values: {
              addressLine1,
              addressLine2,
              city,
              state,
              country,
              postalCode
            }
          }) => {
            return (
              <form onSubmit={handleSubmit}>
                <h2 className="font-semibold text-[#313131] text-[24px] lg:text-[40px] mb-4">
                  Address Details
                </h2>
                <p className="font-normal text-[#313131] text-[12px] lg:text-[16px] mb-6">
                  Let's get you all set up so you can access your personal
                  account.
                </p>

                <div className="flex flex-col gap-4 mb-10">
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
                  <NpvInput
                    fullWidth
                    label="Postal code"
                    type="text"
                    name="postalCode"
                    placeholder="Enter postal code"
                    value={postalCode}
                    onChange={handleChange}
                    onBlur={handleBlur}
                  />
                </div>

                <NpvButton
                  isFullWidth
                  type="submit"
                  extraClass="!w-full"
                  isDisabled={onCompleteRegistration.isPending}
                  loading={onCompleteRegistration.isPending}>
                  Submit
                </NpvButton>
              </form>
            );
          }}
        </Formik>
      </div>
    </section>
  );
};
