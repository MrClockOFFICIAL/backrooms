# The Clockwork Suburbs (Beta 1.1) - plan and decisions

Status: **planned, nothing built.** Brief: the author's 9 Dec message (a believable modern American suburb run by Clock Men: homes,
jobs, police, military, schedules, anomalies, audio; hats that cover the propeller; plus "an underground tunnel system" and "a place
called the estate"). Reference photos: sunny suburban streets, a modern open-plan interior, parking lots, a park with a pond, an
underground car park, a dark hallway of glowing clocks.

## Found in the code (9 Dec)
* `clock/ClockManEntity` has three kinds, wander + look goals, invulnerable, no jobs, no hats. `ClockManModel` has no hat or propeller part.
* `ClockDimension` (`backrooms:clock`) is a flat plane, arrival (0,64,0), return crack 5 blocks away.

## Decisions [ANSWER 9 Dec]
* Replaces the flat plane: same dimension and crack; the suburbs are the new generator (old worlds keep working). **Rec.**
* The bar on its stem IS the propeller; hats are built to cover it. (Not Rec.-labelled: author chose option 1.)
* Whole town at once, built in stages. **not Rec.**
* **The estate** = a gated district of luxury houses, walled, guarded, controlled access. **Tunnels** = utility/maintenance tunnels
  under the streets AND a secret military tunnel network linking the bases, estate and town.
* Player: trespass in restricted places = police/military chase. Police **arrest**: holding cell, released later (**Rec.**), items kept.
  Military: warning first, then lethal gunfire. **Clock guys do not jumpscare** on killing you.
* Clock Men are **mortal**; when one dies everyone nearby reacts and panics (witnesses flee, call police, escalation).
* Photo-realistic blocks (new textures from the references). Real day/night cycle driving schedules (**Rec.**).
* Vehicles are parked props only; police have batons/tasers; military have firearms (new projectile).
* Speech: ticks, chimes, murmurs only (**Rec.**). Population: residents are saved records, real entities only near players (**Rec.**).
* Hats at launch: police cap, security cap, military helmet, firefighter helmet, medical cap, postal cap, hard hat, chef hat,
  cashier visor, and a distinct hat/marker for every profession in the brief.

## More decisions [ANSWER 9 Dec, round 2]
* Shot dead by a soldier: items **confiscated to a locker in the military base** (recoverable by breaking in).
* Taser: stun plus small damage (1-2 hearts). Town about 1500 blocks outer radius, endless outskirts beyond (**Rec.**).
* Tunnel entrances: street manholes, building basements/stairwells, locked military doors, hidden entrances in the estate.
* Anomalies at launch: all house lights on at once, daytime streetlights, distant bells, houses that change and roads that lead elsewhere. (Wrong/stopped clocks not picked.)
* Momo and Oosna do not appear here (**Rec.**). README may describe the suburbs like the Lattice (**Rec.**).
* Day length **40 minutes** (not Rec.); sleep rule not chosen.

## Open questions (ask the author)
* Locker location/how a keycard works; does a locker item ever return on its own?
* Number of residents; how schedules vary; population caps per player.
* Whether beds skip the night; whether wrong/stopped clock faces exist at all.
* Gun damage and range; checkpoint warning distance.
* Names/colours of the 9+ hats; whether fire/medical NPCs ever respond to anything real.

## Built
* 9 Dec (later): visible work, panic, cars, cul-de-sacs, photo-style blocks, fuller military tunnels, and the Clock RDD with Oosna's overworld raid and containment (see CHANGELOG). Clock RDD decisions [ANSWER 9 Dec]: brass ring; needs computer and generator; cheap scrap/clock-part recipe; sealed room of obsidian, crying obsidian, bedrock, reinforced deepslate, alloy.
* Stage 1 (9 Dec): occupations, hats over the propeller (see CHANGELOG). Not hand-played; stills only. Still to build: town generator, interiors, estate, tunnels, schedules/AI, police/military, anomalies, audio.
* Stage 2 (9 Dec): `Suburb` town builder, custom green grass/foliage/lamps (see CHANGELOG). Surrender = crouch and stand still [ANSWER 9 Dec]; roads: grid downtown, curving suburbs (suburbs are still a grid so far); population about 5000.
* Stages 3-9 (9 Dec): tunnels, residents and schedules, law (police, soldiers, locker key, break-ins), civic buildings with first floors, dusk lamps and night-locked doors, Oosna/Momo visits (kneeling worshippers), anomalies, audio, tunnel crews and hiding rooms, the military bunker and the Estate's hidden shed. See CHANGELOG. Still open: photo-realistic blocks, curving streets, visible work, vehicles, panic visuals; [DEFAULT] numbers unapproved.
