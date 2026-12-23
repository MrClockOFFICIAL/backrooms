# Plan for the four prompts (22 Dec): relationships, texting, Poolrooms maze, Studio

Status: **Momo steps done (22 Dec); go-ahead given for the Studio (22 Dec, "Start on the studio"), its step 2 (blocks, textures, empty test rooms) built; the Poolrooms are plan only.** Choices marked [DEFAULT] are suggestions, not decisions.

The prompts say Minecraft 26.3; the mod is on **26.4** now, so everything is planned for 26.4 and Mobile Networks 5.25.0+fabric.26.4.

## 1. What the code says today

| Question in the prompts | Answer |
|---|---|
| Is Momo's phone feature built? | Yes: contact, texts, replies, line data, `/momo text`. |
| Which Poolrooms are in the code? | The redesign: one main floor, photo families, fake skylights, lower floors. |
| Is the Studio its own dimension? | No. The README is right: it is a layer inside Level 0 (floor at y -200). `backrooms:studio` is gone. |
| Is there a tape folder already? | Yes: `backrooms_cassettes` takes ogg, mp3 and wav up to 12 MB. The game plays mp3 directly, so nothing needs converting. There is no m4a decoder. |
| Is there a battery and a basement figure to reuse? | Yes: `Lights.BATTERY` and `layers/BasementFigure`. |

## 2. Things that clash with earlier decisions, or need care

1. **Real people's details in line bank 1.** The named-player section holds a real first name, a street and city, and a partner's name; another line calls someone a "terrorist boy". The bank says those players approved their lines, but anyone can open the jar and read them, whatever their username. Not on GitHub yet. Suggested: move them to `config/backrooms_momo_custom.json` on the author's server. That file has no per-player setting yet, so one is needed first. N37's "space needle from near your house" goes with them.
2. **J44** calls a real, named person a "bitch" over charges that are not proven. "Allegedly" softens it but the insult is still aimed at a real person in a public mod, and it breaks the prompt's own rule 3c. Suggested: leave out of the public jar, keep in the author's custom file.
3. **Dark rooms.** [ANSWER 22 Dec] said darkness only below the main floor. The Cistern, Mirror Pool, Tube Maze and dim passages are dark.
4. **Drains.** [ANSWER 21 Dec] said no drains between floors. The maze prompt calls drains a way in and out. Plan: drains stay scenery; the ways between floors stay as they are. The Drain Chapel's grate is scenery too.
5. **Wave pool and diving boards** stay out, as answered on 21 Dec.
6. **Studio mirror.** [ANSWER 16 Dec] chose the wrecked copy. Plan: keep it, and add the stained lower part.
7. **Studio is secret.** Its README text stays below the spoiler line.
8. **U1 questions** ask for things like a best friend's name. Answers would be saved in plain text with the world. Plan: keep only the lighter ones (colour, food, song, pet) [DEFAULT].

**Answers [ANSWER 22 Dec, asked via AskUserQuestion]:**

- Build order: **Momo, then the Studio, then the Poolrooms** (Rec.).
- Named-player lines (item 1): **keep everything in the jar** (not Rec.).
- J44 (item 2): **ship word for word, on by default** (not Rec.), behind `phone.topics.pooh_shiesty` and the swearing switch.
- Dark Poolrooms areas (item 3): **they go below the main floor** (Rec.); the main floor gets slightly dim passages at most.
- Antenna hall windows: **dim, like the image** (Rec.).
- VHS room: **its own separate room** (not Rec.).
- Version: **all of it goes in Beta 1.2** (not Rec.).
- **Go-ahead given for all the Momo steps**, without stopping between them. The Studio and the Poolrooms still need their own go-ahead. **Both given since: the Studio on 22 Dec; the Poolrooms on 22 Dec, "start on the poolrooms after the guilt trip cassette is added.", then "Go through all the poolrooms steps without stopping".**

## 3. Momo: relationships, gifts, mentions

**Storage.** A new saved file beside `momo_mind`, one record per player: affection, fear, respect, interest, grudge, current type, first gift, open topics. A separate file means old worlds load unchanged. Drift is worked out when read, like her existing memory; a grudge has no drift.

