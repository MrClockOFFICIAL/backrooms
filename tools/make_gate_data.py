#!/usr/bin/env python3
"""The Reality Displacement Device (30 Dec redo): names and screen texts, recipes, tags, samples, the hole's texture. Blocks: make_gate.py.

    python3 tools/make_gate_data.py
"""
import json, os
from PIL import Image

A, D = "src/main/resources/assets/backrooms/", "src/main/resources/data/"
PARTS = ["ring", "magnet", "core", "lamp", "pump", "generator", "conduit", "computer", "tower", "frame", "foot", "ramp"]


def w(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    json.dump(o, open(p, "w"), indent=1, ensure_ascii=False)


# ---- names -------------------------------------------------------------------------------------------------------------------
NAME = {
    "ring": ["Scrap Ring Slab", "Steel Ring Slab", "Precision Ring Slab"], "magnet": ["Copper-Wound Magnet", "Laboratory Magnet", "Precision Magnet"],
    "core": ["Scrap Displacement Core", "Laboratory Displacement Core", "Precision Displacement Core"], "lamp": ["Scrap Warning Light", "Steel Warning Light", "Signal Column"],
    "pump": ["Hand-Built Coolant Pump", "Laboratory Coolant Pump", "Precision Coolant Pump"], "generator": ["Drum Generator", "Diesel Generator", "Precision Generator"],
    "conduit": ["Hose and Cable", "Armoured Conduit", "Precision Conduit"], "computer": ["RDD Terminal", "RDD Workstation", "RDD Control Panel"],
    "tower": ["Scrap Coil Tower", "Laboratory Coil Tower", "Precision Coil Tower"], "frame": ["Pipe Scaffolding", "Steel Scaffolding", "Precision Scaffolding"], "foot": ["Scrap Bolted Foot", "Steel Bolted Foot", "Precision Bolted Foot"],
    "ramp": ["Plank Ramp", "Steel Ramp", "Precision Ramp"]}
L = {f"block.backrooms.gate_{k}_{t + 1}": NAME[k][t] for k in PARTS for t in range(3)}
L["block.backrooms.gate_far"] = "Displacement Hole"
G = {
    "title": "Reality Displacement Device",
    "needle.power": "Power", "needle.field": "Field", "needle.cooling": "Cooling", "needle.alignment": "Alignment", "strain": "Strain",
    "state.off": "Off", "state.priming": "Priming", "state.running": "Running", "state.opening": "Opening", "state.open": "OPEN", "state.closing": "Closing", "state.alarm": "GET AWAY", "state.wild": "Out of control",
    "wild.off": "Out of control", "wild.priming": "Priming", "wild.running": "Out of control", "wild.closing": "Sealing", "wild.wild": "Out of control", "wild.alarm": "GET AWAY", "wild.open": "Out of control", "wild.opening": "Out of control",
    "cmd.start": "Start", "cmd.open": "Open", "cmd.close": "Close", "cmd.seal": "Seal it", "cmd.off": "Off", "cmd.dest": "Dest", "cmd.timer": "Timer", "cmd.help": "Help", "cmd.desk": "Tapes",
    "timer.none": "Never shuts itself", "timer.safe": "Shuts after %s s", "timer.risky": "%s s, stay with it",
    "hint.off": "Ready. Press Start.", "hint.priming": "Filling the pump.", "hint.running": "Bring all four needles into their green bands. Then open it.",
    "hint.steady": "All steady. Open it.", "hint.hold": "Hold all four in the green: %s of %s.", "hint.open": "It's open. Walk in. It shuts in %s seconds.", "hint.open_free": "It's open. Walk in. Somebody has to hold the needles.",
    "hint.alarm": "It can't be held. Get away from the ring.", "hint.wild": "The hole is still there. Mend what burnt out, start it again and seal it.", "hint.seal": "Bring all four into the green, then press Seal it and hold them.",
    "need.no_ring": "No ring. Join one to this computer with conduit.", "need.bent": "The ring has to stand in one flat line.", "need.no_pump": "No coolant pump joined on.", "need.no_generator": "No generator joined on.", "need.no_lamp": "No warning light joined on.",
    "need.ring": "%s ring slabs missing. The first goes at %s %s %s.", "need.magnet": "%s magnets missing. The first goes at %s %s %s.", "need.core": "%s core missing. It goes at %4$s %2$s %3$s.".replace("%4$s %2$s %3$s", "%s %s %s"),
    "need.frame": "Not bolted down: %s scaffolding missing. The first goes at %s %s %s.", "need.foot": "Not bolted down: %s bolted feet missing. The first goes at %s %s %s.", "need.half": "%s is two blocks wide now, and there's no room for the rest of it. Clear the block on its right.",
    "need.blocked": "Something is in the opening at %s %s %s.", "need.burnt": "%s at %s %s %s is burnt out. Mend it.",
    "mend": "Burnt out. Mend it with %s x %s.",
    "pump.level": "Water: %s min %s s (holds %s min)", "pump.full": "It's full.", "generator.level": "Fuel: %s min %s s (holds %s min)", "generator.full": "It's full.",
    "place.level0": "Level 0", "place.parking_lot": "Parking Lot", "place.deep_pools": "Poolrooms", "place.fisher_mill": "Fisher Mill", "place.motion": "Motion", "place.dreamworld": "Dreamworld",
    "place.liminal_home": "Liminal Home", "place.level_fun": "Level Fun", "place.level_64bit": "64-bit", "place.home": "Home",
    "log.start": "Started.", "log.opening": "Opening.", "log.closing": "Closing.", "log.not_here": "It can't run here.", "log.not_ready": "It isn't finished.", "log.no_fuel": "No fuel in the generator.", "log.no_water": "No water in the pump.",
    "log.towers": "The coil towers are holding the field.", "log.no_towers": "The coil towers have let go of the field.", "log.broken": "A piece came off. It stopped.", "log.burst": "IT BURST.", "log.something": "Something came out.", "log.went": "%s went through.", "log.came": "%s came back.",
    "log.phase.off": "Shut.", "log.phase.priming": "Pump priming.", "log.phase.running": "Running.", "log.phase.opening": "The field is closing in.", "log.phase.open": "Open.", "log.phase.closing": "Pulling it shut.",
    "log.phase.alarm": "Strain past the limit.", "log.phase.wild": "Nothing is holding it.",
    "term.head": "RDD-1  HAND BUILT", "term.tanks": "FUEL %s  WATER %s", "term.to": "TO: %s", "term.timer": "TIMER: %s", "term.which": "Up or down? Try: power up 2", "term.what": "Don't know \"%s\". Type help.", "term.nowhere": "It has nowhere to go from here.",
    "term.only": "It only reaches %s.", "term.help1": "power / field / cooling / alignment, then up or down, then how many", "term.help2": "start, open, close, off. dest and timer change them. tapes: the drive", "term.help3": "arrow keys: left and right pick a needle, up and down push it",
    "term.help4": "Keep every number inside its lit band.",
    "desk.where": "Destination", "desk.timer": "Shut-off timer", "desk.log": "Log", "desk.fuel": "Fuel %s", "desk.water": "Water %s", "desk.research": "Research %s of %s", "desk.research_done": "Research done",
    "sample": "Sample taken. Research: %s", "sample.known": "It already knows this one.", "unlocked": "Research: the %s parts can be made now.", "tier.2": "steel", "tier.3": "precision",
    "locked": "Not yet. Research %s of %s: go through, and bring samples back to the computer."}
L |= {"gate.backrooms." + k: v for k, v in G.items()}
p = A + "lang/en_us.json"
lang = json.load(open(p))
lang = {k: v for k, v in lang.items() if not k.startswith(("gate.backrooms.",))} | L
json.dump(lang, open(p, "w"), indent=1, ensure_ascii=False)

# ---- the hole ----------------------------------------------------------------------------------------------------------------
i = Image.new("RGBA", (16, 16), (255, 255, 255, 255))
for y in range(8):
    for x in range(8): i.putpixel((x, y), (0, 0, 0, 255))
i.save(A + "textures/block/gate_hole.png")
w(A + "models/block/gate_far.json", {"textures": {"particle": "backrooms:block/gate_hole"}})
w(A + "blockstates/gate_far.json", {"variants": {"": {"model": "backrooms:block/gate_far"}}})
w(A + "items/gate_far.json", {"model": {"type": "minecraft:model", "model": "backrooms:block/gate_far"}})

# ---- tags --------------------------------------------------------------------------------------------------------------------
p = D + "minecraft/tags/block/mineable/pickaxe.json"
t = json.load(open(p))
for k in PARTS:
    for n in (1, 2, 3):
        b = f"backrooms:gate_{k}_{n}"
        if b not in t["values"]: t["values"].append(b)
json.dump(t, open(p, "w"), indent=1)

# ---- recipes: the first tier from overworld things only [ANSWER 30 Dec]; nothing that has to be found anywhere ----------------
M, B = "minecraft:", "backrooms:"
I, C, S, R, ALLOY, ANOM, CB, AC = M + "iron_ingot", M + "copper_ingot", M + "smooth_stone", M + "redstone", B + "reinforced_alloy", B + "anomalous_alloy", B + "circuit_board", B + "advanced_circuit"
g = lambda k, t: f"backrooms:gate_{k}_{t}"
REC = {
    ("ring", 1): (8, ["ICI", "CSC", "ICI"], {"I": I, "C": C, "S": M + "cobblestone"}), ("magnet", 1): (1, ["CCC", "CIC", "CRC"], {"C": C, "I": M + "iron_block", "R": R}),
    ("core", 1): (1, ["CAC", "ARA", "CAC"], {"C": M + "copper_block", "A": M + "amethyst_shard", "R": M + "redstone_block"}), ("lamp", 1): (2, [" G ", " T ", " C "], {"G": M + "glass", "T": M + "redstone_torch", "C": C}),
    ("pump", 1): (1, ["CPC", "CBC", "ICI"], {"C": C, "P": M + "piston", "B": M + "bucket", "I": I}), ("generator", 1): (1, ["CCC", "CFC", "IRI"], {"C": C, "F": M + "furnace", "I": I, "R": R}),
    ("conduit", 1): (8, ["WWW", "CRC", "WWW"], {"W": "#minecraft:wool", "C": C, "R": R}), ("computer", 1): (1, ["III", "IGR", "CPC"], {"I": I, "G": M + "glass", "R": M + "redstone_block", "C": C, "P": M + "repeater"}),
    ("ring", 2): (8, ["AIA", "ISA", "AIA"], {"A": ALLOY, "I": I, "S": g("ring", 1)}), ("magnet", 2): (1, ["ACA", "CMC", "ACA"], {"A": ALLOY, "C": M + "copper_block", "M": g("magnet", 1)}),
    ("core", 2): (1, ["AGA", "GKG", "ABA"], {"A": ALLOY, "G": M + "gold_ingot", "K": g("core", 1), "B": CB}), ("lamp", 2): (2, [" G ", " L ", " A "], {"G": M + "glass", "L": g("lamp", 1), "A": ALLOY}),
    ("pump", 2): (1, ["ABA", "APA", "AIA"], {"A": ALLOY, "B": CB, "P": g("pump", 1), "I": M + "iron_block"}), ("generator", 2): (1, ["ABA", "AGA", "AIA"], {"A": ALLOY, "B": CB, "G": g("generator", 1), "I": M + "iron_block"}),
    ("conduit", 2): (8, ["AAA", "CRC", "AAA"], {"A": ALLOY, "C": C, "R": R}), ("computer", 2): (1, ["AAA", "BPB", "ARA"], {"A": ALLOY, "B": CB, "P": g("computer", 1), "R": M + "redstone_block"}),
    ("ring", 3): (8, ["AQA", "QNQ", "AQA"], {"A": ALLOY, "Q": M + "gold_ingot", "N": ANOM}), ("magnet", 3): (1, ["NCN", "AMA", "NCN"], {"A": ALLOY, "N": ANOM, "C": AC, "M": g("magnet", 2)}),
    ("core", 3): (1, ["NDN", "CKC", "NDN"], {"N": ANOM, "D": M + "diamond", "C": AC, "K": g("core", 2)}), ("lamp", 3): (2, [" Q ", " L ", " A "], {"Q": M + "glowstone_dust", "L": g("lamp", 2), "A": ALLOY}),
    ("pump", 3): (1, ["ACA", "NPN", "AAA"], {"A": ALLOY, "C": AC, "N": ANOM, "P": g("pump", 2)}), ("generator", 3): (1, ["ACA", "NGN", "AAA"], {"A": ALLOY, "C": AC, "N": ANOM, "G": g("generator", 2)}),
    ("conduit", 3): (8, ["AAA", "GRG", "AAA"], {"A": ALLOY, "G": M + "gold_ingot", "R": R}), ("computer", 3): (1, ["GGG", "CPC", "NAN"], {"G": M + "glass", "C": AC, "P": g("computer", 2), "N": ANOM, "A": ALLOY}),
    ("tower", 1): (1, [" L ", "CWC", "SIS"], {"L": M + "lightning_rod", "C": M + "copper_block", "W": "#minecraft:logs", "S": M + "smooth_stone", "I": M + "iron_block"}), ("tower", 2): (1, ["ACA", "ATA", "ABA"], {"A": ALLOY, "C": M + "copper_block", "T": g("tower", 1), "B": CB}),
    ("tower", 3): (1, ["NCN", "ATA", "AAA"], {"N": ANOM, "C": AC, "T": g("tower", 2), "A": ALLOY}),
    ("frame", 1): (8, ["I I", " P ", "I I"], {"I": I, "P": "#minecraft:planks"}), ("frame", 2): (8, ["I I", " A ", "I I"], {"I": I, "A": ALLOY}), ("frame", 3): (8, ["A A", " Q ", "A A"], {"A": ALLOY, "Q": M + "gold_ingot"}),
    ("foot", 1): (4, ["N N", "III", "SSS"], {"N": M + "iron_nugget", "I": I, "S": M + "cobblestone"}), ("foot", 2): (4, ["N N", "IAI", "SSS"], {"N": M + "iron_nugget", "I": I, "A": ALLOY, "S": S}), ("foot", 3): (4, ["N N", "AAA", "SSS"], {"N": M + "gold_nugget", "A": ALLOY, "S": S}),
    ("ramp", 1): (4, ["  P", " PI", "PII"], {"P": "#minecraft:planks", "I": I}), ("ramp", 2): (4, ["  A", " AI", "AII"], {"A": ALLOY, "I": I}), ("ramp", 3): (4, ["  A", " AQ", "AQQ"], {"A": ALLOY, "Q": M + "gold_ingot"})}
for (k, t), (n, pat, key) in REC.items():
    used = set("".join(pat)) - {" "}
    assert used == set(key), (k, t, used, key)
    w(D + f"backrooms/recipe/gate_{k}_{t}.json", {"type": "minecraft:crafting_shaped", "category": "redstone", "pattern": pat, "key": key, "result": {"id": g(k, t), "count": n}})

# ---- samples: each kind once for each player (a datapack can add to it) -------------------------------------------------------
SAMPLES = ("almond_water puddle_water almond_milk old_bread canned_peaches old_medicine wayfinding_shard humming_stone stillwater_vial hollow_feather sodium_ember pocket_sunbeam wall_chalk lost_compass "
           "scrap_alloy film_splicer clay_mallet chlorinated_water pool_noodle lifeguard_whistle reality_fragment rdd_schematic_1 rdd_schematic_2 rdd_schematic_3 rdd_module_speed rdd_module_duration rdd_module_efficiency rdd_module_reliability lf_cake_slice lf_punch lf_sweets lf_kazoo "
           "can_beans can_soup mill_whistle packing_straw chemical_jar nitrogen_cube human_tooth lock_of_hair momo_note").split()
for n in SAMPLES: assert "item.backrooms." + n in lang, n
w(D + "backrooms/tags/item/gate_samples.json", {"values": [{"id": B + n, "required": False} for n in SAMPLES]})
# ---- the machines before this one: their blocks drop the matching new piece [ANSWER 30 Dec], and can't be made any more -------------
OLD = {"casing": "ring", "coil": "magnet", "regulator": "pump", "core": "core", "control": "lamp", "generator": "generator", "cable": "conduit", "computer": "computer"}
SWAP = {f"rdd_{a}_{t}": f"gate_{b}_{t}" for a, b in OLD.items() for t in (1, 2, 3)} | {"rdd_wire": "gate_conduit_1", "rdd_wire_hazard": "gate_conduit_1", "rdd_wire_braided": "gate_conduit_1", "rdd_ring_frame": "gate_ring_1", "rdd_magnet_tower": "gate_tower_1"}
for a, b in SWAP.items():
    w(D + f"backrooms/loot_table/blocks/{a}.json", {"type": M + "block", "pools": [{"rolls": 1, "entries": [{"type": M + "item", "name": B + b}], "condition": {"type": M + "survives_explosion"}}]})
    if os.path.exists(D + f"backrooms/recipe/{a}.json"): os.remove(D + f"backrooms/recipe/{a}.json")
    w(D + f"backrooms/recipe/{b}_from_{a}.json", {"type": M + "crafting_shapeless", "category": "redstone", "ingredients": [B + a], "result": {"id": B + b, "count": 1}})      # (and any already in a chest)
for m in ("duration", "efficiency", "reliability", "speed"):
    if os.path.exists(D + f"backrooms/recipe/rdd_module_{m}.json"): os.remove(D + f"backrooms/recipe/rdd_module_{m}.json")
print("gate data done")
