import { AddressDetails, PersonalDetails } from "./components";
import { KycStepGate } from "./kyc-flow";

export { CompleteRegistration } from "./kyc-flow";

/** Standalone identity form (KYC step 1). */
export const IdentityDetailsPage = () => (
  <KycStepGate step="identity">
    <PersonalDetails />
  </KycStepGate>
);

/** Standalone address form (KYC step 2). */
export const AddressDetailsPage = () => (
  <KycStepGate step="address">
    <AddressDetails />
  </KycStepGate>
);
