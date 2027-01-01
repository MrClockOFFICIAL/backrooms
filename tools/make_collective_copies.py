#!/usr/bin/env python3
"""The Collective's copies: furniture and machinery from other levels, cast in concrete. Each twin has its original's exact shape, every surface bare
concrete (three close tones, so its edges still read). Also the pressed wallpaper, pebble-dash, steel plate and slatted wood of the four new areas.

Writes the models, the list the game reads (collective_props.json) and the plan's table of what fills which blocks (Things.java).

    python3 tools/make_collective_copies.py
"""
import json
import os
import sys

import numpy as np
from PIL import Image

sys.path.insert(0, "tools")
from modelkit import R, w
from concretekit import EDGE, P, T, X, Y, blot, ground, rng, streaks, wrap

B = "src/main/resources/data/backrooms/"
THINGS = {
    "home": "lh_bed_blue lh_bed_pink lh_side_lamp lh_floor_lamp lh_wardrobe lh_dresser lh_chair lh_picture_same lh_tv_old lh_tv_stand lh_sofa_grey lh_armchair_grey lh_table_set lh_fridge lh_stove "
            "lh_counter_white lh_bathtub lh_toilet lh_crib lh_clock",
    "office": "of_desk_crt_off of_desk_papers of_chair of_files_a of_files_b of_lateral of_shelf_archive of_boxes of_box of_bin of_plant of_sofa of_table_coffee of_radiator of_mail_slots of_cooler "
              "of_boiler of_tank of_pump of_air_unit of_press of_gauges of_switchboard of_exchange of_pay_machine of_screen",
    "studio": "studio_theatre_seat studio_theatre_seat_up studio_podium studio_grand_piano studio_mic",
}
raw = open(R + "lang/en_us.json").read()
lang = json.loads(raw)
INDENT = len(raw.split("\n")[1]) - len(raw.split("\n")[1].lstrip())
ASCII, TAIL = raw.isascii(), "\n" if raw.endswith("\n") else ""


def save(name, a):
    a = np.clip(a, 0, 255).astype(np.uint8)
    Image.fromarray(np.dstack([a, np.full(a.shape[:2], 255, np.uint8)]), "RGBA").save(T + name + ".png")


TONES = ((158, 155, 148), (143, 140, 133), (126, 123, 117))
save("col_cast", ground("col_cast_0", TONES[0], .07, .022))
made = {}


