// import React from "react";
import ReactDOM from "react-dom/client";
import "./index.css";
import "./template.css";
import App from "./App";
import { ThemeProvider } from "./themes";
import { BrowserRouter as Router } from "react-router-dom";
import { ReleaseRefresh } from "./utils/release-refresh";

ReactDOM.createRoot(document.getElementById("root")!).render(
  // <React.StrictMode>
    <Router>
      <ReleaseRefresh />
      <ThemeProvider>
        <App />
      </ThemeProvider>
    </Router>
  // </React.StrictMode>
);
