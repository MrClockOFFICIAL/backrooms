# linusisthebestfr's backrooms mod (Fabric, Minecraft 26.3)

Adds twelve indestructible Level 0 building blocks, a **Backrooms Generator** that
builds whole sections of Level 0 for you, and **Momo**, the first entity that lives
in them:

| Block | ID |
|---|---|
| Backrooms Level 0 Wallpaper (classic chevron) | `backrooms:level0_wallpaper` |
| … (Dots), (Floral), (Floral Stripe), (Grasscloth), (Damask), (Argyle), (Pinstripe), (Trellis), (Stained) | `backrooms:level0_wallpaper_dots`, `_floral`, `_floral_stripe`, `_grasscloth`, `_damask`, `_argyle`, `_pinstripe`, `_trellis`, `_stained` |
| Backrooms Level 0 Carpet | `backrooms:level0_carpet` |
| Backrooms Level 0 Carpet Stairs | `backrooms:level0_carpet_stairs` |
| Backrooms Level 0 Carpet Slab | `backrooms:level0_carpet_slab` |
| Backrooms Level 0 Ceiling Tile | `backrooms:level0_ceiling_tile` |
| Backrooms Level 0 Light | `backrooms:level0_light` |
| Backrooms Level 0 Flickering Light | `backrooms:level0_flickering_light` |
| Backrooms Generator | `backrooms:backrooms_generator` |
| Full Backrooms Generator | `backrooms:full_backrooms_generator` |
| Momo (entity) | `backrooms:momo` (spawn egg `backrooms:momo_spawn_egg`) |

```
build/libs/linusisthebestfr-backrooms-mod-beta-1.0.jar   <- put in .minecraft/mods/ with Fabric API
```

Releases come in two stages. Everything up to Alpha 1.15.02 was the **alpha** (released then as plain
1.0 ... 1.15.02); from Beta 1.0 on, it's the **beta**. Within a stage, a new update with features goes up
by 0.01 (Beta 1.0, Beta 1.01, ...), and minor fixes and bug patches to an update add a third number that
counts up from it (Beta 1.0.01, Beta 1.0.02, ...). The jar is named
`linusisthebestfr-backrooms-mod-beta-<version>.jar` (the alpha ones were `linusisthebestfr-backrooms-mod-<version>.jar`). Only keep the newest one in your mods folder.

| Version | What changed |
|---|---|
| Beta 1.0 | The first beta. **Smooth arches**: Level 0's wallpaper arches and the poolrooms' tunnel vaults are true curves now instead of stair-stepped blocks. **A new Level 0**: twelve floors stacked in every section, built near you as you go, made of zones chosen by weight (offices 40, large open rooms 20, corridors 20, atriums and multi-floor spaces 10, unusual spaces 10: storage, furniture piles, sunken holes, colonnades, laboratories and, about one zone in a hundred, an indoor garage street), with doorways (some round-topped, now and then a big arch) between every zone and fixed doorways to the neighbouring sections on every floor, so nothing is ever shut off. Stairwells join each floor to the next; atriums with balconies and sheer drops with no railing run two to six floors high. Areas you've already explored stay as they were. **The Reality Displacement Device**: build your own way into the backrooms in three tiers (rudimentary, intermediate, advanced), each part crafted separately, after researching its schematic in a research computer; schematics, reports and Reality Fragments are found in abandoned labs in Level 0, research sites in the Fisher Mill and a classified facility in the Potholes. It is an upright **ring gate** 9 across, drawn smooth and animated by tier (homemade copper, industrial steel, classified white with counter-rotating rings), with a round window onto the far side that grows from a pinpoint as the rift forms; 23 **lab blocks** (platforms, CRTs, gauges, oscilloscopes, warning lights and beacons, power and cooling plant, panels and glass) to build an installation round it. It works in the overworld and Level 0 only, at the 1:12 scale, any player can use any machine or rift, and it replaces the electromagnetic block's recipe (rifts already made still work). **The Collective**, a new level: an endless brutalist megastructure in nine kinds of sector (bulb corridors, dark service passages, an institutional wing, yellow ward corridors, pillar halls, a column cistern, timber mine tunnels, a fogged void crossed by bridges, open plazas) over three strata, with landmarks (the hall of doors, the cylinder plaza, the endless pillar hall, the surveyors' camp), survey notes to collect, hazards in some sectors, and its own sound for every kind of space. **The intercom**: five new tracks, *Sealed Away*, *Furniture Lament*, *Childishly Fresh Eyes*, *Heavenly Windows* and *Into Each Other's Eyes*, and a rare one, *Pipes* (one pick in thirty); *Furnished Dead End* is off the air for now; and no chime before a song any more. In: a cheap RDD's rift sometimes misfires there, or the rare stair-shafts in the Potholes. Out: the stairwells up to Level 0 |
| Alpha 1.15.02 | Momo is four times rarer in Level 0: about every 15 minutes instead of every 4 (her false sightings are rarer by the same amount). The Fisher Mill, its basements and her den are unchanged, and so is what she does once she's there |
| Alpha 1.15.01 | The intercom's broadcast is the same for everyone: come into Level 0 mid-song (or come back in) and it picks up at the point the broadcast is at, instead of starting the song over |
| Alpha 1.15 | **Intercom speakers** in Level 0, about ten to a section, high on the walls, all on one line like a building's PA: they play four tracks (All That Follows Is True, Furnished Dead End, Old Home Not Yet Built, Still Life) in random order, a chime before each and 20 seconds to a minute of quiet between. You can hear it anywhere in Level 0: clear near a speaker, quieter the further you get, down to a whisper. In the Parking Lot, heat spikes and fog come **20 times rarer**, blackouts **5 times rarer**. The flashlight lights a pool just ahead of you, fading along the beam, instead of a bright spot wherever the crosshair lands. The deep poolrooms: more walled-off halls (walls between the piers of the bright halls, the round-pillar halls and the waterpark, with doorways), no more window tiles anywhere, and no more wall fittings floating in mid-air (they're only put on walls that stay walls) |
| Alpha 1.14.01 | The Gothic Sector's walled-up arches are now one clean wall, floor to ceiling, with the arch taken out (most still have a plain doorway through). The flickering wallpaper that leads to the Parking Lot now flickers all over, through different shades of the backrooms' yellow |
| Alpha 1.14 | **A natural way in: rifts.** Craft an **Electromagnetic Sensitive Block** (iron and copper ingots, amethyst shards, a block of redstone), place it and power it with redstone: it shorts out and a thin, light-blue glowing **rift** tears open in its place, three blocks tall. Step in: from the overworld it takes you into Level 0, where **one backrooms block is twelve overworld blocks** (x and z divided by 12), and opens a rift there too, joined to the first, both ways. Build one inside the backrooms and it leads back out at twelve times the distance. **Flickering wallpaper** in Level 0 (about one section in six): walk into it and you noclip through into the Parking Lot. Most backrooms commands are now **operator-only** (everyone can still use /backroomshelp's basics and /backrooms where), and there's a new operator command, **/backrooms reset**, that wipes every backrooms level clean and builds it fresh. More walls in the Gothic Sector (arches walled up, with doorways) and in the deep poolrooms' blue levels. Fixed the yellow window squares tiling the Giant Atrium's walls (and the blue levels above it) |
| Alpha 1.13 | **Camps.** Very rarely, in Level 0, the Parking Lot and the Fisher Mill, somebody's camp: a big A-frame tent of grey cloth on lashed poles crossed over the top, or two little tents with a stove between, or a shack knocked together from plywood, scrap and pallets under a tarp, or (where there's no room) a tarp lean-to against a wall. Inside: **sleeping bags** and a **camp stash** (a footlocker of materials, lights, food and weapons); round it, **tripwires**, some with cans on. New **building blocks** you can break, pick up and place: plywood, grey cloth, blue tarp, cardboard, corrugated scrap, pallet boards, carpet scraps and taped patchwork, each as a full block, slab, **vertical slab** and **thin slab**, plus tent slopes, ridges and lashed poles; loose piles of them lie about in all three levels. New lights: camping lantern, candle in a jar, tin-can stove, chem lights in five colours, fairy lights, road flares (thrown), a **headlamp**. **Rope**: tie it across a room as a tripwire (it twangs, or with cans rattles, and tells you what crossed it, and trips it up), or hang it from a ceiling to climb. Weapons: nail plank, taped spear, rebar club, machete, hatchet, pipe wrench, slingshot (with ball bearings), bottle bombs, and spike boards to step on. Sleeping in a bag sets your spawn and steadies your sanity, but sometimes you don't wake up alone. The Bacteria no longer spawn in the poolrooms |
| Alpha 1.12.01 | **Level 1 is now The Parking Lot** (`/backrooms go parking_lot`, the Parking Lot Generator), and it's less open: concrete walls now run between many of its pillars, closing the garage off into aisles and rooms, some with gaps to slip through. Teleports to Motion are just called Motion now (`level94` and `dreamed_hills` are gone). The poolrooms' **water** is turquoise like real pool water over the white tiles, and stays dark blue in the blue levels. The pool floor and wall lights now glow only in their bulbs, not the whole block, so they no longer outshine the tiles. The **Smiler** looks more like itself: a face floating in the dark, big glowing white eyes and a wide grin of teeth, lighting up the dark around it, over a shape of smoke you can barely see |
| Alpha 1.12 | The **poolrooms are now far bigger**: a whole endless dimension (`backrooms:poolrooms`), five levels deep, built around you as you go. The old pools under Level 0 are its entrance: a **deep drain** at the bottom of their deepest pool pulls you down. Three white levels of twelve kinds of area (bright pool halls, arched tunnels, round-pillar halls, wavy terraces, shaft rooms, a dark waterpark, a giant two-storey atrium, lit-window corridors) and two **blue levels** (deep night pools, drowned halls, the blue grotto, the blue cathedral), each with its own look, lighting and **ambience**. Between levels: spiral stairs, ladders, waterfalls you can swim down, slides and drains. Pool **fittings** on the walls (showers, drinking fountains, hand dryers, first-aid boxes, PA speakers, pump panels, lifebuoys, depth markers, clocks, towels, skimmer nets, grab rails), deck and lifeguard chairs, hot-tub jets, mushroom and rock fountains, pool balls, and **lost property baskets**. New items with 3D models and sounds: **swim goggles**, **inflatable ring**, **pool noodle**, **lifeguard whistle**, **chlorine tablets** (and the chlorinated water they make). The Bacteria hunt the new levels too. The old pools' dark level is lit now (glowing tiles in its pool floors) |
| Alpha 1.11.01 | Level 1: **wall fittings** everywhere (thermostats, light switches that work, fire alarms, emergency buttons, intercoms, keypads, breaker boxes, meters, call boxes, stopped clocks, vents, valves, emergency lights, extinguishers); the temperature now varies room to room and can **only be read on the thermostats** (half in Celsius, half in Fahrenheit) or a **thermometer**, no longer on the HUD; new items with 3D models and sounds: **thermometer**, **key fob**, **glow stick**, **pocket fan**; a new creature, the **Smiler**, in the dark; new ambience for **Motion** (day and night) and for each of Level 1's sectors |
| Alpha 1.11 | **Level 1**, in its own dimension (`backrooms:level1`): an endless concrete parking garage, four floors deep, built around you as you go. Bare cracked concrete (clean, no stains), square pillars lettered by floor (A to D), buzzing fluorescent tubes, ducts and leaking sprinkler pipes, puddles, parking lines, ramps and switchback stairwells between the floors, walls with doors that go nowhere, exit signs (some in a script nobody can read) pointing at nothing, and here and there a dead car, red, blue, white or black, with no badges and no plates. About one region in five is the **Gild Sector** instead: a brighter, more colourful warehouse floor with slender columns, steel beams, panel lights everywhere, rooms boxed off by painted partitions, and stacks of **crates** of food and bottles. It's 27 degrees, and the heat spikes to 50; the puddles steam into a thick grey fog; the power fails now and then and every tube dies. A **thirst meter** (only in Level 1): heat and fog dry you out, Almond Water and Almond Milk quench it, and if it runs dry you slow down and then it hurts. The way in is a rare stairwell down from Level 0, to a steel door (or `/backrooms go level1`, or the **Level 1 Generator**); stairwell doors lead back up. New: the outlets there **charge your flashlight**; **Scrap Alloy** pried off the cars, crafted into an **Alloy Pipe** (a weapon) or a **Crowbar** (opens the padlocked maintenance lockers, and gets more scrap off a car); **Puddle Water**, which quenches your thirst but gives you **Hydrolitis** (nausea, poison, and your sanity slips) Its sectors: the **Gild Sector** (above); the **Gothic Sector**, vaulted, with round concrete columns flaring into curved arches; the **Ouroboros Sector**, the smallest, a single rare cell forever under construction, where faceless shadowy **workers** in overalls and hard hats endlessly take the place apart and put it back as it was, never noticing you, though their swings, their machines, their walking and what they drop off the scaffolding hurt you; and the **Fabled Sector**, the rarest, a walled-off cell of old wood and vermilion, frosted windows and glazed doors, strung with neon tubes and coloured cables |
| Alpha 1.10.03 | Down in the Fisher Mill's basements, now and then, Momo trails you at about 20 blocks for a minute or two, never closer, and never hunts; walk up to her and she's gone |
| Alpha 1.10.02 | Momo turns up a little more often: about every 4 minutes in the backrooms, and about every 3 in the Fisher Mill, where she's likelier to appear |
| Alpha 1.10.01 | Momo comes back about 5 to 7 minutes after each encounter (1.10 made it more like 15 to 20). Robbing her den's chest starts a hunt again, even in her first five encounters |
| Alpha 1.10 | Level 94 is now **Motion**, remodelled: endless round hills mown in rings, with little cream houses on top, roads winding through the valleys between them, water towers, picket fences, road signs, rivers, a welcome billboard, and the castle on a tall cone of mirror with a colourful inside. It's built around you as you go and never ends. `/backrooms go motion`. Momo hunts much less; her first five encounters with you she only watches or follows. You can lose the Bacteria in a chase. New: the **flashlight** (and batteries) in Level 0's supply boxes, the **old lantern** in the Fisher Mill. `/backroomskit` gives 10 crackers, 10 Almond Water and a flashlight. **Death jumpscares**: killed by Momo, the Bacteria, an Animation, the Lifeform or the blob, it lunges up into your face |
| Alpha 1.09.01 | Fix: the poolrooms' lighting. Rooms dug out under you stayed black on screen because the new light never reached your game; now it does. The tall halls are lit right down to the floor, and the dark poolrooms' blue lamps are bright enough to see a little by |
| Alpha 1.09 | Level 94 is now called the Dreamed Hills. `/backrooms go dreamed_hills` (or `level94`) takes you there. The Door to the Dreamed Hills is in the creative tab and in `/backrooms generators`, works wherever it is placed, and still appears naturally in about one Level 0 section in 40 |
| Alpha 1.08 | Level 94 is much bigger: a whole town about 480 blocks across (a grid of streets, hundreds of houses, parks with hills), in a wide ring of hills, 800 blocks across in all. It is built a bit at a time while you're there. Cars and milk vans are full size: cars are 2 x 5 blocks, vans 2 x 6 |
| Alpha 1.07 | Level 94: rooms and fixtures inside the houses (parlour, kitchen, bedroom, bathroom), root cellars dug into the hills, the castle's throne room and great hall (library, armoury) with a rope ladder up to it, and new items (Tin Whistle, Film Splicer, Clay Mallet, Picnic Basket, Pocket Sunbeam) in hutches, drawers, cellars and coffers. The Potholes: ambience, and dust storms every few minutes that kill you in seconds unless you're down a deep pothole or inside an obelisk |
| Alpha 1.06 | Level 94: a hand-made 1930s town (fountain of Almond Water, milk vans of Almond Milk, siren poles that play a happy tune by day, hills, a floating castle), reached through a rare mint-green door in Level 0. At night the music stops and the Animations come out. Level 0 now has stray furniture: chairs, desks, filing cabinets and lamps, some clipped into walls, sunk into the carpet or knocked over |
| Alpha 1.05 | Momo's head only wobbles a little while she chases you, with the odd small twitch, instead of shaking. Below 25 sanity, Momo's face jumps out at you on your screen now and then, with a scream |
| Alpha 1.04 | Fix: the Lost Compass points to the right crawl hole inside mills in the Fisher Mill dimension |
| Alpha 1.03 | Every custom item is a 3D model, animated (see "Items" below). Loose outlets: one outlet in a thousand trembles; punch it and it bursts, leaving a hole with a momoling crawling out. `/backroomskit` gives 10 Almond Water and 10 steak; operators can loosen an outlet with `/backrooms loosen` |
| Alpha 1.02 | `/backrooms locate [any\|crawl_hole\|sewer_grate\|manhole\|generator]` finds the nearest level teleporter block |
| Alpha 1.01 | Each level has its own dimension: Level 0 with the poolrooms (built on ahead of you as you walk), the Fisher Mill, and the Potholes. Crawl holes match the wallpaper of the wall they are in. A sewer grate under the flooded basement's water leads to the Potholes. New commands: `/backroomshelp` and `/backrooms` (with `exit`, `where`, `hint`, `sanity`, `go`, `kit` and `generators`). |
| Alpha 1.0 | The jar renamed (it was `backrooms-wallpaper-1.0.0.jar`); everything up to here: Level 0 and its generators, Momo, the poolrooms, The Bacteria, the Fisher Mill and its basements, Momo's den, The Fisher Mill Lifeform, sanity and Almond Water, Level 0's basement, and the Potholes (2048 blocks square, in its own dimension) |

