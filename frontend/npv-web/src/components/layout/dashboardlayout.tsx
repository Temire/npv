import * as React from "react";
import {
  AppBar,
  Avatar,
  // Avatar,
  Box,
  CssBaseline,
  Drawer,
  IconButton,
  Toolbar
} from "@mui/material";
import dayjs from "dayjs";
import { BiBell } from "react-icons/bi";
import { Outlet } from "react-router-dom";
import logo from "../../assets/logo-colored.png";

import { Sidebar } from "./components/sidebar/sidebar";
import { DRAWER_WIDTH } from "../../config/constants";
// import { IoNotifications } from "react-icons/io5";
import { FaBars } from "react-icons/fa6";
import { useUser } from "../../context";

export const Dashboardlayout = () => {
  const { user } = useUser();
  const [mobileOpen, setMobileOpen] = React.useState(false);
  const [isClosing, setIsClosing] = React.useState(false);

  const handleDrawerClose = () => {
    setIsClosing(true);
    setMobileOpen(false);
  };

  const handleDrawerTransitionEnd = () => {
    setIsClosing(false);
  };

  const handleDrawerToggle = () => {
    if (!isClosing) {
      setMobileOpen(!mobileOpen);
    }
  };

  const pageHeader = (
    <Toolbar className="!mb-10 md:!flex !hidden !px-0">
      <div className="w-full justify-between items-center hidden md:flex">
        <div className="flex items-center gap-2">
          <Avatar alt={user?.fullName} className="!w-[45px] !h-[45px]" />
          <p className="font-semibold text-npv_black text-[16px]">
            {user?.fullName}
          </p>
        </div>
        <div className="flex items-center gap-6 ">
          <p className="text-npv_black text-[14px] font-medium">
            {dayjs(new Date()).format("dddd, DD MMMM")}
          </p>
          <div className="text-npv_black">
            <IconButton>
              <BiBell />
            </IconButton>
          </div>
        </div>
      </div>
    </Toolbar>
  );

  return (
    <>
      <div className="flex">
        <CssBaseline />
        <AppBar position="fixed" className="!shadow-none !border-b">
          <Toolbar className="md:!hidden !flex !items-center !justify-between !bg-white !shadow-none">
            <div>
              <img src={logo} alt="Logo" className="w-[25px]" />
            </div>
            <div className="flex items-center gap-2">
              <IconButton>
                <Avatar className="!w-[32px] !h-[32px]" />
              </IconButton>
              <IconButton
                color="inherit"
                aria-label="open drawer"
                edge="start"
                onClick={handleDrawerToggle}
                sx={{ display: { sm: "none" } }}>
                <FaBars className="text-npv_purple text-[24px]" />
              </IconButton>
            </div>
          </Toolbar>
        </AppBar>
        <div className="sidenav npv-sidebar">
          <Box
            component="nav"
            sx={{ width: { sm: DRAWER_WIDTH }, flexShrink: { sm: 0 } }}
            aria-label="Side menu">
            <Drawer
              variant="temporary"
              open={mobileOpen}
              onTransitionEnd={handleDrawerTransitionEnd}
              onClose={handleDrawerClose}
              ModalProps={{
                keepMounted: true // Better open performance on mobile.
              }}
              sx={{
                display: { xs: "block", sm: "none" },
                "& .MuiDrawer-paper": {
                  boxSizing: "border-box",
                  width: DRAWER_WIDTH
                }
              }}>
              <Sidebar closeSidebar={handleDrawerClose} />
            </Drawer>
            <Drawer
              variant="permanent"
              sx={{
                display: { xs: "none", sm: "block" },
                "& .MuiDrawer-paper": {
                  boxSizing: "border-box",
                  width: DRAWER_WIDTH
                }
              }}
              open>
              <Sidebar closeSidebar={handleDrawerClose} />
            </Drawer>
          </Box>
        </div>
        <Box
          component="main"
          sx={{
            flexGrow: 1,
            width: { sm: `calc(100% - ${DRAWER_WIDTH}px)` }
          }}>
          <div className="npv-workspace-content">
            {pageHeader}
            <Toolbar className="md:!hidden" />
            <Outlet />
          </div>
        </Box>
      </div>
    </>
  );
};
