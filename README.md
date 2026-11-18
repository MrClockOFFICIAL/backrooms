# linusisthebestfr's backrooms mod (Fabric, Minecraft 26.3)

Adds twelve indestructible Level 0 building blocks, a **Backrooms Generator** that
builds whole sections of Level 0 for you, and **Momo**, the first entity that lives
in them:

| Block | ID |
|---|---|
| Backrooms Level 0 Wallpaper (classic chevron) | `backrooms:level0_wallpaper` |
| … (Dots), (Floral), (Floral Stripe), (Grasscloth), (Damask) | `backrooms:level0_wallpaper_dots`, `_floral`, `_floral_stripe`, `_grasscloth`, `_damask` |
| Backrooms Level 0 Carpet | `backrooms:level0_carpet` |
| Backrooms Level 0 Carpet Stairs | `backrooms:level0_carpet_stairs` |
| Backrooms Level 0 Carpet Slab | `backrooms:level0_carpet_slab` |
| Backrooms Level 0 Ceiling Tile | `backrooms:level0_ceiling_tile` |
| Backrooms Level 0 Light | `backrooms:level0_light` |
| Backrooms Level 0 Flickering Light | `backrooms:level0_flickering_light` |
| Backrooms Generator | `backrooms:backrooms_generator` |
| Momo (entity) | `backrooms:momo` (spawn egg `backrooms:momo_spawn_egg`) |

```
build/libs/backrooms-wallpaper-1.0.0.jar   <- put in .minecraft/mods/ with Fabric API
```

Requires Fabric Loader ≥ 0.20, Fabric API (built against `0.166.2+26.3`) and Java 25.
Find them in the **Building Blocks** creative tab, or e.g. `/give @s backrooms:level0_carpet`.

## Indestructible in survival

