// Shows the X-Aspect-Trace header as labels (FR-17).
// "RoleAuthorization: passed, Prescription: blocked" -> two coloured labels.
export default function TraceLabel({ trace }) {
  if (!trace) return null;
  return (
    <div className="trace">
      {trace.split(",").map((part) => {
        const [name, outcome = ""] = part.split(":").map((s) => s.trim());
        return (
          <span key={name} className={"trace-item " + outcome.toLowerCase()}>
            {name}: {outcome}
          </span>
        );
      })}
    </div>
  );
}