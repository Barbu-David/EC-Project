import { useState } from "react";
import { api } from "./api";
import { useFetch } from "./useFetch";

const EMPTY_FORM = { username: "", email: "", password: "", isAdmin: false };

// A9: user accounts and the admin role. Users with orders cannot be deleted (checked on the server).
export default function AdminUsers({ currentUser }) {
    const { data: users, reload } = useFetch("/api/admin/users");
    const [form, setForm] = useState(EMPTY_FORM);
    const [error, setError] = useState("");

    async function run(action) {
        setError("");
        try {
            await action();
            reload();
        } catch (err) {
            setError(err.message);
        }
    }

    function create(e) {
        e.preventDefault();
        run(async () => {
            await api("/api/admin/users", {
                method: "POST",
                body: { account: { username: form.username, email: form.email, password: form.password }, isAdmin: form.isAdmin },
            });
            setForm(EMPTY_FORM);
        });
    }

    return (
        <section>
            {error && <p className="error">{error}</p>}
            <form className="inline-form" onSubmit={create}>
                <input placeholder="Username" aria-label="Username" required minLength={3} maxLength={50}
                       value={form.username} onChange={(e) => setForm({ ...form, username: e.target.value })} />
                <input type="email" placeholder="Email" aria-label="Email" required
                       value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
                <input type="password" placeholder="Password (8+ characters)" aria-label="Password" required minLength={8} maxLength={72}
                       value={form.password} onChange={(e) => setForm({ ...form, password: e.target.value })} />
                <label className="inline">
                    <input type="checkbox" checked={form.isAdmin} onChange={(e) => setForm({ ...form, isAdmin: e.target.checked })} />
                    Admin
                </label>
                <button type="submit">Add user</button>
            </form>

            <div className="table-wrap">
                <table>
                    <thead>
                    <tr><th>Username</th><th>Email</th><th>Role</th><th></th></tr>
                    </thead>
                    <tbody>
                    {users?.map((u) => (
                        <tr key={u.id}>
                            <td>{u.username}</td>
                            <td>{u.email}</td>
                            <td>{u.isAdmin ? "Admin" : "Customer"}</td>
                            <td className="nowrap">
                                {u.id === currentUser.id ? <span className="muted">(you)</span> : (
                                    <>
                                        <button type="button"
                                                onClick={() => run(() => api(`/api/admin/users/${u.id}/admin?isAdmin=${!u.isAdmin}`, { method: "PUT" }))}>
                                            {u.isAdmin ? "Remove admin" : "Make admin"}
                                        </button>{" "}
                                        <button type="button" onClick={() => {
                                            if (window.confirm(`Delete user ${u.username}?`)) {
                                                run(() => api(`/api/admin/users/${u.id}`, { method: "DELETE" }));
                                            }
                                        }}>Delete</button>
                                    </>
                                )}
                            </td>
                        </tr>
                    ))}
                    </tbody>
                </table>
            </div>
        </section>
    );
}
