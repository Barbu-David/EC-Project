import { useEffect, useState } from "react";

export default function Catalogue({ onAddToCart }) {
    const [products, setProducts] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [feedback, setFeedback] = useState({ text: "", isError: false });

    useEffect(() => {
        fetch("/api/products")
            .then((res) => {
                if (!res.ok) throw new Error("Failed to load products");
                return res.json();
            })
            .then((data) => setProducts(data))
            .catch((err) => setError(err.message))
            .finally(() => setLoading(false));
    }, []);

    async function handleAdd(product) {
        setFeedback({ text: "", isError: false });
        try {
            await onAddToCart(product.id, 1);
            setFeedback({ text: `Added "${product.name}" to cart.`, isError: false });
        } catch (err) {
            setFeedback({ text: err.message, isError: true });
        }
    }

    if (loading) return <p>Loading catalogue...</p>;
    if (error) return <p style={{ color: "red" }}>{error}</p>;

    return (
        <section>
            <h2>Catalogue</h2>
            {feedback.text && (
                <p style={{ color: feedback.isError ? "crimson" : "green", overflowWrap: "anywhere" }}>
                    {feedback.text}
                </p>
            )}

            {products.length === 0 ? (
                <p>No products available yet.</p>
            ) : (
                <div style={{ display: "grid", gap: "16px", gridTemplateColumns: "repeat(auto-fill, minmax(220px, 1fr))" }}>
                    {products.map((product) => (
                        <div
                            key={product.id}
                            style={{ border: "1px solid #ccc", padding: "12px", borderRadius: "6px" }}
                        >
                            {product.images?.length > 0 && (
                                <img
                                    src={product.images[0]}
                                    alt={product.name}
                                    style={{ width: "100%", height: "150px", objectFit: "cover", marginBottom: "8px" }}
                                />
                            )}
                            <h3>{product.name}</h3>
                            <p>{product.description}</p>
                            <p><strong>${(product.priceCents / 100).toFixed(2)}</strong></p>
                            <p>{product.stock > 0 ? `In stock: ${product.stock}` : "Out of stock"}</p>
                            <button
                                disabled={product.stock <= 0}
                                onClick={() => handleAdd(product)}
                            >
                                Add to Cart
                            </button>
                        </div>
                    ))}
                </div>
            )}
        </section>
    );
}