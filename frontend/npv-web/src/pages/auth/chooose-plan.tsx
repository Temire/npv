import * as React from "react";
import * as Yup from "yup";
import { NpvSelect } from "../../components";
import { Button } from "@mui/material";
import { Formik } from "formik";
import { useNavigate } from "react-router-dom";
import { DASHBOARD_URL } from "../../utils/routes.url";

const validationSchema = Yup.object().shape({
  plan_type: Yup.string().required("Plan type is required")
});

const planTypes = [
  { name: "Free", value: "FREE" },
  { name: "Bronze", value: "BRONZE_PLAN" },
  { name: "Silver", value: "SILVER_PLAN" },
  { name: "Gold", value: "GOLD_PLAN" }
];

const ChoosePlan = () => {
  const navigate = useNavigate();
  const [initialValues] = React.useState({ plan_type: "" });

  const skipPlanChoice = () => {
    navigate(DASHBOARD_URL);
  };

  return (
    <section className="w-full h-[45vh] flex items-center justify-center text-center">
      <div className="w-full max-w-[512px]">
        <Formik
          initialValues={initialValues}
          validationSchema={validationSchema}
          onSubmit={async (values: any) => {
            console.log(values);
          }}>
          {({
            handleBlur,
            handleSubmit,
            handleChange,
            values: { plan_type }
          }) => (
            <form onSubmit={handleSubmit}>
              <h2 className="font-semibold text-[#313131] text-[24px] lg:text-[40px] mb-4">
                Select a plan
              </h2>
              <p className="font-normal text-[#313131] text-[12px] lg:text-[16px] mb-6">
                With our premium offering, you'll enjoy unparalleled peace of
                mind knowing that your valuable assets and sensitive documents
                are protected by the latest in cutting-edge security
                technologies.
              </p>
              <NpvSelect
                fullWidth
                label="Choose plan"
                type="text"
                name="plan_type"
                placeholder="Choose subscription plan"
                value={plan_type}
                onChange={handleChange}
                onBlur={handleBlur}
                hasObjects
                useValue
                selectableObjects={planTypes}
              />
              <div className="flex flex-wrap items-center gap-5 !mb-10 !mt-6">
                <Button
                  className="!w-full lg:!w-[calc(50%-10px)] !text-[#F3F3F3] !normal-case !text-[16px] !font-semibold !font-montserrat !rounded-[12px] !bg-npv_purple !py-4"
                  type="submit">
                  Submit
                </Button>
                <Button
                  className="!w-full lg:!w-[calc(50%-10px)] !text-npv_purple !border-2 !border-solid !border-npv_purple !normal-case !text-[16px] !font-semibold !font-montserrat !rounded-[12px] !bg-transparent !py-4"
                  type="button"
                  onClick={skipPlanChoice}>
                  Skip
                </Button>
              </div>
            </form>
          )}
        </Formik>
      </div>
    </section>
  );
};

export default ChoosePlan;
