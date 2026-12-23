#!/usr/bin/env python3
"""Converts the originals in references/momo_phone/ into the 512x512 JPEGs the phone mod accepts (profile pictures and chat photos).

Each picture is cropped to a square on her face, then resized. Re-run after replacing an original. The doorway selfie (selfie_doorway_original.*) is
converted too when it exists; its crop keeps as much of the frame as a square allows.
"""
import os
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")
SRC = os.path.join(ROOT, "references", "momo_phone")
DST = os.path.join(ROOT, "src", "main", "resources", "assets", "backrooms", "momo_phone")

# name -> (original file stem, crop box as fractions of the picture: left, top, right, bottom; must be square in pixels)
JOBS = {
    "avatar": ("avatar_original", None),                       # already square on her face
    "selfie_closeup": ("selfie_closeup_original", "square-top"),
    "selfie_tongue": ("selfie_tongue_original", (0.135, 0.0, 0.85, 0.7125)),   # the picture has white bars at the sides
    "selfie_doorway": ("selfie_doorway_original", "square-centre"),
}


def find(stem):
    for ext in (".webp", ".jpg", ".jpeg", ".png"):
        p = os.path.join(SRC, stem + ext)
        if os.path.exists(p):
            return p
    return None


def crop(im, how):
    w, h = im.size
    if how is None:
        s = min(w, h)
        return im.crop(((w - s) // 2, (h - s) // 2, (w + s) // 2, (h + s) // 2))
    if how == "square-top":
        s = min(w, h)
        return im.crop(((w - s) // 2, 0, (w + s) // 2, s))
    if how == "square-centre":
        s = min(w, h)
        return im.crop(((w - s) // 2, (h - s) // 2, (w + s) // 2, (h + s) // 2))
    l, t, r, b = how
    box = (round(l * w), round(t * h), round(r * w), round(b * h))
    s = min(box[2] - box[0], box[3] - box[1])
    return im.crop((box[0], box[1], box[0] + s, box[1] + s))


def main():
    os.makedirs(DST, exist_ok=True)
    for name, (stem, how) in JOBS.items():
        p = find(stem)
        if p is None:
            print("missing:", stem)
            continue
        im = crop(Image.open(p).convert("RGB"), how).resize((512, 512), Image.LANCZOS)
        out = os.path.join(DST, name + ".jpg")
        im.save(out, "JPEG", quality=90)
        print("wrote", os.path.relpath(out, ROOT), os.path.getsize(out), "bytes")


if __name__ == "__main__":
    main()
