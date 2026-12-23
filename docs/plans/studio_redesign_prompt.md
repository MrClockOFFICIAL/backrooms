# Prompt: Redesign the Abandoned Studio

You're working on **linusisthebestfr's backrooms mod** (repo `MrClockOFFICIAL/backrooms`, package `net.lal.backrooms`, Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.166.2+26.3, Java 25). This prompt is a **full redesign of the Abandoned Studio**: its layout, its rooms, its look and its objects. It should become a **maze you get lost in**, built from rooms that look like my five reference images.

**My five reference images are the source of truth** for how the Studio looks. I'll put them in `references/studio/` as `01_carpet_room`, `02_antenna_hall`, `03_speaker_room`, `04_long_hall` and `05_vhs_speakers`. If they aren't there when you start, ask me for them. The repo already has a few Studio photos in `references/level0/` (21, 23, 24, 25); use those as well.

**My priorities, in order:**
1. It looks like the images.
2. It's a maze, and you get lost in it.
3. It feels empty, quiet and wrong.
4. It runs well.
5. Everything the Studio already does keeps working.

**Before you write any code:**
1. Read this prompt in full.
2. Read the Studio code and assets:
   - `studio/Studio.java`, `studio/StudioBuilder.java` (683 lines) and `studio/StudioBlocks.java`;
   - `tools/make_studio.py`, `tools/stories_studio.py` and `tools/acoustics/make_studio_hum.py`;
   - the studio sounds in `LevelSounds` and `assets/backrooms/sounds/studio/`;
   - `cassette/Broadcasts` (the mixing desk);
   - the Studio stair and deep pit in `BackroomsGenerator`;
   - `Locator`, `BackroomsDims` and `StudioClientTest`;
   - the Studio, Hollow Suburb and Red Street sections of `README.md`.
3. **Check the layers.** The README says the Studio is stacked under Level 0 in the same dimension, but `Studio.KEY` is still a dimension of its own (`backrooms:studio`). Tell me which is true now, and design for that.
4. Write **your own analysis of each image:** shapes, materials, colours, light, objects and mood. Then a short list of what they all share.
5. Show me a plan that covers:
   - the new layout, with ASCII maps or images of a few example areas;
   - each room type, with its sizes and what's in it;
   - the new blocks and models;
   - how old worlds stay safe;
   - the order you'll build in.
6. **Ask me anything you're unsure about.**

Then **wait for my go-ahead.** After each stage the game must build and every test must pass.

---

## 0. The images

These are my reading. Write your own as well, and tell me where you see something different.

### 01: the small carpet room
- **Shape and materials:** a small, bare room, about 8 by 10 blocks and 4 tall:
  - flat, slightly grey-white walls with no baseboard;
  - **dark speckled charcoal carpet**;
  - **a white drop ceiling with two tiles missing**, which leave **pure black voids**.
- **Objects:** one **light switch** on the back wall and a **framed poster of a smiling sun with a face**, yellow and blue. Nothing else.
- **Light:** soft, flat and grey, coming from nowhere in particular.
- **The figure:** a person stands near the wall holding a sheet of paper, very still. It looks pasted into the room.
- **Mood:** an office room nobody uses, waiting.

### 02: the antenna partition hall
- **Shape:** a wide hall with a **warm wooden floor**, split up by **white half-height partition walls with wooden caps**, about 2.5 blocks tall.
- **Objects:**
  - **old TV antennas** (Yagi-style rods on poles) stick out over the partitions at odd angles;
  - **diamond-shaped placards** hang from the ceiling on strings;
  - a black amplifier or speaker stack stands against a pillar.
- **Light and windows:**
  - at the back, a row of **windows glowing deep red**;
  - on the right, **tall bright windows with white frames**, showing light but no view;
  - the ceiling is dark, as if the lights are off and the only light comes through the windows.
- **Mood:** something was being set up here, and everyone left.

### 03: the bright speaker room
- **Shape and materials:** a tall, bright room:
  - white walls with a **baseboard and a rail**;
  - a **glossy honey-coloured wood floor**;
  - a **grey drop ceiling with panel lights** and **a big industrial five-blade ceiling fan**.
