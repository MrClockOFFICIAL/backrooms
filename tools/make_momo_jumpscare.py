#!/usr/bin/env python3
"""Momo's face, close up, for the low-sanity jumpscare: built from her own entity texture (the
face, the bulging eyes and nose, the black hair and the wet strands across it), blown up so it
fills the screen, with the eyes pushed forward and a dark vignette.

    python3 tools/make_momo_jumpscare.py
"""
import numpy as np
from PIL import Image, ImageFilter

R = "src/main/resources/assets/backrooms/textures/"
tex = Image.open(R + "entity/momo.png").convert("RGBA")
U = 4                                                   # texture pixels per model unit
S = 56                                                  # output pixels per model unit
N = 512


def part(u, v, w, h):
    return tex.crop((u * U, v * U, (u + w) * U, (v + h) * U)).resize((w * S, h * S), Image.NEAREST)


out = Image.new("RGBA", (N, N), (8, 7, 7, 255))
# the hair behind and round the head: the hair texture, stretched to frame the face
hair = part(2, 17, 8, 14).resize((N, N), Image.NEAREST)
out.alpha_composite(hair)
cx, top = N // 2, 40
# the face: head box 7 x 8, front at (7, 7)
face = part(7, 7, 7, 8)
fx = cx - face.width // 2
out.alpha_composite(face, (fx, top))
# hair over the top of the forehead
out.alpha_composite(part(36, 8, 8, 2), (cx - 4 * S, top - int(0.7 * S)))                 # the fringe (hair_top's front)
# eyes (3 x 3, bulging out of the face): viewer's left is her right
eye_r, eye_l = part(57, 16, 3, 3), part(49, 16, 3, 3)
ey = top + int(1.6 * S)
for img, x in ((eye_r, cx - int(3.4 * S)), (eye_l, cx + int(0.4 * S))):
    big = img.resize((int(img.width * 1.12), int(img.height * 1.12)), Image.NEAREST)        # pushed out at you
    sh = Image.new("RGBA", big.size, (0, 0, 0, 120))
    out.alpha_composite(sh, (x - 6, ey + 10))
    out.alpha_composite(big, (x - int(img.width * 0.06), ey - int(img.height * 0.06)))
# the nose: 1 x 2
out.alpha_composite(part(49, 20, 1, 2), (cx - S // 2, top + int(4.8 * S)))
# the wet strands hanging over the outer edge of each eye
for (u, v, h), x in (((61, 9, 6), cx - int(3.4 * S)), ((61, 1, 7), cx + int(2.6 * S))):
    out.alpha_composite(part(u, v, 1, h), (x, top))
a = np.asarray(out, float)
yy, xx = np.mgrid[0:N, 0:N]
r = np.hypot((xx - N / 2) / (N / 2), (yy - N * 0.42) / (N / 2))
a[..., :3] *= np.clip(1.25 - r * 0.85, 0.1, 1)[..., None]                    # dark round the edges
a[..., :3] = a[..., :3] * [1.0, 0.93, 0.9]                                    # a sickly, reddish cast
a[..., :3] += (np.random.default_rng(13).random((N, N, 1)) - 0.5) * 22        # grain
Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).save(R + "gui/momo_jumpscare.png")
print("wrote", R + "gui/momo_jumpscare.png")
