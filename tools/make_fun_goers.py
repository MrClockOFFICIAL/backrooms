#!/usr/bin/env python3
"""The Partygoers' skins (waxy yellow, with how stained each is) and what they wear. Four pixels to one of the model's; the model's own sheet is 128 x 64."""
import numpy as np, os
from PIL import Image, ImageDraw
OUT = "src/main/resources/assets/backrooms/textures/entity/partygoer/"
K = 4
YELLOW = (226, 186, 42)


def skin(r, stain):
    h, w = 64 * K, 128 * K
    a = np.zeros((h, w, 4)); a[..., :3] = YELLOW; a[..., 3] = 255
    a[..., :3] += r.normal(0, 3.2, (h, w, 1)) + np.kron(r.normal(0, 4, (h // 4, w // 4)), np.ones((4, 4)))[..., None]
    for _ in range(w * h // 110):                                                    # waxy creases
        x, y = r.integers(w), r.integers(h); a[y:y + int(r.integers(2, 9)), x, :3] *= .9
    for _ in range(w * h // 700):
        x, y = r.integers(w), r.integers(h); a[y:y + 2, x:x + int(r.integers(2, 6)), :3] *= 1.07
    for _ in range(int(stain * 260)):
        x, y = r.integers(w), r.integers(h); L, b = int(r.integers(4, 26)), int(r.integers(2, 9))
        a[y:y + L, x:x + b, :3] = np.array((128, 22, 18)) * r.uniform(.75, 1.1)
        if r.random() < .5: a[y + L:y + L + int(r.integers(4, 14)), min(x + b // 2, w - 1), :3] = (112, 18, 16)
    return a


def face(a, r, smile, stain):
    """The front of the head: x 8.5 to 18, y 8.5 to 19 of the sheet (a box 9.5 x 10.5 x 8.5 at 0, 0). The eyes are parts of the model."""
    im = Image.fromarray(a.clip(0, 255).astype("uint8"), "RGBA"); d = ImageDraw.Draw(im)
    x0, y0, w, h = 8.5 * K, 8.5 * K, 9.5 * K, 10.5 * K
    c, s = x0 + w / 2, smile * K / 2
    low = [(c + s * np.sin(q), y0 + h * .53 + h * .31 * np.cos(q)) for q in np.linspace(-1.5, 1.5, 24)]
    top = [(c + s * q, y0 + h * .56 + h * .06 * (1 - q * q)) for q in np.linspace(1, -1, 16)]
    d.polygon(low + top, fill=(26, 8, 8, 255))
    for q in (-1, 1): d.line((c + q * s, y0 + h * .56, c + q * (s + 2), y0 + h * .5), fill=(150, 112, 22, 255), width=1)          # where it pulls the cheeks up
    if stain > .5: d.line((c - 3, y0 + h * .82, c - 3, y0 + h), fill=(128, 22, 18, 255), width=2); d.line((c + 5, y0 + h * .8, c + 5, y0 + h * .93), fill=(128, 22, 18, 255), width=2)
    return im


def wear(im, r, stained):
    """Hats, the apron, the balloon and the eyes, in the right half of the sheet."""
    d = ImageDraw.Draw(im)
    def box(x, y, w, h): return (x * K, y * K, (x + w) * K - 1, (y + h) * K - 1)
    d.rectangle(box(64, 0, 32, 16), fill=(40, 118, 214, 255))                          # a party hat: stripes
    for q in range(-64, 128 * K, 14): d.line((64 * K + q, 0, 64 * K + q + 64, 64), fill=(250, 220, 60, 255), width=6)
    d.rectangle(box(96, 0, 32, 16), fill=(208, 62, 148, 255))
    for q in range(0, 32 * K, 14): d.line((96 * K + q, 0, 96 * K + q + 64, 64), fill=(94, 214, 96, 255), width=6)
    d.rectangle(box(64, 16, 40, 24), fill=(234, 230, 222, 255))                        # white cloth: apron and chef's hat
    d.rectangle(box(104, 16, 24, 24), fill=(214, 40, 48, 255)); d.ellipse(box(106, 22, 3, 4), fill=(250, 150, 150, 255))
    d.rectangle(box(64, 40, 8, 8), fill=(10, 7, 7, 255)); d.point((66 * K, 41 * K), fill=(90, 80, 76, 255))
    d.rectangle(box(72, 40, 8, 24), fill=(238, 238, 236, 255))
    a = np.array(im).astype(float); a[:40 * K, 64 * K:, :3] += r.normal(0, 3, (40 * K, 64 * K, 1))
    for _ in range(int(stained * 50)):
        x, y = 64 * K + int(r.integers(0, 40 * K)), 16 * K + int(r.integers(0, 24 * K)); a[y:y + int(r.integers(3, 14)), x:x + int(r.integers(2, 8)), :3] = (140, 24, 20)
    # nothing of the left half's stains in the sheet's unused corner matters
    return Image.fromarray(a.clip(0, 255).astype("uint8"), "RGBA")


def main():
    os.makedirs(OUT, exist_ok=True)
    for q, stain in enumerate((0, .12, .45, 1.0)):
        for m, smile in enumerate((6.6, 7.6, 8.6)):
            r = np.random.default_rng(100 * q + m)
            a = skin(r, stain); a[:, 64 * K:] = 0
            im = face(a, r, smile, stain)
            wear(im, r, [.2, .5, 1, 1.6][q]).save(OUT + f"{q}_{m}.png")
    im = Image.new("RGBA", (128, 64), (0, 0, 0, 0))
    print("12 skins")


if __name__ == "__main__": main()


def partypooper():
    """Somebody in dark, practical clothes with a gas mask on (a 64 x 64 player skin; the pack and the filter use the empty corner at the top right). Nobody in particular."""
    rng = np.random.default_rng(4242)
    im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    a = np.zeros((64, 64, 4), np.uint8)
    def r(x, y, w, h, c, n=7):
        v = rng.integers(-n, n + 1, (h, w, 1)); a[y:y + h, x:x + w, :3] = np.clip(np.array(c) + v, 0, 255); a[y:y + h, x:x + w, 3] = 255
    COAT, DARK, TROUSER, BOOT, RUBBER, GLASS, STRAP, GLOVE = (104, 108, 88), (70, 74, 60), (74, 70, 78), (40, 36, 34), (46, 48, 52), (158, 192, 188), (24, 24, 26), (52, 44, 36)
    r(0, 0, 32, 16, (74, 76, 70))                       # a knitted hood all round
    r(8, 8, 8, 8, RUBBER)                               # the mask
    for x in (9, 13): r(x, 10, 2, 3, GLASS, 4); a[10, x, :3] = (214, 232, 228)
    r(11, 13, 2, 3, (92, 94, 92), 3)
    r(0, 11, 8, 1, STRAP, 2); r(16, 11, 8, 1, STRAP, 2); r(24, 11, 8, 1, STRAP, 2)
    r(16, 16, 24, 16, COAT)                             # a work coat, straps over it
    r(20, 20, 8, 12, COAT); r(21, 20, 1, 9, STRAP, 2); r(26, 20, 1, 9, STRAP, 2); r(23, 20, 2, 12, DARK, 4); r(20, 29, 8, 1, (92, 74, 48), 4); r(25, 24, 2, 2, DARK, 3)
    r(40, 16, 16, 16, COAT); r(40, 27, 16, 5, GLOVE); r(48, 16, 4, 4, GLOVE)
    r(0, 16, 16, 16, TROUSER); r(0, 27, 16, 5, BOOT); r(4, 23, 4, 2, DARK, 3)
    r(32, 0, 32, 14, (112, 100, 66)); r(34, 8, 6, 5, (86, 76, 50)); r(44, 4, 8, 1, STRAP, 2)   # the pack
    r(56, 14, 8, 8, (96, 98, 94), 4)                    # the filter
    Image.fromarray(a, "RGBA").save("src/main/resources/assets/backrooms/textures/entity/partypooper.png")


partypooper()
