import { useState } from "react";
import { formatPrice } from "./api";
import { useFetch } from "./useFetch";

function isoDay(date) {
    return date.toLocaleDateString("en-CA"); // YYYY-MM-DD in local time
}

// B4: daily sales, top 5 products and average order value for a chosen interval.
export default function AdminDashboard() {
    const [range, setRange] = useState(() => {
        const today = new Date();
        const monthAgo = new Date(today.getTime() - 29 * 24 * 60 * 60 * 1000);
        return { from: isoDay(monthAgo), to: isoDay(today) };
    });
    const { data: stats, error } = useFetch(`/api/admin/stats?from=${range.from}&to=${range.to}`);
    const maxRevenue = Math.max(1, ...(stats?.days.map((d) => d.revenueCents) ?? []));

    return (
        <section>
            <div className="filters">
                <label>
                    From
                    <input type="date" required value={range.from} max={range.to}
                           onChange={(e) => e.target.value && setRange({ ...range, from: e.target.value })} />
                </label>
                <label>
                    To
                    <input type="date" required value={range.to} min={range.from}
                           onChange={(e) => e.target.value && setRange({ ...range, to: e.target.value })} />
                </label>
            </div>
            {error && <p className="error">{error}</p>}

            {stats && (
                <>
                    <div className="kpis">
                        <div className="card"><span className="muted">Revenue</span><strong>{formatPrice(stats.revenueCents)}</strong></div>
                        <div className="card"><span className="muted">Paid orders</span><strong>{stats.orderCount}</strong></div>
                        <div className="card"><span className="muted">Average order value</span><strong>{formatPrice(stats.averageOrderValueCents)}</strong></div>
                    </div>

                    <h2>Sales per day</h2>
                    <div className="bar-chart" role="img" aria-label="Revenue per day">
                        {stats.days.map((d) => (
                            <div key={d.date} className="bar"
                                 style={{ height: `${(d.revenueCents / maxRevenue) * 100}%` }}
                                 title={`${d.date}: ${formatPrice(d.revenueCents)} (${d.orderCount} orders)`} />
                        ))}
                    </div>
                    <p className="chart-axis muted"><span>{stats.from}</span><span>{stats.to}</span></p>

                    <h2>Top 5 products</h2>
                    {stats.topProducts.length === 0 ? <p className="muted">No sales in this interval.</p> : (
                        <div className="table-wrap">
                            <table>
                                <thead><tr><th>Product</th><th>Units sold</th><th>Revenue</th></tr></thead>
                                <tbody>
                                {stats.topProducts.map((p) => (
                                    <tr key={p.productId}><td>{p.name}</td><td>{p.unitsSold}</td><td>{formatPrice(p.revenueCents)}</td></tr>
                                ))}
                                </tbody>
                            </table>
                        </div>
                    )}
                </>
            )}
        </section>
    );
}
