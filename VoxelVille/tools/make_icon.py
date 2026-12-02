"""Generates the launcher icon (an isometric grass block) with Pillow."""
import sys
from PIL import Image, ImageDraw

def draw(size):
    s = size
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([0, 0, s - 1, s - 1], radius=s // 5, fill=(120, 190, 245, 255))
    cx, top, w, h = s / 2, s * 0.14, s * 0.36, s * 0.20
    mid = top + h
    bottom = mid + s * 0.42
    top_face = [(cx, top), (cx + w, top + h), (cx, top + 2 * h), (cx - w, top + h)]
    left = [(cx - w, top + h), (cx, top + 2 * h), (cx, bottom + h), (cx - w, bottom)]
    right = [(cx + w, top + h), (cx, top + 2 * h), (cx, bottom + h), (cx + w, bottom)]
    d.polygon(left, fill=(134, 96, 67, 255))
    d.polygon(right, fill=(104, 74, 52, 255))
    g = s * 0.09  # grass overhang on the sides
    d.polygon([(cx - w, top + h), (cx, top + 2 * h), (cx, top + 2 * h + g), (cx - w, top + h + g)], fill=(84, 150, 48, 255))
    d.polygon([(cx + w, top + h), (cx, top + 2 * h), (cx, top + 2 * h + g), (cx + w, top + h + g)], fill=(66, 122, 38, 255))
    d.polygon(top_face, fill=(110, 180, 60, 255))
    d.line(top_face + [top_face[0]], fill=(40, 70, 25, 255), width=max(1, s // 64))
    d.line([(cx, top + 2 * h), (cx, bottom + h)], fill=(60, 40, 28, 255), width=max(1, s // 64))
    return img

for size, path in zip([48, 144], sys.argv[1:]):
    draw(size * 4).resize((size, size), Image.LANCZOS).save(path)
