#!/usr/bin/env python3
"""The Lodger (secret; Level 0 and Studio ceilings): thin, pale, starved, many-jointed. One script makes both the box layout and the skin so
they cannot disagree: it writes
  src/main/java/net/lal/backrooms/lodger/client/LodgerLayout.java   (every box of the model with its texture offset: GENERATED, do not edit)
  src/main/resources/assets/backrooms/textures/entity/lodger.png     (128 x 128, one texel per model pixel)

Look: damp-paper skin (off-white with grey-blue and yellowish mottling, a thin translucent look where the limb is thin), grey veins
branching over limbs and up the neck, bruised swollen joints, ribs shaded so they stand out, a spine of knobs, shoulder blades, dirty
finger- and toe-tips, a torn patch or two, a wet sheen on the head and back, hollow eye sockets with a glint far back, a dark grey-red
mouth with a few thin uneven teeth.

    python3 tools/make_lodger.py
"""
import math
import random

import numpy as np
from PIL import Image

R = "src/main/resources/assets/backrooms/"
JAVA = "src/main/java/net/lal/backrooms/lodger/client/LodgerLayout.java"
N = 128

# part -> [(x, y, z, w, h, d, grow, tag)]   (model pixels; y grows downward; a part's boxes hang from its own origin)
P = {
    "pelvis": [(-2, -3, -1, 4, 3, 2, 0, "skin")],
    "abdomen": [(-1, -5, -1, 2, 5, 2, 0, "belly")],
    "chest": [(-3, -8, -2, 6, 8, 4, 0, "chest")],
    "ribs": [(-3, -7.2 + 1.25 * i, -2, 6, 1, 4, 0.55, "rib") for i in range(6)],
    "spine": [(-0.5, -8 + i, 1.9, 1, 1, 1, 0.1, "bone") for i in range(0, 8)],
    "blades": [(-3.5, -7, 1.6, 2, 3, 1, 0, "bone"), (1.5, -7, 1.6, 2, 3, 1, 0, "bone"), (-3, -8.5, -1, 6, 1, 1, 0, "bone")],
    "neck": [(-1, -3, -1, 2, 3, 2, 0, "neck")],
    "head": [(-2, -9, -2, 4, 6, 4, 0, "cranium"), (-2, -6, -3, 4, 1, 1, 0, "brow"), (-2, -3, -2, 4, 3, 3, -0.1, "face"),
             (-1.5, 0, -2, 1, 1, 1, 0, "tooth"), (0, 0, -2.5, 1, 2, 1, -0.2, "tooth"), (-0.5, 0, -1, 1, 1, 1, 0, "tooth"), (1, 0, -1.5, 1, 1, 1, -0.1, "tooth"),
             (-2.5, -6, 0, 1, 2, 1, 0, "ear"), (1.5, -6, 0, 1, 2, 1, 0, "ear")],
    "jaw": [(-1, 0, -4, 2, 1, 5, 0, "jaw"), (-0.5, -1, -3, 1, 1, 1, -0.2, "tooth"), (0.5, -1, -2, 1, 1, 1, -0.3, "tooth"), (-1, -1, -1, 1, 1, 1, -0.2, "tooth")],
    # arm: shoulder knob + tapering upper arm; fore: elbow knob + tapering forearm; hand: wrist knob + palm; finger_1..3
    "arm": [(-1, -1, -1, 2, 2, 2, 0.6, "joint"), (-1, 1, -1, 2, 3, 2, 0.2, "skin"), (-1, 4, -1, 2, 5, 2, -0.2, "skin")],
    "fore": [(-1, -1, -1, 2, 2, 2, 0.7, "joint"), (-1, 1, -1, 2, 4, 2, 0, "skin"), (-1, 5, -1, 2, 5, 2, -0.35, "skin")],
    "hand": [(-1, -1, -1, 2, 2, 2, 0.35, "joint"), (-1, 1, -0.5, 2, 2, 1, 0, "skin")],
    "finger_1": [(-0.5, 0, -0.5, 1, 2, 1, 0, "skin")],
    "finger_2": [(-0.5, 0, -0.5, 1, 2, 1, -0.1, "skin")],
    "finger_3": [(-0.5, 0, -0.5, 1, 2, 1, -0.1, "tip")],
    "leg": [(-1, -1, -1, 2, 2, 2, 0.5, "joint"), (-1, 1, -1, 2, 3, 2, 0.3, "skin"), (-1, 4, -1, 2, 4, 2, -0.2, "skin")],
    "shin": [(-1, -1, -1, 2, 2, 2, 0.6, "joint"), (-1, 1, -1, 2, 4, 2, 0, "skin"), (-1, 5, -1, 2, 4, 2, -0.35, "skin")],
    "foot": [(-1, -1, -1, 2, 2, 2, 0.3, "joint"), (-1, 1, -0.5, 2, 3, 1, 0, "skin")],
    "toe_1": [(-0.5, 0, -0.5, 1, 2, 1, 0, "skin")],
    "toe_2": [(-0.5, 0, -0.5, 1, 2, 1, -0.1, "tip")],
}

