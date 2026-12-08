import { Link } from "react-router-dom";
import { MY_ASSETS_URL, DASHBOARD_URL } from "../../../../../utils/routes.url";

export const UploadComplete = () => (
  <div className="success-card" role="status">
    <div className="success-mark" aria-hidden="true">✓</div>
    <h2>Submission complete</h2>
    <p>Your property details and supporting files have been submitted. You can follow the review status from My Assets.</p>
    <div className="actions center flex-wrap">
      <Link className="btn primary" to={MY_ASSETS_URL}>View My Assets</Link>
      <Link className="btn secondary" to={DASHBOARD_URL}>Go to Dashboard</Link>
    </div>
  </div>
);
