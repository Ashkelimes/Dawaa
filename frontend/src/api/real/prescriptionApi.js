// Real calls to the Prescription Service (through the Gateway).
import { request } from "./http";

// ---- Customer role ----
// POST /prescriptions  multipart, field name "file" (JPG, PNG or PDF, max 5 MB)
// -> { data: Prescription (status PENDING), trace }.  Refusal: 422 INVALID_FILE
export function uploadPrescription(file) {
  const form = new FormData();
  form.append("file", file); // "file" must match @RequestParam("file") in PrescriptionController
  return request("POST", "/prescriptions", form);
}

// GET /prescriptions/mine -> { data: [Prescription], trace }, newest first.
// The customer is identified by the token (Gateway adds X-User-Id), so no id is sent.
export function myPrescriptions() {
  return request("GET", "/prescriptions/mine");
}

// ---- Pharmacist role ----
// GET /prescriptions/pending -> oldest first
export function pendingPrescriptions() {
  return request("GET", "/prescriptions/pending");
}

// POST /prescriptions/{id}/approve  { drugIds: [3, 4], validUntil: "2027-06-30" }
// Refusals: 422 INVALID_INPUT, 409 ALREADY_REVIEWED
export function approvePrescription(id, drugIds, validUntil) {
  return request("POST", "/prescriptions/" + id + "/approve", { drugIds, validUntil });
}

// POST /prescriptions/{id}/reject  { note }.  A note is required (422 INVALID_INPUT)
export function rejectPrescription(id, note) {
  return request("POST", "/prescriptions/" + id + "/reject", { note });
}

// GET /prescriptions/{id}/image -> { data: Blob, trace }. Only the owner or a pharmacist (NFR-04).
// It is fetched with the token and shown from a blob URL: a plain <img src> cannot send the token.
export function prescriptionImage(id) {
  return request("GET", "/prescriptions/" + id + "/image", undefined, true);
}