All the building blocks are handled the same way as bedrock (the generator itself is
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

Place it, then **right-click** it. It builds a **201×201** section of Level 0 and is
used up in the process. Every section is planned from fresh randomness, so no two
layouts are ever the same.

**Sections connect.** Sections sit on a fixed world grid (one every 200 blocks;
neighbours share their boundary wall), and the mod remembers which ones exist and
at what floor height:

* **Used outside the backrooms**, it builds the grid section it stands in and drops
  you into it (its own cell is kept clear for you). If an existing section is next
  door, the new one takes that section's floor height, even if you placed the
  generator higher or lower, and cuts doorways through the shared wall wherever both
  sides have headroom, so you can walk straight from one to the other.
* **Used inside the backrooms**, it builds the next section along, on the side whose
  edge is closest to the generator, and joins it on. You stay where you are.
* A section joins **every** existing neighbour on the same floor, so filling in a
  corner connects it on both sides.
* If all four neighbours of the section you're in already exist, it tells you so
  and does nothing.

Inside a section:

* **Hallways**: the area is a 40×40 grid of 4×4 cells. A maze carver cuts winding
  hallways and dead ends, then about a quarter of the remaining walls are knocked
  out so routes loop back on themselves. Openings are a random mix of full-width
  gaps and 1–2 block doorways.
* **Rooms**: 40–60 groups of cells are merged into larger rooms, each with its own
  architecture:
  * *pillar rooms*: a grid of posts plus stray pillars
  * *room within a room*: a sealed wallpaper box with no way in
  * *stairs to nowhere*: a carpet staircase that climbs straight into the ceiling
  * *hanging beams*: wallpaper beams dropping from the ceiling across the room
  * *half walls*: knee- and waist-high walls in the middle of the floor
  * *platforms*: a raised carpet-slab dais
  * plain open rooms
* **Rare big spaces**: about 4 sections in 10 get a **long hallway**, a dead-straight
  corridor 70–160 blocks long, lit end to end, with only narrow doorways off its sides
  (about 1 in 8 sections get two). About 1 in 3 get a **big room** of up to 50×40 blocks
  with a few scattered pillars.
* **Heights**: most of it has 4 blocks of headroom. 16–27 cramped **2-high zones**
  run through each section, a handful of rooms have **7-high ceilings**, and every
  section has a **12-high pillared hall** (about a third have two). Where two heights meet, the opening drops to the lower
  ceiling with wallpaper above it.
* **Wallpaper**: the section is papered in patches (and each merged room in its own
  paper), mixing all six wallpapers. The classic chevron covers about 30%, and each of
  the other five about 14%.
* **Lights**: about half the cells get a ceiling light; about 1 in 8 of those
  flickers.

Everything is reachable from where you start, except the sealed rooms, which are
meant to be unreachable. A section takes about 0.6 s to build. It replaces whatever
was in its footprint up to its ceiling, so it's best used on flat ground or
underground. It is built from the indestructible blocks, so you can't dig your way
out in survival.

## Momo

> **Classification:** Euclid · **Threat:** High · 150 HP · 1.5 blocks tall · speed 0.32 ·
> 8 damage · notices you from 45 blocks · follows you up to 60 blocks

A starved, bird-bodied figure: a large head hanging at a crooked angle, huge bulging
white eyes with black pupils, in sockets sunk almost to black (they glow faintly in the dark, so when
the lights die they're what you see first), a small flat nose, a raw smile cut far too
wide, long wet black hair parted in the middle with strands across her face, a hunched
body with ribs and spine showing and no arms, and two long scaly bird legs ending in
black talons. She moves in jerky stop-motion, twitches violently, and every so often
snaps her head around like an owl. She lives only in generated backrooms and turns up every few minutes. She is not a
normal hostile mob. The first time she only watches; after that she hunts more and
more often, so whenever you see her you can't tell which it will be. **Hit her and she
always hunts you.** A Momo from a spawn egg or `/summon` comes straight for the nearest player.

### How she behaves

She has four states, each its own module (`momo/ai/`):

1. **Observing**: she appears at the far end of a long hallway, usually one behind you,
   so she is there when you turn around. She stands completely still and watches, her
   head slowly turning to follow you. Walk toward her and she is gone before you get
   within 8 blocks (from the 2nd encounter on, she may lunge at you instead). When the
   watch ends, she either leaves or starts to follow.
2. **Stalking**: she shadows your general position from places you can't see, using the
   corridors, and now and then picks a doorway or corner where you might glimpse her.
   Look straight at her and she **freezes**. Stare long enough and she leaves, or, later
   on, snaps into a hunt. When you look away she moves on, sometimes walking and sometimes
   just *being somewhere else*. She never stays in view for long.
3. **Hunting**: the lights around her die, there is a scream, and she runs you down
   through the maze (ordinary pathfinding, so doors and corridors work), head thrust low
   and forward, and lunges to bite: 8 damage a bite. Hunts don't last: she gives up if she loses you (out of sight *and* more than
   16 blocks away for 11 s), when the hunt runs its course (20–50 s), or at random. When a
   hunt breaks off there's a 55% chance she **comes back hunting** from somewhere else a
   few seconds later.
4. **Vanishing**: a moment of stillness and she is simply not there. There is no death
   animation, even if you kill her; footsteps and a drone carry on briefly where she
   stood. She then goes dormant until the encounter cooldown passes.

**How she knows you're looking:** she checks whether she is within about 22° of the
centre of your view with nothing solid in between (a dot product plus one raycast).
Anywhere in your view, within about 60°, counts as "visible", which she avoids.

**Memory:** each Momo remembers where she last saw you and the corners she already
used. Across encounters, the world remembers your encounter count, how recent
encounters ended and where she appeared, so she never shows up in the same spot twice
in a row. If you keep charging at her she gets bolder; after a hunt she tends to come
back stalking.

**False sightings:** sometimes what you see far down a hallway is only an apparition.
It looks identical, but it is sent only to you (nobody else can see it). It has no AI,
can't be hit and makes no sound, and it is gone when you get within about 15 blocks.

**The environment:** around her, ceiling lights stutter and cut out for a moment. They
always come back on by themselves, even if the chunk unloads mid-flicker, and no block
is ever broken. A distorted drone grows louder as she gets closer, with whispers when
she is near. Footsteps sound in the corridor next to yours, and a heartbeat plays when
she is hunting close by. During a hunt you may get a few seconds of Darkness.

### Encounter progression

Your Nth encounter uses stage N (the last stage repeats):

| Encounter | How it opens | Watching turns into following | Follows that become hunts | Opens with a hunt |
|---|---|---|---|---|
| 1st | watching from 28–42 blocks | 45% | never | never |
| 2nd | watching 18–30 (35%), following (41%) or hunting (24%) | 75% | 73% | 24% |
| 3rd | watching (19%), following (35%) or hunting (45%) | 90% | 90% | 45% |
| 4th+ | watching (9%), following (31%) or hunting (60%) | 95% | 90% | 60% |

Staring her down while she follows, or walking up to her while she watches, can also
make her snap into a hunt from the 2nd encounter on. Hurting her always starts a hunt.
Every number above is in the config. (Old config files are replaced with these
defaults automatically.) She can't hurt players in Creative mode, so test in Survival.

### Spawning

Every 20 s, each player standing inside generated backrooms gets one roll (8%, a bit
higher deep inside a large connected area, lower in a lone section). Of the rolls that
succeed, a quarter are only a false sighting. A real encounter needs the
cooldown (2.5 minutes) since the last one, at most one active Momo per player, and at most
`maxActiveMomo` in the world. She never appears within 18 blocks of you, and never
pops into existence in your field of view at close range. In practice that's roughly
one real encounter every 5 minutes spent in the backrooms.

She is never saved to disk. If her chunk unloads, her target logs off or wanders more
than 60 blocks away, or the server stops, she simply vanishes and the history decides
when she returns. All behaviour runs on the server: clients only receive her current
state for animation, so she works the same in multiplayer.

### Config: `config/backrooms-momo.json`

Created with defaults on first launch. Edit it and use `/momo reload`, or restart.
Health, speed and damage apply to Momo spawned after a restart.

| Setting | Default | |
|---|---|---|
| `configVersion` | 3 | files from older defaults are replaced automatically |
| `spawnCheckIntervalTicks` | 400 | ticks between spawn rolls per player |
| `spawnChance` | 0.08 | chance per roll that something happens |
| `apparitionChance` | 0.25 | share of those that are only a false sighting |
| `encounterCooldownTicks` | 3000 | minimum time between real encounters |
| `apparitionCooldownTicks` | 2400 | minimum time between false sightings |
| `maxActiveMomo` | 1 | in the whole world |
| `minSpawnDistance` | 18 | |
| `minConnectedSections` | 1 | require a larger backrooms before she appears |
| `maxHealth` / `movementSpeed` / `attackDamage` | 150 / 0.32 / 8 | |
| `detectionRange` / `stalkingRange` | 45 / 60 | |
| `vanishWhenApproachedWithin` | 8 | while she is watching |
| `huntProbability` | 0.6 | base chance a stalk escalates (× stage multiplier) |
| `resumeHuntChance` | 0.55 | chance a broken-off hunt resumes from elsewhere |
| `huntRandomBreakOffChancePerTick` | 0.0006 | |
| `huntLoseTrackTicks` | 220 | |
| `ambientSoundIntervalTicks` | 90 | drone/whisper frequency |
| `footstepIntervalTicks` | 160 | phantom footsteps frequency |
| `lightFlickerIntervalTicks` | 70 | light disturbance frequency |
| `darknessChance` | 0.3 | per disturbance during a hunt |
| `stages[]` | (see the table above) | the progression, one entry per encounter |

### Commands (operators)

`/momo spawn observe|stalk|hunt` · `/momo apparition` · `/momo status` (your encounter
count, stage and recent history) · `/momo encounters reset` · `/momo encounters set <n>`
· `/momo reload`

### Sounds

All of Momo's sounds are original, synthesised by `tools/make_momo_sounds.py` into
`assets/backrooms/sounds/momo/`, with 2–4 variants of each: a wavering distorted drone
that grows as she approaches, breathy wordless whispers (some reversed), a slow
broken laugh while she stalks you out of sight, footsteps on carpet with talons
clicking, a sliding screech when a hunt begins, a wet crunching bite, a distorted
shriek when hurt, a heartbeat when she's close, a dying ballast buzz when lights fail,
and a reversed rush of air that cuts off dead when she vanishes. To use your own
recordings, replace the .ogg files (mono Ogg Vorbis) or edit `sounds.json`.

### Assets worth hand-making

Everything works as shipped, but these would benefit from an artist:

* **Model and animation**: a hand-built box model with procedural animation
  (`momo/client/MomoModel.java`): a bird's stride with a head-bob, a low forward
  hunting posture, and a lunging bite. A proper modelled and keyframed version (e.g. made in
  Blockbench) would be a big step up.
* **Texture**: generated by `tools/make_momo.py` at 256×256 on the model's UV layout,
  plus `momo_eyes.png`, the fullbright glow layer for her eyes. Hand-painting it would help.

### Code layout

```
momo/MomoEntities, MomoEntity, MomoApparition, AbstractMomo   registration, entity, false sighting
momo/ai/          MomoStateManager, Observation/Stalking/Hunting/DisappearanceBehavior,
                  PlayerObservation (look detection), MomoMemory, LurkPointFinder
momo/encounter/   EncounterTracker (saved per-player history), EncounterProgression
momo/effects/     MomoEnvironment (lights, darkness)
momo/sound/       MomoSounds (registration), MomoSoundDirector (rate-limited audio)
momo/spawn/       MomoSpawner
momo/config/      MomoConfig
momo/client/      MomoModel, MomoRenderer, MomoRenderState, MomoClient
```

## Doorways, baseboards, crown molding, outlets, light switches and thermostats

Every wall that stands on the floor gets a **white baseboard** along its bottom (each
wallpaper has a "with Baseboard" block that the generator uses for the lowest wall
block), and now and then you'll find a **wall outlet** low on a wall, just above the
baseboard: about one wall spot in 140, never two close together (roughly 100-150 per
section). Outlets are thin plates you can walk through; place them yourself on any
wall. Both are indestructible like the rest.

| | |
|---|---|
| ![](samples/48_outlet.jpg) | ![](samples/49_baseboards.jpg) |

**Doorways** are mostly 1 wide and 3 high (about a quarter are only 2 high), now and
then 2 wide; wide-open walls are rare. Every doorway has a white **casing**: trim that
stands proud of the wall on both sides, running up the jambs and across the head, with
the inside of the frame lined in white (the "Door Frame" block of each wallpaper). The
Bacteria are 2.9 blocks tall, so a 2-high doorway is somewhere they can't follow you;
they only ever turn up where they can walk to you.

| | |
|---|---|
| ![](samples/53_doorway.jpg) | ![](samples/54_doorway_angle.jpg) |

Every wall also gets a white **crown molding** where it meets the ceiling (fillet,
cove and bead), running over doorways too: each wallpaper has a "with Crown Molding"
block for the top block of every wall.

![](samples/52_crown_molding.jpg)

**Light switches** sit beside doorways at switch height. They work: flip one and every
ceiling light within 7 blocks goes dark and stays dark until you flip it back (flickering
lights start flickering again). Momo and The Bacteria can still knock out the lights
that are on. **Thermostats** are rare (a handful per section), a little higher up: press
one and it tells you the temperature. It is always 72°F. Almost always.

| | |
|---|---|
| ![](samples/50_light_switch.jpg) | ![](samples/51_thermostat.jpg) |

## Section themes

Each generated section picks one theme and uses **one wallpaper throughout**, with its own architecture:

| Theme | Wallpaper | Character |
|---|---|---|
| Level 0 (most common) | classic chevron | the familiar mix of halls, rooms and mazes |
| Open office | dots | few walls, wide open floors, pillared rooms |
| Apartments | floral | dense rooms off narrow, twisting corridors |
| Corridors | floral stripe | long hallways, very few rooms |
| High halls | grasscloth | 7-high rooms everywhere |
| Grand halls | damask | huge rooms and several 12-high halls |

## Poolrooms

**Poolrooms Generator:** place it on a backrooms floor and right-click it. The floor gives
way and a white tiled **spiral staircase** winds around a central column down into
a 129×129 poolroom, 12 blocks below. It needs about 24 blocks of room under the
backrooms floor; it refuses (with a message) if placed off the backrooms floor or
too close to the bottom of the world.

Every poolroom is different: a maze of tiled halls with arched openings, round
pillars, vaulted tunnels (some flooded), shallow flooding and **pools 1 to 6 blocks
deep** in several shapes. One to three **dark poolrooms** zones use deep navy tile,
dim blue lamps and deeper water. The water colour comes from the biome.

New blocks (all indestructible): Pool Tile (+ stairs, slab), Dark Pool Tile (+ stairs,
slab), Pool Light (flush panel), Pool Lamp and Dark Pool Lamp (hanging globes).

## The Bacteria

A 3-block-tall, glossy black lumpy mass on four long tangled stilt legs with claws,
and a fifth limb dangling from the middle. It is aggressive: once it finds you it
screeches and runs you down. It **always chases on foot**: when vanilla pathfinding
gives up on a long maze route, it floods the floor out from you and follows the
shortest walkable way (only through 3-high spaces, so the 2-high crawlspaces are the
only escape). It never teleports. It turns up about as often as Momo (roughly one every 8 minutes in Level 0).

It comes in five kinds, each with **its own model, texture and voice** (stats are
multiples of the base values in the config):

* **The Bacteria:** a lumpy black mass on a brim, four tangled stilt legs and a dangling limb.
* **Skittering Bacteria:** a small knotted body slung between six hair-thin legs whose knees
  arch high above it, with whipping feelers; scuttles in a fast tripod gait. Higher, clickier voice.
* **Bacteria Hulk:** a huge hunched mass knuckle-walking on massive clawed forelimbs, growths
  heaped on its back, a sagging maw hung with tendrils; slams both fists down. Deep, heavy voice.
* **Shade Bacteria:** tall, starved and almost human, arms to the floor, a drooping head that
  snaps sideways, a ragged veil of strands; glides. Muffled, breathy voice.
* **Blighted Bacteria:** a bloated, breathing sac of pustules with vent tubes, staggering on five
  uneven legs, dripping tendrils. Wet, gurgling voice.

| Kind | Look | Health | Speed | Damage | Special |
|---|---|---|---|---|---|
| The Bacteria (40%) | glossy black | 120 | 0.27 | 10 | |
| Skittering Bacteria (22%) | rust brown, scratched | 66 | 0.36 | 6 | small, attacks almost twice as fast |
| Bacteria Hulk (14%) | black, veined red | 228 | 0.22 | 16 | can't be knocked back, knocks you flying |
| Shade Bacteria (14%) | ash pale | 96 | 0.30 | 9 | silent: no screech, no clicking, doesn't disturb lights |
| Blighted Bacteria (10%) | green-black, pustules | 120 | 0.26 | 7 | Poison II and Nausea on hit |

**Both entities spawn only in Level 0, never in the poolrooms.** Config:
`config/backrooms-bacteria.json` (base stats and `variantWeights`). Spawn egg in the
Spawn Eggs tab (random kind). Operators: `/bacteria spawn [common|skitterer|hulk|shade|blight]`,
or `/summon backrooms:bacteria ~ ~ ~ {Variant:2}` (0-4 in the table's order).

## Ambience

* **Level 0:** a looping fluorescent hum and ballast buzz with low room tone and
  faint beating tones, plus occasional distant oddities (knocking, a reversed chime,
  a pressure swell, a groan in the walls, a second hum that stops dead).
* **Poolrooms:** a deep, heavy, near-silent wash with cavernous reverb, water
  lapping against tile and slow ethereal drones, plus drips and sloshes echoing far off.

Ambience fades between levels as you walk. All sounds are synthesised by
`tools/make_ambience.py` and `tools/make_bacteria.py`.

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

**Momo** (`tools/make_momo.py`): her 256×256 entity texture and spawn egg.

**Generator** (`tools/make_generator.py`): a steel frame around a patch of
wallpaper with a dark doorway cut into it.

**More wallpapers** (`tools/make_wallpapers.py`, 512×512): dots, floral sprigs, floral
stripe, grasscloth and damask, in the same faded olive-mustard family.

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
A second test plans 150 random layouts to check that everything is reachable,
then builds four sections in one world with real right-clicks: a fresh one, one
placed 3 blocks higher next to it (which must snap to its floor), one extended from
inside, and a corner section joining two. It checks they are all different and
walks the real world to make sure every section can be reached from the first,
then draws the combined floor plan and takes photos. A third test covers Momo: the
progression odds, then in real backrooms with a long hallway: a sighting at the
hallway's far end, look detection, vanishing when approached, freezing while stalked,
a hunt that navigates the maze and hurts the player, lights failing around her, dying
with no animation, a comeback, a false sighting, and the spawner on its own. Screenshots go to
`build/run/clientGameTest/screenshots/`.

## Sample screenshots

Captured in a real 26.3 client by the game tests (`samples/`).

### Generated sections

Floor plan of four connected sections (2×2, 401×401 blocks) read back from the
world: walls are dark, 2-high zones orange, tall halls blue, lights white and
flickering lights red. The section seams run through the middle both ways;
the doorways across them are the green marks.

![](samples/40_connected_map.png)

| | |
|---|---|
| ![](samples/42_through_a_into_b.jpg) | ![](samples/43_through_b_into_a.jpg) |
| ![](samples/44_through_b_into_c.jpg) | ![](samples/41_section_a_start.jpg) |
| ![](samples/45_tall_hall.jpg) | ![](samples/28_room_stairs_to_nowhere.jpg) |
| ![](samples/30_room_room_in_room.jpg) | ![](samples/33_low_zone.jpg) |
| ![](samples/25_room_tall_hall.jpg) | ![](samples/26_room_half_walls.jpg) |

### Momo

| | |
|---|---|
| ![](samples/60_momo_observing_hallway_end.jpg) | ![](samples/61_momo_observing_close.jpg) |
| ![](samples/65_momo_portrait.jpg) | ![](samples/66_momo_portrait_side.jpg) |
| ![](samples/67_momo_hunting_front.jpg) | ![](samples/63_momo_hunting.jpg) |
| ![](samples/64_momo_apparition.jpg) | ![](samples/68_momo_closeup.jpg) |
| ![](samples/69_momo_closeup_side.jpg) | |

### Poolrooms and The Bacteria

| | |
|---|---|
| ![](samples/80_pool_hole_from_backrooms.jpg) | ![](samples/81_pool_spiral_from_below.jpg) |
| ![](samples/82_pool_hall_1.jpg) | ![](samples/83_pool_hall_2.jpg) |
| ![](samples/84_pool_hall_3.jpg) | ![](samples/85_dark_poolrooms.jpg) |
![](samples/86_bacteria_lineup.jpg)

| | |
|---|---|
| ![](samples/91_bacteria_common.jpg) | ![](samples/87_bacteria_skitterer.jpg) |
| ![](samples/88_bacteria_hulk.jpg) | ![](samples/89_bacteria_shade.jpg) |
| ![](samples/90_bacteria_blight.jpg) | |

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
