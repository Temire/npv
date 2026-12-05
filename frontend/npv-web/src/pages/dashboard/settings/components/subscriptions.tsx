import { useEffect, useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { isAxiosError } from "axios";
import { Dialog, DialogTitle, DialogContent, DialogActions } from "@mui/material";
import { useUser } from "../../../../context";
import { getSubscriptions, getActiveSubscription, purchaseSubscription, verifySubscriptionPayment, cancelSubscription, getUpgradeQuote, upgradeSubscription } from "../../../../services/subscription";

const errorMessage = (error: unknown) => {
  if (isAxiosError(error)) return error.response?.data?.responseMessage || error.response?.data?.message || "The request failed. Please try again.";
  return error instanceof Error ? error.message : "The request failed. Please try again.";
};

export const Subscriptions = ({ choosing = false }: { choosing?: boolean }) => {
  const { user } = useUser();
  const [selection, setSelection] = useState<{ planId: number; cycleId: number; label: string } | null>(null);
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");
  const [failed, setFailed] = useState(false);
  const [confirmCancellation, setConfirmCancellation] = useState(false);
  const storageKey = `npv-subscription-payment-${user?.id}`;
  const [payment, setPayment] = useState<{ reference: string; checkoutLink: string } | null>(() => {
    try { return JSON.parse(sessionStorage.getItem(storageKey) || "null"); } catch { return null; }
  });
  useEffect(() => {
    try { setPayment(JSON.parse(sessionStorage.getItem(storageKey) || "null")); } catch { setPayment(null); }
  }, [storageKey]);
  const plans = useQuery({ queryKey: ["GetSubscriptions"], queryFn: getSubscriptions });
  const current = useQuery({ queryKey: ["activeSubscription", user?.id], queryFn: () => getActiveSubscription(user!.id!), enabled: !!user?.id, retry: false });
  const upgrading = !!current.data;
  const quote = useQuery({
    queryKey: ["upgradeQuote", user?.id, selection?.planId, selection?.cycleId],
    queryFn: () => getUpgradeQuote(user!.id!, selection!.planId, selection!.cycleId),
    enabled: upgrading && !!selection && !!user?.id,
    retry: false,
    staleTime: 0
  });
  const money = (minor: number) => new Intl.NumberFormat("en-NG", { style: "currency", currency: "NGN" }).format(minor / 100);
  const purchase = async () => {
    if (!selection || !user?.id || !user.email || (upgrading && !quote.isSuccess)) return;
    setBusy(true); setMessage(""); setFailed(false);
    try {
      const result = await (upgrading ? upgradeSubscription : purchaseSubscription)({ userId: user.id, email: user.email, subscriptionId: selection.planId, subscriptionCycleId: selection.cycleId });
      if (!result.checkoutLink || !result.transactionRef) throw new Error("The payment service did not return checkout details. Please contact support before retrying.");
      const url = new URL(result.checkoutLink);
      if (url.protocol !== "https:") throw new Error("The payment service returned an invalid checkout address.");
      const next = { reference: result.transactionRef, checkoutLink: url.href };
      setPayment(next); sessionStorage.setItem(storageKey, JSON.stringify(next)); setSelection(null);
      setMessage("Checkout is ready. Complete payment in the secure checkout, then select Verify payment.");
    } catch (error) { setFailed(true); setMessage(errorMessage(error)); }
    finally { setBusy(false); }
  };
  const verify = async () => {
    if (!payment) return;
    setBusy(true); setFailed(false);
    try {
      const result = await verifySubscriptionPayment(payment.reference);
      if (!result.subscription?.active) throw new Error("Payment has not been confirmed. Complete checkout and try verification again.");
      sessionStorage.removeItem(storageKey); setPayment(null);
      await current.refetch(); setMessage("Payment verified. Your subscription is active.");
    } catch (error) { setFailed(true); setMessage(errorMessage(error)); }
    finally { setBusy(false); }
  };
  const cancel = async () => {
    if (!user?.id) return;
    setBusy(true); setFailed(false); setMessage("");
    try {
      const result = await cancelSubscription(user.id);
      setConfirmCancellation(false);
      setMessage(result.message);
      await current.refetch();
    } catch (error) { setFailed(true); setMessage(errorMessage(error)); }
    finally { setBusy(false); }
  };
  const expires = current.data?.subscriptionEndDate ? new Date(current.data.subscriptionEndDate) : null;
  const expirationLabel = expires && Number.isFinite(expires.getTime()) ? expires.toLocaleDateString() : "Date unavailable";
  return <section>
    {!choosing && <div className="panel-head"><h2>Subscriptions</h2></div>}
    {/* During registration there is no account yet, so the current-plan query never runs and this
        block rendered as a "Current plan" heading with nothing underneath it. */}
    {!choosing && <div className="current-plan"><div><h3>Current plan</h3>
      {current.isLoading && <p role="status">Loading current subscription…</p>}
      {current.isError && <div role="alert"><p>We could not load your subscription.</p><button className="btn secondary" onClick={() => void current.refetch()}>Retry</button></div>}
      {current.isSuccess && (current.data ? <><p>{plans.data?.find(plan => plan.id === current.data?.subscriptionId)?.name || "Active subscription"}</p><p>Expires {expirationLabel}</p></> : <p>You do not have an active subscription. Choose a plan below.</p>)}
      {current.data?.status === "CANCELLED_AT_TERM_END" ? <p>Your subscription is cancelled. Access continues until {expirationLabel}.</p> : current.data && <button className="btn secondary" disabled={busy || !!payment} onClick={() => { setMessage(""); setFailed(false); setConfirmCancellation(true); }}>Cancel subscription</button>}
    </div></div>}
    {message && <p role={failed ? "alert" : "status"}>{message}</p>}
    {payment && <div className="panel"><h3>Complete your payment</h3><p>After checkout, return here to verify and activate your subscription.</p><div className="actions"><a className="btn" href={payment.checkoutLink} target="_blank" rel="noopener noreferrer">Open secure checkout</a><button className="btn secondary" disabled={busy} onClick={() => void verify()}>{busy ? "Verifying…" : "Verify payment"}</button></div></div>}
    <div className="panel-head"><h2>Available plans</h2></div>
    {plans.isLoading && <p role="status">Loading available plans…</p>}
    {plans.isError && <div role="alert" className="panel"><p>We could not load available plans.</p><button className="btn secondary" onClick={() => void plans.refetch()}>Retry</button></div>}
    {plans.isSuccess && plans.data.length === 0 && <p className="panel">No plans are available at the moment.</p>}
    <div className="plan-grid">{plans.data?.map(plan => <article className="plan" key={plan.id}><span className="eyebrow">{plan.subscriptionType}</span><h3>{plan.name}</h3><p>{plan.description}</p>
      {plan.subscriptionCycles.map(cycle => <div key={cycle.cycleId}><p><strong>₦{cycle.amount.toLocaleString()}</strong> / {cycle.subscriptionCycle.replace(/_/g, " ").toLowerCase()}</p><button className="btn" disabled={busy || !!payment || current.data?.status === "CANCELLED_AT_TERM_END" || (current.data?.subscriptionCycleId === cycle.cycleId) || !current.isSuccess || !user?.email} onClick={() => { setMessage(""); setSelection({ planId: plan.id, cycleId: cycle.cycleId, label: `${plan.name} — ${cycle.subscriptionCycle.toLowerCase()}` }); }}>{upgrading ? "Upgrade to this plan" : "Choose this plan"}</button></div>)}
    </article>)}</div>
    <Dialog open={!!selection} onClose={() => { if (!busy) setSelection(null); }}><DialogTitle>{upgrading ? "Review upgrade" : "Confirm subscription"}</DialogTitle><DialogContent><p>{selection?.label}</p>{upgrading && <>
      {quote.isFetching && <p role="status">Calculating your upgrade credit...</p>}
      {quote.isError && <div role="alert"><p>{errorMessage(quote.error)}</p><button className="btn secondary" onClick={() => void quote.refetch()}>Retry quote</button></div>}
      {quote.isSuccess && <><p>New plan: {money(quote.data.targetPlanAmount)}</p><p>Unused allowance credit: {money(quote.data.creditApplied)}</p><p>Fees: {money(quote.data.surcharge)}</p><p><strong>Total payable: {money(quote.data.totalPayable)}</strong></p><p>Your new plan starts when payment is verified. Your current plan stays available until then.</p></>}
    </>}<p>Continue to secure checkout. Review the final total, including any fees, before paying.</p>{failed && message && <p role="alert">{message}</p>}</DialogContent><DialogActions><button className="btn secondary" disabled={busy} onClick={() => setSelection(null)}>Cancel</button><button className="btn" disabled={busy || (upgrading && (!quote.isSuccess || quote.isFetching))} onClick={() => void purchase()}>{busy ? "Preparing checkout…" : "Continue to checkout"}</button></DialogActions></Dialog>
    <Dialog open={confirmCancellation} onClose={() => { if (!busy) setConfirmCancellation(false); }} aria-labelledby="cancel-subscription-title">
      <DialogTitle id="cancel-subscription-title">Cancel subscription?</DialogTitle>
      <DialogContent><p>If you have used any part of this plan, access continues until the last day of your paid term.</p><p>If the plan is unused and was purchased within the last seven days, access ends now and a full refund is requested for administrator processing. Otherwise, cancellation takes effect at the end of the term.</p>{failed && message && <p role="alert">{message}</p>}</DialogContent>
      <DialogActions><button className="btn secondary" disabled={busy} onClick={() => setConfirmCancellation(false)}>Keep subscription</button><button className="btn" disabled={busy} onClick={() => void cancel()}>{busy ? "Cancelling…" : "Confirm cancellation"}</button></DialogActions>
    </Dialog>
  </section>;
};