Requires Fabric Loader ≥ 0.20, Fabric API (built against `0.166.2+26.3`) and Java 25.
Find them in the **Building Blocks** creative tab, or e.g. `/give @s backrooms:level0_carpet`.

## Dimensions

Each level is its own dimension:

| Dimension | What's in it | Ways in |
|---|---|---|
| `backrooms:level0` | Level 0, its basements, and the poolrooms under it | A Backrooms Generator or Full Backrooms Generator used anywhere else builds Level 0 at the same coordinates in this dimension and puts you there; `/backrooms` drops you somewhere random in it |
| `backrooms:fisher_mill` | The Fisher Mills: each one in its own square, 1024 blocks apart | The crawl hole a Fisher Mill Generator knocks through a wall |
| `backrooms:level94` | Motion: endless mown hills with houses on top, roads between, and the castle on its cone | The Door to Motion, a mint-green door found now and then on a wall in Level 0 (or placed from the creative tab, anywhere) |
| `backrooms:level1` | The Parking Lot (once called Level 1): an endless concrete parking garage, four floors deep | A stairwell down from Level 0 (rarer than the poolrooms) to a steel door; `/backrooms go parking_lot`; a Parking Lot Generator |
| `backrooms:poolrooms` | The poolrooms proper: endless, five levels deep (three white, two blue) | The deep drain at the bottom of the deepest pool in the old pools under Level 0; `/backrooms go deep_pools` |
| `backrooms:potholes` | The Potholes, 2048 blocks square each | A Potholes Generator, or the sewer grate under the water in a mill's flooded basement |

- **Level 0 goes on forever.** When you walk within 48 blocks of the edge of what's built, the next section is built, one every two seconds.
- **The crawl holes are linked in pairs.** Crawl through the hole in the Level 0 wall and you come out of the hole at the foot of the mill's wall, in the mill dimension. Crawl back through that one and you're back in Level 0. The holes match the wall around them: the hole is drawn on that wall's own baseboard and wallpaper, for each of the ten wallpapers.
- **The sewer grate.** Each mill's flooded basement has one iron grate set into the floor, under the water. Use it and the water takes you down the drain into a Potholes. The manhole in that Potholes brings you back up beside the grate.
- **Getting home.** The first time you step into the backrooms from the outside world, your spot is saved. `/backrooms exit` takes you back there (or to the world spawn).
- Worlds from before 1.01 keep what was already built in them.

## Items

Every custom item is a small 3D model with moving parts or moving textures:

| Item | Model | What moves |
|---|---|---|
| Almond Water | Corked bottle of milky liquid with an almond label | The liquid ripples; it goes down as you drink |
| Stillwater Vial | Slim stoppered vial | The water glows and slowly brightens and dims; it goes down as you drink |
| Old Medicine | Flat brown pharmacy bottle with a rusting cap | Bubbles rise; it goes down as you drink |
| Crackers | Stack of three crackers | One goes with each bite, and the last gets bitten |
| Old Bread | Split loaf | The mould creeps and recedes; the loaf gets shorter as you eat, showing the crumb |
| Canned Peaches | Opened tin with its lid peeled back and peach halves in syrup | The syrup glints; it goes down as you eat |
| Respirator | Half-mask with two filters and straps (also shown when worn) | The filters and the valve breathe |
| Momo's Bell | Brass hand bell on a wooden handle | Light slides over the brass, the clapper sways, and it cracks as it's used up |
| Wall Chalk | Stick of chalk in a paper band | It wears down as you use it |
| Lost Compass | Open pocket compass with a hinged lid | The needle spins, lost |
| Wayfinding Shard | Glowing crystal cluster on a lump of rock | The glow pulses |
| Humming Stone | Rounded stone with winding grooves | The grooves glow and fade, and it trembles faintly |
| Hollow Feather | Pale feather | A sheen slides along it, and it drifts in your hand |
| Sodium Ember | Glowing lump with a small flame | The flame flickers and the ember pulses |

The models come from `tools/make_item_models.py`.

## The Potholes: ambience and dust storms

The Potholes have their own ambience:

- A constant loop of wind over the empty lot, with the sodium lamps humming.
- Now and then, a gust of wind.
- A metallic clang far off, echoing off the roof.
- A lamp sputtering.
- A distant rumble.

**Dust storms.** Every 3 to 6 minutes, a dust storm comes:

1. **The warning.** The air goes still and a roar starts far off. A message tells you which way it's coming from.
2. **The wall.** Half a minute later, a wall of dust appears at that edge of the lot. It rises right up to the roof, and you can see it on the horizon. It rolls across the whole lot at about 25 blocks a second, and is about 420 blocks thick, so it takes roughly 17 seconds to pass over you.
3. **Inside it.** Everything turns thick and brown, grit streams past and the wind howls. Out in the open, it kills you in about five seconds, whatever armour you wear.

To survive, get to shelter:

- **Down a deep pothole:** at least 4 blocks below where you'd stand on the lot.
- **Inside a hollow obelisk:** obelisk walls on every side and obelisk stone overhead.

Sheltered, the dust is only a haze, the wind is muffled, and you're safe. Operators can start or stop one with `/backrooms storm`.

## Motion

**Motion** is round green hills that never end, mown in rings, with little cream houses perched on top and narrow roads winding through the valleys between them. Everything looks hand-made, like felt, clay and painted card on a stop-motion set. While you're there, an old-film grain flickers over the picture at twelve frames a second, with a sepia cast, a dark vignette, and a home-video camera's date stamp in the corner (the time of day, and a day in June 1994).

**Getting there.** The way in is the **Door to Motion**, a mint-green door with a round porthole window.

- About one Level 0 section in 40 has one, set into a wall.
- It's also in the creative tab, and `/backrooms generators` gives you one. Placed anywhere, in any dimension, it opens onto Motion. You come out on the paved plaza round the fountain, facing it. The same door stands on the plaza's north-west side, in a little white arch, and takes you back to where you came in. Operators can use `/backrooms go motion`, and `/backrooms locate door` finds the nearest door.

**The land.** It's hills everywhere: one big round dome in every 96-block cell, wide enough to run into its neighbours, over a gentle swell, so there's no flat ground except where it's been cut away.

- **Roads** run along the cells' edges, winding left and right between the hills: grey asphalt, a dashed yellow centre line, white kerbs, a narrow grass verge, then grassy banks up into the hills on both sides. About two edges in three have a road; some go nowhere.
- **Rivers** wind along some of the edges that have no road, sunk below the verge with banks cut down to them, and a steel guardrail where a road runs beside one.
- **On the hilltops:** mostly a little cream (now and then white or butter yellow) two-storey house with a dark red or brown shingled roof and a chimney, in a levelled yard with a white picket fence round it and a worn dirt path down the hill to the road. Otherwise a **water tower**, or one round lollipop tree. About one house in eight has an odd door inside, in the back of the kitchen, that takes you back out.
- **By the roads:** stop signs where three or four roads meet (with a siren pole at some), yellow **No Outlet** signs at the start of roads that go nowhere, round **curve signs** before the bendy stretches, short runs of picket fence, trees on the hillsides, and old cars and milk vans parked along the straights.
- **The plaza**, where you arrive, is where four roads meet: paved, with the big stone fountain of Almond Water in the middle (wade in, or fill a glass bottle from it), siren poles round it, a milk van parked on the road south, and a big red-and-yellow **welcome billboard** ("The King welcomes you! Plenty to eat and drink. Everyone here is friendly. Live in the moment!").
- **The castle** stands just north-east of the plaza, on top of a cone of mirror about 58 blocks tall that shows the sky. It has white walls, red roofs and four turrets. There's a door at the foot of the cone, on the side toward the plaza; inside, the cone is hollow and lit by hanging lanterns, and a rope ladder goes up a shaft in the middle to the throne room.
- **It never ends.** The four cells round the plaza (and the castle) are built the moment you first go in, in a few seconds. After that, Motion is built a cell at a time around wherever anyone is, about 240 blocks ahead, nearest first, so wherever you walk there's more. A world from before 1.10 gets the new Motion built fresh round its plaza (whatever was built before stays where it was).

**Vehicles** are full size, parked along the straighter roads.

- 1930s sedans are 2 blocks wide, 5 long and about 1.7 tall, in maroon, bottle green, cream, black and blue, with a long hood, chrome grille and headlamps, sweeping fenders, running boards, whitewall tyres and a spare on the back.
- Milk vans are 2 wide, 6 long and 2 tall, with Almond Milk painted on the sides and crates of bottles in the open back. Use any part of a van to take a bottle of **Almond Milk** (4 a van, slowly restocking). Almond Milk clears every effect off you, like milk, and gives +20 sanity.
- Placed from the creative tab, a car or van fills its whole size if there's room.

**Insides.**

- **Houses.** A parlour at the front (brick fireplace, armchair or lamp, piano or console radio, braided rug, a painted picture, a wall clock, a ceiling lamp) and a kitchen at the back (enamel range, sink, hutch, rounded refrigerator, dinette table), through a doorway in a plank wall. A ladder climbs through a hatch to a bedroom (quilted bed, nightstand with a lamp, chest of drawers, rug) and a bathroom (clawfoot tub, pedestal sink, toilet).
- **Root cellars.** Some of the bigger hills with a house on have a cellar dug into the side facing the road: a timbered tunnel with hanging lanterns into a plank room with barrels, shelves of preserves, a workbench and a rug.
- **The castle**, as bright as a funfair inside. The **throne room**: a floor checkered blue-and-white and yellow-and-black, a red carpet up to a gold throne with a star set into the floor before it, four red-and-yellow striped pillars, suits of armour, candelabras and tapestries. A ladder goes up to the **great hall**: a banquet table and candelabras, the **library** and the **armoury** (weapon racks, a suit of armour, and coffers).

**Things to find.** Each container can be opened once:

| Where | What's inside |
|---|---|
| Kitchen hutches | Almond Milk, Picnic Baskets, sometimes a Tin Whistle |
| Chests of drawers | Tin Whistles, Film Splicers, Pocket Sunbeams, Almond Water |
| Cellar shelves of preserves | Picnic Baskets, Clay Mallets, Film Splicers, Almond Milk |
| Castle coffers | Pocket Sunbeams, Film Splicers, Tin Whistles, Clay Mallets |

| Item | What it does |
|---|---|
| Tin Whistle | Freezes every Animation within 24 blocks on its frame for 6 seconds. 30-second cooldown |
| Film Splicer | Use it on an Animation to cut it out of the film for good. 3 uses |
| Clay Mallet | A soft cartoon mallet that hits like a stone sword. Animations it hits go flying |
| Picnic Basket | Very filling food, and +15 sanity |
| Pocket Sunbeam | A jar of bottled daylight. Every Animation within 16 blocks vanishes, as at sunrise. Single use |

All of them are 3D models with something animated, like the other items.

