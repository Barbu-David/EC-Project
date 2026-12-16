import { useState } from "react";
import { formatPrice } from "./api";
import { navigate } from "./router";
import { useFetch } from "./useFetch";
import Link from "./Link";
import Stars from "./Stars";

const PAGE_SIZE = 24; // A1: at most 24 products per page

const SORT_OPTIONS = [
    ["name", "Name (A-Z)"],
    ["price_asc", "Price: low to high"],
    ["price_desc", "Price: high to low"],
    ["newest", "Newest first"],
    ["oldest", "Oldest first"],
];

// The catalogue state lives in the URL (B1), so any view can be bookmarked or shared:
// /?q=clock&category=3&minPrice=10&maxPrice=50&inStock=1&sort=price_asc&page=2
// Prices are dollars in the URL and cents in the API; page is 1-based in the URL, 0-based in the API.
function readUrl(search) {
    const params = new URLSearchParams(search);
    const page = Number(params.get("page"));
    const sort = params.get("sort");
    return {
        q: params.get("q") ?? "",
        category: params.get("category") ?? "",
        minPrice: params.get("minPrice") ?? "",
        maxPrice: params.get("maxPrice") ?? "",
        inStock: params.get("inStock") === "1",
        sort: SORT_OPTIONS.some(([value]) => value === sort) ? sort : "name",
        page: Number.isInteger(page) && page > 0 ? page : 1,
    };
}

function toUrl(state) {
    const params = new URLSearchParams();
    if (state.q) params.set("q", state.q);
    if (state.category) params.set("category", state.category);
    if (state.minPrice) params.set("minPrice", state.minPrice);
    if (state.maxPrice) params.set("maxPrice", state.maxPrice);
    if (state.inStock) params.set("inStock", "1");
    if (state.sort !== "name") params.set("sort", state.sort);
    if (state.page > 1) params.set("page", String(state.page));
    const search = params.toString();
    return search ? `/?${search}` : "/";
}

function toCents(dollars) {
    const value = Number(dollars);
    return dollars !== "" && Number.isFinite(value) && value >= 0 ? String(Math.round(value * 100)) : null;
}

function searchApiUrl(state) {
    const params = new URLSearchParams({ page: String(state.page - 1), size: String(PAGE_SIZE), sort: state.sort });
    if (state.q) params.set("q", state.q);
    if (state.category) params.set("category", state.category);
    if (toCents(state.minPrice)) params.set("minPriceCents", toCents(state.minPrice));
    if (toCents(state.maxPrice)) params.set("maxPriceCents", toCents(state.maxPrice));
    if (state.inStock) params.set("inStock", "true");
    return `/api/products/search?${params}`;
}

