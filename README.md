# linusisthebestfr's backrooms mod

*A Fabric mod for Minecraft. Current version: **Beta 1.2 "The update that probably comes before the fisher mill update"** (see Versions). It is for Minecraft 26.3.*

*This page already describes **Beta 1.3 "The Fisher Mill Update"**, which isn't out yet. If you have Beta 1.2, some of what's below will look or work differently in your game, or won't be there.*

The backrooms, as a place you can get lost in: endless yellow offices, sometimes several floors of them, flooded poolrooms, a concrete
parking garage, an abandoned flour mill, a moonlit lot of potholes and obelisks, a stop-motion town of hills, a bright and quiet dreamworld, and a
secret level. Each is its own dimension, built around you as you go. Things live in them. Your
sanity wears down. Some of it you can build your own way into.

## Installing

**Where the jar is.** On the [Releases](https://github.com/MrClockOFFICIAL/backrooms/releases) page of this repository. Open the newest
release and download the file under **Assets**. It is for Minecraft **26.3**. (Beta 1.2 is too big to keep in the repository itself. The
zip in [`dist`](dist) is an older build, from 11 December.)

**Extracting it.** If the download is a `.zip`, the jar is inside: `linusisthebestfr-backrooms-mod-beta-1.2.jar`.

- **Windows:** right-click the `.zip`, choose **Extract All...**, then **Extract**. The jar is in the folder that opens.
- **macOS:** double-click the `.zip`. The jar appears next to it, in the same folder (usually Downloads).
- **Linux:** `unzip linusisthebestfr-backrooms-mod-beta-1.2.jar.zip`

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
build it yourself instead (`./gradlew build`), it is for Minecraft 26.3 (with Fabric API `0.166.2+26.3`), and the jar is `build/libs/linusisthebestfr-backrooms-mod-beta-1.2.jar`.

Everything the mod adds is in its own **Backrooms** creative tab (Momo and the Bacteria in Spawn Eggs too).

**Versions.** The first builds, called *Backrooms Wallpaper* (every jar was `backrooms-wallpaper-1.0.0.jar`), are the
**indev** (numbered here Indev 0.01 ... Indev 0.16). From the rename up to 1.15.02 is the **alpha** (Alpha 1.0 ... Alpha
1.15.02); from Beta 1.0 on, it's the **beta**. A feature update goes up by 0.01 (Beta 1.0, Beta 1.01, ...); fixes to an update add a third number (Beta 1.0.01, ...). The jar is
`linusisthebestfr-backrooms-mod-beta-<version>.jar`. Every version is listed just below.

## Versions

Newest first; every date is in 2026. Each version has a short description, then a change log of what was **Added**, **Changed**, **Fixed** and **Removed** (a list is left out when there is nothing in it).

| Version | Date | Changes |
|---|---|---|
| **Beta 1.3** *The Fisher Mill Update* | Coming Soon | The Fisher Mill is rebuilt from the ground up, with machines you can start and a lot more to explore. Level 0 is generated in a new way, the Parking Lot is redone and has people in it, and Momo, the Dreamworld and Motion are remodelled. Not out yet, so things may still change.<br><br>**Added**<br>• **The Fisher Mill, rebuilt.** A whole new building: fifteen floors and a basement, a lower wing and a tower, five staircases, silos, a gallery and a sloping bridge. The walls, machines, pipes, graffiti and sliding doors are all new, and new mills carry a name: Fisher Flour Mill, est. 1911<br>• **Machines you can start.** Get the old generator going, then switch the power on floor by floor. Running machines hurt to touch, and Momo hears them<br>• **A new basement** with a generator and boiler hall, plant rooms, workshops and stores, and Momo's den done again<br>• **More of the mill to explore:** a foreman's control room with a microphone, a man-lift, a sack chute, a packing line, a test kitchen, a dust room, a rail dock, a truck scale, a conveyor tunnel and a store full of flour<br>• **A new way in.** Some of Level 0's walls have been torn open. Walk in, and it slowly turns into the mill, with no loading screen and no way back. The old crawl holes in your world still work<br>• **Something to look for** in the mill, and something to find if you manage it<br>• **The Parking Lot, redone:** eight floors, lifts, vaults, warehouses, narrow Corridors behind push doors, and a Garden you shouldn't stay in<br>• **Other people.** Three settlements to find, with patrols, traders, medics, jobs and a bunk for the night. Follow the cloths tied to the pillars<br>• **Crates** that turn up when you aren't looking, with good and bad things in them, and lights that go out for a few seconds at a time<br>• **Distances lie** in the Parking Lot. Pick something and keep your eyes on it<br>• **Level 0 in three styles.** *Rooms* is room after room, *Open* is one floor that never ends, and *Hybrid*, which new worlds get, is both, running into each other. You can choose the style in the settings<br>• **Food on the shelves.** Take cans, bottles and boxed food off Level 0's shelves, and put them back. Some of it has gone off, so look before you eat. There are also rare big stockrooms, and supply boxes in seven sizes<br>• **Eleven new rare places in the Dreamworld**<br>• **New jumpscares.** Nearly everything that can kill you has a scene of its own, played in the world where it caught you. Very low sanity can bring one on too. You can turn them down or off in the settings<br><br>**Changed**<br>• **Level 0's look:** redrawn wallpapers, new carpets and floors, real 3D molding and baseboards, and new models for the furniture, lights and fittings<br>• **Momo** has a new face and body, and she's filthy<br>• **The Fisher Mill Lifeform and the blob** are remodelled, and the Lifeform now climbs out of it<br>• **The Dreamworld** is remodelled from end to end, and four of its places are now one open country you can walk across<br>• **Motion** is remodelled: a town among round hills, a bigger castle on a glass mountain, and new cars, Robo-Men, King and Deathmoths. The Animations are new too<br>• **The Smilers** are remodelled, and they watch you before they come<br>• **Two secret levels** are rebuilt, far bigger, with a lot more in them<br>• **New sounds** for the Fisher Mill, Momo's den and Level 0<br>• **Older worlds:** mills already in your world stay as they are. Motion, the Dreamworld and two secret levels are cleared and built again once, the first time you open the world, so anything you left there will be gone<br><br>**Fixed**<br>• Occasional far-off sounds in several levels could never be heard. Now they can<br>• Lamps, plants and glowing things in every level are as bright as they were meant to be<br>• Momo always follows you through a clock crack when she's hunting you<br><br>**Removed**<br>• Motion's daytime music and its film grain |
| **Beta 1.2** *The update that probably comes before the fisher mill update* | 25 Dec | Level 0 is rebuilt, the poolrooms and the Studio are now mazes, there are places under Level 0 that few will find, Momo and the Bacteria are rebuilt, Momo can text you, and there are new people about who aren't quite right. The full list, with spoilers, is in [Everything in Beta 1.2](#everything-in-beta-12).<br><br>**Added and changed**<br>• **A new Level 0.** One main floor with half-block split levels, ceilings from 3 to 12 blocks, and six finishes (classic, pale, arcade, manor, waiting and red), with new wallpapers, floors and lights, and round arches in 16 materials<br>• **New places in Level 0:** pit grids, a very long hall, thresholds, dead lights, a break room, a lone chair, a living corner, low rooms, an exhibit corridor, leaning pillars, chamfered passages, an overhang, a showroom, and crawlspaces up a metal ladder<br>• **Furnished rooms:** a piano room, a dining room, a laundry, a lounge, a conference room, a red-carpet hall, a waiting room, a manor suite and a study, with more than 30 new pieces of furniture<br>• **Somewhere under Level 0**, with papers of its own to find<br>• **A way out that very few will find**<br>• Fixed: flickering wallpaper no longer crashes on the newer wallpapers<br>• **The poolrooms are redesigned, and they're a maze.** New ground is six floors, from a bright roof to the dark deep, each a maze of its own: tiled rooms and narrow passages, dead ends, loops, crossings that all look alike, flooded culverts and underwater passages to swim, catwalks behind the walls, showers, locker rooms, and great pool halls. Stairs, ramps, lifts, ladders, slides, waterfalls and shafts of water join them, and now and then an **atrium** opens through several floors at once. More than 40 new places, from a rooftop under painted sky to a cistern whose far wall you can't see. Pools no longer leak or drip. New tiles, curved and sloped pieces, arches, skylights and moving light on the water. Pools you have already explored stay as they are<br>• **Rare areas in the poolrooms** that you may never find, and **things people left behind**: bags and shelves to search, and radios, taps, showers and telephones that work<br>• **The Abandoned Studio is rebuilt as a maze on three levels**, worse the deeper you go: foley rooms, radio booths, a loading dock, an indoor street, catwalks over the ceilings, carpet rooms, speaker rooms, long halls, antenna halls, drum and piano rooms, archives, workshops, rare big halls and very rare tape rooms, with 150 new objects, more than 20 posters, light switches that work, mirrors, and its own sound in each kind of room. Now and then, very rarely, a song. Studio rooms you already have stay as they are<br>• **Cassettes in the Studio**, and you can add your own music to your own game<br>• **[Still Lifes](#still-lifes):** people in Level 0 and the Studio, dressed exactly right and shaped wrong. No two are the same, and you can add your own skins to your own game<br>• **A glowing doorway into the poolrooms** at the bottom of the deepest old pool<br>• **Upstairs in Level 0.** About half of the new sections have at least one floor above, up staircases with landings, each darker and emptier than the last. They go on for ever too, with staircases back down along the way, and now and then a balcony over a deep void with a pool at the bottom. You always arrive on the lowest floor<br>• **The Office Floors**, over Level 0: climb high enough and the yellow stops. Six floors of empty offices, joined by stairs and lifts, bright at the bottom and dark at the top. Cafeterias, call centres, gyms, boiler rooms, auditoriums and glass atriums among them. Water coolers, vending machines, phones and copiers that work, papers to find, and rare places<br>• **Liminal Home**, behind a white door on the Office Floors: whole houses with real floor plans that lead into each other for ever, and streets of houses, indoors, where every house can be walked into<br>• **[Level Fun = )](#level-fun--)**: a party that's always about to start. You'll want an invitation<br>• **[Pipe Dreams](#pipe-dreams-1):** hot, narrow tunnels full of pipes, six depths of them, off the Parking Lot<br>• **[Level 9223372036854775807](#level-9223372036854775807-1):** a staircase you'll never finish<br>• **300 new papers** in the new places, with five new stories among them<br>• **Six more places in Level 0:** halls of deep door frames, an auditorium, an attic hall with skylights, a mannequin room, an abandoned store and a wall of windows<br>• **A yellower, calmer Level 0:** classic halls are about 95 in 100, split levels, odd rooms, furnished rooms and stockrooms are rarer, and stockrooms are smaller<br>• **More under Level 0.** It goes deeper, you walk or fall down to it with no teleport, and the ways down are easier to find<br>• **Something in the ceilings**<br>• **Momo can text you**, if the Mobile Networks mod is installed too. She answers what you write, sometimes calls, and her messages make noise. Nothing changes without it<br>• **Momo remembers** how you treat her<br>• **A new voice for Momo**, with a classic set to switch back to (`sounds` in her config), and new sounds for her moods, the hunt, her den and the momolings<br>• **The Bacteria are rebuilt:** one kind, with a new body and voice. They have moods and suspicion, they listen for noise, they crawl, they leave mould and nests, and a chase can be lost<br>• **The Fisher Mill Lifeform and the momolings are redrawn.** Momolings are at most half a block tall<br>• **A rare trader** who turns up in Level 0<br>• **Hemp and vapes:** a hemp crop, burlaps, crates, joints, pipes, a bong you can set down, brownies, a salve, a deerstalker, carts, pens and fourteen Geek Bars, with a tolerance bar<br>• **More than 60 new papers**, and *Warm Nights* on the intercom<br>• **Realistic sound for the new places**, each made as a room with a real size and real walls. (None of it has been tuned by ear yet)<br>• **`/backrooms go` and `/backrooms locate`** take a level and then a place, room or stair inside it, and build outward until they find it<br>• **For operators and creative:** `/backrooms level0 reset confirm`, `/backrooms level0 defaults`, `/backrooms audio test`, spawn eggs for every mob, and three blocks that build a whole working RDD, one per tier<br>• **Slower stamina drain**, a more compact Dreamworld (areas 1024 blocks apart, were 4096) with more trees, and enterable houses in the Clockwork Suburbs<br>• Fixed: holes in Level 0's ceilings, claws sinking into the floor, and the roof stairs on Dreamworld houses<br><br>**Planned, not built yet**<br>• **Poolrooms fittings:** footbaths, wall jets and fountains, and a pool cover you can roll out<br>• **Poolrooms items:** a locker key, a kickboard, swim fins, a snorkel, a waterproof torch and a pool test kit<br>• **More poolrooms sound**, with its own water, pumps and echo for every area<br>• **More poolrooms shapes and rooms**, such as rounder rings, curving light corridors and skylight courts<br>• **Photos in Momo's texts**, and numbers you can text<br>• **More small events in Level 0**, and finishing touches to the places under it |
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
| Indev 0.01 | 17 Nov | The first build, as *Backrooms Wallpaper*.<br><br>**Added**<br>• The first build, as *Backrooms Wallpaper*: the Level 0 wallpaper block (yellow chevrons joined to stripes) |

---

# ⚠️ SPOILERS PAST THIS POINT ⚠️

**Everything below gives the game away: every level (including the secret one), how to get in and out, what's
hunting you and how it thinks. If you'd rather find it all yourself, stop reading here.**

---

## Contents

- [Versions](#versions)
- [Everything in Beta 1.2](#everything-in-beta-12)
- [The levels](#the-levels)
- [Getting in, and around](#getting-in-and-around)
- [Level 0](#level-0-1)
- [Beneath Level 0](#beneath-level-0)
- [The Office Floors](#the-office-floors-1)
- [Liminal Home](#liminal-home-1)
- [Level 9223372036854775807](#level-9223372036854775807-1)
- [Pipe Dreams](#pipe-dreams-1)
- [Level Fun = )](#level-fun--)
- [The poolrooms](#the-poolrooms-1)
- [The Parking Lot](#the-parking-lot)
- [The Fisher Mill](#the-fisher-mill)
- [The Potholes](#the-potholes)
- [Motion](#motion)
- [The Dreamworld](#the-dreamworld)
- [The Collective](#the-collective)
- [The Reality Displacement Device](#the-reality-displacement-device)
- [Cassettes](#cassettes)
- [The Lattice, Oosna and the clock guys](#the-lattice-oosna-and-the-clock-guys) (and [the Clock Dimension](#the-clock-dimension))
- [Creatures](#creatures)
- [Staying alive: sanity, light, camps and items](#staying-alive-sanity-light-camps-and-items)
- [Rifts: the old way in](#rifts-the-old-way-in)
- [Commands](#commands-1)
- [Config files](#config-files)
- [Blocks](#blocks)
- [Ambience](#ambience)
- [Building and testing](#building-and-testing)
- [Credits](#credits)

## Everything in Beta 1.2

The whole update in one place, secrets included. **Planned** means it is not built, and may still change. All the new sounds are made by
scripts, and nobody has tuned them by ear yet.

### Level 0

- **Since Beta 1.3 it comes in three styles.** *Rooms*: room after room, doorway after doorway. *Open*: one floor that doesn't end, with walls standing about in it, steps where there's no need of any, long views, dark patches, and hardly anything else. *Hybrid*, which new worlds get, has both, and you walk from one into the other. A world from before goes on with Rooms, and nothing you've already seen changes. To choose: `/backrooms level0 style`.
- In the open parts there are rare places where everything is far too big, or far too low. You may also pass the same corner twice.
- The hum belongs to the lights. Where they are dead, listen.
- One main floor with half-block split levels, ceilings 3 to 12 blocks high, and six finishes: classic, pale, arcade, manor, waiting and red.
- Four new wallpapers, wood, mustard and pale floors, three new light styles and a crooked hanging tube. Round arches come in 16 materials, and there is a chamfered arch shape.
- Places: Pit Grid, Long Hall, Thresholds, Dead Lights, Break Room, Lone Chair, Living Corner, Low Rooms, Exhibit Corridor, Leaning Pillars, Chamfered Passages, Overhang and Showroom. Crawlspaces over the ceiling, up a 3D metal ladder.
- Furnished rooms: piano room, dining room, laundry and storage, lounge, conference room, red-carpet hall, waiting room, manor suite and study. 26 craftable pieces (piano, fireplace, sofa, safe, rug, paintings and more), and eight more such as the radiator, water cooler, wardrobe and wall TV.
- Flickering wallpaper no longer crashes on the newer wallpapers.
- Upper floors, reached by staircases with landings from about half of the new sections, up to six high. They go on for ever like the main floor, with more staircases down (and now and then up) along the way; how often is in `config/backrooms_level0.json`. Each has its own random look, and is darker and emptier than the one below. Some have a raised gallery up a long ramp.
- Atriums on about one upper floor in ten: a balcony with railings round a void, with a pool three deep at the bottom and a ladder out.
- Every way in brings you to the lowest floor.
- Six more places: deep-frame halls, an auditorium, an attic hall (sloped ceiling, pressed tin, skylights, green columns), a mannequin room, an abandoned store and a window wall with a ladder to a bare hole. With them: mannequins, a chandelier, a monitor rack, folding chairs and floor decals.
- One very rare place, called **The Photo**. You may feel you have seen it before.
- And somewhere in Level 0, a shop is closing down. If a shelf won't sit still, push through it.
- Classic yellow halls about 95 in 100. Split levels in only about one section in 50, always 1 or 2 blocks, with longer ramps. Unusual and furnished rooms are rarer, and stockrooms smaller and rarer.
- Ledges in the crawlspace tunnels, and the open side of the ladder shaft walled up. No more holes in the ceilings.
- *Warm Nights* on the intercom and on old tapes.

**Planned:** events in the Break Room, small changes when you look away (a chair that has moved, a pillar that has straightened,
lights going out), comfort settings and a multiplayer pass.

### The Office Floors

- Six floors of offices over Level 0, in the same dimension: see [The Office Floors](#the-office-floors-1).
- Cafeterias, call centres, gyms, boiler rooms, auditoriums, and glass atriums through several floors with open stairs.
- Three ways up, more than 170 new objects, papers to find, and sound of their own.
- `config/backrooms_offices.json`, `/backrooms go offices [1-6]` and `/backrooms locate offices`.

### Liminal Home

- An endless house behind a glowing white door on the Office Floors: see [Liminal Home](#liminal-home-1).
- Whole houses with real floor plans, each leading into the next, on thirteen floors.
- Streets of whole houses, indoors, and every house can be walked into. Nobody at all.
- **Strange rooms and places** among the ordinary ones: a back garden under a painted sky, a house of stairs, a house inside a house, rooms twice the size, and more.
- `config/backrooms_liminal_home.json`, `/backrooms go liminal_home` and `/backrooms locate liminal_home`.

### Level 9223372036854775807

- **"64-bit Integer":** a staircase you'll never finish. The numbers are exact. See [the level](#level-9223372036854775807-1).
- Twelve papers, sound of its own, `config/backrooms_level_64bit.json`, `/backrooms go level_64bit [step]` and `/backrooms locate level_64bit`.

### Pipe Dreams

- **Pipe Dreams:** hot service tunnels full of pipes, six depths of them. You walk in from the Parking Lot. See [the level](#pipe-dreams-1).
- Fifteen papers, sound of its own, `config/backrooms_pipe_dreams.json`, `/backrooms go pipe_dreams` and `/backrooms locate pipe_dreams <place>`.

### Papers and finding places

- **300 new papers:** 75 in the Studio, 75 in the poolrooms, 50 on the Office Floors, 50 in Liminal Home, 25 in the Basement and 25 in Water Damage, with five new stories among them.
- **`/backrooms locate <level> <place>`** knows every kind of room, area, floor and landmark of the poolrooms, the Office Floors, Liminal Home, the Studio, the Basement and Water Damage, and the Parking Lot's sectors, settlements, Corridors, lifts, cloths and crates.

### Under Level 0

- **Water Damage:** four stages of flooding, painted arrows (some wrong), furniture that gets stranger the wetter it is, and ten papers.
- **The Exit**, one real door in about 300 sections, and its fakes. Getting out also refills your thirst.
- **The Abandoned Studio**, with ten papers, **the Hollow Suburb** and **the Red Street**.
- **The Basement**, a new layer: plain, panelled, Vault and bare-concrete districts, pull-chain lamps, workshops, storage closets, service passages, piers with numbers that don't always add up, rotten floor patches, wet steps, fake stairs, a one-way iron door, eight papers, its own sounds, and a figure at the end of a long hall.
- The Studio, the Basement and Water Damage are stacked under Level 0 in the same dimension. You go down spiral stairwells or fall through pits, with no teleport. About three Level 0 sections in four have a stairwell down, and sections you already have gain them as you walk near.
- **Water Damage** is endless now, with dripping ceilings, Hydrolitis from wading too long, sodden bedrooms, rubble, rotten carpet that gives way, a drowned intercom, floodwater you can bottle, and arrows that turn round behind you.
- **The Studio** is rebuilt as a maze of carpet rooms, speaker rooms, long halls, antenna halls, small rooms and very rare tape rooms, then drum and piano rooms, archives, workshops, orchestra halls, television sets, theatres and a few strange rooms, with 150 new objects (full 3D speakers, desks, racks, aerials, cables, wall fittings), light switches that work, mirrors, wall niches, feedback when you run past the speakers, its own sound in each kind of room, and a long concrete stair behind its stage doors. It has **three levels**, worse the deeper you go, and eight newer places: a foley room, a mastering suite, a tape duplication room, a radio booth, a lighting store, a loading dock, a backlot and the Rigging. Cassettes turn up there, and you can add your own music for your own game. Rooms you already have are kept.
- Momo can come to the Basement and Water Damage.

**Planned:** speakers that turn to face you, a white flash at the Exit and a fake that leads deeper, red fog, a passing car and
houses that move on the Red Street, soaked boxes in Water Damage, and fog of its own for each layer.

### The Office Floors

![](samples/offices/open_plan.jpg)

Over Level 0, if you climb high enough, the yellow stops. There are six floors of offices up there, in the same dimension: no teleport, only a long way up. They never end, and nobody works there.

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

**You are not the only one here.** [Still Lifes](#still-lifes) sit at the desks, a little more often than anywhere else. The Lodger fits in these ceilings as well as in Level 0's. Momo comes up too. The Bacteria don't.

There are also rare places, and some of them are wrong.

**Settings:** `config/backrooms_offices.json` has the rarity of each way up and rare place, how dark and how damaged each floor is, how many lifts work, how often phones ring and printers start, and how much is in a water cooler. The number of floors is fixed at six.

**Commands:** `/backrooms go offices [1-6]`, `/backrooms locate offices <thing>`; `/backrooms where` names the floor.

| | |
|---|---|
| ![](samples/offices/cubicles.jpg) | ![](samples/offices/files.jpg) |
| ![](samples/offices/doors.jpg) | ![](samples/offices/dark.jpg) |
| ![](samples/offices/atrium.jpg) | ![](samples/offices/auditorium.jpg) |

![](samples/offices/new_areas.jpg)

## Liminal Home

![](samples/liminal_home/living.jpg)

A white door somewhere on the Office Floors, with light under it. Open it.

It's somebody's house, except it doesn't end. Each house makes sense: a front hall, stairs, a living room into a dining room into a kitchen, bedrooms and a bathroom over them, an attic over those, a basement below. Then a closet, a hallway or a basement door leads into the next one. There are four floors over the one you arrive on and eight under it, and they all go on for ever. Nobody's home. Nothing lives there, nothing follows you in, and Momo has nothing to say.

**Getting back.** You arrive in a small office with the same white door in its wall. It takes you back to where you were. There are others in the house; each leads somewhere on the Office Floors. If you die there, you wake up in Level 0.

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

## Level 9223372036854775807

**"64-bit Integer".** A staircase you'll never finish: heavy concrete steps, hanging in the air one after another round a drop with
no bottom to be seen. There's no rail. Past the pillars there's only white.

- **Getting in:** if a shelf won't sit still, push through it. There's no shelf on the other side.
- **The numbers are exact.** Every step has one, and you see it when you stand there. The room you arrive in is 0.
- **Lifts** stand about on the floor of that room. Most of them work. Look before you step into one with its doors open.
- **Up** is cold, and brighter and brighter. **Down** is dark, and can't make up its mind how warm it is. When the wind starts to rise, crouch.
- **The mist** is kinder than it looks.
- **Don't stand too long in front of a door you didn't expect.**
- Other people have been this way, and some of what they left is still good.

## Pipe Dreams

Miles of pipes, and just enough room beside them for you. It's warm, it drips, and something is always knocking somewhere along the line.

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

**Settings:** `config/backrooms_pipe_dreams.json`. **Commands:** `/backrooms go pipe_dreams`, `/backrooms locate pipe_dreams <place>`, `/backrooms locate parking_lot pipe_area`.

## Level Fun = )

![](samples/level_fun/entrance.jpg)

A party that's always about to start. The tables are laid, the cake's out, the balloons are up. All it needs is guests.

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

## The poolrooms

- The way in is a glowing doorway instead of a drain.
- **Six floors**, 32 blocks apart: the Roof Pools, the Upper Pools, the Main Pools, the Lower Pools, the Undercroft and the Deep. Each has its own maze, tiles and light.
- **Between them:** square and round stairs everywhere, ramps, grand flights, pool ladders, water shafts, crawlspaces, light wells and working lifts, and slides, waterfalls and drops that only go down.
- **Atriums** in about one region in twelve, two to six floors high, with galleries on each floor: ten kinds. **Tall halls** two or three floors high: six kinds.
- **30 new areas**, each on the floors it suits, with their own objects and their own sound. A few are rare places.
- **The water stays put:** pools are sealed, and nothing drips through a ceiling but the pipes that are meant to.
- You can hear other floors through an atrium, and thuds through a ceiling.
- Each floor is a maze, mostly of pools: pool rooms big and small, many of them opening straight into each other, short passages between (most with water in them), dead ends, loops, crossings that all look alike.
- About a quarter of it is **great pool halls**: some fill a whole area, others are 40 to 60 blocks wide inside the maze. Most are open pillar halls; the rest look like the older poolrooms, with round pillars in shallow water, dark blue halls over deep pools, or cream arcades of round arches. Most are very tall, a few low and dim.
- Low passages, flooded culverts, underwater passages with air pockets, catwalks behind the walls, a drop you can't climb back up, doors that open from one side, closets, shower rooms, locker rooms, cubicles, stairwells and pump rooms.
- Rare areas you may never find.
- Things people left behind, on the walls, on the floor and in the water. Some can be used: bags, shelves, radios, taps, telephones.
- New sound for the tight places, and water or a pump somewhere behind the walls.
- What the rooms and halls are: classic pool halls, round-pillar floods and winding rivers, courts, ring tunnels, vaults and arcades, sculpted terraces with arched alcoves, mint rooms, light corridors, narrow pool corridors, split-level channels, the infinity view, tiled corridors, stepped basins, pillar forests, lap halls and the competition hall, the drained pool, the long lane, the children's pool, the wave pool, bathhouses and hot tub rooms.
- One manhole out in every 64 regions, on the main floor.
- A new family of tiles (stained and cracked variants, large tile, coping, four accent colours, stairs, slabs and thin panels), thin arch ribs in the vaults and thin slab treads on the terrace steps, round columns, curved walls and pool edges, true slopes, fake skylights, patches and beams of light, rippling light from the water, pool glass, pipes and slides.
- Brighter light, mint water, and a green haze in the mint rooms.
- `config/backrooms_poolrooms.json` (`hallways` is how much of the ground is passages: 0.30; `greatHalls` is how many great halls each maze has; `floors` is how many floors there are and how common everything on them is). Pools you have already explored keep their old layout.
- **Fog.** About once an hour a thick white fog fills the whole floor you are on for a few minutes. Much more rarely the fog is thinner, and yellow-green: that is chlorine, and it hurts to breathe. Something hisses about ten seconds before. Go to another floor. A Dust Respirator helps, but only by half. (`fog` in the config; `/backrooms poolfog thick`, `chlorine` or `stop` for operators.)
- **Round stairs are level now**, and the crooked ones in your world are repaired as you come near.

**Planned**
- Grates over the undercroft, full round rings, bell-shaped arches, curving light corridors, a curtain of water in the dark deep, water spilling between channels, and a setting to turn the rippling light off.
- Skylight courts with galleries.
- Fittings: footbaths, wall jets and fountains, and a pool cover you can roll out.
- Items: Locker Key, Kickboard, Swim Fins, Snorkel, Waterproof Torch and Pool Test Kit.
- New sound for every area: water, pumps, lockers, wet footsteps and what you hear with your head under, each with the echo of its own room.

### Creatures and people

- **Oosna** runs at a believable speed, reaches for you with tentacles that really travel to you, and has new sounds.
- **Momo's phone** (needs the Mobile Networks mod): several thousand written lines, answers to what you write, calls and voicemail, messages that make noise (with a silent mode), lies she remembers, and texts when you are hurt, after you die and late at night. If you tell her where you are while she is after you, she goes and looks. Nothing can be ordered in the backrooms. See [Her phone](#her-phone).
- **Momo remembers** how each player treats her. She sometimes leaves things for people she likes, and not everything she leaves is safe.
- **Momo's voice** is rebuilt: about 157 sounds, footsteps for each kind of floor, seven moods, muffled and echoing versions, and her own copies of sounds you make.
- **Momolings** are small, chubby versions of the new Momo, a quarter to half a block tall.
- **The Fisher Mill Lifeform** has a new, lumpier body, with a short, crooked third leg.
- **The Bacteria** are one kind now, with a new model and voice. They have moods and suspicion, hear noise, crawl through low gaps, watch from corners, fake a retreat, mimic, and leave black mould and nests. Six papers.
- **[Still Lifes](#still-lifes):** people in Level 0 and the Studio, dressed exactly right and shaped wrong. Copied from Minecraft skins, yours too if you like.
- **[The Lodger](#the-lodger)** lives in Level 0's ceilings.
- **The Wallflower** moves smoothly, and has sounds of its own.
- **Baylin**, a rare trader with a voice, turns up after 1 to 12 hours in Level 0. His stock changes daily.
- Spawn eggs for every mob.

**Planned:** photos in Momo's texts, numbers you can text, her walking towards her den when you name it, money back for a delivery that was on its way when you
entered the backrooms, and a shadow on the floor and a lifting ceiling tile for the Lodger.

### Things and places

- **Hemp, joints and vapes:** a hemp crop, wild hemp, bliss bloom, hemp cloth, plain and dyed burlaps, crates, a THC block and minecart, joints, three pipes, a bong you can set down and draw from, a herbal salve, weed brownies, a deerstalker, carts, a battery, a pen, a dispo cart and fourteen Geek Bars with a working screen. Peace, Buzz and a tolerance bar. The hemp comes only from Baylin. 50 papers.
- **Slower stamina:** sprinting costs a third of what it did.
- **The Dreamworld** is more compact, with more trees, and its roof stairs are fixed.
- **The Clockwork Suburbs:** every house can be entered, with double front doors and level floors, and its newer blocks can be broken.
- **Three creative-only RDD blocks**, one per tier, that build a whole working device.

### Commands

`/backrooms go` and `/backrooms locate` with a level and a place, `/backrooms locate levels`,
`/backrooms level0 reset confirm`, `/backrooms level0 defaults`, `/backrooms audio test <place>` and `audio stop`,
`/momo text`, `/momo phone`, `/momo relation`, `/momo gift` and `/momo debug sounds`, `/bacteria debug` and `nest`, and `/stilllife`.

## The levels

| Level | Dimension | What it is |
|---|---|---|
| **Level 0** | `backrooms:level0` | The yellow rooms: offices, open halls, corridors, atriums and stranger spaces, endless in every direction, some of them several floors high; with basements under some of it, and the old pools |
| **The Office Floors** | `backrooms:level0`, high up | Six endless floors of empty offices over Level 0, bright and clean at the bottom, dark and falling apart at the top |
| **The Abandoned Studio** | `backrooms:level0`, far below | An endless recording studio on three levels under Level 0: sound stages, control rooms and corridors, with nobody working in them |
| **Liminal Home** | `backrooms:liminal_home` | An endless house on thirteen floors, lights on, nobody in, behind a white door on the Office Floors |
| **Level Fun = )** | `backrooms:level_fun` | A party that's always about to start, a long way down a hall in party colours |
| **Level 9223372036854775807**, "64-bit Integer" | `backrooms:level_64bit` | A staircase of floating concrete steps round nothing, in a white shaft, each step with its own number |
| **Pipe Dreams** | `backrooms:pipe_dreams` | Hot, narrow service tunnels full of pipes, on six depths, off the Parking Lot |
| **The poolrooms** | `backrooms:poolrooms` | Endless white-tiled pool halls, tunnels, vaults and baths on six floors, from a bright roof to the dark deep, joined by stairs, lifts, slides and atriums (older ground: one main floor, or five stacked levels) |
| **The Parking Lot** | `backrooms:level1` | An endless concrete garage eight floors deep, with its sectors (Aquila, Gild, Gothic, Ouroboros, Fabled, the Garden), the Corridors, and three settlements |
| **The Fisher Mill** | `backrooms:fisher_mill` | An abandoned fifteen-storey flour mill, with silos, a basement and Momo's den |
| **The Potholes** | `backrooms:potholes` | A dark lot of asphalt and potholes under a concrete roof, with hollow obelisks and dust storms |
| **Motion** | `backrooms:level94` | A town of cream houses, then hills that never end, a castle on a glass mountain, and the Animations by night |
| **The Dreamworld** | `backrooms:dreamworld` | A bright, quiet dream of nineteen places, eight you'll find often and eleven you won't: green hills, a poppy field, a wind farm, a corridor of cornflowers, with nothing alive in it |
| **The Collective** | `backrooms:collective` | An endless brutalist megastructure: corridors, pillar halls, wards, mines, a fogged void, plazas |

All of it is indestructible in survival (except what you build yourself, and the things you're meant to pick up).

## Getting in, and around

**From the overworld into Level 0:**

- **The Reality Displacement Device**: build one and open a rift (see [below](#the-reality-displacement-device)).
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
| The Office Floors | The overworld | Rarely, a door |
| Level 0 | The poolrooms | The old pools under Level 0, where the floor gives way; the glowing doorway at the bottom of their deepest pool |
| Level 0 | The Fisher Mill | A wall that has been torn open (about one section in fourteen); each leads to its own mill, and caves in behind you. In ground built before Beta 1.3, a crawl hole low in a wall, which goes both ways |
| Level 0 | Motion | The Door to Motion, a mint-green door on a wall in about one section in forty |
| Level 0 | The overworld | A Reality Displacement Device built in Level 0 (out at twelve times the distance) |
| The Fisher Mill | The Potholes | The sewer grate in a mill's basement; the manhole there brings you back |
| The Potholes | The Collective | A rare concrete stair-shaft standing on the asphalt |
| The overworld | The Collective | Only by accident: a cheap device's rift sometimes misfires there |
| The Collective | Level 0 | Only the stairwells that climb to a steel door |

The old **Electromagnetic Sensitive Block** rifts (Alpha 1.14) can't be made any more, but any already in a world still
work: see [Rifts](#rifts-the-old-way-in).

## Level 0

Since Beta 1.3, Level 0 comes in three styles:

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

Every new section of Level 0 has one main floor, and about half have more above it, up a staircase with landings (each one
has a two in five chance of another above it; a few reach six). Each upper floor is darker and emptier than the last, with
its own random look, now and then a long ramp up to a raised gallery, and about one in ten has a balcony round a deep void
with a pool at the bottom. Whichever way you come in, you arrive on the lowest floor, whatever your height in the overworld.
Sections built by older versions keep the floors they had (up to twelve).

Each floor is split into **zones** of very different sizes, and each zone is a kind of space picked by weight, held back
next to a zone of the same kind (so the same thing doesn't repeat side by side), and steered toward the weights over the
whole floor. The weights are in `config/backrooms_level0.json`:

| Kind | Weight | What it is |
|---|---|---|
| Offices | 40 | The classic: rooms off corridors, columns, half-height partitions with a wooden cap |
| Large open rooms | 20 | Wide carpeted halls with pillars, lights in a grid, now and then a partial wall |
| Corridors | 20 | L, T and X junctions, branches, dead ends, widths that change; some have pitfalls |
| Atriums and multi-floor spaces | 1 | Two to six floors high: some with balconies and railings round a void, some a sheer drop you can fall down |
| Furnished rooms | 1 | **Lived-in rooms**, each kind its own zone: a piano room, a dining room with an arched fireplace, a laundry and storeroom, a lounge with red sofas, a conference room and a long red-carpeted hall hung with paintings. About one zone in twenty; there can be several in a section, and they open onto the zones round them |
| Unusual spaces | 2 | Storage and maintenance rooms with shelving, furniture piles, floors full of sunken holes, colonnades of arched windows, abandoned **laboratories** (research for the device, below) and, about one zone in a hundred, an **indoor garage street** |

Zones are joined by doorways (one to three on every shared wall; some round-topped and two wide, now and then a big round
arch four wide, now and then a wide opening). Every floor has fixed doorways on each edge that the neighbouring section
works out the same way, and a final pass makes sure every open space can be walked to: anything left cut off gets a passage
knocked through. **Stairwells** climb from each floor to the next (one or two per floor), with a railing round the hole at
the top. A tall space through several floors is built all at once, so you never look up into nothing.

Everything else Level 0 had is still there on the new floors: stairwells down to the Parking Lot, torn walls to the Fisher
Mill, supply boxes, stray furniture, camps, flickering wallpaper, the intercoms, basements and pitfalls on the bottom floor.
Sections you'd already explored before Beta 1.0 stay exactly as they were; the new ones line up with them.

**Older sections.** Sections explored before Beta 1.0 keep the old one-floor layout (a patchwork of districts: mazes,
pillar halls, parallel halls, offices, partitions, rooms within rooms, cubicle farms, zigzag halls, atriums, 12-high
halls, and the rare Pitfalls), and new sections line up with them.

**Wallpapers.** Ten wallpapers come in big regions laid over the whole world, about 220 blocks across, so the wallpaper
carries on across sections: classic chevron (by far the most common: about 95 in 100), dots, floral, floral stripe, grasscloth, damask, argyle,
pinstripe, trellis, and water-stained.

### The Backrooms Generator and the Full Backrooms Generator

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

### Doorways, baseboards, crown molding, outlets, switches and thermostats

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

### Ceiling and lights

* **Ceiling Tile**: one drop-ceiling tile per block. Each edge carries half a T-bar,
  so a ceiling of them forms a continuous grid.
* **Light**: a flush fluorescent panel that fits the same grid. Light level 15,
  rendered unshaded so it glows.
* **Flickering Light**: the same panel with a failing ballast. Mostly on (light 15),
  it cuts out for a few ticks at a time (light 3), often stuttering several times
  before settling. It runs on its own scheduled ticks, so no redstone is needed.

### Round arches

Every wall material comes with a set of **round-arch pieces**: all six wallpapers, pool
tile and dark pool tile (40 blocks, all indestructible). The curve is a true curve (smooth, not stair-stepped), and the hitbox follows it.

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

### Furnished rooms

Now and then a zone is a furnished room instead of bare offices: a **piano room** (upright piano and stool, patterned rug, easels, bookshelves, armchairs), a **dining room** (a long table with chairs, an arched fireplace with candles and a clock, a sideboard), a **laundry and storeroom** (washing machines, wicker baskets, barrels, leaning planks, a wagon wheel, tyres), a **lounge** (red sofas and armchairs round a coffee table), a **conference room** (a long table with navy office chairs) and a **red-carpet hall** (paintings down both walls, benches). Doorways between their rooms have a casing: a **carved** one with an arched head, a shell and a broken pediment, a **patchwork** wooden one, or a plain **mint** one (no door, no round window: it's only a frame), and some walls have a **leaded window** onto the room beyond. The ceilings are a block higher than the offices'.

Unlike the level's own blocks, the furniture, paintings, fireplace, door frames, red carpet and window **can be crafted and mined** (each drops itself); they're all in the Backrooms creative tab. Sections you explored before this update keep what they have: only floors built afterwards can hold furnished rooms.

### Stray furniture

Each Level 0 section has 4 to 14 pieces of furniture left where they don't belong: stacking chairs, office chairs, folding tables, metal office desks, filing cabinets and floor lamps. Against a wall, most are clipped halfway into it at a skew. Out in the open, they stand about, now and then knocked over or sunk into the carpet. They're only placed where they can't block a way through.

### Stockrooms and supply boxes

About one section in ten has a **stockroom** district: small storerooms with a concrete floor and dusty, bent steel shelves.
About half of the shelves have food on them. Look at a can, a bottle or a box and use it, and it's yours. Use one on a gap
to put it back. Some of it went off long ago, and you can tell: swollen cans, cloudy bottles, damp boxes. Eat it and you'll be sorry.
Shelves fill up again, slowly, but never while anyone is near.

There are taped-up **supply boxes** too, in seven sizes, from one you could carry under your arm to one as big as a wardrobe.
Open a box (use it) and its contents spill out, once: about half of them **Almond Water** (`backrooms:almond_water`), otherwise crackers
(`backrooms:crackers`), torches, wall chalk, paper or string. Bigger boxes hold more. Opened boxes stay open
and empty. The Level 0 basement has the odd box too.

**Dying in the backrooms** doesn't get you out: whoever dies in any backrooms level wakes up somewhere random in Level 0
(built if need be), whatever their spawn point.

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

### The intercom

Level 0 has a PA. About ten **intercom speakers** to a section, beige boxes with slotted grilles, bolted high on the walls, all on one line: the same track plays through every one of them at once. Its tracks: *All That Follows Is True*, *Old Home Not Yet Built*, *Still Life*, *Sealed Away*, *Furniture Lament*, *Childishly Fresh Eyes*, *Heavenly Windows*, *Into Each Other's Eyes* and *Warm Nights*, in random order (never the same one twice running), each starting straight in, with twenty seconds to a minute of quiet between; and, rarely (one pick in thirty), *Pipes*. (*Furnished Dead End* is off the air for now.)

You can hear it anywhere in Level 0. Right by a speaker it's clear; the further you are from the nearest one the quieter it gets, until, a long way from any, it's only a whisper. (A floor up or down counts for more than the same distance across.) It plays on the Jukebox/Note Blocks volume slider. It's one broadcast for everyone: come into Level 0 partway through a track and you hear it from the same moment everyone else is at, not from the top.

### Flickering wallpaper

About one Level 0 section in six has a patch of wall, two blocks high, whose paper won't sit still: the whole block flickers through shades of the backrooms' yellow, pale to dingy and back, and buzzes like a bad tube. It looks solid. It isn't: walk into it, all the way in, and you **noclip** through it, out of Level 0 and into **the Parking Lot**.

### Loose outlets

About one outlet in a thousand in Level 0 is loose: something is behind it. When you're within about 14 blocks, it trembles now and then, a quick shiver of the plate with a faint scratching. Punch it and it bursts off the wall. You get a spray of sparks, a ragged hole in the baseboard (in that wall's own paper, with old wiring hanging out), and a small momoling squeezes out, angry with whoever punched it. Ordinary outlets don't react to punching.

### The basement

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

## Beneath Level 0 

**Water Damage (Level 0.11).** At the very bottom, under the Basement, are rooms that are slowly flooding. The deeper you walk, the worse it gets: stage 1 is a damp terracotta floor and stained yellow walls, stage 2 peeling paper and mould, stage 3 sagging ceilings, wardrobes and armchairs standing in the wet, stage 4 a sump under ankle-deep water. Big painted arrows on the walls usually point the way back up; a few are wrong, and some are crossed out in red. Sanity drains faster the further in you are.

**The layers.** The rooms are stacked in one dimension: the Office Floors at the top, then Level 0, then the Abandoned Studio, then the Basement, then Water Damage. Spiral stairwells of about 200 steps join them, so a long walk down is a walk you can retrace, and pits and rotten floors drop you through. About three Level 0 sections in four have a stairwell down. There is also a one-way iron door in some Basement walls (it opens into the Studio and then seals), fake stairs that end at a blank wall, and wet lowest steps with painted arrows on the way up out of Water Damage.

**The Basement (under the Studio, in the Level 0 dimension).** A cold, endless run of low rooms under everything, made in 24-block districts: plain concrete rooms (about 30 in 100), panelled rooms with dark wood and brass (25), the Vaults, brick-lined rooms with numbered piers (20), and unfinished stretches of bare concrete (25). The lamps are pull-chain lamps: dark until you pull the chain, and one in about 70 ceiling cells has one. Somewhere in the floor, about half the sections have a 3 by 3 patch of rotten boards; step on it and you fall into Water Damage. Two spiral stairwells also go down to it. Its supply boxes hold eight papers of their own, and its stairwells climb up to the Studio. The shares are in `config/backrooms_basement.json`. Along the walls there are workshops (a bench, a grindstone and an anvil in a row) and storage closets (barrels round a supply box), up to three of each to a section. Narrow service passages with pipes overhead cut through the thickest walls, the Vault piers carry numbers that count along a row but sometimes skip, repeat or go out of order, and very rarely, far down a long straight hall, a figure stands still and is gone when you walk towards it. Water Damage drips from its ceilings, wading in its deep water for a while gives Hydrolitis, and now and then there is a sodden bedroom. Nothing is built below Water Damage.

**The Exit.** About one Level 0 section in 300 has the real one: an ordinary grey door with a push bar, a thin line of daylight round its edge and a green EXIT sign over it. About one section in 30 has a fake that looks exactly the same. Opening a door swings it into a glowing white doorway; walking in does the rest. The real one puts you in the overworld at twelve times the door's position (so a door at 100, 100 puts you at 1200, 1200), on the surface, with your sanity, stamina and thirst filled and "You got out." on the screen. A fake always does the same thing for the same door: a closet (the door behind you takes you back), a long walk to somewhere else in Level 0, or a wall.

**The Abandoned Studio (below Level 0, in the same dimension).** *Three levels, one under another:* the top one is clean and well lit, the middle one is where most ways in lead, and the bottom one is broken and mostly dark, with about twice as many Still Lifes. Stairwells join them, and so do ladders in the Rigging. An endless, quiet complex of recording and rehearsal studios deep under Level 0, and a maze: rooms lead into rooms, white corridors join some of them, about one way in four goes nowhere, and some go round in a ring. Rooms that look the same aren't always the same room.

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

Flick a **light switch** and the room's lights go off, or on. The walls have what walls have: outlets, thermostats, fire alarms, intercoms, clocks, more than 20 different posters (one of them much rarer than the rest), record sleeves, photographs, guitars, signs, gold records, and an ON AIR light that is very rarely lit. Some doors don't open. Speakers hum, and squeal if you run past them. Cabinets sometimes hold one of ten papers. Sanity drains slowly. You are not always alone. And if every speaker starts to play the same song, which is very rare, don't stay to listen.

**Cassettes** turn up on mixing desks, on the floors of control rooms and booths, and in cabinets, cases, boxes and racks. They play in a Walkman, in a boombox or through any mixing desk.

**Your own music.** The mod only comes with its own songs, but you can add yours, and they turn up in the Studio on cassettes with their title and artist:

1. Start the game once with the mod. It makes the folder `config/backrooms_studio_tapes/` in your Minecraft folder.
2. Put `.mp3`, `.ogg` or `.wav` files in it (32 MB each at most; not `.m4a`). The title and artist come from the file's tags, or from a name like `Artist - Title.mp3`.
3. Start the game again, or use `/backrooms tapes reload`. `/backrooms tapes list` shows what was found (both need cheats or operator).

With any files there, they are in the Backrooms tab of the creative inventory, and about half of the cassettes you find in the Studio are yours (`local_tape_weight` in `config/backrooms_studio.json`). They are for your own copy only: the mod never ships them. On a server the files go in the server's folder, and players without them are sent the sound.

**Getting there and out.** In some pit grids on Level 0 one hole is darker than the rest and has no visible bottom: step into it and you fall a long way onto a studio floor, unhurt. Spiral stairwells also lead down from Level 0, and stage doors with an EXIT sign have a stair up to it. No teleports: it is all one dimension. Studio rooms you already have stay as they are, and new ground joins on to them with a door. Operators can use `/backrooms go studio`. The numbers (how common each room is, dead ends, tapes, the tape look) are in `config/backrooms_studio.json`.

**The Hollow Suburb.** Rarely, a plain door at the end of a studio's back corridor opens onto a mezzanine with a wooden balustrade and green carpet. Below, in a dark hall far too big to be underground (ceiling 44 blocks, held up by black pillars), is a small suburb: cream houses with dark roofs, picket fences, lawns, one streetlight glowing. The houses can be entered; they are furnished and dusty and empty. `/backrooms go hollow_suburb`.

**The Red Street.** The rarest door of all opens onto a street at night, lit deep red by no light you can see: a double yellow line, pavements, picket fences, wooden houses, a hydrant, mailboxes, glowing red trees, a ceiling of stars. The road runs to a tunnel through a huge wall, so dark you cannot see through it. Walk through and you come out at the start of the same street, a little different each time: more streetlights out, other windows lit, a figure standing in one, gates open. Going through the tunnel never gets you out. The way out is the one house whose door is open (a different house each loop); its back door is a stage door up to Level 0. The door you came in by always works too. Sanity drains fast here. `/backrooms go red_street`.

Operators can also find these places with `/backrooms locate`, by typing their names in full.

## The poolrooms

### The old pools under Level 0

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

### The poolrooms dimension

The pools under Level 0 were only ever the top of it. At the bottom of their deepest pool there's a **glowing doorway** in a tiled frame, a soft pane of light: walk into it and you step through into **the poolrooms**, endless, built around you as you go, a 64-block cell of one level at a time, the levels just above and below yours first. (`/backrooms go deep_pools` goes straight there.)

**Six floors.** New ground is six floors, one over the other, 32 blocks apart, and each is a maze of its own: what is over a room is never the same room again. You come in on the Main Pools.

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
rooms, locker rooms, changing cubicles, stairwells and pump rooms. About a quarter of it opens out into great pool halls, most of them very tall.

**Between the floors.** Every 128-block region has stairs between every two floors, square or round. There are also long ramps, grand flights, pool ladders that go on up
through the ceiling, shafts of water to swim, crawlspaces in the slab, light wells and working lifts. Some ways only go down: slides, waterfalls, and holes over deep water.

**Atriums.** About one region in twelve is open through two to six floors, with galleries round it on each, and you can hear the other floors through it. There's one with diving
platforms whose boards bend, one with stopped escalators, one full of narrow bridges, a staircase of pools, a wall of falling water, a spiral stair round a lit column of water, and a mosaic
too big to see from the ground. More common are the tall halls: pool halls with balconies, aqueducts, stands that rise into the floor above, and a hall where the slides come out of the walls.

**New places on every floor.** High up: a rooftop under painted sky, a fountain plaza, a still hall of columns, a greenhouse of plastic palms, a splash pad.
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

**What's been left there.** Towels, bags, shoes, clocks, signs, cleaning carts, toys, things at the bottom of the pools. Bags, shelves and
bins can be searched once. Radios, taps, showers and telephones work.

| | |
|---|---|
| ![](samples/poolrooms_maze/maze_passage2.jpg) | ![](samples/poolrooms_maze/maze_junction.jpg) |
| ![](samples/poolrooms_maze/maze_showers.jpg) | ![](samples/poolrooms_maze/way_catwalk.jpg) |
| ![](samples/poolrooms_maze/scene_mid_job.jpg) | ![](samples/poolrooms_maze/scene_shoes_outside.jpg) |

**Rare areas.** Some parts are like nothing else in the maze. You'll know when you find one.

Every region of every floor leans towards one kind of room. The common ones are pool halls, flooded halls, courts with sunken pools, ring tunnels and barrel vaults. Rarer:
sculpted terraces with arched alcoves, light corridors with windows in the walls, narrow pool corridors, split-level channels,
tiled corridors, stepped basins, pillar forests, lap halls (one in three is a competition hall with stands) and bathhouses.
Rarest: the drained pool, the long lane, the children's pool, the wave pool, the mint rooms with their green haze, and the
infinity view. Bright, open kinds are commoner high up, and dark, flooded ones low down.

**The way out** is a **manhole** up a ladder on the main floor, in one region out of every 64. Right-click it to climb out.
(`/backrooms locate poolrooms manhole` finds one, for operators.)

How many floors there are (`floors.count`, 4 to 8; a world keeps the number it started with), how common atriums, big and small areas and each kind of place or way are (`floors`), whether ceilings may drip (`noDrips`), how the maze is made (`maze`),
how much is left lying about (`objects`), the single main floor from before (`"layout": "v3"`), the open floor from before the maze (`"layout": "v2"`) and the old layout (`"layout": "v1"`) are in `config/backrooms_poolrooms.json`. A change only affects ground nobody has been near yet.

#### Older ground: the five levels

Poolrooms explored before the redesign stay exactly as they were, and this is how they are laid out.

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

### Fittings

The poolrooms have their own fittings (all indestructible, all in the creative tab):

* **Pool Jet Buttons**: stainless plates with a red push button, on the walls beside the
  pools. They press in with a clunk and spring back. *Nothing happens.* (Almost always.)
* **Pool Thermostats**: white-and-teal waterproof units, rare. Press one for the water
  temperature: 82°F, nearly always.
* **Pool Drains**: round slotted grates at the bottom of the deeper pools.

![](samples/58d_fixtures_pool.jpg)

## The Parking Lot

**The Parking Lot** (once called Level 1; the people who live in it call it **the Habitable Zone**) is an endless garage of bare concrete, eight floors deep. It has a small, steady supply of electricity, a small, unsteady supply of everything else, and, for the first time since you fell through a floor, other people.

*In a world you already have, everything you've built or been to stays as it was: the new Halls begin where the old garage ends.*

- **Floors.** Eight of them, **A** at the top down to **H** at the bottom, and the pillars say which you're on. The further down, the more of the lights are dead. There are switchback **stairwells** all the way through, **ramps** you could drive a car up, and by some of the stairwells a **lift** that works: press the button and wait.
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

**Ambience.** Every sector has its own air: the tubes' buzz and the ducts in Aquila, a huge airy hum and rafters creaking in Gild, a low note going round the vaults in Gothic, the construction site in Ouroboros, old wood and a slow music box in Fabled, and birds in the Garden, which say the same thing every time. The Corridors are close and dry, and your own footsteps are loud in them.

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

## The Fisher Mill

A dark, abandoned flour mill on the other side of a Level 0 wall. In about one section of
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

- **Mills are rebuilt in Beta 1.3**, from photos and videos of a real one. A mill already in your
  world stays exactly as it was; new ones are the new kind.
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

### Ambience and dust storms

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

**Motion** is one big, quiet town of cream houses with brown roofs and white fences, and past its last street, round green hills that never end. Everything looks hand-made, like felt, clay and painted card on a stop-motion set. While you're there, a home-video camera's date stamp sits in the corner (the time of day, and a day in June 1994).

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

## The Dreamworld

`backrooms:dreamworld`. Nothing lives here: no creature spawns, no weather, no ceiling, a bright day that never changes, and a gentle breeze for a sound.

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
Papers lie flat on the ground now and then (take one by using it): the Dreamworld's own, written by people who disagree about it.
It has its own blocks (turf, walls, roofs, glass, seats, sofas, plants, lamps and more), all indestructible except what you build yourself.

**Worlds made before this version:** the first time you open one, its Dreamworld is cleared and built fresh, once. Anything built or left in the old Dreamworld is lost. No other level is touched.

`/backrooms go dreamworld` (operators) takes you there; `config/backrooms_dreamworld.json` holds its numbers.

## The Collective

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
| The void | No floor: bridges with railings across a grey fog, and towers rising out of it from the bottom of the world; nothing hangs in the air |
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

## The Reality Displacement Device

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
turning against each other, light strips chasing round and clamps locking in), and the rift as a round window. A **power regulator**
touching the frame; a **control assembly** and the **computer** (a tower case) within 4 blocks of it; a **generator** and two
**electromagnetic towers** joined to the regulator by **floor wiring**. The computer checks the build and tells you exactly
what's missing or in the way and where. The machine runs at the tier of its weakest part, so you upgrade it by swapping parts;
parts two generations apart won't work together.

**The electromagnetic towers.** Field generators four blocks tall: a steel plinth with its junction box, a mast with
struts, a copper coil stack, and a crown with warning lamps and an emitter. One must stand **each side of the ring** (within 3
blocks of it) and be **wired to the regulator**. Running, their three copper field rings turn about the mast (faster the harder
the machine is driven), the lamps blink amber (red when it's overdriven or the field's wrong), the emitter glows with the field,
sparks spit from the crown and **arcs** crackle across to the ring.

**The cradle** (optional). Eight **Ring Frame** blocks (4 from iron ingots and iron bars) on the floor, four in front of the ring
and four behind it, under its lower curve (the columns either side of the walkway through the opening). When all eight are in,
the cradle locks together like the ring: the blocks hide, and the machine draws a curved steel cradle hugging the ring's lower
half front and back, with ribs down to the floor, braces through and plates bolted down, in the ring's tier (rusty scrap,
riveted steel, white precision steel). A ring in its cradle is held steadier: **a quarter fewer malfunctions** (on top of the
Reliability module) and a little more stability. DIAGNOSTICS counts it (n/8) and says where the rest go.

**Floor wiring.** Thick cable that lies on the floor and joins up with its neighbours (corners, tees and crossings) and with
whatever machinery it runs into: generator, regulator, towers, computer. Three looks: black **Insulated Cable**, yellow-and-black
**Hazard-Sleeved Cable** and grey **Braided Armoured Cable**; they all carry power the same. (The old pipe cable can't be crafted
any more; any already built still counts.)

**The research computer.** The computer interface is now a **computer tower** (beige, industrial grey or white, by tier) with a
**cassette drive**; set a **Research Monitor** (a chunky beige CRT) and a **Research Keyboard** by it and click either to switch it
on. It boots (memory test, the link to the device, the tape drive), then shows its desktop: an old operating system with program
icons, windows you can drag about, minimise and close, a taskbar with a START menu and the programs open, and a tray with the
power lamp, the link to the device, its field and a clock; scanlines and a slow roll on the glass. Its programs:
- **RDD CONTROL**: the **ON/OFF switch**, the **POWER** slider (0 to 120%, past 100 is overdrive) and the **FIELD** slider (0
  to 100%), with the field the power wants; stability, electrical input, the generator's buffer, temperature, the link to the
  towers and generator; **EMERGENCY STOP**; and a way into the diagnostics. It works from the keyboard too (**O** switches it,
  up and down move POWER, right and left move FIELD), and says so under the switch when it's waiting: no power set, or a stage held
  short of the power it needs to go on.
- **CASSETTE BURNER**, **CASSETTE INFO** (see [Cassettes](#cassettes)) and **DIAGNOSTICS** (the frame, the towers and their
  wiring, the generator, heat, coil sync, the destination, everything wrong with the build, and the experiment log).

Everything on it comes from the machine, on the server, so every player sees the same state, and everything you set goes there.

**Running it.** Fuel the generator by hand (crouch to put in a stack), switch it on and set the power (switched on with no power
or field set, it starts at full power with the field matched). **The power decides how far
it goes**: 0% is off; at low power (1 to 33%) the towers and coils come up (initialisation and coil synchronisation: sparks at
the coils); at medium (34 to 66%) the rift forms (dimensional instability: the opening shimmers yellow, lights and redstone
nearby spark; then rift formation) and holds there; at high (67% and up) it **opens**. Turn it down and it falls back to the stage
the power allows (an open rift collapses). **Match the field to the power** (the field it wants is shown): the further off it is,
the less stable the rift, the more it glitches, and the likelier it is to fail; badly off for a few seconds, it **tears itself
apart**. **Overdrive** (past 100%) runs it hot and fast, glitching and arcing wildly. The **rift** is a window of shifting yellow,
pale to gold to amber, torn by bands that jump sideways, flickering and sparking; switched off, a faint ghost of it still
flickers in the ring. Walk through.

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

**Upgrade modules** (two per machine, fitted by using them on the computer tower): activation speed, rift duration, power
efficiency, reliability.

**Research.** You can't craft a tier's parts (or its materials) until you've researched it: use its **schematic** on a
**research computer** and stay close while it reads (tier 2 needs tier 1, and so on). Schematics, lab reports and
experiment logs lie on **lab benches**, and **terminals** are still logged in:
- tier 1 in the **abandoned laboratories** of Level 0 (two benches, a terminal and a research computer in each);
- tier 2 at **research sites** in the Fisher Mill's control rooms and offices;
- tier 3 in the **classified facility** inside some of the Potholes' hollow obelisks, with **containment units** holding the
  **Reality Fragments** the advanced parts need.

**Recipes for the installation** (they need **rudimentary research**, like the tier 1 parts): 8 Insulated Cable from 6 dried kelp
and 3 copper ingots (8 cables round a yellow dye make the hazard-sleeved, round an iron ingot the braided); an Electromagnetic Tower
from redstone lamps, a lightning rod, copper blocks, a block of redstone, iron blocks and cable; 4 Ring Frames from iron ingots and
iron bars; a Research Monitor from smooth sandstone, tinted glass and redstone; a Research Keyboard from stone buttons, smooth
sandstone slabs and redstone.

**Materials** (all crafted, except Reality Fragments): Reinforced Alloy (iron + copper), Circuit Board (copper, redstone,
gold, green dye), Rubber (dried kelp + slime), Advanced Circuit (circuit boards, gold, quartz, glowstone, diamond), Anomalous
Alloy (reinforced alloy, an amethyst block, an ender pearl). Every part has its own recipe (the recipe book shows them);
all the numbers are in `config/backrooms_rdd.json`.

### Building one: the blueprints

The **RDD Build Guide** (a book: book + redstone + iron ingot, or from the Backrooms tab) has these blueprints in it. Every
tier is built the same way; only the parts change. All three below were built exactly as drawn and checked by the game.

![Tier 1 blueprint](docs/rdd/rdd_tier1_blueprint.png)

1. **The ring.** An upright 9 x 9 ring: 27 Frame Casing, a Displacement Coil on each of the four diagonals, the Reality
   Core at the top middle. The middle (37 blocks) stays clear: you walk through it. It can face any way; you can sink its
   bottom row into the floor.
2. **Power.** The Power Regulator against the ring; the Generator near it, joined to the regulator by floor wire.
3. **Towers.** An Electromagnetic Tower on each side of the ring, no more than 3 blocks out, both wired to the regulator.
4. **Control.** The Control Assembly and the Computer Tower within 4 blocks of the ring; a Research Monitor on the
   computer and a keyboard beside it.
5. **The cradle (optional).** Eight Ring Frames, on both faces of the ring beside its second row, under columns 2, 3, 7
   and 8: a quarter fewer malfunctions.
6. **Run it.** Fuel the generator, click the monitor, and in RDD CONTROL switch on, raise POWER (stages at 1, 34 and 67%)
   and match the FIELD to it. DIAGNOSTICS says what's missing. Parts must all be one tier, or one apart.

| Tier 1 (scrap) | Tier 2 (reinforced) | Tier 3 (precision) |
|---|---|---|
| ![](docs/rdd/rdd_tier1_built.png) | ![](docs/rdd/rdd_tier2_built.png) | ![](docs/rdd/rdd_tier3_built.png) |
| ![](docs/rdd/rdd_tier1_from_above.png) | ![](docs/rdd/rdd_tier2_from_above.png) | ![](docs/rdd/rdd_tier3_from_above.png) |

Tier 2 and 3 blueprints: [tier 2](docs/rdd/rdd_tier2_blueprint.png), [tier 3](docs/rdd/rdd_tier3_blueprint.png).

## Cassettes

**Blank Cassettes** (dark plastic, two reels, an empty label) are crafted (2 from black dye, an iron nugget, string and dried
kelp) or found: about **one container in 25** in the backrooms (supply boxes, rusted chests, Momo's den, the Parking Lot's
crates and lockers, Motion's cupboards, the obelisks' reliquaries, camp stashes, lost property, The Collective's stashes) has a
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

### Rare tapes

Four songs are only ever found on tapes, and only very rarely: one container in a thousand has one of them,
*Christian Dior Denim Flow* (Kanye West feat. Kid Cudi, Pusha T, John Legend, Lloyd Banks & Ryan Leslie), *LIKE THAT (Remix)* (Ye),
*Armed & Dangerous* (King Von) or *Too Hood* (Gucci Mane feat. Ciara), worn and faintly hissing like every found tape. Each has
a shell and label of its own (denim blue; black and red; camouflage and orange; dark green and gold).
Play *Too Hood* over Level 0's PA (in an intercom input panel) and, one time in three, Momo comes to listen. She stands
in plain sight, at least five blocks away, does nothing to anyone, and nods her head to the beat while the lights pulse
with it. When the song ends, or the tape comes out, she's gone.

### Papers

A hundred and twenty papers turn up in containers (one in nine), each about the place it's found in: the Department of
Spatial Research's reports from Level 0, the Fisher Mill, the Potholes, the Parking Lot, the poolrooms, Motion and the
Collective, and the journals and letters of people lost there, which don't always agree with them. About Momo, nobody
agrees on anything. Right-click one to read it.

**Stories.** Eight of them come in parts, found one at a time on the levels where they happened: *Ruth's Diary* (one
wanderer, level by level), *Night Shift, Station 4* (a technician watching the cameras), *The Cartographer* (someone
trying to map it all), *Letters to Theo* (a mother looking for her son), *The Lifeguard's Log*, *Field Recordings*
(tapes of the crying), the *Project Threshold Files* (the Department, from its founding to its fall) and *The Momo
Inquiry* (four interviews, four answers). The rest fill in the Department's hidden history, Momo's story and every
level's. The papers you've read are remembered (through death too); reading a story's part tells you which part it is,
and `/backrooms papers` shows how many you've read, how far through each story you are, and what's left on each level.

**Beta 1.2** adds 300 more, in the Studio, the poolrooms, the Office Floors, Liminal Home, the Basement and Water
Damage. Five of the new stories come in parts: *The Assistant* (somebody looking for reel nine), *The Leak* (a pool
repairer following the water down), *Temp Work* (two weeks, light admin), *House Sitting* (it's only for the weekend) and
*Notes on the Stairs* (two people leaving each other notes, one floor apart).

## The Lattice, Oosna and the clock guys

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
- **Underneath** are the tunnels, with their maintenance workers and guards, and under those **the Works**: the machinery that
  turns all of it. Some of the wheels cross the walkways. They keep time, so watch one before you walk.
- **At night** the lamps are lit, doors are locked and curtains are drawn. The police will ask what you're doing out. Nobody will hurt you.
- **If the tower strikes thirteen, get inside.** Shut the door.
- **If Momo is already hunting you** when you go through the crack, she may come after you. The townspeople run and the police go for her.

There's a way up the tower, and more than one thing in the town is kept locked. Somewhere out past the wall, under the ground, there is said to be another way
home.

**Older worlds:** the town replaces the one from Beta 1.1.1 once, the first time you load the world. Anything built or left in the old
one is gone. The Clockwork Ring no longer opens anything.

### Baylin's goods

**Baylin** is a trader who very rarely turns up in Level 0. He sells a bottle of almond water for two emeralds, four a day, and a few other things two a day.

**Hemp and vaping** (a rewrite of the Nirvana mod, with new art and sounds): hemp grows from seeds into a crop; hemp cloth makes 17 colours of burlap and woven burlap; weed buds fill joints, pipes and a bong; a THC block puffs out a cloud of Peace when lit; and a vape set (distillate, 510 carts, battery, pen, dispo cart, fourteen 3D Geek Bar flavours with a live puff and battery screen) gives a short Buzz. Everything is in the Backrooms creative tab and craftable; there is also a minecart that carries THC. The only way to find any of it in the world is to trade with Baylin.

## Creatures

### Momo

> **Classification:** Euclid · **Threat:** High · 150 HP · 1.5 blocks tall · speed 0.32 ·
> 8 damage · notices you from 45 blocks · follows you up to 60 blocks

A plucked bird that something has given a woman's head. The face is long, sallow and filthy: huge bloodshot bulging eyes in
black sockets that have run down her cheeks, each looking a little wide of the other, two holes where a nose would be, and a thin smile that runs
up to her ears. Lank wet black hair hangs in strings down her front. There are no arms, only a hunched, bare body on two scaly
legs with long black claws. Now and then she looks different: about one Momo in twenty has one of her two older looks (see `look` below).
She moves in jerky stop-motion, twitches violently, and every so often
snaps her head around like an owl. She lives in the backrooms (Level 0 and the Fisher Mill), and turns up now and then. She is not a
normal hostile mob. The first time she only watches; after that she hunts more and
more often, so whenever you see her you can't tell which it will be. **Hit her and she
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

#### Her mind (Beta 1.0.01)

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
three minutes later, and she comes to hunt. Framed photographs of her hang on the walls of the Collective's tunnels (in
about one tunnel cell in five, and one cell in twelve of the main level's wards, institutions and concrete halls; one picture in two hundred is the one with her tongue out), and printed pictures of her are
taped up in the Fisher Mill's basements: strike one and someone cries, and she will come the same way. And in the
Collective, every five to fifteen minutes, someone is crying somewhere far off, behind the walls: one of six recordings
(quiet sobbing, crying between breaths, broken whimpering, someone trying not to be heard, harder crying that slowly dies
down, and crying so faint it's almost the room tone), muffled by distance, echoing down long corridors and a little
corrupted, like a bad tape. It's never the same one twice running, it always comes from somewhere you can't see, and now and
then it's faintly in two places at once. Her old wail is still among them, now and then.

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

Every 20 seconds, each player in Level 0 or the Fisher Mill gets a roll (`spawnChance`, 8%; a little higher deep inside a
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

#### Momo's Sounds 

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
  (`volume * (0.35 + 0.65 * near)`) [DEFAULT]. A `DECEPTIVE` Momo waits longer the more encounters you have had.
* **Mimicry:** she keeps a log of what players near her did (doors, switches, the water cooler, steps on each floor, an
  outlet's squeak, a word typed, a cough when hurt) and plays back her own *synthesised* copy of it, almost right,
  ending in a bird click or a breath. A small hurt sound is logged as a cough and a chat line as a "hm?" [DEFAULT]. With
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

### Her phone

If the **Mobile Networks** mod is installed too, Momo can text you. Nothing changes without it (the mod only *suggests* it, never needs it). Tested with Mobile Networks 5.25.0 for Minecraft 26.3 (`5.25.0+fabric.26.3`); its 26.4 version does not work here.

- She appears in Messages as **momo**, with her picture, and her first text includes her number, (131) 513 1519. She can be texted in the backrooms, and in the overworld only once a Reality Displacement Device has opened a rift in that world. She makes first contact only in the backrooms, and only rarely: after something with her, or very occasionally out of nowhere.
- She writes in lowercase, short and odd and sometimes sharp, from a large written bank of lines (no AI). She answers what you write: names of places, begging, her den, her pictures, insults, questions about who she is. Every text tells her roughly where you are; several in a row make her curious. If you lie about where you are, she remembers, and after a couple of lies she stops believing you.
- She also texts when you are hurt, near death, after you die, and late at night. Now and then she brings up what you wrote to a friend in your own chats (never anyone else's, never operator or bank messages). Turn that off for yourself with `/momo phone privacy on` (no operator permission needed). In multiplayer, very rarely, a text can appear to come from a friend.
- **Nothing can be ordered in the backrooms.** Manny, trapeatzbeatz, DoorDash and the shops do not work there, and nobody from the phone mod will come.
- Server settings are in the `phone` section of `config/backrooms-momo.json` (`enabled`, reply speed, first-text chances, `swearing`, `gore`, `fourth_wall.*`, `named_players`, `read_chats`, `friendImpersonation`, `lateNight`, `blockOrdering`). Extra lines of your own go in `config/backrooms_momo_custom.json` (an example file is written next to it); her picture can be replaced with `config/backrooms_momo_avatar.jpg`. Commands (operator): `/momo text <player> [situation] [kind]` and `/momo phone text|reveal|forget|reload|status`.
- Her profile picture is a photo of the *Mother Bird* sculpture by Keisuke Aisawa (Link Factory).
- She sometimes calls instead, and sometimes leaves a voicemail, which arrives written down. She can go quiet for days. Her messages aren't always clear.
- **Her messages make noise** where you stand, and you may not be the only one who hears it. **Sneak and use the phone** to switch it to silent and back; everyone sets their own.
- She has opinions about a lot of music, games, shows and everyday things, but only if you bring them up.
- Not working yet: photos in chat (her selfies and photos), texting numbers, audio messages and calling her back. These need changes to the phone mod's own screen.

### The Bacteria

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

**Both entities spawn only in Level 0, never in the poolrooms.** Config: `config/backrooms-bacteria.json` (base stats, hearing
scale, spawn distance and rate, how long it listens, notices, searches and idles, the behaviours, mimicry, mould, nests, the
voice's pitch and loudness spread). Spawn egg in the Spawn Eggs tab. Operators: `/bacteria spawn [hunt]`,
`/bacteria debug [on|off]` (shows each one's state, suspicion and what it believes), `/bacteria nest [clear]`.

### Still Lifes

People, or nearly. They stand in Level 0 and in the Abandoned Studio dressed for the office, for the stage or for no place at all. Every
stitch of their clothes is right. The rest looks as if somebody made it from memory, out of putty: an arm down to the floor, a head on crooked, a
face where the eyes don't agree. **No two are ever the same.**

They never speak and never breathe. What you hear is cloth, a buckle, a shoe on the carpet. The room gets a little quieter near one.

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

### The others

- **Momolings**: Momo's young, in her den in the Fisher Mill's basements (and out of loose outlets in Level 0).
- **The Fisher Mill Lifeform** and **the blob**: in the mills' basements (see [the Fisher Mill](#the-fisher-mill)).
- **Smilers** and **the workers**: in the Parking Lot (see [the Parking Lot](#the-parking-lot)).
- **The Animations**: in Motion, by night (see [Motion](#motion)).
- **Oosna** and **the clock guys**: see [The Lattice, Oosna and the clock guys](#the-lattice-oosna-and-the-clock-guys).
- **The Lodger**: in Level 0's ceiling (see above).
- **The Collective** has no creatures, yet.

### The Lodger

Something lives in Level 0's ceiling tiles. Every so often (the first time 5-10 minutes in, then every 8-15 minutes; never in creative) one appears on the ceiling about seven blocks off, clinging flat to the tile, and shadows you. It is a starved, damp-paper-grey thing with too many joints, long fingers pressed on the ceiling, a narrow head and a long neck that turns almost all the way round. It crawls one limb at a time, feeling the tile with its fingertips. It works in **Level 0 and the Studio**, anywhere the ceiling is drop-ceiling tiles.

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

### Death jumpscares

When a creature kills you, you see it do it, in the room where it happened. There is no red screen and no picture stuck over the game: you die at once, but the death screen waits a few seconds while your view is dragged round to whatever got you, from where it really was. Then a hard cut to black, a moment of silence with your ears ringing, and the death screen. Your things lie where you fell, as always.

Every killer has a scene of its own and no two are alike: where it comes from, how your view is moved, what reaches you first, the light, the sound and the ending all differ. They last between about one and a half and five seconds. **Momo** has three, and so do the **Animations**; the **Momolings**, the **Bacteria**, the **Animated King**, the **Robo-Men**, the **Deathmoths**, the **Fisher Mill Lifeform**, **the blob**, the **Smilers**, the **Still Lifes**, three kinds of **Partygoer** and the **dust storm** in the Parking Lot have one each. So does nearly everything secret that can kill you. The police and soldiers of the Clock Dimension have none, and neither do the Ouroboros workers.

Other players nearby see it too: the creature doing it on the spot where you stood. Only your own view is taken.

### Low-sanity jumpscares

Under 25 sanity you start seeing something that isn't there. Usually it's Momo; about 3 times in 10 it's whatever hunts on the level you're on.

- **Mostly a glimpse:** she stands far off, near the edge of what you see, for under a second. Look straight at her and she's gone. Sometimes there's a single breath.
- **Sometimes steps come up behind you,** and then a breath. Turn round within a second and there's a face.
- **About 1 time in 10, the whole thing:** you're grabbed, exactly as if it were real, and then you're standing in the empty room with your ears ringing. Never twice running, never while something real is near, and it doesn't hurt you.

At 25 the next one comes after 30 seconds to 2 minutes; near 0, after 15 seconds to 1 minute. None in creative or spectator mode.

### Jumpscare settings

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

## Staying alive: sanity, light, camps and items

**Sanity** runs from 100 down to 0, shown on a meter on screen while you're in the backrooms. It drains slowly in
every level (fastest in Momo's den, slowest in the poolrooms), faster in the dark, near Momo, the Bacteria, the
Lifeform and the Animations, and while sick; it recovers outside the backrooms. **Almond Water** gives 35 back (Almond
Milk 20, a Picnic Basket 15). As it falls: below 70 you feel uneasy; below 45 your thoughts won't stay still; below 35
you see Momo where she isn't, now and then; below 20 the dark closes in and the room swims; at 0 it hurts you. Below 25,
her face jumps out at you on your screen. **Thirst** in the Parking Lot is its own bar (see there).

### Flashlight and lantern

- **Flashlight** (found now and then in Level 0's supply boxes). Right-click to switch it on or off. On, it lights where you point it, up to 24 blocks ahead, and along the way. The battery lasts about 10 minutes of light (the bar under it); when it runs flat it switches off. **Batteries** turn up in supply boxes too (and the Fisher Mill's chests): sneak and right-click the flashlight with one in your inventory to put it in. **Animations hate real light:** one caught in the beam for two seconds shrieks, gives up and comes apart like old film.
- **Old lantern** (found in the Fisher Mill's rusted chests). Hold it, in either hand, and it lights all round you; it never runs out. You can also set it down like a block.

Minecraft doesn't light the world from what you hold, so an unseen light follows the beam and your hands about, put down and taken up as you move; any left behind go out by themselves a moment later.

### Camps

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

### Items

**How they're held.** Seen from outside: the boombox is carried in both hands in front of you, a lit flashlight is aimed ahead
in both hands, the taped spear is levelled like a spear; the Walkman sits small in the hand.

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

## Rifts: the old way in

Before the Reality Displacement Device (Alpha 1.14 to 1.15.02), the way in was an **Electromagnetic Sensitive Block**. It can't be crafted any more, but rifts already open in a world still work. It was crafted like this:

```
I C I      I = iron ingot     C = copper ingot
A R A      A = amethyst shard R = block of redstone
I C I
```

It was set down where there's room above it, and give it a redstone signal (a lever, a button, a block of redstone beside it). It shorts out with a crackle and is gone, and where it stood there's a **rift**: a thin, jagged crack in the world, three blocks tall, glowing light blue, humming. (It faces you: the crack runs across the way you were looking when you placed the block. If there isn't room for three blocks of it, the block just fizzles.)

Step into it. From the overworld (or anywhere outside the backrooms) you come out in **Level 0**, and **one block in the backrooms is twelve blocks out here**: a rift opened at x 1200, z 1200 comes out near x 100, z 100. A rift opens on that side too, behind you, and the two are joined: step back in and you're home. Build one inside the backrooms (any level) and it leads back out to the overworld at **twelve times** the distance. The scale is for rifts only: every other way in and out works as before.

## Commands

Anyone can use:

| Command | What it does |
|---|---|
| `/backroomshelp [commands\|levels\|creatures\|survival\|items]` | The commands, and advice on the levels, the creatures, staying sane and the items, with a random hint |
| `/backrooms where` | Which level you're in (and in Level 0, the section and its theme) |
| `/backrooms papers` | The papers you've read: how many, how far through each story, and what's left on each level |

Operators only:

| Command | What it does |
|---|---|
| `/backrooms` | Noclip: drops you into a random part of Level 0 (built first if need be) |
| `/backrooms exit` | Back to where you came into the backrooms from |
| `/backrooms go <level> [place]` | Straight to a level (`level0`, `poolrooms`, `deep_pools`, `parking_lot`, `fisher_mill`, `potholes`, `motion`, `dreamworld`, `collective` ...), or to a place, room or stair inside it, such as `poolrooms walkway` |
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
| `/backrooms reset confirm` | Wipes every backrooms level clean (everyone in them is sent home first); they're rebuilt fresh as people go back in |
| `/backrooms clock` / `clock time <hour>` / `clock thirteen` / `clock resident <name>` | The Clock Dimension (spoiler): what time it is there and how many live there, set the time, start the thirteenth hour, find somebody |
| `/momo ...` | Spawn, reset or reload Momo (see her config); `debug`, `trigger rare\|small <name>`, `forget` |
| `/stilllife ...` | [Still Lifes](#still-lifes): `spawn`, `preview`, `sheet`, `list`, `reload` |
| `/bacteria spawn [hunt]`, `debug [on\|off]`, `nest [clear]` | Spawn one of the Bacteria; show what each one is thinking; record or forget a nest |

## Config files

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
| `config/backrooms_rdd.json` | The Reality Displacement Device: timings, power, heat, malfunctions, misfires, research time |
| `config/backrooms_basement.json` | The Basement (spoiler): the share of each district kind, lamp and rotten-patch rates, how often the stairs lead back to Level 0, how many workshops and closets |
| `config/backrooms_collective.json` | The Collective: sector style weights, landmark and hazard rarity, stairwells, camps, notes |
| `config/backrooms_clock.json` | The Clock Dimension (spoiler): how long its day is, how many people are about, how often the thirteenth hour comes, standing, police, soldiers, the Works |
| `config/backrooms_site_audio.json` | The Ouroboros Sector's construction-site sound: volume, how busy, range, muffling, voices, workers |

Each is written with its defaults the first time the game starts.

## Blocks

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

## Ambience

* **Level 0:** the hum of old lamps, near and far, swelling and sinking against each
  other; now and then something a long way off, or something shifting above the ceiling.
  The carpet is damp underfoot. Water coolers, televisions, radiators and the odd
  washing machine can be heard when you come near one, and failing lights stutter.
* **Poolrooms:** a deep, heavy, near-silent wash with cavernous reverb, water
  lapping against tile and slow ethereal drones, plus drips and sloshes echoing far off.
* **The Fisher Mill:** a big empty building, mostly quiet, so each sound stands out. Wind humming low over the
  open tops of the silos; old timber creaking every 15-40 seconds; water dripping; a loose sheet of metal rattling when the
  wind gets under it; pigeons up in the beams; now and then a long gust. Something falls far off every
  minute or three (a steel door, a bolt going down a stair, a plank, a sheet of roof). And rarely, every 3-8 minutes, something
  worse. The doors, chests, switches, coal, fires and the scale all have sounds of their own.

* **Momo's den:** close, soft and airless. The hoard settling and shifting, drips into mud, the shelves creaking; every minute
  or two a worn music box plays part of a little tune, with teeth missing and its spring running down; every
  couple of minutes someone hums the same tune, badly, breathing in the wrong places; the nest shifts, she clucks softly to
  her young; and every few minutes a slow breath right behind you. It starts as you step in among her
  things and fades back to the mill's when you leave.

Ambience fades between levels as you walk. All sounds are synthesised by
`tools/make_ambience.py`, `tools/make_mill_audio.py`, `tools/make_momo_voice_sounds.py` and `tools/make_bacteria.py`.
* **The Parking Lot, the poolrooms, Motion and the Potholes:** each has its own; see their sections.
* **The Collective:** a dry hum in corridors, a long hollow drone in the great halls, the buzz of tubes in the
  institutional wing, drips, distant clangs and booms, concrete creaking, air in a vent; near-silence in the dark.

## Building and testing

```sh
./gradlew build                 # the mod jar, in build/libs/
./gradlew runClientGameTest     # the in-game tests, with screenshots (needs a display, or xvfb-run)
```

Everything is drawn and synthesised by the scripts in `tools/` (textures, models, sounds: NumPy and Pillow, and ffmpeg
for audio). The Ouroboros Sector's construction-site library is `tools/site_audio/` (`build_library.py` writes it, `check_library.py` checks levels, clipping, loop seams and the distance variants, `spectrograms.py` draws the pictures, `previews.py` makes listening reels). The in-game tests (`src/gametest/`) build every level in a real world and walk through them: Level 0 old and
new (connectivity over many plans, every kind of space, floors, stairwells), the generators, Momo and the Bacteria, the
poolrooms, the Fisher Mill and its basements, the Potholes and their storms, Motion, the Parking Lot, camps, rifts, the
intercom, the Reality Displacement Device (recipes, research, building, 1:12 travel both ways, malfunctions) and The
Collective. Screenshots go to `build/run/clientGameTest/screenshots/`.

## Credits

The Parking Lot's Habitable Zone (its sectors, its crates, its Corridors, its Garden, its distances and its settlements) is built on ideas from [Level 1](https://backrooms-wiki.wikidot.com/level-1) on the Backrooms Wikidot wiki, by its authors there, shared under [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/). The words, the people, the groups' names, the textures and the models here are the mod's own.

Level Fun, the Partygoers and the Partypooper come from the Backrooms wikis' community stories, which are shared under [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/). Everything written, drawn and heard in ours was made for this mod; no text was copied.

The look of Level 0's *Open* style is inspired by Kane Parsons' Backrooms films. Nothing in it is taken from them.

Special thanks to 6Bit Calvin, Lank, Kalcifer, Lemon, Kia, JK, Jake, AderSeek and Faye.
