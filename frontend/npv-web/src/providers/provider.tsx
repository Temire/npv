import * as React from "react";
// import "react-toastify/dist/ReactToastify.css";

// import { useLocation } from "react-router-dom";

// Locomotive scroll
// import { LocomotiveScrollProvider } from "react-locomotive-scroll";
// React Query

import { QueryClient, QueryClientProvider } from "@tanstack/react-query";

// Aos Css
import AOS from "aos";
import "aos/dist/aos.css"; // You can also use <link> for styles
import { AuthProvider, UserContextProvider } from "../context";
import { NpvToastBar } from "../components/toast";
import { LocalizationProvider } from "@mui/x-date-pickers";
import { AdapterDayjs } from "@mui/x-date-pickers/AdapterDayjs";

const queryClient = new QueryClient();
AOS.init();

export const GlobalProvider = ({ children }: IProviderProps) => {
  // const appContainerRef = React.useRef(null);
  // const { pathname } = useLocation();

  return (
    <>
      <QueryClientProvider client={queryClient}>
        <LocalizationProvider dateAdapter={AdapterDayjs}>
          <AuthProvider>
            <UserContextProvider>
              <NpvToastBar />
              {/* <LocomotiveScrollProvider
          options={{
            smooth: true,
            getSpeed: true
          }}
          watch={
            [
              //..all the dependencies you want to watch to update the scroll.
              //  Basicaly, you would want to watch page/location changes
              //  For exemple, on Next.js you would want to watch properties like `router.asPath` (you may want to add more criterias if the instance should be update on locations with query parameters)
            ]
          }
          location={pathname}
          onLocationChange={(scroll: {
            scrollTo: (
              arg0: number,
              arg1: { duration: number; disableLerp: boolean }
            ) => any;
          }) => scroll.scrollTo(0, { duration: 0, disableLerp: true })}
          onUpdate={() => console.log("Updated, but not on location change!")}
          containerRef={appContainerRef}>
          <main data-scroll-container ref={appContainerRef}> */}
              {children}
              {/* </main> */}
              {/* </LocomotiveScrollProvider> */}
            </UserContextProvider>
          </AuthProvider>
        </LocalizationProvider>
      </QueryClientProvider>
    </>
  );
};

interface IProviderProps {
  children: React.ReactNode;
}
