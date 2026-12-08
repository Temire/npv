import { useEffect, useState, type ImgHTMLAttributes } from "react";
import { getDownloadLink } from "../services/download-link";

export function useStoredFileUrl(src?: string) {
  const [resolved, setResolved] = useState<{ source: string; url: string }>();
  const [failed, setFailed] = useState(false);
  useEffect(() => {
    let active = true;
    setFailed(false);
    if (!src) return;
    const refresh = async () => {
      try {
        const { fileUrl } = await getDownloadLink(src);
        if (active) { setResolved({ source: src, url: fileUrl }); setFailed(false); }
      } catch { if (active) { setResolved(undefined); setFailed(true); } }
    };
    void refresh();
    const timer = window.setInterval(() => void refresh(), 240_000);
    return () => { active = false; window.clearInterval(timer); };
  }, [src]);
  return { url: resolved && resolved.source === src ? resolved.url : undefined, failed };
}

export function StoredImage({ src, alt, ...props }: ImgHTMLAttributes<HTMLImageElement>) {
  const { url, failed } = useStoredFileUrl(src);
  // The placeholder keeps the caller's own class so a thumbnail box does not collapse while the
  // signed link is being fetched, and so a missing file does not silently leave a blank frame.
  if (!url)
    return (
      <span
        className={props.className}
        style={{ display: "flex", alignItems: "center", justifyContent: "center", background: "#f3f4f6", color: "#6b7280", fontSize: "0.8rem", textAlign: "center", ...props.style }}
        role={failed ? "alert" : "status"}
      >
        {failed ? "Image unavailable" : "Loading image…"}
      </span>
    );
  return <img {...props} src={url} alt={alt} />;
}
