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
import toast from "react-hot-toast";
import { AxiosError } from "axios";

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
      setInitialValues((previous) => ({
        ...previous,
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
      }));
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
    onError(error: AxiosError<{ responseMessage: string }>) {
      console.log(error);
      toast.error(error.response?.data.responseMessage ?? "Unable to update your profile. Please try again.");
    }
  });

  const handleUpdateUser = (values: User) => {
    const countryName = npvCountries.getCountryByShort(values.country).name;
    const payload = { ...values, country: countryName, userId: user?.id };
    onUpdateUserDetails.mutate(payload);
  };


  return <section className="panel"><div className="panel-head"><h2>Profile information</h2></div>
    <Formik enableReinitialize initialValues={initialValues} validationSchema={validationSchema} onSubmit={handleUpdateUser}>
      {({handleSubmit,handleChange,handleBlur,values}) => <form onSubmit={handleSubmit}><div className="form-grid">
        <NpvInput fullWidth name="fullName" label="Full name" value={values.fullName} disabled />
        <NpvInput fullWidth name="email" label="Email address" type="email" value={values.email} disabled />
        <NpvInput fullWidth name="phone" label="Phone number" type="tel" value={values.phone} onChange={handleChange} onBlur={handleBlur} />
        <NpvInput fullWidth name="addressLine1" label="Address line 1" value={values.addressLine1} onChange={handleChange} onBlur={handleBlur} />
        <NpvInput fullWidth name="addressLine2" label="Address line 2" value={values.addressLine2} onChange={handleChange} onBlur={handleBlur} />
        <NpvSelect fullWidth name="city" label="City" value={values.city} onChange={handleChange} onBlur={handleBlur} hasObjects useValue selectableObjects={npvCountries.getCities(values.country,values.state)?.map((city:string)=>({name:city,value:city})) || []} />
        <NpvSelect fullWidth name="state" label="State" value={values.state} onChange={handleChange} onBlur={handleBlur} hasObjects useValue selectableObjects={npvCountries.getStatesByShort(values.country)?.map((state:string)=>({name:state,value:state})) || []} />
        <NpvSelect fullWidth name="country" label="Country" value={values.country} onChange={handleChange} onBlur={handleBlur} hasObjects useValue selectableObjects={npvCountries.getCountries().map((country: { name: string; shortName: string })=>({name:country.name,value:country.shortName}))} />
      </div><div className="actions end"><NpvButton type="submit" isDisabled={onUpdateUserDetails.isPending} loading={onUpdateUserDetails.isPending}>Save changes</NpvButton></div></form>}
    </Formik>
  </section>;
};