- **Speakers:** stacked on a pole, standing as tall black columns, and on low stands. **Black cables snake across the floor** between them.
- **Along the back wall:**
  - a **grey metal double cabinet**;
  - a **whiteboard on a stand**;
  - **folding chairs** leaning against the wall;
  - a **recessed lit niche** like a window into a small bright space;
  - **two vents** up high, and **conduit pipes** running along the wall.
- **The right side:** one long **mirror wall**, with the bottom of it stained, dark and damaged, so the reflection is wrong.
- **Mood:** a rehearsal room the moment after everyone left.

### 04: the long dark hall
- **Shape:** a **very long, dim hall**: the wood floor, **a mirror wall down the left**, **several ceiling fans** in a row and small square lights far apart.
- **Objects:**
  - **steel shelving racks with X-bracing** on the right;
  - speakers and cabinets along the walls;
  - a **mixing console** in the near left;
  - white pillars, cables on the floor.
- **The far end:** a **dark opening** where the light stops.
- **Mood:** the far end is too far.

### 05: the VHS speaker room
- **Shape and light:** a **washed-out white room** with a pale wood floor, in a **grainy, low-resolution, VHS look**. Tall black **speakers on stands stand in a loose ring**, with cables between them.
- **The figure:** someone in black **crouches or crawls** among the speakers.
- **Mood:** found footage. You shouldn't be watching this.

### What they share
- **White or grey walls,** and **wood floors** everywhere except the carpet rooms.
- **Drop ceilings** with panel lights; dark where the lights are off.
- **Black speakers and black cables** as the main objects.
- **Mirrors.**
- **Windows that show light but no outside.**
- Lots of **empty floor**.
- **Light that's either flat and bright or almost gone.**
- **Abandoned, not destroyed:** everything is where someone left it.
- **A person who shouldn't be there,** in two of the five.

---

## 1. Keep what works

**These stay and keep working:**
- the way in (the deep pit and the stairwells from Level 0) and the stairs between layers;
- the stage doors with EXIT and their stair up;
- the rare doors onto **the Hollow Suburb** and **the Red Street**, exactly as they are, at the same rarity, with the same places behind them;
- the one-way iron door from the Basement;
- the ten papers in cabinets;
- **the mixing desk** that plays tapes through the room's speakers;
- the speaker hum;
- feedback when you run past speakers;
- the existing Studio sounds;
- the slow sanity drain;
- **the Lodger** in the drop ceilings;
- `/backrooms go studio`, `/backrooms locate` and the `Locator` entries.

**Existing features to keep and restyle to fit the new rooms:**
- stages;
- sunken wells;
- mezzanines;
- wall niches;
- the wrecked mirror;
- the shelving towers.

---

## 2. The layout: a maze

The current Studio is one big room per 32-block cell, joined by straight white corridors that always run east and west, so you can't get lost. **Replace it with a maze.** It follows the same ideas as my poolrooms maze prompt:

- **Plan a network of spaces with narrow connections,** not one room per cell:
  - **Spaces:** rooms of every type in Section 3, plus corridors, back corridors and small service rooms.
  - **Connections:** doors, short passages, doglegs, vestibules and the odd stair up or down.
- **Few exits:**
  - most rooms have **1 to 3**;
  - big halls have up to 4;
  - a few **lookalike junction rooms** have 4 to 6 identical doors.
- **Corridors:** long, turning, branching, some with doors along them that open onto closets or nothing.
- **Dead ends:** about **20 to 30%** of corridors end at a wall, a locked door, a fire door that won't open, or a small room with one thing in it.
- **Loops:** about **10 to 20%** extra connections, so you come back to a room from another side and don't recognise it.
- **Short sightlines:**
  - Doors don't line up. Most passages turn or have a vestibule.
  - Apart from the long halls (3d), you can rarely see further than about 24 blocks.
  - **The long halls are the one place you can see far,** and what you see is a dark opening at the end.
