import { useState } from "react";
import { formatPrice } from "./api";
import Link from "./Link";

// A3: the cart. Prices and totals come from the server.
export default function Cart({ cart, onUpdateQuantity, onRemoveItem }) {
    const [error, setError] = useState("");

    async function run(action) {
        setError("");
        try {
            await action();
        } catch (err) {
            setError(err.message);
        }
    }

    if (!cart || cart.items.length === 0) {
        return (
            <section>
                <h1>Cart</h1>
                <p>Your cart is empty. <Link to="/">Continue shopping</Link></p>
            </section>
        );
    }

    return (
        <section>
            <h1>Cart</h1>
            {error && <p className="error">{error}</p>}

            <ul className="cart-list">
                {cart.items.map((item) => (
                    <li key={item.productId} className="cart-item">
                        {item.thumbnailUrl ? <img src={item.thumbnailUrl} alt="" /> : <div className="placeholder" />}
                        <div className="cart-item-info">
                            <Link to={`/products/${item.productId}`}>{item.productName}</Link>
                            <span className="muted">{formatPrice(item.unitPriceCents)} each</span>
                        </div>
                        <div className="quantity">
                            <button type="button" aria-label="One less"
                                    onClick={() => run(() => onUpdateQuantity(item.productId, item.quantity - 1))}>-</button>
                            <span>{item.quantity}</span>
                            <button type="button" aria-label="One more"
                                    onClick={() => run(() => onUpdateQuantity(item.productId, item.quantity + 1))}>+</button>
                        </div>
                        <strong>{formatPrice(item.lineTotalCents)}</strong>
                        <button type="button" className="link-button" onClick={() => run(() => onRemoveItem(item.productId))}>
                            Remove
                        </button>
                    </li>
                ))}
            </ul>

            <div className="cart-total">
                <p>Subtotal ({cart.totalItems} item{cart.totalItems === 1 ? "" : "s"}): <strong>{formatPrice(cart.totalPriceCents)}</strong></p>
                <p className="muted">Delivery and discount codes are added at checkout.</p>
                <Link to="/checkout" className="button">Go to checkout</Link>
            </div>
        </section>
    );
}
