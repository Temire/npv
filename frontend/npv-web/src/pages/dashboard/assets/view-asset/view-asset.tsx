import { StoredImage } from "../../../../components/stored-image";
import { PageTitle } from "../../../../components/page-title";
/* eslint-disable @typescript-eslint/no-explicit-any */
import * as React from "react";

import { Button, Switch, Tab } from "@mui/material";
import { NpvTabs } from "../../../../components/tabs/npvTabs";
import PropertyDetails from "./components/property-detalls";
import { useParams, useNavigate, generatePath } from "react-router-dom";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { getPropertyCertificate, getPropertyCertificateContent, getPropertyDocuments, getPropertyOverlaps, getPropertyReviewHistory, getSingleProperty, setPropertyPublicSearchConsent } from "../../../../services";
import { FaArrowLeftLong, FaArrowRightLong } from "react-icons/fa6";
import { useUser } from "../../../../context";
import MapView from "./components/map-view";
import { FaImage } from "react-icons/fa6";
import {
  SkeletonLoader,
  SidebarSkeletonLoader,
} from "../../../../components/loaders";
import {
  formatImageUrl,
  getDocumentTypeName,
  RESUBMIT_DOCUMENT_URL,
} from "../../../../utils";
import { HiOutlineArrowDownOnSquareStack } from "react-icons/hi2";
import { useReactToPrint } from "react-to-print";
import { CertificateContent } from "../../../../components";

