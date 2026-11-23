import { Tab } from "@mui/material";
import React from "react";
import { useLocation } from "react-router-dom";
import { PageTitle } from "../../../components";
import { NpvTabs } from "../../../components/tabs/npvTabs";
import {
  ChangePassword,
  Notifications,
  Profile,
  Subscriptions,
} from "./components";

const Settings = () => {
  const location = useLocation();
  const [settingsView, setSettingsView] = React.useState("Profile");

  React.useEffect(() => {
    if (location.state && location.state.view) {
      setSettingsView(location.state.view);
    }
  }, [location.state]);

  const handleChange = (_event: React.SyntheticEvent, newValue: string) => {
    setSettingsView(newValue);
  };
  return (
    <section>
      <PageTitle title="Settings" subtitle="Manage your account settings" />

      <div className="my-12">
        <div>
          <NpvTabs
            value={settingsView}
            handleChange={handleChange}
            label={"Settings"}
          >
            <Tab value={"Profile"} label="Profile" />
            <Tab value={"ChangePassword"} label="Change Password" />
            <Tab value={"Subscriptions"} label="Subscriptions" />
            <Tab value={"Notifications"} label="Notifications" />
          </NpvTabs>
        </div>

        <div className="mt-6">
          {settingsView === "Profile" && (
            <section>
              <Profile />
            </section>
          )}
          {settingsView === "ChangePassword" && (
            <section>
              <ChangePassword />
            </section>
          )}
          {settingsView === "Subscriptions" && (
            <section>
              <Subscriptions />
            </section>
          )}
          {settingsView === "Notifications" && (
            <section>
              <Notifications />
            </section>
          )}
        </div>
      </div>
    </section>
  );
};

export default Settings;
