import * as React from "react";
import { Link, Navigate } from "react-router-dom";
import { useAuth } from "../../context";
import { DASHBOARD_URL, LOGIN_PAGE_URL, SIGNUP_PAGE_URL } from "../../utils/routes.url";
import logo from "../../assets/logo-colored.png";
import logoWhite from "../../assets/logo-white.png";
import heroImage from "../../assets/landing/hero-home.webp";
import poolHome from "../../assets/landing/pool-home.webp";
import investorsImage from "../../assets/landing/investors.webp";
import "./landing.css";

const SUPPORT_EMAIL = "support@nigeriapv.com";
const SUPPORT_PHONE = "+2349031378112";
const SUPPORT_PHONE_LABEL = "+234 903 137 8112";

const sections = [
  { id: "home", label: "Home" },
  { id: "about", label: "About" },
  { id: "features", label: "Features" },
  { id: "how-it-works", label: "How it works" },
  { id: "faq", label: "FAQs" },
  { id: "contact", label: "Contact" }
];

type IconName =
  | "arrow" | "house" | "file" | "lock" | "search" | "grid" | "map"
  | "check" | "shield" | "mail" | "phone" | "menu" | "close" | "up";

const iconPaths: Record<IconName, React.ReactNode> = {
  arrow: <path d="M4 12h15m-6-6 6 6-6 6" />,
  house: <path d="m3 10 9-7 9 7v10H3zM9 20v-7h6v7" />,
  file: <path d="M6 3h8l4 4v14H6zM14 3v5h4M9 12h6m-6 4h6" />,
  lock: <><rect x="5" y="10" width="14" height="11" rx="2" /><path d="M8 10V7a4 4 0 0 1 8 0v3m-4 5v2" /></>,
  search: <><circle cx="10.5" cy="10.5" r="6.5" /><path d="m16 16 5 5" /></>,
  grid: <><rect x="3" y="3" width="7" height="7" rx="1" /><rect x="14" y="3" width="7" height="7" rx="1" /><rect x="3" y="14" width="7" height="7" rx="1" /><rect x="14" y="14" width="7" height="7" rx="1" /></>,
  map: <><path d="M20 10c0 5-8 11-8 11S4 15 4 10a8 8 0 0 1 16 0Z" /><circle cx="12" cy="10" r="2.5" /></>,
  check: <><circle cx="12" cy="12" r="9" /><path d="m8 12 3 3 5-6" /></>,
  shield: <path d="m12 3 8 3v6c0 5-8 9-8 9s-8-4-8-9V6zM8 12l3 3 5-6" />,
  mail: <><rect x="3" y="5" width="18" height="14" rx="2" /><path d="m3 7 9 6 9-6" /></>,
  phone: <path d="M6 3 3 6c1 8 7 14 15 15l3-3-5-4-2 2c-3-1-5-3-6-6l2-2z" />,
  menu: <path d="M4 6h16M4 12h16M4 18h16" />,
  close: <path d="M6 6l12 12M18 6 6 18" />,
  up: <path d="M12 20V4m-6 6 6-6 6 6" />
};

const Icon = ({ name }: { name: IconName }) => (
  <svg viewBox="0 0 24 24" aria-hidden="true" focusable="false">{iconPaths[name]}</svg>
);

const features: { icon: IconName; title: string; text: string }[] = [
  { icon: "house", title: "My assets", text: "Keep property details, addresses and related information in one structured portfolio." },
  { icon: "lock", title: "Digital document vault", text: "Upload and organise survey plans, ownership documents and other supporting property records." },
  { icon: "search", title: "Property data portal", text: "Search approved property records through the NPV data portal before you transact." },
  { icon: "grid", title: "Portfolio dashboard", text: "See your property assets and their verification status at a glance from your account." },
  { icon: "map", title: "Property details", text: "Record location, land size and survey boundaries alongside the supporting documents." },
  { icon: "shield", title: "Certificate of submission", text: "Approved submissions receive a certificate that anyone can check online." }
];

