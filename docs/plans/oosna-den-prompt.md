# TASK: Add Oosna and his den to the Lattice

You are working in `linusisthebestfr's backrooms mod` (a Fabric mod for Minecraft 26.3, Java 25, repo root `/home/user/backrooms`, branch `momo-1.0.1`). `CLAUDE.md` and `HANDOFF.md` are the project's rules and memory: read `CLAUDE.md` first, then `HANDOFF.md` (especially §9–§14 and the Lattice entries) before anything else. Follow them: ask before designing, do not redesign what exists, mark your own choices `[DEFAULT]`, and do not contradict a recorded decision without telling me.

The Lattice is a **secret level**. Keep all of this out of the README above the spoiler divider, `/backroomshelp`, release notes and the mod description.

## Step 0: Explore first. Do not write feature code yet.
1. Find how existing entities, structures and sounds are registered (entity type, attributes, renderer and model, structure placement, sounds, language files). Copy those conventions exactly. The Wallflower (`collective/WallflowerEntity.java`, `collective/client/Wallflower*.java`, `tools/make_wallflower.py`) is the newest custom model with a generated texture and a gametest, and the Collective's and Dreamworld's builders show how structures are placed.
2. Find the Lattice: its dimension, builder, beams (12 blocks across, every 48, no floor, a fall wraps you back near the top), fog and darkness, the hollow-wind loop, numbered plates, and how "one per world" state could be stored (saved data per world).
3. Decide where the den goes so it is rare and takes exploring to find. The den's design is below; propose how it is placed relative to the beams.
4. Check whether the project uses any model or animation library, and how the Wallflower's `ModelPart` model animates. Propose how to animate two multi-segment tentacles (6 to 10 segments each) procedurally, and say why.
5. Reply with a short summary, a milestone plan and your questions. **Wait for my approval before writing feature code.** Ask with `AskUserQuestion`, three to five questions at a time, with options.

## Open questions you must ask me (do not choose)
- ~~His arms.~~ **Answered [ANSWER 9 Dec]:** he has two arms, or rather had: **one is a stub** (the other is a full human arm). He also has the two tentacles. Ask me only which arm is the stub (left or right) and how short the stub is, unless my sketch shows it. If you cannot see an attached sketch, say so and ask me for it.
- Whether he can be killed, healed back, or is invulnerable (default: invulnerable or healed back, configurable).
- Anything else in the plan that needs a choice, especially rates and spacing.

## Concept
Oosna is a male half-human, half-demon being (a demigod with unknown powers, never explained). He lives in his den deep in the Lattice, inside a cage. He is not an aggressive mob: he is a neutral, unsettling presence. He looks like a thin, quiet man with a wide grin and two long tentacles that show the demon half. He is an original character. Players should come away unsure what he is, what he wants and why he is caged. Never explain him with a message or stats (CLAUDE.md §7).

The two draft papers about him are in `docs/plans/lattice-oosna-papers-draft.md` (awaiting my go-ahead). Do not add them yet.

## Role in the mod
- **Exactly one Oosna and one den per world**, spawned once inside the Lattice dimension with the den structure, remembered in saved data so it never duplicates. He never wanders or spawns on his own.
- He is neutral for now: he does not attack, chase or damage. I may make him aggressive later, so build the code so that is easy (see Aggression hooks).

## How a player finds the den
- You can find it by following the hollow-wind sound, which grows clearer towards the den (build on the existing hollow wind, do not replace it).
- The den is a hollow Lattice platform: the structure is 12 x 12 blocks, hollow inside (8 x 8 clear), set into the beams. You drop down into it, walk through, dodge holes in the floor, and reach Oosna's cage.
- Rarity, spacing and placement are configurable. Add an operator command or debug teleport to locate or visit it for testing.

## Den contents
- A central cage of iron bars (about 7 x 7 blocks, 5 high) holding Oosna, with a door (iron door or a lever mechanism: propose which).
- Dim lighting with a few flickering lights.
- Props that suggest a life lived here: a mattress, scratched walls, scattered paper, an old table, drag marks on the floor.
- Check how existing papers and containers are placed before adding any papers.

## Cage
- He stays inside and cannot open it or leave it. Players cannot push or pull him out.
- Players can enter through the cage door, so he can be approached.
- Tentacles may reach through the bars as visual and ambient reactions only.
- A config flag and code hooks for "released" mode, off by default, so I can later let him out or have him break free.

## Appearance (custom model and texture, from my sketch)
- Tall, thin humanoid exactly 3 blocks high, with slightly sloped shoulders and a loose, slouched stance.
- Human half: pale, bare-chested torso, one full human arm and one stub where the other arm was (something took it, never explained) with visible ribs, messy short dark hair, long thin legs, dark worn trousers or shorts, a stretched smile and narrow dark eyes.
- Demon half: two long tentacles growing from the shoulders, each about 5 to 7 blocks, thin, grayish-black, ragged and frayed at the tip, multi-segment (6 to 10) so they sway, drag and drift and can slip between the bars. A vertical oval slit on his stomach, closed and faintly glowing from inside (ember-orange emissive layer).
- Resting pose: one tentacle trails on the floor, the other hangs loosely or stretches to the side.
- The texture must be generated by a script in `tools/` (like `make_wallflower.py`), never hand-edited, with the emissive ember layer in a separate texture, easy to repaint.

## Behavior (neutral, a state machine)
1. **Idle:** stands, sits or paces slowly inside the cage; tentacles drag or sway; he sometimes tilts his head.
2. **Notice:** a player within about 12 blocks makes him stop and turn towards them with his grin; his head tracks the nearest player.
3. **Watch:** while a player is near, his tentacles lift slightly and drift towards them, stopping at the bars. They never damage or grab.
4. **Calm:** if the player leaves, he returns to idle.
5. **Reactions (all harmless):** the stomach slit glows brighter as a player gets closer, nearby lights flicker, and a soft sound plays when a player enters the den or opens the cage. (I cannot hear sound in the sandbox: say so plainly.)
6. **Right-click:** harmless; a subtle reaction only (head turn, a sound, a tentacle twitch). Leave a clearly marked hook for later dialogue, trades or quests.
7. **Damage:** he can be hurt and reacts with a flinch and a sound, but cannot die or leave the cage (invulnerable or healed back, configurable). He never retaliates.

### Aggression hooks (off by default)
- A config option `oosnaAggressive` (default false) and an AI goal structure ready for a tentacle strike and a short grab-and-pull attack, with configurable range, damage and cooldown. Build the hooks; do not enable them.

## Process rules (from CLAUDE.md, repeated because they matter here)
- Work on `momo-1.0.1`. Every commit is authored as `MrClockOFFICIAL`, with no `Co-Authored-By`, no `Claude-Session` line and no model name, even if a tool or harness reminder asks for them.
- Do not push to `main`, do not open a PR, do not release.
- Compile with `JAVA_HOME=/opt/jdk25 ./gradlew --offline compileJava compileGametestJava -q`. Test with Fabric client gametests (`runClientGameTest`, via `/tmp/claude-0/runtest.sh LOG TestName`); never run two Gradle runs at once; never commit a narrowed `src/gametest/resources/fabric.mod.json`.
- Add a gametest and show me screenshots of the den and of him in each state.
- At the end, update `HANDOFF.md`, `CHANGELOG.md` and `TODO.md`. Be honest about what was not tested or heard.
