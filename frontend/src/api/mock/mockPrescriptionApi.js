// Same functions and return shapes as real/prescriptionApi.js, answered from mockData.js.
// The server rules are repeated here so mock mode refuses the same way.
import ApiError from "../ApiError";
import { getToken } from "../real/http";
import { prescriptions, addAudit } from "./mockData";

const delay = (ms = 300) => new Promise((resolve) => setTimeout(resolve, ms));
const ALLOWED_TYPES = ["image/jpeg", "image/png", "application/pdf"];
const MAX_SIZE = 5 * 1024 * 1024;
const invalid = (message) => new ApiError(422, "INVALID_INPUT", message);

// The real server reads the customer id from the token; the mock token is "mock-token-<userId>".
const currentUserId = () => Number((getToken() || "").replace("mock-token-", ""));

function pendingOrFail(id) {
  const p = prescriptions.find((x) => x.id === id);
  if (!p) throw new ApiError(404, "NOT_FOUND", "Prescription " + id + " not found");
  if (p.status !== "PENDING") throw new ApiError(409, "ALREADY_REVIEWED", "This prescription was already reviewed");
  return p;
}

export async function uploadPrescription(file) {
  await delay();
  if (!ALLOWED_TYPES.includes(file.type)) {
    throw new ApiError(422, "INVALID_FILE", "Only JPG, PNG or PDF files are accepted");
  }
  if (file.size > MAX_SIZE) throw new ApiError(422, "INVALID_FILE", "The file is larger than 5 MB");
  const prescription = {
    id: prescriptions.length + 1,
    customerId: currentUserId(),
    originalFileName: file.name,
    contentType: file.type,
    uploadedAt: new Date().toISOString().slice(0, 19),
    status: "PENDING",
    reviewNote: null,
    validUntil: null,
    coveredDrugIds: [],
  };
  prescriptions.push(prescription);
  return { data: { ...prescription }, trace: null };
}

export async function myPrescriptions() {
  await delay();
  const mine = prescriptions
    .filter((p) => p.customerId === currentUserId())
    .sort((a, b) => b.uploadedAt.localeCompare(a.uploadedAt));
  return { data: mine.map((p) => ({ ...p })), trace: null };
}

export async function pendingPrescriptions() {
  await delay();
  const pending = prescriptions
    .filter((p) => p.status === "PENDING")
    .sort((a, b) => a.uploadedAt.localeCompare(b.uploadedAt)); // oldest first (PHA-1)
  return { data: pending.map((p) => ({ ...p })), trace: null };
}

export async function approvePrescription(id, drugIds, validUntil) {
  await delay();
  if (!drugIds || drugIds.length === 0) throw invalid("Choose at least one covered drug");
  if (!validUntil || validUntil < new Date().toISOString().slice(0, 10)) {
    throw invalid("The valid-until date must be today or later");
  }
  const p = pendingOrFail(id);
  Object.assign(p, { status: "APPROVED", coveredDrugIds: [...drugIds], validUntil });
  addAudit(currentUserId(), "PHARMACIST", "PRESCRIPTION_APPROVED", "Prescription " + id, "Prescription Service");
  return { data: { ...p }, trace: "RoleAuthorization: passed, ComplianceAudit: recorded" };
}

export async function rejectPrescription(id, note) {
  await delay();
  if (!note || !note.trim()) throw invalid("A rejection needs a note that explains the reason");
  const p = pendingOrFail(id);
  Object.assign(p, { status: "REJECTED", reviewNote: note });
  addAudit(currentUserId(), "PHARMACIST", "PRESCRIPTION_REJECTED", "Prescription " + id, "Prescription Service");
  return { data: { ...p }, trace: "RoleAuthorization: passed, ComplianceAudit: recorded" };
}

// The mock has no real image files: it returns a small drawn placeholder instead.
export async function prescriptionImage(id) {
  await delay(150);
  const svg =
    '<svg xmlns="http://www.w3.org/2000/svg" width="320" height="200"><rect width="320" height="200" fill="#fff" stroke="#999"/>' +
    '<text x="20" y="60" font-size="20">Sample prescription #' + id + "</text>" +
    '<text x="20" y="100" font-size="14">(mock image)</text></svg>';
  return { data: new Blob([svg], { type: "image/svg+xml" }), trace: null };
}