const ViewAsset = () => {
  const { propertyId } = useParams();
  const { user } = useUser();
  const navigate = useNavigate();
  const queryClient = useQueryClient();
  const [currentView, setCurrentView] = React.useState("Details");

  const ref = React.useRef<any>(null);

  const { data: property_data, isLoading: property_isLoading } = useQuery({
    queryKey: ["GetSingleProperty", propertyId],
    queryFn: () =>
      getSingleProperty({
        propertyId: propertyId,
      }),
    enabled: !!propertyId,
  });
  const consentMutation = useMutation({
    mutationFn: setPropertyPublicSearchConsent,
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["GetSingleProperty"] }),
  });

  const { data: certificate_data } = useQuery({
    queryKey: ["GetPropertyCertificate", propertyId],
    queryFn: () => getPropertyCertificate({ propertyId }),
    enabled: !!propertyId && property_data?.approvalStatus === "APPROVED",
  });
  // The specified certificate content: statement, documents submitted and stamp code. Composed
  // by the service so the printed certificate and the screen say the same thing.
  const { data: certificate_content } = useQuery({
    queryKey: ["GetPropertyCertificateContent", propertyId],
    queryFn: () => getPropertyCertificateContent({ propertyId }),
    enabled: !!propertyId && property_data?.approvalStatus === "APPROVED",
    retry: false,
  });
  const { data: review_history = [] } = useQuery({
    queryKey: ["GetPropertyReviewHistory", propertyId],
    queryFn: () => getPropertyReviewHistory({ propertyId }),
    enabled: !!propertyId,
  });
  const { data: documents_data, isLoading: documents_isLoading } = useQuery({
    queryKey: ["GetPropertyDocuments", propertyId],
    queryFn: () =>
      getPropertyDocuments({
        propertyId: propertyId,
      }),
    enabled: !!propertyId,
  });

  // Fetched with the map, not with the page: the boundary comparison is only needed once the
  // owner asks to see it.
  const { data: overlap_data } = useQuery({
    queryKey: ["GetPropertyOverlaps", propertyId],
    queryFn: () => getPropertyOverlaps({ propertyId }),
    enabled: !!propertyId && currentView === "MapView",
    retry: false,
  });

  const handleChange = (_event: React.SyntheticEvent, newValue: string) => {
    setCurrentView(newValue);
  };

  const getStatus = (status?: string) => {
    let status_colors = "";
    switch (status) {
      case "APPROVED":
        status_colors = "text-[#4CAF50] bg-[#E8F5E9]";
        break;
      case "REJECTED":
        status_colors = "text-[#F44336] bg-[#FFEBEE]";
        break;
      case "PENDING":
        status_colors = "text-[#FF9800] bg-[#FFF4E5]";
        break;
      case "RESUBMISSION_REQUESTED":
        status_colors = "text-[#03A9F4] bg-[#E1F5FE]";

        break;
      case "RESUBMITTED":
        status_colors = "text-[#9C27B0] bg-[#F3E5F5]";
        break;
      default:
        break;
    }
    return status_colors;
  };
  const formatStatusName = (status?: string) => {
    let status_name = "";
    switch (status) {
      case "APPROVED":
        status_name = "Approved";
        break;
      case "REJECTED":
        status_name = "Rejected";
        break;
      case "PENDING":
        status_name = "Pending";
        break;
      case "RESUBMISSION_REQUESTED":
        status_name = "Resubmission requested";
        break;
      case "RESUBMITTED":
        status_name = "Resubmitted";
        break;
      default:
        break;
    }
    return status_name;
  };

  const getPropertyType = (propertyType?: string) => {
    let colors = "";
    switch (propertyType) {
      case "LAND":
        colors = "text-[#2E7D32] bg-[#E8F3E8]";
        break;
      case "BUILDING":
        colors = "text-[#1565C0] bg-[#E3F2FD]";
        break;

      default:
        break;
    }
    return colors;
  };

  const goBack = () => {
    navigate(-1);
  };

  const goToResubmit = (documentsToResubmit: any[]) => {
    const documentsToResubmitString = documentsToResubmit?.join(",");
    const path = generatePath(RESUBMIT_DOCUMENT_URL, {
      propertyId: propertyId as string,
      documentsToResubmit: documentsToResubmitString,
    });

    navigate(path);
  };

  const handlePrint = useReactToPrint({
    content: () => ref.current,
    documentTitle: "Certificate_of_Submission",
    pageStyle: `
      @page {
        size: portrait;
        margin: 0;
      }
    `,
  });

  const propertyData = property_data && property_data;
  const documentsData = (documents_data && documents_data) || [];
  // The boundary belongs to the survey plan. Taking the first document instead left the map
  // empty whenever another document type happened to be returned first.
  const surveyCoordinates =
    overlap_data?.propertyCoordinates?.length
      ? overlap_data.propertyCoordinates
      : (documentsData.find(
          (entry: any) =>
            entry?.document?.documentType === "SURVEY_PLAN" &&
            (entry?.coordinates?.length ?? 0) >= 3
        )?.coordinates ?? []);

  return (
    <section className="property-detail-page">
      <PageTitle title="Property details" subtitle="Review the information, documents and updates for this property." />
      <Button
        onClick={goBack}
        variant="text"
        className="!flex !items-center !gap-3 !normal-case !font-semibold !text-black !mb-6"
      >
        <FaArrowLeftLong />
        Go back
      </Button>
      <div className="detail-columns">
        <div className="detail-primary">
          {property_isLoading || documents_isLoading ? (
            <SkeletonLoader />
          ) : (
            <>
              <div className="panel property-identity"><h2>{propertyData?.title || "Property"}</h2><p>{[propertyData?.propertyAddress, propertyData?.city, propertyData?.state].filter(Boolean).join(", ")}</p><span className={getStatus(propertyData?.approvalStatus)}>{formatStatusName(propertyData?.approvalStatus)}</span></div>
              {/* Image View */}
              <div className="detail-images">
                <div className="w-full border border-gray-300 bg-gray-50 h-[200px] lg:h-[400px] border-dashed lg:w-[calc(50%-12px)] rounded-[8px]">
                  {propertyData?.mainPropertyImageUrl ? (
                    <StoredImage
                      src={formatImageUrl(propertyData?.mainPropertyImageUrl)}
                      className="w-full h-full object-cover rounded-[8px]"
                    />
                  ) : (
                    <div className="w-full h-full flex justify-center items-center">
                      <FaImage className="text-[24px] text-gray-500" />
                    </div>
                  )}
                </div>

                <div className="flex flex-col gap-5 w-full lg:w-[calc(50%-12px)] h-[400px]">
                  <div className="w-full border border-gray-300 bg-gray-50 h-[calc(50%-10px)] border-dashed rounded-[8px]">
                    {propertyData?.propertyImageUrl1 ? (
                      <StoredImage
                        src={formatImageUrl(propertyData?.propertyImageUrl1)}
                        className="w-full h-full object-cover rounded-[8px]"
                      />
                    ) : (
                      <div className="w-full h-full flex justify-center items-center">
                        <FaImage className="text-[24px] text-gray-500" />
                      </div>
                    )}
                  </div>
                  <div className="w-full border border-gray-300 bg-gray-50 h-[calc(50%-10px)] border-dashed rounded-[8px]">
                    {propertyData?.propertyImageUrl2 ? (
                      <StoredImage
                        src={formatImageUrl(propertyData?.propertyImageUrl2)}
                        className="w-full h-full object-cover rounded-[8px]"
                      />
                    ) : (
                      <div className="w-full h-full flex justify-center items-center">
                        <FaImage className="text-[24px] text-gray-500" />
                      </div>
                    )}
                  </div>
                </div>
              </div>

              {/* Details View */}
              <div className="panel">
                <NpvTabs
                  value={currentView}
                  handleChange={handleChange}
                  label={"Settings"}
                >
                  <Tab value={"Details"} label="Details" />
                  <Tab value={"MapView"} label="Map View" />
                </NpvTabs>

                <div className="mt-4">
                  {currentView === "Details" && (
                    <section>
                      {propertyData && documentsData && (
                        <PropertyDetails
                          propertyData={propertyData}
                          documentsData={documentsData}
                        />
                      )}
                    </section>
                  )}
                  {currentView === "MapView" && (
                    <section>
                      {propertyData && documentsData && (
                        <MapView
                          surveyData={surveyCoordinates}
                          overlaps={overlap_data?.overlaps}
                          overlapMessage={overlap_data?.message}
                        />
                      )}
                    </section>
                  )}
                </div>

                {/* <div className="w-full rounded-[12px] bg-npv_purple my-10 p-6">
              <h2 className="text-white text-[24px] font-semibold">
                Subscribe now to view all documents
              </h2>
            </div> */}
              </div>
            </>
          )}
        </div>
        <div className="detail-secondary">
          {property_isLoading || documents_isLoading ? (
            <SidebarSkeletonLoader />
          ) : (
            <>
              <div className="panel detail-side-panel">
                <div className="">
                  <p className="text-[15px] font-semibold mb-2">Status</p>
                  <div
                    className={`${getStatus(propertyData?.approvalStatus)} font-semibold px-6 py-2 rounded-full w-fit`}
                  >
                    {formatStatusName(propertyData?.approvalStatus)}
                  </div>
                </div>

                {propertyData?.rejectionReason && (
                  <div className="">
                    <p className="text-[15px] font-semibold">
                      {propertyData?.approvalStatus === "RESUBMISSION_REQUESTED" ? "Correction reason" : "Rejection reason"}
                    </p>
                    <p className="line-clamp-5">
                      {propertyData?.rejectionReason}
                    </p>
                  </div>
                )}
                {user?.id != null && Number(user.id) === Number(propertyData?.userId) && (
                  <div className="rounded-lg border border-slate-200 p-4">
                    <div className="flex items-center justify-between gap-4">
                      <div className="property-detail-page">
                        <p className="font-semibold">Public property search</p>
                        <p className="text-sm text-slate-600">Allow this approved property to appear in public search results. Only its city and district are shown.</p>
                      </div>
                      <Switch
                        checked={Boolean(propertyData?.publicSearchConsent)}
                        disabled={consentMutation.isPending || propertyData?.approvalStatus !== "APPROVED"}
                        onChange={(_event, checked) => consentMutation.mutate({ propertyId: propertyId as string, publicSearchConsent: checked })}
                        inputProps={{ "aria-label": "Allow this property in public search" }}
                      />
                    </div>
                    {propertyData?.approvalStatus !== "APPROVED" && <p className="mt-2 text-xs text-slate-500">Consent can be enabled after approval.</p>}
                    {consentMutation.isError && <p role="alert" className="mt-2 text-sm text-red-600">Could not update search visibility. Please try again.</p>}
                  </div>
                )}
                {review_history.length > 0 && (
                  <section aria-label="Property updates">
                    <p className="text-[15px] font-semibold mb-3">Updates and review history</p>
                    <ol className="flex flex-col gap-3">
                      {review_history.map((event: any) => (
                        <li key={event.id} className="border-l-2 border-slate-200 pl-3">
                          <p className="font-medium">{formatStatusName(event.status)}</p>
                          {event.reason && <p className="text-sm">{event.reason}</p>}
                          <time className="text-xs text-slate-500">
                            {event.createdAt ? new Date(event.createdAt).toLocaleString() : ""}
                          </time>
                        </li>
                      ))}
                    </ol>
                  </section>
                )}
                {propertyData?.documentsToResubmit && (
                  <div className="">
                    <p className="text-[15px] font-semibold mb-2">
                      Documents to resubmit
                    </p>
                    <div className="flex flex-col gap-2">
                      {propertyData?.documentsToResubmit?.map(
                        (document: string) => (
                          <div className="flex gap-3 items-center">
                            <div className="bg-slate-500 w-3 h-3 rounded-full" />
                            <p>{getDocumentTypeName(document)}</p>
                          </div>
                        )
                      )}
                      <Button
                        onClick={() =>
                          goToResubmit(propertyData?.documentsToResubmit)
                        }
                        variant="text"
                        className="!flex !items-center !gap-3 !normal-case !font-medium !w-fit"
                      >
                        <span>Resubmit</span>
                        <FaArrowRightLong />
                      </Button>
                    </div>
                  </div>
                )}
                <div className="">
                  <p className="text-[15px] font-semibold">
                    Property uploaded by:
                  </p>
                  <div className="flex gap-2">
                    <p className="line-clamp-1 text-[16px]">
                      {propertyData?.uploaderName} ({propertyData?.uploadedBy})
                    </p>
                    {user?.fullName == propertyData?.uploaderName && (
                      <div className="bg-[#E0F2F1] text-[#00796B] text-[12px] font-bold px-3 py-1 rounded-full">
                        Me
                      </div>
                    )}
                  </div>
                  {propertyData?.uploaderEmail && (
                    <a
                      className="block text-[14px] text-[#520753] underline"
                      href={`mailto:${propertyData.uploaderEmail}`}>
                      {propertyData.uploaderEmail}
                    </a>
                  )}
                  {propertyData?.uploaderPhone && (
                    <a
                      className="block text-[14px] text-[#520753] underline"
                      href={`tel:${propertyData.uploaderPhone}`}>
                      {propertyData.uploaderPhone}
                    </a>
                  )}
                </div>

                <div className="mb10">
                  <p className="text-[15px] font-semibold">
                    Relationship to parties
                  </p>
                  <div className="flex flex-wrap gap-2 justify-between items-center">
                    <p className="line-clamp-1 text-[16px]">
                      {propertyData?.relationshipToParties}
                    </p>
                    {propertyData?.consentLetterUrl && (
                      <Button
                        component="a"
                        href={propertyData.consentLetterUrl}
                        target="_blank"
                        rel="noopener noreferrer"
                        aria-label="Open consent letter in a new tab"
                        variant="outlined"
                        className="!normal-case !font-medium !text-[14px] !rounded-full"
                      >
                        Open consent letter
                      </Button>
                    )}
                  </div>
                </div>

                <div className="mb6">
                  <p className="text-[15px] font-semibold mb-2">
                    Property type
                  </p>
                  {propertyData?.propertyType ? (
                    <div
                      className={`${getPropertyType(propertyData?.propertyType)} font-semibold px-6 py-2 rounded-full w-fit bg-[#E8F3E8] text-[#2E7D32]`}
                    >
                      {propertyData?.propertyType == "LAND"
                        ? "Land"
                        : propertyData?.propertyType == "BUILDING"
                          ? "Building"
                          : "-"}
                    </div>
                  ) : (
                    "Not provided"
                  )}
                </div>
                <div className="mb6">
                  <p className="text-[15px] font-semibold mb-2">
                    Closest landmark
                  </p>
                  {propertyData?.closestLandmark ? (
                    <div
                      className={`font-semibold px-6 py-2 rounded-full w-fit bg-[#FFF3E0] text-[#E65100]`}
                    >
                      {propertyData?.closestLandmark}
                    </div>
                  ) : (
                    "Not provided"
                  )}
                </div>
                {propertyData?.approvalStatus == "APPROVED" && certificate_data?.certificateNo && (
                  <Button
                    onClick={handlePrint}
                    variant="contained"
                    className="!text-[14px] !font-medium !text-white !rounded-[8px] !normal-case !shadow-none"
                    startIcon={<HiOutlineArrowDownOnSquareStack />}
                  >
                    Download certificate of submission
                  </Button>
                )}
              </div>
            </>
          )}
        </div>
      </div>
      <div className="absolute left-[-9999px]">
        <CertificateContent
          componentRef={ref}
          ownerName={certificate_data?.owner}
          buyerAddress={certificate_data?.location}
          certificateNo={certificate_data?.certificateNo}
          registeredDate={certificate_data?.registeredDate}
          content={certificate_content}
        />
      </div>
    </section>
  );
};

export default ViewAsset;
