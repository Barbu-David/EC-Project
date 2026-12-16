import { useState } from "react";
import { loadStripe } from "@stripe/stripe-js";
import { Elements, PaymentElement, useElements, useStripe } from "@stripe/react-stripe-js";
import { api, formatAddress, formatPrice } from "./api";
import { navigate } from "./router";
import { useFetch } from "./useFetch";
import AddressFields from "./AddressFields";
import Link from "./Link";
import Totals from "./Totals";

const STRIPE_KEY = import.meta.env.VITE_STRIPE_PUBLISHABLE_KEY;
const stripePromise = STRIPE_KEY ? loadStripe(STRIPE_KEY) : null;

const STEPS = ["Address", "Delivery", "Summary", "Payment"];
const EMPTY_ADDRESS = { country: "", city: "", postalCode: "", street: "", houseNumber: "", apartment: "" };

// A5: address -> delivery -> summary (with discount code) -> payment -> confirmation page.
export default function Checkout({ cart }) {
    const [step, setStep] = useState(0);
    const { data: savedAddresses } = useFetch("/api/addresses");
    const { data: deliveryMethods } = useFetch("/api/orders/delivery-methods");

    const [addressChoice, setAddressChoice] = useState(null); // a saved address id or "new"
    const [newAddress, setNewAddress] = useState(EMPTY_ADDRESS);
    const [saveAddress, setSaveAddress] = useState(true);
    const [delivery, setDelivery] = useState("STANDARD");
    const [codeInput, setCodeInput] = useState("");
    const [quote, setQuote] = useState(null);
    const [payment, setPayment] = useState(null); // { orderId, totalCents, clientSecret }
    const [error, setError] = useState("");
    const [busy, setBusy] = useState(false);

    // default to the first saved address once they are loaded
    const chosenAddress = addressChoice ?? (savedAddresses?.length ? String(savedAddresses[0].id) : "new");

    // the summary is always calculated by the server (A3/A5), including delivery and discount
    async function loadQuote(code) {
        setError("");
        try {
            setQuote(await api("/api/orders/quote", { method: "POST", body: { deliveryMethod: delivery, discountCode: code } }));
            return true;
        } catch (err) {
            setError(err.message);
            return false;
        }
    }

    async function startPayment() {
        setError("");
        setBusy(true);
        try {
            setPayment(await api("/api/orders/checkout", {
                method: "POST",
                body: {
                    savedAddressId: chosenAddress === "new" ? null : Number(chosenAddress),
                    newAddress: chosenAddress === "new" ? newAddress : null,
                    saveAddress: chosenAddress === "new" && saveAddress,
                    deliveryMethod: delivery,
                    discountCode: quote?.discountCode ?? null,
                },
            }));
            setStep(3);
        } catch (err) {
            setError(err.message);
        } finally {
            setBusy(false);
        }
    }

    if (!payment && (!cart || cart.items.length === 0)) {
        return <section><h1>Checkout</h1><p>Your cart is empty. <Link to="/">Continue shopping</Link></p></section>;
    }

    return (
        <section className="checkout">
            <h1>Checkout</h1>
            <ol className="steps">
                {STEPS.map((name, i) => <li key={name} className={i === step ? "active" : i < step ? "done" : ""}>{name}</li>)}
            </ol>
            {error && <p className="error">{error}</p>}

            {step === 0 && (
                <form className="stacked-form" onSubmit={(e) => { e.preventDefault(); setStep(1); }}>
                    <h2>Delivery address</h2>
                    {savedAddresses?.map((a) => (
                        <label key={a.id} className="inline">
                            <input type="radio" name="address" checked={chosenAddress === String(a.id)}
                                   onChange={() => setAddressChoice(String(a.id))} />
                            {formatAddress(a)}
                        </label>
                    ))}
                    <label className="inline">
                        <input type="radio" name="address" checked={chosenAddress === "new"} onChange={() => setAddressChoice("new")} />
                        A new address
                    </label>
                    {chosenAddress === "new" && (
                        <>
                            <AddressFields address={newAddress} onChange={setNewAddress} />
                            <label className="inline">
                                <input type="checkbox" checked={saveAddress} onChange={(e) => setSaveAddress(e.target.checked)} />
                                Save this address in my account
                            </label>
                        </>
                    )}
                    <div className="actions">
                        <Link to="/cart">Back to cart</Link>
                        <button type="submit">Continue</button>
                    </div>
                </form>
            )}

            {step === 1 && (
                <form className="stacked-form" onSubmit={async (e) => {
                    e.preventDefault();
                    if (await loadQuote(quote?.discountCode ?? null)) setStep(2);
                }}>
                    <h2>Delivery method</h2>
                    {deliveryMethods?.map((m) => (
                        <label key={m.code} className="inline">
                            <input type="radio" name="delivery" checked={delivery === m.code} onChange={() => setDelivery(m.code)} />
                            {m.label}: <strong>{formatPrice(m.costCents)}</strong>
                        </label>
                    ))}
                    <div className="actions">
                        <button type="button" onClick={() => setStep(0)}>Back</button>
                        <button type="submit">Continue</button>
                    </div>
                </form>
            )}

            {step === 2 && (
                <div className="stacked-form">
                    <h2>Order summary</h2>
                    <ul className="summary">
                        {cart.items.map((item) => (
                            <li key={item.productId}>
                                <span>{item.quantity} x {item.productName}</span>
                                <span>{formatPrice(item.lineTotalCents)}</span>
                            </li>
                        ))}
                    </ul>
                    <p className="muted">
                        Ship to: {chosenAddress === "new"
                            ? formatAddress(newAddress)
                            : formatAddress(savedAddresses.find((a) => String(a.id) === chosenAddress))}
                    </p>

                    <form className="inline-form" onSubmit={(e) => { e.preventDefault(); loadQuote(codeInput.trim() || null); }}>
                        <input placeholder="Discount code" aria-label="Discount code" maxLength={30}
                               value={codeInput} onChange={(e) => setCodeInput(e.target.value)} />
                        <button type="submit">Apply</button>
                    </form>

                    {quote && <Totals totals={quote} />}

                    <div className="actions">
                        <button type="button" onClick={() => setStep(1)}>Back</button>
                        <button type="button" disabled={!quote || busy} onClick={startPayment}>
                            {busy ? "Please wait..." : "Continue to payment"}
                        </button>
                    </div>
                </div>
            )}

            {step === 3 && payment && (
                stripePromise ? (
                    <Elements stripe={stripePromise} options={{ clientSecret: payment.clientSecret }}>
                        <PaymentForm payment={payment} />
                    </Elements>
                ) : (
                    <p className="error">Payments are not configured: set VITE_STRIPE_PUBLISHABLE_KEY (see README).</p>
                )
            )}
        </section>
    );
}

