/* eslint-disable @typescript-eslint/no-explicit-any */
import { Formik } from "formik";
import * as React from "react";
import * as Yup from "yup";
import { NpvInput, NpvSelect } from "../../../components/inputs";
import { Button, IconButton } from "@mui/material";
import { LuImagePlus } from "react-icons/lu";
import { IoCloseCircle } from "react-icons/io5";
import { MdOutlineFileUpload } from "react-icons/md";
import { useMutation } from "@tanstack/react-query";
import { uploadFile, userRegistrationStep2 } from "../../../services";
// import { toast } from "react-toastify";
import toast from "react-hot-toast";
import { useNavigate } from "react-router-dom";
// import { RegistrationStatus } from "../../types/enums";
import { useAuth, useUser } from "../../../context";
import { DASHBOARD_URL } from "../../../utils/routes.url";
import { idTypes } from "../../../config/data";
import { NpvButton } from "../../../components";
import { NpvDialog } from "../../../components/dialog/npv-dialog";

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

const PersonalDetails = () => {
  const navigate = useNavigate();
  const { user, setUser } = useUser();
  const { isLoggedIn } = useAuth();
  const imageRef = React.useRef<any>(null);
  const documentRef = React.useRef<any>(null);

  // const userId = JSON.parse(localStorage.getItem("Us_d")).id;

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
  const [imagePreview, setImagePreview] = React.useState("");

  React.useEffect(() => {
    if (isLoggedIn && user?.registrationStatus == "COMPLETED") {
      navigate(DASHBOARD_URL);
    }
  }, [isLoggedIn, navigate, user?.registrationStatus]);

  const onUserIdInfoRegistration = useMutation({
    mutationKey: ["userIdInfo"],
    mutationFn: userRegistrationStep2,
    onSuccess(data) {
      toast.success("Identity documents added successfully!");
      setUser({ ...user, registrationStatus: data?.nextStep });

      navigate(DASHBOARD_URL);
      // goToNextRegistrationPage(data?.nextStep);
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

  const handleFilePick = () => {
    if (imageRef && imageRef.current) imageRef.current.click();
  };

  const handleFileInputChange = (event: any) => {
    const selectedFile = event.target.files[0];
    setInitialValues({ ...initialValues, image: selectedFile });
    const reader: any = new FileReader();
    reader.onloadend = () => {
      setImagePreview(reader.result);
    };
    if (selectedFile) {
      reader.readAsDataURL(selectedFile);
    }
  };

  const handleDocumentInputChange = (event: any) => {
    const selectedFile = event.target.files[0];
    setSelectedFile(selectedFile);
  };

  const handleOpenUploadDialog = () => {
    setOpenImageDialog(true);
  };

  // const goToNextRegistrationPage = (nextStep: string) => {
  //   switch (nextStep) {
  //     case RegistrationStatus.STEP_1:
  //       navigate(AUTH_PAGE_URL);
  //       break;
  //     case RegistrationStatus.STEP_2:
  //       // navigate(REG_PERSONAL_DETAILS_URL);
  //       break;
  //     case RegistrationStatus.LAST_STEP:
  //       navigate(REG_COMPLETE_URL);
  //       break;
  //     case RegistrationStatus.COMPLETED:
  //       // navigate(CHOOSE_PLAN_URL);
  //       navigate("/choose-plan");
  //       break;
  //     default:
  //       break;
  //   }
  // };

  return (
    <section className="auth-form-page">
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
                <p className="registration-eyebrow">Registration</p>
                <h2 className="font-semibold text-[#313131] text-[24px] lg:text-[40px] mb-4">
                  Personal Details
                </h2>
                <p className="font-normal text-[#313131] text-[12px] lg:text-[16px] mb-6">
                  Let’s get you all set up so you can access your personal
                  account.
                </p>
                <ol className="registration-steps" aria-label="Registration progress">
                  <li aria-current="step">1 Identity details</li>
                  <li>2 Address details</li>
                </ol>
                <div className="my-7 flex item-center justify-center">
                  {image && imagePreview ? (
                    <>
                      <div>
                        <div className="w-[132px] h-[132px] ">
                          <img
                            src={imagePreview}
                            className="w-full rounded-[0.5rem] object-cover"
                            alt=""
                          />
                        </div>
                        <Button
                          className="!text-[10px] !text-npv_purple !normal-case !font-normal"
                          onClick={() => {
                            setInitialValues({
                              ...initialValues,
                              image: null
                            } as any);
                          }}>
                          Remove
                        </Button>
                      </div>
                    </>
                  ) : (
                    <div
                      className="rounded-2xl border border-dashed border-npv_purple w-[132px] h-[132px] cursor-pointer flex items-center justify-center relative"
                      onClick={() => {
                        setInitialValues({
                          userId,
                          idType,
                          idNumber,
                          fileUrl,
                          image,
                          document
                        } as any);
                        handleFilePick();
                      }}>
                      <div>
                        <div className="text-center mb-2">
                          <LuImagePlus className="text-npv_purple mx-auto text-[24px]" />
                        </div>
                        <p className="text-[12px] font-medium text-npv_purple">
                          Upload your photo
                        </p>
                      </div>
                      <input
                        ref={imageRef}
                        onChange={handleFileInputChange}
                        type="file"
                        className="hidden absolute w-full h-full top-0 left-0 bottom-0"
                        accept="image/*"
                      />
                    </div>
                  )}
                </div>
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
                  {/* <div className="flex flex-wrap gap-5 items-center">
                    <div className="w-full lg:w-[calc(50%-10px)]">
                      <NpvSelect
                        fullWidth
                        label="Identification Card"
                        type="text"
                        name="id_type"
                        placeholder="Choose type"
                        value={id_type}
                        onChange={handleChange}
                        onBlur={handleBlur}
                        hasObjects
                        useValue
                        selectableObjects={[]}
                      />
                    </div>
                    <div className="w-full lg:w-[calc(50%-10px)]">
                      <NpvInput
                        fullWidth
                        label="Identification Card no."
                        type="text"
                        name="id_number"
                        placeholder="Enter card number"
                        value={id_number}
                        onChange={handleChange}
                        onBlur={handleBlur}
                      />
                    </div>
                  </div> */}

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
        // details="Upload a minimum dimension of 400px by 300px"
        //  width="634px"
        dialogProps={{
          open: openImageDialog,
          onClose: () => setOpenImageDialog(!openImageDialog)
        }}>
        {selectedFile ? (
          <>
            {selectedFile.type.startsWith("image") ? (
              <img
                src={URL.createObjectURL(selectedFile)}
                className="h-[200px] w-full rounded-[12px] shadow-[1px_0px_4px_0px_#2D2D2D4] object-cover"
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

export default PersonalDetails;
