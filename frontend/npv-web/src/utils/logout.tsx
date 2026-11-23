import * as React from "react";
import { useAuth } from "../context";
import { useNavigate } from "react-router-dom";
import { AUTH_PAGE_URL } from "./routes.url";
import toast from "react-hot-toast";

const Logout = () => {
  const { logout } = useAuth();
  const navigate = useNavigate();
  React.useEffect(() => {
    logout();
    console.log("Logging out");
    navigate(AUTH_PAGE_URL);
    toast.error("Your session has expired. Please log in again.");
  }, []);
  return null;
};

export default Logout;
