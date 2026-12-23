import TraceLabel from "./TraceLabel";

// Shows why an action was refused (CUS-5, NFR-12). Pass the ApiError, or null.
export default function ErrorBox({ error }) {
  if (!error) return null;
  return (
    <div className="error" role="alert">
      <strong>{error.reason}</strong> {error.message}
      <TraceLabel trace={error.trace} />
    </div>
  );
}