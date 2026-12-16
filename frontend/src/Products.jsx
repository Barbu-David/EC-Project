import { useState } from "react";
import { api, formatPrice } from "./api";
import { useFetch } from "./useFetch";

const EMPTY_FORM = { name: "", description: "", price: "", stock: "0", categoryId: "", images: [] };

// A9: product management with image upload.
export default function Products() {
    const { data: products, reload } = useFetch("/api/products");
    const { data: categories } = useFetch("/api/categories");
    const [form, setForm] = useState(EMPTY_FORM);
    const [editingId, setEditingId] = useState(null);
    const [error, setError] = useState("");
    const [uploading, setUploading] = useState(false);

    function edit(p) {
        setEditingId(p.id);
        setForm({
            name: p.name,
            description: p.description,
            price: (p.priceCents / 100).toFixed(2),
            stock: String(p.stock),
            categoryId: p.categoryId ? String(p.categoryId) : "",
            images: p.images,
        });
        setError("");
        window.scrollTo(0, 0);
    }

    function cancel() {
        setEditingId(null);
        setForm(EMPTY_FORM);
    }

    async function uploadImage(e) {
        const file = e.target.files[0];
        e.target.value = "";
        if (!file) return;
        setError("");
        setUploading(true);
        try {
            const body = new FormData();
            body.append("file", file);
            const { url } = await api("/api/admin/images", { method: "POST", body });
            setForm((f) => ({ ...f, images: [...f.images, url] }));
        } catch (err) {
            setError(err.message);
        } finally {
            setUploading(false);
        }
    }

    async function save(e) {
        e.preventDefault();
        setError("");
        try {
            await api(editingId ? `/api/products/${editingId}` : "/api/products", {
                method: editingId ? "PUT" : "POST",
                body: {
                    name: form.name,
                    description: form.description,
                    priceCents: Math.round(Number(form.price) * 100),
                    stock: Number(form.stock),
                    categoryId: form.categoryId ? Number(form.categoryId) : null,
                    images: form.images,
                },
            });
            cancel();
            reload();
        } catch (err) {
            setError(err.message);
        }
    }

    async function remove(p) {
        if (!window.confirm(`Delete "${p.name}"?`)) return;
        setError("");
        try {
            await api(`/api/products/${p.id}`, { method: "DELETE" });
            reload();
        } catch (err) {
            setError(err.message);
        }
    }

    return (
        <section>
            <form className="stacked-form wide" onSubmit={save}>
                <h2>{editingId ? "Edit product" : "Add a product"}</h2>
                {error && <p className="error">{error}</p>}
                <label>
                    Name
                    <input required maxLength={255} value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
                </label>
                <label>
                    Description
                    <textarea required maxLength={2000} rows={3} value={form.description}
                              onChange={(e) => setForm({ ...form, description: e.target.value })} />
                </label>
                <div className="row">
                    <label>
                        Price ($)
                        <input type="number" min="0" step="0.01" required value={form.price}
                               onChange={(e) => setForm({ ...form, price: e.target.value })} />
                    </label>
                    <label>
                        Stock
                        <input type="number" min="0" step="1" required value={form.stock}
                               onChange={(e) => setForm({ ...form, stock: e.target.value })} />
                    </label>
                    <label>
                        Category
                        <select value={form.categoryId} onChange={(e) => setForm({ ...form, categoryId: e.target.value })}>
                            <option value="">None</option>
                            {categories?.map((c) => <option key={c.id} value={c.id}>{c.name}</option>)}
                        </select>
                    </label>
                </div>

                <div>
                    Images
                    <div className="image-list">
                        {form.images.map((url) => (
                            <figure key={url}>
                                <img src={url} alt="" />
                                <button type="button" className="link-button"
                                        onClick={() => setForm({ ...form, images: form.images.filter((u) => u !== url) })}>
                                    Remove
                                </button>
                            </figure>
                        ))}
                    </div>
                    <label className="inline">
                        Upload (JPEG, PNG or WebP, max 5 MB)
                        <input type="file" accept="image/jpeg,image/png,image/webp" disabled={uploading} onChange={uploadImage} />
                    </label>
                </div>

                <div className="actions">
                    {editingId && <button type="button" onClick={cancel}>Cancel</button>}
                    <button type="submit" disabled={uploading}>{editingId ? "Save changes" : "Add product"}</button>
                </div>
            </form>

            <div className="table-wrap">
                <table>
                    <thead>
                    <tr><th></th><th>Name</th><th>Category</th><th>Price</th><th>Stock</th><th></th></tr>
                    </thead>
                    <tbody>
                    {products?.map((p) => (
                        <tr key={p.id}>
                            <td>{p.images[0] && <img className="thumb" src={p.images[0]} alt="" />}</td>
                            <td>{p.name}</td>
                            <td>{p.categoryName ?? "-"}</td>
                            <td>{formatPrice(p.priceCents)}</td>
                            <td>{p.stock}</td>
                            <td className="nowrap">
                                <button type="button" onClick={() => edit(p)}>Edit</button>{" "}
                                <button type="button" onClick={() => remove(p)}>Delete</button>
                            </td>
                        </tr>
                    ))}
                    </tbody>
                </table>
            </div>
        </section>
    );
}
