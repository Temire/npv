import React from "react";
import { useNavigate } from "react-router-dom";
import { Button } from "@mui/material";
import logo from "../../assets/logo-colored.png";

interface ErrorPageProps {
  error?: Error;
}

export const ErrorPage: React.FC<ErrorPageProps> = ({ error }) => {
  const navigate = useNavigate();

  const handleTryAgain = () => {
    window.location.reload();
  };

  const handleGoHome = () => {
    navigate("/");
  };

  return (
    <div className="min-h-screen bg-red-50 flex items-center justify-center px-4 sm:px-6 lg:px-8">
      <div className="max-w-lg w-full space-y-8 text-center">
        <div>
          <img src={logo} className="w-[60px] h-auto mx-auto" />
          {/* <svg
            className="mx-auto h-48 w-auto text-red-600"
            fill="none"
            viewBox="0 0 24 24"
            stroke="currentColor">
            <path
              strokeLinecap="round"
              strokeLinejoin="round"
              strokeWidth={2}
              d="M9.172 16.172a4 4 0 015.656 0M9 10h.01M15 10h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z"
            />
          </svg> */}
          <h2 className="mt-6 text-3xl font-extrabold text-gray-900">
            Oops! Something went wrong
          </h2>
          <p className="mt-2 text-sm text-gray-600">
            {error?.message || "We're sorry, but an unexpected error occurred."}
          </p>
        </div>
        <div className="mt-8 space-y-4 sm:space-y-0 sm:flex sm:justify-center sm:space-x-4">
          <Button
            variant="contained"
            onClick={handleTryAgain}
            className="!w-full sm:!w-auto !normal-case !font-semibold hover:!bg-[#660066]">
            Try Again
          </Button>
          <Button
            variant="outlined"
            onClick={handleGoHome}
            className="!w-full sm:!w-auto !normal-case !font-semibold">
            Go Home
          </Button>
        </div>
      </div>
    </div>
  );
};
