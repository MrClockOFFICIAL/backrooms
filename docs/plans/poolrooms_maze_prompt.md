# Prompt: Make the Poolrooms a place you get lost in

You're working on **linusisthebestfr's backrooms mod** (repo `MrClockOFFICIAL/backrooms`, package `net.lal.backrooms`, Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.166.2+26.3, Java 25). This prompt changes **how the Deep Poolrooms (`backrooms:poolrooms`) are laid out and furnished**, not how they look.

**The problem:** the architecture is good, but walking through it feels like gliding seamlessly from room to room and area to area. You can always see where you're going, every area opens into the next, and it's hard to get lost.

**What I want instead:**
1. **A maze.** You should get lost here.
2. **More enclosed spaces:** tight, low and boxed-in.
3. **More unique areas,** rare and memorable.
4. **3D-modelled objects** on the walls, floors and in the water, all through the poolrooms.

**Keep the architecture.** Keep the tiles, curves, arches, pillars, water, light and the area types that exist. If the redesign from my Deep Poolrooms prompt has been built (one main floor, photo families, fake skylights), keep all of it and work on top of it. If the poolrooms are still the 12-area, five-level version in `pools/PoolBuilder.java`, work on top of that. **Tell me which one you find in the code.**

**Before you write any code:**
1. Read this prompt in full.
2. Read `pools/PoolBuilder.java`, `pools/Poolrooms.java`, `pools/PoolBlocks.java`, `pools/PoolItems.java`, `pools/client/`, the pool block classes in the package root, and the poolrooms tests.
3. Show me a plan that covers:
   - how the maze is generated;
   - a few maps of example layouts, as ASCII or images, showing rooms, passages, dead ends and loops;
   - the list of objects with a sketch or description of each model;
   - how old worlds stay safe;
   - the order you'll build in.

Then **wait for my go-ahead**. After each stage the game must build and every test must pass.

---

## 1. Why it feels seamless now (check this in the code)

These are the likely causes. Confirm or correct them in your plan.
- **Areas meet through wide, regular gateways,** for example a gateway corridor every 32 blocks. You always find a way through quickly, in a predictable place.
- **Openings line up,** so you can see through several rooms at once and across area borders.
- **Big open halls are the norm,** not the reward, so most of the time you can see far.
- **Every room has many exits,** so there's no sense of choosing and committing.
- **There are few dead ends, doglegs or turns,** so you keep your sense of direction.
- **Areas are big regular regions,** so after a while you learn their size and shape.

---

## 2. The maze

### 2a. Plan it as a network of spaces, not open regions
- Lay out each cell (or group of cells) as a **network of spaces** joined by **narrow connections**, instead of open regions meeting at gateways:
  - **Spaces:** rooms, halls, pools and corridors.
  - **Connections:** doorways, arches, short passages, stairs, ladders, culverts and underwater swims.
- **Each space has few exits:**
  - most have **1 to 3**;
  - big halls have up to 4;
  - a few junction rooms have 4 to 6, and every exit there looks alike.
- **Corridors are long, turn often and branch:** T-junctions, forks, switchbacks and corridors that curve gently so you lose your bearings without noticing.
- **Dead ends:** about **20 to 30%** of corridor ends stop at a wall, a sealed door, a grille, a drain or a pool you can't get out of on the far side. Some dead ends hold something (an object, a fitting, lost property) so they're worth checking.
- **Loops:** add enough extra connections that the maze isn't a perfect tree. Aim for about **10 to 20%** extra links, so you can come back somewhere from a different direction without realising it. Too many loops make it an open field again, and too few make it a tree you can solve by keeping to one wall. Put the amount in the config.
- **One-way routes:**
  - a slide down;
  - a waterfall you can't climb;
  - a drop into deep water;
  - a door that closes behind you.

  Use them sparingly, so the way back is never the way you came. **Every one-way route must lead somewhere you can keep going from**, and the spaces they join must also be linked some other, longer way.
- **Connections cross area borders** through the same narrow passages, so you often don't notice you've moved into a different area until you're well inside it.

