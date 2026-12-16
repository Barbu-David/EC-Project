import { navigate } from "./router";

// A normal link (ctrl/cmd-click still opens a new tab) that changes page without reloading.
export default function Link({ to, children, ...props }) {
    function handleClick(e) {
        if (e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) return;
        e.preventDefault();
        navigate(to);
    }
    return <a href={to} onClick={handleClick} {...props}>{children}</a>;
}
