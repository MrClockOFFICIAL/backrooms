# Prompt: Poolrooms floors, atriums and new areas

You're working on **linusisthebestfr's backrooms mod** (repo `MrClockOFFICIAL/backrooms`, package `net.lal.backrooms`, Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.166.2+26.3, Java 25). This prompt does three things to the Deep Poolrooms (`backrooms:poolrooms`):
1. **Stacks several full floors of poolrooms on top of each other.**
2. **Adds atriums and tall halls that join the floors,** so you can look up and down through them.
3. **Adds many new areas.**

**The hard rule: water must never leak or drip through a floor into the room below.** Section 2 is about that, and it comes before everything else.

**How it fits with my other poolrooms prompts:**
- **The Deep Poolrooms redesign** (`deep_poolrooms_prompt.md`) gave the poolrooms one main floor with partial floors above and below. **This prompt replaces that with full stacked floors.** Keep everything else from it: the look, the photo families, the fake skylights, the areas, the sound.
- **The maze prompt** (`poolrooms_maze_prompt.md`) makes each floor a maze of enclosed spaces. **Keep that on every floor.** Atriums and tall halls are the big open spaces the maze prompt says should be rare rewards: reaching one should feel like a discovery.
- **If those prompts haven't been built,** work on top of whatever the poolrooms are now (the five-level `pools/PoolBuilder.java`, with `CELL=64`, `LEVELS=5` and `WALK={160,136,112,80,52}`), and tell me what you found.

**Before you write any code:**
1. Read this prompt in full.
2. Read the poolrooms code:
   - `pools/PoolBuilder.java`, `pools/Poolrooms.java`, `pools/PoolBlocks.java`, `pools/client/PoolWater` and `PoolClient`;
   - the pool block classes in the package root;
   - the dimension type `data/backrooms/dimension_type/poolrooms.json`;
   - the poolrooms tests.
3. Tell me:
   - how the poolrooms are built now, and what's built from my other prompts;
   - **how water is placed now:** source or flowing, whether it gets fluid ticks, and how waterfalls work;
   - **whether water can leak or drip anywhere now.** Check, don't guess: build some cells and scan them (Section 2f).
4. Show me a plan that covers:
   - the floor stack (how many floors, their heights, and the dimension height it needs);
   - how the atriums are laid out across floors;
   - side-view cross-sections (ASCII or images) of a floor slab under a pool, an atrium through three floors, and a waterfall between floors;
   - the water containment rules;
   - which new areas go on which floors;
   - how old worlds stay safe;
   - the order you'll build in.
5. Ask me anything you're unsure about.

Then **wait for my go-ahead.** After each stage the game must build and every test must pass.

---

## 1. The floors

### 1a. A stack of full floors
- The poolrooms become a **stack of full floors**, each one an endless poolrooms level in its own right, built cell by cell around the player like now.
- **Default:** 6 floors (configurable, 4 to 8):

| Floor | Name (for `/backrooms where`) | Character |
|---|---|---|
| Top | **The Roof Pools** | The brightest. High ceilings, big fake skylights and painted sky ceilings, the light of a late afternoon that never ends. Open and calm, but still a maze between the big rooms |
| 2nd | **The Upper Pools** | Bright, airy and white. Lap halls, galleries and terraces |
| 3rd | **The Main Pools** | Where you arrive: the way in and the way out are on this floor. The classic poolrooms |
| 4th | **The Lower Pools** | Dimmer, closer and more enclosed. More corridors, changing rooms, plant rooms |
| 5th | **The Undercroft** | Dark and flooded: water to the knee in many rooms, service tunnels, pumps, cisterns |
| Bottom | **The Deep** | The darkest. Deep black pools, huge cisterns, the only light from underwater lamps. Very few ways out |

- **The rule of the stack: the higher you go, the brighter, more open and calmer it gets. The lower you go, the darker, deeper, more flooded and more enclosed.**
- **Floor heights vary:**
  - Each floor has its own ordinary ceiling height, 4 to 7 blocks in most rooms (lower floors lower, upper floors higher).
  - Rooms inside a floor can be taller, up to the floor's full height.
  - **Double-height halls and atriums** go through floors (Section 3).

