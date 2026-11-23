import { PhotoIcon } from "@heroicons/react/16/solid";
import { Button, Chip } from "@mui/material";
import { useState } from "react";
import { generatePath, useNavigate } from "react-router-dom";
import { NpvDialog } from "../../../components/dialog/npv-dialog";
import { NAIRA } from "../../../config";
import {
  ApprovalStatus,
  IPropertyData,
  IPropertyDataDefault,
} from "../../../types";
import { SETTINGS_URL, VIEW_ASSET_URL } from "../../../utils";
import { StatusChip } from "./status-chip";

export const AssetCard = ({
  pageView,
  asset,
  documents,
}: {
  pageView: string;
  asset: IPropertyData | IPropertyDataDefault;
  documents?: number;
}) => {
  const navigate = useNavigate();
  const [openSubscriptionModal, setOpenSubscriptionModal] = useState(false);

  const viewProperty = () => {
    const path = generatePath(VIEW_ASSET_URL, {
      propertyId: `${asset?.id}`,
    });
    navigate(path);
  };

  const isDefaultAsset = (
    asset: IPropertyData | IPropertyDataDefault
  ): asset is IPropertyDataDefault => {
    return "hasCertificateOfOccupancy" in asset;
  };

  if (!isDefaultAsset(asset)) {
    return (
      <div className="border rounded-[12px] overflow-hidden transition-transform duration-300 hover:scale105 relative">
        {/* <Chip
        className="!absolute !top-2 !right-2 !z-10 !duration-500 !bg-green-600"
        label={
          <div className="flex items-center gap-2 text-white font-semibold">
            <CheckBadgeIcon className="w-4" />
            <span>Approved</span>
          </div>
        }
      /> */}
        {pageView === "my-assets" && (
          <StatusChip status={asset?.approvalStatus as ApprovalStatus} />
        )}
        {!asset?.mainPropertyImageUrl ? (
          <div className="w-full h-48 flex items-center justify-center bg-gray-100">
            <PhotoIcon className="w-5 text-gray-500" />
          </div>
        ) : (
          <img
            src={asset?.mainPropertyImageUrl}
            alt={asset.title || "Property"}
            className="w-full h-48 object-cover"
          />
        )}
        <div className="p-3">
          <h3 className="text-lg font-semibold mb-2 line-clamp-1">
            {asset?.title}
          </h3>
          <p className="text-gray-600 text-sm mb-2 line-clamp-2">
            {asset?.propertyAddress}
          </p>
          <div className="flex items-center gap-3">
            <Chip
              label={asset?.propertyType}
              className="!font-semibold !text-gray-600 !mb-2"
            />

            {documents && (
              <Chip
                label={`${documents} documents`}
                className="!font-semibold !text-gray-600 !mb-2"
              />
            )}
          </div>

          <div className="flex justify-between items-center">
            <span className="text-app_green font-bold">
              {NAIRA}
              {parseInt(asset?.cost as string).toLocaleString()}
            </span>

            <Button
              className="!bg-npv_purple !text-white !px-3 !py-1 !rounded hover:!bg-app_green/80! !transition-colors !duration-300 !normal-case !font-semibold"
              onClick={viewProperty}
            >
              View
            </Button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="border rounded-[12px] overflow-hidden transition-transform duration-300 hover:scale105 relative bg-white h-full flex flex-col justify-between">
      <div className="p-4">
        <h3 className="text-lg font-semibold mb-3 line-clamp-1">
          {asset?.title}
        </h3>

        <div className="space-y-2 text-sm text-gray-600">
          <div className="flex justify-between">
            <span className="font-medium">City:</span>
            <span>{asset.city}</span>
          </div>
          <div className="flex justify-between">
            <span className="font-medium">LGA/Province:</span>
            <span>{asset.lgaOrProvince}</span>
          </div>
          <div className="flex justify-between">
            <span className="font-medium">State:</span>
            <span>{asset.state}</span>
          </div>
          <div className="flex justify-between">
            <span className="font-medium">Country:</span>
            <span>{asset.country}</span>
          </div>
        </div>
      </div>

      <div className="p-4 pt-0 mt-auto">
        <Button
          className="!bg-npv_purple !text-white !w-full !py-2 !rounded hover:!bg-app_green/80! !transition-colors !duration-300 !normal-case !font-semibold disabled:!bg-gray-300 disabled:!text-gray-500"
          onClick={() => setOpenSubscriptionModal(true)}
          disabled={!asset.hasCertificateOfOccupancy}
        >
          View C of O
        </Button>
      </div>

      <NpvDialog
        title="Subscription Required"
        details="You need an active subscription to view the Certificate of Occupancy. Please upgrade your plan to access this feature."
        dialogProps={{
          open: openSubscriptionModal,
          onClose: () => setOpenSubscriptionModal(false),
        }}
      >
        <div className="flex justify-end gap-3 mt-6">
          <Button
            className="!text-gray-600 !normal-case"
            onClick={() => setOpenSubscriptionModal(false)}
          >
            Cancel
          </Button>
          <Button
            className="!bg-npv_purple !text-white !px-6 !py-2 !rounded hover:!bg-app_green/80! !transition-colors !duration-300 !normal-case !font-semibold"
            onClick={() => {
              setOpenSubscriptionModal(false);
              navigate(SETTINGS_URL, { state: { view: "Subscriptions" } });
            }}
          >
            View Plans
          </Button>
        </div>
      </NpvDialog>
    </div>
  );
};
