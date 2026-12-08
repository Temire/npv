import { Stepper, Step, StepLabel } from "@mui/material";
import * as React from "react";
import { PersonalDetails } from "./components/personal-details";
import { useNavigate } from "react-router-dom";
import { useAuth, useUser } from "../../../context";
import { DASHBOARD_URL } from "../../../utils/routes.url";
import { AddressDetails } from "./components";

const steps = ["Personal details", "Address details"];

export const CompleteRegistration = () => {
  const navigate = useNavigate();
  const { user } = useUser();
  const { isLoggedIn } = useAuth();
  const [activeStep, setActiveStep] = React.useState(0);

  React.useEffect(() => {
    if (isLoggedIn && user?.registrationStatus == "COMPLETED") {
      navigate(DASHBOARD_URL);
    }
  }, [isLoggedIn, navigate, user?.registrationStatus]);

  const handleNext = () => {
    setActiveStep((prevActiveStep) => prevActiveStep + 1);
  };

  return (
    <section>
      <div className="w-full max-w-[600px] mx-auto">
        <Stepper activeStep={activeStep} alternativeLabel>
          {steps.map((label) => (
            <Step key={label}>
              <StepLabel>{label}</StepLabel>
            </Step>
          ))}
        </Stepper>
      </div>

      <section className="auth-form-page">
        {activeStep === 0 && (
          <>
            <PersonalDetails handleNext={handleNext} />
            {/* <PropertyDetails
              handleNext={handleNext}
              propertyData={propertyData}
              setPropertyData={setPropertyData}
            /> */}
          </>
        )}
        {activeStep === 1 && (
          <>
            <AddressDetails/>
          </>
        )}
      </section>
    </section>
  );
};
