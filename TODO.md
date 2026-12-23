# TODO: unfinished and planned work

Companion to `HANDOFF.md` (the full context: §10 partial, §11 planned, §12 limits, §14 open questions). Update this file at the end of
every significant task. **Items marked ❓ need a decision from the author first; do not choose for them.** The Collective items
carry spoilers (🔒).

## Floors, stairs and creature contact (19 Dec, local, uncommitted): what is left

- [ ] The Studio's new rooms, posters and song (23 Dec): nothing heard by ear; not tried with two players or on a dedicated server; the horde's speed (5.2 blocks a second) and damage (5) are guesses to play against.
- [ ] `StudioThingsClientTest` failed once in four runs on 23 Dec ("still in the ring": the figure in the tape room was still there 2 seconds after being looked at), with another test running beside it. Find out if it is only the test.
- [ ] Endless upper floors (built 22 Dec, `Level0UpperClientTest` passes): hand-play a long walk upstairs; a Backrooms Generator used upstairs still builds the main floor, not the one you're on.
- [ ] Atriums (built 19 Dec, `AtriumClientTest` passes): look at a photo; the pool is a dead end (ladder back up only, no door into the lower floor); only one per section tested; the void is dark apart from wall lights.
- [ ] ❓ Landings every 2 blocks were chosen; I built every 4 (a landing every 2 would make the stairwell 30 columns long) **[DEFAULT]**.
- [ ] ❓ The author said the Basement (both versions), Water Damage, the Studio, the Red Street and the Hollow Suburb are "inside the same dimension" as Level 0 and then answered "keep them in Level 0, fix something else" without saying what.
- [ ] Look at photos of the new stairwell landings and an upper floor in a real world (the generator test's own photos show a death screen); measure how long a section with several floors takes to build.
- [ ] Moods per floor are finishes, lights and odd rooms only; no per-floor sounds or fog.
- [ ] Docs: README (floors, arrival, split levels) not yet updated.

## 0. Open from the 8 Dec bundle

## The Bacteria rework (14 Dec, local): what is left

- [ ] **Listen to the Bacteria's sounds** (never heard): far howl, hunt howls 1-3, growl, mimic cry, knocks, scrapes, breath. Judge by ear; tune `tools/make_bacteria_sounds.py`.
- [ ] ❓ **Model:** the author asked for "exactly like my photos"; it is close, not exact (stiff boxes, dark head). Ask whether to smooth the limbs / enlarge the head.
- [ ] World noise sources not wired: boombox, Walkman and tape (24-32), furniture, Water Damage collapse, Lodger, Studio feedback, momolings (only the player's own sounds, howls and mimicry emit).
- [ ] Rerun the rest of the regression suites after the rework (Rdd, Collective, Baylin, Nirvana …); Bacteria tests, Jumpscare, Momo, Vitals, Level0V3 and Pool were rerun and pass (Pool flaked once on a water check: `water is loose on the floor`).
- [ ] Measure the server tick with five hunting again after the model/voice work (stage 1: 1.82 ms average); the repetition run over a long session.
- [ ] ❓ Version number/name for this update; `mod_version=beta-1.2` still names the jar. Delete the GitHub release `Beta 1.2` and tag `beta-1.2-wip` by hand (the session got 403).
- [ ] `dist/…beta-1.2.jar.zip` is 103.6 MB, over GitHub's 100 MiB limit (untracked 14 Dec).

## the Level 0 update (built 11 Dec, local, not pushed): what is left

- [ ] **Geek Bars (built 14 Dec, local):** play them; read the 50 papers in `tools/stories_weed.py` (never read by the author). **Not built from the supplied Smoking Mod jar (asked 14 Dec, not yet decided): the placed bong's potions (the placed bong itself is built, 16 Dec), Reefer mob, Jam music disc, Peace banner pattern, Bliss Bloom, hemp crate/burlap colours check.** Vending machine, Smoke Shop Generator and Mevius were refused for the backrooms [ANSWER 14 Dec].
- [ ] **Listen to Momo's new sounds** (never heard): breath, clucks, each floor's steps, the seven moods, the mimic copies, muffled/ring, the crying. Tune by ear; `/momo debug sounds all`. ❓ questions (a)-(e) in HANDOFF §14 (version number, keep old crying as classic, momolings/jumpscare use new set, config version).
- [ ] Tests: `ClockNightClientTest` flakes under load. Listen to the Wallflower and Baylin sounds.

- [ ] Nirvana (built 12 Dec, local): hemp comes only from Baylin (author's answer 12 Dec); unbuilt parts still open: Reefer mob, music disc, painting, banner patterns, brewing recipes; Baylin's prices are [DEFAULT]; listen to the 6 new sounds; THC is not set off by neighbouring fire (this version has no fire hook), only flint and steel, fire charge and redstone; check the deerstalker's worn texture in a real client; every number (hits, charge, durations) is a [DEFAULT].

- [ ] Baylin: (voice lines added 12 Dec; add more if the author sends them; ask the suburb spawn rate (1 in 1000 per 10 s is my default), stock (4 a day), and whether he is secret.
- [x] Beta 1.2 named "The update that probably comes before the fisher mill update" [ANSWER 22 Dec].
- [ ] Sound: all of it is synthesised and wired but NEVER HEARD (`tools/make_beta12_sounds.py`; the sandbox cannot play audio); listen and judge. (Tapes through the desk and the waterlogged intercom are now built, also unheard.)
- [ ] Studio: speakers turning to face you, `/backrooms locate studio|exit` (and the pit), "bottomless" on any lowest-floor pitfall. (Done 12 Dec: stage-door stair and hatch, wall niches, wrecked mirror copy, feedback squeal.)
- [ ] Unheard: the new Lodger/Wallflower move sounds, the audio test. LodgerClientTest's "no Lodger could be placed on the ceiling" can still appear in some generated worlds.
- [ ] (Lodger reworked 12 Dec: model, sounds, avoidance rules; still to do: a floor shadow, a visibly lifting tile, hear/see it in a real client; see CHANGELOG; rates are [DEFAULT]) Break Room events, perception events (chair moves, pillar straightens, Dead Lights go out), comfort settings, multiplayer pass, the Showroom catalogue, pathfinding tests, 
- [ ] Water Damage: soaked boxes only. (Done 12 Dec: bedrooms, rubble, empty coolers, rotten floor patch, waterlogged intercom, arrow-change event, drips, bottled floodwater with Hydrolitis.)
- [ ] Exit: the white flash, hear the wind (synthesised 12 Dec; thirst refill done 11 Dec), a rate check over many sections, the "deeper" fake (Water Damage stage 4 / the Studio).
- [ ] Level 0 stairs: hand-play the Studio stair, the crawl ledges and the upper-floor stair; ❓ should the Studio move into the Level 0 dimension; upper floors are old-style plans, not V3 (V3 upper floors later); push the 26.4 port (asked, not answered).
- [ ] locate groups built (`locate level0 rooms|stairs`, `locate levels`); `go level0 rooms|stairs` works too; `go levels` does not exist. Hand-test `locate level0 <room>` building outward in a real world.
- [ ] Red Street: red fog, a car that passes unseen, houses that move between loops.
- [ ] Re-run the whole gametest suite and the Full Backrooms Generator 5x5 timing (about 75 s) before any push.

- [ ] **Furnished rooms (built 11 Dec, not pushed; version not named):** hand-play them (seen only in test stills); warm tungsten ceiling lights (the video's look) were NOT done, the lights are the usual white panels; the video's bicycle was left out; rooms are sparse in places (large rooms hold a few pieces); the piano makes no sound (❓ author did not choose "plays notes"); the mint frame is frame-only. ❓ Rebuild of explored sections is not done (CLAUDE.md §1/§7). ❓ README versions row and `mod_version` once the author names the version.

- [x] 🔒 Clock Guy redesign done 9 Dec (see CHANGELOG); not seen walking in real play.
- [ ] 🔒 Clock Dimension (first version done 9 Dec): decide in 1.1.01 or 1.2 what the clock guys do, what else is on the plane, whether the crack is one-use, thirst there, a way to see the dimension from outside, the real hum loop; hear all the new sounds; hand-play the chest, crack and way back.
- [ ] 🔒 Oosna: hand-play the den and hear the sounds; add the two papers once the author gives the go-ahead and a place; ❓ dialogue on right-click; ❓ whether the door should open for anyone; ❓ whether to slim the Wallflower's limbs and head.
- [ ] 🔒 Hand-play: Oosna vs Momo fight (does it look right, is 6 damage / 7-block range fair?), the loose Lattice sheets, `/backrooms locate oosna`; only simulated in gametests, sound unheard. ❓ should crawl holes built before the Landmarks record be scanned for?
- [ ] 🔒 Hand-play the 11 Dec Oosna changes: listen to the new sounds (synthesised, never heard), judge the 6 blocks/s run and the reaching tentacle (numbers are [DEFAULT]).
- [ ] 🔒 Hand-play Oosna's reach, walk and run (only seen in stills), and the new blue-crack RDD portal in a real ring; check the tentacle curl from above.
- [ ] 🔒 **Oosna and the Clock Dimension (decided 9 Dec, not built):** he follows you through the crack (out of the cage, within about 30 blocks); a small tier-free 3x3 Clock RDD there; portal opens in the overworld at 1 block : 25 blocks; with an RDD built and him in the Clock Dimension he comes through and raises hell (hunts players, grabs/kills mobs, breaks blocks except obsidian, crying obsidian, bedrock, reinforced deepslate and alloy blocks, fires/lightning/sound); unstoppable except by a sealed room of those blocks. ❓ Clock RDD look, cost and activation still to settle with the author.
- [ ] ❓ Where are the "holes in ceilings and walls by the exit of each zone" (Collective)? The author has not said; the stairwell shell checked clean.
- [ ] Wallflower: real sounds (placeholders now), maybe a reveal tell; old one-block trees in built cells.
- [ ] Hand-play the exit doors, trees, jumpscares, tab layout and the Wallflower.

## 1. Beta 1.1 "Days before Fisher Mill Update" (decided; not started; **start date cancelled 8 Dec**)

**8 Dec: the scheduled start is cancelled. A new Motion prompt was merged into the 3 Dec brief (see `HANDOFF.md` §13, update of 8 Dec). Entities: 3 Dec list plus Smilers. A plan for the Motion rebuild is awaiting the author's go-ahead.**

Work starts **Tuesday 8 December 2026, 09:00 US Pacific.** The scheduled task `trig_01Gj68YnQ8c9zkCRGhMpi549` fires then. The full brief and every
decision are in **`docs/plans/days-before-fisher-mill-update.md`**: read it, do not rebuild it from this list. Nothing below has been started.

- [ ] Inspect the existing Motion (`level94/`); post an implementation plan; ask about anything the plan does not settle.
- [ ] Fetch the three official Level 94 Wikidot images into `references/level94/canon/` with credits (the sandbox may have no network: ask the author to upload them if so).
- [ ] **Motion rebuilt fresh** (old Motions are wiped): Main Town, Endless Hills, the Floating Castle on a transparent mountain that **fades in as glass within ~30 blocks**, castle interior as a bright fun-house with an animation studio and a miniature of Motion, its own day/night cycle (siren-pole music by day, none at night), synchronised in multiplayer.
- [ ] **Weather:** Clayfall (blue clay-like droplets) and Snowstos (hazardous snow-like fall, status effect and visual warning); both uncommon.
- [ ] **Entities:** Robo-Men (by day turn you back at the gate: a warning, then a hit; at night leave refugees alone unless you touch protected things), the Animated King (the trial; **failing = death with a jumpscare**), Male Deathmoths. Not this update: Skin-Stealers, Hounds, Death Rats.
- [ ] ❓ Smilers in Motion at night: the brief says "(Smilers also)"; no answer confirmed it.
- [ ] **The smaller ideas** (the brief lists 11; the plan says ten): bell rung twice (she follows that player everywhere); 🔒 the Collective's plaza grate leads to a new small flooded under-plaza level; the castle dinner table's place card with your own name; floor-dependent room tone in Level 0; rare "wrong" rooms; a door with your house number (from the world spawn, once per world); 🔒 an eighth sector code on no wall, reachable by the survey notes' clues; the Department's last broadcast (PA, once per world, never repeated); footsteps that change with the floor; very rare muffled music through walls in Level 0; breathing in the Parking Lot's vents.
- [ ] Send photos at each stage; ship as **Beta 1.1** (README versions row, `CHANGELOG.md`, `gradle.properties`, jar `.jar.zip`); ask before pushing to `main`.

## 2. Verify and decide (open from Beta 1.0.02)

- [ ] **Confirm in real play** that the research computer UI buttons work and that walking into the open RDD portal teleports (reported failing 5 Dec; fixed and gametested in 1.0.02; the author has not confirmed).
- [ ] ❓ **Tier 1 Unstable Reality Core needs Anomalous Alloy**, which needs tier 2 and tier 3 research. Intended, or use the amethyst-block version the author declined? Survival-test the first-RDD path.
- [ ] ❓ **RDD destinations** beyond Level 0 (+ the Collective misfire) for tiers 1 and 2: "I'll let you know." Also whether to build tier 2 destination calibration and tier 3 exact selection.
- [ ] ❓ **Creatures** for the Parking Lot, poolrooms and the Collective: awaiting the author's ideas.
- [ ] ❓ **Ouroboros sound:** real recordings (the "Mix of both" answer) were never supplied; people sounds were removed on request.
- [ ] ❓ Put *Furnished Dead End* back on the PA?
- [ ] ❓ Rights for the three other commercial tape tracks (only *Christian Dior Denim Flow* had an explicit "bake it in anyway").
- [ ] ❓ Is SURVEILLANCE the approved tenth rare encounter (THE REFLECTION was skipped)?
- [ ] ❓ Boombox radius 24 is a default; confirm or change.
- [ ] ❓ 🔒 `/backrooms go` tab-completion still lists `collective`; hide it? And the README intro's "an impossible concrete megastructure" above the spoiler divider, and the 1.0.02 version row that names the Collective?
- [ ] ❓ Should `HANDOFF.md` (which spoils the Collective) go to `main`?
- [ ] ❓ Was a written Collective design document ever approved?
- [ ] ❓ Was the Fisher Mill Lifeform made faster ("faster later")? Code speed is 0.30 against Momo's 0.32.

## 3. Housekeeping
- [ ] Freezes left (23 Dec): waking in Level 0 after dying in the backrooms, rifts, RDD doorways and doors between levels still build at once; move them to `Ahead.when` too. Building a section itself still takes a fraction of a second in one tick.
- [ ] The author's "fat minute" for a new world was never reproduced: needs their `latest.log`, render distance and mod list if it is still slow.

- [ ] **README stale lines** (list in `HANDOFF.md` §12, Appendix B): atrium weight, stockroom rate, Momo config table, Momo's opening description, the mill's "1.35x", painting rate, perception intervals, "ten encounters", the intro's Collective hint, the 1.0.02 row's date, and the 1.0.02 row naming the Collective (spoiler leak). Fix with the author's say-so.
- [ ] Git tags: the user pushes `alpha-*` and `beta-1.0` from their machine; GitHub's tags may still point at old commits. Add a `beta-1.0.01` and `beta-1.0.02` tag locally if wanted.
- [ ] Delete the empty untracked directory `src/main/java/net/lal/backrooms/mill/`.
- [ ] Check `dist/` zip size before the next release (about 96.2 MiB now; GitHub limit 100 MiB).
- [ ] Old Collective void sectors (built before 1.0.02) keep their tunnels; an operator can `/backrooms reset confirm`. Only act if the author asks.
- [ ] `RddClientTest` ~6% flake: find the cause if it ever blocks a release.
- [ ] Update the field-guide archive for Beta 1.0.02 if the author asks.
- [ ] Never-played multiplayer: run with two real clients when one is available.

## 4. Ideas the author raised but did not schedule

- Level 1 creatures ("I'll tell you to make it when I come up with an idea").
- Collective entities ("let me decide which entities and hazards belong here").
- Poolrooms creatures ("Not now").

## 5. In progress / specified (8 Dec)

- [ ] 🔒 **The Lattice**: waits for the Dreamworld. See `docs/plans/the-lattice.md` (note text, trapped-player rules and spoiler status still open).
- [ ] **Motion rebuild (in progress, 8 Dec):** answers recorded (HANDOFF §13). Done: the pit to the Dreamworld; the transparent mountain fade (not the walk up it; fog hides the castle from afar); the two-floor fun-house (fixed layout, static miniature); very rare house exits (Parking Lot and poolrooms only); Motion's own day/night clock. The fun-house is underground (ladder shaft). Robo-Men at the gate and the Animated King with his trial, Male Deathmoths and Smilers at night, Clayfall and Snowstos (done 8 Dec; weather is particles only). **Not started:** Animated King, Deathmoths, Smilers, Clayfall/Snowstos, wiping old Motion cells, tilted houses round the pit.
- [ ] Dreamworld tree canopy still blocky; old Collective one-block trees show half a tree.
- [x] **The Dreamworld built (8 Dec):** 8 areas, slits, fall, hole to Motion, custom blocks, test. **Still to do:** the entry hole in Motion (waits for the Motion rebuild), per-area biomes/fog, distant mountains, debug area line, hear the new breeze loop, play it by hand; **comfort rework done 8 Dec** (see CHANGELOG; still open: bigger glass pavilion, furniture, real Bliss hill), release as **Beta 1.1 "Days before Fisher Mill"** (version, README row, jar); 31 reference screenshots saved in `references/dreamworld/` (all areas and the pit; only the Sky Platform walkway itself is missing); open: spoiler status, Motion-rebuild ordering, Momo, name vs old "Dreamed Hills".
- [ ] **Motion rebuild**: plan posted 8 Dec; awaiting the author's go-ahead and four answers.

- [ ] **The Lattice (built 8 Dec, partly):** done: route, dimension, black block, trapping, wind. Left: the ten-page note (draft awaiting the author's approval, `docs/plans/the-lattice-note-draft.md`) and where it sits; the black block's emissive glow; unheard sounds; a config; README row at release ("a secret level", above the divider is fine but not in `/backroomshelp`).

- [x] More papers: about 15 per level (not the Lattice), 8 Dec (done; see CHANGELOG).
- [ ] Lattice note: the rewritten ten reports in `docs/plans/the-lattice-note-draft.md` await approval and a placement (ask the author).
- [x] Thirst and stamina bars in every backrooms level (8 Dec; see CHANGELOG).
- [ ] Decide whether the Lattice needs a way to drink (trapped players get thirsty and hurt; ask the author).

- [ ] Wallflower: decide whether to slim limbs and head further (asked, unanswered).

- [ ] **Update 1.1.1 (Clock Dimension papers):** the 50 papers are written and placed (see CHANGELOG); left: the author reads and edits them, the version bump to 1.1.1, the jar, README row, and the push (the author will say when).
- [ ] **The Clockwork Suburbs** (Beta 1.1; plan and decisions in `docs/plans/clockwork-suburbs.md`; stages 1-9 built, see CHANGELOG): visible work, panic visuals, cars, a fuller military network, cul-de-sacs (square, not curving), photo-style blocks (procedural) and the Clock RDD / Oosna overworld raid / containment are built (9 Dec, see CHANGELOG). Left to do: tuning of [DEFAULT] numbers, hand-playing it, a real end-to-end sealed-room containment test, true curving cul-de-sacs, cars off the grid, rebuilding old cells with the new blocks, CLAUDE.md §6 (are Lattice/Oosna/clock guys secret?).


- Release size: the the Level 0 update zip is 103,638,833 bytes (98.8 MiB), only ~1.2 MiB under GitHub's 100 MiB limit. `tools/shrink_textures.py` palette-reduces the 95 large PNGs (run it after the `make_*.py` generators and before `gradlew build`); it saved 14 MB. Next release needs more savings (smaller wallpaper textures, or drop old tape audio).

- Smoking Mod: Jam music disc and Peace banner pattern still open (the Reefer is cancelled; bongs wait for weed). Basement passages are short (thin walls); consider thickening wall masses if longer ones are wanted.


## New Level 0 areas (20 Dec, local, uncommitted): what is left
- [x] Attic: pressed-tin ceiling, skylights and green columns done 20 Dec (the skylight is a lit texture, not real sky).
- [ ] A photo of the attic that shows the slope from the side.
- [x] Store: purple-grey carpet done 20 Dec.
- [ ] Store: the clothing racks are plain steel shelving.
- [ ] Walk-test the new rooms by hand; measure build time of the large auditorium and mannequin zones.
- [ ] Decide whether the new areas belong in the README (they are not mentioned yet).
- [ ] Merge the Studio, Basement and Water Damage into the Level 0 dimension (answers recorded 20 Dec, not started).

## Same-dimension merge (20 Dec): what is left
- [ ] Look at photos of a stairwell (foot, middle, head), the deep-pit landing and the Basement/Water arrival.
- [ ] Per-band fog (the bands share Level 0's fog now).
- [ ] Check that old worlds with builds above -64 load after the `min_y` change.
- [ ] Rerun the whole suite.

## Deep Poolrooms redesign (20 Dec)
- [x] Stage 2 groundwork
- [x] Stage 3 shapes and look, first pass (see HANDOFF 21 Dec); waiting for author review
- [ ] Stage 3 leftovers: full rings, bell arch, round spiral stair, ring ceilings, caustic on/off setting, hidden glow block for the generator
- [x] Stage 4 family 1: classic pool halls (first pass; arched waterline openings, raised walkways, sunlight patches still to do)
- [x] Stage 4 family 2: round-pillar floods (first pass; true curved river edges, steel ladder, sunlight patches still to do)
- [x] Stage 4 family 3: ring tunnels (rough: stepped circle; true ring pieces still to do)
- [x] Stage 4 done (families 7-11 and the floor-plan lore areas, first passes; see HANDOFF). Left over from it: [ ] curving light corridors and the grey variant, [ ] water curtain and the red stain (dark deep), [ ] fittings and moving parts of the lore areas (stage 6), [ ] plant rooms, service tunnels, undercrofts, deep basins, glass floor, mezzanines (stage 5), [ ] side-by-side photo comparisons for every family. (old line follows) Stage 4 families 7-11 (family 5, terraces: first pass with alcove arcade, no slab fascias or spiral stair; thin panels still to use in vault ribs and window frames; family 6, mint rooms: first pass, fog tint not judged) and the lore areas (family 4, vaults: first pass done, needs light and a look)
- [x] Stage 5: floors under and over the deck, ways between, manhole, glass floor, stain (first pass; see HANDOFF 22 Dec)
- [ ] Stage 5 leftovers: grates over the undercroft, a test that old cells are never written into (the main-floor `dark` area is gone, 22 Dec)
- [x] Thin slabs on terrace steps and vault ribs (22 Dec, `PoolThinClientTest`). [ ] Still wanted: thin window and partition frames [ANSWER 21 Dec].
- [x] Fewer halls, more pools (23 Dec, `PoolMaze.pools`)
- [x] Great pool halls, about a quarter of the ground (23 Dec, `GreatHalls`)
- [ ] Next: stage 6, fittings and items [ANSWER 22 Dec]; ask the design questions first.
- [ ] Stages 6-8 (fittings, sound, README/screenshots)

## Beta 1.2, still to come (all four 22 Dec prompts go in 1.2)
- [x] Momo: relationships, gifts, mentions, calls, silences, buzzing, typing, broken messages (22 Dec, uncommitted)
- [x] Studio redesign, steps 2 to 10 (22 Dec, uncommitted)
- [ ] Studio, not tested: a dedicated server, a second player (tapes sent to them, the figures with two people in a room), any sound by ear
- [x] Studio: the author's first tape is in the local run folder only, and found and played by the game (22 Dec)
- [ ] ❓ Older models use `"shade": false` (263) and per-face `light_emission` (11), which Minecraft 26.4 ignores: lamps, skylights and rifts are duller than meant. Convert to `shade_direction_override` / element `light_emission`? (Changes how approved areas look.)
- [x] Poolrooms maze, enclosed spaces, 20 one-of-a-kind areas, objects and sound (22 Dec, uncommitted) [ANSWER 22 Dec]
- [ ] Poolrooms maze, not tested: any sound by ear, a player on a dedicated server (it starts without errors), two players
- [ ] ❓ The 1.2 jar is 121 MiB and GitHub's limit is 100 MiB: make it smaller (music, block textures), or publish it as a GitHub release file instead of in `dist/`?
- [ ] Momo, not tested: a dedicated server, two players at once (jealousy, other people's phones), Simple Voice Chat; nothing heard by ear
- [ ] Momo, blocked by the phone mod: calling her back, audio under a voicemail, photos in a flood, replies from the easter egg numbers, blocking her

## Momo's phone (Mobile Networks), brief in the author's uploads
- [x] Investigate the jar; plan shown; pictures converted (avatar, close-up, tongue)
- [ ] Doorway selfie (author to send)
- [x] Groundwork: optional loading, hidden contact, first text, no-service delivery, RDD flag, tests with and without the phone mod
- [x] Line bank, replies, first-text triggers, hurt/death/late night texts, chat quotes + privacy, friend texts, `/momo text` and `/momo phone`
- [ ] Blocked on the author (phone mod limits): photos in chat, texting numbers (her number, 2813308004, 6789998212), voice messages, block/delete (typing indicator and calls built 22 Dec)
- [ ] Line data (all of momo_phone_lines.md), moods, replies, special messages, calls, config, commands, ordering block, README, changelog

- [x] Still Lifes (Beta 1.2): built 22 Dec
- [ ] Still Lifes: try with two real players and on a dedicated server (impostors, skins sent by the server); listen to the 9 sounds
- [ ] Office floors: the author will add them later (22 Dec); Still Lifes then use `spawn.office`
