import { useState } from "react";
import { useQuery, useMutation, useQueryClient } from "@tanstack/react-query";
import { Switch } from "@mui/material";
import { getPreferences, savePreferences, Preferences } from "../../../../services/account-settings";
import { useAuth } from "../../../../context/auth-context";
const options: [keyof Preferences, string, string][] = [
 ["news", "News and updates", "News about property and updates."],
 ["research", "User research", "Participate in product research."],
 ["reminders", "Reminders", "Updates you might have missed."],
 ["propertyClicks", "Clicks on posted property", "Activity on your posted property."],
 ["activities", "More activities about you", "Reactions to your posted property."]
];
export const Notifications = () => {
 const { userEmail } = useAuth();
 const key = ["notificationPreferences", userEmail];
 const cache = useQueryClient();
 const [status, setStatus] = useState("");
 const query = useQuery({ queryKey: key, queryFn: getPreferences });
 const mutation = useMutation({ mutationFn: savePreferences,
  onSuccess: data => { cache.setQueryData(key, data); setStatus("Notification preferences saved."); },
  onError: () => setStatus("Could not save your preferences. Please try again.") });
 return <section className="panel"><div className="panel-head"><h2>Notification preferences</h2></div>
 {query.isLoading && <p role="status">Loading preferences?</p>}
 {query.isError && <p role="alert">Could not load preferences. <button className="btn" onClick={() => query.refetch()}>Retry</button></p>}
 {query.data && options.map(([key, title, description]) => <div className="preference" key={key}><div><b>{title}</b><small>{description}</small></div>
 <Switch checked={query.data[key]} disabled={mutation.isPending} inputProps={{ "aria-label": title }} onChange={(_, checked) => { setStatus(""); mutation.mutate({ ...query.data!, [key]: checked }); }} /></div>)}
 {status && <p role="status">{status}</p>}</section>;
};
