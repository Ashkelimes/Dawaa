// One error type for every failed call, real or mock.
// Matches the refusal contract: { "reason": "NO_PRESCRIPTION | ...", "message": "..." }
export default class ApiError extends Error {
  constructor(status, reason, message, trace = null) {
    super(message);
    this.status = status; // HTTP status (0 = server not reachable)
    this.reason = reason; // machine code, e.g. NO_STOCK
    this.trace = trace;   // X-Aspect-Trace header of the refused response
  }
}