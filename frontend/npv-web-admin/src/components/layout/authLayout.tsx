import { Outlet } from "react-router-dom";
import logo from "../../assets/logo-colored.png";

export const AuthLayout = () => (
  <main className="npv-admin-auth-page">
    <section className="npv-admin-auth-card">
      <img className="npv-admin-auth-logo" src={logo} alt="Nigeria Property Vault" />
      <div className="npv-admin-auth-eyebrow">ADMINISTRATIVE ACCESS</div>
      <Outlet />
    </section>
  </main>
);
