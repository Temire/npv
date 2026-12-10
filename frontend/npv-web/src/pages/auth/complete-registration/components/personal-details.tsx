/* eslint-disable @typescript-eslint/no-explicit-any */
import { Formik } from "formik";
import * as React from "react";
import * as Yup from "yup";
import { Button, IconButton } from "@mui/material";
import { IoCloseCircle } from "react-icons/io5";
import { MdOutlineFileUpload } from "react-icons/md";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import toast from "react-hot-toast";
import { useNavigate } from "react-router-dom";
import { NpvSelect, NpvInput, NpvButton } from "../../../../components";
import { NpvDialog } from "../../../../components/dialog/npv-dialog";
import { idTypes } from "../../../../config/data";
import { useUser } from "../../../../context";
import { userRegistrationStep2, uploadFile } from "../../../../services";
import { REG_COMPLETE_URL } from "../../../../utils/routes.url";

interface IUserId {
  userId?: number;
  idType?: string;
  idNumber?: string;
  fileUrl?: string;
  image?: any;
  document?: any;
}
interface IUploadedFile {
  fileName?: string;
  fileUrl?: string;
  uploadDate?: string;
}

const validationSchema = Yup.object().shape({
  idType: Yup.string().required("Id type is required"),
  idNumber: Yup.string().required("Id number is required"),
  fileUrl: Yup.string().required("File is required")
});