### 1b. Vertical space
- **Work out the height each floor needs** from these:
  - the tallest room on that floor;
  - the deepest pool on that floor (pools sink **into** the floor slab below them; see 2a);
  - the slab between floors.
- **Dimension height:** if the current dimension height (192, from y 0) isn't enough for 6 floors done properly, tell me the height you need.
  - **Raising the height of an existing dimension can break chunks already saved.** Check how Minecraft 26.3 handles a dimension's height changing on an existing world, and tell me the safe way before changing it.
  - If there's no safe way, fit the floors into the existing height and tell me what that costs (fewer floors, lower ceilings).
- **Space between floors:** leave room between floors for **slab, plumbing and ducts:** 2 to 4 blocks of solid space. Some of that space is walkable in places, as crawlspaces and service tunnels (Section 4).

### 1c. Getting between floors
**Every floor joins the ones above and below it in many places.** Most of them are in atriums, but not all. Make it so you **can always get back up**: every way down has a way up somewhere on that floor.

| Way | What it's like | Direction |
|---|---|---|
| **Tiled stairs** | Straight flights in stairwells, with landings, handrails and tile everywhere. Some wide and grand, some narrow and turning | Both |
| **Spiral stairs** | A tiled spiral around a column, in a round shaft or open in an atrium | Both |
| **Ramps** | Long gentle tiled ramps, some with a shallow stream running down one side in a channel | Both |
| **Pool ladders** | A chrome ladder up the side of a deep pool, climbing through a round opening into the floor above | Both |
| **Dead escalators** | Stopped tiled escalators in an atrium, walked like stairs | Both |
| **Lifts** | Rare: a lift car in a tiled shaft that goes between floors. If the industrial doors exist, use them for the lift's doors. A button panel inside lists floors with no names, only symbols | Both |
| **Plunge shafts** | A tiled vertical shaft full of water joining a pool on one floor to a pool on the next. You swim up or down. Ladder rungs inside, an air pocket halfway | Both |
| **Slides** | A flume that starts on one floor and drops you into a pool on the floor below, through an enclosed tube | **One way, down** |
| **Drops** | A gap in a gallery railing, or the deep end of a high platform, over deep water a floor below | **One way, down** |
| **Waterfalls** | You can fall down beside one into the basin below. You can't climb it | **One way, down** |

- **Most floor changes are stairs.** The one-way routes are rare, and always land somewhere with a way back up nearby (within a short walk on that floor).
- **The way in and the way out** stay on the Main Pools floor. Players arriving land there. **Tell me** if this doesn't fit how the entrance (the glowing doorway, or the drain) and the manhole out work now.

---

## 2. Water must never leak or drip

**This is the most important part of this prompt. Water must never get below a floor.** That covers:
- **water flowing** through a gap into a room or floor below;
- **water spreading** sideways out of a pool, off a gallery or into an atrium;
- **drip particles** showing on the ceiling of the room below a pool;
- **water appearing** in a cell that was built later than its neighbour.

**The only water that falls between floors is in the designed waterfalls and plunge shafts in Section 2d, and even they never spread.**

