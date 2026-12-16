import { useState } from "react";

// Product page gallery: one large image and clickable thumbnails.
export default function ProductImages({ images, name }) {
    const [selected, setSelected] = useState(0);
    if (images.length === 0) return <div className="gallery-main placeholder">No image</div>;

    return (
        <div className="gallery">
            <img className="gallery-main" src={images[selected]} alt={name} />
            {images.length > 1 && (
                <div className="gallery-thumbs">
                    {images.map((url, i) => (
                        <button key={url} type="button" className={i === selected ? "active" : ""}
                                onClick={() => setSelected(i)} aria-label={`Image ${i + 1}`}>
                            <img src={url} alt="" />
                        </button>
                    ))}
                </div>
            )}
        </div>
    );
}
