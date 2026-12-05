import { Link, useNavigate, useLocation } from "react-router-dom";
import { navRoutes } from "../../../../utils/navigator.data";
import { LOGIN_PAGE_URL } from "../../../../utils/routes.url";
import toast from "react-hot-toast";
import { useAuth } from "../../../../context";
import logo from "../../../../assets/logo-colored.png";

export const Sidebar = ({ closeSidebar }: { closeSidebar: () => void }) => {
  const navigate = useNavigate();
  const { pathname } = useLocation();
  const { logout } = useAuth();
  const active = (path: string) => pathname === path || (path !== "/" && pathname.startsWith(path + "/")) || (path === "/user-management" && pathname.startsWith("/user/")) || (path === "/upload-management" && pathname.startsWith("/properties/"));
  return <div className="npv-admin-sidebar">
    <Link to="/" className="npv-admin-brand"><img src={logo} alt="" /><span><b>Nigeria Property Vault</b><small>ADMIN</small></span></Link>
    <div className="npv-nav-caption">WORKSPACE</div>
    <nav aria-label="Workspace"><ul>{navRoutes.map(item => {
      const Icon = item.icon;
      return <li key={item.name}><Link className="npv-nav-link" to={item.path} aria-current={active(item.path) ? "page" : undefined} onClick={() => { closeSidebar(); if(item.name === "Logout") { logout(); navigate(LOGIN_PAGE_URL); toast("Logged out successfully!"); } }}><div><Icon /><span>{item.name}</span></div></Link></li>;
    })}</ul></nav>
    <div className="npv-side-bottom"><div className="npv-side-note"><span>?</span><b>Secure property records.</b><p>Manage users, documents and platform access from one place.</p></div><div className="npv-side-profile"><div>AD</div><span><b>Administrator</b><small>Admin account</small></span></div></div>
  </div>;
};
