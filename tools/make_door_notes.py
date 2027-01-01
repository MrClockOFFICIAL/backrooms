"""Writes docs/audio/doors_sources.md: where the doors' sounds come from (nowhere: they're worked out) and the numbers behind each, from make_door_sounds.py itself.

    python3 tools/make_door_notes.py
"""
import json, os, sys
import numpy as np
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_door_sounds as m

SHOWN = {"facility": "2x2", "bolted": "3x3", "chevron": "3x3", "bulkhead": "4x4", "blast": "3x3", "vault": "4x4"}
WHAT = {"facility": "A light steel leaf with foam in it, on rubber. The seal makes the blow long and soft, so there's hardly any ring.",
        "bolted": "Two leaves of ribbed plate with bare edges. They never meet at quite the same moment (4 to 13 ms apart), and the bolts and guards on them rattle after.",
        "chevron": "Two leaves with a zigzag edge: one side of the teeth meets, and 28 to 46 ms later the other.",
        "bulkhead": "Hydraulic. Its outside pipes ring on after the slam (a bar's modes: 1, 2.76, 5.4, 8.9 times 210 to 330 Hz).",
        "blast": "Filled with concrete, so it's dead: a long blow, the ground giving twice, nearly no ring and nothing loose.",
        "vault": "One round slab that rolls: weight on a track, then into its seat, and its clamps."}
rows = json.load(open("docs/audio/doors/measured.json"))
o = ["# The doors' sounds: sources and numbers", "",
     "**No recording is used anywhere in them, from any library or any game.** Every one is worked out by `tools/make_door_sounds.py` from what would make it: a panel's own plate modes, each bolt a blow of its own, gear teeth meeting, rollers over rail joints, chain over sprockets, oil through a valve, a gasket letting go. Then it's put in a room (`tools/acoustics/room.py`): a concrete passage, or a hall for the big ones. So there's no licence to list.",
     "", "**None of it has been heard by ear.** `tools/acoustics/check_doors.py` measures it (clipping, pure tones, takes too alike, loops that come round, dead silence, far ones that keep their highs). To hear it: `/backrooms audio room` builds a hall with the smallest and biggest door of each style; `/backrooms audio test doors_bolted` (and so on, or `doors_all`) plays them one after another.", "",
     "Shared by all: a gear motor's 17 teeth (21 on the chevron) against a wheel of 37 (45), so about 1 : 2.2 at the last pair; mains hum at 120 Hz; a rail joint every 55 cm of travel; bolts at the angles and times the animation has them; a warning beep every 0.7 s on doors four wide or four high.", ""]
for s, z in SHOWN.items():
    d, skin, fill, eta, eskin, loose, drive = m.STYLES[s]
    w, h = int(z[0]), int(z[2])
    lw = m.leaf(s, w)
    fs, mass, *_ = m.modes(lw, h, s)
    heavy = w * h / 4
    secs, db, mid, high = rows[f"slam_{s}_{z}"]
    o += [f"## {s.capitalize()} ({z.replace('x', ' × ')})", "", f"![{s}](doors/{s}.png)", "", WHAT[s], "",
          f"* **Leaf:** {lw:g} × {h} m, {d * 100:.1f} cm thick, skins of {skin * 1000:.0f} mm, filling {fill} kg/m²: about {mass:,.0f} kg. Lowest bending modes {', '.join(f'{q:.0f}' for q in sorted(f[0] for f in fs)[:4])} Hz; loss factor {eta:g} (its skin {eskin:g}).",
          f"* **Drive:** " + ("a nine-piston oil pump, 310 strokes a second at full flow" if drive == "hydraulic" else f"gear motor, {520 / heavy ** .33:.0f} teeth a second at full speed") + f"; opens in {m.OPEN[z]} s.",
          f"* **Room:** {'a hall and a passage' if w >= 3 else 'a passage'}; carries {m.RANGE[z]} blocks.",
          f"* **Measured (its slam, mean of ten takes):** {secs:.2f} s long, middle of its spectrum {mid:.0f} Hz, loudest 50 ms {db:.1f} dB below full scale.", ""]
open("docs/audio/doors_sources.md", "w").write("\n".join(o))
print("docs/audio/doors_sources.md")
