import { useState } from "react";
import LoginPage from "./pages/LoginPage";
import HomePage from "./pages/HomePage";
import CatalogPage from "./pages/CatalogPage";
import PrescriptionsPage from "./pages/PrescriptionsPage";
import { setToken } from "./api/real/http";

// App only decides which page to show. No router library: two pieces of state
// (session = who is logged in, page = which screen) pick the page.
export default function App() {
  // session = { token, role, userId, email, trace } or null when logged out
  const [session, setSession] = useState(null);
  const [page, setPage] = useState("home"); // "home" | "catalog" | "prescriptions" (more pages are added here)

  function handleLogin(newSession) {
    setToken(newSession.token); // http.js now adds "Authorization: Bearer ..." to every call
    setSession(newSession);
  }

  function handleLogout() {
    setToken(null);
    setSession(null);
    setPage("home");
  }

  if (!session) return <LoginPage onLogin={handleLogin} />;
  if (page === "catalog") return <CatalogPage onBack={() => setPage("home")} />;
  if (page === "prescriptions") return <PrescriptionsPage onBack={() => setPage("home")} />;
  return <HomePage session={session} onLogout={handleLogout} onNavigate={setPage} />;
}