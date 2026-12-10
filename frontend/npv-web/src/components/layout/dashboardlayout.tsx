import { Outlet, Link, useLocation, useNavigate } from "react-router-dom";
import { useAuth, useUser } from "../../context";
import { kycPathFor } from "../../pages/auth/complete-registration/kyc-path";
import { navRoutes } from "../../utils/navigator.data";
import logo from "../../assets/logo-colored.png";

export const Dashboardlayout = () => {
  const { user } = useUser();
  const { logout } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();
  const complete = user?.registrationStatus === "COMPLETED";
  const personal = user?.registrationStatus === "STEP_1";
  const setupPath = kycPathFor(user?.registrationStatus);
  const icons = ["▦", "▤", "⌕", "⚙", "?", "↗"];
  const initials = user?.fullName?.split(/\s+/).slice(0, 2).map(name => name[0]).join("") || "";
  const hour = new Date().getHours();
  return <div className="npv-template app-shell">
    <aside className="sidebar">
      <Link className="brand" to="/dashboard"><img src={logo} alt="My Property Vault" /><span>My Property Vault</span></Link>
      <nav className="main-nav" aria-label="Main navigation">
        {navRoutes.map((item, index) => item.name === "Logout"
          ? <button key={item.name} className="nav-item" onClick={() => { logout(); navigate("/login"); }}><span className="nav-icon">{icons[index]}</span><span>{item.name}</span></button>
          : <Link key={item.path} className={`nav-item${location.pathname === item.path || location.pathname.startsWith(item.path + "/") ? " active" : ""}`} aria-current={location.pathname === item.path || location.pathname.startsWith(item.path + "/") ? "page" : undefined} to={item.path}><span className="nav-icon">{icons[index]}</span><span>{item.name}</span></Link>)}
      </nav>
      {!complete && <div className="profile-progress"><div className="progress-ring">{personal ? "33" : "67"}%</div><div><strong>Profile setup</strong><small>{personal ? "Add your personal details" : "Add your address details"}</small><Link to={setupPath}>Continue setup</Link></div></div>}
      <div className={`sidebar-foot${complete ? " completed" : ""}`}>Secure property records, in one place.</div>
    </aside>
    <main className="workspace">
      <header className="topbar"><div className="mobile-brand">My Property Vault</div><div className="welcome"><div className="avatar">{initials}</div><strong>Good {hour < 12 ? "morning" : hour < 18 ? "afternoon" : "evening"}, {user?.fullName?.split(" ")[0]}</strong></div><div className="top-actions"><span className="date">{new Date().toLocaleDateString("en-GB", {weekday:"long", day:"numeric", month:"long"})}</span><Link className="icon-btn" aria-label="Notifications" to="/settings" state={{view:"Notifications"}}>♧</Link></div></header>
      <Outlet />
      <footer className="footer">© My Property Vault · Your property records, organised.</footer>
    </main>
  </div>;
};
