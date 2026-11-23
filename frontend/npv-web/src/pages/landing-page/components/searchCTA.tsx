import { Button } from "@mui/material";
import { CgArrowRight } from "react-icons/cg";
import illustration1 from "../../../assets/blobs/ring-illustration.png";
import illustration2 from "../../../assets/blobs/ring-illustration-2.png";

export const SearchCTA = ({ id }: { id: string }) => {
  return (
    <section className="py-10 lg:py-20" id={id}>
      <div className="w-full h-full bg-npv_purple/20 p-10 lg:p-20 py-[120px] rounded-[18px] lg:rounded-tl-[80px] flex flex-col gap-10 lg:gap-20 items-center justify-center relative text-center">
        <h2 className="text-[20px] lg:text-[32px] font-semibold text-[#5E6282]">
          Start your property search with My Property Vault Now!!!{" "}
        </h2>
        <div className="flex flex-wrap items-center gap-4 h-full z-20">
          <Button className="h-full lg:h-[60px] !w-full lg:!w-fit !py-3 !px-8 !bg-npv_purple !text-white !rounded-full !normal-case !font-bold !font-montserrat !text-base">
            Get started
          </Button>
          <div className="h-[60px] w-full lg:w-[350px] rounded-full pl-5 p-1 bg-white flex items-center justify-between">
            <input
              className="focus:outline-none focus:border-none"
              type="text"
              placeholder="Email address"
            />
            <div className="w-[50px] h-[50px] bg-npv_purple rounded-full flex items-center justify-center text-white text-[20px]">
              <CgArrowRight />
            </div>
          </div>
        </div>
        <img
          src={illustration1}
          alt="illustration"
          className="absolute top-0 right-0"
        />
        <img
          src={illustration2}
          alt="illustration"
          className="absolute bottom-0 left-0 w-[480px]"
        />
      </div>
    </section>
  );
};
