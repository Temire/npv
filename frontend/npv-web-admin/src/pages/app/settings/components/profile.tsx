import { Formik } from "formik";
import * as Yup from "yup";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { isAxiosError } from "axios";
import { NpvInput } from "../../../../components";
import { useUser } from "../../../../context";
import { getAdminUserByEmail } from "../../../../services";
import { updateAdminProfile } from "../../../../services/user";

const schema = Yup.object({
  firstName: Yup.string().trim().required("First name is required").max(100),
  lastName: Yup.string().trim().required("Last name is required").max(100),
  phone: Yup.string().trim().required("Phone number is required").max(30)
});
export const Profile = () => {
  const { user } = useUser();
  const cache = useQueryClient();
  const query = useQuery({ queryKey: ["adminUser", user?.email],
    queryFn: () => getAdminUserByEmail({ email: user?.email }), enabled: !!user?.email });
  const mutation = useMutation({ mutationFn: updateAdminProfile,
    onSuccess: data => { cache.setQueryData(["adminUser", user?.email], data); } });
  if (query.isPending) return <p role="status">Loading profile?</p>;
  if (query.isError) return <div role="alert">Unable to load profile. <button className="btn secondary" onClick={() => query.refetch()}>Retry</button></div>;
  const profile = query.data;
  return <section className="w-full max-w-[811px]">
    <div className="panel-head"><h2>Profile information</h2></div>
    <Formik enableReinitialize initialValues={{ firstName: profile.firstName ?? "", lastName: profile.lastName ?? "", phone: profile.phone ?? "" }}
      validationSchema={schema} onSubmit={async values => { try { await mutation.mutateAsync(values); } catch { /* Display mutation error below. */ } }}>
      {({ values, handleChange, handleBlur, handleSubmit, isSubmitting, dirty }) => <form onSubmit={handleSubmit}>
        <div className="form-grid">
          <NpvInput fullWidth label="First name" name="firstName" value={values.firstName} onChange={handleChange} onBlur={handleBlur} />
          <NpvInput fullWidth label="Last name" name="lastName" value={values.lastName} onChange={handleChange} onBlur={handleBlur} />
          <NpvInput fullWidth label="Email" name="email" value={profile.email ?? ""} disabled />
          <NpvInput fullWidth label="Phone number" type="tel" name="phone" value={values.phone} onChange={handleChange} onBlur={handleBlur} />
        </div>
        {mutation.isError && <p role="alert">{isAxiosError(mutation.error) ? mutation.error.response?.data?.responseMessage || "Unable to save profile. Please retry." : "Unable to save profile. Please retry."}</p>}
        {mutation.isSuccess && !dirty && <p role="status">Profile saved.</p>}
        <button className="btn" type="submit" disabled={isSubmitting || !dirty}>{isSubmitting ? "Saving…" : "Save changes"}</button>
      </form>}
    </Formik>
  </section>;
};
