import { StoredPdf } from "../../../../components/stored-pdf";
import { StoredImage } from "../../../../components/stored-image";
import { PageTitle } from "../../../../components";
/* eslint-disable @typescript-eslint/no-explicit-any */
import * as React from "react";
import { Button, Chip, IconButton } from "@mui/material";
import { FaArrowLeftLong, FaCircleXmark } from "react-icons/fa6";
import { generatePath, useNavigate, useParams } from "react-router-dom";
import { useUser } from "../../../../context";
import { useMutation } from "@tanstack/react-query";
import toast from "react-hot-toast";
import { FaCheckCircle, FaPlus, FaTrash } from "react-icons/fa";
import { TbCloudUp } from "react-icons/tb";
import { NpvButton, NpvDialog, NpvInput } from "../../../../components";
import { resubmitDocuments, uploadFile, verifyProperty } from "../../../../services";
import { OverlapAlertModal } from "../../data-portal/components/overlap-alert-modal";
import { OverlapMapModal } from "../../data-portal/components/overlap-map-modal";
import {
  getDocumentTypeName,
  formatImageUrl,
  VIEW_ASSET_URL
} from "../../../../utils";
import { Worker, SpecialZoomLevel } from "@react-pdf-viewer/core";
import "@react-pdf-viewer/core/lib/styles/index.css";
import survey_sample from "../../../../assets/images/samples/survey.png";
import dod_sample from "../../../../assets/images/samples/dod.png";
import receipt_sample from "../../../../assets/images/samples/receipt.png";
import coo_sample from "../../../../assets/images/samples/coo.png";
import cos_sample from "../../../../assets/images/samples/cos.png";
import * as Yup from "yup";
import { Formik, FieldArray } from "formik";
import { IPropertyDocument } from "../../../../types";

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

