import { useEffect, useState } from "react";
import { loadStripe } from "@stripe/stripe-js";
import { Elements, PaymentElement, useElements, useStripe } from "@stripe/react-stripe-js";

const stripePromise = loadStripe(import.meta.env.VITE_STRIPE_PUBLISHABLE_KEY);

function StripePaymentForm({ totalPrice, onPaymentSuccess, onCancel }) {
    const stripe = useStripe();
    const elements = useElements();
    const [paying, setPaying] = useState(false);
    const [paymentError, setPaymentError] = useState("");

    async function handlePay(e) {
        e.preventDefault();
        if (!stripe || !elements) return;

        setPaying(true);
        setPaymentError("");

        const { error, paymentIntent } = await stripe.confirmPayment({
            elements,
            redirect: "if_required",
        });

        if (error) {
            setPaymentError(error.message || "Payment failed. Please try again.");
            setPaying(false);
            return;
        }

        if (paymentIntent && paymentIntent.status === "succeeded") {
            onPaymentSuccess();
        } else {
            setPaymentError("Payment did not complete. Status: " + paymentIntent?.status);
            setPaying(false);
        }
    }

    return (
        <form onSubmit={handlePay} style={{ maxWidth: "460px" }}>
            <h3>Payment Details</h3>
            {paymentError && <p style={{ color: "crimson" }}>{paymentError}</p>}

            <div style={{ marginBottom: "16px" }}>
                <PaymentElement />
            </div>

            <div style={{ display: "flex", gap: "10px" }}>
                <button type="submit" disabled={!stripe || paying}>
                    {paying ? "Processing..." : `Pay $${Number(totalPrice).toFixed(2)}`}
                </button>
                <button type="button" disabled={paying} onClick={onCancel}>
                    Back
                </button>
            </div>
        </form>
    );
}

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
    const [appliedDiscount, setAppliedDiscount] = useState(null);
    const [codeMessage, setCodeMessage] = useState({ text: "", isError: false });

    const [submitting, setSubmitting] = useState(false);
    const [error, setError] = useState("");

    const [pendingOrder, setPendingOrder] = useState(null); // { id, totalPrice, discountCode, clientSecret }
    const [paymentCompleted, setPaymentCompleted] = useState(false);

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

    async function handleProceedToPayment(e) {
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
                throw new Error(await extractMessage(res, "Failed to start checkout."));
            }

            const order = await res.json();
            setPendingOrder(order);
        } catch (err) {
            setError(err.message);
        } finally {
            setSubmitting(false);
        }
    }

    function handlePaymentSuccess() {
        setPaymentCompleted(true);
        // Give the Stripe webhook a moment to clear the cart in the database, then refresh cart state
        setTimeout(() => {
            onOrderPlaced();
        }, 1200);
    }

    if (paymentCompleted && pendingOrder) {
        return (
            <section>
                <h2>Payment Successful!</h2>
                <p>Thank you, {user.username}. Your order <strong>#{pendingOrder.id}</strong> has been paid.</p>
                <p>Total Charged: <strong>${Number(pendingOrder.totalPrice).toFixed(2)}</strong></p>
                {pendingOrder.discountCode && <p>Discount Applied: {pendingOrder.discountCode}</p>}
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

            {/* Step 2: Stripe Payment Form */}
            {pendingOrder?.clientSecret ? (
                <Elements
                    stripe={stripePromise}
                    options={{ clientSecret: pendingOrder.clientSecret }}
                >
                    <StripePaymentForm
                        totalPrice={pendingOrder.totalPrice}
                        onPaymentSuccess={handlePaymentSuccess}
                        onCancel={() => setPendingOrder(null)}
                    />
                </Elements>
            ) : (
                <>
                    {/* Step 1: Discount Code & Shipping Address */}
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

                    <form onSubmit={handleProceedToPayment}>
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
                                    Save this address for future orders
                                </label>
                            </div>
                        )}

                        <button type="submit" disabled={submitting}>
                            {submitting ? "Preparing Payment..." : `Continue to Payment ($${finalTotal.toFixed(2)})`}
                        </button>
                    </form>
                </>
            )}
        </section>
    );
}