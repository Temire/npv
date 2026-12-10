import { Link, Outlet, useLocation } from "react-router-dom";
import logo from "../../assets/logo-colored.png";
import { HOME_PAGE_URL, LOGIN_PAGE_URL, SIGNUP_PAGE_URL } from "../../utils/routes.url";

// Auth pages show only the form; the product and promotional content lives on the landing page.
export const AuthLayout = () => {
  const { pathname } = useLocation();
  const onLogin = pathname === LOGIN_PAGE_URL;
  return (
    <main className="npv-template auth-body">
      <header className="public-head">
        <Link className="brand" to={HOME_PAGE_URL}><img src={logo} alt="" /><span>My Property Vault</span></Link>
        {onLogin
          ? <Link className="quiet-link" to={SIGNUP_PAGE_URL}>Register</Link>
          : <Link className="quiet-link" to={LOGIN_PAGE_URL}>Sign in</Link>}
      </header>
      <div className="auth-wrap auth-wrap-single"><section className="auth-card"><Outlet /></section></div>
    </main>
  );
};
