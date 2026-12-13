import { useState } from "react";

export default function Cart({ cart, isLoggedIn, onUpdateQuantity, onRemoveItem, onCheckout }) {
    const [error, setError] = useState("");

    async function handleChange(productId, newQuantity) {
        setError("");
        try {
            await onUpdateQuantity(productId, newQuantity);
        } catch (err) {
            setError(err.message);
        }
    }

    async function handleRemove(productId) {
        setError("");
        try {
            await onRemoveItem(productId);
        } catch (err) {
            setError(err.message);
        }
    }

    if (!cart || cart.items.length === 0) {
        return (
            <section>
                <h2>Shopping Cart</h2>
                <p>Your cart is empty.</p>
            </section>
        );
    }

    return (
        <section>
            <h2>Shopping Cart</h2>
            {error && <p style={{ color: "red" }}>{error}</p>}

            <table style={{ width: "100%", borderCollapse: "collapse", marginBottom: "16px" }}>
                <thead>
                <tr>
                    <th align="left">Product</th>
                    <th align="left">Price</th>
                    <th align="left">Quantity</th>
                    <th align="left">Subtotal</th>
                    <th></th>
                </tr>
                </thead>
                <tbody>
                {cart.items.map((item) => (
                    <tr key={item.productId} style={{ borderTop: "1px solid #ddd" }}>
                        <td style={{ padding: "10px 0" }}>
                            <div style={{ display: "flex", alignItems: "center", gap: "12px" }}>
                                {item.thumbnailUrl ? (
                                    <img
                                        src={item.thumbnailUrl}
                                        alt={item.productName}
                                        style={{
                                            width: "56px",
                                            height: "56px",
                                            objectFit: "cover",
                                            borderRadius: "4px",
                                            flexShrink: 0,
                                        }}
                                    />
                                ) : (
                                    <div
                                        style={{
                                            width: "56px",
                                            height: "56px",
                                            backgroundColor: "#eee",
                                            borderRadius: "4px",
                                            flexShrink: 0,
                                        }}
                                    />
                                )}
                                <span>{item.productName}</span>
                            </div>
                        </td>
                        <td>${(item.unitPriceCents / 100).toFixed(2)}</td>
                        <td>
                            <button onClick={() => handleChange(item.productId, item.quantity - 1)}>-</button>
                            <span style={{ margin: "0 10px" }}>{item.quantity}</span>
                            <button onClick={() => handleChange(item.productId, item.quantity + 1)}>+</button>
                        </td>
                        <td>${(item.lineTotalCents / 100).toFixed(2)}</td>
                        <td>
                            <button onClick={() => handleRemove(item.productId)}>Remove</button>
                        </td>
                    </tr>
                ))}
                </tbody>
            </table>

            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
                <h3>Total: ${(cart.totalPriceCents / 100).toFixed(2)}</h3>
                <button onClick={onCheckout}>
                    {isLoggedIn ? "Checkout" : "Log in to check out"}
                </button>
            </div>
        </section>
    );
}