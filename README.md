# Backrooms Level 0 Blocks (Fabric, Minecraft 26.3)

Adds seven indestructible Level 0 building blocks, plus a **Backrooms Generator**
that builds whole sections of Level 0 for you:

| Block | ID |
|---|---|
| Backrooms Level 0 Wallpaper | `backrooms:level0_wallpaper` |
| Backrooms Level 0 Carpet | `backrooms:level0_carpet` |
| Backrooms Level 0 Carpet Stairs | `backrooms:level0_carpet_stairs` |
| Backrooms Level 0 Carpet Slab | `backrooms:level0_carpet_slab` |
| Backrooms Level 0 Ceiling Tile | `backrooms:level0_ceiling_tile` |
| Backrooms Level 0 Light | `backrooms:level0_light` |
| Backrooms Level 0 Flickering Light | `backrooms:level0_flickering_light` |
| Backrooms Generator | `backrooms:backrooms_generator` |

```
build/libs/backrooms-wallpaper-1.0.0.jar   <- put in .minecraft/mods/ with Fabric API
```

Requires Fabric Loader ≥ 0.20, Fabric API (built against `0.166.2+26.3`) and Java 25.
Find them in the **Building Blocks** creative tab, or e.g. `/give @s backrooms:level0_carpet`.

## Indestructible in survival

All seven building blocks are handled the same way as bedrock (the generator itself is
an ordinary block you can pick back up with a pickaxe):

| | |
|---|---|
| Mining | destroy time `-1`, so survival players never make progress (creative can still remove them) |
| Explosions | blast resistance 3,600,000: TNT, creepers, end crystals do nothing |
| Pistons | `PushReaction.IMMOVEABLE`, can't be pushed or pulled |
| Wither / Ender Dragon | in `#minecraft:wither_immune` and `#minecraft:dragon_immune` |
| Drops | no loot table, so they can't be harvested even by exploits that force a break |
| Mob spawning | mobs can't spawn on them |

The stairs and slab are also in the vanilla `#minecraft:stairs` / `#minecraft:slabs`
tags, so they behave like any other stairs and slabs (placement, shapes, double slabs).

## Ceiling and lights

* **Ceiling Tile**: one drop-ceiling tile per block. Each edge carries half a T-bar,
  so a ceiling of them forms a continuous grid.
* **Light**: a flush fluorescent panel that fits the same grid. Light level 15,
  rendered unshaded so it glows.
* **Flickering Light**: the same panel with a failing ballast. Mostly on (light 15),
  it cuts out for a few ticks at a time (light 3), often stuttering several times
  before settling. It runs on its own scheduled ticks, so no redstone is needed.

## Backrooms Generator

Place it, then **right-click** it. It builds a 66×66 section of Level 0 centred on
itself, is used up in the process, and drops you into the middle of it. Every
section is different.

* **Hallways**: the area is a 13×13 grid of 4×4 cells. A maze carver cuts winding
  hallways and dead ends, then about a quarter of the remaining walls are knocked
  out so routes loop back on themselves. Openings are a random mix of full-width
  gaps and 1–2 block doorways.
* **Rooms**: 4–7 groups of cells are merged into larger rooms, each with its own
  architecture:
  * *pillar rooms*: a grid of posts plus stray pillars
  * *room within a room*: a sealed wallpaper box with no way in
  * *stairs to nowhere*: a carpet staircase that climbs straight into the ceiling
  * *hanging beams*: wallpaper beams dropping from the ceiling across the room
  * *half walls*: knee- and waist-high walls in the middle of the floor
  * *platforms*: a raised carpet-slab dais
  * plain open rooms
* **Heights**: most of it has 4 blocks of headroom. 2–4 cramped **2-high zones**
  run through each section. Very rarely (about 1 in 12 sections) there is a
  **12-high pillared hall**. Where two heights meet, the opening drops to the lower
  ceiling with wallpaper above it.
