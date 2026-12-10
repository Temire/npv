import { StoredPdf } from "../../../../../components/stored-pdf";
import { StoredImage } from "../../../../../components/stored-image";
/* eslint-disable @typescript-eslint/no-explicit-any */
import { Alert, Button, Chip, IconButton } from "@mui/material";
import * as React from "react";
// import { IoCloudUpload } from "react-icons/io5";
import { NpvDialog } from "../../../../../components/dialog/npv-dialog";
import { NpvButton, NpvInput } from "../../../../../components";
import { useMutation } from "@tanstack/react-query";
import { uploadFile, verifyProperty } from "../../../../../services";
import { OverlapAlertModal } from "../../../data-portal/components/overlap-alert-modal";
import { OverlapMapModal } from "../../../data-portal/components/overlap-map-modal";
import toast from "react-hot-toast";
import { IPropertyData } from "../../../../../types";
import { FieldArray, Formik } from "formik";
import { useUser } from "../../../../../context";
import { TbCloudUp } from "react-icons/tb";
import { FaCircleXmark, FaPlus, FaTrash } from "react-icons/fa6";
import * as Yup from "yup";
import { FaCheckCircle } from "react-icons/fa";
import survey_sample from "../../../../../assets/images/samples/survey.png";
import dod_sample from "../../../../../assets/images/samples/dod.png";
import receipt_sample from "../../../../../assets/images/samples/receipt.png";
import coo_sample from "../../../../../assets/images/samples/coo.png";
import cos_sample from "../../../../../assets/images/samples/cos.png";
import { formatImageUrl } from "../../../../../utils";
// import { Document, Page } from "react-pdf";
import { Worker, SpecialZoomLevel } from "@react-pdf-viewer/core";
import "@react-pdf-viewer/core/lib/styles/index.css";

interface IUploadDocumentsProps {
  handleNext: () => void;
  handleBack: () => void;
  propertyData: IPropertyData;
  setPropertyData: any;
  handleCreateProperty: any;
  isLoading?: boolean;
}

const validationSchema = Yup.object().shape({
  northing: Yup.number()
    .typeError("Northing must be a number")
    .required("Northing is required"),
  easting: Yup.number()
    .typeError("Easting must be a number")
    .required("Easting is required"),
  zone: Yup.number()
    .typeError("Zone must be a number")
    .required("Zone is required"),
  sideData: Yup.array().of(
    Yup.object().shape({
      distance: Yup.number()
        .typeError("Distance must be a number")
        .required("Distance is required"),
      angle: Yup.number()
        .typeError("Angle must be a number")
        .required("Angle is required"),
      bearing: Yup.number()
        .typeError("Bearing must be a number")
        .required("Bearing is required")
    })
  )
});

const getSampleFile = (documentType?: string) => {
  switch (documentType) {
    case "SURVEY_PLAN":
      return survey_sample;
      break;
    case "PURCHASE_RECEIPT":
      return receipt_sample;
      break;
    case "DEED_OF_ASSIGNMENT":
      return dod_sample;
      break;
    case "CERTIFICATE_OF_OCCUPANCY":
      return coo_sample;
      break;
    case "CONTRACT_OF_SALE":
      return cos_sample;
      break;
    case "OTHER":
      return "";
      break;

    default:
      break;
  }
};

// const documentTypes = [
//   {
//     name: "Survey plan",
//     documentType: "SURVEY_PLAN",
//     documentUrl: "",
//     sideData: [
//       {
//         distance: null,
//         angle: null,
//         bearing: null
//       },
//       {
//         distance: null,
//         angle: null,
//         bearing: null
//       },
//       {
//         distance: null,
//         angle: null,
//         bearing: null
//       }
//     ],
//     northing: null,
//     easting: null,
//     zone: null
//   },
//   {
//     name: "Purchase receipt",
//     documentType: "PURCHASE_RECEIPT",
//     documentUrl: ""
//   },
//   {
//     name: "Deed of assignment",
//     documentType: "DEED_OF_ASSIGNMENT",
//     documentUrl: ""
//   },
//   {
//     name: "Certificate of occupancy",
//     documentType: "CERTIFICATE_OF_OCCUPANCY",
//     documentUrl: ""
//   },
//   {
//     name: "Contract of sale",
//     documentType: "CONTRACT_OF_SALE",
//     documentUrl: ""
//   },
//   {
//     name: "Other",
//     documentType: "OTHER",
//     documentUrl: ""
//   }
// ];

