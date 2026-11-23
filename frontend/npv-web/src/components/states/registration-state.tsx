import { NpvButton } from "../button";
import Lottie from "react-lottie";
import lockJson from "../../assets/lottie/lockState.json";
import { useNavigate } from "react-router-dom";
import { useUser } from "../../context";
import { RegistrationStatus } from "../../types/enums";
import {
  REG_PERSONAL_DETAILS_URL,
  REG_COMPLETE_URL,
  DASHBOARD_URL
} from "../../utils/routes.url";

const defaultOptions = {
  loop: true,
  autoplay: true,
  animationData: lockJson,
  rendererSettings: {
    preserveAspectRatio: "xMidYMid slice"
  }
};

export const RegistrationIncompleteState = () => {
  const navigate = useNavigate();
  const { user } = useUser();

  const registrationStatus = user?.registrationStatus;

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

  return (
    <div className="w-full min-h-[500px] mt-20 rounded-[12px] border-dashed border border-npv_grey p-6 lg:p-10 flex justify-center items-center text-center">
      <div>
        <Lottie options={defaultOptions} height={150} width={150} />
        <p className="text-[18px] font-semibold my-4">
          Complete your registration to continue
        </p>
        {/* <p className="text-npv_grey text-[14px">
          Lorem ipsum dolor sit amet consectetur adipisicing elit. In ratione,
          veniam voluptates perspiciatis odit debitis quia qui numquam dolore
          sapiente totam temporibus,
        </p> */}
        <NpvButton click={completeRegistration}>
          Complete registration
        </NpvButton>
      </div>
    </div>
  );
};
