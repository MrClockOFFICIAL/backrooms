# Changelog

## Unreleased (21 Dec): poolrooms vaults (first pass) and Momo's phone (needs the Mobile Networks mod; optional)

### Fixed (23 Dec): the game froze on the way into the backrooms (Beta 1.2)
- **`/backrooms` and every `/backrooms go ...` no longer stop the game.** The ground there is loaded in the background first and you go on playing until it is ready (half a second to four seconds in tests); before, the whole game stood still while it loaded, one chunk after another (1.3 to 9.5 seconds in tests, more with a high render distance).
- The same for flickering walls and slipping through sand, and for ground built ahead of you as you walk, in every level.
- **The backrooms levels load only as far as their fog lets you see** (13 chunks in Level 0, 29 in the Dreamworld), whatever your render distance. At 32 the game was making over four thousand chunks round you in Level 0, each 1,024 blocks tall.
- Studio ground is built with about a sixth of the work for its air colour.
- New test `SpeedClientTest`: fails if a command holds the game for more than a second.

### Fixed (23 Dec): changing a tape quickly (Beta 1.2)
- Changing the tape in a Walkman, an intercom panel or a Studio desk within half a second left the old one playing for everybody. The new one is heard now.

### Added (23 Dec): great pool halls (Beta 1.2)
- **About a quarter of the poolrooms' new ground is large pool halls.** Some fill a whole 128 x 128 area, others are halls 39 to 59 blocks wide inside the maze.
- Most are open pillar halls. The rest are in the style of the older poolrooms: round pillars in shallow water, dark blue halls with walkways over deep pools, and cream arcades of round arches.
- Four in five have high ceilings; the rest are low and dim.
- Cream pool tile comes in the round-arch blocks.
- `config/backrooms_poolrooms.json`: `greatHalls` (new), `openHalls` 0.60 (was 0.04). The file's version is 4, so an older file is written again with the new numbers. Poolrooms anybody has already been near stay as they are.

