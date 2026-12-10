import { Link, Navigate } from "react-router-dom";
import { useAuth } from "../../context";
export const LoginAndSignup = () => {
 const {isLoggedIn}=useAuth();
 if(isLoggedIn) return <Navigate to="/dashboard" replace />;
 return <><h1>Welcome</h1><p className="auth-lede">Sign in or create an account.</p><div className="auth-choice"><Link className="choice" to="/login"><strong>Sign in</strong><span>I already have an account.</span></Link><Link className="choice" to="/signup"><strong>Register</strong><span>I am new here.</span></Link></div></>;
};
