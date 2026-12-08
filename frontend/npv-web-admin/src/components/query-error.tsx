export const QueryError = ({ onRetry }: { onRetry: () => void }) => (
  <div role="alert" className="query-error">
    <p>We could not load these records. Please try again.</p>
    <button type="button" className="btn secondary" onClick={onRetry}>Retry</button>
  </div>
);
