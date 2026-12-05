import { Link } from "react-router-dom";
import { LOGIN_PAGE_URL, SIGNUP_PAGE_URL } from "../../utils/routes.url";
import logo from "../../assets/redesign/logo-colored.png";
import heroImage from "../../assets/redesign/hero-bg.png";

const features = [
  {
    number: "01",
    title: "Organise your records",
    description: "Keep property details and supporting documents together."
  },
  {
    number: "02",
    title: "Submit for verification",
    description: "Follow the submission steps and review updates in your account."
  },
  {
    number: "03",
    title: "Explore approved records",
    description: "Search properties available through the Data portal."
  }
];

export const LandingPage = () => (
  <div className="npv-public-site">
    <header className="npv-public-header">
      <Link className="npv-public-brand" to="/">
        <img src={logo} alt="" />
        <span>My Property Vault</span>
      </Link>
      <Link className="npv-public-signin" to={LOGIN_PAGE_URL}>Sign in</Link>
    </header>

    <main>
      <div className="npv-public-intro">
        <section className="npv-public-aside">
          <span className="npv-public-eyebrow">MY PROPERTY VAULT</span>
          <h1>Keep your property records secure, organised and accessible.</h1>
          <p>One place to manage your property documents and explore verified property records.</p>
          <div className="npv-public-illustration" aria-hidden="true">
            <span className="npv-public-building">⌂</span>
            <div><strong>Property records</strong><small>Securely organised in your vault</small></div>
          </div>
        </section>

        <section className="npv-public-card">
          <div className="npv-public-welcome">
            <span className="npv-public-eyebrow">WELCOME</span>
            <h2>Find clarity in your property records</h2>
            <p>A secure place to organise your property documents and discover verified records.</p>
          </div>
          <section className="npv-public-hero-grid">
            <div>
              <span className="npv-public-eyebrow">PROPERTY RECORDS, SIMPLIFIED</span>
              <h2>Make every property decision with <em>confidence.</em></h2>
              <p>Store your property documents, keep track of verification and explore approved property records with My Property Vault.</p>
              <div className="npv-public-actions">
                <Link className="npv-public-primary" to={SIGNUP_PAGE_URL}>Create your account</Link>
                <Link className="npv-public-secondary" to={LOGIN_PAGE_URL}>Sign in</Link>
              </div>
            </div>
            <div className="npv-public-hero-image">
              <img src={heroImage} alt="Property building" />
              <div className="npv-public-floating-note"><strong>Your property, protected.</strong><small>Documents in one organised vault</small></div>
            </div>
            <div className="npv-public-trust">
              <span>✓ Secure document vault</span>
              <span>✓ Verified property discovery</span>
              <span>✓ Clear submission tracking</span>
            </div>
          </section>
        </section>
      </div>

      <section className="npv-public-features" aria-label="How My Property Vault helps">
        {features.map((feature) => (
          <article key={feature.number}>
            <b>{feature.number}</b>
            <h3>{feature.title}</h3>
            <p>{feature.description}</p>
          </article>
        ))}
      </section>
    </main>
  </div>
);
