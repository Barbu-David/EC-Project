import { useState } from "react";
import { api } from "./api";
import { useFetch } from "./useFetch";

// A9: category management. A category that still has products cannot be deleted.
export default function AdminCategories() {
    const { data: categories, reload } = useFetch("/api/categories");
    const [name, setName] = useState("");
    const [editing, setEditing] = useState(null); // { id, name }
    const [error, setError] = useState("");

    async function run(action) {
        setError("");
        try {
            await action();
            reload();
        } catch (err) {
            setError(err.message);
        }
    }

    return (
        <section>
            {error && <p className="error">{error}</p>}
            <form className="inline-form" onSubmit={(e) => {
                e.preventDefault();
                run(async () => {
                    await api("/api/categories", { method: "POST", body: { name } });
                    setName("");
                });
            }}>
                <input placeholder="New category" aria-label="New category" required maxLength={60}
                       value={name} onChange={(e) => setName(e.target.value)} />
                <button type="submit">Add</button>
            </form>

            <div className="table-wrap">
                <table>
                    <tbody>
                    {categories?.map((c) => (
                        <tr key={c.id}>
                            <td>
                                {editing?.id === c.id ? (
                                    <form className="inline-form" onSubmit={(e) => {
                                        e.preventDefault();
                                        run(async () => {
                                            await api(`/api/categories/${c.id}`, { method: "PUT", body: { name: editing.name } });
                                            setEditing(null);
                                        });
                                    }}>
                                        <input required maxLength={60} aria-label="Category name" value={editing.name}
                                               onChange={(e) => setEditing({ ...editing, name: e.target.value })} />
                                        <button type="submit">Save</button>
                                        <button type="button" onClick={() => setEditing(null)}>Cancel</button>
                                    </form>
                                ) : c.name}
                            </td>
                            <td className="nowrap">
                                <button type="button" onClick={() => setEditing({ id: c.id, name: c.name })}>Rename</button>{" "}
                                <button type="button" onClick={() => {
                                    if (window.confirm(`Delete "${c.name}"?`)) {
                                        run(() => api(`/api/categories/${c.id}`, { method: "DELETE" }));
                                    }
                                }}>Delete</button>
                            </td>
                        </tr>
                    ))}
                    </tbody>
                </table>
            </div>
        </section>
    );
}
