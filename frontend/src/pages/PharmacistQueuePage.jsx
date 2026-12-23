import { useEffect, useState } from "react";
import { catalogApi, prescriptionApi, USE_MOCK } from "../api";
import ErrorBox from "../components/ErrorBox";
import TraceLabel from "../components/TraceLabel";
import ReviewCard from "../components/ReviewCard";
import "./StaffPages.css";

// UC-09 Review prescriptions: the queue of pending prescriptions, oldest first (PHA-1).
// Each one is a ReviewCard where the pharmacist approves (PHA-2) or rejects (PHA-3).
export default function PharmacistQueuePage({ onBack }) {
  const [queue, setQueue] = useState([]);
  const [drugs, setDrugs] = useState([]);
  const [info, setInfo] = useState("");
  const [trace, setTrace] = useState(null);
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(true);

  async function load() {
    try {
      const [pending, catalog] = await Promise.all([
        prescriptionApi.pendingPrescriptions(),
        catalogApi.searchDrugs("", ""),
      ]);
      setQueue(pending.data);
      setDrugs(catalog.data.filter((d) => d.classification !== "OTC")); // OTC drugs need no prescription
    } catch (e) {
      setError(e);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    load();
  }, []);

  function handleDone(message, newTrace) {
    setInfo(message);
    setTrace(newTrace);
    load();
  }

  return (
    <main className="staff">
      <header>
        <strong>Dawaa</strong>
        {USE_MOCK && <span className="badge">mock data</span>}
        <button className="link" onClick={onBack}>Back to menu</button>
      </header>

      <h2>Pending prescriptions</h2>
      {info && <p className="info">{info}</p>}
      <TraceLabel trace={trace} />
      <ErrorBox error={error} />
      {loading && <p>Loading...</p>}
      {!loading && !error && queue.length === 0 && <p>No prescriptions are waiting for review.</p>}
      {queue.map((p) => (
        <ReviewCard key={p.id} prescription={p} drugs={drugs} onDone={handleDone} />
      ))}
    </main>
  );
}