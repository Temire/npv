import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { isAxiosError } from "axios";
import { Button, Dialog, DialogActions, DialogContent, DialogTitle, TextField } from "@mui/material";
import { decideRefund, getRefunds, raiseRefund, Refund } from "../../../services/subscriptions";

export const Refunds = () => {
  const [pending, setPending] = useState(true);
  const [page, setPage] = useState(0);
  const [decision, setDecision] = useState<{refund: Refund; action: "process" | "reject" | "sync"} | null>(null);
  const [creating, setCreating] = useState(false);
  const [subscriptionId, setSubscriptionId] = useState("");
  const [amount, setAmount] = useState("");
  const [note, setNote] = useState("");
  const [busy, setBusy] = useState(false);
  const [message, setMessage] = useState("");
  const [failed, setFailed] = useState(false);
  const refunds = useQuery({queryKey: ["refunds", pending, page], queryFn: () => getRefunds(page, pending)});
  // A refunds payload without a page of rows used to read .content.length and take the whole
  // subscriptions screen down with it, plans and cycles included. An unexpected shape here is
  // "no refunds to show", not a blank admin portal.
  const rows = Array.isArray(refunds.data?.content) ? refunds.data.content : [];
  const totalPages = typeof refunds.data?.totalPages === "number" ? refunds.data.totalPages : 0;
  const submit = async () => {
    setBusy(true); setMessage(""); setFailed(false);
    try {
      const result = creating
        ? await raiseRefund(Number(subscriptionId), amount === "" ? null : Math.round(Number(amount) * 100), note.trim())
        : await decideRefund(decision!.refund.id, decision!.action, note.trim());
      setMessage(`Refund ${result.id}: ${result.status.replace(/_/g, " ").toLowerCase()}.`);
      setCreating(false); setDecision(null); await refunds.refetch();
    } catch (error) {
      setFailed(true);
      setMessage(isAxiosError(error) ? error.response?.data?.responseMessage || error.response?.data?.message || "Refund request failed. Please retry." : "Refund request failed. Please retry.");
    } finally { setBusy(false); }
  };
  const valid = !creating || (Number.isSafeInteger(Number(subscriptionId)) && Number(subscriptionId) > 0 && note.trim().length > 0 && (amount === "" || (Number.isFinite(Number(amount)) && Number(amount) > 0)));
  const close = () => { if (!busy) { setCreating(false); setDecision(null); } };
  return <section className="mt-10" aria-label="Subscription refunds">
    <h2 className="text-xl font-semibold">Refunds</h2>
    <div className="flex flex-wrap gap-3 my-4">
      <Button onClick={() => {setPending(!pending); setPage(0);}}>{pending ? "View refund history" : "View pending refunds"}</Button>
      <Button onClick={() => {setCreating(true); setNote(""); setSubscriptionId(""); setAmount(""); setMessage("");}}>Raise approved refund</Button>
    </div>
    {message && <p role={failed ? "alert" : "status"}>{message}</p>}
    {refunds.isLoading && <p role="status">Loading refunds...</p>}
    {refunds.isError && <div role="alert">Could not load refunds. <Button onClick={() => void refunds.refetch()}>Retry refunds</Button></div>}
    {refunds.isSuccess && rows.length === 0 && <p>No {pending ? "pending " : ""}refunds.</p>}
    <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">{rows.map(refund => <article key={refund.id} className="border rounded-lg p-4 min-w-0 break-words">
      <h3>Refund #{refund.id} — {refund.userEmail}</h3>
      <p>Subscription #{refund.userSubscriptionId}</p>
      <p>{new Intl.NumberFormat("en-NG", {style: "currency", currency: refund.currency || "NGN"}).format(refund.amount / 100)} · {refund.status.replace(/_/g, " ")}</p>
      <p>{refund.reason}</p>{refund.adminNote && <p>{refund.adminNote}</p>}
      <div className="flex flex-wrap gap-2">{(refund.status === "PENDING_REVIEW" ? ["process", "reject"] as const : refund.status === "QUEUED" || refund.status === "FAILED" ? ["sync"] as const : []).map(action => <Button key={action} onClick={() => {setDecision({refund, action}); setNote(""); setMessage("");}}>{action === "process" ? "Process refund" : action === "reject" ? "Reject refund" : "Refresh provider status"}</Button>)}</div>
    </article>)}</div>
    {totalPages > 1 && <div className="flex gap-3 items-center my-4"><Button disabled={page === 0} onClick={() => setPage(page - 1)}>Previous refunds</Button><span>Page {page + 1} of {totalPages}</span><Button disabled={page + 1 >= totalPages} onClick={() => setPage(page + 1)}>Next refunds</Button></div>}
    <Dialog open={creating || !!decision} onClose={close} fullWidth maxWidth="sm">
      <DialogTitle>{creating ? "Raise an offline-approved refund" : decision?.action === "process" ? "Send refund to Paystack?" : decision?.action === "reject" ? "Reject this refund?" : "Refresh refund status"}</DialogTitle>
      <DialogContent>
        {creating ? <><p>Enter the customer subscription term ID and the reason approved offline. Leave the amount blank to request the full paid amount. This creates a request for review before processing.</p><TextField margin="normal" fullWidth label="Customer subscription ID" type="number" value={subscriptionId} onChange={e => setSubscriptionId(e.target.value)} /><TextField margin="normal" fullWidth label="Amount in NGN (blank for full refund)" type="number" value={amount} onChange={e => setAmount(e.target.value)} /></> : <p>Refund #{decision?.refund.id} for {decision?.refund.userEmail}. {decision?.action === "process" && "Confirming sends this refund to the payment provider."}</p>}
        <TextField margin="normal" fullWidth multiline label={creating ? "Offline approval reason" : "Administrator note"} value={note} onChange={e => setNote(e.target.value)} inputProps={{maxLength: 1000}} />
        {failed && message && <p role="alert">{message}</p>}
      </DialogContent>
      <DialogActions><Button disabled={busy} onClick={close}>Cancel</Button><Button disabled={busy || !valid} onClick={() => void submit()}>{busy ? "Submitting..." : creating ? "Create refund request" : "Confirm refund action"}</Button></DialogActions>
    </Dialog>
  </section>;
};