### 2b. Short sightlines
- **No straight line of sight longer than about 24 to 32 blocks** in most areas. Big halls are the exception, and they're rare (2d).
- **Offset doorways:** doorways between spaces don't line up. Most passages have a **dogleg, a turn or a vestibule**, so you can't see from one room into the room after next.
- **Breaking up the view:** pillars, partition walls, cubicle rows, shower walls, raised pool edges, steps and changes in floor height all break the view.
- **Light:** uneven light helps. Some passages are dim, some rooms bright, so you can't read the far end.

### 2c. Disorientation, but fair
- **Lookalike spaces:** junction rooms and corridors that look nearly the same, especially four-way rooms with identical doors on every side. They repeat often enough that you can't tell if you've been here before.
- **Rotation:** some rooms are symmetrical, so walking in from a different door makes them feel like a new room.
- **Height:** stairs and ramps that go up and come back down. Split levels that make a corridor end higher or lower than it started. A space you reach from above on one visit and from below on the next.
- **Water:** some routes go **through water**, wading, swimming and short underwater passages (2e), which hides the way from anyone who stays dry.
- **Rare landmarks:** a few memorable things that you can use to find your way, if you notice them. Make them rare, so seeing one again means something:
  - a unique object;
  - a broken light;
  - a coloured tile;
  - a stain;
  - a unique area.
- **No help from the game:**
  - `/backrooms where` still names the area, but never gives coordinates in the poolrooms.
  - The phone's Maps app has no coverage down here, as it already does in the backrooms.
  - Players can still mark their way by placing their own blocks or items. Don't stop that.
- **Always fair:**
  - Every space can be reached.
  - Nothing is a trap with no way out. A pit or one-way drop always has a way on.
  - The way in and the way out (the drains, the manholes) still exist and can be found.
  - Getting lost should feel unsettling, not impossible.

### 2d. Open spaces become the reward
- **Big halls, atriums and long pool halls become rare.** Reaching one means getting through the maze to it, so it feels like a discovery.
- **Each big space has only 2 or 3 ways in,** and they're narrow.
- **Some big spaces are seen before they're reached:** through a grille, a window under the water, a gap high in a wall, or from a balcony you can't climb down from. Then you have to find the way round.

### 2e. Enclosed spaces (many more)
Most of the poolrooms should now feel **close and boxed-in**. New kinds of tight space, all in the poolrooms' tile and style:

| Space | What it's like |
|---|---|
| **Tile corridors** | 2 to 3 wide, 3 high, turning often, a gutter of water down one side |
| **Low passages** | 2 high, sometimes with a few inches of water. Some drop to 1.5 high, so you crouch |
| **Crawl culverts** | 1 high, flooded or half-flooded, where you swim or crawl through. Short, with a clear end, never longer than a breath when underwater |
| **Underwater passages** | A pool whose bottom leads into a tiled tunnel and up into another pool. Most have an **air pocket** halfway. Never longer than you can manage on one breath without goggles |
| **Shower blocks** | Rows of shower bays and cubicles that form little mazes of their own, with drains, dripping heads and wet floors |
| **Locker rows** | Narrow aisles between tall lockers, some dead-ending, some joining |
| **Cubicle mazes** | Changing cubicles in rows and grids, with doors that open into more cubicles |
| **Service passages** | Behind the walls: pipes, valves and narrow catwalks over channels of water, joining rooms that don't seem connected |
| **Stairwells** | Tight, turning tiled stairs. Some go up a floor and down again to the same height |
| **Footbath corridors** | Long, shin-deep troughs between walls |
| **Vestibules** | Small rooms between two doors, often with a bench and a hook, so you never see straight through |
| **Plunge closets** | A small room almost filled by a deep plunge pool, with a narrow ledge round it |
| **Pump rooms** | Close and loud, machines and pipes crowding the space |

These join the existing areas. Large areas are broken up by them, and areas are linked by them.

---

## 3. More unique areas