* **Lights**: about half the cells get a ceiling light; about 1 in 8 of those
  flickers.

Everything is reachable from where you start, except the sealed rooms, which are
meant to be unreachable. The test checks this on 300 random layouts. The section
replaces whatever was in its footprint up to its ceiling, so it's best used on
flat ground or underground. It is built from the indestructible blocks, so you
can't dig your way out in survival.

## Textures

All textures are drawn procedurally (NumPy + Pillow) and tile seamlessly block to block.

**Wallpaper** (`tools/make_texture.py`, 1024×1024): straight stripe bands with small
arrow cut-outs, and double chevrons staggered between them whose arms run out to
join the stripe lines, on slightly aged paper. 4 stripe columns per block.

```sh
python3 tools/make_texture.py                          # 1024x1024, 4 columns per block (default)
python3 tools/make_texture.py --repeats 4 --size 2048  # 8 columns per block
python3 tools/make_texture.py --seed 7                 # different paper grain
```

**Carpet** (`tools/make_carpet.py`, 512×512): damp mustard-tan loop-pile office
carpet with per-tuft colour variation and faint water stains with tide lines.
The stairs and slab use the same texture.

```sh
python3 tools/make_carpet.py              # 512x512 (default)
python3 tools/make_carpet.py --seed 7     # different stains
```

**Generator** (`tools/make_generator.py`): a steel frame around a patch of
wallpaper with a dark doorway cut into it.

**Ceiling and lights** (`tools/make_ceiling.py`, 512×512): the yellowed mineral-fibre
tile with fissures and pinholes, the lit panel (prismatic diffuser over two tubes),
and the panel's unlit frame used while flickering.

```sh
python3 tools/make_ceiling.py
```

## Building and testing

```sh
./gradlew build                 # the mod jar
./gradlew runClientGameTest     # in-game test + screenshots (needs a display or xvfb-run)
```

The client game test builds a small Level 0 maze and an outdoor stair/slab
showcase, checks that a survival player can't mine any of the blocks, that
point-blank TNT leaves them intact, and that the flickering light actually blinks.
A second test right-clicks a real generator, plans 300 random layouts to check
that everything is reachable, builds a fixed-seed section (with the tall hall
forced on), draws its floor plan and photographs every room. Screenshots go to
`build/run/clientGameTest/screenshots/`.

## Sample screenshots

Captured in a real 26.3 client by the game tests (`samples/`).

### Generated sections

Floor plan of the fixed-seed section: walls are dark, 2-high zones orange, the tall
hall blue, lights white and flickering lights red; the green diamond is where you
start.

![](samples/20_layout_map.png)

| | |
|---|---|
| ![](samples/21_generated_view_1.jpg) | ![](samples/24_generated_view_4.jpg) |
| ![](samples/25_room_tall_hall.jpg) | ![](samples/28_room_stairs_to_nowhere.jpg) |
| ![](samples/30_room_room_in_room.jpg) | ![](samples/33_low_zone.jpg) |
| ![](samples/22_generated_view_2.jpg) | ![](samples/26_room_half_walls.jpg) |

### Blocks

| | |
|---|---|
| ![](samples/01_level0_hallway.jpg) | ![](samples/02_level0_corridor.jpg) |
| ![](samples/08_carpet_floor.jpg) | ![](samples/04_level0_maze.jpg) |
| ![](samples/09_stairs_slabs.jpg) | ![](samples/10_stairs_slabs_front.jpg) |
| ![](samples/11_stairs_slabs_after_tnt.jpg) | ![](samples/06_tnt_after.jpg) |
| ![](samples/12_ceiling.jpg) | ![](samples/13_ceiling_hallway.jpg) |
| ![](samples/14_flicker_on.jpg) | ![](samples/15_flicker_off.jpg) |
| ![](samples/03_wall_closeup.jpg) | ![](samples/07_survival_hud.jpg) |
