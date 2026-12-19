// Real calls to the two audit logs (Administrator role). The Gateway routes
// /audit/prescriptions to the Prescription Service and /audit/orders to the Order Service.
import { request } from "./http";

function query(from, to, action) {
  const params = new URLSearchParams();
  if (from) params.set("from", from); // yyyy-mm-dd
  if (to) params.set("to", to);
  if (action) params.set("action", action);
  const text = params.toString();
  return text ? "?" + text : "";
}

// Both logs are read, tagged with the service they came from, and merged newest first.
// -> { data: [ { actor, role, action, target, timestamp, service } ], trace }
export async function findAudit(from, to, action) {
  const [prescription, order] = await Promise.all([
    request("GET", "/audit/prescriptions" + query(from, to, action)),
    request("GET", "/audit/orders" + query(from, to, action)),
  ]);
  const records = [
    ...prescription.data.map((r) => ({ ...r, service: "Prescription Service" })),
    ...order.data.map((r) => ({ ...r, service: "Order Service" })),
  ].sort((a, b) => b.timestamp.localeCompare(a.timestamp));
  return { data: records, trace: prescription.trace };
}