const steps = [
  { title: "Create an account", text: "Register on NPV and complete your account setup." },
  { title: "Add your properties", text: "Enter the relevant information about each of your real estate assets." },
  { title: "Upload documents", text: "Attach the survey plan and proof of purchase to the right property." },
  { title: "Get verified", text: "We review your submission and issue a certificate once it is approved." }
];

const faqs = [
  { q: "What is Nigeria Property Vault?", a: "NPV is a digital platform for storing, organising and verifying information and documents related to your properties." },
  { q: "Can I manage more than one property?", a: "Yes. NPV is designed around a portfolio of property assets. Limits may depend on your subscription plan." },
  { q: "What documents can I keep in my vault?", a: "Relevant property documents such as survey plans, receipts, deeds of assignment and contracts of sale, subject to the supported file types and upload limits." },
  { q: "Does NPV replace official land registration?", a: "No. NPV helps you manage and verify property records. It is not a substitute for statutory land registration, title verification or legal advice." },
  { q: "How do I get started?", a: "Select Register, complete your account setup and begin adding your properties and supporting documents." }
];

const LegalDialog = ({ id, title, open, onClose, children }: {
  id: string; title: string; open: boolean; onClose: () => void; children: React.ReactNode;
}) => {
  const ref = React.useRef<HTMLDialogElement>(null);
  React.useEffect(() => {
    const dialog = ref.current;
    if (!dialog) return;
    if (open && !dialog.open) dialog.showModal();
    if (!open && dialog.open) dialog.close();
  }, [open]);
  return (
    <dialog ref={ref} className="lp-legal" aria-labelledby={`${id}-title`} onClose={onClose}>
      <h2 id={`${id}-title`}>{title}</h2>
      {children}
      <button type="button" className="lp-btn lp-btn-primary" onClick={onClose}>Close</button>
    </dialog>
  );
};

