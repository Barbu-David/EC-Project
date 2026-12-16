// B3: shows a rating like "★★★★☆ 4.3 (12)".
export default function Stars({ rating, count }) {
    if (rating == null) return <span className="stars muted">No reviews yet</span>;
    const full = Math.round(rating);
    return (
        <span className="stars" aria-label={`Rated ${rating.toFixed(1)} out of 5`}>
            {"★".repeat(full)}{"☆".repeat(5 - full)}{" "}
            <span className="muted">{rating.toFixed(1)}{count != null && ` (${count})`}</span>
        </span>
    );
}
