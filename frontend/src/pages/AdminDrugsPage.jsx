import { useEffect, useState } from "react";
import { catalogApi, USE_MOCK } from "../api";
import ApiError from "../api/ApiError";
import ErrorBox from "../components/ErrorBox";
import TraceLabel from "../components/TraceLabel";
import "./StaffPages.css";

// UC-10 Manage drugs and stock: add and edit drugs (ADM-1), set stock (ADM-2).
const EMPTY = { name: "", category: "", price: "", classification: "OTC", maxQtyPer30Days: "", stock: "" };

export default function AdminDrugsPage({ onBack }) {
  const [drugs, setDrugs] = useState([]);
  const [form, setForm] = useState(EMPTY);
  const [editingId, setEditingId] = useState(null); // null = the form adds a new drug
  const [stockEdit, setStockEdit] = useState({}); // { drugId: text typed in the stock box }
  const [info, setInfo] = useState("");
  const [trace, setTrace] = useState(null);
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(true);

  async function load() {
    try {
      const { data } = await catalogApi.searchDrugs("", "");
      setDrugs(data);
    } catch (e) {
      setError(e);
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    load();
  }, []);

  function setField(field, value) {
    setForm({ ...form, [field]: value });
  }

  function startEdit(drug) {
    setEditingId(drug.id);
    setForm({ ...drug, maxQtyPer30Days: drug.maxQtyPer30Days ?? "", stock: "" });
    setInfo("");
    setError(null);
  }

  function cancelEdit() {
    setEditingId(null);
    setForm(EMPTY);
  }

  // Runs one admin call, then reloads the table. The server decides if the input is valid.
  async function run(call, message) {
    setError(null);
    setInfo("");
    setTrace(null); // a refusal shows its own trace in ErrorBox
    try {
      const { trace } = await call();
      setTrace(trace);
      setInfo(message);
      await load();
      return true;
    } catch (e) {
      setError(e);
      return false;
    }
  }

  async function handleSetStock(drug) {
    const typed = stockEdit[drug.id] ?? String(drug.stock);
    // An empty box must not count as 0: that would wipe the stock
    if (typed.trim() === "" || !Number.isInteger(Number(typed))) {
      setInfo("");
      setTrace(null);
      return setError(new ApiError(422, "INVALID_INPUT", "Stock must be a whole number"));
    }
    const ok = await run(() => catalogApi.setStock(drug.id, Number(typed)), "Stock updated");
    if (ok) setStockEdit((edits) => ({ ...edits, [drug.id]: undefined })); // show the server's value again
  }

  async function handleSubmit(event) {
    event.preventDefault();
    const drug = {
      name: form.name,
      category: form.category,
      price: Number(form.price),
      classification: form.classification,
      maxQtyPer30Days: form.maxQtyPer30Days === "" ? null : Number(form.maxQtyPer30Days),
      // when editing, a null stock keeps the current stock (stock is changed with the stock box)
      stock: editingId || form.stock === "" ? null : Number(form.stock),
    };
    const ok = editingId
      ? await run(() => catalogApi.updateDrug(editingId, drug), "Drug updated")
      : await run(() => catalogApi.createDrug(drug), "Drug added");
    if (ok) cancelEdit();
  }

  return (
    <main className="staff">
      <header>
        <strong>Dawaa</strong>
        {USE_MOCK && <span className="badge">mock data</span>}
        <button className="link" onClick={onBack}>Back to menu</button>
      </header>

      <h2>Drugs and stock</h2>
      <form className="drug-form" onSubmit={handleSubmit}>
        <h3>{editingId ? "Edit drug" : "Add a drug"}</h3>
        <label>Name<input value={form.name} onChange={(e) => setField("name", e.target.value)} required /></label>
        <label>Category<input value={form.category} onChange={(e) => setField("category", e.target.value)} required /></label>
        <label>Price<input type="number" step="0.01" min="0" value={form.price} onChange={(e) => setField("price", e.target.value)} required /></label>
        <label>
          Classification
          <select value={form.classification} onChange={(e) => setField("classification", e.target.value)}>
            <option value="OTC">OTC</option>
            <option value="PRESCRIPTION_ONLY">Prescription only</option>
            <option value="CONTROLLED">Controlled</option>
          </select>
        </label>
        {form.classification === "CONTROLLED" && (
          <label>Max quantity per 30 days<input type="number" min="1" value={form.maxQtyPer30Days} onChange={(e) => setField("maxQtyPer30Days", e.target.value)} /></label>
        )}
        {!editingId && (
          <label>Starting stock<input type="number" min="0" value={form.stock} onChange={(e) => setField("stock", e.target.value)} /></label>
        )}
        <div>
          <button type="submit">{editingId ? "Save changes" : "Add drug"}</button>
          {editingId && <button type="button" className="link" onClick={cancelEdit}>Cancel</button>}
        </div>
      </form>

      <ErrorBox error={error} />
      {info && <p className="info">{info}</p>}
      <TraceLabel trace={trace} />

      {loading && <p>Loading...</p>}
      {drugs.length > 0 && (
        <table>
          <thead>
            <tr><th>Name</th><th>Category</th><th>Price</th><th>Type</th><th>Max / 30 days</th><th>Stock</th><th></th></tr>
          </thead>
          <tbody>
            {drugs.map((d) => (
              <tr key={d.id}>
                <td>{d.name}</td>
                <td>{d.category}</td>
                <td>{d.price.toFixed(2)}</td>
                <td>{d.classification}</td>
                <td>{d.maxQtyPer30Days ?? "-"}</td>
                <td>
                  <input
                    className="stock-input"
                    type="number"
                    min="0"
                    value={stockEdit[d.id] ?? d.stock}
                    onChange={(e) => setStockEdit({ ...stockEdit, [d.id]: e.target.value })}
                  />
                  <button className="link" onClick={() => handleSetStock(d)}>Set</button>
                </td>
                <td><button className="link" onClick={() => startEdit(d)}>Edit</button></td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </main>
  );
}