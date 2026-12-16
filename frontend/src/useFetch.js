import { useCallback, useEffect, useState } from "react";
import { api } from "./api";

// Loads JSON from the API whenever `url` changes (url = null: load nothing).
// While a new url loads, `data` still holds the previous result and `loading` is true.
export function useFetch(url) {
    const [result, setResult] = useState({ url: null, data: null, error: "" });
    const [version, setVersion] = useState(0);

    useEffect(() => {
        if (!url) return;
        const controller = new AbortController();
        api(url, { signal: controller.signal })
            .then((data) => setResult({ url, data, error: "" }))
            .catch((err) => {
                if (err.name !== "AbortError") setResult({ url, data: null, error: err.message });
            });
        return () => controller.abort(); // a newer request replaces this one
    }, [url, version]);

    const reload = useCallback(() => setVersion((v) => v + 1), []);
    return { data: result.data, error: result.error, loading: Boolean(url) && result.url !== url, reload };
}