- **Lookalike rooms:** carpet rooms and white corridors repeat nearly identically, so you can't tell if you've been somewhere before. The rare objects in Section 4 are the landmarks.
- **Height:** some rooms are reached by a few steps up or down. Mezzanines look down into rooms you can't reach from there. A stage may hide a door behind it.
- **Fair:**
  - every room can be reached;
  - nothing traps you;
  - stage doors and the stairs to other layers can always be found;
  - one-way routes (a door that locks behind you, a drop off a stage) always lead somewhere you can keep going from.
- **Let the layout break the cell grid.** Rooms can span cells, or be smaller than one. Keep the per-cell build so it stays fast, and the layout stays deterministic from the seed.
- **Config** (`config/backrooms_studio.json`, created if missing):
  - exits per room;
  - the dead-end share;
  - the loop share;
  - sightline length;
  - how common each room type is.

---

## 3. The rooms

Each type matches its image. Sizes are guides; tell me if they need to change.

### 3a. Carpet rooms (image 01): common
- **Size:** small rooms, about 6 to 12 across and 4 to 5 tall.
- **Materials:**
  - flat grey-white walls, no baseboard;
  - **dark speckled carpet** (a new block);
  - a **white drop ceiling** with square panel tiles.
- **Missing tiles:** **1 to 3 tiles are missing**, showing **pure black**. Looking up into the gap shows nothing at all, a void with no light. The Lodger can use these gaps.
- **Objects:**
  - one **light switch** on a wall, which can be used (4f);
  - sometimes a **framed poster**: the smiling sun, a faded motivational poster, or a blank frame;
  - otherwise **almost empty.** Sometimes a chair, a box or a single paper on the floor.
- **Use:** these are the maze's filler: offices and side rooms along corridors, in clusters, all alike.

### 3b. Antenna partition halls (image 02): uncommon
- **Size:** wide halls, about 20 to 32 across and 7 to 9 tall, with the warm wood floor.
- **Partitions:** **half-height white partition walls with wooden caps**, about 2.5 tall, split the hall into a little maze of bays and aisles you can see over but not walk through.
- **Antennas:** **old TV antennas** (a new 3D model: a pole with Yagi rods) stick up from the partitions at odd angles.
- **Hanging placards:** **diamond-shaped placards** hang from the ceiling on strings (a new model, slowly turning).
- **Windows:**
  - **red windows** on one wall: glass panes glowing deep red, light coming through, nothing visible beyond;
  - **tall bright windows** with white frames on another wall, glowing white with no view.

  The windows are the main light. The ceiling lights are off.
- **Objects:** an amplifier or speaker stack against a pillar, cables.
- **Feel:** bright at the windows, dark in the middle.

### 3c. Bright speaker rooms (image 03): common
- **Size:** tall rooms, about 14 to 22 across and 8 to 10 tall. This is the current room, made to match the image better.
- **Materials:**
  - white walls with the baseboard and rail;
  - the **glossy honey wood floor**;
  - a **grey drop ceiling with panel lights**;
  - **a big industrial five-blade fan**, a new, larger model that turns slowly.
- **Speakers:** stacked on poles, **tall black columns** (a new model), and on low stands, all joined by **black cables on the floor** (4b).
- **Along a wall:**
  - the **grey metal double cabinet** (it keeps its papers);
  - a **whiteboard on a stand**;
  - **folding chairs** leaning on the wall;
  - a **lit recessed niche** in the wall.
- **Up high:** **vents** and **conduit pipes** running along the wall.
- **Mirror wall:** often one long **mirror wall**, its lower part stained and damaged (4c).

### 3d. Long dark halls (image 04): uncommon
- **Size:** **very long halls**, about 48 to 96 long, 10 to 14 wide and 6 to 7 tall, **dim**.
- **Ceiling:** small square lights far apart, some off, and **several ceiling fans in a row**.
- **Walls:** a **mirror wall** down one side; white pillars on the other.
- **Objects:**
  - **steel shelving racks with X-bracing** (a new model; the shelving towers restyled to match);
  - speakers and cabinets along the walls;
  - a **mixing console** near one end (the existing desk, remodelled to match);
  - cables.
