# Deep Poolrooms redesign: study and plan (20 Dec, step 1, nothing built yet)

Brief: the author's "Redesign the Deep Poolrooms" prompt (20 Dec). Photos: `references/deep_poolrooms/01.jpg` to `20.jpg`.
Status: **study written; waiting for the author's answers before building.** Every number below is **[DEFAULT]** until the author picks it.

## 1. What I see in the photos (the architecture, not decoration)

- **One material, everywhere.** Floor, walls, ceiling, arches, columns and the pool floor are all the same small square tile with fine grout (5 to 8 tiles per block face). Water sits *on* that architecture, not in a bowl.
- **Families.** (a) Flat-ceilinged halls with square or fat round columns, flooded shin-deep or with sunk pools (01, 03, 06, 17). (b) Tubes: full rings (04, 15), barrel vaults (07), arcades and bell portals (12, 14). (c) Sculpted terraces and spiral stair (02, 16). (d) Corridors lit by fake windows: portholes, slits, arched windows (08, 10, 13). (e) Single-colour rooms (05 mint, 13 grey). (f) The dark deep: 09, 20 (floor lights, black water, tube-lit columned halls, a water curtain). (g) Set-pieces: the glass-roof hall seen through an arch (18), Minecraft split-level channels (11).
- **Light.** Almost every bright thing is a window, slit, porthole or skylight blown to pure white, plus patches of sun on columns and walls. Only 14, 15 and 19 have globe lamps, 06 has flush round lights, 09 has floor lights and ceiling light boxes, 20 has tubes. Nothing in the bright places is lit by anything you can see into.
- **Proportions.** Ceilings are low and wide in 01 and 03, 4 to 6 blocks in 06 and 17, tall in 16, tunnel-scale in 04, 07 and 15. Doorways are plain rectangles or round arches. Pools are real pools (steps, coping, ladders), not moats.

### Sampled colours (mean of the lightest 30% / most saturated 25% of each photo; rough, JPEG and lighting skew them)
- Main tile, cool white to warm cream: **#d6d4b9, #dbddc0, #d0d9cb, #e8efea, #e6e7e9** (01, 06, 07, 10, 16). Tile in shade: #a5ac9d, #9aa67f (08, 12).
- Water over white tile, mint to turquoise: **#7cbfa7, #61b2a5, #5bba96, #4097a0**. Saturated deep green: #1a9570, #24876e (03, 12).
- Accents (rare): warm cream-yellow tile **#c3b16e / #9e8c54** (14, 15, 19); mint room **#66c29f** (05); pale grey **#cbc7c1** (13); dark green tile and black water **#3d6a53** (20); dim warm **#5b5939** (09).
- My palette: tile #dcd9c4 (grout #bdb9a4), water #6fbfa9 shallow to #2f8f86 deep, accents as above. All muted; none above about 55% saturation.

## 2. What the code does now (and where it differs from the brief)

- `PoolBuilder`: `CELL 64`, `REGION 128`, `LEVELS 5`, `WALK {160,136,112,80,52}`, 12 `AREA_NAMES`, column-based generation (`column(L,x,z)` per block, one pass per cell). `Poolrooms`: ensure/build around players, drains/slides/ladders/waterfalls, manhole out; saved data `poolrooms_dim`. Dimension type: `min_y 0`, `height 192`, no sky, fog `#4f7a7c` 24 to 170, ambient light 0.12.
- **Differences from the brief:** the game is **Minecraft 26.4** (the brief says 26.3). **The way in is no longer a drain** (I changed it on 20 Dec to the glowing doorway `pr_deep_door`; pools built earlier keep the drain). **`tools/acoustics/` and `tools/check_realism.py` already exist** (room impulse responses, realism checker): the sound stage will extend them. The mod already has round-arch block sets; the brief's "true curves" extend that. **No translucent blocks exist in the mod** (the doorway glow is a light block), so caustics and sun patches cannot use translucency unless I add a render layer.
- Old pools under Level 0 and the Bacteria ban stay as they are.

## 3. My interpretation of the new Deep Poolrooms

- **One main floor** (the deck) that runs on forever, with zones chosen like the new Level 0 (weighted, joined across region edges). Height changes of 1 to 3 blocks are real stairs, pool steps or slabs.
- **Partial floors above** (galleries, mezzanines, terraces, slide towers) and **partial floors below** (plant rooms, service tunnels, undercrofts, deep basins that get darker with depth).
- **Real pools** with shallow and deep ends, coping, steps, ladders, drains, lane lines; sheet water in some halls; flow through weirs and gutters.
- **Light = fake skylights**: pure white glow panels (windows, slits, portholes, strips, holes) with a hidden glow block behind each; **sun patches** as brighter tile variants where a skylight would reach; faint beams and dust where cheap; globe lamps and floor lights only where the photos show them.
- **Curves**: extend the arch system: rings, bell arches, barrel vaults, round columns, curved walls and coping, curved slab edges, sloped ceilings, a round spiral stair. Where Minecraft's 16-pixel grid cannot give a clean curve I will say so and suggest the nearest thing.
- **Old worlds**: each 64 x 64 cell column carries a version marker; cells already built stay in the old five-level layout; new ground uses the new one; a short tiled seam (wall, doorway, steps) closes each old/new edge; nobody standing in an old cell is moved.
- **Config** `config/backrooms_poolrooms.json` (with `version`): zone weights, upper/lower floor rates, rare areas, ways between floors, manhole rate, the stain rate, item numbers.

### Decisions I make myself (tell me if you disagree)
- Texture detail: see question 2.
- Caustics: first a **baked, animated caustic pattern on the "lit tile" variant** used under skylights (cheap, no client code); a client overlay only if you want it later; client setting to turn it off.
- Fog: raise `fog_start`/`fog_end` a little and use a fog colour close to the haze of 10 and 13; per-area fog colour only if it can be done cheaply (it is a dimension-wide attribute now).
- Stain (photo 09): one block variant of the deck tile ("faded patch"), only in the dark deep and dim areas, 1 in several hundred cells, never twice in sight; no creature, nothing happens; not in the README.
- Build order as in the brief (groundwork, shapes and look, families one at a time with photo comparisons, between floors, fittings and items, sound, README), and I stop after each stage for your review.

## 4. Order and checks
After every stage: build, run the poolrooms tests (`PoolDimClientTest`, `PoolroomsClientTest`, `PoolStairsClientTest`) and the rest of the suite, report changes from the brief; photo comparisons in `samples/deep_poolrooms/`; nothing committed unless you say.
