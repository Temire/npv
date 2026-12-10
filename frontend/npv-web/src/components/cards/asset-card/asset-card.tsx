import { Button } from "@mui/material";
import { useState } from "react";
import { generatePath, useNavigate } from "react-router-dom";
import { NpvDialog } from "../../../components/dialog/npv-dialog";
import {
  IPropertyData,
  IPropertyDataDefault,
} from "../../../types";
import { formatImageUrl, SETTINGS_URL, VIEW_ASSET_URL } from "../../../utils";
import { StoredImage } from "../../../components/stored-image";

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

    return <article className="property-card">
      {asset.mainPropertyImageUrl ? <StoredImage className="property-photo" style={{width:"100%",objectFit:"cover"}} src={formatImageUrl(asset.mainPropertyImageUrl)} alt={asset.title || "Property"} /> : <div className="property-photo" />}
      <div className="property-info">{pageView === "my-assets" && <span className={asset.approvalStatus === "APPROVED" ? "status approved" : "status pending"}>{asset.approvalStatus?.replace(/_/g," ").toLowerCase() || "Pending"}</span>}
        <h3>{asset.title}</h3><p>{asset.propertyAddress}</p><div className="property-meta"><span>{asset.propertyType}{documents != null ? " · "+documents+" documents" : ""}</span><button onClick={viewProperty}>View details →</button></div>
      </div>
    </article>;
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
          className="!bg-npv_purple !text-white !w-full !py-2 !rounded hover:!bg-app_green/80! !transition-colors !duration-300 !normal-case !font-semibold disabled:!bg-npv_disabled disabled:!text-npv_disabled_text"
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
