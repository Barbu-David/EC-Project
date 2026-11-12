
import { useState } from "react";

export default function ProductImages({ images = [] }) {
    const [index, setIndex] = useState(0);

    if (!images.length) return <span>No images</span>;

    return (
        <div>
            <img
                src={images[index % images.length]}
                alt="Product"
                style={{ width: 120, height: 120, objectFit: "contain" }}
            />
            <br />
            <button onClick={() =>
                setIndex(i => (i - 1 + images.length) % images.length)
            }>Previous</button>
            <button onClick={() =>
                setIndex(i => (i + 1) % images.length)
            }>Next</button>
            {index + 1} / {images.length}
        </div>
    );
}
