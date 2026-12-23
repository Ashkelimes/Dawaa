import { useState } from "react";
import { prescriptionApi } from "../api";
import ErrorBox from "./ErrorBox";

// One pending prescription with everything a pharmacist needs: image, approve form, reject form.
// "drugs" are the drugs a prescription can cover. onDone(message, trace) tells the page to reload the queue.
export default function ReviewCard({ prescription, drugs, onDone }) {
  const [image, setImage] = useState(null); // { url, type } once loaded
  const [selected, setSelected] = useState([]); // ids of the drugs the prescription covers
  const [validUntil, setValidUntil] = useState("");
  const [note, setNote] = useState("");
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  async function viewImage() {
    setError(null);
    try {
      const { data } = await prescriptionApi.prescriptionImage(prescription.id);
      setImage({ url: URL.createObjectURL(data), type: data.type });
    } catch (e) {
      setError(e);
    }
  }

  function toggleDrug(id) {
    setSelected(selected.includes(id) ? selected.filter((x) => x !== id) : [...selected, id]);
  }

  // Runs an approve or reject call. On success the card disappears when the page reloads the queue.
  async function review(call, message) {
    setBusy(true);
    setError(null);
    try {
      const { trace } = await call();
      onDone(message, trace);
    } catch (e) {
      setError(e);
      setBusy(false);
    }
  }

  return (
    <div className="review-card">
      <h3>{prescription.originalFileName}</h3>
      <p className="note">
        Customer {prescription.customerId}, uploaded {prescription.uploadedAt.replace("T", " ").slice(0, 16)}
      </p>

      {!image && <button className="link" onClick={viewImage}>View image</button>}
      {image && image.type.startsWith("image/") && <img src={image.url} alt="Uploaded prescription" />}
      {image && !image.type.startsWith("image/") && (
        <a href={image.url} target="_blank" rel="noreferrer">Open the file</a>
      )}

      <fieldset>
        <legend>Covered drugs</legend>
        {drugs.map((d) => (
          <label key={d.id} className="check">
            <input type="checkbox" checked={selected.includes(d.id)} onChange={() => toggleDrug(d.id)} />
            {d.name}
          </label>
        ))}
      </fieldset>
      <label>
        Valid until
        <input type="date" value={validUntil} onChange={(e) => setValidUntil(e.target.value)} />
      </label>
      <button
        disabled={busy}
        onClick={() =>
          review(
            () => prescriptionApi.approvePrescription(prescription.id, selected, validUntil),
            "Approved " + prescription.originalFileName
          )
        }
      >
        Approve
      </button>

      <label>
        Rejection note
        <input value={note} onChange={(e) => setNote(e.target.value)} placeholder="Explain the reason to the customer" />
      </label>
      <button
        className="danger"
        disabled={busy}
        onClick={() =>
          review(() => prescriptionApi.rejectPrescription(prescription.id, note), "Rejected " + prescription.originalFileName)
        }
      >
        Reject
      </button>

      <ErrorBox error={error} />
    </div>
  );
}