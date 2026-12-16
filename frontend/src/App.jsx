import { useEffect, useState } from "react";
import "./App.css";
import { api } from "./api";
import { navigate, useLocation } from "./router";
import Link from "./Link";
import SearchBar from "./SearchBar";
import Catalogue from "./Catalogue";
import ProductPage from "./ProductPage";
import Cart from "./Cart";
import Checkout from "./Checkout";
import Orders from "./Orders";
import OrderPage from "./OrderPage";
import Login from "./Login";
import Register from "./Register";
import Profile from "./Profile";
import AdminPanel from "./AdminPanel";

export default function App() {
    const { path, search } = useLocation();
    const [currentUser, setCurrentUser] = useState(null);
    const [sessionChecked, setSessionChecked] = useState(false);
    const [cart, setCart] = useState(null);

    // On load: if the server session is still valid we are logged in (load the user's saved cart);
    // otherwise restore the guest cart whose id is kept in localStorage.
    useEffect(() => {
        async function restore() {
            try {
                setCurrentUser(await api("/api/auth/me"));
                setCart(await api("/api/carts/me"));
                return;
            } catch {
                // not logged in
            }
            const guestCartId = localStorage.getItem("cartId");
            if (!guestCartId) return;
            try {
                setCart(await api(`/api/carts/${guestCartId}`));
            } catch {
                localStorage.removeItem("cartId");
            }
        }
        restore().finally(() => setSessionChecked(true));
    }, []);

    // ---------------------------------------------------------------- cart (A3)

    async function cartId() {
        if (cart?.id) return cart.id;
        // logged in: the user's own cart; guest: a new cart whose id is remembered in this browser
        const created = currentUser ? await api("/api/carts/me") : await api("/api/carts", { method: "POST" });
        if (!currentUser) localStorage.setItem("cartId", String(created.id));
        setCart(created);
        return created.id;
    }

    async function addToCart(productId, quantity = 1) {
        const id = await cartId();
        setCart(await api(`/api/carts/${id}/items`, { method: "POST", body: { productId, quantity } }));
    }

    async function updateQuantity(productId, quantity) {
        setCart(await api(`/api/carts/${cart.id}/items/${productId}?quantity=${quantity}`, { method: "PUT" }));
    }

    async function removeItem(productId) {
        setCart(await api(`/api/carts/${cart.id}/items/${productId}`, { method: "DELETE" }));
    }

    async function reloadCart() {
        if (currentUser) setCart(await api("/api/carts/me"));
    }

    // ---------------------------------------------------------------- session (A4)

    async function handleLogin(user, next) {
        setCurrentUser(user);
        const guestCartId = localStorage.getItem("cartId");
        try {
            // what was added as a guest joins the cart saved in the account
            setCart(guestCartId
                ? await api(`/api/carts/${guestCartId}/attach`, { method: "POST" })
                : await api("/api/carts/me"));
        } catch {
            // stay logged in even if the cart could not be loaded
        }
        localStorage.removeItem("cartId");
        navigate(next || "/");
    }

    async function handleLogout() {
        try {
            await api("/api/auth/logout", { method: "POST" });
        } catch {
            // the session may already be gone
        }
        setCurrentUser(null);
        setCart(null); // the cart stays saved on the server for the next login
        navigate("/");
    }

    // ---------------------------------------------------------------- pages

    function page() {
        const [, section, id] = path.split("/"); // "/orders/5" -> ["", "orders", "5"]
        const loginFirst = <Login next={path + search} onLogin={handleLogin} />;

        switch (section) {
            case "":
                return <Catalogue search={search} onAddToCart={addToCart} />;
            case "products":
                return <ProductPage key={id} productId={id} user={currentUser} onAddToCart={addToCart} />;
            case "cart":
                return <Cart cart={cart} onUpdateQuantity={updateQuantity} onRemoveItem={removeItem} />;
            case "checkout":
                return currentUser ? <Checkout cart={cart} /> : loginFirst;
            case "orders":
                if (!currentUser) return loginFirst;
                return id ? <OrderPage key={id} orderId={id} onPaymentConfirmed={reloadCart} /> : <Orders />;
            case "account":
                return currentUser ? <Profile user={currentUser} onUpdateUser={setCurrentUser} /> : loginFirst;
            case "login":
                return <Login next={new URLSearchParams(search).get("next")} onLogin={handleLogin} />;
            case "register":
                return <Register />;
            case "admin":
                if (!currentUser) return loginFirst;
                return currentUser.isAdmin ? <AdminPanel currentUser={currentUser} /> : <p>Administrators only.</p>;
            default:
                return <p>Page not found. <Link to="/">Back to the shop</Link></p>;
        }
    }

    const query = path === "/" ? new URLSearchParams(search).get("q") ?? "" : "";

    return (
        <>
            <header className="site-header">
                <Link to="/" className="logo">♞ Chess Corner</Link>
                <SearchBar query={query} onSearch={(q) => navigate(q ? `/?q=${encodeURIComponent(q)}` : "/")} />
                <nav className="main-nav">
                    <Link to="/cart">Cart ({cart?.totalItems ?? 0})</Link>
                    {currentUser ? (
                        <>
                            <Link to="/orders">My orders</Link>
                            <Link to="/account">{currentUser.username}</Link>
                            {currentUser.isAdmin && <Link to="/admin">Admin</Link>}
                            <button type="button" className="link-button" onClick={handleLogout}>Log out</button>
                        </>
                    ) : (
                        <>
                            <Link to="/login">Log in</Link>
                            <Link to="/register">Register</Link>
                        </>
                    )}
                </nav>
            </header>
            <main>{sessionChecked ? page() : <p>Loading...</p>}</main>
        </>
    );
}
