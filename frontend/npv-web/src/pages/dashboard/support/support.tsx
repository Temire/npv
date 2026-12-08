import { useState } from "react";
import { useQuery } from "@tanstack/react-query";
import { getSupportSettings, sendSupportMessage } from "../../../services/account-settings";
import { Tab } from "@headlessui/react";
import { PageTitle } from "../../../components";
const Support = () => {
  const [message, setMessage] = useState("");
  const [sending, setSending] = useState(false);
  const settings = useQuery({ queryKey: ["supportSettings"], queryFn: getSupportSettings });
  const faq = [
    ["How do I reset my password?", "Use the Forgot Password link on the login page and follow the email verification steps."],
    ["Can I change my username?", "Review your account details from Settings. Some identity fields may be read-only."],
    ["How do I contact customer support?", "Use the Support tab to send a message, or find our email address in Contact Us."]
  ];
  return <>
    <PageTitle title="Help & support" subtitle="Find answers or get in touch with the support team." />
    <Tab.Group><Tab.List className="tabs">{["FAQ","Contact Us","Support"].map(label => <Tab key={label} className={({selected}) => selected ? "selected" : ""}>{label}</Tab>)}</Tab.List><Tab.Panels>
      <Tab.Panel className="panel"><div className="panel-head"><h2>Frequently asked questions</h2></div>{faq.map(([question,answer],index) => <details key={question} open={index === 0}><summary>{question}</summary><p>{answer}</p></details>)}</Tab.Panel>
      <Tab.Panel className="panel"><div className="panel-head"><h2>Contact information</h2></div><div className="contact-grid"><div><small>Email</small>{settings.data && <a href={`mailto:${settings.data.email}`}>{settings.data.email}</a>}{settings.isLoading && <p role="status">Loading contact details?</p>}{settings.isError && <p role="alert">Could not load contact details. <button onClick={() => settings.refetch()}>Retry</button></p>}</div></div></Tab.Panel>
      <Tab.Panel className="panel"><div className="panel-head"><h2>Send a support message</h2></div><form onSubmit={async event => {
 event.preventDefault(); if (sending) return;
 const form = event.currentTarget; const data = new FormData(form);
 setSending(true); setMessage("");
 try { await sendSupportMessage({ name: String(data.get("name")).trim(), email: String(data.get("email")).trim(), message: String(data.get("message")).trim() }); setMessage("Your message was sent to support."); form.reset(); }
 catch { setMessage("Your message could not be sent. Please try again or email support using Contact Us."); }
 finally { setSending(false); }
}}><label className="field"><span>Name</span><input name="name" maxLength={100} placeholder="Your name" required /></label><label className="field"><span>Email</span><input name="email" maxLength={255} type="email" placeholder="you@example.com" required /></label><label className="field"><span>Message</span><textarea name="message" maxLength={10000} placeholder="How can we help?" required /></label>{message && <p role="status">{message}</p>}<div className="actions end"><button className="btn" type="submit" disabled={sending}>{sending ? "Sending…" : "Send message"}</button></div></form></Tab.Panel>
    </Tab.Panels></Tab.Group>
  </>;
};
export default Support;
