import { useEffect, useRef } from "react";
import { formatDate, formatPrice, ORDER_STATUS_LABELS } from "./api";
import { useFetch } from "./useFetch";
import Link from "./Link";
import Totals from "./Totals";

const CHECK_EVERY_MS = 2000;

// One order: the confirmation page after paying (A5) and the details from the order history (A8).
// Right after paying, the order is NEW until Stripe's webhook reaches the server (A6), so the page
// checks again every few seconds while it waits.
export default function OrderPage({ orderId, onPaymentConfirmed }) {
    const { data: order, error, reload } = useFetch(`/api/orders/${orderId}`);
    const waitingForPayment = order?.status === "NEW";
    const cartRefreshed = useRef(false);

    useEffect(() => {
        if (!waitingForPayment) return;
        const timer = setInterval(reload, CHECK_EVERY_MS);
        return () => clearInterval(timer);
    }, [waitingForPayment, reload]);

    // the server empties the cart when the payment is confirmed: show that in the header (once)
    useEffect(() => {
        if (order && order.status !== "NEW" && !cartRefreshed.current) {
            cartRefreshed.current = true;
            onPaymentConfirmed();
        }
    }, [order, onPaymentConfirmed]);

    if (error) return <p className="error">{error}</p>;
    if (!order) return <p>Loading...</p>;

    return (
        <section className="order-page">
            {order.status === "PAID" && <p className="success big">Thank you! Your payment was received.</p>}
            {waitingForPayment && (
                <p className="notice">
                    Waiting for the payment confirmation... If you did not finish paying, the order stays unpaid
                    and you can place it again from your <Link to="/cart">cart</Link>.
                </p>
            )}

            <h1>Order #{order.id}</h1>
            <p>
                <span className={`status status-${order.status}`}>{ORDER_STATUS_LABELS[order.status]}</span>{" "}
                <span className="muted">placed {formatDate(order.placedAt)}</span>
            </p>

            <ul className="summary">
                {order.items.map((i) => (
                    <li key={i.productId}>
                        <span>{i.quantity} x <Link to={`/products/${i.productId}`}>{i.productName}</Link></span>
                        <span>{formatPrice(i.lineTotalCents)}</span>
                    </li>
                ))}
            </ul>
            <Totals totals={order} />

            <p><strong>Delivery:</strong> {order.deliveryMethod}</p>
            <p><strong>Ship to:</strong> {order.shippingAddress}</p>
            <p><Link to="/orders">All my orders</Link></p>
        </section>
    );
}
