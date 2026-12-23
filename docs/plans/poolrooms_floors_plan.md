# Poolrooms floors: the plan (23 Dec; go-ahead given: "Go, all stages")
Brief: `poolrooms_floors_prompt.md`. Everything here that is not in the brief is a **[DEFAULT]** until answered.

## What is there now [CODE]
- `backrooms:poolrooms`, y -64 to 319 (384 blocks), solid tile until a cell is carved. One main floor at y 160 (a maze, and open regions), partial lower floors, walkways, deep basins. The old five levels stand 24 apart (160, 136, 112, 80, 52) in ground from before.
- The maze, 20 one-of-a-kind areas, objects and great pool halls are built. No atriums on the new floor, no lifts, no escalators.
- Water is placed as still source blocks with `UPDATE_CLIENTS` only: no neighbour updates, no fluid ticks. Waterfalls are vanilla falling water (level 8).

## Leak check (23 Dec, scan of 24 regions of the new floor and 6 cells of the old five levels, one world)
- New floor: 359,285 water blocks. None over air or a part block, none that would drip, no still water beside air, 3 or more solid blocks under every pool. The only moving water is 129 blocks of falling water in the waterfalls.
- Old five levels: 148,906 water blocks. 2,396 sides of still water are open to air (held only because nothing ticks them), and 74 falling blocks. Nothing over air, nothing that drips.
- Live, around the arrival room: nothing changed in 200 ticks, nor in 200 more after every water block there was given a fluid tick.
- Not covered: a glass floor, a deep basin or every lower floor by name; the pools under Level 0.

## Answers [ANSWER 23 Dec]
Floor gap: "32 blocks" (not Rec.). Large halls: "More up, fewer down" (Rec.: about 1 in 4 on Roof, Upper and Main, rarer below). Atriums: "1 in 12 areas" (Rec.). Version: "Part of Beta 1.2" (not Rec.): 1.2 waits for this. The five pictures: "Yes, like that" (Rec.: blue tile arches on the Undercroft and the Deep; plaster tunnel with blue mosaic on the Lower Pools; white tile, round drum wall and moon door on the Upper Pools; portholes and palm fountains on the Main Pools; dark round pool with a ring of lit arches at the foot of atriums). Very deep basins: "Move to the Deep" (not Rec.): in new ground the main floor's deepest pools are about 12 blocks.
## Floors: 32 apart, no change of dimension height
Roof 224, Upper 192, Main 160, Lower 128, Undercroft 96, Deep 64. Room under a pool of depth d: up to 32 - d - 3 high.
## Water
Pool bottom of full tile, a sealing layer, then the ceiling block. A floor's plan asks the floor above where its pools are. Shaft and basin columns are reserved through the whole stack. Custom waterfall block. Client mixin on `ClientLevel.trySpawnDripParticles`.
## Atriums
Rolled from the seed on 128-block regions for the whole stack (place, shape, top and bottom floor, kind), kept clear by each floor's maze as a fixed room.
## Old ground
A cell column is all old or all new (a new version number, 4, beside 1 to 3). Walls with one dry doorway on the main floor; plain walls on the others.
## Areas from the earlier prompts
Roof: infinity view, light corridors, great halls. Upper: lap halls, terraces, viewing gallery, wave pool. Main: everything ordinary, nursery, lost property, lifeguard office. Lower: lockers, showers, steam, tile store, narrow corridors, drained pools. Undercroft: pump heart, pumps, overflow channel, flooded stairwell, service tunnels, ring tunnels. Deep: cistern, mirror pool, tube maze, diving bell, drain chapel, the dark deep.
## Order
As in the brief's section 10.
