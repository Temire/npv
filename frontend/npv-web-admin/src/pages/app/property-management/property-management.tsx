import { ListFilters } from "../../../components/list-filters";
import { QueryError } from "../../../components/query-error";
import { PageTitle } from "../../../components/page-title";
import { GridColDef } from "@mui/x-data-grid";
import * as React from "react";
import { StatusPill } from "../../../components/status-pill";
import { PropertyStatus } from "../../../types";
import { NpvTable } from "../../../components";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { getAllProperties } from "../../../services";
import { ActionCell } from "./components";
import { getDocumentTypeName } from "../../../utils";

export const PropertyManagement = () => {
  const [pageSize, setPageSize] = React.useState(10);
  const [pageNumber, setPageNumber] = React.useState(1);
  const [filters, setFilters] = React.useState({ query: "", value: "" });

  const {
    data: all_properties,
    isLoading: properties_isLoading,
    isError,
    refetch
  } = useQuery({
    placeholderData: keepPreviousData,
    queryKey: ["getAllProperties", pageSize, pageNumber, filters],
    queryFn: () =>
      getAllProperties({
        pageSize,
        query: filters.query || undefined, status: filters.value || undefined, pageNumber: pageNumber - 1
      })
  });




  const TableHeader: GridColDef[] = [
    {
      field: "id",
      headerName: "ID",
      resizable: false
    },
    {
      field: "name",
      headerName: "property name",
      minWidth: 180, flex: 1,
      renderCell: (params) => (
        <p className="!normal-case font-semibold">
          {params.row?.propertyAsset?.title || "-"}
        </p>
      )
    },
    // {
    //   field: "location",
    //   headerName: "Property location",
    //   minWidth: 180,
    //   maxWidth: 350,
    //   renderCell: (params) => (
    //     <p className="!normal-case !text-[14px] !text-[#333333]">
    //       {params.value}
    //     </p>
    //   )
    // },
    {
      field: "uploadedBy",
      headerName: "Uploaded By",
      minWidth: 140,
      renderCell: (params) => (
        <p className="!normal-case font-semibold">
          {params.row?.propertyAsset?.uploaderName || "-"}
        </p>
      )
    },
    {
      field: "noOfDocuments",
      headerName: "No. of documents",
      minWidth: 130,
      renderCell: (params) => (
        <p className="!normal-case font-semibold">
          {params.row?.documents?.length ?? 0}
        </p>
      )
    },
    {
      field: "documents",
      headerName: "Documents",
      minWidth: 140,
      renderCell: (params) => (
        <div className="flex flex-col gap-2 my-2">
          {params.row?.documents?.length > 0 ? (
            params.row?.documents?.map(
              (
                doc: { document: { documentType: string | undefined } },
                index: React.Key | null | undefined
              ) => (
                <p
                  key={index}
                  className="normal-case font-medium text-sm text-gray-500">
                  {getDocumentTypeName(doc?.document?.documentType)}
                </p>
              )
            )
          ) : (
            <p className="italic text-gray-500 my-2">No document</p>
          )}
        </div>
      )
    },

    {
      field: "active",
      headerName: " Status",
      resizable: false,
      minWidth: 150,
      renderCell: (params) => (
        <StatusPill
          type="property"
          status={
            (params.row?.propertyAsset?.approvalStatus as PropertyStatus) || "-"
          }
        />
      )
    },
    {
      field: "action",
      headerName: "Action",
      resizable: false,
      width: 100,
      sortable: false,
      filterable: false,
      renderCell: (params) => <ActionCell row={params.row} />
    }
  ];

  const propertyData =
    all_properties?.content.map((prop: { propertyAsset?: { id?: number } }) => ({
      ...prop,
      id: prop?.propertyAsset?.id
    })) || [];
  const propertiesCount = all_properties?.totalElements || 0;

  return (
    <section>
      <PageTitle title="Document Management" subtitle="Review uploaded properties and supporting documents." />
      {isError && <QueryError onRetry={() => void refetch()} />}
      <div className="panel">
        <ListFilters label="Property status" placeholder="Search by property or uploader name"
        options={[{"value": "PENDING", "label": "Pending"}, {"value": "APPROVED", "label": "Approved"}, {"value": "REJECTED", "label": "Rejected"}, {"value": "RESUBMISSION_REQUESTED", "label": "Resubmission Requested"}, {"value": "RESUBMITTED", "label": "Resubmitted"}]}
        onApply={(query, value) => { setFilters({ query, value }); setPageNumber(1); }} />
        <div style={{ width: "100%" }}>
          <NpvTable
            height="auto"
            columns={TableHeader}
            rows={propertyData}
            loading={properties_isLoading}
            pageSize={pageSize}
            setPageSize={setPageSize}
            pageNumber={pageNumber}
            setPageNumber={setPageNumber}
            rowCount={propertiesCount}
            autoRowHeight={true}
            mobileFields={["name", "active", "action"]}
          />
        </div>
      </div>
    </section>
  );
};
