# Dawaa frontend (Member 4)

React 18 + Vite, plain JavaScript. It covers all use cases UC-01 to UC-11 for the three roles (customer, pharmacist, administrator).

## Run
```
cd frontend
npm install
npm run dev        # http://localhost:5173
npm run build      # checks that the whole project compiles
```
Default is **mock mode**: no backend needed, data lives in memory and resets on a page refresh.
To use the real system, copy `.env.example` to `.env` and set `VITE_USE_MOCK=false`. The Vite dev server then forwards `/api/...` to the API Gateway on port 8080 (it removes the `/api` prefix), so the Gateway, Eureka, all services and MySQL must be running.

## Screens
| Screen | Role | Use cases | Page file |
|---|---|---|---|
| Login and register | all | UC-01, UC-02 | `pages/LoginPage.jsx` |
| Menu | all | | `pages/HomePage.jsx` |
| Catalog (search, filter, add to cart) | customer | UC-03, UC-06 | `pages/CatalogPage.jsx` |
| Prescriptions (upload and track) | customer | UC-04, UC-05 | `pages/PrescriptionsPage.jsx` |
| Cart and checkout | customer | UC-06, UC-07 | `pages/CartPage.jsx` |
| My orders | customer | UC-08 | `pages/OrdersPage.jsx` |
| Pending prescriptions (approve, reject) | pharmacist | UC-09 | `pages/PharmacistQueuePage.jsx` + `components/ReviewCard.jsx` |
| Drugs and stock | administrator | UC-10 | `pages/AdminDrugsPage.jsx` |
| Audit log | administrator | UC-11 | `pages/AuditPage.jsx` |

## Where each piece of code goes
```
frontend/
├── index.html              page shell, loads src/main.jsx
├── package.json            dependencies and npm scripts
├── vite.config.js          dev server (5173) + /api proxy to the Gateway (8080)
├── .env.example            VITE_USE_MOCK switch
└── src/
    ├── main.jsx            starts React (rarely touched)
    ├── App.jsx             keeps the session and the current page; shows the right page
    ├── styles.css          shared styles: colours, buttons, inputs, dropdowns, trace labels
    ├── pages/              one file per screen (what the user sees)
    │   ├── *.jsx             the screens listed above
    │   ├── CatalogPage.css, PrescriptionsPage.css   styles used by one page
    │   └── StaffPages.css    styles shared by the staff, cart, orders and audit pages
    ├── components/         small pieces reused by several pages
    │   ├── TraceLabel.jsx    shows X-Aspect-Trace as coloured labels (FR-17)
    │   ├── ErrorBox.jsx      shows a refusal reason, message and trace (NFR-12)
    │   └── ReviewCard.jsx    one pending prescription with approve and reject
    └── api/                everything that talks to the backend; pages never call fetch directly
        ├── index.js          pages import from here; picks mock or real
        ├── ApiError.js       the one error type (status, reason, message, trace)
        ├── real/             calls the Gateway
        │   ├── http.js         request() helper: token, JSON, file upload and download, trace, errors, expired session
        │   └── authApi.js, catalogApi.js, prescriptionApi.js, orderApi.js, auditApi.js
        └── mock/             same functions, fake answers that follow the real services' rules
            ├── mockData.js     the in-memory fake database (users, drugs, prescriptions, cart, orders, audit log)
            └── mockAuthApi.js, mockCatalogApi.js, mockPrescriptionApi.js, mockOrderApi.js, mockAuditApi.js
```

## Adding a new feature (same recipe every time)
1. `api/real/xxxApi.js`: functions that call `request(...)` (paths from `contracts/api-contracts.md`).
2. `api/mock/mockXxxApi.js`: same function names and return shape `{ data, trace }`; read and write `mockData.js`; throw `ApiError` for refusals.
3. `api/index.js`: export `xxxApi = USE_MOCK ? mock : real`.
4. `pages/XxxPage.jsx`: call `xxxApi`, show `<ErrorBox>` on failure and `<TraceLabel>` after each action.
5. `App.jsx`: show the page. `HomePage.jsx`: add a menu item with `page: "..."`.

## How it works (short)
- **State:** `useState` keeps values (form fields, the session) and redraws the page when they change. `useEffect` loads data when a page opens.
- **Errors:** every failed call throws `ApiError`; the page catches it and passes it to `ErrorBox`, which shows the reason, the message and the aspect trace of the refusal.
- **Token:** after login `App` calls `setToken()`; `http.js` then adds `Authorization: Bearer <token>` to every request.
- **Expired session:** tokens last 60 minutes. When a logged-in request gets 401, `http.js` calls the handler registered by `App`, which logs the user out and shows "Your session has expired" on the login page.
- **Proxy:** the browser only talks to `/api` on its own port; Vite forwards to the Gateway, so no CORS setup is needed and the `X-Aspect-Trace` header stays readable.
- **Files:** prescription uploads are sent as multipart form data (field name `file`). Prescription images are fetched with the token and shown from a temporary blob URL, because a plain image tag cannot send the token (NFR-04).

## Mock mode shortcuts (for demos and dry runs)
- Accounts: `customer@dawaa.com` / `customer123`, `pharmacist@dawaa.com` / `pharmacist123`, `admin@dawaa.com` / `admin123`.
- The seeded customer has a Tramadol order from 5 days ago (15 of 20 allowed): adding 6 more is refused with `LIMIT_REACHED`, adding 5 works.
- Concor's prescription is expired (`NO_PRESCRIPTION`); Xanax is out of stock.
- A delivery address containing `FAIL` simulates a failed payment.

## Real mode notes
- Staff accounts are seeded by the User Service: `pharmacist@dawaa.local` and `admin@dawaa.local`, with passwords from `DAWAA_PHARMACIST_PASSWORD` and `DAWAA_ADMIN_PASSWORD`. Customers register in the app (password of 8 or more characters).
- The Gateway routes `/audit/prescriptions` and `/audit/orders` separately; the audit page reads both and merges them.
- Internal endpoints (`/stock/*`, `/prescriptions/coverage`, `/orders/history/*`) are not routed by the Gateway, so the frontend never calls them.

## Status of the checks (20 Dec)
Confirmed against the code of the other members: refusal shape `{ reason, message }`, the trace header format and outcomes, the audit record fields, the Gateway routes, and the cart and order JSON.
Not yet run end to end: real mode against the full running system (login, upload and image viewing, trace labels, merged audit log). The test checklist in `docs/Dawaa_Test_Checklist.xlsx` covers this once all services are merged.

## Known limits
- The session lives in memory only, so a page refresh logs you out (on purpose: the token is not stored in the browser).
- Mock data resets on refresh.
- Desktop layout only.