**Changes.** World events (escape, hit, den robbed, momoling hurt, picture struck, Too Hood played, item left for her) and text scores both go through one `Relationship.add(player, score, amount, why)`. The last 20 reasons are kept for `/momo relation`.

**Types.** Worked out from thresholds in the config. A new type must hold for a while before it counts, and moves one step at a time through Stranger.

| Type | What changes in the world |
|---|---|
| Stranger | nothing |
| Friend | WALK_OFF and WATCH_ELSE up, HUNT down (never zero), warnings |
| Pet | STEP_TOWARD and HOLD up, stands in doorways |
| Rival | INVESTIGATE up, uses remembered escapes more |
| Prey | HUNT and CONTINUE up, more deception |
| Obsession | more sightings, inside the existing cooldowns |
| Enemy | picked first in multiplayer, INVESTIGATE and HUNT up |

**Gift models** (boxes in 1/16 of a block, made by a script in `tools/`):

| Gift | Model |
|---|---|
| Almond Water | 4x9x4 bottle, 2x2x2 cap, label band; standing or lying |
| Crackers | 6x2x4 open packet, three 2x1x2 crackers |
| Battery | 2x2x5 lying, or two standing |
| Chlorine tablets | 5x5x5 tub, lid beside it |
| Note | flat 6x8 sheet, sometimes a 2x1x2 pebble |
| Wall drawing | flat decal, 5 drawings |
| Photo | flat 5x6, white border; empty sleeping bag picture as the fallback |
| Tooth | 1x2x1 with two 1-high roots |
| Lock of hair | three thin bent strips and a thread band |

Real and poisoned ones use the same block and item look; only a hidden tag differs. An advanced tooltip must not show it.

**Mentions.** `topics.json` holds name, aliases, opinion, category and lines. Whole-word matching on cleaned text, one letter of slack for words of 6 or more letters. Short or common aliases ("ye", "it", "saw", "doors") only match with a supporting word. A line is only allowed if its topic is open for that player (10 minutes or 6 messages).

**Line bank 2** has 2,425 S/O/X lines plus the notes. 97 are repeated inside the bank and 84 are already in bank 1; exact repeats are stored once per section so she does not say them more often.

## 4. Momo: how she texts

| Feature | Can the phone mod do it? |
|---|---|
| Buzzing in the world | Yes, with our own sound at the player, fed to her hearing at 24 blocks |
| Silent mode | I found no silent setting in the phone. Plan: sneak and use the phone to toggle |
| Corruption | Yes, on our side before sending |
| Typing dots | Messages has no typing indicator. Plan: draw a status line in her chat, and a notification while the phone is away. Needs a small client hook |
| Missed calls | Likely: the server can send an incoming-call state and a notice. Needs a trial run. Fallback: `📞 Missed call` in her chat |
| Voicemail transcript | Yes, as a message. No audio can be attached |
| Calling her back | Probably not: calls go to real players. It would ring out as "no answer" at most |
| Silences and floods | Yes |

Order: buzzing and silent mode, corruption, dots, calls and voicemail, silences and floods, config and docs.

## 5. The maze (shared by the Poolrooms and the Studio)