def relief(tex, tone):
    """Another texture as it comes out of a mould: its lines and edges in relief, none of its colour. Holes stay holes."""
    key = (tex, tone)
    if key in made: return made[key]
    im = Image.open(R + "textures/" + tex.split(":")[1] + ".png").convert("RGBA")
    im = im.crop((0, 0, im.width, min(im.height, im.width)))                                # (one frame of the ones that move)
    a = np.asarray(im).astype(float)
    lum = a[..., :3].mean(-1) / 255 * (a[..., 3] > 20)
    d = np.clip(lum - np.roll(lum, 1, (0, 1)), -.35, .35)
    base = ground("col_cast_%d" % tone, TONES[tone], .07, .022)
    g = np.tile(base, (a.shape[0] // P + 1, a.shape[1] // P + 1, 1))[:a.shape[0], :a.shape[1]]
    g *= (1 + .75 * d + .22 * (np.clip(lum, 0, 1) - lum.mean()))[..., None]
    name = "col_cast_" + tex.split("/", 1)[1].replace("/", "_") + (f"_{tone}" if tone else "")
    out = np.dstack([np.clip(g, 0, 255), np.where(a[..., 3] > 20, 255, 0)]).astype(np.uint8)
    Image.fromarray(out, "RGBA").save(T + name + ".png")
    made[key] = "backrooms:block/" + name
    return made[key]


def cast(model):
    """A model with every texture it has turned to concrete."""
    m = json.load(open(R + "models/" + model.split(":")[1] + ".json"))
    keys = [k for k in m.get("textures", {}) if k != "particle"]
    m["textures"] = {k: m["textures"][k] if m["textures"][k].startswith("#") else relief(m["textures"][k], i % 3) for i, k in enumerate(keys)} | {"particle": "backrooms:block/col_cast"}
    for e in m.get("elements", []):
        e.pop("light_emission", None); e.pop("shade", None)
        for f in e.get("faces", {}).values(): f.pop("tintindex", None)
    out = "col_cast_" + os.path.basename(model)
    w(R + f"models/block/{out}.json", m)
    return "backrooms:block/" + out


props, table = [], []
for src, names in THINGS.items():
    specs = {o["name"]: o for o in json.load(open(B + f"{src}_props.json"))}
    for n in names.split():
        o = specs[n]
        table.append((n, o["parts"], bool(o["solid"])))
        c = "col_cast_" + n
        props.append(dict(o, name=c, light=0, of=n))
        bs = json.load(open(R + f"blockstates/{n}.json"))
        done = {}
        for v in bs["variants"].values():
            for x in v if isinstance(v, list) else [v]:
                x["model"] = done.setdefault(x["model"], None) or done.__setitem__(x["model"], cast(x["model"])) or done[x["model"]]
        w(R + f"blockstates/{c}.json", bs)
        it = json.load(open(R + f"items/{n}.json"))
        it["model"]["model"] = cast(it["model"]["model"])
        w(R + f"items/{c}.json", it)
        lang[f"block.backrooms.{c}"] = "Concrete " + lang[f"block.backrooms.{n}"]
w(B + "collective_props.json", props)

# ---- the four new areas' own surfaces
def cube(name, title, faces, **m):
    ms = []
    for i, a in enumerate(faces):
        n = name + (f"_{i}" if i else "")
        save(n, a)
        w(R + f"models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"backrooms:block/{n}"}})
        ms.append({"model": f"backrooms:block/{n}"})
    w(R + f"blockstates/{name}.json", {"variants": {"": ms if len(ms) > 1 else ms[0]}})
    w(R + f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"backrooms:block/{name}"}})
    lang[f"block.backrooms.{name}"] = title


def pressed(i):
    """Wallpaper, pressed into the wet concrete: a stripe and a small sprig, no colour at all."""
    a = ground("col_pressed", (150, 146, 138), .06, .02)
    h = np.zeros((P, P))
    h[:, 0:2] = 1; h[:, 16:18] = 1
    for cx, cy in ((9, 8), (25, 24)):
        h[(np.abs(X - cx) + np.abs(Y - cy) < 3)] = 1
        h[(X == cx) & (np.abs(Y - cy) < 6)] = 1
        h[(np.abs(X - cx) == np.abs(Y - cy - 3)) & (np.abs(X - cx) < 4)] = 1
    lit = h - np.roll(h, 1, (0, 1))
    a *= (1 + .16 * np.clip(lit, 0, 1) - .22 * np.clip(-lit, 0, 1) - .05 * h)[..., None]
    r = rng(f"pressed{i}")
    return blot(streaks(a, r, i, .22), r, .10 * i)


def dash(i):
    """Pebble-dash: small stones thrown at grey render, with what the rain does to it."""
    r = rng("dash")
    a = ground("col_dash", (134, 130, 121), .08, .03)
    for _ in range(170):
        x, y, t = r.integers(0, P), r.integers(0, P), r.uniform(.78, 1.25)
        a[y, x] *= t; a[(y + 1) % P, x] *= .82 if t > 1 else 1; a[y, (x + 1) % P] *= t
    q = rng(f"dash{i}")
    return streaks(a, q, 2 * i, .30)


def steel(i):
    r = rng("steel")
    a = ground("col_steel", (96, 104, 99), .05, .016)
    a[0] *= 1.2; a[-1] *= .6; a[:, 0] *= 1.12; a[:, -1] *= .66
    for x in (3, 12, 20, 28):
        for y in (3, 28):
            a[y, x] *= 1.35; a[y + 1, x] *= .6
    q = rng(f"steel{i}")
    m = (wrap(q, 5) * EDGE) > .80 - .07 * i
    a[m] = np.array((104, 74, 54)) * q.uniform(.75, 1.1, (m.sum(), 1))
    return streaks(a, q, i, .3, (.7, 1, 1.15))


def slats(i):
    a = ground("col_slats", (112, 84, 58), .10, .03)
    q = rng(f"slats{i}")
    for x in range(0, P, 4):
        a[:, x:x + 4] *= q.uniform(.86, 1.12) if x else 1
        a[:, x] *= .38; a[:, x + 1] *= 1.16
    return a


def seatcloth(i):
    a = ground("col_runner", (92, 40, 38), .10, .05)
    a[::2, ::2] *= .9
    q = rng(f"runner{i}")
    return blot(a, q, .16 * i, 4)


cube("col_pressed", "Pressed Concrete Wallpaper", [pressed(i) for i in range(3)])
cube("col_pebbledash", "Pebble-Dash", [dash(i) for i in range(3)])
cube("col_steel_plate", "Riveted Steel Plate", [steel(i) for i in range(3)])
cube("col_slats", "Slatted Wood Wall", [slats(i) for i in range(2)])
cube("col_runner", "Auditorium Carpet", [seatcloth(i) for i in range(3)])
def pane(i, lit):
    """A flat's window: a white-painted steel frame gone grey, and behind it nothing, or a drawn curtain, or a light on."""
    r = rng(f"pane{i}{lit}")
    a = ground("col_pane", (166, 160, 148), .05, .02)
    glass = (X > 3) & (X < 28) & (Y > 2) & (Y < 27)
    a[glass] = np.array((214, 178, 112) if lit else (26, 30, 34)) * (1 + .25 * (.5 - Y[glass] / P))[:, None]
    if i == 1:                                                                              # a curtain, half across
        c = glass & (X < 17 + 2 * np.sin(Y / 4.0))
        a[c] = np.array((196, 150, 96) if lit else (92, 86, 78)) * (.86 + .2 * np.cos(X[c] * 1.5))[:, None]
    if i == 2:                                                                              # blinds
        c = glass & (Y < 18) & (Y % 3 != 0)
        a[c] = np.array((206, 176, 124) if lit else (104, 101, 94))
    for x in (3, 28): a[2:28, x] *= .6
    a[2, 3:29] *= .5; a[27, 3:29] *= 1.15; a[2:28, 15:17] = np.array((150, 145, 134)); a[14:16, 3:29] = np.array((150, 145, 134))
    a[29:, 2:30] *= 1.08; a[31, 2:30] *= .7
    return a


cube("col_flat_window", "Flat Window", [pane(i, False) for i in range(3)])
cube("col_flat_window_lit", "Lit Flat Window", [pane(i, True) for i in range(3)])
with open(R + "lang/en_us.json", "w") as f: f.write(json.dumps(lang, indent=INDENT, ensure_ascii=ASCII) + TAIL)

# ---- what the plan knows of them
rows = ",\n".join('            {%s}' % ", ".join("{%d, %d, %d}" % tuple(p[:3]) for p in ps) for _, ps, _ in table)
with open("src/main/java/net/lal/backrooms/collective/plan/Things.java", "w") as f:
    f.write(f'''package net.lal.backrooms.collective.plan;

/** Furniture and machines from other levels, and which blocks each fills when it looks north. (Written by tools/make_collective_copies.py: change that, not this.) */
public final class Things {{
    public static final String[] NAMES = {{{", ".join(chr(34) + n + chr(34) for n, _, _ in table)}}};
    static final boolean[] SOLID = {{{", ".join("true" if s else "false" for _, _, s in table)}}};
    static final int[][][] PARTS = {{
{rows}}};
    /** Codes from here up are things: 128 each (cast in concrete or not, which way it looks, which part of it). */
    public static final int FIRST = 0x5000;

    private Things() {{}}

    static int id(String name) {{
        for (int i = 0; i < NAMES.length; i++) if (NAMES[i].equals(name)) return i;
        throw new IllegalArgumentException(name);
    }}

    static short code(int id, boolean real, int d, int part) {{ return (short) (FIRST + (id << 7 | (real ? 64 : 0) | d << 4 | part)); }}

    /** Stands a thing in an opening, looking to side {{@code d}} (what plans it sees to it that there's room). */
    static void put(Vox v, String name, int x, int y, int z, int d, boolean real) {{
        int id = id(name);
        for (int k = 0; k < PARTS[id].length; k++) {{ int[] p = PARTS[id][k]; v.place(x + dx(p, d), y + p[1], z + dz(p, d), code(id, real, d, k)); }}
    }}

    static int dx(int[] p, int d) {{ return switch (d) {{ case 2 -> -p[0]; case 1 -> -p[2]; case 3 -> p[2]; default -> p[0]; }}; }}

    static int dz(int[] p, int d) {{ return switch (d) {{ case 2 -> -p[2]; case 1 -> p[0]; case 3 -> -p[0]; default -> p[2]; }}; }}
}}
''')
print(len(table), "things,", len(props), "cast twins")