export default function Catalogue({ search, onAddToCart }) {
    const state = readUrl(search);
    const { data: categories } = useFetch("/api/categories");
    const { data: result, loading, error } = useFetch(searchApiUrl(state));
    const [message, setMessage] = useState({ text: "", isError: false });

    // the price boxes are applied with a button, not on every keystroke
    const [prices, setPrices] = useState({ min: state.minPrice, max: state.maxPrice, from: search });
    if (prices.from !== search) {
        setPrices({ min: state.minPrice, max: state.maxPrice, from: search });
    }

    // any filter change starts again from page 1
    function update(changes) {
        navigate(toUrl({ ...state, page: 1, ...changes }));
    }

    async function handleAdd(product) {
        try {
            await onAddToCart(product.id, 1);
            setMessage({ text: `Added "${product.name}" to the cart.`, isError: false });
        } catch (err) {
            setMessage({ text: err.message, isError: true });
        }
    }

    const products = result?.items ?? [];
    const categoryName = categories?.find((c) => String(c.id) === state.category)?.name;
    const filtersActive = state.category || state.minPrice || state.maxPrice || state.inStock;

    let heading = categoryName ?? "All products";
    if (state.q) heading = `Results for "${state.q}"${categoryName ? ` in ${categoryName}` : ""}`;

    return (
        <section>
            {/* A1: one page per category */}
            <nav className="category-tabs" aria-label="Categories">
                <button type="button" className={state.category ? "" : "active"} onClick={() => update({ category: "" })}>
                    All
                </button>
                {categories?.map((c) => (
                    <button key={c.id} type="button" className={state.category === String(c.id) ? "active" : ""}
                            onClick={() => update({ category: String(c.id) })}>
                        {c.name}
                    </button>
                ))}
            </nav>

            <h1>{heading}</h1>

            <div className="filters" role="group" aria-label="Filters and sorting">
                <form className="price-filter" onSubmit={(e) => {
                    e.preventDefault();
                    update({ minPrice: prices.min.trim(), maxPrice: prices.max.trim() });
                }}>
                    <label>
                        Min $
                        <input type="number" min="0" step="0.01" inputMode="decimal" placeholder="0"
                               value={prices.min} onChange={(e) => setPrices({ ...prices, min: e.target.value })} />
                    </label>
                    <label>
                        Max $
                        <input type="number" min="0" step="0.01" inputMode="decimal" placeholder="any"
                               value={prices.max} onChange={(e) => setPrices({ ...prices, max: e.target.value })} />
                    </label>
                    <button type="submit">Apply</button>
                </form>

                <label className="inline">
                    <input type="checkbox" checked={state.inStock} onChange={(e) => update({ inStock: e.target.checked })} />
                    In stock only
                </label>

                <label>
                    Sort by
                    <select value={state.sort} onChange={(e) => update({ sort: e.target.value })}>
                        {SORT_OPTIONS.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
                    </select>
                </label>

                {(filtersActive || state.q) && <button type="button" onClick={() => navigate("/")}>Clear all</button>}
            </div>

            {message.text && <p className={message.isError ? "error" : "success"}>{message.text}</p>}
            {error && <p className="error">{error}</p>}
            {loading && !result && <p>Loading products...</p>}

            {result && !error && (state.q || filtersActive) && (
                <p className="muted">{result.totalItems} product{result.totalItems === 1 ? "" : "s"} found.</p>
            )}

            {/* a bookmarked page number that no longer exists */}
            {result && !loading && products.length === 0 && result.totalItems > 0 && (
                <p className="empty-state">
                    This page does not exist.{" "}
                    <button type="button" onClick={() => navigate(toUrl({ ...state, page: 1 }))}>Go to page 1</button>
                </p>
            )}

            {/* A2: a clear message when nothing matches */}
            {result && !loading && !error && result.totalItems === 0 && (
                <p className="empty-state" role="status">
                    {state.q
                        ? `No products found for "${state.q}"${filtersActive ? " with these filters" : ""}. Check the spelling or try a shorter word.`
                        : "No products match these filters."}
                </p>
            )}

            <div className={`product-grid${loading ? " loading" : ""}`}>
                {products.map((p) => (
                    <article key={p.id} className="card product-card">
                        <Link to={`/products/${p.id}`} className="product-link">
                            {p.images[0] && <img src={p.images[0]} alt="" loading="lazy" />}
                            <h3>{p.name}</h3>
                        </Link>
                        <Stars rating={p.averageRating} count={p.reviewCount} />
                        <p className="price">{formatPrice(p.priceCents)}</p>
                        <p className={p.stock > 0 ? "muted" : "error"}>{p.stock > 0 ? `${p.stock} in stock` : "Out of stock"}</p>
                        <button type="button" disabled={p.stock <= 0} onClick={() => handleAdd(p)}>Add to cart</button>
                    </article>
                ))}
            </div>

            {result?.totalPages > 1 && (
                <nav className="pagination" aria-label="Pages">
                    <button type="button" disabled={state.page <= 1} onClick={() => navigate(toUrl({ ...state, page: state.page - 1 }))}>
                        Previous
                    </button>
                    <span>Page {state.page} of {result.totalPages}</span>
                    <button type="button" disabled={state.page >= result.totalPages}
                            onClick={() => navigate(toUrl({ ...state, page: state.page + 1 }))}>
                        Next
                    </button>
                </nav>
            )}
        </section>
    );
}