const ResubmitDocuments = () => {
  const navigate = useNavigate();
  const { documentsToResubmit, propertyId } = useParams();
  const { user } = useUser();

  const documentRef = React.useRef<any>(null);

  // const [openFileUploadDialog, setOpenFileUploadDialog] = React.useState(false);
  const [selectedFile, setSelectedFile] = React.useState<File | null>(null);
  const [selectedSample, setSelectedSample] = React.useState<string | null>(
    null
  );
  const [selectedDocument, setSelectedDocument] = React.useState<any | null>(
    null
  );
  const [acceptedFormat, setAcceptedFormat] = React.useState<string | null>(
    null
  );
  const [isButtonDisabled, setIsButtonDisabled] = React.useState(true);

  const [documentTypes] = React.useState([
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
      name: "Other",
      documentType: "OTHER",
      documentUrl: "",
      formats: ".png, .jpeg, .jpg"
    }
  ]);

  const [filteredDocumentTypes, setFilteredDocumentTypes] = React.useState<
    IPropertyDocument[]
  >([]);

  const documentsToResubmitArray = documentsToResubmit?.split(",");

  React.useEffect(() => {
    const filteredDocument = documentTypes.filter((doc) =>
      documentsToResubmitArray?.includes(doc.documentType)
    );
    setFilteredDocumentTypes(filteredDocument);
  }, []);

  React.useEffect(() => {
    const allFilled = filteredDocumentTypes.every(
      (doc) => doc?.documentUrl?.trim() !== ""
    );
    console.log(allFilled);
    setIsButtonDisabled(!allFilled);
  }, [filteredDocumentTypes]);

  console.log(isButtonDisabled);

  // A resubmitted survey plan is checked against the register in the same way as a first
  // submission, so a corrected boundary that now collides is reported before the review.
  const [showOverlapAlert, setShowOverlapAlert] = React.useState(false);
  const [showOverlapMap, setShowOverlapMap] = React.useState(false);
  const [overlapData, setOverlapData] = React.useState<{
    message: string;
    searchCoordinates: { latitude: number; longitude: number }[];
    overlapCoordinates: { latitude: number; longitude: number }[][];
  }>({ message: "", searchCoordinates: [], overlapCoordinates: [] });

  const onCheckOverlap = useMutation({
    mutationKey: ["verifyResubmittedSurveyPlan"],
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

  const onReSubmitDocuments = useMutation({
    mutationKey: ["resubmitDocuments"],
    mutationFn: resubmitDocuments,
    onSuccess() {
      toast.success("Documents uploaded successfully.");
      const path = generatePath(VIEW_ASSET_URL, {
        propertyId: propertyId as string
      });
      navigate(path);
    },
    onError(error) {
      console.log(error);
      toast.error("Failed to submit documents. Please try again later.");
    }
  });

  const onUploadFile = useMutation({
    mutationKey: ["uploadDocuments"],
    mutationFn: (payload: any) =>
      uploadFile({
        userId: user?.id,
        payload
      }),
    onSuccess(data) {
      /*
       * On success:
       * -> Close the modal
       * -> Set selected file to null
       * -> Add document Url and document name to document object
       */
      toast.success("Document uploaded successfully");
      const documentArr: any = {
        ...selectedDocument,
        // documentType: selectedDocument?.documentType,
        documentUrl: data?.fileUrl
      };

      console.log(documentArr);

      const index = filteredDocumentTypes.findIndex(
        (doc: any) => doc.documentType === documentArr.documentType
      );

      console.log(index);

      // If the document exists, replace it
      if (index !== -1) {
        filteredDocumentTypes[index] = documentArr;
      } else {
        console.log("Document not found");
      }

      //   Ensure propertyData.documents is an array, even if it's undefined or null
      const currentDocuments = Array.isArray(filteredDocumentTypes)
        ? filteredDocumentTypes
        : [];

      // Check if the new document already exists in the current documents based on documentType
      const documentExists = currentDocuments.some(
        (doc) => doc.documentType === documentArr.documentType
      );

      // Add the new document only if it doesn't already exist
      const updatedDocuments = documentExists
        ? currentDocuments
        : [...currentDocuments, documentArr];

      setFilteredDocumentTypes(updatedDocuments);

      setTimeout(() => {
        setSelectedDocument(null);
        setSelectedFile(null);
        // setOpenFileUploadDialog(false);
      }, 1000);
    },
    onError(error) {
      console.log(error);

      toast.error("Failed to upload file. Please try again.");
    }
  });

  const handleResubmitDocuments = () => {
    onReSubmitDocuments.mutate({ payload: filteredDocumentTypes, propertyId });
  };

  const handleUploadFile = () => {
    const fileData = new FormData();

    if (selectedFile) {
      fileData.append("file", selectedFile);
      console.log(selectedFile);

      console.log(selectedDocument);

      onUploadFile.mutate(fileData);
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

  console.log(filteredDocumentTypes);

  const goBack = () => {
    navigate(-1);
  };

  return (
    <div className="resubmission-page">
      <PageTitle title="Resubmit documents" subtitle="Upload corrected documents requested during property review." />
      <div className="notice warning">Some documents need your attention. Review the requested items and upload the corrected files.</div>
      <Button
        onClick={goBack}
        variant="text"
        className="!flex !items-center !gap-3 !normal-case !font-semibold !text-black !mb-6">
        <FaArrowLeftLong />
        Go back
      </Button>
      <div>
        <h2 className="mb-3 text-black text-[25px] font-semibold">
          Documents to resubmit
        </h2>
        <div className="panel">
          <section className="document-upload-list">
            {filteredDocumentTypes.map((document) => (
              <div>
                {!document.documentUrl ? (
                  <div
                    className="w-full h-[300px] border border-dashed bg-npv_purple/5 border-npv_purple rounded-lg flex flex-col items-center justify-center gap-5 p-6 mb-3 hover:shadow-[0px_1px_2px_0px_rgba(60,64,67,0.3),0px_2px_6px_2px_rgba(60,64,67,0.15)] cursor-pointer duration-300"
                    onClick={() => handleOpenUploadDialog(document)}>
                    <div className="flex flex-col items-center gap-4">
                      <div>
                        {/* <IoCloudUpload className="text-npv_purple text-[40px] lg:text-[32px]" /> */}

                        <TbCloudUp className="text-[40px] lg:text-[56px] text-npv_purple" />
                      </div>
                      <NpvButton>
                        Upload {getDocumentTypeName(document?.documentType)}
                      </NpvButton>
                    </div>
                  </div>
                ) : (
                  <div className="w-full h-[300px] border bg-npv_purple/5 border-npv_purple rounded-lg flex flex-col items-center justify-center gap-5 mb-3 hover:shadow-[0px_1px_2px_0px_rgba(60,64,67,0.3),0px_2px_6px_2px_rgba(60,64,67,0.15)] cursor-pointer duration-300">
                    {document.documentUrl?.split(/[?#]/)[0].toLowerCase().endsWith(".pdf") ? (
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
                        className="h-full w-full rounded-[12px] shadow-[1px_0px_4px_0px_#2D2D2D4] object-cover"
                      />
                    )}
                  </div>
                )}
                <p className="text-[18px] font-semibold text-black flex gap-3">
                  {getDocumentTypeName(document?.documentType)}{" "}
                  {document.documentUrl && (
                    <FaCheckCircle className="text-green-700 text-[21px]" />
                  )}
                </p>
                <div className="flex flex-wrap gap-2 items-center">
                  <p>Accepted formats:</p>
                  {document.formats
                    ?.split(",")
                    .map((format) => (
                      <Chip
                        label={format.replace(".", "")}
                        className="!capitalize !font-medium"
                      />
                    ))}
                </div>
                <Button
                  variant="text"
                  onClick={() =>
                    setSelectedSample(document?.documentType as string)
                  }
                  className="!normal-case !underline !font-semibold !font-lato">
                  View Sample
                </Button>
              </div>
            ))}
          </section>
          <NpvButton
            extraClass="!px-10 !py-3 !text-[16px] !mt-10"
            click={handleResubmitDocuments}
            loading={onReSubmitDocuments.isPending}
            isDisabled={
              onReSubmitDocuments.isPending ||
              (!filteredDocumentTypes[0]?.documentUrl &&
                !filteredDocumentTypes[1]?.documentUrl &&
                !filteredDocumentTypes[2]?.documentUrl &&
                !filteredDocumentTypes[3]?.documentUrl &&
                !filteredDocumentTypes[4]?.documentUrl &&
                !filteredDocumentTypes[5]?.documentUrl)
            }>
            Submit
          </NpvButton>
        </div>
      </div>

      {/* Document upload modal */}
      <NpvDialog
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
            setTimeout(() => {
              handleUploadFile();
            }, 1000);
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
                          <p className="font-semibold text-[20px] text-[#454545]">
                            Drag and drop file or{" "}
                            <span className="mr-1 underline cursor-pointer text-npv_purple">
                              browse
                            </span>
                            to upload
                          </p>
                          <p className="text-[13px] text-[#676767]">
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
                        placeholder="Enter northing as found on survey plan"
                        value={values?.northing}
                        onChange={handleChange}
                        onBlur={handleBlur}
                      />

                      <NpvInput
                        fullWidth
                        label="Easting"
                        type="text"
                        name="easting"
                        placeholder="Enter easting as found on survey plan"
                        value={values?.easting}
                        onChange={handleChange}
                        onBlur={handleBlur}
                      />
                      <NpvInput
                        fullWidth
                        label="Zone"
                        type="text"
                        name="zone"
                        placeholder="Enter zone as found on survey plan"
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
                              Side data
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
                                        Side data #{index + 1}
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
                            Add side data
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

      {/* Sample Modal */}
      <NpvDialog
        showCloseIcon={false}
        title={`${getDocumentTypeName(selectedSample || "")} sample`}
        dialogProps={{
          open: !!selectedSample,
          onClose: () => setSelectedSample(null)
        }}>
        <div>
          <img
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

export default ResubmitDocuments;
