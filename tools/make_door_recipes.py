"""How the doors and the fittings are made (docs/plans/reinforced-blocks-and-doors.md, section 5), the door section they're built up from, the smithing-table
restyling, and what puts every one of the family's recipes in the recipe book (vanilla's way: when you first have what it's made of).

    python3 tools/make_door_recipes.py
"""
import glob, json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from make_facility import A, D, M, put, lang, tag, shaped, shapeless, cut, full
from make_doors import SIZES

V = "minecraft:"
DYE = {"blast": "black_dye", "bulkhead": "red_dye", "chevron": "brown_dye", "facility": "gray_dye"}


def doors():
    P, S, X, O, R, L = "door_section", "steel_plate", V + "piston", V + "obsidian", V + "redstone", "reinforced_alloy"
    shaped("door_section", ["PP", "PP"], {"P": S}, P, 1)
    shapeless("door_bolted_1x2", [P, S, S, X, O, R], "door_bolted_1x2")
    shapeless("door_bolted_2x2", [P, P, S, S, X, X, O, R], "door_bolted_2x2")
    shapeless("door_bolted_3x2", [P, P, P, X, X, O, R], "door_bolted_3x2")
    # the big ones take more than nine places: each is built up from the one before
    shapeless("door_bolted_3x3", ["door_bolted_2x2", P, S, S, X, X, O], "door_bolted_3x3")
    shapeless("door_bolted_4x3", ["door_bolted_3x3", P, L, L], "door_bolted_4x3")
    shapeless("door_bolted_4x4", ["door_bolted_4x3", P, S, S, X, X, L, L], "door_bolted_4x4")
    for z in ("3x3", "4x4"): shaped("door_vault_" + z, [" B ", "BDB", " B "], {"B": "rebar", "D": "door_bolted_" + z}, "door_vault_" + z)
    sizes = {}
    for s, zs in SIZES.items():
        for z in zs: sizes.setdefault(z, []).append(s)
    for z, ss in sizes.items():
        put(D + f"backrooms/tags/item/industrial_doors_{z}.json", {"replace": False, "values": [f"{M}door_{s}_{z}" for s in ss]})
        for s in ss:
            if s == "vault": continue
            put(D + f"backrooms/recipe/door_{s}_{z}_restyled.json", {"type": "minecraft:smithing_transform", "base": f"#{M}industrial_doors_{z}", "addition": full(V + DYE[s]) if s in DYE else M + "steel_ingot", "result": {"id": f"{M}door_{s}_{z}"}})
    put(D + "backrooms/tags/item/industrial_doors.json", {"replace": False, "values": [f"#{M}industrial_doors_{z}" for z in sizes]})


def fittings():
    I, S, R, C, G, L, B, K = "steel_ingot", "steel_plate", V + "redstone", "circuit_board", V + "glass", V + "redstone_lamp", "rebar", "steel_bulkhead"
    shapeless("door_panel_box", [V + "stone_button", R, I, L], "door_panel_box")
    shapeless("door_keypad", ["door_panel_box", V + "iron_ingot", V + "comparator", L], "door_keypad")
    shapeless("linking_tool", [I, R], "linking_tool")
    shapeless("airlock_light", [I, L, G], "airlock_light")
    shapeless("door_reader", ["door_panel_box", C, I], "door_reader")
    shapeless("keycard_blank", [C, V + "paper", I], "keycard_blank", 4)
    shaped("card_programmer", ["SGS", "SCS", "SRS"], {"S": S, "G": G, "C": C, "R": R}, "card_programmer")
    shaped("lockdown_control", ["GDG", "SCS", "SRS"], {"G": G, "D": V + "red_dye", "S": S, "C": C, "R": V + "redstone_block"}, "lockdown_control")
    for n, d in (("red_beacon", "red_dye"), ("amber_beacon", "orange_dye")): shaped(n, ["GDG", " L ", "IRI"], {"G": G, "D": V + d, "L": L, "I": I, "R": R}, n)
    shaped("emergency_strip_light", ["GGG", "ILI"], {"G": G, "L": L, "I": I}, "emergency_strip_light", 2)
    shaped("emergency_bulkhead_light", [" W ", "GLG", " I "], {"W": "wire_mesh", "G": G, "L": L, "I": I}, "emergency_bulkhead_light", 2)
    shapeless("facility_exit_sign", [V + "green_dye", G, L, I], "facility_exit_sign")
    shaped("battery_cabinet", ["SSS", "SRS", "SCS"], {"S": S, "R": V + "redstone_block", "C": C}, "battery_cabinet")
    signs = sorted(os.path.basename(p)[:-5] for p in glob.glob(A + "items/stencil_sign_*.json"))
    put(D + "backrooms/tags/item/stencil_signs.json", {"replace": False, "values": [M + s for s in signs]})
    for s in signs: cut(s, "steel_plate", s, 2); cut(s + "_again", "#backrooms:stencil_signs", s)
    shaped("roller_shutter", ["III", "INI", "IXI"], {"I": I, "N": V + "iron_chain", "X": V + "piston"}, "roller_shutter", 3)
    shaped("pressure_hatch", ["SBS", "BXB", "SBS"], {"S": S, "B": B, "X": V + "piston"}, "pressure_hatch")
    shaped("ventilation_duct", ["SSS", "S S", "SSS"], {"S": S}, "ventilation_duct", 16); cut("ventilation_duct_cut", S, "ventilation_duct", 2)
    shaped("ventilation_grate", ["I I", " W ", "I I"], {"I": I, "W": "wire_mesh"}, "ventilation_grate", 2); cut("ventilation_grate_cut", "steel_grating", "ventilation_grate")
    shaped("facility_camera", ["IIG", " CR"], {"I": I, "G": G, "C": C, "R": R}, "facility_camera")
    shaped("facility_monitor", ["III", "IGI", "RCR"], {"I": I, "G": G, "R": R, "C": C}, "facility_monitor")
    shaped("facility_intercom", ["IWI", "INI", "RCR"], {"I": I, "W": "wire_mesh", "N": V + "note_block", "R": R, "C": C}, "facility_intercom")
    shaped("frame_controller", ["KAK", "XCX", "KAK"], {"K": K, "A": "reinforced_alloy", "X": V + "piston", "C": C}, "frame_controller")
    shaped("cell_controller", ["KGK", "ACA", "KRK"], {"K": K, "G": G, "A": "reinforced_alloy", "C": "advanced_circuit", "R": R}, "cell_controller")
    shapeless("cell_kit", [V + "paper", V + "paper", V + "blue_dye", C, "linking_tool"], "cell_kit")


