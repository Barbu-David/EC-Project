import { useState } from "react";
import { api, formatDate } from "./api";
import { useFetch } from "./useFetch";
import Link from "./Link";

// B3: hidden reviews disappear from the product page and from the average rating.
export default function AdminReviews() {
    const { data: reviews, reload } = useFetch("/api/admin/reviews");
    const [error, setError] = useState("");

    async function setHidden(review, hidden) {
        setError("");
        try {
            await api(`/api/admin/reviews/${review.id}/hidden?hidden=${hidden}`, { method: "PUT" });
            reload();
        } catch (err) {
            setError(err.message);
        }
    }

    return (
        <section>
            {error && <p className="error">{error}</p>}
            {reviews?.length === 0 && <p>No reviews yet.</p>}
            <div className="table-wrap">
                <table>
                    <tbody>
                    {reviews?.map((r) => (
                        <tr key={r.id} className={r.hidden ? "hidden-row" : ""}>
                            <td>
                                <Link to={`/products/${r.productId}`}>{r.productName}</Link><br />
                                <small className="muted">{r.username}, {formatDate(r.createdAt)}</small>
                            </td>
                            <td className="nowrap">{"★".repeat(r.rating)}</td>
                            <td>{r.comment}</td>
                            <td>
                                <button type="button" onClick={() => setHidden(r, !r.hidden)}>{r.hidden ? "Show" : "Hide"}</button>
                            </td>
                        </tr>
                    ))}
                    </tbody>
                </table>
            </div>
        </section>
    );
}