- **The far end:** a **dark opening.** Light stops at the end of the hall, and the last stretch is in near-darkness. It leads on into the maze, through a corridor or room that's unlit for its first few blocks.
- **Feel:** these are the one place in the Studio with long sightlines. The point is that **the end is too far and too dark.**

### 3e. VHS speaker rooms (image 05): rare
- **Size:** medium rooms, about 14 to 18 across.
- **Materials:** **washed-out white walls** and a **pale wood floor**.
- **Speakers:** **tall black speakers on stands, standing in a loose ring** in the middle, with cables between them.
- **The VHS look:** when a player enters, the screen takes on a **gentle grainy, low-resolution, slightly washed-out tape look**: a soft noise overlay, colour bleed and a faint tracking line now and then. It fades in over a second or two, stays while they're inside, and fades out when they leave.
  - Make it a client post-effect, kept **subtle**.
  - Add an option to turn it off for accessibility (`vhs_effect` in the config).
- **The speakers:** make a very low hiss, and sometimes play a single quiet thump.
- **Feel:** these are the rooms where the figure in black sometimes appears (Section 5).

### 3f. White corridors and back corridors
- **Corridors:** plain white, 3 wide and 4 tall, with the baseboard and rail, drop ceiling, panel lights and closed doors along them. They're longer and turn more than now.
- **Back corridors:** narrower, greyer, with exposed conduit, a fire extinguisher, a breaker box, and the stage doors and the rare Suburb and Street doors at their ends, **as now**.

### 3g. Small rooms in the maze (new, all common)
- **Storage closets:** shelving with boxes, cables coiled on hooks, a speaker with its grille off.
- **Control rooms:** a small dark room with a mixing desk facing a **window into a bright room** next door that you can't reach from here.
- **Vocal booths:** tiny padded rooms, a mic on a stand, a pop filter, headphones on a hook. Dead quiet inside.
- **Green rooms:** a sofa, a mirror with bulbs round it (some out), a clothes rail, an empty water bottle.
- **Equipment cages:** a room behind a mesh fence with flight cases stacked inside, and a padlock.
- **Stair rooms:** a short flight up to a mezzanine, or down to a sunken well.

### 3h. Mixing them
- Areas lean towards one room type but blend, with carpet rooms and corridors running through everything.
- **Rarity, roughly:**
  - carpet rooms and bright speaker rooms are common;
  - long halls and antenna halls are uncommon;
  - VHS rooms are rare.

  Put it all in the config.

---

## 4. The look and the objects

### 4a. New blocks and textures
Make them with `tools/make_studio.py` like the existing ones, matching the images:
- **the dark speckled carpet**;
- the flat grey-white wall (no baseboard);
- the white drop-ceiling tile, and **a missing-tile block** that shows pure black and lets no light through;
- warmer and paler variants of the wood floor;
- the half-height partition with a wooden cap;
- **red glowing window glass;**
- bright white window glass;
- a window frame;
- a recessed niche with a glowing back;
- vents and conduit.
- **Improve the existing textures** so walls, floors and ceilings match the photos more closely: the honey floor's gloss and grain, the ceiling's tile pattern, the wall's slightly uneven white.

### 4b. 3D-modelled objects
**What the models need:**
- proper cuboid shapes and their own textures;
- facing in four directions;
- fitted hitboxes;
- indestructible in the world, like the Studio's other blocks, and in the creative tab.

**Wall objects** only go on walls that stay walls, and **floor objects** only on floor. Nothing blocks a path or door.

