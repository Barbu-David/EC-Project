import { navigate, useLocation } from "./router";
import AdminDashboard from "./AdminDashboard";
import Products from "./Products";
import AdminCategories from "./AdminCategories";
import AdminOrders from "./AdminOrders";
import AdminDiscountCodes from "./AdminDiscountCodes";
import AdminReviews from "./AdminReviews";
import AdminUsers from "./AdminUsers";

// A9 administration. Every /api/admin call is also checked on the server (ROLE_ADMIN).
const TABS = [
    ["dashboard", "Sales"],
    ["orders", "Orders"],
    ["products", "Products"],
    ["categories", "Categories"],
    ["codes", "Discount codes"],
    ["reviews", "Reviews"],
    ["users", "Users"],
];

export default function AdminPanel({ currentUser }) {
    const tab = new URLSearchParams(useLocation().search).get("tab") ?? "dashboard";

    return (
        <section>
            <h1>Administration</h1>
            <nav className="tabs">
                {TABS.map(([key, label]) => (
                    <button key={key} type="button" className={tab === key ? "active" : ""}
                            onClick={() => navigate(`/admin?tab=${key}`)}>
                        {label}
                    </button>
                ))}
            </nav>

            {tab === "dashboard" && <AdminDashboard />}
            {tab === "orders" && <AdminOrders />}
            {tab === "products" && <Products />}
            {tab === "categories" && <AdminCategories />}
            {tab === "codes" && <AdminDiscountCodes />}
            {tab === "reviews" && <AdminReviews />}
            {tab === "users" && <AdminUsers currentUser={currentUser} />}
        </section>
    );
}
