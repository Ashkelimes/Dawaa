// Real calls to the Catalog Service (through the Gateway). GET /drugs is public; changes need the ADMIN role.
import { request } from "./http";

// GET /drugs?name=...&category=...  (both optional)
// -> { data: [ { id, name, category, price, classification, maxQtyPer30Days, stock } ], trace }
export function searchDrugs(name, category) {
  const params = new URLSearchParams();
  if (name) params.set("name", name);
  if (category) params.set("category", category);
  const query = params.toString();
  return request("GET", "/drugs" + (query ? "?" + query : ""));
}

// ---- Administrator role ----
// drug = { name, category, price, classification, maxQtyPer30Days, stock }
// POST /drugs -> 201 with the saved drug. Refusal: 422 INVALID_INPUT
export function createDrug(drug) {
  return request("POST", "/drugs", drug);
}

// PUT /drugs/{id}. A null stock keeps the current stock.
export function updateDrug(id, drug) {
  return request("PUT", "/drugs/" + id, drug);
}

// PUT /drugs/{id}/stock  { quantity }. Negative -> 422 INVALID_INPUT
export function setStock(id, quantity) {
  return request("PUT", "/drugs/" + id + "/stock", { quantity });
}