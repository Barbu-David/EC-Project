// Small fetch wrapper used by every page. Requests go to the same origin (/api/...), so the
// session cookie set at login is sent automatically. On an error it throws an ApiError with
// the server's message (see ApiExceptionHandler in the backend).

export class ApiError extends Error {
    constructor(message, status) {
        super(message);
        this.status = status;
    }
}

function readCookie(name) {
    const cookie = document.cookie.split("; ").find((c) => c.startsWith(name + "="));
    return cookie ? decodeURIComponent(cookie.slice(name.length + 1)) : null;
}

// A10: requests that change data must send the CSRF token from the XSRF-TOKEN cookie in a header.
async function csrfToken() {
    if (!readCookie("XSRF-TOKEN")) {
        await fetch("/api/auth/csrf"); // the server sets the cookie
    }
    return readCookie("XSRF-TOKEN");
}

// body: a plain object (sent as JSON) or FormData (file upload)
export async function api(path, { method = "GET", body, signal } = {}) {
    const headers = {};
    if (method !== "GET") {
        headers["X-XSRF-TOKEN"] = await csrfToken();
    }
    let payload;
    if (body instanceof FormData) {
        payload = body;
    } else if (body !== undefined) {
        headers["Content-Type"] = "application/json";
        payload = JSON.stringify(body);
    }

    const res = await fetch(path, { method, headers, body: payload, signal, credentials: "same-origin" });

    if (!res.ok) {
        const data = await res.json().catch(() => null);
        const message = data?.message
            || (res.status === 401 ? "Please log in."
                : res.status === 403 ? "You are not allowed to do this."
                    : res.status === 413 ? "The file is too large (at most 5 MB)."
                    : `Request failed (${res.status})`);
        throw new ApiError(message, res.status);
    }
    if (res.status === 204) return null;
    const text = await res.text();
    return text ? JSON.parse(text) : null;
}

export function formatPrice(cents) {
    return `$${(cents / 100).toFixed(2)}`;
}

export function formatDate(isoDateTime) {
    return new Date(isoDateTime).toLocaleString(undefined, { dateStyle: "medium", timeStyle: "short" });
}

export function formatAddress(a) {
    return `${a.street} ${a.houseNumber}${a.apartment ? `, Apt ${a.apartment}` : ""}, ${a.postalCode} ${a.city}, ${a.country}`;
}

export const ORDER_STATUS_LABELS = {
    NEW: "New (awaiting payment)",
    PAID: "Paid",
    SHIPPED: "Shipped",
    DELIVERED: "Delivered",
    CANCELLED: "Cancelled",
};