| Object | Model |
|---|---|
| **Speakers** | Floor speaker (existing, remodelled to match); **tall column speaker**; **speaker on a pole stand**; stacked speakers; small monitor speaker; speaker with its grille off |
| **Cables** | Thin flat cable pieces that lie on the floor in curves and straights, joining speakers. Placed as a connected path from speaker to speaker, so they snake like in images 03 and 04. No collision, walk over them |
| **Fans** | **Big industrial five-blade fan** (turning slowly); the normal ceiling fan (existing, remodelled) |
| **Furniture** | Grey metal double cabinet (existing, remodelled); **whiteboard on a stand** (sometimes with faint writing: a set list, numbers, a circled word); **folding chair**, standing or leaning; folded chairs stacked; a sofa; a clothes rail |
| **Shelving** | **Steel shelving with X-bracing**, empty or with flight cases and boxes |
| **The mixing console** | The existing desk, remodelled to look like the one in image 04, with faders and knobs. Keeps playing tapes |
| **Antennas** | **Old TV antenna** on a pole, Yagi rods, at angles |
| **Placards** | **Diamond-shaped hanging placard** on a string, turning slowly |
| **Wall objects** | **Light switch** (single and double); **power outlets** (single, double, and floor-level boxes, some with a plug still in and a cable running off to a speaker); a **thermostat**; a **phone jack**; **XLR wall plates** (the round mic sockets studios have); a **fire alarm pull station**; a **smoke detector** on the ceiling; an **intercom panel**; a **"RECORDING" / "ON AIR" light** over a door (usually off; very rarely, lit red with nobody inside); **framed posters** (the smiling sun, an old gig flyer, a motivational poster, a blank frame); **gold and platinum records** in frames; a **corkboard** with old flyers and a booking sheet; a **door number plate**; an **exit sign**; vent grille; conduit with a junction box; fire extinguisher; breaker box; a clock; acoustic foam panels; a **wall-mounted TV**, dark |
| **Small things** | Mic on a stand; headphones on a hook; a pop filter; flight cases; an amplifier with glowing dials; a coiled cable on a hook; an empty water bottle; a single paper on the floor |

**Wall decor everywhere.** Walls should not be bare except in the carpet rooms, where the emptiness is the point. Every room and corridor gets a sensible scatter of the wall objects above, at the heights real ones sit at: outlets near the floor every few blocks along a wall, a light switch by every door, a thermostat and a fire alarm by some doors, XLR plates near where speakers and the desk sit, posters and records at eye height, the smoke detector and the ON AIR light up high. Carpet rooms get just a switch and an outlet or two, and sometimes the poster. Put the density in the config.

**The smiling sun poster** is a landmark. It's **rare**, so seeing it twice means something: either you've been here, or there's more than one.

### 4c. Mirrors
- **Mirror walls** show a reflection, using the mirror approach the Studio already uses. If it can't really reflect, use a convincing dark glossy surface with a faint, blurry reflection. Tell me which you can do.
- **The damaged mirror** (image 03): the lower part is stained and darkened, so the reflection breaks up there.
- **Very rare, in a mirror wall:** the reflection shows a figure standing in the room behind you. When you turn round, there's nobody.

### 4d. Light
**Two moods:**
- **Bright:** the speaker rooms and corridors. Flat, white, even, from the panel lights.
- **Dark:**
  - the long halls: dim, lights far apart, some off;
  - the antenna halls: only the windows lit;
  - control rooms: lit only by the window into the next room.

The missing ceiling tiles are pure black. **Light should never come from them.**

### 4e. Windows that show nothing
- **Red and white windows** glow, and give real light into the room, but show **nothing behind them**: a flat bright colour, as if pressed against fog.
- **Control-room windows** are the only ones you can see through, into the next room.

### 4f. Light switches work
- Using a **light switch** turns off the room's lights, or turns them on. It's a real room-lighting change, using the same approach the mod uses for its lights.
- **Very rarely,** flicking the switch in a carpet room does something else:
  - nothing at all;
  - the lights in the **next** room go off instead;
  - or the lights come back on by themselves a few seconds later.

### 4g. Cassettes, including my own music
The Studio is where cassettes turn up. Use the mod's existing cassette system (`cassette/Cassettes`, the `Tape` record, `songTape` and `tapeOnly`, and `Broadcasts` for the mixing desk); don't make a second one.