// A6: Stripe test mode. The order only becomes PAID when Stripe's webhook reaches the server;
// the confirmation page waits for that.
function PaymentForm({ payment }) {
    const stripe = useStripe();
    const elements = useElements();
    const [paying, setPaying] = useState(false);
    const [error, setError] = useState("");
    const orderUrl = `/orders/${payment.orderId}`;

    async function handlePay(e) {
        e.preventDefault();
        if (!stripe || !elements) return;
        setPaying(true);
        setError("");
        const result = await stripe.confirmPayment({
            elements,
            redirect: "if_required",
            confirmParams: { return_url: window.location.origin + orderUrl },
        });
        if (result.error) {
            // the order stays unpaid; the customer can try another card
            setError(result.error.message || "The payment failed. Please try again.");
            setPaying(false);
            return;
        }
        navigate(orderUrl);
    }

    return (
        <form className="stacked-form" onSubmit={handlePay}>
            <h2>Payment for order #{payment.orderId}</h2>
            <p className="muted">Test mode: use card 4242 4242 4242 4242, any future date and any CVC.</p>
            {error && <p className="error">{error}</p>}
            <PaymentElement />
            <button type="submit" disabled={!stripe || paying}>
                {paying ? "Processing..." : `Pay ${formatPrice(payment.totalCents)}`}
            </button>
        </form>
    );
}