### Changed (23 Dec): fewer halls, more pools in the poolrooms (Beta 1.2)
- **Halls take up about 30% of new ground, not 62%.** More pool halls, flooded rooms, stepped basins and domed baths, about six times as many big halls, and small deep pools in the gaps.
- More of the halls that are left have water in them. Dry side rooms are about half as common.
- `config/backrooms_poolrooms.json`: `hallways`, `wetHallways`. The file's version is 3, so an older file is written again with the new numbers. Poolrooms anybody has already been near stay as they are.
- Two of the one-of-a-kind areas could not be got through: the flooded stair was sealed at both ends under the water, and the overflow channel could get a doorway behind its weir. (New ground only.)
- A room that can only be entered in some places (a stairwell's ends) is no longer given a doorway into a wall when there is another way.

### Added (23 Dec): more of the Studio, and a song (Beta 1.2)
- **Fourteen new kinds of room in the Studio**, on new ground only: drum rooms, piano rooms, echo chambers, tape archives, equipment stores and repair workshops; orchestra halls, television sets and small theatres (rare); and five strange rooms, one of them in about one 128 x 128 region in 20: a room full of air conditioners, a control room that looks into a copy of itself, a room of clocks, a great empty room with one microphone, and rows of chairs before a television.
- **82 new objects**, among them 20 posters and about 30 other things for walls (record sleeves, photographs, signs, guitars, diffusers, patch bays, neon notes, rugs, fans, air conditioners), in rooms and in corridors. One poster is much rarer than the rest (`oval_poster`, 1 in 300).
- Tape shelves in the archives can be searched.
- ***Do You Like Air Conditioning*:** about once in five hours of somebody being in the Studio, every loudspeaker plays it, once (2:46). While it plays, twelve Still Lifes come out of the rooms around you, open doors and hunt you. When it ends they stand still, and are gone once nobody looks. `song_hours`, `song_still_lifes`, `song_speed` and `song_damage` in `config/backrooms_studio.json`; `/backrooms studio_song` (operators) starts and stops it. Not on Peaceful, and nobody in Creative is hunted.
- `/backrooms locate studio` and `go studio` know `orchestra_hall`, `television_set`, `theatre` and `strange_room`.
- `config/backrooms_studio.json`: `working_rooms`, `big_halls`, `strange_rooms`.
- For development: `-PprivatePosters=<folder>` puts your own `own.png` (128 x 192) on the rarest poster in a private build.

### Fixed (23 Dec): your own tapes in the creative inventory (Beta 1.2)
- **Music in `config/backrooms_studio_tapes/` now shows in the Backrooms creative tab**, one cassette for each file. It could be found in the Studio, but was never in the tab. After `/backrooms tapes reload` the tab is up to date. (In your own worlds; a server's tapes are not listed.)

### Fixed (23 Dec): Studio doors (Beta 1.2)
- **The Studio's white doors had their knob on the hinge side.** It is now on the other edge, as on any door.
- The red fire door's writing was backwards on one side.
- For development: `-PprivateTapes=<folder>` builds a private jar with your own music in it for the Studio's cassettes. Ordinary builds have none.
- New test `DoorsClientTest` (which side the knob is on, and pictures of every swinging door from both sides).

### Changed (22 Dec): Level 0's upper floors go on for ever (Beta 1.2)
- **Upper floors no longer stop at the edge of the section you climbed up in.** They are built as you walk, like the main floor, with doorways from each stretch to the next. Upper floors in worlds you already have open up as well.
- **Staircases down on the upper floors:** about 1 new stretch in 4 has one, and about 1 in 7 has one up (`upperStairsDown` 0.25 and `upperStairsUp` 0.15 in `config/backrooms_level0.json`). Still six floors at most.
- A crawlspace that runs through an upper floor is walled round and left whole. Before, a third or higher floor could be built straight through one.
- New test `Level0UpperClientTest`.

### Added (22 Dec): Still Lifes (Beta 1.2)
- **Still Lifes:** people made from Minecraft skins, in Level 0 (1 section in 150) and the Abandoned Studio (1 room in 40; tape rooms 1 in 80, carpet rooms 1 in 100). Clothes stay exactly as drawn; skin becomes smooth putty and the body is wrong in two to four ways, different for every one.
- Four kinds that behave differently: some never move while watched, some follow at a distance and never attack, some copy, and a few run at you (three hits kill without armour). Hitting one leaves a scar that stays. They freeze where they stand when beaten, and are gone once nobody looks.
- They have no voice and no breath: only cloth, shoes, zips and wet clay (9 sounds, 5 takes each). Being near one makes the level's sound duller.
- 25 skins come with the mod: 21 invented people made by `tools/make_still_life_skins.py`, and four by the author.
- **Your own skins:** `config/backrooms_still_life_skins/`; players get them from the server. Never part of the mod.
- **Still Life's Clothes:** what one wore, wearable on the chest slot. Looks only, no armour.
- Impostors: with other players online, about 1 in 20 is made from one of them (alone, 1 in 100 from you). `impostors` turns it off.
- `/stilllife spawn|preview|sheet|list|reload` (operators), a spawn egg, `config/backrooms_still_life.json`.
- Momo's phone: when she texts as a friend and a Still Life with that friend's face is near you, she says so.

### Added (22 Dec): the poolrooms are a maze (Beta 1.2)
- New ground in the poolrooms is a maze of tiled rooms and three-wide passages: offset doorways, short views, dead ends, loops and junctions that all look alike. The big open halls are rare. Pools already explored keep their layout, and the two join by doorways.
- Tight places: low passages, flooded culverts you have to swim, underwater passages with air pockets, catwalks behind the walls, stairs up and over, a drop you can't climb back up, doors that open from one side, closets, shower rooms, locker rooms, cubicles, stairwells and pump rooms.
- 20 one-of-a-kind areas, about one region in 12.
- 105 objects, on the walls, on the floors and in the water, in little scenes. Bags, shelves and bins can be searched once; radios, taps, showers, sinks, telephones and dropped phones work.
- Sound: 16 new room loops, a pump or water somewhere behind the walls, and sounds for the objects.
- `config/backrooms_poolrooms.json` has `maze` and `objects` sections. A change only affects ground nobody has been near yet.
- `/backrooms where` names the one-of-a-kind areas.

### Fixed (22 Dec): the world stopped loading while flying
- Flying over new overworld ground could freeze the game's server for good: no more ground loaded and commands such as `/backrooms go` did nothing. It happened when a new chunk with a mineshaft in it was given a flickering wall while the chunk was still being finished. The wall is now put in once the chunk is ready.

### Added (22 Dec): Momo remembers you (Beta 1.2)
- Momo keeps a hidden opinion of every player: affection, fear, respect and interest, plus grudges for big wrongs. It decides what she is to you (seven kinds) and changes slowly; the scores drift back over about 20 Minecraft days, a grudge only fades by a point a day or by making up for it. She has a favourite, and gets jealous. It changes how she acts in the world and what she writes. Works with or without the phone mod. `/momo relation <player>`, `/momo relation <player> set <score> <value>`; `relationship` in `config/backrooms-momo.json`.
- She leaves things in people's way: Almond Water, crackers, a battery, chlorine tablets, a note, a wall drawing, a photo, a tooth, a lock of hair. Some are traps, and nothing shows which. At most one per player every 30 to 60 minutes. Food, Almond Water or a flower left near her or in her den is taken when nobody looks. `/momo gift <player> [type] [real|trap|bait|poison|edge|empty]`.
- She can't stand phonk: play some near her and she walks straight at it and breaks the panel, or knocks a boombox or Walkman quiet.
- Phone: line bank 2 (over 2,500 new lines), opinions about about 200 subjects (only after the player brings one up), reading kindness, cruelty and apologies in texts.
- Phone: calls (always missed) and written-down voicemail, silences of 2 to 5 Minecraft days that end in a flood of messages, "momo is typing..." with nothing sent, and messages that come through broken. `/momo text <player> call|call_silent|flood|typing|silence <days>`.
- Phone: her messages buzz out loud where the player stands, and she hears it from 24 blocks. Sneak and use the phone for silent mode, saved for each player; a held phone still shakes.

### Changed (22 Dec): the Abandoned Studio, rebuilt (Beta 1.2)
- **A maze.** New ground is planned 128 blocks at a time: rooms of ten or so kinds joined straight to each other or by corridors, about a quarter of the branches dead ends, some links that make rings, sightlines of 24 blocks at most outside the long halls. Everything can be reached on foot. Studio cells already built are kept, with a wall and doors where new ground meets them. Building a cell takes about half the time it did.
- **Rooms:** carpet rooms, bright speaker rooms, long halls, antenna halls, very rare tape rooms (a ring of speakers), stair halls, junctions, closets, control rooms, vocal booths, green rooms and equipment cages. Stages, sunken wells and galleries are kept.
- **Look:** walls, floors, ceilings and lights redrawn, with several versions of each so that they don't repeat; carpet, partitions, coloured windows, a lit niche, vents, conduit; white air instead of Level 0's yellow.
- **Objects:** nearly 70, among them full 3D speakers, amps, a mixing desk, racks, aerials, chairs, cases, placards, whiteboards and wall fittings, and cables that join up between speakers. Mirrors, control room windows, ON AIR lights, locked doors.

### Added (22 Dec): the Abandoned Studio (Beta 1.2)
- Light switches work: a room's lamps go off or on together, with all of its switches. In a carpet room one flick in 25 does something else.
- Cassettes turn up on desks, on control room and booth floors, and in cabinets, cases, boxes and racks.
- Your own music: `config/backrooms_studio_tapes/` (mp3, ogg, wav), read for title, artist and length; `/backrooms tapes reload` and `/backrooms tapes list` (operators). Never part of the mod.
- An old-tape look in the tape rooms, which fades in and out (`vhs_effect` in `config/backrooms_studio.json` turns it off).
- Two very rare sightings, and one in the mirrors. They do no harm. Each has an off switch or a rate in the config.
- Each kind of room has its own sound: 7 loops and 6 kinds of one-shots, made by `tools/acoustics/make_studio_rooms.py`.
- `config/backrooms_studio.json`.

### Fixed (22 Dec)
- A Momo who was hunting you and followed you through a clock crack vanished again almost at once; now she keeps hunting you on the other side.
- Notes to the author in her line bank, in brackets, could be sent as texts ("a message that is only a single dot"). They are not any more.

### Added
- Deep poolrooms: sculpted terraces (a big hall with a winding basin and stepped terraces), first pass.
- Deep poolrooms: the stair bevels at the springing of vaults and ring tunnels are now round arch corner blocks.
- Deep poolrooms, stage 5: partial floors under the deck (plant rooms, service tunnels, flooded undercroft, the dark deep) and over it (walkways, round terraces), joined by spiral stairs, ladders, waterfalls and slides; deep basins; the glass floor; one manhole out in every 8 x 8 regions; a rare stain. It gets darker the deeper you go. New blocks: faded tile, pool glass, pipe, slide. `/backrooms go|locate poolrooms` knows the new places.
- Fixed (22 Dec): a stalking Momo could slip away to a hiding place although she had just seen an animal; she now kills it first.
- Fixed: the mint rooms' fog tint never reached the player; open water in the split-level channels and stepped basins; dead-end doorways in the long lane and mint regions.
- Deep poolrooms, stage 4 finished: light corridors with windows in the walls, narrow pool corridors, split-level channels, the dark deep, the infinity view; and as lore areas tiled corridors, stepped basins, pillar forests, lap halls and the competition hall, the drained pool, the long lane, the children's pool, the wave pool, bathhouses and hot tub rooms. New weights in `config/backrooms_poolrooms.json`.
- Deep poolrooms, thin slabs (22 Dec): the vaults' ribs are thin upright slabs of coping (`pt_rib_x`, `pt_rib_z`), one unbroken arch down into the water, instead of a whole block thick; the terraces' steps are tile stairs with thin coping treads and a small lip (`pt_lipped_stairs`). The curved and thin tile pieces can now hold water.
- Changed (22 Dec): the dark area no longer appears on the poolrooms' main floor; its share goes to the pool halls. The dark deep below stays, and so does anything already built.
- Deep poolrooms: two thin vertical panel blocks (`pt_panel_x`, `pt_panel_z`) and an arcade of arched alcoves along the terrace halls' walls.
- Deep poolrooms: mint rooms (a very rare long corridor of pool rooms with mint-tinted fog), first pass; the pool payload now carries a fog tint.
- Deep poolrooms: vaults and arcades (barrel-vault halls in pairs with arched openings, shin-deep water), first pass.
- Momo can text players through Mobile Networks (contact `momo`, her picture, her number in her first text). Written line bank of 2,209 lines (short, odd and sharp), replies to what the player writes (places, lies, keywords, echoes), first texts after encounters or very rarely out of nowhere, texts when hurt, near death, after dying and late at night, quotes from the player's own chats with friends (private, per-player off switch `/momo phone privacy on`), rare texts as a friend. `/momo text <player> [situation] [kind]` and `/momo phone ...`. Config `phone` section in `config/backrooms-momo.json`.
- Without the phone mod nothing changes.

## Unreleased (20 Dec, later)

### Changed
- The Studio, the Basement and Water Damage are no longer separate dimensions: they are built under Level 0 in the same dimension (now 1,024 blocks tall), one below the other. You walk down real spiral stairwells (about 200 steps) or fall through pits (deep pit to the Studio, rotten patch to Water Damage) with no teleport.
- The Studio's stage-door stair now leads on foot up to Level 0. The one-way iron door only moves you onto the stair behind it.

- Stairwells down from Level 0 are far more common (about three sections in four, was 1 in 25) and are added to sections built earlier as you walk near them.
- `/backrooms locate level0` finds the new rooms (deep frames, auditorium, attic, mannequins, store, window wall) and atriums; locate also finds the stairwells and rotten patches down to the Basement and Water Damage.
- Momo now spawns in the Basement and Water Damage (she could not before), at about the Fisher Mill's rate.

- New intercom song in Level 0: *Warm Nights* (also found on old tapes).
- The way into the Deep Poolrooms is now a glowing doorway in a tiled frame at the bottom of the deepest old pool; walk into it. (Pools already built keep their deep drain.)

### Removed
- The `studio`, `basement` and `water_damage` dimensions and dimension types. Old Basement/Water/Studio builds in existing worlds are not carried over (the author chose this); they rebuild under Level 0.
- The long "skip the Studio" Basement stair and the Studio's Basement door (replaced by stairwells).

## Unreleased (20 Dec)

### Added
- Six new Level 0 areas from reference photos (V3 only): deep-frame damask halls, an auditorium, an attic hall with a sloped ceiling, a mannequin room, an abandoned store and a window wall with a ladder to a bare hole.
- Attic hall: a pressed-tin ceiling, skylights (glowing daylight panes) and green painted columns (new green paint wallpaper, with its baseboard, crown, door frame and arches).
- Abandoned store: its own purple-grey carpet (with slab).
- New props: mannequins (standing, seated, fallen), chandelier, monitor rack, folding chair, floor decal.

### Fixed
- The crawlspace ladder shaft was open on the side you step off to; it is now walled up to the tunnel floor.

## Unreleased (19 Dec)

### Added / Changed (19 Dec; spoilers: the Lodger is secret)
- Bacteria: its claws no longer go into the floor (they were about 0.6 block deep when walking and more when crawling): the body is 8 pixels lower and a leg that would still reach below the floor is drawn shorter. New test `GroundContactClientTest`.
- Lodger: on the ceiling the whole body is pressed 2 pixels up into the tile, so hands and feet meet it instead of hovering under it (the entity itself already sat exactly on the ceiling: gap 0.000).
- Level 0 floors: about half of the new sections (was 1 in 20) have an upper floor, and an upper floor has a 40% chance of another above it (up to six floors); every way into Level 0 now arrives on the lowest floor whatever the overworld height (`Level0Dimension.arrivalFloor` returns 0).
- Upper floors are planned the new way (finishes, ramps), each with its own random finish weights (mostly yellow), fewer lights the higher you go (18% more lights out per floor, up to 70%) and half as many odd and furnished rooms. About 1 large open room in 6 upstairs is a raised gallery (1 or 2 blocks) up a long ramp.
- The staircase between floors now has flat landings: four flights of four steps and three landings two deep (22 columns instead of 16); a lit ceiling panel over the stretch no longer rules it out.
- Split levels: only about 1 section in 50 has any (`splitSections` 0.02); inside one, 30% of zones are split (`splitShare`), always 1 or 2 blocks up or 1 or 2 down (the 3-block sunken step is gone, `sunk3` 0); the ramps are twice as long (a half block every two columns). Config version 6 migrates older files.
- Atriums on upper floors (about 1 upper floor in 10, `V3_ATRIUM_CHANCE`): an 8 x 8 void cut through the floor down to the floor below, walled in wallpaper with a few lights in the walls, a pool three deep at the bottom (a drop into it is safe), a ladder up the north wall, and a balcony three wide round the rim with iron-bar railings (a gap at the ladder). New test `AtriumClientTest` (pool depth, ladder, railings, and a survival drop from the balcony: in the pool, health intact). Landing every 2 blocks was asked; every 4 was built.

## Unreleased (16 Dec)

### Added / Changed (16 Dec, rebuilt after the sandbox was replaced; spoilers)
- `/backrooms audio test <place>` (operators): plays every registered sound of a place near you, one after another, each cut off after 8 s with a 1 s gap and a chat line naming it; `/backrooms audio stop`. 15 places (`AudioTest.PLACES`). Test: AudioTestClientTest. [ANSWER 16 Dec] (no tab-completion: this Minecraft version only accepts built-in suggestion types)
- Level 0: classic yellow halls are about 95 in 100 (`finClassic` 95; pale 1.8, arcade 1.5, waiting 1.2, manor 0.3, red 0.2); unusual spaces 10 to 4, furnished rooms 4 to 2, split levels 22% to 10%. Config version 5 brings an older file to these. [ANSWER 16 Dec]
- Lodger made by a spawn egg or `/summon` now works: it takes the nearest non-spectator player within 64 blocks, hangs from any solid ceiling near that spot (the director's own Lodgers keep to ceiling tiles) or lies on the floor when there is none, and waits a minute for a player before it goes. [ANSWER 16 Dec]
- Lodger animation: poses melt over 10 ticks when its state changes; each one has its own gait cadence, breathing and head tilt (seeded from its id). Limb targets are not yet blended across state changes.
- Wallflower motion rewritten as continuous easing with weight (the 8 Dec snapping gait is superseded): sine stride, knee lift, hip roll, chest counter-twist, bob, drifting head and arms, a per-creature seed. Test: CreatureMotionClientTest (largest frame-to-frame change 0.093 rad, limit 0.12; a summoned Lodger takes a player).
- New sounds tied to each move (tools/acoustics/make_creature_move_sounds.py, 14 oggs in `sounds/creature/`): Lodger fingertip presses and hand drags on the ceiling; Wallflower strides (one per 0.9 blocks awake, 0.5 crouched) and rib rattles. Never heard by ear.
- `/backrooms level0 reset confirm` (operators): wipes only Level 0 (its section records and every saved chunk; players inside are sent out; the other levels and the layers stay) and `/backrooms level0 defaults`: puts Level 0's weights back to the shipped defaults in `config/backrooms_level0.json`. `/backrooms audio test` now tab-completes its places. Test: Level0ResetClientTest (2168 chunks wiped in the run). [ANSWER 16 Dec: both as two commands]
- Lodger limbs now glide when its state changes (the reach of each hand and foot melts from the old state's target to the new one over 10 ticks, and the contact correction fades with it); the recoil from light eases off over 8 ticks instead of snapping. CreatureMotionClientTest checks the one-tick movement of fingertips, toes and belly across four state changes.
- Test fix: LodgerClientTest took the Lodger's start position before its first look command had taken effect, so it could take one step (0.06) first: that was the "moved while being looked at" failure. It now settles four ticks first (two passes in a row afterwards).

### Added (16 Dec, later; spoilers)
- Basement: service passages (1 wide, 2 high, yellow pipes overhead, a pull-chain lamp every ninth block) cut through thick wall masses (config `passages`, `passageLen`); numbers on the Vault piers (black ink on a sign) that count along a row but sometimes skip, repeat or go out of order.
- Water Damage: ceiling drips (sound and a falling drop, a few to a room), Hydrolitis from wading in deep water for 20 s (same effect as Level 1), sodden bedrooms (straw bed, wardrobe, candle; config `bedrooms` 0.25).
- Studio: speakers always hum quietly (new sound `studio_speaker_hum`, tools/acoustics/make_studio_hum.py); wall niches are now mostly empty (a lantern in one in three, a candle in a few).
- Test: LayerExtrasClientTest.
- Cancelled by the author: the Smoking Mod Reefer; bongs are for weed, later.

### Added (Basement, 16 Dec; spoilers)
- The figure: far down a long straight hall a still figure (a silent Wallflower body) stands; it vanishes when approached or after 90 s, and sometimes a pull-chain lamp comes on.
- A one-way iron door (`BASEMENT_IRON_DOOR`) that opens into the Abandoned Studio and then seals itself.
- Stair variants: fake stairs (3-5 steps then a wall, no way on), a very long skip stair to Level 0 (60 steps where one fits, else 10), wet lowest steps with arrow decals on the way up out of Water Damage.
- Tests: BasementFigureClientTest, BasementIronDoorClientTest, LayerStairsClientTest.

### Changed
- Momolings are at most half a block tall (a quarter to a half; was up to 1.25).

### Changed (Level 0)
- Stockrooms are smaller and rarer; atriums and taller multi-storey halls are more common (config version 4).
- New basements no longer drop into Water Damage.

### Fixed
- Holes in Level 0 ceilings (the "missing tile" lights).

### Added
- Workshops and storage closets against the Basement's walls (`workshops`, `closets` in `config/backrooms_basement.json`, 3 each at most per section [DEFAULT]).
- The Basement has its own sounds (room tone, far pipe knocks, drips, vents, thuds from the floor above, a pull-chain rattle), made through a new room-acoustics toolkit (`tools/acoustics/`: Sabine reverberation, air absorption, wall transmission) and measured by `tools/acoustics/check_realism.py`. None of it heard by ear.
- Rotten floor patches in the Basement drop you into Water Damage.
- A bong you can set down on a block and draw from (sneak-use the bong on a block).
- Three creative-only RDD debug blocks (one per tier): right-click builds a whole working device with its parts.
- Eight Basement papers, found in its supply boxes; `config/backrooms_basement.json`.
- Pull-chain lamps in the Basement: dark until pulled.
- Basement panelling, pier and vault brick blocks; the Basement is made of plain, panelled, Vault and bare-concrete districts.
- A plain door in some Studio back corridors leads down to the Basement.
* Added: the Basement and Level 0.11 Water Damage as endless layers with stairs between them (`backrooms:basement`, `backrooms:water_damage`); `/backrooms go|locate` words.
* Changed: Dreamworld areas 1024 blocks apart (was 4096); more trees; roof stairs fixed; `locate dreamworld hole`.

What was implemented, release by release, newest first. Every date is in 2026. Each version has a short description, then
what was **Added**, **Changed**, **Fixed** and **Removed** (a list is left out when there is nothing in it).

This file carries the same content as the `## Versions` table in `README.md` (the table is the player-facing copy), converted
losslessly from it on 5 December 2026. **When you ship a release, update both together.** ⚠️ Spoiler note: the author's rule is that
the README's version table calls the Collective only "a secret level" (the Beta 1.0 and 1.0.01 rows do). **The Beta 1.0.02 row names it
outright** (about six times), and so does this copy of it; that conflicts with the rule and is listed in `HANDOFF.md` §12 (Appendix B) and §14.
Before the README table is next edited, ask the author whether to reword that row.

> **14 Dec, the Bacteria reworked [local, pushed to `momo-1.0.1` only up to the stage 2 commit; ANSWER 14 Dec "Everything in one go"]:** *Added:* a server-side mind with seven states and suspicion, hearing of noise events (walls, floors, wading), noticing that is slower in the dark and far off, behaviours (corner watch, observing, pauses, false retreat, mimicry), crawling through 2-high gaps at about 40% speed, black mould that fades, nests where players died (spawns may come out of them), a new model, texture and animations from the reference photos, a voice model with 138 takes over 21 cues, six papers, `/bacteria debug`, `/bacteria nest`, tests (`BacteriaBrainClientTest`, `BacteriaLookClientTest`, `BacteriaSoundsClientTest`, `BacteriaNestClientTest`). *Changed:* one kind only; spawning at 40+ blocks out of sight; config rewritten (v6); README Bacteria section; *Low Doorways* paper. *Removed:* Skitterer, Hulk, Shade and Blight, `BacteriaVariant`, their models, textures, sounds, `variantWeights`, `/bacteria spawn [kind]`. Not heard by ear; other suites not rerun.

**Beta 1.2 "The update that probably comes before the fisher mill update" (named by the author 22 Dec; first part built 11 Dec 2026).**

> **14 Dec, tolerance bar [ANSWER 14 Dec: "Yeah add a tolerance bar"]:** `nirvana/Tolerance.java` (saved, synced 0-100%) and `client/ToleranceHud.java`: a TOLERANCE bar with an up/down arrow, shown only while weed, a joint, a pipe, the bong or a brownie is in the hotbar. **[DEFAULT mechanic, author gave none after the High was removed]:** each hit adds 7% (pipe 1.5x, bong 2.2x), it wears off at 5% a minute, and each hit's Peace is shortened by half the tolerance you had (a joint's 9 s: 100% less 50% at full). `ToleranceClientTest` and `NirvanaClientTest` pass.

> **13-14 Dec, weed, then replaced [local, not pushed]:** 13 Dec I built an 8-hit joint with shrinking 3D models, a glass bong, a High effect with tolerance bar and Momo-ish visions; **14 Dec the author asked to remove it all and replace it with the look of the supplied "The Smoking Mod" jar [ANSWER 14 Dec: clean-room rebuild; no vending machines, smoke shop or Mevius in the backrooms; remove all of it]. That whole system (Weed.java, WeedClient, HIGH, roach, tolerance, the joint stages and glass bong, `Director.weed`) is gone.** *Added:* **fourteen 3D Geek Bars** (`tools/make_geek_bars.py`, drawn from scratch; Pulse X, Pulse and Hubba bodies) with a live screen: the item's `custom_model_data` floats pick a puffs-left row (0-10 segments) and a battery icon (0-4 bars), kept in step by `NirvanaItems.Vape.syncScreen`; they replace the six Nimbus Bars (ids `geek_bar_*`; the old `nimbus_bar_*` items no longer exist); recipes, names and Baylin's trade follow. The joint and bong are flat items again, as in the jar. *Kept:* **50 new papers** (`tools/stories_weed.py`; they say weed, joints, bongs and slang outright [ANSWER 14 Dec]; four name Baylin) and the **slower stamina** (a third of the cost, walk-only at 25%, running again at 35% [DEFAULT]; `backrooms_vitals.json` `configVersion` 2). `NirvanaClientTest`, `BaylinClientTest` and `VitalsClientTest` pass; looked at in screenshots, not played.

> **12 Dec, Momo's sounds [ANSWERS 12 Dec: all at once; new small Momo filter; synthesise her own copies; crying rebuilt on the same voice, no click; local, not pushed]:** *Added:* a new voice model (`tools/momo_voice.py`: LF glottal source with jitter, shimmer, breath, fry, period doubling; tract with nasal branch; two-sided syrinx) and about 157 events (1027 files, 9.6 MB, 6-12 takes each): breath, clucks, throat clicks, skin, wings, hair, neck, teeth, swallow, screams, hurt; `step_<floor>_<gait>` for carpet, tile, wood, concrete, metal, water; seven mood palettes; mimicry of what players did near her (her own synthesised copies, ending in a bird click or breath); `_muffled` and `_ring` room takes picked per listener; den, Too Hood dance, radio and momoling sounds; `sounds` in `config/backrooms-momo.json` (`match`/`new`/`classic`); `/momo debug sounds list|play|mood|all`; `tools/check_momo_sounds.py`, `tools/make_momo_spectrograms.py`, `docs/audio/momo/`; `MomoSoundsClientTest`. *Changed:* the six distant-crying recordings are rebuilt on the same voice (no stutter or sample-and-hold, same loudness as before); the old Momo sounds moved to `sounds/momo/classic/` (twins `entity.momo.classic.*`) and the old generators write there; `MomoMindClientTest` reads radio values on the client thread and waits out a Director silence (it was flaky). *Removed:* nothing (classic kept). Not heard by ear.

> **12 Dec, Level 0 stairs and the 26.4 port [local, not pushed]:** *Added:* a rare staircase down in Level 0 to the Abandoned Studio (it is below Level 0; the pit still works); ledges (shelves) in the crawlspace tunnel; upper floors reached by a 16-step staircase in V3 sections (5%, not under a crawlspace). *Changed:* ported to Minecraft 26.4 (Fabric API 0.169.3+26.4, Loom 1.20.1; new renderer registries, command argument types, HUD/screen extraction, sound sets); the mod now needs 26.4. Test: `Level0StairsClientTest`; 74 of 78 tests pass (`CollectiveGaps`, `Lodger`, `RddClient`, `LocateRivalry` fail as they did on 26.3).

> **12 Dec, locate and go [ANSWER 12 Dec: "/backrooms locate [level] [structure/area/place]", same for go; all new Level 0 rooms, ways up/down and secret spots; all levels; build outward until found]:** `/backrooms locate <level> [thing]` and `/backrooms go <level> [thing]`. Level 0 now writes down where each room type, crawl ladder, upper staircase, Studio stair, bottomless pit and Exit (real and fake) is, as it builds (V3 sections only), so they can be found from anywhere; if none is built, locate/go builds Level 0 outward (up to 400 sections) and reports or teleports. Secret things (Studio stair, deep pit, exit, fake_exit, lodger; levels studio, collective, clock, lattice) are typed only, never suggested. Old forms (`locate crawl_hole`, `go level0`, ...) still work. Test: `Level0StairsClientTest`.

> **12 Dec, locate groups and tests:** `/backrooms locate level0 rooms|stairs` (every room type / every way up) and `/backrooms locate levels` (the nearest way into each public level). Tests: `RddClientTest`, `LodgerClientTest`, `LocateRivalryClientTest` made layout-proof; `CollectiveGapsClientTest` was counting the exit door as a gap; fixed in the test.

> **12 Dec, later:** Baylin now arrives in Level 0 on a per-player timer of 1 to 12 hours of play, within 100 blocks (was 1 in 10000); spawn eggs for every mob (10 new: Wallflower, Robo-Man, Animated King, Male Deathmoth, Clock Guy, Momoling, Pulsing Blob, Fisher Mill Lifeform, Lodger, Oosna); the Wallflower has its own synthesised sounds.
> **Baylin, 12 Dec:** voice lines (greeting, trade menu, trade complete, leaves; the author's recordings); his trades cycle daily (almond water + 2 of 4 hemp goods); hemp goods cost more (seeds 2, weed 4, joint 3, Nimbus Bar 8 emeralds).
> **Nirvana (hemp and vaping), 12 Dec [local, not pushed]:** clean-room rewrite of the supplied Nirvana 26.3 port (code, textures, sounds all new; nothing copied). *Added:* hemp crop (3 pictures over 8 ages), wild hemp (+ potted), bliss bloom; hemp, hemp seeds, hemp cloth, weed bud; 17 hemp burlaps + 17 woven burlaps (plain + 16 dyes); hemp and weed crates; THC block (lit by flint and steel, fire charge or redstone it puffs a Peace cloud; no explosion); joint, old/stuffed/suspicious pipe, bong (sneak-use with a potion in the other hand to load its effects), herbal salve, weed brownie, deerstalker (worn model); the vape set: distillate, empty and filled 510 carts, 510 battery, 510 pen (screw/unscrew), dispo cart, six Nimbus Bars (Watermelon Ice, Blue Razz Ice, Sour Apple, Glow Berry, Cherry Blossom, Cool Mint); effects Peace and Buzz; head rush after six hits in a minute; smoke rings when sneaking; 6 synthesised sounds (unheard); recipes and loot tables; `tools/make_nirvana.py`; `NirvanaClientTest`. *Added after (12 Dec):* the THC minecart (puffs Peace instead of exploding); Baylin sells hemp seeds, weed bud, joints and a random Nimbus Bar, 2 a day each. *Not built:* Reefer mob, music disc, painting, banner patterns, the 49 brewing recipes, world generation / backrooms loot placement.

- **Added, Baylin [ANSWER 12 Dec; numbers [DEFAULT] unless said]:** a rare trader in a faded work jacket, jeans and boots (128 x 128 skin on a double-size model with hair, jacket, sleeve and jeans layers; `tools/make_baylin.py`). Trades 2 emeralds for a bottle of almond water, 4 a day. Each player rolls every 10 s: 1 in 10000 in Level 0 (the author's number), 1 in 1000 in the Clockwork Suburbs. Spawn egg. Voice lines to come.
- **Added, Exit:** getting out through the real Exit now refills thirst as well as sanity and stamina, and plays the synthesised wind (`exit_wind`; never heard by ear).
- **Added, Water Damage papers:** ten papers about the people who stayed (diaries, a note left on a bed, a rota, the arrow painters, a list of what was in the boxes), found as loose sheets (`Loose Sheet`, about 1 floor cell in 2,500 in stages 1-3, a dozen or so per floor) on Water Damage floors. Written by tools/stories_water.py **[DEFAULT: wording and rate not yet read by the author]**.
- **Added, Level 0 (V3 sections only; old sections are unchanged):** one main floor with half-block split levels; ceiling heights 3/4/5-6/8-12; six finishes (classic, pale, arcade, manor, waiting, red) with four new wallpapers, wood/mustard/pale floors, three new light styles and a hanging crooked tube; furnished kinds (waiting room, manor suite, study) and eight new furniture blocks; unique areas Pit Grid, Long Hall, Thresholds, Dead Lights, Break Room, Lone Chair, Living Corner, Low Rooms, Exhibit Corridor, Leaning Pillars, Chamfered Passages (new CHAMFER arch shape), Overhang and Showroom; a metal 3D ladder, crawlspaces; arches in 16 materials.
- **Added, Water Damage (Level 0.11):** a lower floor under some stairs, rooms in four stages of flooding (damp, peeling, mould, flooded) with 14 new blocks, ankle-deep floodwater film, painted arrows (mostly right, some wrong or crossed out) and furniture that gets stranger with the water; its own sanity drain and a title card.
- **Added, the Exit [secret]:** an ordinary grey door with a green EXIT sign, in the wall of a Level 0 section: 1 section in 300 holds the real one, 1 in 30 a fake (same door). Opening it swings it into a glowing white doorway; walking in does the rest. Real: out to the overworld at 12 times the door's position (title "You got out.", hidden advancement `backrooms:you_got_out`, sanity and stamina filled). Fakes (always the same for a door): a closet, a long walk, a wall.
- **Added, the Abandoned Studio [secret] (`backrooms:studio`):** an endless complex of recording studios built round you a 32-block cell at a time: tall rooms (8 to 10) joined by plain white corridors; white walls with baseboard and rail, glossy honey floors, drop ceilings with panel lights, ceiling fans, speakers (floor, stacked, on poles), cables, metal cabinets, mirror walls, mixing desks, rare shelving towers. In: one hole in some pit grids is bottomless and drops you there unhurt (`DEEP_PIT_CHANCE` 1/3 [DEFAULT]); `/backrooms go studio`. Out: stage doors marked EXIT at the end of back corridors (to Level 0). Cabinets sometimes hold one of ten new papers. Sanity drains slowly.
- **Added, the Hollow Suburb [secret]:** a back-corridor door onto a mezzanine over a dark hall (ceiling 44) holding a small suburb (cream houses, shingled roofs, picket fences, lawns, one streetlight); stairs down; the houses can be entered. `/backrooms go hollow_suburb`.
- **Added, the Red Street [secret]:** the rarest back-corridor door: a street at night under a red atmosphere (the blocks are ordinary colours: green grass and trees, cream houses, grey road; the red is a biome's fog and sky over the whole street), a double yellow line, houses, hydrants, mailboxes, starry black ceiling, a tunnel in a huge wall. Through the tunnel you come out at the start, a little different (lamps out, windows lit, a figure in one, gates). Exactly one house's door is open each loop and its back door is a stage door up to Level 0; the door you came by always works. Sanity drains fast. `/backrooms go red_street`.
- **Changed:** `Sanity.Place` gains STUDIO and RED_STREET; the Exit door block has an OPEN state.
- **Fixed:** flickering wallpaper crashed on the new wallpapers (theme property extended to 0..13).
- **Added, sound set [ANSWER 12 Dec: "Synthesise all of it"; all [DEFAULT], never heard by ear]:** `tools/make_beta12_sounds.py` makes 25 sounds in `sounds/beta12/`: the Studio's room tone (fan whoosh, 118 Hz hum), kick, held tone, clicks, a song, a count-in and a feedback squeal; four Water Damage loops (one per stage) with drips, groans, a trickle and something falling; the Red Street's hum; the Exit's wind; and three ceiling shifts. Wired in `LevelAmbience` (new places STUDIO, STREET, WATER; the stage is worked out from the finishes round you) and `LevelSounds`; Studio events play from the nearest speaker.
- **Added, the Lodger, sound [ANSWER 12 Dec: "Sound only for now"; secret]:** in Level 0, every 5-12 minutes, something shifts in the ceiling just above you.
- **Changed, the Lodger reworked [ANSWER 12 Dec; secret; all numbers in `config/backrooms_lodger.json`, [DEFAULT]]:** new 55-box model (starved torso, ribs, spine, three-segment limbs with knobbed joints, long-fingered hands, narrow head with a hinged jaw) built by `tools/make_lodger.py` with a 128x128 texture; hands, feet and knees touch the ceiling in every pose (two-segment IK, `CONTACT`), body only pixels below it. Crawls one limb at a time; warning, drop, landing, climb, flee and flinch poses. Avoids lit panels, cover, non-tile and >6-block ceilings; a 2-block sidestep makes it miss and lie on the floor 3 s; freezes while stared at (sanity drain) until 20 s; stays away 20-30 min after a flashlight; works in Level 0 and the Studio. 14 sound events x 5 synthesised takes (`tools/make_lodger_sounds.py`, never heard by ear) with subtitles. Tests extended (`LodgerClientTest`: lit panel, cover, ceiling height, non-tile ceiling, stare, dodge, flashlight, sounds). Not done: the floor shadow is dust only; the ceiling tile does not visibly lift.
- **Fixed, Clockwork Suburbs houses [ANSWER 12 Dec: "all the houses are enterable ... clock guys can spawn inside ... open the door and walk through ... blocks destructible"]:** the ground floor of every house was one block above the path (you had to jump the sill and the clock guys, 0.9x2.3, could not enter at all) and the hall wall stood right behind the front door; floors are now level with the path, front doors are double doors (three high clear, stone lintel, hinges mirrored) for houses, shops, civic buildings and the police station, the entrance hall is open, interior doorways are three high, the upper floor has a 3-high ceiling (top = 9) and a five-step stair level at both ends. `ClockNight` locks both leaves at dusk. New suburb blocks (grass, foliage, lamps, roads, sidewalks, tunnel blocks) break like stone and drop nothing; the Clock Crack stays unbreakable. New `SuburbHousesClientTest`: all 119 homes in 49 cells are reachable by a resident from the street through the front door and have room to stand in, 50 stairs are climbable for a player. Not done: residents cannot climb the stairs themselves (pathfinding refuses them; they live on the ground floor), and houses already built in an existing world keep the old layout (new cells only).
- **Added, the Lodger as a creature [ANSWER 12 Dec: "Ceiling stalker you can glimpse"; secret; every number [DEFAULT]]:** `lodger/` (`LodgerEntity`, `Lodger` director, client `LodgerModel`/`LodgerRenderer`, `tools/make_lodger.py`). Per player in Level 0, once in 8-15 minutes (first after 5-10), one appears on the ceiling about 7 blocks off and shadows them, a thin pale many-jointed figure drawn upside down. If you stay within 3 blocks of one spot for 8 seconds it creeps overhead, holds for 1.5 s, drops and grabs you (10 damage, Slowness III for 4 s; a death from it gets the death jumpscare), then climbs away. A lit flashlight held on it for 3 seconds drives it off; hurting it also makes it leave. It goes by itself after 5 minutes. Tested in `LodgerClientTest` (placement on the ceiling, drop after standing still, flashlight repel; photographed). Not heard/seen in a real client; no sound of its own beyond the ceiling shifts.
- **Added, Studio stage door [ANSWER 12 Dec: "Concrete stair and hatch"]:** a stage door now leads onto a long dark concrete stair (48 steps, three wide, a lantern every six) at x 600,000 in the studio dimension; at its top you go through the hatch into Level 0 (a random open spot, as before). Photographed in `StudioClientTest`.
- **Added, Studio extras:** wall niches (a recess with a lantern, 35% of rooms), the mirror's wrecked copy (18% of rooms: a wall of mirror with most panels gone), feedback: sprinting near a speaker now and then sets it squealing (loud, -3 sanity, never explained).
- **Added, Water Damage events:** drips fall from the stained ceilings (particles plus the drip sounds); bottled floodwater (glass bottle on the floodwater film gives Level 1's puddle water, with Hydrolitis); the arrow change: every 3-7 minutes, one painted arrow within 24 blocks behind you turns the other way (`WaterDamage.events`; rates [DEFAULT]).
- **Fixed, Studio stair:** it used the wrong stair facing (a sawtooth); now real Fisher Mill concrete stairs facing the way you climb, concrete walls and industrial lamps.
- **Added, tapes through the mixing desk [ANSWER 12 Dec: "Insert tape, desk plays it through the room's speakers"]:** right-click the desk with a burned tape; speakers within 40 blocks play it (as the PA, volume falling with distance); use again to stop. A tape playing near speakers also sets off feedback now and then. Never heard (sandbox), never exercised in a test.
- **Added, Studio split levels [ANSWER 12 Dec: "some rooms have a sunken or raised half, and a whole second floor in some cells"; rates [DEFAULT]]:** raised stages (2 blocks, wide stairs), sunken wells (2 blocks, steps down, rim) and mezzanines (second floor at +5 with a hole and stairs, iron-bar rail), all from the cell seed. Test: 11 stages, 2 wells, 3 mezzanines in 49 cells.
- **Added, Water Damage extras [ANSWER 12 Dec]:** the rotten floor patch (60% of lower floors: a 2x2 patch of rotten carpet over the mossy stage-3 floor; stepping on it breaks it and drops you through to the floor below; tested, you fall), bedrooms (stage 3-4 bed, cabinet and wardrobe along a wall), rubble and empty water coolers (props only), and the waterlogged intercom (stage 4 speakers with a drowned voice every 2-5 minutes; the author ticked it off in the list but it was in the original request, so it was built, small).
- **Not built (see `HANDOFF.md` §10):** the studio's speakers turning to face you; `/backrooms locate` for the Exit, Studio and pit; Break Room events and the other perception events; the Exit's white flash; the Red Street's passing car; multiplayer and comfort-setting passes; the Showroom catalogue; the "bottomless pit on any lowest-floor pitfall".
- **Tests:** new `WaterDamageClientTest`, `ExitClientTest`, `StudioClientTest`.

**Unreleased (11 Dec 2026, Oosna realism; local, NOT pushed, no version bump; Lattice, spoiler):**

- **Changed [ANSWER 11 Dec: "doesn't run as fast, make it realistic"]:** Oosna runs about 6 blocks/s (was about 14); `OosnaBrain.RUN` 1.23 (attribute still 0.3; pace goes with the square of speed in this version).
- **Changed [ANSWER 11 Dec: tentacle must move to you, no clipping]:** grabs are physical: the tentacle tip travels 0.7 blocks/tick from his shoulder and grabs on touch; it retracts if blocked, out of reach (5.6) or the target leaves; the held victim is drawn in with block collision (players by motion packet); the tentacle is drawn along its real path (`OosnaModel.lashChain`).
- **Added [ANSWER 11 Dec: realistic sounds]:** 14 sound events, 2-3 variants each, generated by `tools/make_oosna_sounds.py` (pant, growl, strain, lash, grab, release, slither, crawl, plus the reworked breath, hum, notice, flinch, bars, twitch). Never heard by ear.
- **Tests:** new `OosnaGrabClientTest`; `OosnaFreeClientTest` and `OosnaClientTest` pass.

**Unreleased (11 Dec 2026, built for the next version the author names; NOT pushed, no version bump):** Level 0's **furnished rooms**, from the Faithful Backrooms video the author shared (props, furniture and some of the architecture).

- **Added:** a sixth Level 0 zone kind, *furnished*, in six separate kinds of zone: piano room, dining room, laundry/storage, lounge, conference room, red-carpet hall (`L0Home`). **[ANSWERS 11 Dec: "New 'furnished room' unusual zone"; "About 1 zone in 20"; all four room groups, "Make each area separate. They can spawn wherever, even multiple inside a section. They can connect."; all four architecture pieces; "Also craftable"; "Frame only, no door or porthole"; "Build it, don't push yet"]**. Weight `furnished` 4 in `config/backrooms_level0.json` (see HANDOFF §13: weight 5 measured 6.6% of zones, weight 4 measures 5.3%). Ceilings 5 high.
- **Added:** 26 blocks (`HomeBlocks`, `tools/make_level0_home.py`): upright piano, piano stool, dining table, dining chair, red sofa, red armchair, navy office chair, coffee table, bookshelf, washing machine, wicker basket, wooden barrel, wooden bench, safe, tyre, wagon wheel, leaning planks, patterned rug, arched fireplace (lit), framed painting and easel (six paintings), carved / patchwork / mint door frames, red carpet, leaded window. All craftable and mineable (recipes, drop-self loot tables), in the creative tab.
- **Changed:** `L0Planner.Kind` has `FURNISHED` (ordinal 5); `BackroomsGenerator.K_HOME` extras; floor material 4 is the red carpet; a final `plugPockets` pass drops a basket into any cell of one to six that furniture has walled in.
- **Tests:** new `HomeRoomsClientTest` (216 plans: furnished 5.3% of zones, garage street 1.03%, labs 1.88%, no pocket of more than three cells; then one section per room kind built and photographed). `Level0V2ClientTest`, `Level0ClientTest`, `GeneratorClientTest`, `ItemsClientTest` and `WallpaperClientTest` pass with it.

**Not a release:** the 5 December 2026 documentation commit adds `HANDOFF.md`, `CLAUDE.md`, `TODO.md` and this file. No mod code changed.

**Beta 1.1.1 "The Clock Guys" (released 10 Dec 2026, jar `linusisthebestfr-backrooms-mod-beta-1.1.1.jar.zip`): everything below dated 9 Dec that is marked "update 1.1.1" or about the Clockwork Suburbs, the Clock RDD, the Clock papers and the Lattice height is in it.** Earlier text: Beta 1.1 "Days before Fisher Mill" is in progress (see `TODO.md`). So far:

- **Changed (9 Dec, for update 1.1.1; NOT pushed; Lattice, spoiler):** **[ANSWERS 9 Dec: "make the lattice go from void to built limit"; "Tall: -64 to 1024"; "Keep the wrap"; "New height only fills in new/unbuilt space"]** the Lattice now runs from y -64 to 1024 (was 0 to 192): dimension type `min_y -64`, `height` and `logical_height` 1088; every new column is built over the full height; falling out of the bottom (below -62) lands you back at y 1020 (the wrap is kept, same as before, from the new bottom to the new top). A column built before 1.1.1 is **extended** when next visited (`Lattice.extend`: fills only air below 0 and above 192 and never touches 0-192, so Oosna's den and everything in it stay); a second marker block at the very top of each column (y 1023) tells built-and-extended columns apart. Cost: a column is about 5.7 times as many blocks to build, so chunks build slower. Test `LatticeClientTest` (new checks: the drop at -63 returns you above 900, the column has blocks below 0 and above 300) and `OosnaClientTest`, `OosnaFreeClientTest` pass. Not hand-played; build time on real hardware unmeasured.
- **Fixed (9 Dec, for update 1.1.1; NOT pushed) [ANSWER 9 Dec: fix "Clock work"; no specific bugs of the author's own]:** (1) open Clock RDD rings are now saved with the world (`RingData`, a saved-data list) and picked up again on server start, so a crash or hard stop no longer leaves cracks that never close (a normal stop still closes them); `ClockRdd.Active` is public for it. (2) cars turn smoothly: the heading eases round at 9 degrees a tick and the sideways jump onto the new lane is eased out over a few ticks, instead of snapping (`CarEntity.ease`). Tests: `ClockRddClientTest` now checks the saved ring (`saved=1`) and passes; `ClockLifeClientTest` passes; the car turn was not watched in motion (stills only). **Not done:** rebuilding old suburb cells with the new blocks (it regenerates built areas, and the author's rule is not to without their say; the Clock Dimension has never shipped, so only dev worlds are affected); cars off the grid roads. The cul-de-sac is already a round turning circle (a 9-radius lawn island, an asphalt ring, houses spaced round it); the TODO's "curving" meant the cell's street layout still being a grid.
- **Added (9 Dec, for update 1.1.1: 7 Clock papers that mention Momo, 157 in all; NOT pushed):** `tools/stories_clock_d.py` (a DSR note, a traveller she followed in, a hospital police report, a resident's memoir, a soldier's log, a skipping rhyme, and a note on Oosna and "the White Woman"); the clock guys mostly call her the White Woman, DSR and travellers say Momo. `Stories.java` regenerated (375 stories). Not hand-read. **[DEFAULT]** that Oosna's leaving involved her ("a kind of tide").
- **Added (9 Dec, for update 1.1.1: 100 MORE Clock Dimension papers, 150 in all; NOT pushed):** **[ANSWERS 9 Dec: "100 more"; the Union city is "Dense and crowded"; food and resources arrive as "Cargo drops at the edge of town"; Oosna: "They know him as oosna, a protector, who disappeared long ago."]** `tools/stories_clock_b.py` (22 on the Union's crowded city: towers, trams, numbered rooms, queues, noise, the foundry quarter, the Tower of Hours; 23 on Oosna the Protector: a lesson, a kneeling verse, the shrine on Maple, the night he left, a soldier's doubt, the cage and "taken" rumours, the ring "made to go and find him", a DSR note that links him to the Lattice prisoner) and `tools/stories_clock_c.py` (the Ships: drop days, manifests, haul crews, the haul road post at 412, parts going up, a ship that did not leave; plus police, military, residents' notes, travellers and Union notices). `Stories.java` regenerated: 368 stories / 751 pages. The earlier papers' "tall pale thing" and kneeling now read as Oosna. **[DEFAULT]** the invented numbers and details (post 412, the Ninth Tier, Tower of Hours, "Union City") and that the ships are never seen. Test `ClockPapersClientTest` still passes. Not hand-read in game.
- **Added (9 Dec, for update 1.1.1: 50 Clock Dimension papers; NOT pushed, awaiting the author):** **[ANSWERS 9 Dec: "50. Some written by travelers and agency, but a lot of memoirs and notes from clock guys. They don't know much about other dimensions, and they were sent to live in this dimension by the Clock Co Union"; found as "Loose sheets + chests in the suburbs (Recommended)"; about "Visitor's diaries, Military and police reports, Residents' own words"; clock guys are not secret and "Oosna hints allowed"]** `tools/stories_clock.py` (place `clock`; `Stories.java` regenerated, now 268 stories / 554 pages): 11 by travellers and the agency (DSR), 14 memoirs, 14 notes, 11 reports and Union notices (police, military, maintenance, Union). The clock guys speak of hours, "the Late" (visitors), "seams" (cracks), "stopped" (dead) and "the placed"; the Union is never seen. Oosna and the brass ring are only hinted at (kneeling before a tall pale thing, a ring that must not be named, a tall white woman at the gate). New block `clock_paper` ("Loose Sheet", `ClockBlocks.PAPER`, textures from `tools/make_clock.py`); `ClockPapers.scatter` (called at the end of `Suburb.build`) puts up to 3 sheets indoors per cell, a sheet in the tunnels in about 1 cell in 3, and a paper in about 1 empty chest in 3 (not the confiscation lockers). **[DEFAULT]** those rates and the 50-paper split. Test `ClockPapersClientTest` passes (25 cells: 59 sheets, 18 chest papers, the pool gives papers). The `mod_version` is still 1.0.02: not bumped to 1.1.1 until release. Not hand-read in game; the pages were measured to fit the paper (12 lines of 33), not viewed.
- **Added (9 Dec, Clockwork Suburbs: visible work, panic, cars, cul-de-sacs, photo-style blocks, fuller military tunnels, the Clock RDD; Lattice, spoiler):** **[ANSWERS 9 Dec: scope "Visible work, Panic visuals, Vehicles, Fuller military tunnels"; "Both" (cul-de-sacs and photo-style blocks); [DEFAULT] numbers "Keep them for now"; Clock RDD: "Brass clockwork ring", "Needs the research power setup", "Cheap, scrap and clock parts", containment "Sealed room of the listed blocks (as written)"]** **Work and panic:** `ClockManEntity` has a synced mode (idle/work/panic), working poses and sounds at jobs (`workUntil`, work shuffling in `ClockSchedule.DayGoal`), arms-up panic pose with a scream and `ClockLaw.runFrom` (run to a home behind them), clock-part drops on death. **Cars:** `CarEntity` (+ `CarModel/Renderer/RenderState`, `tools/make_car.py`, 5 textures) spawned by `ClockSchedule.traffic()`, drive grid roads in lanes and brake for entities; ride height fixed (they hovered a block). **Blocks:** `suburb_road_asphalt/sidewalk/road_line`, `suburb_wall_stucco/brick/siding` (procedural 32x32 "photo-style", not photographs, `tools/make_suburb.py`); `Suburb` kind 6 cul-de-sac (`culdesac()`, `smallHouse()`). **Military:** `Secret.network()`/`room()`: barracks, armoury, locked checkpoint door, motor pool, soldier crews at `milpt`. **Clock RDD:** `ClockRdd` (ring and core blocks, clock part, recipes `clock_ring`/`clock_ring_core`, `tools/make_clock_rdd.py`): a 5x5 brass ring, core in the top; needs a research computer and a generator with 200 power within 8 blocks; opens 9 cracks (3x3) plus a far crack at 25x on the overworld surface; the crack is **one picture over the whole opening** (`CrackBlock` has `axis` and `tile` 0-9; nine 32x32 tiles `clock_crack_t0..8` cut from a 96x96 master in `make_clock.py`; tile 9 is the old single-block crack). Oosna can come through (`OosnaRaid`: rampage in the overworld with lightning, fire and a roar, `OosnaEntity.rampage/ringTarget`, ring-seeking in `OosnaBrain`); blocks of the listed containment materials (obsidian, crying obsidian, bedrock, reinforced deepslate, alloy) resist him (`OosnaRaid.protectedBlock`); the ring closes after the raid. Tests: `ClockLifeClientTest` and `ClockRddClientTest` (new, pass: refusals without computer/power, opens with 9 cracks and a far crack, Oosna crosses with rampage, the break test counts obsidian 4/alloy 4 intact and planks 0, ring closes); the rest of the Clock suites rerun (see HANDOFF §12 for flakes). **Not done / not verified:** nothing hand-played; sound unheard (panic scream is a pitch-shifted tick); cars only on grid roads, turns snap; no end-to-end "sealed room" test (only block-level); `ClockRdd` state is static, so cracks close on server stop; cells built before this keep old blocks; the Clock RDD and raid are Lattice/Oosna content (spoiler; see HANDOFF §14).
- **Changed (9 Dec, Oosna's tentacles, walk and run; Lattice, spoiler):** **[ANSWERS 9 Dec: tentacles "Outward around the body and stops at the ground"; walk and run only "when he is out (aggressive/released)"; speed "Terrifyingly fast"]** when reaching or attacking, each tentacle now swings out sideways from his back, clear of his torso, then curls forward round the front of him at shoulder height (`OosnaModel.CURL`), no longer through his body or the floor (seen from the front and back in stills 982; not checked from above: the den's roof blocked the camera). New walking and running animations (legs, shins, arm swing, lean, bob, tentacles streaming behind). Walk speed 0.3 (was 0.2); the chase runs at 1.85 times that (about 0.55). `OosnaChaseGoal` runs at Momo (within 2x notice range) and, if aggressive, at players, and exists only when `oosnaAggressive` or `oosnaReleased` is on, so a caged Oosna in a normal world still never moves. Synced gait (`DATA_GAIT`). Test: Oosna runs (gait 2) when Momo is near, released. Gait stills 982_gait1/2 show walk and run; **not hand-played**.
- **Fixed (9 Dec, Oosna's tentacles curled backwards):** the author's screenshot showed them hooking back; the sideways curl had the wrong sign (and the root leaned back). Now each swings out from his back and curls forward (`CURL` -0.13 per segment, root lean -0.05). Checked from the front and back in stills; the math (model +z is behind him) agrees.
- **Changed (9 Dec, RDD portal looks like the alpha rift):** **[ANSWERS 9 Dec: "Rift portal (Alpha 1.14)", "Look"; "Yes, blue-white crack"]** the portal's window and both rift block textures are now the alpha rift's look at portal size: a jagged glowing blue-white crack down the middle with a pale-blue halo and sparks, replacing the yellow glitch window (`crack_frames` in `tools/make_rdd_install.py`). Function unchanged. Not seen in the real portal in a test run (texture preview only).
- **Added (9 Dec, Oosna breaks out, climbs, crawls and grabs; Lattice, spoiler):** **[ANSWERS 9 Dec: "cage stays closed. When the cage is broken open, he can walk around"; "any iron bar or the door is opened/broken/removed. He walks towards the exit and breaks the blocks and rails surrounding the door"; "lift himself out of the hole with his tentacles. Make an animation"; "crawl as well, or retract his tentacles into his back"; "Stays around the den"; grab "Players, Momo, Mobs", "pull in and kill. You need to spam the space bar to break free. Momo can break free too, it can take effort or a while"; jumpscare "Tentacle wraps the screen, face lunges in"; tentacles "retracted when just walking, out when attacking"]** `OosnaBrain` (phases 0 caged, 1 breaking out, 2 to the hole, 3 climbing, 4 out; saved). Any bar or the door of the cage broken, opened or removed frees him (`OosnaDen.cageBroken`, checked every second). He walks to the door and bulldozes the door, bars and gray ring in his way, runs the corridor to the roof hole, then climbs: up the corridor end, over the pile, up the shaft, onto the roof, with a hanging pose (tentacles planted above, legs scrabbling). Out, he wanders the roof (crawling flat on his arm and legs, or walking) and hunts: players (not creative), Momo (first choice) and mobs within 24 blocks of him. A grab pulls the target in front of him (reaching tentacle curls in); mobs die after 25 ticks; Momo is hurt 6 a second and breaks free after about 5-6 s (random effort); a player gets a SPACE bar (action bar): each jump press fills it by 11, it drains 0.5 a tick, full = free (flung back, he cannot grab for 5 s), empty or 12 s = killed (totems do not help), with a new death jumpscare: tentacle bands sweep across the screen, then his face lunges in (reuses the death jumpscare system). Tentacles are drawn into his back (scaled away, smoothed) while he only walks, runs to the hole or crawls, and are out when idle, attacking, grabbing or climbing. New gaits 3 (crawl) and 4 (climb). Speeds: walk 0.3, run 0.55. **[DEFAULT]** every number above, the roof wander area, 45-block leash, 24-block notice. **Supersedes** "Oosna only moves when aggressive/released"; the old config switches still work (`oosnaReleased` frees him at once). `OosnaChaseGoal` removed. Test: `OosnaFreeClientTest` (breaks a bar: he gets out onto the roof, is grabbed-and-freed player, crawls, kills a pig, jumpscare stills 989_*); not hand-played; the grab hold point is a fixed spot in front of him, not the exact tentacle tip.
- **Added (9 Dec, Lattice papers; Lattice, spoiler):** **[ANSWERS 9 Dec: papers "In the den's chests and loose sheets in the Lattice (Recommended)"; the author asked for the Oosna papers "plus more papers", with mentions of Oosna as a demigod and his rivalry with Momo]** 16 new papers (`tools/stories_lattice.py`, place `lattice`; `Stories.java` regenerated, now 218 stories / 464 pages; 258 papers in all). Every chest and barrel in Oosna's den holds 1-2 of them, and about one 16x16 chunk in nine in the Lattice has a loose sheet (`lattice_paper`, a grey Dream Paper) on a beam top. **[DEFAULT]** the 1-in-9 and 1-2-per-box rates.
- **Added (9 Dec, Oosna and Momo fight; spoiler):** **[ANSWERS 9 Dec: "make it so momo and oosna are aggressive towards each other and will fight"; fight "Only if both are near each other"]** no travel and no summoning: when one is within range of the other they attack on sight. Momo (`MomoRivalry`, every 4 ticks) goes for Oosna within 40 blocks and strikes through the bars (reach +3.5); Oosna (`OosnaEntity.tick`) lashes the nearest Momo within `rivalRange` 7 x 2 blocks of noticing, for `rivalDamage` 6 every `rivalCooldown` 40 ticks. **[DEFAULT]** all those numbers; Momo can be killed by his lashes (she then vanishes as ever); Oosna still cannot die. **This supersedes the earlier "Oosna never retaliates".**
- **Added (9 Dec, Momo hunts passive mobs):** **[ANSWER 9 Dec: "Momo should be aggressive to all passive mobs"; "Hunts and kills them on sight (Recommended)"]** within 24 blocks (8 without line of sight) she walks to any animal, ambient or water creature, or villager and kills it in one blow; a hunt of a player is not interrupted for an animal. The mod's own creatures are not prey.
- **Changed (9 Dec, `/backrooms locate` always finds somewhere):** **[ANSWERS 9 Dec: "always find a location, no matter how far or if it's generated yet"; all four extension options]** crawl holes are now written down when a Level 0 section is built (`Landmarks`, saved with the world), so any recorded one is found at any distance. With none known in Level 0, `Locator` builds sections outward in a square spiral (one every 6 ticks, up to 400) and reports the first crawl hole it makes. New words: `momo_den`, `level0`, `fisher_mill`, `motion`, `parking_lot`, `potholes`, `poolrooms` (suggested), and typed-only secret `oosna` (the den door) and `oosna_entrance`, never in the suggestions or help. A place that is not built yet (the first mill's den) is answered with where it will be. **Limits:** holes in sections built before this update are found only when loaded; the seek builds Level 0 only (elsewhere no result gives a plain failure); the way-in words point at the nearest door/generator/grate/manhole, not a level centre.
- **Tests:** `LocateRivalryClientTest` (new): papers pick, the named places, the seek producing a crawl hole (0 to 1), Momo killing a pig, Momo gone/hurt beside Oosna with Oosna still there. Oosna and Clock suites rerun: pass. The full suite was not rerun.
- **Added (9 Dec, Oosna and his den; Lattice, secret-level creature, spoiler):** on the author's brief and sketch (`docs/plans/oosna-den-prompt.md`). **[ANSWERS 9 Dec: both tentacles from his back; left arm is the stub; den very far (2000+ blocks); iron door with a lever inside the den (Rec.); damage healed back (Rec.); hollow wind shifts with distance plus a faint directional hint; floor holes wrap normally; sounds nearly silent (Rec.)]** `lattice/Oosna`, `OosnaEntity`, `OosnaDen`, `OosnaConfig`, `OosnaStrikeGoal`; client `OosnaModel/Renderer/RenderState/GlowLayer/OosnaClient`; `tools/make_oosna.py`, `tools/make_oosna_sounds.py`. One Oosna and one den per world, 2000 to 2600 blocks from (0,0), built when its Lattice chunks are built; a 12x12 hollow beam (8x8 inside) entered by dropping through a roof hole onto a landing pile, with floor holes, a 7x7x5 iron-bar cage, an iron door with levers, flickering lights, a table, mattress-like paper, scratched walls and drag marks. Oosna: 3 blocks tall, one full right arm and a left stub, two ten-segment back tentacles (one stretched out, one trailing) that drift toward a watched player, a closed belly slit whose ember glow (separate emissive texture) grows as you approach. He notices within 12 blocks (head tracks, lights stutter), never attacks, flinches and is healed back (cannot die), twitches harmlessly on right-click (dialogue hook). Aggression and release hooks exist, off by default (`config/backrooms_oosna.json`). Guidance: the Lattice wind changes pitch and volume with distance and a faint wind sounds from his direction (range 1500). `/backrooms go oosna` (operators, typed word, not tab-completed). Test `OosnaClientTest` passes (den, exactly one Oosna, cannot be killed, notices and glows, stays put, player unhurt); stills viewed. **[DEFAULT]** all geometry numbers, a 3-block landing pile, vanilla breakable bars and door, glow formula, wind range. **Not done / not verified:** sound never heard; not played by hand; the two Oosna papers are NOT in the game (draft in `docs/plans/lattice-oosna-papers-draft.md`, awaiting the author's go-ahead).
- **Changed (9 Dec, Clock Guy redesign; Lattice, secret, spoiler):** **[ANSWERS 9 Dec: "base it off. A circle with an outline with an L in it. With the sides shaded dark grey. High quality model, with the T at the top a two black blades. High quality arms and legs, with elbows and knees, and a custom walk animation"; body = thick disc with a grey rim (Rec.); T = crossbar with blade ends (Rec.); walk = stiff, unsettling stride (Rec.); "The drawing should not be incorporated into the design. The blades should not be curved."]** The pencil look is gone: a clean round outline, a plain upright L, smooth dark-grey shading from the sides in (the back is shaded more evenly), flat dark-grey rim, limbs and joints, flat black blades. The T is a short stem and bar with a straight, flat, tapering black blade at each end (no curve or tilt). Arms (6+6) and legs (7+6) have shoulder/hip, elbow/knee joint knobs and an outward foot. Walk: knees bend as the leg passes then lock, thighs swing in a snapping wave, arms swing opposite with bent elbows, the body drops onto each step and rocks and twists a little. Still frames 994-995 viewed from the side; sound/hand play untested. **[DEFAULT]:** limbs dark grey, the three sizes kept, the cord on the big one kept, kind 1 now also has the T.
- **Added (9 Dec, Clockwork Suburbs stage 1: jobs and hats; plan `docs/plans/clockwork-suburbs.md`; the town itself is NOT built yet):** `clock/Occupation` (33 jobs, 12 hat styles), a synced saved `Job` on `ClockManEntity`, hats in `ClockManModel` (police cap, security cap, military helmet, firefighter helmet, medical cap, postal cap, hard hat, chef's hat, cashier's visor-cap, straw hat, beret, flat cap) drawn as children of the head so they rock with it and **cover the stem, bar and blades (blades hidden under a hat; jobs with no hat keep the bare propeller)**; flat colour swatches painted by `tools/clock_hats.py` (called from `make_clock.py`); test `ClockHatsClientTest` (stills only). **[ANSWERS 9 Dec]** Oosna in the suburbs: the Clock Men **worship him and ignore the player** (only attacking him is punished); Momo follows the player in: **soldiers fire on her, everyone else flees**; Oosna follows you through the crack; surrender = a way to give yourself up to police so they arrest rather than shoot.
- **Added (9 Dec, Clockwork Suburbs stage 2: the first town; plan `docs/plans/clockwork-suburbs.md`):** `clock/Suburb` + `SuburbData` build the Clock Dimension town one 64 x 64 cell at a time round players (about 110 ms a cell, a hitch to be optimised): roads with yellow dashes, sidewalks, streetlights, a town centre (cells within 1 of the origin: shops with awnings, counters, shelving), parks with ponds, playground and benches, four-lot residential cells (two-storey gabled, flat-roof and one-storey houses, garages with a car, stairs, furnished rooms, trees, fences, some pools), gated estates (one big house in a walled lot) and a first military base (fence, barracks, garage, warehouse, guard post); cells past 23 out stay open grass. **Custom blocks (tools/make_suburb.py; the biome tinted vanilla grass and leaves grey): `suburb_grass` (Lawn), `suburb_foliage`, `street_lamp_pole`, `street_lamp` (light 15).** With a hat the propeller is removed and the hat sits straight on the head **[ANSWER 9 Dec]**. Wandering clock guys now get a random job. Tests: `SuburbClientTest`, stills only. Not done: tunnels, hospital/school/police interiors, schedules, AI, police/military behaviour, anomalies, audio, density of lots (houses touch), photo-style blocks.
- **Added (9 Dec, Clockwork Suburbs stage 3):** the **police station** at the town centre (blue and white, iron door, front desk, offices, four holding cells, cruisers parked behind), the **utility tunnels** (a lit 3 x 3 passage under every street at y 55-59 with pipe runs, and **manholes**: iron trapdoors flush in the road with ladders down, one every 32 blocks), more room between suburban houses; stills in `SuburbClientTest`. Not built: military tunnel network, locked doors, estate hidden entrances, curved streets.
- **Fixed/Changed (9 Dec, Clockwork Suburbs):** the police station and shops no longer have a 4 x 3 hole round a 1-wide door (only the door is open; wall or glass fills the rest). The utility tunnels use **custom blocks** (`tunnel_wall`, `tunnel_floor`, `tunnel_light` light 15, `tunnel_pipe` along either axis; tools/make_suburb.py) instead of vanilla concrete, sea lanterns and iron bars.
- **Added (9 Dec, Clockwork Suburbs: tunnel detail; `clock/Tunnels`, 21 more custom blocks via tools/make_suburb.py) [ANSWERS 9 Dec: pipes/trays/valves/boxes, signs and maintenance gear, rooms off the tunnel, water/grime/wear; branches, junction rooms and dead ends; maintenance workers with hard hats AND security, with rooms to hide from security in]:** the corridors now carry a pipe run (sometimes two), a cable tray, panels, valves, vents, arrow and warning signs, hazard stripes, puddles, drains, rust, moss, crates and the odd dead lamp; every street tunnel has **two rooms** (pump room, transformer room, workshop, break room, storage, or a hiding room, marked as `tunnel_hide` landmarks for the security AI) and a **side branch** (a pillared junction chamber, or a dead end blocked with crates). **Not built yet:** the maintenance crews and security guards in the tunnels, and the hiding behaviour (needs the NPC stage).
- **Added (9 Dec, Clockwork Suburbs stage 4: residents and their day; `clock/ClockSchedule`, `SuburbData` points) [ANSWERS 9 Dec: saved records per building; 40-minute day with lamps on at dusk (lamps not yet switched); break-ins: 75% call the police, 20% fight back, 5% shoot; the old wanderers are replaced by residents]:** the builder records door points (homes, shops, police station, base gate, estate gate, parks); near players one resident is made per unclaimed home (claims saved), with a job and a workplace picked from what stands near the home (shop jobs, police, soldier at the base gate, security at the estate gate, park crews, or unemployed). One town day is 48000 ticks (2000 a hour, starting at 07:00; personal shift of up to an hour). Day goal: home (indoors) 20:30-06:30, to work 06:30-08:00, at work 08:00-17:00 (police, soldiers and park crews walk rounds), evening in a park or home; they open doors; stuck for about four seconds out of sight they are stepped to their target. `ClockSchedule.hourOverride` is a test hook. Test `ClockTownClientTest`: 13 residents appeared near the player and 5 of 6 with workplaces were at work at noon (the sixth still walking). **Not built:** lamps switching at dusk, shops closing, police/soldier behaviour (patrol reactions, break-ins, arrests, gunfire), mortality and panic, hiding from security, more workplaces (offices, school, hospital...), maintenance crews.
- **Changed (9 Dec, README):** on the author's word (**[ANSWER 9 Dec]** "You can mention the lattice, oosna and the clock guys in the readme. Please do.") the README now names the Lattice, Oosna and the clock guys (new section before Creatures, a Beta 1.1 row bullet, a Creatures link). The Collective stays secret. CLAUDE.md section 6 still lists them as secret; not edited.
- **Added (9 Dec, the Clock Dimension; Lattice, secret, spoiler):** **[ANSWERS 9 Dec: "inside of a chest in oosnas den there should be a block called something along the lines of Shielded Anomalous Alloy. When placed it gives off a hum. It glows a bit too. But when broken, it opens up a crack which you can enter to the next dimension, the clock guy dimension. called Clock Dimension. If you go inside, its walking 3d clock men in a flat cement plane. It will be further developed in update 1.2 or update 1.1.01"; chest **outside the cage, in the den** ("Add tables and random clutter and items inside the den"); crack opens at the block's spot, walk in (Rec.); a crack leads back to the Lattice den (Rec.); first version = flat cement plane plus a handful of walking clock guys (Rec.); "rename Clock Men to Clock Guy"; "make the clock guys exactly like the photos"; "Remove the black and red texture from oosna. It should be pale."]** `clock/ClockBlocks` (`shielded_anomalous_alloy`: pale steel shell round a violet core, light 5, breaks in 4 hardness and drops nothing; hums now and then on the client; broken by a player it is replaced by `clock_crack`, a no-collision permanent block you walk into), `ClockDimension` (`backrooms:clock`: flat generator, bedrock under 63 layers of light-grey concrete, soft grey fog; arrival (0,64,0), a return crack 5 blocks away; the crack remembers where you came in and puts you beside it, or at Oosna's door if unknown; 3 s cooldown; a survival player who entered from the Lattice and dies here wakes in the Lattice), `ClockManEntity`/`ClockMen`/client `ClockManModel/Renderer` (player-facing name **Clock Guy**, internal ids `clock_man` kept), `tools/make_clock.py` (textures, sounds). Clock guys, after the author's pencil sketch: a round body (outline circle with a handwritten L on the front, shaded in with pencil hatching on the back) on two long thin legs ending in outward feet, thin arms from the sides, a bar on a stem above; three kinds as in the sketch (middling circle with bar; big circle, short wide legs, no bar, a thin frayed line from the right hand; small circle, long legs, high bar). They wander (about seven near each player, none beyond 90 blocks), turn to look at players, tick softly, and cannot hurt or be hurt. `/backrooms go clock` (op, typed only). The Clock Dimension counts as a backrooms level (no thirst there: **[DEFAULT]** rate 0). Oosna's den now also has four pale tables with pots and cobwebs, barrels, two ordinary chests of odds and ends, a heap of bones with a skull, and the special chest at rx 25, rz 9 holding exactly one alloy block. Test `ClockClientTest` passes (chest holds one alloy; breaking it leaves a crack; stepping in lands in `backrooms:clock`; a return crack stands there; seven guys wander; the way back lands in the Lattice, no loop); stills viewed. **Not done:** the clock guys do nothing yet (1.1.01 or 1.2); the scribble over the right figure's legs in the sketch is not drawn; sound never heard; not played by hand. **[DEFAULT]:** all numbers, the hum as an occasional sound (not a true loop), the crack being permanent, the shell look.
- **Changed (9 Dec, Oosna face and torso; Lattice, spoiler):** **[ANSWER 9 Dec: "the torso has no glowing part. Make the mouth a blank expression, and I want to see the eyes"; "The torso on oosna needs to be pale. No glowing part. And the pants can be a darker shade too."]** The ember belly glow is removed completely (glow layer and `oosna_glow.png` deleted; the belly slit is pale); the mouth is a flat closed line; the eyes are small, normal human eyes, entirely black (narrow almond, faint lid crease; **[ANSWERS 9 Dec: "Not cartoony eyes. The eyes should be like normal eyes, except black."; "Make the eyes much smaller, like on an actual humans face."]**; hair cap made 2 px tall so it no longer hides them; the face is only 6x7 px, so the eyes are about one pixel across); the trousers are a darker dusty grey. Eyes seen in a still; sound/hand play untested.
- **Changed (9 Dec, Oosna pale):** every dark or red part of Oosna's texture is now pale (trousers, scar, stub end, belly-slit lips and cracks, mouth, hair is ash brown); the ember glow of the slit (separate emissive texture) stays.
- **Changed (9 Dec, Oosna's look and den; Lattice, spoiler):** **[ANSWERS 9 Dec: "Fix his hair. Make it look realistic with texture. Make his chest and torso pale too. Remove the mustache. Make his tentacles pale too. Texture his body more."; "Three sides of the cage should be bars, and there should be a solid block ring around the door. The other side should be the wall of a column or side of an obelisk. Remember, this is on the inside of an obelisk, so no lighting."; "add carvings of these clock guys on the walls" (sketch: a stick figure with a bar over its head and a round clock body marked L; back view shaded in)]** `tools/make_oosna.py`: pale skin, torso, ribs and tentacles (the dark rib and chest shadows softened), fine skin grain (pores, mottling, creases, flush patches, flakes, tiny scales on the tentacles), strand-by-strand brown hair with a sheen and a few grey strands, and the dark band under the nose (the "mustache") removed. `OosnaDen`: the cage's west face keeps bars with a solid Lattice-block ring round the door, the north and south faces are bars, the east face is the obelisk's own solid wall; the three flickering lights are gone (no lighting inside an obelisk; the notice-stutter code is removed too). Clock men carved (front figures on the north long wall, back figures with a filled body on the south wall; three each, 7 blocks wide, an inner layer cut out with black concrete behind). **[DEFAULT]** the pixel designs, their places (rx 27, 18, 10) and the black backing. Seen in `OosnaClientTest` stills; the carved figures are crude at block size and not easy to read from the corridor. Sound still not heard.
- **Changed (8 Dec, RDD Tier 1 core and the 1.0.02 date):** **[ANSWER 8 Dec: "For the rudimentary version, use amethyst. For every other version use anomalous alloy"]** the Tier 1 Unstable Reality Core (`rdd_core_1`) is now made with an **amethyst block** in place of the Anomalous Alloy, so a new player no longer needs tier 3 research for it (the deadlock is gone); the Tier 2 and 3 cores still use Anomalous Alloy. Edited in `tools/make_rdd.py` and the recipe JSON only (the script's other outputs are out of date, so they were not regenerated). Not play-tested. The 1.0.02 row is now dated 5 Dec **[ANSWER 8 Dec, Rec.]**. RDD destinations stay Level 0 plus the rare misfire **[ANSWER 8 Dec: "Not yet"]**.
- **Changed (8 Dec, spoilers and README clean-up):** on the author's word ("Remove all mentions and refer to it as a secret level. However, the collective option still pops up in /backrooms go"; "Yes, fix all"). The README's Beta 1.0.02 row and intro now say "a secret level"; `/backrooms go` no longer suggests `collective`, `dreamworld`, `lattice` or `dream_*` (they still work when typed; one hidden word argument). Stale README numbers brought to the code: atrium weight 1, stockrooms 1 section in 10, Momo's config table (configVersion 6, 600, 0.4, 0.35, 0.25) and her two looks, Fisher Mill Momo x1.6, perception 5 to 8 minutes in the Mill, her pictures 1 in 5 (tunnels) and 1 in 12 (main level). **Left alone:** the 1.0.02 row's date; the \"ten encounters\" wording is correct (SURVEILLANCE is the tenth **[ANSWER 8 Dec]**). Also left alone: the 1.0.02 row's 3 Dec date. HANDOFF.md stays off `main` **[ANSWER 8 Dec, Rec.]**. The Lattice keeps its thirst as is **[ANSWER 8 Dec: \"Keep it as is\"]**.
- **Added (8 Dec, The Wallflower; secret-level creature, spoiler):** on the author's word (name "The Wallflower"; "Rare"; can kill, with a jumpscare; copies blocks and paintings; Ambusher), reworked the same day **[ANSWER 8 Dec: awake = "tall figure form, with the block looking almost unfolded on its back"; crouch = "Creep while unseen (Rec.)"; run = "Stiff, wrong gait"; "Two thin legs"]**. `collective/WallflowerEntity`, `Wallflowers`, `CollectiveEntities`, client `WallflowerModel/Renderer/RenderState`, `tools/make_wallflower.py`. **Forms:** hidden (invisible itself; the world holds a pillar of the wall's own block, or a framed photograph `col_momo_photo`); crouched (the block drawn on two thin legs, creeping slowly toward the nearest player within 26 blocks while nobody is looking, and freezing back into a wall the moment someone is; photos never creep); awake (the tall faceless wallpaper-coloured figure with the block unfolded on its back as a panel and two open flaps, stiff snapping gait with locked knees and a ticking head). It wakes at 3 blocks, after a 4 s stare, or when the false block is struck or broken; it then chases (30 HP, speed 0.24, damage 4), and after a strike or losing the player it slips away unseen and re-hides 24 to 48 blocks off; a 2-minute rest before it ambushes the same player; despawns after 60 s with no player near. Spawn roll in the Collective only: per player every 2 s at 1 in 1800 (about one meeting an hour), 28 to 48 blocks off, one per area. Seen-ness uses its own sight line (vanilla `hasLineOfSight` wrongly said no). **[DEFAULT]** all numbers and the placeholder vanilla sounds. Its kill sends the death jumpscare. Test `WallflowerClientTest`: hides, creeps toward a player who looks away, freezes when looked at, wakes, kills (viewed: the block on legs and the unfolded figure; the back view landed in a wall). **Note:** it strikes once and flees if nobody is watching, so a full-health player is not killed by a single ambush; a player who keeps watching it is hit again. Sound never heard; not played by hand. Plan: `docs/plans/collective-mimic.md`.
- **Changed (8 Dec, Momo and jumpscares):** **[ANSWER 8 Dec: "Momo kills instantly on touch, always"]** after Momo's attack lands, a survivor-mode player dies (totems do not save them). **[ANSWER 8 Dec: "They look wrong"]** the death jumpscare is drawn on an opaque base, with a milder red flash and tilt, and the face placed per creature. **[ANSWER 8 Dec]** the Fisher Mill Lifeform now grabs, lifts and sinks you away, then fades to black (5.2 s). Test `JumpscareClientTest` passes; frames viewed; sound not heard.
- **Fixed (8 Dec, Collective):** Christmas trees are three blocks tall (`col_potted_tree`, `_mid`, `_top`; a tapering fir of thin tiers with baubles, lights and a star; was one solid-looking block). Exit doors are two blocks tall (`col_exit_door`, new `col_exit_door_top`) and walking into one takes you out to Level 0 (`CollectiveExitClientTest`: the walk-in works; no leaks found in the stairwell shell). Old one-block trees in built cells keep the old top block. **Not found:** the "holes in ceilings and walls by the exit of each zone": the author was asked and has not said where.
- **Changed (8 Dec, creative tab):** **[ANSWER 8 Dec: "One tab, gaps and header items"; secret levels "Yes, with their names"]** the Backrooms tab groups blocks by set, each set starting on a new row with a Set Header item (`tab_header`, per-set model `header_<id>`) and a row of blank gap items; `TabLayout`, `tools/make_tab.py`. `ItemsClientTest` still checks every block is in the tab. Not hand-checked beyond screenshot.
- **Changed (8 Dec, Dreamworld comfort rework, from the author's twelve photos):** on the author's word ("Base the dreamworld more off of these photos. Make it more comfortable"). Answers: use photos 2 (wind farm and glass building), 3 (poppy field and long white building) and 4/6 (mown-striped lawn and the Bliss hill); comfort = softer, warmer light and sky, less empty and eerie, gentler sound **[ANSWER 8 Dec]**; rework the eight areas in place (Rec.); keep the slits and the hole, drop the rest of the eeriness (Rec.). Done: softer, warmer light, sky and fog (`dimension_type/dreamworld.json`, `biome/dreamworld.json`); Village Hills turf now mown in 6-block light/dark stripes, lamp posts and a pot at hill houses; the Poppy Line field is denser (poppy chance 0.44); wind-farm turbines taller (75-105) and sparser (`turbineSpacing` 110 to 150, **[DEFAULT]**); the hourly chime is off (`Dreamworld.chime` left in, unused); a new soft wind loop `ambient.backrooms.dreamworld.breeze` (synthesised in `tools/make_dreamworld.py`, volume 0.55 **[DEFAULT]**, never heard) with subtitle "Soft breeze". `DreamworldClientTest` passes; screenshots reviewed. **Not done:** no real Bliss terrain hill (it would break seams with built cells); cells already built keep their old look until the world is reset; the black-windowed houses were kept (they match the photos); no bigger glass pavilion, benches or furniture yet.
- **Added (8 Dec, thirst and stamina everywhere):** on the author's word ("Add the thirst bar from the parking lot to every level in the backrooms, and add a stamina bar too"). **Thirst** now runs in every backrooms level, at a rate for each (seconds per point; **approved 8 Dec**): Level 0 24, poolrooms 36, Fisher Mill 20, Potholes 10, Motion 30, Collective 24, Dreamworld 60, Lattice 24; the Parking Lot keeps 12 with its fog and heat. At 0 it does what it did in the Parking Lot (slowness, then a point of damage every 5 s) **[ANSWER 8 Dec: same as the Parking Lot (Rec.)]**. Almond Water, Almond Milk and the pool drinks restore it as before. **Stamina** (new, `vitals/Vitals`): 100, sprinting costs 12 a second, a jump 8, swimming 6 a second, +15 a second back when none is spent, half speed while thirst is under 25; at 0 you cannot sprint until it is back over 20 (and swimming drags). Both bars (`vitals/client/VitalsHud`, stacked above sanity, not shown in creative or spectator, not outside the backrooms) replace the old Parking-Lot-only thirst bar. Thirst and stamina are now synced to the owning client as attachments. Numbers in `config/backrooms_vitals.json`. Test `VitalsClientTest`; `Level1ClientTest` still passes. Not played by hand. Note: the Lattice has no way to drink, so a trapped player there will eventually be hurt by thirst (24 s a point, about 40 minutes to 0) **[consequence of the author's choice to include it]**.
- **Added (8 Dec, more papers):** 122 new lore papers on the author's word ("way more notes to each level", "about 15 each", "Mix of both", "Free hand"): about 15 for each of Level 0, the poolrooms, the Parking Lot, the Fisher Mill, the Potholes, Motion, the Dreamworld and the Collective (written in `tools/stories_more_a..d.py`, generated by `tools/make_stories.py`; 202 in `Stories.java`, 242 papers in all). Appended at the end, so papers already read keep their numbers. Collective papers: the archive plus survivors' scraps; Dreamworld papers: DSR and wanderers disagreeing. **The Dreamworld's papers lie on the ground:** a new custom block `dream_paper` (`DreamPaper`, flat sheet, take it with right-click, gone after) set about 1 cell in 10 (**[DEFAULT]** `DreamBuilder.PAPER_ODDS`) on firm ground; `Lore.DREAM`, `Lore.pick`. `/backrooms papers` lists the Dreamworld under "???" like the Collective (**[DEFAULT]**). Test `MorePapersClientTest`. Not played by hand; the Lattice's own ten-page note is NOT among them.
- **Changed (8 Dec, the Lattice note):** `docs/plans/the-lattice-note-draft.md` rewritten to match the finished Lattice (12-wide beams every 48, flat colours, slats, plates, the route, the black block). Still a draft: not approved, not placed, not in the game.
- **Added (8 Dec):** the Dreamworld dimension (`backrooms:dreamworld`): eight areas (Village Hills, Sky Platform, Cornflower Corridor, Wooden Room, Lonely Houses, Poppy Line, Overgrown Halls, Wind Farm City) with no creatures, chained by slits, a random fall from the Sky Platform, a terraced hole back to Motion, 31 new `dream_*` blocks, `config/backrooms_dreamworld.json`, `/backrooms go dreamworld` (op), a gametest. Not yet reachable from Motion.
- **Added (8 Dec, custom blocks v2):** a full Dreamworld wood set (log, stripped log, planks, stairs, slab, fence, leaves, breakable sapling; recipes), rare lone dream trees (leaning trunk, a few arms, leaf pads) that also grow from the sapling, a plant set (short and tall grass, poppy, cornflower, wildflower, dreambloom), railings, hanging lamp, post lamp, strip light, green glow. All from `tools/make_dreamworld.py`. The wood set has no door.
- **Changed (8 Dec):** Dreamworld railings, panes and fences are re-joined after every cell is built, including across cell borders, so rails now run as one; the grass, leaves and turf colours are toned down to a more natural green.
- **Added (8 Dec, Motion):** the hole to the Dreamworld, modelled on the author's two photos: a huge crater (46 blocks across each way) of one-block green rings that steepens into a 5-block-wide shaft going down to the bottom of the world, in Motion cell (2, 1). Falling down the shaft lands you in the Dreamworld's Village Hills. Only cells built from now on get it; test `MotionPitClientTest`.
- **Added (8 Dec, Motion):** the Animated King (`KingEntity`, an `AnimationEntity` with its own texture, variant 3, from `tools/make_animations.py`): he sits before the throne, cannot be hurt, never moves; right-click him and he offers "a little game" and the trial (`Level94Trial`) begins: three nightmare rooms built underground 70 blocks west of the castle's middle (`Y0` 8): **the wrong way** (a 40-block corridor; walking forward loops you back to the start, six loops fail; the way out is behind the start), **the copy** (a tiled room where a cartoon figure mirrors you through the room's centre; meet it and you fail; the door is at the far corner; 150 s limit), **the dark** (darkness, pillars, a 30-second countdown, one candle). Fail = the King lunges (his jumpscare) and you die; pass = flash, beacon sound, and you land in the town or another main level (Parking Lot, poolrooms or back through the door). The rooms are built only from custom blocks (`l94_trial_wall`, `_white`, `_black`, `_floor`, `_pillar`; the candle at the end is the castle's candelabra), unbreakable. New block `l94_gate_bars` (Castle Gate, see-through, solid). **[DEFAULT]** the room designs, timings and the farewell line (the author chose only "three nightmare rooms"). Test `MotionKingTrialClientTest` (steps through all rooms by teleporting; not played by hand).
- **Added (8 Dec, Motion):** Male Deathmoths (`DeathmothEntity`, model/renderer, `tools/make_deathmoth.py`): person-sized grey moths with an eye painted on each wing; flying (bee-style navigation), they drift toward any bright light (block light 11+) and circle it; come within 10 blocks of their light and they attack (5 damage, blindness for 3 s); gone at dawn. **Smilers** also appear in Motion at night, in the dark only (block light 3 or less), one at a time, and vanish at dawn. Both are rare **[ANSWER 8 Dec: "Rare and scary" (Rec.)]**: **[DEFAULT]** odds `MOTH_ODDS` 150 and `SMILER_ODDS` 300 per two seconds of night per player (about 19 moths and 4 Smilers in 3000 rolls in the test); vanilla phantom sounds for the moths (unheard). Test `MotionNightCreaturesClientTest`.
- **Added (8 Dec, Motion):** rare weather by day (`Level94Weather`): **Clayfall** (fat blue clay droplets, harmless) and **Snowstos** (a warning first: a bell tone and "the sky has gone flat and white", 30 s later a snow that isn't snow; anyone under open sky is slowed, nauseous and chilled until they get under a roof; falls 90 s). **[ANSWER 8 Dec: "Rare" (not Rec.)]**; **[DEFAULT]** the numbers: a 1 in 5 chance each morning of one event, 2 in 3 Clayfall, starting 30 s to 4 min in, none at night, ending at dusk. Rendered with particles only (no sky or fog change yet). Test `MotionWeatherClientTest`.
- **Added (8 Dec): The Lattice** (secret; `lattice/`, `tools/make_lattice.py`, dimension `backrooms:lattice`; spec `docs/plans/the-lattice.md`). A bright white-and-gray void, no ground, a cubic lattice of 12 x 12 beams every 48 blocks (changed 8 Dec on the author's word: 12 wide, flat solid colour with no texture, denser fog: fog now starts at 0 and ends at 70 blocks; then a few shades darker on the author's word: white about 206, gray about 104, slats about 200) in black, white and gray (custom blocks `lattice_black/white/gray`), slatted panels in some cells (`lattice_slat`), now and then a numbered plate on a beam (`lattice_plate`, digit 0-9); the player walks on the beams; hazy white fog; built a chunk at a time round whoever is in it; falling off the bottom lands you back near the top. Sound: a slow **hollow wind** loop (`ambient.backrooms.lattice.wind`, synthesised; never heard). **The way in** (`LatticeRoute`): per player, strict and consecutive: Overworld (the RDD portal's misfire) > The Collective > Level 0 > Fisher Mill > Potholes > The Collective > Level 0 > Motion > the Dreamworld; any other arrival resets it; dying and reloading do not (death restores the saved progress); finishing it is kept until you are taken (**[DEFAULT]**). **The black block** (`LatticeCoreEntity`, a pure-black cube with pale edges): floats one block up in 1 in 20000 Dreamworld sections (**[ANSWER 8 Dec]**), **the server only tells players who finished the route that it exists**, a low hum within about 10 blocks (cut as you reach it), the light thins within 6 (darkness effect), touch it and you are in the Lattice. **Trapped:** survival non-operators cannot leave (`BackroomsDims.send` refuses, so portals, teleporters and `/backrooms go` do nothing for them); creative players and operators can; death respawns you inside. Op entry: `/backrooms go lattice`. **Not built:** the ten-page note (a draft for approval is in `docs/plans/the-lattice-note-draft.md`), its placement, the black block's emissive glow, plate meaning, config. README/versions row only at release ("a secret level"). Test `LatticeClientTest` (route logic, visibility, being taken, trapped/creative, the bottom; not played by hand).
- **Added (8 Dec, Motion):** the Robo-Men (`RoboManEntity`, `tools/make_robomen.py`): two steel guards keep the castle gate by day (the custom Castle Gate bars across the way in, set at `castle + (3, CONE_R - 2)`); come within 9 blocks and one raises a hand and warns (about 2.5 s, a short line on screen), stay and it hits (60 HP, 9 damage, never leaves a 14-block leash, walks back to its post). At night the bars go and the guards stand down. None roam the town or hills. Spawned by the tick when a player is within 64 blocks and fewer than two are present, so older built castles get them too. Sounds are vanilla iron-golem sounds (**[DEFAULT]**, unheard). Test `MotionRoboMenClientTest`.
- **Changed (8 Dec, Motion):** the fun-house is now underground (ground floor 22 blocks below the surface), entered by a ladder shaft with a low red rim in the mountain's hollow, then a passage to the foyer; the hollow above is empty again. Motion also has its own day/night clock now (`backrooms:motion`, 20 minutes round, shared, always running; dusk and dawn are the vanilla day timeline's); `tools/make_motion_clock.py`. The crater hill no longer gets a house.
- **Added (8 Dec, Motion):** house exits: about one in eight of the odd doors in houses (themselves about 12% of houses) now leads to the Parking Lot or the poolrooms instead of back the way you came (fixed by the door's position; `Level94.exitKind`). Not to the Fisher Mill or Potholes (they need a portal link), nor the Collective (secret). Test `MotionExitsClientTest`.
- **Added (8 Dec, Motion):** a fun-house inside the castle's mountain (`Level94FunHouse`): two floors of 3 x 3 rooms (ball pits, an animation studio with a miniature of Motion on a table, crawl tunnels, a climbing frame, giant toys, rooms inside rooms, a hall of arches, a stage, a foyer), stairs between the floors, the rope ladder reaching both floors and on to the throne room; new blocks `l94_foam_*` (4 colours) and `l94_ball_pit` (slows you, knee-deep). The old lanterns on posts in the hollow are gone. Cells already built keep the old empty hollow. Test `MotionFunHouseClientTest`.
- **Changed (8 Dec, Motion):** the castle's cone is now a transparent mountain (`l94_mountain`): invisible beyond about 32 blocks, fading in through three glass stages as you come within 10, 20 and 32 blocks (`MountainFade` sets each sector of the shell from the nearest player). Cells already built keep the old mirror cone. Test `MotionMountainClientTest`.
- **Changed (8 Dec, Collective):** the Christmas tree is now a real two-block-tall tree (`col_potted_tree` + `col_potted_tree_top`) with needles, tinsel, baubles, fairy lights and a star. Existing worlds keep the old one-block tree, so those show only the lower half. The red emergency lights now sit flush on the wall instead of a block out. New test `CollectiveDecorClientTest`.

### Clockwork Suburbs, stage 5: the law (Beta 1.1, in progress)
- Added `ClockLaw`: hurting or killing a resident makes the player wanted (2 min); police within 40 blocks chase, tase (slowness + 1.5 hearts, 2 s cooldown) and arrest into a holding cell; crouching still near police surrenders; held 45 s, then released at the station with items kept. Residents nearby panic and flee.
- Soldiers: standing in a base gets a bell warning after 3 s, then 3 more seconds later 3-heart gunshots every second from a soldier with line of sight. [DEFAULT numbers]
- Clock men are now mortal. Police cells register "cell" points (new towns only).
- Not yet: locker confiscation on death by soldier, the 75/20/5 break-in reactions, Momo/Oosna reactions, panic visuals.

### Life Form and momoling visual overhaul (unreleased)
- Changed: the Life Form (`SlimeWalkerModel`, `tools/make_blob.py`): same part names, pivots, hitbox and animation; added organic overlapping swellings (waist, chest, uneven shoulders, back ridge, neck, cranium, jaw, bicep/elbow/wrist, thigh/knee/calf), chest folds, a thick leaning neck, a left arm longer than the right, five- and six-fingered hands with bending fingers (the two unlike), splayed four-toed feet; new pale grey/off-white skin texture with dark discolouration, cracks, creases, per-part shades, darker wet skin at joints, and a mucus coat painted as texture only (no render layer) [ANSWER 14 Dec: texture-only wetness].
- Changed: momolings (`MomolingModel`, `tools/make_momoling.py`): same idea, more unsettling [ANSWER 14 Dec]: unequal bulging eyes, a wider-than-face wet grin with teeth, drool, long thin neck, two unlike vestigial wings, belly sag, jointed taloned toes, waxy veined wet skin.
- Added: `LifeformLookClientTest` (photos in `screenshots/lifeform/`).
- Changed [ANSWER 14 Dec]: momolings made to resemble the new Momo: dark eye sockets with grey-white eyes and big black pupils, layered bangs and long ragged hair strands, gaunt ribbed body, brown scaly brick-pattern legs (replaces "leave them as they are", HANDOFF §4).
- Changed [ANSWER 14 Dec]: momoling eyes now flat in dark sockets (no popping out) and the smile is painted thin and wide like Momo's (the lip slab and drool are gone); made cuter than Momo with equal round eyes with sparkles, pink cheeks and softer sockets.
- Changed [ANSWER 14 Dec]: momolings are now Momo's own model (`MomoParts`: layered head, long neck, plucked-bird body, wing stubs, bird legs) made smaller, chubbier and softer: wider body, bigger rounder head, short thick legs, flattened round eyes, pale warm softened texture with pink cheeks (`tools/make_momoling.py` now derives `momoling.png` from `momo.png`). Replaces the earlier hand-built momoling box model.
- Changed [ANSWER 15 Dec]: den momolings are now 0.25 to 1.25 blocks tall (was 0.25 to 0.75).
- Changed [ANSWER 14 Dec]: the Life Form's third leg is now shorter, crooked and out to the right side, hung low on the flank and barely taking weight (the other two legs and the gait are unchanged).

## Beta 1.0.02 "Fixes", 5 Dec 2026

Fixes to the Momo update: Too Hood plays, the research computer and the RDD are easier to use and say what they're waiting for, the Collective's mines and void are patched, and her paintings turn up more often.

### Added

- **Her paintings**, on the Collective's main level: 1 cell in 12 of the wards, institutions and concrete halls hangs a framed photograph of her at eye height (the same pictures, the rare tongue-out one still 1 in 200; strike one and she comes; the mines, plaza, cistern and pillar hall have none)
- A tape whose audio can't be decoded now says so in the log, and every song the mod ships is decoded in a test
- **The research computer**: RDD CONTROL can be used from the keyboard as well as the mouse (O switches it on and off, up and down move POWER, right and left move FIELD), and says why nothing is happening when it's switched on with no power, or when a stage is held short of the power it needs to go on
- **The Ouroboros Sector's sound, rebuilt**: a working construction site that goes on whether or not you're near it. 105 takes in 24 kinds (nails into timber, hammer blows on sheet steel, beams and pipe, the sledge and the chisel on concrete, hammer drills, wood and metal drills and a driver, circular and hand saws, an angle grinder, welding, a compressor, generators, fans and a hum, and pipes, tools, boards and chains dropped), each baked at six distances (close and across the hall, in a tight room or on the big floor, far off, and behind a wall). The game picks the one to play from the real distance, the blocks in the way and the room; a drill's two takes (clear and muffled) are mixed by the walls as you move. Nothing is ever pitch-shifted or played in a loop of one take. Up to nine posts on every floor (nailing, concrete, metalwork, a drill, a saw, a welder, a compressor and generator, a yard where things get dropped, a ventilation hum) each keep their own time, worked out from the game clock, so the site is the same for everyone and carries on while you're elsewhere; each generator and fan runs for its own long stretch and some are cut off
- The workers' own hammering (on concrete, insulation or scaffolding steel), their saw and torch, and what they drop now go through the same system, so they're heard from where they are, through the walls between
- `config/backrooms_site_audio.json`: volume, how busy the site is, how far sound carries, how much walls muffle, the most voices at once, workers' sounds on or off

### Changed

- **Her paintings**, down in the Collective's tunnels: 1 cell in 5 now has a framed photograph of her on a wall (was 1 in 8)
- **The RDD**: switched on from nothing (no power and no field set), it starts at full power with the field matched; the sliders still change it
- **The RDD**: held short of the power its last stage needs (67%), the window stays a small unsteady one rather than filling the ring as if it were open
- **The Collective**: the void has no tunnels under it any more, and the tunnels of the sectors beside it stop short of it, with rock between
- **The Ouroboros Sector**: its own sound is the construction site above (it no longer has a looping track), and the Ambience slider and subtitles still apply to it

### Fixed

- **Too Hood plays.** Its file held two Ogg streams, which the game's decoder can't read, so the tape fell back to static; it's one stream now
- **The research computer**: the Cassette Burner's text boxes take a click (a left click never focused them, so nothing could be typed to burn)
- **The research computer**: Escape closes the computer
- **The research computer**: the Start button closes its menu when you click it again
- **The research computer**: an icon needs two clicks on itself to open (a quick click on something else before it no longer counts)
- **The research computer**: new windows open clear of the icon names
- **The research computer**: on a small window or a high GUI scale the whole desktop is drawn smaller to fit, where before its windows were squeezed until their buttons were off them
- **The RDD**: walking into an open opening teleports you (it's now also checked every tick against the rift's own cells, not only when the block notices you)
- **The RDD**: if the place it leads to can't be reached it says so instead of doing nothing
- **The Collective**: the timber posts in the mines no longer let the void and sky show round them (the post's block hid the faces of the blocks beside it)
- **The Collective**: a cell's ceiling with a gap in it is patched
- **The RDD**: anyone standing in an open rift's opening is taken through, whether or not a rift block is still in the cell they stand in
- **The Collective**: the void's towers and the walls round it run all the way down to the bottom of the world, with no gap where the tunnels were

### Removed

- **The Collective**: the concrete boxes that hung in the open air of the void (the big open area of towers); only the towers, their drums and the bridges are there now
- **The Ouroboros Sector**: the looping track (hammering and drilling somewhere, a radio murmuring through static), and the four sounds the workers used to make (the hammer, the saw, the torch, the drop)

## Beta 1.0.01 "The Momo update", 2 Dec 2026

Momo is redesigned and starts to think, with cameras, a radio, crying behind the walls, 120 new papers and stories, four very rare tapes and a lot of Level 0 changes.

### Added

- **Two looks**: each Momo is randomly either the new design or her original alpha/Beta 1.0 look with its glowing eyes, half and half; set `look` in `config/backrooms-momo.json` to `"new"` or `"classic"` to always see one
- **Momo thinks.** She remembers how each player behaves and does less of what they've come to expect: a deception engine chooses among holding her ground, stepping closer, turning her back, walking off, watching something else, stopping dead mid-hunt or turning away from it, and searching where you usually escape to; her mood (watchful, curious, deceptive, aggressive, patient, detached, investigative) colours it all
- Every 10-15 minutes in Level 0 (more often in the Fisher Mill) something happens that's only for you: a sound from nowhere, a door that's open (until you reach it), a stretch of hall that isn't quite what it was, a silence, a glimpse of her where she can't be, and with friends a double of one of them or one of them gone from sight
- Ten very rare encounters, each on its own long cooldown
- **Security cameras**: a live black-and-white feed on the research computer's new CAMERAS program, where she sometimes stands right behind you
- A **handheld radio**: static that gets worse near her, numbers in the noise
- Interference on tapes and the PA
- `/momo debug` and `/momo trigger`
- **Her pictures**: framed photographs of her hang somewhere secret (1 cell in 8; one of them, with her tongue out, is 1 in 200); strike one, or one of the printed pictures in the Fisher Mill's basements, and it cries out, and she will come (always to hunt)
- **Crying**: every 5 to 15 minutes, somewhere secret, someone is crying, far off behind the walls: six new recordings (quiet sobbing, crying between breaths, broken whimpers, someone trying not to be heard, harder crying that dies down, and one so faint it's almost the room tone), muffled, echoing and a little corrupted, never the same one twice running, from somewhere you can't see and now and then from two places at once; her old wail still turns up among them
- **Lore**: 120 new research papers, journals, letters and tapes turn up in containers on every level (1 in 9), about the place they're found in, eight of them stories in parts (*Ruth's Diary*, *Night Shift, Station 4*, *The Cartographer*, *Letters to Theo*, *The Lifeguard's Log*, *Field Recordings*, the *Project Threshold Files*, *The Momo Inquiry*)
- The papers you've read are remembered, and `/backrooms papers` shows your progress
- **The RDD Build Guide**: a book of blueprints for every tier, and the same in this README
- **Four very rare tapes** (1 container in 1000): *Christian Dior Denim Flow*, *LIKE THAT (Remix)*, *Armed & Dangerous* and *Too Hood*; each rare tape has its own look
- Put *Too Hood* in one of Level 0's intercom panels and, one time in three, she comes to listen: standing in plain sight at least five blocks off, harmless, nodding her head to the beat while the lights pulse with it, and gone when the song ends

### Changed

- **Momo, redesigned**: the bird-human hybrid rebuilt in Minecraft's boxes, a layered, tapering head with bulging grey-white eyes sunk in dark sockets, a stretched smile and layered bangs under long messy black hair, on a long neck over a plucked-bird body with folded stub wings, long scaled legs and big bird feet with long dark claws (same size, same behaviour; her eyes no longer glow in the dark)
- **Her den**: rob the den and her momolings turn on you at once, but she comes when she likes, anywhere from 5 seconds to 3 minutes later
- *Christian Dior Denim Flow* is no longer found with the ordinary song tapes
- **Level 0**: pits on upper floors drop into the room below
- **Level 0**: atriums and other multi-storey spaces ten times rarer; stockrooms in 1 section in 10 (were 1 in 2) and supply closets five times rarer
- **Level 0**: ways out 1.5 times as common (crawl holes 1 in 14, flickering wallpaper 1 in 4, the odd door 1 in 28, Level 1 stairwells 3.75%, basements 6%)
- `/backroomskit` is now 10 crackers and 10 Almond Water

### Fixed

- **Level 0**: building a new section no longer freezes the game
- **A secret level**: no more holes in its walls, and its open edges built all the way up and down
- A cassette whose file is really another format (an MP3 named .wav) plays; a file that stops decoding ends the tape instead of the game; documents can't open out of range
- **The Parking Lot's stairs**: you no longer hit your head stepping off a stairwell's landing onto the flight up (the ceiling over the landing's edge is opened up); stairwells in Parking Lots built before this are opened up as you come near them
- **The Bacteria**: one whose target slips away while it still has your scent picks you back up (before, it could give up on you at once)

## Beta 1.0 "The First Overhaul", 1 Dec 2026

Level 0 is rebuilt as twelve floors, and the Reality Displacement Device, the research computer and cassettes arrive.

### Added

- **The Reality Displacement Device**, the new way between the overworld and the backrooms: a 9 x 9 ring gate of casing, coils and a core, three tiers, research in the backrooms' labs and survey sites, power, heat, wear, malfunctions and 1:12 travel both ways, drawn as one ring when formed with a rippling window when it opens
- Twenty-three **lab blocks** to build its room with
- **A secret level.** It's somewhere. Finding it is up to you (or read past the spoilers line below)
- **New ways in from the overworld**: a flickering patch of wall in some mineshafts, and a one in three chance to slip through when suffocating in sand or gravel
- **The installation**: an **electromagnetic tower** each side of the ring (required), an optional **cradle** of Ring Frames (a quarter fewer malfunctions), **floor wiring** in three looks
- **The research computer** (tower, CRT monitor and keyboard) with its desktop and programs: RDD CONTROL (on/off, power 0 to 120%, field, readings, emergency stop), CASSETTE BURNER, CASSETTE INFO, DIAGNOSTICS
- **Cassettes**: the **boombox** (heard by everyone near) and the **Walkman** (headphones only)
- Blank tapes (crafted, or in 1 container in 25, 1 in 8 of them with a song: the PA's, or *Christian Dior Denim Flow*, found only on tape), burned from audio files (Ogg, MP3, WAV) or links to Spotify, YouTube and Apple Music (kept as labels)
- Level 0's **PA tape inputs** (1 section in 4) that take over the speakers nearby with your tape, through the static
- **The intercom**: six new songs (Sealed Away, Furniture Lament, Pipes, which is rare, Childishly Fresh Eyes, Heavenly Windows, Into Each Other's Eyes)

### Changed

- **Level 0, rebuilt**: twelve floors stacked from bedrock to sky, of weighted kinds of space (offices, open halls, corridors, atriums, towers and stranger rooms) lining up across sections, with stairwells and shafts between the floors; sections explored before keep their old layout
- **Smooth arches**: the round-arch pieces are true curves, and the poolrooms' tunnels are vaulted with them
- **Power drives the stages** and the **field has to match it**; the rift is now a **yellow glitch window**
- **Dying in any backrooms level** wakes you somewhere random in Level 0
- Stairwells down to the Parking Lot are never cut off by pits, basements or a second floor
- **Crawl holes into the Fisher Mill** are built into Level 0 itself, about one section in twenty (the Full Backrooms Generator no longer rolls mills)
- **The Bacteria are 40% rarer**: about one every 14 minutes instead of 8
- The Fisher Mill's blocks, items and sounds are renamed from `mill_*` to `fisher_mill_*` (worlds with the old ones still load them), and `/backrooms go mill` is now `/backrooms go fisher_mill`

### Removed

- The intercom's Furnished Dead End taken out for now, and no chime
- The Electromagnetic Sensitive Block can't be crafted any more (old rifts still work)

## Alpha 1.15.02, 25 Nov 2026

Momo is much rarer in Level 0.

### Changed

- Momo is four times rarer in Level 0: about every 15 minutes instead of every 4 (her false sightings are rarer by the same amount); the Fisher Mill, its basements and her den are unchanged, and so is what she does once she's there

## Alpha 1.15.01, 25 Nov 2026

The intercom plays in step for everyone.

### Changed

- The intercom's broadcast is the same for everyone: come into Level 0 mid-song (or come back in) and it picks up at the point the broadcast is at, instead of starting the song over

## Alpha 1.15, 25 Nov 2026

Intercom speakers in Level 0, calmer weather in the Parking Lot and a better flashlight.

### Added

- **Intercom speakers** in Level 0, about ten to a section, high on the walls, all on one line like a building's PA: they play four tracks (All That Follows Is True, Furnished Dead End, Old Home Not Yet Built, Still Life) in random order, a chime before each and 20 seconds to a minute of quiet between
- You can hear the intercom anywhere in Level 0: clear near a speaker, quieter the further you get, down to a whisper
- The deep poolrooms: more walled-off halls (walls between the piers of the bright halls, the round-pillar halls and the waterpark, with doorways)

### Changed

- In the Parking Lot, heat spikes and fog come **20 times rarer**, blackouts **5 times rarer**
- The flashlight lights a pool just ahead of you, fading along the beam, instead of a bright spot wherever the crosshair lands

### Fixed

- The deep poolrooms: no more wall fittings floating in mid-air (they're only put on walls that stay walls)

### Removed

- The deep poolrooms: no more window tiles anywhere

## Alpha 1.14.01, 25 Nov 2026

Tidier Gothic Sector arches, and flickering wallpaper that flickers all over.

### Changed

- The Gothic Sector's walled-up arches are now one clean wall, floor to ceiling, with the arch taken out (most still have a plain doorway through)
- The flickering wallpaper that leads to the Parking Lot now flickers all over, through different shades of the backrooms' yellow

## Alpha 1.14, 25 Nov 2026

Rifts: a natural way into the backrooms from the overworld, plus flickering wallpaper into the Parking Lot.

### Added

- **A natural way in: rifts.** Craft an **Electromagnetic Sensitive Block** (iron and copper ingots, amethyst shards, a block of redstone), place it and power it with redstone: it shorts out and a thin, light-blue glowing **rift** tears open in its place, three blocks tall. Step in: from the overworld it takes you into Level 0, where **one backrooms block is twelve overworld blocks** (x and z divided by 12), and opens a rift there too, joined to the first, both ways. Build one inside the backrooms and it leads back out at twelve times the distance
- **Flickering wallpaper** in Level 0 (about one section in six): walk into it and you noclip through into the Parking Lot
- A new operator command, **/backrooms reset**, that wipes every backrooms level clean and builds it fresh
- More walls in the Gothic Sector (arches walled up, with doorways) and in the deep poolrooms' blue levels

### Changed

- Most backrooms commands are now **operator-only** (everyone can still use /backroomshelp's basics and /backrooms where)

### Fixed

- The yellow window squares tiling the Giant Atrium's walls (and the blue levels above it)

## Alpha 1.13, 25 Nov 2026

Camps, rope, weapons and building blocks for survivors.

### Added

- **Camps.** Very rarely, in Level 0, the Parking Lot and the Fisher Mill, somebody's camp: a big A-frame tent of grey cloth on lashed poles crossed over the top, or two little tents with a stove between, or a shack knocked together from plywood, scrap and pallets under a tarp, or (where there's no room) a tarp lean-to against a wall
- Inside the camps: **sleeping bags** and a **camp stash** (a footlocker of materials, lights, food and weapons); round it, **tripwires**, some with cans on
- New **building blocks** you can break, pick up and place: plywood, grey cloth, blue tarp, cardboard, corrugated scrap, pallet boards, carpet scraps and taped patchwork, each as a full block, slab, **vertical slab** and **thin slab**, plus tent slopes, ridges and lashed poles; loose piles of them lie about in all three levels
- New lights: camping lantern, candle in a jar, tin-can stove, chem lights in five colours, fairy lights, road flares (thrown), a **headlamp**
- **Rope**: tie it across a room as a tripwire (it twangs, or with cans rattles, and tells you what crossed it, and trips it up), or hang it from a ceiling to climb
- Weapons: nail plank, taped spear, rebar club, machete, hatchet, pipe wrench, slingshot (with ball bearings), bottle bombs, and spike boards to step on
- Sleeping in a bag sets your spawn and steadies your sanity, but sometimes you don't wake up alone

### Removed

- The Bacteria no longer spawn in the poolrooms

## Alpha 1.12.01, 25 Nov 2026

Level 1 becomes the Parking Lot, with walls between its pillars; turquoise pool water; a Smiler that looks more like itself.

### Changed

- **Level 1 is now The Parking Lot** (`/backrooms go parking_lot`, the Parking Lot Generator), and it's less open: concrete walls now run between many of its pillars, closing the garage off into aisles and rooms, some with gaps to slip through
- Teleports to Motion are just called Motion now
- The poolrooms' **water** is turquoise like real pool water over the white tiles, and stays dark blue in the blue levels
- The pool floor and wall lights now glow only in their bulbs, not the whole block, so they no longer outshine the tiles
- The **Smiler** looks more like itself: a face floating in the dark, big glowing white eyes and a wide grin of teeth, lighting up the dark around it, over a shape of smoke you can barely see

### Removed

- `level94` and `dreamed_hills` are gone

## Alpha 1.12, 24 Nov 2026

The poolrooms grow into a whole endless dimension, five levels deep.

### Added

- The **poolrooms are now far bigger**: a whole endless dimension (`backrooms:poolrooms`), five levels deep, built around you as you go
- The old pools under Level 0 are its entrance: a **deep drain** at the bottom of their deepest pool pulls you down
- Three white levels of twelve kinds of area (bright pool halls, arched tunnels, round-pillar halls, wavy terraces, shaft rooms, a dark waterpark, a giant two-storey atrium, lit-window corridors) and two **blue levels** (deep night pools, drowned halls, the blue grotto, the blue cathedral), each with its own look, lighting and **ambience**
- Between levels: spiral stairs, ladders, waterfalls you can swim down, slides and drains
- Pool **fittings** on the walls (showers, drinking fountains, hand dryers, first-aid boxes, PA speakers, pump panels, lifebuoys, depth markers, clocks, towels, skimmer nets, grab rails), deck and lifeguard chairs, hot-tub jets, mushroom and rock fountains, pool balls, and **lost property baskets**
- New items with 3D models and sounds: **swim goggles**, **inflatable ring**, **pool noodle**, **lifeguard whistle**, **chlorine tablets** (and the chlorinated water they make)

### Changed

- The Bacteria hunt the new levels too
- The old pools' dark level is lit now (glowing tiles in its pool floors)

## Alpha 1.11.01, 24 Nov 2026

Level 1 gets wall fittings, new items, a new creature and more ambience.

### Added

- Level 1: **wall fittings** everywhere (thermostats, light switches that work, fire alarms, emergency buttons, intercoms, keypads, breaker boxes, meters, call boxes, stopped clocks, vents, valves, emergency lights, extinguishers)
- New items with 3D models and sounds: **thermometer**, **key fob**, **glow stick**, **pocket fan**
- A new creature, the **Smiler**, in the dark
- New ambience for **Motion** (day and night) and for each of Level 1's sectors

### Changed

- The temperature now varies room to room and can **only be read on the thermostats** (half in Celsius, half in Fahrenheit) or a **thermometer**, no longer on the HUD

## Alpha 1.11, 24 Nov 2026

Level 1: an endless concrete parking garage, four floors deep, with its own sectors, heat, thirst and scrap.

### Added

- **Level 1**, in its own dimension (`backrooms:level1`): an endless concrete parking garage, four floors deep, built around you as you go. Bare cracked concrete (clean, no stains), square pillars lettered by floor (A to D), buzzing fluorescent tubes, ducts and leaking sprinkler pipes, puddles, parking lines, ramps and switchback stairwells between the floors, walls with doors that go nowhere, exit signs (some in a script nobody can read) pointing at nothing, and here and there a dead car, red, blue, white or black, with no badges and no plates
- About one region in five is the **Gild Sector** instead: a brighter, more colourful warehouse floor with slender columns, steel beams, panel lights everywhere, rooms boxed off by painted partitions, and stacks of **crates** of food and bottles
- It's 27 degrees, and the heat spikes to 50; the puddles steam into a thick grey fog; the power fails now and then and every tube dies
- A **thirst meter** (only in Level 1): heat and fog dry you out, Almond Water and Almond Milk quench it, and if it runs dry you slow down and then it hurts
- The way in is a rare stairwell down from Level 0, to a steel door (or `/backrooms go level1`, or the **Level 1 Generator**); stairwell doors lead back up
- The outlets there **charge your flashlight**
- **Scrap Alloy** pried off the cars, crafted into an **Alloy Pipe** (a weapon) or a **Crowbar** (opens the padlocked maintenance lockers, and gets more scrap off a car)
- **Puddle Water**, which quenches your thirst but gives you **Hydrolitis** (nausea, poison, and your sanity slips)
- Its sectors: the **Gild Sector** (above); the **Gothic Sector**, vaulted, with round concrete columns flaring into curved arches; the **Ouroboros Sector**, the smallest, a single rare cell forever under construction, where faceless shadowy **workers** in overalls and hard hats endlessly take the place apart and put it back as it was, never noticing you, though their swings, their machines, their walking and what they drop off the scaffolding hurt you; and the **Fabled Sector**, the rarest, a walled-off cell of old wood and vermilion, frosted windows and glazed doors, strung with neon tubes and coloured cables

## Alpha 1.10.03, 24 Nov 2026

Momo trails you in the Fisher Mill's basements.

### Added

- Down in the Fisher Mill's basements, now and then, Momo trails you at about 20 blocks for a minute or two, never closer, and never hunts; walk up to her and she's gone

## Alpha 1.10.02, 24 Nov 2026

Momo turns up a little more often.

### Changed

- Momo turns up a little more often: about every 4 minutes in the backrooms, and about every 3 in the Fisher Mill, where she's likelier to appear

## Alpha 1.10.01, 24 Nov 2026

Momo comes back sooner after each encounter.

### Changed

- Momo comes back about 5 to 7 minutes after each encounter (1.10 made it more like 15 to 20)

### Fixed

- Robbing her den's chest starts a hunt again, even in her first five encounters

## Alpha 1.10, 24 Nov 2026

Level 94 becomes Motion, remodelled; a flashlight, an old lantern and death jumpscares.

### Added

- The **flashlight** (and batteries) in Level 0's supply boxes, the **old lantern** in the Fisher Mill
- **Death jumpscares**: killed by Momo, the Bacteria, an Animation, the Lifeform or the blob, it lunges up into your face

### Changed

- Level 94 is now **Motion**, remodelled: endless round hills mown in rings, with little cream houses on top, roads winding through the valleys between them, water towers, picket fences, road signs, rivers, a welcome billboard, and the castle on a tall cone of mirror with a colourful inside. It's built around you as you go and never ends. `/backrooms go motion`
- Momo hunts much less; her first five encounters with you she only watches or follows
- You can lose the Bacteria in a chase
- `/backroomskit` gives 10 crackers, 10 Almond Water and a flashlight

## Alpha 1.09.01, 21 Nov 2026

Fixes the poolrooms' lighting.

### Fixed

- The poolrooms' lighting: rooms dug out under you stayed black on screen because the new light never reached your game; now it does
- The tall halls are lit right down to the floor, and the dark poolrooms' blue lamps are bright enough to see a little by

## Alpha 1.09, 21 Nov 2026

Level 94 is renamed the Dreamed Hills, and its door can be placed anywhere.

### Added

- The Door to the Dreamed Hills is in the creative tab and in `/backrooms generators`, works wherever it is placed, and still appears naturally in about one Level 0 section in 40

### Changed

- Level 94 is now called the Dreamed Hills. `/backrooms go dreamed_hills` (or `level94`) takes you there

## Alpha 1.08, 21 Nov 2026

Level 94 grows into a whole town.

### Changed

- Level 94 is much bigger: a whole town about 480 blocks across (a grid of streets, hundreds of houses, parks with hills), in a wide ring of hills, 800 blocks across in all. It is built a bit at a time while you're there
- Cars and milk vans are full size: cars are 2 x 5 blocks, vans 2 x 6

## Alpha 1.07, 21 Nov 2026

Level 94 gets rooms, cellars and a castle interior; the Potholes get ambience and dust storms.

### Added

- Level 94: rooms and fixtures inside the houses (parlour, kitchen, bedroom, bathroom), root cellars dug into the hills, the castle's throne room and great hall (library, armoury) with a rope ladder up to it
- New items (Tin Whistle, Film Splicer, Clay Mallet, Picnic Basket, Pocket Sunbeam) in hutches, drawers, cellars and coffers
- The Potholes: ambience, and dust storms every few minutes that kill you in seconds unless you're down a deep pothole or inside an obelisk

## Alpha 1.06, 21 Nov 2026

A hand-made 1930s town (Level 94) behind a mint-green door, and stray furniture in Level 0.

### Added

- Level 94: a hand-made 1930s town (fountain of Almond Water, milk vans of Almond Milk, siren poles that play a happy tune by day, hills, a floating castle), reached through a rare mint-green door in Level 0
- At night the music stops and the Animations come out
- Level 0 now has stray furniture: chairs, desks, filing cabinets and lamps, some clipped into walls, sunk into the carpet or knocked over

## Alpha 1.05, 21 Nov 2026

Momo's head wobbles less in a chase, and her face jumps out at you when your sanity is low.

### Added

- Below 25 sanity, Momo's face jumps out at you on your screen now and then, with a scream

### Changed

- Momo's head only wobbles a little while she chases you, with the odd small twitch, instead of shaking

## Alpha 1.04, 20 Nov 2026

A fix for the Lost Compass.

### Fixed

- The Lost Compass points to the right crawl hole inside mills in the Fisher Mill dimension

## Alpha 1.03, 20 Nov 2026

Every custom item becomes an animated 3D model, and loose outlets appear.

### Added

- Loose outlets: one outlet in a thousand trembles; punch it and it bursts, leaving a hole with a momoling crawling out
- Operators can loosen an outlet with `/backrooms loosen`

### Changed

- Every custom item is a 3D model, animated (see "Items" below)
- `/backroomskit` gives 10 Almond Water and 10 steak

## Alpha 1.02, 20 Nov 2026

A command to find level teleporters.

### Added

- `/backrooms locate [any|crawl_hole|sewer_grate|manhole|generator]` finds the nearest level teleporter block

## Alpha 1.01, 20 Nov 2026

Each level gets its own dimension, and the first commands arrive.

### Added

- Each level has its own dimension: Level 0 with the poolrooms (built on ahead of you as you walk), the Fisher Mill, and the Potholes
- A sewer grate under the flooded basement's water leads to the Potholes
- New commands: `/backroomshelp` and `/backrooms` (with `exit`, `where`, `hint`, `sanity`, `go`, `kit` and `generators`)

### Changed

- Crawl holes match the wallpaper of the wall they are in

## Alpha 1.0, 20 Nov 2026

The jar is renamed, and everything from the indev is gathered into the first alpha.

### Added

- Everything up to here: Level 0 and its generators, Momo, the poolrooms, The Bacteria, the Fisher Mill and its basements, Momo's den, The Fisher Mill Lifeform, sanity and Almond Water, Level 0's basement, and the Potholes (2048 blocks square, in its own dimension)

### Changed

- The jar renamed (it was `backrooms-wallpaper-1.0.0.jar`)

## Indev 0.16, 20 Nov 2026

Strange rooms and relics in the Potholes.

### Added

- Strange rooms in the Potholes' hollow obelisks (shrine, glyphs, inverted, embers)
- Five relics: the Wayfinding Shard, Humming Stone, Stillwater Vial, Hollow Feather and Sodium Ember

## Indev 0.15, 19 Nov 2026

The Potholes, an ultra-rare level.

### Added

- **The Potholes**, an ultra-rare level behind the Potholes Generator: a dark lot of asphalt and potholes under a concrete roof, 4 x 4 pillars, hollow obelisks with metal ladders

### Changed

- Level 0's basement made rarer and grimier, with puddles

## Indev 0.14, 19 Nov 2026

Sanity, Almond Water, stockrooms and Level 0's basement.

### Added

- Level 0: new wallpapers and districts, **stockrooms** with supply boxes, **sanity** and **Almond Water**, and **Level 0's basement**

### Fixed

- The poolrooms' stairs: a square spiral you can walk both ways

## Indev 0.13, 19 Nov 2026

The blobs and the Fisher Mill Lifeform.

### Added

- The pulsing **blobs** in the muddy basement, and the three-legged thing inside them: **The Fisher Mill Lifeform**, with its own groaning sounds, crouching after you into low places

## Indev 0.12, 19 Nov 2026

The Fisher Mill's basements and Momo's den, and the Full Backrooms Generator.

### Added

- The Fisher Mill's **basements** (muddy and flooded), **Momo's den** with **momolings**, blood stains, shelving, pipes and its own ambience
- The **Full Backrooms Generator** (5 x 5 sections)

## Indev 0.11, 19 Nov 2026

The Fisher Mill is widened and filled with loot and sounds.

### Added

- Rusted chests and loot, the ward candle, mill sounds
- Momo screams while hunting and breathes while stalking
- The Fisher Mill's Disease shakes your vision

### Changed

- The Fisher Mill widened (150 x 125, a stairwell each side)

## Indev 0.10, 18 Nov 2026

The Fisher Mill, an abandoned flour mill behind a crawl hole.

### Added

- **The Fisher Mill**, through a crawl hole: a dark, abandoned ten-floor flour mill with machine halls, hallways, storage, offices, control and utility rooms, sliding doors, asbestos areas, two stairwells with yellow handrails, and 100 graffiti pieces

## Indev 0.09, 18 Nov 2026

The poolrooms' dark level, with canals, cascades and waterfalls.

### Added

- The poolrooms' dark level, pools, canals, cascades and waterfalls, light types and fittings
- Rare staircases to other floors of Level 0

## Indev 0.08, 18 Nov 2026

Round arches.

### Added

- The **round-arch** block set, for every wall material, used in Level 0 and the poolrooms

## Indev 0.07, 18 Nov 2026

Generation as a patchwork of districts.

### Added

- The rare **Pitfalls**

### Changed

- Generation as a patchwork of **districts** like the Level 0 maps, a hallway network, themes blending across sections

## Indev 0.06, 18 Nov 2026

Level 0's fittings.

### Added

- Level 0's fittings: white baseboards, outlets, working light switches (mostly duds) and thermostats, crown molding and framed doorways, all as 3D models

## Indev 0.05, 18 Nov 2026

Themed sections, the first poolrooms and The Bacteria; the mod is renamed.

### Added

- Themed sections, the first **poolrooms**, **The Bacteria** (five kinds, each with its own model and voice, chasing on foot) and level ambience

### Changed

- The mod renamed *linusisthebestfr's backrooms mod* (the jar kept its old name until Alpha 1.0)

## Indev 0.04, 18 Nov 2026

Momo arrives.

### Added

- **Momo**: a bird-bodied figure with white eyes, with her own sounds, and she attacks
- More wallpapers; guaranteed tall halls

## Indev 0.03, 18 Nov 2026

The Backrooms Generator.

### Added

- The **Backrooms Generator**: 201 x 201 sections that join up, different every time, with rare long hallways and big rooms

## Indev 0.02, 17 Nov 2026

Carpet, ceiling tiles and lights.

### Added

- Indestructible Level 0 carpet (with stairs and slab), ceiling tiles, ceiling lights and flickering lights

## Indev 0.01, 17 Nov 2026

The first build, as *Backrooms Wallpaper*.

### Added

- The first build, as *Backrooms Wallpaper*: the Level 0 wallpaper block (yellow chevrons joined to stripes)

- Wallflower look: thinner block sheet raised above the hips so the legs don't clip it, jointed gaunt model, layered 256x256 skin with no eyes, tinted toward the wall block's colour.
- Wallflower: rib-like spine and ribs on the inside of the unfolded block (panel and both flaps, sway with the flaps).
- Wallflower: the back ribs are now bent, tapering three-part ribs, no two alike, some cut short.

### Clockwork Suburbs, stage 5b: gunfire, locker, break-ins
- Soldier bullets now do 2 hearts each, with a 30% miss chance [DEFAULT]. About to die to one: the player's items move into a chest in the base warehouse (point "locker", new bases only). The chest is NOT yet locked; how it unlocks is open.
- Break-ins: a stranger within 7 blocks of a resident's home point gets a one-time roll per resident: 75% they call the police (wanted + bell), 20% they fight (2 hearts per 1 s), 5% they shoot (2 hearts, 30% miss). Untested by hand.

### Clockwork Suburbs, stage 6: civic buildings, locker key, interior break-ins
- Six civic buildings in the town centre (hospital, school, fire station, post office, library, town hall), each with a door, a coloured shell, windows and a simple interior; they register points and residents now take jobs there (medics, teachers, school admin, janitors, firefighters, postal workers, librarians, municipal staff). Seen in gametest stills (990-995); interiors are basic (no upper floors yet, no vehicles, nothing for the town hall clock tower beyond a block tower).
- The base locker chest now only opens while holding the Base Locker Key (new item, tripwire-hook look). One soldier in four carries a key and drops it on death.
- Break-ins now trigger within 5 blocks horizontally of the resident's home point and within y -1..+8 (still an approximation of "inside the walls"). [DEFAULT]

### Clockwork Suburbs, stage 7: dusk, locked doors, upper floors, house bounds
- Street lamps now have a lit/unlit state: dark by day, lit 19:00-06:00 (`ClockNight`, scanned every 5 s around players; new `street_lamp_off` model). Shops, school, post office, library and town hall swap to iron doors at night (residents cannot open them) and back at dawn. Gametest: lamps unlit and doors wooden at 12:00, lit and iron at 22:00. Old worlds' lamps join in automatically; their doors only if built the new way.
- Civic buildings now have a first floor reached by a stair on the east wall: hospital wards, classrooms, fire station bunks, post sorting, library mezzanine, council offices (stills 990-995 `_up`). All civic buildings are now 8 high.
- Break-ins use each house's recorded wall box (`hbox:` points) in new towns; old towns keep the 5-block approximation.

### Clock guy redesign (Beta 1.1)
- The body disc now has its dark border on the very edge (option B, picked by the author) instead of a ring drawn inside the disc. Changed in `tools/make_clock.py` (`disc_master`); texture regenerated (sounds left as they were, since the script re-synthesises them differently each run). Seen in gametest still 996.

### Clockwork Suburbs, stage 8: Oosna and Momo visit (Beta 1.1)
- A Momo that is hunting you, or an Oosna watching you (not caged), within 40 blocks when you step through a clock crack, follows you in at once and appears by the return crack (`ClockVisitors`). Momo is never saved so a new Momo takes over the hunt; Oosna is moved. When you go back Momo vanishes and Oosna is put beside the crack you come out of. Oosna's brain has a suburbs mode (no den to stay near).
- Oosna: every clock guy within 60 blocks drops its day, walks to a ring round him and faces him, ignores the player; police and soldiers stand down. (No kneeling pose yet.)
- Momo: civilians within 40 blocks run away; soldiers (48 blocks, 4 damage) and police (24 blocks, 3 damage) with line of sight shoot her about once a second, 30% miss. [DEFAULT numbers]
- Gametest `ClockVisitorsClientTest`: follow, civilians flee, Momo ends up hurt or gone, residents gather (average 8 blocks from Oosna after 20 s). Not hand-played.

### Clockwork Suburbs, stage 8b: kneeling, Momo kills, full windows
- Worshippers now kneel (new synced flag + pose in `ClockManModel`: hips dropped, shins folded back, body bowed); Momo kills residents who get within 2.5 blocks, which panics those nearby. Seen in stills 998 (not hand-played).
- Windows in houses, shops, police station and civic buildings are now full glass blocks instead of thin panes, so each window opening is completely filled (new cells only; cells already built keep their panes).

### Clockwork Suburbs, stage 9: doors, anomalies, audio, tunnel crews, secret ways (Beta 1.1)
- Doors: the civic doors are one-wide (no air beside or above); every house, shop, civic and police door now has stone-brick posts and a lintel; garage doors are solid panels instead of trapdoors. New cells only.
- `ClockAnomalies`: every house light on (invisible light blocks for 1 minute), streetlights by day (2 minutes), far bells, door colours changing at houses out of sight, and roads that lead elsewhere (crossing into a new block, you may come out two or three blocks away). At most one per player every 5 minutes, 1 in 10 checks. Not seen by a player.
- `ClockAudio` and `tools/make_town_audio.py`: an hour chime from the town hall, a far bell, and a crowd murmur where three or more residents stand together (three new ogg files, deterministic). Not heard by ear.
- Tunnel crews: maintenance workers (hard hats) and security guards appear near a player below ground; guards that see you make you wanted; crouch in a tunnel hiding room (not seen within 4 blocks) for 3 seconds and they lose you.
- `Secret`: under every base a bunker behind a locked iron door (opens with the Base Locker Key) with a locked hatch and ladder to the barracks; in every Estate a garden shed with a carpet over a hatch and a ladder down to a passage into the utility tunnel. Gametest checks the blocks exist; `ClockExtrasClientTest`.

### Unreleased (20 Dec, poolrooms stage 2)
* Changed: the Deep Poolrooms dimension is taller (`min_y -64`, height 384); new ground is built as one main floor (halls, flooded halls, courts with sunk pools and stair-stepped levels). Old cells are left unchanged with a shut seam.
* Added: `config/backrooms_poolrooms.json`; test `PoolDeckClientTest`.

### Unreleased (21 Dec, poolrooms stage 3)
* Added: the Deep Poolrooms' new tile family (`pt_*`: main tile with stained and cracked variants, large tile, pool floor, coping, four accent palettes, stairs and slabs), round columns, curved walls, curved coping and slab edges, true slopes, fake skylights (square, slit, strip, round, arch), light patches, a light beam, a rippling caustic tile, arch pieces in the new tile; script `tools/make_pools3.py`; test `PoolLookClientTest`.
* Changed: Poolrooms dimension light, fog and water colours (brighter, neutral light, mint water).

### Unreleased (21 Dec, poolrooms stage 4: classic pool halls)
* Changed: the Deep Poolrooms' pool halls are rebuilt in the new tile with coping, flush round and strip skylights, pools of three shapes (rectangle, round, cut corners) and varied pillar spacing, ceiling height and pool depth.
* Fixed: building a poolrooms column no longer overwrites the next column's floor or ceiling blocks when it skins walls.

### Unreleased (21 Dec, poolrooms stage 4: round-pillar floods)
- **Added:** flooded halls of round columns (fat, 2x2 towers, slender) with skylights, and a river variant (winding pool with coping between columns); solid post columns in the builder.

### Unreleased (21 Dec, poolrooms stage 4: ring tunnels, rough)
- **Added:** a fourth zone kind on the new main floor: round tiled tubes with ring frames, water channel and ledges, hanging lamps and cross passages (stepped circle, not yet true rings). `PoolConfig.tunnel`.
