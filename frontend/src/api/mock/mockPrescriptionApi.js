// Same functions and return shapes as real/prescriptionApi.js, answered from mockData.js.
// The server rules (file type, 5 MB) are repeated here so mock mode refuses the same way.
import ApiError from "../ApiError";
import { getToken } from "../real/http";
import { prescriptions } from "./mockData";

const delay = (ms = 300) => new Promise((resolve) => setTimeout(resolve, ms));
const ALLOWED_TYPES = ["image/jpeg", "image/png", "application/pdf"];
const MAX_SIZE = 5 * 1024 * 1024;

// The real server reads the customer id from the token; the mock token is "mock-token-<userId>".
const currentUserId = () => Number((getToken() || "").replace("mock-token-", ""));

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