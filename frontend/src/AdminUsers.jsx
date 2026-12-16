import { useEffect, useState } from "react";

const emptyForm = { username: "", email: "", password: "", isAdmin: false };

export default function AdminUsers() {
    const [users, setUsers] = useState([]);
    const [form, setForm] = useState(emptyForm);
    const [error, setError] = useState("");

    async function refresh() {
        const res = await fetch("/api/users");
        if (!res.ok) throw new Error(`Failed to load users (${res.status})`);
        setUsers(await res.json());
    }

    useEffect(() => {
        refresh().catch((e) => setError(e.message));
    }, []);

    async function handleCreate(e) {
        e.preventDefault();
        setError("");
        try {
            const res = await fetch("/api/users/register", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({
                    username: form.username,
                    email: form.email,
                    password: form.password,
                }),
            });
            if (!res.ok) throw new Error(`Failed to create user (${res.status})`);
            const created = await res.json();

            if (form.isAdmin && created?.id) {
                await fetch(`/api/users/${created.id}/admin?isAdmin=true`, { method: "PUT" });
            }

            setForm(emptyForm);
            await refresh();
        } catch (err) {
            setError(err.message);
        }
    }

    async function handleToggleAdmin(user) {
        setError("");
        try {
            const res = await fetch(`/api/users/${user.id}/admin?isAdmin=${!user.isAdmin}`, {
                method: "PUT",
            });
            if (!res.ok) throw new Error(`Failed to update admin status (${res.status})`);
            await refresh();
        } catch (err) {
            setError(err.message);
        }
    }

    async function handleDelete(id) {
        if (!window.confirm("Delete this user?")) return;
        setError("");
        try {
            const res = await fetch(`/api/users/${id}`, { method: "DELETE" });
            if (!res.ok) {
                throw new Error("Could not delete user (they may have existing orders or a cart).");
            }
            await refresh();
        } catch (err) {
            setError(err.message);
        }
    }

    return (
        <section>
            <h2>Users</h2>
            {error && <p style={{ color: "crimson" }}>{error}</p>}

            <form onSubmit={handleCreate} style={{ marginBottom: "16px", display: "flex", gap: "8px", flexWrap: "wrap", alignItems: "center" }}>
                <input
                    placeholder="Username"
                    required
                    value={form.username}
                    onChange={(e) => setForm({ ...form, username: e.target.value })}
                />
                <input
                    type="email"
                    placeholder="Email"
                    required
                    value={form.email}
                    onChange={(e) => setForm({ ...form, email: e.target.value })}
                />
                <input
                    type="password"
                    placeholder="Password"
                    required
                    value={form.password}
                    onChange={(e) => setForm({ ...form, password: e.target.value })}
                />
                <label>
                    <input
                        type="checkbox"
                        checked={form.isAdmin}
                        onChange={(e) => setForm({ ...form, isAdmin: e.target.checked })}
                    />{" "}
                    Admin
                </label>
                <button type="submit">Add User</button>
            </form>

            <table style={{ width: "100%", borderCollapse: "collapse" }}>
                <thead>
                <tr>
                    <th align="left">ID</th>
                    <th align="left">Username</th>
                    <th align="left">Email</th>
                    <th align="left">Role</th>
                    <th align="left">Actions</th>
                </tr>
                </thead>
                <tbody>
                {users.map((u) => (
                    <tr key={u.id} style={{ borderTop: "1px solid #ddd" }}>
                        <td style={{ padding: "8px 0" }}>{u.id}</td>
                        <td>{u.username}</td>
                        <td>{u.email}</td>
                        <td>{u.isAdmin ? "Admin" : "Customer"}</td>
                        <td>
                            <button onClick={() => handleToggleAdmin(u)}>
                                {u.isAdmin ? "Revoke Admin" : "Make Admin"}
                            </button>{" "}
                            <button onClick={() => handleDelete(u.id)}>Delete</button>
                        </td>
                    </tr>
                ))}
                </tbody>
            </table>
        </section>
    );
}