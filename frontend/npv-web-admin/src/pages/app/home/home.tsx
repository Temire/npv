import { useQuery } from "@tanstack/react-query";
import { Link } from "react-router-dom";
import { getAllProperties, getAllUsers, getApprovedProperties } from "../../../services";
export const Home = () => {
  const users = useQuery({queryKey:["dashboardUsers"],queryFn:() => getAllUsers({pageNumber:"0",pageSize:"1"})});
  const properties = useQuery({queryKey:["dashboardProperties"],queryFn:() => getAllProperties({pageNumber:"0",pageSize:"1"})});
  const approved = useQuery({queryKey:["approvedProperties"],queryFn:getApprovedProperties});
  const stats = [{title:"Total Users",note:"Registered accounts",icon:"♙",query:users},{title:"Total Properties",note:"Uploaded property records",icon:"▤",query:properties},{title:"Approved Properties",note:"Approved property records",icon:"✓",query:approved}];
  const links = [{title:"User Management",text:"View and manage user accounts",path:"/user-management",icon:"♙"},{title:"Document Management",text:"Review uploaded properties",path:"/upload-management",icon:"▤"},{title:"Subscriptions",text:"Manage subscription plans",path:"/subscriptions",icon:"▧"},{title:"Role Management",text:"Manage administrator access",path:"/admin/roles",icon:"♧"}];
  return <>
    <div className="page-head"><div><div className="eyebrow">OVERVIEW</div><h1>Dashboard</h1><p>A clear view of users and property records across Nigeria Property Vault.</p></div></div>
    <div className="stat-grid">{stats.map(({title,note,icon,query}) => <article key={title} className="stat"><div>{title}<span>{icon}</span></div><strong>{query.isLoading ? "…" : query.isError ? "—" : (query.data?.totalElements ?? 0).toLocaleString()}</strong><small>{note}</small>{query.isError && <button className="text-link" onClick={() => void query.refetch()}>Retry</button>}</article>)}</div>
    <section className="panel"><div className="panel-head"><h2>Quick access</h2><span className="subtle">Choose a workspace</span></div><div className="quick-grid">{links.map(item => <Link key={item.path} className="quick-card" to={item.path}><span>{item.icon}</span><b>{item.title}</b><small>{item.text}</small><em>Open →</em></Link>)}</div></section>
    <div className="callout"><b>Operational note</b><p>Dashboard totals show registered accounts, uploaded property records and approved property records from the live platform.</p></div>
  </>;
};
