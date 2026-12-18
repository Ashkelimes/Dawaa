import { useState } from "react";
import LoginPage from "./pages/LoginPage";
import HomePage from "./pages/HomePage";
import { setToken } from "./api/real/http";

// App only decides which page to show. No router library: a logged-in user
// gets HomePage, otherwise LoginPage. (Later pages are switched the same way.)
export default function App() {
  // session = { token, role, userId, email, trace } or null when logged out
  const [session, setSession] = useState(null);

  function handleLogin(newSession) {
    setToken(newSession.token); // http.js now adds "Authorization: Bearer ..." to every call
    setSession(newSession);
  }

  function handleLogout() {
    setToken(null);
    setSession(null);
  }

  if (!session) return <LoginPage onLogin={handleLogin} />;
  return <HomePage session={session} onLogout={handleLogout} />;
}