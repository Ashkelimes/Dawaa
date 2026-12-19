// Real calls to the Catalog Service (through the Gateway). GET /drugs is public.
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