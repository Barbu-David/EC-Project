import { useState } from "react";
import { api, formatDate, formatPrice, ORDER_STATUS_LABELS } from "./api";
import { useFetch } from "./useFetch";

// A9: all orders, filterable by status. Only the allowed next statuses are offered
// (the server checks them again); PAID is set only by the payment webhook.
export default function AdminOrders() {
    const [status, setStatus] = useState("");
    const { data: orders, error: loadError, reload } = useFetch(`/api/admin/orders${status ? `?status=${status}` : ""}`);
    const [error, setError] = useState("");

    async function changeStatus(order, newStatus) {
        if (newStatus === "CANCELLED"
            && !window.confirm(`Cancel order #${order.id}? A paid order is refunded and its stock is put back.`)) {
            return;
        }
        setError("");
        try {
            await api(`/api/admin/orders/${order.id}/status?status=${newStatus}`, { method: "PUT" });
            reload();
        } catch (err) {
            setError(err.message);
        }
    }

    return (
        <section>
            <label className="inline">
                Status
                <select value={status} onChange={(e) => setStatus(e.target.value)}>
                    <option value="">All</option>
                    {Object.entries(ORDER_STATUS_LABELS).map(([value, label]) => <option key={value} value={value}>{label}</option>)}
                </select>
            </label>
            {(error || loadError) && <p className="error">{error || loadError}</p>}
            {orders?.length === 0 && <p>No orders{status && " with this status"}.</p>}

            <div className="table-wrap">
                <table>
                    <thead>
                    <tr><th>Order</th><th>Customer</th><th>Products</th><th>Total</th><th>Status</th></tr>
                    </thead>
                    <tbody>
                    {orders?.map((o) => (
                        <tr key={o.id}>
                            <td>#{o.id}<br /><small className="muted">{formatDate(o.placedAt)}</small></td>
                            <td>{o.username}<br /><small className="muted">{o.email}</small><br /><small>{o.shippingAddress}</small></td>
                            <td>
                                {o.items.map((i) => <div key={i.productId}>{i.quantity} x {i.productName}</div>)}
                                <small className="muted">{o.deliveryMethod}</small>
                            </td>
                            <td className="nowrap">
                                {formatPrice(o.totalCents)}
                                {o.discountCode && <><br /><small className="muted">code {o.discountCode}</small></>}
                            </td>
                            <td>
                                {o.allowedNextStatuses.length === 0 ? ORDER_STATUS_LABELS[o.status] : (
                                    <select aria-label={`Status of order ${o.id}`} value={o.status}
                                            onChange={(e) => changeStatus(o, e.target.value)}>
                                        {[o.status, ...o.allowedNextStatuses].map((s) => (
                                            <option key={s} value={s}>{ORDER_STATUS_LABELS[s]}</option>
                                        ))}
                                    </select>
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
