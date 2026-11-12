import { useEffect, useState } from "react";
import ProductImages from "./ProductImages";




const API = "http://localhost:8080/api/products";
const empty = {
    name: "", description: "", price: "", stock: "0", images: ""
};

async function request(url, options) {
    const r = await fetch(url, options);
    if (!r.ok) throw new Error(`Request failed: ${r.status}`);
    return r.status === 204 ? null : r.json();
}

export default function Products() {
    const [products, setProducts] = useState([]);
    const [form, setForm] = useState(empty);
    const [editing, setEditing] = useState(null);
    const [error, setError] = useState("");

    async function refresh() {
        setProducts(await request(API));
    }

    useEffect(() => {
        refresh().catch(e => setError(e.message));
    }, []);

    function edit(p) {
        setEditing(p.id);
        setForm({
            name: p.name,
            description: p.description,
            price: (p.priceCents / 100).toFixed(2),
            stock: String(p.stock),
            images: (p.images || []).join(", ")
        });
        
    }

    async function save(e) {
        e.preventDefault();
        setError("");

        try {
            await request(editing ? `${API}/${editing}` : API, {
                method: editing ? "PUT" : "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({
                    name: form.name,
                    description: form.description,
                    priceCents: Math.round(Number(form.price) * 100),
                    stock: Number(form.stock),
                    images: form.images.split(",").map(s => s.trim()).filter(Boolean)
                })
            });

            setForm(empty);
            setEditing(null);
            await refresh();
        } catch (e) {
            setError(e.message);
        }
    }

    async function remove(id) {
        if (!window.confirm("Delete this product?")) return;

        try {
            await request(`${API}/${id}`, { method: "DELETE" });
            await refresh();
        } catch (e) {
            setError(e.message);
        }
    }

    return (
        <section>
            <h1>Products</h1>

            {error && <p>{error}</p>}

            <form onSubmit={save}>
                <input placeholder="Name" required
                       value={form.name}
                       onChange={e => setForm({ ...form, name: e.target.value })} />

                <input placeholder="Description" required
                       value={form.description}
                       onChange={e => setForm({ ...form, description: e.target.value })} />

                <input type="number" placeholder="Price" min="0" step="0.01" required
                       value={form.price}
                       onChange={e => setForm({ ...form, price: e.target.value })} />

                <input type="number" placeholder="Stock" min="0" step="1" required
                       value={form.stock}
                       onChange={e => setForm({ ...form, stock: e.target.value })} />
                <input placeholder="JPEG image URLs (comma separated)"
                        value={form.images}
                        onChange={e => setForm({...form, images: e.target.value})}/>

                <button>{editing ? "Update" : "Add"}</button>
                {editing && <button type="button" onClick={() => {
                    setEditing(null);
                    setForm(empty);
                }}>Cancel</button>}
            </form>

            <table>
                <thead>
                <tr>
                    <th>Name</th>
                    <th>Description</th>
                    <th>Price</th>
                    <th>Stock</th>
                    <th>Images</th>
                    <th>Actions</th>
                </tr>
                </thead>
                <tbody>
                {products.map(p => (
                    <tr key={p.id}>
                        <td>{p.name}</td>
                        <td>{p.description}</td>
                        <td>{(p.priceCents / 100).toFixed(2)}</td>
                        <td>{p.stock}</td>
                    
                        <td><ProductImages images={p.images} /></td>
                        <td>
                            <button onClick={() => edit(p)}>Edit</button>
                            <button onClick={() => remove(p.id)}>Delete</button>
                        </td>
                    </tr>
                ))}
                </tbody>
            </table>
        </section>
    );
}