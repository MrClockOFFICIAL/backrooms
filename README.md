# Backrooms Level 0 Blocks (Fabric, Minecraft 26.3)

Adds seven indestructible Level 0 blocks:

| Block | ID |
|---|---|
| Backrooms Level 0 Wallpaper | `backrooms:level0_wallpaper` |
| Backrooms Level 0 Carpet | `backrooms:level0_carpet` |
| Backrooms Level 0 Carpet Stairs | `backrooms:level0_carpet_stairs` |
| Backrooms Level 0 Carpet Slab | `backrooms:level0_carpet_slab` |
| Backrooms Level 0 Ceiling Tile | `backrooms:level0_ceiling_tile` |
| Backrooms Level 0 Light | `backrooms:level0_light` |
| Backrooms Level 0 Flickering Light | `backrooms:level0_flickering_light` |

```
build/libs/backrooms-wallpaper-1.0.0.jar   <- put in .minecraft/mods/ with Fabric API
```

Requires Fabric Loader ≥ 0.20, Fabric API (built against `0.166.2+26.3`) and Java 25.
Find them in the **Building Blocks** creative tab, or e.g. `/give @s backrooms:level0_carpet`.

## Indestructible in survival

All seven blocks are handled the same way as bedrock:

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
point-blank TNT leaves them intact, and that the flickering light actually blinks, and saves screenshots to
`build/run/clientGameTest/screenshots/`.

## Sample screenshots

Captured in a real 26.3 client by the game test (`samples/`):

| | |
|---|---|
| ![](samples/01_level0_hallway.png) | ![](samples/02_level0_corridor.png) |
| ![](samples/08_carpet_floor.png) | ![](samples/04_level0_maze.png) |
| ![](samples/09_stairs_slabs.png) | ![](samples/10_stairs_slabs_front.png) |
| ![](samples/11_stairs_slabs_after_tnt.png) | ![](samples/06_tnt_after.png) |
| ![](samples/12_ceiling.png) | ![](samples/13_ceiling_hallway.png) |
| ![](samples/14_flicker_on.png) | ![](samples/15_flicker_off.png) |
| ![](samples/03_wall_closeup.png) | ![](samples/07_survival_hud.png) |