- **Where they're found:** in cabinets, on mixing desks, on shelving racks, on the floor of control rooms and vocal booths, and in flight cases. A few per area, rarer in carpet rooms. Picking one up gives a cassette item that plays in a Walkman, a boombox or through any mixing desk.
- **The mod's own songs:** the shipped tapes keep turning up here as now.
- **My own music, from a local folder:** add a folder, `config/backrooms_studio_tapes/`, where I can drop audio files (mp3, ogg, wav, m4a). For each file:
  - convert it to ogg if it isn't already, as the mod's other tape tools do;
  - read the title and artist from the file's tags, or from the filename (`Artist - Title.mp3`);
  - add it to the pool of tapes the Studio can place, with its real length.

  They appear as found cassettes, labelled with their title and artist, and play through the desks, Walkman and boombox like any other tape. Add `/backrooms tapes reload` to pick up new files without restarting, and `/backrooms tapes list` to show them.
- **Rarity:** my tapes share the tape pool with the shipped songs, at a weight I can set in the config (`studio.local_tape_weight`).
- **Multiplayer:** the server streams the audio to players who don't have the file, the way the cassette system already sends burned tapes, so friends on my server hear them too.
- **Never commit or ship these files.** Add `config/backrooms_studio_tapes/` to `.gitignore`. Don't copy any audio I give you into `src/`, `assets/` or anywhere in the repo, and don't put it in the jar. If I hand you a file during the session, put it in my local run folder's `config/backrooms_studio_tapes/` only. Most of what I'll add isn't mine to publish (some of it is unreleased), so the public mod must only ever ship its own songs.
- **First file:** I'll give you `Kanye West - Guilt Trip V4 (Yeezus).mp3`. Put it in the local folder and check it turns up as a cassette in the Studio and plays through a mixing desk.

---

## 5. The figures (atmosphere only)

Both people in my images become **rare sightings, not real entities.** They don't hurt, chase or follow you, and they vanish. **This is the same idea as the Basement's figure at the end of the long hall.** Reuse whatever that uses.

- **The still figure with a paper** (image 01):
  - **Where:** a person in plain dark clothes, standing still beside a wall in a **carpet room**, holding a sheet of paper and looking at it, **side-on to the player**.
  - **How:** a simple model or flat billboard, very still, slightly too sharp and too lit for the room, as if pasted in.
  - **It's gone if** the player:
    - looks away and back;
    - walks within about 6 blocks;
    - or leaves the room and comes back.

    Where it stood, sometimes, there's a **paper on the floor**: one of the Studio's ten papers, or a blank sheet.
  - **How often:** **very rare.** About 1 carpet room in 300, never more than once per player per real hour.
- **The figure in black among the speakers** (image 05):
  - **Where:** only in a **VHS speaker room**, while the VHS effect is on. A figure in black **crouches or crawls slowly** between the speakers, in a slow, wrong way.
  - **It's gone if** the player looks straight at it for more than a moment, or walks into the ring. The VHS effect gives one sharp **tracking glitch** as it goes.
  - **How often:** **rare.** About 1 VHS room visit in 8.
- **Sound:** neither makes any sound, except that **the speakers' hiss drops out completely** while the figure in black is there.
- **No sanity damage beyond a small bump.** Treat a sighting as a scare: a small sanity drop, like other scares in the mod.
- **Config:** a switch for each figure, and its odds.

---

## 6. Sound

Use the existing Studio sounds and the realistic sound work (room responses), if it exists:
- **carpet rooms:** dead and close, almost no echo;
- **bright speaker rooms:** a bright, hard echo off the walls and the wood floor; **the speaker hum** (existing) and **feedback when running past** (existing);
- **long halls:** a long echo down the hall; footsteps that seem to come back from the far end slightly late; fans turning;
- **antenna halls:** the placards' strings creaking, a faint hum from the red windows;
- **VHS rooms:** a low tape hiss from the speakers, which stops when the figure is there;
- **vocal booths:** near-silence, your own breathing;
- **control rooms:** the faint sound of the room through the glass;
- **light switches:** a sharp click, with the panel lights' hum stopping and starting.

The existing studio ambience, kick, tone, click, song, count and feedback sounds stay, placed in the room types where they fit.

---

## 7. Old worlds must not break

- Studio cells already built keep their layout. Only new ground uses the new design. Mark the version per cell, as Level 0 and the poolrooms do.
- **Seams** between old and new are closed with a white wall and a door, so there are no holes.
- **The stage doors, the stairwells down from Level 0, the deep pit landing and the Suburb and Street doors** in old cells keep working. Existing landmarks (`Landmarks`, `Locator`) still find them.
- Existing block and item IDs keep working. Old blocks can be remodelled, but keep their IDs.
- No player in an old cell is harmed when the new version loads.
- `/backrooms reset` builds everything fresh in the new style.

