/* eslint-disable @typescript-eslint/no-explicit-any */

import { Pagination } from "@mui/material";
import { useMutation, useQuery } from "@tanstack/react-query";
import * as React from "react";
import {
  EmptyState,
  PageTitle,
} from "../../../components";
import { getApprovedProperties, searchProperty } from "../../../services";
import { FilterModal, PaidSearch, VerifyModal } from "./components";

import npvCountries from "countrycitystatejson";
import { propertyTitles } from "../../../config";

type TPageView = "Explore" | "SearchResults";

type PublicProperty = { city: string; lgaOrProvince: string };
const PublicPropertyCard = ({ asset }: { asset: PublicProperty }) => (
  <article className="property-card"><div className="property-info">
    <h3>Approved property</h3>
    <p>City: {asset.city || "Not specified"}</p>
    <p>LGA / Province: {asset.lgaOrProvince || "Not specified"}</p>
  </div></article>
);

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
    isError,
    refetch,
  } = useQuery({
    queryKey: ["approvedProperties", pageNumber, pageSize],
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
      setSearchQueryError(err.response?.data || "Search failed");
    },
    // }
  });

  const handleSearchProperty = (reset = false, resultPage = 0) => {
    setPageView("SearchResults");
    setSearchQueryError(null);
    setSearchResults([]);
    setSrPageNumber(resultPage);
    if (reset) {
      setSearchResultsCount(0);
      setSearchResultsPageCount(0);
      setPageNumber(0);
      setSrPageNumber(0);
    }
    onSearchProperty.mutate({
      title: searchQuery.trim(),
      propertyTitle: reset ? "" : propertyTitle,
      lgaOrProvince: reset ? "" : lgaOrProvince,
      city: reset ? "" : city,
      state: reset ? "" : state,
      country: reset ? "" : country?.shortName || "",
      pageSize: srPageSize,
      pageNumber: resultPage,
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
    handleSearchProperty(false, value - 1);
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
      <section className="search-panel">
        <form className="search-main" onSubmit={event => { event.preventDefault(); handleSearchProperty(); }}>
          <span aria-hidden="true">&#8981;</span>
          <input aria-label="Search My Property Vault" placeholder="Search My Property Vault" value={searchQuery} onChange={event => setSearchQuery(event.target.value)} onKeyDown={handleKeyDownPress} />
          <button className="btn" type="submit">Search</button>
        </form>
        <div className="toolbar"><button className="filter-btn" onClick={openModal}>&#9783; Filters</button><button className="btn secondary" onClick={openVerifyModal}>Verify Property</button></div>
        <div className="filter-grid">
          <label className="field"><span>Property title</span><select value={propertyTitle} onChange={event => setPropertyTitle(event.target.value)}><option value="">Select property title</option>{propertyTitles.map(title => <option key={title.value} value={title.value}>{title.name}</option>)}</select></label>
          <label className="field"><span>Country</span><select value={country?.shortName || ""} onChange={event => setCountry(npvCountries.getCountries().find((item: any) => item.shortName === event.target.value) || null)}><option value="">Select country</option>{npvCountries.getCountries().map((item: any) => <option key={item.shortName} value={item.shortName}>{item.name}</option>)}</select></label>
          <label className="field"><span>State</span><select value={state} onChange={event => setState(event.target.value)}><option value="">Select state</option>{(country ? npvCountries.getStatesByShort(country.shortName) || [] : []).map((item: string) => <option key={item}>{item}</option>)}</select></label>
          <label className="field"><span>City</span><select value={city} onChange={event => setCity(event.target.value)}><option value="">Select city</option>{(country && state ? npvCountries.getCities(country.shortName,state) || [] : []).map((item: string) => <option key={item}>{item}</option>)}</select></label>
          <label className="field"><span>LGA / Province</span><input value={lgaOrProvince} onChange={event => setProvince(event.target.value)} placeholder="Enter LGA or province" /></label>
        </div>
      </section>
      <PaidSearch />
      <div className="toolbar"><strong>Approved properties</strong><span className="muted">Browse verified property records</span></div>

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
          {isError && <div role="alert" className="rounded-xl border border-red-200 bg-red-50 p-6 text-red-800"><p>We could not load approved properties. Please try again.</p><button className="btn secondary mt-3" onClick={() => void refetch()}>Retry</button></div>}
          {!isLoading && !isError && propertiesData.length <= 0 && (
            <div className="h-[50vh] lg:h-[70vh]">
              <EmptyState text="Nothing to see here yet." />
            </div>
          )}
          {!isLoading && propertiesData.length > 0 && (
            <>
              <div className="property-grid">
                {propertiesData.map((asset: PublicProperty, index: number) => (
                  <PublicPropertyCard key={index} asset={asset} />
                ))}
              </div>
              <div className="pagination">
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
                <div className="property-grid">
                  {searchResults.map((asset: PublicProperty, idx: React.Key) => (
                    <PublicPropertyCard asset={asset} key={idx} />
                  ))}
                </div>
                <div className="pagination">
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
