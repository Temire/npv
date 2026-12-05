import logo from "../../assets/logo-colored.png";
export const ErrorPage = ({ notFound = false }: { notFound?: boolean }) => (
  <main className="npv-template auth-body">
    <header className="public-head"><a className="brand" href="/"><img src={logo} alt="" /><span>My Property Vault</span></a></header>
    <section className="success-card">
      <div className="success-mark warning-mark">!</div>
      <h1>{notFound ? "Page not found" : "Something went wrong"}</h1>
      <p className="muted">{notFound ? "This page may have moved or the address may be incorrect." : "We're sorry, but an unexpected error occurred."}</p>
      <div className="actions center">
        {!notFound && <button className="btn" onClick={() => window.location.reload()}>Try again</button>}
        <a className="btn secondary" href="/">Go home</a>
      </div>
    </section>
  </main>
);