**Why the Poolrooms feel seamless** (the prompt's list, checked):

- Regular gateways: **confirmed.** Every 128-block region has a wall with a four-wide door **every 32 blocks**, always at the same offset (`DeckLayout.raw`).
- Openings line up: **confirmed.** The doors sit on one grid, and the corridor families run on the same 32-block lines.
- Open halls are the norm: **confirmed.** Pool halls have the highest weight (45), then flooded halls (30).
- Many exits and few dead ends: **confirmed** by the same grid.
- Big regular regions: **confirmed,** 128 x 128 each.

**How it is generated.** On a lattice of 5-block steps, per 128-block region, from the seed alone:

1. Place spaces of mixed sizes that do not touch.
2. Grow a branching passage maze through the rest, joining every space, with a limit on exits.
3. Cut back dead ends to the wanted share, then add loop links.
4. Region borders get 2 or 3 openings each, at places both neighbours work out from the seed, so regions can be built in any order.
5. Bend or add a vestibule to any straight run over the sightline limit.
6. Each space is then dressed with the existing area styles, tiles and water.

**Trial of steps 1 to 3** (a throwaway script, 200 seeds each):

| | Poolrooms | Studio | Wanted |
|---|---|---|---|
| All spaces reachable | yes, all seeds | yes, all seeds | yes |
| Exits per space | 1.8 | 1.8 | 1 to 3 |
| Dead ends (share of ends and junctions) | 19% | 20% | 20 to 30% |
| Extra loops (same base) | 11% | 11% | 10 to 20% |
| Longest straight run | about 44 blocks | about 48 blocks | 24 to 32 |

The straight run is too long because step 5 is not in the trial. Dead ends need to go up a little. Steps 4 to 6 are untested.

**Example, Poolrooms** (each square is about 5 blocks; gaps are openings):

```
#################   #########################################   #####
#               #   #           #       #                   #   #   #
## ### ############### ####### ### ### ### ############### ####### ######
#   #                   #   #       #   #           #           #       #
## ################################### ########### ##       ## ####### ##
#   #   #           #           #   #   #       #   #       #       #   #
## ### ##########   #           #   ## ########################### ### ##
#   #           #   #           #   #           #                       #
## ### ####### ####### ##########   #####       ## ######################
#   #   #   #   #       #               #       #                       #
## ### ####### ### ##################   ########## ################### ##
#       #       #                   #       #       #                   #
## ####### ####### ##               #       ########## ### ##       #####
#       #           #               #               #   #           #
###### ##############               ################## ######       #
    #           #   #               #               #       #       #
    ########## ##   ############## ### ### ####### ####### ##########
            #   #       #               #       #       #   #
        ###### ######   ## ################### ########### ######
        #           #   #           #           #       #       #
        ########## ####### ####### ### ####### ########### ######
                #           #   #   #                       #
                #############   #############################
```

**Example, Studio** (the long room is a long dark hall):

```
#########       #####################   #################################
#       #       #       #           #   #                               #
## ### ##   ###### ### ### ####### ####### ### ############### ##########
#   #   #   #       #       #   #       #   #   #   #       #   #
## ### ####### ##############   ###### ### ### ####### ### ### ##
#   #   #       #   #       #       #   #   #   #   #   #       #
###### ##       #   #       #   ###### ### ### ##   ## ##########
    #           #   #       #   #           #   #       #
###### ############### ####################### ##############
#       #       #       #               #   #               #
## ######   ###### ### ### ########### ##############################
#   #       #       #               #           #       #   #       #
## ##########       ## ######       ###### ####### ### ######       #
#       #           #   #   #       #       #   #   #               #
#####   ## ########### ##   ########## ########### ##################
    #       #   #       #           #               #
    #########   ## ######   ################## ### ##############
                #       #   #                                   #
                #       #####                                   #
                #       #                                       #
                ###### ### ######################################
                    #                                   #
                    #####################################
```

## 6. Poolrooms: spaces, areas, objects

- **Enclosed spaces:** all 13 in the prompt, one at a time, each with a walking or swimming test. 1.5-high passages use slabs and need crouching.
- **Unique areas:** all 20 in the prompt, about one per 12 regions in total [DEFAULT].
- **Objects:** all in the prompt's list, in three batches: wall, floor, water. Shared shapes keep the work down: *box on a wall* (first aid, telephone, dispensers, dryer, vent, stop button), *flat board* (signs, rules, noticeboard, photo, mirror, markers), *round on a wall* (clock, life ring, gauge, lamp), *rail or pole* (grab rail, rescue hook, hooks, pipes), *small thing on the floor* (shoes, bottle, can, goggles, towel, phone), *tall thing* (cone, chairs, lifeguard chair, vending machine, cart, hose reel), *floating or sunken* (ball, noodle, ring, coin, key).
- **Scenes:** 12 ordinary ones and 3 wrong ones, mostly in dead ends.

## 7. The Studio

**My reading of the images, and where it differs from the prompt**

- **01 carpet room.** Agree on most of it. The walls have faint upright stripes, like thin panelling, so not quite flat. The carpet is brown-black. The two missing tiles are at the room's edges. The figure is side-on with a pale glow round it, which is what makes it look pasted in.
- **02 antenna hall.** The right-hand windows are **dim and grey, not bright**: dark panes with white frames. The partitions are two heights, one low and one taller. The placards carry a gold pattern that looks like **the same sun as the poster**. A ceiling beam steps down over the windows.
- **03 speaker room.** Agree. The stand-alone speaker is six-sided. The mirror is tall panels with white strips between, starting above the rail; the damage is worst at the near end.
- **04 long hall.** It has a green-grey cast. The mirror's lower edge is ragged. The far end is a wide dark window or opening above a half-height white wall, with a gap beside it, so it is not plainly a doorway.
- **05 VHS room.** **It looks like the same room as 03**, filmed from a similar spot: same pole speakers, six-sided speaker, whiteboard, cabinet and lit niche. The ring is loose. The figure is mid-crouch by the whiteboard.
- **Shared:** big empty floors, black objects on pale walls, cables as the only curves, light from above or nowhere.


| Room | Size | How common [DEFAULT weight] |
|---|---|---|
| Carpet room | 6-12 across, 4-5 tall | 30 |
| Bright speaker room | 14-22 across, 8-10 tall | 25 |
| Small rooms (6 kinds) | 4-10 across | 30 |
| Long dark hall | 48-96 by 10-14, 6-7 tall | 6 |
| Antenna hall | 20-32 across, 7-9 tall | 7 |
| VHS room | 14-18 across | 2 |

- **New blocks:** speckled carpet, plain wall, white ceiling tile, missing tile (black, blocks light), warm and pale floors, partition and cap, red glass, white glass, dark glass, window frame, niche back, vent, conduit.
- **New models:** column, pole, monitor, open and six-sided speakers; cable straight, curve and end; five-blade fan; whiteboard; folding chair; sofa; clothes rail; X-braced shelving; antenna; placard; the wall objects and small things in the prompt's table. The cabinet, desk, floor speaker and normal fan are remodelled and keep their IDs.
- **Mirrors:** a true reflection is not something the current mirror block can do. Plan: a dark glossy panel with a faint blurred room painted in it. The figure in the mirror would be a special panel shown for a moment.
- **Light switches:** each room records its lights; the switch swaps them for unlit ones.
- **VHS effect:** the mod has no screen effects yet, so this is new ground. If a shader proves unsafe, a noise and tracking-line overlay is the fallback.
- **Tapes:** reuse the existing library with the second folder, `config/backrooms_studio_tapes/`, git-ignored before anything else is done. Title and artist from tags or the filename. m4a files are skipped with a message. The 12 MB limit stays. A test checks that the jar holds nothing from the folder. The first song has not been supplied yet.
- **Figures:** built on `BasementFigure`, with two new bodies.

## 8. Old worlds

Built cells are never touched. The Poolrooms already know which cells are old and wall them off with one doorway; the maze adds a third version to that. The Studio gets the same record, and a white wall with a door at each seam. Block and item IDs stay. Stage doors, stairwells, pit landings and the Suburb and Street doors are fixed points the maze must connect to.

## 9. Build order [ANSWER 22 Dec for the overall order; the split into steps is DEFAULT]

1. Relationship scores, types and commands (works without the phone)
2. Buzzing, silent mode and corruption
3. Reading texts, mentions, then line bank 2
4. Gifts
5. Typing dots, calls, floods
6. The shared maze generator with its tests, then the Studio on it (smaller than the Poolrooms, so problems show sooner)
7. The Poolrooms maze, enclosed spaces, unique areas
8. Poolrooms objects and scenes
9. Sound, README, screenshots

Every step builds, passes the tests with and without the phone mod, and is shown with pictures. Sound cannot be heard here, so the author has to judge it by ear.
