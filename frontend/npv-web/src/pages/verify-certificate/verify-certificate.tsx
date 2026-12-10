import { useEffect, useState } from "react";
import { useSearchParams } from "react-router-dom";
import { verifyCertificate, type CertificateCheck } from "../../services/property";

/**
 * Checks a certificate of submission someone has been handed.
 *
 * <p>This is where the barcode on a certificate leads. It is deliberately public: the person
 * checking a certificate is usually a prospective buyer or a lawyer, not a customer with an
 * account.
 *
 * <p>It confirms only what the holder of the certificate already has in front of them — the
 * claimant's name, the registration date, and whether the stamp code belongs to this
 * certificate. It does not show the property address or the parties, so a certificate number
 * cannot be used to read the register.
 */
const VerifyCertificate = () => {
  const [params] = useSearchParams();
  const [certificateNo, setCertificateNo] = useState(params.get("certificateNo") ?? "");
  const [code, setCode] = useState(params.get("code") ?? "");
  const [state, setState] = useState<"idle" | "checking" | "done" | "unknown" | "error">("idle");
  const [result, setResult] = useState<CertificateCheck | null>(null);
  const [message, setMessage] = useState("");

  const check = async (number: string, stamp: string) => {
    if (!number.trim()) {
      setState("error");
      setMessage("Enter the certificate number printed on the certificate.");
      return;
    }
    setState("checking");
    setMessage("");
    setResult(null);
    try {
      const found = await verifyCertificate(number.trim(), stamp.trim() || undefined);
      setResult(found);
      setState("done");
    } catch (error) {
      // A certificate number that is not on the register is an answer, not a failure.
      const status = (error as { response?: { status?: number } })?.response?.status;
      if (status === 404) {
        setState("unknown");
      } else {
        setState("error");
        setMessage("The register could not be reached just now. Please try again.");
      }
    }
  };

  // Arriving from a barcode scan should answer the question without another click.
  useEffect(() => {
    const number = params.get("certificateNo");
    if (number) {
      void check(number, params.get("code") ?? "");
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const date = result?.registeredDate ? new Date(result.registeredDate) : null;

  return (
    <main className="min-h-screen bg-white px-4 py-10 flex justify-center">
      <section className="w-full max-w-[560px]">
        <h1 className="text-xl font-semibold text-npv_purple font-cinzel">
          Check a Certificate of Submission
        </h1>
        <p className="mt-2 text-sm text-npv_black">
          Enter the certificate number, and the stamp code beneath its barcode if you have it. We
          confirm the registration; we do not publish the property details.
        </p>

        <form
          className="mt-6 flex flex-col gap-y-4"
          onSubmit={event => {
            event.preventDefault();
            void check(certificateNo, code);
          }}
        >
          <label className="flex flex-col gap-y-1">
            <span className="text-sm font-medium">Certificate number</span>
            <input
              className="border border-gray-300 rounded-[8px] px-3 py-2 text-sm"
              value={certificateNo}
              placeholder="NPV-20261203-AB12CD34"
              onChange={event => setCertificateNo(event.target.value)}
            />
          </label>
          <label className="flex flex-col gap-y-1">
            <span className="text-sm font-medium">Stamp code (optional)</span>
            <input
              className="border border-gray-300 rounded-[8px] px-3 py-2 text-sm"
              value={code}
              placeholder="16 characters beneath the barcode"
              onChange={event => setCode(event.target.value)}
            />
          </label>
          <button
            type="submit"
            disabled={state === "checking"}
            className="bg-npv_purple text-white rounded-[8px] px-4 py-2 text-sm font-medium w-fit disabled:bg-npv_disabled disabled:text-npv_disabled_text"
          >
            {state === "checking" ? "Checking…" : "Check certificate"}
          </button>
        </form>

        {message && (
          <p role="alert" className="mt-5 text-sm text-red-700">
            {message}
          </p>
        )}

        {state === "unknown" && (
          <div role="status" className="mt-5 border border-red-200 bg-red-50 rounded-[8px] p-4">
            <p className="font-medium text-red-800">No certificate with that number is registered.</p>
            <p className="mt-1 text-sm text-red-800">
              Check the number against the certificate, or treat the certificate as unverified.
            </p>
          </div>
        )}

        {state === "done" && result && (
          <div role="status" className="mt-5 border border-gray-200 rounded-[8px] p-4">
            <p className="font-medium text-npv_purple">This certificate is on the register.</p>
            <dl className="mt-3 text-sm flex flex-col gap-y-2">
              <div className="flex gap-x-2">
                <dt className="font-medium min-w-[160px]">Certificate number</dt>
                <dd>{result.certificateNo || certificateNo}</dd>
              </div>
              <div className="flex gap-x-2">
                <dt className="font-medium min-w-[160px]">Registered interest of</dt>
                <dd>{result.claimantName || "Not stated"}</dd>
              </div>
              <div className="flex gap-x-2">
                <dt className="font-medium min-w-[160px]">Registered on</dt>
                <dd>
                  {date && Number.isFinite(date.getTime())
                    ? date.toLocaleDateString("en-GB", { day: "numeric", month: "long", year: "numeric" })
                    : "Not stated"}
                </dd>
              </div>
              <div className="flex gap-x-2">
                <dt className="font-medium min-w-[160px]">Stamp code</dt>
                <dd>
                  {!code.trim()
                    ? "Not checked — enter the code beneath the barcode to check the stamp."
                    : result.stampVerified
                      ? "Valid for this certificate."
                      : "Does not belong to this certificate. Treat the document with caution."}
                </dd>
              </div>
            </dl>
            <p className="mt-3 text-xs text-gray-600">
              The property address and the parties to the transaction are not published here. A
              full search report is available to customers from the data portal.
            </p>
          </div>
        )}
      </section>
    </main>
  );
};

export default VerifyCertificate;
