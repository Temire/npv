import { ListFilters } from "../../../components/list-filters";
import { QueryError } from "../../../components/query-error";
import { PageTitle } from "../../../components/page-title";
import { keepPreviousData, useQuery } from "@tanstack/react-query";
import { getAllUsers } from "../../../services";
import { GridColDef } from "@mui/x-data-grid";
import { NpvTable, StatusPill } from "../../../components";
import { ActiveStatus, KYCStatus } from "../../../types";
import { ActionCell } from "./components";
import * as React from "react";

export const UserManagement = () => {
  const [pageSize, setPageSize] = React.useState(10);
  const [pageNumber, setPageNumber] = React.useState(1);
  const [filters, setFilters] = React.useState({ query: "", value: "" });
  const {
    data: all_users,
    isLoading: users_isLoading,
    isError,
    refetch
  } = useQuery({
    placeholderData: keepPreviousData,
    queryKey: ["allUsers", pageSize, pageNumber, filters],
    queryFn: () => getAllUsers({ pageSize, query: filters.query || undefined, active: filters.value === "" ? undefined : filters.value === "true", pageNumber: pageNumber - 1 })
  });



  const TableHeader: GridColDef[] = [
    {
      field: "id",
      headerName: "User ID",
      resizable: false
    },
    {
      field: "name",
      headerName: "Name",
      minWidth: 180,
      // maxWidth: 350,
      flex: 1,
      renderCell: (params) => (
        <p className="!normal-case font-semibold">
          {params.row?.firstName + " " + params.row?.lastName}
        </p>
      )
    },
    {
      field: "email",
      headerName: "Email",
      minWidth: 180,
      // maxWidth: 300,
      flex: 1,
      renderCell: (params) => (
        <p className="!normal-case font-semibold !underline !text-[14px] !text-[#333333]">
          {params.value}
        </p>
      )
    },
    // {
    //   field: "gender",
    //   headerName: "Gender",
    //   resizable: false,
    //   minWidth: 100
    // },
    // {
    //   field: "registrationStatus",
    //   headerName: "Registration Status",
    //   resizable: false,
    //   minWidth: 150,
    //   width: 150,
    //   renderCell: (params) => (
    //     <StatusPill
    //       type="registration"
    //       status={params.value as RegistrationStatus}
    //     />
    //   )
    // },
    {
      field: "kycStatus",
      headerName: "KYC Status",
      resizable: false,
      minWidth: 140,
      renderCell: (params) => (
        <StatusPill type="kyc" status={params.value as KYCStatus} />
      )
    },
    {
      field: "active",
      headerName: "Active Status",
      resizable: false,
      minWidth: 140,
      renderCell: (params) =>
        params.value ? (
          <StatusPill type="active" status={"ACTIVE" as ActiveStatus} />
        ) : (
          <StatusPill type="active" status={"INACTIVE" as ActiveStatus} />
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

  const userData = all_users?.content || [];
  const usersCount = all_users?.totalElements || 0;

  // console.log(userData);
  return (
    <section>
      <PageTitle title="User Management" subtitle="View and manage registered user accounts." />
      {isError && <QueryError onRetry={() => void refetch()} />}
      <div className="panel">
        <ListFilters label="Account status" 
        options={[{"value": "true", "label": "Active"}, {"value": "false", "label": "Inactive"}]}
        onApply={(query, value) => { setFilters({ query, value }); setPageNumber(1); }} />
        <div style={{ width: "100%" }}>
          <NpvTable
            height="auto"
            columns={TableHeader}
            rows={userData}
            loading={users_isLoading}
            pageSize={pageSize}
            setPageSize={setPageSize}
            pageNumber={pageNumber}
            setPageNumber={setPageNumber}
            rowCount={usersCount}
            autoRowHeight={false}
            mobileFields={["name", "active", "action"]}
          />
        </div>
      </div>
    </section>
  );
};
