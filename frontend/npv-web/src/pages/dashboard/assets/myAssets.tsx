import { FaPlus } from "react-icons/fa6";
import {
  AssetCard,
  EmptyState,
  // EmptyState,
  PageTitle,
  RegistrationIncompleteState,
} from "../../../components";
import { Button, Pagination } from "@mui/material";
import { useNavigate } from "react-router-dom";
import { CREATE_ASSET_URL } from "../../../utils/routes.url";
import { useUser } from "../../../context";
import { fetchUsersProperties } from "../../../services";
import { useQuery } from "@tanstack/react-query";
import { IPropertyData } from "../../../types";
import * as React from "react";
// import { generatePath } from "react-router-dom";
// import { formatImageUrl } from "../../../utils";

const MyAssets = () => {
  const navigate = useNavigate();
  const { user } = useUser();
  const data = localStorage.getItem("Us_d");
  const userData = data && JSON.parse(data);
  const [pageSize] = React.useState(20);
  const [pageNumber, setPageNumber] = React.useState(0);

  const {
    data: property_data,
    isLoading,
    isSuccess,
    isError,
    refetch,
  } = useQuery({
    queryKey: ["userProperties", userData?.id, pageNumber, pageSize],
    queryFn: () =>
      fetchUsersProperties({
        userId: userData?.id,
        pageNumber,
        pageSize,
      }),
    enabled: user?.registrationStatus == "COMPLETED",
  });

  const handleChange = (_event: React.ChangeEvent<unknown>, value: number) => {
    setPageNumber(value - 1);
  };

  // const viewAsset = (propertyId: string) => {
  //   const path = generatePath(VIEW_ASSET_URL, { propertyId });
  //   navigate(path);
  // };
  return (
    <div>
      <PageTitle title={isSuccess ? `My Assets (${property_data?.totalElements ?? 0})` : "My Assets"} subtitle="Manage your submitted property records.">
        <Button
          className="!bg-npv_purple !text-white !font-semibold !text-[18px] !normal-case !rounded-lg !flex !items-center !gap-2 !px-7 !py-3"
          onClick={() => navigate(CREATE_ASSET_URL)}
        >
          <div>
            <FaPlus />
          </div>
          <span>Add a property</span>
        </Button>
      </PageTitle>
      <div className="asset-list">
        {user && user?.registrationStatus !== "COMPLETED" ? (
          <RegistrationIncompleteState />
        ) : (
          <>
            {isLoading && (
              <>
                <div className="grid grid-cols-2 lg:grid-cols-3 3xl:grid-cols-4 gap-4 lg:gap-8">
                    {[...Array(12)].map((_, index) => (
                    <div className="w-full" key={index}>
                      <div className="w-full animate-pulse">
                        <div className="flex flex-col gap-1">
                          <div className="border border-none rounded-[12px] h-[180px] bg-gray-200"></div>
                          <div className="flex items-center gap-4 mt-2">
                            <div className="w-6 h-6 bg-gray-200 rounded-full"></div>
                            <div className="h-6 bg-gray-200 rounded-full w-3/4"></div>
                          </div>
                        </div>
                      </div>
                    </div>
                  ))}
                </div>
              </>
            )}
            {isError ? (
              <div className="rounded-xl border border-red-200 bg-red-50 p-6 text-red-800" role="alert">
                <p>We could not load your properties. Please try again.</p>
                <Button className="!mt-3 !normal-case" onClick={() => refetch()}>Retry</Button>
              </div>
            ) : isSuccess && property_data?.empty ? (
              <EmptyState
                text={"You do not have any asset added yet!"}
                btnText={
                  <>
                    <div>
                      <FaPlus />
                    </div>
                    Add Asset
                  </>
                }
                btnFn={() => navigate(CREATE_ASSET_URL)}
              />
            ) : (
              <div className="">
                <div className="property-grid">
                  {property_data?.content.map(
                    (content: IPropertyData, idx: number) => (
                      <div className="w-full" key={idx}>
                        <AssetCard pageView="my-assets" asset={content} />
                      </div>
                    )
                  )}
                </div>
                <div className="pagination">
                  <Pagination
                    count={property_data?.totalPages}
                    page={pageNumber + 1}
                    onChange={handleChange}
                    color="primary"
                  />
                </div>
              </div>
            )}
          </>
        )}
      </div>
    </div>
  );
};

export default MyAssets;