Add these **rare, one-of-a-kind areas** on top of what's there. Each has a clear look, its own ambience if the sound system supports it, its own name for `/backrooms where`, and **a single memorable feature you can use as a landmark**. They sit inside the maze, reached through enclosed spaces. Put how rare each is in the config.

| Area | What it's like |
|---|---|
| **The Locker Labyrinth** | A huge room of tall lockers in rows that form a real maze. A few lockers are open and lead through to the next aisle. One opens onto a corridor |
| **The Shower Hall** | A long hall of shower bays, every head running, steam hanging, the floor an inch deep. Drains gurgle. One bay at the far end has no shower, only a doorway |
| **The Pump Heart** | A tall, close room around one enormous pump with pipes as thick as pillars, catwalks round it at three heights. It thuds slowly and you feel it |
| **The Cistern** | A dark, columned underground tank. Water to the chest, the only light coming down through a few grates high above |
| **The Overflow Channel** | A giant gutter you walk along: a long trench, waist-deep, with a weir along one side where a pool you can't see spills over |
| **The Viewing Gallery** | A narrow corridor with a long window into the side of a deep pool. You see a lit underwater room you can't find the way to |
| **The Mirror Pool** | A dim room with a perfectly still pool of dark water that reflects the ceiling. It's the one place it's so still you can't tell where the surface is |
| **The Tube Maze** | You walk inside the tubes of an old water slide: curved, ribbed, dim, branching, sloping. Slide stopped, tubes dry, sometimes a trickle |
| **The Steam Corridors** | Low tiled passages full of warm haze (fog only in here), benches along the walls, a slow drip. You can see a few blocks at most |
| **The Lost Property Office** | A small room with a counter, shelves and a back room full of baskets and bins of things left behind: towels, shoes, goggles, a phone, a cassette. It's the best loot in the poolrooms, rare |
| **The Clock Room** | A small tiled room with dozens of pool clocks on every wall, all showing different times, all ticking |
| **The Flooded Stairwell** | A wide stair going down into water until it's under the surface. You can swim down it and come out somewhere else |
| **The Tile Store** | An unfinished room: bare concrete, pallets of boxed tiles, buckets of grout, a tile cutter, a half-tiled wall. The only place the building shows it was ever made |
| **The Quiet Room** | A small padded first-aid room, cot, cabinet and a sink. It's dead silent in a way nothing else here is |
| **The Lane Rope Room** | A low room hung with lane ropes strung across it in all directions, which you push through like a curtain. They bob and clack |
| **The Diving Bell** | A small round air pocket at the bottom of a deep pool, with a bench and a light inside. You can breathe there |
| **The Nursery Pools** | A cluster of tiny shallow pools in little rooms, with bright faded animal tiles and small steps, every one empty of people |
| **The Lifeguard Office** | A room with a desk, a radio, a whistle on a hook, a logbook open on the desk (a paper that ties in to *The Lifeguard's Log*) and a window looking out onto a pool |
| **The Drain Chapel** | A tall, narrow, vaulted room with one huge round drain grate in the floor where the altar would be, and the sound of water rushing far below |
| **The Endless Bench** | A corridor with a tiled bench along one wall that runs on far longer than it should, a towel folded on it every so often |

If my Deep Poolrooms prompt's rare areas (the Competition Hall, the Wave Pool, the Bathhouse, the Drained Pool, the Glass Floor, the Children's Pool, the Long Lane, the Hot Tub Room) exist, keep them. Make sure they're reached through the maze as well.

---

## 4. Objects: 3D-modelled things to find

Fill the poolrooms with **objects that have real 3D models**, not flat textures or full blocks. They're on the walls, on the floors, in the corners and in the water, so the place feels used and left behind.

