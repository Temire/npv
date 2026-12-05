import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { getSupportSettings, saveSupportSettings } from "../../../../services/account-settings";
export const SupportSettings = () => {
 const query = useQuery({ queryKey: ["supportSettings"], queryFn: getSupportSettings });
 const cache = useQueryClient();
 const [email, setEmail] = useState<string | null>(null);
 const [status, setStatus] = useState("");
 const mutation = useMutation({ mutationFn: saveSupportSettings,
  onSuccess: data => { cache.setQueryData(["supportSettings"], data); setEmail(null); setStatus("Support email saved."); },
  onError: () => setStatus("Could not save the support email. Please try again.") });
 return <><div className="panel-head"><h2>Support settings</h2></div>
 {query.isLoading && <p role="status">Loading support settings?</p>}
 {query.isError && <p role="alert">Could not load support settings. <button className="btn" onClick={() => query.refetch()}>Retry</button></p>}
 {query.data && <form onSubmit={event => { event.preventDefault(); setStatus(""); mutation.mutate((email ?? query.data.email).trim()); }}>
 <label className="field"><span>Support email</span><input type="email" required maxLength={255} value={email ?? query.data.email} onChange={event => setEmail(event.target.value)} disabled={mutation.isPending} /></label>
 <p>Customer support messages are delivered to this address.</p><button className="btn" disabled={mutation.isPending} type="submit">{mutation.isPending ? "Saving…" : "Save support email"}</button></form>}
 {status && <p role="status">{status}</p>}</>;
};