# ---- pack every box's texture rectangle ((2d+2w) x (d+h)) on the 128 x 128 sheet
items = []
for part, boxes in P.items():
    for i, (x, y, z, w, h, d, g, tag) in enumerate(boxes):
        items.append((part, i, int(w), int(h), int(d), tag))
rects = sorted(items, key=lambda t: -(t[3] + t[4]))
place = {}
cx = cy = rowh = 0
for part, i, w, h, d, tag in rects:
    rw, rh = 2 * d + 2 * w, d + h
    if cx + rw > N:
        cx, cy, rowh = 0, cy + rowh, 0
    place[(part, i)] = (cx, cy)
    cx += rw
    rowh = max(rowh, rh)
assert cy + rowh <= N, "layout does not fit"

rnd = random.Random(7)
nrng = np.random.default_rng(5)


def noise(h, w, scale, seed):
    r = np.random.default_rng(seed)
    base = r.random((h // scale + 2, w // scale + 2)).astype(np.float32)
    big = np.kron(base, np.ones((scale, scale), np.float32))[:h, :w]
    return big


def smooth(a):
    return (a + np.roll(a, 1, 0) + np.roll(a, -1, 0) + np.roll(a, 1, 1) + np.roll(a, -1, 1)) / 5.0


img = np.zeros((N, N, 4), np.float32)

PAPER = np.array([226, 221, 207], np.float32)
GREY = np.array([186, 196, 206], np.float32)       # cold grey-blue mottling
YEL = np.array([228, 214, 166], np.float32)        # tobacco yellow
VEIN = np.array([142, 154, 172], np.float32)
BRUISE = np.array([132, 112, 130], np.float32)
BONE = np.array([214, 204, 176], np.float32)
DIRT = np.array([62, 56, 50], np.float32)
MOUTH = np.array([58, 28, 32], np.float32)
FLESH = np.array([124, 78, 82], np.float32)
BLACK = np.array([10, 9, 12], np.float32)


def face_rects(u, v, w, h, d):
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h),
            "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


def paint_face(name, fx, fy, fw, fh, tag, seed, lenpx):
    """Paint one face rectangle; (fx, fy) is its top-left on the sheet."""
    r = np.random.default_rng(seed)
    m1 = smooth(noise(fh + 4, fw + 4, 3, seed))[:fh, :fw]
    m2 = smooth(noise(fh + 4, fw + 4, 2, seed + 1))[:fh, :fw]
    col = np.tile(PAPER, (fh, fw, 1))
    col = col * (0.93 + 0.1 * m2[..., None])
    col = col + (GREY - PAPER) * np.clip((m1 - 0.5) * 2.2, 0, 1)[..., None] * 0.55
    col = col + (YEL - PAPER) * np.clip((0.5 - m1) * 2.2, 0, 1)[..., None] * 0.5
    thin = tag in ("skin", "neck", "tip", "ear") and min(fw, fh) <= 2
    if thin:                                                    # a thin limb: faintly bluish, translucent
        col = col * 0.93 + np.array([6, 10, 18], np.float32)
    # veins: a few random walks, one pixel wide, grey-blue
    nveins = {"skin": 2, "neck": 3, "cranium": 3, "chest": 3, "belly": 2, "face": 1}.get(tag, 0)
    for _ in range(nveins):
        x, y = r.integers(0, fw), r.integers(0, fh)
        ang = r.uniform(0, math.tau)
        for _s in range(max(fw, fh) * 2):
            if 0 <= x < fw and 0 <= y < fh:
                col[int(y), int(x)] = col[int(y), int(x)] * 0.45 + VEIN * 0.55
            ang += r.uniform(-0.7, 0.7)
            x += math.cos(ang) * 0.9
            y += math.sin(ang) * 0.9
            if r.random() < 0.08:                              # a branch
                bx, by, ba = x, y, ang + r.choice([-1, 1]) * 0.9
                for _t in range(4):
                    if 0 <= bx < fw and 0 <= by < fh:
                        col[int(by), int(bx)] = col[int(by), int(bx)] * 0.6 + VEIN * 0.4
                    bx += math.cos(ba)
                    by += math.sin(ba)
    if tag == "joint":                                          # swollen and bruised, darker at the middle
        t = np.clip(m1 * 1.4, 0, 1)[..., None]
        col = col * 0.45 + BRUISE * 0.55 * (0.8 + 0.4 * t)
    if tag == "tip":                                            # dirty fingertips: dark towards the far end (the bottom of the face)
        ramp = np.linspace(0.0, 1.0, fh)[:, None, None]
        col = col * (1 - ramp * 0.85) + DIRT * (ramp * 0.85)
    if tag == "rib":
        if name in ("top",):
            col *= 0.55
        elif name in ("bottom",):
            col *= 0.45
        else:
            ramp = np.linspace(0.78, 1.12, fh)[:, None, None]
            col = col * ramp
            col = col * 0.75 + BONE * 0.25
    if tag == "bone":
        col = col * 0.35 + BONE * 0.65
        col *= (0.85 + 0.2 * m2[..., None])
    if tag == "belly":                                          # sunken: grey and shaded
        col = col * 0.82 + np.array([-4, -2, 6], np.float32)
    if tag in ("tooth",):
        col = np.tile(np.array([196, 188, 160], np.float32), (fh, fw, 1)) * (0.8 + 0.25 * m2[..., None])
    if tag == "ear":
        col = col * 0.95 + np.array([18, 4, 6], np.float32)
    if tag == "jaw":
        if name == "top":
            col = np.tile(MOUTH, (fh, fw, 1)) * (0.8 + 0.4 * m2[..., None])
    if tag == "face":
        if name == "bottom":
            col = np.tile(MOUTH, (fh, fw, 1)) * (0.8 + 0.4 * m2[..., None])
        if name == "front":                                     # the thin mouth line at the bottom of the face, and sunken cheeks
            col[:, 0] *= 0.82
            col[:, -1] *= 0.82
            col[-1, :] = col[-1, :] * 0.3 + MOUTH * 0.7
    if tag == "brow":
        col = col * 0.78
    if tag == "cranium":
        # a wet sheen: a few bright specks and a darker shaded side
        if name == "front":
            fh_ = fh
            for ex in (0, fw - 1):                              # the hollow sockets, two pixels tall, under the brow ridge
                for ey in (fh_ - 2, fh_ - 1):
                    col[ey, ex] = BLACK
            col[fh_ - 1, 0] = np.array([150, 160, 175], np.float32)      # a wet glint far back in each socket
            col[fh_ - 2, fw - 1] = np.array([150, 160, 175], np.float32)
        if name in ("left", "right"):
            col *= 0.9
    if tag in ("cranium", "chest") and name in ("top", "back"):
        for _ in range(max(2, fw * fh // 14)):                  # wet sheen
            col[r.integers(0, fh), r.integers(0, fw)] = np.array([240, 244, 250], np.float32)
    # a torn, peeling patch on a few big faces
    if tag in ("chest", "belly", "skin") and name in ("front", "back") and fw * fh >= 14 and seed % 3 == 0:
        px, py = r.integers(0, max(1, fw - 2)), r.integers(0, max(1, fh - 2))
        for dy in range(min(3, fh - py)):
            for dx in range(min(3, fw - px)):
                if r.random() < 0.75:
                    col[py + dy, px + dx] = FLESH * (0.8 + 0.4 * r.random())
                elif r.random() < 0.8:
                    col[py + dy, px + dx] = PAPER * 1.05           # a curled pale edge
    col = np.clip(col, 0, 255)
    img[fy:fy + fh, fx:fx + fw, :3] = col
    img[fy:fy + fh, fx:fx + fw, 3] = 255


seed = 100
java_rows = []
for part, boxes in P.items():
    for i, (x, y, z, w, h, d, g, tag) in enumerate(boxes):
        u, v = place[(part, i)]
        for fname, (fx, fy, fw, fh) in face_rects(u, v, int(w), int(h), int(d)).items():
            seed += 1
            paint_face(fname, fx, fy, fw, fh, tag, seed, int(h))
        java_rows.append((part, u, v, x, y, z, int(w), int(h), int(d), g, 0 if tag in ('skin', 'tip', 'neck') else g))

out = Image.fromarray(img.astype(np.uint8), "RGBA")
out.save(R + "textures/entity/lodger.png")

with open(JAVA, "w") as f:
    f.write("""package net.lal.backrooms.lodger.client;

import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;

/** GENERATED by tools/make_lodger.py (the box layout and the skin come from the same table). Do not edit by hand. */
final class LodgerLayout {
    /** part, u, v, x, y, z, w, h, d, grow x/z, grow y */
    private static final Object[][] BOXES = {
""")
    for r_ in java_rows:
        part, u, v, x, y, z, w, h, d, g, gy = r_
        f.write('        {"%s", %d, %d, %sf, %sf, %sf, %d, %d, %d, %sf, %sf},\n' % (part, u, v, x, y, z, w, h, d, g, gy))
    f.write("""    };

    /** The boxes of one part (an empty builder for a part with none). */
    static CubeListBuilder cubes(String part) {
        CubeListBuilder b = CubeListBuilder.create();
        for (Object[] r : BOXES) {
            if (!r[0].equals(part)) continue;
            b.texOffs((Integer) r[1], (Integer) r[2]).addBox((Float) r[3], (Float) r[4], (Float) r[5], (Integer) r[6], (Integer) r[7], (Integer) r[8], new CubeDeformation((Float) r[9], (Float) r[10], (Float) r[9]));
        }
        return b;
    }

    private LodgerLayout() {}
}
""")
print("wrote lodger.png", out.size, "and", JAVA, len(java_rows), "boxes")
