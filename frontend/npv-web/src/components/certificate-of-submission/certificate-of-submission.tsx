// import * as React from "react";
import certificateMain from "../../assets/images/CERTIFICATE-UPDATE.png";
import { LegacyRef } from "react";
import { Barcode } from "./barcode";
import type { CertificateContentData } from "../../services/property";

/**
 * The certificate of submission, as the product owner specified it.
 *
 * <p>The decorative certificate stays as it was. What follows it is the content that was asked
 * for and was missing: the registration statement, the unique title identification number, the
 * documents that were actually submitted, and a signature block carrying a stamp code and
 * barcode derived from this one record.
 *
 * <p>Both parts print as one document, so what the customer downloads is the whole certificate.
 */
export const CertificateContent = ({
  componentRef,
  buyerAddress,
  ownerName,
  certificateNo,
  registeredDate,
  content,
}: {
  componentRef: LegacyRef<HTMLDivElement>;
  ownerName?: string;
  buyerAddress?: string;
  certificateNo?: string;
  registeredDate?: string;
  content?: CertificateContentData;
}) => {
  const registeredLabel = registeredDate
    ? new Date(registeredDate).toLocaleDateString("en-GB", {
        day: "numeric",
        month: "long",
        year: "numeric",
      })
    : "";
  return (
    <div ref={componentRef}>
      <div
        className="w-[440px] h-[600px] p-6 flex flex-col justify-center items-center mx-auto relative"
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

      {/* The specified content of the certificate, printed with it as one document. */}
      <section
        className="certificate-details w-[440px] mx-auto px-6 pb-8 pt-4 text-npv_black"
        style={{ breakBefore: "page" }}
      >
        <h2 className="text-center font-cinzel text-npv_purple text-[13px] font-semibold uppercase">
          Certificate of Submission
        </h2>
        <p className="mt-3 text-[9px] leading-[14px] text-justify">
          {content?.statement ||
            `This Certificate of Submission shows that${
              registeredLabel ? ` on ${registeredLabel},` : ""
            } the interest of ${ownerName || "the registered owner"} in land located at ${
              buyerAddress || "the address on record"
            } was registered.`}
        </p>

        <dl className="mt-3 text-[9px] leading-[14px]">
          <div className="flex gap-x-2">
            <dt className="font-bold min-w-[150px]">Unique title identification number</dt>
            <dd>{content?.certificateNo || certificateNo || "Not issued"}</dd>
          </div>
          <div className="flex gap-x-2">
            <dt className="font-bold min-w-[150px]">Date of registration</dt>
            <dd>{registeredLabel || "Not stated"}</dd>
          </div>
          <div className="flex gap-x-2">
            <dt className="font-bold min-w-[150px]">Registered by</dt>
            <dd>{content?.registeredBy || "Not stated"}</dd>
          </div>
        </dl>

        <h3 className="mt-4 text-[10px] font-bold">Documents Submitted</h3>
        {content?.documentsSubmitted && content.documentsSubmitted.length > 0 ? (
          <ol className="mt-1 list-decimal pl-4 text-[9px] leading-[14px]">
            {content.documentsSubmitted.map((line, index) => (
              <li key={index} className="mb-1 text-justify">
                {line}
              </li>
            ))}
          </ol>
        ) : (
          <p className="mt-1 text-[9px] leading-[14px]">
            No supporting document is recorded against this submission.
          </p>
        )}

        <div className="mt-5 flex items-end justify-between gap-x-3">
          <div className="text-[9px] leading-[14px]">
            <p className="font-bold">Signed by</p>
            <p className="font-cinzel text-npv_purple text-[11px]">Nigeria Property Vault</p>
            {content?.verificationCode && (
              <p className="mt-1">
                Stamp code <span className="font-bold tracking-wider">{content.verificationCode}</span>
              </p>
            )}
            <p className="mt-1 text-[8px] leading-[12px] max-w-[220px] break-words">
              {content?.verificationUrl
                ? `Verify at ${content.verificationUrl}`
                : "Verify this certificate with Nigeria Property Vault."}
            </p>
          </div>
          {content?.verificationCode && (
            <div className="w-[150px]">
              <Barcode value={content.verificationCode} height={40} />
              <p className="mt-1 text-center text-[7px] tracking-widest">
                {content.verificationCode}
              </p>
            </div>
          )}
        </div>
      </section>
    </div>
  );
};
