import { useEffect, useState } from "react";
import { catalogApi, USE_MOCK } from "../api";
import ErrorBox from "../components/ErrorBox";
import TraceLabel from "../components/TraceLabel";
import "./CatalogPage.css";

// UC-03 Browse and search the catalog. Search by name and filter by category.
const TYPE_LABEL = {
  OTC: "Over the counter",
  PRESCRIPTION_ONLY: "Prescription needed",
  CONTROLLED: "Controlled",
};

export default function CatalogPage({ onBack }) {
  const [drugs, setDrugs] = useState([]);
  const [categories, setCategories] = useState([]); // for the dropdown, taken from the first full load
  const [name, setName] = useState("");
  const [category, setCategory] = useState("");
  const [trace, setTrace] = useState(null);
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(true);

  async function load(searchName, searchCategory) {
    setLoading(true);
    setError(null);
    try {
      const { data, trace } = await catalogApi.searchDrugs(searchName, searchCategory);
      setDrugs(data);
      setTrace(trace);
      if (!searchName && !searchCategory) {
        setCategories([...new Set(data.map((d) => d.category))].sort());
      }
    } catch (e) {
      setError(e); // an ApiError
    } finally {
      setLoading(false);
    }
  }

  // Runs once when the page opens: load the full list.
  useEffect(() => {
    load("", "");
  }, []);

  function handleSearch(event) {
    event.preventDefault();
    load(name, category);
  }

  function handleClear() {
    setName("");
    setCategory("");
    load("", "");
  }

  return (
    <main className="catalog">
      <header>
        <strong>Dawaa</strong>
        {USE_MOCK && <span className="badge">mock data</span>}
        <button className="link" onClick={onBack}>Back to menu</button>
      </header>

      <h2>Catalog</h2>
      <form className="search" onSubmit={handleSearch}>
        <input placeholder="Search by name" value={name} onChange={(e) => setName(e.target.value)} />
        <select value={category} onChange={(e) => setCategory(e.target.value)}>
          <option value="">All categories</option>
          {categories.map((c) => (
            <option key={c} value={c}>{c}</option>
          ))}
        </select>
        <button type="submit">Search</button>
        <button type="button" className="link" onClick={handleClear}>Clear</button>
      </form>

      <ErrorBox error={error} />
      <TraceLabel trace={trace} />
      {loading && <p>Loading...</p>}
      {!loading && !error && drugs.length === 0 && <p>No medicines match your search.</p>}

      {drugs.length > 0 && (
        <table>
          <thead>
            <tr><th>Name</th><th>Category</th><th>Price</th><th>Type</th><th>Availability</th></tr>
          </thead>
          <tbody>
            {drugs.map((drug) => (
              <tr key={drug.id}>
                <td>{drug.name}</td>
                <td>{drug.category}</td>
                <td>{drug.price.toFixed(2)}</td>
                <td>
                  <span className={"type " + drug.classification.toLowerCase()}>{TYPE_LABEL[drug.classification]}</span>
                  {drug.classification === "CONTROLLED" && (
                    <div className="note">Max {drug.maxQtyPer30Days} per 30 days</div>
                  )}
                </td>
                <td className={drug.stock > 0 ? "in-stock" : "out-of-stock"}>
                  {drug.stock > 0 ? "In stock" : "Out of stock"}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </main>
  );
}