/** KYC step 1: identification only. Shown by KycStepGate while the status is STEP_1. */
export const PersonalDetails = () => {
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const { user, setUser } = useUser();
  const documentRef = React.useRef<any>(null);

  const [openImageDialog, setOpenImageDialog] = React.useState(false);

  const [selectedFile, setSelectedFile] = React.useState<File | null>(null);

  const [uploadedFile, setUploadedFile] = React.useState<IUploadedFile | null>(
    null
  );

  const [initialValues, setInitialValues] = React.useState<IUserId>({
    userId: user?.id,
    idType: "",
    idNumber: "",
    fileUrl: "fileUrl",
    image: null,
    document: null
  });

  const onUserIdInfoRegistration = useMutation({
    mutationKey: ["userIdInfo"],
    mutationFn: userRegistrationStep2,
    onSuccess(data) {
      toast.success("Identity documents added successfully!");
      // data.step is the stored status (STEP_2); nextStep (LAST_STEP) is not a status.
      setUser({ ...user, registrationStatus: data?.step ?? "STEP_2" });
      void queryClient.invalidateQueries({ queryKey: ["userDetails"] });
      navigate(REG_COMPLETE_URL, { replace: true });
    },
    onError(error: any) {
      toast.error(error?.response?.data?.responseMessage);
    }
  });

  const onUploadId = useMutation({
    mutationKey: ["uploadUserId"],

    mutationFn: (payload: any) =>
      uploadFile({
        userId: user?.id,
        payload
      }),

    onSuccess(data) {
      setOpenImageDialog(false);
      setUploadedFile(data);
    },

    onError() {
      toast.error(
        "An error occurred while uploading your file, please try again."
      );
    }
  });

  const handleUserIdInfoRegistration = (values: any) => {
    onUserIdInfoRegistration.mutate({
      ...values,
      userId: user?.id,
      fileUrl: uploadedFile?.fileUrl
    });
  };

  const handleUploadId = () => {
    const fileData = new FormData();

    if (selectedFile) {
      fileData.append("file", selectedFile);

      onUploadId.mutate(fileData);
    }
  };

  const handleDocumentInputChange = (event: any) => {
    const selectedFile = event.target.files[0];
    setSelectedFile(selectedFile);
  };

  const handleOpenUploadDialog = () => {
    setOpenImageDialog(true);
  };

  return (
    <section className="w-full flex items-center justify-center text-center">
      <div className="w-full max-w-[512px]">
        <Formik
          initialValues={initialValues}
          validationSchema={validationSchema}
          enableReinitialize
          onSubmit={async (values: any) => {
            handleUserIdInfoRegistration(values);
          }}>
          {({
            handleBlur,
            handleSubmit,
            handleChange,
            values: { idType, idNumber, fileUrl, image, document, userId }
          }) => {
            return (
              <form onSubmit={handleSubmit}>
                <h2 className="font-semibold text-[#313131] text-[24px] lg:text-[40px] mb-4">
                  Personal Details
                </h2>
                <p className="font-normal text-[#313131] text-[12px] lg:text-[16px] mb-10">
                  Step 1 of 2: add the identification document for your
                  account. Your address comes next.
                </p>

                <div className="flex flex-col gap-4">
                  <NpvSelect
                    fullWidth
                    label="Identification Card Type"
                    type="text"
                    name="idType"
                    placeholder="Choose type"
                    value={idType}
                    onChange={handleChange}
                    onBlur={handleBlur}
                    hasObjects
                    useValue
                    selectableObjects={idTypes}
                  />
                  <NpvInput
                    fullWidth
                    label="Identification Card no."
                    type="text"
                    name="idNumber"
                    placeholder="Enter card number"
                    value={idNumber}
                    onChange={handleChange}
                    onBlur={handleBlur}
                  />

                  {uploadedFile ? (
                    <div className="w-full p-4 border rounded-lg flex justify-between items-center gap-10 mb-10 relative cursor-pointer">
                      <div className="flex items-center gap-2">
                        <p className="text-[14px] text-npv_purple font-semibold">
                          {uploadedFile?.fileName}
                        </p>
                      </div>
                      <IconButton onClick={() => setUploadedFile(null)}>
                        <IoCloseCircle className="text-[crimson]" />
                      </IconButton>
                    </div>
                  ) : (
                    <div
                      className="w-full h-20 border rounded-lg flex justify-center items-center mb-10 relative cursor-pointer"
                      onClick={() => {
                        setInitialValues({
                          userId,
                          idType,
                          idNumber,
                          fileUrl,
                          image,
                          document
                        } as any);
                        handleOpenUploadDialog();
                      }}>
                      <div className="text-center flex items-center gap-4">
                        <div>
                          <MdOutlineFileUpload />
                        </div>
                        <p className="text-[14px] font-semibold text-black">
                          Click to upload document
                        </p>
                      </div>
                    </div>
                  )}
                </div>

                <NpvButton
                  isFullWidth
                  type="submit"
                  extraClass="!w-full"
                  isDisabled={
                    !uploadedFile || onUserIdInfoRegistration.isPending
                  }
                  loading={onUserIdInfoRegistration.isPending}>
                  Submit
                </NpvButton>
              </form>
            );
          }}
        </Formik>
      </div>

      <NpvDialog
        showCloseIcon={false}
        title="Upload ID"
        dialogProps={{
          open: openImageDialog,
          onClose: () => setOpenImageDialog(!openImageDialog)
        }}>
        <div className="h-16" />
        {selectedFile ? (
          <>
            {selectedFile.type.startsWith("image") ? (
              <img
                src={URL.createObjectURL(selectedFile)}
                className="h-[200px] w-full rounded-[12px] shadow-[1px_0px_4px_0px_#2D2D2D4] object-contain border border-npv_grey"
              />
            ) : (
              <div className="w-full border-[2px] border-npv_purple/75 shadow-[1px_0px_4px_0px_#2D2D2D4] bg-[#80008008] border-dashed rounded-[12px] mt-6 p-6 flex items-center font-semibold">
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

            <Button
              className="!text-[10px] !text-npv_purple !normal-case !font-semibold"
              onClick={() => {
                setSelectedFile(null);
                documentRef.current.click();
              }}>
              Change
            </Button>
          </>
        ) : (
          <>
            <div className="w-full border-[2px] border-npv_purple/75 shadow-[1px_0px_4px_0px_#2D2D2D4] bg-[#80008008] border-dashed rounded-[12px] my-6 p-6 h-[250px] flex items-center justify-center">
              <div className="flex flex-col gap-2 items-center">
                <p className="text-npv_grey font-semibold text-[16px]">
                  Drag and drop file to upload
                </p>
                <p className="text-npv_grey font-medium text-[12px]">or</p>
                <NpvButton click={() => documentRef.current.click()}>
                  Select file
                </NpvButton>
              </div>
            </div>
            <input
              ref={documentRef}
              className="invisible absolute top-0 left-0 w-full h-full z-20 cursor-pointer"
              type="file"
              multiple
              onChange={(e) => handleDocumentInputChange(e)}
              accept=".pdf, .png, .jpeg, .jpg"
            />
          </>
        )}

        <div className="mt-6 lg:mt-10 flex items-center gap-4 justify-center">
          <NpvButton
            variant="SecondaryOutline"
            click={() => {
              setOpenImageDialog(false);
              setSelectedFile(null);
            }}>
            Cancel
          </NpvButton>
          <NpvButton
            isDisabled={!selectedFile || onUploadId.isPending}
            loading={onUploadId.isPending}
            click={handleUploadId}>
            Upload
          </NpvButton>
        </div>
      </NpvDialog>
    </section>
  );
};