def section():
    """The door section: two steel skins on ribs, as an item."""
    p = lambda t: {"texture": "#" + t}
    def box(a, b, t, e=None):
        f = {}
        for n, (u, v, w, h) in {"north": (a[0], 16 - b[1], b[0], 16 - a[1]), "south": (a[0], 16 - b[1], b[0], 16 - a[1]), "east": (a[2], 16 - b[1], b[2], 16 - a[1]), "west": (a[2], 16 - b[1], b[2], 16 - a[1]),
                                    "up": (a[0], a[2], b[0], b[2]), "down": (a[0], a[2], b[0], b[2])}.items(): f[n] = {"uv": [u, v, w, h], **p(t)}
        return {"from": list(a), "to": list(b), "faces": f}
    el = [box((1, 0, 5), (15, 16, 6), "skin"), box((1, 0, 10), (15, 16, 11), "skin")] + [box((x, 0, 6), (x + 1, 16, 10), "rib") for x in (1, 5.3, 9.7, 14)] + [box((2, y, 6.2), (14, y + 1, 9.8), "rib") for y in (0, 7.5, 15)]
    d = lambda r, t, s: {"rotation": r, "translation": t, "scale": [s] * 3}
    put(A + "models/item/door_section.json", {"textures": {"skin": M + "block/facility/riveted_steel", "rib": M + "block/steel_plain", "particle": M + "block/facility/riveted_steel"}, "elements": el, "gui_light": "side", "display": {
        "gui": d([24, 215, 0], [0, 0, 0], .72), "ground": d([0, 0, 0], [0, 2, 0], .4), "fixed": d([0, 0, 0], [0, 0, 0], .7), "thirdperson_righthand": d([75, 45, 0], [0, 2.5, 0], .4), "firstperson_righthand": d([0, 45, 0], [0, 0, 0], .45),
        "thirdperson_lefthand": d([75, 225, 0], [0, 2.5, 0], .4), "firstperson_lefthand": d([0, 225, 0], [0, 0, 0], .45)}})
    put(A + "items/door_section.json", {"model": {"type": "minecraft:model", "model": M + "item/door_section"}})
    lang({"item.backrooms.door_section": "Door Section"})


def book():
    """Every recipe that's made of something of this family's, or makes it, is learnt when you first have its first own ingredient."""
    ours = set()
    for t in ("reinforced", "anomalous_proof"): ours |= {v for v in json.load(open(D + f"backrooms/tags/block/{t}.json"))["values"] if v.startswith(M)}
    names = json.load(open(A + "lang/en_us.json"))
    fam = {x[len(M):] for x in ours} | {"steel_ingot", "rebar", "wire_mesh", "door_section", "linking_tool", "cell_kit", "cinder_block", "padded_wall", "padded_wall_slab", "sandbags", "sandbag_slab", "keycard_blank", "roller_shutter", "door_reader", "airlock_light", "card_programmer", "lockdown_control",
           "red_beacon", "amber_beacon", "emergency_strip_light", "emergency_bulkhead_light", "facility_exit_sign", "battery_cabinet", "pressure_hatch", "ventilation_duct", "ventilation_grate", "facility_camera", "facility_monitor", "facility_intercom",
           "frame_controller", "cell_controller", "door_panel_box", "door_keypad"}
    n = 0
    for p in sorted(glob.glob(D + "backrooms/recipe/*.json")):
        r, k = json.load(open(p)), os.path.basename(p)[:-5]
        out = r.get("result", {}).get("id", "")[len(M):]
        if out not in fam and not out.startswith(("door_", "stencil_sign_")) and not out.endswith("reinforced_concrete_powder"): continue
        what = [r["base"]] if "base" in r else [r["ingredient"]] if "ingredient" in r else r["ingredients"] if "ingredients" in r else list(r["key"].values())
        what = [w for w in what if isinstance(w, str)]
        own = [w for w in what if w.lstrip("#").startswith(M)] or what
        put(D + f"backrooms/advancement/recipes/facility/{k}.json", {"parent": "minecraft:recipes/root", "criteria": {
            "has_it": {"conditions": {"items": [{"items": own[0]}]}, "trigger": "minecraft:inventory_changed"}, "has_the_recipe": {"conditions": {"recipes": M + k}, "trigger": "minecraft:recipe_unlocked"}},
            "requirements": [["has_the_recipe", "has_it"]], "rewards": {"recipes": [M + k]}})
        n += 1
    print(n, "recipes in the book")


if __name__ == "__main__":
    doors(); fittings(); section(); book()
