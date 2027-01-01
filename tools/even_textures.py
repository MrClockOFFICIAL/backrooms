#!/usr/bin/env python3
"""One block picture with an odd size turns down the smoothing of far-off textures for every block in the game. This enlarges those by a whole number, pixel for pixel, until both
sides divide by 16; they look the same. Run it after the make_*.py scripts:

    python3 tools/even_textures.py
"""
import glob, json, os
from PIL import Image

R = "src/main/resources/assets/backrooms/textures/block/"
n = 0
for f in sorted(glob.glob(R + "**/*.png", recursive=True)):
    im = Image.open(f); w, h = im.size; meta = f + ".mcmeta"; m = json.load(open(meta)) if os.path.exists(meta) else {}; a = m.get("animation")
    fw, fh = (a.get("width", min(w, h)), a.get("height", min(w, h))) if a is not None else (w, h)
    k = next(k for k in (1, 2, 4, 8, 16) if fw * k % 16 == 0 and fh * k % 16 == 0)
    if k == 1: continue
    im.resize((w * k, h * k), Image.NEAREST).save(f, optimize=True); n += 1
    if a is not None and ("width" in a or "height" in a):
        for s in ("width", "height"):
            if s in a: a[s] *= k
        open(meta, "w").write(json.dumps(m, indent=1) + "\n")
print(n, "textures enlarged")
