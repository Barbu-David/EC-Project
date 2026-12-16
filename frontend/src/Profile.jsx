import { useState } from "react";
import { api } from "./api";
import AddressBook from "./AddressBook";
import Link from "./Link";

// A4: account details, password change and saved addresses.
export default function Profile({ user, onUpdateUser }) {
    const [form, setForm] = useState({ email: user.email, currentPassword: "", newPassword: "" });
    const [message, setMessage] = useState({ text: "", isError: false });

    async function handleSubmit(e) {
        e.preventDefault();
        try {
            const updated = await api("/api/users/me", {
                method: "PUT",
                body: { email: form.email, currentPassword: form.currentPassword || null, newPassword: form.newPassword || null },
            });
            onUpdateUser(updated);
            setForm({ ...form, currentPassword: "", newPassword: "" });
            setMessage({ text: "Your account was updated.", isError: false });
        } catch (err) {
            setMessage({ text: err.message, isError: true });
        }
    }

    return (
        <section>
            <h1>My account</h1>
            <p>Logged in as <strong>{user.username}</strong>{user.isAdmin && " (administrator)"}. <Link to="/orders">See my orders</Link></p>

            <form className="stacked-form" onSubmit={handleSubmit}>
                <h2>Account details</h2>
                {message.text && <p className={message.isError ? "error" : "success"}>{message.text}</p>}
                <label>
                    Email
                    <input type="email" required value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
                </label>
                <label>
                    Current password (only to change the password)
                    <input type="password" autoComplete="current-password" value={form.currentPassword}
                           onChange={(e) => setForm({ ...form, currentPassword: e.target.value })} />
                </label>
                <label>
                    New password
                    <input type="password" autoComplete="new-password" minLength={8} maxLength={72} value={form.newPassword}
                           onChange={(e) => setForm({ ...form, newPassword: e.target.value })} />
                </label>
                <button type="submit">Save</button>
            </form>

            <AddressBook />
        </section>
    );
}
