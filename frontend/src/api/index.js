// THE ONLY FILE pages import from. It picks mock or real data.
// Every api module exports the same functions in real/ and mock/, so
// switching is just VITE_USE_MOCK in .env (default: mock).
import * as mockAuthApi from "./mock/mockAuthApi";
import * as realAuthApi from "./real/authApi";
import * as mockCatalogApi from "./mock/mockCatalogApi";
import * as realCatalogApi from "./real/catalogApi";

export const USE_MOCK = import.meta.env.VITE_USE_MOCK !== "false";

export const authApi = USE_MOCK ? mockAuthApi : realAuthApi;
export const catalogApi = USE_MOCK ? mockCatalogApi : realCatalogApi;
// Next steps add: prescriptionApi, orderApi, auditApi ...