import { formatDate, formatPrice, ORDER_STATUS_LABELS } from "./api";
import { useFetch } from "./useFetch";
import Link from "./Link";

// A8: the customer's order history.
export default function Orders() {
    const { data: orders, error } = useFetch("/api/orders");

    if (error) return <p className="error">{error}</p>;
    if (!orders) return <p>Loading...</p>;

    return (
        <section>
            <h1>My orders</h1>
            {orders.length === 0 && <p>You have no orders yet. <Link to="/">Start shopping</Link></p>}
            <ul className="order-list">
                {orders.map((o) => (
                    <li key={o.id} className="card">
                        <div className="order-head">
                            <Link to={`/orders/${o.id}`}><strong>Order #{o.id}</strong></Link>
                            <span className={`status status-${o.status}`}>{ORDER_STATUS_LABELS[o.status]}</span>
                        </div>
                        <p className="muted">{formatDate(o.placedAt)}</p>
                        <p>{o.items.map((i) => `${i.quantity} x ${i.productName}`).join(", ")}</p>
                        <p>Total: <strong>{formatPrice(o.totalCents)}</strong></p>
                    </li>
                ))}
            </ul>
        </section>
    );
}
