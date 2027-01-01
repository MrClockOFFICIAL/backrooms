# linusisthebestfr's backrooms mod

*A Fabric mod for Minecraft 26.3. Newest version: **Beta 1.3 "The Fisher Mill Update"** (1 January 2027). What's in it is under [Versions](#versions).*

The backrooms, as a place you can get lost in: endless yellow offices, sometimes several floors of them, flooded poolrooms, a concrete
parking garage, an abandoned flour mill, a moonlit lot of potholes and obelisks, a stop-motion town of hills, a bright and quiet dreamworld, and
more that you'll have to find. Most are dimensions of their own, built around you as you go. Things live in them. Your
sanity wears down. Some of it you can build your own way into.

**How this page works.** What you can read straight away gives nothing important away. Everything else, such as how to get in and out of a place, what's
there and how the things that live there behave, is in boxes like this one:

<details>
<summary><b>Click me</b></summary>

That's all there is to it. Every box further down holds **spoilers** for the thing it's under. If you'd rather find it all yourself, leave them shut.

</details>

## Contents

- [Versions](#versions)
- [A look around](#a-look-around)
- [Installing](#installing)
- [The levels](#the-levels)
  - [Getting in, and around](#getting-in-and-around)
  - [Level 0](#level-0)
  - [The Office Floors](#the-office-floors)
  - [Liminal Home](#liminal-home)
  - [Level Fun = )](#level-fun--)
  - [Level 9223372036854775807](#level-9223372036854775807)
  - [The Abandoned Studio](#the-abandoned-studio)
  - [Pipe Dreams](#pipe-dreams)
  - [The poolrooms](#the-poolrooms)
  - [The Parking Lot](#the-parking-lot)
  - [The Fisher Mill](#the-fisher-mill)
  - [The Potholes](#the-potholes)
  - [Motion](#motion)
  - [The Dreamworld](#the-dreamworld)
- [Creatures and people](#creatures-and-people)
  - [Momo](#momo) and [her phone](#her-phone)
  - [The Bacteria](#the-bacteria)
  - [Still Lifes](#still-lifes)
  - [The others](#the-others)
  - [Baylin](#baylin)
  - [Jumpscares](#jumpscares), and how to turn them down
- [Staying alive](#staying-alive): sanity, thirst, light, camps and items
- [The Reality Displacement Device](#the-reality-displacement-device)
- [Reinforced blocks and industrial doors](#reinforced-blocks-and-industrial-doors)
- [Cassettes and papers](#cassettes-and-papers)
- [Achievements](#achievements)
- [The admin panel](#the-admin-panel)
- [Commands](#commands), [config files](#config-files), [blocks](#blocks) and [ambience](#ambience)
- [The secret levels](#the-secret-levels)
- [Still planned](#still-planned)
- [Building and testing](#building-and-testing)
- [Credits](#credits)

## Versions

**How they're numbered.** The first builds, called *Backrooms Wallpaper* (every jar was `backrooms-wallpaper-1.0.0.jar`), are the
**indev** (numbered here Indev 0.01 ... Indev 0.16). From the rename up to 1.15.02 is the **alpha** (Alpha 1.0 ... Alpha
1.15.02); from Beta 1.0 on, it's the **beta**. A feature update goes up by 0.01 (Beta 1.0, Beta 1.01, ...); fixes to an update add a third number (Beta 1.0.01, ...). The jar is
`linusisthebestfr-backrooms-mod-beta-<version>.jar`.

Newest first; every date is in 2026, except Beta 1.3's. Each version has a short description, then a change log of what was **Added**, **Changed**, **Fixed** and **Removed** (a list is left out when there is nothing in it).

| Version | Date | Changes |
|---|---|---|
| **Beta 1.3** *The Fisher Mill Update* | 1 Jan 2027 | **The Fisher Mill is a completely new building.** It was redesigned from photos and videos of a real flour mill: a new layout, new floors, a new basement, a new look, new sounds and machines you can start. Nothing in it is left from the old one. Level 0 is generated in a new way, the Parking Lot is redone and has people in it, and the Potholes, the Dreamworld, Motion and the RDD are rebuilt too. There are also industrial doors, an admin panel and achievements.<br><br>**The Fisher Mill: added**<br>• **Fifteen floors and a basement**, where there were ten floors. A wide lower wing (1 to 4) and a narrow, much taller tower, with grain silos, a gallery and a sloping bridge between them<br>• **Five staircases, and none of them goes everywhere.** Only the bare concrete one in the tower runs from the basement to 15, so you have to find your way from one stair to the next<br>• **Machines you can start.** Light a boiler, start a generator, then find the breaker on each floor from 8 to 14. Rollers, sifters and belts turn, and hurt as long as you touch them. It's loud, and Momo hears it<br>• **Ten more places:** a foreman's control room with a microphone that sends Momo to the floor you pick (mostly), a man-lift, a sack chute down to the basement, a packing line, a test kitchen, a dust room that any flame sets off, a rail dock with grain cars, a truck scale, a conveyor tunnel, and a store full of flour you have to dig into<br>• **Grain silos** you can climb down into. The ladder is the only way out of one<br>• **Something to look for.** Running floors shake seven brass tags loose. Find where they belong and you can get **the Mill's Whistle**, which sends whatever is hunting you to the wrong place<br>• **A name.** Fisher Flour Mill, est. 1911, on a brass plate, the sacks and the grain cars<br>• **Bursts of steam** from the basement's pipes while the boilers are lit<br>• **31 new papers** to find about the mill<br><br>**The Fisher Mill: changed**<br>• **The way in.** Some of Level 0's walls have been torn open. Walk in, and the wall slowly turns into the mill, with no loading screen. It caves in behind you, so you have to find another way out<br>• **The basement.** One basement of real plant rooms (boilers, generators, pumps, switches, coal, a workshop, tanks and stores) in place of two. Mud is in only a few of the rooms, and the sewer grate is on dry floor<br>• **The machine floors** (packing, roller mills, purifiers, sifters, bins and the drive floor) are laid out again on floors 8 to 14<br>• **The look.** White-painted block with the paint coming off, and bare concrete, in place of brick and wooden planks. The worst of it (mould, rubble, asbestos) is now in the old part of the tower, floors 1 to 4<br>• **The dark.** No lamp works any more, even with the power on. Dim windows let in a little night<br>• **Every object has a new 3D model:** machines, pipes, desks, chairs, cabinets, chests, shelves and forklifts, with gauges, rust and worn paint. So do the sliding doors<br>• **All the graffiti is redrawn**, and there are 124 pieces instead of 100, some of them running down the columns. The blood is redrawn too, and it's only in and around Momo's den<br>• **Momo's den** is done again, with wandering walls, a new nest, and shelves full of what she has kept<br>• **Momo and the Lifeform can follow you further.** She climbs down the silo ladders after you, and it climbs the tower's stair<br>• **The Lifeform and the blob** are remodelled. The blob splits open and the Lifeform climbs out of it<br>• **All the old sounds are new**, in the mill and in the den, and the echo fits the room you're in<br>• **Fisher Mill's Disease** has a new icon<br>• **Mills already in your world stay as they were**, and your old crawl holes still work both ways. Only newly found mills are the new kind<br><br>**The Fisher Mill: removed**<br>• The ten-floor layout, with its stairwell in the middle of each side<br>• The brick walls, plank floors and boarded-up windows<br>• The last glowing lamps and bulbs<br>• The flooded basement, and the pieces of Level 0 in the muddy one<br>• Crawl holes in newly made Level 0: torn walls take their place. You can still make a crawl hole with a Fisher Mill Generator<br><br>**Everything else: added**<br>• **An admin panel.** Backrooms Control (F8), for operators: live maps of every level, players, creatures, events, items, sounds, every setting, presets, and a log with undo. Everything in it is a command too<br>• **Industrial doors.** Twenty-two sliding doors in six styles, from one block wide to four by four, opened by hand, panel, redstone, keypad or keycard, and doors of your own up to 16 by 12<br>• **Reinforced blocks** in two tiers: glass, concrete, steel, bars, padded walls and more. Creatures and explosions can't break the first tier, and nothing can appear in a room closed in by the second<br>• **Facility fittings:** airlocks, lockdowns, cameras and monitors, intercoms, emergency lights, shutters, hatches, and ducts you can crawl in<br>• **A containment cell** you can build, with a report on each kind of creature you keep in it<br>• **Level 0 in three styles.** *Rooms* is room after room, *Open* is one floor that never ends, and *Hybrid*, which new worlds get, is both, running into each other. You can choose the style in the settings<br>• **Food on Level 0's shelves.** Take cans, bottles and boxed food, and put them back. About one in seven has gone off, so look before you eat. There are also rare big stockrooms, and supply boxes in seven sizes<br>• **People in the Parking Lot.** Three settlements to find, with patrols, traders, medics, jobs and a bunk for the night. Follow the cloths tied to the pillars<br>• **More of the Parking Lot:** lifts, narrow Corridors behind push doors, a Garden you shouldn't stay in, crates that turn up when you aren't looking, and lights that go out for a few seconds<br>• **Distances lie** in the Parking Lot. Pick something and keep your eyes on it<br>• **Eleven new rare places in the Dreamworld**, and two songs that play only there<br>• **Achievements.** A tab of their own with 147 to earn, 41 of them hidden until you've earned them. Each comes up on a sheet of paper that unfolds<br>• **More than 300 new papers** in all, with new stories told a page at a time<br>• **New jumpscares.** Nearly everything that can kill you has a scene of its own, played in the world where it caught you. Very low sanity can bring one on too. You can turn them down or off in the settings<br><br>**Everything else: changed**<br>• **Level 0's look:** redrawn wallpapers, new carpets and floors, real 3D molding and baseboards, new models for the furniture, lights and fittings, and new sounds, with a hum that follows the lights<br>• **The Parking Lot** is rebuilt on eight floors, with every sector redone<br>• **Momo** has a new face and body, and she's filthy. About one in twenty still has one of her older looks<br>• **The Potholes** go on for ever now, with sinkholes, roadworks and a flooded lot, drains, caves and an older road underneath, ground that can give way, and dust storms that nobody warns you about<br>• **The Dreamworld** is remodelled from end to end, and four of its places are now one open country you can walk across<br>• **Motion** is remodelled: a town among round hills, a bigger castle on a glass mountain, and new cars, Robo-Men, King and Deathmoths. The Animations are new too<br>• **The Reality Displacement Device** is rebuilt from nothing: new blocks in three tiers, new computers, generators with moving parts, more places to go, and a far worse way to fail<br>• **The Smilers** are remodelled, and they watch you before they come<br>• **The flashlight** throws a real beam that keeps up with you when you turn, and the battery fades before it dies. The headlamp, lanterns and glow sticks use the new light too<br>• **Papers you haven't read** turn up before ones you have, and the ones from wet places look it<br>• **Three secret levels** are rebuilt, far bigger, with a lot more in them<br>• **Older worlds:** Motion, the Dreamworld, the Potholes and three secret levels are cleared and built again once, the first time you open the world, so anything you left there will be gone. Level 0 and the Parking Lot keep what's already built<br><br>**Fixed**<br>• Many blocks dropped the wrong things: a single slab gave two, a bed gave itself twice<br>• Rain fell through most of the mod's solid blocks<br>• Occasional far-off sounds in several levels, the mill among them, could never be heard. Now they can<br>• Lamps, plants and glowing things in every level are as bright as they were meant to be<br>• Momo could kill you right beside a burning Ward Candle<br>• Momo always follows you through a clock crack when she's hunting you<br><br>**Everything else: removed**<br>• Motion's daytime music, its film grain, and the Grinner, the Sack and the Inkblot<br>• The old flat jumpscare pictures<br>• The first RDD's machinery. Its blocks stay in old worlds, and give the matching new piece when you break them |

<details>
<summary><b>Every older version, back to the first build (spoilers)</b></summary>

| Version | Date | Changes |
|---|---|---|
| **Beta 1.2** *The update that probably comes before the fisher mill update* | 25 Dec | Level 0 is rebuilt, the poolrooms and the Studio are now mazes, there are places under Level 0 that few will find, Momo and the Bacteria are rebuilt, Momo can text you, and there are new people about who aren't quite right. Each has its own part under [The levels](#the-levels).<br><br>**Added and changed**<br>• **A new Level 0.** One main floor with half-block split levels, ceilings from 3 to 12 blocks, and six finishes (classic, pale, arcade, manor, waiting and red), with new wallpapers, floors and lights, and round arches in 16 materials<br>• **New places in Level 0:** pit grids, a very long hall, thresholds, dead lights, a break room, a lone chair, a living corner, low rooms, an exhibit corridor, leaning pillars, chamfered passages, an overhang, a showroom, and crawlspaces up a metal ladder<br>• **Furnished rooms:** a piano room, a dining room, a laundry, a lounge, a conference room, a red-carpet hall, a waiting room, a manor suite and a study, with more than 30 new pieces of furniture<br>• **Somewhere under Level 0**, with papers of its own to find<br>• **A way out that very few will find**<br>• Fixed: flickering wallpaper no longer crashes on the newer wallpapers<br>• **The poolrooms are redesigned, and they're a maze.** New ground is six floors, from a bright roof to the dark deep, each a maze of its own: tiled rooms and narrow passages, dead ends, loops, crossings that all look alike, flooded culverts and underwater passages to swim, catwalks behind the walls, showers, locker rooms, and great pool halls. Stairs, ramps, lifts, ladders, slides, waterfalls and shafts of water join them, and now and then an **atrium** opens through several floors at once. More than 40 new places, from a rooftop under painted sky to a cistern whose far wall you can't see. Pools no longer leak or drip. New tiles, curved and sloped pieces, arches, skylights and moving light on the water. Pools you have already explored stay as they are<br>• **Rare areas in the poolrooms** that you may never find, and **things people left behind**: bags and shelves to search, and radios, taps, showers and telephones that work<br>• **The Abandoned Studio is rebuilt as a maze on three levels**, worse the deeper you go: foley rooms, radio booths, a loading dock, an indoor street, catwalks over the ceilings, carpet rooms, speaker rooms, long halls, antenna halls, drum and piano rooms, archives, workshops, rare big halls and very rare tape rooms, with 150 new objects, more than 20 posters, light switches that work, mirrors, and its own sound in each kind of room. Now and then, very rarely, a song. Studio rooms you already have stay as they are<br>• **Cassettes in the Studio**, and you can add your own music to your own game<br>• **[Still Lifes](#still-lifes):** people in Level 0 and the Studio, dressed exactly right and shaped wrong. No two are the same, and you can add your own skins to your own game<br>• **A glowing doorway into the poolrooms** at the bottom of the deepest old pool<br>• **Upstairs in Level 0.** About half of the new sections have at least one floor above, up staircases with landings, each darker and emptier than the last. They go on for ever too, with staircases back down along the way, and now and then a balcony over a deep void with a pool at the bottom. You always arrive on the lowest floor<br>• **The Office Floors**, over Level 0: climb high enough and the yellow stops. Six floors of empty offices, joined by stairs and lifts, bright at the bottom and dark at the top. Cafeterias, call centres, gyms, boiler rooms, auditoriums and glass atriums among them. Water coolers, vending machines, phones and copiers that work, papers to find, and rare places<br>• **Liminal Home**, behind a white door on the Office Floors: whole houses with real floor plans that lead into each other for ever, and streets of houses, indoors, where every house can be walked into<br>• **[Level Fun = )](#level-fun--)**: a party that's always about to start. You'll want an invitation<br>• **[Pipe Dreams](#pipe-dreams):** hot, narrow tunnels full of pipes, six depths of them, off the Parking Lot<br>• **[Level 9223372036854775807](#level-9223372036854775807):** a staircase you'll never finish<br>• **300 new papers** in the new places, with five new stories among them<br>• **Six more places in Level 0:** halls of deep door frames, an auditorium, an attic hall with skylights, a mannequin room, an abandoned store and a wall of windows<br>• **A yellower, calmer Level 0:** classic halls are about 95 in 100, split levels, odd rooms, furnished rooms and stockrooms are rarer, and stockrooms are smaller<br>• **More under Level 0.** It goes deeper, you walk or fall down to it with no teleport, and the ways down are easier to find<br>• **Something in the ceilings**<br>• **Momo can text you**, if the Mobile Networks mod is installed too. She answers what you write, sometimes calls, and her messages make noise. Nothing changes without it<br>• **Momo remembers** how you treat her<br>• **A new voice for Momo**, with a classic set to switch back to (`sounds` in her config), and new sounds for her moods, the hunt, her den and the momolings<br>• **The Bacteria are rebuilt:** one kind, with a new body and voice. They have moods and suspicion, they listen for noise, they crawl, they leave mould and nests, and a chase can be lost<br>• **The Fisher Mill Lifeform and the momolings are redrawn.** Momolings are at most half a block tall<br>• **A rare trader** who turns up in Level 0<br>• **Hemp and vapes:** a hemp crop, burlaps, crates, joints, pipes, a bong you can set down, brownies, a salve, a deerstalker, carts, pens and fourteen Geek Bars, with a tolerance bar<br>• **More than 60 new papers**, and *Warm Nights* on the intercom<br>• **Realistic sound for the new places**, each made as a room with a real size and real walls. (None of it has been tuned by ear yet)<br>• **`/backrooms go` and `/backrooms locate`** take a level and then a place, room or stair inside it, and build outward until they find it<br>• **For operators and creative:** `/backrooms level0 reset confirm`, `/backrooms level0 defaults`, `/backrooms audio test`, spawn eggs for every mob, and three blocks that build a whole working RDD, one per tier<br>• **Slower stamina drain**, a more compact Dreamworld (areas 1024 blocks apart, were 4096) with more trees, and enterable houses in the Clockwork Suburbs<br>• Fixed: holes in Level 0's ceilings, claws sinking into the floor, and the roof stairs on Dreamworld houses<br><br>**Planned, not built yet**<br>• **Poolrooms fittings:** footbaths, wall jets and fountains, and a pool cover you can roll out<br>• **Poolrooms items:** a locker key, a kickboard, swim fins, a snorkel, a waterproof torch and a pool test kit<br>• **More poolrooms sound**, with its own water, pumps and echo for every area<br>• **More poolrooms shapes and rooms**, such as rounder rings, curving light corridors and skylight courts<br>• **Photos in Momo's texts**, and numbers you can text<br>• **More small events in Level 0**, and finishing touches to the places under it |
| **Beta 1.1.1** *The Clock Guys* | 10 Dec | The clock guys' town comes alive: they work and panic, cars drive the streets, there are cul-de-sacs and military tunnels, and there is a lot more to read.<br><br>**Added**<br>• **The Clockwork Suburbs come alive.** Residents really work at their jobs, with poses and sounds, and throw up their arms, scream and run for home when frightened. Cars drive the roads in lanes and stop for anyone in the way. Some streets end in cul-de-sacs, the roads, sidewalks and house walls have new photo-style blocks, and under the military bases there are barracks, an armoury, a checkpoint and a motor pool<br>• **A way in and out of the Clock Dimension that you build yourself**, a brass ring you make from scrap alloy and clock parts, powered from the research setup. Its crack is one big picture across the opening<br>• **157 new papers** in the Clockwork Suburbs, on loose sheets and in chests: travellers' diaries, memoirs and notes from the clock guys themselves, police and military reports, and notices from the Clock Co Union<br><br>**Changed**<br>• **A secret level is much taller**, running from the very bottom of the world to the build limit<br><br>**Fixed**<br>• Open rings are remembered if the world stops suddenly, and cars turn corners smoothly<br> |
| **Beta 1.1** *Days before Fisher Mill* | 9 Dec | Thirst and stamina in every level, a lot more papers to find, Motion rebuilt with a king, guards, moths and weather, and a new dreamworld to wander.<br><br>**Added**<br>• **`/backrooms locate` always finds somewhere.** It remembers every crawl hole the world has built, builds Level 0 ahead if it has to, and also takes `momo_den`, `level0`, `fisher_mill`, `motion`, `parking_lot`, `potholes` and `poolrooms`.<br>• **Momo hunts animals.** She kills passive mobs she sees.<br>• **Another secret level**, with things in it that are not named here<br>• **Thirst and stamina in every level.** The thirst bar that used to be the Parking Lot's now runs in every level of the backrooms, at a pace of its own for each (slowest in the quiet places, fastest in the Fisher Mill and the Potholes), and there's a stamina bar under it: sprinting, jumping and swimming spend it, it comes back when you rest, and being thirsty slows it. At no thirst you're slowed and then hurt, as in the Parking Lot. `config/backrooms_vitals.json` holds the numbers<br>• **122 new papers**: about 15 more for each of Level 0, the poolrooms, the Parking Lot, the Fisher Mill, the Potholes, Motion and the places beyond, journals, reports and letters that don't always agree (`/backrooms papers` counts them). Papers you've already read keep their numbers<br>• **Motion's Animated King**: he sits before the throne and cannot be hurt. Speak to him and he offers a little game: three nightmare rooms under the castle (the wrong way, the copy, the dark). Pass and you're sent on; fail and he lunges<br>• **Motion's Robo-Men**: two steel guards keep the castle gate by day and stand down at night<br>• **Motion's night**: Male Deathmoths drift toward lights and attack inside a circle of them; Smilers wait in the dark. Both are rare, and gone at dawn<br>• **Motion's weather**: rarely, by day, Clayfall (harmless) or Snowstos (a warning first, then a snow that isn't snow: get under a roof)<br>• **A fun-house inside the castle's mountain**: two floors of ball pits, crawl tunnels, giant toys and a stage, reached by a ladder shaft in the hollow<br>• **Motion's mountain** fades in as you come near and is gone from afar; Motion also has its own 20-minute day and night; a very few house doors now lead to the Parking Lot or the poolrooms<br>• **The Dreamworld**, a new level: a bright, quiet dream of eight places (striped hills, a poppy field with a long white building, a wind farm over a glass city, and more) with nothing alive in it, linked by slits in the walls, with its own wood, turf, poppies and lamps, a breeze, and papers lying on the ground<br>• **A hole in Motion**, a huge crater that steepens into a shaft going down to the bottom of the world. It leads to the Dreamworld<br>• **A new secret level**, and a way to be taken there that very few will find. It is not on `/backroomshelp`<br><br>**Changed**<br>• **The RDD's rudimentary core** is now made with an amethyst block where it needed Anomalous Alloy, so a new player can start the research without a Tier 3 part. The other tiers still use Anomalous Alloy<br>• The README's numbers for the atriums, stockrooms, Momo's config, the Fisher Mill, her pictures and the perception events are brought up to date<br>• `/backrooms go` no longer suggests the secret levels (they still work if you type them)<br><br>**Fixed**<br>• The README's Beta 1.0.02 row, which named a secret level, now calls it only "a secret level" |
| **Beta 1.0.02** *Fixes* | 5 Dec | Fixes to the Momo update: Too Hood plays, the research computer and the RDD are easier to use and say what they're waiting for, a secret level's mines and void are patched, and her paintings turn up more often.<br><br>**Added**<br>• **Her paintings**, on a secret level's main level: 1 cell in 12 of the wards, institutions and concrete halls hangs a framed photograph of her at eye height (the same pictures, the rare tongue-out one still 1 in 200; strike one and she comes; the mines, plaza, cistern and pillar hall have none)<br>• A tape whose audio can't be decoded now says so in the log, and every song the mod ships is decoded in a test<br>• **The research computer**: RDD CONTROL can be used from the keyboard as well as the mouse (O switches it on and off, up and down move POWER, right and left move FIELD), and says why nothing is happening when it's switched on with no power, or when a stage is held short of the power it needs to go on<br>• **The Ouroboros Sector's sound, rebuilt**: a working construction site that goes on whether or not you're near it. 105 takes in 24 kinds (nails into timber, hammer blows on sheet steel, beams and pipe, the sledge and the chisel on concrete, hammer drills, wood and metal drills and a driver, circular and hand saws, an angle grinder, welding, a compressor, generators, fans and a hum, and pipes, tools, boards and chains dropped), each baked at six distances (close and across the hall, in a tight room or on the big floor, far off, and behind a wall). The game picks the one to play from the real distance, the blocks in the way and the room; a drill's two takes (clear and muffled) are mixed by the walls as you move. Nothing is ever pitch-shifted or played in a loop of one take. Up to nine posts on every floor (nailing, concrete, metalwork, a drill, a saw, a welder, a compressor and generator, a yard where things get dropped, a ventilation hum) each keep their own time, worked out from the game clock, so the site is the same for everyone and carries on while you're elsewhere; each generator and fan runs for its own long stretch and some are cut off<br>• The workers' own hammering (on concrete, insulation or scaffolding steel), their saw and torch, and what they drop now go through the same system, so they're heard from where they are, through the walls between<br>• `config/backrooms_site_audio.json`: volume, how busy the site is, how far sound carries, how much walls muffle, the most voices at once, workers' sounds on or off<br><br>**Changed**<br>• **Her paintings**, down in a secret level's tunnels: 1 cell in 5 now has a framed photograph of her on a wall (was 1 in 8)<br>• **The RDD**: switched on from nothing (no power and no field set), it starts at full power with the field matched; the sliders still change it<br>• **The RDD**: held short of the power its last stage needs (67%), the window stays a small unsteady one rather than filling the ring as if it were open<br>• **A secret level**: the void has no tunnels under it any more, and the tunnels of the sectors beside it stop short of it, with rock between<br>• **The Ouroboros Sector**: its own sound is the construction site above (it no longer has a looping track), and the Ambience slider and subtitles still apply to it<br><br>**Fixed**<br>• **Too Hood plays.** Its file held two Ogg streams, which the game's decoder can't read, so the tape fell back to static; it's one stream now<br>• **The research computer**: the Cassette Burner's text boxes take a click (a left click never focused them, so nothing could be typed to burn)<br>• **The research computer**: Escape closes the computer<br>• **The research computer**: the Start button closes its menu when you click it again<br>• **The research computer**: an icon needs two clicks on itself to open (a quick click on something else before it no longer counts)<br>• **The research computer**: new windows open clear of the icon names<br>• **The research computer**: on a small window or a high GUI scale the whole desktop is drawn smaller to fit, where before its windows were squeezed until their buttons were off them<br>• **The RDD**: walking into an open opening teleports you (it's now also checked every tick against the rift's own cells, not only when the block notices you)<br>• **The RDD**: if the place it leads to can't be reached it says so instead of doing nothing<br>• **A secret level**: the timber posts in the mines no longer let the void and sky show round them (the post's block hid the faces of the blocks beside it)<br>• **A secret level**: a cell's ceiling with a gap in it is patched<br>• **The RDD**: anyone standing in an open rift's opening is taken through, whether or not a rift block is still in the cell they stand in<br>• **A secret level**: the void's towers and the walls round it run all the way down to the bottom of the world, with no gap where the tunnels were<br><br>**Removed**<br>• **A secret level**: the concrete boxes that hung in the open air of the void (the big open area of towers); only the towers, their drums and the bridges are there now<br>• **The Ouroboros Sector**: the looping track (hammering and drilling somewhere, a radio murmuring through static), and the four sounds the workers used to make (the hammer, the saw, the torch, the drop) |
| **Beta 1.0.01** *The Momo update* | 2 Dec | Momo is redesigned and starts to think, with cameras, a radio, crying behind the walls, 120 new papers and stories, four very rare tapes and a lot of Level 0 changes.<br><br>**Added**<br>• **Two looks**: each Momo is randomly either the new design or her original alpha/Beta 1.0 look with its glowing eyes, half and half; set `look` in `config/backrooms-momo.json` to `"new"` or `"classic"` to always see one<br>• **Momo thinks.** She remembers how each player behaves and does less of what they've come to expect: a deception engine chooses among holding her ground, stepping closer, turning her back, walking off, watching something else, stopping dead mid-hunt or turning away from it, and searching where you usually escape to; her mood (watchful, curious, deceptive, aggressive, patient, detached, investigative) colours it all<br>• Every 10-15 minutes in Level 0 (more often in the Fisher Mill) something happens that's only for you: a sound from nowhere, a door that's open (until you reach it), a stretch of hall that isn't quite what it was, a silence, a glimpse of her where she can't be, and with friends a double of one of them or one of them gone from sight<br>• Ten very rare encounters, each on its own long cooldown<br>• **Security cameras**: a live black-and-white feed on the research computer's new CAMERAS program, where she sometimes stands right behind you<br>• A **handheld radio**: static that gets worse near her, numbers in the noise<br>• Interference on tapes and the PA<br>• `/momo debug` and `/momo trigger`<br>• **Her pictures**: framed photographs of her hang somewhere secret (1 cell in 8; one of them, with her tongue out, is 1 in 200); strike one, or one of the printed pictures in the Fisher Mill's basements, and it cries out, and she will come (always to hunt)<br>• **Crying**: every 5 to 15 minutes, somewhere secret, someone is crying, far off behind the walls: six new recordings (quiet sobbing, crying between breaths, broken whimpers, someone trying not to be heard, harder crying that dies down, and one so faint it's almost the room tone), muffled, echoing and a little corrupted, never the same one twice running, from somewhere you can't see and now and then from two places at once; her old wail still turns up among them<br>• **Lore**: 120 new research papers, journals, letters and tapes turn up in containers on every level (1 in 9), about the place they're found in, eight of them stories in parts (*Ruth's Diary*, *Night Shift, Station 4*, *The Cartographer*, *Letters to Theo*, *The Lifeguard's Log*, *Field Recordings*, the *Project Threshold Files*, *The Momo Inquiry*)<br>• The papers you've read are remembered, and `/backrooms papers` shows your progress<br>• **The RDD Build Guide**: a book of blueprints for every tier, and the same in this README<br>• **Four very rare tapes** (1 container in 1000): *Christian Dior Denim Flow*, *LIKE THAT (Remix)*, *Armed & Dangerous* and *Too Hood*; each rare tape has its own look<br>• Put *Too Hood* in one of Level 0's intercom panels and, one time in three, she comes to listen: standing in plain sight at least five blocks off, harmless, nodding her head to the beat while the lights pulse with it, and gone when the song ends<br><br>**Changed**<br>• **Momo, redesigned**: the bird-human hybrid rebuilt in Minecraft's boxes, a layered, tapering head with bulging grey-white eyes sunk in dark sockets, a stretched smile and layered bangs under long messy black hair, on a long neck over a plucked-bird body with folded stub wings, long scaled legs and big bird feet with long dark claws (same size, same behaviour; her eyes no longer glow in the dark)<br>• **Her den**: rob the den and her momolings turn on you at once, but she comes when she likes, anywhere from 5 seconds to 3 minutes later<br>• *Christian Dior Denim Flow* is no longer found with the ordinary song tapes<br>• **Level 0**: pits on upper floors drop into the room below<br>• **Level 0**: atriums and other multi-storey spaces ten times rarer; stockrooms in 1 section in 10 (were 1 in 2) and supply closets five times rarer<br>• **Level 0**: ways out 1.5 times as common (crawl holes 1 in 14, flickering wallpaper 1 in 4, the odd door 1 in 28, Level 1 stairwells 3.75%, basements 6%)<br>• `/backroomskit` is now 10 crackers and 10 Almond Water<br><br>**Fixed**<br>• **Level 0**: building a new section no longer freezes the game<br>• **A secret level**: no more holes in its walls, and its open edges built all the way up and down<br>• A cassette whose file is really another format (an MP3 named .wav) plays; a file that stops decoding ends the tape instead of the game; documents can't open out of range<br>• **The Parking Lot's stairs**: you no longer hit your head stepping off a stairwell's landing onto the flight up (the ceiling over the landing's edge is opened up); stairwells in Parking Lots built before this are opened up as you come near them<br>• **The Bacteria**: one whose target slips away while it still has your scent picks you back up (before, it could give up on you at once) |
| **Beta 1.0** *The First Overhaul* | 1 Dec | Level 0 is rebuilt as twelve floors, and the Reality Displacement Device, the research computer and cassettes arrive.<br><br>**Added**<br>• **The Reality Displacement Device**, the new way between the overworld and the backrooms: a 9 x 9 ring gate of casing, coils and a core, three tiers, research in the backrooms' labs and survey sites, power, heat, wear, malfunctions and 1:12 travel both ways, drawn as one ring when formed with a rippling window when it opens<br>• Twenty-three **lab blocks** to build its room with<br>• **A secret level.** It's somewhere. Finding it is up to you (or read past the spoilers line below)<br>• **New ways in from the overworld**: a flickering patch of wall in some mineshafts, and a one in three chance to slip through when suffocating in sand or gravel<br>• **The installation**: an **electromagnetic tower** each side of the ring (required), an optional **cradle** of Ring Frames (a quarter fewer malfunctions), **floor wiring** in three looks<br>• **The research computer** (tower, CRT monitor and keyboard) with its desktop and programs: RDD CONTROL (on/off, power 0 to 120%, field, readings, emergency stop), CASSETTE BURNER, CASSETTE INFO, DIAGNOSTICS<br>• **Cassettes**: the **boombox** (heard by everyone near) and the **Walkman** (headphones only)<br>• Blank tapes (crafted, or in 1 container in 25, 1 in 8 of them with a song: the PA's, or *Christian Dior Denim Flow*, found only on tape), burned from audio files (Ogg, MP3, WAV) or links to Spotify, YouTube and Apple Music (kept as labels)<br>• Level 0's **PA tape inputs** (1 section in 4) that take over the speakers nearby with your tape, through the static<br>• **The intercom**: six new songs (Sealed Away, Furniture Lament, Pipes, which is rare, Childishly Fresh Eyes, Heavenly Windows, Into Each Other's Eyes)<br><br>**Changed**<br>• **Level 0, rebuilt**: twelve floors stacked from bedrock to sky, of weighted kinds of space (offices, open halls, corridors, atriums, towers and stranger rooms) lining up across sections, with stairwells and shafts between the floors; sections explored before keep their old layout<br>• **Smooth arches**: the round-arch pieces are true curves, and the poolrooms' tunnels are vaulted with them<br>• **Power drives the stages** and the **field has to match it**; the rift is now a **yellow glitch window**<br>• **Dying in any backrooms level** wakes you somewhere random in Level 0<br>• Stairwells down to the Parking Lot are never cut off by pits, basements or a second floor<br>• **Crawl holes into the Fisher Mill** are built into Level 0 itself, about one section in twenty (the Full Backrooms Generator no longer rolls mills)<br>• **The Bacteria are 40% rarer**: about one every 14 minutes instead of 8<br>• The Fisher Mill's blocks, items and sounds are renamed from `mill_*` to `fisher_mill_*` (worlds with the old ones still load them), and `/backrooms go mill` is now `/backrooms go fisher_mill`<br><br>**Removed**<br>• The intercom's Furnished Dead End taken out for now, and no chime<br>• The Electromagnetic Sensitive Block can't be crafted any more (old rifts still work) |
| Alpha 1.15.02 | 25 Nov | Momo is much rarer in Level 0.<br><br>**Changed**<br>• Momo is four times rarer in Level 0: about every 15 minutes instead of every 4 (her false sightings are rarer by the same amount); the Fisher Mill, its basements and her den are unchanged, and so is what she does once she's there |
| Alpha 1.15.01 | 25 Nov | The intercom plays in step for everyone.<br><br>**Changed**<br>• The intercom's broadcast is the same for everyone: come into Level 0 mid-song (or come back in) and it picks up at the point the broadcast is at, instead of starting the song over |
| Alpha 1.15 | 25 Nov | Intercom speakers in Level 0, calmer weather in the Parking Lot and a better flashlight.<br><br>**Added**<br>• **Intercom speakers** in Level 0, about ten to a section, high on the walls, all on one line like a building's PA: they play four tracks (All That Follows Is True, Furnished Dead End, Old Home Not Yet Built, Still Life) in random order, a chime before each and 20 seconds to a minute of quiet between<br>• You can hear the intercom anywhere in Level 0: clear near a speaker, quieter the further you get, down to a whisper<br>• The deep poolrooms: more walled-off halls (walls between the piers of the bright halls, the round-pillar halls and the waterpark, with doorways)<br><br>**Changed**<br>• In the Parking Lot, heat spikes and fog come **20 times rarer**, blackouts **5 times rarer**<br>• The flashlight lights a pool just ahead of you, fading along the beam, instead of a bright spot wherever the crosshair lands<br><br>**Fixed**<br>• The deep poolrooms: no more wall fittings floating in mid-air (they're only put on walls that stay walls)<br><br>**Removed**<br>• The deep poolrooms: no more window tiles anywhere |
| Alpha 1.14.01 | 25 Nov | Tidier Gothic Sector arches, and flickering wallpaper that flickers all over.<br><br>**Changed**<br>• The Gothic Sector's walled-up arches are now one clean wall, floor to ceiling, with the arch taken out (most still have a plain doorway through)<br>• The flickering wallpaper that leads to the Parking Lot now flickers all over, through different shades of the backrooms' yellow |
| Alpha 1.14 | 25 Nov | Rifts: a natural way into the backrooms from the overworld, plus flickering wallpaper into the Parking Lot.<br><br>**Added**<br>• **A natural way in: rifts.** Craft an **Electromagnetic Sensitive Block** (iron and copper ingots, amethyst shards, a block of redstone), place it and power it with redstone: it shorts out and a thin, light-blue glowing **rift** tears open in its place, three blocks tall. Step in: from the overworld it takes you into Level 0, where **one backrooms block is twelve overworld blocks** (x and z divided by 12), and opens a rift there too, joined to the first, both ways. Build one inside the backrooms and it leads back out at twelve times the distance<br>• **Flickering wallpaper** in Level 0 (about one section in six): walk into it and you noclip through into the Parking Lot<br>• A new operator command, **/backrooms reset**, that wipes every backrooms level clean and builds it fresh<br>• More walls in the Gothic Sector (arches walled up, with doorways) and in the deep poolrooms' blue levels<br><br>**Changed**<br>• Most backrooms commands are now **operator-only** (everyone can still use /backroomshelp's basics and /backrooms where)<br><br>**Fixed**<br>• The yellow window squares tiling the Giant Atrium's walls (and the blue levels above it) |
| Alpha 1.13 | 25 Nov | Camps, rope, weapons and building blocks for survivors.<br><br>**Added**<br>• **Camps.** Very rarely, in Level 0, the Parking Lot and the Fisher Mill, somebody's camp: a big A-frame tent of grey cloth on lashed poles crossed over the top, or two little tents with a stove between, or a shack knocked together from plywood, scrap and pallets under a tarp, or (where there's no room) a tarp lean-to against a wall<br>• Inside the camps: **sleeping bags** and a **camp stash** (a footlocker of materials, lights, food and weapons); round it, **tripwires**, some with cans on<br>• New **building blocks** you can break, pick up and place: plywood, grey cloth, blue tarp, cardboard, corrugated scrap, pallet boards, carpet scraps and taped patchwork, each as a full block, slab, **vertical slab** and **thin slab**, plus tent slopes, ridges and lashed poles; loose piles of them lie about in all three levels<br>• New lights: camping lantern, candle in a jar, tin-can stove, chem lights in five colours, fairy lights, road flares (thrown), a **headlamp**<br>• **Rope**: tie it across a room as a tripwire (it twangs, or with cans rattles, and tells you what crossed it, and trips it up), or hang it from a ceiling to climb<br>• Weapons: nail plank, taped spear, rebar club, machete, hatchet, pipe wrench, slingshot (with ball bearings), bottle bombs, and spike boards to step on<br>• Sleeping in a bag sets your spawn and steadies your sanity, but sometimes you don't wake up alone<br><br>**Removed**<br>• The Bacteria no longer spawn in the poolrooms |
| Alpha 1.12.01 | 25 Nov | Level 1 becomes the Parking Lot, with walls between its pillars; turquoise pool water; a Smiler that looks more like itself.<br><br>**Changed**<br>• **Level 1 is now The Parking Lot** (`/backrooms go parking_lot`, the Parking Lot Generator), and it's less open: concrete walls now run between many of its pillars, closing the garage off into aisles and rooms, some with gaps to slip through<br>• Teleports to Motion are just called Motion now<br>• The poolrooms' **water** is turquoise like real pool water over the white tiles, and stays dark blue in the blue levels<br>• The pool floor and wall lights now glow only in their bulbs, not the whole block, so they no longer outshine the tiles<br>• The **Smiler** looks more like itself: a face floating in the dark, big glowing white eyes and a wide grin of teeth, lighting up the dark around it, over a shape of smoke you can barely see<br><br>**Removed**<br>• `level94` and `dreamed_hills` are gone |
| Alpha 1.12 | 24 Nov | The poolrooms grow into a whole endless dimension, five levels deep.<br><br>**Added**<br>• The **poolrooms are now far bigger**: a whole endless dimension (`backrooms:poolrooms`), five levels deep, built around you as you go<br>• The old pools under Level 0 are its entrance: a **deep drain** at the bottom of their deepest pool pulls you down<br>• Three white levels of twelve kinds of area (bright pool halls, arched tunnels, round-pillar halls, wavy terraces, shaft rooms, a dark waterpark, a giant two-storey atrium, lit-window corridors) and two **blue levels** (deep night pools, drowned halls, the blue grotto, the blue cathedral), each with its own look, lighting and **ambience**<br>• Between levels: spiral stairs, ladders, waterfalls you can swim down, slides and drains<br>• Pool **fittings** on the walls (showers, drinking fountains, hand dryers, first-aid boxes, PA speakers, pump panels, lifebuoys, depth markers, clocks, towels, skimmer nets, grab rails), deck and lifeguard chairs, hot-tub jets, mushroom and rock fountains, pool balls, and **lost property baskets**<br>• New items with 3D models and sounds: **swim goggles**, **inflatable ring**, **pool noodle**, **lifeguard whistle**, **chlorine tablets** (and the chlorinated water they make)<br><br>**Changed**<br>• The Bacteria hunt the new levels too<br>• The old pools' dark level is lit now (glowing tiles in its pool floors) |
| Alpha 1.11.01 | 24 Nov | Level 1 gets wall fittings, new items, a new creature and more ambience.<br><br>**Added**<br>• Level 1: **wall fittings** everywhere (thermostats, light switches that work, fire alarms, emergency buttons, intercoms, keypads, breaker boxes, meters, call boxes, stopped clocks, vents, valves, emergency lights, extinguishers)<br>• New items with 3D models and sounds: **thermometer**, **key fob**, **glow stick**, **pocket fan**<br>• A new creature, the **Smiler**, in the dark<br>• New ambience for **Motion** (day and night) and for each of Level 1's sectors<br><br>**Changed**<br>• The temperature now varies room to room and can **only be read on the thermostats** (half in Celsius, half in Fahrenheit) or a **thermometer**, no longer on the HUD |
| Alpha 1.11 | 24 Nov | Level 1: an endless concrete parking garage, four floors deep, with its own sectors, heat, thirst and scrap.<br><br>**Added**<br>• **Level 1**, in its own dimension (`backrooms:level1`): an endless concrete parking garage, four floors deep, built around you as you go. Bare cracked concrete (clean, no stains), square pillars lettered by floor (A to D), buzzing fluorescent tubes, ducts and leaking sprinkler pipes, puddles, parking lines, ramps and switchback stairwells between the floors, walls with doors that go nowhere, exit signs (some in a script nobody can read) pointing at nothing, and here and there a dead car, red, blue, white or black, with no badges and no plates<br>• About one region in five is the **Gild Sector** instead: a brighter, more colourful warehouse floor with slender columns, steel beams, panel lights everywhere, rooms boxed off by painted partitions, and stacks of **crates** of food and bottles<br>• It's 27 degrees, and the heat spikes to 50; the puddles steam into a thick grey fog; the power fails now and then and every tube dies<br>• A **thirst meter** (only in Level 1): heat and fog dry you out, Almond Water and Almond Milk quench it, and if it runs dry you slow down and then it hurts<br>• The way in is a rare stairwell down from Level 0, to a steel door (or `/backrooms go level1`, or the **Level 1 Generator**); stairwell doors lead back up<br>• The outlets there **charge your flashlight**<br>• **Scrap Alloy** pried off the cars, crafted into an **Alloy Pipe** (a weapon) or a **Crowbar** (opens the padlocked maintenance lockers, and gets more scrap off a car)<br>• **Puddle Water**, which quenches your thirst but gives you **Hydrolitis** (nausea, poison, and your sanity slips)<br>• Its sectors: the **Gild Sector** (above); the **Gothic Sector**, vaulted, with round concrete columns flaring into curved arches; the **Ouroboros Sector**, the smallest, a single rare cell forever under construction, where faceless shadowy **workers** in overalls and hard hats endlessly take the place apart and put it back as it was, never noticing you, though their swings, their machines, their walking and what they drop off the scaffolding hurt you; and the **Fabled Sector**, the rarest, a walled-off cell of old wood and vermilion, frosted windows and glazed doors, strung with neon tubes and coloured cables |
| Alpha 1.10.03 | 24 Nov | Momo trails you in the Fisher Mill's basements.<br><br>**Added**<br>• Down in the Fisher Mill's basements, now and then, Momo trails you at about 20 blocks for a minute or two, never closer, and never hunts; walk up to her and she's gone |
| Alpha 1.10.02 | 24 Nov | Momo turns up a little more often.<br><br>**Changed**<br>• Momo turns up a little more often: about every 4 minutes in the backrooms, and about every 3 in the Fisher Mill, where she's likelier to appear |
| Alpha 1.10.01 | 24 Nov | Momo comes back sooner after each encounter.<br><br>**Changed**<br>• Momo comes back about 5 to 7 minutes after each encounter (1.10 made it more like 15 to 20)<br><br>**Fixed**<br>• Robbing her den's chest starts a hunt again, even in her first five encounters |
| Alpha 1.10 | 24 Nov | Level 94 becomes Motion, remodelled; a flashlight, an old lantern and death jumpscares.<br><br>**Added**<br>• The **flashlight** (and batteries) in Level 0's supply boxes, the **old lantern** in the Fisher Mill<br>• **Death jumpscares**: killed by Momo, the Bacteria, an Animation, the Lifeform or the blob, it lunges up into your face<br><br>**Changed**<br>• Level 94 is now **Motion**, remodelled: endless round hills mown in rings, with little cream houses on top, roads winding through the valleys between them, water towers, picket fences, road signs, rivers, a welcome billboard, and the castle on a tall cone of mirror with a colourful inside. It's built around you as you go and never ends. `/backrooms go motion`<br>• Momo hunts much less; her first five encounters with you she only watches or follows<br>• You can lose the Bacteria in a chase<br>• `/backroomskit` gives 10 crackers, 10 Almond Water and a flashlight |
| Alpha 1.09.01 | 21 Nov | Fixes the poolrooms' lighting.<br><br>**Fixed**<br>• The poolrooms' lighting: rooms dug out under you stayed black on screen because the new light never reached your game; now it does<br>• The tall halls are lit right down to the floor, and the dark poolrooms' blue lamps are bright enough to see a little by |
| Alpha 1.09 | 21 Nov | Level 94 is renamed the Dreamed Hills, and its door can be placed anywhere.<br><br>**Added**<br>• The Door to the Dreamed Hills is in the creative tab and in `/backrooms generators`, works wherever it is placed, and still appears naturally in about one Level 0 section in 40<br><br>**Changed**<br>• Level 94 is now called the Dreamed Hills. `/backrooms go dreamed_hills` (or `level94`) takes you there |
| Alpha 1.08 | 21 Nov | Level 94 grows into a whole town.<br><br>**Changed**<br>• Level 94 is much bigger: a whole town about 480 blocks across (a grid of streets, hundreds of houses, parks with hills), in a wide ring of hills, 800 blocks across in all. It is built a bit at a time while you're there<br>• Cars and milk vans are full size: cars are 2 x 5 blocks, vans 2 x 6 |
| Alpha 1.07 | 21 Nov | Level 94 gets rooms, cellars and a castle interior; the Potholes get ambience and dust storms.<br><br>**Added**<br>• Level 94: rooms and fixtures inside the houses (parlour, kitchen, bedroom, bathroom), root cellars dug into the hills, the castle's throne room and great hall (library, armoury) with a rope ladder up to it<br>• New items (Tin Whistle, Film Splicer, Clay Mallet, Picnic Basket, Pocket Sunbeam) in hutches, drawers, cellars and coffers<br>• The Potholes: ambience, and dust storms every few minutes that kill you in seconds unless you're down a deep pothole or inside an obelisk |
| Alpha 1.06 | 21 Nov | A hand-made 1930s town (Level 94) behind a mint-green door, and stray furniture in Level 0.<br><br>**Added**<br>• Level 94: a hand-made 1930s town (fountain of Almond Water, milk vans of Almond Milk, siren poles that play a happy tune by day, hills, a floating castle), reached through a rare mint-green door in Level 0<br>• At night the music stops and the Animations come out<br>• Level 0 now has stray furniture: chairs, desks, filing cabinets and lamps, some clipped into walls, sunk into the carpet or knocked over |
| Alpha 1.05 | 21 Nov | Momo's head wobbles less in a chase, and her face jumps out at you when your sanity is low.<br><br>**Added**<br>• Below 25 sanity, Momo's face jumps out at you on your screen now and then, with a scream<br><br>**Changed**<br>• Momo's head only wobbles a little while she chases you, with the odd small twitch, instead of shaking |
| Alpha 1.04 | 20 Nov | A fix for the Lost Compass.<br><br>**Fixed**<br>• The Lost Compass points to the right crawl hole inside mills in the Fisher Mill dimension |
| Alpha 1.03 | 20 Nov | Every custom item becomes an animated 3D model, and loose outlets appear.<br><br>**Added**<br>• Loose outlets: one outlet in a thousand trembles; punch it and it bursts, leaving a hole with a momoling crawling out<br>• Operators can loosen an outlet with `/backrooms loosen`<br><br>**Changed**<br>• Every custom item is a 3D model, animated (see "Items" below)<br>• `/backroomskit` gives 10 Almond Water and 10 steak |
| Alpha 1.02 | 20 Nov | A command to find level teleporters.<br><br>**Added**<br>• `/backrooms locate [any\|crawl_hole\|sewer_grate\|manhole\|generator]` finds the nearest level teleporter block |
| Alpha 1.01 | 20 Nov | Each level gets its own dimension, and the first commands arrive.<br><br>**Added**<br>• Each level has its own dimension: Level 0 with the poolrooms (built on ahead of you as you walk), the Fisher Mill, and the Potholes<br>• A sewer grate under the flooded basement's water leads to the Potholes<br>• New commands: `/backroomshelp` and `/backrooms` (with `exit`, `where`, `hint`, `sanity`, `go`, `kit` and `generators`)<br><br>**Changed**<br>• Crawl holes match the wallpaper of the wall they are in |
| Alpha 1.0 | 20 Nov | The jar is renamed, and everything from the indev is gathered into the first alpha.<br><br>**Added**<br>• Everything up to here: Level 0 and its generators, Momo, the poolrooms, The Bacteria, the Fisher Mill and its basements, Momo's den, The Fisher Mill Lifeform, sanity and Almond Water, Level 0's basement, and the Potholes (2048 blocks square, in its own dimension)<br><br>**Changed**<br>• The jar renamed (it was `backrooms-wallpaper-1.0.0.jar`) |
| Indev 0.16 | 20 Nov | Strange rooms and relics in the Potholes.<br><br>**Added**<br>• Strange rooms in the Potholes' hollow obelisks (shrine, glyphs, inverted, embers)<br>• Five relics: the Wayfinding Shard, Humming Stone, Stillwater Vial, Hollow Feather and Sodium Ember |
| Indev 0.15 | 19 Nov | The Potholes, an ultra-rare level.<br><br>**Added**<br>• **The Potholes**, an ultra-rare level behind the Potholes Generator: a dark lot of asphalt and potholes under a concrete roof, 4 x 4 pillars, hollow obelisks with metal ladders<br><br>**Changed**<br>• Level 0's basement made rarer and grimier, with puddles |
| Indev 0.14 | 19 Nov | Sanity, Almond Water, stockrooms and Level 0's basement.<br><br>**Added**<br>• Level 0: new wallpapers and districts, **stockrooms** with supply boxes, **sanity** and **Almond Water**, and **Level 0's basement**<br><br>**Fixed**<br>• The poolrooms' stairs: a square spiral you can walk both ways |
| Indev 0.13 | 19 Nov | The blobs and the Fisher Mill Lifeform.<br><br>**Added**<br>• The pulsing **blobs** in the muddy basement, and the three-legged thing inside them: **The Fisher Mill Lifeform**, with its own groaning sounds, crouching after you into low places |
| Indev 0.12 | 19 Nov | The Fisher Mill's basements and Momo's den, and the Full Backrooms Generator.<br><br>**Added**<br>• The Fisher Mill's **basements** (muddy and flooded), **Momo's den** with **momolings**, blood stains, shelving, pipes and its own ambience<br>• The **Full Backrooms Generator** (5 x 5 sections) |
| Indev 0.11 | 19 Nov | The Fisher Mill is widened and filled with loot and sounds.<br><br>**Added**<br>• Rusted chests and loot, the ward candle, mill sounds<br>• Momo screams while hunting and breathes while stalking<br>• The Fisher Mill's Disease shakes your vision<br><br>**Changed**<br>• The Fisher Mill widened (150 x 125, a stairwell each side) |
| Indev 0.10 | 18 Nov | The Fisher Mill, an abandoned flour mill behind a crawl hole.<br><br>**Added**<br>• **The Fisher Mill**, through a crawl hole: a dark, abandoned ten-floor flour mill with machine halls, hallways, storage, offices, control and utility rooms, sliding doors, asbestos areas, two stairwells with yellow handrails, and 100 graffiti pieces |
| Indev 0.09 | 18 Nov | The poolrooms' dark level, with canals, cascades and waterfalls.<br><br>**Added**<br>• The poolrooms' dark level, pools, canals, cascades and waterfalls, light types and fittings<br>• Rare staircases to other floors of Level 0 |
| Indev 0.08 | 18 Nov | Round arches.<br><br>**Added**<br>• The **round-arch** block set, for every wall material, used in Level 0 and the poolrooms |
| Indev 0.07 | 18 Nov | Generation as a patchwork of districts.<br><br>**Added**<br>• The rare **Pitfalls**<br><br>**Changed**<br>• Generation as a patchwork of **districts** like the Level 0 maps, a hallway network, themes blending across sections |
| Indev 0.06 | 18 Nov | Level 0's fittings.<br><br>**Added**<br>• Level 0's fittings: white baseboards, outlets, working light switches (mostly duds) and thermostats, crown molding and framed doorways, all as 3D models |
| Indev 0.05 | 18 Nov | Themed sections, the first poolrooms and The Bacteria; the mod is renamed.<br><br>**Added**<br>• Themed sections, the first **poolrooms**, **The Bacteria** (five kinds, each with its own model and voice, chasing on foot) and level ambience<br><br>**Changed**<br>• The mod renamed *linusisthebestfr's backrooms mod* (the jar kept its old name until Alpha 1.0) |
| Indev 0.04 | 18 Nov | Momo arrives.<br><br>**Added**<br>• **Momo**: a bird-bodied figure with white eyes, with her own sounds, and she attacks<br>• More wallpapers; guaranteed tall halls |
| Indev 0.03 | 18 Nov | The Backrooms Generator.<br><br>**Added**<br>• The **Backrooms Generator**: 201 x 201 sections that join up, different every time, with rare long hallways and big rooms |
| Indev 0.02 | 17 Nov | Carpet, ceiling tiles and lights.<br><br>**Added**<br>• Indestructible Level 0 carpet (with stairs and slab), ceiling tiles, ceiling lights and flickering lights |

</details>

## A look around

All taken in the game.

| | |
|---|---|
| ![Level 0](samples/levels/level0.jpg)<br>**Level 0** | ![The Office Floors](samples/levels/offices.jpg)<br>**The Office Floors** |
| ![Liminal Home](samples/levels/liminal_home.jpg)<br>**Liminal Home** | ![Level Fun](samples/levels/level_fun.jpg)<br>**Level Fun = )** |
| ![Level 9223372036854775807](samples/levels/level_64bit.jpg)<br>**Level 9223372036854775807** | ![The Abandoned Studio](samples/levels/studio.jpg)<br>**The Abandoned Studio** |
| ![Pipe Dreams](samples/levels/pipe_dreams.jpg)<br>**Pipe Dreams** | ![The poolrooms](samples/levels/poolrooms.jpg)<br>**The poolrooms** |
| ![The Parking Lot](samples/levels/parking_lot.jpg)<br>**The Parking Lot** | ![The Fisher Mill](samples/levels/fisher_mill.jpg)<br>**The Fisher Mill** (with night vision) |
| ![The Potholes](samples/levels/potholes.jpg)<br>**The Potholes** | ![Motion](samples/levels/motion.jpg)<br>**Motion** |
| ![The Dreamworld](samples/levels/dreamworld.jpg)<br>**The Dreamworld** | |

**The industrial doors**, one of each style:

![Six industrial doors opening and shutting](samples/doors/all_six.gif)

**The flashlight**, which doesn't flicker any more when you turn:

![Turning round with a lit flashlight](samples/flashlight/turning.gif)

## Installing

**Where the jar is.** On the [Releases](https://github.com/MrClockOFFICIAL/backrooms/releases) page of this repository. Open the newest
release and download the file under **Assets**. It is for Minecraft **26.3**. (The mod is too big to keep in the repository itself. The
zip in [`dist`](dist) is an old build, from 11 December.)

**Extracting it.** If the download is a `.zip`, the jar is inside: `linusisthebestfr-backrooms-mod-beta-1.3.jar`.

- **Windows:** right-click the `.zip`, choose **Extract All...**, then **Extract**. The jar is in the folder that opens.
- **macOS:** double-click the `.zip`. The jar appears next to it, in the same folder (usually Downloads).
- **Linux:** `unzip linusisthebestfr-backrooms-mod-beta-1.3.jar.zip`

Don't unzip the jar itself: Minecraft loads the `.jar` file as it is.

**Putting it in.**

1. Install [Fabric Loader](https://fabricmc.net/use/installer/) (0.20 or newer) for Minecraft 26.3, and run the game once
   with the Fabric profile so it makes its folders.
2. Download [Fabric API](https://modrinth.com/mod/fabric-api) for 26.3 (the mod is built against `0.166.2+26.3`).
3. Open your `mods` folder and put both jars in it:
   - **Windows:** press Win+R, type `%appdata%\.minecraft\mods`, press Enter.
   - **macOS:** in Finder, Go > Go to Folder..., type `~/Library/Application Support/minecraft/mods`.
   - **Linux:** `~/.minecraft/mods`

   (If there's no `mods` folder, make one, named exactly `mods`.)
4. Start Minecraft with the **Fabric** profile. Java 25 is needed (the launcher's own Java is fine).

Only keep the newest backrooms jar in your `mods` folder: take an older one out before you put a new one in. If you
build it yourself instead (`./gradlew build`), it is for Minecraft 26.3 (with Fabric API `0.166.2+26.3`), and the jar is `build/libs/linusisthebestfr-backrooms-mod-beta-1.3.jar`.

Everything the mod adds is in its own **Backrooms** creative tab (Momo and the Bacteria in Spawn Eggs too).

## The levels

| Level | What it is |
|---|---|
| **Level 0** | The yellow rooms, endless in every direction, some of them several floors high |
| **The Office Floors** | Six endless floors of empty offices over Level 0, bright and clean at the bottom, dark and falling apart at the top |
| **Liminal Home** | An endless house on thirteen floors, lights on, nobody in |
| **Level Fun = )** | A party that's always about to start, a long way down a hall in party colours |
| **Level 9223372036854775807**, "64-bit Integer" | A staircase of floating concrete steps round nothing, in a white shaft, each step with its own number |
| **The Abandoned Studio** | An endless recording studio on three levels, with nobody working in it |
| **Pipe Dreams** | Hot, narrow service tunnels full of pipes, on six depths |
| **The poolrooms** | Endless white-tiled pool halls, tunnels, vaults and baths on six floors, from a bright roof to the dark deep |
| **The Parking Lot** | An endless concrete garage eight floors deep, with people living in it |
| **The Fisher Mill** | An abandoned fifteen-storey flour mill, with silos and a basement |
| **The Potholes** | A dark, endless lot of asphalt and potholes under a concrete roof, with obelisks and dust storms |
| **Motion** | A town of cream houses, then hills that never end, and a castle over them |
| **The Dreamworld** | A bright, quiet dream of nineteen places, with nothing alive in it |

There are more than these. See [The secret levels](#the-secret-levels), if you must.

All of it is indestructible in survival (except what you build yourself, and the things you're meant to pick up).

### Getting in, and around

From the overworld you always come out in Level 0. The rest join up below it, above it and beside it, and you can find your way through on foot.

<details>
<summary><b>Every way in and out, and between the levels (spoilers)</b></summary>

**From the overworld into Level 0:**

- **The Reality Displacement Device**: build one and open a rift (see [its own section](#the-reality-displacement-device)).
- **Flickering walls in mineshafts.** About one mineshaft chunk in eight has a patch of wall, two blocks high, that
  flickers through the backrooms' yellows. Walk into it.
- **Suffocating in sand or gravel.** Buried under it, each time it would hurt you there's a one in three chance you slip
  through instead.
- **A Backrooms Generator** (creative, or `/backrooms generators`): place it and right-click it.

Whichever way, you come out in Level 0 **at the matching place: one block in the backrooms is twelve out in the world**
(x and z divided by 12), always on the lowest floor.
The first time you step into the backrooms from outside, your spot is saved, and `/backrooms exit` (operators) takes you
back there.

**Between levels:**

| From | To | Way |
|---|---|---|
| Level 0 | The Parking Lot | A rare stairwell going down to a steel door; or a patch of flickering wallpaper (about one section in six) |
| Level 0 | The Office Floors | A very long stairwell (about one section in five of those with upper floors), a lift lobby (about one section in sixty), or, rarely, a ladder up into a ceiling hatch |
| Level 0 | The Abandoned Studio | The darkest hole of some pit grids, or a spiral stairwell of about 200 steps |
| Level 0 | Level 9223372036854775807 | If a shelf won't sit still, push through it |
| The Office Floors | Liminal Home | A white door with light under it, and the same door back |
| Liminal Home | Level Fun = ) | There's a birthday somewhere in the house |
| The Office Floors | The overworld | Rarely, a door |
| Level 0 | The poolrooms | The old pools under Level 0, where the floor gives way; the glowing doorway at the bottom of their deepest pool |
| Level 0 | The Fisher Mill | A wall that has been torn open (about one section in fourteen); each leads to its own mill, and caves in behind you. In ground built before Beta 1.3, a crawl hole low in a wall, which goes both ways |
| Level 0 | Motion | The Door to Motion, a mint-green door on a wall in about one section in forty |
| The Parking Lot | Level 0 | The door at the top of about one stairwell in four |
| The Parking Lot | Pipe Dreams | Where the pipes under the ceiling get thicker and thicker, and back the same way |
| Level 0 | The overworld | A Reality Displacement Device built in Level 0 (out at twelve times the distance) |
| The Fisher Mill | The Potholes | The sewer grate in a mill's basement; the manhole there brings you back |
| Motion | The Dreamworld | Motion's great crater; the one in the Village Hills drops you back |

**The dimensions** they're in: Level 0 is `backrooms:level0`, with the Office Floors high up in it and the Studio far below; then `backrooms:liminal_home`, `backrooms:level_fun`, `backrooms:level_64bit`, `backrooms:pipe_dreams`,
`backrooms:poolrooms`, `backrooms:level1` (the Parking Lot), `backrooms:fisher_mill`, `backrooms:potholes`, `backrooms:level94` (Motion) and `backrooms:dreamworld`.

**Dying in the backrooms** doesn't get you out: whoever dies in any backrooms level wakes up somewhere random in Level 0
(built if need be), whatever their spawn point. A bed in a settlement or a sleeping bag changes that.

#### Rifts: the old way in

Before the Reality Displacement Device (Alpha 1.14 to 1.15.02), the way in was an **Electromagnetic Sensitive Block**. It can't be crafted any more, but rifts already open in a world still work. It was crafted like this:

```
I C I      I = iron ingot     C = copper ingot
A R A      A = amethyst shard R = block of redstone
I C I
```

You set it down where there's room above it and gave it a redstone signal (a lever, a button, a block of redstone beside it). It shorts out with a crackle and is gone, and where it stood there's a **rift**: a thin, jagged crack in the world, three blocks tall, glowing light blue, humming. (It faces you: the crack runs across the way you were looking when you placed the block. If there isn't room for three blocks of it, the block just fizzles.)

Step into it. From the overworld (or anywhere outside the backrooms) you come out in **Level 0**, and **one block in the backrooms is twelve blocks out here**: a rift opened at x 1200, z 1200 comes out near x 100, z 100. A rift opens on that side too, behind you, and the two are joined: step back in and you're home. Build one inside the backrooms (any level) and it leads back out to the overworld at **twelve times** the distance. The scale is for rifts only: every other way in and out works as before.

</details>

### Level 0

<img src="samples/levels/level0.jpg" alt="Level 0" width="640">

The yellow rooms. Wallpaper, damp carpet, and lights that hum. It doesn't end in any direction, and it was never an office that made sense. New worlds get a mix of two kinds of ground, and you walk from one into the other:
room after room with doorways between, and one open floor with walls standing about in it for no reason.

There's something to eat and drink, if you look for it. You aren't always alone.

<details>
<summary><b>Everything about Level 0 (spoilers)</b></summary>

#### The three styles

Level 0 comes in three styles:

| Style | What it's like |
|---|---|
| **Rooms** | Room after room, doorway after doorway: offices, halls and corridors, closest to how Level 0 used to be |
| **Open** | One yellow floor that doesn't end. Walls stand about in it for no reason, and you see a long way between them. Now and then the floor goes up or down a step or two. A tenth of it is dark. There is next to nothing in it |
| **Hybrid** | Both, in areas a few hundred blocks across, about half and half, and you walk from one into the other. Where you first arrive it's mostly Rooms |

| | |
|---|---|
| ![](samples/level0_styles/transition.jpg) | ![](samples/level0_styles/step_edge.jpg) |
| ![](samples/level0_styles/pillar_dark.jpg) | ![](samples/level0_styles/long_corridor.jpg) |

New worlds get Hybrid. A world from before 1.3 goes on with Rooms, joined to what's there by a wall with a few doorways in it,
and nothing that's already built is touched. `/backrooms level0 style` changes it for what's built from then on. In
`config/backrooms_level0.json`:

| Setting | Default | What it does |
|---|---|---|
| `preset` | | `rooms`, `kane` (nothing but Open, nearly silent and nearly empty) or `hybrid`: sets the ones below once, and you can change them after |
| `style` | `hybrid` | What new worlds get |
| `hybridOpen`, `hybridArea` | 0.5, 3.2 | How much of Hybrid is Open; how wide its areas are, in sections of 200 blocks |
| `hybridFade`, `hybridKeep` | 40, 0.25 | How near the open floor, in blocks, rooms get plainer; how many of the furnished and strange ones are left there |
| `openDark` | 0.10 | How much of the open floor is dark |
| `openSplit` | 0.25 | How much of it is off the main level |
| `openRepeat` | 15 | One patch in this many is one you may have seen before (0: none) |
| `openProps`, `openFixtures`, `openSpeakers` | 0.12, 0.35, 0.3 | How many of the loose things, the outlets and switches, and the speakers there are, beside Rooms |
| `openWrongHeight` | 6 | One switch in this many is a block too high |
| `openLoneThing`, `openSlant` | 5, 4 | One section in this many has a single chair or table in it; or a wall that runs at a slant |
| `pillarDark`, `greatPits`, `crawlRooms`, `emptyHall`, `longCorridor` | 30, 50, 40, 50, 120 | One section in this many has one of the places where the size of everything is wrong |

In the open parts there are rare places where everything is far too big, or far too low. You may also pass the same corner twice. The hum belongs to the lights. Where they are dead, listen.

#### Floors

Every new section has one main floor, with ceilings 3 to 12 blocks high. In about one section in fifty part of it is a block or two higher or lower, up a ramp. About half have more above it, up a staircase with landings (each one
has a two in five chance of another above it; a few reach six). The upper floors go on for ever like the main one, with more staircases down (and now and then up) along the way. Each is darker and emptier than the last, with
its own random look, now and then a long ramp up to a raised gallery, and about one in ten has an atrium: a balcony with railings round a deep void,
with a pool three deep at the bottom and a ladder out. Whichever way you come in, you arrive on the lowest floor, whatever your height in the overworld.
Sections built by older versions keep the floors they had (up to twelve).

Each floor is split into **zones** of very different sizes, and each zone is a kind of space picked by weight, held back
next to a zone of the same kind (so the same thing doesn't repeat side by side), and steered toward the weights over the
whole floor. The weights are in `config/backrooms_level0.json`:

| Kind | Weight | What it is |
|---|---|---|
| Offices | 40 | The classic: rooms off corridors, columns, half-height partitions with a wooden cap |
| Large open rooms | 20 | Wide carpeted halls with pillars, lights in a grid, now and then a partial wall |
| Corridors | 20 | L, T and X junctions, branches, dead ends, widths that change; some have pitfalls |
| Atriums and multi-floor spaces | 4 | Two to six floors high: some with balconies and railings round a void, some a sheer drop you can fall down |
| Furnished rooms | 1 | **Lived-in rooms**, each kind its own zone, opening onto the zones round them: see [below](#furnished-rooms) |
| Unusual spaces | 2 | Storage and maintenance rooms with shelving, furniture piles, floors full of sunken holes, colonnades of arched windows, abandoned **laboratories** (research for the [Reality Displacement Device](#the-reality-displacement-device)) and, about one zone in a hundred, an **indoor garage street** |

Zones are joined by doorways (one to three on every shared wall; some round-topped and two wide, now and then a big round
arch four wide, now and then a wide opening). Every floor has fixed doorways on each edge that the neighbouring section
works out the same way, and a final pass makes sure every open space can be walked to: anything left cut off gets a passage
knocked through. **Stairwells** climb from each floor to the next (one or two per floor), with a railing round the hole at
the top. A tall space through several floors is built all at once, so you never look up into nothing.

Stairwells down to the Parking Lot, torn walls to the Fisher Mill, supply boxes, stray furniture, camps, flickering wallpaper, the intercoms, basements and pitfalls are all on the bottom floor.

**Older sections.** Sections explored before Beta 1.0 keep the old one-floor layout (a patchwork of districts: mazes,
pillar halls, parallel halls, offices, partitions, rooms within rooms, cubicle farms, zigzag halls, atriums, 12-high
halls, and the rare Pitfalls). They stay exactly as they were, and new sections line up with them.

#### Places you may come across

- **The Pit Grid**, **the Long Hall**, **Thresholds**, **Dead Lights**, **the Break Room**, **the Lone Chair**, **the Living Corner**, **the Low Rooms**, **the Exhibit Corridor**, **the Leaning Pillars**, **the Chamfered Passages**, **the Overhang** and **the Showroom**.
- **Deep-frame halls**, **an auditorium**, **an attic hall** (sloped ceiling, pressed tin, skylights, green columns), **a mannequin room**, **an abandoned store**, and **a window wall** with a ladder to a bare hole. With them: mannequins, a chandelier, a monitor rack, folding chairs and floor decals.
- **Crawlspaces** over the ceiling, up a metal ladder, with ledges in the tunnels.
- One very rare place, called **The Photo**. You may feel you have seen it before.
- And somewhere in Level 0, **a shop is closing down**. If a shelf won't sit still, push through it.
- There's a way out that very few will find.

#### Walls, floors and wallpaper

**Wallpapers.** Ten wallpapers come in big regions laid over the whole world, about 220 blocks across, so the wallpaper
carries on across sections: classic chevron (by far the most common: about 95 in 100), dots, floral, floral stripe, grasscloth, damask, argyle,
pinstripe, trellis, and water-stained.

There are newer ones besides, and wood, mustard and pale floors. The level has six finishes: classic (about 95 in 100), pale, arcade, manor, waiting and red.

#### Doorways, baseboards, molding, outlets, switches and thermostats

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
Bacteria are 2.9 blocks tall, but they crawl through a 2-high doorway (slowly and noisily); anything
lower, they can't enter. They only ever turn up where they can walk to you.

| | |
|---|---|
| ![](samples/53_doorway.jpg) | ![](samples/54_doorway_angle.jpg) |

Every wall also gets an old plaster **crown molding** where it meets the ceiling: real 3D, chipped
and cracked, meeting properly at corners and running over doorways too. Each wallpaper has a "with
Crown Molding" block for the top block of every wall.

The **wallpaper** is old. It has yellowed in patches, it is creased and water-marked here and there,
and now and then a corner has let go of the wall.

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

#### Ceiling and lights

* **Ceiling Tile**: one drop-ceiling tile per block. Each edge carries half a T-bar,
  so a ceiling of them forms a continuous grid.
* **Light**: a flush fluorescent panel that fits the same grid. Light level 15,
  rendered unshaded so it glows.
* **Flickering Light**: the same panel with a failing ballast. Mostly on (light 15),
  it cuts out for a few ticks at a time (light 3), often stuttering several times
  before settling. It runs on its own scheduled ticks, so no redstone is needed.

There are three newer styles of light besides, and a crooked hanging tube.

#### Round arches

Every wall material comes with a set of **round-arch pieces**: every wallpaper, pool
tile and dark pool tile (16 materials, all indestructible), and there is a chamfered arch too. The curve is a true curve (smooth, not stair-stepped), and the hitbox follows it.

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

#### Furnished rooms

Now and then a zone is a furnished room instead of bare offices: a **piano room** (upright piano and stool, patterned rug, easels, bookshelves, armchairs), a **dining room** (a long table with chairs, an arched fireplace with candles and a clock, a sideboard), a **laundry and storeroom** (washing machines, wicker baskets, barrels, leaning planks, a wagon wheel, tyres), a **lounge** (red sofas and armchairs round a coffee table), a **conference room** (a long table with navy office chairs) and a **red-carpet hall** (paintings down both walls, benches). There's also a **waiting room**, a **manor suite** and a **study**. Doorways between their rooms have a casing: a **carved** one with an arched head, a shell and a broken pediment, a **patchwork** wooden one, or a plain **mint** one (no door, no round window: it's only a frame), and some walls have a **leaded window** onto the room beyond. The ceilings are a block higher than the offices'. There are 26 pieces to craft (piano, fireplace, sofa, safe, rug, paintings and more), and eight more such as the radiator, water cooler, wardrobe and wall TV.

Unlike the level's own blocks, the furniture, paintings, fireplace, door frames, red carpet and window **can be crafted and mined** (each drops itself); they're all in the Backrooms creative tab. Sections you explored before this update keep what they have: only floors built afterwards can hold furnished rooms.

#### Stray furniture

Each Level 0 section has 4 to 14 pieces of furniture left where they don't belong: stacking chairs, office chairs, folding tables, metal office desks, filing cabinets and floor lamps. Against a wall, most are clipped halfway into it at a skew. Out in the open, they stand about, now and then knocked over or sunk into the carpet. They're only placed where they can't block a way through.

#### Stockrooms and supply boxes

About one section in ten has a **stockroom** district: small storerooms with a concrete floor and dusty, bent steel shelves.
About half of the shelves have food on them. Look at a can, a bottle or a box and use it, and it's yours. Use one on a gap
to put it back. Some of it went off long ago, and you can tell: swollen cans, cloudy bottles, damp boxes. Eat it and you'll be sorry.
Shelves fill up again, slowly, but never while anyone is near.

There are taped-up **supply boxes** too, in seven sizes, from one you could carry under your arm to one as big as a wardrobe.
Open a box (use it) and its contents spill out, once: about half of them **Almond Water** (`backrooms:almond_water`), otherwise crackers
(`backrooms:crackers`), torches, wall chalk, paper or string. Bigger boxes hold more. Opened boxes stay open
and empty. The Level 0 basement has the odd box too.

#### The intercom

Level 0 has a PA. About ten **intercom speakers** to a section, beige boxes with slotted grilles, bolted high on the walls, all on one line: the same track plays through every one of them at once. Its tracks: *All That Follows Is True*, *Old Home Not Yet Built*, *Still Life*, *Sealed Away*, *Furniture Lament*, *Childishly Fresh Eyes*, *Heavenly Windows*, *Into Each Other's Eyes* and *Warm Nights*, in random order (never the same one twice running), each starting straight in, with twenty seconds to a minute of quiet between; and, rarely (one pick in thirty), *Pipes*. (*Furnished Dead End* is off the air for now.) *Warm Nights* is on old tapes too.

You can hear it anywhere in Level 0. Right by a speaker it's clear; the further you are from the nearest one the quieter it gets, until, a long way from any, it's only a whisper. (A floor up or down counts for more than the same distance across.) It plays on the Jukebox/Note Blocks volume slider. It's one broadcast for everyone: come into Level 0 partway through a track and you hear it from the same moment everyone else is at, not from the top.

#### Flickering wallpaper

About one Level 0 section in six has a patch of wall, two blocks high, whose paper won't sit still: the whole block flickers through shades of the backrooms' yellow, pale to dingy and back, and buzzes like a bad tube. It looks solid. It isn't: walk into it, all the way in, and you **noclip** through it, out of Level 0 and into **the Parking Lot**.

#### Loose outlets

About one outlet in a thousand in Level 0 is loose: something is behind it. When you're within about 14 blocks, it trembles now and then, a quick shiver of the plate with a faint scratching. Punch it and it bursts off the wall. You get a spray of sparks, a ragged hole in the baseboard (in that wall's own paper, with old wiring hanging out), and a small momoling squeezes out, angry with whoever punched it. Ordinary outlets don't react to punching.

#### The basement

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

#### Building it yourself: the generators

Place a **Backrooms Generator** and right-click it. Outside the backrooms it builds the section of Level 0 you're
standing in (in Level 0's own dimension, at the same coordinates) and puts you there; inside, it builds the next section
along. Sections are 200 blocks across on a fixed grid and always join up with their neighbours.

Place a **Full Backrooms Generator** and right-click it. It builds **5 x 5 sections of the
backrooms, 1000 x 1000 blocks**, all on one floor and joined up, with you in the middle one.
What's in each section is rolled separately: **97% Level 0, 3% the Poolrooms** (the floor
gives way into them). It tells you how many ways down to the poolrooms are out there. (It
used to roll Fisher Mills too; they come with Level 0's own torn walls now.) Sections already built
are left alone. It's a lot of building: the game stops for a minute or so while it works
(about 75 seconds on the slow test machine). The test rolls it 100,000 times and builds a
full 5 x 5 grid.

![](samples/193_full_generator_fisher_mill_hole.jpg)

</details>

### The Office Floors

<img src="samples/levels/offices.jpg" alt="The Office Floors" width="640">

If you climb high enough, the yellow stops. There are six floors of offices up there. They never end, and nobody works there.

<details>
<summary><b>Everything about the Office Floors (spoilers)</b></summary>

They're over Level 0 in the same dimension: no teleport, only a long way up. There are more than 170 kinds of object in them.

**Getting there.** Three ways, all from Level 0: a very long stairwell, at the top of a section that has upper floors; a small lobby with a lift in it; and now and then a ladder up to a hatch in the ceiling, which comes out in a closet. All of them go back down too.

**The floors.** The lowest is bright and clean. Each one above has fewer lights and more damage, and the sixth is nearly black: missing ceiling tiles, hanging wires, peeling walls, stained carpet.

**Around you.** Empty open offices with pillars, cubicle farms, filing rooms, glass-walled rooms, long corridors of doors, meeting rooms, small private offices, copy rooms, break rooms, server rooms, mail rooms, archives, receptions and restrooms. There are cafeterias with their kitchens, call centres, boardrooms, nurses' rooms, mothers' rooms, gyms, supply cages and long galleries of windows; and behind them the boiler rooms, air plants, loading bays, security rooms, print shops and phone exchanges. The two lowest floors have lobbies for parking, with no cars and no way in for one.

Now and then a space goes through more than one floor: an **atrium** with balconies, open stairs and a skylight, a **mezzanine** over an open hall, or an **auditorium** facing a curtain.

Every few minutes' walk there is a core with two stairwells, three lifts, a restroom and a janitor's closet.

**Between floors.** The stairs always work. Some lifts move: get in and press the panel for the next floor. They don't always stop where you asked. Some are jammed open, with a ladder in the shaft. The rest never open. In the worst places the floor has given way, and you drop to the one below, unhurt.

**Things that do something**
- **Water coolers** have a few drinks in them, and then they're empty.
- **Vending machines** are mostly dead. A lit one gives you crackers, once.
- **Phones** ring now and then. You can pick one up.
- **Copiers and printers** can be started. Sometimes they start by themselves.
- **Drawers, cabinets, trays and mail slots** can be searched. Some have a paper in them; there are thirteen to find.
- **Light switches** by the doors work the lights near them.
- **Computers** are nearly all dead.

**EXIT signs** are everywhere. Don't follow them.

**You are not the only one here.** [Still Lifes](#still-lifes) sit at the desks, a little more often than anywhere else. Something fits in these ceilings as well as in Level 0's. Momo comes up too. The Bacteria don't.

There are also rare places, and some of them are wrong.

**Settings:** `config/backrooms_offices.json` has the rarity of each way up and rare place, how dark and how damaged each floor is, how many lifts work, how often phones ring and printers start, and how much is in a water cooler. The number of floors is fixed at six.

**Commands:** `/backrooms go offices [1-6]`, `/backrooms locate offices <thing>`; `/backrooms where` names the floor.

| | |
|---|---|
| ![](samples/offices/cubicles.jpg) | ![](samples/offices/files.jpg) |
| ![](samples/offices/doors.jpg) | ![](samples/offices/dark.jpg) |
| ![](samples/offices/atrium.jpg) | ![](samples/offices/auditorium.jpg) |

![](samples/offices/new_areas.jpg)

</details>

### Liminal Home

<img src="samples/levels/liminal_home.jpg" alt="Liminal Home" width="640">

It's somebody's house, except it doesn't end. The lights are on, and nobody's home.

<details>
<summary><b>Everything about Liminal Home (spoilers)</b></summary>

![](samples/liminal_home/living.jpg)

A white door somewhere on the Office Floors, with light under it. Open it.

Each house makes sense: a front hall, stairs, a living room into a dining room into a kitchen, bedrooms and a bathroom over them, an attic over those, a basement below. Then a closet, a hallway or a basement door leads into the next one. There are four floors over the one you arrive on and eight under it, and they all go on for ever. Nobody's home. Nothing lives there, nothing follows you in, and Momo has nothing to say.

**Getting back.** You arrive in a small office with the same white door in its wall. It takes you back to where you were. There are others in the house; each leads somewhere on the Office Floors.

**The rooms.** Hallways, living rooms, kitchens, dining rooms, bedrooms, bathrooms, laundry rooms, closets, sunrooms, home theatres, attics, garages, great rooms two floors high, rooms somebody was still decorating, and basements under basements, with more of the lights out the further down you go. Some have nothing in them but carpet. Windows never show you anything.

**The street.** Every few minutes of walking a front door opens onto a street: asphalt, a double yellow line, lawns, picket fences, mailboxes, garages and lamps, with whole houses down both sides, all of it in one long yellow hall under ceiling lights and slow fans. You can walk into every house.

**The strange parts.** Some rooms have gone wrong. You find one every few minutes.
- **The wrong size:** a kitchen with its ceiling just over your head, a living room and dining room built for somebody twice as tall, and a hallway that gets narrower and lower the further in you go. For the last of it, hold sneak and crawl.
- **Too many of one thing:** a room that is all doors, a bathroom of nothing but sinks, beds from wall to wall, a wall of televisions, all on.
- **The same bedroom, again.** Sixteen of it, each leading into the next. It isn't quite the same every time.
- **The carpeted basement:** bare carpet, stairs that turn away behind an oak post, a doorway with nothing lit behind it, and a laundry room where everything is blue.
- **The back garden:** plastic grass, a swing set, a paddling pool and a barbecue, under a summer sky somebody painted on the ceiling round the light panels.
- **The house of stairs:** four floors of red carpeted stairs and landings, going every way, with doors where nobody could reach them.
- **A house inside a house:** one in the dark with its lights on, one in its living room that you crawl into, and one in there.

**The Indoor Street** is another, rarer one: rows of house fronts on two levels under an office ceiling, with porches, wall lamps and lit windows. A few of the front doors open. Some houses have the front of another house inside them.

**Things that do something**
- **Fridges** sometimes have food in them, until they don't. **Taps** help a little with thirst.
- **Lamps, wall switches and ceiling fans** turn on and off. **Televisions** change when you press them.
- **Drawers and cupboards** can be searched, and some have a paper in them.
- **Beds** are taken.
- The **phone** in the kitchen rings, rarely. You can pick it up. The **washing machine** sometimes starts itself. The **doorbell** goes, and you won't find the door.

**Your sanity** holds for about ten minutes, then goes down very slowly.

There are rare places. Some say one of the front doors opens onto daylight.

**Settings:** `config/backrooms_liminal_home.json` has the rarity of the doors, the Indoor Street, the great rooms and the strange rooms and places (`strangeRoom`, `strangePlace`; 0 for none), how often each kind of room comes up, how many floors there are up and down, how dark the basements get, how much is in a fridge, how fast the fans turn, and how often things ring.

**Commands:** `/backrooms go liminal_home`, `/backrooms locate liminal_home <place>`, `/backrooms locate offices liminal_home_door`; `/backrooms where` names the room and the floor.

| | |
|---|---|
| ![](samples/liminal_home/suburban_street.jpg) | ![](samples/liminal_home/kitchen.jpg) |
| ![](samples/liminal_home/great_room.jpg) | ![](samples/liminal_home/basement.jpg) |
| ![](samples/liminal_home/strange_places.jpg) | ![](samples/liminal_home/strange_rooms.jpg) |

</details>

### Level Fun = )

<img src="samples/levels/level_fun.jpg" alt="Level Fun" width="640">

A party that's always about to start. The tables are laid, the cake's out, the balloons are up. All it needs is guests.

<details>
<summary><b>Everything about Level Fun (spoilers)</b></summary>

![](samples/level_fun/entrance.jpg)

**Getting there.** There's a birthday in Liminal Home. If somebody has left you an invitation, bring it: the doors are locked, and they do like people to have a ticket. Some say the ball pits go somewhere, too.

**What's there**
- **The halls**, in red, orange, yellow and four kinds of carpet, for as far as you like to walk. It's bright near the door. It isn't, further in.
- **Party rooms:** ones laid for twenty, one laid for one, one laid along a table you can't see the end of. Rooms of paintings, rooms with a stage, an arcade under black light.
- **The Play Rooms**, as big as a sports hall: bounce houses, climbing frames, slides, nets, and ball pits. Hold your breath.
- **The Kitchen.** You can smell it before you find it.
- **Smoke**, in places. Keep low.

**Advice**
- **Don't trust the walls.**
- **Don't eat the cake.**
- The things in cans make you feel wonderful. That's what's wrong with them.
- If someone in a gas mask waves at you, they're probably real.
- If someone else waves at you, wave back, and don't follow.

There's a way out. It won't look like fun.

**Things that do something:** presents, piñatas, balloons, jukeboxes, drums, arcade machines, prize counters, fridges, party horns. Most of them make a noise. Noise gets noticed.

**Settings:** `config/backrooms_level_fun.json`. **Commands:** `/backrooms go level_fun`, `/backrooms locate level_fun <place>`; `/backrooms where` names the kind of room. For operators: `/partygoer spawn <kind>`, `/partygoer party`, `/partygoer debug`.

| | |
|---|---|
| ![](samples/level_fun/party.jpg) | ![](samples/level_fun/play.jpg) |
| ![](samples/level_fun/halls.jpg) | ![](samples/level_fun/partygoers.jpg) |
| ![](samples/level_fun/blacklight.jpg) | ![](samples/level_fun/kitchen.jpg) |

</details>

### Level 9223372036854775807

<img src="samples/levels/level_64bit.jpg" alt="Level 9223372036854775807" width="640">

**"64-bit Integer".** A staircase you'll never finish: heavy concrete steps, hanging in the air one after another round a drop with
no bottom to be seen. There's no rail. Past the pillars there's only white.

<details>
<summary><b>Everything about Level 9223372036854775807 (spoilers)</b></summary>

- **Getting in:** if a shelf won't sit still, push through it. There's no shelf on the other side.
- **The numbers are exact.** Every step has one, and you see it when you stand there. The room you arrive in is 0.
- **Lifts** stand about on the floor of that room. Most of them work. Look before you step into one with its doors open.
- **Up** is cold, and brighter and brighter. **Down** is dark, and can't make up its mind how warm it is. When the wind starts to rise, crouch.
- **The mist** is kinder than it looks.
- **Don't stand too long in front of a door you didn't expect.**
- Other people have been this way, and some of what they left is still good.

**Settings:** `config/backrooms_level_64bit.json`. **Commands:** `/backrooms go level_64bit [step]`, `/backrooms locate level_64bit`. There are twelve papers to find in it.

</details>

### The Abandoned Studio

<img src="samples/levels/studio.jpg" alt="The Abandoned Studio" width="640">

An endless, quiet complex of recording and rehearsal studios, somewhere under Level 0. They're still set up to record. Cassettes turn up there, and you can add your own music to your own game.

<details>
<summary><b>Everything about the Abandoned Studio (spoilers)</b></summary>

*Three levels, one under another:* the top one is clean and well lit, the middle one is where most ways in lead, and the bottom one is broken and mostly dark, with about twice as many Still Lifes. Stairwells join them, and so do ladders in the Rigging. It's deep under Level 0, in the same dimension, and it's a maze: rooms lead into rooms, white corridors join some of them, about one way in four goes nowhere, and some go round in a ring. Rooms that look the same aren't always the same room.

- **Carpet rooms:** low, close and empty, with dark carpet, a dropped ceiling with tiles missing, and a light switch.
- **Speaker rooms:** tall and bright, with honey-coloured floors, fans, mirror walls, metal cabinets and black speakers with their cables trailing between them. Some have a stage, a sunken well or a gallery.
- **Long halls:** a mirror down one side, shelves and pillars down the other, and a far end you can't quite see.
- **Antenna halls:** half-height walls, old aerials, placards turning on strings, and windows. Some of the windows are red.
- **Tape rooms:** very rare. A ring of speakers, and everything in the room looks like an old recording.
- **Rooms people worked in:** drum rooms, piano rooms, echo chambers, tape archives with rows of shelves to search, equipment stores and repair workshops.
- **Foley rooms:** trays of gravel, a row of odd shoes, and a door in a frame that leads nowhere. Every footstep you take plays back a second later.
- **Mastering suites:** one chair in the exact centre, facing two huge speakers. The only silent room in the Studio.
- **Tape duplication rooms:** walls of cassette decks, all copying the same tape. A good place to find rare cassettes.
- **Radio booths:** an ON AIR sign and a live microphone. Make a noise while it's lit and every speaker nearby plays it. Others hear it too. (It's the game's own sounds; your real microphone is never used.)
- **Lighting stores:** racks of stage lamps you can switch on. Some already point at the door when you walk in.
- **The Loading Dock:** rows of flight cases and shutter doors. Most are stuck, some open on bricks, and one in many opens onto another part of the Studio.
- **The Backlot:** a whole indoor street of fake house fronts, propped up with wood behind.
- **The Rigging:** catwalks high above several rooms, so you can look down through the ceilings. You might see something looking up.
- **Big halls:** rare. An orchestra's empty chairs, a television set with a living room that has no fourth wall, and small theatres.
- **And a few rooms there is hardly another of**, which you may never find.
- **Small rooms:** control rooms with a window, vocal booths, green rooms, equipment cages, closets, stair halls, and junctions with too many doors.

Flick a **light switch** and the room's lights go off, or on. The walls have what walls have: outlets, thermostats, fire alarms, intercoms, clocks, more than 20 different posters (one of them much rarer than the rest), record sleeves, photographs, guitars, signs, niches, gold records, and an ON AIR light that is very rarely lit. Some doors don't open. Speakers hum, and squeal if you run past them. Cabinets sometimes hold a paper: there are 85 about the place. About 150 kinds of object stand about, from full 3D speakers, desks and racks to aerials and cables, and each kind of room has its own sound. Sanity drains slowly. You are not always alone. And if every speaker starts to play the same song, which is very rare, don't stay to listen.

**Cassettes** turn up on mixing desks, on the floors of control rooms and booths, and in cabinets, cases, boxes and racks. They play in a Walkman, in a boombox or through any mixing desk.

**Your own music.** The mod only comes with its own songs, but you can add yours, and they turn up in the Studio on cassettes with their title and artist:

1. Start the game once with the mod. It makes the folder `config/backrooms_studio_tapes/` in your Minecraft folder.
2. Put `.mp3`, `.ogg` or `.wav` files in it (32 MB each at most; not `.m4a`). The title and artist come from the file's tags, or from a name like `Artist - Title.mp3`.
3. Start the game again, or use `/backrooms tapes reload`. `/backrooms tapes list` shows what was found (both need cheats or operator).

With any files there, they are in the Backrooms tab of the creative inventory, and about half of the cassettes you find in the Studio are yours (`local_tape_weight` in `config/backrooms_studio.json`). They are for your own copy only: the mod never ships them. On a server the files go in the server's folder, and players without them are sent the sound.

**Getting there and out.** In some pit grids on Level 0 one hole is darker than the rest and has no visible bottom: step into it and you fall a long way onto a studio floor, unhurt. Spiral stairwells also lead down from Level 0, and stage doors with an EXIT sign have a stair up to it. No teleports: it is all one dimension. Studio rooms you already have stay as they are, and new ground joins on to them with a door. Operators can use `/backrooms go studio`. The numbers (how common each room is, dead ends, tapes, the tape look) are in `config/backrooms_studio.json`.

Operators can also find its rooms with `/backrooms locate`.

</details>

### Pipe Dreams

<img src="samples/levels/pipe_dreams.jpg" alt="Pipe Dreams" width="640">

Miles of pipes, and just enough room beside them for you. It's warm, it drips, and something is always knocking somewhere along the line.

<details>
<summary><b>Everything about Pipe Dreams (spoilers)</b></summary>

| ![](samples/level_2/way_in.jpg) | ![](samples/level_2/steam_tunnel.jpg) |
|---|---|
| ![](samples/level_2/warm_passage.jpg) | ![](samples/level_2/flooded_garage.jpg) |
| ![](samples/level_2/valve_room.jpg) | ![](samples/level_2/dig.jpg) |

- **Getting in:** in some parts of the Parking Lot the pipes under the ceiling get thicker and thicker. Follow them. If you change your mind, turn round before you've gone far.
- **What's down there:** steam tunnels with banks of pipes along one wall, dark runs you can barely stand up in, warm painted passages with a brown stream down the middle, squeezes with the pipes at your forehead,
  a tunnel still being dug through wet earth, and a flooded garage with yellow shutters. Ladders and stairs go down, six depths in all.
- **It's hot,** 25 to 43 °C. Bring water. The puddles are wet, and that's all that can be said for them.
- **Steam:** a joint rattles before it blows. The red wheel next to it shuts it off, and it passes over your head if you crouch.
- **Hot pipes** are hot. **Pipes burst:** they shake first. Get away from them.
- **Power cuts:** the lamps go out one after another. A fuse box brings some of them back. Be quick, or bring a flashlight; Smilers don't care for one.
- **Small rooms** behind steel doors have boilers, pumps, valves, shelves and somebody's break table. There's something worth having under the water, for whoever can hold their breath.
- **Momo comes here.**

**Settings:** `config/backrooms_pipe_dreams.json`. **Commands:** `/backrooms go pipe_dreams`, `/backrooms locate pipe_dreams <place>`, `/backrooms locate parking_lot pipe_area`. There are fifteen papers to find in it.

</details>

### The poolrooms

<img src="samples/levels/poolrooms.jpg" alt="The poolrooms" width="640">

White tile, warm water, and nobody swimming. Six floors of it, each a maze, from a bright roof under a painted sky down to somewhere nearly black.

<details>
<summary><b>Everything about the poolrooms (spoilers)</b></summary>

**Getting there.** There are [old pools](#the-old-pools-under-level-0) under Level 0, where the floor gives way. At the bottom of their deepest pool there's a **glowing doorway** in a tiled frame, a soft pane of light: walk into it and you step through into **the poolrooms**, endless, built around you as you go, a 64-block cell of one level at a time, the levels just above and below yours first. (`/backrooms go deep_pools` goes straight there.)

**Six floors.** There are six floors, one over the other, 32 blocks apart, and each is a maze of its own: what is over a room is never the same room again. You come in on the Main Pools.

| Floor | What it's like |
|---|---|
| **The Roof Pools** | Bright and warm, under painted sky and glass |
| **The Upper Pools** | High white halls, shallow pools, balconies |
| **The Main Pools** | The poolrooms as you know them |
| **The Lower Pools** | Cream plaster and blue mosaic, warmer and dimmer |
| **The Undercroft** | Teal tile, pumps and dripping pipes, water to the waist |
| **The Deep** | Nearly black but for the lights under the water, with the deepest pools of all |

`/backrooms where` names the floor and the place you're in.

**Each floor is a maze.** Tiled rooms are joined by passages three blocks wide, with
doorways off to one side and corners everywhere, so you never see far. There are dead ends, loops, and crossings that look exactly
like the last one, on every floor. Some ways are tight: low ceilings to crouch under, flooded culverts and underwater passages to swim (most have a pocket
of air), catwalks behind the walls, a ledge you can drop off but not climb back up, and doors that only open from one side. Off the passages are closets, shower
rooms, locker rooms, changing cubicles, stairwells and pump rooms. It is mostly pools: pool rooms big and small, many of them opening straight into each other, and most of the passages have water in them.

About a quarter of it is **great pool halls**. Some fill a whole area, others are 40 to 60 blocks wide inside the maze. Most are open pillar halls; the rest have round pillars in shallow water, or are dark blue halls over deep pools, or cream arcades of round arches. Most are very tall, a few low and dim.

**Between the floors.** Every 128-block region has stairs between every two floors, square or round. There are also long ramps, grand flights, pool ladders that go on up
through the ceiling, shafts of water to swim, crawlspaces in the slab, light wells and working lifts. Some ways only go down: slides, waterfalls, and holes over deep water.

**Atriums.** About one region in twelve is open through two to six floors, with galleries round it on each, and you can hear the other floors through it. There's one with diving
platforms whose boards bend, one with stopped escalators, one full of narrow bridges, a staircase of pools, a wall of falling water, a spiral stair round a lit column of water, and a mosaic
too big to see from the ground: ten kinds in all. More common are the tall halls: pool halls with balconies, aqueducts, stands that rise into the floor above, and a hall where the slides come out of the walls (six kinds, two or three floors high). You can hear thuds through a ceiling, too.

**Places on every floor,** thirty of them, each on the floors it suits, with its own objects and its own sound. High up: a rooftop under painted sky, a fountain plaza, a still hall of columns, a greenhouse of plastic palms, a splash pad.
In the middle: a water polo hall with the score still up, a hotel pool with numbered doors, a flooded gymnasium, a round theatre, whirlpool tubs, saunas, a hammam, a café, a pool shop, a glass tunnel through deep water.
Below: a hall lit only from under the water, a drained floor, a flooded one, a grotto, an ice bath (don't stay in it), blue arches, a wall of organ pipes that sound by themselves, and a cistern whose far wall you can't see. And a few **rare places**.

| | |
|---|---|
| ![](samples/poolrooms_floors/cut.jpg) | ![](samples/poolrooms_floors/roof.jpg) |
| ![](samples/poolrooms_floors/rooftop_in.jpg) | ![](samples/poolrooms_floors/plaza.jpg) |
| ![](samples/poolrooms_floors/diving_top.jpg) | ![](samples/poolrooms_floors/mosaic_top.jpg) |
| ![](samples/poolrooms_floors/theatre_in.jpg) | ![](samples/poolrooms_floors/lower.jpg) |
| ![](samples/poolrooms_floors/hotel_in.jpg) | ![](samples/poolrooms_floors/glass_tunnel_in.jpg) |
| ![](samples/poolrooms_floors/undercroft.jpg) | ![](samples/poolrooms_floors/organ_in.jpg) |

**The water stays put.** Pools are sealed: nothing leaks or drips through a ceiling, except from the pipes in the two lowest floors.

**Fog.** About once an hour a thick white fog fills the whole floor you are on for a few minutes. Much more rarely the fog is thinner, and yellow-green: that is chlorine, and it hurts to breathe. Something hisses about ten seconds before. Go to another floor. A Dust Respirator helps, but only by half. (`fog` in the config; `/backrooms poolfog thick`, `chlorine` or `stop` for operators.)

**What's been left there.** Towels, bags, shoes, clocks, signs, cleaning carts, toys, things at the bottom of the pools. Bags, shelves and
bins can be searched once. Radios, taps, showers and telephones work.

| | |
|---|---|
| ![](samples/poolrooms_maze/maze_passage2.jpg) | ![](samples/poolrooms_maze/maze_junction.jpg) |
| ![](samples/poolrooms_maze/maze_showers.jpg) | ![](samples/poolrooms_maze/way_catwalk.jpg) |
| ![](samples/poolrooms_maze/scene_mid_job.jpg) | ![](samples/poolrooms_maze/scene_shoes_outside.jpg) |

**Rare areas.** Some parts are like nothing else in the maze. You'll know when you find one.

Every region of every floor leans towards one kind of room. The common ones are pool halls, flooded halls, courts with sunken pools, ring tunnels, barrel vaults and arcades, and winding rivers. Rarer:
sculpted terraces with arched alcoves, light corridors with windows in the walls, narrow pool corridors, split-level channels,
tiled corridors, stepped basins, pillar forests, lap halls (one in three is a competition hall with stands) and bathhouses with hot tub rooms.
Rarest: the drained pool, the long lane, the children's pool, the wave pool, the mint rooms with their green haze, and the
infinity view. Bright, open kinds are commoner high up, and dark, flooded ones low down.

**The way out** is a **manhole** up a ladder on the main floor, in one region out of every 64. Right-click it to climb out.
(`/backrooms locate poolrooms manhole` finds one, for operators.)

How many floors there are (`floors.count`, 4 to 8; a world keeps the number it started with), how common atriums, big and small areas and each kind of place or way are (`floors`), whether ceilings may drip (`noDrips`), how the maze is made (`maze`),
how much is left lying about (`objects`), the single main floor from before (`"layout": "v3"`), the open floor from before the maze (`"layout": "v2"`) and the old layout (`"layout": "v1"`) are in `config/backrooms_poolrooms.json`. So are `hallways`, how much of the ground is passages (0.30), and `greatHalls`, how many great halls each maze has. A change only affects ground nobody has been near yet.

**What it's built from:** tiles in stained and cracked variants, large tile, coping and four accent colours, with stairs, slabs and thin panels; round columns, curved walls and pool edges, true slopes, thin arch ribs in the vaults and thin slab treads on the terrace steps; fake skylights, patches and beams of light, rippling light from the water, pool glass, pipes and slides.

#### Older ground: the five levels

Poolrooms explored before the redesign (in Beta 1.2) stay exactly as they were, and this is how they are laid out. Crooked round stairs in them are straightened as you come near.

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

#### Fittings

The poolrooms have their own fittings (all indestructible, all in the creative tab):

* **Pool Jet Buttons**: stainless plates with a red push button, on the walls beside the
  pools. They press in with a clunk and spring back. *Nothing happens.* (Almost always.)
* **Pool Thermostats**: white-and-teal waterproof units, rare. Press one for the water
  temperature: 82°F, nearly always.
* **Pool Drains**: round slotted grates at the bottom of the deeper pools.

![](samples/58d_fixtures_pool.jpg)

#### The old pools under Level 0

**Poolrooms Generator:** place it on a backrooms floor and right-click it. The floor gives
way in a 9×9 square hole and a white tiled **spiral staircase** goes down around a central
column into a 129×129 poolroom, 12 blocks below. It's a square spiral, three blocks wide, a
full turn: the top landing (a corner) is flush with the backrooms floor, then a straight
flight of three steps down each side to a landing at the next corner, every stair in a
flight facing up it and the top step of each flight level with the landing above, so it
walks **both ways** without jumping. The bottom landing is level with the poolrooms
walkway, with a tiled path from it across the pool round the column's foot to dry floor.
The stairwells down to the dark level likewise start with a step flush with the walkway.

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

</details>

### The Parking Lot

<img src="samples/levels/parking_lot.jpg" alt="The Parking Lot" width="640">

An endless garage of bare concrete (once called Level 1; the people who live in it call it **the Habitable Zone**). It has a small, steady supply of electricity, a small, unsteady supply of everything else, and, for the first time since you fell through a floor, other people.

<details>
<summary><b>Everything about the Parking Lot (spoilers)</b></summary>

*In a world you already have, everything you've built or been to stays as it was: the new Halls begin where the old garage ends.*

- **Floors.** It is eight floors deep, **A** at the top down to **H** at the bottom, and the pillars say which you're on. The further down, the more of the lights are dead. There are switchback **stairwells** all the way through, **ramps** you could drive a car up, and by some of the stairwells a **lift** that works: press the button and wait.
- **Distances lie here.** The numbers on the pillars go up as you walk, and you don't always get any nearer to what you're walking to. **Pick something that isn't like the rest and keep your eyes on it**: a red pillar, a table, a car, a scrap of cloth, something you put down yourself. The longer you've lived here, the less it happens.
- **The signs** point anywhere, usually at a blank wall.
- **Cars.** Now and then a dead car sits in a bay, or skewed across an aisle as if it was left in a hurry. They have no badges and no plates, and they're made of some odd grey alloy. Right-click one and a loose panel comes away in your hands: **Scrap Alloy**. A crowbar gets two at a time; three in all and the car's stripped.
- **Lockers and outlets.** Padlocked green maintenance lockers and working outlets, mostly by the stairwells.
- **Getting there.** Rarely, a section of Level 0 has a concrete stairwell going down to a steel **stairwell door**. Open it and you come out of one of the Parking Lot's stairwells. `/backrooms go parking_lot` (or `level1`) and the **Parking Lot Generator** go there too. About one stairwell in four has a door that takes you back up.

**The sectors.** Most of it is **the Aquila Sector**: grey halls, white walls, pillars, tubes and puddles. The rest:

- **The Gild Sector** (about one part in five) is warehouse: halls two storeys high under steel beams, with racking, painted partitions and more crates than anywhere.
- **The Gothic Sector** (about one part in five) is all vaults: pillars that open out into arches overhead, a lamp in the crown of each bay, and a drip that takes a long time to finish.
- **The Ouroboros Sector** (rare) has been under construction for ever. Nobody's in charge and nothing gets finished. See the workers, below.
- **The Fabled Sector** (very rare) is what all of it looked like, a long time ago: dark planks, ochre walls, coloured glass with a light behind it. Somebody has been back with neon.
- **The Garden** (very rare) is grass and flowers in the middle of the concrete, with the light coming down as if there were a sky. You won't be hungry there, or thirsty, or tired. It's a lovely place to sit. **Don't stay.**

**The Corridors.** Now and then, in a wall, a pair of steel push doors under a green light. Behind them the halls stop and it's all narrow: cream paint, carpet, low ceilings, and small rooms that don't have much to do with each other. Nothing hunts you in there, and the power doesn't fail, but it's very easy to lose the way you came. A **ball of yarn** lays a thread along the floor behind you.

**Crates.** Wooden crates turn up in the Halls when you aren't looking, and are gone again when you aren't looking. A crowbar opens one quickly; your hands do it slowly. **Look before you reach in:** crouch and use an open crate to see what's in it. Reach into one blind and it may be broken glass, or something very cold, or a jar nobody should have kept. Most are food, water, medicine, batteries and parts, and a few are little tin robots.

**The lights.** Every few minutes some of the lights near you stutter, go out for a few seconds and come back. It's worth holding still, and it's worth a flashlight. Afterwards there may be a crate that wasn't there before.

**The people.** Three groups live here, far apart, each behind a wall made of whatever they could carry. Inside a settlement nothing comes in after you, and the lights stay on.

| Who | Where | What they do |
|---|---|---|
| **The Wayfinders** | Lantern Hall, in Aquila | They walk the Halls in teams of four or five, in bright lime-yellow, and look for people who are lost. They'll take you home if you want to go |
| **The Even Trade** | The Counting House, in Gild | They swap things. Alloy, water, batteries, robots and yarn, for food, flashlights, backpacks and more, or for a bunk for the night |
| **The Ward** | Ward Nine, in Gothic | They heal you, and they can cure what the puddle water and the Garden do to you |

They're friendly unless you hurt them or steal from them. Do a job for a group, or leave something for the next person, and they'll come to like you: better prices, warmer words. Round each settlement, pieces of coloured **cloth** are tied to pillars, with food and a note underneath. **The note says which way to walk.** A backpack gives you more to carry with, and yes, you can sleep in a bunk: it's where you'll wake up if something happens to you.

**The workers.** Shadowy figures in dusty overalls and yellow hard hats, faceless, smoke coming off them, work here, always. One pulls a block out of a wall or a pillar, hammers at it for a while, and puts it back in exactly as it was; another runs the cutting saw or the welding rig; some work up on the scaffolding. In decades, nothing has ever got any further. They don't answer you, don't look at you, and don't notice you at all; hitting them does nothing. They never attack, but they don't stop for you either, and wanderers get hurt:

- **Their swings:** stand next to one while it's hammering and its swing (or its backswing) catches you: two hearts and a knock back.
- **Their machines:** while the saw or the welding rig is running, anyone right beside it gets cut, or burned.
- **Their walking:** on the way to its next job, a worker goes straight through wherever you're standing, and you go flying.
- **The scaffolding:** now and then something comes down off it: anyone underneath takes two hearts.

They don't do a death jumpscare: they never even notice they've killed you. Being near them wears on your sanity a little. Operators can place one with the Ouroboros Worker spawn egg.

**The construction site, heard.** The Ouroboros Sector sounds like a large building site that has been going for decades, and it goes on all the time: not a track playing while you're there, but a place that's always at work. The sound is its own system (`SiteAudio`, `SiteDirector` and the server's `SiteStations`), and it is *synthesised*, not recorded: `tools/site_audio/` models what makes each sound (a struck object's ringing modes, a motor's speed and load, a room's reverberation) and bakes the library, `tools/site_audio/check_library.py` checks it, and the game plays it.

| What | Takes | What it is |
|---|---|---|
| Hammering | 43 | nails into timber (10); a hammer on sheet steel (8), on a steel beam (5), on pipe and rebar (8); the sledge (6) and the chisel (6) on concrete |
| Drilling | 13 | a hammer drill in concrete (4), wood (3), metal (3); a driver (3). Each run is one take, with the motor labouring, easing and catching as it goes |
| Cutting | 9 | a circular saw (3), an angle grinder (3), a handsaw (3) |
| Welding, compressor | 6 | torch hiss and crackle (3); a compressor loading, running and cycling off (3) |
| Dropped things | 29 | a pipe (5), a tool (5), a chain (5), a scaffold clank (5), a plank (5), a sheet slapped down (4) |
| Always running | 5 | two generators, two ventilation fans and a low hum, 28 seconds each, looped |

**Where it happens.** Each floor of each Ouroboros cell has up to nine *posts* (every cell has each of them on at least one floor), at fixed spots worked out from the world's seed: nailing, concrete, metalwork, a drill, a saw, a welder, a compressor and generator, a yard where things get dropped, and a ventilation hum. The server tells each player where the posts round them are; what each is doing, and when, the game works out from the game's own clock, so there is nothing random to go out of step: in every two-minute stretch a post may be at work or quiet, runs of nails come at an uneven pace (never a metronome), a drill goes through a few holes and stops for a while, a welder lays a bead and chips the slag off, the compressor cycles, the yard drops something now and then. Each generator and fan has its own long windows: some run on for many minutes, some are cut off in the middle of one, and none of them stop or start together. It is the same for everyone in the world, and it carries on while you're somewhere else: come back after ten minutes and the drill is wherever it had got to.

**Never the same twice.** No take plays twice running at a post; every blow in a run is a different take, a different force, a little off the beat; nothing is ever pitch-shifted (the variety is in the takes themselves) and every file in the library is different from every other.

**Far isn't just quiet.** Each take is baked at six distances: close and across the hall, each in a small boxed-in room and on the big open floor (their own reverberation), far off (the top end soaked up, the attack smeared, mostly the building's own reverberation), and behind a wall (almost nothing above a few hundred hertz, only the thud that carries through the structure). The game plays the one that fits the real distance, the kind of room the sound is in, and what's between you: two or three blocks of wall muffle it fully, a thin pillar hardly at all, a whole floor always. A drill is played clear and muffled at once and the mix follows the walls as you move; the generators and fans fade from one variant to the next as you walk toward or away from them. The level falls by about 5 dB for every doubling of the distance, and nothing carries more than 96 blocks. It comes from where it is, so you can tell which way to turn.

**The workers.** What the workers do goes through the same system: the hammer on a block they've pulled out (a chisel or the sledge on concrete and cinder block, a nail into insulation), steel on the scaffolding (plate, beam, pipe), the saw and the welding rig running (take after take for as long as the machine's on) and the pipe or tool that comes down off the scaffold; all heard from where it is, through whatever's in the way. (Their footsteps are unchanged.)

The pictures below are made from the shipped files. The first is one hammer blow on sheet steel at each of the six variants (the ring of the plate's modes, then the room's tail; far off, the top end gone and a haze of reverberation; behind a wall, only the low modes), the second a nail into framing, the third a hammer drill, its motor's harmonics wandering as it labours and eases:

![One hammer blow on sheet steel at six distances](docs/audio/ouroboros_hit_distances.png)
![A nail driven into framing at six distances](docs/audio/ouroboros_hammer_wood.png)
![A hammer drill at four distances](docs/audio/ouroboros_drill_distances.png)

`config/backrooms_site_audio.json` (written with its defaults the first time the game starts): `enabled`; `volume` (0 to 1.5, on top of the game's Ambient slider); `activity` (0.25, the odd job, to 2, everyone at it); `range` (blocks, 96); `muffling` (0 to 1.5); `maxVoices` (28; a machine uses two); `workerSounds`. Subtitles read Hammering, Something clatters, Drilling, Sawing, Grinding, Torch crackles and Machinery runs.

**Using recordings instead.** The library can be swapped for real recordings without touching the code: `tools/site_audio/build_library.py` writes `assets/backrooms/sounds/site/<kind>_<take>_<variant>.ogg` (mono Ogg Vorbis; variants `nt`, `nh`, `mt`, `mh`, `f`, `m`, or just `nh`, `mh`, `f`, `m` for the machines and loops), the matching events in `sounds.json` (`site.<kind>.<take>.<variant>`) and `site_takes.json` (each kind's loudness, and each take's length in seconds). Put recordings in under those names (levels between the variants matter: `baked_db` in `site_takes.json` says how far each is below the close one) and the game plays them.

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

**Smilers.** In the dark of the Parking Lot: two small burning eyes, a long smile with too many teeth in it, and next to nothing behind them. They only come where there's no light at all, and not often; but in a blackout, far more often (at most two near you, six in all). One that has seen you doesn't come at once. It stands a long way off, quite still, and watches, its head tipping slowly to one side. Every time you look away it's nearer. When it's near enough, or tired of waiting, or somebody hits it, its mouth opens and it rushes you, very fast, and hits hard. They can't bear light: a flashlight's beam on one for half a second and it's gone; out under the lights it fades away within a few seconds, and there you can just make out the shape behind the smile. Glow sticks, lanterns and flashlights keep you safe; a fire alarm brings them running; a key fob's honk draws them off.

**Ambience.** Every sector has its own air: the tubes' buzz and the ducts in Aquila, a huge airy hum and rafters creaking in Gild, a low note going round the vaults in Gothic, the construction site in Ouroboros, old wood and a slow music box in Fabled, and birds in the Garden, which say the same thing every time. The Corridors are close and dry, and your own footsteps are loud in them. Everywhere there are drips into the puddles, a pipe hissing as it leaks, now and then a slow groan through the ducts, and the air handlers' drone (gone in a blackout).

**The heat, the fog, and the dark.** It's 27 degrees down here. Rarely (every hour and a half to three hours of play there) the heat spikes, climbing to 50 for up to a minute and a half (the edges of your sight go orange and waver); the puddles steam. Rarely too (every one to two hours, and now and then right after a heat spike) the puddles' steam becomes a thick grey fog, low and drifting, for a minute or so. And every 15 to 35 minutes the power fails: with a heavy clunk every tube for 48 blocks round you dies, on every floor, for 20 to 50 seconds; then the ballasts tick back on, one after another. Only the stairwells' lights stay on.

**Thirst.** You get thirsty [everywhere](#thirst-and-stamina), but here it's faster: about a point every 12 seconds, twice as fast in the fog, three times in the full heat. Almond Water gives back 40, Almond Milk 30.

**What you can find.**

| Item | Where | What it does |
|---|---|---|
| Scrap Alloy | Off the dead cars (and sometimes in a locker) | Light, grey, very hard. Crafting material |
| Alloy Pipe | Craft: 3 Scrap Alloy in a column | A weapon (like an iron sword, a little slower) |
| Crowbar | Craft: 4 Scrap Alloy in a hook (2 across the top, then down the right) | Opens the padlocked maintenance lockers (Almond Water, batteries, crackers, sometimes a flashlight or scrap); pries two pieces of scrap at a time off a car. 40 uses |
| Puddle Water | A glass bottle on a puddle | +25 thirst, but **Hydrolitis**: a minute of slowly slipping sanity, with nausea and poison, and -10 sanity at once |

And the outlets still work: right-click one holding a flashlight and the battery is full again.

</details>

### The Fisher Mill

<img src="samples/levels/fisher_mill.jpg" alt="The Fisher Mill" width="640">

**Fisher Flour Mill, est. 1911.** A dark, abandoned flour mill of fifteen floors, with silos, a basement, and machines that still could run. It was thrown out and designed again in Beta 1.3, from photos and videos of a real one. You won't leave the way you came in. Bring a light.

<details>
<summary><b>Everything about the Fisher Mill (spoilers)</b></summary>

**The way in.** In about one section of
Level 0 in fourteen, a wall has been **torn open**: a ragged gap three blocks wide and nearly up to the ceiling, with
strips of wallpaper hanging in it, snapped studs and broken plaster and bricks all over the carpet. Walk in. The space
behind it goes round a corner, the laths and plaster turn into old brick, there's flour on the floor and less and less light, and then
you're in the mill. There's no loading screen. It caves in behind you, so you'll have to find another way out.

| | |
|---|---|
| ![](samples/fisher_mill/torn_wall.jpg) | ![](samples/fisher_mill/torn_wall_inside.jpg) |
| ![](samples/fisher_mill/torn_wall_bend.jpg) | ![](samples/fisher_mill/torn_wall_caved_in.jpg) |

Places you'd already been before Beta 1.3 keep their low **crawl holes**, and they still work: right-click one to crawl through,
and the hole inside the mill takes you back. You can also make one: build a **Fisher Mill Generator** into a wall at floor
level and right-click it while facing it.

- A mill already in your world from before Beta 1.3 stays exactly as it was; new ones are the new kind.
- The name is still on it: **Fisher Flour Mill, est. 1911**, on a brass plate by the main stair, the flour
  sacks and the grain cars.
- **15 floors** and a basement, five blocks from floor to floor, inside a sealed building. Two parts:
  a wide **lower wing** (floors 1 to 4) and a narrow, much taller **tower**. Walls of white-painted
  block with the paint coming off, bare concrete floors, thick columns, dead lamps. No lamp works
  anywhere. The windows let in a little night, and don't break.
- **Floor 1:** a room of parked forklifts, dark column halls, a corridor of sliding doors, stores, a
  wrecked office, a lobby with a torn roller shutter. **2 to 4:** white column halls, stores,
  offices and a blower room. **5:** the old machine floor and the window room. **6:** bins and
  hoppers. **7:** square columns, a wet floor and a big painted 7.
- **8 to 14 is where the flour was made:** packing, two floors of roller mills, purifiers, sifters,
  the tops of the bins, and the drive floor with its shafts and belt wheels. **15** is one small,
  wet lobby at the top.
- **Five stairs, and none of them goes everywhere.** Only the bare concrete stair in the tower runs
  from the basement to 15. The others join a few floors each, so you have to find the next one.
  Every landing in the tower has its number and a mark of its own.
- **The old part of the tower, floors 1 to 4,** is far worse: peeling brown and black walls, mould,
  rubble, puddles, and **asbestos** in patches with clear gaps between them, behind tape and stained
  signs. Breathe it and you catch **Fisher Mill's Disease**: 1 HP (half a heart) every 10 seconds,
  until 3 minutes after you leave (milk cures it), and **your vision shakes**. A Dust Respirator
  keeps it out. There is also about twice as much to find there as in the wing.

  ![](samples/fisher_mills_disease_shake.gif)
- **Drop holes:** here and there a hole in the floor of a hall drops you one storey.
- **The silos:** along the north side, reached from a gallery. Some are open, with a ladder down to
  the old grain. There's no other way out of one, and Momo can use the ladder. A closed-in
  **bridge** slopes from the tower to the gallery.
- **Bringing the power back:** light one of the four giant boilers in the basement first, then start a
  generator. A fire lasts about 20 minutes, and the pipes down there let go bursts of steam. After that, each floor from 8 to 14 has a breaker somewhere. Throw it and that floor's machines run.
  The lamps stay dead. It's loud, **rollers, sifters and belts hurt you** for as long as you touch
  them, and Momo hears it.
- **Places to find in there:** a foreman's **control room** with a lamp for every floor and a
  microphone that sends Momo to the floor you pick (mostly); a **man-lift** that carries you up while
  there's power, so get off before the top; a **sack chute** all the way down; the **packing line**; a
  **test kitchen**; a room so full of flour dust that **any flame sets it off**; a **rail dock** with
  old grain cars; a **truck scale**; a low **conveyor tunnel** under it all; and a store with flour
  to its ceiling, which doesn't stay dug.
- **Something to look for:** a floor that's running shakes something loose. There are seven of them,
  and there's a place for them. What they open has one thing in it you won't find anywhere else:
  - **The Mill's Whistle**: blow it in any level and whatever is hunting you goes to where you blew
    it, not to where you are. It looks about there for a few seconds, and if it can't see you, it has
    lost you. Five minutes between blows.
- **Thousands of machines, desks, chairs, cabinets, tools and forklifts**, each a detailed 3D model
  with its own wear: old paint, rust, gauges, plates and switches. They look the same in your hand.
  Overhead run **conduit, cable, junction boxes and old pipes**, tall **red silencers** stand on the
  blowers, and people left things: red steps on castors, pails, elbows of white duct, heaps of office
  paper, trailing tape, a fire door hanging by one roller.
  Using a dead one clanks (or creaks), and it tells you so ("The clock stopped at 4:17.").

- **Graffiti everywhere: 124 different pieces**, as people really leave it in empty buildings: quick
  one-line tags in black, green, red and blue, chalky scrawls, runs of paint, a few hollow outlines
  nobody filled in, now and then a big coloured mural, and **words sprayed down the columns**. Pieces
  go from one block up to 4 wide by 2 tall, laid over whatever wall is behind, thickest in the
  stairwells. Each sits at one of eight offsets within its blocks (so they don't line up with the
  block grid), and the same piece is never sprayed on a wall within 20 blocks of another of itself. All
  made-up words. Made by `tools/make_graffiti.py`; every piece:

  ![](samples/graffiti_all.jpg)
- **Rusted chests**, about 170 of them, against the walls of rooms and halls (more in the old part
  of the tower). Pry one open, once, and whatever's inside tumbles out:
  - **Old Bread** (stale, but it fills you up) and **Canned Peaches** (better than you'd think).
  - **Old Medicine**: a brown bottle of something bitter; drinking it cures Fisher Mill's Disease.
  - **Dust Respirator**: wear it on your head and the asbestos can't get you; it slowly wears out.
  - Torches, iron nuggets, string, paper.
  - Rarely (about one chest in 25), a **Ward Candle**: a fat yellowed candle in an iron dish.
    Place it and it burns; **Momo won't appear within 10 blocks of it, and if she comes that
    close she's simply gone.** It can be picked back up.
  ![](samples/153_fisher_mill_chest_and_ward_candle.jpg)
- Only Momo comes here (about 1.6x as likely as in Level 0, and her cooldown is shorter). The Bacteria never spawn here.

| | |
|---|---|
| ![](samples/120_fisher_mill_crawl_hole_level0.jpg) | ![](samples/fisher_mill/hall_wing.jpg) |
| ![](samples/fisher_mill/stair_tower.jpg) | ![](samples/fisher_mill/old_tower.jpg) |
| ![](samples/fisher_mill/floor5.jpg) | ![](samples/fisher_mill/floor7.jpg) |
| ![](samples/fisher_mill/rollers.jpg) | ![](samples/fisher_mill/sifters.jpg) |
| ![](samples/fisher_mill/drive.jpg) | ![](samples/fisher_mill/gallery.jpg) |
| ![](samples/fisher_mill/silo.jpg) | ![](samples/fisher_mill/bridge.jpg) |
| ![](samples/fisher_mill/packing.jpg) | ![](samples/fisher_mill/kitchen.jpg) |
| ![](samples/fisher_mill/dock.jpg) | ![](samples/fisher_mill/grain_car.jpg) |
| ![](samples/fisher_mill/dust.jpg) | ![](samples/fisher_mill/tunnel.jpg) |

![](samples/fisher_mill/machines.png)

![](samples/fisher_mill/furniture.png)

(The inside photos are taken with night vision; without it you see almost nothing.)

#### What changed in Beta 1.3

| | Before (Beta 1.2) | Now (Beta 1.3) |
|---|---|---|
| **Size** | 10 floors, all the same width | 15 floors: a wide lower wing (1 to 4) and a tall, narrow tower |
| **Way in** | A low crawl hole, which also took you back | A wall torn open that you walk into, and that caves in behind you |
| **Stairs** | One in the middle of each side, running all the way up | Five, each joining only some of the floors. One goes from the basement to 15 |
| **Walls and floors** | Brick, concrete and wooden planks | Peeling white-painted block and bare concrete |
| **Light** | A few bulbs and lamps still glowing, windows boarded up | No working lamps. Dim windows that don't break |
| **Machines** | Seized for good | The ones on floors 8 to 14 can be started, and hurt to touch while they run |
| **Asbestos** | Behind some of the sliding doors, on any floor | In the old part of the tower, floors 1 to 4 |
| **Silos, gallery and bridge** | None | Silos you can climb down into, and a sloping bridge from the tower |
| **Basement** | Two: a muddy one with pieces of Level 0 in it, and a flooded one | One, of plant rooms with the boilers and generators that bring the power back, and mud in a few of them |
| **Graffiti** | 100 pieces | 124, all redrawn, some running down the columns |
| **Sounds** | Partly Minecraft's own | All the mill's own, with an echo that fits the room |

**What that changes when you play:** you can't just climb one stair to the top, and you can't leave the way you came, so finding your way matters
more. Bringing the power back is a choice: it opens up the man-lift and the search for the brass tags, but the noise tells Momo where you are. And a silo isn't
a safe place to hide, because she can use the ladder.

#### The basement and Momo's den

The tower's concrete stair carries on down from floor 1 to the basement, the plant that ran the mill.
The stair is the usual way in, the sack chute the quick one, and the grate the only other way out.

- **Real plant rooms:** boilers, the generator room, pumps, switches, a coal room, a workshop, the
  bottoms of the grain silos, tanks, lockers, stores and a low hall of columns, joined by short
  bending corridors and pipe tunnels. The same painted block and bare concrete as upstairs, but wet,
  stained, peeling and black dark.
- **Mud** only where the ground has come in, in a few of the rooms. The blobs live there.
- **One sewer grate**, on dry floor out in the open. It leads down to the Potholes.
- Rarely, on the walls down there, a **picture of Momo**: a grainy black and white print, taped up and curling off
  the wall at the bottom. There are four.
- **Moss** where it's wettest: cushions of it on the floor, pads on the walls, long strands off the ceiling.
- **Momo's den**: one per mill, in the south-west corner of the basement, behind a
  sliding door with **PLEASE NO DONT OPEN** painted on it. There's no graffiti in it at all.
  It isn't a box: its **walls wander in and out**, **lumps and spurs of wall stand about inside**, and
  chunks of the **ceiling hang low** in places (different every mill). Her **nest** is in the deepest
  part, the furthest you can get from the door, with her chest beside it facing back the way you came.
  **Steel shelves** stand against the walls, crammed with what she has kept: folded clothes, shoes,
  jars, tins, books and somebody's bear. Her **hoard** is heaped over the floor, all kept off the way
  to the chest. No light, and a handful of **momolings**.
- **The blood: 50 different stains** (`tools/make_blood.py`), all of it dried brown years ago and
  flaking: hands put flat on the wall or pulled down it, a wet sleeve wiped along, thin runs that end
  in a bead, fine spatter thrown one way. 24 are a block or less, 12 two blocks wide, 8 two blocks tall
  and 6 two by two. The same stain is never within 12 blocks of another of itself. It's **only in and
  around the den**, and something was dragged in at the door. Everywhere else in the mill the brown is
  rust and damp. Every stain:

  ![](samples/blood_all.png)
- **Momolings** are her babies: little Momos between a quarter of a block and half a block
  tall: big round heads, long black hair and bangs, big flat round eyes and a wide smile, plump little
  bodies and short chunky scaly bird legs. They're passive and potter about squeaking: cute, squeaky little noises, higher the
  smaller they are, and never quite the same pitch twice.
- **The rusted chest** next to the nest is padlocked, and the lock's rusted through: punch
  it **five times with your bare fist** to knock it off (with anything in your hand you
  can't get at it). Then open it and her treasures spill out, and every momoling in the den turns on you at once. Their
  bites are only **1 HP**, but there are a lot of them, though they're far slower than she is. She comes when she chooses,
  **any time from five seconds to three minutes later**, and she comes to hunt, however few times she's met you.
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
| ![](samples/fisher_mill/base_boilers.jpg) | ![](samples/fisher_mill/base_generators.jpg) |
| ![](samples/fisher_mill/base_pumps.jpg) | ![](samples/fisher_mill/base_mud.jpg) |
| ![](samples/fisher_mill/den_door.jpg) | ![](samples/fisher_mill/den_inside.jpg) |
| ![](samples/fisher_mill/den_nest.jpg) | ![](samples/fisher_mill/den_shelves.jpg) |
| ![](samples/168_den_momoling_closeup.jpg) | ![](samples/171_momolings_lineup.jpg) |
| ![](samples/187_momoling_level0.jpg) | ![](samples/172_momolings_lineup_low.jpg) |

Momo with her momolings:

| | |
|---|---|
| ![](samples/188_momo_and_momolings.jpg) | ![](samples/189_momo_and_momolings_close.jpg) |

**Sound.** A big empty building, mostly quiet, so each sound stands out. Wind humming low over the
open tops of the silos; old timber creaking every 15-40 seconds; water dripping; a loose sheet of metal rattling when the
wind gets under it; pigeons up in the beams; now and then a long gust. Something falls far off every
minute or three (a steel door, a bolt going down a stair, a plank, a sheet of roof). And rarely, every 3-8 minutes, something
worse. The doors, chests, switches, coal, fires and the scale all have sounds of their own.

**In Momo's den** it's close, soft and airless. The hoard settling and shifting, drips into mud, the shelves creaking; every minute
or two a worn music box plays part of a little tune, with teeth missing and its spring running down; every
couple of minutes someone hums the same tune, badly, breathing in the wrong places; the nest shifts, she clucks softly to
her young; and every few minutes a slow breath right behind you. It starts as you step in among her
things and fades back to the mill's when you leave.

#### The blob

Every basement has **five blobs**, in its muddy rooms, well away from the stairs and from
Momo's door: wide, low, wet
heaps of **dirty white and grey slime**, stained with mud and old flour and slightly see-through, with dark veins that glimmer
faintly, strands stuck to the floor, and roots growing out over the mud. Each **beats like
a heart**: a big swell and a smaller one straight after (lub-dub), 50 times a minute, and
you can hear it thumping before you see it. They don't move, and nothing hurts them.

**Punch it** and it splits down the middle and sags, and the thing inside, **The Fisher Mill Lifeform**, **pulls itself up out of it**: a hand first, then the other,
then the rest, over about two seconds, before it comes after you. It's about four
blocks tall, hunched, thin, wet and **faceless**, made of the same dirty slime, with ribs, a row of knuckles down its back, long hands hanging past its hips, its head
hanging, walking on **three legs** (two splayed in front, one behind, one leg at a time). It has its own voice:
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
- **It can climb after you**, up the tower's stair.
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

</details>

### The Potholes

<img src="samples/levels/potholes.jpg" alt="The Potholes" width="640">

An ultra-rare level: a dark, endless lot of broken road under a concrete roof 50 blocks up, lit by orange street lamps. Nothing lives here. If the wind drops, get off the road.

<details>
<summary><b>Everything about the Potholes (spoilers)</b></summary>

**Getting in.** Use a **Potholes Generator** (`backrooms:potholes_generator`: a supply box has a 1 in 500 chance of holding one, or take it from the creative
tab) and the ground gives way; or climb down the sewer grate in a Fisher Mill's basement. There is one lot for everybody, and each generator has its own far-off spot in it,
always the same one, so friends can follow you down the manhole it leaves behind.

**Getting out.** The manhole beside where you land goes back up to where you came from. About every 1,000 blocks there's another, and that one comes up in the Parking Lot.

- **The road** goes on for ever: cracked, patched, worn, with faded lines, pillars about every 20 blocks, and street lamps that light real pools of it. Some are dead.
- **Potholes** of every size, showing the layers of the road in their sides. Things fell in with some of them: cars on their wheels, on their roofs or on their noses,
  street lamps (some still lit), cones and signs.
- **Giant sinkholes**, 60 to 100 blocks across, with a ledge winding down inside and wrecks and pieces of buildings at the bottom.
- **Abandoned roadworks**: a trench with boards across it, a digger, a roller, a skip, drain pipes, light towers still running, fences, barriers, cones. Nobody finished.
- **The flooded lot**: knee-deep black water, and holes under it you can't see.
- **The obelisk field**: obelisks close together, plain, tapering, stepped, leaning, split, or with their tops broken off.

**Below the road.** The deepest holes break through into **storm drains** and **caves**, one joined network under everything, with ladders back up to covers in the road
(use a cover to lift it). Under those is **an older road**, with its lamps still lit. And the obelisks go much further down than they go up.

**The road can give way.** About once an hour it happens under somebody, always over a tunnel: about four seconds of creaking and cracking, then down. It hurts, but it
won't kill you. It never takes anything a player has built.

**Hollow obelisks**: about one in ten has a doorway, a ladder, a supply box and a strange room on every storey. There are about a dozen kinds of room, with a shrine always at the
top. Some have a **classified facility** from the Reality Displacement Device's last research. The stone caskets (**reliquaries**, once each) hold relics:

  | Relic | What it does |
  |---|---|
  | Wayfinding Shard | in the Potholes, use it: it tells you which way the nearest way out is, how far, and how far up or down |
  | Humming Stone | use it: everything living within 32 blocks glows through walls and the dark for 10 s (every 30 s) |
  | Stillwater Vial | drink it: +25 sanity, night vision for 45 s, and darkness and nausea cleared (leaves the bottle) |
  | Hollow Feather | use it: slow falling for 20 s, for the potholes and the obelisks' heights (every minute) |
  | Sodium Ember | set it on any surface (2-4 of them): a small orange glow, light 13, that never goes out |
  | Storm Glass | use it: about how long until the next dust storm, and which side it's coming from |
  | Folded Road Cone | set it down: the road within 24 blocks of it won't give way. Use it again to fold it up |

**Sanity** drains at 0.2 a second down here.

#### Dust storms

Every 3 to 6 minutes. Nothing tells you: the wind drops, something starts to roar far off, and the street lamps go out one after another, the furthest first, from the side
it's coming from. A little over a minute after the wind drops, a wall of dust as high as the roof rolls over you. Out in it you have about **five seconds**. You're safe:

- **down a hole**, at least 4 blocks below the road (or anywhere under it);
- **inside a hollow obelisk**.

When it has gone by, the lamps come back on. Operators can start or stop one with `/backrooms storm`.

Drawn by `tools/make_potholes.py`, `make_potholes_remodel.py`, `make_potholes_things.py` and `make_potholes_rooms.py`; sounds by `tools/make_potholes_sounds.py` and
`make_potholes_sounds2.py`. A world that had the old, walled Potholes gets the new lot the first time it's opened: the old one is cleared, once, and anyone in it is moved somewhere safe.

</details>

### Motion

<img src="samples/levels/motion.jpg" alt="Motion" width="640">

One big, quiet town of cream houses with brown roofs and white fences, and past its last street, round green hills that never end. Everything looks hand-made, like felt, clay and painted card on a stop-motion set. While you're there, a home-video camera's date stamp sits in the corner (the time of day, and a day in June 1994). It's lovely by day.

<details>
<summary><b>Everything about Motion (spoilers)</b></summary>

**Getting there.** The way in is the **Door to Motion**, a mint-green door with a round porthole window.

- About one Level 0 section in 40 has one, set into a wall.
- It's also in the creative tab, and `/backrooms generators` gives you one. Placed anywhere, in any dimension, it opens onto Motion. You come out in the town square, facing the fountain. The same door stands in the square, in a little white arch, and takes you back to where you came in. Operators can use `/backrooms go motion`, and `/backrooms locate door` finds the nearest door.

**The town.**

- **The square** has a big stone fountain of Almond Water in the middle (wade in, or fill a glass bottle from it), lawns, trees, benches, lamps and siren poles, and a red-and-yellow **welcome billboard** ("The King welcomes you! Plenty to eat and drink. Everyone here is friendly. Live in the moment!").
- **Shops** stand round it: a bakery, toys, pictures, a post office, a grocer, radios, a tea room, and one with nothing in it.
- **Streets** of pale road with white kerbs curve away from it between round green hills, each with a house on top in its own picket fence and a dirt path up to the door. No house stands on flat ground. There are stop signs, yellow **No Outlet** signs, siren poles, and cars parked at the kerb.

**The hills** start where the last street stops, and they go on forever in every direction. They rise in low, soft steps, so you can walk nearly anywhere. Most of them are empty. On the others you may find a house by itself, a **white water tower**, one round tree, a pond, a **root cellar** dug into a slope, a row of parked cars nobody left, a wall with a door in it and no house, or a bedroom standing in the grass.

**The castle** floats north of the town, white with red roofs, with nothing under it that you can see. Walk closer and the mountain it stands on fades in: glass, clear as air. A stone path winds up round the outside to the gate.

- By day the gate is barred and two **Robo-Men** guard it: big tin wind-up toys, riveted and rusting, each with a key turning in its back. They warn you once. At night the gate is open.
- Inside are a yard, a wall you can walk along, the **throne room** (a checkered floor, red and yellow striped pillars, suits of armour), and the **great hall** above it with a long table laid for a feast.
- **The King** is waiting in front of his throne. He'd love to play a game.
- A stair goes down a very long way, to the **fun-house** under the hill: ball pits, slides, a climbing frame four decks high, a carousel, and five rooms at the side that aren't quite what they look like.

**The hole.** Out in the hills there's a round pit, wider than a street, with grass all the way down. It has no bottom that you'd want to call one.

**Vehicles** are full size.

- 1930s sedans are 2 blocks wide and 5 long, in maroon, bottle green, cream, black and blue, with a long hood, chrome grille, round headlamps, sweeping mudguards, running boards, whitewall tyres and a spare on the back.
- Milk vans are 2 wide, 6 long and 2 tall: cream with a tan roof and blue mudguards, gold lettering, and crates of bottles in the open back. Use any part of a van to take a bottle of **Almond Milk** (4 a van, slowly restocking). Almond Milk clears every effect off you, like milk, and gives +20 sanity.
- Placed from the creative tab, a car or van fills its whole size if there's room.

**Insides.** You can go into every house. Most have a front room, a kitchen, bedrooms and a bathroom upstairs, and a ladder to the attic; some have a cellar. A few are wrong: empty, or with every chair facing one wall. About one house in eight has an odd door inside. Most of those take you back out, and very rarely one leads somewhere else.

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

**Day.** Motion is completely safe by day: there are no entities at all.

**Night** (when the clock is between 13000 and 23000) works like this:

- The siren poles and water towers let out one long wail.
- **The Animations** come out: tall, thin, sea-green figures about three blocks high, with a square head and no face, not even eyes, and long arms and legs that run out to points. No two are quite the same height or shade. They glide about without a footstep, and giggle now and then.
- One that sees you doesn't come at once. It stops and stares, quite silent. Then it comes a little closer and stares again. After the third time it shrieks and runs at you with both arms out. Go right up to one, or hit it, and it doesn't wait.
- It hits hard (7 damage, and it slows you) and has 30 health. It ducks to follow you through a door.
- Up to 4 can be near any one player, and up to 12 can be out at once. They appear out of sight, 24 to 48 blocks away.
- **At sunrise** they all vanish in a puff of smoke.

Furniture, cars, signs, the billboard, siren poles, turf, roofs and the doors are also in the creative tab. All of it can't be broken in survival, like the rest of the backrooms.

**Worlds from before Beta 1.3.** The first time you open an older world, its Motion is cleared and built again as this one. Anything you built or left in the old Motion is gone. Nothing else in the world is touched.

</details>

### The Dreamworld

<img src="samples/levels/dreamworld.jpg" alt="The Dreamworld" width="640">

Nothing lives here: no creature spawns, no weather, no ceiling, a bright day that never changes, a gentle breeze, and now and then a song.

<details>
<summary><b>Everything about the Dreamworld (spoilers)</b></summary>

Seven of its places lie side by side in one open country that goes on forever. These four take turns, over and over. You can walk from one to the next:

| Place | What's there |
|---|---|
| **Village Hills** | Smooth green hills in low steps, white houses with thick dark roofs and tall black windows, and a huge crater with houses leaning down its slopes and mist at the bottom |
| **Lonely Houses** | A sea-blue house in a fenced yard at the edge of a sheer green cliff, a purple house with a black roof behind two deep square pits and a road, and a field of lime and dark stripes with one pale house far away |
| **Poppy Line** | Poppies and pale grass as far as you can see, and a long line of white carriages with rose windows, dark red seats, hanging chains and ivy. You can walk through all of it |
| **Wind Farm City** | Giant white turbines, glass globes hanging in the sky, and a two-storey villa of curved blue glass with a blue path running through it, sofas, flower shelves, a glass box of plants and a pool |

Four more are shut away by themselves, and only the slits lead there:

| Place | What's there |
|---|---|
| **Sky Platform** | White rooms and bridges high above a sea of cloud |
| **Cornflower Corridor** | A long, dim, blue-white hallway with grass and cornflowers for a floor, white doors on one side, tall windows on the other, and a white light at the far end |
| **Wooden Room** | An oak room with blue-framed windows, and a gap in one wall that you can see the corridor through |
| **Overgrown Halls** | Blue-grey walls standing in deep grass, under a roof of beams with square holes to the sky |

About one place in four that you find is one of the **rarer** ones. Three are out in the open country:

| Place | What's there |
|---|---|
| **Beach of Doors** | A flat white beach by a still, shallow sea, with painted front doors standing alone in the sand. Some of them open on white light, and go somewhere |
| **Sunken Meadow** | Bright grass and flowers under clear, knee-deep water, and a few white houses standing in it |
| **Balloon Fields** | Round hills with striped hot-air balloons tied down on them. A few are loose, and drift about near the ground: climb in, and one takes you up into the white and on to another place |

Four are indoors:

| Place | What's there |
|---|---|
| **Sky Hallway** | A long carpeted hotel hallway. There's only sky behind its windows and its open doors |
| **Indoor Hills** | A huge room with real grass hills, trees and a small house in it, and the sky painted on its walls and ceiling |
| **Glasshouse** | White greenhouses one after another, full of flowers, with misty panes and warm lamps |
| **Empty Classroom** | A sunny classroom, again and again, with paper stars on strings and a field right outside the windows |

And four are in the sky:

| Place | What's there |
|---|---|
| **Cloud Railway** | A white line on arches across the clouds, with five empty stations and one small train that goes to and fro. Use it to get on, sneak to get off |
| **Floating Houses** | Small houses with gardens on floating pieces of ground, joined by rope bridges and stairs |
| **Moon Garden** | A white garden round a glowing pool, under one giant pale moon that hangs in the daytime sky |
| **Staircase in the Clouds** | White stairs that wind up and up past lone windows and doors, with a slit at the top |

**Slits** are one-block gaps in a wall. You can see where one leads by looking into it, and walking in takes you there. Step off the Sky Platform, or anywhere else in the sky, and you land in another place. The crater in the Village Hills drops you into **Motion**; Motion's own great crater drops you back here.

**Music.** Two songs, *nothing happened here* and *You, me and her*, play softly here and nowhere else. One, then 5 to 10 minutes of only the breeze, then the other. The Music slider sets how loud they are; `config/backrooms_dreamworld.json` can change the gaps or turn them off.

Papers lie flat on the ground now and then (take one by using it): the Dreamworld's own, written by people who disagree about it.
It has its own blocks (turf, walls, roofs, glass, seats, sofas, plants, lamps and more), all indestructible except what you build yourself.

**Worlds made before this version:** the first time you open one, its Dreamworld is cleared and built fresh, once. Anything built or left in the old Dreamworld is lost. No other level is touched.

`/backrooms go dreamworld` (operators) takes you there; `config/backrooms_dreamworld.json` holds its numbers.

</details>

## Creatures and people

There's a spawn egg for every one of them in the creative inventory.

### Momo

> **Classification:** Euclid · **Threat:** High

You'll know her when you see her. She's small, she has far too much hair, and she's smiling. She isn't a normal hostile monster: most of the time she only looks at you from the far end of a hallway, and each time you can't tell which it will be. She learns how you get away. Be careful what you take from her, and hit her only if you mean it.

<details>
<summary><b>Everything about Momo (spoilers)</b></summary>

> 150 HP · 1.5 blocks tall · speed 0.32 ·
> 8 damage · notices you from 45 blocks · follows you up to 60 blocks

A plucked bird that something has given a woman's head. The face is long, sallow and filthy: huge bloodshot bulging eyes in
black sockets that have run down her cheeks, each looking a little wide of the other, two holes where a nose would be, and a thin smile that runs
up to her ears. Lank wet black hair hangs in strings down her front. There are no arms, only a hunched, bare body on two scaly
legs with long black claws. Now and then she looks different: about one Momo in twenty has one of her two older looks (see `look` below).
She moves in jerky stop-motion, twitches violently, and every so often
snaps her head around like an owl. She lives in the backrooms (Level 0 and the Fisher Mill), and turns up now and then. She is not a
normal hostile mob. **Hit her and she
always hunts you.** A Momo from a spawn egg or `/summon` comes straight for the nearest player.

She remembers how each player treats her. She sometimes leaves things for people she likes, and not everything she leaves is safe.

#### How she behaves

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

#### Her mind

She learns you. Every player has a memory of their own on the server: what they've seen her do and how often, how they
usually get away (up or down a floor, into a small room, through a doorway, by distance, round corners), and the
encounters that ended without an ending. At every choice she scores what she could do by what makes sense, by her mood,
and by how *unexpected* it would be to you, never repeating herself; now and then she does something with no point at
all. When she loses you she may go straight to where your habits say you've gone.

What happens to you, only you: every 10 to 15 minutes in Level 0 (5 to 8 in the Fisher Mill; less often near a research
installation elsewhere), a small thing (a familiar sound where nothing could make it, a door that's open until you reach
it, a stretch of hall that isn't quite as it was and goes back as you come near, a silence, a glimpse of her where she
couldn't be, static; with friends, a double of one of them down the hall, or one of them gone from your sight). And the
ten very rare encounters, each on its own cooldown of days: the stare, the duplicate, the passenger, the witness, the
return, the interruption, the signal, the loop, the silence, and the surveillance.

**Security cameras** go on walls; a research computer within 48 blocks shows each one live (a coarse black-and-white
picture, people grey, her black) in its **CAMERAS** program. Sometimes a camera turns to stare down an empty hall, or
follows you. The **handheld radio** (use it to switch it on) hisses, worse the nearer she is, and sometimes carries a
tone, the PA from far off, or numbers. `/momo debug` shows an operator what she's thinking; `/momo trigger rare|small
<name>` makes something happen; `/momo forget` wipes her memory of you. Her mind's settings are in
`config/backrooms-momo-mind.json`.

#### Her den, her pictures, her cries

Rob her den and her momolings turn on you at once; she doesn't. She comes when she chooses, any time from five seconds to
three minutes later, and she comes to hunt. Printed pictures of her are
taped up in the Fisher Mill's basements: strike one and someone cries, and she will come the same way.

#### Encounter progression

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

#### When she comes

Every 30 seconds, each player in Level 0 or the Fisher Mill gets a roll (`spawnChance`, 40%; up to half as high again deep inside a
large connected area, lower in a lone section). In **Level 0** the chance is a quarter of that and the wait after each
encounter or false sighting four times as long, so she turns up **about every 15 minutes**; in the **Fisher Mill**, which
is hers, the chance is higher and the wait shorter: **about every 3 minutes**. A quarter of the rolls that succeed are only
a false sighting. She never appears within 18 blocks of you, never pops into view close up, and there's only ever one of
her (`maxActiveMomo`).

**Down in the Fisher Mill's basements**, now and then she does something else: she turns up out of sight and **trails you**
at about 20 blocks for a minute or two. Get ahead and she closes the gap; turn toward her and she drifts back. She never
comes for you: walk up to her, or stare too long, and she's gone.

She is never saved to disk: if her chunk unloads, her target logs off or wanders more than 60 blocks away, or the server
stops, she vanishes, and her history decides when she returns. It all runs on the server, so she works the same in
multiplayer.

#### Her config: `config/backrooms-momo.json`

Created with defaults on first launch. Edit it and use `/momo reload`, or restart.
Health, speed and damage apply to Momo spawned after a restart.

| Setting | Default | |
|---|---|---|
| `configVersion` | 6 | files from older defaults are replaced automatically |
| `spawnCheckIntervalTicks` | 600 | ticks between spawn rolls per player |
| `spawnChance` | 0.4 | chance per roll that something happens |
| `apparitionChance` | 0.25 | share of those that are only a false sighting |
| `encounterCooldownTicks` | 3000 | minimum time between real encounters |
| `apparitionCooldownTicks` | 2400 | minimum time between false sightings |
| `maxActiveMomo` | 1 | in the whole world |
| `minSpawnDistance` | 18 | |
| `minConnectedSections` | 1 | require a larger backrooms before she appears |
| `maxHealth` / `movementSpeed` / `attackDamage` | 150 / 0.32 / 8 | |
| `detectionRange` / `stalkingRange` | 45 / 60 | |
| `vanishWhenApproachedWithin` | 8 | while she is watching |
| `huntProbability` | 0.35 | base chance a stalk escalates (× stage multiplier) |
| `resumeHuntChance` | 0.25 | chance a broken-off hunt resumes from elsewhere |
| `huntRandomBreakOffChancePerTick` | 0.0006 | |
| `huntLoseTrackTicks` | 220 | |
| `look` | `random` | `random` (19 Momos in 20 have the real look), `real`, or one of her older two: `new` (Beta 1.0.01), `classic` (the alphas and Beta 1.0) |
| `sounds` | `match` | `new` (the Beta 1.2 voice), `classic` (the older synthesised set) or `match` (follows her `look` setting) |
| `ambientSoundIntervalTicks` | 90 | drone/whisper frequency |
| `footstepIntervalTicks` | 160 | phantom footsteps frequency |
| `lightFlickerIntervalTicks` | 70 | light disturbance frequency |
| `darknessChance` | 0.3 | per disturbance during a hunt |
| `stages[]` | (see the table above) | the progression, one entry per encounter |

#### Her sounds

Her sounds are rebuilt on a model of a throat rather than a tone: a glottal source with jitter, shimmer, breath, fry and
period doubling, through a long, narrow tract (she has a long neck), and for her calls a two-sided bird syrinx whose
halves pull apart. They are written by `tools/make_momo_voice_sounds.py` on the engine in `tools/momo_voice.py` and
land in `assets/backrooms/sounds/momo/`, six to twelve takes of each event (about 157 events, 1000+ files, about 10 MB).
No reversed sounds, no bit-crush, no sine drones, no stingers.

* **Body:** breath (nasal, mouth, wet, held, slow), clucks, throat clicks, a gurgle, a tilted-head click, skin
  (plucked, creaking, a slap), stub wings, hair dragged over the floor, neck pops, teeth, a swallow, a smile opening.
* **Feet:** `step_<floor>_<gait>` for carpet, tile, wood, concrete, metal and water, each as walk, creep, run, land and
  scrape. She uses the floor under her and the gait that matches what she is doing (run in a hunt, creep when stalking).
* **Moods:** seven palettes, one per disposition. `WATCHFUL` is breath only; `DETACHED` is mostly silence with now and then
  a low tuneless hum; `AGGRESSIVE` and `WATCHFUL` share nothing. The nearer she is, the quieter she gets
  (`volume * (0.35 + 0.65 * near)`). A `DECEPTIVE` Momo waits longer the more encounters you have had.
* **Mimicry:** she keeps a log of what players near her did (doors, switches, the water cooler, steps on each floor, an
  outlet's squeak, a word typed, a cough when hurt) and plays back her own *synthesised* copy of it, almost right,
  ending in a bird click or a breath. A small hurt sound is logged as a cough and a chat line as a "hm?". With
  nothing heard near the player she copies nothing. Her crying is not mimicry: it is the same voice without the click.
* **Rooms:** sounds with room versions are baked as `_muffled` (a wall between you and her, with a thump from the wall)
  and `_ring` (a hard floor: tiled stairwells and the like). The server chooses per listener by stepping a ray from her to
  them; Minecraft's sound packets carry only volume and pitch, so the filter is chosen, not computed.
* **The den, the Too Hood dance and the radio:** a breath, a hum, a music box in bar mode, nest shifting, a cluck; a tap and a
  wing on each beat; her breathing, and now and then a copy, under the static.
* **Momolings:** squeak, beg, angry, hurt, scrabble and a small mimicking step, no longer the old tones.
* **The `sounds` setting** in `config/backrooms-momo.json`: `match` (default), `new` or `classic`. The old set lives in
  `sounds/momo/classic/` and is the same recordings as before; `/momo debug sounds list | play <event> | mood <disposition> | all`
  plays them (operators). The older generators (`make_momo_sounds.py`, `make_momo_screams.py`, `make_momoling_sounds.py`,
  `make_momo_cry.py`) now write to `classic/`.

Checking: `python3 tools/check_momo_sounds.py` measures every take (peak, RMS, clipping, steadiness, at least six takes,
how alike two takes are, and for voiced events a harmonics-to-noise ratio and jitter/shimmer bands). Spectrograms of the
main events, with each mimicry copy next to its source, are in `docs/audio/momo/` (`python3 tools/make_momo_spectrograms.py`).
**These are measurements, not listening**: the sandbox this was made in has no audio device, so nobody has heard the
set yet. The jitter measure has a floor of about 3–5 % even for a synthetic 0 %, so its band only catches impossible steadiness.

To use your own recordings, replace the .ogg files (mono Ogg Vorbis) or edit `sounds.json`.

</details>

### Her phone

If the **Mobile Networks** mod is installed too, Momo can text you. Nothing changes without it (the mod only *suggests* it, never needs it). Tested with Mobile Networks 5.25.0 for Minecraft 26.3 (`5.25.0+fabric.26.3`); its 26.4 version does not work here.

<details>
<summary><b>Everything about her phone (spoilers)</b></summary>

- She appears in Messages as **momo**, with her picture, and her first text includes her number, (131) 513 1519. She can be texted in the backrooms, and in the overworld only once a Reality Displacement Device has opened a rift in that world. She makes first contact only in the backrooms, and only rarely: after something with her, or very occasionally out of nowhere.
- She writes in lowercase, short and odd and sometimes sharp, from a written bank of several thousand lines (no AI). If you tell her where you are while she is after you, she goes and looks. She answers what you write: names of places, begging, her den, her pictures, insults, questions about who she is. Every text tells her roughly where you are; several in a row make her curious. If you lie about where you are, she remembers, and after a couple of lies she stops believing you.
- She also texts when you are hurt, near death, after you die, and late at night. Now and then she brings up what you wrote to a friend in your own chats (never anyone else's, never operator or bank messages). Turn that off for yourself with `/momo phone privacy on` (no operator permission needed). In multiplayer, very rarely, a text can appear to come from a friend.
- **Nothing can be ordered in the backrooms.** Manny, trapeatzbeatz, DoorDash and the shops do not work there, and nobody from the phone mod will come.
- Server settings are in the `phone` section of `config/backrooms-momo.json` (`enabled`, reply speed, first-text chances, `swearing`, `gore`, `fourth_wall.*`, `named_players`, `read_chats`, `friendImpersonation`, `lateNight`, `blockOrdering`). Extra lines of your own go in `config/backrooms_momo_custom.json` (an example file is written next to it); her picture can be replaced with `config/backrooms_momo_avatar.jpg`. Commands (operator): `/momo text <player> [situation] [kind]` and `/momo phone text|reveal|forget|reload|status`.
- Her profile picture is a photo of the *Mother Bird* sculpture by Keisuke Aisawa (Link Factory).
- She sometimes calls instead, and sometimes leaves a voicemail, which arrives written down. She can go quiet for days. Her messages aren't always clear.
- **Her messages make noise** where you stand, and you may not be the only one who hears it. **Sneak and use the phone** to switch it to silent and back; everyone sets their own.
- She has opinions about a lot of music, games, shows and everyday things, but only if you bring them up.
- Not working yet: photos in chat (her selfies and photos), texting numbers, audio messages and calling her back. These need changes to the phone mod's own screen.

</details>

### The Bacteria

Something made of wire, with a head like a piece of rock and no face. It walks; it never runs, and it never teleports. It listens before it looks. Mostly you'll only hear it.

<details>
<summary><b>Everything about the Bacteria (spoilers)</b></summary>

There is one kind. It stands about 2.9 blocks tall: a rough lump of a head like a piece of rock, with no face, on a figure
of twisted black wire. The wire loops out under its head, makes its shoulders, splits and closes again down its spine,
tangles into two legs, and hangs down in two very long arms that end in three claws each, right at the floor. It walks upright, and
drops onto its hands to crawl. It **eats light**: however bright the room, it is only ever lit as if by a dim lamp. **120 health, speed 0.27, 10 damage** (all in the config). It **always walks**; it never teleports.
It turns up now and then in Level 0 only (roughly one every 14 minutes), at least 40 blocks away and out of your sight,
and most of the time you only hear it or glimpse it.

**It listens before it looks.** What it does is decided on the server by a small mind with seven states: *wandering*,
*listening*, *investigating*, *noticing*, *hunting*, *searching* and *leaving*. It builds up suspicion from what it
hears and half-sees, and **one footstep never starts a chase**. Noise carries as far as it is loud: walking 8 blocks,
sprinting 16, jumping or landing 10, sneaking about nothing, doors 12, breaking blocks 16, placing 10, using things
6 to 10, tapes, a boombox or a Walkman 24 to 32, eating 4, being hurt 12. A wall halves how far a sound goes and makes the
place it came from vague; hard floors are louder than carpet; wading is loud. It takes longer to notice you in the dark,
from far off, or while you crouch. Once it has really taken you in it hunts, and if you break its line of sight it
goes to where it last knew you and **searches**, then gives up, wanders, and soon leaves.

**It behaves.** It watches from corners (silent, one eye's worth of its head round the edge), observes you from far off,
stops for no reason, backs off and comes back, copies sounds it has heard (a knock, a cry, never quite right), leaves
a thin **black mould** on the floor where it has been (it fades in a day or two) and returns to **nests** where players
have died, which are ringed with mould. Spawns can come out of a nest.

**Crawling.** It can go through 2-high gaps and doorways, on its knees, at about 40% of its speed and noisily, and its hitbox
shrinks to match. It cannot get into anything lower than two blocks, so one-block vents and crawlspaces are where you are safe.

**Its voice** is built from a model of real voices, not an animal's: air pushed through something hollow. Every cue has six or
more takes, a Bacteria never uses the same one twice running, and no two Bacteria are exactly alike in pitch. It has one voice at a
time and **never more than two howl at once**. It is quiet while stalking and silent while watching from a corner. All of its
sounds are the *hostile creatures* volume slider, and every one has a subtitle.

**It spawns only in Level 0, never in the poolrooms.** There are six papers about it. Config: `config/backrooms-bacteria.json` (base stats, hearing
scale, spawn distance and rate, how long it listens, notices, searches and idles, the behaviours, mimicry, mould, nests, the
voice's pitch and loudness spread). Spawn egg in the Spawn Eggs tab. Operators: `/bacteria spawn [hunt]`,
`/bacteria debug [on|off]` (shows each one's state, suspicion and what it believes), `/bacteria nest [clear]`.

</details>

### Still Lifes

People, or nearly. They stand in Level 0 and in the Abandoned Studio dressed for the office, for the stage or for no place at all. Every
stitch of their clothes is right. The rest looks as if somebody made it from memory, out of putty: an arm down to the floor, a head on crooked, a
face where the eyes don't agree. **No two are ever the same.**

They never speak and never breathe. What you hear is cloth, a buckle, a shoe on the carpet. The room gets a little quieter near one.

<details>
<summary><b>Everything about Still Lifes (spoilers)</b></summary>

- They're rare: about one section of Level 0 in 150 and one room of the Studio in 40.
- They don't all behave alike. Some never seem to move. Being near one, and being looked at by one, costs a little sanity.
- **They always know where you are**, but they can't open doors.
- They can be hit, and wounds scar them, though they don't bleed and don't fall. What's left behind is what it was wearing, and **you can wear the top half of that yourself** (chest slot, looks only).

**Your own skins.** Put 64x64 PNG skins in `config/backrooms_still_life_skins/` on the server (or in your own game) and some of the Still Lifes will be
made from them. Start a file's name with `slim_` for thin arms, then run `/stilllife reload`. Players who join get them from the server. This is for your own game only: the files never become part of the mod.

`config/backrooms_still_life.json` sets how often they come, how far from human they are, how hard they hit, and which kinds there are.

| Command (operators) | What it does |
|---|---|
| `/stilllife spawn <type> [skin\|player]` | Puts one in front of you, made from any skin by name |
| `/stilllife preview <skin>` | The skin as it was, beside what it becomes |
| `/stilllife sheet <count>` | A crowd in rows, no two alike |
| `/stilllife list` / `reload` | The skins in your folder / reads the folder again |

</details>

### The others

- **The Fisher Mill** has something in its basement that beats like a heart, and Momo's young.
- **The Parking Lot** has Smilers in the dark, and workers who don't see you.
- **Motion** is safe by day.
- **Level Fun** has hosts.
- There's something in the ceilings of Level 0.
- And there are some you're unlikely to have noticed.

<details>
<summary><b>Who they are, and where (spoilers)</b></summary>

- **Momolings**: Momo's young: small, chubby versions of her, a quarter to half a block tall, in her den in the Fisher Mill's basement (and out of loose outlets in Level 0).
- **The Fisher Mill Lifeform** and **the blob**: in the mills' basements (see [the Fisher Mill](#the-fisher-mill)).
- **Smilers** and **the workers**: in the Parking Lot (see [the Parking Lot](#the-parking-lot)). Smilers are in Pipe Dreams too.
- **The Animations**, **the Animated King**, **the Robo-Men** and **the Deathmoths**: in Motion (see [Motion](#motion)).
- **The Partygoers** and **the Partypooper**: in Level Fun (see [Level Fun](#level-fun--)).
- The one in the ceilings is in [The secret levels](#the-secret-levels).

</details>

### Baylin

**Baylin** is a trader with a voice of his own, who very rarely turns up in Level 0: after 1 to 12 hours there. He sells a bottle of almond water for two emeralds, four a day, and a few other things two a day. His stock changes daily.

<details>
<summary><b>What he sells</b></summary>

**Hemp and vaping** (a rewrite of the Nirvana mod, with new art and sounds): hemp grows from seeds into a crop; hemp cloth makes 17 colours of burlap and woven burlap; weed buds fill joints, pipes and a bong; a THC block puffs out a cloud of Peace when lit; and a vape set (distillate, 510 carts, battery, pen, dispo cart, fourteen 3D Geek Bar flavours with a live puff and battery screen) gives a short Buzz. There's also wild hemp, bliss bloom, a herbal salve, weed brownies, a deerstalker and crates, and the more you have, the less it does (a tolerance bar). Fifty papers go with it. Everything is in the Backrooms creative tab and craftable; there is also a minecart that carries THC. The only way to find any of it in the world is to trade with Baylin.

</details>

### Jumpscares

Whatever kills you, you see it do it. **If flashing lights are bad for you, set `reduceFlashes` to `true` before you play.** Everything about them can be turned down or off.

#### Jumpscare settings

`config/backrooms_jumpscares.json` (written the first time the game needs it; it's your own, each player has theirs). Restart the game after changing it.

| Setting | Default | What it does |
|---|---|---|
| `enabled` | `true` | `false`: no jumpscares at all. You just die. |
| `intensity` | `1` | 0 to 1: how hard your view is pulled about, shaken and smeared. |
| `reduceFlashes` | `false` | `true`: lights that go out stay out, nothing goes white, no colours coming apart. **Turn this on if flashing lights are bad for you.** |
| `maxVolume` | `1` | 0 to 1: how loud any of it may be. |
| `lowSanityScares` | `"on"` | `"on"`, `"glimpses"` (it never takes your view) or `"off"`. |
| `fullLungeChance` | `0.1` | 0 to 1: how many of the low-sanity ones are the whole thing. |
| `length` | `1` | 0.5 (half as long) to 2 (twice as long). |

<details>
<summary><b>What they do (spoilers)</b></summary>

#### Death jumpscares

When a creature kills you, you see it do it, in the room where it happened. There is no red screen and no picture stuck over the game: you die at once, but the death screen waits a few seconds while your view is dragged round to whatever got you, from where it really was. Then a hard cut to black, a moment of silence with your ears ringing, and the death screen. Your things lie where you fell, as always.

Every killer has a scene of its own and no two are alike: where it comes from, how your view is moved, what reaches you first, the light, the sound and the ending all differ. They last between about one and a half and five seconds. **Momo** has three, and so do the **Animations**; the **Momolings**, the **Bacteria**, the **Animated King**, the **Robo-Men**, the **Deathmoths**, the **Fisher Mill Lifeform**, **the blob**, the **Smilers**, the **Still Lifes**, three kinds of **Partygoer** and the **dust storm** in the Potholes have one each. So does nearly everything secret that can kill you. The Ouroboros workers have none.

Other players nearby see it too: the creature doing it on the spot where you stood. Only your own view is taken.

#### Low-sanity jumpscares

Under 25 sanity you start seeing something that isn't there. Usually it's Momo; about 3 times in 10 it's whatever hunts on the level you're on.

- **Mostly a glimpse:** she stands far off, near the edge of what you see, for under a second. Look straight at her and she's gone. Sometimes there's a single breath.
- **Sometimes steps come up behind you,** and then a breath. Turn round within a second and there's a face.
- **About 1 time in 10, the whole thing:** you're grabbed, exactly as if it were real, and then you're standing in the empty room with your ears ringing. Never twice running, never while something real is near, and it doesn't hurt you.

At 25 the next one comes after 30 seconds to 2 minutes; near 0, after 15 seconds to 1 minute. None in creative or spectator mode.

</details>

## Staying alive

### Sanity

**Sanity** runs from 100 down to 0, on a bar labelled SANITY in the bottom-left corner while you're in the backrooms (and until it's full again once
you're out). It goes down slowly in every level, faster in the dark and near what hunts you, and comes back outside. **Almond Water** helps.

<details>
<summary><b>What costs how much, and what happens (spoilers)</b></summary>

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
| A bottle of Almond Milk | +20 at once |
| A Picnic Basket | +15 at once |

The Animations drain it too, and so does being sick.

As it falls you're told so (at 70, 45, 20 and 0), and:

- below 70: you feel uneasy;
- below 60: whispers and footsteps behind you that aren't there (only you hear them);
- below 45: your thoughts won't stay still;
- below 40: your view starts to sway, more the lower it goes;
- below 35: false sightings of Momo, now and then;
- below 25: [low-sanity jumpscares](#jumpscares);
- below 20: darkness and nausea come and go;
- at 0: it hurts you, a heart every 8 seconds, until you drink something.

It is synced to its player only, saved with them, and ignored in creative and spectator.

</details>

### Thirst and stamina

Both have a bar of their own, in every level. Almond Water gives back 40 thirst, Almond Milk 30.

<details>
<summary><b>The numbers</b></summary>

**Thirst** starts at 100 and goes down by a point every so many seconds: 10 in the Potholes, 12 in the Parking Lot (faster in its fog and heat), 18 in Pipe Dreams, 20 in the Fisher Mill, 24 in Level 0, 30 in Motion and on the 64-bit staircase, 36 in the poolrooms, 60 in the Dreamworld. Under 10 you slow down; at 0 you're slowed more and lose half a heart every 5 seconds until you drink. Out of the backrooms it comes back by itself.

**Stamina** is out of 100: sprinting costs 4 a second, swimming 2 a second and a jump 2.5, and 15 a second comes back. At 25 you can only walk, until you're back at 35. When you're thirsty (under 25) it comes back at half speed.

All of it is in `config/backrooms_vitals.json`.

</details>

### Flashlight and lantern

- **Flashlight** (found now and then in Level 0's supply boxes). Right-click to switch it on or off. On, it throws a real beam: a bright round spot with a softer ring round it, wherever you look, up to about 24 blocks. The battery lasts about 10 minutes of light (the bar under it). Over the last 2 minutes the beam grows dimmer and yellower, then goes out. **Batteries** turn up in supply boxes too (and the Fisher Mill's chests): sneak and right-click the flashlight with one in your inventory to put it in. **Animations hate real light:** one caught in the beam for two seconds shrieks, gives up and comes apart like old film.
- **Old lantern** (found in the Fisher Mill's rusted chests). Hold it, in either hand, and it lights all round you; it never runs out. You can also set it down like a block.

The light of everything you carry is drawn fresh every frame, so it never lags or flickers when you turn. With Sodium or Iris installed, which draw the world their own way, unseen light blocks stand in for it. `config/backrooms_lights.json` sets how it's drawn, how bright it is and how long a battery takes to fade.

### Camps

Somebody camped here once. Very rarely (about one Level 0 section in 24, one Parking Lot floor-cell in 90, one Fisher Mill in 3) there's a camp:

- **The big tent**: seven wide, seven long, four high, grey woven cloth pitched at 45 degrees over a ridge pole, its ends framed by lashed poles that cross over the top. Two sleeping bags inside, the stash at the back, a lantern; out front a tin-can stove and pallet seats.
- **Two little tents** side by side, a stove and the stash between them.
- **A shack** knocked together from plywood, scrap, pallets and patchwork, with a tarp roof, a doorway, and a candle burning inside.
- **A lean-to**: a tarp pitched against a wall, where there's no room for more.

Round the bigger camps, **tripwires** on lashed-pole stakes, often with cans hung on them. And all through Level 0, the Parking Lot and the Fisher Mill, now and then, building stuff left lying about: a sheet on the floor, a panel leant on a wall, a stack of boards.

<details>
<summary><b>Building a camp of your own</b></summary>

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

</details>

### Items

**How they're held.** Seen from outside: the boombox is carried in both hands in front of you, a lit flashlight is aimed ahead
in both hands, the taped spear is levelled like a spear; the Walkman sits small in the hand.

Every custom item is a small 3D model with moving parts or moving textures:

<details>
<summary><b>Every item with a model that moves</b></summary>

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

</details>

## The Reality Displacement Device

A machine you build to make a hole in the world and hold it open: the way into the backrooms you make yourself, and the way home. It comes in three tiers, and was rebuilt from nothing in Beta 1.3: new blocks, new computers,
a new way to run it, more places to go, and a much worse way for it to fail.

| | Scrap (tier 1) | Steel (tier 2) | Precision (tier 3) |
|---|---|---|---|
| Looks | rusted plate, copper windings, hoses | heavy laboratory steel, yellow stripes | clean dark metal, thin white lights |
| Computer | a green text terminal: type, or click the words | a beige desktop with windows | a flat, dark, modern panel |
| Goes to | Level 0 | also the Parking Lot and the poolrooms | also any level you've already been in |
| Its needles | narrow bands, quick drift | wider, slower | widest, slowest |
| Safe to leave alone for | 20 s | 30 s | 45 s |

<details>
<summary><b>Building it, running it, and when it goes wrong (spoilers)</b></summary>

**Building it.** An upright **ring, 9 across**: 27 **ring slabs**, a **magnet** on each diagonal and the **core** at the top, with the
middle left empty. It has to be **bolted down** before it will start: a column of **scaffolding**, 8 high, each side with one empty
block between it and the ring, and 8 **bolted feet**, one in front of and one behind each column and each side of the ring's foot. Then a
**generator** and a **coolant pump** (each **two blocks wide**), a **warning light** and a **computer**, all joined to the ring by
**cable** or just by touching. It can face any way. When it's whole the ring locks together into one smooth piece. The computer says
what's missing, and where. Different tiers fit together, and the weakest piece decides what the machine can do, so you can upgrade one block at a time.

**If you like:** a **ramp** up to the opening, and a **coil tower** on each side, four blocks high and joined on by cable. With one standing on
each side the **field** needle drifts half as fast. Thick cables hang from the towers to the ring by themselves.

**What moves:** flywheels, fans, pistons and pump rods get up to speed when the machine starts and run down when it stops. The gauges on the
generator and the pump show how much is left. A collar turns round the ring, and a scrap ring has four dials on it that follow the four needles.

**Filling it.** Fuel in the generator (coal, charcoal, coal blocks or lava), water in the pump (buckets, or almond water). Click either
to see how long is left.

**Running it.** Pick where to go and a shut-off time, press **Start**, and bring the four needles, **power, field, cooling and
alignment**, into their green bands. They drift, on every tier, and you push them back. When all four are steady, press **Open** and hold them.
Any player can run any machine.

**Going through.** The hole is black. You can't see where it goes; only its edge glows, and dust and light slide into it. Walk in. A
hole stays at the other end for as long as this one does, and brings you back. From the overworld, Level 0 is at x / 12, z / 12. A machine built in
a level leads **home** (from Level 0, at x 12, z 12). It never works in the Nether, the End or Pipe Dreams.

**Going alone.** With nobody at the computer the needles are on their own, so set the **shut-off timer** before you go. The times marked
"stay with it" need somebody holding the machine. If it shuts while you're away, find your own way back.

**When it goes wrong.** Needles outside their bands put **strain** on the ring. The light goes amber, then red. At 100 a siren sounds, and seven
seconds later it **bursts**: anyone close is badly hurt, the room within about 8 blocks is wrecked (strong blocks, and anything that holds items,
survive), the core and a magnet or two burn out, and **the hole stays open**. What lives where it led comes out of it, a few at a time,
until you deal with it. Pulling the switch on an open hole does the same: close it first.

**Sealing it.** Mend what burnt (copper, iron or gold ingots by tier: 3 for a magnet, 6 for the core), start the machine again with the hole
still in it, steady all four needles, and press **Seal it**.

**Research.** Scrap parts need nothing but things from the overworld. The computer keeps a **research bar** for you: every trip fills it
(10), a level you'd never been in fills it more (30), and so does a new kind of **sample** (10): use something you brought back on the
computer. Steel parts come at 100, precision parts at 300. The **schematics** still work too: use one on a **research computer** and stay close while it
reads. They lie on lab benches in the abandoned laboratories of Level 0 (tier 1), the Fisher Mill's research sites (tier 2) and the
classified facility inside some of the Potholes' obelisks (tier 3), where the **containment units** hold **Reality Fragments**.

**Built one before?** The old machine doesn't run any more. Break its blocks and each one gives you the matching new piece (one already in a chest can
be swapped in a crafting grid). A ring from before the scaffolding won't start until it's bolted down, and a one-block generator or pump grows its other half
if there's room on its right. Its computer still burns tapes and shows cameras.

**Tapes and cameras.** Every computer has a cassette drive: use a tape on it to put it in, sneak and click to take it out. **Tapes** on
its screen opens the desktop with **CASSETTE BURNER**, **CASSETTE INFO** (see [Cassettes](#cassettes-and-papers)) and **CAMERAS**. A **Research Monitor**
or **Keyboard** beside a computer opens it as well.

**Now and then** a scrap machine's hole to Level 0 (1 in 20; steel 1 in 100, precision never) isn't to Level 0 at all, and there's no way back through it.

**Lab equipment.** For building an installation round it (decorative): machine foundations (one with a light strip), catwalk
grating, grate steps and ramp, safety railings; a CRT monitor with scrolling text, an analog gauge panel with twitching needles,
an oscilloscope, a switch panel, a blinking warning light, a rotating beacon; a power distribution unit, a transformer, cable
trays, a cooling unit with a turning fan, coolant pipes; plain, vented and riveted metal panels, reinforced glass, containment
housing and hazard plating. All craftable.

**Materials** (all crafted, except Reality Fragments): Reinforced Alloy (iron + copper), Circuit Board (copper, redstone,
gold, green dye), Rubber (dried kelp + slime), Advanced Circuit (circuit boards, gold, quartz, glowstone, diamond), Anomalous
Alloy (reinforced alloy, an amethyst block, an ender pearl). The recipe book shows every piece; all the
numbers are in `config/backrooms_gate.json`, with a switch (`burstBreaksBlocks`) that stops a burst from breaking anything.

In creative there are three more blocks, one per tier, that build a whole working machine.

#### Building one: the blueprints

The **RDD Build Guide** (a book: book + redstone + iron ingot, or from the Backrooms tab) has these in it.

![Tier 1 blueprint](docs/rdd/rdd_tier1_blueprint.png)

| Scrap | Steel | Precision |
|---|---|---|
| ![](docs/rdd/rdd_tier1_built.png) | ![](docs/rdd/rdd_tier2_built.png) | ![](docs/rdd/rdd_tier3_built.png) |
| ![](docs/rdd/rdd_tier1_from_above.png) | ![](docs/rdd/rdd_tier2_from_above.png) | ![](docs/rdd/rdd_tier3_from_above.png) |

The other two: [steel](docs/rdd/rdd_tier2_blueprint.png), [precision](docs/rdd/rdd_tier3_blueprint.png).

</details>

## Reinforced blocks and industrial doors

For a shelter that holds, or a laboratory to build. Everything here is crafted (the recipes come up in the recipe book as you get the materials) and nothing of it is placed in the levels.

**The creatures can't break through, but don't think a box will save you.**

<details>
<summary><b>The doors, the blocks, and everything round them</b></summary>

#### The doors

Sliding doors as big as four by four, that shut with a slam you'll feel. Twenty-two in all:

| Style | Sizes (wide × high) | What it is |
|---|---|---|
| **Facility** | 1×2, 2×2, 3×3 | Light and quiet, on rubber |
| **Bolted industrial** | 1×2, 2×2, 3×2, 3×3, 4×3, 4×4 | Ribbed plate and bolts, worn |
| **Chevron** | 1×2, 2×2, 3×3, 4×3 | Two halves that meet in a zigzag |
| **Bulkhead** | 2×2, 3×3, 4×3, 4×4 | Red, and moved by hydraulics |
| **Blast** | 1×2, 2×2, 3×3 | Black, filled with concrete, clamped |
| **Vault** | 3×3, 4×4 | Round: the wheel spins, the bolts draw in, and it rolls aside |

- **Opening one:** by hand, with a **door panel** on the wall, with redstone, or with a **keypad**. Hold a door to see where it will fit; it needs clear space only where it stands, since it slides into the wall. It stops for anybody in the way.
- **Locking one:** sneak and use its panel, or use a keycard.
- **Keypads:** the first code you set is the door's. Three wrong tries lock it for thirty seconds. Only its owner can change the code or take it down. The server never tells anybody what the code is.
- **Words on them:** sneak and use a door with an empty hand to write on it, or to have a tall one open upwards.
- **Another style:** a door and a dye in a smithing table (black, red, brown or gray; a steel ingot for bolted). Bigger ones are built up from smaller ones.
- They stand up to any explosion, to the Wither and to the dragon. A diamond pickaxe takes one down, slowly.

#### The blocks

- **Reinforced:** glass, wired glass, frosted and tinted glass; bricks, stone bricks, deepslate bricks and cinder block; concrete in sixteen colours (powder first, then water); steel plate, riveted steel, diamond plate, caution stripes, and all of them rusted; beams, grating, bars; a door and a trapdoor; planks. Nothing in the mod breaks them, and nor do explosions, pistons, Endermen, the Wither or the dragon.
- **Anomalous-proof:** armoured glass, observation windows, the steel bulkhead, the scrap alloy block, every industrial door, and obsidian. The same, and more: in a room closed in on every side by these, **nothing can appear** either. One open door or one ordinary block, and it isn't closed.
- **Padded walls** halve how far a noise carries, and **lead-lined panels** let none through at all, to whatever's listening. **Cinder blocks** and **sandbags** are for looks, and for hiding behind.

Hunger, thirst and your own head get in anywhere.

#### Everything round the doors

| | |
|---|---|
| **Linking tool** | Joins panels, keypads, readers, lights, cameras and the rest to a door or to each other |
| **Airlock** | Two doors linked to one light: only ever one of them open |
| **Lockdown control** | Lift the cover and press: every linked door slams and locks, the klaxon goes, the beacons turn |
| **Keycards** | Five levels, written in a card programmer. A reader can ask for a card, or for a card and a code |
| **Emergency lights** | Beacons, strips, bulkhead lights and exit signs that stay on through a blackout, off a **battery cabinet** |
| **Cameras and monitors** | Pictures of what's really there, live. Monitors join into walls of up to six by four |
| **Intercoms** | What's said near one is heard at the other. If Simple Voice Chat is installed, so is your voice |
| **Roller shutters, pressure hatches** | Shutters any width; a hatch with a wheel to spin |
| **Ventilation ducts and grates** | Ducts you can crawl in. A crowbar takes the screws out of a grate. It's heard |
| **Stencil signs** | Four colours, your own words |
| **Big frames** | Build a frame of steel bulkhead up to 16 × 12 round a **frame controller**, feed it steel plate, and it's a door: sideways, up, or in two stages, with a small door in it |
| **Wear** | Dents, claw marks and scorching on steel. It's no weaker for it. A steel ingot mends it |

#### The containment cell

A sealed room of bulkhead with an observation window, a locked door, a light, a battery cabinet, a camera and a **cell controller** holds nearly anything you can get into it. The controller says what's missing and keeps a log. The **cell kit** shows where it all goes and builds it from what you're carrying. With something inside, give a research computer nearby (within 32 blocks) a sheet of paper and wait by it for a report on what you've got. There are a few it won't hold.

**Settings:** `config/backrooms_doors.json`, `config/backrooms_reinforced.json`, `config/backrooms_facility.json`. The sounds are all worked out by the mod's own tools, from the size, thickness and works of each door; [docs/audio/doors_sources.md](docs/audio/doors_sources.md) has the numbers.

</details>

## Cassettes and papers

Blank cassettes, old tapes with songs on them, a Walkman, a boombox, a building-wide PA that will play your tape, and a great many papers to read.

<details>
<summary><b>Cassettes: finding, burning and playing them</b></summary>

#### Cassettes

**Blank Cassettes** (dark plastic, two reels, an empty label) are crafted (2 from black dye, an iron nugget, string and dried
kelp) or found: about **one container in 25** in the backrooms (supply boxes, rusted chests, Momo's den, the Parking Lot's
crates and lockers, Motion's cupboards, the obelisks' reliquaries, camp stashes, lost property) has a
cassette in it, and **one found cassette in 8** isn't blank: it's an old tape with a song on it. They're the PA's songs, played back
through heavy static and the odd dropout. (A few songs are only ever found on tape, very rarely: see Rare tapes.)

**Burning a tape.** Put a cassette in a research computer's drive (use it on the computer tower; sneak and use with an empty hand
to take it out) and open **CASSETTE BURNER**. It shows the drive (no cassette, blank, or recorded and what's on it), a **Source**
box and an optional **Title**, the **cassettes folder**'s files (click one), a **BURN** button with a progress bar, the burn's
status and **EJECT**. A source can be:
- **an audio file**: put `.ogg`, `.mp3` or `.wav` files (up to 12 MB) in the **`backrooms_cassettes`** folder in your game folder
  (a server's own folder, in multiplayer). This is burned for real and plays back. A file named "Artist - Title" is labelled that
  way.
- **a Spotify, YouTube or Apple Music link**: kept as the tape's label and source. **Nothing is downloaded or converted from
  those services** (their content is protected); the title is looked up through the service's public oEmbed page where there is
  one (Spotify, YouTube), or read from the link (Apple Music), or typed in; and the tape plays back as hiss.

A burned tape keeps, for good: its own ID, its source, its title and artist, how long it runs, its size and when it was burned.
**CASSETTE INFO** shows all that for the tape in the drive. Burning over a recorded tape **asks first**.

**The Walkman.** Hold a cassette in your other hand and use the Walkman to load it; use it to play or stop; sneak and use it to
take the tape out. You hear it in your headphones with a cassette's character (a little hiss and flutter, the top end rolled
off, the odd crackle); nobody else does. Crafted from iron, a stone button, redstone and copper.

**The boombox.** A chunky silver-and-black box with two speaker cones, a tape deck, a tuning dial and a handle: load, play and
eject it like a Walkman, but **everyone within 24 blocks** hears it, from you, as you carry it about (in both hands, in front of
you). Crafted from iron bars, iron, note blocks and redstone.

**The PA's tape input.** About **one Level 0 section in four** has a **PA Tape Input** panel on a wall at chest height (grey
steel, a smoked flap over the deck, a level meter, an ON AIR lamp). Put a tape in it and it **takes over the PA**: every
speaker within about **100 blocks** plays your tape instead of the broadcast, through the old wiring: squeezed thin, clipped,
and full of static, louder near a speaker like the broadcast. It plays until it runs out or you take it out (use it with an
empty hand).

**How it's heard.** Every tape plays through the game's own sound system (the **Music Discs** slider). In multiplayer, the
server sends each audio file to the players who hear it, once; they keep it (in `backrooms_cassette_cache`). Anyone who comes in
partway through hears it from where it is.

#### Rare tapes

Four songs are only ever found on tapes, and only very rarely: one container in a thousand has one of them,
*Christian Dior Denim Flow* (Kanye West feat. Kid Cudi, Pusha T, John Legend, Lloyd Banks & Ryan Leslie), *LIKE THAT (Remix)* (Ye),
*Armed & Dangerous* (King Von) or *Too Hood* (Gucci Mane feat. Ciara), worn and faintly hissing like every found tape. Each has
a shell and label of its own (denim blue; black and red; camouflage and orange; dark green and gold).
Play *Too Hood* over Level 0's PA (in an intercom input panel) and, one time in three, Momo comes to listen. She stands
in plain sight, at least five blocks away, does nothing to anyone, and nods her head to the beat while the lights pulse
with it. When the song ends, or the tape comes out, she's gone.

</details>

<details>
<summary><b>Papers and the stories in them (spoilers)</b></summary>

Papers turn up in containers (one in nine), each about the place it's found in. The first hundred and twenty: the Department of
Spatial Research's reports from Level 0, the Fisher Mill, the Potholes, the Parking Lot, the poolrooms, Motion and
elsewhere, and the journals and letters of people lost there, which don't always agree with them. About Momo, nobody
agrees on anything. Right-click one to read it.

**Stories.** Eight of them come in parts, found one at a time on the levels where they happened: *Ruth's Diary* (one
wanderer, level by level), *Night Shift, Station 4* (a technician watching the cameras), *The Cartographer* (someone
trying to map it all), *Letters to Theo* (a mother looking for her son), *The Lifeguard's Log*, *Field Recordings*
(tapes of the crying), the *Project Threshold Files* (the Department, from its founding to its fall) and *The Momo
Inquiry* (four interviews, four answers). The rest fill in the Department's hidden history, Momo's story and every
level's. The papers you've read are remembered (through death too); reading a story's part tells you which part it is,
and `/backrooms papers` shows how many you've read, how far through each story you are, and what's left on each level.

You'll find papers you haven't read before any you have, as long as there are some left for where you are. The ones from
the poolrooms have been in the water: tide marks and run ink, but you can still read them.

**Beta 1.2** added 300 more: 75 in the Studio, 75 in the poolrooms, 50 on the Office Floors, 50 in Liminal Home and the rest further down. Five of the new stories come in parts: *The Assistant* (somebody looking for reel nine), *The Leak* (a pool
repairer following the water down), *Temp Work* (two weeks, light admin), *House Sitting* (it's only for the weekend) and
*Notes on the Stairs* (two people leaving each other notes, one floor apart).

**Beta 1.3** added 301 more, for every place that was rebuilt: 31 in the Fisher Mill, 30 in the Dreamworld, 30 about Level 0's new open floors and
stockrooms, 26 in Motion, 25 in the Parking Lot, 21 about the Reality Displacement Device (found in Level 0), and the rest further off.
New stories in parts: *Night Turn* (the mill's night shift), *All the Way Up* (four floors, then eleven more), *The Milk Round*, *All Stations* (a very
small train), *Eleven Bays* (a pillar that won't come any nearer), *The Open Part*, *Unit 9 Stock Card* and *The Shed Machine*.

</details>

## Achievements

The mod has its own tab in the game's advancements screen, **The Backrooms**, which starts with noclipping into Level 0. There are 147 to earn: a branch for each level you can get to, for what hunts you, for the papers and tapes, for Momo, and for simply staying alive down there. Fifteen of them are challenges, and some you'll have to find: 41 stay out of sight until you've earned them, and in chat only their names are given.

They're earned in survival, and there's no reward for them but having done it. Each one comes up on a folded sheet of paper that opens out in the corner of the screen. If you'd rather have the game's own box, set `paperToast` to `false` in `config/backrooms_achievements.json`; `chatAnnounce` there (the server's) keeps them out of chat.

<details>
<summary><b>Every achievement you can see (spoilers)</b></summary>

The ones that aren't hidden, by branch. The hidden ones aren't here: some you'll have to find.

<!-- achievements: made by tools/make_achievements.py -->

**Level 0**

- **Almond Water**: Drink Almond Water. It's the only thing down here that's good for you.
- **On Empty**: Go a minute with nothing left to drink, and then find something.
- **Best Before**: Take something off a Level 0 shelf.
- **Gone Off**: Eat food that has gone off. It said so on the tin.
- **Stockroom**: Find one of the big stockrooms. Somebody keeps it stocked.
- **Every Size**: Open a supply box of every size there is.
- **Camp Out**: Make a camp and spend a night in it.
- **Closing Time**: Be in the shop at The End Is Near when its countdown reaches zero.
- **64-Bit**: Reach the staircase.
- **One Step at a Time**: Climb 1,000 steps. On foot.
- **Twenty-One**: Go round the staircase twenty-one times.
- **Leap of Faith** *(challenge)*: After twenty-one times round, jump down the middle, and wake up.
- **Humming**: Listen to the lights for ten minutes.
- **Mono-Yellow**: Walk 1,000 blocks in Level 0. It's still yellow.
- **Lost Count** *(challenge)*: Walk 10,000 blocks of Level 0 in one go. You haven't been here before. You might have.
- **Still Here**: Last a whole day in the backrooms, going by a clock that isn't.
- **Lights Out**: Turn the lights off yourself, and stay there for a minute.
- **Upstairs**: Reach an upper floor. It's the same up here.
- **Top of the Stairs**: Reach the highest upper floor, and find out what's above it. Nothing is.
- **Battery Life**: Run a flashlight until it's dead. You were still using it.
- **Read the Room**: Read 25 papers. Somebody was here.
- **Bookworm**: Read 100 papers. A lot of people were here.
- **Archivist** *(challenge)*: Read every paper there is. (/backrooms papers keeps count.)
- **Union Member**: Read a union notice.
- **Tape Deck**: Find a very rare tape.
- **Mixtape** *(challenge)*: Find every very rare tape.
- **Tourist** *(challenge)*: Visit every level there is.
- **Untouchable** *(challenge)*: Get out of the backrooms without having died in them once.
- **Speedrun** *(challenge)*: Get out within half an hour of coming in.
- **Back Again**: Come back, after all that.

**The Office Floors, Liminal Home and Level Fun**

- **Office Hours**: Find the Office Floors. Everyone has just left, or is about to arrive.
- **Home Sweet Home**: Go through the glowing door.
- **Too Many Stairs**: Climb twenty flights in a house.
- **Front Door** *(challenge)*: Leave by the front door, like anyone would.
- **= )**: Come to the party =)
- **You're Invited**: Hand over an invitation with your own name on it.
- **Party Pooper**: Trade with the Partypooper.
- **Ball Pit**: Dive to the bottom of a ball pit. It has one.
- **Party's Over** *(challenge)*: Still be standing when the music stops.

**Under Level 0**

- **Chlorine**: Reach the poolrooms. Nobody's swimming.
- **Deep End**: Reach the lowest floor of the poolrooms.
- **Slide**: Go down a slide. There isn't a queue.
- **Archive On Waters** *(challenge)*: And that was the last page, and the water closed over it, and it was read.
- **Off Air**: Find the Studio. They're still set up to record.

**The Parking Lot and Pipe Dreams**

- **Park Anywhere**: Reach the Parking Lot. There's plenty of room.
- **Floor A**: Reach the Parking Lot's top floor. There's no roof to come out on.
- **Pick One and Keep Looking**: Cross 200 blocks of the Halls without losing sight of a landmark.
- **Behind You**: Find a crate that wasn't there a moment ago.
- **Look Before You Reach**: Look into a crate before putting your hand in it, and be glad.
- **Push Bar**: Enter the Corridors. The door says push.
- **Safe Room**: Stay a night's length in the Corridors. Nothing came. That's what's bothering you.
- **Follow the Cloth**: Follow the cloths tied to the pillars to where the people are.
- **Escort**: Be walked in by a patrol. They don't ask where you've been.
- **Fair Trade**: Trade at a settlement.
- **Patched Up**: Have the medics see to you.
- **Odd Jobs**: Do a job for a settlement.
- **Bunk Mate**: Sleep in a settlement's bunk. It's still warm.
- **All Three** *(challenge)*: Find every settlement in the Parking Lot.
- **Under Construction**: Enter the Ouroboros Sector. It was finished once.
- **Overtime**: Spend five minutes in the Ouroboros Sector without a worker laying a hand on you.
- **Scrap Collector**: Strip a dead car of all it has.
- **Honk Honk**: Let a dead car call a Smiler away from you.
- **Arts and Crafts**: Craft the Alloy Pipe.
- **Pry Bar**: Open a maintenance locker with a crowbar.
- **Heatstroke**: Live through a heat spike.
- **Bad Idea**: Drink from a puddle in a car park.
- **Hydrolitis**: Get Hydrolitis. It was the puddle.
- **Pipe Dreams**: Follow the pipes out of the Parking Lot.
- **As Far As They Go**: Reach the deepest part of Pipe Dreams. The pipes go on.
- **Not In The Dark**: Put a flashlight on a Smiler until there's only dark there.
- **It Watched First**: Have a Smiler come for you, and get away.
- **Glow Up**: Snap a glow stick in a blackout.

**The Fisher Mill**

- **Grist**: Reach the Fisher Mill.
- **Est. 1911**: Read the brass plate by the mill's main stair.
- **No Way Back**: Walk into the mill through a hole torn in Level 0's wall. It isn't there from this side.
- **Spark**: Get the mill's old generator going.
- **Power to the People**: Have every milling floor running at once.
- **Hands Off**: Be hurt by a running machine. There was a sign.
- **Going Up?**: Ride the man-lift. It doesn't stop for you.
- **Foreman**: Speak into the control room's microphone. All fifteen floors heard you.
- **Up the Tower**: Climb the mill's stairs from the first floor to the tenth without giving up.
- **Fifteen Floors**: Reach the mill's top floor.
- **Down the Chute**: Go the way the sacks go.
- **Weigh In**: Stand on the truck scale. You're lighter than a truck.
- **The Den**: Find where Momo lives.
- **Climbing Out**: Watch the Lifeform climb out of the blob.

**The Potholes**

- **Uneven Ground**: Reach the Potholes. Watch where you put your feet.
- **Dust Bowl**: Be out in the dust storm, and be there when it has gone.

**Motion and the Dreamworld**

- **Motion Picture**: Reach Motion.
- **Glass Mountain**: Reach the castle.
- **Long Live the King**: Win the Animated King's game.
- **You Were Warned**: Be hit by a Robo-Man. It did say.
- **Moth to a Flame**: Be bitten by a Deathmoth, and outlast it.
- **Sweet Dreams**: Reach the Dreamworld.
- **Dream Tourist** *(challenge)*: Find every one of the Dreamworld's rare places.

**What hunts you**

- **Being Watched**: See Momo for the first time. It wasn't hers.
- **Stare Down**: Look at her until she leaves.
- **Close Call**: Be hunted by Momo, and still be here when she stops.
- **Five Times Lucky** *(challenge)*: Survive five of her hunts in one visit to the backrooms.
- **It Heard You**: Be hunted by the Bacteria, and lose it.
- **Scene Stealer**: Be killed by something that wanted you to see it.
- **Collect Them All** *(challenge)*: Be killed by everything that wants you to see it.

**Staying alive**

- **Losing It**: Let your sanity drop below 25.
- **Hold It Together**: Come back from under 10 sanity to 75, in one life.
- **Out of Breath**: Run until you can't.

<!-- /achievements -->

</details>

## The admin panel

**Backrooms Control** is a control room for whoever runs a world: a map of every level, everybody in it, everything the mod can do, and every setting it has. Press **F8** (it can be changed under Controls) or use `/backrooms admin`. Everybody else sees nothing of it.

<details>
<summary><b>What's on each tab, and who may use it</b></summary>

| Tab | What's there |
|---|---|
| **Overview** | Who's on and where, how the server's doing, how the levels join up, what's been happening, and what the mod has warned of |
| **Map** | Every level from above, floor by floor, and from the side. Level 0's map is worked out from the world's own plan, so it shows places nobody has been to yet. Drag to move, scroll to zoom, click to look closer. Switches show the real blocks, only what's been explored, or where the world isn't as it was planned |
| **Players** | Health, sanity, water and the rest; what they carry; what they've done and read; how Momo feels about them. Go to them, bring them, heal, freeze or send them somewhere |
| **Creatures** | Every kind, with a switch for whether it may come. Put one down, take them away, set one on somebody, or step through its jumpscare |
| **Events** | Start a blackout, a storm or anything else a level does by itself. The time of day, building ahead, and how likely the rare places are |
| **Items** | Everything the mod has, every paper to read, every tape, and kits |
| **Sounds** | Every sound, played to you, to somebody else or in a place, plain or as if through a wall |
| **Settings** | Every setting of every file, each with what it does, and presets: Normal, Calm, Nightmare, Recording, and your own |
| **Log** | What admins did, most of it with an Undo, and the mod's warnings |

- **Who may use it:** operators. Level 1 may look (without being told any secrets), level 2 may help players, level 3 may do everything. `config/backrooms_panel.json` changes that, how long the log is kept (30 days) and how much may be asked for at once. The server checks every request; the world's seed is never sent to anybody.
- **From a console or a command block:** `/backrooms admin <what> key=value`, for example `/backrooms admin player.heal id=Steve` or `/backrooms admin setting.set file=Fun path=camp value=10`. All of it is listed in `docs/admin_panel/api.md`, which comes with the release.
- **Good to know:** a kind of creature that's switched off can't be summoned either. Only Level 0's main floor and the Parking Lot can check and mend their walls. An undo puts back what an action changed, not what happened because of it.

</details>

## Commands

Anyone can use:

| Command | What it does |
|---|---|
| `/backroomshelp [commands\|levels\|creatures\|survival\|items]` | The commands, and advice on the levels, the creatures, staying sane and the items, with a random hint |
| `/backrooms where` | Which level you're in (and in Level 0, the section and its theme) |
| `/backrooms papers` | The papers you've read: how many, how far through each story, and what's left on each level |

**Finding things:** `/backrooms locate <level> <place>` knows every kind of room, area, floor and landmark of most levels: the poolrooms, the Office Floors, Liminal Home and the Studio, and the Parking Lot's sectors, settlements, Corridors, lifts, cloths and crates. `/backrooms locate levels` finds the ways into every level.

<details>
<summary><b>Commands for operators (spoilers)</b></summary>

Operators only:

| Command | What it does |
|---|---|
| `/backrooms` | Noclip: drops you into a random part of Level 0 (built first if need be) |
| `/backrooms exit` | Back to where you came into the backrooms from |
| `/backrooms go <level> [place]` | Straight to a level (`level0`, `poolrooms`, `deep_pools`, `parking_lot`, `fisher_mill`, `potholes`, `motion`, `dreamworld`, `liminal_home` ...), or to a place, room or stair inside it, such as `poolrooms walkway` |
| `/backrooms locate [any\|crawl_hole\|sewer_grate\|manhole\|door\|generator]` | The nearest level teleporter block |
| `/backrooms locate <level> [place]` | The nearest way into a level, or the nearest of a place inside it, such as `level0 attic` |
| `/backrooms hint` | A random hint |
| `/backrooms sanity` / `/backrooms sanity set <0-100> [players]` | Your sanity / set it |
| `/backroomskit` | 10 crackers and 10 Almond Water |
| `/backrooms kit` | Almond Water, crackers, Wall Chalk, Ward Candles, Sodium Embers, Stillwater Vials, a Hollow Feather and a Humming Stone |
| `/backrooms generators` | One of every generator block, and a Door to Motion |
| `/backrooms studio_song` | Starts (or stops) the song on the Studio's speakers |
| `/backrooms storm` | Starts (or stops) a dust storm in the Potholes |
| `/backrooms loosen` | Makes the outlet you're looking at a loose one |
| `/backrooms level0 reset confirm` | Wipes only Level 0 (everyone in it is sent out first); it is rebuilt fresh as people go back in |
| `/backrooms level0 style [rooms\|open\|hybrid]` | What this world's Level 0 is built like from now on. What's built already stays |
| `/backrooms level0 validate [radius]` | Looks for holes in the sections round you |
| `/backrooms level0 defaults` | Puts `config/backrooms_level0.json` back to the default weights |
| `/backrooms poolfog thick` / `chlorine` / `stop` | Starts one of the poolrooms' fogs on the floor you are on, or ends it |
| `/backrooms audio test <place>` / `audio stop` | Plays every sound of one place near you, one after another, and says each one's name in chat |
| `/backrooms audio room` | Builds a hall in the air over you with the smallest and biggest door of each style, to hear them in |
| `/doors keypad reset` | Makes the keypad you're looking at forget its code |
| `/backrooms reset confirm` | Wipes every backrooms level clean (everyone in them is sent home first); they're rebuilt fresh as people go back in |
| `/momo ...` | Spawn, reset or reload Momo (see her config); `debug`, `debug sounds`, `trigger rare\|small <name>`, `forget`, `relation`, `gift` |
| `/momo text`, `/momo phone` | [Her phone](#her-phone) |
| `/partygoer spawn <kind>`, `party`, `debug` | Level Fun's hosts |
| `/backrooms tapes list` / `reload` | The music you've put in the Studio's folder |
| `/backrooms admin` | [The admin panel](#the-admin-panel) |
| `/stilllife ...` | [Still Lifes](#still-lifes): `spawn`, `preview`, `sheet`, `list`, `reload` |
| `/bacteria spawn [hunt]`, `debug [on\|off]`, `nest [clear]` | Spawn one of the Bacteria; show what each one is thinking; record or forget a nest |

</details>

## Config files

<details>
<summary><b>Every config file, and what's in it</b></summary>

| File | What's in it |
|---|---|
| `config/backrooms-momo.json` | Momo: spawning, stats, encounter progression (`/momo reload`) |
| `config/backrooms-bacteria.json` | The Bacteria: base stats, hearing, spawning, timings, behaviours, mould, nests, voice |
| `config/backrooms_still_life.json` | Still Lifes: how often they come, their kinds, how far from human they are, damage, impostors, clothes |
| `config/backrooms_level0.json` | Level 0: the weights of each kind of space, zone sizes, how rare the rare places are, and the shop's opening hours |
| `config/backrooms_offices.json` | The Office Floors: the ways up, rare places, how dark and damaged each floor is, lifts, phones, water coolers |
| `config/backrooms_level_fun.json` | Level Fun: how often each kind of room comes up, exits, camps, smoke, how many are about, Rave Fuel, how you get in |
| `config/backrooms_liminal_home.json` | Liminal Home: its doors, how often each kind of room comes up, floors up and down, how dark it gets, fridges, fans, what rings |
| `config/backrooms_level_64bit.json` | Level 9223372036854775807: how often there's a way in, the lifts, cold and heat, gusts, mist, lightning, how often steps move, and what's been left on them |
| `config/backrooms_poolrooms.json` | The poolrooms: how many floors, how common atriums and each kind of place are, how the mazes are made, how much is left lying about, the manhole, the old or new layout |
| `config/backrooms_doors.json` | The industrial doors: how fast and how loud each size is, whether they hurt, how hard they are to mine, panels, keypads |
| `config/backrooms_reinforced.json` | The reinforced blocks: mining speed, and whether nothing appears in a sealed room |
| `config/backrooms_facility.json` | Airlocks, alarms, keycards, cameras, shutters, ducts, batteries, big frames, wear, containment cells |
| `config/backrooms_achievements.json` | Achievements: the unfolding sheet of paper (yours) and whether they're told in chat (the server's) |
| `config/backrooms_gate.json` | The Reality Displacement Device: bursts (and whether they break blocks), what comes out and how often, research, holes that go astray |
| `config/backrooms_rdd.json` | What's left of the first device: its generators, and research computer time |
| `config/backrooms_site_audio.json` | The Ouroboros Sector's construction-site sound: volume, how busy, range, muffling, voices, workers |
| `config/backrooms-momo-mind.json` | Momo's mind: what happens to you, and how often |
| `config/backrooms_momo_custom.json` | Extra lines of your own for her texts |
| `config/backrooms_pipe_dreams.json` | Pipe Dreams: how often things burst, go dark or come for you |
| `config/backrooms_studio.json` | The Studio: how common each room is, dead ends, tapes (and how many are yours), the tape look |
| `config/backrooms_level1.json` | The Parking Lot: crates, flickers, distances that lie, the Garden, how many lifts there are, how common each sector is |
| `config/backrooms_dreamworld.json` | The Dreamworld: its numbers, and the gaps between its songs |
| `config/backrooms_vitals.json` | Thirst and stamina |
| `config/backrooms_lights.json` | The light of what you carry: how it's drawn, how bright, how long a battery takes to fade |
| `config/backrooms_jumpscares.json` | [Jumpscares](#jumpscares): yours, not the server's |
| `config/backrooms_panel.json` | The admin panel: who may use it, how long the log is kept |
| `config/backrooms_kits.json`, `config/backrooms_presets.json` | The kits and presets made in the admin panel |

</details>

Each is written with its defaults the first time the game starts.

## Blocks

All the building blocks are handled the same way as bedrock (the generator itself is
an ordinary block you can pick back up with a pickaxe):

<details>
<summary><b>What they stand up to</b></summary>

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

</details>

## Ambience

* **Level 0:** the hum of old lamps, near and far, swelling and sinking against each
  other; now and then something a long way off, or something shifting above the ceiling.
  The carpet is damp underfoot. Water coolers, televisions, radiators and the odd
  washing machine can be heard when you come near one, and failing lights stutter.
* **Poolrooms:** a deep, heavy, near-silent wash with cavernous reverb, water
  lapping against tile and slow ethereal drones, plus drips and sloshes echoing far off.
* **The Fisher Mill, and Momo's den,** the Parking Lot, Motion and the Potholes: each has its own; see their sections.

Ambience fades between levels as you walk. All sounds are synthesised by
`tools/make_ambience.py`, `tools/make_mill_audio.py`, `tools/make_momo_voice_sounds.py` and `tools/make_bacteria.py`.

## The secret levels

There are places the rest of this page only hints at, and people in them. Finding them is most of the fun. This box names every one of them, says where they are and tells you how they work.

<details>
<summary><b>⚠️ The secret levels, and who's in them (the biggest spoilers of all)</b></summary>

### Ways between them

| From | To | Way |
|---|---|---|
| The Potholes | The Collective | A rare concrete stair-shaft standing on the asphalt |
| The overworld | The Collective | Only by accident: a cheap device's rift sometimes misfires there |
| The Collective | Level 0 | The stairwells that climb to a steel door |
| The Dreamworld | The Lattice | The black block, if you can find it |
| The Lattice | The Clock Dimension | A block in Oosna's lair |

### The Collective

An endless, abandoned brutalist megastructure: board-marked concrete, poured in place, by no one. The survey crews of the same
research that built the Reality Displacement Device found it first, and never found its edge; their notes are pinned to its walls
and left at their camp. Mostly it's enclosed; some of it opens onto a grey fog with towers standing in it that you can never
reach.

**Rebuilt from nothing in Beta 1.3**: a new building, new areas and new sounds. Areas are 256 blocks across,
each one kind of place, never the same as the one beside it. Wide main streets run from each area to the next through one tall gate
on every shared edge, with smaller doors along the way.

| Area | What it's like |
|---|---|
| Bulb corridors | Long low concrete, bulbs on a wire, steel doors (most onto blank concrete), now and then a small door into a room far too big for it |
| Dark service passages | Narrow, near-dark, debris underfoot |
| Institutional wing | Tiled floors, beige plaster, tube lights (some failing), crowd barriers, a lone potted tree |
| Wards | Wide yellow corridors, peeling plaster, chequered tiles, windows of light down one side |
| Pillar hall | Enormous; square pillars into the haze, slots of daylight in the roof, galleries that look down into it |
| Cistern | Giant round columns in shallow water, down at the tunnels' level |
| The void | No floor: railed bridges, at two heights, between towers that come up out of grey fog |
| Plaza | Corridors below, long stairs up to open paving under a grey sky |
| Copied rooms | Bedrooms, offices, waiting rooms, kitchens and nurseries, cast whole in concrete. Very rarely one is in colour. Now and then something in one isn't right |
| Housing blocks | Courts of flats, five galleries high, open to the sky. Some of the flats can be gone into |
| Machine halls | Steel halls of turbines, vats and presses. Nothing in them is running |
| Archive and auditorium | Shelves up into the dark with ladders and walkways, and rows of seats facing a stage |

**Three layers, joined up.** Tunnels at the bottom, the main level in the middle, plazas on top, with stairs between them; and about one area
in four has a **well** you can see (and walk) through all three from.

**It builds itself.** About once an hour, somewhere nearby where nobody's looking, it changes: a new way through, a way walled up, a new room.
Never while you watch, never so that you're shut in, and it leaves alone anything a player has built or broken.

**Landmarks**, rare: the **hall of doors**, the **cylinder plaza** (drums on stalks round a sunken circle of steps down to a grate, with
something under it), the **endless pillar hall** (four areas of it), the **surveyors' camp** (cots, lamps, a map board, a stash of their notes), and
**the staircase that turns back into itself**.

Every area's **code** (a letter and a number) is stencilled by its ways in. **Survey notes** on the walls tell what the crews found; take them to
read them, all of them: between them they know something the walls don't say. The surveyors' **chalk** helps: arrows lead to a way out, a cross means a dead end. Being there drains **sanity** slowly (faster
in the dark). About a third of areas are **unsafe**: lights that fail, wet tunnels, and pits in the main streets with a barrier either side of
them and rungs to climb out by. What you hear depends on where you are.

**In:** a scrap or steel RDD's hole gone astray (anywhere at all), or a rare **stair-shaft** standing on the
Potholes' asphalt (use it). **Out:** the **stairwells that climb to a steel door**; through it is Level 0. About half of the areas that can have one do. (There's another
way out. It's a long climb.)
`/backrooms go collective` (operators) for a look.

Framed photographs of Momo hang on the walls of the Collective's tunnels (in
about one stretch of tunnel in five, and one in twelve of the main level's corridors; one picture in two hundred is the one with her tongue out): strike one and someone cries, and she will come. And every five to fifteen minutes, someone is crying somewhere far off, behind the walls: one of seven recordings
(new in Beta 1.3), muffled by distance, echoing down long corridors and a little
corrupted, like a bad tape. It's never the same one twice running, it always comes from somewhere you can't see, and now and
then it's faintly in two places at once.

**The Wallflower** lives here, and you're unlikely to have noticed it. It moves smoothly, and has sounds of its own. (The level is `backrooms:collective`.)

**What you hear:** the mains in a corridor's walls, a great hall breathing, tubes, water standing in the tunnels, wind over the plazas, and
something turning slowly under the machine halls; drips, distant clangs and booms, concrete taking weight, and somebody at work a long way off.

Its stashes can have a cassette in them, like any other container. A scrap or steel RDD's hole that goes astray (1 in 20 for scrap, 1 in 100 for steel) opens here, anywhere, and there's no way back through it.

### Beneath Level 0

**Water Damage (Level 0.11).** At the very bottom, under the Basement, are rooms that are slowly flooding. The deeper you walk, the worse it gets: stage 1 is a damp terracotta floor and stained yellow walls, stage 2 peeling paper and mould, stage 3 sagging ceilings, wardrobes and armchairs standing in the wet, stage 4 a sump under ankle-deep water. Big painted arrows on the walls usually point the way back up; a few are wrong, and some are crossed out in red. Sanity drains faster the further in you are.

**The layers.** The rooms are stacked in one dimension: the Office Floors at the top, then Level 0, then the Abandoned Studio, then the Basement, then Water Damage. Spiral stairwells of about 200 steps join them, so a long walk down is a walk you can retrace, and pits and rotten floors drop you through. About three Level 0 sections in four have a stairwell down. There is also a one-way iron door in some Basement walls (it opens into the Studio and then seals), fake stairs that end at a blank wall, and wet lowest steps with painted arrows on the way up out of Water Damage.

**The Basement (under the Studio, in the Level 0 dimension).** A cold, endless run of low rooms under everything, made in 24-block districts: plain concrete rooms (about 30 in 100), panelled rooms with dark wood and brass (25), the Vaults, brick-lined rooms with numbered piers (20), and unfinished stretches of bare concrete (25). The lamps are pull-chain lamps: dark until you pull the chain, and one in about 70 ceiling cells has one. Somewhere in the floor, about half the sections have a 3 by 3 patch of rotten boards; step on it and you fall into Water Damage. Two spiral stairwells also go down to it. Its supply boxes hold eight papers of their own, and its stairwells climb up to the Studio. The shares are in `config/backrooms_basement.json`. Along the walls there are workshops (a bench, a grindstone and an anvil in a row) and storage closets (barrels round a supply box), up to three of each to a section. Narrow service passages with pipes overhead cut through the thickest walls, the Vault piers carry numbers that count along a row but sometimes skip, repeat or go out of order, and very rarely, far down a long straight hall, a figure stands still and is gone when you walk towards it. Water Damage drips from its ceilings, wading in its deep water for a while gives Hydrolitis, and now and then there is a sodden bedroom. Momo can come here, and to Water Damage. Nothing is built below Water Damage.

**The Exit.** About one Level 0 section in 300 has the real one: an ordinary grey door with a push bar, a thin line of daylight round its edge and a green EXIT sign over it. About one section in 30 has a fake that looks exactly the same. Opening a door swings it into a glowing white doorway; walking in does the rest. The real one puts you in the overworld at twelve times the door's position (so a door at 100, 100 puts you at 1200, 1200), on the surface, with your sanity, stamina and thirst filled and "You got out." on the screen. A fake always does the same thing for the same door: a closet (the door behind you takes you back), a long walk to somewhere else in Level 0, or a wall.

Water Damage goes on for ever too. There's rubble, rotten carpet that gives way, a drowned intercom, floodwater you can bottle, and arrows that turn round behind you, and the furniture gets stranger the wetter it is. Sections of Level 0 you already have gain a stairwell down as you walk near.

The Basement has 33 papers in all (eight of its own, and 25 more) and Water Damage 35 (ten and 25), some of them in a story, *The Leak*. The ones from Water Damage have been in the water.

**The Hollow Suburb.** Rarely, a plain door at the end of a studio's back corridor opens onto a mezzanine with a wooden balustrade and green carpet. Below, in a dark hall far too big to be underground (ceiling 44 blocks, held up by black pillars), is a small suburb: cream houses with dark roofs, picket fences, lawns, one streetlight glowing. The houses can be entered; they are furnished and dusty and empty. `/backrooms go hollow_suburb`.

**The Red Street.** The rarest door of all opens onto a street at night, lit deep red by no light you can see: a double yellow line, pavements, picket fences, wooden houses, a hydrant, mailboxes, glowing red trees, a ceiling of stars. The road runs to a tunnel through a huge wall, so dark you cannot see through it. Walk through and you come out at the start of the same street, a little different each time: more streetlights out, other windows lit, a figure standing in one, gates open. Going through the tunnel never gets you out. The way out is the one house whose door is open (a different house each loop); its back door is a stage door up to Level 0. The door you came in by always works too. Sanity drains fast here. `/backrooms go red_street`.

Operators can also find these places with `/backrooms locate`, by typing their names in full.

### The Lattice, Oosna and the clock guys

Past the levels above there is a bright, silent white void with no ground: **the Lattice**. Beams of every size in black, white
and gray go on for ever into a white haze, with hard shadows across them: snapped ones with their pieces still hanging there,
tilted ones, frames inside frames, panels of slats, long hollow shafts, and stairs from one floor of it to the next. You walk on
the beams; fall off the bottom and you land back near the top. Now and then a torn-off corner of some other place is lodged
in it. Finding the way in is part of it, and once you are inside, a survival player cannot simply leave.

**Oosna** lives far out in the Lattice, in a lair the size of a small castle: a dark knot of beams with a hole in its roof, and
room after room inside. At the heart of it is a tall bare hall, and in the hall a cage of iron bars, and in the cage him: a tall,
thin, pale thing with tentacles on his back. Nobody knows who built it for him.
While the cage holds he only watches, and lashes out at Momo if she comes close (the two hate each other). If a bar or the
door of his cage is broken, he walks out, tearing down whatever is in his way, climbs the wall of the hall and
hauls himself up through the roof with his tentacles. Out, he stays around the lair:

- **Walking or crawling**, he pulls his tentacles in against his back. **Hunting**, he runs, with them out.
- He **grabs** players, Momo and other mobs with a tentacle and pulls them in. Mobs are killed. **Mash Space** to fill the bar
  and break free; Momo can break free too, but it takes her a while. If the bar runs out, you die.
- Being killed by him has its own death jumpscare.

Inside his lair, in a chest in one of the rooms, is a block called **Shielded Anomalous Alloy**. It hums and glows a little. Break
it and it opens a crack you can walk into: **the Clock Dimension**. That crack is the only way in. A crack where you arrive leads
back to where you came from.

Oosna runs at a believable speed, and his tentacles really travel to you. Every beam, and everything else in the Lattice, was built again in Beta 1.3.

### The Clock Dimension

A round town with a wall round it, built like a clock face, and you come in at the twelve. It is about 1,250 blocks across: ring
streets, twelve avenues running in to the middle, and in the middle **the tower**, whose four faces show the town's real time.
Wherever the hands point, their light runs down the avenue, and the traffic goes with them. The streets never move.

Everything in it is open to you. Every house, shop and office has rooms behind its door and glass in its windows, and everything
can be broken in survival (nothing drops).

| At | District | What's there |
|---|---|---|
| XII | Civic | Town hall, courthouse, bank, police headquarters |
| I | Market | Shops, a covered market, stalls |
| II | School | School, library, playgrounds |
| III | Hospital | Hospital, clinic, gardens |
| IIII | Workshops | The clock-parts works, warehouses, a rail yard |
| V | Station | Buses, post office, fire station |
| VI | Low Town | Narrow lanes, stairs, a canal under the wall |
| VII | Parks | A lake, a bandstand, the cemetery |
| VIII | Suburbs | Houses, lawns, garages, swimming pools |
| IX | The Estate | Big houses behind a gate |
| X | The Base | Soldiers. There is a bell. Leave when you hear it |
| XI | The Unfinished | Streets that stop, and fronts with nothing behind them |

**Outside the wall** are fields, forests, rivers and lakes without end, and a few farms. Four gates lead out, at XII, III, VI and
IX. They are open by day and shut at night.

**The clock guys** are round, thin-legged people with a dial for a face. There are three sorts, and it's only looks. Each has a name, a home, a
job, a family and a day that goes by the clock: they walk to work, really do it, eat, go to the park, come home and sleep. A day
is an hour long, and the tower strikes every hour. The buses are never late.

- **They remember you.** Greet them, be rude, rob them, help them: each one has an opinion, and they talk to each other.
- **They ask for things**: a letter taken round, a lost pet, a fence, something for the bakery, a morning on a stall. Help
  enough and you may get presents, a key, or a room of your own with a bed that works in the daytime.
- **They can be hurt, and they die.** People run, and then you are **wanted**. The police chase you, taser you and
  lock you up for a while. **Crouch and stand still** to give yourself up. The house goes dark, there's a funeral, and after about a week a
  newcomer steps off the bus. Babies are born, and grow up.
- **The Base:** soldiers there shoot to kill, and lock up what you had on you. One in four carries the key.
- **Underneath** are the tunnels, eight layers of them. The top two are lit, straight and guarded. Below that they bend, branch and
  stop dead, the concrete turns to old brick, and the brick to brass and gaslight. Nobody works down there. Mind the steam. Under it all is
  **the Works**: the machinery that turns the town. Some of the wheels cross the walkways. They keep time, so watch one before you walk.
- **At night** the lamps are lit, doors are locked and curtains are drawn. The police will ask what you're doing out. Nobody will hurt you.
- **If the tower strikes thirteen, get inside.** Shut the door.
- **If Momo is already hunting you** when you go through the crack, she may come after you. The townspeople run and the police go for her.

There's a way up the tower, and more than one thing in the town is kept locked. The soldiers are said to be sitting on another way
home. They don't use it, and they'd hear you if you did.

**There's a lot to read in the town:** loose sheets lie in one room or another all over it, 289 papers in all. The ones that described the old town have been rewritten,
and 118 are new, with stories in parts (*Round the Dial*, *The Keeper's Boy*, *Kester's Letters*, *The Late Shift*, *Constable Plumb*, *Home by Friday*, *Fern's Book*).
None of them tells you a secret outright, but some of them know more than they let on, and they're worth comparing. Nobody misses Mr. Edieson.

**Older worlds:** the town replaces the one from Beta 1.1.1 (or from an early copy of 1.3) once, the first time you load the world. Anything built or left in the old
one is gone. The Clockwork Ring no longer opens anything.

The police and soldiers have no death jumpscare.

### The Lodger

This is the something in the ceilings. It fits in the Office Floors' as well. Every so often (the first time 5-10 minutes in, then every 8-15 minutes; never in creative) one appears on the ceiling about seven blocks off, clinging flat to the tile, and shadows you. It is a starved, damp-paper-grey thing with too many joints, long fingers pressed on the ceiling, a narrow head and a long neck that turns almost all the way round. It crawls one limb at a time, feeling the tile with its fingertips. It works in **Level 0, the Office Floors and the Studio**, anywhere the ceiling is drop-ceiling tiles.

| ![](samples/lodger_side.jpg) | ![](samples/lodger_below.jpg) |
|---|---|
| ![](samples/lodger_crawling.jpg) | ![](samples/lodger_head_closeup.jpg) |

**What it does.** If you stand around (within about 3 blocks of one spot for 8 seconds) it creeps directly overhead, pulls its limbs in, turns its head straight down, opens its jaw and lets dust trickle down on you. After a warning of 1.5 seconds it drops, lands crouched and grabs you: 10 damage and Slowness for 4 seconds. A death from it gets the death jumpscare. Then it climbs back up, fast and jerky.

| ![](samples/lodger_warning_from_below.jpg) | ![](samples/lodger_warning_side.jpg) |
|---|---|
| ![](samples/lodger_landed_crouched_after_a_miss.jpg) | ![](samples/lodger_fleeing_from_the_light.jpg) |

**Every way to avoid it:**

- **Step aside.** If you move about 2 blocks sideways during the 1.5-second warning, it misses, lands crouched and lies on the floor for about 3 seconds. You can hit it then; it flees.
- **Light.** It won't cross directly under a lit ceiling light; it goes round lit panels. A switched-off or flickering-off light is a dark tile to it.
- **Cover.** It can't drop through anything solid: a table, a landing, a balcony, a doorway frame over your head.
- **The ceiling.** It only follows you over drop-ceiling tiles, and won't drop from a ceiling higher than 6 blocks.
- **A flashlight.** Hold a lit flashlight on it for 3 seconds and it flees. It then stays away for 20-30 minutes. Another player can drive it off for you. Hurting it also makes it flee.
- **Looking at it.** Looking straight at it freezes it, but costs sanity; stare for more than 20 seconds and it comes anyway.
- It hesitates at the wall above for a few seconds when you change rooms, goes for the player who is alone or standing still, and gives up by itself after 5 minutes.

Everything above is in `config/backrooms_lodger.json`. Its sounds (joint clicks, creaks, tapping, wet breathing, jaw click, thud, scrabbling, a dry shriek) are all synthesised and positional, with subtitles.

### Their commands and config files

| Command (operators) | What it does |
|---|---|
| `/backrooms go collective`, `hollow_suburb`, `red_street` | Straight there |
| `/backrooms clock` / `clock time <hour>` / `clock thirteen` / `clock resident <name>` | The Clock Dimension (spoiler): what time it is there and how many live there, set the time, start the thirteenth hour, find somebody |

| File | What's in it |
|---|---|
| `config/backrooms_basement.json` | The Basement: the share of each district kind, lamp and rotten-patch rates, how often the stairs lead back to Level 0, how many workshops and closets |
| `config/backrooms_collective.json` | The Collective: how often each kind of area turns up, landmarks, unsafe areas, wells, ways out, camps, notes, her photographs, and how many times an hour it builds something |
| `config/backrooms_clock.json` | The Clock Dimension: how long its day is, how many people are about, how often the thirteenth hour comes, standing, police, soldiers, the Works |
| `config/backrooms_lodger.json` | The Lodger: everything about it |
| `config/backrooms_oosna.json` | Oosna |

### Still planned for them

Speakers that turn to face you, a white flash at the Exit and a fake that leads deeper, red fog, a passing car and
houses that move on the Red Street, soaked boxes in Water Damage, fog of its own for each layer, and a shadow on the floor and a lifting ceiling tile for the Lodger.

</details>

## Still planned

None of this is built, and it may still change.

<details>
<summary><b>The list (spoilers)</b></summary>

- **Level 0:** events in the Break Room, small changes when you look away (a chair that has moved, a pillar that has straightened,
  lights going out), comfort settings and a multiplayer pass.
- **The poolrooms:** Planned**
  - Grates over the undercroft, full round rings, bell-shaped arches, curving light corridors, a curtain of water in the dark deep, water spilling between channels, and a setting to turn the rippling light off.
  - Skylight courts with galleries.
  - Fittings: footbaths, wall jets and fountains, and a pool cover you can roll out.
  - Items: Locker Key, Kickboard, Swim Fins, Snorkel, Waterproof Torch and Pool Test Kit.
  - New sound for every area: water, pumps, lockers, wet footsteps and what you hear with your head under, each with the echo of its own room.
- **Momo's phone:** photos in her texts, numbers you can text, her walking towards her den when you name it, and money back for a delivery that was on its way when you
  entered the backrooms.

</details>

## Building and testing

```sh
./gradlew build                 # the mod jar, in build/libs/
./gradlew runClientGameTest     # the in-game tests, with screenshots (needs a display, or xvfb-run)
```

Everything is drawn and synthesised by the scripts in `tools/` (textures, models, sounds: NumPy and Pillow, and ffmpeg
for audio). The Ouroboros Sector's construction-site library is `tools/site_audio/` (`build_library.py` writes it, `check_library.py` checks levels, clipping, loop seams and the distance variants, `spectrograms.py` draws the pictures, `previews.py` makes listening reels). The in-game tests (`src/gametest/`) build every level in a real world and walk through them: Level 0 old and
new (connectivity over many plans, every kind of space, floors, stairwells), the generators, Momo and the Bacteria, the
poolrooms, the Fisher Mill and its basements, the Potholes and their storms, Motion, the Parking Lot, camps, rifts, the
intercom, the Reality Displacement Device (recipes, research, building, 1:12 travel both ways, malfunctions) and the rest. Screenshots go to `build/run/clientGameTest/screenshots/`.

## Credits

The Parking Lot's Habitable Zone (its sectors, its crates, its Corridors, its Garden, its distances and its settlements) is built on ideas from [Level 1](https://backrooms-wiki.wikidot.com/level-1) on the Backrooms Wikidot wiki, by its authors there, shared under [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/). The words, the people, the groups' names, the textures and the models here are the mod's own.

Level Fun, the Partygoers and the Partypooper come from the Backrooms wikis' community stories, which are shared under [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/). Everything written, drawn and heard in ours was made for this mod; no text was copied.

The admin panel's letters are [Inter](https://github.com/rsms/inter) and [JetBrains Mono](https://github.com/JetBrains/JetBrainsMono), both under the SIL Open Font License 1.1 (in `docs/licences/`).

The look of Level 0's *Open* style is inspired by Kane Parsons' Backrooms films. Nothing in it is taken from them.

Special thanks to 6Bit Calvin, Lank, Kalcifer, Lemon, Kia, JK, Jake, AderSeek and Faye.
