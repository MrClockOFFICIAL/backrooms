# Backrooms Level 0 Wallpaper (Fabric, Minecraft 26.3)

Adds one block, **Backrooms Level 0 Wallpaper** (`backrooms:level0_wallpaper`): the
mono-yellow wallpaper from Level 0, with a 2048×2048 texture (128× vanilla's detail) holding 16 stripe columns per block.

```
build/libs/backrooms-wallpaper-1.0.0.jar   <- put in .minecraft/mods/ with Fabric API
```

Requires Fabric Loader ≥ 0.20, Fabric API (built against `0.166.2+26.3`) and Java 25.
Find it in the **Building Blocks** creative tab, or `/give @s backrooms:level0_wallpaper`.

## Indestructible in survival

Handled the same way as bedrock:

| | |
|---|---|
| Mining | destroy time `-1`, so survival players never make progress (creative can still remove it) |
| Explosions | blast resistance 3,600,000 — TNT, creepers, end crystals do nothing |
| Pistons | `PushReaction.IMMOVEABLE`, can't be pushed or pulled |
| Wither / Ender Dragon | in `#minecraft:wither_immune` and `#minecraft:dragon_immune` |
| Drops | no loot table, so it can't be harvested even by exploits that force a break |
| Mob spawning | mobs can't spawn on it |

## Texture

`tools/make_texture.py` draws the texture procedurally (NumPy + Pillow) from the
reference photos' design: straight stripe bands with small arrow cut-outs, and
double chevrons staggered between them whose arms run out to join the stripe
lines, on slightly aged paper. Every
layer is periodic, so it tiles seamlessly block to block.

```sh
python3 tools/make_texture.py                     # 2048x2048, 16 columns per block (default)
python3 tools/make_texture.py --repeats 4 --size 1024   # 8 columns per block
python3 tools/make_texture.py --repeats 1 --size 512    # 2 columns per block
python3 tools/make_texture.py --seed 7            # different feathering/grain
```

## Building and testing

```sh
./gradlew build                 # the mod jar
./gradlew runClientGameTest     # in-game test + screenshots (needs a display or xvfb-run)
```

The client game test builds a small Level 0 maze, checks that a survival player
can't mine the wallpaper and that point-blank TNT leaves it intact, and saves
screenshots to `build/run/clientGameTest/screenshots/`.

## Sample screenshots

Captured in a real 26.3 client by the game test (`samples/`):

| | |
|---|---|
| ![](samples/01_level0_hallway.png) | ![](samples/02_level0_corridor.png) |
| ![](samples/03_wall_closeup.png) | ![](samples/04_level0_maze.png) |
| ![](samples/05_tnt_before.png) | ![](samples/06_tnt_after.png) |
| ![](samples/07_survival_hud.png) | |
