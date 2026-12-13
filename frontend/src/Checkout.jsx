import { useEffect, useState } from "react";

export default function Checkout({ user, cart, onOrderPlaced, onBackToCart }) {
    const [savedAddresses, setSavedAddresses] = useState([]);
    const [selectedAddressId, setSelectedAddressId] = useState("new");
    const [newAddress, setNewAddress] = useState({
        country: "",
        city: "",
        postalCode: "",
        street: "",
        houseNumber: "",
        apartment: "",
    });
    const [saveAddress, setSaveAddress] = useState(false);

    const [codeInput, setCodeInput] = useState("");
    const [appliedDiscount, setAppliedDiscount] = useState(null); // { code, discountPercentage }
    const [codeMessage, setCodeMessage] = useState({ text: "", isError: false });

    const [submitting, setSubmitting] = useState(false);
    const [error, setError] = useState("");
    const [placedOrder, setPlacedOrder] = useState(null);

    useEffect(() => {
        fetch(`/api/addresses/user/${user.id}`)
            .then((res) => (res.ok ? res.json() : []))
            .then((data) => {
                setSavedAddresses(data);
                if (data.length > 0) {
                    setSelectedAddressId(String(data[0].id));
                }
            })
            .catch(() => {});
    }, [user.id]);

    async function extractMessage(res, fallback) {
        try {
            const data = await res.json();
            if (data?.message) return data.message;
        } catch {
            // ignore
        }
        return fallback;
    }

    async function handleApplyCode() {
        setCodeMessage({ text: "", isError: false });
        if (!codeInput.trim()) return;

        const res = await fetch(
            `/api/orders/validate-code?userId=${user.id}&code=${encodeURIComponent(codeInput.trim())}`
        );
        if (!res.ok) {
            setAppliedDiscount(null);
            setCodeMessage({
                text: await extractMessage(res, "Could not apply discount code."),
                isError: true,
            });
            return;
        }

        const data = await res.json();
        setAppliedDiscount(data);
        setCodeMessage({
            text: `Code "${data.code}" applied (${data.discountPercentage}% off).`,
            isError: false,
        });
    }

    function handleRemoveCode() {
        setAppliedDiscount(null);
        setCodeInput("");
        setCodeMessage({ text: "", isError: false });
    }

    async function handlePlaceOrder(e) {
        e.preventDefault();
        setError("");
        setSubmitting(true);

        const body = {
            userId: user.id,
            savedAddressId: selectedAddressId !== "new" ? Number(selectedAddressId) : null,
            newAddress: selectedAddressId === "new" ? newAddress : null,
            saveAddress: selectedAddressId === "new" ? saveAddress : false,
            discountCode: appliedDiscount ? appliedDiscount.code : null,
        };

        try {
            const res = await fetch("/api/orders/checkout", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(body),
            });

            if (!res.ok) {
                throw new Error(await extractMessage(res, "Failed to place order."));
            }

            const order = await res.json();
            setPlacedOrder(order);
            await onOrderPlaced();
        } catch (err) {
            setError(err.message);
        } finally {
            setSubmitting(false);
        }
    }

    if (placedOrder) {
        return (
            <section>
                <h2>Order Confirmed!</h2>
                <p>Thank you, {user.username}. Your order <strong>#{placedOrder.id}</strong> has been placed.</p>
                <p>Status: <strong>{placedOrder.status}</strong></p>
                <p>Total Charged: <strong>${Number(placedOrder.totalPrice).toFixed(2)}</strong></p>
                {placedOrder.discountCode && <p>Discount Applied: {placedOrder.discountCode}</p>}
            </section>
        );
    }

    if (!cart || cart.items.length === 0) {
        return (
            <section>
                <h2>Checkout</h2>
                <p>Your cart is empty.</p>
            </section>
        );
    }

    const subtotal = cart.totalPriceCents / 100;
    const discountAmount = appliedDiscount
        ? subtotal * (Number(appliedDiscount.discountPercentage) / 100)
        : 0;
    const finalTotal = subtotal - discountAmount;

    return (
        <section>
            <h2>Checkout</h2>
            <button type="button" onClick={onBackToCart} style={{ marginBottom: "16px" }}>
                ← Back to Cart
            </button>

            {error && <p style={{ color: "crimson" }}>{error}</p>}

            {/* Order Summary */}
            <div style={{ border: "1px solid #ccc", padding: "12px", borderRadius: "6px", marginBottom: "20px" }}>
                <h3>Order Summary</h3>
                <ul style={{ listStyle: "none", padding: 0 }}>
                    {cart.items.map((item) => (
                        <li key={item.productId} style={{ display: "flex", justifyContent: "space-between", marginBottom: "6px" }}>
                            <span>{item.productName} × {item.quantity}</span>
                            <span>${(item.lineTotalCents / 100).toFixed(2)}</span>
                        </li>
                    ))}
                </ul>
                <hr />
                <p style={{ display: "flex", justifyContent: "space-between" }}>
                    <span>Subtotal</span>
                    <span>${subtotal.toFixed(2)}</span>
                </p>
                {appliedDiscount && (
                    <p style={{ display: "flex", justifyContent: "space-between", color: "green" }}>
                        <span>Discount ({appliedDiscount.code} — {appliedDiscount.discountPercentage}%)</span>
                        <span>-${discountAmount.toFixed(2)}</span>
                    </p>
                )}
                <h3 style={{ display: "flex", justifyContent: "space-between" }}>
                    <span>Total</span>
                    <span>${finalTotal.toFixed(2)}</span>
                </h3>
            </div>

            {/* Discount Code */}
            <div style={{ marginBottom: "20px" }}>
                <h3>Discount Code</h3>
                <div style={{ display: "flex", gap: "8px", alignItems: "center" }}>
                    <input
                        placeholder="Enter discount code"
                        value={codeInput}
                        disabled={Boolean(appliedDiscount)}
                        onChange={(e) => setCodeInput(e.target.value)}
                    />
                    {!appliedDiscount ? (
                        <button type="button" onClick={handleApplyCode}>Apply</button>
                    ) : (
                        <button type="button" onClick={handleRemoveCode}>Remove</button>
                    )}
                </div>
                {codeMessage.text && (
                    <p style={{ color: codeMessage.isError ? "crimson" : "green" }}>
                        {codeMessage.text}
                    </p>
                )}
            </div>

            {/* Shipping Address */}
            <form onSubmit={handlePlaceOrder}>
                <h3>Shipping Address</h3>

                {savedAddresses.map((addr) => (
                    <label key={addr.id} style={{ display: "block", marginBottom: "8px" }}>
                        <input
                            type="radio"
                            name="shippingAddress"
                            value={String(addr.id)}
                            checked={selectedAddressId === String(addr.id)}
                            onChange={(e) => setSelectedAddressId(e.target.value)}
                        />{" "}
                        {addr.street} {addr.houseNumber}
                        {addr.apartment ? `, Apt ${addr.apartment}` : ""}, {addr.city}, {addr.postalCode}, {addr.country}
                    </label>
                ))}

                <label style={{ display: "block", marginBottom: "12px" }}>
                    <input
                        type="radio"
                        name="shippingAddress"
                        value="new"
                        checked={selectedAddressId === "new"}
                        onChange={(e) => setSelectedAddressId(e.target.value)}
                    />{" "}
                    Use a new address
                </label>

                {selectedAddressId === "new" && (
                    <div style={{ display: "grid", gap: "8px", maxWidth: "420px", marginBottom: "16px" }}>
                        <input
                            placeholder="Country"
                            required
                            value={newAddress.country}
                            onChange={(e) => setNewAddress({ ...newAddress, country: e.target.value })}
                        />
                        <input
                            placeholder="City"
                            required
                            value={newAddress.city}
                            onChange={(e) => setNewAddress({ ...newAddress, city: e.target.value })}
                        />
                        <input
                            placeholder="Postal Code"
                            required
                            value={newAddress.postalCode}
                            onChange={(e) => setNewAddress({ ...newAddress, postalCode: e.target.value })}
                        />
                        <input
                            placeholder="Street"
                            required
                            value={newAddress.street}
                            onChange={(e) => setNewAddress({ ...newAddress, street: e.target.value })}
                        />
                        <input
                            placeholder="House Number"
                            required
                            value={newAddress.houseNumber}
                            onChange={(e) => setNewAddress({ ...newAddress, houseNumber: e.target.value })}
                        />
                        <input
                            placeholder="Apartment (optional)"
                            value={newAddress.apartment}
                            onChange={(e) => setNewAddress({ ...newAddress, apartment: e.target.value })}
                        />
                        <label>
                            <input
                                type="checkbox"
                                checked={saveAddress}
                                onChange={(e) => setSaveAddress(e.target.checked)}
                            />{" "}
                            Save this address for future orders?
                        </label>
                    </div>
                )}

                <button type="submit" disabled={submitting}>
                    {submitting ? "Placing Order..." : `Place Order ($${finalTotal.toFixed(2)})`}
                </button>
            </form>
        </section>
    );
}