**Day.** Motion is completely safe by day: there are no entities at all. Every 1.5 to 3.5 minutes, the siren poles and water towers play a jaunty 1930s tune on a steam calliope, with oom-pah bass, through crackly horn speakers.

**Night** (when the clock is between 13000 and 23000) works like this:

- The siren poles and water towers let out one long wail, and the music stops completely.
- **The Animations** come out. They are old rubber-hose cartoon figures come loose from their film: bendy noodle arms, big white gloves, big shoes, little bowler hats and painted grins. They move in jerky stop-motion "on twos".
- There are three kinds: **the Grinner**, with a pale face, pie-cut eyes and a huge grin; **the Sack**, a stitched burlap head with button eyes; and **the Inkblot**, all ink with a white mask.
- They wander and giggle until one sees you. Then it shrieks and comes at you flat out, arms flailing. It hits hard (7 damage, and it slows you) and has 30 health.
- Up to 4 can be near any one player, and up to 12 can be out at once. They appear out of sight, 24 to 48 blocks away.
- **At sunrise** they all vanish in a puff of smoke.

Furniture, cars, signs, the billboard, siren poles, grass slabs and the doors are also in the creative tab. All of it can't be broken in survival, like the rest of the backrooms.

## Level 0's stray furniture

Each Level 0 section has 4 to 14 pieces of furniture left where they don't belong: stacking chairs, office chairs, folding tables, metal office desks, filing cabinets and floor lamps. Against a wall, most are clipped halfway into it at a skew. Out in the open, they stand about, now and then knocked over or sunk into the carpet. They're only placed where they can't block a way through.

## The Parking Lot

**The Parking Lot** (once called Level 1) is an endless multi-storey parking garage of bare, grey concrete, four floors deep. Fractures and cracks run across its walls; square pillars stand every 8 blocks in rows every 20; between the rows are bays of parking spaces either side of a wide aisle, with the white lines painted on the floor and a dashed line down the middle. Fluorescent tubes buzz overhead (a few are dead for good), and ducts, red sprinkler pipes and cable trays run under the ceiling; the pipes drip, and puddles lie under them and wherever the floor dips.

