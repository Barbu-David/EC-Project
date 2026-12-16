import { useEffect, useState } from "react";
import "./App.css";
import Catalogue from "./Catalogue";
import Cart from "./Cart";
import Register from "./Register";
import Login from "./Login";
import Profile from "./Profile";
import Checkout from "./Checkout";
import AdminPanel from "./AdminPanel";
import SearchBar from "./SearchBar";

export default function App() {
    const [view, setView] = useState("catalogue"); // 'catalogue' | 'cart' | 'admin' | 'login' | 'register' | 'profile'
    const [currentUser, setCurrentUser] = useState(null);
    const [cart, setCart] = useState(null);
    const [postLoginView, setPostLoginView] = useState("profile");
    const [searchQuery, setSearchQuery] = useState(
        () => new URLSearchParams(window.location.search).get("q")?.trim() ?? ""
    );

    function handleSearch(query) {
        setSearchQuery(query);
        setView("catalogue");
    }

    // restore guest cart from localStorage on load
    useEffect(() => {
        const savedCartId = localStorage.getItem("cartId");
        if (!savedCartId) return;

        fetch(`/api/carts/${savedCartId}`)
            .then((res) => (res.ok ? res.json() : null))
            .then((data) => {
                if (data) setCart(data);
                else localStorage.removeItem("cartId");
            })
            .catch(() => {});
    }, []);

    // Replace json msg on error
    async function extractErrorMessage(res, fallback) {
        try {
            const data = await res.json();
            if (data?.message) return data.message;
        } catch {
            // Response was not JSON
        }
        return fallback;
    }

    async function ensureCartId() {
        if (cart?.id) return cart.id;

        const url = currentUser ? `/api/carts?userId=${currentUser.id}` : "/api/carts";
        const res = await fetch(url, { method: "POST" });
        if (!res.ok) throw new Error("Could not create cart");
        const created = await res.json();
        setCart(created);
        if (!currentUser) {
            localStorage.setItem("cartId", String(created.id));
        }
        return created.id;
    }

    async function handleAddToCart(productId, quantity = 1) {
        const cartId = await ensureCartId();
        const res = await fetch(`/api/carts/${cartId}/items`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ productId, quantity }),
        });
        if (!res.ok) {
            throw new Error(await extractErrorMessage(res, "Could not add item to cart."));
        }
        setCart(await res.json());
    }

    async function handleUpdateQuantity(productId, quantity) {
        if (!cart?.id) return;
        const res = await fetch(`/api/carts/${cart.id}/items/${productId}?quantity=${quantity}`, {
            method: "PUT",
        });
        if (!res.ok) {
            throw new Error(await extractErrorMessage(res, "Could not update item quantity."));
        }
        setCart(await res.json());
    }

    async function handleRemoveItem(productId) {
        if (!cart?.id) return;
        const res = await fetch(`/api/carts/${cart.id}/items/${productId}`, {
            method: "DELETE",
        });
        if (!res.ok) throw new Error("Failed to remove item");
        setCart(await res.json());
    }

    async function handleLoginSuccess(user) {
        setCurrentUser(user);
        const guestCartId = localStorage.getItem("cartId");

        try {
            const res = guestCartId
                ? await fetch(`/api/carts/${guestCartId}/attach/${user.id}`, { method: "POST" })
                : await fetch(`/api/carts/user/${user.id}`);

            if (res.ok) {
                setCart(await res.json());
                localStorage.removeItem("cartId");
            }
        } catch {
            // Keep user logged in even if cart sync fails
        }

        setView(postLoginView);
        setPostLoginView("profile");
    }

    function handleLogout() {
        setCurrentUser(null);
        setCart(null);
        localStorage.removeItem("cartId");
        setView("catalogue");
    }

    function handleCheckoutClick() {
        if (currentUser) {
            setView("checkout");
        } else {
            setPostLoginView("checkout");
            setView("login");
        }
    }

    async function handleOrderPlaced() {
        if (!currentUser) return;
        const res = await fetch(`/api/carts/user/${currentUser.id}`);
        if (res.ok) setCart(await res.json());
    }

    return (
        <main style={{ width: "min(1000px, 92vw)", margin: "0 auto" }}>
            <nav className="main-nav" style={{ marginBottom: "20px" }}>
                <button onClick={() => setView("catalogue")}>Catalogue</button>
                <button onClick={() => setView("cart")}>
                    Cart ({cart?.totalItems ?? 0})
                </button>
                <button onClick={() => setView("admin")}>Admin panel</button>
                {!currentUser ? (
                    <>
                        <button onClick={() => { setPostLoginView("profile"); setView("login"); }}>
                            Login
                        </button>
                        <button onClick={() => setView("register")}>Register</button>
                    </>
                ) : (
                    <>
                        <button onClick={() => setView("profile")}>
                            Account ({currentUser.username})
                        </button>
                        <button onClick={handleLogout}>Logout</button>
                    </>
                )}
                <SearchBar query={searchQuery} onSearch={handleSearch} />
            </nav>

            <hr />

            {view === "catalogue" && (
                <Catalogue
                    query={searchQuery}
                    onClearSearch={() => setSearchQuery("")}
                    onAddToCart={handleAddToCart}
                />
            )}

            {view === "cart" && (
                <Cart
                    cart={cart}
                    isLoggedIn={Boolean(currentUser)}
                    onUpdateQuantity={handleUpdateQuantity}
                    onRemoveItem={handleRemoveItem}
                    onCheckout={handleCheckoutClick}
                />
            )}

            {view === "checkout" && currentUser && (
                <Checkout
                    user={currentUser}
                    cart={cart}
                    onOrderPlaced={handleOrderPlaced}
                    onBackToCart={() => setView("cart")}
                />
            )}

            {view === "admin" && <AdminPanel />}

            {view === "register" && (
                <Register onRegisterSuccess={() => setView("login")} />
            )}

            {view === "login" && (
                <Login
                    onLoginSuccess={handleLoginSuccess}
                    onGoToRegister={() => setView("register")}
                />
            )}

            {view === "profile" && currentUser && (
                <Profile
                    user={currentUser}
                    onUpdateUser={(updatedUser) => setCurrentUser(updatedUser)}
                />
            )}
        </main>
    );
}