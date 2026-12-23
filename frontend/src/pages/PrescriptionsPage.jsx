import { useEffect, useState } from "react";
import { catalogApi, prescriptionApi, USE_MOCK } from "../api";
import ApiError from "../api/ApiError";
import ErrorBox from "../components/ErrorBox";
import TraceLabel from "../components/TraceLabel";
import "./PrescriptionsPage.css";

// UC-04 Upload a prescription (form) and UC-05 Track prescriptions (table) on one page.
// The same file rules as the server (FR-06) are checked here first for a quicker message;
// the server stays the real authority.
const ALLOWED_TYPES = ["image/jpeg", "image/png", "application/pdf"];
const MAX_SIZE = 5 * 1024 * 1024;

// The backend has no EXPIRED status: an APPROVED prescription past validUntil counts as expired.
function statusOf(p) {
  const today = new Date().toISOString().slice(0, 10);
  return p.status === "APPROVED" && p.validUntil < today ? "EXPIRED" : p.status;
}

export default function PrescriptionsPage({ onBack }) {
  const [prescriptions, setPrescriptions] = useState([]);
  const [drugNames, setDrugNames] = useState({}); // { drugId: name }, to show what an approval covers
  const [file, setFile] = useState(null);
  const [inputKey, setInputKey] = useState(0); // changing it empties the file input
  const [trace, setTrace] = useState(null);
  const [error, setError] = useState(null);
  const [info, setInfo] = useState("");
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);

  async function load() {
    try {
      const [mine, catalog] = await Promise.all([
        prescriptionApi.myPrescriptions(),
        catalogApi.searchDrugs("", ""),
      ]);
      setPrescriptions(mine.data);
      setDrugNames(Object.fromEntries(catalog.data.map((d) => [d.id, d.name])));
    } catch (e) {
      setError(e);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    load();
  }, []);

  async function handleUpload(event) {
    event.preventDefault();
    setError(null);
    setInfo("");
    setTrace(null);
    if (!file) return setError(new ApiError(0, "NO_FILE", "Choose a file first"));
    if (!ALLOWED_TYPES.includes(file.type)) {
      return setError(new ApiError(422, "INVALID_FILE", "Only JPG, PNG or PDF files are accepted"));
    }
    if (file.size > MAX_SIZE) return setError(new ApiError(422, "INVALID_FILE", "The file is larger than 5 MB"));

    setBusy(true);
    try {
      const result = await prescriptionApi.uploadPrescription(file);
      setTrace(result.trace);
      setInfo("Uploaded. A pharmacist will review it soon.");
      setFile(null);
      setInputKey(inputKey + 1);
      await load(); // refresh the table
    } catch (e) {
      setError(e);
    } finally {
      setBusy(false);
    }
  }

  function details(p, status) {
    const covers = p.coveredDrugIds.map((id) => drugNames[id] || "Drug " + id).join(", ");
    if (status === "APPROVED") return "Valid until " + p.validUntil + ". Covers: " + covers;
    if (status === "EXPIRED") return "Expired on " + p.validUntil + ". Covered: " + covers;
    if (status === "REJECTED") return p.reviewNote;
    return "Waiting for a pharmacist";
  }

  return (
    <main className="prescriptions">
      <header>
        <strong>Dawaa</strong>
        {USE_MOCK && <span className="badge">mock data</span>}
        <button className="link" onClick={onBack}>Back to menu</button>
      </header>

      <h2>Prescriptions</h2>
      <form className="upload" onSubmit={handleUpload}>
        <label>
          Upload a prescription (JPG, PNG or PDF, up to 5 MB)
          <input
            key={inputKey}
            type="file"
            accept=".jpg,.jpeg,.png,.pdf"
            onChange={(e) => setFile(e.target.files[0] || null)}
          />
        </label>
        <button type="submit" disabled={busy}>{busy ? "Uploading..." : "Upload"}</button>
      </form>

      <ErrorBox error={error} />
      {info && <p className="info">{info}</p>}
      <TraceLabel trace={trace} />

      <h3>My prescriptions</h3>
      {loading && <p>Loading...</p>}
      {!loading && prescriptions.length === 0 && <p>You have not uploaded any prescription yet.</p>}
      {prescriptions.length > 0 && (
        <table>
          <thead>
            <tr><th>File</th><th>Uploaded</th><th>Status</th><th>Details</th></tr>
          </thead>
          <tbody>
            {prescriptions.map((p) => {
              const status = statusOf(p);
              return (
                <tr key={p.id}>
                  <td>{p.originalFileName}</td>
                  <td>{p.uploadedAt.replace("T", " ").slice(0, 16)}</td>
                  <td><span className={"status " + status.toLowerCase()}>{status}</span></td>
                  <td>{details(p, status)}</td>
                </tr>
              );
            })}
          </tbody>
        </table>
      )}
    </main>
  );
}