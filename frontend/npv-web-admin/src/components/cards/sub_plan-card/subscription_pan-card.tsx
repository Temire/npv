import React from "react";
import { SubscriptionPlan } from "../../../types";
import { NAIRA } from "../../../config";
interface SubscriptionCardProps {plan:SubscriptionPlan;setOpenDeleteModal:React.Dispatch<React.SetStateAction<SubscriptionPlan|null>>;setOpenEditModal:React.Dispatch<React.SetStateAction<SubscriptionPlan|null>>;}
export const SubscriptionCard = ({plan,setOpenDeleteModal,setOpenEditModal}:SubscriptionCardProps) => <article className="plan-card"><div className="plan-head"><span className="pill approved">{plan.subscriptionType}</span></div><h2>{plan.name}</h2><p>{plan.description}</p><strong>{NAIRA} {plan.amount?.toLocaleString()}</strong><small>{plan.subscriptionCycle?.replace(/_/g," ").toLowerCase()}</small><div className="plan-actions"><button className="btn secondary" onClick={()=>setOpenEditModal(plan)}>Edit plan</button><button className="btn ghost" onClick={()=>setOpenDeleteModal(plan)}>Delete</button></div></article>;
