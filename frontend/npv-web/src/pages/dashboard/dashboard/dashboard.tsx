import { useQuery } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import { getMySearchStatistics, fetchUsersProperties } from "../../../services";
import { useUser } from "../../../context";
import { kycPathFor } from "../../auth/complete-registration/kyc-path";
import { PageTitle } from "../../../components";

const Dashboard = () => {
  const { user } = useUser();
  const properties = useQuery({queryKey:["dashboardProperties", user?.id], queryFn:() => fetchUsersProperties({userId:user?.id,pageNumber:0,pageSize:3}),enabled:user?.id != null});
  const searches = useQuery({queryKey:["dashboardSearchActivity"],queryFn:getMySearchStatistics,enabled:!!user});
  const count = Array.isArray(searches.data) ? searches.data.reduce((sum:number,item:{searchCount?:number}) => sum + Number(item.searchCount ?? 0),0) : 0;
  const complete = user?.registrationStatus === "COMPLETED";
  const personal = user?.registrationStatus !== "STEP_1";
  const setupPath = kycPathFor(user?.registrationStatus);
  return <>
    <PageTitle title="Dashboard" subtitle="Your property vault at a glance." />
    <div className="stat-grid">
      <article className="stat-card"><span className="stat-icon">♙</span><small>My Profile</small><strong>{complete ? "Complete" : "Incomplete"}</strong><span className="stat-note">Profile setup</span></article>
      <article className="stat-card"><span className="stat-icon green">⌂</span><small>My Properties</small><strong>{properties.isLoading ? "…" : properties.isError ? "—" : properties.data?.totalElements ?? 0}</strong><span className="stat-note">Properties on your account</span>{properties.isError && <button onClick={() => void properties.refetch()}>Retry</button>}</article>
      <article className="stat-card"><span className="stat-icon violet">⌕</span><small>Vault Searches</small><strong>{searches.isLoading ? "…" : searches.isError ? "—" : count}</strong><span className="stat-note">Searches recorded for your account</span>{searches.isError && <button onClick={() => void searches.refetch()}>Retry</button>}</article>
    </div>
    <div className="content-grid"><section className="panel"><div className="panel-head"><h2>Quick actions</h2></div><div className="quick-actions"><Link to="/assets/add"><span>＋</span><b>Add a property</b><small>Submit property details and documents</small></Link><Link to="/data-portal"><span>⌕</span><b>Explore properties</b><small>Search approved property records</small></Link><Link to="/assets"><span>▤</span><b>View my assets</b><small>Manage your submitted properties</small></Link></div></section><section className="panel"><div className="panel-head"><h2>Profile checklist</h2><Link to={complete ? "/settings" : setupPath}>{complete ? "View profile" : "Complete profile"}</Link></div><div className="checklist"><p><i className="complete">✓</i> Account created</p><p><i className={personal ? "complete" : ""}>{personal ? "✓" : "2"}</i> Personal details added</p><p><i className={complete ? "complete" : ""}>{complete ? "✓" : "3"}</i> Address details</p></div></section></div>
  </>;
};
export default Dashboard;