export const LandingPage = () => {
  const { isLoggedIn } = useAuth();
  const [menuOpen, setMenuOpen] = React.useState(false);
  const [active, setActive] = React.useState("home");
  const [legal, setLegal] = React.useState<"privacy" | "terms" | null>(null);

  React.useEffect(() => {
    if (typeof IntersectionObserver === "undefined") return;
    const observer = new IntersectionObserver(
      (entries) => entries.forEach((entry) => { if (entry.isIntersecting) setActive(entry.target.id); }),
      { rootMargin: "-45% 0px -50% 0px" }
    );
    sections.forEach(({ id }) => { const el = document.getElementById(id); if (el) observer.observe(el); });
    return () => observer.disconnect();
  }, []);

  if (isLoggedIn) return <Navigate to={DASHBOARD_URL} replace />;

  const navLinks = (onClick?: () => void) => sections.map(({ id, label }) => (
    <a key={id} href={`#${id}`} aria-current={active === id ? "location" : undefined} onClick={onClick}>{label}</a>
  ));

  return (
    <div className="npv-lp">
      <a className="lp-skip" href="#main">Skip to content</a>

      <header className="lp-header">
        <div className="lp-wrap lp-nav-wrap">
          <a className="lp-brand" href="#home" aria-label="My Property Vault home">
            <img src={logo} alt="" />
            <span className="lp-brand-text"><b>My Property Vault</b><small>Nigeria Property Vault</small></span>
          </a>
          <nav className="lp-nav-links" aria-label="Main navigation">{navLinks()}</nav>
          <div className="lp-nav-actions">
            <Link className="lp-btn lp-btn-outline" to={LOGIN_PAGE_URL}>Sign in</Link>
            <Link className="lp-btn lp-btn-primary" to={SIGNUP_PAGE_URL}>Register <Icon name="arrow" /></Link>
            <button type="button" className="lp-menu-toggle" aria-label={menuOpen ? "Close navigation" : "Open navigation"}
              aria-expanded={menuOpen} aria-controls="lp-mobile-nav" onClick={() => setMenuOpen((open) => !open)}>
              <Icon name={menuOpen ? "close" : "menu"} />
            </button>
          </div>
        </div>
        <nav id="lp-mobile-nav" className="lp-mobile-nav" aria-label="Mobile navigation" hidden={!menuOpen}>
          {navLinks(() => setMenuOpen(false))}
        </nav>
      </header>

      <main id="main">
        <section className="lp-hero" id="home">
          <div className="lp-wrap lp-hero-grid">
            <div className="lp-hero-copy">
              <p className="lp-eyebrow">Nigeria Property Vault</p>
              <h1>Your properties.<br />Your documents.<br /><em>Your peace of mind.</em></h1>
              <p>A smarter way to manage your real estate assets. Keep your property information and important documents organised in one digital vault, wherever life takes you.</p>
              <div className="lp-actions">
                <Link className="lp-btn lp-btn-primary" to={SIGNUP_PAGE_URL}>Create your vault <Icon name="arrow" /></Link>
                <a className="lp-btn lp-btn-outline" href="#how-it-works">See how it works</a>
              </div>
              <ul className="lp-hero-notes">
                <li><Icon name="check" /> Built for property owners</li>
                <li><Icon name="check" /> One organised portfolio</li>
              </ul>
            </div>
            <div className="lp-hero-art">
              <img className="lp-hero-photo" src={heroImage} alt="Contemporary residential property with landscaped grounds" width={1400} height={904} />
              <span className="lp-photo-caption">Property, made simpler.</span>
              <div className="lp-preview" role="img" aria-label="Illustrative preview of the property vault dashboard">
                <div className="lp-preview-head">
                  <span className="lp-preview-title"><img src={logo} alt="" /> My Property Vault</span>
                  <span className="lp-preview-label">Illustrative preview</span>
                </div>
                <div className="lp-preview-main">
                  <h3>Your property portfolio</h3>
                  <p>Everything important, together.</p>
                  <div className="lp-mini-grid">
                    <div className="lp-mini-stat"><Icon name="house" /><div><b>3</b><small>My assets</small></div></div>
                    <div className="lp-mini-stat"><Icon name="file" /><div><b>12</b><small>Documents</small></div></div>
                  </div>
                  <div className="lp-mini-doc"><Icon name="file" /> Survey plan <span>In vault</span></div>
                  <div className="lp-mini-doc"><Icon name="file" /> Certificate of Occupancy <span>In vault</span></div>
                </div>
              </div>
            </div>
          </div>
        </section>

        <div className="lp-strip">
          <div className="lp-wrap">
            <ul className="lp-strip-inner">
              <li><Icon name="house" /> Property portfolio management</li>
              <li><Icon name="lock" /> Digital document organisation</li>
              <li><Icon name="search" /> Property information discovery</li>
            </ul>
          </div>
        </div>

        <section className="lp-section" id="about" aria-labelledby="lp-about-title">
          <div className="lp-wrap lp-about-grid">
            <div className="lp-about-photo">
              <img src={poolHome} alt="Modern home with a pool and outdoor living area" loading="lazy" width={960} height={637} />
              <div className="lp-about-quote"><small>Our purpose</small><strong>A digital home for your physical assets.</strong></div>
            </div>
            <div className="lp-about-copy">
              <p className="lp-eyebrow">About us</p>
              <h2 id="lp-about-title">Property ownership deserves more clarity.</h2>
              <p>My Property Vault, also known as Nigeria Property Vault (NPV), is a digital platform that helps property owners store, organise and verify information about their real estate assets.</p>
              <p>From property details to important supporting documents, we bring the information that matters into a single, convenient workspace, so it is easier to stay organised throughout your property journey.</p>
              <div className="lp-purpose">
                <div><h3>Our mission</h3><p>Make managing property records simpler and more accessible.</p></div>
                <div><h3>Our vision</h3><p>A future where property information is easier to organise, verify and retrieve.</p></div>
              </div>
            </div>
          </div>
        </section>

        <section className="lp-section lp-feature-section" id="features" aria-labelledby="lp-features-title">
          <div className="lp-wrap">
            <div className="lp-section-top">
              <div><p className="lp-eyebrow">The platform</p><h2 id="lp-features-title">Everything in its<br />right place.</h2></div>
              <p>Purpose-built tools for organising your property portfolio, managing records and finding information when you need it.</p>
            </div>
            <div className="lp-features">
              {features.map((feature) => (
                <article className="lp-feature" key={feature.title}>
                  <div className="lp-icon-box"><Icon name={feature.icon} /></div>
                  <h3>{feature.title}</h3>
                  <p>{feature.text}</p>
                </article>
              ))}
            </div>
          </div>
        </section>

        <section className="lp-section lp-steps-section" id="how-it-works" aria-labelledby="lp-steps-title">
          <div className="lp-wrap">
            <div className="lp-section-top">
              <div><p className="lp-eyebrow">How it works</p><h2 id="lp-steps-title">Four steps to a<br />more organised portfolio.</h2></div>
              <p>Start with an account and build your vault as your property portfolio grows.</p>
            </div>
            <ol className="lp-steps">
              {steps.map((step, index) => (
                <li className="lp-step" key={step.title}>
                  <span className="lp-step-no" aria-hidden="true">{String(index + 1).padStart(2, "0")}</span>
                  <h3>{step.title}</h3>
                  <p>{step.text}</p>
                </li>
              ))}
            </ol>
            <div className="lp-steps-cta">
              <Link className="lp-btn lp-btn-primary" to={SIGNUP_PAGE_URL}>Get started with NPV <Icon name="arrow" /></Link>
            </div>
          </div>
        </section>

        <section className="lp-section" id="audience" aria-labelledby="lp-audience-title">
          <div className="lp-wrap">
            <p className="lp-eyebrow">Who it's for</p>
            <h2 id="lp-audience-title">For every property journey.</h2>
            <div className="lp-audience">
              <article className="lp-audience-card">
                <img src={poolHome} alt="" loading="lazy" />
                <div><h3>Property owners</h3><p>Keep your personal real estate records together, from your first property to a growing portfolio.</p></div>
              </article>
              <article className="lp-audience-card">
                <img src={investorsImage} alt="" loading="lazy" />
                <div><h3>Investors &amp; property professionals</h3><p>Check a property before you transact, and keep an organised view of records across your assets.</p></div>
              </article>
            </div>
          </div>
        </section>

        <section className="lp-trust" id="security" aria-labelledby="lp-trust-title">
          <div className="lp-wrap lp-trust-grid">
            <div>
              <p className="lp-eyebrow">Security &amp; trust</p>
              <h2 id="lp-trust-title">Your property information matters.</h2>
              <p>NPV is designed around responsible property record management, with an account-based workspace for your documents and asset information.</p>
            </div>
            <ul className="lp-trust-items">
              <li><Icon name="lock" /><div><h3>Personal workspace</h3><p>Manage the information associated with your registered account.</p></div></li>
              <li><Icon name="file" /><div><h3>Organised records</h3><p>Keep related documents together instead of scattered across devices and folders.</p></div></li>
              <li><Icon name="shield" /><div><h3>Responsible use</h3><p>NPV complements, rather than replaces, statutory property registration and professional due diligence.</p></div></li>
            </ul>
          </div>
        </section>

        <section className="lp-section" id="faq" aria-labelledby="lp-faq-title">
          <div className="lp-wrap lp-faq-grid">
            <div className="lp-faq-copy">
              <p className="lp-eyebrow">Questions, answered</p>
              <h2 id="lp-faq-title">Good to know.</h2>
              <p>Everything you need to know before beginning your property journey with NPV.</p>
              <a className="lp-text-link" href="#contact">Still have a question? Contact us <Icon name="arrow" /></a>
            </div>
            <div className="lp-faq-list">
              {faqs.map((faq, index) => (
                <details key={faq.q} open={index === 0}>
                  <summary>{faq.q}</summary>
                  <p>{faq.a}</p>
                </details>
              ))}
            </div>
          </div>
        </section>

        <section id="contact" className="lp-contact-section" aria-labelledby="lp-contact-title">
          <div className="lp-wrap lp-contact-panel">
            <div>
              <p className="lp-eyebrow">Contact us</p>
              <h2 id="lp-contact-title">We're here to help.</h2>
              <p>Have a question about My Property Vault?</p>
            </div>
            <div className="lp-contact-method"><Icon name="mail" /><div><span>Email support</span><a href={`mailto:${SUPPORT_EMAIL}`}>{SUPPORT_EMAIL}</a></div></div>
            <div className="lp-contact-method"><Icon name="phone" /><div><span>Call us</span><a href={`tel:${SUPPORT_PHONE}`}>{SUPPORT_PHONE_LABEL}</a></div></div>
          </div>
        </section>

        <section className="lp-cta" aria-labelledby="lp-cta-title">
          <div className="lp-wrap lp-cta-inner">
            <div>
              <h2 id="lp-cta-title">Give your property records a place to belong.</h2>
              <p>Start building your digital property portfolio with Nigeria Property Vault.</p>
            </div>
            <div className="lp-actions">
              <Link className="lp-btn lp-btn-light" to={SIGNUP_PAGE_URL}>Create an account <Icon name="arrow" /></Link>
              <Link className="lp-btn lp-btn-ghost" to={LOGIN_PAGE_URL}>Sign in</Link>
            </div>
          </div>
        </section>
      </main>

      <footer className="lp-footer">
        <div className="lp-wrap">
          <div className="lp-footer-grid">
            <div>
              <a className="lp-brand" href="#home" aria-label="My Property Vault home">
                <img src={logoWhite} alt="" />
                <span className="lp-brand-text"><b>My Property Vault</b><small>Nigeria Property Vault</small></span>
              </a>
              <p>One digital home for your property assets, information and supporting documents.</p>
            </div>
            <nav aria-labelledby="lp-footer-explore">
              <h3 id="lp-footer-explore">Explore</h3>
              <div className="lp-footer-links">
                <a href="#about">About us</a><a href="#features">Features</a>
                <a href="#how-it-works">How it works</a><a href="#audience">Who it's for</a>
              </div>
            </nav>
            <nav aria-labelledby="lp-footer-support">
              <h3 id="lp-footer-support">Support</h3>
              <div className="lp-footer-links">
                <a href="#faq">FAQs</a><a href="#contact">Contact us</a><a href="#security">Security &amp; trust</a>
              </div>
            </nav>
            <nav aria-labelledby="lp-footer-legal">
              <h3 id="lp-footer-legal">Legal &amp; account</h3>
              <div className="lp-footer-links">
                <button type="button" onClick={() => setLegal("privacy")}>Privacy policy</button>
                <button type="button" onClick={() => setLegal("terms")}>Terms of service</button>
                <Link to={LOGIN_PAGE_URL}>Sign in</Link><Link to={SIGNUP_PAGE_URL}>Register</Link>
              </div>
            </nav>
          </div>
          <div className="lp-footer-bottom">
            <span>© {new Date().getFullYear()} Nigeria Property Vault.</span>
            <a className="lp-back-top" href="#home">Back to top <Icon name="up" /></a>
          </div>
        </div>
      </footer>

      <LegalDialog id="lp-privacy" title="Privacy policy" open={legal === "privacy"} onClose={() => setLegal(null)}>
        <p>Our full privacy policy will be published here.</p>
        <p>For privacy enquiries, contact <a href={`mailto:${SUPPORT_EMAIL}`}>{SUPPORT_EMAIL}</a>.</p>
      </LegalDialog>
      <LegalDialog id="lp-terms" title="Terms of service" open={legal === "terms"} onClose={() => setLegal(null)}>
        <p>Our full terms of service will be published here.</p>
        <p>For questions about the terms, contact <a href={`mailto:${SUPPORT_EMAIL}`}>{SUPPORT_EMAIL}</a>.</p>
      </LegalDialog>
    </div>
  );
};
