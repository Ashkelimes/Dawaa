// Shows the X-Aspect-Trace header as labels (FR-17).
// An aspect can run more than once per request, so the position is the key, not the name.
// "RoleAuthorization: passed, Prescription: blocked" -> two coloured labels.
export default function TraceLabel({ trace }) {
  if (!trace) return null;
  return (
    <div className="trace">
      {trace.split(",").map((part, n) => {
        const [name, outcome = ""] = part.split(":").map((s) => s.trim());
        return (
          <span key={n} className={"trace-item " + outcome.toLowerCase()}>
            {name}: {outcome}
          </span>
        );
      })}
    </div>
  );
}