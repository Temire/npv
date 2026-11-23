// import * as React from "react";
import certificateMain from "../../assets/images/CERTIFICATE-UPDATE.png";
import { LegacyRef } from "react";

export const CertificateContent = ({
  componentRef,
  buyerAddress,
  ownerName,
  certificateNo,
  registeredDate,
}: {
  componentRef: LegacyRef<HTMLDivElement>;
  ownerName?: string;
  buyerAddress?: string;
  certificateNo?: string;
  registeredDate?: string;
}) => {
  return (
    <>
      <div
        ref={componentRef}
        className="w-[440px] h-[600px] p-6 flex flex-col justify-center items-center mx-auto absolute top-0 bottom-0 left-0 right-0 mt-20"
      >
        {/* <div className="w-full h-full border-npv_purple flex flex-col justify-center items-center text-center px-4 relative lg:gap-y-4 gap-y-6">
          <img src={logo} className="h-[46px] w-[34px]  " />
          <p className="text-npv_purple font-semibold text-lg md:text-2xl lg:text-lg text-base  font-cinzel">
            CERTIFICATE OF SUBMISSION
            <br /> FROM NIGERIA PROPERTY VAULT
          </p>
          <article className="flex flex-col px-4 gap-y-4">
            <p className="text-npv_black text-base md:text-xl lg:text-base max-w-[700px]  ">
              This Certificate of Submission
            </p>
            <p className="text-npv_black text-base md:text-xl text-[10px] lg:text-[10px] max-w-[700px] ">
              shows that on (Date) the equitable interest of (assignee/owner) in{" "}
              <br />
              land covered by survey number (#) was registered by
              (Owner/Agent/Lawyer).
            </p>
          </article>
          <div className="flex flex-col gap-y-2">
            <div className=" text-[9px] text-white">I hereby certify that</div>
            <span className="lg:text-base text-base text-npv_purple">
              MR OLAOSUN TAOFEEK.O
            </span>
            <span className="lg:text-[10px] text-[9px]">
              is hereby the certified ownership of the listed property
            </span>
          </div>

          <div className="flex flex-col gap-y-2">
            <span className="lg:text-base text-base">
              The address of the listed property
            </span>
           
          </div>
          <article className="grid grid-cols-3 items-center justify-evenly ">
            <div className="lg:text-[10px] text-[9px]">NPV: 237666</div>
            <div className="  flex items-center justify-center text-white mx-auto text-[9px]">
              date
            </div>
            <div className="">
              <img src={signature} className="w-[80px] h-[45px]" />
              <span className="lg:text-[9px] text-[7px]">
                MY PROPERTY VAULT
              </span>
            </div>
          </article>
        </div>
        <img
        src={banner}
        className="h-[15px] absolute -z-10 mt-[72px] text-white"
        />
        <img
        src={certificateSeal}
        className="h-[50px] absolute -z-10 mb-[52px] text-white bottom-0"
      /> */}
        <p className="lg:text-[12px] font-bold text-[10px] mt-[90px] absolute  z-20 text-npv_purple">
          {ownerName}
        </p>
        <p className="lg:text-[10px] text-[8px] mt-[240px]">{buyerAddress}</p>
        <p className="lg:text-[10px] font-bold text-[8px] mt-[470px] absolute text-white z-20">
          {registeredDate ? new Date(registeredDate).toLocaleDateString("en-GB") : ""}
        </p>
        <p className="lg:text-[10px] font-bold text-[8px] absolute bottom-7 z-20">{certificateNo}</p>
        <img
          src={certificateMain}
          className="h-[600px] -z-10 top-0 absolute  bottom-0"
        />
      </div>
    </>
  );
};
