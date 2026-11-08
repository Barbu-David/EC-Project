import { useState } from "react";

const API_USER = "http://localhost:8080/api/users";

export default function Register({ onRegisterSuccess }) {
    const [form, setForm] = useState({ username: "", email: "", password: "" });
    const [message, setMessage] = useState("");
    const [error, setError] = useState("");

    async function handleSubmit(e) {
        e.preventDefault();
        setError("");
        setMessage("");

        try {
            const response = await fetch(`${API_USER}/register`, {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(form)
            });

            if (!response.ok) {
                throw new Error(`Registration failed (${response.status})`);
            }

            const user = await response.json();
            setMessage("Account created successfully! You can now log in.");
            setForm({ username: "", email: "", password: "" });
            if (onRegisterSuccess) onRegisterSuccess(user);
        } catch (err) {
            setError(err.message);
        }
    }

    return (
        <section>
            <h2>Create Account</h2>
            {error && <p style={{ color: "red" }}>{error}</p>}
            {message && <p style={{ color: "green" }}>{message}</p>}

            <form onSubmit={handleSubmit}>
                <input
                    placeholder="Username"
                    required
                    value={form.username}
                    onChange={e => setForm({ ...form, username: e.target.value })}
                />
                <input
                    type="email"
                    placeholder="Email"
                    required
                    value={form.email}
                    onChange={e => setForm({ ...form, email: e.target.value })}
                />
                <input
                    type="password"
                    placeholder="Password"
                    required
                    value={form.password}
                    onChange={e => setForm({ ...form, password: e.target.value })}
                />
                <button type="submit">Sign Up</button>
            </form>
        </section>
    );
}