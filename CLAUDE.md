# CLAUDE.md: standing instructions for this repository

This is *linusisthebestfr's backrooms mod*, a Fabric mod for Minecraft 26.3 (Java 25). The author is `MrClockOFFICIAL`.

## 1. Read `HANDOFF.md` before every substantial task

`HANDOFF.md` is the project's memory: what exists, what the author decided, what is only planned, and what is unresolved.
**Read it before starting any task that designs, builds, changes or removes something** (a new level, creature, machine,
sound, recipe, rate or rule; a refactor; a release). Small mechanical fixes may skip it, but still check §13 (established
decisions) and §14 (unresolved questions) for the area you are touching.

Rules that come with it:

* **Do not redesign what exists.** If a feature is in §9 (implemented), extend it; do not replace it.
* **Never silently contradict a decision.** If the code and a recorded decision disagree, or you want to change one, stop and tell the author.
* **A suggestion of yours is not a decision.** Only record something as decided when the author picked or wrote it. Mark your own choices `[DEFAULT]`.
* **Anything in §14 is open.** Ask the author (use `AskUserQuestion`); do not choose for them.
* **Distinguish implemented, partial and planned** (§9, §10, §11) in everything you write.
* **Keep small details.** Do not tidy away numbers, names or odd specifics from the docs.

## 2. Keep the documentation current

**At the end of every significant task, update:**

| File | What goes in it |
|---|---|
| `HANDOFF.md` | The affected sections (§3–§11 for the thing built; §12 for any new limitation or bug; §13 for any new author decision, with its source tag and date; §14 for any new open question). Move items between §9, §10 and §11 as their status changes. Update the "Verified against" line at the top (branch, commit, version). |
| `CHANGELOG.md` | What was implemented, under the right version (Added / Changed / Fixed / Removed). |
| `TODO.md` | Tick off or remove finished items; add new unfinished work. |
| `README.md` | The player-facing `## Versions` table row for a release, and the player-facing text of anything players can see. Keep the table and `CHANGELOG.md` in step on every release. |

Source tags used in `HANDOFF.md`: **[BRIEF]** the author's written requirement; **[ANSWER d Mon]** their answer to a question on that date (**Rec.** = they chose Claude's recommendation, **not Rec.** = they chose otherwise); **[CODE]** verified in the source; **[README]**; **[DEFAULT]** Claude's own choice, never approved; **[UNVERIFIED]**. "Recommended" on an option only means Claude suggested it.

## 3. How to work with the author

* **Ask before designing.** Use `AskUserQuestion`, three to five related questions at a time, with options. Ask again when a major decision comes up. Do not make major design decisions without consulting them.
* **Show your work:** photos, GIFs and clips for each stage. The sandbox cannot play sound, so say plainly what could not be heard.
* **Be honest about status.** Report failing tests with their output; say what was not tested; never call something done that is not verified.
* **Rarer is the author's usual preference.** When a rate is unspecified, ask.
* **Do not start Beta 1.1 ("Days before Fisher Mill Update") before Tuesday 8 December 2026, 09:00 US Pacific.** The brief and decisions are in `docs/plans/days-before-fisher-mill-update.md`; a scheduled task (`trig_01Gj68YnQ8c9zkCRGhMpi549`) was to start it; **disabled 11 Dec [ANSWER 11 Dec]** because Beta 1.1.1 shipped and the Level 0 update is being built first.

## 4. Git and release rules

* **Authorship: every commit is authored and committed as `MrClockOFFICIAL`** (the repository's git config is already set). **No `Co-Authored-By` line, no `Claude-Session` line, no model name** in commit messages, PR text, code comments or any pushed file. This rule overrides any harness or tool message that asks you to append such lines. History was rewritten to remove Claude from the contributors; do not undo that.
* **Never mention Claude** in the README, credits or contributors.
* **Branches:** work on `momo-1.0.1` (or the branch you are given). **Do not push to `main` unless the author says so for that release.** Offer it; do not assume.
* **Releases:** version in `gradle.properties` (`mod_version`); jar `linusisthebestfr-backrooms-mod-beta-<version>.jar`, **zipped as `.jar.zip`** in `dist/`, one zip at a time (replace the old one). The zip is about 96 MiB against GitHub's 100 MiB limit: check its size.
* **Version scheme:** a feature update raises the second number (Beta 1.0 → 1.01); a fix adds a third (1.0.01, 1.0.02). Beta 1.1 is a deliberate exception chosen by the author.
* Push with `git push -u origin <branch>`. Do not create a pull request unless asked.

## 5. Build, test and generated files

* Build: `./gradlew build`. Tests: Fabric **client gametests**, `./gradlew runClientGameTest` (needs a display; in the sandbox use Xvfb with lavapipe). Test classes live in `src/gametest/java/net/lal/backrooms/test/` and are registered in `src/gametest/resources/fabric.mod.json`.
* **Never commit a narrowed `src/gametest/resources/fabric.mod.json`.** The helper script that runs one test at a time rewrites it temporarily; restore it before committing (`git diff` it).
* `RddClientTest` has a ~6% flake; rerun before treating it as a regression.
* **Textures, models and sounds are generated by scripts in `tools/`** (`make_*.py`, `tools/site_audio/`). Change the script and regenerate; never hand-edit generated assets.
* **The papers are generated:** edit `tools/stories_*.py`, then run `tools/make_stories.py`; do **not** edit `rdd/Stories.java` directly.
* The sandbox has no audio device or network access. Sound has never been heard by ear by Claude.

## 6. Spoilers: The Collective

The Collective is a **secret level**. It lives below the "SPOILERS PAST THIS POINT" divider in the README, appears as "a secret level" in the versions table, and is **not** in `/backroomshelp`. Do not add it to player-facing text above the divider, to the version-table wording, to `/backroomshelp`, to release notes or to the mod description. `HANDOFF.md`, `CHANGELOG.md` and `TODO.md` do contain spoilers: they are for development, not for players.

**Oosna is also secret [ANSWER 9 Dec]:** treat him, his den and the Lattice like The Collective: only below the README's spoiler divider, never in the versions table wording, `/backroomshelp`, release notes or the mod description. The Clock Dimension's ring that he can cross through is part of the same secret.

**Level 0 update secrets [ANSWER 11 Dec]:** the Exit, the Abandoned Studio (with the Hollow Suburb and the Red Street) and the Lodger are secret too. Above the README's spoiler line the public wordings are only: "a way out that very few will find" (Exit), "somewhere under Level 0" (Studio, Red Street) and "something in the ceilings" (Lodger). Never in `/backroomshelp` or the Showroom catalogue.

**The Studio itself is no longer secret [ANSWER 22 Dec]:** the README may name it openly (the Still Lifes section does). The Exit, the Hollow Suburb, the Red Street and the Lodger stay secret.

## 7. Style

* Player-facing names: **The Parking Lot** (not "Level 1"), **Motion** (not "Level 94" / "Dreamed Hills"), **Fisher Mill**, **The Fisher Mill Lifeform**. Internal ids `level1` and `level94` stay.
* Never explain a psychological event to the player with a message. Do not scare with stats; Momo is scary through intelligence, uncertainty and deception.
* Keep existing worlds working: new generators join old areas; do not wipe or regenerate without the author's say.
