// THE ONLY FILE pages import from. It picks mock or real data.
// Every api module exports the same functions in real/ and mock/, so
// switching is just VITE_USE_MOCK in .env (default: mock).
import * as mockAuthApi from "./mock/mockAuthApi";
import * as realAuthApi from "./real/authApi";
import * as mockCatalogApi from "./mock/mockCatalogApi";
import * as realCatalogApi from "./real/catalogApi";

import * as mockPrescriptionApi from "./mock/mockPrescriptionApi";
import * as realPrescriptionApi from "./real/prescriptionApi";
import * as mockOrderApi from "./mock/mockOrderApi";
import * as realOrderApi from "./real/orderApi";
import * as mockAuditApi from "./mock/mockAuditApi";
import * as realAuditApi from "./real/auditApi";

export const USE_MOCK = import.meta.env.VITE_USE_MOCK !== "false";

export const authApi = USE_MOCK ? mockAuthApi : realAuthApi;
export const catalogApi = USE_MOCK ? mockCatalogApi : realCatalogApi;
export const prescriptionApi = USE_MOCK ? mockPrescriptionApi : realPrescriptionApi;
export const orderApi = USE_MOCK ? mockOrderApi : realOrderApi;
export const auditApi = USE_MOCK ? mockAuditApi : realAuditApi;