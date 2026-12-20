import { useState } from "react";
import { authApi, USE_MOCK } from "../api";
import ErrorBox from "../components/ErrorBox";

// UC-01 Register and UC-02 Log in on one page. "mode" switches the form.
export default function LoginPage({ onLogin, notice }) {
  const [mode, setMode] = useState("login"); // "login" | "register"
  const [fullName, setFullName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState(null);
  const [info, setInfo] = useState("");
  const [busy, setBusy] = useState(false);

  function switchMode(newMode) {
    setMode(newMode);
    setError(null);
    setInfo("");
  }

  async function handleSubmit(event) {
    event.preventDefault(); // stop the browser from reloading the page
    setBusy(true);
    setError(null);
    setInfo("");
    try {
      if (mode === "register") {
        await authApi.register(fullName, email, password);
        setMode("login");
        setInfo("Account created. Log in to continue.");
      } else {
        const { data, trace } = await authApi.login(email, password);
        onLogin({ ...data, email, trace }); // data = { token, role, userId }
      }
    } catch (e) {
      setError(e); // an ApiError
    } finally {
      setBusy(false);
    }
  }

  return (
    <main className="login">
      <h1>Dawaa</h1>
      <p className="subtitle">Online pharmacy</p>
      {notice && <p className="info">{notice}</p>}

      <form onSubmit={handleSubmit}>
        {mode === "register" && (
          <label>
            Full name
            <input value={fullName} onChange={(e) => setFullName(e.target.value)} required />
          </label>
        )}
        <label>
          Email
          <input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required />
        </label>
        <label>
          Password
          <input type="password" minLength={mode === "register" ? 8 : undefined} value={password} onChange={(e) => setPassword(e.target.value)} required />
        </label>

        <ErrorBox error={error} />
        {info && <p className="info">{info}</p>}

        <button type="submit" disabled={busy}>
          {busy ? "Please wait..." : mode === "login" ? "Log in" : "Create account"}
        </button>
      </form>

      <button className="link" onClick={() => switchMode(mode === "login" ? "register" : "login")}>
        {mode === "login" ? "New customer? Create an account" : "Have an account? Log in"}
      </button>

      {USE_MOCK && (
        <p className="hint">
          Mock mode demo accounts: customer@dawaa.com / customer123, pharmacist@dawaa.com / pharmacist123,
          admin@dawaa.com / admin123
        </p>
      )}
    </main>
  );
}