import { useState } from "react";
import { formatPrice } from "./api";
import { useFetch } from "./useFetch";
import Link from "./Link";
import ProductImages from "./ProductImages";
import Reviews from "./Reviews";
import Stars from "./Stars";

// A1: the page of one product.
export default function ProductPage({ productId, user, onAddToCart }) {
    const { data: product, error, reload } = useFetch(`/api/products/${productId}`);
    const [quantity, setQuantity] = useState(1);
    const [message, setMessage] = useState({ text: "", isError: false });

    if (error) return <p className="error">{error}</p>;
    if (!product) return <p>Loading...</p>;

    async function handleAdd(e) {
        e.preventDefault();
        try {
            await onAddToCart(product.id, quantity);
            setMessage({ text: `Added ${quantity} to the cart.`, isError: false });
        } catch (err) {
            setMessage({ text: err.message, isError: true });
        }
    }

    return (
        <section>
            <p className="breadcrumbs">
                <Link to="/">Shop</Link>
                {product.categoryId && <> / <Link to={`/?category=${product.categoryId}`}>{product.categoryName}</Link></>}
            </p>

            <div className="product-page">
                <ProductImages images={product.images} name={product.name} />
                <div>
                    <h1>{product.name}</h1>
                    <Stars rating={product.averageRating} count={product.reviewCount} />
                    <p className="price big">{formatPrice(product.priceCents)}</p>
                    <p className={product.stock > 0 ? "success" : "error"}>
                        {product.stock > 0 ? `In stock (${product.stock} available)` : "Out of stock"}
                    </p>

                    {product.stock > 0 && (
                        <form className="add-to-cart" onSubmit={handleAdd}>
                            <label className="inline">
                                Quantity
                                <input type="number" min="1" max={product.stock} required value={quantity}
                                       onChange={(e) => setQuantity(Number(e.target.value))} />
                            </label>
                            <button type="submit">Add to cart</button>
                        </form>
                    )}
                    {message.text && (
                        <p className={message.isError ? "error" : "success"}>
                            {message.text} {!message.isError && <Link to="/cart">View cart</Link>}
                        </p>
                    )}

                    <p className="description">{product.description}</p>
                </div>
            </div>

            <Reviews productId={product.id} user={user} onReviewed={reload} />
        </section>
    );
}
