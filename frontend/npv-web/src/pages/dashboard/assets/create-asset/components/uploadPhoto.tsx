import { StoredImage } from "../../../../../components/stored-image";
/* eslint-disable @typescript-eslint/no-explicit-any */
import * as React from "react";
import { Button } from "@mui/material";
import { IPropertyData } from "../../../../../types";
import { NpvButton, NpvDialog } from "../../../../../components";
import { useMutation } from "@tanstack/react-query";
import { uploadFile } from "../../../../../services";
import { useUser } from "../../../../../context";
import toast from "react-hot-toast";
import { formatImageUrl } from "../../../../../utils";

interface IUploadPhotosProps {
  handleCreateProperty: () => void;
  handleBack: () => void;
  setPropertyData: any;
  isLoading: boolean;
  propertyData: IPropertyData;
}

type TImageTypes =
  | "mainPropertyImageUrl"
  | "propertyImageUrl1"
  | "propertyImageUrl2";

export const UploadPhoto = ({
  handleCreateProperty,
  handleBack,
  isLoading,
  propertyData,
  setPropertyData
}: IUploadPhotosProps) => {
  const imageRef = React.useRef<any>(null);
  const { user } = useUser();

  const [imageUploadType, setImageUploadType] =
    React.useState<TImageTypes | null>(null);
  const [selectedFile, setSelectedFile] = React.useState<File | null>(null);

  const onUploadImage = useMutation({
    mutationKey: ["uploadPropertyImages"],

    mutationFn: (payload: any) =>
      uploadFile({
        userId: user?.id,
        payload
      }),

    onSuccess(data) {
      if (imageUploadType == "mainPropertyImageUrl") {
        setPropertyData({
          ...propertyData,
          mainPropertyImageUrl: data?.fileUrl
        });
      } else if (imageUploadType == "propertyImageUrl1") {
        setPropertyData({
          ...propertyData,
          propertyImageUrl1: data?.fileUrl
        });
      } else if (imageUploadType == "propertyImageUrl2") {
        setPropertyData({
          ...propertyData,
          propertyImageUrl2: data?.fileUrl
        });
      }
      setSelectedFile(null);
      setImageUploadType(null);
    },

    onError() {
      toast.error(
        "An error occurred while uploading your file, please try again."
      );
    }
  });

  const handleImageInputChange = (event: any) => {
    const selectedFile = event.target.files[0];
    setSelectedFile(selectedFile);
  };

  const handleUploadImage = () => {
    const fileData = new FormData();

    if (selectedFile) {
      fileData.append("file", selectedFile);

      onUploadImage.mutate(fileData);
    }
  };

  return (
    <div>
      <div>
        <div className="panel-head"><h2>Property photos</h2></div>
        <div className="dropzone"
          onDragOver={(event) => event.preventDefault()}
          onDrop={(event) => {
            event.preventDefault();
            const file = event.dataTransfer.files[0];
            if (file && /\.(png|jpe?g|webp)$/i.test(file.name)) {
              setImageUploadType("mainPropertyImageUrl");
              setSelectedFile(file);
            }
          }}>
          <span aria-hidden="true">&#8679;</span>
          <h3>Drag and drop property photos</h3>
          <p>or choose files from your device</p>
          <small>Upload clear images that help identify the property.</small>
          <div className="mt-5"><NpvButton variant="SecondaryOutline" click={() => setImageUploadType("mainPropertyImageUrl")}>
            {propertyData.mainPropertyImageUrl ? "Replace main photo" : "Choose photos"}
          </NpvButton></div>
        </div>
        <div className="upload-list">
          {([
            ["mainPropertyImageUrl", "Main property photo", "Required"],
            ["propertyImageUrl1", "Additional photo 1", "Optional"],
            ["propertyImageUrl2", "Additional photo 2", "Optional"]
          ] as const).map(([key, label, requirement]) => (
            <div className="upload-row" key={key}>
              <div className="flex items-center gap-3 min-w-0">
                {propertyData[key] && <StoredImage src={formatImageUrl(propertyData[key])} alt={label + " preview"} className="w-14 h-14 rounded-lg object-cover" />}
                <div><strong>{label}</strong><small>{requirement}</small></div>
              </div>
              <button type="button" className="upload-btn" onClick={() => setImageUploadType(key)}>{propertyData[key] ? "Replace" : "Upload"}</button>
            </div>
          ))}
        </div>
        <div className="actions between flex-wrap">
          <NpvButton variant="SecondaryOutline" click={handleBack}>&larr; Back</NpvButton>
          <NpvButton isDisabled={!propertyData.mainPropertyImageUrl || isLoading} click={handleCreateProperty} loading={isLoading}>Submit property</NpvButton>
        </div>
      </div>

      <NpvDialog
        showCloseIcon={false}
        title="Upload Image"
        dialogProps={{
          open: !!imageUploadType,
          onClose: () => setImageUploadType(null)
        }}>
        {selectedFile ? (
          <>
            <img
              src={URL.createObjectURL(selectedFile)}
              className="h-[200px] w-full shadow-[1px_0px_4px_0px_#2D2D2D4] object-cover border border-gray-300"
            />

            <input
              ref={imageRef}
              className="invisible absolute top-0 left-0 w-full h-full z-20 cursor-pointer"
              type="file"
              multiple
              onChange={(e) => handleImageInputChange(e)}
              accept=".png, .jpeg, .jpg, .webp"
            />

            <Button
              className="!text-[10px] !text-npv_purple !normal-case !font-semibold"
              onClick={() => {
                setSelectedFile(null);
                imageRef.current.click();
              }}>
              Change
            </Button>
          </>
        ) : (
          <>
            <div className="w-full border border-gray-300 bg-gray-50 border-dashed my-6 p-6 h-[200px] flex items-center justify-center">
              <div className="flex flex-col gap-2 items-center">
                <p className="text-gray-600 font-semibold text-[16px]">
                  <Button
                    variant="text"
                    className="!text-[16px] !font-bold !normal-case !py-[0px]"
                    onClick={() => imageRef.current.click()}>
                    Select
                  </Button>
                  or drag and drop file to upload
                </p>
              </div>
            </div>
            <input
              ref={imageRef}
              className="invisible absolute top-0 left-0 w-full h-full z-20 cursor-pointer"
              type="file"
              multiple
              onChange={(e) => handleImageInputChange(e)}
              accept=".png, .jpeg, .jpg, .webp"
            />
          </>
        )}

        <div className="mt-6 lg:mt-10 flex items-center gap-4 justify-center">
          <NpvButton
            variant="SecondaryOutline"
            click={() => {
              setImageUploadType(null);
              setSelectedFile(null);
            }}>
            Cancel
          </NpvButton>
          <NpvButton
            isDisabled={!selectedFile || onUploadImage.isPending}
            loading={onUploadImage.isPending}
            click={handleUploadImage}>
            Upload Image
          </NpvButton>
        </div>
      </NpvDialog>
    </div>
  );
};
