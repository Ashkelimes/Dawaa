import { useEffect, useState } from "react";
import { auditApi, USE_MOCK } from "../api";
import ErrorBox from "../components/ErrorBox";
import TraceLabel from "../components/TraceLabel";
import "./StaffPages.css";

// UC-11 View the compliance audit log (both services merged), filtered by date range and action.
const ACTIONS = ["PRESCRIPTION_APPROVED", "PRESCRIPTION_REJECTED", "DISPENSE"];

export default function AuditPage({ onBack }) {
  const [records, setRecords] = useState([]);
  const [from, setFrom] = useState("");
  const [to, setTo] = useState("");
  const [action, setAction] = useState("");
  const [trace, setTrace] = useState(null);
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(true);

  async function load(f, t, a) {
    setLoading(true);
    setError(null);
    setTrace(null);
    try {
      const result = await auditApi.findAudit(f, t, a);
      setRecords(result.data);
      setTrace(result.trace);
    } catch (e) {
      setError(e);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    load("", "", "");
  }, []);

  function handleSearch(event) {
    event.preventDefault();
    load(from, to, action);
  }

  function handleClear() {
    setFrom("");
    setTo("");
    setAction("");
    load("", "", "");
  }

  return (
    <main className="staff">
      <header>
        <strong>Dawaa</strong>
        {USE_MOCK && <span className="badge">mock data</span>}
        <button className="link" onClick={onBack}>Back to menu</button>
      </header>

      <h2>Compliance audit log</h2>
      <form className="filters" onSubmit={handleSearch}>
        <label>From<input type="date" value={from} onChange={(e) => setFrom(e.target.value)} /></label>
        <label>To<input type="date" value={to} onChange={(e) => setTo(e.target.value)} /></label>
        <label>
          Action
          <select value={action} onChange={(e) => setAction(e.target.value)}>
            <option value="">All actions</option>
            {ACTIONS.map((a) => (
              <option key={a} value={a}>{a}</option>
            ))}
          </select>
        </label>
        <button type="submit">Search</button>
        <button type="button" className="link" onClick={handleClear}>Clear</button>
      </form>

      <ErrorBox error={error} />
      <TraceLabel trace={trace} />
      {loading && <p>Loading...</p>}
      {!loading && !error && records.length === 0 && <p>No audit records match.</p>}
      {records.length > 0 && (
        <table>
          <thead>
            <tr><th>Time</th><th>Actor</th><th>Action</th><th>Target</th><th>Service</th></tr>
          </thead>
          <tbody>
            {records.map((r, n) => (
              <tr key={n}>
                <td>{r.timestamp.replace("T", " ").slice(0, 19)}</td>
                <td>{r.role} #{r.actor}</td>
                <td>{r.action}</td>
                <td>{r.target}</td>
                <td>{r.service}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </main>
  );
}