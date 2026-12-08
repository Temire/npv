import { Formik } from "formik";
import * as Yup from "yup";
import { useMutation } from "@tanstack/react-query";
import { NpvInput } from "../../../../components";
import { changeOwnPassword } from "../../../../services/user";

const initialValues = { currentPassword: "", newPassword: "", confirmPassword: "" };
const schema = Yup.object({
  currentPassword: Yup.string().required("Enter your current password"),
  newPassword: Yup.string().required("Enter a new password").min(8, "Use at least 8 characters").max(72)
    .notOneOf([Yup.ref("currentPassword")], "Choose a different password"),
  confirmPassword: Yup.string().required("Confirm your new password").oneOf([Yup.ref("newPassword")], "Passwords must match")
});
export const ChangePassword = () => {
  const mutation = useMutation({ mutationFn: changeOwnPassword });
  return <section className="w-full max-w-[500px]">
    <div className="panel-head"><h2>Update your password</h2></div>
    <p className="muted">Enter your current password and a new password of at least 8 characters.</p>
    <Formik initialValues={initialValues} validationSchema={schema}
      onSubmit={async (values, helpers) => {
        try { await mutation.mutateAsync({ currentPassword: values.currentPassword, newPassword: values.newPassword }); helpers.resetForm(); }
        catch { /* Render safe feedback without server diagnostics or submitted values. */ }
      }}>
      {({ handleSubmit, isSubmitting, dirty }) => <form onSubmit={handleSubmit}>
        <div className="form-grid" style={{ gridTemplateColumns: "1fr", margin: "24px 0" }}>
          <NpvInput fullWidth label="Current password" name="currentPassword" type="password" autoComplete="current-password" />
          <NpvInput fullWidth label="New password" name="newPassword" type="password" autoComplete="new-password" />
          <NpvInput fullWidth label="Confirm new password" name="confirmPassword" type="password" autoComplete="new-password" />
        </div>
        {mutation.isError && <p role="alert">Unable to change password. Check your current password and try again.</p>}
        {mutation.isSuccess && !dirty && <p role="status">Your password has been changed.</p>}
        <div className="actions end"><button className="btn" type="submit" disabled={isSubmitting}>{isSubmitting ? "Saving…" : "Save password"}</button></div>
      </form>}
    </Formik>
  </section>;
};
