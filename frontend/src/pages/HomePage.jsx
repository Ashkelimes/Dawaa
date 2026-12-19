import { USE_MOCK } from "../api";
import TraceLabel from "../components/TraceLabel";

// Menu shown after login. An item with a "page" is a button that opens that page;
// items without one are still to build. Each new screen: add its page name here.
const SCREENS = {
  CUSTOMER: [
    { label: "Catalog (UC-03)", page: "catalog" },
    { label: "Prescriptions: upload and track (UC-04, UC-05)", page: "prescriptions" },
    { label: "Cart (UC-06)" },
    { label: "Checkout (UC-07)" },
    { label: "My orders (UC-08)" },
  ],
  PHARMACIST: [{ label: "Pending prescriptions (UC-09)", page: "queue" }],
  ADMIN: [{ label: "Drugs and stock (UC-10)", page: "admin-drugs" }, { label: "Audit log (UC-11)" }],
};

export default function HomePage({ session, onLogout, onNavigate }) {
  return (
    <main className="home">
      <header>
        <div>
          <strong>Dawaa</strong>
          {USE_MOCK && <span className="badge">mock data</span>}
        </div>
        <div>
          {session.email} ({session.role})
          <button className="link" onClick={onLogout}>Log out</button>
        </div>
      </header>

      <h2>Logged in as {session.role.toLowerCase()}</h2>
      <p>Screens for this role (plain text = still to build):</p>
      <ul>
        {SCREENS[session.role].map((screen) => (
          <li key={screen.label}>
            {screen.page ? (
              <button className="link" onClick={() => onNavigate(screen.page)}>{screen.label}</button>
            ) : (
              screen.label
            )}
          </li>
        ))}
      </ul>
      <TraceLabel trace={session.trace} />
    </main>
  );
}