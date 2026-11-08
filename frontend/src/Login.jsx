import { useState } from "react";

const API_USER = "http://localhost:8080/api/users";

export default function Login({ onLoginSuccess }) {
    const [form, setForm] = useState({ username: "", password: "" });
    const [error, setError] = useState("");

    async function handleSubmit(e) {
        e.preventDefault();
        setError("");

        try {
            const response = await fetch(`${API_USER}/login`, {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(form)
            });

            if (!response.ok) {
                throw new Error("Invalid username or password");
            }

            // Fetch full user details by username after successful login validation
            const userResponse = await fetch(`${API_USER}/1`); // Demo lookup
            const userData = userResponse.ok ? await userResponse.json() : { username: form.username, id: 1 };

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
        </section>
    );
}