// A tiny router: the address bar is the source of truth for which page is shown and,
// in the catalogue, for the search, filters, sort and page (A1, B1).
import { useSyncExternalStore } from "react";

const listeners = new Set();

function subscribe(listener) {
    listeners.add(listener);
    window.addEventListener("popstate", listener); // browser back / forward
    return () => {
        listeners.delete(listener);
        window.removeEventListener("popstate", listener);
    };
}

function currentUrl() {
    return window.location.pathname + window.location.search;
}

// replace: true changes the URL without adding a history entry
export function navigate(url, { replace = false } = {}) {
    if (url === currentUrl()) return;
    window.history[replace ? "replaceState" : "pushState"](null, "", url);
    listeners.forEach((listener) => listener());
    if (!replace) window.scrollTo(0, 0);
}

// Returns { path: "/products/3", search: "?q=clock" } and re-renders when the URL changes.
export function useLocation() {
    const url = useSyncExternalStore(subscribe, currentUrl);
    const queryStart = url.indexOf("?");
    return queryStart === -1
        ? { path: url, search: "" }
        : { path: url.slice(0, queryStart), search: url.slice(queryStart) };
}
