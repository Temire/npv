import { CircularProgress, Button } from "@mui/material";
import { Link, useNavigate, useLocation } from "react-router-dom";
import { navRoutes } from "../../../../utils/navigator.data";
import {
  DASHBOARD_URL,
  LOGIN_PAGE_URL,
  REG_COMPLETE_URL,
  REG_PERSONAL_DETAILS_URL,
} from "../../../../utils/routes.url";
import { useAuth, useUser } from "../../../../context";
import toast from "react-hot-toast";
import { RegistrationStatus } from "../../../../types/enums";
import * as React from "react";
import logo from "../../../../assets/logo-colored.png";

export const Sidebar = ({ closeSidebar }: any) => {
  const navigate = useNavigate();
  const location = useLocation();
  const { user } = useUser();
  const { logout } = useAuth();

  const registrationStatus = user?.registrationStatus;
  const registrationPrompt =
    registrationStatus === RegistrationStatus.STEP_1
      ? "Add your personal details"
      : registrationStatus === RegistrationStatus.STEP_2
        ? "Add your address details"
        : "Finish setting up your profile";

  const [registrationStatusValue, setRegistrationStatusValue] =
    React.useState<number>(0);

  React.useEffect(() => {
    setRegistrationStatusValue(
      registrationStatus == "STEP_1"
        ? 33
        : registrationStatus == "STEP_2"
          ? 67
          : registrationStatus == "COMPLETED"
            ? 100
            : 0
    );
  }, [registrationStatus]);

  const completeRegistration = () => {
    switch (registrationStatus) {
      case RegistrationStatus.STEP_1:
        navigate(REG_PERSONAL_DETAILS_URL);
        break;
      case RegistrationStatus.STEP_2:
        navigate(REG_COMPLETE_URL);
        break;
      // case RegistrationStatus.LAST_STEP:
      //   navigate(DASHBOARD_URL);
      //   break;
      case RegistrationStatus.COMPLETED:
        navigate(DASHBOARD_URL);
        break;
      default:
        break;
    }
  };

  const handleLogout = () => {
    navigate(LOGIN_PAGE_URL);
    toast("Logged out successfully!");
    logout();
  };
  return (
    // <div
    //   className={`hidden md:block w-[250px] h-screen min-h-screen bg-white py-10 px-6 fixed overflow-y-auto`}>
    <div className="h-screen min-h-screen py-10 px-6">
      <div className="h-full flex flex-col justify-between">
        <div>
          <div className="w-full flex gap-3 items-center">
            {/* <Avatar
              sx={{ bgcolor: "" }}
              alt={user?.fullName}
              src="/broken-image.jpg"
              className="!mb-4 !w-[80px] !h-[80px] !border2 !border-solid !border-npv_purple"
            />
            <p className="text-[24px] font-bold text-npv_black">
              {user?.fullName}
            </p> */}
            <img src={logo} alt="Logo" className="w-[30px]" />
            <p className="text-[14px] font-bold text-npv_black">
              My Property Vault
            </p>
          </div>

          <ul className="flex flex-col gap-3 pt-16 py-10">
            {navRoutes.slice(0, 4).map((item, index: number) => {
              const Icon = item.icon;
              // console.log(location.pathname === item.path);

              return (
                <li key={index} className="flex flex-col w-full">
                  <Link
                    onClick={closeSidebar}
                    to={item.path}
                    className={`w-full flex items-center justify-between py-[0.75rem] px-[0.75rem] text-[0.875rem] text-npv_grey rounded-lg font-medium ${
                      location.pathname.startsWith(item.path)
                        ? "bg-npv_purple !text-white  border-primary-500"
                        : "hover:bg-npv_purple/15 hover:text-npv_black"
                    } `}
                  >
                    <div className="inline-flex gap-4 items-center">
                      <div className="text-[20px]">
                        <Icon />
                      </div>
                      {item.name}
                    </div>
                  </Link>
                </li>
              );
            })}
          </ul>
        </div>
        <div>
          <ul className="flex flex-col gap-3 pt-16 py-10">
            {navRoutes.slice(4, 6).map((item, index: number) => {
              const Icon = item.icon;
              // console.log(location.pathname === item.path);

              return (
                <li key={index} className="flex flex-col w-full">
                  <Link
                    to={item.path}
                    onClick={() => {
                      closeSidebar();
                      item.name == "Logout" && handleLogout();
                    }}
                    className={`w-full flex items-center justify-between py-[0.75rem] px-[0.75rem] text-[0.875rem] text-npv_grey rounded-lg font-medium ${
                      location.pathname.startsWith(item.path)
                        ? "bg-npv_purple !text-white  border-primary-500"
                        : "hover:bg-npv_purple/15 hover:text-npv_black"
                    } `}
                  >
                    <div className="inline-flex gap-4 items-center">
                      <div className="text-[20px]">
                        <Icon />
                      </div>
                      {item.name}
                    </div>
                  </Link>
                </li>
              );
            })}
          </ul>

          {registrationStatus !== "COMPLETED" && (
            <div className="w-full rounded-[12px] bg-npv_purple p-4 flex items-center gap-4 text-white">
              <div className="relative inline-flex">
                <CircularProgress
                  variant="determinate"
                  value={registrationStatusValue}
                  sx={{ color: "white" }}
                />
                <div className="absolute top-0 left-0 right-0 bottom-0 flex justify-center items-center">
                  <p className="text-white font-medium text-[11px]">
                    {registrationStatusValue}%
                  </p>
                </div>
              </div>

              <div>
                <p className="text-[12px] font-bold font-lato mb-2">
                  Profile setup
                </p>
                <p className="text-[11px] font-medium font-lato mb-4">
                  {registrationPrompt}
                </p>
                <Button
                  className="!bg-white !text-npv_purple !font-bold !text-[8px] !normal-case"
                  onClick={completeRegistration}
                >
                  Continue setup
                </Button>
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
