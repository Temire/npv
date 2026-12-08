import { ReactNode } from "react";
export const PageTitle = ({title, subtitle, children}:{title:string;subtitle?:string;children?:ReactNode}) => <div className="page-head"><div><div className="eyebrow">WORKSPACE</div><h1>{title}</h1>{subtitle && <p>{subtitle}</p>}</div>{children}</div>;
