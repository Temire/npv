import { Tab } from "@mui/material";
import { useEffect, useState } from "react";
import { useLocation } from "react-router-dom";
import { PageTitle } from "../../../components";
import { NpvTabs } from "../../../components/tabs/npvTabs";
import { ChangePassword, Notifications, Profile, Subscriptions } from "./components";
const Settings = () => {
 const location = useLocation();
 const [view,setView] = useState("Profile");
 useEffect(() => { if(location.state?.view) setView(location.state.view); },[location.state]);
 return <section><PageTitle title="Settings" subtitle="Manage your account settings." /><NpvTabs value={view} handleChange={(_:unknown,value:string) => setView(value)} label="Settings">{[["Profile","Profile"],["ChangePassword","Change Password"],["Subscriptions","Subscriptions"],["Notifications","Notifications"]].map(([value,label]) => <Tab key={value} value={value} label={label} />)}</NpvTabs><div className="settings-panel">{view === "Profile" && <Profile />}{view === "ChangePassword" && <ChangePassword />}{view === "Subscriptions" && <Subscriptions />}{view === "Notifications" && <Notifications />}</div></section>;
};
export default Settings;
