#!/usr/bin/env python3
"""The stories and papers in tools/stories_*.py, as Java (src/main/java/net/lal/backrooms/rdd/Stories.java). A page that
wouldn't fit on the paper (about 13 lines of 33 characters) is split at a paragraph.

    python3 tools/make_stories.py
"""
import math
import sys

sys.path.insert(0, "tools")
from stories_serial import SERIAL
from stories_history import HISTORY
from stories_momo import MOMO
from stories_levels import LEVELS
from stories_more_a import MORE_A
from stories_more_b import MORE_B
from stories_more_c import MORE_C
from stories_more_d import MORE_D
from stories_lattice import LATTICE
from stories_clock import CLOCK
from stories_clock_b import CLOCK_B
from stories_clock_c import CLOCK_C
from stories_clock_d import CLOCK_D
from stories_studio import STUDIO
from stories_offices import OFFICES
from stories_home import HOME
from stories_water import WATER
from stories_weed import WEED
from stories_bacteria import BACTERIA
from stories_basement import BASEMENT
from stories_new_studio import NEW_STUDIO
from stories_new_pools import NEW_POOLS
from stories_new_offices import NEW_OFFICES
from stories_new_home import NEW_HOME
from stories_new_basement import NEW_BASEMENT
from stories_new_water import NEW_WATER
from stories_fun import FUN
from stories_shop import SHOP
from stories_stair import STAIR
from stories_pipes import PIPES
from stories_lot import LOT
from stories_rdd import RDD_NEW
from stories_collective_new import COLLECTIVE_NEW
from stories_potholes_new import POTHOLES_NEW
from stories_level0_new import LEVEL0_NEW
from stories_lot_new import LOT_NEW
from stories_lattice_new import LATTICE_NEW
from stories_dream import DREAM_NEW
from stories_motion import MOTION_NEW
from stories_mill import MILL_NEW
from stories_town import TOWN

COLS, ROWS = 33, 12


def lines(text):
    return sum(max(1, math.ceil(len(l) / COLS)) for l in text.split("\n"))


def fit(page):
    """Splits a page at paragraph breaks until every piece fits."""
    if lines(page) <= ROWS: return [page]
    sep = "\n\n" if "\n\n" in page else "\n"                     # (a transcript: split between its lines)
    paras = page.split(sep)
    out, cur = [], ""
    for p in paras:
        cand = (cur + sep + p) if cur else p
        if cur and lines(cand) > ROWS:
            out.append(cur)
            cur = p
        else:
            cur = cand
    out.append(cur)
    for o in out:
        if lines(o) > ROWS: print("  still long:", repr(o[:60]), lines(o))
    return out


def java(s):
    return '"' + s.replace("\\", "\\\\").replace('"', '\\"').replace("\n", "\\n") + '"'


entries = []
for group in (SERIAL, HISTORY, MOMO, LEVELS, MORE_A, MORE_B, MORE_C, MORE_D, LATTICE, CLOCK, CLOCK_B, CLOCK_C, CLOCK_D, STUDIO, OFFICES, HOME, WATER, WEED, BACTERIA, BASEMENT, NEW_STUDIO, NEW_POOLS, NEW_OFFICES, NEW_HOME, NEW_BASEMENT, NEW_WATER, FUN, SHOP + STAIR, PIPES, LOT, TOWN, MILL_NEW, MOTION_NEW, DREAM_NEW, LATTICE_NEW, LOT_NEW, LEVEL0_NEW, RDD_NEW, COLLECTIVE_NEW, POTHOLES_NEW):
    for series, place, title, text in group:
        pages = []
        for p in text.strip().split("\n---\n"):
            pages += fit(p.strip())
        entries.append((series, place, title, pages))

body = []
for series, place, title, pages in entries:
    ps = ",\n                ".join(java(p) for p in pages)
    body.append(f"            new Lore.Entry({java(place)}, {java(title)}, new String[]{{\n                {ps}}}, {java(series) if series else 'null'})")
PART = 300                                                    # (one method may hold only so much: the papers are listed in parts)
parts = [body[i:i + PART] for i in range(0, len(body), PART)]
methods = "\n".join(f"""
    private static List<Lore.Entry> part{n}() {{
        return List.of(
{",".join(chr(10) + b for b in part)[1:]});
    }}""" for n, part in enumerate(parts))
calls = "\n".join(f"        all.addAll(part{n}());" for n in range(len(parts)))
src = f"""package net.lal.backrooms.rdd;

import java.util.ArrayList;
import java.util.List;

/**
 * The stories and the rest of the papers (written in tools/stories_*.py, made into this by tools/make_stories.py: edit those,
 * not this): six serial stories found a part at a time across the levels, the Department of Spatial Research's hidden history,
 * Momo's story (nobody agrees), and more about every level.
 */
final class Stories {{
    private Stories() {{}}

    static List<Lore.Entry> all() {{
        List<Lore.Entry> all = new ArrayList<>();
{calls}
        return List.copyOf(all);
    }}
{methods}
}}
"""
open("src/main/java/net/lal/backrooms/rdd/Stories.java", "w").write(src)
print(len(entries), "papers,", sum(len(e[3]) for e in entries), "pages")
