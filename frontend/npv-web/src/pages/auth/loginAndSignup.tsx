import { Link, Navigate } from "react-router-dom";
import { useAuth } from "../../context";
export const LoginAndSignup = () => {
 const {isLoggedIn}=useAuth();
 if(isLoggedIn) return <Navigate to="/dashboard" replace />;
 return <><span className="eyebrow">Get started</span><h2>Welcome to your vault</h2><p className="muted">Choose how you would like to continue.</p><div className="auth-choice"><Link className="choice" to="/login"><strong>Sign in</strong><span>Access your existing property vault.</span></Link><Link className="choice" to="/signup"><strong>Create an account</strong><span>Start organising your property records.</span></Link></div></>;
};