### 4a. How to make them
- **Block models:** each one is a model (JSON block models, like the mod's other props) with:
  - a proper 3D shape built from cuboids;
  - its own texture, matching the mod's style;
  - correct facing, in four directions for anything on a wall;
  - a collision and outline shape that fits the model, not a full block.

  Look at how the mod's existing props and fittings are made (`PropBlock`, `WallFixtureBlock`, `pools/PoolBlocks.java`) and follow that.
- **Waterlogged:** anything that can sit in or under water must be **waterloggable** and look right there.
- **Wall objects only go on walls that stay walls.** The mod has had fittings floating in mid-air before (the Alpha 1.15 fix), so check the wall behind each one exists after the room is built. Floor objects only go on solid floor, and nothing blocks a doorway or path.
- **Indestructible** in the world, like the poolrooms' other fittings, unless I say otherwise. All are in the creative tab for building.
- **Textures and models are made by scripts in `tools/`**, like the mod's other assets.

### 4b. The objects

**On the walls:**
- pool clock;
- wall thermometer;
- emergency telephone (a red box with a handset);
- life ring on a hook;
- rescue hook on a pole;
- first-aid box (the existing one, remodelled if needed);
- fire extinguisher in a bracket;
- PA speaker;
- emergency stop button;
- wall vent and grille;
- pipes with valves and pressure gauges;
- soap dispenser;
- paper towel dispenser;
- hand dryer;
- mirror (a plain reflective panel);
- coat hooks with a towel or a bag hanging;
- wall lamp;
- underwater wall light;
- skimmer opening;
- depth markers in metres and feet;
- pool rules board;
- NO DIVING, NO RUNNING and other signs;
- noticeboard with curling notices;
- shower head and controls;
- grab rail;
- a framed old photo of a swimming team, faces too blurred to see.

**On the floor and in corners:**
- pool noodles and kickboards, loose and in racks;
- flip-flops;
- a pair of shoes;
- a towel left in a heap;
- a folded towel on a bench;
- a water bottle;
- a drinks can;
- a backpack left behind;
- a swim bag;
- a pair of goggles on the deck;
- an inflatable duck and other pool toys;
- a wet floor sign;
- a traffic cone;
- a mop and bucket;
- a cleaning cart;
- a pool vacuum robot, stopped;
- a hose reel;
- chlorine drums;
- stacked plastic chairs;
- a lifeguard chair;
- starting blocks;
- a lane rope reel;
- a pool cover roller;
- a plastic plant in a pot;
- a vending machine, dark;
- a crowd barrier;
- a step ladder;
- a laundry cart of towels;
- a radio on a bench;
- a dropped phone with its screen still faintly glowing.

**In the water:**
- a floating ball;
- a floating noodle;
- a sunken pair of goggles;
- a coin on the pool floor;
- a sunken key;
- a drain cover;
- an inflatable ring drifting.

### 4c. Where they go: little scenes
- Don't scatter objects evenly. Place them **in small groups that tell a moment**, so finding one makes you stop:
  - a towel, flip-flops and a water bottle at a pool edge, as if someone just got in and never got out;
  - a cleaning cart and a mop in a corridor, abandoned mid-job, the bucket still full;
  - a backpack and a phone in a dead end;
  - a chair turned to face a wall;
  - a row of shoes outside a door that won't open;
  - a lifeguard chair with a whistle on the seat and nobody in it.
- **The maze makes the scenes easy to miss.** Dead ends, closets and corners are where most of them go.
- **Density:** a few objects in most rooms, more in rooms that are meant to feel used, very few in the big empty halls. Put the density in the config.
- **Very rare:** a scene that's slightly wrong:
  - the towel is still wet in a room that's been empty for years;
  - every pair of shoes in a row is the same size;
  - the phone's screen shows a missed call.

  Keep these rare and never explained.

### 4d. Some objects can be used
Most objects are just there. A few do something:

| Object | What it does |
|---|---|
| Backpacks and swim bags | Rummage once for a few things (the same kind of loot as the lost property baskets) |
| Emergency telephone | Lift it and hear a dial tone, or silence, or very rarely a voice too faint to make out |
| Radio | Plays static, or faint music, until you turn it off |
| Clocks | Tick, all at different times |
| Taps, showers and the hand dryer | Run as the existing fittings do |
| Dropped phone | Look at it: a missed call from a number you don't know. If Mobile Networks is installed and the Momo phone feature exists, the number is hers. If not, it's just a dead phone |

---

## 5. Sound in the maze

If the poolrooms already use the realistic sound work (physical modelling, room responses), make the new spaces sound right with it:
- **tight corridors:** short, close echoes;
- **culverts:** muffled and boomy;
- **underwater passages:** muffled under water;
- **the Steam Corridors:** soft and deadened;
- **the Quiet Room:** almost nothing at all;
- **the Pump Heart:** a deep slow thud you feel;
- **big halls:** the long bright echo they already have, so opening out into one is a relief you can hear.

Sound should help you feel lost. You hear water or a pump somewhere and can't find the way to it.

---

## 6. Config

Add a `maze` section and an `objects` section to the poolrooms config (`config/backrooms_poolrooms.json`, or whatever the poolrooms use now; create it if there isn't one):
- **`maze`:**
  - exits per space;
  - the dead-end share;
  - the extra loop links;
  - the longest sightline;
  - how often one-way routes, underwater passages and crawl culverts appear;
  - how rare big halls and each unique area are.
- **`objects`:** density per room type, how often scenes appear, and how often wrong scenes appear.

Missing or old files fall back to defaults and are rewritten with the new fields.

---

## 7. Old worlds must not break

- Parts of the poolrooms a player has already been through **keep their layout**. Only new ground uses the maze. Mark the version per cell, as the poolrooms and Level 0 already do.
- Where old and new meet, close the seam with a tiled wall and a doorway, so there are no holes or spills.
- No player standing in an old cell is harmed when they load the new version.
- Existing block and item IDs keep working.
- `/backrooms reset` builds everything fresh in the new style.

---

## 8. Tests

- **Every space can be reached:** walk the maze's graph from the entrance (drain landing) over many seeds, and check every space is reachable on foot or by swimming. Every one-way route leads to a space that can keep going.
- **Maze shape:** over many seeds, the averages are near the config:
  - exits per space;
  - the dead-end share;
  - the loop share.

  The maze isn't a perfect tree, and it isn't open.
- **Sightlines:** sample lines of sight in ordinary areas. Almost none are longer than the configured limit.
- **Walking it:**
  - each new kind of enclosed space can be walked, crouched or swum both ways, without getting stuck;
  - underwater passages can be swum on one breath without goggles, using the air pocket where there is one.
- **Objects:**
  - every wall object has its wall behind it, and every floor object has solid floor under it;
  - nothing blocks a doorway or path;
  - waterlogged objects are waterlogged where they're under water;
  - outline and collision shapes match the models.
- **Usable objects** each do what Section 4d says.
- **Old worlds** load with old cells unchanged and seams closed.
- **Speed:** building a cell stays about as fast as now.
- **Screenshots:**
  - a few corridors and junctions;
  - each new enclosed space;
  - each unique area;
  - a few object scenes.

  Put them in `samples/`, and show me them.

---

## 9. README

- Update the poolrooms section: they're a maze now, with tight spaces, rare open halls, unique areas (only "rare areas" for the ones meant to be found) and objects everywhere.
- Don't explain the wrong scenes.
- Add the update to the changelog in the mod's usual style, in the version I tell you.

---

## 10. Order of work

1. **Plan:** read the code, then show me example maps, the object list with model sketches, and your plan. **Wait.**
2. **The maze:**
   - the space network;
   - exits;
   - dead ends and loops;
   - offset doorways and short sightlines;
   - seams for old worlds;
   - the config;
   - the reachability and maze-shape tests.
3. **The enclosed spaces,** one kind at a time, with their walking tests.
4. **Open halls** made rare and reached through the maze.
5. **The unique areas.**
6. **The objects:** the models and textures, wall placement and floor placement, scenes, then the usable ones.
7. **Sound** for the new spaces.
8. **The README,** the screenshots and the changelog.

After each step: build, run every test, and tell me what you did and anything you changed from this prompt and why. Don't commit or push unless I ask.