### 2a. Floor slabs under pools
- **Every pool has a sealed basin:**
  - a bottom and walls of **full, solid, sturdy blocks** (the pool's tiles);
  - **at least two more solid layers** beneath the pool's bottom before the ceiling of the room below (a **sealing layer** and then the ceiling block).
- **What is never directly under water:**
  - air;
  - a light;
  - a vent;
  - any block whose top face isn't full (slabs, stairs, curved pool pieces, glass panes, grates).

  The only exceptions are the designed glass floors (2c), plunge shafts and waterfalls (2d).
- **Curved and shaped pool blocks** (from the redesign: rounded edges, coves, steps): when one is under water, the block **beneath it** must be full and solid. Better still, give every shaped pool block that can sit under water a **full bottom face**, so it seals on its own. Check each one.
- **Ceiling lights, vents and skylights** in the room below a pool sit in the ceiling **below the sealing layer.** They never touch the pool's basin.
- **Pools sink into the slab:** a 4-deep pool on a floor means that floor's slab is at least 4 + 2 deep at that spot, and the room below has a lower ceiling there or isn't under it at all. **The layout of each floor must know where the pools above it are.** Plan rooms under deep pools as service spaces, plant rooms or solid ground.

### 2b. Edges, galleries and atriums
- **Every water surface is held on all sides** by solid walls or deck at least one block higher than the water. That means pool edges, gutters, channels, footbaths and rivers.
- **Overflow gutters and edges level with the deck:** if a pool is meant to look full to the brim (an infinity edge or an overflow gutter), the water still stops at a solid block. Use **waterlogged blocks** or **the mod's custom water blocks** for the look, never real water next to an open edge.
- **Next to an atrium drop or a gallery edge:**
  - no water within **2 blocks** of the drop, except waterfalls (2d);
  - a solid curb or parapet along every gallery edge.
- **Shallow floods** (the knee-deep water in the Undercroft): flooded rooms are sealed like pools, with door thresholds raised a step above the water, or the water held back by a sill.

### 2c. Glass floors and windows into water
- **Glass floors and underwater windows** (a glass floor over a lit room below, the viewing gallery from the maze prompt) use **full glass blocks or a custom full-block glass**, never panes. They count as solid for sealing.
- They get **no drip particles** (2e).
- **Glass is never the last layer** between water and a room's air unless it's meant to be a window.

### 2d. Waterfalls and plunge shafts: the only water between floors
- **Waterfalls** between floors fall **only into an atrium or a waterfall shaft**, from a **weir** on the upper floor into a **catch basin** directly below. The basin is sealed like any pool.
- **Don't use flowing vanilla water for falls,** because it spreads at the top and bottom.
  - Use a **custom waterfall block** that looks and sounds like falling water but **doesn't flow or spread**.
  - Or use the existing poolrooms waterfall method, if it already can't spread. Tell me which.
- **What waterfalls look like:**
  - a sheet or column of falling water;
  - a churning foam ring where it hits the basin, with spray particles;
  - a thin film where it slides over a weir.

  It never leaves its column.
- **Plunge shafts:** sealed tiled tubes full of still water. They're closed on every side, open only into the pool at each end, and they count as part of both pools.

### 2e. No drip particles under floors
- **Vanilla's drips:** Minecraft spawns **dripping-water particles** under a block when there's water above it and the block's bottom isn't fully solid. The sealing rules above should stop them.
- **Belt and braces:** in the poolrooms dimension, **suppress dripping-water particles on ceilings** with a small client mixin, unless a block is marked as meant to drip. The only blocks meant to drip:
  - the drip spots from the redesign's sound design;
  - leaky pipes in service tunnels.

  Those drip on purpose, from a pipe or a known source, never from under a pool.

### 2f. Fluid updates and checking for leaks
- **No fluid ticks during building:**
  - place water as **still source blocks** with **no scheduled fluid ticks**, so nothing flows while cells are built;
  - after a cell is built, nothing in it should ever need to flow.
- **Cell edges:** pools, channels and floods **never touch the edge of a cell** unless the neighbouring cell's matching water is decided by the same seed and built at the same height. Better: every cell's water is held by walls inside the cell. Water must never flow into a cell that isn't built yet.
- **Leak check:** write a checker that scans a built area and fails if it finds any of these:
  - water above air, or above a non-full block, except the allowed ones (2c, 2d);
  - water next to air sideways, except at the designed surfaces;
  - flowing water anywhere except in waterfalls, if those use vanilla flowing water;
  - any block that would show drip particles under water;
  - water whose state changes after 200 ticks of simulation.

  Run it in the tests (Section 8) on many seeds, every floor, every area type, and the edges between cells and between floors.

---

## 3. Atriums and tall halls

### 3a. Atriums
**Atriums are huge vertical spaces cut through 2 to 6 floors.** They're the poolrooms' landmarks, and the main way between floors.

**How they're built:**
- **A tall open void,** about 12 to 40 blocks across, square, round, oval or irregular, running through several floors.
- **On every floor it passes,** there's a **gallery** round it:
  - a walkway round the edge, with a **tiled parapet**, a glass balustrade or a chrome rail;
  - rooms and corridors opening onto it.

  From any gallery you can see the other floors' galleries, across and down.
- **At the bottom:** a big pool, a fountain, a terraced cascade, or a dry tiled floor with a mosaic.
- **At the top:**
  - **a huge fake skylight** pouring light down the atrium, in the redesign's style;
  - a painted sky ceiling;
  - or, in the lower floors' atriums, darkness.

**What's in them:**
- stairs, spiral stairs and dead escalators between the galleries;
- **bridges** across the void;
- **waterfalls** from galleries or weirs into the basin at the bottom (2d);
- **diving platforms** at several floors over a deep pool (Section 4);
- tall pillars running the whole height;
- hanging lights on long cables.

**How the light works:**
- light from the top fades as it goes down, so the bottom of a deep atrium is dim even under a bright skylight;
- upper galleries are bright, lower ones shadowed.

**How they feel:** coming out of a tight maze corridor onto a gallery and seeing four floors of pools above and below should be **the biggest moment in the poolrooms.**

**How many and where:**
- **Rare,** a few per large region, decided by seed for the **whole stack at once**, so every floor it passes through builds its part of it in the same place.
- Some atriums go from the top to the bottom. Most only span 2 or 3 floors.

### 3b. Tall and double-height halls
- **Double-height halls:**
  - a hall whose ceiling is the floor above's ceiling, spanning two floors;
  - the floor above has a **mezzanine or balcony** looking down into it, and the floor below has the hall's main floor;
  - big pool halls, competition halls and wave pools use these.
- **Very tall halls:**
  - single rooms 25 to 40 blocks tall, cutting through two or three floors, with no galleries, only the floor and the distant ceiling;
  - from the floors they pass, small **high windows or openings** look into them.
- **Shafts:**
  - narrow tall voids (3 to 6 across) between floors, like light wells;
  - a small fake skylight at the top, and sometimes a plunge pool at the bottom;
  - seen through windows from corridors.

### 3c. Seeing between floors
- **Glass floors** (the full-block kind, 2c) in a few places, looking down into a lit room or pool below.
- **Windows** in atrium and hall walls on every floor, so you see other floors' rooms through them.
- **Underwater windows** in deep pools, looking into a room on the floor below.

---

## 4. New areas

These are **added to** the areas from my redesign and maze prompts; keep all of those. Each new area:
- has a clear look;
- has its own name for `/backrooms where`;
- has its own sound, if the sound system supports it;
- sits on the floors listed for it;
- has its rarity in the config.

**Very rare areas** are memorable landmarks; **uncommon** ones turn up a few times in a long visit.

### 4a. Areas that join floors (in atriums and tall halls)

| Area | Floors | Rarity | What it's like |
|---|---|---|---|
| **The Diving Tower** | Any 3 or more | Rare | An atrium round a very deep pool, with **diving platforms at 1 m, 3 m, 5 m and 10 m** sticking out from the galleries on each floor. Players can dive from an upper floor into the pool below. A diving board on each platform bends when you stand on it |
| **The Terraced Cascade** | Spans 2 to 4 | Rare | A staircase of pools stepping down through an atrium. Each spills over a weir into the next with a sheet of (non-spreading) falling water. You walk down beside it on tiled steps |
| **The Spiral River** | Spans 2 or 3 | Very rare | A lazy river that **spirals down around an atrium** in a sealed channel, wrapping the walls, a floor lower each turn. You can float down it with a gentle current, one way, down |
| **The Aqueduct Hall** | Double-height | Uncommon | A tall hall crossed **high up by tiled arched aqueducts** carrying channels of water, sealed. You can walk along a narrow ledge beside the water, high over the hall |
| **The Flume Hub** | Spans 2 | Rare | A tall room where **slide tubes come out of the walls at many heights**, from floors above, all ending in one big splash pool. Some tubes are open, some sealed. You can enter one from above and come out here |
| **The Bridge Hall** | Spans 3 or more | Rare | A deep atrium crossed only by **narrow tiled bridges** at different floors, some broken off halfway, with a pool far below |
| **The Escalator Atrium** | Spans 3 or more | Uncommon | Several **stopped tiled escalators** crossing up through an atrium between galleries, criss-crossing. The rubber handrails are dusty |
| **The Water Wall** | Spans 2 or 3 | Rare | A whole atrium wall where **water sheets down the tiles** from top to bottom into a long trough. Loud, misty, the air full of spray |
| **The Water Tower** | Spans 3 | Very rare | You come out onto a catwalk **inside an enormous round tank**, partly filled, the water far below and the curved tiled walls far above. Ladders link catwalks at each floor |
| **The Spiral Stair Hall** | Spans 2 to 6 | Uncommon | A tall round shaft with a **wide tiled spiral staircase** around a central glass column filled with still water, lit from inside, all the way down |
| **The Mosaic Atrium** | Spans 2 or 3 | Rare | An atrium whose floor is a **huge mosaic** in coloured tiles (a sun, a wave, an eye, a fish), only fully seen from the upper galleries |

### 4b. Big rooms

| Area | Floors | Rarity | What it's like |
|---|---|---|---|
| **The Synchronised Theatre** | Upper, Main | Rare | A round pool with **tiered seating** all round, spotlights on stands aimed at the water, **underwater windows** at the bottom, a judges' table |
| **The Spectator Hall** | Main, Upper (double-height) | Uncommon | A long competition pool with **tall tiled bleachers** up one side, rising into the floor above, and a dead scoreboard |
| **The Reflecting Hall** | Upper, Roof | Uncommon | A long, very shallow pool between two rows of columns, **perfectly still**, reflecting the ceiling. Symmetrical and silent |
| **The Fountain Plaza** | Main, Roof | Uncommon | A tiled square with a **big tiered fountain** in the middle, benches round the edge, a painted sky ceiling, doorways on every side |
| **The Greenhouse Pool** | Roof | Rare | A pool under a **glass roof** (fake skylights), **plastic palms** and ferns in planters, warm haze, the glass fogged |
| **The Rooftop** | Roof | Uncommon | A pool deck under a **painted sky** so high it looks real, sun loungers, umbrellas, a bar hut, a low wall round the edge with more painted sky beyond. It's the closest thing to outside in the poolrooms |
| **The Night Pool** | Lower, Deep | Rare | A dark hall lit only by **underwater lights**, the ceiling full of tiny lights like stars, the water glowing blue |
| **The Hotel Pool** | Main, Upper | Rare | A pool surrounded by **hotel carpet** and lounge chairs, potted plants, a towel cart, and corridors of **numbered hotel doors** that don't open (or open onto tiled walls) |
| **The Gymnasium Pool** | Main, Lower | Rare | A **school gym** half-flooded: basketball lines and a hoop at one end, the floor running down into a pool at the other, climbing ropes hanging into the water |
| **The Water Polo Hall** | Upper, Main | Uncommon | A deep pool with **floating goals** at each end, a few balls drifting, a scoreboard with a game stopped mid-quarter |
| **The Underwater Ballroom** | Lower (under a Main pool) | Very rare | A dry room with a **glass ceiling** (full-block glass, sealed) that is the bottom of a pool above. Chandeliers, a parquet floor, round tables. Wavy blue light moves over everything |
| **The Flooded Floor** | Undercroft | Uncommon | A huge stretch of the Undercroft where **every room has waist-deep water**, sealed, and you wade from room to room |
| **The Dry Floor** | Lower | Uncommon | A stretch where **every pool is drained**, the tiles dusty, ladders leading down into empty basins, a hose left coiled. Echoing and dead |
| **The Grand Cistern** | Deep | Rare | An enormous dark tank with rows of **huge tiled columns** standing in black water, so big you can't see the far walls. Walkways at the edges |

### 4c. Small and medium rooms

| Area | Floors | Rarity | What it's like |
|---|---|---|---|
| **The Grotto** | Lower, Undercroft | Uncommon | A cave of **rounded tiled rock shapes**, pools in alcoves, low arches, blue light from under the water |
| **The Hammam** | Main, Lower | Rare | A **domed room** with small star-shaped skylights in the dome, a raised heated marble slab in the middle, basins round the walls, steam |
| **The Ice Bath** | Lower | Uncommon | A cold room, **pale blue light**, frosted tiles, a deep cold plunge pool, breath particles and slow cold damage if you stay in long |
| **The Sauna Row** | Main, Lower | Uncommon | A tiled corridor of **wooden sauna cabins**: benches, a stove with stones, a bucket and ladle, a little window in each door. The only wood in the poolrooms |
| **The Spa Labyrinth** | Main, Upper | Uncommon | Small **round whirlpool tubs** in alcoves, joined by curving tiled passages. The tubs bubble (bubble particles and sound) |
| **The Splash Pad** | Upper, Roof | Uncommon | A dry tiled floor with drains where **jets of water spring up** from the floor in patterns (particles, not real water) and stop. Painted fish on the ground |
| **The Hydrotherapy Pool** | Main, Lower | Uncommon | A warm shallow pool with **handrails** everywhere, a ramp in, a **hoist chair** on a crane at the edge, physio balls |
| **The Pool Café** | Main, Upper | Rare | A balcony café over a pool: a counter, a coffee machine, café tables, a menu board with prices for drinks that don't exist, chairs left pulled out |
| **The Elevator Lobby** | Any | Uncommon | A small tiled lobby with **lift doors**, a lit call button, and a floor indicator above the doors stuck between two symbols. On some floors the lift works (1c) |
| **The Pipe Organ Room** | Undercroft, Deep | Rare | A room whose back wall is a **great bank of pipes**, from narrow to huge, that **sound slow low notes** as water and air move through them |
| **The Underwater Tunnel** | Main, Lower | Rare | A **glass tunnel** running through the middle of a deep pool. You walk through it dry with water above and around you (sealed full-block glass) |
| **The Crawlspace** | Between any two floors | Common, small | Low service crawlspaces **inside the slab between floors**: 1.5 to 2 blocks tall, pipes and ducts, a grate looking down into a room below, a hatch up into a room above. Dry: **the pipes here never leak onto the room below** |
| **The Lifeguard Tower Room** | Upper, Main | Uncommon | A room with a tall **lifeguard tower** you can climb, with a window looking down into the pool hall below |
| **The Pool Shop** | Main | Rare | A small shop: racks of goggles, swim caps, flip-flops, a till, a rotating stand of sun cream. All the stock is the same faded colour |
| **The First Pool** | Deep | Very rare | A small, old, low room with **one plain tiled pool**, cracked and darker than any other, the tiles a slightly different shape. It looks like **the first pool ever built here** |

### 4d. Mixing areas across floors
- **Each floor leans towards its own set of areas** (the floor columns above), on top of the areas from my other prompts, matched to its floor's character:
  - redesign areas that fit high and bright go up;
  - flooded and dark ones go down.

  Tell me how you assign them.
- **Areas carry on between floors in atriums and tall halls,** but **otherwise each floor's layout is its own:** what's above a room is a different room. Don't stack the same layout floor after floor.
- **Lookalike spaces** (from the maze prompt) also repeat between floors: a junction on one floor that looks just like one on another, so you can lose track of which floor you're on. `/backrooms where` names the floor.

---

## 5. Light and sound across floors
- **Light:**
  - each floor has its own light level and colour temperature: the Roof warm and bright, the Main pools the redesign's normal, the Deep nearly black except underwater lights;
  - atriums carry the top floor's light down, fading with depth.
- **Sound:**
  - if the realistic sound work exists, each floor's rooms use their own room response;
  - **atriums have the biggest, longest reverb in the poolrooms**, and you hear sounds from other floors through them, muffled by distance: a waterfall far below, a splash above, a door closing two floors up;
  - **floors are sound barriers:** through a sealed slab you hear only low thuds from above, never clear sound;
  - the Undercroft and the Deep have the pump hum and drips (from pipes, never from pools).

---

## 6. Config
Add to the poolrooms config (`config/backrooms_poolrooms.json`, or whatever it uses):
- the number of floors and each floor's height and character;
- atrium rarity and how many floors they span;
- double-height and tall hall rarity;
- each new area's rarity and the floors it can appear on;
- the share of each way between floors (stairs, ramps, slides, shafts, lifts);
- the drip-particle suppression switch (on by default).

---

## 7. Old worlds must not break
- **Poolroom cells already built keep their layout.** The new floors are only built in **columns that are entirely new**: a column (a cell's area through every floor) is either all old or all new. Never build new floors above or below old cells.
- **Seams** between old and new columns are closed with tiled walls on every floor, with no gaps and **no water at the seam.**
- **The way in and the way out** keep working for old and new areas.
- If the dimension's height has to change, do it **only** in the safe way you found in 1b, and test it on a world saved before the change.
- `/backrooms reset` builds everything fresh in the new style.
- Existing block and item IDs keep working.

---

## 8. Tests

- **No leaks** (Section 2f's checker): over many seeds, on **every floor**, every area type, every atrium, every waterfall and plunge shaft, and the edges between cells and between old and new columns:
  - no water over air or non-full blocks except the allowed ones;
  - no water next to air sideways except designed surfaces;
  - no unexpected flowing water;
  - nothing that would drip;
  - nothing changes after 200 ticks of simulation;
  - **no water at all on any ceiling's underside, or in any room that isn't meant to have it.**
- **Drip particles:** in a client test, stand under several pools on the floor below and check no dripping-water particles spawn on the ceiling, apart from the marked drip spots.
- **Reachability:**
  - from the way in, every floor can be reached;
  - every one-way route down has a way back up on the floor it lands on;
  - the way out can be reached from every floor.
- **Atriums:**
  - each floor builds its part of an atrium in the same place, so galleries line up through the floors;
  - parapets are along every gallery edge;
  - no water within 2 blocks of a drop except waterfalls.
- **Floors:**
  - each floor's ceiling height and light level are in its range;
  - pools sink into slabs that are deep enough;
  - rooms below deep pools have lower ceilings or aren't there.
- **New areas:** each appears at about its rate, on its floors, with its main features, and can be walked or swum through.
- **Walking the ways between floors:** each kind of connection can be used without getting stuck, both directions for two-way ones.
- **Old worlds:** old columns are unchanged, seams are closed and dry, and nothing new is built above or below an old cell.
- **Speed:** building a floor's cell stays about as fast as building a cell now, and only floors near the player are built.
- **Screenshots** in `samples/poolrooms_floors/`, and show me:
  - each floor;
  - looking down an atrium from its top gallery, and up from its bottom;
  - a waterfall between floors;
  - each new area;
  - a side cut-away of a pool and the room under it.

---

## 9. README
- Rewrite the poolrooms section's structure part: the floors (by name), atriums, tall halls, the ways between floors, and the new areas.
- Mark the very rare ones only as "rare places".
- Add the update to the changelog in the mod's usual style, in the version I tell you.

---

## 10. Order of work
1. **Plan:**
   - read the code;
   - check for leaks and drips in the current poolrooms and tell me what you find;
   - show me the floor stack, the cross-sections, the water rules, the area list by floor and your plan.

   **Ask questions. Wait.**
2. **Water containment first:**
   - sealed basins, slabs and edges;
   - still water with no fluid ticks;
   - cell edges;
   - the drip mixin;
   - the leak checker and its tests, on the current poolrooms, fixing any leaks found.
3. **The floor stack:**
   - vertical space and the dimension height question;
   - floors built near the player;
   - each floor's character, light and ceiling heights;
   - old-world columns and seams.
4. **The ways between floors:** stairs, spiral stairs, ramps, ladders, escalators, plunge shafts, slides, drops and lifts, with reachability tests.
5. **Atriums and tall halls:**
   - planned across the whole stack;
   - galleries, bridges and skylights;
   - the custom waterfall block;
   - glass floors and windows.
6. **The new areas,** group by group (4a, then 4b, then 4c), with screenshots.
7. **Light and sound** across floors and through atriums.
8. **Config,** the README, screenshots and the changelog.

After each step: build, run every test (**the leak checker always**), and tell me what you did and anything you changed from this prompt and why. Don't commit or push unless I ask.
