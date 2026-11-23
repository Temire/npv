import React from "react";
import { Outlet } from "react-router-dom";
import { Navbar } from "./components/nav/nav";
import Footer from "./components/footer/footer";

interface IProps {
  children?: React.ReactNode;
}

export const LandingPageLayout: React.FC<IProps> = ({ children }) => {
  return (
    <div>
      <Navbar />
      <div className="">
        {children}
        <Outlet />
      </div>
      <Footer />
    </div>
  );
};
