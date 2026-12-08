import { Viewer, type ViewerProps } from "@react-pdf-viewer/core";
import { useStoredFileUrl } from "./stored-image";

export function StoredPdf({ fileUrl, ...props }: Omit<ViewerProps, "fileUrl"> & { fileUrl: string }) {
  const { url, failed } = useStoredFileUrl(fileUrl);
  if (!url) return <span role={failed ? "alert" : "status"}>{failed ? "Document unavailable" : "Loading document…"}</span>;
  return <Viewer {...props} fileUrl={url} />;
}
