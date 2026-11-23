import { CubeIcon, MagnifyingGlassIcon, UserIcon } from "@heroicons/react/24/solid";
import { Button } from "@mui/material";
import { useQuery } from "@tanstack/react-query";
import { getMySearchStatistics, fetchUsersProperties } from "../../../services";
import { useUser } from "../../../context";

interface DashboardCardProps {
  title: string;
  icon: React.ReactNode;
  iconBg: string;
  value: string | number;
  description: string;
  loading?: boolean;
  error?: boolean;
  retry?: () => void;
}

const DashboardCard: React.FC<DashboardCardProps> = ({
  title,
  icon,
  iconBg,
  value,
  description,
  loading,
  error,
  retry
}) => (
  <div className="bg-white p-6 rounded-lg border border-gray-200 flex flex-col min-h-44">
    <div className="flex items-center mb-4">
      <div className={`p-3 rounded-full ${iconBg} mr-4`}>{icon}</div>
      <h3 className="text-lg font-semibold">{title}</h3>
    </div>
    <p className="text-3xl font-bold mb-2" aria-live="polite">
      {loading ? "Loading…" : error ? "Unavailable" : value}
    </p>
    <div className="mt-auto flex items-center justify-between text-sm text-gray-600">
      <span>{error ? "We could not load this information." : description}</span>
      {error && retry && (
        <Button size="small" className="!normal-case" onClick={retry}>
          Retry
        </Button>
      )}
    </div>
  </div>
);

const Dashboard = () => {
  const { user } = useUser();

  const propertyQuery = useQuery({
    queryKey: ["dashboardProperties", user?.id],
    queryFn: () => fetchUsersProperties({ userId: user?.id, pageNumber: 0, pageSize: 1 }),
    enabled: user?.id != null
  });

  const searchQuery = useQuery({
    queryKey: ["dashboardSearchActivity"],
    queryFn: getMySearchStatistics,
    enabled: !!user
  });

  const propertyTotal = propertyQuery.data?.totalElements ?? propertyQuery.data?.numberOfElements ?? 0;
  const searchTotal = Array.isArray(searchQuery.data)
    ? searchQuery.data.reduce((sum: number, item: { searchCount?: number }) => sum + Number(item.searchCount ?? 0), 0)
    : 0;

  return (
    <section>
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
        <DashboardCard
          title="My Profile"
          icon={<UserIcon className="h-6 w-6 text-blue-500" />}
          iconBg="bg-blue-100"
          value={
            user?.registrationStatus === "STEP_1"
              ? "Personal details needed"
              : user?.registrationStatus === "STEP_2"
                ? "Address details needed"
                : user?.registrationStatus === "COMPLETED"
                  ? "Complete"
                  : "—"
          }
          description="Profile setup"
        />
        <DashboardCard
          title="My Properties"
          icon={<CubeIcon className="h-6 w-6 text-green-500" />}
          iconBg="bg-green-100"
          value={propertyTotal}
          description={propertyTotal === 1 ? "Property on your account" : "Properties on your account"}
          loading={propertyQuery.isLoading}
          error={propertyQuery.isError}
          retry={() => void propertyQuery.refetch()}
        />
        <DashboardCard
          title="Vault Searches"
          icon={<MagnifyingGlassIcon className="h-6 w-6 text-purple-500" />}
          iconBg="bg-purple-100"
          value={searchTotal}
          description={searchTotal === 1 ? "Search recorded for your account" : "Searches recorded for your account"}
          loading={searchQuery.isLoading}
          error={searchQuery.isError}
          retry={() => void searchQuery.refetch()}
        />
      </div>
    </section>
  );
};

export default Dashboard;
