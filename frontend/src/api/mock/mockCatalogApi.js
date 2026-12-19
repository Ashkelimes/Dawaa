// Same function and return shape as real/catalogApi.js, answered from mockData.js.
// Filtering copies the Catalog Service: name = "contains" (ignore case), category = exact (ignore case).
import { drugs } from "./mockData";

const delay = (ms = 300) => new Promise((resolve) => setTimeout(resolve, ms));

export async function searchDrugs(name, category) {
  await delay();
  const result = drugs.filter(
    (d) =>
      (!name || d.name.toLowerCase().includes(name.toLowerCase())) &&
      (!category || d.category.toLowerCase() === category.toLowerCase())
  );
  return { data: result.map((d) => ({ ...d })), trace: null };
}