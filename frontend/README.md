# Dawaa frontend (Member 4)

React 18 + Vite, plain JavaScript. Copy this folder to `frontend/` in the repo (branch `feature/member4-frontend-login`).

## Run
```
cd frontend
npm install
npm run dev        # http://localhost:5173
```
Default is **mock mode** (no backend needed). To use the real Gateway on port 8080: copy `.env.example` to `.env` and set `VITE_USE_MOCK=false`.

## Where each piece of code goes
```
frontend/
├── index.html              page shell, loads src/main.jsx
├── package.json            dependencies and npm scripts
├── vite.config.js          dev server (5173) + /api proxy to the Gateway (8080)
├── .env.example            VITE_USE_MOCK switch
└── src/
    ├── main.jsx            starts React (rarely touched)
    ├── App.jsx             holds the logged-in session, picks which page to show
    ├── styles.css          all styling
    ├── pages/              one file per screen (what the user sees)
    │   ├── LoginPage.jsx     login + register (UC-01, UC-02)
    │   └── HomePage.jsx      placeholder after login, lists the screens still to build
    ├── components/         small pieces reused by several pages
    │   ├── TraceLabel.jsx    shows X-Aspect-Trace as labels (FR-17)
    │   └── ErrorBox.jsx      shows a refusal reason + its trace (CUS-5, NFR-12)
    └── api/                everything that talks to the backend; pages never call fetch directly
        ├── index.js          pages import from here; picks mock or real
        ├── ApiError.js       the one error type (status, reason, message, trace)
        ├── real/             calls the Gateway
        │   ├── http.js         request() helper: token header, JSON, X-Aspect-Trace, errors
        │   └── authApi.js      /auth/register, /auth/login
        └── mock/             same functions, fake answers
            ├── mockData.js     the in-memory fake database
            └── mockAuthApi.js  fake login/register
```

## Adding a new feature (same recipe every time)
1. `api/real/xxxApi.js`: functions that call `request(...)` (paths from `contracts/api-contracts.md`).
2. `api/mock/mockXxxApi.js`: same function names and return shape `{ data, trace }`; read/write `mockData.js`; throw `ApiError` for refusals.
3. `api/index.js`: export `xxxApi = USE_MOCK ? mock : real`.
4. `pages/XxxPage.jsx`: call `xxxApi`, show `<ErrorBox>` on failure and `<TraceLabel>` after each action.
5. `App.jsx`: show the page.

## How it works (short)
- **State:** `useState` keeps values (form fields, the session) and re-draws the page when they change.
- **Events:** `onSubmit`/`onClick` run our functions; `async/await` waits for the API answer.
- **Errors:** every failed call throws `ApiError`; the page catches it and passes it to `ErrorBox`.
- **Token:** `App` calls `setToken()` after login; `http.js` then adds `Authorization: Bearer <token>` to every request.
- **Proxy:** the browser only talks to `/api` on its own port; Vite forwards to the Gateway, so no CORS setup is needed.

## What is confirmed and what is still open (checked against the repo, 18 Dec)
Confirmed in code (`feature/platform-security`, dawaa-common):
- Refusals are `{ "reason": "...", "message": "..." }` (GlobalExceptionHandler), e.g. 403 `FORBIDDEN`.
- `X-Aspect-Trace` looks like `RoleAuthorization: passed, ComplianceAudit: recorded, PerformanceMonitor: normal`. Outcomes: passed, blocked, recorded, failed, normal, slow.
- Audit record fields are `actor, role, action, target, timestamp` (matches the contract; Figure 9 in the PDF is outdated).

Still open (the owning service has no code yet):
- Login/register response shapes come from `contracts/api-contracts.md` only (User Service, Member 1).
- Gateway must run on port 8080 and route the contract paths (API Gateway, Member 1).
- Cart/order JSON is not in the contract (Order Service, Member 3).

Our own choices: mock demo accounts, session kept in memory (refresh = logout), Vite `/api` proxy.