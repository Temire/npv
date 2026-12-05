import { useNavigate } from "react-router-dom";
import { Subscriptions } from "../dashboard/settings/components/subscriptions";
import { DASHBOARD_URL } from "../../utils/routes.url";

const ChoosePlan = () => {
  const navigate = useNavigate();
  return <section className="auth-form-page choose-plan-page"><div className="w-full"><h2>Choose a plan</h2><Subscriptions choosing /><button type="button" className="btn secondary" onClick={() => navigate(DASHBOARD_URL)}>Skip for now</button></div></section>;
};
export default ChoosePlan;
