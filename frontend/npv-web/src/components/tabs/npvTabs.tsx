import { Tabs } from "@mui/material";
import { ReactNode, SyntheticEvent } from "react";
export const NpvTabs = ({value,handleChange,label,children,centered}:{value:string|null;handleChange:(event:SyntheticEvent,value:string) => void;label:string;children:ReactNode;centered?:boolean}) => <Tabs className="template-tabs" value={value} onChange={handleChange} aria-label={label} centered={centered} variant="scrollable" scrollButtons="auto">{children}</Tabs>;
