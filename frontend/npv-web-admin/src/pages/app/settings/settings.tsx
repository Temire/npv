
import { useState } from "react";
import { PageTitle } from "../../../components";
import { ChangePassword, Profile } from "./components";
import { SupportSettings } from "./components/support-settings";
import { useAuth } from "../../../context/auth-context";
export const Settings = () => {
 const { roles } = useAuth();
 const canConfigureSupport = roles.includes("SUPER_ADMIN");
 const [view,setView]=useState("Profile");
 return <section><PageTitle title="Settings" subtitle="Manage your administrator account settings." /><div className="settings-layout"><nav className="settings-nav" aria-label="Account settings">{["Profile","Change Password", ...(canConfigureSupport ? ["Support settings"] : [])].map(label=><button key={label} className={view===label ? "chosen" : ""} onClick={()=>setView(label)}>{label}</button>)}</nav><section className="panel">{view==="Profile" ? <Profile /> : view === "Support settings" && canConfigureSupport ? <SupportSettings /> : <ChangePassword />}</section></div></section>;
};
