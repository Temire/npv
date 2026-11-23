// import * as React from "react";
import Lottie from "react-lottie";
import { useNavigate } from "react-router-dom";
import { MY_ASSETS_URL } from "../../../../../utils/routes.url";
import { NpvButton } from "../../../../../components";
import successJson from "../../../../../assets/lottie/successState.json";

const defaultOptions = {
  loop: true,
  autoplay: true,
  animationData: successJson,
  rendererSettings: {
    preserveAspectRatio: "xMidYMid slice"
  }
};

export const UploadComplete = () => {
  const navigate = useNavigate();

  const goToAssets = () => {
    navigate(MY_ASSETS_URL);
  };

  return (
    <div className="max-w-[600px] flex items-center justify-center mt-20 mx-auto">
      <div className="text-center">
        <Lottie options={defaultOptions} height={150} width={150} />
        <p className="text-[18px] font-semibold my-8 text-npv_grey">
          Thank you for uploading your documents. Your information is being
          verified. We will send you an email and a notification on your
          dashboard once verification is complete
        </p>

        <NpvButton click={goToAssets}>See all assets</NpvButton>
      </div>
    </div>
  );
};
