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
        <div className="mb-10">
          <h2 className="mb-3 text-black text-[25px] font-semibold">
            Upload your property photos
          </h2>
          <p className="text-[#707070] text-[15px]">
            Add a clear main photo to help reviewers identify the property. Two additional views are optional.
          </p>
        </div>

        <div className="flex flex-wrap items-stretch gap-6">
          <div className="w-full lg:w-[calc(50%-12px)]">
            <p className="mb-2 text-sm font-semibold text-gray-800">
              Main property photo <span className="text-red-600">(required)</span>
            </p>
            <div className="relative h-[400px] w-full rounded-[8px] border border-dashed border-gray-300 bg-gray-50">
              {propertyData?.mainPropertyImageUrl ? (
                <>
                  <img src={formatImageUrl(propertyData.mainPropertyImageUrl)} alt="Main property photo preview" className="h-full w-full rounded-[8px] object-cover" />
                  <Button variant="contained" className="!absolute !bottom-3 !right-3 !bg-white !text-gray-900 !normal-case !shadow" onClick={() => setImageUploadType("mainPropertyImageUrl")}>Replace photo</Button>
                </>
              ) : (
                <div className="flex h-full items-center justify-center">
                  <Button variant="text" className="!text-gray-500 !font-semibold !normal-case" onClick={() => setImageUploadType("mainPropertyImageUrl")}>Add main property photo</Button>
                </div>
              )}
            </div>
          </div>

          <div className="flex w-full flex-col gap-5 lg:w-[calc(50%-12px)]">
            <div className="flex min-h-[172px] flex-1 flex-col">
              <p className="mb-2 text-sm font-semibold text-gray-800">Additional photo 1 <span className="font-normal text-gray-500">(optional)</span></p>
              <div className="relative min-h-[145px] flex-1 rounded-[8px] border border-dashed border-gray-300 bg-gray-50">
                {propertyData?.propertyImageUrl1 ? (
                  <>
                    <img src={formatImageUrl(propertyData.propertyImageUrl1)} alt="Additional property photo 1 preview" className="h-full w-full rounded-[8px] object-cover" />
                    <Button variant="contained" className="!absolute !bottom-3 !right-3 !bg-white !text-gray-900 !normal-case !shadow" onClick={() => setImageUploadType("propertyImageUrl1")}>Replace photo</Button>
                  </>
                ) : (
                  <div className="flex h-full items-center justify-center">
                    <Button variant="text" className="!text-gray-500 !font-semibold !normal-case" onClick={() => setImageUploadType("propertyImageUrl1")}>Add another photo</Button>
                  </div>
                )}
              </div>
            </div>
            <div className="flex min-h-[172px] flex-1 flex-col">
              <p className="mb-2 text-sm font-semibold text-gray-800">Additional photo 2 <span className="font-normal text-gray-500">(optional)</span></p>
              <div className="relative min-h-[145px] flex-1 rounded-[8px] border border-dashed border-gray-300 bg-gray-50">
                {propertyData?.propertyImageUrl2 ? (
                  <>
                    <img src={formatImageUrl(propertyData.propertyImageUrl2)} alt="Additional property photo 2 preview" className="h-full w-full rounded-[8px] object-cover" />
                    <Button variant="contained" className="!absolute !bottom-3 !right-3 !bg-white !text-gray-900 !normal-case !shadow" onClick={() => setImageUploadType("propertyImageUrl2")}>Replace photo</Button>
                  </>
                ) : (
                  <div className="flex h-full items-center justify-center">
                    <Button variant="text" className="!text-gray-500 !font-semibold !normal-case" onClick={() => setImageUploadType("propertyImageUrl2")}>Add another photo</Button>
                  </div>
                )}
              </div>
            </div>
          </div>
        </div>

        <div>
          <NpvButton variant="SecondaryOutline" extraClass="!px-8" click={handleBack}>Back to documents</NpvButton>
          <NpvButton
            extraClass="!px-10 !py-3 !mt-10"
            isDisabled={!propertyData.mainPropertyImageUrl || isLoading}
            click={handleCreateProperty}
            loading={isLoading}>
            Create property
          </NpvButton>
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
