import { useState } from "react";

const API_USER = "http://localhost:8080/api/users";

export default function Login({ onLoginSuccess, onGoToRegister }) {
    const [form, setForm] = useState({ username: "", password: "" });
    const [error, setError] = useState("");

  async function handleSubmit(e) {
    e.preventDefault();
    setError("");

    try {
        const response = await fetch(`${API_USER}/login`, {
            method: "POST",
            headers: {
                "Content-Type": "application/json"
            },
            body: JSON.stringify(form)
        });

        if (!response.ok) {
            throw new Error("Invalid username or password");
        }

        // Backend now returns the authenticated user's details
        const userData = await response.json();

        onLoginSuccess(userData);

    } catch (err) {
        setError(err.message);
    }
}

    return (
        <section>
            <h2>Sign In</h2>
            {error && <p style={{ color: "red" }}>{error}</p>}

            <form onSubmit={handleSubmit}>
                <input
                    placeholder="Username"
                    required
                    value={form.username}
                    onChange={e => setForm({ ...form, username: e.target.value })}
                />
                <input
                    type="password"
                    placeholder="Password"
                    required
                    value={form.password}
                    onChange={e => setForm({ ...form, password: e.target.value })}
                />
                <button type="submit">Login</button>
            </form>

            <p style={{ marginTop: "12px" }}>
                Don&apos;t have an account?{" "}
                <button type="button" onClick={onGoToRegister}>
                    Register
                </button>
            </p>
        </section>
    );
}