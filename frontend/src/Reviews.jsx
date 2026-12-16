import { useState } from "react";
import { api, formatDate } from "./api";
import { useFetch } from "./useFetch";
import Link from "./Link";
import Stars from "./Stars";

// B3: reviews of a product. Only customers who bought the product can write one (checked on the server).
export default function Reviews({ productId, user, onReviewed }) {
    const { data, reload } = useFetch(`/api/products/${productId}/reviews`);
    const [form, setForm] = useState({ rating: "5", comment: "" });
    const [error, setError] = useState("");

    async function handleSubmit(e) {
        e.preventDefault();
        setError("");
        try {
            await api("/api/reviews", {
                method: "POST",
                body: { productId, rating: Number(form.rating), comment: form.comment },
            });
            setForm({ rating: "5", comment: "" });
            reload();
            onReviewed(); // refresh the average rating at the top of the page
        } catch (err) {
            setError(err.message);
        }
    }

    if (!data) return null;

    return (
        <section className="reviews">
            <h2>Reviews</h2>
            <Stars rating={data.averageRating} count={data.reviewCount} />

            {data.canReview && (
                <form className="stacked-form" onSubmit={handleSubmit}>
                    <h3>Write a review</h3>
                    {error && <p className="error">{error}</p>}
                    <label>
                        Rating
                        <select value={form.rating} onChange={(e) => setForm({ ...form, rating: e.target.value })}>
                            {[5, 4, 3, 2, 1].map((n) => <option key={n} value={n}>{"★".repeat(n)} ({n})</option>)}
                        </select>
                    </label>
                    <label>
                        Comment (optional)
                        <textarea maxLength={1000} rows={3} value={form.comment}
                                  onChange={(e) => setForm({ ...form, comment: e.target.value })} />
                    </label>
                    <button type="submit">Publish review</button>
                </form>
            )}
            {!user && <p className="muted"><Link to={`/login?next=/products/${productId}`}>Log in</Link> to review a product you bought.</p>}

            {data.reviews.map((r) => (
                <article key={r.id} className="review">
                    <p><Stars rating={r.rating} /> <strong>{r.username}</strong> <span className="muted">{formatDate(r.createdAt)}</span></p>
                    {r.comment && <p>{r.comment}</p>}
                </article>
            ))}
        </section>
    );
}
