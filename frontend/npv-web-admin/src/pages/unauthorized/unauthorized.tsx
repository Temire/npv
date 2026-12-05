import { useNavigate } from "react-router-dom";
import logo from "../../assets/logo-colored.png";
export const UnauthorizedPage = () => {
 const navigate=useNavigate();
 return <main className="npv-admin-template auth-body"><section className="auth-card"><img src={logo} alt="Nigeria Property Vault" /><div className="eyebrow">ACCESS RESTRICTED</div><h1>Not authorized</h1><p>You do not have permission to access this page. Please use an account with the required administrator role.</p><div className="plan-actions"><button className="btn primary" onClick={()=>navigate(-1)}>Go back</button><button className="btn secondary" onClick={()=>navigate("/")}>Go to dashboard</button></div></section></main>;
};
