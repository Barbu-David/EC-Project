import { useEffect, useState } from "react";

const STATUSES = ["PENDING", "PAID", "SHIPPED", "DELIVERED", "CANCELLED"];

export default function AdminOrders() {
    const [orders, setOrders] = useState([]);
    const [error, setError] = useState("");

    async function refresh() {
        const res = await fetch("/api/orders");
        if (!res.ok) throw new Error(`Failed to load orders (${res.status})`);
        setOrders(await res.json());
    }

    useEffect(() => {
        refresh().catch((e) => setError(e.message));
    }, []);

    async function handleStatusChange(orderId, newStatus) {
        setError("");
        try {
            const res = await fetch(`/api/orders/${orderId}/status?status=${newStatus}`, {
                method: "PUT",
            });
            if (!res.ok) throw new Error(`Failed to update status (${res.status})`);
            await refresh();
        } catch (err) {
            setError(err.message);
        }
    }

    async function handleDelete(orderId) {
        if (!window.confirm(`Delete order #${orderId}?`)) return;
        setError("");
        try {
            const res = await fetch(`/api/orders/${orderId}`, { method: "DELETE" });
            if (!res.ok) throw new Error(`Failed to delete order (${res.status})`);
            await refresh();
        } catch (err) {
            setError(err.message);
        }
    }

    return (
        <section>
            <h2>Orders</h2>
            {error && <p style={{ color: "crimson" }}>{error}</p>}

            {orders.length === 0 ? (
                <p>No orders yet.</p>
            ) : (
                <table style={{ width: "100%", borderCollapse: "collapse" }}>
                    <thead>
                    <tr>
                        <th align="left">ID</th>
                        <th align="left">Customer</th>
                        <th align="left">Items</th>
                        <th align="left">Shipping Address</th>
                        <th align="left">Total</th>
                        <th align="left">Status</th>
                        <th align="left">Actions</th>
                    </tr>
                    </thead>
                    <tbody>
                    {orders.map((o) => (
                        <tr key={o.id} style={{ borderTop: "1px solid #ddd", verticalAlign: "top" }}>
                            <td style={{ padding: "8px 0" }}>#{o.id}</td>
                            <td>
                                <div>{o.username}</div>
                                <small>{o.userEmail}</small>
                            </td>
                            <td>
                                {o.items.map((item, idx) => (
                                    <div key={idx}>
                                        {item.productName} × {item.quantity} (${Number(item.pricePerUnit).toFixed(2)})
                                    </div>
                                ))}
                            </td>
                            <td>{o.shippingAddress}</td>
                            <td>
                                <strong>${Number(o.totalPrice).toFixed(2)}</strong>
                                {o.discountCode && (
                                    <div><small>Code: {o.discountCode}</small></div>
                                )}
                            </td>
                            <td>
                                <select
                                    value={o.status}
                                    onChange={(e) => handleStatusChange(o.id, e.target.value)}
                                >
                                    {STATUSES.map((s) => (
                                        <option key={s} value={s}>{s}</option>
                                    ))}
                                </select>
                            </td>
                            <td>
                                <button onClick={() => handleDelete(o.id)}>Delete</button>
                            </td>
                        </tr>
                    ))}
                    </tbody>
                </table>
            )}
        </section>
    );
}