---

## 8. Tests

Extend `StudioClientTest` and add new tests as needed:
- **Reachability:** over many seeds, every room can be reached from the way in. Stage doors and stairs can be reached. One-way routes lead on.
- **Maze shape:** the averages are close to the config:
  - exits per room;
  - the dead-end share;
  - the loop share.

  Sightlines outside the long halls stay under the limit.
- **Room types:** each appears at about its configured rate, has its main features (the carpet and missing tiles; the partitions, antennas and windows; the speakers and cables; the long hall with its dark end; the speaker ring) and can be walked through.
- **Objects:** wall objects have walls behind them, floor objects have floor under them, and nothing blocks a path. Cables form connected paths between speakers. Hitboxes match the models.
- **Missing tiles:** let no light through and look black.
- **Light switches:** turn a room's lights off and on.
- **Wall decor:** outlets sit near the floor, switches by doors, nothing floats, and density matches the config.
- **Local tapes:** a file in `config/backrooms_studio_tapes/` is converted, appears as a found cassette with the right title, artist and length, plays through a desk, a Walkman and a boombox, and reaches a second player who doesn't have the file. `tapes reload` and `tapes list` work. **Nothing from that folder is in git or in the built jar**: check the jar's contents in the test.
- **The VHS effect:** fades in and out on entering and leaving, and is off when the config says so.
- **Figures:**
  - each appears only in its room type, at about its rate;
  - each vanishes on the right triggers;
  - neither does damage;
  - the speaker hiss drops while the figure in black is there.
- **Everything kept still works:**
  - the mixing desk plays tapes;
  - feedback; the papers in cabinets; the Lodger in the ceilings;
  - the stage doors, the Suburb and Street doors at their old rarity;
  - the iron door from the Basement; `/backrooms go studio` and `locate`.
- **Old worlds:** old cells are unchanged, and seams are closed.
- **Speed:** a cell builds about as fast as now.
- **Screenshots:** take screenshots of each room type from a similar angle to its reference image, and put each next to its image in `samples/studio/`. Show me them, and tell me what doesn't match yet.

---

## 9. README

- Rewrite the Abandoned Studio section to describe:
  - the maze;
  - the room types (carpet rooms, antenna halls, speaker rooms, long halls and the rare tape rooms);
  - the new objects;
  - the light switches;
  - that cassettes turn up there, and how to add your own music to `config/backrooms_studio_tapes/` in your own game (say it's for your own copy only);
  - and that "you are not always alone".

  Don't explain the figures.
- Keep the Hollow Suburb and Red Street sections as they are.
- Add the update to the changelog in the mod's usual style, in the version I tell you.

---

## 10. Order of work

1. **Plan:**
   - read the code and check the layer question;
   - write your analysis of the images;
   - show me example maps, the block and model list, and your plan.

   **Ask me questions. Wait.**
2. **New blocks and textures,** and better existing textures. Show me a test room of each kind with no objects yet.
3. **The maze layout:**
   - the space network, exits, dead ends and loops;
   - doors and sightlines;
   - corridors and back corridors with the stage doors and the Suburb and Street doors kept;
   - seams for old worlds;
   - the config;
   - the reachability and maze-shape tests.
4. **The room types,** one at a time:
   - carpet rooms;
   - bright speaker rooms;
   - long halls;
   - antenna halls;
   - VHS rooms;
   - the small rooms.

   Screenshot each next to its image.
5. **The objects and models,** the wall decor, cables, mirrors, windows and the working light switches.
6. **Cassettes:** placement in the Studio, then the local tapes folder, with my first file.
7. **The VHS effect.**
8. **The two figures.**
9. **Sound** for each room type.
10. **The README,** the screenshots and the changelog.

After each step: build, run every test, and tell me what you did and anything you changed from this prompt and why. Don't commit or push unless I ask.
