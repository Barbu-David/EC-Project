import { useState } from "react";

// Search form shown in the navigation bar. Submits the trimmed text to onSearch.
export default function SearchBar({ query, onSearch }) {
    const [text, setText] = useState(query);
    const [lastQuery, setLastQuery] = useState(query);

    // keep the input in sync when the query is changed elsewhere (e.g. "Clear search")
    if (query !== lastQuery) {
        setLastQuery(query);
        setText(query);
    }

    function handleSubmit(e) {
        e.preventDefault();
        onSearch(text.trim());
    }

    return (
        <form role="search" className="search-bar" onSubmit={handleSubmit}>
            <input
                type="search"
                aria-label="Search products by name"
                placeholder="Search products..."
                maxLength={100}
                value={text}
                onChange={(e) => setText(e.target.value)}
            />
            <button type="submit">Search</button>
        </form>
    );
}
