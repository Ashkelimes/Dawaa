import { useEffect, useState } from "react";
import LoginPage from "./pages/LoginPage";
import HomePage from "./pages/HomePage";
import CatalogPage from "./pages/CatalogPage";
import PrescriptionsPage from "./pages/PrescriptionsPage";
import PharmacistQueuePage from "./pages/PharmacistQueuePage";
import AdminDrugsPage from "./pages/AdminDrugsPage";
import CartPage from "./pages/CartPage";
import OrdersPage from "./pages/OrdersPage";
import AuditPage from "./pages/AuditPage";
import { setToken, setUnauthorizedHandler } from "./api/real/http";

// App only decides which page to show. No router library: two pieces of state
// (session = who is logged in, page = which screen) pick the page.
export default function App() {
  // session = { token, role, userId, email, trace } or null when logged out
  const [session, setSession] = useState(null);
  const [page, setPage] = useState("home"); // "home" | "catalog" | "prescriptions" | "queue" | "admin-drugs" | "cart" | "orders" | "audit" (more pages are added here)

  const [notice, setNotice] = useState(""); // message shown on the login page, e.g. after a session expired

  // http.js calls this when the server answers 401 to a logged-in request (token expired after 60 minutes).
  useEffect(() => {
    setUnauthorizedHandler(() => {
      setToken(null);
      setSession(null);
      setPage("home");
      setNotice("Your session has expired. Please log in again.");
    });
  }, []);

  function handleLogin(newSession) {
    setToken(newSession.token); // http.js now adds "Authorization: Bearer ..." to every call
    setSession(newSession);
    setNotice("");
  }

  function handleLogout() {
    setToken(null);
    setSession(null);
    setPage("home");
  }

  if (!session) return <LoginPage onLogin={handleLogin} notice={notice} />;
  if (page === "catalog") return <CatalogPage onBack={() => setPage("home")} canShop={session.role === "CUSTOMER"} />;
  if (page === "prescriptions") return <PrescriptionsPage onBack={() => setPage("home")} />;
  if (page === "queue") return <PharmacistQueuePage onBack={() => setPage("home")} />;
  if (page === "admin-drugs") return <AdminDrugsPage onBack={() => setPage("home")} />;
  if (page === "cart") return <CartPage onBack={() => setPage("home")} />;
  if (page === "orders") return <OrdersPage onBack={() => setPage("home")} />;
  if (page === "audit") return <AuditPage onBack={() => setPage("home")} />;
  return <HomePage session={session} onLogout={handleLogout} onNavigate={setPage} />;
}