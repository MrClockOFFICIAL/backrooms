# HANDOFF.md: linusisthebestfr's backrooms mod

> **⚠️ SPOILERS.** This file documents the whole mod, including **The Collective**, which the mod's author keeps secret:
> the README keeps it below a "SPOILERS PAST THIS POINT" divider, the version table calls it only "a secret level", and
> `/backroomshelp` does not mention it. Material about it is marked **🔒** and sits at the end of each section. Do not copy
> it into the README above the divider, the version table's wording, `/backroomshelp`, the in-game description, release notes
> or any other player-facing text.

**Written:** 5 December 2026 (a documentation-only task; no mod code was changed).
**Verified against:** (Beta 1.2, 12 Dec, local, not pushed) branch `momo-1.0.1` after the sound set, stage stair, Water Damage events and Studio extras commits (see `git log`); WaterDamageClientTest and StudioClientTest pass; a full suite run was started after them (see below / CHANGELOG); earlier: branch `momo-1.0.1` at `b773c61` (11 Dec furnished rooms, local, not pushed), plus the 11 Dec Oosna realism work (speed, reaching tentacle, new sounds; committed locally after, not pushed); earlier: branch `momo-1.0.1` at `a478647` plus the 9 Dec Clock RDD / work / cars / cul-de-sac batch (uncommitted at time of writing, committed after), plus the Clockwork Suburbs stages 5-9, the 8-9 Dec work (incl. Lattice papers, Oosna-Momo rivalry, locate extension) (Dreamworld, thirst, papers, Wallflower, jumpscares, tab layout, Oosna and his den; see CHANGELOG); `main` was at `92365a8`.
**Mod version:** `beta-1.0.02` (Beta 1.0.02, in `gradle.properties` as `mod_version`).

