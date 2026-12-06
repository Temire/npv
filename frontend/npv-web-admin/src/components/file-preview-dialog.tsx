import { Button } from "@mui/material";
import { NpvDialog } from "./dialog/npv-dialog";
import { StoredImage, useStoredFileUrl } from "./stored-image";

const IMAGE_EXTENSIONS = ["png", "jpg", "jpeg", "gif", "webp"];

/** A stored link carries an expiry and a signature, so the extension has to be read from the path. */
export const storedFileExtension = (storedUrl?: string) => {
  const path = (storedUrl ?? "").split(/[?#]/)[0];
  const dot = path.lastIndexOf(".");
  return dot < 0 ? "" : path.slice(dot + 1).toLowerCase();
};

export const isPreviewableStoredFile = (storedUrl?: string) => {
  const extension = storedFileExtension(storedUrl);
  return extension === "pdf" || IMAGE_EXTENSIONS.includes(extension);
};

/**
 * Previews an uploaded file without leaving the page: images are rendered directly and documents
 * in an inline frame. Both are pointed at a freshly signed link, because a stored link expires
 * and the URL held on the property record is not fetchable on its own.
 */
export const FilePreviewDialog = ({
  open,
  title,
  storedUrl,
  onClose
}: {
  open: boolean;
  title: string;
  storedUrl?: string;
  onClose: () => void;
}) => {
  const extension = storedFileExtension(storedUrl);
  const isImage = IMAGE_EXTENSIONS.includes(extension);
  const { url, failed } = useStoredFileUrl(open && !isImage ? storedUrl : undefined);

  return (
    <NpvDialog
      title={title}
      details={storedUrl ? `Uploaded file (${extension ? extension.toUpperCase() : "unknown type"})` : ""}
      dialogProps={{ open, onClose, maxWidth: "md", fullWidth: true }}
    >
      <div className="border border-gray-300 bg-gray-50 rounded-[8px] h-[400px] lg:h-[520px] overflow-hidden">
        {isImage ? (
          <StoredImage src={storedUrl} alt={title} className="w-full h-full object-contain" />
        ) : extension === "pdf" ? (
          url ? (
            <iframe src={url} title={title} className="w-full h-full" style={{ border: "none" }} />
          ) : (
            <div className="w-full h-full flex items-center justify-center text-gray-600" role={failed ? "alert" : "status"}>
              {failed ? "This document could not be loaded. Please try again." : "Loading document…"}
            </div>
          )
        ) : (
          <div className="w-full h-full flex flex-col items-center justify-center gap-3 text-gray-600">
            <p>This file type cannot be shown in the browser.</p>
            {url && (
              <Button variant="contained" href={url} target="_blank" rel="noreferrer">
                Download file
              </Button>
            )}
          </div>
        )}
      </div>
      {extension === "pdf" && url && (
        <div className="flex justify-end mt-4">
          <Button variant="text" href={url} target="_blank" rel="noreferrer" className="!normal-case">
            Open in a new tab
          </Button>
        </div>
      )}
    </NpvDialog>
  );
};
