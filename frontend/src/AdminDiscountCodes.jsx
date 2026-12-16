import { useState } from "react";
import { api, formatPrice } from "./api";
import { useFetch } from "./useFetch";

const EMPTY_FORM = { code: "", type: "PERCENTAGE", value: "", expiresOn: "", maxUses: "" };

// B5: percentage or fixed-amount codes with an expiry date and an optional usage limit.
export default function AdminDiscountCodes() {
    const { data: codes, reload } = useFetch("/api/admin/discount-codes");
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
            await api("/api/admin/discount-codes", {
                method: "POST",
                body: {
                    code: form.code,
                    type: form.type,
                    // percent, or dollars converted to cents
                    value: form.type === "PERCENTAGE" ? Number(form.value) : Math.round(Number(form.value) * 100),
                    expiresOn: form.expiresOn,
                    maxUses: form.maxUses ? Number(form.maxUses) : null,
                },
            });
            setForm(EMPTY_FORM);
        });
    }

    const isPercent = form.type === "PERCENTAGE";

    return (
        <section>
            <form className="stacked-form wide" onSubmit={create}>
                <h2>New discount code</h2>
                {error && <p className="error">{error}</p>}
                <div className="row">
                    <label>
                        Code
                        <input required pattern="[A-Za-z0-9]{3,30}" title="3-30 letters or digits" value={form.code}
                               onChange={(e) => setForm({ ...form, code: e.target.value })} />
                    </label>
                    <label>
                        Type
                        <select value={form.type} onChange={(e) => setForm({ ...form, type: e.target.value })}>
                            <option value="PERCENTAGE">Percentage</option>
                            <option value="FIXED_AMOUNT">Fixed amount</option>
                        </select>
                    </label>
                    <label>
                        {isPercent ? "Percent off" : "Amount off ($)"}
                        <input type="number" required min={isPercent ? 1 : 0.01} max={isPercent ? 100 : undefined}
                               step={isPercent ? 1 : 0.01} value={form.value}
                               onChange={(e) => setForm({ ...form, value: e.target.value })} />
                    </label>
                    <label>
                        Valid until
                        <input type="date" required value={form.expiresOn} onChange={(e) => setForm({ ...form, expiresOn: e.target.value })} />
                    </label>
                    <label>
                        Max uses (empty = no limit)
                        <input type="number" min="1" step="1" value={form.maxUses} onChange={(e) => setForm({ ...form, maxUses: e.target.value })} />
                    </label>
                </div>
                <button type="submit">Create code</button>
            </form>

            <div className="table-wrap">
                <table>
                    <thead>
                    <tr><th>Code</th><th>Discount</th><th>Valid until</th><th>Used</th><th>Active</th><th></th></tr>
                    </thead>
                    <tbody>
                    {codes?.map((c) => (
                        <tr key={c.id}>
                            <td>{c.code}</td>
                            <td>{c.type === "PERCENTAGE" ? `${c.value}%` : formatPrice(c.value)}</td>
                            <td>{c.expiresOn}</td>
                            <td>{c.timesUsed}{c.maxUses != null && ` / ${c.maxUses}`}</td>
                            <td>
                                <input type="checkbox" aria-label={`${c.code} active`} checked={c.active}
                                       onChange={() => run(() => api(`/api/admin/discount-codes/${c.id}/active?active=${!c.active}`, { method: "PUT" }))} />
                            </td>
                            <td>
                                <button type="button" onClick={() => {
                                    if (window.confirm(`Delete code ${c.code}?`)) {
                                        run(() => api(`/api/admin/discount-codes/${c.id}`, { method: "DELETE" }));
                                    }
                                }}>Delete</button>
                            </td>
                        </tr>
                    ))}
                    </tbody>
                </table>
            </div>
        </section>
    );
}
