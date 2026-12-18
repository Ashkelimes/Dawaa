import { USE_MOCK } from "../api";
import TraceLabel from "../components/TraceLabel";

// Placeholder shown after login. Each item here becomes a real page in the next steps.
const SCREENS = {
  CUSTOMER: ["Catalog (UC-03)", "Upload prescription (UC-04)", "My prescriptions (UC-05)", "Cart (UC-06)", "Checkout (UC-07)", "My orders (UC-08)"],
  PHARMACIST: ["Pending prescriptions (UC-09)"],
  ADMIN: ["Drugs and stock (UC-10)", "Audit log (UC-11)"],
};

export default function HomePage({ session, onLogout }) {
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
      <p>Screens still to build for this role:</p>
      <ul>
        {SCREENS[session.role].map((name) => (
          <li key={name}>{name}</li>
        ))}
      </ul>
      <TraceLabel trace={session.trace} />
    </main>
  );
}