- **Floors.** You can come out on any of the four. The pillars tell you which: in the regions where they're painted (a yellow kick band at the bottom), each carries its floor's letter, **A** at the bottom up to **D** at the top. Every 48 x 48 block cell has a switchback **stairwell** through all the floors (go up on the left flight, down on the right), and about a third have a **ramp** up to the next floor, with a curb round the opening above.
- **Regions** (3 x 3 cells) differ: bare or painted pillars; what's slung under the ceiling; and the signs' script: plain EXIT, or one nobody can read. The signs, on walls and pillars, point anywhere, usually at a blank wall.
- **Walls** cross some floors, with gaps to get through, plain white doors that go nowhere, signs, working **outlets** and padlocked green **maintenance lockers**. There are outlets on the pillars and the stairwells too.
- **Cars.** Now and then a dead car sits in a bay (or skewed across an aisle, as if it crashed and was left): red, blue, white or black, boxy, with no badges and no plates. They're made of some odd grey alloy. Right-click one and a loose panel comes away in your hands: **Scrap Alloy**. A crowbar gets two at a time; three in all and the car's stripped.
- **Getting there.** Rarely (about one section in forty, where there's no basement; rarer than the poolrooms) a section of Level 0 has a concrete stairwell going down nine steps to a small bare landing with a buzzing tube and a steel **stairwell door**. Open it and you come out of one of the Parking Lot's stairwells. `/backrooms go parking_lot` and the **Parking Lot Generator** (right-click it) go there too. About one cell in four has a stairwell door on its stairwell's back wall, on every floor: those take you back up, to where you came down.

**The Gild Sector.** About one region in five (never the one you first come into) isn't garage at all but warehouse: more colourful than the grey garage (the Aquila Sector), brighter, and built more variously, though it's still as endless and as unreliable as the rest of the Parking Lot. The floor is pale concrete, patched where it's been resurfaced; slender columns stand where the garage's pillars would; dark steel beams run across under the ceiling, with big grey ducts, and panel lights hang on wires from them, far more of them than the garage's tubes. Painted partition walls (white, yellow, mint, salmon, sky blue) box off rooms of all sizes, with doorways cut through them, outlets, and signs pointing nowhere. And there are **crates** everywhere, in stacks and clusters, plain wood or painted red, blue, yellow or green, more than anywhere else in the Parking Lot. Right-click one to work its lid off: inside, packed in straw, food and bottles (crackers, Almond Water, empty glass bottles, old bread, canned peaches, sometimes Almond Milk). Each crate opens once. If you find yourself in the Gild Sector, stock up.

**The Gothic Sector.** About one region in five (not the first, and not where the Gild Sector is) gets its name from its curves: arches and round pillars make up most of it. Round concrete columns stand every 8 blocks each way, each with a darker collar band two thirds of the way up, flaring out at the top into broad concrete arches that sweep up from column to column and meet under the ceiling, so that every bay is vaulted. A lamp hangs in the crown of each bay. About half the arches are walled up: the arch taken out and one clean wall put up from floor to ceiling, most with a doorway left through it, so it closes in. It's still a garage underneath (painted lines, the odd dead car, stairwells and ramps), and the blackouts reach it too.

**The Ouroboros Sector.** The smallest sector yet: a single cell (all four of its floors), rare, and never in the first region or inside the Gild or Gothic Sectors. It's in a perpetual state of construction. The ceiling's bare and dark, with red sprinkler pipes and fat ducts wrapped in sprayed insulation; the pillars are patched and scraped, wrapped in insulation at the top with a fluffy pad round each; rope lights sag between their hangers; half-built cinder-block walls step down where they were left; patched walls have doors that go nowhere; scaffolding towers stand about, grilles lean against the pillars, work lights stand on tripods, and debris litters the floor. There's no base here and nothing to help you: find a way out.

**The workers.** Shadowy figures in dusty overalls and yellow hard hats, faceless, smoke coming off them, work here, always. One pulls a block out of a wall or a pillar, hammers at it for a while, and puts it back in exactly as it was; another runs the cutting saw or the welding rig; some work up on the scaffolding. In decades, nothing has ever got any further. They don't answer you, don't look at you, and don't notice you at all; hitting them does nothing. They never attack, but they don't stop for you either, and wanderers get hurt:

- **Their swings:** stand next to one while it's hammering and its swing (or its backswing) catches you: two hearts and a knock back.
- **Their machines:** while the saw or the welding rig is running, anyone right beside it gets cut, or burned.
- **Their walking:** on the way to its next job, a worker goes straight through wherever you're standing, and you go flying.
- **The scaffolding:** now and then something comes down off it: anyone underneath takes two hearts.

They don't do a death jumpscare: they never even notice they've killed you. Being near them wears on your sanity a little. Operators can place one with the Ouroboros Worker spawn egg.

**The Fabled Sector.** The rarest place in the Parking Lot: a single cell (all four floors), about one in seventy, rarer even than the Ouroboros Sector. It was once a stronghold of human life, and three hundred years ago all of the Parking Lot looked like this; then the halls shifted, cut it off, and the rest of the level moved on to concrete and rebar. It's walled off from the garage around it, with only a few doorways in. Inside, the floor is dark, worn planks; the walls are beadboard wainscot below and ochre plaster above; the posts are dark wood lacquered with vermilion bands; the ceiling is old boards on exposed joists; and rooms are partitioned off with frosted windows in dark wooden frames, and old glazed doors. But it's been found again: neon tubes in pink, cyan, violet and lime glow along the old walls and posts, coloured cables are draped all across the ceiling, and fluorescent tubes hang among the joists. Old cardboard boxes are left about. (The neon's on its own circuit: it stays lit in the blackouts.)

**Wall fittings, and reading the temperature.** The Parking Lot's walls and pillars are covered in fittings, in every sector. The temperature differs from room to room (each 16-block stretch a little warmer or cooler, the Gothic Sector's vaults cooler, the Ouroboros Sector's machines warmer, lower floors a touch cooler), and the only way to know it is to read it: on a **thermostat**, whose little amber read-out shows the room's temperature live (half of them in Celsius, half in Fahrenheit), or with a **thermometer**. The others:

| Fitting | What it does |
|---|---|
| Light switch | Flick it and every light within 7 blocks on that floor goes out; flick it back and they come on |
| Fire alarm pull station | A loud bell across the floor for a few seconds; any Smiler within 48 blocks comes for whoever pulled it |
| Emergency button | A buzzer, somewhere far off; nothing else |
| Intercom | Static (and sometimes, under it, something like breathing) |
| Keypad | Two beeps: ERR |
| Breaker box | Opens and shuts; every breaker's tripped |
| Emergency call box | Rings and rings; nobody picks up |
| Valve wheel | A quarter turn, a hiss from the pipes, then it sticks |
| Stopped clock, electricity meter, wall vent, emergency light, fire extinguisher | Just there (look at them) |

**The Parking Lot's items.** All found in the maintenance lockers and the Gild Sector's crates (the key fob in a dead car's glovebox), each with its own 3D model and sounds:

| Item | What it does |
|---|---|
| Thermometer | Beeps and tells you the temperature where you stand, in Celsius and Fahrenheit |
| Key Fob | Chirps; the nearest dead car within 24 blocks flashes its lights and honks, and any Smiler within 40 blocks goes to see (for 10 seconds). 30 presses |
| Glow Stick | Snap it and, held, it glows green round you for 2 minutes |
| Pocket Fan | Switch it on and, held in either hand, it halves how fast the heat and fog dry you out. 10 minutes of battery; sneak and use it with a Battery to reload |

**Smilers.** In the dark of the Parking Lot, a pair of glowing white eyes and a wide grin full of teeth, and behind them a shape of shadow you can barely see. They only come where there's no light at all, and not often; but in a blackout, far more often (at most two near you, six in all). Once one sees you it screams and comes at you very fast, and hits hard (and if it kills you, it lunges into your face). They can't bear light: a flashlight's beam on one for half a second and it's gone, the grin going out like a light; out under the lights it fades away within a few seconds. Glow sticks, lanterns and flashlights keep you safe; a fire alarm brings them; a key fob's honk draws them off.

**Ambience.** Each of the Parking Lot's sectors sounds different: the garage, its tubes' buzz and the ducts' drone; the Gild Sector, a huge airy warehouse hum, reversing beeps far off, rafters creaking; the Gothic Sector, a deep drone ringing round the vaults and slow echoing drips; the Ouroboros Sector, hammering and drilling somewhere, and a radio murmuring through static; the Fabled Sector, old wood creaking, the neon's buzz, and a faint, slow, far-off music box. Motion now has its own ambience too: a breeze, wind chimes and little toy-like birdsong by day, crickets by night.

**The heat, the fog, and the dark.** It's 27 degrees down here. Rarely (every hour and a half to three hours of play there) the heat spikes, climbing to 50 for up to a minute and a half (the edges of your sight go orange and waver); the puddles steam. Rarely too (every one to two hours, and now and then right after a heat spike) the puddles' steam becomes a thick grey fog, low and drifting, for a minute or so. And every 15 to 35 minutes the power fails: with a heavy clunk every tube for 48 blocks round you dies, on every floor, for 20 to 50 seconds; then the ballasts tick back on, one after another. Only the stairwells' lights stay on.

**Thirst.** In the Parking Lot a **THIRST** bar shows above your sanity. It starts at 100 and drops about a point every 12 seconds; twice as fast in the fog, three times in the full heat. Almond Water gives back 40, Almond Milk 30. Under 10 you slow down; at 0 you're slowed more and lose half a heart every 5 seconds until you drink. Out of the Parking Lot it comes back by itself.

**What you can find.**

| Item | Where | What it does |
|---|---|---|
| Scrap Alloy | Off the dead cars (and sometimes in a locker) | Light, grey, very hard. Crafting material |
| Alloy Pipe | Craft: 3 Scrap Alloy in a column | A weapon (like an iron sword, a little slower) |
| Crowbar | Craft: 4 Scrap Alloy in a hook (2 across the top, then down the right) | Opens the padlocked maintenance lockers (Almond Water, batteries, crackers, sometimes a flashlight or scrap); pries two pieces of scrap at a time off a car. 40 uses |
| Puddle Water | A glass bottle on a puddle | +25 thirst, but **Hydrolitis**: a minute of slowly slipping sanity, with nausea and poison, and -10 sanity at once |

And the outlets still work: right-click one holding a flashlight and the battery is full again.

**Ambience.** The tubes' buzz and the air handlers' drone (gone in a blackout), drips into the puddles, a pipe hissing as it leaks, and now and then a slow groan through the ducts.

## Death jumpscares

When **Momo**, any of **the Bacteria**, an **Animation**, the **Fisher Mill Lifeform** or **the blob** kills you, it doesn't just end: the creature itself (its own 3D model, in the pose it attacks in) lunges up at you out of a blood-red dark, from below, and fills your screen. As it grabs you the screen flashes red and jolts, and it keeps lurching at you, shaking and screaming (its own scream, loud, twice), for about two seconds; then it cuts to black and the death screen comes back. It's drawn over everything, the death screen included. Momolings don't do it, and nothing else does either.

## Flashlight and lantern

- **Flashlight** (found now and then in Level 0's supply boxes; `/backroomskit` gives you one). Right-click to switch it on or off. On, it lights where you point it, up to 24 blocks ahead, and along the way. The battery lasts about 10 minutes of light (the bar under it); when it runs flat it switches off. **Batteries** turn up in supply boxes too (and the Fisher Mill's chests): sneak and right-click the flashlight with one in your inventory to put it in. **Animations hate real light:** one caught in the beam for two seconds shrieks, gives up and comes apart like old film.
- **Old lantern** (found in the Fisher Mill's rusted chests). Hold it, in either hand, and it lights all round you; it never runs out. You can also set it down like a block.

Minecraft doesn't light the world from what you hold, so an unseen light follows the beam and your hands about, put down and taken up as you move; any left behind go out by themselves a moment later.

## Low-sanity jumpscares

When your sanity is under 25, Momo's face now and then lunges out at you on your own screen. It cuts to black, then her face (built from her own textures) rushes closer and shakes, with a red pulse, static lines and a scream. It lasts under a second and nothing is really there. At 25 the next one comes after 30 seconds to 2 minutes; near 0, after 15 seconds to 1 minute. It doesn't happen in creative or spectator mode.

## Loose outlets

About one outlet in a thousand in Level 0 is loose: something is behind it. When you're within about 14 blocks, it trembles now and then, a quick shiver of the plate with a faint scratching. Punch it and it bursts off the wall. You get a spray of sparks, a ragged hole in the baseboard (in that wall's own paper, with old wiring hanging out), and a small momoling squeezes out, angry with whoever punched it. Ordinary outlets don't react to punching.

## Commands

Anyone can use these:

| Command | What it does |
|---|---|
| `/backroomshelp [commands\|levels\|creatures\|survival\|items]` | Lists the commands, with advice on the levels, the creatures, staying sane, and the items, plus a random hint |
| `/backrooms` | Noclip: drops you into a random part of Level 0, in its own dimension. If that part isn't built yet, it is built first |
| `/backrooms exit` | Takes you back to where you came into the backrooms from |
| `/backrooms where` | Tells you which level you're in. It also gives Level 0's section and theme, and how many sections around you are built. It names the nearest crawl hole, the Potholes manhole, or the crawl hole out of the mill, with its distance and direction. Then your sanity |
| `/backrooms locate [any\|crawl_hole\|sewer_grate\|manhole\|door\|generator]` | Finds the nearest level teleporter block: crawl holes, sewer grates, manholes, and generator blocks left standing. It says what it is, where it goes, how far and which way, and gives its coordinates; click them to fill in a `/tp`. It also lists the next few. It finds the linked crawl holes, mill sewer grates and Potholes manholes anywhere in your dimension, and any teleporter in the loaded chunks within 256 blocks |
| `/backroomskit` | Gives you 10 crackers, 10 Almond Water and a flashlight |
| `/backrooms hint` | A random hint |
| `/backrooms sanity` | Your sanity, and how you're holding up |

Operators only:

| Command | What it does |
|---|---|
| `/backrooms sanity set <0-100> [players]` | Sets sanity |
| `/backrooms go <level0\|poolrooms\|mill\|potholes\|motion>` | Takes you straight to that level. `poolrooms` builds a fresh section with the poolrooms opened under it, and `mill` builds a mill if there isn't one yet |
| `/backrooms kit` | Almond Water, crackers, Wall Chalk, Ward Candles, Sodium Embers, Stillwater Vials, a Hollow Feather and a Humming Stone |
| `/backrooms generators` | One of every generator block, and a Door to Motion |
| `/backrooms storm` | Starts a dust storm in the Potholes, or stops the one that's going |
| `/backrooms loosen` | Makes the outlet you're looking at (or the nearest within 8 blocks) a loose one |
| `/momo ...`, `/bacteria ...` | As before |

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

Inside a section, the layout works like the hand-drawn maps of Level 0: a **patchwork
of districts**. The 201×201 area is cut into rectangles of different sizes (roughly
15–70 blocks across), and each one becomes its own kind of place:

* **Maze**: tight winding corridors 2–3 wide, with a few loops
* **Pillar hall**: open floor with a regular grid of square pillars
* **Parallel halls**: long corridors side by side, with gaps and doorways between them
* **Offices**: a grid of small rooms joined by doorways
* **Partitions**: open floor scattered with stray walls, L- and T-shapes and little closets
* **Rooms within rooms**: concentric walls two blocks apart, a doorway or two in each
* **Big room**: a huge open room, maybe with a few stray pillars, stairs that climb into
  the ceiling, a raised platform or a run of half wall
* **12-high pillared hall**: every section has at least one (some have two or three)

* **The Pitfalls** (rare: about one section in fifteen): a dim district of wide corridors
  with holes in the floor, single blocks up to 2×2, that drop 40 blocks down shafts of
  damp concrete into pitch darkness (less where the world isn't that deep; with no room
  at all, the floor stays whole). A fall is almost certainly fatal. Every hole has floor
  all the way round it, so they never block a route; you just have to watch your step.
  Momo and The Bacteria won't walk into them.

Most of the cuts between districts are **hallways**: corridors 2–3 wide with a wall
either side, running between the districts and joining up like streets (where one
ends against another they meet in a T). Every section has one running right across
it. Rooms open off the hallways through **doorways**, mostly 1×3 or 1×2 and framed in
white; doors straight from one district into the next are only occasional, so you
spend a lot of time in corridors. Most districts have 4 blocks of headroom; some mazes
and partition areas are cramped **2-high crawls**, and some halls and rooms have
**7-high ceilings**. Lights sit in a grid in each district and along the middle of each
hallway (about 1 in 12 flickers), and some districts are dim, with most of their
lights missing.

**Themes are areas, not sections.** The six themes (below) come in big, irregular
regions about 220 blocks across, laid over the whole world. A section usually spans
two or three of them, so its districts change wallpaper and character from one area
to the next, and because the regions belong to the world, the wallpaper and
architecture carry straight on across the seam into the next section instead of
changing at every edge.

**Other floors** (rare: about one section in eight): somewhere in the section, an
enclosed staircase, two wide and sixteen steps, climbs up through the ceiling (or
leads down) to **another whole floor of Level 0** sixteen blocks above or below, with
its own layout, wallpaper and everything else. It comes out inside a little walled
landing. The other floor is cut off from the neighbouring sections: the staircase is
the only way there and back. (It goes up if the section has pitfalls, and wherever
there's room.)

| | |
|---|---|
| ![](samples/60_staircase_up.jpg) | ![](samples/61_staircase_down.jpg) |

**Everything is reachable** on foot from where you start: once the districts are
laid out, any pocket that ended up cut off gets a doorway, or is filled in if it
can't. The game tests check this on 150 random sections. A section takes about a
second to build. It replaces whatever was in its footprint up to its ceiling, so it's
best used on flat ground or underground. It is built from the indestructible blocks,
so you can't dig your way out in survival.

Three planned sections, top-down (walls dark, doorways orange, lights white, the
12-high halls blue, 2-high crawls darker, pitfalls black):

![](samples/38_plan_0.png)

| | |
|---|---|
| ![](samples/38_plan_1.png) | ![](samples/38_plan_2.png) |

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

**Her first five encounters with you, she never hunts:** she only watches, or follows you for a while. Only from the sixth on does she sometimes hunt, and even then most encounters are still watching or following.

| Encounter | How it opens | Follows that become hunts |
|---|---|---|
| 1st | watching from 30–44 blocks (100%); she only watches, then leaves | never |
| 2nd | watching (86%) or following (14%) | never |
| 3rd | watching (75%) or following (25%) | never |
| 4th | watching (70%) or following (30%) | never |
| 5th | watching (64%) or following (36%) | never |
| 6th | watching (56%), following (35%) or hunting (8%) | about 1 in 5 |
| 7th+ | watching (50%), following (35%) or hunting (15%) | about 1 in 3 |

In her first five encounters, hurting her or walking right up to her just makes her vanish. Robbing her den is different: break into her chest and she comes hunting, however few times she's met you. From the sixth on, staring her down, walking up to her or hurting her can make her snap into a hunt, and after a hunt breaks off she sometimes comes back for more (1 in 4).
Every number above is in the config. (Old config files are replaced with these
defaults automatically.) She can't hurt players in Creative mode, so test in Survival.

### Spawning

Every 30 s, each player standing inside generated backrooms (or the Fisher Mill) gets one
roll (40%, a bit higher deep inside a large connected area, lower in a lone section; 64% in
the mill, which is hers). Of the rolls that succeed, a quarter are only a false sighting (at
most one every 2 minutes). A real encounter needs the cooldown since the last one (2.5
minutes; a little under 2 in the mill), at most one active Momo per player, and at most
`maxActiveMomo` in the world. She never appears within 18 blocks of you, and never
pops into existence in your field of view at close range. In practice she turns up again
about every 15 minutes in Level 0 (since 1.15.02: a quarter the chance each roll, and four times the wait after each
encounter or false sighting), and about every 3 in the Fisher Mill, which is unchanged.

**Down in the Fisher Mill's basements**, now and then (a 6% chance each 30 s, at most once
every 6 minutes) she does something else: she turns up out of sight and **trails you** at
about 20 blocks, wherever you go, for a minute or two. Get ahead and she closes the gap;
turn toward her and she drifts back; otherwise she stands and watches. Seen, she freezes.
She never comes for you: walk up to her, or stare at her too long, and she's gone.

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
and a reversed rush of air that cuts off dead when she vanishes.

She **screams** when she hunts: a long, rising, distorted shriek of several voices at
once as the hunt begins, again every few seconds while she chases you (heard up to 48
blocks off), and a short, sharp shriek each time she lunges at you. While she's only
**watching or stalking** (her first two stages) she isn't silent either, just quiet: every
few seconds, ragged breathing, a clicking in her throat, a wet rattle, a long creaking
exhale or a whispered hum, heard only within about 12 blocks. These are made by
`tools/make_momo_screams.py`.

To use your own recordings, replace the .ogg files (mono Ogg Vorbis) or edit `sounds.json`.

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

**Light switches** sit beside doorways at switch height. Only about **one in ten** of the
ones you find is wired to anything: flip one of those and every ceiling light within 7
blocks goes dark and stays dark until you flip it back (flickering lights start
flickering again). The rest click and flip and do nothing. Switches you place yourself
always work. Momo and The Bacteria can still knock out the lights
that are on. **Thermostats** are rare (a handful per section), a little higher up: press
one and it tells you the temperature. It is always 72°F. Almost always. While Momo is
nearby and only watching or following you, the thermostats around her and around you
read **MOMO** instead, and go back to 72° a couple of seconds after she leaves or turns
hostile.

| | |
|---|---|
| ![](samples/50_light_switch.jpg) | ![](samples/51_thermostat.jpg) |
| ![](samples/57_thermostat_momo.jpg) | ![](samples/58b_fixtures_level0.jpg) |

The outlet, switch and thermostats are proper little 3D models: the receptacles stand
out from the outlet plate with a screw between them, the switch has a recessed slot
with a toggle that tilts up or down, and the thermostat is a raised body on a back
plate with its screen set into a bezel and three push buttons.

## Poolrooms fittings

The poolrooms have their own fittings (all indestructible, all in the creative tab):

* **Pool Jet Buttons**: stainless plates with a red push button, on the walls beside the
  pools. They press in with a clunk and spring back. *Nothing happens.* (Almost always.)
* **Pool Thermostats**: white-and-teal waterproof units, rare. Press one for the water
  temperature: 82°F, nearly always.
* **Pool Drains**: round slotted grates at the bottom of the deeper pools.

![](samples/58d_fixtures_pool.jpg)

## Round arches

Every wall material comes with a set of **round-arch pieces**: all six wallpapers, pool
tile and dark pool tile (40 blocks, all indestructible). The curve is built pixel by
pixel, so it reads as smooth, and the hitbox follows it.

| Piece | Use |
|---|---|
| **Round Arch** | a half circle cut from the bottom: put it over a 1-wide opening |
| **Arch Corner** | a quarter circle: two facing each other top a 2-wide opening |
| **Large Arch Base / Haunch / Top** | a big quarter circle in three pieces: two mirrored sets top a 4-wide opening (Base over the outer column at the springline, Haunch above it, Top over the inner column) |

To place one, face the wall: the curve runs toward your right, or toward your left if
you sneak. So build the left half normally and the right half sneaking.

The generators use them too. In Level 0, some doorways off the hallways are 2-wide
round arches, and the rare wide openings are big 4-wide arches. In the Poolrooms, the
arched doorways (2 or 4 wide) and the openings along the vaulted tunnels are proper
round arches.

| | |
|---|---|
| ![](samples/58_arch_set.jpg) | ![](samples/59_arch_set_close.jpg) |

## The Potholes

An ultra-rare level, reached only through a **Potholes Generator**
(`backrooms:potholes_generator`). No generator ever makes one; a supply box has a 1 in
500 chance of holding one (or take it from the creative tab). Right-click it and the
ground gives way: a new Potholes opens in the **Potholes dimension** (`backrooms:potholes`),
you're dropped into the middle of it, and the generator is left as a manhole cover. A
manhole beside where you land takes you back up to where you came from (any dimension);
the one you left behind takes you back down. Each generator used makes a new Potholes,
each in its own square of the dimension.

- **It's huge**: a closed lot **2048 blocks square** (four million square blocks), walled
  all round. That's far too much to build at once, so it's **built around you as you
  explore**: the 49 chunks round the way in before you arrive (about a second), then
  every chunk within 7 of anyone inside, nearest first, a few each tick on a time budget
  (heading straight for the far wall, a thousand blocks out, it keeps up: 135 chunks in
  two seconds). Everything follows from the world's seed, so every chunk comes out the
  same whoever builds it and whenever, and joins its neighbours seamlessly. Past what's
  built is empty void, but the dimension has **no sky and thick, dark, warm-tinted fog**
  that closes in after about 80 blocks, so you never see the edge of what's built;
  only dim orange lamps fading into the murk.
- Its floor is broken pavement, under a concrete roof
  **50 blocks up**, held up by board-formed concrete **pillars 4 blocks square, about
  every 20 blocks** (each nudged off the grid a little).
- The ground: asphalt (plain, cracked, alligator-cracked, patched, worn, with faded
  painted lines) and patches of concrete slab (plain, cracked, oil-stained), breaking up
  round the rims of the holes.
- **Potholes**: one or two in every 14-block square (about 18,000 in all), from dips a block across to craters nearly 20 wide
  and 15 deep. Ragged edges, bowls or sheer shafts, about a third with stagnant water
  in the bottom. They're cut down through the asphalt, the gravel road base and the
  broken concrete under it, so their sides show the layers; their edges eat right up
  to the feet of the pillars.
- **Obelisks**: one in most 36-block squares (about 2,600 in all; a pillar gives way where
  one stands), black and veined, shooting up out of the ground on plinths. They're
  anything from 1 to 11 blocks wide and 5 to 46 high, with stepped
  pointed caps. **About one in ten is hollow**, with a doorway, masonry storeys every
  six blocks reached by a **metal ladder** (`backrooms:potholes_ladder`: a full 3D model of
  galvanised square rails, round knurled rungs, and brackets bolted to plates on the
  wall; climbable like any ladder), a lamp on each storey, a supply box at the bottom,
  and a strange room on every storey (below).
- **Strange rooms**: every storey of a hollow obelisk is one of these (hollow ones are 9-11
  blocks wide, so the rooms are 5-7 across):
  - *entry* (the ground floor): a supply box, and glyphs high on the walls;
  - *shrine* (always the top storey, sometimes others): a pedestal in the middle with a
    **reliquary** on it, a ring of glowing glyphs, sodium embers up in the corners;
  - *glyphs*: every wall covered in faintly glowing glyphs, floor to ceiling (eight
    made-up shapes, no real script), sometimes a reliquary on the floor;
  - *inverted*: the road is on the ceiling, cracked asphalt with a painted line down the
    middle and a street lamp hanging upside down from it, and the floor is roof concrete;
  - *embers*: sodium embers hanging unsupported in the air all through the room.
- **Relics**: open a reliquary (`backrooms:obelisk_reliquary`, once) for one or two of:

  | Relic | What it does |
  |---|---|
  | Wayfinding Shard | in the Potholes, use it: it tells you which way the manhole out is, how far, and how far up or down |
  | Humming Stone | use it: everything living within 32 blocks glows through walls and the dark for 10 s (every 30 s) |
  | Stillwater Vial | drink it: +25 sanity, night vision for 45 s, and darkness and nausea cleared (leaves the bottle) |
  | Hollow Feather | use it: slow falling for 20 s, for the potholes and the obelisks' heights (every minute) |
  | Sodium Ember | set it on any surface (2-4 of them): a small orange glow, light 13, that never goes out |

  ![](samples/415_obelisk_relics.png)
- **Light**: dim and orange. Sodium lamps in the roof and on every pillar face, and
  rusted street lamps here and there across the lot.
- **Sanity** drains at 0.2 a second down here.

New blocks: `potholes_asphalt`, `_asphalt_cracked`, `_asphalt_gator`, `_asphalt_patched`,
`_asphalt_worn`, `_asphalt_line`, `_concrete`, `_concrete_cracked`, `_concrete_stained`,
`_subbase`, `_gravel`, `_rubble`, `_pillar`, `_roof`, `_obelisk`, `_obelisk_inner`,
`_lamp`, `_manhole` and `_generator` (all `backrooms:potholes_…`), drawn by
`tools/make_potholes.py`.

## Section themes

Each area of the backrooms has a theme, with its own wallpaper and its own mix of districts:

| Theme | Wallpaper | Character |
|---|---|---|
| Level 0 (most common) | classic chevron | a bit of everything; lots of partitions and mazes |
| Open office | dots | pillar halls, partitions and big rooms; very open |
| Apartments | floral | office grids and rooms within rooms; small districts |
| Corridors | floral stripe | parallel halls and mazes, and 2-3 long hallways |
| High halls | grasscloth | half the halls and rooms have 7-high ceilings |
| Grand halls | damask | huge districts, big rooms and two or three 12-high halls |
| Zigzags | argyle | zigzag halls: diagonal walls in stair steps |
| Cubicle farm | pinstripe | cubicle farms, pillar halls and offices |
| Atriums | trellis | atriums and big open rooms; a third of the rest 7 high |
| Water damage | stained | mazes and partitions, low ceilings, a third of it dark |

Three kinds of district came with them, and appear (less often) in the older themes too:

- **Cubicle farms**: rows of three-by-three cubicles, back to back, with partitions
  two blocks high (wallpaper, under the room's full ceiling) and aisles between.
- **Zigzag halls**: walls two thick running diagonally in stair steps, so the halls
  between them zigzag; gaps here and there join neighbouring halls.
- **Atriums**: a great room whose middle rises 7 or 12 blocks high, ringed by a
  colonnade, with an ordinary ceiling over the walk round the edge.

## Stockrooms, Almond Water and sanity

About one section in two has a **stockroom** district: small storerooms lined with
steel shelving units (crammed) and taped-up **supply boxes** (`backrooms:supply_box`).
Open a box (use it) and its contents spill out, once: one to three things, about
half of them **Almond Water** (`backrooms:almond_water`), otherwise crackers
(`backrooms:crackers`), torches, wall chalk, paper or string. Opened boxes stay open
and empty. The Level 0 basement has the odd box too.

**Sanity** runs from 100 down to 0 and shows as a bar labelled SANITY in the
bottom-left corner while you're in the backrooms (and until it's full again once
you're out). It is synced to its player only, saved with them, and ignored in
creative and spectator.

| What | Per second |
|---|---|
| In Level 0 | −0.09 |
| In the Level 0 basement | −0.16 |
| In the Potholes | −0.2 |
| In the poolrooms | −0.05 |
| In the Fisher Mill | −0.12 |
| In Momo's den | −0.45 |
| In the dark (light level 4 or less) | −0.12 more |
| Momo around (hunting) | −0.5 (−1.2) |
| The Bacteria within 24 blocks | −0.6 |
| The Fisher Mill Lifeform near | −0.5 |
| A false sighting within 48 blocks | −0.3 |
| Fisher Mill's Disease | −0.12 |
| Anywhere else | +0.5 |
| A bottle of Almond Water | +35 at once (and 2 food) |

As it falls you're told so (at 70, 45, 20 and 0), and:

- below 60: whispers and footsteps behind you that aren't there (only you hear them);
- below 40: your view starts to sway, more the lower it goes;
- below 35: false sightings of Momo, now and then;
- below 20: darkness and nausea come and go;
- at 0: it hurts you, a heart every 8 seconds, until you drink something.

## The Level 0 basement

Basements are rare: about one section in twenty-five has one, 9 blocks under its
carpet. It's a second maze of rooms and hallways, planned like the floor above but all
four blocks high and closed off at its edges, and it looks like Level 0 gone bad: the
same chevron wallpaper, but dark, yellowed, blotched with grime and mould and peeling
back to the plaster; the carpet damp, matted and filthy; the ceiling tiles dingy and
ringed with old leaks. The grime is in small blotches that carry on across the seams
between blocks (every texture tiles, and its edges match every other variant's), and
each block is one of six variants with its grime in different places, picked at random,
so no pattern repeats. Walls streaked with water, puddles (high-resolution, soft-edged
pools of still water with a dull sheen and drip ripples, four shapes, one to a spot), rusted pipes
along the ceilings of the hallways, boilers and tanks piped up to the ceiling,
valves, drums, crates, pipe racks, now and then a supply box, and only a few bare
bulbs; it's dark down there. You get in by a two-wide concrete stair from an open
stretch of Level 0, in a little stairwell walled in that area's wallpaper; its top
step is flush with the carpet. A section with a basement never also gets a floor
below it (it can still get one above).


## The poolrooms dimension

The pools under Level 0 were only ever the top of it. At the bottom of their deepest pool there's a **deep drain**, a dark swirling grate: stand on it in the water and it pulls you down a long pipe into **the poolrooms**, endless, built around you as you go, a 64-block cell of one level at a time, the levels just above and below yours first. (`/backrooms go deep_pools` goes straight there.)

**Five levels.** Three white levels, 24 blocks apart, and far below them two blue ones. Every 128-block region of every level is one area:

| Area | Levels | What it's like |
|---|---|---|
| Bright pool halls | white | Clean white tile, square pillars, pools sunk into the floor, round ceiling lights. You arrive here |
| Arched tunnels | white | Long tile tunnels flooded ankle-deep (deeper in stretches), arch after arch, a light in the crown now and then, crossing every 16 blocks |
| Round-pillar halls | white | A wide hall flooded to the shins, tall round tiled columns, and sunlight from somewhere above |
| Wavy terraces | white | Cream tiers stepping up and down in curves, pools in the low parts, a layered wavy ceiling, glowing window recesses in the walls |
| Shaft rooms | white | Tall rooms round a pool five deep (lit from its sides), deck chairs and a lifeguard's chair, doorways between; a ladder up to the level above |
| Dark waterpark | white | Dim; a checkered brown and beige floor, mint pillars, lagoons, sunken hot tubs with bubbling jets, mushroom and rock fountains, and slide towers |
| Giant atrium | white, two storeys | A great pool two levels tall, its walls one huge grid of lit balcony windows, the level above's gateways jutting out as balconies, a colourful slide tower in the middle |
| Lit-window corridors | white | Narrow corridors flooded waist-deep, big round glowing windows down one wall, grab rails |
| Deep night pools | blue | Narrow walkways between pools nine deep, lit from their glowing floors, square pillars, a cold drone |
| Drowned halls | blue | Water almost to the ceiling, just a breath of air above it, a few dry islands; lamps glowing blue through the water |
| Blue grotto | blue | Rough caves of dark blue tile, uneven floors, glowing pools |
| Blue cathedral | blue | Vaulted halls between square pillars, a lamp in each vault's crown, water lanes down the middle, and one shaft of light from far above |

Regions meet through short gateway corridors every 32 blocks.

**Between the levels.**
- **Spiral stairs:** a seven-block-square stairwell winding round a tiled core from one level to the next, with a low wall round the opening above. They join the white levels to each other, and the two blue levels.
- **Ladders:** in some shaft rooms, a pool ladder runs up the wall and through the ceiling to the level above. On the top level some lead to a **manhole**: right-click it to climb out, back where you came in (or somewhere in Level 0). That's the way out.
- **Waterfalls:** in some places the bottom of a pool opens into a shaft, and the water pours down into the pool on the level below. You can swim down it, or up.
- **Drains:** a grate in the floor of a deep pool. Stand on it and you're pulled down a pipe into the water of the level below. This is also the way from the white levels down to the blue.
- **Slides:** slide towers in the waterpark and the atrium. Step into the slide's mouth on top and you go round and round in the dark and splash out on the level below.

**Pool fittings,** on the walls everywhere (fewer, and plainer, on the blue levels):

| Fitting | Use it |
|---|---|
| Shower | Lukewarm water for a few seconds (and it puts you out if you're burning) |
| Drinking fountain | Cold, clean water: a little sanity back (and thirst, if you're thirsty) |
| Hand dryer | Roars for half a minute |
| First-aid box | Once each: you patch yourself up (regeneration), and there are two chlorine tablets inside |
| PA speaker | Three soft chimes, and no announcement |
| Pump panel | Somewhere in the walls a pump thuds into life, runs a while, stops |
| Lifebuoy, depth markers (0.9 and 3.0), pool clock, towel hooks, skimmer net, grab rail | Just there |

Also: deck chairs, lifeguard chairs, hot-tub jets (bubbling), mushroom and rock fountains (splashing), pool balls adrift in the pools, and **lost property baskets** (one or two a cell, by the walls): rummage through one once for swim things.

**Items,** each with its own 3D model and sounds, from the lost property baskets (chlorine tablets from the first-aid boxes too):

| Item | What it does |
|---|---|
| Swim Goggles | Wear them on your head: underwater, you see as if it were bright |
| Inflatable Ring | Hold it: in the water you bob up to the surface and swim fast (and fall slowly) |
| Pool Noodle | A foam noodle to whack things with: it barely hurts, but they go flying |
| Lifeguard Whistle | One shrill blast that echoes round the tile: any Bacteria within 24 blocks lose track of you. 30 seconds to get your breath back |
| Chlorine Tablets | Use one on a pool with a glass bottle in your bag: Chlorinated Water |
| Chlorinated Water | Tastes exactly like a swimming pool: +30 thirst, +5 sanity, and it cures Hydrolitis |

**Ambience.** Each area has its own: lapping water and a clean hum in the bright halls; drips echoing away down the tunnels; gentle lapping and a high airy shimmer among the round pillars; water trickling between the terraces; a single drip, far up, in the shaft rooms' tall reverb; hot tubs bubbling in the dark waterpark (and now and then something far off like laughter that isn't); the atrium's vast shimmering echo; the window corridors' electrical hum; a cold drone and the plunk of deep water in the night pools; muffled, underwater sound in the drowned halls; a waterfall's roar in the grotto; and a slow, choir-like drone ringing in the cathedral's vaults.

**The Bacteria** never come to the poolrooms. The blue levels are more walled in than they were: walls between many of the deep pools' and the cathedral's pillars, and drowned walls through the halls, with gaps to get through.

## Poolrooms

**Poolrooms Generator:** place it on a backrooms floor and right-click it. The floor gives
way in a 9×9 square hole and a white tiled **spiral staircase** goes down around a central
column into a 129×129 poolroom, 12 blocks below. It's a square spiral, three blocks wide, a
full turn: the top landing (a corner) is flush with the backrooms floor, then a straight
flight of three steps down each side to a landing at the next corner, every stair in a
flight facing up it and the top step of each flight level with the landing above, so it
walks **both ways** without jumping. The bottom landing is level with the poolrooms
walkway, with a tiled path from it across the pool round the column's foot to dry floor.
The stairwells down to the dark level likewise start with a step flush with the walkway.
The test (`PoolStairsClientTest`) walks it like a player, down and back up, and climbs
every stairwell back out of the dark level.

| | |
|---|---|
| ![](samples/201_pool_spiral_down_the_hole.jpg) | ![](samples/200_pool_spiral_from_hole.jpg) |
| ![](samples/202_pool_spiral_side_1.jpg) | ![](samples/203_pool_spiral_side_2.jpg) |
| ![](samples/204_pool_spiral_side_3.jpg) | ![](samples/206_pool_stairwell_down.jpg) |

 It needs about 24 blocks of room under the
backrooms floor (36 for the dark level underneath); it refuses (with a message) if placed off the backrooms floor or
too close to the bottom of the world.

Every poolroom is different: a maze of white-tiled halls with round-arched openings and
round pillars, and **water only where water belongs**: sunk into the floor in pools,
moats and canals (or held up in a raised basin), never loose on a walkway.

* **Pools** 1 to 5 deep in several shapes, and in the big halls one of:
  * a **lap pool** filling the hall, wading-depth at one end and five deep at the other,
    with dark lane lines on the bottom
  * a **cascade**: a raised basin behind a tiled rim, spilling over a notch in its lip as
    a waterfall into a sunken pool
  * a **moated island** with a bridge out to it and a lamp hanging over it
  * a round pool with a thick **pillar** standing in the middle
* **Canals**: long straight channels, 2 deep, running through culverts under the walls,
  with bridges every so often; and **vaulted tunnels** with a canal down the middle and
  dry walkways either side
* **Waterfalls** pouring out of spouts high in the walls into the pools below
* **Lights** of several kinds: each area has its own ceiling lights (a grid of flush
  panels, rows of long **strip lights**, or hanging globes in the tall halls), there are
  **floor lights** set into the walkway along the water's edge, and **underwater
  lights** in the sides of the deeper pools

**The dark poolrooms are underneath.** Fifteen blocks below the white level, one to three
caverns in dark blue tile, with round pillars and deep dark pools, lit only by a few
dim blue lamps. You get down by **stairwells** that open in the white floor (the tile
turns dark blue on the way down), and the white pools above pour down into the dark
ones through **drains**. The dark level needs about 36 blocks of room under the
backrooms floor; with less, you get just the white level. The water colour comes from
the biome.

| | |
|---|---|
| ![](samples/87_pool_pillar_pool.jpg) | ![](samples/90_pool_drain.jpg) |
| ![](samples/95_lights_82_pool_hall_1.jpg) | ![](samples/95_lights_87_pool_pillar_pool.jpg) |

New blocks (all indestructible): Pool Tile (+ stairs, slab), Dark Pool Tile (+ stairs,
slab), Pool Light (flush panel), Pool Lamp and Dark Pool Lamp (hanging globes).
Under each light in the tall halls, an unseen glow (Poolrooms Glow) sits three blocks above
the floor or water, so the light reaches where you stand. You can't see or touch it, a block
you place takes its place, and it is kept clear of running water.

## The Fisher Mill

A dark, abandoned 1940s flour mill on the other side of a Level 0 wall. Build a
**Fisher Mill Generator** into a wall at floor level and right-click it while facing it: the
wall caves in to a low **crawl hole**, and the mill is built out of sight (about 70 blocks
above). Right-click the hole to crawl through (a moment of darkness and gravel, then you're
inside); the hole inside the mill's west wall takes you back to where you were standing.

- **10 floors**, 150 x 125 blocks each: brick and concrete walls with a dark kick plate along
  the bottom and a painted band along the top, a grid of concrete columns and beams, plank
  upper floors with holes in them, stairs zig-zagging up the south-east corner behind yellow
  pipe railings, and two wooden bucket-elevator legs running up through floors 5 to 10.
  Doorways are trimmed with yellow-painted steel posts and a header.
- **Floors 1-4: hallways and rooms.** Six spine corridors and seven cross corridors, pipes along their
  ceilings, and over 600 rooms off them: pipe stores (shelves of pipe fittings, pipe racks,
  drums), tool rooms, general stores, electrical rooms, **utility rooms** (cold boilers,
  tanks, seized valves, risers), **control rooms** (control desks, chairs, lever switches,
  start/stop stations), a workshop, and the **offices** (the whole west side of floor 2:
  desks and chairs, filing cabinets, calendars, clocks). Floors 1 and 4 also have a big
  machine room.
- **Floors 5-10: big open halls**, each its own department: roller mills, purifiers and dust
  collectors, sifters and hoppers, packing (bagging machines, scales, sacks, crates), bins,
  and the drive floor (line shafts, belt wheels, motors, the elevator heads). Dead
  **forklifts** are parked here and there.
- **On the walls everywhere:** old outlet boxes, stopped clocks (4:17), lever switches,
  start/stop button stations, wall shelves, the odd calendar (MARCH 1949).
- **The stairwell** (from photos of the real one): walled in, with a framed doorway onto each
  floor, worn concrete flights and landings, yellow-painted pipe handrails sloping up both
  sides of every flight (they run up into the guard rail round the opening at the top),
  pipes running up the walls, and the walls covered in bubble-letter throw-ups (all
  made-up words) and sheets of tagged corrugated metal.
- **Four stairwells, one in the middle of each side**, running the whole height of the mill:
  concrete flights with yellow handrails up into the guard rail round each opening. Each
  landing has two sliding doors: one onto a hallway (these always open: on floors 1-4 a
  corridor runs from it to the rest, on the open floors above a walled hallway leads out to
  the hall), and one into the area beside the stairwell (below).
- **Sliding doors into the areas.** Every landing has a big corrugated sliding door, covered
  in (made-up) graffiti, hanging from a rail in front of a doorway into an area off the
  stairs. Doors come in four sheets: bare rusted metal (about a third of them) or one of
  three coats of graffiti. Right-click it and it grinds along its rail, or doesn't: about **3 in 10 are rusted
  onto their tracks** and never open (a 7 in 10 chance it opens). Behind about **3 in 10 of
  the ones that open is an asbestos area**: torn red warning tape across the door and more
  of it fallen on the floor by the doorway, lagged pipes, debris everywhere, and white fibres
  drifting in the air. Breathe it and you catch **Fisher Mill's Disease**: 1 HP (half a
  heart) every 10 seconds, starting straight away, and it lasts 3 minutes after you leave
  (milk cures it). While you have it **your vision shakes**: an uneven wobble that eases in as you catch it,
  jolts harder each time it hurts you, and settles once you're cured.

  ![](samples/fisher_mills_disease_shake.gif)
 The other areas are utility rooms, control rooms, offices, stores and so on.
- Interior only and very dark: about 50 dim bulbs and 70 old enamel industrial lamps (only
  about a third still glowing), every window boarded with indestructible 3-pixel **plywood**.
- About 3000 pieces of rusted, seized machinery, furniture and junk, 37 kinds, all custom
  blocks. Using them clanks (or creaks), and they tell you so ("The clock stopped at 4:17.",
  "The tyres are flat and the controls are rusted solid.").
- **Graffiti everywhere: 100 different pieces**, from one block up to 4 wide by 2 tall,
  sprayed as decals over whatever wall is behind (brick, concrete, sheet metal), about 650
  pieces per mill and thickest in the stairwells. Each sits at one of eight offsets within its
  blocks (so they don't line up with the block grid, and only where the wall carries on under
  the overhang), and the same piece is never sprayed within 20 blocks of another of itself
  (nor are the old single-block tags). Bubble-letter throw-ups, chrome pieces on
  clouds, blocky 3D letters, hollow outlines never filled in, marker tags and hand-styles,
  stencils, doodles (eyes, crowns, arrows, smileys, ghosts), splatters, roller strokes, and
  layers on layers: old faded tags under new pieces, grey buff patches painted over, crew
  tags across throw-ups. All made-up words (FSHR, KAYO, ZEPH, VOID...) and phrases (WAS HERE,
  TOO QUIET, COUNT THE FLOORS, NO WAY OUT...). Made by `tools/make_graffiti.py`; every piece:

  ![](samples/graffiti_all.jpg)
- **Rusted chests**, a couple of hundred of them, against the walls of rooms and halls (more
  in the asbestos areas). Pry one open, once, and whatever's inside tumbles out:
  - **Old Bread** (stale, but it fills you up) and **Canned Peaches** (better than you'd think).
  - **Old Medicine**: a brown bottle of something bitter; drinking it cures Fisher Mill's Disease.
  - **Dust Respirator**: wear it on your head and the asbestos can't get you; it slowly wears out.
  - Torches, iron nuggets, string, paper.
  - Rarely (about one chest in 25), a **Ward Candle**: a fat yellowed candle in an iron dish.
    Place it and it burns; **Momo won't appear within 10 blocks of it, and if she comes that
    close she's simply gone.** It can be picked back up.
  ![](samples/153_mill_chest_and_ward_candle.jpg)
- Only Momo comes here (about 1.35x as likely as in Level 0). The Bacteria never spawn here.
- The test walks six mills from the crawl hole: every floor reachable, and nearly all of
  each floor; opens every door, checks the rusted ones won't, and stands in an asbestos area
  to check the disease does its 1 HP every 10 seconds.

| | |
|---|---|
| ![](samples/120_mill_crawl_hole_level0.jpg) | ![](samples/123_mill_floor1_hallway.jpg) |
| ![](samples/141_mill_stairwell_down.jpg) | ![](samples/142_mill_stairwell_landing.jpg) |
| ![](samples/143_mill_stairwell_up.jpg) | ![](samples/145_mill_asbestos_door_taped.jpg) |
| ![](samples/146_mill_asbestos_door_open.jpg) | ![](samples/147_mill_asbestos_area.jpg) |
| ![](samples/144_mill_industrial_lamp.jpg) | ![](samples/128_mill_storage_desk.jpg) |
| ![](samples/129_mill_storage_control_desk.jpg) | ![](samples/130_mill_storage_boiler.jpg) |
| ![](samples/126_mill_storage_pipe_shelf.jpg) | ![](samples/127_mill_storage_tool_rack.jpg) |
| ![](samples/133_mill_storage_button_station.jpg) | ![](samples/131_mill_storage_forklift.jpg) |
| ![](samples/134_mill_floor5_roller_mills.jpg) | ![](samples/137_mill_floor8_packing.jpg) |
| ![](samples/139_mill_floor10_drive_floor.jpg) |  |

![](samples/148_mill_machines_lineup.jpg)

![](samples/150_mill_sliding_door_sheets.jpg)

| | |
|---|---|
| ![](samples/145_mill_nw_stairwell.jpg) | ![](samples/146_mill_nw_stairwell_door_open.jpg) |
| ![](samples/147_mill_nw_hallway.jpg) | ![](samples/153_mill_stair_rail_side.jpg) |

(The inside photos are taken with night vision; without it you see almost nothing.)

### The basements and Momo's den

The north stairwell carries on down past the ground floor, two more flights, into the
mill's basements. They're sealed: the stairs are the only way in or out.

- **The muddy basement** (floor -1): a floor of thick mud over the whole 150 x 125, with
  **hallways and rooms** like the floors above, and **Level 0 in among them**. The same grid of
  hallways as upstairs (three wide, rusty pipes along the ceilings), a corridor from the
  stairwell and another up to Momo's door. Between the hallways:
  - **Walled rooms** with trimmed doorways (about seven blocks in ten):
    - **Supply closets** (every small room, and more): rusty shelves, shelves of pipe fittings,
      crates, sacks and drums.
    - **Generator rooms**: rows of **dead diesel generators** (engine, alternator, day tank,
      exhaust stack and gauges; pull the cord and it coughs once and dies), switch panels,
      fuel drums and tanks, lever switches on the walls.
    - **Equipment rooms**: cold boilers, tanks, seized valves, pipe racks, motors and
      electrical panels.
  - **Level 0**: a few big stretches (two or three blocks each way, no hallways through them)
    and the other blocks are each a piece of a Level 0 floor plan, different every mill: mazes,
    pillar halls, parallel halls, offices, partitions, nested rings of rooms, big rooms, with
    Level 0's **crawlspaces two blocks high** and **low doorways three high** under a low
    concrete ceiling, opening onto the hallways through doorways. Offices and nested rooms are
    supply closets, partitions and big rooms generator rooms, pillar and parallel halls
    equipment; mazes are left bare, like Level 0.
  - Damp concrete and brick, moss on some of the blocks (about 1 in 10), the odd drape of it
    down a wall, moss hanging here and there and patches of it on the mud. Furniture never
    blocks a narrow passage, anything cut off is joined back on (the test checks 90%+ of the
    floor can be walked to from the stairs; it's about 95%), rusted chests turn up down here
    too, and only four lamps still light, so it's very nearly black.

  ![](samples/basement_floor_plans.png)

- **The flooded basement** (floor -2), under that: open, just the columns and wrecked
  machinery left to rot, two blocks deep in still water. Two lamps.
- Rarely, on the walls down there, a **picture of Momo**, printed out and stuck up.
- **Momo's den**: one per mill, in the south-west corner of the muddy basement, behind a
  sliding door with **PLEASE NO DONT OPEN** painted on it. There's no graffiti in it at all.
  It isn't a box: 22 by 19, its **walls wander in and out** (bulges and alcoves up to three
  blocks deep), a corner or two is cut off in a stair-stepped diagonal, **lumps and spurs of
  wall stand about inside**, and chunks of the **ceiling hang low** in places (different every
  mill). Her **nest** is in the deepest part, the furthest you can get from the door, with her
  chest beside it facing back the way you came. Rusty **pipes** run across the ceiling (two
  layers of them) and up the walls. **Steel Shelving** units (new block: grey steel, slotted
  angle posts, six lipped shelves, X bracing on the ends and across the back, two blocks wide
  and two tall) stand against the walls, crammed with her hoard; little wall shelves too.
  **Clutter** everywhere: her **hoard** heaped over half the floor, crates (some stacked),
  drums, sacks, broken chairs, filing cabinets and debris, all kept off the way to the
  chest. One lamp, and 6 to 9 **momolings**.
- **The blood: 50 different stains** (`tools/make_blood.py`), in fresh red, dark or dried
  brown, of very different sizes: 24 a block or less (from a few drops to a whole splash),
  12 two blocks wide (long smears, arcs of flung droplets), 8 two blocks tall (handprints
  dragged down the wall, long drips, finger trails) and 6 two by two (big splashes). Each one
  sits at one of eight offsets within its blocks, so they don't line up with the block grid,
  and **the same stain is never within 12 blocks of another of itself** (the test checks
  every den; a den uses around 35 to 40 different ones). Every stain:

  ![](samples/blood_all.png)
- **Momolings** are her babies: little Momos between a quarter and three quarters of a block
  tall: big square heads, black hair down the sides, bulging eyes and a wide smile, boxy little
  bodies and chunky scaly bird legs. They're passive and potter about squeaking: cute, squeaky little noises, higher the
  smaller they are, and never quite the same pitch twice.
- **The rusted chest** next to the nest is padlocked, and the lock's rusted through: punch
  it **five times with your bare fist** to knock it off (with anything in your hand you
  can't get at it). Then open it and her treasures spill out... and **you have 5 seconds**.
  Then Momo comes for you, screaming, and every momoling in the den turns on you too. Their
  bites are only **1 HP**, but there are a lot of them, though they're far slower than she is.
- **What's in the chest** (items made for the mill):
  - **Momo's Bell**: a tarnished little bell. Ring it and Momo is simply gone, any ghosts of
    her within 48 blocks vanish, and angry momolings settle down. 3 rings, then it cracks;
    10-second cooldown.
  - **Wall Chalk**: right-click a wall to draw an arrow on it (pointing left or right of
    where you clicked, or an X if you're sneaking). Mark your way through the mill; 48 marks.
  - **Lost Compass**: right-click it and it tells you which way and how far the nearest
    crawl hole out of the mill is.
  - A **Ward Candle**, and sometimes Old Medicine and Canned Peaches.

| | |
|---|---|
| ![](samples/173_basement_muddy.jpg) | ![](samples/174_basement_generator_room.jpg) |
| ![](samples/175_basement_supply_closet.jpg) | ![](samples/178_basement_flooded.jpg) |
| ![](samples/175_basement_hallway.jpg) | ![](samples/176_basement_equipment_room.jpg) |
| ![](samples/177_basement_crawlspace.jpg) | |
| ![](samples/179_basement_momo_picture.jpg) | ![](samples/162_den_door.jpg) |
| ![](samples/163_den_inside.jpg) | ![](samples/169_den_from_the_nest.jpg) |
| ![](samples/164_den_chest_and_nest.jpg) | ![](samples/167_den_momolings.jpg) |
| ![](samples/170_den_blood_wall.jpg) | ![](samples/165_den_steel_shelving.jpg) |
| ![](samples/166_den_shape.jpg) | |
| ![](samples/168_den_momoling_closeup.jpg) | ![](samples/171_momolings_lineup.jpg) |
| ![](samples/187_momoling_level0.jpg) | ![](samples/172_momolings_lineup_low.jpg) |

Momo with her momolings:

| | |
|---|---|
| ![](samples/188_momo_and_momolings.jpg) | ![](samples/189_momo_and_momolings_close.jpg) |

### The blob

Every muddy basement has **five blobs**, each in the middle of a corridor crossing, spread
out (50-odd blocks apart) and well away from the stairs and from Momo's door: wide, low,
lumpy spreads of glistening **white and grey slime**, about two and a half blocks across
and only half a block high, darker veins glimmering faintly in the dark. Each **beats like
a heart**: a big swell and a smaller one straight after (lub-dub), 50 times a minute, and
you can hear it thumping before you see it. They don't move, and nothing hurts them.

**Punch it** and it bursts open, and the thing inside, **The Fisher Mill Lifeform**, climbs out after you: about four
blocks tall, hunched, **faceless**, coated head to toe in **layer on layer of the blob's white slime** (a skin of it, then sheets and clumps over that, drips hanging off everywhere), long thin arms hanging past its hips, its head
lolling, walking on **three legs** (two splayed in front, one behind, one leg at a time). It has its own voice:
**slow, deep, sludgy groans**, a groan when you hurt it, a long one collapsing into slime when
it dies, and slow footsteps that sink in and suck free. It's **weaker than Momo and nearly as
fast** (60 health against her 150, 2.5 hearts a hit against her 4, speed 0.30 against her 0.32:
faster than you walk; sprint to get away).
- **Hiding somewhere low won't save you.** Duck into a space two blocks high and it crouches
  right down (knees up, bent double, head lifted, arms reaching ahead, pulling itself along)
  and comes in after you, a little slower. It also crouches when the ceiling drops to two
  blocks where it's going, or when it can't find a way to you standing up, and it stands back
  up once there's room. Under a three-block ceiling, like a doorway, it stoops to duck its
  head.
- **Get away from it** (out of its sight, or 40 blocks off) and if it's lost you for **two
  minutes** it gives up and **melts down into a new blob**, right where it stands.
- **Kill it** and a new blob slowly **grows back where the first one was**, over two minutes.
  A blob that's still growing (or still melting into shape) can't be burst.

| | |
|---|---|
| ![](samples/180_basement_blob.jpg) | ![](samples/181_basement_blob_close.jpg) |
| ![](samples/182_basement_blob_thing.jpg) | ![](samples/183_basement_blob_thing_up.jpg) |
| ![](samples/190_blob_and_thing_level0.jpg) | ![](samples/191_blob_level0_close.jpg) |
| ![](samples/192_thing_level0_up.jpg) | ![](samples/184_thing_crouching_into_tunnel.jpg) |
| ![](samples/185_thing_crouching_side.jpg) | ![](samples/186_thing_stooping_doorway.jpg) |

(Photos with night vision again. The bright patches at the far ends of the basement photos
are just the edge of the test client's short render distance.)

## Full Backrooms Generator

Place a **Full Backrooms Generator** and right-click it. It builds **5 x 5 sections of the
backrooms, 1000 x 1000 blocks**, all on one floor and joined up, with you in the middle one.
What's in each section is rolled separately: **95% Level 0, 3% the Poolrooms (the floor
gives way into them), 2% a Fisher Mill** (with a crawl hole in a wall). It tells you how
many ways down to the poolrooms and holes into mills are out there. Sections already built
are left alone. It's a lot of building: the game stops for a minute or so while it works
(about 75 seconds on the slow test machine). The test rolls it 100,000 times
(94.95% / 2.98% / 2.07%) and builds a full 5 x 5 grid.

![](samples/193_full_generator_mill_hole.jpg)

## The intercom

Level 0 has a PA. About ten **intercom speakers** to a section, beige boxes with slotted grilles, bolted high on the walls, all on one line: the same track plays through every one of them at once. Its tracks: *All That Follows Is True*, *Old Home Not Yet Built*, *Still Life*, *Sealed Away*, *Furniture Lament*, *Childishly Fresh Eyes*, *Heavenly Windows* and *Into Each Other's Eyes*, in random order (never the same one twice running), each starting straight in, with twenty seconds to a minute of quiet between; and, rarely (one pick in thirty), *Pipes*. (*Furnished Dead End* is off the air for now.)

You can hear it anywhere in Level 0. Right by a speaker it's clear; the further you are from the nearest one the quieter it gets, until, a long way from any, it's only a whisper. (A floor up or down counts for more than the same distance across.) It plays on the Jukebox/Note Blocks volume slider. It's one broadcast for everyone: come into Level 0 partway through a track and you hear it from the same moment everyone else is at, not from the top.

## Rifts: the way in

*(Beta 1.0: the Electromagnetic Sensitive Block can't be crafted any more; the Reality Displacement Device below replaces
it. Rifts already opened with it, and blocks already made, still work as described here.)*

There's a natural way into the backrooms. An **Electromagnetic Sensitive Block** was crafted like this:

```
I C I      I = iron ingot     C = copper ingot
A R A      A = amethyst shard R = block of redstone
I C I
```

Set it down where there's room above it, and give it a redstone signal (a lever, a button, a block of redstone beside it). It shorts out with a crackle and is gone, and where it stood there's a **rift**: a thin, jagged crack in the world, three blocks tall, glowing light blue, humming. (It faces you: the crack runs across the way you were looking when you placed the block. If there isn't room for three blocks of it, the block just fizzles.)

Step into it. From the overworld (or anywhere outside the backrooms) you come out in **Level 0**, and **one block in the backrooms is twelve blocks out here**: a rift opened at x 1200, z 1200 comes out near x 100, z 100. A rift opens on that side too, behind you, and the two are joined: step back in and you're home. Build one inside the backrooms (any level) and it leads back out to the overworld at **twelve times** the distance. The scale is for rifts only: every other way in and out works as before.

## The new Level 0 (Beta 1.0)

Every new section of Level 0 is **twelve floors** high (floor to floor 8 blocks), and only the floors near you are built:
the one you're on and the ones just above and below, and the next section along when you get near its edge. Through a
rift, you arrive on the floor that matches how high you were in the overworld (bedrock to sky, split into twelve bands).

Each floor is split into **zones** of very different sizes, and each zone is a kind of space picked by weight, held back
next to a zone of the same kind (so the same thing doesn't repeat side by side), and steered toward the weights over the
whole floor. The weights are in `config/backrooms_level0.json`:

| Kind | Weight | What it is |
|---|---|---|
| Offices | 40 | The classic: rooms off corridors, columns, half-height partitions with a wooden cap |
| Large open rooms | 20 | Wide carpeted halls with pillars, lights in a grid, now and then a partial wall |
| Corridors | 20 | L, T and X junctions, branches, dead ends, widths that change; some have pitfalls |
| Atriums and multi-floor spaces | 10 | Two to six floors high: some with balconies and railings round a void, some a sheer drop you can fall down |
| Unusual spaces | 10 | Storage and maintenance rooms with shelving, furniture piles, floors full of sunken holes, colonnades of arched windows, abandoned **laboratories** (research for the device, below) and, about one zone in a hundred, an **indoor garage street** |

Zones are joined by doorways (one to three on every shared wall; some round-topped and two wide, now and then a big round
arch four wide, now and then a wide opening). Every floor has fixed doorways on each edge that the neighbouring section
works out the same way, and a final pass makes sure every open space can be walked to: anything left cut off gets a passage
knocked through. **Stairwells** climb from each floor to the next (one or two per floor), with a railing round the hole at
the top. A tall space through several floors is built all at once, so you never look up into nothing.

Everything else Level 0 had is still there on the new floors: stairwells down to the Parking Lot, crawl holes to the Fisher
Mill, supply boxes, stray furniture, camps, flickering wallpaper, the intercoms, basements and pitfalls on the bottom floor.
Sections you'd already explored before Beta 1.0 stay exactly as they were; the new ones line up with them.

## The Reality Displacement Device (Beta 1.0)

A machine you build to tear your own rift into Level 0 (or, built in Level 0, back out). Three tiers:

| | Rudimentary | Intermediate | Advanced |
|---|---|---|---|
| Looks | Scrap copper, hand-wound coils, a green-screen CRT | Riveted steel, hazard stripes, amber CRTs | Precision white, glowing blue cores, a blue diagnostic display |
| Activation | 45 s | 30 s | 15 s |
| Rift lasts | 90 s | 180 s | 600 s |
| Malfunctions | often (1 in 4) | sometimes (1 in 12) | never |
| Generator burns | coal, charcoal | + coal blocks, lava | + Almond Water |

**Building it.** An upright **ring, 9 across**, of frame casing (its bottom row set into the floor, as the threshold) round an
opening about 7 across that you walk straight into: a **displacement coil** at each of the four diagonals and the **reality
core** at the crown. Once it's complete the ring locks together: its blocks hide, and the machine draws the whole ring smooth,
in its tier's build, with its moving parts (an inner ring turning as the coils synchronise; on the advanced machine two rings
turning against each other, light strips chasing round and clamps locking in), and the rift as a round window onto the far side. A **power regulator**
touching the frame; a **control assembly** and the **computer interface** within 4 blocks of it; a **generator** joined to the
regulator by **insulated cable** (or right beside it). Use the computer: it checks the build and tells you exactly what's
missing or in the way and where. The machine runs at the tier of its weakest part, so you upgrade it by swapping parts;
parts two generations apart won't work together.

**Running it.** Fuel the generator by hand (crouch to put in a stack). On the computer's screen (green terminal, amber CRT
or blue display, by tier): power, stability, coil synchronisation, heat, destination, progress, the rift's time left, the
experiment log, **Activate** and **Emergency Stop**. Activation goes through five stages: initialisation, coil
synchronisation (sparks at the coils), dimensional instability (the opening shimmers yellow, lights and redstone nearby
spark), rift formation, and then the **rift**: a warped, yellow-tinted sheet showing flickering, scanlined glimpses of the
other side. Walk through.

**Where it leads.** It only works in the **overworld** and **Level 0** (anywhere else: "Dimensional displacement unavailable.
Current environment is incompatible."). From the overworld, the far end opens in Level 0 at **x / 12, z / 12** (on the floor
for the machine's height); from Level 0, in the overworld at **x 12, z 12**. Every rift is its own pair, saved with the
world: anyone can use any rift, either way, until it closes, and closing one leaves the others alone. (Lower tiers can be
tuned in `destinations` in `config/backrooms_rdd.json`.) A rudimentary machine's rift **misfires** into The Collective 1 time in
20 (an intermediate one 1 in 100, an advanced one never), landing anywhere at all, and there's no way back through it.

**When it goes wrong** (rudimentary and intermediate only): power failure, coil synchronisation failure, core instability,
the rift collapsing early, or dimensional interference (the room goes dark for a moment). A failing machine can **shock**
whoever's right by the frame: it hurts, and never kills at full health. Rudimentary coils, regulator and core **wear** with
use and can **burn out**; a burnt-out part stops the machine until you mend it (an iron ingot, used on it). Machines **heat
up** as they run and shut down at 100%. Nothing is ever destroyed or taken from you.

**Lab equipment.** For building an installation round it (decorative): machine foundations (one with a light strip), catwalk
grating, grate steps and ramp, safety railings; a CRT monitor with scrolling text, an analog gauge panel with twitching needles,
an oscilloscope, a switch panel, a blinking warning light, a rotating beacon; a power distribution unit, a transformer, cable
trays, a cooling unit with a turning fan, coolant pipes; plain, vented and riveted metal panels, reinforced glass, containment
housing and hazard plating. All craftable.

**Upgrade modules** (two per machine, fitted by using them on the computer): activation speed, rift duration, power
efficiency, reliability.

**Research.** You can't craft a tier's parts (or its materials) until you've researched it: use its **schematic** on a
**research computer** and stay close while it reads (tier 2 needs tier 1, and so on). Schematics, lab reports and
experiment logs lie on **lab benches**, and **terminals** are still logged in:
- tier 1 in the **abandoned laboratories** of Level 0 (two benches, a terminal and a research computer in each);
- tier 2 at **research sites** in the Fisher Mill's control rooms and offices;
- tier 3 in the **classified facility** inside some of the Potholes' hollow obelisks, with **containment units** holding the
  **Reality Fragments** the advanced parts need.

**Materials** (all crafted, except Reality Fragments): Reinforced Alloy (iron + copper), Circuit Board (copper, redstone,
gold, green dye), Rubber (dried kelp + slime), Advanced Circuit (circuit boards, gold, quartz, glowstone, diamond), Anomalous
Alloy (reinforced alloy, an amethyst block, an ender pearl). Every part has its own recipe (the recipe book shows them);
all the numbers are in `config/backrooms_rdd.json`.

## The Collective (Beta 1.0)

An endless, abandoned brutalist megastructure: board-marked concrete, poured in place, by no one. The survey crews of the same
research that built the Reality Displacement Device found it first, and never found its edge; their notes are pinned to its walls
and left at their camp. Mostly it's enclosed; some of it opens onto a grey fog with towers standing in it that you can never
reach.

**Sectors.** It's built in sectors 256 blocks across, as you get near, each one kind of place (by weight, in
`config/backrooms_collective.json`; never the same as the sector beside it):

| Sector | What it's like |
|---|---|
| Bulb corridors | Long low concrete corridors, bulbs on a wire, heavy steel doors (most onto blank concrete), now and then a small door into a room far too big for it |
| Dark service passages | Narrow, near-dark, debris underfoot, a deep channel with a raised walkway, a distant light now and then |
| Institutional wing | Tiled floors, beige plaster, fluorescent ceilings (some failing), crowd barriers, dark doors, a lone potted tree |
| Ward corridors | Wide yellow corridors, peeling plaster, chequered tiles, windows of sunlight down one side, benches and radiators |
| Pillar hall | Enormous, 16 high, square pillars repeating into the haze, slots of daylight in the roof |
| Column cistern | Vast, 20 high, giant round columns, puddles and drains, emergency lights |
| Mine tunnels | Low rock tunnels propped with timber, nearly dark |
| The void | No floor: bridges with railings across a grey fog, towers rising out of it, blocks hanging in it |
| Plaza | Corridors below, and big stairs up to an open concrete plaza under the grey sky |

Under every sector run **tunnels** (with stairwells down to them); above the plaza sectors, the **plazas**. **Landmarks**, rare: the
**hall of doors** (a corridor the length of a sector lined with steel doors), the **cylinder plaza** (drum-topped towers on stalks
round a sunken circle of steps down to a grate), the **endless pillar hall** (four sectors of it), and the **surveyors' camp** (cots,
lamps, their map board, a stash of their notes). Now and then, **the staircase that turns back into itself**.

Every sector's **code** (a letter and a number) is stencilled by its doorways. **Survey notes** on the walls tell what the crews
found; take them to read them. **Chalk** marks concrete like anywhere else. Being there drains **sanity** slowly (faster in the
dark). About a third of sectors are **unsafe**: unrailed drops into pits, flooded tunnels, lights that fail as you walk under them.
No creatures, yet. Its sound depends on where you are: a dry hum in the corridors, a long hollow drone in the great halls, the
buzz of tubes in the institutional wing, drips, distant clangs and booms, and near-silence in the dark.

**In:** a misfired rift from a rudimentary or intermediate RDD (anywhere at all), or a rare **stair-shaft** standing on the
Potholes' asphalt (use it). **Out:** only the **stairwells that climb to a steel door**; through it is Level 0.
`/backrooms go collective` (operators) for a look.

## Flickering wallpaper

About one Level 0 section in six has a patch of wall, two blocks high, whose paper won't sit still: the whole block flickers through shades of the backrooms' yellow, pale to dingy and back, and buzzes like a bad tube. It looks solid. It isn't: walk into it, all the way in, and you **noclip** through it, out of Level 0 and into **the Parking Lot**.

## Commands and /backrooms reset

Most backrooms commands are now for **operators** only. Everyone can still use `/backroomshelp` (just the basics: what the backrooms are, and how to get in) and `/backrooms where` (which level you're in, and how you're holding up). Everything else (`/backrooms` noclip, `exit`, `locate`, `hint`, `sanity`, `go`, `kit`, `/backroomskit`, the full help and its hints, `/momo`, `/bacteria` ...) needs an operator.

`/backrooms reset` (operators): wipes **every backrooms level** clean. It asks first; `/backrooms reset confirm` does it. Everyone inside is sent back out, every record of what's been built is forgotten (Level 0's sections, the Parking Lot, the poolrooms, Motion, the Potholes, the Fisher Mills, the rifts' links, Momo's encounters), and once the levels have gone quiet, every chunk ever saved in them is deleted. Nobody can get in while that happens (a few seconds). Then they're built fresh, as people come in.

## Camps

Somebody camped here once. Very rarely (about one Level 0 section in 24, one Parking Lot floor-cell in 90, one Fisher Mill in 3) there's a camp:

- **The big tent**: seven wide, seven long, four high, grey woven cloth pitched at 45 degrees over a ridge pole, its ends framed by lashed poles that cross over the top. Two sleeping bags inside, the stash at the back, a lantern; out front a tin-can stove and pallet seats.
- **Two little tents** side by side, a stove and the stash between them.
- **A shack** knocked together from plywood, scrap, pallets and patchwork, with a tarp roof, a doorway, and a candle burning inside.
- **A lean-to**: a tarp pitched against a wall, where there's no room for more.

Round the bigger camps, **tripwires** on lashed-pole stakes, often with cans hung on them. And all through Level 0, the Parking Lot and the Fisher Mill, now and then, building stuff left lying about: a sheet on the floor, a panel leant on a wall, a stack of boards.

**Building blocks.** Unlike the backrooms themselves, these break by hand and drop themselves, so you can take them and build your own camp. Eight materials: **Plywood**, **Grey Cloth**, **Blue Tarp**, **Cardboard**, **Corrugated Scrap**, **Pallet Boards**, **Carpet Scraps**, **Taped Patchwork**. Each comes as a full block, a slab, a **vertical slab** (half a block standing against a side) and a **thin slab** (a sheet two pixels thick, against any face: floor, wall or ceiling). Cloth and tarp also come as **tent slopes** (a 45-degree sheet; stack them one up and one over) and **ridges**, and there are **lashed poles** (straight, sloped, and crossed). Crafting: three full blocks in a row make six slabs, in a column six vertical slabs; a slab makes two thin slabs; and back again (two slabs, two vertical slabs, or four thin slabs make a full block). Three thin slabs on a diagonal make three tent slopes. Duct tape, cloth, tarp and carpet make patchwork.

| Thing | What it does |
|---|---|
| Sleeping Bag | Lie down in it (any time; there's no night here): it's where you respawn, and resting brings your sanity back (+3 a second, +10 on waking). But you sleep, and one time in four you wake up to company: a Smiler out in the dark in the Parking Lot, the Bacteria elsewhere. You can't lie down with something hostile close by |
| Camp Stash | A battered footlocker, strapped with rope and tape: 27 slots that keep what you put in. Found ones hold a weapon or two, building materials, rope, duct tape, cans, lights, batteries and food |
| Camping Lantern | Bright (14); carried, it lights your way too |
| Candle in a Jar | 12; carried, 11. Sit by it and your sanity steadies |
| Tin-Can Stove | 13, crackling. Sit by it and your sanity steadies |
| Chem Lights | Green, blue, orange, pink, yellow: stick them on a floor, wall or ceiling. 10 |
| Fairy Lights | Use on a wall: they string across to the wall opposite (up to 24 blocks), glowing |
| Road Flare | Strike it and throw it: it burns bright red where it lands for a minute, hissing; sets alight whatever it hits |
| Headlamp | Wear it: a beam where you look, hands free (shorter than a flashlight's), and Smilers caught in it vanish. Sneak + use with a battery to change its battery |
| Rope | On a wall: pulled tight across to the wall opposite, ankle high, a **tripwire**. On a ceiling (or sneaking): hangs down to the floor, to **climb** |
| Tripwire | Anything that walks into it trips (slowed hard for a moment), it twangs, and everyone near hears it and is told what crossed it. Hang an **Empty Can** on it and it rattles, loud and far. Sneak to step over it yourself |
| Spike Board | Nails up: steps on it hurt and slow. Sneak to pick your way over |
| Nail Plank, Taped Spear, Rebar Club, Machete, Hatchet, Pipe Wrench | Makeshift weapons: the plank is light, the club slow and heavy, the machete fast, the spear (a knife taped to a broom handle) has reach and can be charged like a spear |
| Slingshot | Fires a ball bearing, fast and hard (uses Ball Bearings from your inventory; half of them can be picked up again) |
| Bottle Bomb | A bottle of bolts with a rag in it: thrown, it bursts, hurting everything within three blocks. Breaks nothing |
| Duct Tape, Empty Can, Ball Bearings | Odds and ends for crafting, for cans on tripwires, for the slingshot |

## The Bacteria

A 3-block-tall, glossy black lumpy mass on four long tangled stilt legs with claws,
and a fifth limb dangling from the middle. It is aggressive: once it finds you it
screeches and runs you down. It **always chases on foot**: when vanilla pathfinding
gives up on a long maze route, it floods the floor out from you and follows the
shortest walkable way (only through 3-high spaces, so the 2-high crawlspaces are the
only escape). It never teleports. It turns up now and then (roughly one every 8 minutes in Level 0).

**You can lose it.** It hunts by sight. Once it's seen you, it knows where you are only while it can see you, and for about 3 seconds after you break its line of sight (it smells you); then it heads for where it last saw you and looks about. If it doesn't catch sight of you again within about 6 more seconds, or you're out of sight and more than 36 blocks off, it gives up, wanders, and soon leaves. It won't take up the chase with you again for half a minute unless you run right into it (within 10 blocks). Most kinds are a little slower than you sprinting, so run, turn corners and duck through doorways. (When it first turns up it already knows roughly where you are, for long enough to come and find you.)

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
* **The Fisher Mill:** desolate. A very quiet loop of empty-building room tone and wind
  rushing faintly through the gaps round the boarded windows (now and then it whistles);
  creaks of wood, beams and rusted hinges every 15-40 seconds; something dropping every
  minute or three (a thud and a clank, a pipe bouncing and rolling away, a distant crash,
  a sheet of metal falling flat); and rarely, every 3-8 minutes, something worse: the frame
  groaning, chains shifting, footsteps a few floors up that stop, a moan in the ducts, a
  sliding door grinding along its rail somewhere.

* **Momo's den:** its own ambience, close, airless and wrong. A muffled, dead little room
  with something large breathing slowly, a fly drifting about the hoard and the one lamp
  buzzing; the hoard shifting every 10-25 seconds (cloth and paper, small things clinking,
  now and then a toy's squeak); drips onto the steel shelves or into a puddle every 6-15
  seconds; the shelving creaking and pipes ticking every 20-40 seconds; every minute or two a
  music box somewhere in the hoard plays a few out-of-tune notes, winding down and sagging on
  the last one; every couple of minutes, very faint, someone hums an off-key lullaby; and
  every few minutes a slow breath right behind you. It starts as you step in among her
  things and fades back to the mill's when you leave (`tools/make_den_sounds.py`).

Ambience fades between levels as you walk. All sounds are synthesised by
`tools/make_ambience.py`, `tools/make_mill_sounds.py`, `tools/make_den_sounds.py` and `tools/make_bacteria.py`.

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
with no animation, a comeback, a false sighting, and the spawner on its own. The Level 0
test checks the new districts over 120 plans, builds one section in each new theme
(two with stockrooms and a basement), opens supply boxes, walks the basement stairs
both ways, and runs sanity down and back up (draining, Almond Water, hurting at zero,
recovering outside, the meter on screen). Screenshots go to
`build/run/clientGameTest/screenshots/`.

## Sample screenshots

Captured in a real 26.3 client by the game tests (`samples/`).

### Generated sections

Floor plan of four connected sections (2×2, 401×401 blocks) read back from the
world: walls are dark, 2-high areas orange, tall halls blue, lights white and
flickering lights red. The section seams run through the middle both ways;
the doorways across them are the green marks.

![](samples/40_connected_map.png)

| | |
|---|---|
| ![](samples/42_through_a_into_b.jpg) | ![](samples/43_through_b_into_a.jpg) |
| ![](samples/44_through_b_into_c.jpg) | ![](samples/41_section_a_start.jpg) |

One view into each kind of district:

| | |
|---|---|
| ![](samples/60_district_tall_hall.jpg) | ![](samples/61_district_big_room.jpg) |
| ![](samples/62_district_pillar_hall.jpg) | ![](samples/64_district_parallel_halls.jpg) |
| ![](samples/63_district_nested.jpg) | ![](samples/65_district_partitions.jpg) |
| ![](samples/67_district_offices.jpg) | ![](samples/68_district_maze.jpg) |
| ![](samples/66_district_hallway.jpg) | ![](samples/56_pitfalls_corridor.jpg) |

### Level 0's new areas, stockrooms, sanity and the basement

| | |
|---|---|
| ![](samples/302_cubicle_farm.jpg) | ![](samples/303_zigzag_halls.jpg) |
| ![](samples/304_atrium.jpg) | ![](samples/305_water_damage.jpg) |
| ![](samples/300_stockroom.jpg) | ![](samples/301_supply_box_opened.jpg) |
| ![](samples/312_sanity_meter.jpg) | ![](samples/306_basement_stairs_top.jpg) |
| ![](samples/307_basement_stairs_foot.jpg) | ![](samples/308_basement_hallway.jpg) |
| ![](samples/309_basement_room.jpg) | ![](samples/311_basement_hallway_dark.jpg) |
| ![](samples/310_basement_puddle.jpg) | |

### The Potholes

![](samples/400_potholes_plan.png)

A 300×300 corner of the layout: pillars pale, obelisks purple (hollow ones gold), street
lamps orange, potholes darker the deeper they are, with water blue.

| | |
|---|---|
| ![](samples/402_potholes_arrival_lit.jpg) | ![](samples/401_potholes_arrival.jpg) |
| ![](samples/405_potholes_crater_above.jpg) | ![](samples/404_potholes_crater.jpg) |
| ![](samples/406_potholes_obelisk_tall.jpg) | ![](samples/403_potholes_roof.jpg) |
| ![](samples/408_potholes_obelisk_door.jpg) | ![](samples/409_potholes_obelisk_inside.jpg) |
| ![](samples/407_potholes_across.jpg) | ![](samples/410_potholes_metal_ladder.jpg) |
| ![](samples/410_potholes_room_shrine.jpg) | ![](samples/411_potholes_room_glyphs.jpg) |
| ![](samples/412_potholes_room_inverted.jpg) | ![](samples/413_potholes_room_embers.jpg) |
| ![](samples/414_potholes_east_wall.jpg) | ![](samples/415_potholes_fog.jpg) |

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
| ![](samples/84_pool_hall_3.jpg) | |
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
