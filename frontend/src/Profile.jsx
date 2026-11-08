import { useState } from "react";

const API_USER = "http://localhost:8080/api/users";

export default function Profile({ user, onUpdateUser }) {
    const [form, setForm] = useState({
        email: user.email || "",
        address: user.address || "",
        newPassword: ""
    });
    const [message, setMessage] = useState("");
    const [error, setError] = useState("");

    async function handleUpdate(e) {
        e.preventDefault();
        setError("");
        setMessage("");

        try {
            const response = await fetch(`${API_USER}/${user.id}`, {
                method: "PUT",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(form)
            });

            if (!response.ok) {
                throw new Error(`Failed to update profile (${response.status})`);
            }

            const updatedUser = await response.json();
            setMessage("Profile updated successfully!");
            setForm({ ...form, newPassword: "" });
            onUpdateUser(updatedUser);
        } catch (err) {
            setError(err.message);
        }
    }

    return (
        <section>
            <h2>My Account Details</h2>
            <p><strong>Username:</strong> {user.username}</p>
            <p><strong>Role:</strong> {user.isAdmin ? "Administrator" : "Customer"}</p>

            {error && <p style={{ color: "red" }}>{error}</p>}
            {message && <p style={{ color: "green" }}>{message}</p>}

            <h3>Edit Profile</h3>
            <form onSubmit={handleUpdate}>
                <input
                    type="email"
                    placeholder="New Email"
                    value={form.email}
                    onChange={e => setForm({ ...form, email: e.target.value })}
                />
                <input
                    placeholder="Shipping Address"
                    value={form.address}
                    onChange={e => setForm({ ...form, address: e.target.value })}
                />
                <input
                    type="password"
                    placeholder="New Password (optional)"
                    value={form.newPassword}
                    onChange={e => setForm({ ...form, newPassword: e.target.value })}
                />
                <button type="submit">Save Changes</button>
            </form>
        </section>
    );
}