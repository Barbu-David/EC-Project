import { useState } from "react";
import { api } from "./api";
import Link from "./Link";

// A4. `next` is the page to open after logging in (e.g. /checkout).
export default function Login({ next, onLogin }) {
    const [form, setForm] = useState({ username: "", password: "" });
    const [error, setError] = useState("");
    const [busy, setBusy] = useState(false);
    const justRegistered = new URLSearchParams(window.location.search).get("registered") === "1";

    async function handleSubmit(e) {
        e.preventDefault();
        setError("");
        setBusy(true);
        try {
            // the server checks the bcrypt hash and starts a session (HttpOnly cookie)
            const user = await api("/api/auth/login", { method: "POST", body: form });
            await onLogin(user, next);
        } catch (err) {
            setError(err.message);
            setBusy(false);
        }
    }

    return (
        <section>
            <h1>Log in</h1>
            {justRegistered && !error && <p className="success">Account created. You can now log in.</p>}
            {next && !justRegistered && <p className="muted">Please log in to continue.</p>}
            {error && <p className="error">{error}</p>}

            <form className="stacked-form" onSubmit={handleSubmit}>
                <label>
                    Username
                    <input autoComplete="username" required value={form.username}
                           onChange={(e) => setForm({ ...form, username: e.target.value })} />
                </label>
                <label>
                    Password
                    <input type="password" autoComplete="current-password" required value={form.password}
                           onChange={(e) => setForm({ ...form, password: e.target.value })} />
                </label>
                <button type="submit" disabled={busy}>Log in</button>
            </form>
            <p>No account yet? <Link to="/register">Register</Link></p>
        </section>
    );
}
