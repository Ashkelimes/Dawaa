// Same function and return shape as real/auditApi.js, answered from mockData.js.
import { auditLog } from "./mockData";

const delay = (ms = 300) => new Promise((resolve) => setTimeout(resolve, ms));

// from / to = "yyyy-mm-dd" (inclusive), action = exact action name. All optional. Newest first.
export async function findAudit(from, to, action) {
  await delay();
  const records = auditLog
    .filter((r) => (!from || r.timestamp.slice(0, 10) >= from) && (!to || r.timestamp.slice(0, 10) <= to) && (!action || r.action === action))
    .sort((a, b) => b.timestamp.localeCompare(a.timestamp));
  return { data: records.map((r) => ({ ...r })), trace: "RoleAuthorization: passed" };
}