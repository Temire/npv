import {
  DASHBOARD_URL,
  DATA_PORTAL_URL,
  SUPPORT_URL,
  MY_ASSETS_URL,
  SETTINGS_URL
} from "./routes.url";
import { INavProps } from "../types";
import { FaGear } from "react-icons/fa6";
import { HiOutlineDocumentPlus } from "react-icons/hi2";
import { LuLayoutDashboard } from "react-icons/lu";
import { LiaNewspaperSolid } from "react-icons/lia";
import { LuShieldAlert } from "react-icons/lu";
import { BiLogOut } from "react-icons/bi";

export const navRoutes: INavProps[] = [
  {
    name: "Dashboard",
    path: DASHBOARD_URL,
    icon: LuLayoutDashboard
  },
  {
    name: "My Assets",
    path: MY_ASSETS_URL,
    icon: HiOutlineDocumentPlus
  },
  {
    name: "Data portal",
    path: DATA_PORTAL_URL,
    icon: LiaNewspaperSolid
  },
  {
    name: "Settings",
    path: SETTINGS_URL,
    icon: FaGear
  },
  {
    name: "Help & support",
    path: SUPPORT_URL,
    icon: LuShieldAlert
  },
  {
    name: "Logout",
    path: "#",
    icon: BiLogOut
  }
];
