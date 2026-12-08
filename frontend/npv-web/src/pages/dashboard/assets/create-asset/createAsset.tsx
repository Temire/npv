import { PageTitle } from "../../../../components";
import React from "react";
import {
  PropertyDetails,
  UploadComplete,
  UploadDocuments,
  UploadPhoto
} from "./components";
import { useUser } from "../../../../context";
import { useMutation } from "@tanstack/react-query";
import { createProperty } from "../../../../services";
import toast from "react-hot-toast";

const steps = ["Property details", "Supporting documents", "Property photos"];

const CreateAsset = () => {
  const { user } = useUser();
  const [activeStep, setActiveStep] = React.useState(0);

  const [propertyData, setPropertyData] = React.useState({
    title: "",
    buyerLastName: "",
    buyerFirstName: "",
    buyerAddress: "",
    sellerLastName: "",
    sellerFirstName: "",
    sellerAddress: "",
    propertyAddress: "",
    uploadedBy: "",
    uploaderName: "",
    uploaderAddress: "",
    uploaderEmail: "",
    uploaderPhone: "",
    relationshipToParties: "",
    consentLetterUrl: "",
    userId: user?.id,
    documents: []
  });

  const onCreateProperty = useMutation({
    mutationKey: ["onCreateProperty"],
    mutationFn: createProperty,
    onSuccess() {
      toast.success("Property created successfully.");
      handleNext();
    },
    onError() {
      toast.error("Property creation failed. Please try again later.");
    }
  });

  const handleCreateProperty = () => {
    const requiredFields: Array<[string, unknown]> = [
      ["signed-in profile", user?.id],
      ["buyer first name", propertyData.buyerFirstName],
      ["buyer last name", propertyData.buyerLastName],
      ["buyer address", propertyData.buyerAddress],
      ["seller first name", propertyData.sellerFirstName],
      ["seller last name", propertyData.sellerLastName],
      ["seller address", propertyData.sellerAddress],
      ["submitter name", propertyData.uploaderName],
      ["submitter address", propertyData.uploaderAddress],
      ["submitter email", propertyData.uploaderEmail],
      ["submitter phone number", propertyData.uploaderPhone]
    ];
    const missingFields = requiredFields
      .filter(([, value]) => value == null || String(value).trim() === "")
      .map(([label]) => label);

    if (missingFields.length > 0) {
      toast.error(`Complete these required details: ${missingFields.join(", ")}.`);
      setActiveStep(0);
      return;
    }

    onCreateProperty.mutate({
      ...propertyData,
      userId: user?.id,
      buyerFirstName: propertyData.buyerFirstName.trim(),
      buyerLastName: propertyData.buyerLastName.trim(),
      buyerAddress: propertyData.buyerAddress.trim(),
      sellerFirstName: propertyData.sellerFirstName.trim(),
      sellerLastName: propertyData.sellerLastName.trim(),
      sellerAddress: propertyData.sellerAddress.trim(),
      uploaderName: propertyData.uploaderName.trim(),
      uploaderAddress: propertyData.uploaderAddress.trim(),
      uploaderEmail: propertyData.uploaderEmail.trim(),
      uploaderPhone: propertyData.uploaderPhone.trim()
    });
  };

  const handleNext = () => {
    setActiveStep((prevActiveStep) => prevActiveStep + 1);
  };

  const handleBack = () => {
    setActiveStep((prevActiveStep) => Math.max(0, prevActiveStep - 1));
  };

  return (
    <section className="npv-submission">

      {activeStep < steps.length && <><PageTitle title="Add a property" subtitle="Share the property details and supporting evidence for verification." /><div className="wizard">{steps.map((label,index) => <React.Fragment key={label}>{index > 0 && <i />}<span className={index <= activeStep ? "active" : ""} aria-current={index === activeStep ? "step" : undefined}>{index + 1} <b>{label}</b></span></React.Fragment>)}</div></>}
      {activeStep === steps.length && <PageTitle title="Property submitted" subtitle="Your property submission has been received." />}
      <section className={activeStep === steps.length ? "npv-submission-complete" : "npv-panel npv-submission-content"}>
        {activeStep === 0 && (
          <>
            <PropertyDetails
              handleNext={handleNext}
              propertyData={propertyData}
              setPropertyData={setPropertyData}
            />
          </>
        )}
        {activeStep === 1 && (
          <>
            <UploadDocuments
              handleNext={handleNext}
              handleBack={handleBack}
              propertyData={propertyData}
              setPropertyData={setPropertyData}
              handleCreateProperty={handleCreateProperty}
              isLoading={onCreateProperty.isPending}
            />
          </>
        )}
        {activeStep === 2 && (
          <>
            <UploadPhoto
              handleBack={handleBack}
              handleCreateProperty={handleCreateProperty}
              isLoading={onCreateProperty.isPending}
              propertyData={propertyData}
              setPropertyData={setPropertyData}
              // handleNext={handleNext}
              // propertyData={propertyData}
              // setPropertyData={setPropertyData}
            />{" "}
          </>
        )}
        {activeStep === steps.length && <UploadComplete />}
      </section>
    </section>
  );
};

export default CreateAsset;
