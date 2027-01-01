#!/usr/bin/env python3
"""Reinforced blocks, industrial doors and facility fittings: the shared colours and emblem, items, names, recipes and tags.
Drawn from scratch; the emblem (a door standing open in a ring, and the light that falls out of it) is the mod's own.

    python3 tools/make_facility.py
"""
import json, math, os
import numpy as np
from PIL import Image, ImageDraw

STEEL, STEEL_D, STEEL_L = (0x70, 0x74, 0x78), (0x4A, 0x4E, 0x52), (0x96, 0x9A, 0x9E)
YELLOW, INK, RED, BLAST, WHITE = (0xC4, 0x9C, 0x28), (0x1E, 0x1E, 0x1E), (0x84, 0x34, 0x2C), (0x1C, 0x1D, 0x1F), (0xCE, 0xCA, 0xC2)
A, D, M = "src/main/resources/assets/backrooms/", "src/main/resources/data/", "backrooms:"


def emblem(size, c):
    k = 4; s = size * k; im = Image.new("RGBA", (s, s)); d = ImageDraw.Draw(im); w = max(k, s // 15)
    d.ellipse([w, w, s - w, s - w], outline=c, width=w)
    x0, x1, y0, y1 = s * .36, s * .60, s * .22, s * .64
    d.rectangle([x0, y0, x1, y1], outline=c, width=int(w * .8))
    d.polygon([(x1, y0), (s * .74, s * .29), (s * .74, s * .73), (x1, y1)], fill=c)
    d.polygon([(x0, s * .69), (x1, s * .69), (s * .52, s * .86), (s * .20, s * .80)], fill=c)
    return im.resize((size, size), Image.LANCZOS)


def put(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    json.dump(o, open(p, "w"), indent=1, ensure_ascii=False)


def lang(names):
    p = A + "lang/en_us.json"; l = json.load(open(p)); l.update(names); json.dump(l, open(p, "w"), indent=1, ensure_ascii=False)


def tag(p, values):
    """Adds to a tag; what's there stays."""
    p = D + p + ".json"; t = json.load(open(p)) if os.path.exists(p) else {"replace": False, "values": []}
    t["values"] += [v for v in values if v not in t["values"]]; put(p, t)


def full(i): return i if ":" in i else M + i


def shaped(name, rows, key, out, n=1, cat="misc", group=None):
    r = {"type": "minecraft:crafting_shaped", "category": cat, "pattern": rows, "key": {k: full(v) for k, v in key.items()}, "result": {"id": full(out), "count": n}}
    if group: r["group"] = group
    put(D + "backrooms/recipe/" + name + ".json", r)


def shapeless(name, what, out, n=1, cat="misc", group=None):
    r = {"type": "minecraft:crafting_shapeless", "category": cat, "ingredients": [full(v) for v in what], "result": {"id": full(out), "count": n}}
    if group: r["group"] = group
    put(D + "backrooms/recipe/" + name + ".json", r)


def cut(name, what, out, n=1):
    put(D + "backrooms/recipe/" + name + ".json", {"type": "minecraft:stonecutting", "ingredient": full(what), "result": {"id": full(out), "count": n}})


def items():
    src = open("tools/make_item_models.py").read()
    g = {}; exec(src[:src.index("\nfor fn in (")], g)
    Sheet, box, rot, model, item_def, display, solid, fill, grain, soft, edges, grid = (g[k] for k in "Sheet box rot model item_def display solid fill grain soft_noise shade_edges grid".split())

    def brushed(c, dirt=0):
        def f(k, rng):
            a = fill(c); a[..., :3] += grain(rng, 8) + (soft(rng)[..., None] - .5) * 16
            a[..., :3] += (rng.random((a.shape[0], 1)) - .5)[..., None] * 14
            if dirt: a[..., :3] = np.where((soft(rng) > 1 - dirt)[..., None], np.array((112, 72, 48)) + grain(rng, 12), a[..., :3])
            return edges(a, .2)
        return f

    S = Sheet("steel_ingot_3d"); top = S.cell("top", brushed(STEEL_L)); side = S.cell("side", brushed(STEEL)); end = S.cell("end", brushed(STEEL_D)); S.save()
    el = [box((3, 0, 5), (13, 2.2, 11), {"up": side, "down": end, "north": side, "south": side, "east": end, "west": end}),
          box((3.6, 2.2, 5.6), (12.4, 4, 10.4), {"up": top, "north": side, "south": side, "east": end, "west": end}),
          box((5.2, 4, 7), (10.8, 4.25, 9), side)]
    item_def("steel_ingot", model("steel_ingot", S, el, display(4, 10, "flat")))

    S = Sheet("rebar_3d"); bar = S.cell("bar", brushed((118, 104, 94), .30)); rib = S.cell("rib", brushed((92, 82, 76), .2)); S.save()
    el = []
    for x, y, z0, z1 in ((5.2, 0, 1, 15), (8.6, 0, .4, 14.2), (6.9, 1.7, 1.6, 15.6)):
        el.append(box((x, y, z0), (x + 1.6, y + 1.6, z1), bar))
        for k in range(7): el.append(box((x - .2, y - .1, z0 + 1 + k * 1.9), (x + 1.8, y + 1.8, z0 + 1.4 + k * 1.9), rib))
    el.append(box((4.8, -.2, 5), (10.6, 1.2, 5.5), S.cells["rib"] if hasattr(S, "cells") and isinstance(S.cells, dict) and "rib" in S.cells else rib))
    item_def("rebar", model("rebar", S, el, display(4, 15, "flat")))

    S = Sheet("wire_mesh_3d"); wire = S.cell("wire", brushed(STEEL_L)); dark = S.cell("dark", brushed(STEEL)); S.save()
    el = [box((2, 0, 2.6 + k * 2.1), (14, .5, 3 + k * 2.1), wire) for k in range(6)] + [box((2.6 + k * 2.1, .4, 2), (3 + k * 2.1, .9, 14), dark) for k in range(6)]
    item_def("wire_mesh", model("wire_mesh", S, el, display(1, 12, "flat")))

    r = np.random.default_rng(5); a = np.array(STEEL, float) + (r.random((16, 16, 1)) - .5) * 14 + (r.random((16, 1, 1)) - .5) * 10
    Image.fromarray(a.clip(0, 255).astype(np.uint8)).save(A + "textures/block/steel_plain.png")
    i = Image.new("RGBA", (16, 16)); i.alpha_composite(emblem(16, WHITE + (255,))); i.save(A + "textures/item/header_facility.png")
    put(A + "models/item/header_facility.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "backrooms:item/header_facility"}})
    put(A + "items/header_facility.json", {"model": {"type": "minecraft:model", "model": "backrooms:item/header_facility"}})


def main():
    items()
    lang({"item.backrooms.steel_ingot": "Steel Ingot", "item.backrooms.rebar": "Rebar", "item.backrooms.wire_mesh": "Wire Mesh"})
    STY = {"facility": "Facility Door", "bolted": "Bolted Industrial Door", "chevron": "Chevron Door", "bulkhead": "Bulkhead Door", "blast": "Blast Door", "vault": "Vault Door"}
    from make_doors import SIZES
    lang({"block.backrooms.industrial_door": "Industrial Door", **{f"item.backrooms.door_{s}_{z}": f"{n} ({z.replace('x', '×')})" for s, n in STY.items() for z in SIZES[s]}})
    lang({"door.backrooms." + k: v for k, v in {"no_room": "There isn't room: it needs %s wide and %s high.", "powered": "It's held open by redstone.", "locked": "It's locked.", "code": "It wants a code.", "no_door": "It isn't joined to a door.", "not_yours": "It isn't yours to change.", "not_set": "Nobody has set its code yet.",
          "now_locked": "Locked.", "now_unlocked": "Unlocked.", "link_from": "Now use it on the door.", "link_first": "Use it on a panel or a keypad first.", "link_far": "That's too far away.", "linked": "Joined.",
          "reset": "The keypad has forgotten its code. Its owner can set a new one.", "reset_look": "Look at a keypad first.", "words_hint": "Sneak and use it with an empty hand to change what's written on it."}.items()})
    lang({"block.backrooms.door_panel_box": "Door Panel", "block.backrooms.door_keypad": "Keypad", "item.backrooms.linking_tool": "Linking Tool",
          **{"keypad.backrooms." + k: v for k, v in {"title": "Keypad", "new": "NEW CODE", "again": "AGAIN", "code": "ENTER CODE", "old": "OLD CODE", "granted": "ACCESS GRANTED", "denied": "DENIED", "set": "CODE SET", "different": "NOT THE SAME",
             "short": "TOO SHORT", "out": "WAIT", "locked": "LOCKED", "no_door": "NO DOOR", "mode": "Door: %s", "timed": "shuts by itself", "toggle": "stays as it is", "redstone": "Redstone: %s", "on": "opens it", "off": "ignored", "hint": "%s to %s digits. Number keys work too."}.items()},
          **{"doorwords.backrooms." + k: v for k, v in {"title": "What's written on it", "first": "Large", "second": "Small, underneath", "lift": "Opens: %s", "aside": "to the sides", "up": "upwards", "done": "Done"}.items()}})
    b = [M + "door_panel_box", M + "door_keypad"]
    for t in ("minecraft/tags/block/wither_immune", "minecraft/tags/block/dragon_immune", "minecraft/tags/block/mineable/pickaxe", "minecraft/tags/block/needs_iron_tool"): tag(t, b)
    for n in ("door_panel_box", "door_keypad"): put(A + f"blockstates/{n}.json", {"variants": {"": {"model": "backrooms:block/industrial_door"}}})
    d = [M + "industrial_door"]
    tag("backrooms/tags/block/anomalous_proof", d); tag("minecraft/tags/block/mineable/pickaxe", d); tag("minecraft/tags/block/needs_diamond_tool", d)
    put(A + "blockstates/industrial_door.json", {"variants": {"": {"model": "backrooms:block/industrial_door"}}}); put(A + "models/block/industrial_door.json", {"textures": {"particle": "backrooms:block/steel_plain"}})
    shapeless("steel_ingot", ["minecraft:iron_ingot", "minecraft:iron_ingot", "scrap_alloy"], "steel_ingot", 2)
    shapeless("rebar", ["steel_ingot"], "rebar", 2)
    shaped("wire_mesh", ["NN", "NN"], {"N": "minecraft:iron_nugget"}, "wire_mesh", 2)
    tag("backrooms/tags/block/reinforced", [M + "lab_reinforced_glass"])
    tag("backrooms/tags/block/anomalous_proof", [])
    for t in ("wither_immune", "dragon_immune"): tag("minecraft/tags/block/" + t, ["#" + M + "reinforced", "#" + M + "anomalous_proof"])


if __name__ == "__main__": main()
