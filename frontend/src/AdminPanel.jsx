import { useState } from "react";
import Products from "./Products";
import AdminUsers from "./AdminUsers";
import AdminOrders from "./AdminOrders";

export default function AdminPanel() {
    const [tab, setTab] = useState("products"); // 'products' | 'users' | 'orders'

    return (
        <section>
            <h1>Admin Panel</h1>
            <div style={{ display: "flex", gap: "8px", marginBottom: "16px" }}>
                <button onClick={() => setTab("products")} disabled={tab === "products"}>
                    Products
                </button>
                <button onClick={() => setTab("users")} disabled={tab === "users"}>
                    Users
                </button>
                <button onClick={() => setTab("orders")} disabled={tab === "orders"}>
                    Orders
                </button>
            </div>

            {tab === "products" && <Products />}
            {tab === "users" && <AdminUsers />}
            {tab === "orders" && <AdminOrders />}
        </section>
    );
}