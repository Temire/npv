import React from "react";
import ReactDOM from "react-dom/client";
import "./index.css";
import "./template.css";
import App from "./App";
import { ErrorBoundary } from "./components/error-boundary";
import { ThemeProvider } from "./themes";
import { BrowserRouter as Router } from "react-router-dom";
import { ReleaseRefresh } from "./utils/release-refresh";
import { GlobalProvider } from "./providers";

ReactDOM.createRoot(document.getElementById("root")!).render(
  <React.StrictMode>
    <Router>
      <ReleaseRefresh />
      <ErrorBoundary><ThemeProvider>
        <GlobalProvider>
          <App />
        </GlobalProvider>
      </ThemeProvider></ErrorBoundary>
    </Router>
  </React.StrictMode>
);
