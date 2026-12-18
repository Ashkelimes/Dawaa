// THE ONLY FILE pages import from. It picks mock or real data.
// Every api module exports the same functions in real/ and mock/, so
// switching is just VITE_USE_MOCK in .env (default: mock).
import * as mockAuthApi from "./mock/mockAuthApi";
import * as realAuthApi from "./real/authApi";

export const USE_MOCK = import.meta.env.VITE_USE_MOCK !== "false";

export const authApi = USE_MOCK ? mockAuthApi : realAuthApi;
// Next steps add: catalogApi, prescriptionApi, orderApi, auditApi ...