export const UploadDocuments = ({
  handleNext,
  handleBack,
  propertyData,
  setPropertyData
}: IUploadDocumentsProps) => {
  const { user } = useUser();

  const documentRef = React.useRef<any>(null);

  // const [openFileUploadDialog, setOpenFileUploadDialog] = React.useState(false);
  const [selectedFile, setSelectedFile] = React.useState<File | null>(null);
  const [selectedSample, setSelectedSample] = React.useState<string | null>(
    null
  );
  // const [numPages, setNumPages] = React.useState(null);

  const documentTemplates = [
    {
      name: "Survey plan",
      documentType: "SURVEY_PLAN",
      documentUrl: "",
      sideData: [
        {
          distance: null,
          angle: null,
          bearing: null
        },
        {
          distance: null,
          angle: null,
          bearing: null
        },
        {
          distance: null,
          angle: null,
          bearing: null
        }
      ],
      northing: null,
      easting: null,
      zone: null,
      formats: ".pdf, .png, .jpeg, .jpg"
    },
    {
      name: "Purchase receipt",
      documentType: "PURCHASE_RECEIPT",
      documentUrl: "",
      formats: ".pdf, .png, .jpeg, .jpg"
    },
    {
      name: "Deed of assignment",
      documentType: "DEED_OF_ASSIGNMENT",
      documentUrl: "",
      formats: ".pdf"
    },
    {
      name: "Certificate of occupancy",
      documentType: "CERTIFICATE_OF_OCCUPANCY",
      documentUrl: "",
      formats: ".pdf"
    },
    {
      name: "Contract of sale",
      documentType: "CONTRACT_OF_SALE",
      documentUrl: "",
      formats: ".pdf"
    },
    {
      name: "Agent affidavit",
      documentType: "AGENT_AFFIDAVIT",
      documentUrl: "",
      formats: ".pdf, .png, .jpeg, .jpg"
    },
    {
      name: "Other",
      documentType: "OTHER",
      documentUrl: "",
      formats: ".png, .jpeg, .jpg"
    }
  ];
  const documentTypes = documentTemplates.map((template) => ({
    ...template,
    ...(propertyData.documents ?? []).find(
      (document) => document.documentType === template.documentType
    )
  }));

  const [selectedDocument, setSelectedDocument] = React.useState<any | null>(
    null
  );
  // Overlap state for the submitted survey plan: an owner is told at submission time when the
  // boundary they entered sits on top of a property that is already registered, and can see it.
  const [showOverlapAlert, setShowOverlapAlert] = React.useState(false);
  const [showOverlapMap, setShowOverlapMap] = React.useState(false);
  const [overlapData, setOverlapData] = React.useState<{
    message: string;
    searchCoordinates: { latitude: number; longitude: number }[];
    overlapCoordinates: { latitude: number; longitude: number }[][];
  }>({ message: "", searchCoordinates: [], overlapCoordinates: [] });

  const onCheckOverlap = useMutation({
    mutationKey: ["verifySurveyPlanOverlap"],
    mutationFn: verifyProperty,
    onSuccess(data) {
      if ((data?.overlapCoordinates?.length ?? 0) > 0) {
        setOverlapData({
          message: data.message,
          searchCoordinates: data.searchCoordinates || [],
          overlapCoordinates: data.overlapCoordinates || []
        });
        setShowOverlapAlert(true);
      }
    },
    // The check informs the submission; it does not gate it, so a failed check is not an error
    // the owner has to clear before continuing. Reviewers see the same comparison again.
    onError() {
      setShowOverlapAlert(false);
    }
  });

  const checkSurveyOverlap = (document: any) => {
    if (
      document?.documentType !== "SURVEY_PLAN" ||
      !document?.easting ||
      !document?.northing ||
      (document?.sideData?.length ?? 0) < 3
    )
      return;
    onCheckOverlap.mutate({
      easting: Number(document.easting),
      northing: Number(document.northing),
      zone: Number(document.zone),
      sideData: document.sideData
    });
  };
  const [acceptedFormat, setAcceptedFormat] = React.useState<string | null>(
    null
  );

  const onUploadFile = useMutation({
    mutationKey: ["uploadDocuments"],
    mutationFn: ({ payload }: { payload: FormData; document: any }) =>
      uploadFile({
        userId: user?.id,
        payload
      }),
    onSuccess(data, variables) {
      /*
       * On success:
       * -> Close the modal
       * -> Set selected file to null
       * -> Add document Url and document name to document object
       */
      toast.success("Document uploaded successfully");
      const documentArr: any = {
        ...variables.document,
        documentUrl: data?.fileUrl
      };

      // Ensure propertyData.documents is an array, even if it's undefined or null
      const currentDocuments = Array.isArray(propertyData.documents)
        ? propertyData.documents
        : [];

      // Check if the new document already exists in the current documents based on documentType
      const documentExists = currentDocuments.some(
        (doc) => doc.documentType === documentArr.documentType
      );

      // Add the new document only if it doesn't already exist
      const updatedDocuments = documentExists
        ? currentDocuments.map((document) =>
            document.documentType === documentArr.documentType
              ? documentArr
              : document
          )
        : [...currentDocuments, documentArr];

      setPropertyData((current: IPropertyData) => ({
        ...current,
        documents: updatedDocuments
      }));

      setTimeout(() => {
        setSelectedDocument(null);
        setSelectedFile(null);
        // setOpenFileUploadDialog(false);
      }, 1000);
    },
    onError() {
      toast.error("Failed to upload file. Please try again.");
    }
  });

  const handleUploadFile = (document: any) => {
    const fileData = new FormData();

    if (selectedFile) {
      fileData.append("file", selectedFile);
      onUploadFile.mutate({ payload: fileData, document });
    }
  };

  const handleDocumentInputChange = (event: any) => {
    const selectedFile = event.target.files[0];
    setSelectedFile(selectedFile);
  };

  const handleOpenUploadDialog = (document: any) => {
    // setOpenFileUploadDialog(true);
    setSelectedDocument(document);
    setAcceptedFormat(document.formats);
  };

  const getDocumentTypeName = (documentType?: string) => {
    switch (documentType) {
      case "SURVEY_PLAN":
        return "Survey plan";
        break;
      case "PURCHASE_RECEIPT":
        return "Purchase receipt";
        break;
      case "DEED_OF_ASSIGNMENT":
        return "Deed of assignment";
        break;
      case "CERTIFICATE_OF_OCCUPANCY":
        return "Certificate of occupancy";
        break;
      case "CONTRACT_OF_SALE":
        return "Contract of sale";
        break;
      case "AGENT_AFFIDAVIT":
        return "Agent affidavit";
        break;
      case "OTHER":
        return "Other";
        break;

      default:
        break;
    }
  };

  // const onDocumentLoadSuccess = ({ numPages }) => {
  //   setNumPages(numPages);
  // };

  const hasSurveyPlan = propertyData.documents.some(
    (document) => document?.documentType === "SURVEY_PLAN" && document.documentUrl
  );
  const hasFinancialRecord = propertyData.documents.some(
    (document) =>
      ["PURCHASE_RECEIPT", "DEED_OF_ASSIGNMENT", "CONTRACT_OF_SALE"].includes(
        document?.documentType ?? ""
      ) && document.documentUrl
  );
  const hasAgentAffidavit = propertyData.documents.some(
    (document) => document?.documentType === "AGENT_AFFIDAVIT" && document.documentUrl
  );
  const isAgentSubmission = propertyData.uploadedBy === "Agent";

  return (
    <div>
      <h2 className="mb-2 text-black text-[22px] font-semibold">
        Supporting documents
      </h2>
      <p className="text-[#707070] text-[15px] mb-6">
        Add the documents that support your property submission. Accepted formats vary by document type.
      </p>

      <Alert className="!mb-8 !rounded-xl" severity="info">
        <strong>Required to continue:</strong> a survey plan and at least one financial record (purchase receipt, deed of assignment, or contract of sale). An agent affidavit is also required when an agent submits the property.
      </Alert>
      <div className="npv-help-note mb-6 text-sm" aria-live="polite">
        {hasSurveyPlan && hasFinancialRecord && (!isAgentSubmission || hasAgentAffidavit)
          ? "Required evidence is complete. You can continue to add property photos."
          : `Still needed: ${[
              !hasSurveyPlan ? "survey plan" : "",
              !hasFinancialRecord ? "one financial record" : "",
              isAgentSubmission && !hasAgentAffidavit ? "agent affidavit" : ""
            ].filter(Boolean).join(", ")}.`}
      </div>
      <div className="my-8">
        <section aria-label="Property documents" className="document-upload-list">
          {documentTypes.map((document) => (
            <div key={document.documentType} className="npv-document-card">
              {!document.documentUrl ? (
                <div
                  role="button" tabIndex={0} aria-label={`Upload ${getDocumentTypeName(document?.documentType)}`}
                  onKeyDown={(event) => { if (event.key === "Enter" || event.key === " ") { event.preventDefault(); handleOpenUploadDialog(document); } }}
                  className="npv-upload-tile w-full border border-dashed border-npv_purple rounded-lg flex flex-col items-center justify-center gap-4 p-5 mb-3 hover:shadow-md cursor-pointer duration-300"
                  onClick={() => handleOpenUploadDialog(document)}>
                  <div className="flex flex-col items-center gap-4">
                    <div>
                      {/* <IoCloudUpload className="text-npv_purple text-[40px] lg:text-[32px]" /> */}

                      <TbCloudUp className="text-[40px] lg:text-[56px] text-npv_purple" />
                    </div>
                    <NpvButton extraClass="!text-[14px] lg:!text-[15px]">
                      Upload {getDocumentTypeName(document?.documentType)}
                    </NpvButton>
                  </div>
                </div>
              ) : (
                <div className="npv-upload-tile w-full border border-[#b9d9c9] bg-[#f4faf6] rounded-lg flex flex-col items-center justify-center gap-5 mb-3 overflow-hidden">
                  {document.documentUrl?.split(/[?#]/)[0].toLowerCase().endsWith(".pdf") ? (
                    // <Document
                    //   file={"https://pdfobject.com/pdf/sample.pdf"}
                    //   onLoadSuccess={onDocumentLoadSuccess}>
                    //   <Page pageNumber={1} width={200} />
                    //   </Document>
                    <Worker
                      workerUrl={`https://unpkg.com/pdfjs-dist@3.11.174/build/pdf.worker.min.js`}>
                      <StoredPdf
                        fileUrl={formatImageUrl(document.documentUrl)}
                        defaultScale={SpecialZoomLevel.PageFit}
                        plugins={[]}
                      />
                    </Worker>
                  ) : (
                    <StoredImage
                      src={formatImageUrl(document.documentUrl)}
                      alt={`Uploaded ${getDocumentTypeName(document?.documentType)}`}
                      className="h-full w-full rounded-[12px] shadow-[1px_0px_4px_0px_#2D2D2D4] object-cover"
                    />
                  )}
                </div>
              )}
              <h3 className="text-[16px] font-semibold text-black flex gap-3 items-center">
                {getDocumentTypeName(document?.documentType)}{" "}
                {document.documentUrl && (
                  <FaCheckCircle aria-label="Uploaded" className="text-green-700 text-[18px]" />
                )}
              </h3>
              <div className="flex flex-wrap gap-2 items-center text-sm">
                <p className="text-gray-600">Accepted:</p>
                {document.formats.split(",").map((format) => (
                  <Chip
                    label={format.replace(".", "")}
                    className="!capitalize !font-medium"
                  />
                ))}
              </div>
              <Button
                variant="text"
                onClick={() => setSelectedSample(document?.documentType)}
                className="!normal-case !underline !font-semibold !font-lato">
                View Sample
              </Button>
            </div>
          ))}

          {/* {propsertyData.documents && propertyData.documents?.length < 6 && (
          <div>
            <div
              className="w-full h-[240px] border border-dashed bg-npv_purple/5 border-npv_purple rounded-lg flex flex-col items-center justify-center gap-5 p-6 mb-3 hover:shadow-[0px_1px_2px_0px_rgba(60,64,67,0.3),0px_2px_6px_2px_rgba(60,64,67,0.15)] cursor-pointer duration-300"
              onClick={handleOpenUploadDialog}>
              <div className="flex items-center gap-4">
                <div>
                  <IoCloudUpload className="text-npv_purple text-[28px] lg:text-[32px]" />
                </div>
                <p className="font-semibold"> Click to upload document</p>
              </div>
            </div>
          </div>
          )} */}
        </section>
        <div className="mt-8 flex flex-wrap items-center gap-3">
        <NpvButton variant="SecondaryOutline" extraClass="!px-8" click={handleBack}>Back to property details</NpvButton>
        <NpvButton
          extraClass="!px-6"
          isDisabled={
            !hasSurveyPlan || !hasFinancialRecord || (isAgentSubmission && !hasAgentAffidavit)
          }
          click={handleNext}>
          Continue to property photos
        </NpvButton>
      </div>
      </div>

      <NpvDialog
        size={selectedDocument?.documentType == "SURVEY_PLAN" ? "xl" : "sm"}
        showCloseIcon={false}
        title={`Upload ${getDocumentTypeName(selectedDocument?.documentType)}`}
        // details="Upload a minimum dimension of 400px by 300px"
        // width="634px"
        dialogProps={{
          open: !!selectedDocument,
          onClose: () => setSelectedDocument(null)
        }}>
        <Formik
          initialValues={selectedDocument}
          validationSchema={
            selectedDocument?.documentType == "SURVEY_PLAN"
              ? validationSchema
              : null
          }
          enableReinitialize
          onSubmit={async (values: any) => {
            setSelectedDocument({
              ...selectedDocument,
              ...values
            });
            handleUploadFile({ ...selectedDocument, ...values });
            checkSurveyOverlap({ ...selectedDocument, ...values });
          }}>
          {({ handleSubmit, handleChange, handleBlur, values }) => {
            return (
              <form onSubmit={handleSubmit}>
                <div className="mt-6">
                  {selectedFile ? (
                    <>
                      {selectedFile.type.startsWith("image") ? (
                        <img
                          src={URL.createObjectURL(selectedFile)}
                          className="h-[250px] w-full rounded-[12px] shadow-[1px_0px_4px_0px_#2D2D2D4] object-contain border-[2px] border-npv_grey/75"
                        />
                      ) : (
                        <div className="w-full border border-gray-300 shadow-[1px_0px_4px_0px_#2D2D2D4] bg-gray-50 text-gray-500 border-dashed rounded-[12px] mt-6 p-6 flex items-center font-semibold">
                          {selectedFile.name}
                        </div>
                      )}

                      <input
                        ref={documentRef}
                        className="invisible absolute top-0 left-0 w-full h-full z-20 cursor-pointer"
                        type="file"
                        multiple
                        onChange={(e) => handleDocumentInputChange(e)}
                        accept=".pdf, .png, .jpeg, .jpg"
                      />

                      <div className="flex items-center gap-4">
                        <Button
                          className="!text-[14px] !text-red-600 !normal-case !font-semibold !flex"
                          startIcon={<FaTrash />}
                          onClick={() => {
                            setSelectedFile(null);
                            // documentRef.current.click();
                          }}>
                          Remove
                        </Button>
                        {/* <Button
                  className="!text-[14px] !text-blue-400 !normal-case !font-semibold"
                  onClick={() => {
                    setSelectedFile(null);
                    // documentRef.current.click();
                  }}>
                  Change
                </Button> */}
                      </div>
                    </>
                  ) : (
                    <>
                      <div
                        className="w-full border border-gray-300  shadow-[1px_0px_4px_0px_#2D2D2D4] bg-gray-50 border-dashed rounded-[12px] my-6 p-6 h-[250px] flex items-center justify-center cursor-pointer"
                        onClick={() => documentRef.current.click()}>
                        <div className="flex flex-col gap-2 items-center">
                          <p className="font-semibold text-[15px] lg:text-[20px] text-[#454545]">
                            Drag and drop file or{" "}
                            <span className="mr-1 underline cursor-pointer text-npv_purple">
                              browse
                            </span>
                            to upload
                          </p>
                          <p className="text-[12px] lg:text-[13px] text-[#676767]">
                            Supported formats:{" "}
                            <span className="capitalize">
                              {acceptedFormat?.replace(".", "")}
                            </span>
                          </p>
                        </div>
                      </div>
                      <input
                        ref={documentRef}
                        className="invisible absolute top-0 left-0 w-full h-full z-20 cursor-pointer"
                        type="file"
                        multiple
                        onChange={(e) => handleDocumentInputChange(e)}
                        accept={acceptedFormat || ""}
                      />
                    </>
                  )}
                </div>
                {selectedDocument?.documentType == "SURVEY_PLAN" && (
                  <>
                    <div className="mb-10">
                      <p className="text-[#707070] text-[18px] font-semibold mb-3 mt-10">
                        Positional data
                      </p>
                      <NpvInput
                        fullWidth
                        label="Northing"
                        type="text"
                        name="northing"
                        placeholder="Enter northing as found on survey plan "
                        value={values?.northing}
                        onChange={handleChange}
                        onBlur={handleBlur}
                      />

                      <NpvInput
                        fullWidth
                        label="Easting"
                        type="text"
                        name="easting"
                        placeholder="Enter easting as found on survey plan."
                        value={values?.easting}
                        onChange={handleChange}
                        onBlur={handleBlur}
                      />
                      <NpvInput
                        fullWidth
                        label="Zone"
                        type="text"
                        name="zone"
                        placeholder="Enter zone as found on survey plan E.g UTM zone, NTM zone"
                        value={values?.zone}
                        onChange={handleChange}
                        onBlur={handleBlur}
                      />
                    </div>

                    <FieldArray name="sideData">
                      {({ push, remove }) => (
                        <>
                          <div className="flex justify-between items-center mb-4">
                            <p className="text-[#707070] text-[18px] font-semibold">
                              Boundaries
                            </p>
                            {/* <Button
                            className="!bg-teal-500 !normal-case !text-[14px] !text-white !font-semibold"
                            startIcon={<FaPlus />}
                            onClick={() =>
                              push({
                                distance: 0,
                                angle: 0,
                                bearing: 0
                              })
                            }>
                            Add side data
                          </Button> */}
                          </div>
                          <div className="flex flex-col w-full gap-5">
                            {values?.sideData?.map(
                              (data: any, index: number) => (
                                <div
                                  className={`w-full border border-py_black-100 p-3 rounded-[12px] divide-x-2`}
                                  key={index}>
                                  <div className="flex flex-col gap-3">
                                    <div className="w-full flex items-center justify-between">
                                      <p className="font-bold mb-0">
                                        Boundary #{index + 1}
                                      </p>
                                      <IconButton
                                        className="!text-red-700 disabled:!text-npv_disabled_text !w-fit !text-[18px]"
                                        onClick={() => remove(index)}
                                        disabled={values?.sideData.length <= 3}>
                                        <FaCircleXmark />
                                      </IconButton>
                                    </div>
                                    <div className="flex flex-wrap gap-4 items-center">
                                      <div className="flex-1">
                                        <NpvInput
                                          fullWidth
                                          label="Distance"
                                          placeholder="Enter distance"
                                          name={`sideData.${index}.distance`}
                                          value={data.distance}
                                          onChange={handleChange}
                                        />
                                      </div>

                                      <div className="flex-1">
                                        <NpvInput
                                          fullWidth
                                          label="Angle"
                                          placeholder="Enter angle"
                                          name={`sideData.${index}.angle`}
                                          value={data.angle}
                                          onChange={handleChange}
                                        />
                                      </div>
                                      <div className="flex-1">
                                        <NpvInput
                                          fullWidth
                                          label="Bearing"
                                          placeholder="Enter bearing"
                                          name={`sideData.${index}.bearing`}
                                          value={data.bearing}
                                          onChange={handleChange}
                                        />
                                      </div>
                                    </div>
                                  </div>
                                </div>
                              )
                            )}
                          </div>

                          <Button
                            className="!bg-transparent !w-full !normal-case !text-[14px] !text-black !font-semibold !mb-10 !mt-4 !border !border-black !border-solid !py-3 !rounded-[12px]"
                            startIcon={<FaPlus />}
                            onClick={() =>
                              push({
                                distance: null,
                                angle: null,
                                bearing: null
                              })
                            }>
                            Add
                          </Button>
                        </>
                      )}
                    </FieldArray>
                  </>
                )}

                <div className="mt-6 lg:mt-10 flex items-center gap-4 justify-center">
                  <NpvButton
                    extraClass="!px-8"
                    variant="SecondaryOutline"
                    click={() => {
                      // setOpenFileUploadDialog(false);
                      setSelectedFile(null);
                      setSelectedDocument(null);
                    }}>
                    Cancel
                  </NpvButton>
                  <NpvButton
                    type="submit"
                    extraClass="!px-8"
                    isDisabled={!selectedFile || onUploadFile.isPending}
                    loading={onUploadFile.isPending}
                    // click={() => {
                    //   handleUploadFile();
                    // }}
                  >
                    Upload
                  </NpvButton>
                </div>
              </form>
            );
          }}
        </Formik>
      </NpvDialog>
      <NpvDialog
        showCloseIcon={false}
        title={`${getDocumentTypeName(selectedSample || "")} sample`}
        dialogProps={{
          open: !!selectedSample,
          onClose: () => setSelectedSample(null)
        }}>
        <div>
          <img
            alt={`${getDocumentTypeName(selectedSample || "")} sample document`}
            src={getSampleFile(selectedSample || "")}
            className="h-[450px] w-full rounded-[12px] shadow-[1px_0px_4px_0px_#2D2D2D4] object-contain border-[1px] border-npv_grey/75 blur-[2px]"
          />
        </div>
        <div className="mt-6 lg:mt-10 flex items-center gap-4 justify-center">
          <NpvButton
            extraClass="!px-8"
            variant="SecondaryOutline"
            click={() => {
              setSelectedSample(null);
            }}>
            Close
          </NpvButton>
        </div>
      </NpvDialog>

      <OverlapAlertModal
        isOpen={showOverlapAlert}
        onClose={() => setShowOverlapAlert(false)}
        onViewMap={() => {
          setShowOverlapAlert(false);
          setShowOverlapMap(true);
        }}
        message={overlapData.message}
      />

      <OverlapMapModal
        isOpen={showOverlapMap}
        onClose={() => setShowOverlapMap(false)}
        searchCoordinates={overlapData.searchCoordinates}
        overlapCoordinates={overlapData.overlapCoordinates}
      />
    </div>
  );
};

// "http://161.35.9.144:8080/cdn/npv/uploads/2_1721516843208-file.PNG"

// ("http://161.35.9.144:8080/cdn/npv/uploads/2_1721517337573-file.pdf");
