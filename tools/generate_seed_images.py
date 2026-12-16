"""Draws one simple illustration per seed product (no photos copied from real stores).

Reads backend/ec_proj/src/main/resources/seed/products.txt and writes
backend/ec_proj/src/main/resources/static/images/seed/<slug>.jpg

Run from the repository root (needs Pillow):
    docker run --rm -v "$PWD:/work" -w /work python:3.12-slim \
        sh -c "pip install -q pillow && python tools/generate_seed_images.py"
"""
import hashlib
import re
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parent.parent
RESOURCES = ROOT / "backend/ec_proj/src/main/resources"
OUT = RESOURCES / "static/images/seed"
SIZE = 600
DARK = (45, 35, 30)
LIGHT = (245, 238, 225)


def slug(name):
    """Same rule as DataSeeder.slug()."""
    return re.sub(r"(^-|-$)", "", re.sub(r"[^a-z0-9]+", "-", name.lower()))


def colour(name):
    """A soft background colour that differs per product."""
    h = hashlib.md5(name.encode()).digest()
    return tuple(150 + b % 90 for b in h[:3])


def pawn(d, cx, base, scale, fill):
    r = 28 * scale
    d.ellipse([cx - r, base - 150 * scale, cx + r, base - 150 * scale + 2 * r], fill=fill, outline=DARK, width=4)
    d.polygon([(cx - 22 * scale, base - 100 * scale), (cx + 22 * scale, base - 100 * scale),
               (cx + 45 * scale, base - 20 * scale), (cx - 45 * scale, base - 20 * scale)], fill=fill, outline=DARK, width=4)
    d.rounded_rectangle([cx - 60 * scale, base - 25 * scale, cx + 60 * scale, base], 8, fill=fill, outline=DARK, width=4)


def board(d, x, y, size, n=8):
    cell = size / n
    for row in range(n):
        for col in range(n):
            fill = LIGHT if (row + col) % 2 == 0 else DARK
            d.rectangle([x + col * cell, y + row * cell, x + (col + 1) * cell, y + (row + 1) * cell], fill=fill)


def draw_set(d):
    board(d, 120, 70, 360)
    pawn(d, 300, 400, 1.2, (250, 250, 250))


def draw_book(d):
    d.rounded_rectangle([170, 60, 430, 430], 12, fill=DARK)
    d.rectangle([185, 60, 200, 430], fill=(90, 70, 60))
    board(d, 240, 120, 140, n=4)
    d.rectangle([240, 300, 380, 312], fill=LIGHT)
    d.rectangle([240, 330, 350, 342], fill=LIGHT)


def draw_clock(d):
    d.rounded_rectangle([110, 150, 490, 400], 30, fill=DARK)
    d.rectangle([180, 120, 240, 150], fill=DARK)
    d.rectangle([360, 120, 420, 150], fill=DARK)
    for cx in (210, 390):
        d.ellipse([cx - 75, 200, cx + 75, 350], fill=LIGHT)
        d.line([cx, 275, cx, 220], fill=DARK, width=6)
        d.line([cx, 275, cx + 40, 290], fill=DARK, width=6)


def draw_accessory(d):
    pawn(d, 220, 420, 1.3, DARK)
    pawn(d, 400, 420, 1.0, (250, 250, 250))


DRAWERS = {"Chess Sets": draw_set, "Chess Books": draw_book,
           "Chess Clocks": draw_clock, "Accessories": draw_accessory}


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    font = ImageFont.load_default(size=34)
    lines = (RESOURCES / "seed/products.txt").read_text(encoding="utf-8").splitlines()
    count = 0
    for line in lines:
        if not line.strip() or line.startswith("#"):
            continue
        category, name = line.split("|")[:2]
        img = Image.new("RGB", (SIZE, SIZE), colour(name))
        d = ImageDraw.Draw(img)
        DRAWERS[category](d)
        d.rectangle([0, 470, SIZE, SIZE], fill=(255, 255, 255))
        d.text((SIZE / 2, 535), name, font=font, fill=DARK, anchor="mm")
        img.save(OUT / f"{slug(name)}.jpg", quality=85)
        count += 1
    print(f"wrote {count} images to {OUT}")


if __name__ == "__main__":
    main()
