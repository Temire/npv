import { useState } from "react";
import { Outlet, Link, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../../context";
import { navRoutes } from "../../utils/navigator.data";
import logo from "../../assets/logo-colored.png";
export const Dashboardlayout = () => {
  const [open, setOpen] = useState(false);
  const { pathname } = useLocation();
  const { logout } = useAuth();
  const navigate = useNavigate();
  const active = (path:string) => pathname === path || (path !== "/" && pathname.startsWith(path + "/")) || (path === "/user-management" && pathname.startsWith("/user/")) || (path === "/upload-management" && pathname.startsWith("/properties/"));
  const title = pathname.startsWith("/user/") ? "Manage User" : pathname.startsWith("/properties/") ? "Manage Property" : navRoutes.find(item => active(item.path))?.name || "Admin workspace";
  const icons = ["⌂","♙","▤","▧","♧","⚙","↪"];
  return <div className="npv-admin-template">
    {open && <button className="sidebar-scrim" aria-label="Close navigation" onClick={() => setOpen(false)} />}
    <aside className={`sidebar${open ? " open" : ""}`}>
      <Link className="brand" to="/"><img src={logo} alt="" /><span><b>Nigeria Property Vault</b><small>ADMIN</small></span></Link>
      <div className="nav-caption">WORKSPACE</div><nav aria-label="Workspace">{navRoutes.map((item,index) => item.name === "Logout" ? <button key={item.name} className="nav-link" onClick={() => {logout();navigate("/login");}}><i>{icons[index]}</i><span>{item.name}</span></button> : <Link key={item.name} className={`nav-link${active(item.path) ? " active" : ""}`} aria-current={active(item.path) ? "page" : undefined} to={item.path} onClick={() => setOpen(false)}><i>{icons[index]}</i><span>{item.name}</span></Link>)}</nav>
      <div className="side-bottom"><div className="side-note"><span>✦</span><b>Secure property records.</b><p>Manage users, documents and platform access from one place.</p></div><div className="profile"><div className="avatar">AD</div><div><b>Administrator</b><small>Admin account</small></div><span>···</span></div></div>
    </aside>
    <main className="main"><header className="topbar"><button className="menu" aria-label="Open navigation" aria-expanded={open} onClick={() => setOpen(!open)}>☰</button><div className="crumb">Admin workspace <b>/</b> {title}</div><div className="top-actions"><span className="date">{new Date().toLocaleDateString("en-GB",{day:"numeric",month:"long",year:"numeric"})}</span><div className="avatar">AD</div></div></header><div className="content"><Outlet /><footer>© {new Date().getFullYear()} Nigeria Property Vault <span>Administrative workspace</span></footer></div></main>
  </div>;
};
