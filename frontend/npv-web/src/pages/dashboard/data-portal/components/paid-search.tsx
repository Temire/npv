import { useEffect, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { isAxiosError } from "axios";
import { useUser } from "../../../../context";
import {
  getPaidSearchReport,
  getSearchEntitlement,
  runPaidSearch,
  startSearchPurchase,
  verifySearchPurchase,
  type PaidSearch as PaidSearchOutcome,
  type SearchEntitlement,
  type SearchReport,
  type SearchReportProperty
} from "../../../../services/search";

const errorMessage = (error: unknown) => {
  if (isAxiosError(error)) {
    const data = error.response?.data as { responseMessage?: string; message?: string; detail?: string } | undefined;
    return data?.responseMessage || data?.message || data?.detail || "The request failed. Please try again.";
  }
  return error instanceof Error ? error.message : "The request failed. Please try again.";
};

type PendingPurchase = { reference: string; checkoutUrl: string };

const newRequestKey = () =>
  typeof crypto !== "undefined" && "randomUUID" in crypto
    ? crypto.randomUUID()
    : `search-${Date.now()}-${Math.random().toString(36).slice(2)}`;

const allowanceLabel = (entitlement: SearchEntitlement) => {
  if (entitlement.source === "NONE") return entitlement.message || "No paid search available yet.";
  if (entitlement.source === "ONE_TIME_PURCHASE") {
    return entitlement.searchAvailable
      ? `One purchased search, returning up to ${entitlement.resultCap} results, plus one report of those results.`
      : "The search on your purchase has been used. The report of those results is still available.";
  }
  const searches = entitlement.searchesUnmetered
    ? "Unlimited searches"
    : `${entitlement.searchesRemaining} search${entitlement.searchesRemaining === 1 ? "" : "es"} left this term`;
  const reports = entitlement.reportsUnmetered
    ? "unlimited reports"
    : `${entitlement.reportsRemaining} report${entitlement.reportsRemaining === 1 ? "" : "s"} left`;
  return `${searches}, ${reports}. Each search returns up to ${entitlement.resultCap} results.`;
};

const money = (amount?: number) =>
  typeof amount === "number" && Number.isFinite(amount)
    ? new Intl.NumberFormat("en-NG", { style: "currency", currency: "NGN" }).format(amount)
    : "Not stated";

const field = (label: string, value?: string | number) => ({
  label,
  value: value === undefined || value === null || value === "" ? "Not stated" : String(value)
});

const reportFields = (property: SearchReportProperty) => [
  field("Certificate of submission no.", property.certificateNo),
  field("Property title document", property.title),
  field("Title type", property.propertyTitle),
  field("Property type", property.propertyType),
  field("Property address", property.propertyAddress),
  field("City", property.city),
  field("LGA / Province", property.lgaOrProvince),
  field("State", property.state),
  field("Country", property.country),
  field("Closest landmark", property.closestLandmark),
  field("Transaction value", money(property.cost)),
  field("Date of transaction", property.dateOfTransaction),
  field("Buyer", [property.buyerFirstName, property.buyerLastName].filter(Boolean).join(" ")),
  field("Buyer address", property.buyerAddress),
  field("Seller", [property.sellerFirstName, property.sellerLastName].filter(Boolean).join(" ")),
  field("Seller address", property.sellerAddress),
  field("Uploaded by", property.uploaderName),
  field("Uploader address", property.uploaderAddress),
  field("Relationship to parties", property.relationshipToParties),
  field("Approval status", property.approvalStatus)
];

const escapeHtml = (value: string) =>
  value.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");

/** Turns the issued report into a file the customer keeps, without a second charge. */
const downloadReport = (report: SearchReport) => {
  const issued = new Date(report.issuedAt);
  const issuedLabel = Number.isFinite(issued.getTime()) ? issued.toLocaleString() : report.issuedAt;
  const body = report.results
    .map(
      property => `<section><h2>Property ${property.id}</h2><dl>${reportFields(property)
        .map(entry => `<dt>${escapeHtml(entry.label)}</dt><dd>${escapeHtml(entry.value)}</dd>`)
        .join("")}</dl></section>`
    )
    .join("");
  const document_ = `<!doctype html><html lang="en"><head><meta charset="utf-8" />
<title>Property search report ${escapeHtml(report.searchId)}</title>
<style>body{font-family:Arial,Helvetica,sans-serif;margin:2rem;color:#111}h1{font-size:1.4rem}
h2{font-size:1.1rem;margin-bottom:.25rem}section{border-top:1px solid #ddd;padding:1rem 0}
dl{display:grid;grid-template-columns:14rem 1fr;gap:.35rem 1rem;margin:0}
dt{font-weight:bold}dd{margin:0}@media(max-width:600px){dl{grid-template-columns:1fr}}</style></head>
<body><h1>My Property Vault search report</h1>
${report.keyword ? `<p>Search term: ${escapeHtml(report.keyword)}</p>` : ""}
${report.certificateNumber
    ? `<p>Certificate of submission no.: ${escapeHtml(report.certificateNumber)}</p>`
    : ""}
<p>Search reference: ${escapeHtml(report.searchId)}</p>
${report.paymentReference ? `<p>Payment reference: ${escapeHtml(report.paymentReference)}</p>` : ""}
<p>Issued: ${escapeHtml(issuedLabel)}</p>
<p>Results in this report: ${report.results.length}</p>
${body}</body></html>`;
  const url = URL.createObjectURL(new Blob([document_], { type: "text/html;charset=utf-8" }));
  const anchor = window.document.createElement("a");
  anchor.href = url;
  anchor.download = `property-search-report-${report.searchId}.html`;
  window.document.body.appendChild(anchor);
  anchor.click();
  window.document.body.removeChild(anchor);
  URL.revokeObjectURL(url);
};

/**
 * The paid half of the data portal: buy or use a search, see the results it bought, and take
 * the one report of those results.
 */
export const PaidSearch = () => {
  const { user } = useUser();
  const purchaseStorageKey = `npv-search-purchase-${user?.id ?? "anonymous"}`;
  const requestStorageKey = `npv-search-request-${user?.id ?? "anonymous"}`;
  const [keyword, setKeyword] = useState("");
  const [certificateNumber, setCertificateNumber] = useState("");
  const [busy, setBusy] = useState<"" | "purchase" | "verify" | "search" | "report">("");
  const [message, setMessage] = useState("");
  const [failed, setFailed] = useState(false);
  const [search, setSearch] = useState<PaidSearchOutcome | null>(null);
  const [report, setReport] = useState<SearchReport | null>(null);
  const [purchase, setPurchase] = useState<PendingPurchase | null>(() => {
    try {
      return JSON.parse(sessionStorage.getItem(purchaseStorageKey) || "null") as PendingPurchase | null;
    } catch {
      return null;
    }
  });

  useEffect(() => {
    try {
      setPurchase(JSON.parse(sessionStorage.getItem(purchaseStorageKey) || "null") as PendingPurchase | null);
    } catch {
      setPurchase(null);
    }
  }, [purchaseStorageKey]);

  const entitlement = useQuery({
    queryKey: ["searchEntitlement", user?.id],
    queryFn: getSearchEntitlement,
    retry: false
  });

  const buy = async () => {
    setBusy("purchase");
    setFailed(false);
    setMessage("");
    try {
      const result = await startSearchPurchase();
      if (!result.checkoutUrl || !result.reference) {
        throw new Error("The payment service did not return checkout details. Please try again.");
      }
      const url = new URL(result.checkoutUrl);
      if (url.protocol !== "https:") throw new Error("The payment service returned an invalid checkout address.");
      const next = { reference: result.reference, checkoutUrl: url.href };
      setPurchase(next);
      sessionStorage.setItem(purchaseStorageKey, JSON.stringify(next));
      setMessage("Checkout is ready. Pay in the secure checkout, then select Confirm purchase.");
    } catch (error) {
      setFailed(true);
      setMessage(errorMessage(error));
    } finally {
      setBusy("");
    }
  };

  const confirmPurchase = async () => {
    if (!purchase) return;
    setBusy("verify");
    setFailed(false);
    try {
      const result = await verifySearchPurchase(purchase.reference);
      if (!result.paid) {
        throw new Error("Payment has not been confirmed yet. Complete checkout, then confirm again.");
      }
      sessionStorage.removeItem(purchaseStorageKey);
      setPurchase(null);
      await entitlement.refetch();
      setMessage("Purchase confirmed. Run your search below.");
    } catch (error) {
      setFailed(true);
      setMessage(errorMessage(error));
    } finally {
      setBusy("");
    }
  };

  const runSearch = async () => {
    const term = keyword.trim();
    const certificate = certificateNumber.trim();
    // Either criterion is a search in its own right: a term finds a property by where it is,
    // a certificate number checks the one a seller has handed over.
    if (!term && !certificate) {
      setFailed(true);
      setMessage("Enter a search term, a certificate of submission number, or both.");
      return;
    }
    // Reuse the key of an attempt that did not come back, so finishing it is not a new charge.
    let requestKey = sessionStorage.getItem(requestStorageKey);
    if (!requestKey) {
      requestKey = newRequestKey();
      sessionStorage.setItem(requestStorageKey, requestKey);
    }
    setBusy("search");
    setFailed(false);
    setMessage("");
    try {
      const result = await runPaidSearch({
        keyword: term || undefined,
        certificateNumber: certificate || undefined,
        requestKey
      });
      sessionStorage.removeItem(requestStorageKey);
      setSearch(result);
      setReport(null);
      await entitlement.refetch();
      setMessage(
        result.alreadyIssued
          ? "These are the results this search already returned. You have not been charged again."
          : `Search complete: ${result.resultCount} of up to ${result.resultCap} results.`
      );
    } catch (error) {
      setFailed(true);
      setMessage(errorMessage(error));
      await entitlement.refetch();
    } finally {
      setBusy("");
    }
  };

  const takeReport = async () => {
    if (!search) return;
    setBusy("report");
    setFailed(false);
    setMessage("");
    try {
      const result = await getPaidSearchReport(search.searchId);
      setReport(result);
      downloadReport(result);
      setSearch({ ...search, reportAvailable: false });
      await entitlement.refetch();
      setMessage("Your report has downloaded. Opening it again is free.");
    } catch (error) {
      setFailed(true);
      setMessage(errorMessage(error));
    } finally {
      setBusy("");
    }
  };

  const pendingRetry = !!sessionStorage.getItem(requestStorageKey);
  const canSearch = entitlement.isSuccess && entitlement.data.searchAvailable;

  return (
    <section className="panel paid-search">
      <div className="panel-head">
        <h2>Paid property search</h2>
        <span className="muted">One search returns the full set you paid for; its report holds the details.</span>
      </div>

      {entitlement.isLoading && <p role="status">Checking what you have paid for…</p>}
      {entitlement.isError && (
        <div role="alert">
          <p>We could not check your search allowance.</p>
          <button className="btn secondary" onClick={() => void entitlement.refetch()}>Retry</button>
        </div>
      )}
      {entitlement.isSuccess && <p>{allowanceLabel(entitlement.data)}</p>}

      {message && <p role={failed ? "alert" : "status"}>{message}</p>}

      {entitlement.isSuccess && !canSearch && !purchase && (
        <div className="actions">
          <button className="btn" disabled={busy !== ""} onClick={() => void buy()}>
            {busy === "purchase" ? "Preparing checkout…" : "Buy one search and report"}
          </button>
        </div>
      )}

      {purchase && (
        <div className="panel">
          <h3>Complete your purchase</h3>
          <p>Pay in the secure checkout, then come back here to confirm it.</p>
          <div className="actions">
            <a className="btn" href={purchase.checkoutUrl} target="_blank" rel="noopener noreferrer">
              Open secure checkout
            </a>
            <button className="btn secondary" disabled={busy !== ""} onClick={() => void confirmPurchase()}>
              {busy === "verify" ? "Confirming…" : "Confirm purchase"}
            </button>
          </div>
        </div>
      )}

      <form
        className="paid-search-form"
        onSubmit={event => {
          event.preventDefault();
          void runSearch();
        }}
      >
        <label className="field">
          <span>Search term</span>
          <input
            value={keyword}
            placeholder="Property title, address or landmark"
            onChange={event => setKeyword(event.target.value)}
          />
        </label>
        <label className="field">
          <span>Certificate of submission no.</span>
          <input
            value={certificateNumber}
            placeholder="e.g. NPV-20261203-AB12CD34"
            aria-describedby="certificate-filter-help"
            onChange={event => setCertificateNumber(event.target.value)}
          />
        </label>
        <p className="muted" id="certificate-filter-help">
          Searching on a certificate number finds that one registered submission. Either field on its
          own is enough.
        </p>
        <button className="btn" type="submit" disabled={busy !== "" || !canSearch}>
          {busy === "search" ? "Searching…" : pendingRetry ? "Finish this search" : "Run paid search"}
        </button>
      </form>
      {pendingRetry && !busy && (
        <p role="status">
          Your last search did not finish. Running it again completes that same search and is not charged twice.
        </p>
      )}

      {search && (
        <div className="panel">
          <h3>
            Results for{" "}
            {search.keyword
              ? `“${search.keyword}”`
              : `certificate ${search.certificateNumber || "search"}`}
            {search.keyword && search.certificateNumber
              ? ` within certificate ${search.certificateNumber}`
              : ""}
          </h3>
          <p className="muted">
            {search.resultCount} of up to {search.resultCap} results · reference {search.searchId}
          </p>
          {search.results.length === 0 && <p>This search returned no matching approved properties.</p>}
          <div className="property-grid">
            {search.results.map(result => (
              <article className="property-card" key={result.id}>
                <div className="property-info">
                  <h3>{result.title || `Property ${result.id}`}</h3>
                  <p>Certificate no.: {result.certificateNo || "Not specified"}</p>
                  <p>City: {result.city || "Not specified"}</p>
                  <p>LGA / Province: {result.lgaOrProvince || "Not specified"}</p>
                  <p>State: {result.state || "Not specified"}</p>
                  <p>Title: {result.propertyTitle || "Not specified"}</p>
                </div>
              </article>
            ))}
          </div>
          {search.results.length > 0 && (
            <div className="actions">
              <button className="btn" disabled={busy !== ""} onClick={() => void takeReport()}>
                {busy === "report"
                  ? "Preparing report…"
                  : report
                    ? "Download report again"
                    : "Download the report of these results"}
              </button>
            </div>
          )}
        </div>
      )}

      {report && (
        <div className="panel">
          <h3>Report details</h3>
          <p className="muted">
            Issued for search {report.searchId}
            {report.paymentReference ? ` · payment ${report.paymentReference}` : ""}
          </p>
          {report.results.map(property => (
            <article className="property-card" key={property.id}>
              <div className="property-info">
                <h3>{property.title || `Property ${property.id}`}</h3>
                <dl className="detail-grid">
                  {reportFields(property).map(entry => (
                    <div key={entry.label}>
                      <dt>{entry.label}</dt>
                      <dd>{entry.value}</dd>
                    </div>
                  ))}
                </dl>
              </div>
            </article>
          ))}
        </div>
      )}
    </section>
  );
};
