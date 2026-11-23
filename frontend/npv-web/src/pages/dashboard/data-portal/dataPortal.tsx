/* eslint-disable @typescript-eslint/no-explicit-any */
import {
  Bars3Icon,
  FunnelIcon,
  MagnifyingGlassIcon,
} from "@heroicons/react/16/solid";
import { IoCheckmarkDone } from "react-icons/io5";
import { IconButton, InputBase, Pagination, Paper } from "@mui/material";
import { useMutation, useQuery } from "@tanstack/react-query";
import * as React from "react";
import {
  AssetCard,
  EmptyState,
  NpvButton,
  PageTitle,
} from "../../../components";
import { getApprovedProperties, searchProperty } from "../../../services";
import { IPropertyData } from "../../../types";
import { FilterModal, VerifyModal } from "./components";

type TPageView = "Explore" | "SearchResults";

const DataPortal = () => {
  const [isModalOpen, setIsModalOpen] = React.useState<boolean>(false);
  const [isVerifyModalOpen, setIsVerifyModalOpen] =
    React.useState<boolean>(false);
  const [pageView, setPageView] = React.useState<TPageView>("Explore");
  const [searchQuery, setSearchQuery] = React.useState("");
  const [lgaOrProvince, setProvince] = React.useState("");
  const [city, setCity] = React.useState("");
  const [state, setState] = React.useState("");
  const [country, setCountry] = React.useState<any>(null);
  const [propertyTitle, setPropertyTitle] = React.useState("");

  const [searchResults, setSearchResults] = React.useState([]);
  const [searchResultsCount, setSearchResultsCount] = React.useState<
    number | null
  >(0);
  const [srPageCount, setSearchResultsPageCount] = React.useState<
    number | undefined
  >(0);
  const [searchQueryError, setSearchQueryError] = React.useState<string | null>(
    null
  );
  const [noResultsFound, setNoResultsFound] = React.useState<boolean>(false);

  const [pageSize] = React.useState(20);
  const [pageNumber, setPageNumber] = React.useState(0);

  const [srPageSize] = React.useState(1000);
  const [srPageNumber, setSrPageNumber] = React.useState(0);

  const {
    data: property_data,
    isLoading,
    refetch,
  } = useQuery({
    queryKey: ["approvedProperties"],
    queryFn: () =>
      getApprovedProperties({
        pageNumber,
        pageSize,
      }),
  });

  const onSearchProperty = useMutation({
    mutationKey: ["searchProperty"],
    mutationFn: searchProperty,
    onSuccess(data: any) {
      if (data?.content && data?.content.length > 0) {
        setSearchResults(data?.content || []);
        setSearchResultsCount(data?.totalElements);
        setSearchResultsPageCount(data?.totalPages);
        setNoResultsFound(false);
      } else {
        setSearchResults([]);
        setSearchResultsCount(0);
        setNoResultsFound(true);
      }
    },
    onError(err: any) {
      console.log(err);
      setNoResultsFound(true);
      setSearchQueryError(err.response?.data);
    },
    // }
  });

  React.useEffect(() => {
    refetch();
  }, [pageNumber]);

  React.useEffect(() => {
    // if (srPageNumber > 0) {
    handleSearchProperty();
    // }
  }, [srPageNumber]);

  const handleSearchProperty = (reset = false) => {
    setPageView("SearchResults");
    setSearchQueryError(null);
    setSearchResults([]);
    if (reset) {
      setSearchResultsCount(0);
      setSearchResultsPageCount(0);
      setPageNumber(0);
      setSrPageNumber(0);
    }
    onSearchProperty.mutate({
      searchQuery,
      propertyTitle: reset ? "" : propertyTitle,
      lgaOrProvince: reset ? "" : lgaOrProvince,
      city: reset ? "" : city,
      state: reset ? "" : state,
      country: reset ? "" : country?.shortName || "",
      pageSize: srPageSize,
      pageNumber: reset ? 0 : srPageNumber,
    });
  };

  const handleKeyDownPress = (event: {
    preventDefault(): unknown;
    key: string;
  }) => {
    if (event.key == "Enter") {
      event.preventDefault();
      handleSearchProperty();
    }
  };

  const handleChange = (_event: React.ChangeEvent<unknown>, value: number) => {
    setPageNumber(value - 1);
  };

  const handleSrChange = (
    _event: React.ChangeEvent<unknown>,
    value: number
  ) => {
    setSrPageNumber(value - 1);
  };

  const propertiesData = property_data?.content || [];

  const openModal = () => setIsModalOpen(true);
  const closeModal = () => setIsModalOpen(false);

  const openVerifyModal = () => setIsVerifyModalOpen(true);
  const closeVerifyModal = () => setIsVerifyModalOpen(false);

  return (
    <div className="">
      {/* <div className="mx-auto text-center"></div> */}
      <PageTitle
        title="Data portal"
        subtitle="Explore and search for carefully selected and approved properties"
      />
      <div className="mb-8 lg:mb-14 !mt-10">
        <div className="flex flex-wrap items-stretch justify-center gap-3 !mx-auto">
          <Paper
            component="form"
            className="!w-full !max-w-[600px] !flex !items-center !py-0.5 !px-1 !shadow-none !border !rounded-full focus-within:!border-npv_purple focus-within:!border-2 !transition-all"
          >
            <IconButton sx={{ p: "10px" }} aria-label="menu">
              <Bars3Icon className="w-5" />
            </IconButton>
            <InputBase
              sx={{ ml: 1, flex: 1 }}
              placeholder="Search My Property Vault"
              inputProps={{ "aria-label": "search npv" }}
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              onKeyDown={handleKeyDownPress}
            />
            <IconButton
              type="button"
              sx={{ p: "10px" }}
              aria-label="search"
              onClick={() => handleSearchProperty()}
            >
              <MagnifyingGlassIcon className="w-5" />
            </IconButton>
          </Paper>
          <NpvButton
            extraClass="!w-full lg:!w-fit !py-2 !rounded-full"
            click={openModal}
          >
            <FunnelIcon className="w-4" />
            Open filter
          </NpvButton>
          <NpvButton
            extraClass="!w-full lg:!w-fit !py-2 !rounded-full"
            click={openVerifyModal}
          >
            <IoCheckmarkDone className="w-4" />
            Verify Property
          </NpvButton>
        </div>
      </div>

      {pageView === "Explore" && (
        <>
          {isLoading && (
            <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-4">
              {[...Array(4)].map((_card, i) => (
                <div key={i} className="w-full">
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
          )}
          {!isLoading && propertiesData.length <= 0 && (
            <div className="h-[50vh] lg:h-[70vh]">
              <EmptyState text="Nothing to see here yet." />
            </div>
          )}
          {!isLoading && propertiesData.length > 0 && (
            <>
              <div className="grid grid-cols-1 sm:grid-cols-1 md:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4">
                {propertiesData.reverse().map((asset: any, index: number) => (
                  <AssetCard
                    key={index}
                    pageView="data-portal"
                    asset={asset.propertyAsset}
                    documents={asset?.documents?.length}
                  />
                ))}
              </div>
              <div className="mt-20 w-full">
                <Pagination
                  count={property_data?.totalPages}
                  page={pageNumber + 1}
                  onChange={handleChange}
                  color="primary"
                />
              </div>
            </>
          )}
        </>
      )}
      {pageView == "SearchResults" && (
        <>
          <div className="mb-10 flex justify-between gap-8 items-center flex-wrap">
            <div>
              {/* <div className="text-[18px] text-gray-700">
                Search results for{" "}
                <span className="font-semibold text-[20px] text-black">
                  "{searchQuery ?? "-"}"
                </span>
              </div> */}
              <p className="text-[14px] text-gray-500">
                Total properties:{" "}
                <span className="font-semibold text-[16px] text-black">
                  {searchResultsCount}
                </span>
              </p>
            </div>
            {/* <Button
              onClick={openModal}
              className="!font-medium !normal-case !shadow-none !bg-green-100 !px-6 !py-2 !rounded-lg"
              startIcon={<FunnelIcon className="w-5 text-app_green" />}>
              Filter
            </Button> */}
          </div>

          {!onSearchProperty.isPending &&
            noResultsFound &&
            !searchQueryError && (
              <div className="h-full lg:h-[500px] flex justify-center items-center">
                <EmptyState
                  text={`No results found for term: "${searchQuery}"`}
                />
              </div>
            )}

          {!onSearchProperty.isPending &&
            noResultsFound &&
            !!searchQueryError && (
              <div className="h-full lg:h-[500px] flex justify-center items-center">
                <EmptyState
                  text={"A error occurred while searching. Please try again."}
                  btnText={"Try again"}
                  btnFn={handleSearchProperty}
                />
              </div>
            )}

          {onSearchProperty.isPending && (
            <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-7">
              {[...Array(8)].map(() => (
                <div className="w-full">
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
          )}
          {!onSearchProperty.isPending &&
            onSearchProperty.isSuccess &&
            !noResultsFound && (
              <>
                <div className="grid grid-cols-1 sm:grid-cols-1 md:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4 gap-4">
                  {searchResults.map((asset: IPropertyData, idx: React.Key) => (
                    <AssetCard pageView="data-portal" asset={asset} key={idx} />
                  ))}
                </div>
                <div className="mt-20 w-full">
                  <Pagination
                    count={srPageCount}
                    page={srPageNumber + 1}
                    onChange={handleSrChange}
                    color="primary"
                  />
                </div>
              </>
            )}
        </>
      )}
      <FilterModal
        isOpen={isModalOpen}
        closeModal={closeModal}
        lgaOrProvince={lgaOrProvince}
        setProvince={setProvince}
        city={city}
        setCity={setCity}
        state={state}
        setState={setState}
        country={country}
        setCountry={setCountry}
        propertyTitle={propertyTitle}
        setPropertyTitle={setPropertyTitle}
        handleApplyFilter={handleSearchProperty}
      />
      <VerifyModal isOpen={isVerifyModalOpen} closeModal={closeVerifyModal} />
    </div>
  );
};

export default DataPortal;