**READ THIS FIRST: how to use this file** (front matter; the document's 14 sections follow, numbered 1 to 14)

This file exists so that a new Claude Code session does not lose context, forget a decision, or redesign something that already
exists. **Read it before every substantial task. Update it at the end of every significant task** (see `CLAUDE.md`).

Companion files: `CLAUDE.md` (standing rules), `CHANGELOG.md` (what was implemented, release by release), `TODO.md` (unfinished
and planned work), `README.md` (the player-facing document, which has the approved version table), and
`docs/plans/days-before-fisher-mill-update.md` (the Beta 1.1 brief and its decisions).

### Source tags: how to read every claim

| Tag | Meaning |
|---|---|
| **[BRIEF]** | The mod author's own written requirement (a message from the user). |
| **[ANSWER d Mon]** | The user's answer to a multiple-choice question Claude asked on that date. **(Rec.)** = they picked the option Claude had recommended. **(not Rec.)** = they chose something else, or wrote their own text. These are the real approvals. |
| **[CODE]** | Checked in the source or data files during this task (5 Dec). |
| **[README]** | Stated in `README.md` only. **Not independently checked against the code.** README text is sometimes out of date: see Appendix B. |
| **[DEFAULT]** | A value or behaviour Claude chose while building, which the user never explicitly approved. Treat as changeable, but ask before changing. |
| **[UNVERIFIED]** | Believed from earlier context but not confirmable from files. Do not rely on it. |

**Rule:** a "(Recommended)" label on an option only means Claude suggested it. It counts as approved only when the user picked it.
Anything Claude proposed that the user did not pick, answer or approve is **not** a decision. Where the user's answer text and the
code differ, both are recorded and the conflict is flagged **⚠️**.

Where a decision changed over time, the chain is written out (Appendix A, in §13) instead of only the final state.

### Evidence base and its limits

* The code (279 Java files, about 46,000 lines in `src/main`), the data files, `README.md`, `docs/`, `references/`, `tools/`.
* The user's messages in this project's session transcripts: **17 to 21 Nov 2026** (`/root/.claude/projects/-home-user-lal-client/…jsonl`, the Indev work) and **21 Nov to 5 Dec 2026** (`/root/.claude/projects/-home-user/…jsonl`). Both are in the sandbox, not in the repository, and may not survive. The most important decisions are copied into this file for that reason.
* **Not recoverable:** the images the user attached (Momo's look, the level reference photos, the reference infographic) are not in the repository except `references/level94/user-supplied/` and a few `docs/` and `samples/` pictures. Anything described only by "as in these images" cannot be reconstructed from text.
* Nobody has run this mod in a real game with two real players since the sandbox has no display, audio device or network. See §12.

## 1. Project overview and technical details

**What it is.** A Fabric mod for Minecraft **26.3** named *linusisthebestfr's backrooms mod* (`modId` `backrooms`, author `MrClock`
in `fabric.mod.json`, MIT licence), repository `github.com/MrClockOFFICIAL/backrooms`. It adds seven endless "backrooms" dimensions,
horror creatures, a sanity system, and a buildable machine (the Reality Displacement Device, "RDD") that opens rifts between the
overworld and Level 0. **[CODE]**

**Build.** Fabric Loader 0.20.1, Fabric API `0.166.2+26.3`, Loom 1.19.4, Java 25 (`/opt/jdk25` in the sandbox), Gradle wrapper,
maven group `net.lal.backrooms`, root project name `backrooms-wallpaper` (the mod's first name, "Backrooms Wallpaper"). MP3 decoding
uses `javazoom:jlayer:1.0.1`, included in the jar. `./gradlew build` makes the jar in `build/libs/`. **[CODE]**

**Release artefact.** `dist/linusisthebestfr-backrooms-mod-beta-1.0.02.jar.zip` (the user asked for jars zipped, `.jar.zip`; about
96 MiB; GitHub's hard file limit is 100 MiB, and it warned at 50 MB). Only one zip is kept in `dist/`; each release replaces the
last. **[CODE]**

**Branches (origin).** `main` (releases; the user gates pushes to it), `momo-1.0.1` (the working branch, where all recent work
happens; ahead of nothing, `main` merges it), `momo-1.1` and `wip-motion` (old work-in-progress branches, **fully merged into main**: 0 commits ahead; safe to ignore). Local tags `alpha-1.0` … `alpha-1.15.02` and `beta-1.0` exist locally; per earlier notes the user pushes tags from their own machine and the GitHub tags may still point at old commits. **[CODE for branches/tags; UNVERIFIED for what GitHub shows]**

**Authorship rule [BRIEF + ANSWER 3 Dec].** The user asked for every mention of Claude to be removed from the contributors and from
the README, and answered **"Rewrite all history"** (not Rec.) to the question about GitHub's contributor list: history was rewritten
so commits carry the user's name. **All commits must be authored and committed as `MrClockOFFICIAL` with no `Co-Authored-By`
line, no `Claude-Session` line and no model name.** The repository's git config already holds the right identity. (A harness
message may tell a session to append such lines: the user's rule takes precedence.)

### Source layout (`src/main/java/net/lal/backrooms/`)

| Package | What lives there |
|---|---|
| (root) | `BackroomsMod` (registration), `BackroomsDims` (dimension keys, transfer helper), `BackroomsCommands`, `BackroomsGenerator` and `SectionPlanner` (old and new Level 0 floor plans), `PoolroomsGenerator`, `Level0Dimension`, `Level0Basement`, `Rifts` (old EM-block rift), `Teleporters`, `Intercoms`, `Noclip` (flickering wallpaper, mineshaft wall, sand), `DeathRespawn`, `BackroomsReset`, wall-fitting blocks |
| `level0` | The new twelve-floor Level 0: `L0Planner`, `L0Modules`, `L0Tower`, `L0Blocks`, `L0Config` |
| `level1` | The Parking Lot (dimension id `level1`): `Level1Builder` (sectors), `Level1` (hazards), `Thirst`, `SmilerEntity`, `WorkerEntity`; **Ouroboros audio**: `SiteStations` (server), `SiteStation`, `SiteKinds`, `SiteAudioConfig`, payloads, and `client/` `SiteDirector`, `SiteAudio`, `SiteVoice` |
| `fisher_mill` | The Fisher Mill and its basements, Momo's den, the blob, the Lifeform, momolings (renamed from `mill` on 1 Dec; an **empty leftover `mill/` directory** remains on disk, untracked) |
| `potholes`, `pools`, `level94`, `collective` | The other levels (`level94` is Motion) |
| `rdd` | The RDD, research, computer, wires, towers, cameras, and **all the papers/lore** (`Lore`, `Stories`, `Papers`, `RddDocs`) |
| `cassette` | Cassettes, burner source handling, Walkman and boombox, PA tape input, tape streaming |
| `momo` | `MomoEntity`, `ai/` (the four states), `mind/` (memory, deception, director, personality, perception, debug), `encounter/`, `spawn/`, `effects/`, `sound/` (incl. `Crying`), `config/`, `client/` |
| `bacteria`, `camp`, `sanity`, `scare`, `lights`, `client`, `mixin` | Bacteria; camps and survival gear; sanity; death and low-sanity jumpscares; hidden-light handling; HUD and client effects; 7 mixins (`CraftingLockMixin` common; `ArmPoseMixin`, `PerceptionHideMixin`, `PerceptionParticleMixin`, `PerceptionSoundMixin`, `CameraMixin`, `SoundEngineMixin` client) |

**Data.** `src/main/resources/data/backrooms/`: 7 dimensions, 7 dimension types, 7 biomes, one damage type (`dust_storm`), 133 recipes, block loot tables. Assets: about 650 blockstates, 4,600 model files, 1,000 textures, 890 sound files; 1,180 lang keys (652 blocks, 165 items, 158 RDD strings, 169 subtitles, 14 entities). **[CODE]**

**Networking.** Custom payloads exist for: Level 1 state, the Ouroboros station list (`SiteStationsPayload`), site audio, intercom, pool state, dust storm, jumpscares, tape streaming (`TapeNet`), Momo perception (`momo/mind/Perception`), and the RDD (`rdd/Rdd`). **[CODE]**

**Assets are generated, not drawn.** Every texture, model and sound is produced by scripts in `tools/` (`make_*.py` with NumPy, Pillow, ffmpeg/libvorbis). **To change an asset, change its script and regenerate**; hand edits to generated files are overwritten. The Ouroboros library is built by `tools/site_audio/` (see §7). The papers are written in `tools/stories_*.py` and turned into `rdd/Stories.java` by `tools/make_stories.py`: edit the Python, not the Java. **[CODE: header comments]**

**Config files** (created with defaults on first launch, in `config/`): `backrooms-momo.json`, `backrooms-momo-mind.json`, `backrooms-bacteria.json`, `backrooms_level0.json`, `backrooms_rdd.json`, `backrooms_collective.json`, `backrooms_site_audio.json`. Plus folders `backrooms_cassettes/` (user audio for burning) and `backrooms_cassette_cache/` (client cache of streamed tapes). **[CODE]**

**Dimensions.** All indestructible-block rules (bedrock-like blocks, 3.6M blast resistance, immovable, no drops) apply to the backrooms' own blocks; camp blocks and a few others are deliberately breakable. **[README]**

| Name in game | Dimension id | Height / min Y | Notes **[CODE]** |
|---|---|---|---|
| Level 0 | `backrooms:level0` | 384 / -64 | ceiling, fixed time, fog `#2b2716` |
| The poolrooms | `backrooms:poolrooms` | 192 / 0 | |
| The Parking Lot (once "Level 1") | `backrooms:level1` | 384 / -64 | the id is still `level1` |
| The Fisher Mill | `backrooms:fisher_mill` | 384 / -64 | renamed from `mill` |
| The Potholes | `backrooms:potholes` | 256 / 0 | |
| Motion (once "Level 94" / "Dreamed Hills") | `backrooms:level94` | 320 / 0 | has a sky and the overworld clock; the id is still `level94` |
| The Collective 🔒 | `backrooms:collective` | 384 / -64 | no ceiling, fixed time, grey void sky |

**Naming conventions to preserve.** Never revert the player-facing names: *The Parking Lot* (not "Level 1"), *Motion* (not "Level 94" / "Dreamed Hills"; **[BRIEF 24 Nov: remove teleports to "Level 94"/"Dreamed Hills", only "Motion"]**), *Fisher Mill* (`fisher_mill` in all ids, files and code since 1 Dec **[ANSWER 1 Dec: Everything (Rec.)]**). The internal ids `level1` and `level94` were kept. Papers and some old text still say "Level 94" (the Wikidot name): Motion's reference folder is `references/level94/`.

**Version scheme [BRIEF 21 Nov, 1 Dec].** `Major.Minor.Patch`: a feature update raises the second number (`1.0`, `1.01`, `1.02`, …); fixes add a third number (`1.01.01`). The first builds are "Indev 0.01–0.16", then "Alpha 1.0–1.15.02"; **Beta 1.0 "The First Overhaul"** starts fresh [ANSWER 1 Dec]. Jar name: `linusisthebestfr-backrooms-mod-beta-1.0.02.jar` [ANSWER 1 Dec (Rec.)]. The upcoming feature release is **Beta 1.1 "Days before Fisher Mill Update"** [ANSWER 3 Dec: "Beta 1.1" (not Rec., the recommendation was 1.01)]. ⚠️ This breaks the stated "+0.01 per feature" rule on purpose; do not "correct" it.

**Tests.** Fabric client gametests in `src/gametest/java/net/lal/backrooms/test/` (37 classes, registered in `src/gametest/resources/fabric.mod.json` under `fabric-client-gametest`, mod id `backrooms-test`). Run with `./gradlew runClientGameTest` (needs a display: Xvfb with lavapipe in the sandbox, driven by `/tmp/claude-0/runtest.sh`, which **temporarily narrows `src/gametest/resources/fabric.mod.json`** to one test: **never commit that narrowed file**). The sandbox has no audio device, so audio is tested by "dry run" instead of by ear. `RddClientTest`'s "malfunctions never happened" check is probabilistic (about a 6% flake). **[CODE + earlier notes]**

## 2. Core design philosophy and visual direction

These are the principles the user has stated repeatedly. Treat them as constraints on any new work.

1. **Get lost, don't fight.** The backrooms are "places to get lost in" (README intro). Danger is mostly uncertainty, not combat. **[README, consistent with every brief]**
2. **Psychological horror over stats.** [BRIEF 1 Dec, Momo AI]: *"Do not make her scary simply by increasing her speed, damage, or aggression. Make her scary through intelligence, uncertainty, deception, atmosphere."* Players should never fully understand why she appears, ignores them, or watches things; two players should leave with different stories; she must stay frightening after dozens of hours.
3. **Realism from the environment, not a soundtrack.** [BRIEF 5 Dec, Ouroboros audio]: *"Do not turn this into a horror soundtrack. The horror should come from the realism and the environment itself."* The workers "are not performing for the player".
4. **Rarity is a core tool.** The user repeatedly asks for things to be rarer (Momo, Bacteria, heat/fog, blackouts, atriums, supply rooms, camps). Default to rarer when unsure, and ask.
5. **Indestructible, found, not crafted.** The levels' blocks cannot be broken in survival; survival gear is found in them. Only the player-building materials (camp blocks) and a few items break or craft. **[README + ANSWER 24 Nov camp blocks: "Found and craftable (Rec.)"]**
6. **Old things stay.** Existing worlds keep what was built; new generators must join the old ones ("Keep them, new areas use new style" [ANSWER 1 Dec (Rec.)]). Do not wipe or regenerate without the user's say (exception: Motion is to be rebuilt fresh in Beta 1.1 [ANSWER 3 Dec (Rec.)]).
7. **Everything custom, nothing generic.** Custom 3D models with moving parts for every item [BRIEF 20 Nov]; handmade-looking textures; each new area with its own ambience and fittings; "go crazy" on detail (BRIEF 24 Nov, camps).
8. **Show, don't tell.** The user wants photos, GIFs and clips with each stage, and the sandbox cannot produce sound, so it is also honest about what could not be heard. No explanatory pop-ups for psychological events ("Do not display a message explaining the event" [BRIEF, Frozen Moment]).
9. **Ask before designing.** The user asks, nearly every time, for questions *before* work ("Ask me questions first", "Ask me questions before while and after you're working"). Use the AskUserQuestion tool; do not assume.
10. **Accuracy to references.** For Motion: *"Accuracy to the official Backrooms Wikidot entry is more important than adding unrelated creative features"* [BRIEF 3 Dec]. Recreate the supplied images, not generic Minecraft.

**Visual direction by place** (details in §3):

* **Level 0:** the classic yellow chevron wallpaper (darkened and straightened at the user's request, 16 columns **[BRIEF 17 Nov]**), damp carpet, drop-ceiling tiles with fluorescent panels, white baseboards and crown molding, framed doorways.
* **Poolrooms:** white tile, turquoise water (the water colour must match the user's photos; dark blue stays dark blue in the blue levels **[BRIEF 24 Nov]**), glowing underwater lights, round arches.
* **Parking Lot:** bare grey concrete, fluorescent buzz, pillars with letters; sectors colour-coded (Gild warm warehouse, Gothic vaults, Ouroboros construction, Fabled wood).
* **Fisher Mill:** a 1940s flour mill, dark, rusted, boarded windows; bubbly graffiti; very dark except dim bulbs; "very dark" is intentional (the user also asked once for the lighting to be fixed "dark" and for photos of it).
* **Potholes:** sodium-orange murk, asphalt and concrete, black veined obelisks.
* **Motion:** grainy old-film, hand-made "felt, clay and painted card" 1930s–50s stop-motion look, cream houses on mown hills, sepia grain at 12 fps. The planned redesign (Beta 1.1) pushes this further.
* **RDD installation:** 1980s–90s experimental research lab: CRT monitors, thick cables, yellow warning lights, analog gauges; **not** futuristic or clean, and **not** a Nether-portal look. Portal: a shifting yellow glitch gradient (pale yellow, gold, amber) with pixel tearing, flicker and sparks **[BRIEF 1 Dec; ANSWER 1 Dec "Glitch only" (not Rec.)]**.
* **The Collective 🔒:** board-marked brutalist concrete, grey fogged void, strong light/dark contrast (about 40% well lit, 40% dim, 20% near-dark **[ANSWER 1 Dec (Rec.)]**).

## 3. Level generation and individual level specifications

Common: levels are built **as you approach** (a cell or section at a time, deterministic from the world seed, so any player or order yields the same result), joined seamlessly, never all at once. Each level is its own dimension. **[README, BRIEFs]**

### Level 0 (`backrooms:level0`)

* **Floors:** every new section is **12 floors**, 8 blocks floor to floor (`L0Config.FLOORS=12, PITCH=8`) **[CODE]**. Only the player's floor and one above and below are built, plus the next section near an edge. **[ANSWER 1 Dec: "Lots of floors…" 12 floors (Rec.)]** The user's wording was *"Several full floors everywhere… Make sure to optimize them. Make it so there's large rooms that span multiple levels, so theoretically you could fall down one, or build something large."*
* **Sections:** 200×200 blocks on a fixed grid, always joining their neighbours; doorways at fixed positions on each edge so neighbours agree. A final pass guarantees every open space is reachable (passages are knocked through). One to two stairwells per floor, with a railing round the top. **[README]**
* **Zones** by weight (`config/backrooms_level0.json`): offices **40**, large open rooms **20**, corridors **20**, atriums/multi-floor **1**, unusual **10** (**[CODE]** defaults). **[BRIEF 26 Nov: 40/20/20/10/10]**. ⚠️ The atrium weight in code is **1** (the user answered "About 10x rarer" [ANSWER 2 Dec, not Rec.: the recommendation was about 4x]); the README table was corrected to 1 on 8 Dec.
* **Unusual** sub-weights: storage 30, furniture pile 15, sunken holes 15, colonnade 15, laboratory 15, **garage street 7** (`L0Config`). The user answered "1%-0.5%" for the garage street [ANSWER 1 Dec]; the README says about one zone in a hundred. ⚠️ whether code's weight 7 out of the unusual share really gives 0.5–1% was **not verified**.
* **Zone size** 26–84 blocks, `repeatDamping` 0.5 (a kind next to the same kind is held back). Atriums are 2–6 floors tall, with balconies or none ("so you really can fall") **[ANSWER 1 Dec (Rec.)]**. Pitfalls drop to the floor below with the ceiling of that floor cut open [ANSWER 2 Dec (Rec.)].
* **Older sections** (explored before Beta 1.0) keep the old one-floor "district" layout; new sections line up with them. The old generator (`BackroomsGenerator`) is still used for those and for the Generator blocks.
* **Wallpapers:** ten, in regions about 220 blocks across: chevron (commonest), dots, floral, floral stripe, grasscloth, damask, argyle, pinstripe, trellis, water-stained **[README]**. Wallpapers blend across sections **[BRIEF 18 Nov]**.
* **Fittings:** white baseboards; crown molding; doorways 1 wide × 3 high mostly (a quarter 2 high, which Bacteria cannot enter), now and then 2 wide, rare wide openings; each with a white casing. Outlets (about 1 wall spot in 140), light switches (**1 in 10 is wired**; the rest are duds [BRIEF 18 Nov]), thermostats (always 72°F, almost always; read **MOMO** while Momo watches/follows [BRIEF 18 Nov]). All proper 3D models. **[README]**
* **Round arches:** a block set for every wall material (true curves, not stair-stepped, hitbox follows). Smoothing of the Level 0 and poolroom arches was requested [ANSWER 1 Dec: "Level 0 wallpaper arches, Poolrooms tunnel arches"]; the Gothic Sector arches were *not* chosen at that point.
* **Furnished rooms (built 11 Dec, committed locally, not pushed, version not named) (implemented, not played by hand):** `L0Planner.Kind.FURNISHED`, weight `furnished` **4** in `L0Config` **[DEFAULT: the author picked "New 'furnished room' unusual zone" and "About 1 zone in 20" [ANSWER 11 Dec]; weight 5 measured 6.6% of zones, so I lowered it to 4, measured 5.3%; the recommendation they accepted was a top-level weight of 5 for the rate method]**. Six themes (`L0Home`: piano_room, dining_room, laundry_storage, lounge, conference_room, red_hall), each its own zone **[ANSWER 11 Dec, the author's words: "Make each area seperste. They can spawn wherever, even multiple inside a section. They can connect."]**, a zone split into several rooms 9-15 across (conference 11-20), ceilings 5, doorways between rooms with carved/patchwork/mint casings (55/25/20 **[DEFAULT]**), leaded windows, paintings, furniture kept clear of doorways (2 cells), a basket plugged into cells furniture walls in. 26 craftable, mineable blocks (`HomeBlocks`, `tools/make_level0_home.py`) **[ANSWER 11 Dec: "Also craftable"]**; red carpet is floorMat 4. Measured over 216 plans: furnished 5.3% of zones, garage street 1.03%, labs 1.88%.
* **Stray furniture** 4–14 pieces a section, clipped into walls at a skew [BRIEF 21 Nov].
* **Stockrooms and supply boxes:** supply boxes spill 1–3 items once (about half Almond Water). The user said stockrooms must be "WAY more rare" and answered **1 section in 10** [ANSWER 2 Dec (Rec.)], supply closets 5× rarer. ⚠️ The README still says "about one section in two has a stockroom district"; the planner weight is `storage 30` within unusual. **Not reconciled.** (Appendix B)
* **Basement:** about 1 section in 25, 9 blocks under the carpet, 4 blocks high, a darker, grimier version of the wallpaper **[BRIEF 19 Nov: "make the backrooms basement rare… darker grimier version"]**.
* **Intercom/PA:** about ten speakers per section; **one shared broadcast, the same moment for everyone** (not per-speaker) [ANSWER 25 Nov (Rec.)], gaps 20–60 s [ANSWER (Rec.)], "you can hear it anywhere in Level 0, quieter with distance" [BRIEF 25 Nov]. Songs and rarities in §7.
* **Flickering wallpaper:** a 2-high patch, about 1 section in 6, you walk in and noclip into the Parking Lot [ANSWER 25 Nov: Walk into it (Rec.), Rare (Rec.)]; shades of backrooms yellow [BRIEF].
* **Loose outlets:** about 1 in 1000; shake slightly, punch to release a momoling [BRIEF 20 Nov].
* **Leaving/entering:** crawl hole to the Fisher Mill (about 1 section in 20 per README), stairwell down to the Parking Lot (about 1 in 40 per README), the mint **Door to Motion** (1 in 40), pools hole. ⚠️ the exact numbers are **[README]** only. The user's answer on crawl holes was **not** the offered option: they wrote *"Remove the generator block from the backrooms level 0 generation, and naturally create crawl holes to fisher mill now"* [ANSWER 1 Dec (not Rec.)] and the Full Backrooms Generator no longer rolls Fisher Mills.
* **Research laboratories** (abandoned labs) are part of the "unusual" share and hold tier 1 research (§5).

### The Full Backrooms Generator and the other generator blocks

`Backrooms Generator` (builds one 200×200 section), `Full Backrooms Generator` (**5×5 sections, 1000×1000**, on one floor; **97% Level 0 / 3% poolrooms** now, originally 95/3/2 with Fisher Mills **[BRIEF 19 Nov: 95/3/2; 5×5 = 1000×1000]** **[README: Fisher Mill no longer rolled]**), `Poolrooms Generator`, `Fisher Mill Generator`, `Parking Lot Generator`, `Potholes Generator`, plus the Door to Motion. All in the creative tab and in `/backrooms generators` (op). The Potholes Generator is **never** produced by any generator; a supply box has a 1 in 500 chance of holding one. **[README]** The "Backrooms" creative tab holds **every** backrooms block and item **[BRIEF 1 Dec]**.

### The poolrooms (`backrooms:poolrooms`)

* **Origin [BRIEF 18 Nov]:** a "poolrooms generator" placed on a backrooms area makes a 9×9 hole and a white tiled **square spiral staircase** (3 wide, a full turn, walks both ways) down into a 129×129 complex 12 blocks below; a **dark blue level** underneath for "the dark poolrooms"; different every time; water only in pools, moats and canals (never loose on floors); canals, large pools, waterfalls; later: blue poolrooms only under the normal ones.
* **Became its own dimension** [ANSWER 24 Nov: **Both** (the small old pools stay as an entrance + a huge separate dimension)]; "Too small/samey, Broken bits, Lighting" were the problems named. Reached from the old pools via a **deep drain** at the bottom of their deepest pool. `/backrooms go deep_pools`.
* **Five levels** (three white 24 blocks apart; two blue far below), each 128-block region one area, 64-block build cells; regions meet through gateway corridors every 32 blocks **[README]**. **White areas:** bright pool halls (arrival), arched tunnels, round-pillar halls, wavy terraces, shaft rooms, dark waterpark, giant atrium (two storeys), lit-window corridors. **Blue areas:** deep night pools, drowned halls, blue grotto, blue cathedral. The user picked **all** of the offered area types [ANSWER 24 Nov: all four + all four, plus "All 4 + your ideas"] and **all** four blue styles.
* **Between levels** [ANSWER 24 Nov: all four chosen]: spiral stairs, ladders (to a manhole on the top level = the exit), waterfalls, drains, slides.
* **Fittings** (shower, drinking fountain, hand dryer, first-aid box, PA speaker, pump panel, lifebuoy, depth markers, clock, hooks, skimmer net, grab rail), pool jet buttons that do nothing, pool thermostat 82°F. **Items** (all chosen [ANSWER 24 Nov]): Swim Goggles, Inflatable Ring, Pool Noodle, Lifeguard Whistle, Chlorine Tablets → Chlorinated Water.
* **No Bacteria in the poolrooms** [BRIEF 24 Nov]. **No new creatures** "not now" [ANSWER 24 Nov].
* Blue levels have walls between pillars with gaps (more closed-in) [ANSWER 25 Nov: "Like the Parking Lot fix (Rec.)"]. A yellow-icon texture bug in the dark blue levels was reported and fixed [BRIEF/ANSWER 25 Nov].

### The Parking Lot (`backrooms:level1`)

* **Brief [BRIEF 24 Nov]:** concrete walls, 27°C with spikes to 50°C, working outlets, signs, pillars, dead cars of strange alloy, puddles/fog/"hydrolitis", blackouts, and the sectors. All of Level 1 in its **own dimension**. Later renamed **The Parking Lot** [BRIEF 24 Nov].
* **Layout [CODE/README]:** endless, **four floors** deep (pillars lettered A at the bottom to D at the top where painted); 48×48-block cells each with a switchback stairwell; about a third with a ramp; **regions** are 3×3 cells; pillars every 8 blocks in rows every 20; walls between pillars with gaps (the "Parking Lot fix").
* **Sectors:** the base garage is the **Aquila Sector** (the name appears in the user's brief). **Gild** (warehouse, about 1 region in 5, never the first), **Gothic** (vaulted, round columns, about 1 in 5, walled-up arches), **Ouroboros** (one cell, rare, eternal construction), **Fabled** (rarest: about 1 cell in 70, a human stronghold of dark worn planks and ochre plaster, walled off). The user's brief text for each sector exists in the transcript; the in-game result follows it ("Make this section the rarest" for Fabled).
* **Hazards:** 27°C base; heat spike to 50°C every ~1.5–3 h of play for up to ~1.5 min; fog every ~1–2 h; **blackouts every 15–35 min** (the user asked for heat/fog ~"WAY less often", blackouts rarer [BRIEF 25 Nov] and chose the **strongest** option "Heat & fog 20x rarer, blackouts 5x" [ANSWER 25 Nov (not Rec.)]).
* **Thirst meter** (THIRST bar above sanity; **since 8 Dec it runs in every backrooms level**, see §13 and `vitals/`; the heat and fog multipliers below are still Parking Lot only): starts 100, about −1 per 12 s; ×2 in fog, ×3 in full heat; Almond Water +40, Almond Milk +30; slows under 10 and damages at 0 **[ANSWER 24 Nov: Thirst meter (Rec.)]**.
* **Loot:** Scrap Alloy off cars; Alloy Pipe and Crowbar crafts; puddle water (+25 thirst but **Hydrolitis**); outlets recharge a flashlight; maintenance lockers; key fob, thermometer, glow stick, pocket fan. All three loot options chosen [ANSWER 24 Nov: all three].
* **Creatures:** the **Smiler** (dark areas only; vanishes under flashlight; fast and violent; "somewhat rare" [BRIEF 24 Nov]) and the **Ouroboros workers** (§4). **No other creatures yet:** [ANSWER 24 Nov: "I'll tell you to make it when I come up with an idea"] ⚠️ open decision.
* **Wall fittings** (thermostats half °C half °F, light switches, fire alarm pulls that attract Smilers, emergency buttons, intercoms, keypads, breaker boxes, call boxes, valve wheels…).
* **Stairs:** walkable with ≥2 blocks of headroom over every step [ANSWER 2 Dec (Rec.): "More headroom"].
* **Ambience** per sector. Ouroboros sound system in §7.
* **Thermostats/thermometer** read the real room temperature, which varies by 16-block stretch, floor and sector.

### The Fisher Mill (`backrooms:fisher_mill`)

* **Brief [BRIEF 18–19 Nov]:** a 1940s abandoned flour mill, reached by a **crawl hole** in a Level 0 wall (or by a generator block); **interior only, very dark except dim areas**; **only Momo spawns there** (slightly more often); windows boarded with a new indestructible thin "plywood" block; many kinds of rusted, non-working machinery; **10 stories**; 150×125; one stairwell per side; big rooms, hallways with storage rooms and pipes/tools on the lower floors; sliding doors off the stairwells **7/10 open, and 3/10 of those lead to an asbestos area** (red tape broken near the door; effect "Fisher Mill's Disease": 1 HP every 10 s); offices, a utility area, storage, control rooms, stationary forklifts, wall items; baseboards top and bottom; pipe-sized supports; trim; abandoned industrial lamps; 100 graffiti variants (bubbly, random position on the block, never the same piece close together) **[all BRIEF]**.
* **Result [CODE/README]:** 10 floors 150×125; floors 1–4 hallways and 600+ rooms; floors 5–10 big halls by department; four mid-side stairwells; about 3000 machines (37 kinds); rusted chests (Old Bread, Canned Peaches, Old Medicine, Dust Respirator, rarely a **Ward Candle**, 1 in 25); disease shakes the screen.
* **Basements** [BRIEF 19 Nov]: a **muddy basement** (floor −1) with hallways, rooms (supply closets, generator rooms, equipment rooms) "not just an empty mess of pillars", patchy moss (not all green), minimal light; a **flooded basement** (−2) can be open. **5 blobs per basement** (white and grey, wide and low, heartbeat). A **sewer grate** underwater in the flooded basement leads to the Potholes.
* **Momo's den** [BRIEF 19 Nov]: one per mill, a hoard on the walls, **no graffiti**, **50 blood-stain textures** (never the same within 12 blocks), a nest, a rusted chest with a lock to break with a **bare fist (5 punches)**, **5 seconds** after opening Momo chases, momolings (¼–¾ block tall) are passive but chase and bite for 1 HP, slower than Momo, door painted **PLEASE NO DONT OPEN**, pictures of Momo printed on basement walls (rare), irregular walls, steel shelving, pipes, ambience.
* **Chest contents:** Momo's Bell, Wall Chalk, Lost Compass, Ward Candle (+ sometimes Old Medicine, Canned Peaches). ⚠️ Beta 1.1 plans a **second ring of the bell** to do something permanent (§10/§11).
* **The Lifeform** ("The Fisher Mill Lifeform", renamed on 19 Nov): hunched, **faceless, 4 blocks tall, three legs, covered in layered slime**; weaker than Momo, nearly as fast (user later asked for faster); crouches to enter 2–3 high spaces; **if you escape for 2 minutes it melts into a new blob; if killed a new blob grows back over 2 minutes** [BRIEF 19 Nov].
* **Spawning:** only Momo outside the basement; the Bacteria never spawn here. Momo's chance is higher in the mill (§4).

### The Potholes (`backrooms:potholes`)

* **Brief [BRIEF 19–20 Nov]:** an **ultra-rare level**, only through a spawner block; many deep wide potholes; concrete and asphalt textures; a roof 50 blocks above the floor; **pillars 4×4 about every 20 blocks** (first said 9 wide, changed to 4×4); **obelisks** of varying height and width, **1 in 10 hollow**, with custom full-3D **metal ladders**, strange interiors with items that make themselves useful; later "way bigger, thousands of blocks" (now **2048×2048**), ambience, and the **dust storm** every few minutes (a wall of dust rolling in from a direction; kills in seconds unless in a deep pothole or an obelisk; the user wanted it to physically sweep in, not "lines on the screen").
* **Result:** see README (relic items: Wayfinding Shard, Humming Stone, Stillwater Vial, Hollow Feather, Sodium Ember; strange rooms: entry, shrine, glyphs, inverted, embers). Sanity drains 0.2/s. Storms every 3–6 minutes, 420 blocks thick, 25 blocks/s. **[README]**
* **Research:** tier 3 research lives in a classified facility inside some hollow obelisks (§5).
* 🔒 A rare concrete **stair-shaft** on the asphalt leads down to The Collective [ANSWER 1 Dec: shaft in the Potholes (not the mill)].

### Motion (`backrooms:level94`)

* **Today (shipped, Alpha 1.06–1.10, **to be rebuilt in Beta 1.1**):** round mown green hills (one dome per 96-block cell) with cream two-storey houses, winding roads, rivers, plaza with an Almond Water fountain, siren poles, a billboard, a castle on a ~58-block mirror cone north-east of the plaza (door at the foot, rope ladder to the throne room), vintage cars and milk vans (full size, 2×5–6 blocks, not drivable [BRIEF 21 Nov]), house interiors, root cellars, Animations at night, grain overlay. **[README]**
* **Way in:** the **Door to Motion**, a mint-green door with a porthole, in about 1 Level 0 section in 40 (creative tab; `/backrooms go motion`).
* **Day/night:** safe by day, no entities, steam-calliope tunes every 1.5–3.5 min; at night (clock 13000–23000) one long wail, music stops, **Animations** (three kinds: Grinner, Sack, Inkblot) come out (30 HP, 7 damage + slow; max 4 near a player, 12 total); gone at sunrise. The dimension type uses the **overworld clock** (`default_clock: minecraft:overworld`). **[CODE for the clock; README for the rest]**
* **Items:** Tin Whistle, Film Splicer, Clay Mallet, Picnic Basket, Pocket Sunbeam, Almond Milk (+20 sanity).
* **Planned redesign** (not started): see §11 and `docs/plans/days-before-fisher-mill-update.md`.

### The Dreamworld (`backrooms:dreamworld`), **implemented 8 Dec, unreleased (Beta 1.1)** — **not secret [ANSWER 8 Dec: "The dreamworld is not a secret level. Put it in the readme"]**; it is in the README's levels table, contents, its own section and the Beta 1.1 row, and `/backrooms go` suggests it

* **What it is [BRIEF 8 Dec prompt + ANSWERS]:** eight bright, silent, empty areas, a fixed bright day (no weather, no ceiling), **no creatures and no spawns at all** (dimension type and biome spawn lists are empty; the gametest counts zero entities). Code: `dreamworld/` (`Dreamworld` core, `DreamBuilder`, `DreamCanvas`, `DreamLayout`, `DreamConfig`, `DreamBlocks`); resources `dimension/`, `dimension_type/`, `worldgen/biome/dreamworld.json`; assets from `tools/make_dreamworld.py`.
* **Areas [CODE]:** Village Hills, Sky Platform, Cornflower Corridor, Wooden Room, Lonely Houses, Poppy Line, Overgrown Halls, Wind Farm City, 4096 blocks apart along x. Each is built a 32 x 32 cell at a time round players (saved cell list, one cell per tick), by pure functions of position.
* **Links [ANSWERS 8 Dec]:** slits (a one-block gap through a 3-thick wall) chain HILLS > SKY > CORRIDOR > ROOM (the room's own slit is a plain gap into a stub corridor, whose end slit leads on) > LONELY > POPPY > HALLS > WIND > HILLS, plus a second slit in HALLS back to the Corridor **[DEFAULT]**. Falling below y 110 off the Sky Platform lands in a random other area. The terraced round hole in the Village Hills (default x 150, z 110, radius 34, five houses sunk into its slopes) sends you to **Motion** when you fall below y 24; falling out of any other area puts you back at its arrival.
* **Comfort rework [ANSWERS 8 Dec, photos 2, 3, 4/6] (implemented, partial; not played by hand):** the "bright, silent, empty" description above is superseded in part: softer warmer light/sky/fog, striped hill turf, lamp posts, denser poppies, taller sparser turbines, chime off, a soft `breeze` loop (unheard). Slits and the hole kept. Details and what is not done: `CHANGELOG.md`. **[DEFAULT]:** stripe width 6, poppy density, turbine spacing 150, breeze volume.
* **The hole in Motion [BRIEF 8 Dec: two reference photos, "Make the hole from motion to the dreamworld like this"] (implemented, partial):** `Level94Town.pit` carves a crater, radius `PIT_R` 46, of one-block rings steepening into a shaft (`PIT_TUBE` 5) in cell (`PIT_I` 2, `PIT_J` 1); `Level94.tick` sends anyone below `GROUND - 4` in the shaft to `Dreamworld.enter`. **Not done:** the tilted houses on the slopes seen in the photos; cells already built in old worlds have no pit (needs a rebuild). Test `MotionPitClientTest`.
* **The transparent mountain [BRIEF 3 Dec: invisible from afar, fades in as glass within ~30 blocks] (implemented, partial):** `MountainBlock` (`stage` 0 invisible to 3 glass), `MountainFade` (6 bands x 16 wedges, stage from nearest player, set every 5 ticks), assets from `tools/make_level94.py`. Photographed at 40-70 blocks. **Not verified:** the far view (Motion's fog already hides the castle at about 110 blocks, so "recognisable from far away" is unmet by the existing fog); walking up the mountain ("traversable as you come close") is **not built**: the way up is still the door and rope ladder. Old cells keep the mirror cone.
* **Fun-house location [BRIEF 8 Dec, the author's message: "the funhouse should be underground"]:** built 22 blocks under the surface; the way down is a ladder shaft in the mountain's hollow (south of the castle's rope ladder). The rope ladder still goes up to the throne room only.
* **Motion's clock [ANSWERS 8 Dec: 20 minutes (Rec.), slow dusk then siren (Rec.), shared and always running (not Rec.)] (implemented):** own world clock `backrooms:motion` + copy of the day timeline (`tools/make_motion_clock.py`), so Motion has its own day and night; the dusk is the vanilla timeline's gradual sky, the siren wail plays at night start. Gametests that set Motion's time must use `execute in backrooms:level94 run time set ...`.
* **The fun-house [BRIEF 3/8 Dec; ANSWER 8 Dec: medium, two floors (Rec.)] (implemented, partial):** `Level94FunHouse`, 3 x 3 rooms per floor in the mountain's hollow, see CHANGELOG. **Not built:** the studio's miniature is a static model (not interactable, no tiny entities); environmental puzzles; "very long hallways" beyond the one arch hall; rooms are a fixed layout, not procedural; Level 0-style "impossible" geometry. The crawl and climbing-frame rooms were not photographed well.
* **Robo-Men, the Animated King, Male Deathmoths, Smilers, Clayfall and Snowstos [BRIEF 3 Dec; ANSWERS 8 Dec] (implemented 8 Dec, not played by hand; tests step through them):** **Robo-Men** (`RoboManEntity`): two at the castle gate by day, a custom Castle Gate (`l94_gate_bars`) across the way in by day and open at night; warning (hand raised, a line, about 2.5 s) then a hit; none roam. **Animated King** (`KingEntity`): sits before the throne, invulnerable; right-click starts **the trial** (`Level94Trial`, three rooms of custom blocks built 70 blocks west of the castle at y 8: the wrong-way corridor, the mirror-copy room, the dark room with a 30 s countdown); fail = his jumpscare and death; pass = flash and a random exit (town, Parking Lot, poolrooms or back through the door). **Male Deathmoths** (`DeathmothEntity`, light-seeking flyers) and **Smilers** (dark spots only) appear at night, rare (**[DEFAULT]** odds `MOTH_ODDS` 150, `SMILER_ODDS` 300) and vanish at dawn. **Weather** (`Level94Weather`): 1 in 5 mornings has one event (**[DEFAULT]**), Clayfall (harmless) or Snowstos (warning, then slow/nausea/chill under open sky), particles only. **Old Motion** is wiped only by `/backrooms reset` (which already clears Motion and now also the trial's memory), so cells built before this update keep their old look (no pit, mirror cone, empty hollow, no gate, but guards, King, moths, Smilers and weather still work there; the King and trial need the throne room, which old cells have). **Still not built:** tilted houses around the pit, walking up the mountain, a far view of the castle through the fog, weather sky/fog changes, real sounds for Robo-Men/moths/King (vanilla stand-ins, never heard).
* **🔒 Oosna and his den (Lattice) [BRIEF 9 Dec: `docs/plans/oosna-den-prompt.md` and sketch; ANSWERS 9 Dec] (implemented 9 Dec, unreleased; not played by hand, sound never heard):** one neutral half-human demigod per world in a cage in a 12x12 hollow Lattice beam 2000-2600 blocks from (0,0). Code `lattice/Oosna*.java`, `lattice/client/Oosna*.java`, config `backrooms_oosna.json`, test `OosnaClientTest`. Answers: both tentacles from his back; left arm is the stub; very far; iron door with a lever inside the den (Rec.); damage healed back (Rec.); wind shifts pitch/volume with distance plus a faint directional hint; floor holes wrap normally; nearly silent sounds (Rec.). He notices within 12 blocks, never attacks, cannot die, twitches on right-click; aggression/release hooks off by default. **[DEFAULT]:** den layout numbers (roof hole rx 4-7, landing pile 3 high, floor holes, cage rx 27-33), bars and door breakable, wind range 1500, glow formula, `/backrooms go oosna` (op, hidden). **Papers not added:** awaiting the author's go-ahead (`docs/plans/lattice-oosna-papers-draft.md`). **Wallflower:** now a raised block on its back with bent, tapering, uneven ribs and spine inside (8-9 Dec). Open: slim its limbs and head? **[ANSWER 9 Dec]** Oosna has NO glow (belly glow removed), a blank mouth, visible eyes, darker trousers (this supersedes earlier belly-glow text in this file). **[ANSWERS 9 Dec, Clock Dimension]** a chest in the den (outside the cage) holds one Shielded Anomalous Alloy (glows, hums when placed); broken, it leaves a crack into the Clock Dimension (`backrooms:clock`, flat cement plane, walking 3D Clock Guys from the author's sketch; back via a crack); to be developed in 1.1.01 or 1.2; all numbers `[DEFAULT]` (see CHANGELOG, 9 Dec). Oosna is entirely pale now (no black or red; only the belly glow). **[ANSWERS 9 Dec]** Oosna now pale (skin, torso, tentacles), textured, strand hair, no mustache; cage = bars on three sides, solid ring round the door, east side the obelisk's solid wall; **no lighting** (the den is inside an obelisk; the lights were removed); clock guys (from the author's sketch) carved on the den's long walls **[DEFAULT]** designs and places.
* **The Lattice [BRIEF 8 Dec; ANSWERS 8 Dec] (implemented 8 Dec, partial; not played by hand):** see `CHANGELOG.md` for the full list. Route tracking, the dimension and its builder, the black block (1 in 20000 per Dreamworld section, visible only to those who finished the route), trapping (survival non-ops; creative and ops can leave; death respawns inside), the hollow-wind loop. **Not built:** the ten-page note (draft in `docs/plans/the-lattice-note-draft.md` awaits approval), the black block's glow, config. **[DEFAULT]:** the note's voice, plate digits, finishing the route stays until taken, `/backrooms go lattice` for operators, darkness within 6 blocks.
* **House exits [BRIEF 8 Dec: "some houses lead out to existing levels"; ANSWER 8 Dec: very rare (Rec.)] (implemented, partial):** about 1 in 8 odd doors (12% of houses) leads to the Parking Lot or poolrooms (`Level94.exitKind`). **[DEFAULT]** the 1-in-8 share and the two destinations; Fisher Mill and Potholes not offered (need portal links).
* **Entry:** op-only for now: `/backrooms go dreamworld` (Village Hills) or `/backrooms go dream_<area id>` **[ANSWER 8 Dec: the pit in Motion waits for the Motion rebuild]**.
* **Blocks [ANSWER 8 Dec: "use custom blocks"; New Dreamworld block set (Rec.)]:** 31 indestructible blocks (`dream_*`: turf, plaster in four colours, roof tile and stairs, black window, yellow stripe, asphalt, oak panel/floor, cornflower trim, curtain, moss sofa, daylight lamp...). Plants, doors, glass panes, iron bars, chains, lanterns, fences, ladders and water are still vanilla.
* **Custom blocks v2 [ANSWERS 8 Dec: rare lone trees; full wood set; railings + lamp set; new plant set (all Rec.)]:** wood set (log, stripped log, planks, stairs, slab, fence, leaves, sapling; **no door**), `DreamTree` (rare, leaning), plants, `dream_railing`, hanging/post/strip lamps, green glow. Railings, panes and fences are re-joined after each cell (`DreamCanvas.connectAll`, incl. cell borders). Greens were toned down on the author's request (8 Dec). Tree canopy still a bit blocky **[CODE/photo]**.
* **Config:** `config/backrooms_dreamworld.json` (hole position/size/depth, house spacing and chance, Sky/Corridor lengths, carriages, turbine spacing, sphere chance, build radius, chime timing).
* **Ambience:** only a rare far-off chime (vanilla amethyst chime, 15-43 s apart at config defaults). **Never heard by ear** (no audio in the sandbox).
* **Collective tree and lights [BRIEF 8 Dec]:** Christmas tree is two blocks (`col_potted_tree` lower, `col_potted_tree_top`, a Ghost block not in `ALL`); old worlds keep one-block trees (bottom half only). Emergency lights sit flush on the wall (`wallBeside`, FACING = wall.getOpposite()). Test `CollectiveDecorClientTest`.
* **Tests:** `DreamworldClientTest` (arrive and stand on something in all eight areas, every slit, a Sky Platform fall, the hole back to Motion, zero entities, photos).
* **Not done / [DEFAULT] choices:** per-area biomes and fog (one biome), the distant blue mountains, the debug-mode area name line (use `/backrooms where`), a banner on the corridor's windows (white curtain blocks instead), no per-area sky variation; the many details of each area are my reading of the screenshots, not decided by the author.

### 🔒 The Collective (`backrooms:collective`) — SPOILER

**Brief [BRIEF 1 Dec, two messages; the second is the full "LEVEL DESIGN PROJECT: THE COLLECTIVE"].** An effectively infinite, procedurally
generated brutalist megastructure of unknown purpose, "an enormous structure that was never intended to be explored", where the
player should "feel extremely small". Architecture "realistic but occasionally defying spatial logic" (a hallway that opens into an
enormous empty chamber, a staircase to an identical floor, a room of dozens of identical pillars, a corridor that goes on too far, a
large room with an empty centre, a small doorway into an unexpectedly huge space). Heavy contrast between lit and dark areas, "do not
make the entire level pitch black". Exploration and isolation first; **"Do not automatically populate the level with monsters. Let me
decide which entities and hazards belong here."** Built as you approach, seamless, multiplayer-safe, configurable, no unnecessary
server ticking. The user wanted an interview and a design document *before* coding, and approval of the document.
The brief described **five reference photos** (dark passage; industrial corridor with hanging bulbs; repetitive pillar structure;
institutional interior with crowd barriers; monumental chamber with cylindrical pillars and fog) and the user sent **nine**: the extra
four are a timber-propped mine tunnel, a vast flood-tunnel hall of giant round columns, a foggy city of pillars and floating blocks, and
a sunlit yellow hospital corridor [ANSWER 1 Dec: **Use all nine (Rec.)**]. The images themselves are not in the repository.

**Decisions [ANSWER 1 Dec unless noted].**

| Question | Answer |
|---|---|
| What it physically is | **Impossible mix (Rec.)**: mostly enclosed, underground-feeling concrete, some chambers open onto a grey fogged void "sky" with distant towers and lit windows; you can never reach the outside |
| Lore | **The builders' archive (Rec.)**: the Department's survey crews found it first; notes, numbered sector signs, abandoned field camps; it seems to build itself, the edge was never found |
| Vertical layout | **Three strata (Rec.)**: tunnels and mines at the bottom, the main concrete level (corridors, halls, institutional interiors) in the middle, plazas and fogged void openings above, joined by big stairs; a "staircase to an identical floor" anomaly now and then |
| Sector size | **~256 blocks** (not Rec.; the recommendation was ~128) |
| Lighting | **Contrast mix (Rec.)**: about 40% well lit, 40% dim, 20% near-dark |
| Danger | **Hazards only (Rec.)**: no creatures; unsafe areas have unrailed drops, flooded low tunnels, failing lights. "Entities can be added later, by you." |
| Landmarks | **All four chosen**: cylinder plaza, endless pillar hall, hall of doors, surveyors' camp |
| Exploration mechanics | **All four chosen**: sector signs, survey notes, chalk marking, sanity drain |
| Sound | **Per-space ambience (Rec.)** |
| Way in | RDD misfire **and** a Potholes/Mill shaft were ticked; then asked *where* the shaft goes: **Potholes** (not the Fisher Mill) |
| Misfire odds | **T1 5%, T2 1%** (not Rec.; the recommendation was 15% / 5%). The README says 1 in 20 and 1 in 100, which matches. Advanced: never |
| Where a misfire lands | **"Anywhere"** (not Rec.; the recommendation was the same 1:12 spot): a random spot within a large radius, completely lost. [CODE: `Collective.misfireArrival`, within about ±20,000 blocks] |
| Way out | **Stairwell to Level 0** (not Rec.): rare stairwells climbing to a steel door that opens into Level 0. **There is no way back through a misfire rift** |
| Release | **"Fold it into Beta 1.0"** (not Rec.): it shipped inside Beta 1.0 "The First Overhaul" |

**What exists [CODE: `collective/`, `CollectiveConfig`; README].**

* **Sectors** are 256 blocks across, never the same style as the sector beside them, chosen by weight (`config/backrooms_collective.json`):
  bulb corridors **20**, dark service passages **12**, institutional wing **14**, ward corridors **10**, pillar hall **12**, column cistern **8**,
  mine tunnels **8**, the void **5**, plaza **9** (total 98). Other defaults: `landmarkChance` 0.06, `unsafeShare` **0.35**, `exitChance` 0.025,
  `loopChance` 0.006, `downChance` 0.2, `campChance` 0.012, `noteChance` 0.35, `hallHeight` 16, `buildRadius` 3.
* **Sector looks:** *bulb corridors* (long low concrete, bulbs on a wire, heavy steel doors mostly onto blank concrete, a small door now and
  then into a room far too big for it); *dark service passages* (narrow, near-dark, debris, a deep channel with a raised walkway);
  *institutional wing* (tiled floors, beige plaster, fluorescent ceilings, some failing, crowd barriers, a lone potted tree); *ward corridors*
  (wide yellow, peeling plaster, chequered tiles, sunlight windows down one side, benches, radiators; the "sunlit yellow hospital corridor");
  *pillar hall* (16 high, square pillars repeating into the haze, slots of daylight); *column cistern* (20 high, giant round columns,
  puddles, drains, emergency lights); *mine tunnels* (low rock, timber-propped, nearly dark); *the void* (no floor: railed bridges across grey
  fog, towers rising from the bottom of the world, **nothing hangs in the air**); *plaza* (corridors below, big stairs up to an open concrete
  plaza under the grey sky).
* **Landmarks** (rare): **hall of doors** (a sector-long corridor of steel doors), **cylinder plaza** (drum-topped towers on stalks round a
  sunken circle of steps down to a **grate**), **endless pillar hall** (four sectors long), **surveyors' camp** (cots, lamps, a map board, a stash
  of their notes). **The staircase that turns back into itself** is the "identical floor" anomaly. ⚠️ the plaza's grate is currently only a
  grate; where it leads is a Beta 1.1 plan (§11).
* **Under every sector** run **tunnels** with stairwells down to them; plazas sit on the top stratum.
* **Exploration mechanics (all implemented):** stencilled **sector codes** (a letter and a number) by doorways, consistent per sector;
  **survey notes** to take and read; **chalk** (right-click concrete); **sanity drain** (slow; faster in the dark, slower in lit sectors).
* **Hazards:** about a third of sectors are *unsafe*: unrailed drops into pits, flooded tunnels, lights that fail as you walk under them. **No creatures.**
* **Sound:** a dry hum in corridors, a long hollow drone in great halls, tube buzz in the institutional wing, drips, distant clangs and booms,
  near-silence in the darkest tunnels. The intercom songs are **not** heard here [ANSWER 1 Dec: "Level 0 intercoms only (Rec.)"].
* **Momo paintings and the crying** (Beta 1.0.01, 1.0.02, see §4): framed photographs in the tunnels (**1 tunnel cell in 5** [ANSWER 3 Dec:
  "1 in 5", not Rec.; the first answer on 2 Dec was 1 in 8 (Rec.)]; of all pictures **1 in 200** is the tongue-out one), and, on the main level,
  in about **1 section in 12** of the *ward / institutional* and *concrete (bulb, dark)* sectors [ANSWER 3 Dec: "Main level", "Wards and
  institutions, Concrete halls (bulbs, dark)", "1 section in 12, same paintings (Rec.)"]. Striking any painting makes someone cry and sends her to
  hunt you in 5 s to 3 min. A far-off crying every 5 to 15 minutes (six recordings; see §7).
* **Void sectors, Beta 1.0.02:** no tunnels under a void sector, and its towers and edge walls run all the way down to the bottom of the world.
  **Only sectors not yet built get the fix** [ANSWER 5 Dec: "New sectors only" (not Rec.; the recommendation was to clean old ones up)], so a world
  explored before 1.0.02 keeps old void sectors with tunnels under them (§12).
* **Mine areas:** a "void and sky show through holes beside a column" bug was fixed in 1.0.02 [BRIEF 3 Dec: "This is a column in the collective mine area.
  The void and sky is behind it. Fix that"].
* **Entrances:** a misfired RDD rift (T1 1 in 20, T2 1 in 100), a rare concrete **stair-shaft** standing alone on the Potholes' asphalt, and
  `/backrooms go collective` (operators). **Exit:** only the stairwells that climb to a steel door into Level 0. **[CODE/README]**
* **Spoiler policy:** the README places it under a divider; the versions table says "a secret level"; `/backroomshelp` does not list it
  [ANSWER 2 Dec: "Hide it in backroomshelp too"]. ⚠️ `BackroomsCommands` line ~145 still lists `collective` in `/backrooms go` tab-completion: the
  user's answer text was ambiguous about this (the offered option "Hide it in-game too" included tab-completion; they typed "Hide it in
  backroomshelp too"). **Open (§14).**

**Not decided:** whether anything ever lives here. Lore says it is "the newest thing in the backrooms. We are watching it be made"
(Hale's annotation, DSR Memo: First Contact With The Collective).

## 4. Entities

**Rule from the author [BRIEF 1 Dec, Collective]:** the author decides which entities and hazards belong in a level. Do not add creatures to a
level on your own initiative. **Where Momo may appear:** Level 0 and the Fisher Mill (her levels) and, for the psychological events only, wherever a
research installation (RDD) is [ANSWER 1 Dec: "Her levels + RDD (Rec.)"]. The poolrooms have **no Bacteria** and no creatures but those the user adds.

### Momo (`MomoEntity`, `AbstractMomo`, `momo/`)

**Identity.** Euclid-class, high threat (README). Described by the user on 17–19 Nov from images that are no longer available: a starved, bird-bodied
figure, huge bulging eyes, a wide smile, long black hair, no arms. Brief on 17–18 Nov [BRIEF]: **150 HP, about 1.5 blocks tall, speed 0.32, damage 8,
detection range 45, stalking range 60**; states **Observation, Stalking, Hunting, Disappearance**; false sightings; memory; encounter progression;
config. All of these numbers are in `MomoConfig`. [CODE]

**Two looks (since Beta 1.0.01).** [BRIEF 2 Dec: redesign from sculpture photos] and [ANSWER 2 Dec]:

| Look | Where it comes from | Notes |
|---|---|---|
| **Classic** (the Alpha and Beta 1.0 Momo) | `MomoClassicModel`, `momo_classic.png`, a glowing-eyes layer | Bird body, no arms, two scaly bird legs with talons, big head hung at a crooked angle, white bulging eyes with black pupils in near-black sockets that glow in the dark, small flat nose, a raw wide smile, long wet black hair parted in the middle |
| **New** (bird-human hybrid) | `MomoModel`, `MomoParts` | A **plucked-bird body** (pale, gaunt, sunken chest, ribs showing, no human anatomy) with **folded stub wings** that twitch when she hunts, bird legs and claws, and a **layered, rounded head** (broad cheeks, narrow chin, domed forehead) with **bulging 3D eyes** in dark sockets, "more symmetrical", **bangs in layers over** the face |

Decisions: the game picks per Momo **at random, 50/50**, decided by her UUID (stable for that Momo) [ANSWER 2 Dec: "Random per Momo (Rec.)"]; `look` in
`config/backrooms-momo.json` can force `"new"` or `"classic"` (default `"random"`) [CODE]. **Size: "Keep about 1.6 blocks"** (not Rec.; the recommendation
was about 2); the hitbox is 0.6 × 1.5 [CODE]. **Torso: plucked-bird body (Rec.). Wings: folded stubs (Rec.). Head: layered, rounded (Rec.) plus the user's note
(eyes more symmetrical, bangs layered over). Face: "A mix"** (sculpture's shape, pixel-art render's colours; not Rec.). **Head size: "Same as now"** (not Rec.).
**Momolings: "Leave them as they are"** (not Rec.): they were *not* redesigned. The in-world lore agrees that both looks are true: the paper *The Two Faces*
says half the camps describe a bird, half a thin woman, "she's whatever the building thinks you'll believe" (a story in the code, not a user brief).
⚠️ The README's Momo section opens with the **classic** description and a "1.5 blocks" line and does not describe the new look (Appendix B).

**States** (`momo/ai/`, one class each) [README + CODE]: *Observing* (appears at the far end of a long hallway, usually behind you; rigid, head slowly turns;
vanishes before you get within 8 blocks; from the 2nd encounter may lunge), *Stalking* (shadows you through corridors; **freezes when you look straight at
her** (within about 22° of the view centre with a clear line); stare long enough and she leaves or later snaps into a hunt), *Hunting* (lights around her die,
she screams, pathfinds through doors and corridors, head thrust low, bites for 8; gives up if she loses you (out of sight and over 16 blocks for 11 s), when the
hunt runs its course (20–50 s), or at random; **55% chance of resuming from elsewhere** per the README, ⚠️ the code default is `resumeHuntChance` **0.25**),
*Vanishing* (no death animation even if killed; a drone and footsteps carry on briefly; dormant until the cooldown passes).
**False sightings (apparitions):** `MomoApparition`, sent only to one player's client, no AI, cannot be hit, silent, gone within ~15 blocks. A quarter of successful rolls.
**Environment:** her ceiling lights stutter and cut out (always restored, even if the chunk unloads mid-flicker; **no block is ever broken**); drone and whispers grow
with proximity; phantom footsteps; heartbeat when hunting close; Darkness for a few seconds during a hunt (`darknessChance` 0.3). **She is never saved to disk**:
unloaded chunk, logged-off target, a target more than 60 blocks off, or a server stop all remove her.

**Rarity (a core user concern).** The user asked for her to be rarer on 24 Nov, and again on 25 Nov: **"About every 15 minutes (Rec.)" in Level 0**, false sightings
rarer in proportion, the Fisher Mill, basements and den **unchanged**, behaviour **unchanged** ("Same as now (Rec.)"). In code: each player in her levels gets a roll
every `spawnCheckIntervalTicks` (**600** ticks); `spawnChance` **0.4**; **Level 0 uses a quarter of that chance and four times the cooldown** (`LEVEL0_CHANCE 0.25`,
`LEVEL0_COOLDOWN 4`); **the Fisher Mill uses ×1.6 chance and ×0.75 cooldown** (about every 3 minutes per README); minimum spawn distance 18; one Momo at a time
(`maxActiveMomo`); `encounterCooldownTicks` 3000, `apparitionCooldownTicks` 2400. ⚠️ The README's config table lists **older** defaults (configVersion 3, 400 ticks,
0.08, huntProbability 0.6, resumeHuntChance 0.55); the code is at `CURRENT_VERSION = 6` and reads **600 / 0.4 / 0.35 / 0.25**. Trust the code; the README row is stale
(Appendix B). Old config files are replaced automatically when their version is older.

**Encounter progression** (your Nth encounter uses stage N; the last repeats) [CODE: `defaultStages`; README] (observe distance min–max; stalk-opening chance; hunt-opening
chance; observe→stalk; hunt multiplier): 1st 30–44 (0, 0, 0, 0): only watches and leaves; 2nd 26–40 (0.15, 0, 0.35, 0); 3rd 22–36 (0.25, 0, 0.45, 0); 4th 20–34 (0.3, 0, 0.5, 0);
5th 18–32 (0.35, 0, 0.55, 0); **6th** 16–30 (0.35, **0.08**, 0.6, 0.6); **7th+** 14–28 (0.35, **0.15**, 0.65, 0.9). **The first five encounters never hunt**
[BRIEF 24–25 Nov, "first 5 encounters observe/stalk only"], **except** after robbing her den or striking one of her photos, where "She always hunts" regardless of count
[ANSWER 2 Dec: "Always hunts (Rec.)"]. Hurting her in the first five only makes her vanish. A hit on her in the later stages can make her snap into a hunt.

**The Mind (Beta 1.0.01, "The Momo update")** [BRIEF 1 Dec "Momo – Advanced Psychological Horror AI Overhaul"; answers 1 Dec]. Its goal, in the user's words: *"Momo should feel
like an intelligent presence with her own agenda… I want two players to be able to explore the same Backrooms area and come away with completely different experiences…
Most importantly, I want Momo to remain frightening even after players have spent dozens of hours in the mod. Do not make her scary simply by increasing her speed, damage, or
aggression."* The brief required: inspect first, no placeholders claimed as finished, modular classes, server-authoritative entity behaviour with **client-side** hallucinations,
**no permanent world changes**, separate cooldowns, configurable, safe on disconnect, and a debug mode. Implemented in `momo/mind/` and `momo/encounter/`:

* **`BehavioralMemory`**: one per player on the server: what she has done, how often, how that player usually escapes (up or down a floor, small room, doorway, distance,
  corners), unfinished encounters; decays (`behavioralMemoryHalfLife` 216000 ticks = 3 real hours). **Not omniscient**: learns only from what she observes.
* **`Deception`** (the Behavioral Deception System): scores each possible tactic by sense, mood and how *unexpected* it would be, never repeating; `purposelessChance` 0.12 (an act
  with no point), `interruptChance` 0.04. **`Tactics`/`Tactic`**: `VANISH, HOLD, STEP_TOWARD, TURN_AWAY, WALK_OFF, WATCH_ELSE, HUNT, CONTINUE, STAND_STILL, TURN_AROUND, INVESTIGATE`
  (frozen/still tactics use `setFrozen`; an "unusual observer" tactic watches walls, doorways, other entities, computers and cameras).
* **`Personality`**: `Disposition { WATCHFUL, CURIOUS, DECEPTIVE, AGGRESSIVE, PATIENT, DETACHED, INVESTIGATIVE }`; invisible to the player, shifts mid-encounter (`personalitySwitching` 0.5).
* **`Director`** (the Encounter Director): schedules everything below. **Small events** (`Director.Small`): `FALSE_SIGHTING, SOUND, DOOR, FAMILIARITY, SILENCE, DOPPELGANGER, MISSING_PLAYER,
  INTERFERENCE, UNFINISHED, IMPOSSIBLE`. **Ten rare encounters** (`Director.Rare`): `STARE, DUPLICATE, PASSENGER, WITNESS, RETURN, INTERRUPTION, SIGNAL, LOOP, SILENCE, SURVEILLANCE`.
  **Frequency** [ANSWER 1 Dec: "Every 10-15 minutes in level 0, more common in fisher mill" (not Rec.)]: `perceptionIntervalLevel0Min/Max` 12000–18000 ticks (10–15 min),
  Fisher Mill 6000–10000 (5–8 min; README says 6 to 10), `rddRateFactor` 0.5 near research installations elsewhere. **Rare encounters:** global cooldown `rareEncounterGlobalCooldown` 144000 ticks
  (2 h), each kind `rareEncounterEachCooldown` 576000 (8 h), `rareEncounterChance` 0.08; "players should not be able to reliably trigger or farm them".
* **`Perception`** (+ `momo/mind/client`): the client-side part: familiarity shifts (a hall subtly different, goes back as you near), false memory (a door open until you reach it, a sound
  where none could be), Doppelgänger, missing player, silence/"empty world" (ambient audio and particles suppressed), the Frozen Moment (`deep` flag: particles and ambient still), impossible
  appearances, "the loop". Mixins `PerceptionHideMixin`, `PerceptionParticleMixin`, `PerceptionSoundMixin`, `CameraMixin` support these. **None of it changes world or server state.**
* **Doppelgänger:** wears another player's skin; **multiplayer only** [ANSWER 1 Dec: "Multiplayer only" (not Rec.; the recommendation was to use your own skin in singleplayer)]. It
  has its own random UUID and a skin override [CODE: `PerceptionClient`]. Reproduces plausible movement, stands at a distance.
* **Split encounters / missing player:** different players see different parts of one encounter; very rarely one player sees another as missing (only that client).
* **Unfinished encounters:** she starts one and disappears; "later, another unrelated event might suggest the original encounter was never really over" [BRIEF].
* **Rare encounter: THE REFLECTION is not implemented.** The user answered **"Skip it"** (not Rec.) to the Reflection question. The ten implemented encounters are the brief's ten **minus
  THE REFLECTION plus SURVEILLANCE** (the brief's separate "Surveillance Encounter"). ⚠️ The README says "the ten very rare encounters"; the added **SURVEILLANCE** is not in the brief's list of
  ten, and the user's explicit approval for adding it as the tenth was **not recorded** (it was Claude's substitution: a **[DEFAULT]**). Open (§14).
* **RDD/computer integration (§5):** cameras, radio, false coordinates, signal interference, "unknown presence", system anomalies. **Security cameras** [ANSWER 1 Dec: "Add live cameras (Rec.)"]
  and a handheld **radio** [ANSWER 1 Dec: "PA, tapes + radio (Rec.)"; the PA cuts to static mid-song and a tape can replay something it should not].
* **Debug** [ANSWER 1 Dec: "/momo debug (Rec.)"]: `/momo debug` (operator panel: state, personality, active encounter, history, target, cooldowns, deception decisions),
  `/momo trigger rare|small <name>`, `/momo forget`, `/momo reload`. Settings in `config/backrooms-momo-mind.json` (`MindConfig`, `configVersion` 1).
* **Release chain:** the user said "Do this and then ship 1.0", answered "All in 1.0" (not Rec.), then *"REALLY QUICK, SHIP 1.0. 1.1 WILL BE MOMO UPDATE"* and then *"Okay. 1.1 will not be
  the momo update. 1.0.1 will be the momo update"*. Result: Beta 1.0 shipped without the Momo mind; **Beta 1.0.01 is "The Momo update"**. The branch name `momo-1.0.1` comes from this.

**Her den, pictures and cries (Beta 1.0.01 / 1.0.02).**
* **Den** (`fisher_mill/MomoDen`, §3): rob it and the **momolings turn on you at once; she does not**: she comes to hunt at a random time **5 seconds to 3 minutes** later
  [ANSWER 2 Dec: "Cry now, she comes 5s-3min (Rec.)"].
* **Pictures:** framed photographs in the Collective's tunnels and main-level wards/halls (§3); **printed, taped pictures** on the Fisher Mill's basement walls; "Where the Photographs Came From"
  counts **six poses**. Striking a picture gives an immediate cry, the picture stays/cracks, she hunts in 5 s to 3 min. The tongue-out photo is 1 in 200 [ANSWER 2 Dec: "1 in 8 cells;
  tongue 1 in 200 (Rec.)", later 1 in 5 cells].
* **The bell:** *Momo's Bell* (from the locked den chest): **"RING ONCE. NEVER TWICE."** One ring sends her away. ⚠️ A **second ring** has a planned permanent consequence: the user
  chose **"She follows you everywhere"** (not Rec.; she can then appear on every level) [ANSWER 3 Dec]. **Not implemented**; see §11.
* **Ward Candle:** keeps her at a distance (`WardCandleBlock.wardNear` blocks her spawn); neither it nor the bell makes her forget.
* **Fisher Mill basement trailing:** now and then she turns up out of sight and trails you at ~20 blocks for a minute or two, never attacks, gone if you approach or stare.
* **Too Hood tape (1.0.02):** played over a Level 0 PA tape input, **1 time in 3** Momo comes to "listen": stands in plain sight at least 5 blocks away, does nothing to anyone, **nods her
  head to the beat** while the lights pulse with it (`MomoDance`); gone when the song ends or the tape comes out. [README + CODE]
* **Low-sanity jumpscare:** under sanity 25, her face lunges onto the screen (15 s–2 min gaps); not in creative or spectator.

### Momolings (`MomolingEntity`)
Momo's young: **grey-skinned, big-eyed, knee-high to waist-high** (¼–¾ block tall [BRIEF 19 Nov]); **6 HP, speed 0.16, 1 damage** (a bite) [CODE]. Passive until the den is robbed; they live in her
den and sometimes in walls; a **loose outlet** in Level 0 (about 1 in 1000 outlets) can release one when punched [BRIEF 20 Nov]. They squeak and follow her. They get **no** death jumpscare
[BRIEF 24 Nov: "Momolings are left out"]. **Not redesigned** with the new Momo (see above).

### The Bacteria (`bacteria/`)
3 blocks tall (hitbox 0.9 × 2.9), always chases **on foot** (never teleports; floods the floor out from you to find the shortest walkable route; passes only 3-high spaces, so **2-high
crawlspaces are the escape** [README: 2-high doorways, which Bacteria cannot enter]). **Level 0 only; never in the poolrooms** [BRIEF 24 Nov]. **You can lose it** [BRIEF 24 Nov, "can be lost"]:
it knows where you are only while it can see you plus ~3 s, then investigates the last-seen place; gives up after ~6 more seconds or beyond 36 blocks; won't resume for ~30 s unless you
come within 10 blocks. **Five kinds**, each its own model/texture/voice [BRIEF 17–21 Nov: variants, "a different model per variant"]:

| Kind | Share | HP | Speed | Damage | Special |
|---|---|---|---|---|---|
| The Bacteria | 40% | 120 | 0.27 | 10 | glossy black, lumpy, four stilt legs, dangling limb |
| Skittering | 22% | 66 | 0.36 | 6 | six hair-thin legs, tripod gait, attacks almost twice as fast |
| Hulk | 14% | 228 | 0.22 | 16 | cannot be knocked back, knocks you flying |
| Shade | 14% | 96 | 0.30 | 9 | silent, glides, doesn't disturb lights |
| Blighted | 10% | 120 | 0.26 | 7 | Poison II and Nausea on hit |

Rarity: made **40% rarer** [ANSWER 1 Dec: "40% rarer" (not Rec.; the recommendation was about 25%)], README "roughly one every 14 minutes". Config `config/backrooms-bacteria.json`
(base stats, `variantWeights`). Commands `/bacteria spawn [kind]`. Death jumpscare: yes (3D lunge, its own scream) [ANSWER 24 Nov: "Momo, The Bacteria (all 5 kinds), The Animations, Mill Lifeform and the blob"].

### The Fisher Mill Lifeform (`SlimeWalkerEntity`), the blob (`SlimeBlobEntity`)
Lifeform: **60 HP, speed 0.30, damage 5, follow range 40**, hitbox 1.1 × 2.9 but drawn 4 blocks tall (it stoops through doorways); hunched, **faceless, three legs, layered slime head to foot**;
groaning sludgy voice [BRIEF 19 Nov: renamed "The Fisher Mill Lifeform"; "faster later"]. If you lose it for 2 minutes it melts into a blob; if killed, a new blob grows back in 2 minutes.
Blob: **100 HP, speed 0, knockback-immune**, white and grey, wide and low, **heartbeat** sound; **5 per basement**. Both have death jumpscares. A paper (*Incident Report: Lifeform B-7*) says it
repeats the name of a man who was shouted at near it; a story, not a rule in the code.

### The Parking Lot: the Smiler and the Ouroboros workers
* **Smiler** (`SmilerEntity`): **26 HP, speed 0.36, damage 7, knockback 0.6, follow range 36**, hitbox 0.9 × 2.2. Appears in **dark areas only**, vanishes under a flashlight, "somewhat rare"
  [BRIEF 24 Nov]; fire-alarm pulls attract them [README]. Whether it gets a death jumpscare: **not** on the user's list (jumpscares: Momo, Bacteria, Animations, Lifeform, blob).
* **Workers** (`WorkerEntity`): **200 HP, speed 0.22, knockback-immune, follow range 24**, hitbox 0.6 × 1.95. Never attack on purpose. [ANSWER 24 Nov] They hurt wanderers by accident in **all four ways offered**
  (tool swings, contraptions, shoving through, falling materials); **"Shadow in overalls (Rec.)"** look (smoky black humanoid, no face, dusty overalls, hard hat, tool); repairs **"Undo and redo (Rec.)"**
  (pull a block out of a wall or pillar, work, put it back, endlessly: no progress); **no death jumpscare** (not Rec.). Their sound is the Ouroboros audio system (§7).

### The Animations (`AnimationEntity`, Motion)
**30 HP, speed 0.25, damage 7, knockback 1.2, follow range 28**, hitbox 0.8 × 2.0; **three kinds: Grinner, Sack, Inkblot** [README]; rubber-hose cartoon figures in stop-motion. By night only (clock 13000–23000),
at most 4 near a player and 12 in total, gone at sunrise; the flashlight **scares them off** [ANSWER 24 Nov: "Scares off the Animations"]; death jumpscare: yes. Beta 1.1 plans a redesign and new Motion entities (§11).

### 🔒 The Wallflower (`collective/WallflowerEntity`), **implemented 8 Dec, unreleased** [ANSWER 8 Dec: name; "Rare"; "Can kill, with a jumpscare"; "Blocks and paintings"; "Ambusher"]
Three forms: hidden (a real pillar of the wall's block or a framed photo in the world), crouched (that block on two thin legs, creeping while unseen, freezing when seen), awake (tall faceless figure with the block unfolded on its back, stiff gait) [ANSWER 8 Dec]. Wakes at 3 blocks / a 4 s stare / being struck; chases (30 HP, 0.24, damage 4), re-hides 24 to 48 blocks away, 2 minute rest per player. One roll per player every 2 s at 1 in 1800 in the Collective. All numbers and sounds **[DEFAULT]**. A single strike does not kill a full-health player. See CHANGELOG 8 Dec. Not played by hand; sound unheard.

### Creatures not in the game (do not assume they exist)
Level 1 has **no other creatures** and the user said *"I'll tell you to make it when I come up with an idea"* [ANSWER 24 Nov]. The poolrooms have none ("Not now"). The Potholes' creatures: **none**
(only the dust storm). Motion's planned Robo-Men, Animated King, Male Deathmoths: **planned, none built** (§11).

## 5. Machinery and technology

### 5.1 The Reality Displacement Device (RDD): overview

**What it is [BRIEF 30 Nov–1 Dec, "COMPLETE REALITY DISPLACEMENT DEVICE (RDD) SYSTEM"].** A **player-built multiblock machine** that opens a **rift** between the **overworld and
Level 0 only**, in three tiers (**1 Rudimentary, 2 Intermediate, 3 Advanced**). The author's instruction: *not* a single block that becomes a portal; every part has its own recipe; it
must look like **1980s–90s experimental research equipment**, "like something a government research facility might have spent millions developing", *not* a Nether portal, *not* clean
sci-fi, no excessive neon [BRIEF "RDD Portal Visual Overhaul"]. The "RDD Build Guide" (a book) holds the blueprints and diagrams [BRIEF 2 Dec: "send me … the picture, instructions and
blueprints for each RDD"; ANSWER 2 Dec: "In the README (Recommended)"]; the README has them (`docs/rdd/`, built and checked by the game).

**Fixed rules from the user (the brief's second part, "IMPORTANT ADDITIONS – DIMENSIONAL TRANSPORTATION AND MULTIPLAYER RULES", which overrides the first part where they conflict):**

1. **Only the overworld and Level 0.** Everywhere else the machine refuses with *"Dimensional displacement unavailable. Current environment is incompatible."* All tiers. Natural entrances are unaffected.
2. **12 : 1 scaling**: *1 block in the Backrooms = 12 blocks in the overworld.* Backrooms X = Overworld X / 12, same for Z; the inverse is × 12. Floor division, so negative coordinates are consistent and portals never drift apart. The user: *"The 12:1 coordinate relationship, location-dependent destinations, unrestricted multiplayer access, and Overworld/Level 0-only activation are fundamental design requirements… Do not compromise these requirements for convenience."*
3. **Location-dependent, paired rifts.** Each rift is its own pair, with its own id, both dimensions and positions, tier, activation time, remaining duration and status, saved with the world. A connection stays the same for its life (never recalculated per trip). Closing one leaves the others alone. No duplicates after chunk reloads.
4. **No owner.** Any player can build, fuel, run, configure and use any machine and any rift, with the operator offline. Server-authoritative everywhere.
5. **Safe arrival**: never inside walls, floors or solid blocks; the terrain is generated first. Inventory and game mode are preserved. If you stand near a rift when it closes you are **not** moved.
6. **Nothing destructive.** "Do not destroy player-built structures or permanently delete items as a random punishment"; asked for before any destructive failure [BRIEF]. Allowed: harmless failures, an electric shock (never fatal at full health) and component wear [ANSWER 1 Dec: "Electric shock, Component wear"].

### 5.2 Tiers, numbers and destinations [CODE: `RddConfig`; README]

| | Tier 1 Rudimentary | Tier 2 Intermediate | Tier 3 Advanced |
|---|---|---|---|
| Looks | scrap copper, hand-wound coils, a green-screen CRT | riveted steel, hazard stripes, amber CRTs | precision white steel, glowing blue cores, blue diagnostic display |
| Activation | 45 s | 30 s | 15 s |
| Rift lasts | 90 s | 180 s | 600 s |
| Malfunction chance | 0.25 | 0.08 | 0 |
| Generator output / buffer | 25 / 30,000 | 45 / 80,000 | 90 / 250,000 |
| Efficiency; heat per second | 1.4; 0.9 | 1.0; 0.5 | 0.7; 0.15 |
| Generator fuel | coal (1,600), charcoal | + coal block (16,000), lava (20,000) | + Almond Water (8,000) |
| **Destination table** (`destinations`) | **95% Level 0, 5% The Collective** 🔒 | **99% / 1%** 🔒 | **100% Level 0** |

`stageDraw` {8, 14, 18, 24, 6}, `coolPerSecond` 1.2, `wearChance` 0.35, `researchSeconds` 10. **All of these are in `config/backrooms_rdd.json`**; the author asked for everything to be configurable.

**Destinations: what is and is not decided.** The brief *suggested* tables like "Level 0 75% / Level 1 12% / Level 2 8% / other 5%" (T1) and "90 / 5 / 3 / 2" (T2). **These are not in force.** The user said *"I'll tell you later"* about how
those "Level 1 / Level 2 / other" rows should work, then *"I'll let you know"* when offered a placeholder (always Level 0). The Collective misfire was added by the user's later answers (T1 5%, T2 1%).
**Whether lower tiers should ever reach the Parking Lot, poolrooms, etc. is still open** (§14). The brief also wanted tier 2 to offer "destination calibration" and tier 3 "exact destination selection";
since the machine only works overworld↔Level 0, **no calibration UI exists** ⚠️ (never confirmed as dropped).

**Misfire 🔒:** the rift opens into The Collective (landing anywhere within about ±20,000 blocks, with no way back through it) per the table above; the machine says nothing special.

**Arrival.** Overworld → Level 0 opens at **x/12, z/12**; Level 0 → overworld at **x×12, z×12** (floor division; `RddPortals` SCALE). In Level 0 the floor is chosen from the machine's height **[ANSWER 1 Dec: "Depends on your height in the overworld" (not Rec.; the recommendation was always floor 1)]** (`Level0Dimension.arrivalFloor`).

### 5.3 Building it [BRIEF + ANSWER 1 Dec + README]

* **Shape: a ring.** Original brief: 5 × 7 opening; first plan 7 × 9 rectangle; the user then asked for photos' round gates: **"New ring-shaped frame"** (not Rec.; the recommendation was a visual ring over the old frame) and **"9 across"** (not Rec.; the recommendation was 11), with **auto-shaping casing (Rec.)**, **optional plinth/ramp (Rec.)**, **coils on the diagonals + core on the crown (Rec.)**. README/blueprints: an upright **9 × 9 ring of 27 Frame Casing**, a Displacement Coil on each of the four diagonals, the Reality Core at the top middle; the middle (37 blocks) stays clear; may face any way; the bottom row may be sunk into the floor as the threshold. ⚠️ The opening is drawn from `INNER = 3.3` / `OUTER = 4.7` in `RddMultiblock`, i.e. **about 7 across**, not the "about 5" the option text promised; the README says about 7. The code is what players get.
* **Ring pieces lock together** when complete: the blocks hide and a custom renderer draws the whole ring smooth in its tier's look, with moving parts: T1 coil indicator flicker, T2 an inner ring turns during sync, T3 two counter-rotating rings, clamp arms that lock in, light strips chasing round [ANSWER 1 Dec: "Yes, per tier (Rec.)"].
* **Power Regulator** touching the frame; **Control Assembly** and the **Computer** (a tower) within 4 blocks; a **Generator** and **two Electromagnetic Towers** wired to the regulator.
* **The machine runs at the tier of its weakest part**; parts two generations apart do not work together; upgrading means replacing parts [BRIEF Part 12]. The computer's DIAGNOSTICS says exactly what is missing and where.
* **Parts (each its own recipe):** Frame Casing, Displacement Coil, Power Regulator, Reality Core, Control Assembly, Computer, Generator, Cable per tier (`rdd_casing_n`, `rdd_coil_n`, `rdd_regulator_n`, `rdd_core_n`, `rdd_control_n`, `rdd_computer_n`, `rdd_generator_n`). Names in the brief: Basic Displacement Coil, Basic Power Regulator, Basic Computer Interface, Unstable Reality Core, Basic Control Assembly, Basic Generator, Basic Insulated Cable (T1); Reinforced Displacement Coil, Intermediate Power Regulator, Advanced Computer Interface, Stabilized Reality Core, Intermediate Control Assembly, Industrial Generator, Reinforced Insulated Cable (T2); Advanced Displacement Coil, Quantum Power Regulator, Advanced Computer Interface, Perfectly Stabilized Reality Core, Precision Control Assembly, High-Capacity Generator, Advanced Insulated Cable (T3).
* **Wires [ANSWER 1 Dec: "Wires replace it (Rec.)"].** Thin placeable floor wires that connect to neighbours and machines: **Insulated Cable** (black), **Hazard-Sleeved** (yellow/black, 8 cables around yellow dye), **Braided Armoured** (grey, around an iron ingot). The old pipe cable cannot be crafted any more; old ones still count.
* **Electromagnetic Towers (required) [ANSWER 1 Dec: "Required (Rec.)"].** 4 blocks tall, one each side of the ring within 3 blocks, wired to the regulator; the field strength set in RDD CONTROL keeps the rift steady (too weak flickers/collapses; too strong overheats). Their three copper field rings turn faster the harder the machine is driven; lamps blink amber (red when overdriven or the field is wrong); sparks and arcs jump to the ring.
* **Ring Frame / "the cradle" (optional) [ANSWER 1 Dec: "Cradle" (not Rec.; the recommendation was an A-frame gantry); "Frame blocks (Rec.)"; "A quarter (Rec.)"; "Match the ring (Rec.)"].** 8 Ring Frame blocks (4 per craft from iron ingots and bars), four on each face under the ring's lower curve; when all 8 are in, a curved steel cradle is drawn hugging the lower half; **malfunction chance × 0.75** (stacks with the Reliability module) and a little more stability. DIAGNOSTICS shows n/8.
* **Lab equipment (decorative, all craftable) [ANSWER 1 Dec: all four sets chosen]:** platform set (foundations incl. one with a light strip, catwalk grating, grate steps and ramp, safety railings), control equipment (CRT monitor with scrolling text, analog gauge panel, oscilloscope, switch panel, warning light, rotating beacon), power & cooling (power distribution unit, transformer, cable trays, cooling unit with turning fan, coolant pipes), lab materials (plain, vented, riveted metal panels, reinforced glass, containment housing, hazard plating). Ids `lab_*`.
* **Upgrade modules** (two per machine, used on the computer tower): activation speed, rift duration, power efficiency, reliability [ANSWER 1 Dec: "Upgrade modules" chosen].

### 5.4 Running it [README + ANSWER 1 Dec: "Power drives stages (Rec.)"]

Fuel the generator by hand (crouch to put in a stack), switch on in RDD CONTROL, set **POWER** (0–120%, past 100 is overdrive) and **FIELD** (0–100%). **0% = off; 1–33%** towers and coils come up (initialisation, coil sync); **34–66%** the rift forms (dimensional instability: the opening shimmers yellow, nearby lights and redstone spark; then rift formation) and holds there; **67%+** it opens. Turning it down falls back to the stage the power allows (an open rift collapses). Match the field to the power: the further off, the less stable and the more it glitches; badly off for a few seconds it **tears itself apart**. "Activate" no longer exists as a button (the power slider replaced it); **EMERGENCY STOP** does. Heat builds and the machine shuts down at 100%. The brief's five activation stages (initialisation, synchronisation, instability, rift formation, active rift) are the stages above.

**The portal** [BRIEF 1 Dec; ANSWER 1 Dec: **"Glitch only" (not Rec.)**; the recommendation was a glitch over a faint view of the destination]: a window of shifting yellow (pale yellow, gold, amber), torn by bands that jump sideways, flickering and sparking; **the destination is never visible**. Switched off, a faint residue still flickers (the brief: "visually interesting even when powered down"). Beta 1.0.02: **walking into the opening teleports you** [BRIEF 5 Dec].

**Malfunctions (tiers 1 and 2 only):** power failure, coil sync failure, core instability, rift collapsing early, "dimensional interference" (the room goes dark for a moment); a failing machine can **shock** whoever stands by the frame; T1 coils, regulator and core **wear** and can **burn out** (mend with an iron ingot used on the part). Nothing is destroyed or taken.

**Extras the user chose [ANSWER 1 Dec]:** emergency shutdown and experiment logs, overheating, upgrade modules, environmental reactions (nearby lamps flicker, redstone lamps pulse, compasses spin while a rift forms), a research computer, component maintenance. **Not chosen** (the second batch only offered the second set; "Destination scanning" and "Remote monitoring terminal" were *not* ticked): destination scanning, remote monitoring terminal.

### 5.5 The research computer [BRIEF 1 Dec "MAGNETIC CONTAINMENT, COMPUTER SYSTEM & CASSETTE TECHNOLOGY"; ANSWER 1 Dec: "Replace the terminal (Rec.)"]

A **Computer Tower** (beige, industrial grey or white by tier; has a **cassette drive**), a **Research Monitor** (chunky beige CRT) and a **Research Keyboard**; right-click the monitor or keyboard to switch on. It boots (memory test, link to the device, tape drive), then an old-OS desktop: icons, draggable/minimisable/closable windows, a taskbar with START and open programs, a tray (power lamp, device link, field, clock), scanlines and a slow roll. Programs: **RDD CONTROL** (ON/OFF, POWER, FIELD, stability, electrical input, generator buffer, temperature, tower/generator link, EMERGENCY STOP, link to diagnostics; also keyboard-operable: **O** toggles, up/down power, left/right field; says what it is waiting for), **CASSETTE BURNER**, **CASSETTE INFO**, **DIAGNOSTICS** (frame, towers and wiring, generator, heat, coil sync, destination, build problems, **experiment log**), and **CAMERAS** (§5.9). All state lives on the server so every player sees the same; the computer drives the **real block entity**, not just numbers [BRIEF]. Old computer blocks "still work and turn into the new setup".
⚠️ **The computer UI and the portal walk-in were reported as not working in real play on 5 Dec** (computer UI buttons unresponsive; standing in the open portal does not teleport) and were fixed in Beta 1.0.02, but **the user has not confirmed the fix in real play** (§12).

### 5.6 Research, materials and progression [BRIEF + ANSWER 1 Dec]

* **Hard lock [ANSWER: "Hard lock (Rec.)"]:** a tier's parts and materials cannot be crafted until its research is done: use the tier's **schematic** on a **research computer** and stay close while it reads (`researchSeconds` 10; tier 2 needs tier 1, tier 3 needs tier 2). `CraftingLockMixin` enforces it using `Rdd.tierOf`. **Research is per player** (a data attachment on the player, `RddResearch.LEVEL`); lab benches roll a schematic with 45% if you still lack that tier, 15% if you have it [CODE `RddResearch` line ~99]. (The proposal said operators could bypass with a command; **[UNVERIFIED]** whether that exists.)
* **Where research is found [ANSWER: "Separate structures in several levels" (not Rec.)]:** tier 1: **abandoned laboratories** in Level 0 (two lab benches, a terminal, a research computer each; part of the "unusual" share); tier 2: **research sites** in the Fisher Mill's control rooms and offices; tier 3: the **classified facility** inside some hollow Potholes obelisks, with **containment units** holding **Reality Fragments**. Schematics, lab reports and experiment logs lie on lab benches; terminals are "still logged in".
* **Materials [ANSWER: "Mostly craftable" (not Rec.)]:** Reinforced Alloy (2 iron + 2 copper → 2), Circuit Board, Rubber (dried kelp + slime), Advanced Circuit, Anomalous Alloy (4 Reinforced Alloy + an amethyst block + an ender pearl → 2). **Reality Fragments** are the only found-only material. The nether-star/echo-shard costs from the brief were **swapped for backrooms materials [ANSWER: "Swap for backrooms materials" (not Rec.)]** (the recipes use Anomalous Alloy and Reality Fragments instead).
* **Research-tier gating (`Rdd.tierOf`):** parts of tier *n* → *n*; the installation (wires, tower, ring frame, monitor, keyboard) → **1** [ANSWER 1 Dec: "Tier 1 research" (not Rec.; the recommendation was no lock)]; Reinforced Alloy, Circuit Board, Rubber, modules → **2**; Advanced Circuit, Anomalous Alloy → **3**.
* **Tier 1 core [ANSWER 8 Dec: "For the rudimentary version, use amethyst. For every other version use anomalous alloy"] (changed 8 Dec, not play-tested):** `rdd_core_1` now uses an **amethyst block** where it used Anomalous Alloy, which removed the old deadlock (a tier 1 core needing tier 3 research). Cores 2 and 3 still need Anomalous Alloy. `tools/make_rdd.py` is stale against other generated files; do not rerun it blindly.
* **First way in for survival players [ANSWER 1 Dec, the user's own text]:** *"A flickering wall in mineshafts, or suffocating in sand or gravel."* (implemented in `Noclip`: a flickering wall in mineshafts, and sand/gravel suffocation, both noclip into Level 0.) The old **Electromagnetic Sensitive Block** has **no recipe any more** [ANSWER 1 Dec: "Replace it with the RDD"]; existing rifts keep working (`Rifts`).

### 5.7 Cassettes, Walkman, boombox, PA input [BRIEF 1 Dec "This will be shipped in 1.0"; ANSWERS 1 Dec]

* **Blank Cassette** (crafted: black dye, iron nugget, string, dried kelp → 2; or found: about 1 container in 25; **1 in 8 found cassettes holds a song** that plays "through heavy static and the odd dropout"). **Burned** cassettes keep their ID, source, title, artist, length, size, burn time.
* **Burner [ANSWER: "Files + links (Rec.)"; "Server sends it (Rec.)"]:** `.ogg`/`.mp3`/`.wav` in `config`-adjacent folder `backrooms_cassettes` (the server's, in multiplayer; **12 MB cap in the code**; the question text said "about 10 MB"). A Spotify/YouTube/Apple Music **link is stored only as a label**, never downloaded (DRM/terms), and plays as **hiss**. The title is fetched via the service's public oEmbed page where one exists. Burning over a recorded tape asks first. In multiplayer the server sends each file once to nearby players, who cache it (`backrooms_cassette_cache`); latecomers hear it from where it is.
* **Walkman [BRIEF; ANSWER: "Only the wearer. Add a model for a boombox, and you can carry it. Add holding positions for various items added by the mod." (not Rec.)]:** only the wearer hears it (cassette character: hiss, flutter, rolled-off top, crackle). **Boombox:** carried in both hands in front of you, everyone within **24 blocks** hears it. ⚠️ **24 is a [DEFAULT]**: the user said "add a boombox" but never gave a radius (the earlier "24 blocks: louder" option was for the Walkman and they declined it).
* **PA Tape Input** [ANSWER: "1 per 4 sections (Rec.)"]: about 1 Level 0 section in 4 has the panel; a tape in it overrides every speaker within **about 100 blocks** (`PA_RANGE`), with static, until it ends or is taken out.
* **Rare tapes [ANSWER 1–2 Dec]:** four songs exist **only** on tapes: *Christian Dior Denim Flow*, *LIKE THAT (Remix)*, *Armed & Dangerous*, *Too Hood*; **1 container in 1000** holds one (the 1 in 1000 answer was "(Rec.)"), worn tape + static baked in (Rec.), each with its own shell/label (denim blue; black and red; camouflage and orange; dark green and gold). The user was warned *Christian Dior Denim Flow* is a commercial track and chose **"Bake it in anyway"** (not Rec.): "You take responsibility for having the rights to share it." ⚠️ The same applies, without a separate rights discussion, to the other three; **see §12/§14**. Each song tape has its own look; blanks and burned tapes keep the plain look (burned get a colour from their title) [ANSWER 2 Dec: "Own colour + label per song (Rec.)"]. *Too Hood* in a PA input: **1 time in 3** Momo comes to nod along (§4).

### 5.8 Other machinery and fittings (non-RDD)

Generator blocks (Backrooms, Full Backrooms 5×5, Poolrooms, Fisher Mill, Parking Lot, Potholes, Door to Motion); **intercom speakers**; loose outlets, light switches (1 in 10 wired), thermostats; Parking Lot outlets **recharge a flashlight** (which has a beam and batteries; lantern from the mill); Motion's siren poles; the **Fisher Mill's sliding doors, asbestos air, ward candle, den chest** etc. (§3). Camp blocks (8 materials × full/slab/vertical slab/thin slab), sleeping bag (sets the respawn), rope, traps.

### 5.9 Cameras and radio [ANSWER 1 Dec: "Add live cameras (Rec.)", "PA, tapes + radio (Rec.)"]

**Security Camera** blocks on walls; a research computer within **48 blocks** shows each live in the **CAMERAS** program (a coarse black-and-white picture, people grey, Momo black). Momo can appear in a feed when she is not there; a camera sometimes turns to stare down an empty hall or follows you; the **SURVEILLANCE** rare encounter puts her behind you on a monitor (turn round: empty). **Radio** (handheld, use to switch on): hiss that worsens as she nears; sometimes a tone, the PA from far off, or numbers.

### 5.10 Technical constraints the user set for all machinery

Server-authoritative; clients render only; optimise renderers (only drawn when near); multiplayer-safe; no needless ticking; configurable; keep existing behaviour unless asked.

## 6. Lore, documents, organizations and mysteries

**How the lore was decided.** The user did **not** write the lore; they approved its *shape* through questions, and the text is Claude's writing, in code (`tools/stories_*.py` → `rdd/Stories.java`; the original 40 in `rdd/Lore.java`; the 20 research documents and the Build Guide in `rdd/RddDocs.java`).
**Approved shape [ANSWER 2 Dec]:** the backbone is **both** the facility's researchers' reports **and** wanderers' journals that contradict them; "ambiguous hints" about Momo (**no straight answer about what she is**); about 40 more papers, then **"About 80 more"**, in four families (serial stories, hidden history, Momo's story, level lore); **collectible** (papers you have read are remembered; `/backrooms papers`); **1 in 9** containers hold a paper (kept). The Collective's lore is **"The builders' archive (Rec.)"** [ANSWER 1 Dec].
**Counts [CODE]:** 242 lore papers (40 original + 80 stories: 16 history, 16 level, 16 Momo, 32 serial + **122 added 8 Dec**, see below), plus the RDD research documents and the Build Guide.

**More papers [ANSWERS 8 Dec: "way more notes to each level"; More lore papers per level (Rec.); About 15 each (not Rec.); all levels except the Lattice; Mix of both (Dreamworld tone); Add survivors' scraps too (Collective); Free hand (canon)] (implemented 8 Dec, not played by hand):** about 15 new papers for each of Level 0, poolrooms, Parking Lot, Fisher Mill, Potholes, Motion, Dreamworld, Collective (`tools/stories_more_a.py`..`d.py`; counts per place: level0 45, poolrooms 29, level1 28, fisher_mill 34, potholes 26, motion 26, dreamworld 15, collective 30). **Free hand on canon was the author's choice**: new papers invent details (Brandt's kitchen on Hollins Street, "Jan" the lifeguard, the drive floor, the funhouse studio miniature) but keep the big mysteries open. The Dreamworld's papers lie on the ground as `dream_paper` blocks (**[ANSWER 8 Dec: Lying on the ground, rare (Rec.)]**, 1 cell in 10 is a **[DEFAULT]**). Written by Claude, so the *text* is Claude's, as before. The Lattice has no new papers; its ten-page note is `docs/plans/the-lattice-note-draft.md` (rewritten 8 Dec: **Rewrite it fully**), still unapproved and unplaced.

**Organizations and people (as they appear in the papers; treat as established tone, not hard canon):**
* **The Department of Spatial Research (DSR)**: studies "non-contiguous architecture"; founded after "the incidents at the Hollins Street car park"; funding discretionary, oversight none. Staff named Hale, Morrow, Brandt, Osei. **Project Threshold** is its programme (the *Threshold Files*). It built the RDD ("assemblies"). All three of its sites (Level 0 labs, the Fisher Mill industrial station, the classified facility in the Potholes' obelisks) *already had its logo on the doors* when it arrived ("we did, later"). It fell: all personnel recalled, assemblies left powered, "Leave the lights on".
* **SUBJECT M** = Momo; staff are told not to name her. **"Fisher & Sons Roller Mill, est. 1891"**: no Fisher family is known to have owned it. **The Ouroboros** workers (faceless, smoke for a face) are the Parking Lot's perpetual construction crew.
* **Almond Water**: chemistry unknown; appears in supply boxes overnight; "being yourself"; nobody restocks the boxes. **The PA / intercom** predates the Department; ten tracks catalogued; disappearances "drop by a third when it plays".
* **Wanderers (journals):** *Ruth's Diary* (6 parts, one per level), *Night Shift, Station 4* (a camera technician, 5), *The Cartographer* (6, ending in the Collective's sector codes), *Letters to Theo* (a mother, 5), *The Lifeguard's Log* (poolrooms, 5), *Field Recordings* (tapes of the crying, 5), *The Momo Inquiry* (4 interviews, 4 answers).

**Mysteries (deliberately unresolved; keep them so):**
* **What Momo is.** The in-game answer is that she is "whatever the building thinks you'll believe": half the camps describe a bird, half a thin woman (the two looks, §4). *Why She Cries* suggests the crying may not be hers. *Momo's Bell*: "RING ONCE. NEVER TWICE." Her photographs: nobody knows who took them (six poses).
* **Who stocks the supply boxes, chose the PA songs and made the Department's logos.**
* **The Collective 🔒:** it is being made as you watch ("The newest thing in the backrooms"); the assemblies "weren't opening doors, they were teaching it where the doors were"; "It knows our kitchens now"; "It's not angry… it's just building, and it builds what it's seen." The plaza's grate: a lamp lowered 80+ metres was *taken hold of, very gently*. **Where that grate leads is unbuilt** (§11).
* **Motion's castle:** plastic feast, a warm chair, a name card with each reader's name.

**Reference material.** Motion follows the official Backrooms Wikidot entry (CC BY-SA); `references/level94/` keeps the images, official ones marked canon with credits, the user's fan-made ones marked secondary; **kept in the repo only, not in the jar** [ANSWER 3 Dec: "Save all, mark which is which (Rec.)"]. The user wanted **no mention of Claude in the contributors** (§1).

## 7. Sound design and atmosphere

**General rules.** Every sound in the mod is **synthesised by Python scripts** in `tools/` (no recordings exist except where the user supplied songs). To use real recordings, replace the `.ogg` files (mono Ogg Vorbis) or edit `sounds.json`. Ambience cross-fades as you walk between levels. All have subtitles. The sandbox has no audio device: **nothing has ever been heard by ear by the assistant**; the author is the only listener. The user's standards for sound, repeated: *not* generic or "AI-sounding", never perfectly looped, varied in pitch/timing/intensity, imperfect, "the horror should come from the realism and the environment itself."

**Per-level ambience [README; scripts `make_ambience.py`, `make_fisher_mill_sounds.py`, `make_den_sounds.py`, `make_bacteria.py`, `make_momo_sounds.py`, `make_momo_screams.py`].**
* **Level 0:** looping fluorescent hum and ballast buzz, low room tone, faint beating tones, plus distant oddities (knocking, a reversed chime, a pressure swell, a groan in the walls, a second hum that stops dead).
* **Poolrooms:** a deep near-silent wash, cavernous reverb, water against tile, slow drones, drips; each area has its own.
* **Fisher Mill:** very quiet empty-building room tone and wind in the boarded gaps; creaks every 15–40 s; something dropping every 1–3 min; rarely, every 3–8 min, something worse (frame groaning, chains, footsteps a few floors up that stop, a moan in the ducts, a sliding door grinding).
* **Momo's den:** its own close, airless sound: slow breathing, a fly, a buzzing lamp, the hoard shifting every 10–25 s, drips, creaking shelves, a music box playing a few out-of-tune notes every minute or two, a faint off-key lullaby, a slow breath behind you. Heartbeat from the blob.
* **Potholes:** its own ambience plus the **dust storm** wall of sound.
* **Motion:** steam-calliope tunes by day, the dusk siren tune then one long wail at night.
* **Collective 🔒:** per-space: dry hum, hollow drone, tube buzz, drips, distant clangs and booms, concrete creaking, vent air, near-silence in the dark [ANSWER 1 Dec: "Per-space ambience (Rec.)"].
* **Parking Lot:** its own, per sector; plus the **Ouroboros** system below.

**The Level 0 intercom (PA) [ANSWER 25 Nov, 1 Dec].** One broadcast heard by everyone at the same moment (you join mid-track); gaps 20–60 s; never the same track twice running; each starts straight in (the chime was removed); plays on the Jukebox/Note Blocks slider; louder near a speaker (a floor away counts more than the same horizontal distance). Tracks: *All That Follows Is True*, *Old Home Not Yet Built*, *Still Life*, *Sealed Away*, *Furniture Lament*, *Childishly Fresh Eyes*, *Heavenly Windows*, *Into Each Other's Eyes*, and **rarely (1 pick in 30) *Pipes*** [ANSWER: "1 in 30 picks (Rec.)"]. **"Level 0 intercoms only (Rec.)"**: not heard in the Collective. ***Furnished Dead End* is off the air** and the file is **kept in the jar, unused** [ANSWER 1 Dec: "Keep it, just unused" (not Rec.; the recommendation was to delete it)]; "you re-add it later by sending it again" was the offered note. Where each song came from: the user supplied the audio; **[UNVERIFIED]** their source or rights.

**Momo's sound [README; `make_momo_sounds.py`, `make_momo_screams.py`].** A wavering distorted drone that grows as she nears, wordless breathy whispers (some reversed), a slow broken laugh while stalking, carpet footsteps with talons, a sliding screech when a hunt begins, a wet crunching bite, a distorted shriek when hurt, a heartbeat when close, a dying ballast buzz when lights fail, and a reversed rush of air cut off dead when she vanishes. While hunting: a long rising multi-voiced shriek, repeated every few seconds (heard to 48 blocks) and a short sharp one per lunge; while only watching/stalking: quiet ragged breathing, throat clicks, a wet rattle (within ~12 blocks).

**The Collective's crying 🔒 (Beta 1.0.02) [ANSWER 2 Dec].** Six synthesised recordings (quiet sobbing, crying between breaths, broken whimpering, someone trying not to be heard, harder crying that dies down, crying so faint it is almost the room tone), muffled by distance, a little corrupted "like a bad tape", never the same twice running, never from a place you can see, sometimes faintly in two places. The user's answers: *"Improve the synthesis. Make it uneasy and sound kind of distant and corrupted"*; the four older synthetic wails: **"Mix them in"** (not Rec.); subtitles: **"Keep a subtitle"** (not Rec.: it shows a direction arrow, which the assistant had warned gives away the source); timing **every 5–15 minutes** (as now). The assistant had said it **cannot make convincing real human crying**; the user accepted synthetic.

**Cassette audio:** tape character (hiss, flutter, dropouts), PA squeeze and static when a tape is in an input; PA cut-to-static and tape replays as Momo "untrustworthy communication".

**The Ouroboros Sector construction-site audio (Beta 1.0.02, the most recent work).**
* **Brief [BRIEF 5 Dec, "Overhaul Ouroboros Sector Audio – Realistic Construction Atmosphere"]:** the old sound was "generic AI-generated sound effects… robotic, repetitive, overly clean"; wanted drills, hammers, saws, metalwork, machinery and workers to sound like **genuine field recordings** of a decades-old site; no identical hits, no loops, no excessive reverb; distance, direction, muffling behind walls, room-dependent reverb; machines that start and stop independently of each other **and of the player**; "a drill several rooms away should sound like a drill several rooms away, not a drill playing at reduced volume"; "Do not simply apply random pitch changes".
* **Answers [ANSWER 5 Dec]:** sources **"Mix of both"** (not Rec.: the user would supply the hardest-to-fake families such as voices, drills, saws, and the assistant would synthesise the rest); distance method **"Baked variants + raycast (Rec.)"**; review **"Preview packs first (Rec.)"**; version **"Fold into Beta 1.0.02"**.
* ⚠️ **Never fulfilled:** the user **never supplied recordings**, and after listening to previews asked **"Remove 6_people from the Audio files"** (the sixth preview pack): **voices, shouts, boots, dragging and rustling were removed from the engine** (commit `91ac40b`). Everything in the library is **synthesised**. The "Mix of both" arrangement is therefore unfulfilled, and the **human-voice/footstep part of the brief is not implemented** (the workers' footsteps are the old, unchanged ones). Whether to try again with real recordings is open (§14).
* **Architecture [CODE + README]:** server `SiteStations` computes, from the world seed, up to **9 "posts" per floor per Ouroboros cell** (each of the 9 station kinds on at least one floor of every cell: nailing, concrete, metalwork, drill, saw, welder, compressor+generator, a drop yard, a ventilation hum) and sends them as `SiteStationsPayload`; the client `SiteDirector` derives what every post is doing from `(station id, game clock, EPOCH 2400)` so nothing is random, nothing goes out of step between players, and it **runs while no one is near**; `SiteAudio` plays `SiteVoice` instances. Takes: hammering 43, drilling 13, cutting 9, welding/compressor 6, dropped things 29, always-running 5 (28 s loops). **Six baked variants** per take: `nt`/`nh` (near, small boxed room / open hall), `mt`/`mh` (across the hall), `f` (far), `m` (behind a wall); chosen by distance, room type and a **raycast** (2–3 blocks of wall fully muffle, a thin pillar hardly, a whole floor always); about 5 dB per doubling of distance; nothing carries beyond 96 blocks; `maxVoices` 28 (a machine uses 2) with `makeRoom` voice stealing; nothing is pitch-shifted; no take plays twice running at a post. Config `config/backrooms_site_audio.json` (`enabled`, `volume`, `activity`, `range`, `muffling`, `maxVoices`, `workerSounds`). Subtitles: Hammering, Something clatters, Drilling, Sawing, Grinding, Torch crackles, Machinery runs. The library can be swapped for real recordings *without touching code* by naming files `site/<kind>_<take>_<variant>.ogg` (see README "Using recordings instead"); `tools/site_audio/check_library.py` validates it.
* **No OpenAL hook** was used for it (the user's second option, a live OpenAL low-pass filter, was **not** chosen), so it coexists with other sound mods. (The only sound-engine Mixin in the mod, `SoundEngineMixin`, exists so the **intercom broadcast can start partway through a track**; it is unrelated.)

## 8. Multiplayer systems

**Status first (be honest about it):** the mod has been built for multiplayer from the start (every brief says "multiplayer compatible"; logic is server-authoritative and the generators are deterministic from the world seed), **but it has never been run with two real clients**. The sandbox has no network, display or second player; every gametest runs a single client (integrated server). Treat multiplayer behaviour as *designed and unit-tested, not play-tested* (§12).

**Principles the author set:**
* **Server decides, client presents.** Real entity behaviour, RDD state, rifts, research, paper tracking and generation run on the server; hallucinations, perception effects, the construction-site mix and screen effects are client-side and **must never change the world or server state** [BRIEF 1 Dec, Momo].
* **Same world for everyone.** Levels are built as you approach, deterministic from the seed, so any player in any order produces identical results; neighbours always line up.
* **No ownership.** Anyone can build, run and use any RDD or rift, with the builder offline [BRIEF 1 Dec, transport rules]. Do not add owner locks or permissions without asking.
* **Two players, two stories.** Momo is deliberately built so that players in the same place can have different experiences (split encounters, a doppelgänger of a friend, a friend who seems to be missing) [BRIEF 1 Dec].

**What is shared and what is per-player [CODE/README]:**

| System | Scope |
|---|---|
| RDD machines, rifts, research computer state, the CAMERAS feed, experiment logs | **World / shared**: every player sees the same server state; a rift is an independent pair saved with the world; any player can use it; closing one never affects another |
| Research | **Per player**: the researched tier is a Fabric data attachment on the player (`RddResearch.LEVEL`, set by `unlock`). One player's research does not unlock crafting for a friend; a friend must read their own schematic. [CODE] |
| Level 0 intercom/PA | **One shared broadcast** for everyone, starting at the same moment for late joiners; PA Tape Input overrides speakers within about 100 blocks for anyone nearby [ANSWER 25 Nov (Rec.)] |
| Cassette audio | Files live on the server (`backrooms_cassettes`); the server sends each file once to nearby players, who cache it (`backrooms_cassette_cache`); a late joiner hears a playing tape from where it is [ANSWER 1 Dec: "Server sends it (Rec.)"]. The boombox is heard by everyone within 24 blocks; the Walkman only by the wearer |
| Ouroboros construction-site sound | **Identical for everyone** (derived from the game clock and the seeded post list, not from random rolls) and keeps running while no one is near [CODE `SiteDirector`]; each client mixes its own distance, walls and room |
| Momo | The **entity** is server-side and there is **one Momo in the whole world** (`maxActiveMomo` 1); her **memory is per player** (what that player has seen, how they escape); encounter count per player; the perception layer (false memories, silences, familiarity, doppelgänger, missing player) is **sent to or run on one player's client only**. She is never saved to disk |
| Doppelgänger | **Only with two or more players** [ANSWER 1 Dec: "Multiplayer only"]: a client-side copy wearing another player's skin; never touches the real player entity |
| Sanity, Thirst, sleeping-bag spawn, papers read | **Per player** (papers are remembered through death; `/backrooms papers`) |
| Dust storm (Potholes), Level 1 heat/fog/blackout | **World** state, synchronised to clients with payloads |
| Chalk marks in the Collective 🔒 | Real blocks, therefore shared ("shared with other players" was part of the option text) |
| Death and respawn | Dying in any backrooms level wakes you at a **random spot in Level 0** (built if needed), whatever your spawn point **[ANSWER 1 Dec: "Random spot" (not Rec.; the recommendation was "Nearby")]**; a sleeping bag set in the backrooms still takes priority; **items drop where you died** [ANSWER: "Drop where you died (Rec.)"] |
| Commands | `/backroomshelp`, `/backrooms where` and `/backrooms papers` are for everyone; everything else is operator-only [CODE: `Commands.LEVEL_GAMEMASTERS`] [BRIEF 24–25 Nov: "commands op-only"] |
| Debug | `/momo debug` is an operator panel on that operator's screen; normal players never see debug elements [BRIEF] |

**Networking** (custom payloads): Level 1 state, `SiteStationsPayload` (Ouroboros posts), site audio, intercom, pool state, dust storm, jumpscares, tape streaming (`TapeNet`), Momo perception, and the RDD (`rdd/Rdd`). All server→client except the computer UI and control inputs, which are client→server and validated on the server. **[CODE]**

**Things multiplayer players should be able to rely on (do not break):** a rift pair stays consistent for its whole life and across restarts; two machines never overwrite each other; nobody is teleported when a rift closes next to them; a Momo from one player's encounter never changes another player's world.

## 9. Implemented features

*(Everything here is in the code and was covered by a passing gametest at ship time **unless noted**; versions in brackets are the README's. Rates are the code's unless tagged.)*

**The Clockwork Suburbs (9 Dec, unreleased, Beta 1.1; replaces the flat Clock Dimension plane; plan and every decision in `docs/plans/clockwork-suburbs.md`) [CODE `clock/`; ANSWERS 9 Dec]:** all of it covered by gametest stills and logs only, **nothing hand-played, no sound heard**. Implemented: the 64-block-cell town builder (`Suburb`, radius 23 cells, kinds centre/park/houses/estate/base/outside, grid streets only), custom grass/foliage/lamps/tunnel blocks (`tools/make_suburb.py`), houses with garages/stairs/rooms, the police station (cells), shops, six civic buildings with first floors, parks, the Estate, bases; residents (`ClockManEntity`, 33 `Occupation`s, hats, saved homes/jobs, daily schedules, near-player spawning, `ClockSchedule`); mortality and the law (`ClockLaw`: wanted, taser, arrest and release, surrender by crouching, base warning then gunfire, items to a chest locked by the Base Locker Key, break-in 75/20/5, tunnel guards and hiding rooms); lamps and doors by night (`ClockNight`); Oosna/Momo visits (`ClockVisitors`: follow through the crack, worship and kneel, flee and shoot); anomalies (`ClockAnomalies`: house lights, daytime lamps, far bells, door colours, road jumps); audio (`ClockAudio`, `tools/make_town_audio.py`: hour chime, far bell, murmur); utility tunnels (`Tunnels`) with maintenance crews and guards; secret ways (`Secret`: military bunker behind a key door, estate shed with a hidden hatch). **Also implemented 9 Dec [CODE; ANSWERS 9 Dec]:** visible work and panic (modes, poses, sounds, `ClockLaw.runFrom`), cars (`CarEntity`, drive grid roads in lanes, brake for entities), square cul-de-sacs (kind 6), procedural photo-style road/wall blocks, a fuller military network (barracks, armoury, checkpoint, motor pool), and the **Clock RDD** (`ClockRdd`: brass 5x5 ring + core, research computer and 200-power generator within 8 blocks, 3x3 crack drawn as one picture via `CrackBlock` axis/tile, far crack at 25x on the overworld, Oosna crossing and rampage in `OosnaRaid`, containment by obsidian/crying obsidian/bedrock/reinforced deepslate/alloy, ring closes afterward). **Not built / approximations:** true curving cul-de-sacs, real photographs (blocks are procedural), cars off the grid, end-to-end sealed-room containment test, `ClockRdd` state survives restart; windows/doors fixes apply to newly built cells only; lamps by night/shop door locking only in the town centre built the new way. Numbers tagged [DEFAULT] in the code are Claude's, unapproved.

**The Dreamworld (8 Dec, unreleased):** all eight areas, slit chain, Sky Platform falls, the hole to Motion, custom blocks, config, op entry, gametest (see §3). 

**World and levels:** Level 0, twelve floors, weighted zones (offices, large rooms, corridors, atriums, unusual) with ten wallpapers, doorways, baseboards, crown molding, outlets, light switches, thermostats, round arches, stray furniture, stockrooms and supply boxes, pitfalls, a basement, abandoned labs, intercoms, flickering wallpaper, crawl holes to the Fisher Mill, stairwells to the Parking Lot, a Door to Motion [Beta 1.0 and earlier]; the **Backrooms Generator** and **Full Backrooms Generator**; the **poolrooms** as an endless five-level dimension (eight white and four blue area types) plus the old pools under Level 0 and the deep drain [Alpha 1.12]; the **Parking Lot** (four floors; Aquila base, Gild, Gothic, Ouroboros, Fabled sectors) with heat, fog, blackouts, thirst [Alpha 1.11–1.12.01]; the **Fisher Mill** (ten floors, 150×125, four stairwells, muddy and flooded basements, Momo's den, the blob, the Lifeform) [Indev 0.10–0.13]; the **Potholes** (2048×2048, obelisks, relics, strange rooms, dust storms) [Indev 0.15, Alpha 1.07]; **Motion** (the town, hills, castle on a cone, vehicles, interiors, day/night, Animations) [Alpha 1.06–1.10]; **The Collective 🔒** (nine sector styles, four landmarks, three strata, notes, chalk, sanity drain, hazards, crying, paintings, exits, misfires) [Beta 1.0, 1.0.01, 1.0.02].

**Creatures:** Momo (two looks, four states, false sightings, trailing in the basements, dancing to Too Hood), the Momo Mind (memory, deception, personality, small events, ten rare encounters, doppelgänger, cameras, radio, debug), momolings, the Bacteria (five kinds, losable), the Fisher Mill Lifeform and blob, Smilers, Ouroboros workers, Animations, death jumpscares (3D lunge) and the low-sanity Momo jumpscare.

**Machinery and tech:** the RDD in three tiers (ring multiblock, towers, wires, cradle, regulator/control/computer/generator, research, modules, lab blocks, portal renderer and animations); the research computer desktop (RDD CONTROL, CASSETTE BURNER/INFO, DIAGNOSTICS, CAMERAS); security cameras; radio; cassettes, Walkman, boombox, PA tape input; the Camp block sets and camp items; flashlight (beam, batteries, recharges at outlets) and lantern; the survival and sanity systems (sanity drains per table; Almond Water; thirst only in the Parking Lot); loose outlets; rifts from the old EM Sensitive Block (existing only).

**Lore and documents:** 120 lore papers (8 serial stories), RDD research documents, the RDD Build Guide book with blueprints, paper tracking and `/backrooms papers`, field notes.

**Sound:** the synthesised ambience for every level, the PA with ten tracks, four tape-only songs, Momo's full sound set, the six cries, the Ouroboros construction-site system.

**Commands:** `/backroomshelp`, `/backrooms where|papers` (all); op-only: `/backrooms` (noclip), `exit`, `go <level>`, `locate`, `hint`, `sanity [set]`, `kit`, `generators`, `storm`, `loosen`, `reset confirm`, `/backroomskit`, `/momo …`, `/bacteria spawn`.

**Config files:** `backrooms-momo.json`, `backrooms-momo-mind.json`, `backrooms-bacteria.json`, `backrooms_level0.json`, `backrooms_rdd.json`, `backrooms_collective.json`, `backrooms_site_audio.json`.

**Release history and what each version added** is in `CHANGELOG.md` (the README's Versions table is the player-facing record). Version names: Indev 0.01–0.16 (17–20 Nov), Alpha 1.0–1.15.02 (20–25 Nov), **Beta 1.0 "The First Overhaul"** (1 Dec), **Beta 1.0.01 "The Momo update"** (2 Dec), **Beta 1.0.02 Fixes** (3 Dec; also now carrying the Ouroboros audio, the Collective paintings/void fixes, the computer and portal fixes and the Parking Lot stair headroom).

## 10. Partially implemented features

| Item | What exists | What is missing | Source |
|---|---|---|---|
| **Ouroboros audio, "Mix of both"** | A complete, synthesised system (§7) | The user was to supply recordings for the hardest-to-fake families (voices, drills, saws); **none were ever supplied**. Voices, footsteps, dragging and rustling were **removed** on request ("Remove 6_people"). So the brief's "Workers: distant indistinct voices, footsteps, movement" is **deliberately absent** and the "genuine field recordings" standard is **unmet** (all synthesised, never heard by the assistant) | ANSWER 5 Dec; BRIEF 5 Dec; commit `91ac40b` |
| **Momo's ten rare encounters** | Ten are implemented | The brief's **THE REFLECTION** was skipped by the user; **SURVEILLANCE** (from the brief's separate "Surveillance Encounter") fills the tenth place; the user's approval of that substitution is not recorded | ANSWER 1 Dec; §4 |
| **Momo's bell** | One ring sends her away | Ringing it twice has **no consequence yet** (the user chose "She follows you everywhere" for Beta 1.1) | ANSWER 3 Dec; plan |
| **The Collective's plaza grate** | The grate exists in the cylinder plaza | It leads nowhere (the user chose "A new small level", a dark flooded under-plaza with the lamp still lit and a long ladder out) | ANSWER 3 Dec; plan |
| **RDD destinations** | Overworld ↔ Level 0, plus the 🔒 Collective misfire | The brief's tables with Level 1 / Level 2 / "other" rows; tier 2 "destination calibration" and tier 3 "exact destination selection" (no UI; the machine only reaches Level 0 and the Collective). The user said "I'll let you know" | BRIEF; ANSWER 1 Dec |
| **Tier 1 first-RDD path** | Recipes and research exist | A likely progression deadlock/long gate (the tier 1 core needs Anomalous Alloy, which needs tier 2 and 3 research; §5.6) | CODE 5 Dec |
| **Computer UI and portal walk-in** | Rewritten and fixed in 1.0.02; gametests pass (`DesktopUiClientTest`, `RddWalkClientTest`) | The user reported them failing in real play on 5 Dec; the fixes are **unconfirmed by them** | §12 |
| **Hiding the Collective** | README divider, version table wording, `/backroomshelp` | `/backrooms go` tab-completion still lists it | ANSWER 2 Dec; §14 |
| **Furnished Dead End** | The audio file is in the jar | It is not on the air (off for now) | ANSWER 1 Dec |
| **Level 1 creatures, poolrooms creatures, Collective creatures** | Smilers and workers in the Parking Lot only | The user said they would say when they have ideas | ANSWER 24 Nov, 1 Dec |
| **Momolings** | Original design | The redesign was explicitly **not** applied to them | ANSWER 2 Dec |
| **Old worlds** | New Level 0 sections use 12 floors; old sections keep one floor | Seams are possible where old meets new; Collective void sectors built before 1.0.02 keep their tunnels | ANSWER 1 Dec, 5 Dec |
| **The brief's Collective interview and design document** | The interview happened (nine questions) | **[UNVERIFIED]** whether a written design document was produced and approved before coding; the user answered "Fold it into Beta 1.0" and the work proceeded | BRIEF 1 Dec |
| **The field guide** | An archive the user receives (a published page with photos), updated on request | Not part of the repository or the mod; its location is not recorded here | ANSWER 2 Dec |

* **Beta 1.2 stage 2, PARTIAL [CODE, 11 Dec]:** new Level 0 sections are V3 (marker `#v3`): one main floor, no tower, per-column half-block split levels (`Layout.rise`, slab ramps walkable without jumping, sunken zones keep the absolute ceiling), ceiling heights 3/4/5-6/8-12 by share (`L0Config`), soffits and crown trim at ceiling steps. Tested by `Level0V3ClientTest` (24 plans, 0 steps over half a block, world walk over two sections: 0 columns cut off). `L0Config` is version 3. **Finishes done [CODE]:** four new wallpapers (diamond, leaf, gilt, silver; `tools/make_wallpapers3.py`), finish shares in `L0Config` (classic 60, pale 12, arcade 10, manor 8, waiting 5, red 3; worn classic 1 in 10) with a height bias; red rooms = floral paper on red carpet **[DEFAULT]**. **Timing [CODE, 11 Dec, sandbox, cold]:** 6 sections took 20.6 s as V2 and 22.6 s as V3 (about +10%), so the Full Backrooms Generator 5x5 (75 s before) should land near 80-85 s; not measured end to end. **Floors done [CODE]:** wood plank (manor), mustard carpet (waiting), pale carpet (pale halls), each as block + slab (`tools/make_level0_floors.py`); mapping is **[DEFAULT]**. **Lights done [CODE]:** the Level 0 light and flickering light blocks have a `style` state (0 old panel, 1 four-tube panel, 2 round downlight, 3 slit; `tools/make_level0_lights.py`), chosen per finish **[DEFAULT]**; a relight that rebuilds the default state (e.g. the Director) falls back to style 0. **Headroom rule [CODE]:** a raised zone is only dealt when its ceiling leaves 3 blocks. **Hanging tube [CODE]:** a separate block `level0_hanging_tube` in the top air cell (no collision, light 14), about 1 column in 400 without a lamp in zones 4+ high **[DEFAULT rate]**; the separate block was the author's choice [ANSWER 11 Dec]. **Stage 3 slice 1 [CODE, 11 Dec]:** unusual zone kinds `pit_grid` (a field of 1x1 pits on a grid, drops into the existing pit/basement system, **[DEFAULT]** weight 10) and `long_hall` (a narrow corridor along the zone's long side, zone long side >= 50, weight 4; only as long as its zone, up to about 80, not the ~180 of the brief); the hanging tube has 5 tilt models (0, 22.5, -22.5, 45, -45 degrees); flickering wallpaper `THEME` extended to 0..13 so patches on the new papers no longer crash. **Not built yet:** dark baseboards, furniture, wooden doors, partial upper/lower floors (+-6..10) with stairwells, V3 outlets/props on raised or sunken columns.
* **Beta 1.2 stage 3, PARTIAL [CODE, 11 Dec]:** furnished kinds `waiting_room` (silver paper, mustard carpet, wall chairs, back-to-back rows, water cooler model, radiators, wall TV), `manor_suite` (gilt, wood, wardrobes, cabinet desk with bentwood chair, a quarter turned away) and `study` (octagonal table, bentwood chairs, shelves) in V3 only; lounges get a wardrobe and wall TV. Unique areas, first versions, V3 only, as unusual-zone variants with `[DEFAULT]` weights in `L0Config` (thresholds 3, dead lights 3, break room 2, lone chair 3, living corner 3, low rooms 2, exhibit 2, instead of the brief's one chance per section): Thresholds (damask, 4-wide halls, lintels every 3rd cell), Dead Lights (one lit panel per room), Break Room (white, wood, octagonal table), Lone Chair (tan corridor, one dark chair), Living Corner (sofa, table, chair, a bench in place of the sign), Low Rooms (3-block rooms; NOT sunken, no navy carpet, no ledge, a washing machine stands in for the dehumidifier), Exhibit Corridor (straight, floor-level alcoves with a chair, cooler, basket or stool; no curve, fan or other-level scenes). **Not built:** Crawlspace, Showroom, Chamfered Passages, Overhang, Leaning Pillars, the mirror room, the water cooler's thirst refill, perception events (lone chair moving, pillars straightening), wooden doors, dark baseboards, partial upper/lower floors, outlets on raised columns. **Lights:** a 3D version of the three new light styles was tried and reverted at the author's request [ANSWER 11 Dec: "Go back"]; the patch is kept outside the repo.
* **Crawlspace, first version [CODE, 11 Dec]:** `BackroomsGenerator.placeCrawl` (V3 only, `L0Config.crawl` 0.35 per section and `crawlHatches` 3, both **[DEFAULT]**): 3 ladders (vanilla ladders) against walls rise through a hole in the ceiling to a dark oak-plank tunnel 2 high at `CRAWL_Y` = 17 blocks above the main floor, joined by L-shaped tunnels; ladders climb both ways. Test hook `forceCrawl`; the V3 test checks every ladder is continuous and the mouth is clear. **Not built:** loose tiles to look and drop through (an attic this high would make drops deadly: needs a lower, local attic), muffled sound, joists/ducts/insulation/cables, exits onto upper floors or the Showroom, keeping Momo and the Bacteria out (the tunnel is 2 high, not low enough to stop them by size).
* **Leaning Pillars, first version [CODE, 11 Dec]:** unusual variant `leaning_pillars` (zone at least 30 x 30, `L0Config.leaning` weight 2 **[DEFAULT]**): wallpaper pillars every 6 cells built from `level0_leaning_pillar` blocks (`HomeBlocks.LeaningPillar`, 162 generated models: classic or leaf paper, shifted -4..+4 px on x and z) stacked so each leans away from straight, more toward the middle of the hall; collision stays a straight cube. The lean shows as small 1-px steps at each block joint, not a smooth tilt (model JSON cannot shear). **Not built:** the perception event (a pillar straight when you look back).
* **Chamfered Passages, first version [CODE, 11 Dec]:** new arch shape `ArchBlock.Shape.CHAMFER` (a straight 45-degree cut, smooth slab; generated for every wallpaper by `tools/make_arches.py`) and unusual variant `chamfered_passages` (zone long side at least 30, `L0Config.chamfered` weight 2 **[DEFAULT]**): pale pinstripe paper, a 2-wide passage that shifts one block sideways now and then, a frame every 5 cells (wall above, chamfered corners either side). **Simplified:** the passages are straight with one-block jogs, not gently curving, and the openings are chamfered at the top only.
* **Overhang, first version [CODE, 11 Dec]:** unusual variant `overhang` (zone at least 24 x 16, `L0Config.overhang` weight 2 **[DEFAULT]**): a 9-high room; a 4-wide carpet stair of 3 steps up the west wall to a wallpaper slab at 3 blocks that juts out over the room with nothing under it (2-high gap, no ceiling lights above it); sometimes a supply box at the back of the gap. **Not built:** Momo watching from the dark, papers under it; the gap is not pitch dark (lighting is not changed, only the lights are left out); built with extras, not the half-block split-level system.
* **Showroom, first version, ADAPTED [CODE, 11 Dec]:** the brief says upper floors only; V3 has no upper floors, so it is an ordinary unusual variant `showroom` (zone at least 40 x 14, `L0Config.showroom` weight 1 **[DEFAULT]**, rarer than the others): 8-wide bays in a row, each its own wallpaper, carpet and pillar (every third pillar striped), partitions with a 4-wide gap, round downlights. **Not built:** gabled roof, ceiling fans, glass-block platform, blinded window, the sealed Water Damage bay (needs stage 4), the upper-floor/crawlspace access. Whether it should move to the crawlspace attic is open [UNVERIFIED author's wish].
* **Stage 4 Water Damage (Level 0.11), first slice [CODE, 11 Dec]:** `level0/WaterDamage.java` builds the floor in place of a muddy basement (`Level0Basement.WATER_SHARE` 0.34 **[DEFAULT]** of lower floors, so about 2% of sections; same stair, same 9-block depth; `Built.water`). The sump is the walkable cell furthest from the stair; each column's stage is its walking distance to the sump (4 within 20%, 3 to 45%, 2 to 72%, else 1), so stages blend. Blocks (`tools/make_level0_water.py`, `level0/WaterBlocks.java`, 15 blocks, 4 random texture variants each): damp wallpaper low/high, peeling, mouldy dots, wainscoting, green plaster, stained concrete, bare concrete / terracotta / mossy carpet / wet concrete floors, stained / popcorn / joists ceilings, and the water film (no collision, slows 14%; does not flow). Stage 1: damp paper, carpet with terracotta patches, warm four-tube lights; 2: peeling paper, bare concrete, stained ceiling, half the lights; 3: green plaster or dots over wainscot, mossy carpet, popcorn ceiling with joist holes, 30% lights; 4: stained concrete, wet floor, film everywhere, 1-2 blocks of real water in the sump, 12% lights. Supply boxes 0.3%. Test: `WaterDamageClientTest` (forced; photos of every stage). **Not built:** furniture and clutter, bedrooms, painted arrows, dripping and sounds, intercom effect, per-stage ambience, the sanity drain, Hydrolitis from floodwater, empty water coolers, the stair's wet steps, the rotten floor patch and pit-grid drops, damp warnings on the main floor, soaked supply boxes, papers, the title card, Momo/Bacteria rules (the Bacteria avoiding deep water), outlets, ceiling collapse chunks and moss props, the sealed Showroom bay.
* **Water Damage, slice 2 [CODE, 11 Dec]:** painted arrows (`water_arrow`, a `WallDecalBlock`, 4 variants: right, left, and both crossed out in red; `tools/make_level0_water.py`) on the walls at 2.0 / 4.0 / 7.0% of wall-side cells in stages 1-2 / 3 / 4, pointing along the walk to the stair (80%), the wrong way (10%) or crossed out the wrong way (10%) **[DEFAULT rates]**; a few things left behind (stage 1: stool or basket; stage 3: armchair, wardrobe, bookshelf, cabinet desk, coffee table or basket, 3% of wall cells). Sanity: new `Place.WATER_DAMAGE` (0.13/s, plus 0.02 / 0.07 / 0.12 by stage, read from the nearest of its blocks **[DEFAULT]**; `/backrooms where` says 'Level 0.11, Water Damage'). Title card: the vanilla title 'Level 0.11' with 'Water Damage' as the subtitle, shown the first time a player is there in a run (not saved across restarts) **[DEFAULT]**. **Not verified:** the title card and the sanity drain were not exercised by a test (the test runs with sanity paused, creative). **Still not built:** beds, bedrooms, dressers, lamps, boxes of rags, sconces, rubble and moss props; the changing arrow event; dripping and sounds; intercom effect; Hydrolitis from floodwater; empty water coolers; rotten floor patch; soaked boxes. (Papers done 11 Dec: ten, `tools/stories_water.py`, Lore place `water`, loose-sheet block `water_paper`, `WaterDamage` places them at 0.0004 per open floor cell in stages 1-3 **[DEFAULT]**; test counts them.)
* **Stage 5 The Exit, first version [CODE, 11 Dec]:** `level0/ExitDoor.java` (three blocks: lower door, upper door, green EXIT sign; `REAL` property; sign glows 9; `tools/make_level0_exit.py`), `ExitDoors.java`, placed in V3 sections by `BackroomsGenerator.placeExit` (same wall search as the odd door but set into the wall; `Layout.exitDoor`): real 1 section in `L0Config.exitReal` = 300, fake 1 in `exitFake` = 30 **[BRIEF]**, rolled from the world seed and the section so it is repeatable. Real door: out to the overworld at x and z times 12 on a dry surface spot (searches 30 blocks), title 'You got out.', hidden advancement `backrooms:you_got_out` (child of `story/root`), sanity and stamina filled, return point cleared; it stays. Fakes (kind from the door's position and the seed, so always the same): 0 closet (a 3 x 3 dead end 14 below the dimension's top, EXIT sign on its back wall, **the door you came in by is behind you and takes you back, a [DEFAULT] so no one is trapped**), 1 long walk (a few sections away, by teleport, not a built corridor), 2 wall (the door turns to wallpaper), 3 deeper (**Water Damage stage 4 / the Studio are not reachable this way yet, so it is the long walk**). Test `ExitClientTest` (real lands dry at about 12x; kinds 0-2 behave). **Not built:** the white flash, daylight and wind sound at the door, thirst filled, `/backrooms locate exit`, a rate check over many sections, 'deeper', the corridor of the long walk. Public wording stays 'a way out that very few will find'.
* **Stage 5b The Exit opens onto glowing white [CODE, 11 Dec; the author's words: "When you open the door, there should be glowing white behind it, and when you walk in you get teleported to the overworld"]:** `ExitDoor` has an `OPEN` property; right-clicking either half swings it (`ExitDoors.swing`): both halves become a collision-free glowing white cube (`exit_open` model, `exit_glow.png`, light 15, `emissiveRendering`). Walking into it (`entityInside`) runs what opening used to run (`ExitDoors.open`): real = overworld, fakes as before. In screenshots the white renders as light grey, not blown-out (not checked in a real client).
* **Stage 6 The Abandoned Studio, first version [CODE, 11 Dec]:** `studio/` (`Studio`, `StudioBuilder`, `StudioBlocks`), dimension `backrooms:studio` (flat, one bedrock layer; dimension type, biome copied from the poolrooms, dark fog), assets from `tools/make_studio.py` (30 blocks: studio wall/baseboard/rail/floor/ceiling/light/speaker/cabinet/desk/void, `sub_*` and `street_*` suburb/street blocks, both in natural colours (the street's blocks were red-tinted until 11 Dec; see §13)). Cells of 32: one room (14-25 across, 8-10 tall) and 3-wide, 4-tall corridors; E/W links always, N/S by hash with every fourth column always joined (connected grid, tested). Rooms: mirror wall (55%, reuses `l94_mirror`), 3-7 speakers (floor/stacked/pole), 1-3 cabinets, 28% a mixing desk, 70% a fan (iron bars), 4% a shelving tower, black-carpet cables. Dead ends with a door when a cell has no north corridor: stage door with EXIT sign (about 16%), plain door to the Hollow Suburb (2%), plain door to the Red Street (0.66%) **[DEFAULT rates]**. Stage doors, and the back doors of Red Street houses, lead to Level 0 (random spot) **[DEFAULT: no concrete stair or hatch]**. The bottomless pit (`StudioBlocks.Void`, KIND 0) sits 3 below the floor in one hole of 1 in 3 pit grids (`L0Modules.DEEP_PIT_CHANCE` **[DEFAULT]**, `Layout.deepPit`); falling in lands you in cell (0,0) unhurt. The Hollow Suburb (x=400000: mezzanine, balustrade, 14 stairs, 8 houses, one streetlight, ceiling 44) and Red Street (x=500000: 100-long street, 6 houses, tunnel with `Void` KIND 1; each pass `Studio.tunnel` counts a loop and `varyStreet` re-rolls which one house has an open oak door (others iron doors), gates, lit windows, a figure from loop 1, streetlights going out) are single pieces built on first visit. `/backrooms go studio|hollow_suburb|red_street` (operators). `Sanity.Place.STUDIO` 0.05/s, `RED_STREET` 0.3/s. Ten papers `tools/stories_studio.py` (place `studio`), found by opening cabinets (about 1 in 4, once each). Test `StudioClientTest` (pit lands unhurt, 49 cells, grid connected, stage door out, one open house per loop, photos). **Not built:** all sound, speaker events and feedback, tapes through the desk, mirror's wrecked copy, wall niches, steps/split levels, the stair up, `/backrooms locate`, passing car, houses shifting, "ordinary pitfall" variant.

## 11. Planned features

**Beta 1.1 "Days before Fisher Mill Update" (decided, not started).** The user said *"Ask questions now. Actually start working on Tuesday."* Work starts **Tuesday 8 December 2026, 9:00 US Pacific** (ANSWER 3 Dec: "Morning", "US Pacific (Los Angeles)"). A scheduled task (`trig_01Gj68YnQ8c9zkCRGhMpi549`) is set to fire then. **Nothing from this plan has been started; no stubs exist.** The authoritative brief and decisions are in `docs/plans/days-before-fisher-mill-update.md`; **read it before starting**; it is summarised here, not replaced:

* **Version:** "Beta 1.1" [ANSWER 3 Dec, not Rec.: the recommendation was Beta 1.01]. ⚠️ This is a deliberate break from the stated "+0.01 per feature" rule.
* **Order:** Motion first, then the other entities, the Animated King and the weather, then the smaller ideas; send photos at each stage [ANSWER 3 Dec: "Motion first, then the rest (Rec.)"].
* **Motion redesign:** rebuild the whole level against the official Backrooms Wikidot entry (`references/level94/`): Main Town, Endless Hills, the Floating Castle on a transparent mountain, the castle interior as a bright fun-house with an animation studio holding a miniature of Motion, day/night cycle with siren-pole music by day and none at night, weather (**Clayfall** blue clay-like droplets; **Snowstos** a hazardous snow-like fall with a status effect and a visual warning, both uncommon), 1930s–50s stop-motion look. **Old Motions are wiped** and rebuilt fresh [ANSWER 3 Dec: "Rebuild Motion fresh (Rec.)"]. **The mountain fades in as glass within about 30 blocks** [ANSWER: "Fades in as you approach" (not Rec.)].
* **New entities [ANSWER 3 Dec]:** **Robo-Men** (vintage toy robots; by day turn you back at the gate: a warning, then a hit if you insist; at night the gate opens and they leave refugees alone unless you touch protected things [Rec.]); **the Animated King** (throne room; seems friendly, tries to turn wanderers into Animations; a nightmare-themed trial; **failing it = death with a jumpscare** (not Rec.; the recommendation was "you start to become one"); passing it = a burst of light to the town or another main level); **Male Deathmoths** (large moths swarming to light at night). **Not this update:** Skin-Stealers, Hounds, Death Rats. ⚠️ The plan says *"Smilers also appear in Motion at night"*: that comes from a parenthetical in the user's brief ("Male Deathmoths (Smilers also)") but **not from any question/answer**; confirm before building.
* **The smaller ideas** (the brief's list has **11** bullets; the plan and the question text say "ten"; ⚠️ count mismatch): (1) **Momo's bell rung twice**: permanent for that player in that world: she follows them everywhere, appearing in every level (even ones she never goes to: the Parking Lot, the poolrooms) [ANSWER 3 Dec: "She follows you everywhere" (not Rec.)]; (2) **the Collective's plaza grate** → a new small flooded under-plaza level, lamp still lit, a long ladder out [Rec.]; (3) **the castle dinner table's place card with your own name** actually exists; (4) **room tone that changes by floor** in Level 0 (quieter, more "dead" higher up); (5) **rare "wrong" rooms** (a window showing your own house, a thermostat with your name); (6) **a door with your house number** in Level 0, made from the **world's overworld spawn point**, opening to that spawn, **once per world** [ANSWER 3 Dec: "From the world's spawn (Rec.)"]; (7) **an eighth sector code** in the Collective that is on no wall, reachable only through the survey notes' clues; (8) **the Department's last broadcast**: a PA message once per world at a random time, never repeated; (9) **footsteps that change with the floor** (carpet, wet carpet, tile, concrete, mud), some levels adding a second set slightly out of step; (10) **muffled music through walls** in Level 0 (someone's radio), very rare; (11) **breathing in the Parking Lot's vents**, which stops when you stop.
* **References:** save official Wikidot images (credited, marked canon) and the user's uploads (marked fan-made) in `references/level94/` (repository only, not in the jar) [ANSWER 3 Dec: "Save all, mark which is which (Rec.)"]. ⚠️ the folder already exists with `user-supplied/` content; check what is there before saving more.
* **Technical rules from the brief:** inspect the current Level 94 code first, present a plan, ask about uncertainties; incremental; keep the architecture; do not break other levels; do not remove features without approval; test generation, multiplayer, chunk boundaries, entity behaviour; playable functionality, not a mock-up; synchronised, persistent day/night; chunk-based generation, minimal ticking.

**Other planned or wished-for things (not scheduled):**
* **Level 1 / other creatures** when the user thinks of them.
* **RDD lower-tier destinations** when the user decides.
* **Real audio recordings** for the Ouroboros families, if the user supplies them (the library is built to accept them).
* **Re-adding *Furnished Dead End*** to the PA when the user says so.
* **Tidy-ups owed (`TODO.md`):** push the git tags (the user pushes them from their machine), delete the empty `mill/` directory, confirm the 1.0.02 computer and portal fixes in real play, deal with the README's stale lines (Appendix B) once the user agrees.

## 12. Known bugs and technical limitations

**Unconfirmed in real play (highest priority to verify):**
* **The Clock RDD, work/panic, cars, cul-de-sacs (9 Dec):** gametest stills and logs only; nothing hand-played; no sound heard (the panic scream is a pitch-shifted tick). Cars drive only on grid roads and their turns snap. The raid's lightning/fire/roar and the sealed-room containment are tested only at block level (obsidian/alloy survive, planks break), not as an end-to-end sealed room. Open rings are saved (`RingData`) and restored on server start (9 Dec); a normal stop still closes them. Cars' turns are eased (not watched in motion). Old built cells keep the old blocks. `ClockVisitorsClientTest` flaked twice in a nine-test run (Momo/Oosna timing: residents not panicked, `near=3` of 6) and passed twice alone; `RddClientTest` still has its ~6% flake.
* **The Dreamworld** has only been seen through gametest screenshots (software rendering), never played by hand; its chime has not been heard; terrain steps are one block high (no smoothing); building a cell is synchronous, so a very fast player could outrun the builder (arrival cells are built before teleporting).
* **The research computer UI and the RDD portal walk-in.** On 5 Dec the user reported "the computer ui doesn't work, the buttons don't work, and if you stand in the portal you don't teleport". Answers: "Nothing reacts at all"; "Yellow window is open and flickering"; playing "the newest 1.0.02 zip". Both were reworked in Beta 1.0.02 and the gametests (`DesktopUiClientTest`, `RddWalkClientTest`) pass, **but the user has not said it works in their real game.** The gametest runs in a sandbox without a real mouse or a second client, so a pass is not proof. `RddClientTest` has a **~6% flake** (its "malfunctions never happened" check).
* **Multiplayer has never been played with two real clients** (§8).
* **Nothing has ever been heard by ear.** The sandbox has no audio device; all sound is synthesised and checked by waveform/spectrogram scripts and "dry run" tests. The user is the only listener. Real-play judgement of the Ouroboros audio, the crying and Momo's sounds is **unknown**.
* **Performance on real hardware is unmeasured.** Level 0 lag was optimised once (task "Optimize Level 0 lag", Beta 1.0); twelve floors and the Collective's 256-block sectors are built as you approach.

**Known defects and limits:**
* **Collective void sectors built before Beta 1.0.02 keep the tunnels under them** (and old towers/walls stop short); only new sectors get the fix [ANSWER 5 Dec: "New sectors only"]. An operator can wipe with `/backrooms reset confirm`.
* **Likely Tier 1 core progression gate** (Anomalous Alloy; §5.6). Not yet play-tested.
* **The ring's opening is about 7 across in code**, though the user's chosen option said "about 5" (§5.3).
* **Old Level 0 sections keep the old one-floor layout**; seams are possible against new twelve-floor sections.
* **Momo and Bacteria configs are replaced on a version bump** (`configVersion`): a user-edited `backrooms-momo.json` from an older version is overwritten with defaults on load.
* **The release zip is 100,893,162 bytes (≈96.2 MiB)**, close to GitHub's 100 MiB file limit (warning at 50 MB). Any new audio or textures may push it over; check `ls -l dist/` before building a release. Only one zip is kept in `dist/`.
* **Git tags.** Local tags `alpha-1.0 … alpha-1.15.02` and `beta-1.0` exist; GitHub refused tag pushes before (403) and, after the history rewrite, GitHub's tags may point at old commits. There is no GitHub Release page. **[UNVERIFIED: cannot reach GitHub from the sandbox]** The user pushes tags from their own machine.
* **Four commercial tracks are baked into the jar** (*Christian Dior Denim Flow*, *LIKE THAT (Remix)*, *Armed & Dangerous*, *Too Hood*). The user was warned and chose "Bake it in anyway" for Denim Flow; the same decision was applied to the others without a separate rights discussion (§14). This is a **user decision, not a bug**, but is a distribution risk.
* **An empty untracked directory `src/main/java/net/lal/backrooms/mill/`** remains from the `mill` → `fisher_mill` rename; harmless.
* **`/backrooms go` tab-completion still lists `collective`.**
* **Level 94 / Motion is slated to be wiped and rebuilt in Beta 1.1.** Anything built in it is lost.
* **The Wikidot references:** Motion's reference images are CC BY-SA; the user's fan-made uploads are only secondary references. Do not ship them in the jar.
* **Sandbox limits:** no display (Xvfb with lavapipe software rendering), no audio, no outbound network beyond the git proxy. Tests are Fabric client gametests; a narrowed `src/gametest/resources/fabric.mod.json` is produced by `/tmp/claude-0/runtest.sh` during a run and **must never be committed**.

### Appendix B. Stale or conflicting lines in `README.md` (items 1-7, 9 and 11 fixed 8 Dec on the author's word; 10 still open; 8 resolved: SURVEILLANCE is the tenth)

1. **Level 0 zone table:** atrium weight "10" (code 1).
2. **Stockrooms:** "about one section in two has a stockroom district" vs the user's 1 in 10 and the code.
3. **Momo's config table** (configVersion 3, 400, 0.08, huntProbability 0.6, resumeHuntChance 0.55): code is configVersion 6, 600, 0.4, 0.35, 0.25.
4. **Momo's top description** ("1.5 blocks tall", classic look only) does not describe the new look.
5. **Fisher Mill** "about 1.35x as likely as in Level 0" (line ~710): code uses ×1.6 chance and ×0.75 cooldown against Level 0's ×0.25/×4.
6. **Her pictures:** "about one tunnel cell in eight" (now 1 in 5; main-level 1 section in 12 not mentioned there).
7. **Perception intervals:** README "6 to 10 in the Fisher Mill" vs code 6000–10000 ticks (5 to 8.3 min).
8. **"The ten very rare encounters"** includes SURVEILLANCE, not THE REFLECTION.
9. **Intro (lines 7–9)** hints at the Collective ("an impossible concrete megastructure") above the spoiler divider.
10. **Versions table row 1.0.02** is dated 3 Dec but carries work through 5 Dec.
11. **The same 1.0.02 row names The Collective outright** (about six times, e.g. "the Collective's mines and void"), although the author's rule is that the version table says only "a secret level" (the Beta 1.0 and 1.0.01 rows do). The table sits above the spoiler divider, so this is a visible spoiler leak.

* **Furnished rooms limits (11 Dec):** no warm tungsten lights, no bicycle, no piano sound; some rooms are sparse; a floor plan can still leave one or two furniture-enclosed open cells (3 of 216 test floors; no pocket over three cells); explored sections are not rebuilt; seen only in test stills.

* **V3 detail placement [CODE, 11 Dec]:** outlets, props, intercoms, noclip and crawl holes still use the fixed y = origin+1, so they only appear on main-floor-level columns; extras on odd (half-block) columns are cleared. Pits and the edge strip are pinned to the main floor.

## 13. Important established decisions

- **[ANSWER 12 Dec, asked via AskUserQuestion] Beta 1.2 sound, the Lodger and the stage door.** Sound: *Synthesise all of it (Rec.)* (Studio room tone, fan hum, speaker events, feedback squeal, tape playback, Water Damage drips and waterlogged intercom, Exit wind, Red Street hum; tagged unheard). Lodger: *Sound only for now* (ceiling sounds, no entity; secret). Stage door: *Concrete stair and hatch (Rec.)*. **Built 12 Dec [CODE]:** `tools/make_beta12_sounds.py` (25 sounds, wired in `LevelSounds`/`LevelAmbience`/`sounds.json`; never heard by ear; tapes through a desk and the waterlogged intercom are NOT built); ceiling shifts every 5-12 min in Level 0 `LevelAmbience` ([DEFAULT] rate); the stair at `Studio.STAIR_X` 600,000 (`StudioBuilder.stair()`, 48 steps; top of it = `Studio.emerge` into a random Level 0 spot, not a real storage room; [DEFAULT] shape). Also built as [DEFAULT] extras (the author gave the list "Studio extras (stairs, wall niches, the mirror's wrecked copy, speaker behaviour)" and "Water Damage events and effects (arrow change, drips, Hydrolitis, bedrooms, the rotten floor patch)" but no numbers): niches 35% of rooms, wrecked mirror 18%, feedback squeal when sprinting near a speaker (1 in 10 per second, -3 sanity), drips from stained ceilings, bottled floodwater = Level 1 puddle water, arrows turning behind you every 3-7 min. NOT built from those lists: studio stairs/split levels, speakers turning to face you, Water Damage bedrooms, rotten floor patch.

- **[ANSWER 11 Dec, mid-build] The Red Street is built of normal-coloured blocks; the atmosphere tints everything red.** Done: `street_*` textures are natural, and the street's chunks get biome `backrooms:red_street` (fog `#5a0a0a`, fog 0 to 75 blocks, sky `#300404`) set by `StudioBuilder.redden` (idempotent, resent to clients). Mailboxes and the hydrant are still red concrete (they are red things). A first attempt, a client HUD wash, never showed in screenshots and was dropped.

* **[ANSWER 11 Dec] Level 0 furnished rooms (from the Faithful Backrooms video; "I like the props and the furniture and some of the architecture"):** a new furnished-room zone kind in Level 0 (New 'furnished room' unusual zone, Rec.), about 1 zone in 20 (not Rec.: the recommendation was 1 in 50), all four room groups (piano, dining, laundry/storage, lounge/conference) and the author's words "Make each area seperste. They can spawn wherever, even multiple inside a section. They can connect."; all four architecture pieces (arched doorways with carved pediment, arched fireplace, red-carpet corridor with paintings, patchwork and mint door frames plus lattice window; the window is named "Leaded Window" because the Lattice is secret); props "Also craftable" (not Rec.); the mint frame is "Frame only, no door or porthole" (Rec.); "Build it, don't push yet" (Rec.). Rate method: "New top-level zone kind, weight 5" (Rec.), then lowered to 4 by me [DEFAULT] after measuring.
* **[ANSWER 9 Dec] The Lattice runs from -64 to 1024** (was 0 to 192), the wrap at the bottom is kept, and columns built before 1.1.1 are extended when visited, leaving 0-192 (the den) untouched. Update 1.1.1, not pushed.
* **[ANSWER 9 Dec] More Clock papers (100 more, 150 in all):** the Union city is dense and crowded; food and resources arrive as cargo drops at the edge of town (the ships are never seen landing); the clock guys know Oosna by name as a protector who disappeared long ago (the earlier "tall pale thing" is him). Details invented to fill this are [DEFAULT].
* **[ANSWER 9 Dec] Clock papers (update 1.1.1, unreleased, not pushed):** 50 papers; written by travellers and the agency, and many memoirs and notes by the clock guys; the clock guys know little of other dimensions and were sent to live here by the Clock Co Union; loose sheets and chests in the suburbs; diaries, military/police reports and residents' words; the clock guys are not secret, Oosna hints allowed. Rates and the topic split are [DEFAULT]. The author will say when to push.
* **[ANSWER 9 Dec] Clock RDD:** brass clockwork ring (Rec.); needs the research power setup (computer + generator) (not asked as Rec.: author's choice of the listed option); cheap recipe from scrap alloy and clock parts (Rec.); containment is a sealed room of obsidian, crying obsidian, bedrock, reinforced deepslate and alloy blocks "as written". Build scope for the suburbs: visible work, panic visuals, vehicles, fuller military tunnels, cul-de-sacs and photo-style blocks; **[DEFAULT]** numbers kept for now.

*(Grouped for quick reference. Each is a decision the **user** made or a standing instruction. "Rec." = they picked Claude's suggestion. See Appendix A for how some changed over time.)*

**How to work with this user**
1. **Ask questions before designing** (use `AskUserQuestion`, 3–5 at a time), and again when a major decision arises. Do not make major design decisions silently. Suggest ideas; they decide. [BRIEF, repeatedly]
2. **Send photos, GIFs and clips** for each stage; update the field-guide archive when asked. [BRIEF]
3. **Do not push to `main` without asking.** The user decides each release ("Wait for me" 1 Dec; "Push it as 1.0.01" 2 Dec). The branch `momo-1.0.1` is where work lands. [ANSWER]
4. **Keep every detail** when documenting; do not drop facts to shorten (README versions: "Keep every detail, just sorted"). [ANSWER 4 Dec]
5. **Do not mention Claude anywhere** (README, contributors, commits). All commits as `MrClockOFFICIAL`, no `Co-Authored-By`, no `Claude-Session`, no model name. History was rewritten for this. [BRIEF + ANSWER 3 Dec]
6. **Do not start Beta 1.1 before Tuesday 8 Dec 2026, 09:00 US Pacific** (17:00 UTC). A scheduled task fires then into the session that created it. [ANSWER 3 Dec]
7. **Never silently change existing specs**; if code and a user decision disagree, say so (see "How to use this file" above).

**Versions and release**
8. Scheme `Major.Minor.Patch`; "Indev" → "Alpha" → **"Beta"** from 1 Dec ("start fresh under beta 1.0"). Patches add a third number. Jar: `linusisthebestfr-backrooms-mod-beta-<ver>.jar`, shipped **zipped** (`.jar.zip`) in `dist/`, one zip at a time (the old `backrooms_new_sounds_mp3.zip` was removed [ANSWER 1 Dec (Rec.)]). README `## Versions` is a table, every version with a description and Added/Changed/Fixed/Removed, empty categories left out [ANSWER 4 Dec].
9. Beta 1.0.01 = "The Momo update"; Beta 1.0.02 = fixes (also carries the Ouroboros audio) [ANSWER 5 Dec: "Fold into Beta 1.0.02"]. Next: **Beta 1.1 "Days before Fisher Mill Update"**.

**Naming and spoilers**
10. Names: **The Parking Lot** (never "Level 1"), **Motion** (never "Level 94"/"Dreamed Hills"), **Fisher Mill** (`fisher_mill` everywhere), **The Fisher Mill Lifeform**. The Collective is a **secret**: README below the divider, "a secret level" in the version table, not in `/backroomshelp`.

**World rules**
11. Everything in the backrooms is **indestructible and found**; survival gear is found there; camp blocks and a few items break/craft.
12. **New generators join old areas**; do not wipe worlds (exception: Motion in Beta 1.1).
13. Dying anywhere in the backrooms wakes you at a **random spot in Level 0**; your items stay where you died. A sleeping bag set in the backrooms has priority.
14. Commands are **op-only** except `/backroomshelp`, `/backrooms where`, `/backrooms papers`.
15. **Rarity is a tool; the user keeps asking for rarer.** Momo ≈ every 15 min in Level 0 (Fisher Mill ≈ 3 min); Bacteria 40% rarer; Parking Lot heat/fog 20× rarer, blackouts 5× rarer; stockrooms 1 section in 10; atriums ~10× rarer than first; flickering wallpaper about 1 section in 6, rare.
16. Level 0 has **12 floors**, with atriums 2–6 floors tall that you can fall down; stockrooms and garage streets are rare.

**Momo**
17. She is **never made scary by stats**: intelligence, uncertainty, deception. First **five** encounters she only watches/follows; hunts only from the sixth, except after robbing the den or striking a picture (always hunts, 5 s–3 min later).
18. **Two looks** (classic and bird-human hybrid), **random per Momo**; **about 1.6 blocks**; momolings **not** redesigned.
19. The psychological events never change the world. The **Doppelgänger is multiplayer only**. **No THE REFLECTION.** Psychological events ≈ every 10–15 min in Level 0, more often in the Fisher Mill; the ten rare ones are hours apart.
20. Never explain a psychological event with a message ("Do not display a message explaining the event").
21. **Bell rung twice = she follows that player everywhere** (planned).

**The RDD**
22. Only **overworld ↔ Level 0**; **12:1**; paired, location-dependent rifts; **no owners**; **ring-shaped, 9 across**; **towers required**; **wires replace cable**; **computer replaces the terminal**; **power % drives the stages**; **portal is the yellow glitch only**; **cradle** frame, a quarter fewer malfunctions; **Tier 1 research locks the installation parts**; **research is a hard lock**; **nothing destructive** (shock and wear allowed).
23. **First way in for survival players:** a flickering wall in mineshafts, or suffocating in sand/gravel. **No EM-block recipe** (existing rifts work).
24. **Misfire 🔒:** T1 5%, T2 1% to the Collective, anywhere, no way back.

**Cassettes and sound**
25. **Files and links** (links are labels only); the server sends audio; 12 MB cap; Walkman wearer-only; boombox carried; PA input about 1 section in 4, about 100 blocks.
26. **Four rare tapes** 1 in 1000 containers, baked in.
27. The PA is **one shared broadcast**, songs straight in, gaps 20–60 s, *Pipes* 1 pick in 30; **Furnished Dead End off the air**; the Collective does not hear the PA.
28. **Ouroboros sound:** baked variants + raycast (no OpenAL hook), fold into 1.0.02, **people sounds removed**, synthesised.

**The Collective 🔒**
29. 256-block sectors; three strata; hazards only, **no creatures** (the author decides); landmarks: cylinder plaza, endless pillar hall, hall of doors, surveyors' camp; exits only via stairwells to steel doors into Level 0; paintings 1 tunnel cell in 5 (tongue 1 in 200), main-level 1 section in 12; crying every 5–15 min, "improve the synthesis", old wails mixed in, subtitle kept.

**Lore**
30. About **120 papers**, 1 in 9 containers, collectible; researchers + wanderers disagree; Momo's origin stays ambiguous; no straight answers.

**Update 8 Dec 2026 (after the first version of this file): the Beta 1.1 start was cancelled and a new Motion brief arrived**
* **[ANSWER 8 Dec]** The scheduled start of Beta 1.1 (`trig_01Gj68YnQ8c9zkCRGhMpi549`) is **cancelled** (the task is disabled, not deleted). Decision 6 above (no Beta 1.1 before 8 Dec 09:00 Pacific) no longer drives anything: nothing starts on a date.
* **[BRIEF 8 Dec]** New prompt "LEVEL 94: MOTION, complete level implementation" (faithful to the original concept; 1930s–50s handcrafted animated world; town, endless hills, floating castle with a fun-house interior, animation studio, day/night, entities, exits, entrance, generation). It asks to inspect the architecture first and to ask before major assumptions.
* **[ANSWER 8 Dec, "Merge"]** The new prompt **adds to** the 3 Dec Motion brief; every 3 Dec decision stays (Clayfall/Snowstos, Robo-Men gate rules, the King's death trial, fresh rebuild).
* **[ANSWER 8 Dec]** Entities in Motion: **the 3 Dec list plus Smilers**: Animations (existing), Robo-Men, Animated King, Male Deathmoths, Smilers. **Skin-Stealers, Hounds and Death Rats stay out** although the new prompt lists them. This closes §14 item 11's Smilers question.
* **[ANSWER 8 Dec]** Entrance and exits: **keep today's Door to Motion** (Level 0, about 1 section in 40); some houses lead out to **existing** levels. Level 601, The Hub and Levels 7, 9, 53 are **not** built (lore only).
* **[ANSWER 8 Dec]** The transparent mountain **keeps the 3 Dec choice**: invisible from afar, fades in as glass within about 30 blocks (the new prompt's "visible from considerable distances" applies to the castle, not the glass).
* **[ANSWER 8 Dec] The Dreamworld is to be built now, as part of Beta 1.1.** "This update should be Beta 1.1 'Days before Fisher Mill'" (the author's wording; the earlier plan named it "Days before Fisher Mill Update"). Version bump (`gradle.properties`, README row, CHANGELOG) happens at release, not before. ⚠️ Not stated: whether the Motion rebuild, Robo-Men, King, Deathmoths, Smilers and the other planned Beta 1.1 items also ship in this release, or only the Dreamworld.
* **[ANSWERS 8 Dec, remaining Motion work]:** the **King's trial = three nightmare rooms** (Rec.: a wrong-way corridor, a room that copies your moves, a dark room with a countdown; finish all three to pass); **Male Deathmoths and Smilers: rare and scary** (Rec.; Animations stay the main threat); **weather (Clayfall, Snowstos): rare** (**not Rec.**; maybe once in a long session); **old Motion worlds: wiped only by `/backrooms reset`** (**not Rec.**), so new cells get the new look but old cells stay until an op resets Motion. ⚠️ This **supersedes** the 3 Dec "rebuilt fresh the next time anyone enters" decision.
* **[ANSWERS 8 Dec, the Lattice, round 2]:** **black block: both options one and two** (Rec. + the second): a pure-black cube, thin pale edge glow, a low hum within about 10 blocks, and nearby lit blocks look slightly dimmer with the hum cutting to silence as you step in (**[DEFAULT]** how the two combine); findables: **the ten-page note plus a few scattered beam-end markers** (Rec.: small engraved plates, single numbers, no explanation); route: **any return to the Collective after Potholes counts as the 2nd visit** (Rec.); trapped survival players: **Teleporters, `/backrooms go` and portals are blocked** (Rec.; ops and creative can still leave).
* **[ANSWERS 8 Dec] Thirst and stamina everywhere:** thirst in **every** backrooms level, **Lattice and Dreamworld included** (the author ticked all levels); per-level rates **approved as proposed**: Level 0 24 s/pt, poolrooms 36, Fisher Mill 20, Potholes 10, Motion 30, Collective 24, Dreamworld 60, Lattice 24 (Parking Lot 12 with its fog/heat); zero thirst **same as the Parking Lot (Rec.)**. Stamina: **sprinting, jumping and swimming**, 100 points, 12/s sprint, 8 jump, 6/s swim, +15/s recovery, cannot sprint at 0 until 20, **thirst under 25 halves recovery** (Rec.), bars stacked above sanity (Rec.). Code `vitals/`, config `backrooms_vitals.json`. **Consequence:** a trapped Lattice player has no drink (see §12).
* **[ANSWERS 8 Dec, the Lattice]:** **creative players and operators can leave** the Lattice (**not Rec.**; ordinary survival players are trapped); **death or reloading does not reset the route** (Rec.; only a wrong level step does); **the black block is 1 in 20000 per Dreamworld section** (**not Rec.**; supersedes the briefed 1 in 5000); **spoiler status: mentioned as "a secret level"** in the README versions table like the Collective (**not Rec.**; still hidden from `/backroomshelp` and release notes). Still open: the note's text and any other findables, whether the 2nd Collective visit must be a separate trip, the black block's exact look and sound.
* **[ANSWERS 8 Dec, Motion rebuild (all Rec. except the last)]:** **Robo-Men: [ANSWER 8 Dec, resolving the conflict: "Keep 3 Dec gate rule"]** they guard the castle gate and inside by day (a warning, then a hit if you insist) and none roam the town or hills; at night the gate opens. The earlier "night only" answer is superseded. fun-house **medium, two floors**; house exits **very rare**; build Motion **all in one go** (not stage by stage, **not Rec.**) with the Dreamworld pit on the outer hills (option text; the author picked the "all in one go" option).
* **[ANSWER 8 Dec: "use custom blocks bruh"; New Dreamworld block set (Rec.)]** The Dreamworld uses its own block set (`dream_*`), not vanilla blocks.
* **[ANSWERS 8 Dec] Dreamworld decisions:** pit/hole in Motion **waits for the Motion rebuild** (entry for now is an op command); **no entities at all** (no Momo, no spawns); areas are chained by **slits** ("they should naturally chain to each other"); **falling off the Sky Platform lands you in a random other area**; **the Cornflower Corridor is about 400 blocks**; **the way back to Motion is a hole "like the ones in the photos"** (a terraced round pit in the Dreamworld). Spoiler status was **not answered**: treated as hidden from player-facing text as a **[DEFAULT]**. Layout and per-area details are **[DEFAULT]** unless they came from the prompt.
* **Not yet answered:** the 3 Dec "ten or eleven smaller ideas" count, and whether the other smaller ideas (bell, grate, house-number door...) are still wanted now that the start date is cancelled (they stay planned, unscheduled).

* **[BRIEF + ANSWERS 8 Dec] 🔒 The Lattice (the "4th dimension"):** specified, **not started, on hold until the Dreamworld exists.** Full brief and decisions in `docs/plans/the-lattice.md` (strict per-player route Portal > Collective > Level 0 > Fisher Mill > Potholes > Collective > Level 0 > Motion > Dreamworld; 1 in 5000 per Dreamworld section a floating black glowing block; no escape; death respawns inside; block visible only to qualifying players; walkable beams; one ten-page rare note; "hollow wind"). The **Dreamworld** (8 areas) was **built on 8 Dec** (see §3); its entry from Motion waits for the Motion rebuild. A Motion plan (8 Dec) is awaiting the author's go-ahead.

### Appendix A. Supersession chains (what changed, in order)

* **Momo's frequency:** Indev: every ~3–4 min → Alpha 1.10 made it 15–20 min after each encounter → 1.10.01 back to 5–7 → 1.10.02 "a little more often" (~4 min backrooms, ~3 min mill) → **1.15.02 four times rarer in Level 0** (~15 min) [ANSWER 25 Nov]. Mill unchanged.
* **Momo's hunts:** original mixed → 24 Nov "first 5 encounters observe/stalk only" → 1 Dec mind → den and pictures always hunt.
* **Momo's look:** original image-based look (Indev 0.04) → "bird-human hybrid" (Beta 1.0.01) as a *second* look, random 50/50 [ANSWER 2 Dec].
* **Versions:** Indev 0.01–0.16 → Alpha 1.0–1.15.02 (relabelled 1 Dec) → Beta 1.0 → "1.1 will be the Momo update" → "1.0.1 will be the Momo update" → Beta 1.0.01 → 1.0.02 (2 Dec asked "fold into 1.0.01") → ships as 1.0.02 → Beta 1.1 planned (recommended 1.01).
* **Level names:** Level 94 → Dreamed Hills (1.09) → Motion (1.10); Level 1 → The Parking Lot (1.12.01); `mill` → `fisher_mill` (1 Dec).
* **Poolrooms:** spiral under Level 0 (Indev) → own dimension, five levels (1.12), "Both" kept.
* **Crawl holes:** generator-only → natural in Level 0 (1 Dec, the user's own text), Full Generator no longer rolls Fisher Mills.
* **RDD shape and look:** 5×7 opening (brief) → 7×9 rectangle (plan) → **ring 9 across** [ANSWER 1 Dec]; portal "window to Level 0" (Rec.) → **glitch only**; frame A-frame gantry (Rec.) → **cradle**; cable block → wires; terminal → computer; "Activate" button → power slider; nether stars/echo shards → backrooms materials.
* **Release flow:** 1 Dec "Wait for me" → shipped Beta 1.0 → Momo mind folded to 1.0.01.
* **Collective:** five photos → nine (1 Dec); sector 128 (Rec.) → 256; misfire 15%/5% (Rec.) → 5%/1%; paintings 1 in 8 → 1 in 5 (3 Dec); main-level paintings added; "no way back" for misfires; void tunnels fix (5 Dec, new sectors only).
* **Cassettes:** Walkman 12 blocks (Rec.) → wearer only + boombox carried (24 default).
* **Intercom:** per-speaker → one shared broadcast (1.15.01); chime removed; songs 8 → plus *Pipes*; *Furnished Dead End* removed.
* **Ouroboros sound:** looping track → previews with people sounds → people removed (`91ac40b`) → the final director (`0d9912a`).
* **Commands:** open → op-only (1.14).
* **Bacteria:** chase-forever → losable (24 Nov) → 40% rarer (1 Dec); never in the poolrooms (24 Nov).
* **Atrium weight:** README 10 → code 1 ("About 10x rarer" [ANSWER 2 Dec]).

**9 Dec, rivalry, papers, locate ([ANSWER 9 Dec], all chosen as Rec. where marked):** fight only when near (no travel); papers in the den's chests and as loose Lattice sheets (Rec.); locate targets all four; Momo hunts and kills passive mobs on sight (Rec.). Oosna is a demigod rival of Momo in the 16 new `lattice` papers. **[DEFAULT]** rival numbers (Momo sight 40 / reach 2.3 +3.5; Oosna range 7x2, damage 6, cooldown 40), 1-in-9 chunk sheets, 1-2 papers per den box, Momo killable by Oosna (Oosna not). Code: `momo/MomoRivalry`, `OosnaEntity.tick`, `Locator`, `Landmarks`, `tools/stories_lattice.py`. Supersedes "Oosna never retaliates". See CHANGELOG 9 Dec for the locate limits.

**11 Dec, Oosna realism [ANSWER 11 Dec: "Fix oosna so he doesn't run as fast, make it realistic. And when he grabs you you shouldn't clip through blocks, and neither should his grab or tentacle. He actually has to move his tentacle to you, and once it touches you it grabs you. Add sounds to him, and make sure they sound realistic. No mechanical or synthetic sounding sounds."] (implemented, local, not pushed; supersedes the 9 Dec "Terrifyingly fast" answer for his run speed):** run speed is now about 6 blocks/s (measured 5.998; was about 14). In this Minecraft version a mob's pace goes with the square of (attribute x navigation modifier): attribute stays 0.3, `OosnaBrain.RUN` is 1.23. A grab is now physical: when a shoulder is within `LASH_FROM` 4.8 blocks of a target with a clear line, the tentacle tip travels `LASH_SPEED` 0.7 blocks/tick from his shoulder (`shoulderOffset`, side chosen by `sideOf`); it grabs only when the tip touches the target's box (inflated 0.15), and retracts if a block is in the way, the target leaves, or it passes `LASH_MAX` 5.6. While held the line is rechecked every tick (released if blocked or over LASH_MAX+1.5); the victim is drawn in at `PULL` 0.3 with collision (players via `ClientboundSetEntityMotionPacket`, because server `setDeltaMovement` does not move a ServerPlayer; mobs via `move`), so nobody is dragged through blocks. The tentacle is drawn along the real tip (`OosnaModel.lashChain`, synced `DATA_LASH/LASH_SIDE/TIP`). Sounds: 14 events with 2-3 variants each (`tools/make_oosna_sounds.py`: glottal source through a gliding vocal tract, turbulence breath, Minnaert-bubble wet sounds, stick-slip friction), new events pant, growl, strain, lash, grab, release, slither, crawl. **[DEFAULT]** all numbers above and which sounds play when. **Verified:** `OosnaGrabClientTest` (new): speed, lash tick-by-tick (max tip step 0.7, never through a block), wall test (3-thick wall: no lash, nothing leaked), player held (distance 3.88 to 2.26, never inside a block), struggle frees; `OosnaFreeClientTest` and `OosnaClientTest` pass; stills 990_*. **Not verified:** sounds never heard by ear (spectrograms only: harmonic ladders and formants present, no clipping), nothing hand-played; whether "realistic" sounds realistic is the author's call.

**9 Dec, Oosna freed (see CHANGELOG):** [ANSWER 9 Dec] cage stays closed; when any bar or the door is broken he breaks out, climbs out of the roof hole with his tentacles, crawls/walks round the den, grabs players, Momo and mobs (player: spam Space to break free; killed otherwise, with a tentacle-and-face jumpscare). Tentacles retracted while only walking, out while attacking. **Decided but not yet built (9 Dec):** he follows you through the clock crack into the Clock Dimension; a smaller tier-free 3x3 Clock RDD there opens at a 1:25 ratio in the overworld; once it is built and he is in the Clock Dimension he can come through and raise hell (hunt, break blocks, fires/lightning/sound), is truly unstoppable except by luring him into a sealed room of reinforced blocks (obsidian, crying obsidian, bedrock, reinforced deepslate, the mod's alloy blocks), which he cannot break.

- **[ANSWER 11 Dec] Level 0 redesign, Beta 1.2 (three prompts: redesign, sound design, extras; PDFs/md attached 11 Dec; not yet built beyond the reference images):** one update, built in 9 stages (images, height model and finishes, zone kinds and unique areas, Water Damage, Exit, Studio/Hollow Suburb/Red Street, sound, extras prompt sections 3-8, README and release). Replaces the 12-floor tower and the atrium kind (supersedes the 1 Dec "12 floors" answer). **Order: "Core first"; furnished rooms (11 Dec): "Fold them in"** to the new Lounge/Manor suite/Study kinds; images matched by the assistant (`references/level0/`, see its README; ref 54 has no image, 4 extras); **no version bump and no push yet** (release name to be picked at README time from three suggestions; mod_version `beta-1.2` only at the release stage); **review stops after stages 2, 4 and 6**; Beta 1.1 removed from README Coming soon and its scheduled task disabled; the Exit, Studio, Red Street and Lodger are secret (CLAUDE.md section 6). Public wordings only: "a way out that very few will find", "somewhere under Level 0", "something in the ceilings".
- **[ANSWER 11 Dec] Oosna's run speed is realistic** (about 6 blocks/s), superseding the 9 Dec "Terrifyingly fast"; his grab is a physical tentacle (see section 9 notes above and CHANGELOG 11 Dec).

## 14. Unresolved questions and unconfirmed ideas

*(8 Dec answers: #2 Tier 1 core uses amethyst (others alloy); #1 RDD destinations stay as they are ("Not yet"); #7 HANDOFF.md stays off `main`; #8 tab-completion hidden for the Collective and the Lattice (not the Dreamworld, which is public) and the README/version row reworded to "a secret level"; #9 SURVEILLANCE is the tenth encounter; #14 README fixed. Lattice thirst kept as is. Still open: the rest.)*

*(None of these is decided. Do not decide them silently; ask.)*

* **(Added 12 Dec, Beta 1.2)** The author said "Pick name at README time" with three suggestions first; they were asleep at release time, so the README row uses the placeholder "The Level 0 Update" **[DEFAULT]**. Suggestions: *Under the Hum*, *Where the Carpet Ends*, *The Long Way Down*. Also open: the Studio's stage doors go straight to Level 0 (no stair/hatch yet); the deep-pit chance (1 in 3 pit grids) and the door rates (stage ~16%, Suburb 2%, Street 0.66% of dead-end cells) are my [DEFAULT]s; the Beta 1.2 jar was built without any sound work.

* **(Partly answered 9 Dec: "Oosna should be a secret"; README row reworded, CLAUDE.md §6 updated. Still open: are the clock guys / Clockwork Suburbs themselves secret?)** CLAUDE.md §6 vs the README: §6 lists Lattice/Oosna/clock guys as secret, yet the README has a public section on them (now including the Clockwork Ring). Which parts are secret? (open, asked of the author implicitly by the 9 Dec work; not decided)

1. **RDD destinations beyond Level 0.** Should Tier 1/2 ever open to the Parking Lot, poolrooms, Fisher Mill, Motion or Potholes (the brief's "Level 1 / Level 2 / other")? "I'll let you know." Should tier 2 have destination calibration and tier 3 exact selection?
2. **The Tier 1 core / Anomalous Alloy gate.** Intended, or switch to the "amethyst block" version?
3. **Creatures for the Parking Lot, poolrooms and Collective.** Awaiting the user's ideas.
4. **Real recordings for the Ouroboros sound** ("Mix of both" was chosen, nothing was supplied; people sounds were removed).
5. **Furnished Dead End:** when to put it back on the PA?
6. **Rights for the other three commercial tracks.** Only *Christian Dior Denim Flow* had an explicit "bake it in anyway" answer.
7. **HANDOFF.md and the spoilers.** Should this file go to `main` (a public repository) given it spoils the Collective? The task did not say.
8. **`/backrooms go` tab-completion** listing `collective`: hide it? And the README intro's "an impossible concrete megastructure" above the divider, and the Beta 1.0.02 version row that names the Collective: acceptable, or reword?
9. ~~THE REFLECTION vs SURVEILLANCE~~ **Resolved [ANSWER 8 Dec]: SURVEILLANCE is the tenth encounter.** The README's list (ending "and the surveillance") is correct as it stands.
10. **Boombox radius 24 blocks** is a default, not the user's number.
11. **Smilers in Motion at night:** the brief says "(Smilers also)"; no Q&A confirmed it. Also the **count of "smaller ideas"** (the brief lists 11 and the scheduled task's prompt says "eleven"; the plan file and the question text say ten).
12. **Was a written Collective design document approved?** The interview happened; no record of the document.
13. **The Lifeform "faster later"** [BRIEF 19 Nov]: **[UNVERIFIED]** whether applied (code: 0.30 vs Momo 0.32).
14. **Whether to fix the README's stale lines** (Appendix B). This task was told not to edit the README.
15. **Where the field guide lives**, and whether it needs refreshing for 1.0.02.
16. **Per-level footsteps, room tone and other Beta 1.1 sound ideas** have no spec beyond the one-line bullets.
17. **What the Collective's plaza grate lead-to level looks like** beyond "dark, flooded under-plaza, lamp still lit, long ladder".
18. **Operator bypass of the research lock** was proposed; **[UNVERIFIED]** that it exists.
19. **Beta 1.1 trigger and network.** The scheduled prompt asks to "fetch and save" three Wikidot images; the sandbox may have no network, so ask the user to upload them if so.

### Appendix C. Sources and how to re-verify

* **Code:** `src/main/java/net/lal/backrooms/` (279 files). **Data:** `src/main/resources/data/backrooms/`. **Tests:** `src/gametest/`. **Scripts:** `tools/`.
* **README.md:** the player-facing record; **`docs/plans/days-before-fisher-mill-update.md`**: the Beta 1.1 brief and decisions; `docs/rdd/`, `docs/audio/`: figures; `references/level94/`: Motion references.
* **Conversation transcripts (sandbox only, may not survive):** `/root/.claude/projects/-home-user-lal-client/…jsonl` (17–21 Nov, Indev era; the repo was then `lal-client`) and `/root/.claude/projects/-home-user/…jsonl` (21 Nov–5 Dec). The Q&A and quoted user messages in this file were taken from them.
* **Git:** branch `momo-1.0.1`; `main`; `git log --oneline`. Commit `0d9912a` is the Ouroboros audio / Beta 1.0.02; `91ac40b` removed the people sounds.
* **Scheduled task:** `trig_01Gj68YnQ8c9zkCRGhMpi549` ("Start the Days before Fisher Mill Update"), one-shot, fires 2026-12-08 17:00 UTC (09:00 Pacific) into session `session_011iBNjUnWyZCDr3Jvc42wLZ` with the prompt: read `docs/plans/days-before-fisher-mill-update.md`; fetch and save the three official Level 94 images into `references/level94/canon/`; inspect the existing Motion; post a plan; build Motion first, then Robo-Men, the King's trial (fail = death), Male Deathmoths, Clayfall and Snowstos, then **"the eleven smaller ideas"**; ask before anything the plan does not settle.


- **[ANSWER 9 Dec] README may name the Lattice, Oosna and the clock guys.** "You can mention the lattice, oosna and the clock guys in the readme. Please do." Done in README (section "The Lattice, Oosna and the clock guys"). The Collective remains secret. CLAUDE.md section 6 still says these are secret: author to confirm whether to update it.
