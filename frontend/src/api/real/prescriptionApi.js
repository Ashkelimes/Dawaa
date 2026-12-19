// Real calls to the Prescription Service (through the Gateway). Customer role required.
import { request } from "./http";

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