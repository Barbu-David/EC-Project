import { useState } from "react";
import { api } from "./api";
import { navigate } from "./router";

// A4: creates a customer account. The rules are checked again on the server.
export default function Register() {
    const [form, setForm] = useState({ username: "", email: "", password: "" });
    const [error, setError] = useState("");
    const [busy, setBusy] = useState(false);

    async function handleSubmit(e) {
        e.preventDefault();
        setError("");
        setBusy(true);
        try {
            await api("/api/auth/register", { method: "POST", body: form });
            navigate("/login?registered=1");
        } catch (err) {
            setError(err.message);
            setBusy(false);
        }
    }

    return (
        <section>
            <h1>Create an account</h1>
            {error && <p className="error">{error}</p>}

            <form className="stacked-form" onSubmit={handleSubmit}>
                <label>
                    Username (3-50 letters, digits, . _ -)
                    <input autoComplete="username" required minLength={3} maxLength={50} pattern="[A-Za-z0-9._\-]+"
                           value={form.username} onChange={(e) => setForm({ ...form, username: e.target.value })} />
                </label>
                <label>
                    Email
                    <input type="email" autoComplete="email" required maxLength={255}
                           value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
                </label>
                <label>
                    Password (at least 8 characters)
                    <input type="password" autoComplete="new-password" required minLength={8} maxLength={72}
                           value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} />
                </label>
                <button type="submit" disabled={busy}>Create account</button>
            </form>
        </section>
    );
}
