// Same functions and return shapes as real/catalogApi.js, answered from mockData.js.
// The checks copy DrugService in the Catalog Service, so mock mode refuses the same way.
import ApiError from "../ApiError";
import { drugs } from "./mockData";

const delay = (ms = 300) => new Promise((resolve) => setTimeout(resolve, ms));
const invalid = (message) => new ApiError(422, "INVALID_INPUT", message);

function find(id) {
  const drug = drugs.find((d) => d.id === id);
  if (!drug) throw new ApiError(404, "NOT_FOUND", "Drug " + id + " not found");
  return drug;
}

// Same rules as DrugService.validate. Returns the cleaned drug.
function validate(d) {
  if (!d.name || !d.name.trim()) throw invalid("Drug name is required");
  if (d.price === null || d.price === undefined || d.price < 0) throw invalid("Price must be zero or more");
  if (!d.classification) throw invalid("Classification is required (OTC, PRESCRIPTION_ONLY or CONTROLLED)");
  if (d.stock != null && d.stock < 0) throw invalid("Stock cannot be negative");
  if (d.classification === "CONTROLLED" && (!d.maxQtyPer30Days || d.maxQtyPer30Days <= 0)) {
    throw invalid("A controlled drug needs a maximum quantity per 30 days");
  }
  return { ...d, maxQtyPer30Days: d.classification === "CONTROLLED" ? d.maxQtyPer30Days : null, stock: d.stock ?? 0 };
}

// name = "contains" (ignore case), category = exact (ignore case), like the real service
export async function searchDrugs(name, category) {
  await delay();
  const result = drugs.filter(
    (d) =>
      (!name || d.name.toLowerCase().includes(name.toLowerCase())) &&
      (!category || d.category.toLowerCase() === category.toLowerCase())
  );
  return { data: result.map((d) => ({ ...d })), trace: null };
}

export async function createDrug(drug) {
  await delay();
  const saved = { ...validate(drug), id: Math.max(0, ...drugs.map((d) => d.id)) + 1 };
  drugs.push(saved);
  return { data: { ...saved }, trace: null };
}

export async function updateDrug(id, changes) {
  await delay();
  const drug = find(id);
  const clean = validate(changes);
  Object.assign(drug, clean, { id, stock: changes.stock != null ? clean.stock : drug.stock });
  return { data: { ...drug }, trace: null };
}

export async function setStock(id, quantity) {
  await delay();
  if (quantity < 0) throw invalid("Stock cannot be negative");
  const drug = find(id);
  drug.stock = quantity;
  return { data: { ...drug }, trace: null };
}