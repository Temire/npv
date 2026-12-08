import { StoredPdf } from "../../../../../components/stored-pdf";
import { StoredImage } from "../../../../../components/stored-image";
/* eslint-disable @typescript-eslint/no-explicit-any */
import { FaFile, FaFilePdf } from "react-icons/fa6";
import { IPropertyData, IPropertyDocument } from "../../../../../types";
import {
  getDocumentTypeName,
  getFileExtension,
  getPropertyTitle
} from "../../../../../utils";
import { BiSolidFileJpg, BiSolidFilePng } from "react-icons/bi";
import { IconType } from "react-icons";
import { Button } from "@mui/material";
import * as React from "react";
import { NpvDialog } from "../../../../../components";
import { Worker, SpecialZoomLevel } from "@react-pdf-viewer/core";
import { getDownloadLink } from "../../../../../services";
import toast from "react-hot-toast";
import "@react-pdf-viewer/core/lib/styles/index.css";

type FileExtension =
  | "pdf"
  | "png"
  | "jpg"
  | "jpeg"
  | "doc"
  | "docx"
  | "default";

interface FileIconProps {
  extension: string | null;
}

interface PreviewDocumentProps {
  documentType?: string | null;
  documentUrl?: string | null;
}

const PropertyDetails = ({
  propertyData,
  documentsData
}: {
  propertyData: IPropertyData;
  documentsData: IPropertyDocument[];
}) => {
  const {
    title,
    buyerFirstName,
    buyerLastName,
    buyerAddress,
    sellerFirstName,
    sellerLastName,
    sellerAddress,
    propertyAddress,
    propertyTitle
    // closestLandmark,
    // propertyType
  } = propertyData!;

  const [openDocument, setOpenDocument] =
    React.useState<PreviewDocumentProps | null>(null);
  const [loadingDocument, setLoadingDocument] = React.useState(false);

  const handleOpenDocument = async (document: any) => {
    const storedUrl = document?.document?.documentUrl;
    if (!storedUrl) return;

    setLoadingDocument(true);
    try {
      const { fileUrl } = await getDownloadLink(storedUrl);
      setOpenDocument({
        documentType: document.document.documentType,
        documentUrl: fileUrl
      });
    } catch {
      toast.error("Could not load this document. Please try again.");
    } finally {
      setLoadingDocument(false);
    }
  };

  const fileTypeColors: Record<FileExtension, string> = {
    pdf: "#F40F02",
    png: "#800080BB",
    jpg: "#4CAF50",
    jpeg: "#4CAF50",
    doc: "#2B579A",
    docx: "#2B579A",
    default: "#757575"
  };

  const FileIcon: React.FC<FileIconProps> = ({ extension }) => {
    const color =
      fileTypeColors[extension as FileExtension] || fileTypeColors.default;
    let Icon: IconType;

    switch (extension) {
      case "pdf":
        Icon = FaFilePdf;
        break;
      case "png":
        Icon = BiSolidFilePng;
        break;
      case "jpg":
        Icon = BiSolidFileJpg;
        break;
      case "jpeg":
        Icon = BiSolidFileJpg;
        break;
      //   case "doc":
      //   case "docx":
      //     Icon = FaFileWord;
      //     break;
      default:
        Icon = FaFile;
    }

    return <Icon color={color} size={28} />;
  };

  // const openDocument = (
  //   event: React.MouseEvent<HTMLButtonElement>,
  //   url?: string
  // ) => {
  //   event.preventDefault();
  //   if (url) {
  //     window.open(url, "_blank", "noopener,noreferrer");
  //   }
  // };

  return (
    <div>
      <div className="npv-record-fields">
        <h2 className="mb-5 text-[24px] font-bold">Property details</h2>

        <div className="mb-4">
          <p className="text-[15px] font-semibold">Property name</p>
          <h2 className="text-[21px] font-bold">{title}</h2>
        </div>
        <div className="mb-4">
          <p className="text-[15px] font-semibold">Property title</p>
          <h2 className="text-[15px] font-bold">
            {getPropertyTitle(propertyTitle)}
          </h2>
        </div>
        <div className="mb-6">
          <p className="text-[15px] font-semibold">Buyer's name</p>
          <p className="">{`${buyerFirstName} ${buyerLastName}`}</p>
        </div>

        <div className="mb-6">
          <p className="text-[15px] font-semibold">Buyer's address</p>
          <p className="line-clamp-5 max-w-[600px]">{buyerAddress ?? "-"}</p>
        </div>
        <div className="mb-6">
          <p className="text-[15px] font-semibold">Seller's name</p>
          <p className="">{`${sellerFirstName} ${sellerLastName}`}</p>
        </div>

        <div className="mb-6">
          <p className="text-[15px] font-semibold">Seller's address</p>

          <p className="line-clamp-5 max-w-[600px]">{sellerAddress ?? "-"}</p>
        </div>

        <div className="mb-6">
          <p className="text-[15px] font-semibold">Property address</p>
          <p className="line-clamp-5 max-w-[600px]">{propertyAddress ?? "-"}</p>
        </div>
      </div>

      <div>
        <h2 className="mb-5 text-[24px] font-bold">Available documents</h2>

        <div className="flex flex-col gap-4">
          {documentsData &&
            documentsData.length > 0 &&
            documentsData?.map((document: any, idx: number) => (
              <div
                className="w-full max-w-[600px] border border-solid border-[#8000803D] rounded-[8px] shadow-[2px_2px_4px_0px_#80008026] bg-white p-4 flex items-center gap-4"
                key={idx}>
                <div>
                  <FileIcon
                    extension={getFileExtension(document?.document.documentUrl)}
                  />
                </div>
                <div>
                  <p className="text-[#666666] text-base font-semibold">
                    {getDocumentTypeName(document?.document.documentType)}
                  </p>
                  <Button
                    variant="text"
                    onClick={() => handleOpenDocument(document)}
                    disabled={loadingDocument}
                    className="!font-semibold !text-[12px] !normal-case !p-0 hover:!underline">
                    View document
                  </Button>
                </div>
              </div>
            ))}
        </div>
      </div>

      <NpvDialog
        showCloseIcon={false}
        title={getDocumentTypeName(openDocument?.documentType || "")}
        dialogProps={{
          open: !!openDocument,
          onClose: () => setOpenDocument(null)
        }}>
        <div className="p-4 border bg-gray-50 border-gray-300 h-[400px] lg:h-[500px] rounded-[8px]">
          {openDocument?.documentUrl?.split(/[?#]/)[0].toLowerCase().endsWith(".pdf") ? (
            <Worker
              workerUrl={`https://unpkg.com/pdfjs-dist@3.11.174/build/pdf.worker.min.js`}>
              <StoredPdf
                fileUrl={openDocument?.documentUrl || ""}
                defaultScale={SpecialZoomLevel.PageFit}
                plugins={[]}
              />
            </Worker>
          ) : (
            <StoredImage
              src={openDocument?.documentUrl || ""}
              alt={getDocumentTypeName(openDocument?.documentType || "")}
              className="w-full h-full object-contain"
            />
          )}
        </div>
      </NpvDialog>
    </div>
  );
};

export default PropertyDetails;
