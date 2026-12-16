import { useEffect, useState } from "react";

const PAGE_SIZE = 24;

// page is 1-based in the UI and the URL, 0-based in the API
function readPageFromUrl() {
    const page = Number(new URLSearchParams(window.location.search).get("page"));
    return Number.isInteger(page) && page > 0 ? page : 1;
}

function writeUrl(query, page) {
    const params = new URLSearchParams();
    if (query) params.set("q", query);
    if (page > 1) params.set("page", String(page));
    const search = params.toString();
    window.history.replaceState(null, "", search ? `?${search}` : window.location.pathname);
}

export default function Catalogue({ query, onClearSearch, onAddToCart }) {
    const [page, setPage] = useState(readPageFromUrl);
    const [result, setResult] = useState(null);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState("");
    const [feedback, setFeedback] = useState({ text: "", isError: false });
    const [lastQuery, setLastQuery] = useState(query);

    // a new search starts again from page 1
    if (query !== lastQuery) {
        setLastQuery(query);
        setPage(1);
    }

    useEffect(() => {
        writeUrl(query, page);

        const controller = new AbortController();
        const params = new URLSearchParams({ page: String(page - 1), size: String(PAGE_SIZE) });
        if (query) params.set("q", query);

        setLoading(true);
        setError("");
        fetch(`/api/products/search?${params}`, { signal: controller.signal })
            .then(async (res) => {
                if (!res.ok) {
                    const body = await res.json().catch(() => null);
                    throw new Error(body?.message || "Failed to load products");
                }
                return res.json();
            })
            .then((data) => {
                // went past the last page (e.g. stale URL): jump to the last one that exists
                if (data.totalPages > 0 && page > data.totalPages) {
                    setPage(data.totalPages);
                    return;
                }
                setResult(data);
                setLoading(false);
            })
            .catch((err) => {
                if (err.name === "AbortError") return;
                setError(err.message);
                setLoading(false);
            });

        return () => controller.abort();
    }, [query, page]);

    async function handleAdd(product) {
        setFeedback({ text: "", isError: false });
        try {
            await onAddToCart(product.id, 1);
            setFeedback({ text: `Added "${product.name}" to cart.`, isError: false });
        } catch (err) {
            setFeedback({ text: err.message, isError: true });
        }
    }

    function goToPage(newPage) {
        setPage(newPage);
        window.scrollTo({ top: 0 });
    }

    const products = result?.items ?? [];
    const totalPages = result?.totalPages ?? 0;

    return (
        <section>
            <h2>{query ? `Search results for "${query}"` : "Catalogue"}</h2>

            {query && (
                <p className="search-summary">
                    {result && !loading && `${result.totalItems} product${result.totalItems === 1 ? "" : "s"} found. `}
                    <button type="button" onClick={onClearSearch}>Clear search</button>
                </p>
            )}

            {feedback.text && (
                <p style={{ color: feedback.isError ? "crimson" : "green", overflowWrap: "anywhere" }}>
                    {feedback.text}
                </p>
            )}

            {error && <p style={{ color: "red" }}>{error}</p>}

            {loading && !result && <p>Loading catalogue...</p>}

            {result && !error && products.length === 0 && (
                <p className="empty-state" role="status">
                    {query
                        ? `No products found matching "${query}". Check the spelling or try a shorter search.`
                        : "No products available yet."}
                </p>
            )}

            {products.length > 0 && (
                <div
                    style={{
                        display: "grid",
                        gap: "16px",
                        gridTemplateColumns: "repeat(auto-fill, minmax(min(220px, 100%), 1fr))",
                        opacity: loading ? 0.5 : 1,
                    }}
                >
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

            {totalPages > 1 && (
                <nav className="pagination" aria-label="Catalogue pages">
                    <button type="button" disabled={page <= 1 || loading} onClick={() => goToPage(page - 1)}>
                        &lt; Previous
                    </button>
                    <span>Page {page} of {totalPages}</span>
                    <button type="button" disabled={page >= totalPages || loading} onClick={() => goToPage(page + 1)}>
                        Next &gt;
                    </button>
                </nav>
            )}
        </section>
    );
}
