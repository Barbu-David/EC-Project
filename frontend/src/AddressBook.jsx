import { useState } from "react";
import { api, formatAddress } from "./api";
import { useFetch } from "./useFetch";
import AddressFields from "./AddressFields";

const EMPTY_ADDRESS = { country: "", city: "", postalCode: "", street: "", houseNumber: "", apartment: "" };

// A4: saved delivery addresses, offered again at checkout.
export default function AddressBook() {
    const { data: addresses, reload } = useFetch("/api/addresses");
    const [form, setForm] = useState(EMPTY_ADDRESS);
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

    return (
        <section>
            <h2>Saved addresses</h2>
            {error && <p className="error">{error}</p>}
            {addresses?.length === 0 && <p className="muted">No saved addresses yet.</p>}
            <ul className="address-list">
                {addresses?.map((a) => (
                    <li key={a.id}>
                        <span>{formatAddress(a)}</span>
                        <button type="button" onClick={() => run(() => api(`/api/addresses/${a.id}`, { method: "DELETE" }))}>
                            Delete
                        </button>
                    </li>
                ))}
            </ul>

            <form className="stacked-form" onSubmit={(e) => {
                e.preventDefault();
                run(async () => {
                    await api("/api/addresses", { method: "POST", body: form });
                    setForm(EMPTY_ADDRESS);
                });
            }}>
                <h3>Add an address</h3>
                <AddressFields address={form} onChange={setForm} />
                <button type="submit">Save address</button>
            </form>
        </section>
    );
}
