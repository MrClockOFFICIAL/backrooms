# Still Lifes: plan (22 Dec)

Prompt: `still_life_prompt.md`. **Status: built 22 Dec [ANSWER 22 Dec: "Start work"]; what was built and what differs is in `HANDOFF.md`, "Still Lifes".** The prompt says Minecraft 26.3; the mod is on 26.4, so it is built for 26.4.

## Body style [ANSWER 22 Dec]: "It should only be the Minecraft player model version"
**The sculpted style (prompt 1a, 1b's sculpted parts, the 64x64 face) is dropped.** All Still Lifes, impostors included, use the blocky style (1d, 1e, 1f). Everything below about the sculpted style is superseded. Faces are 8x8 pixel edits that move, enlarge or double the skin's *own* eye and mouth pixels, so it stays recognisable. One 50-variety sheet instead of two.

## Answers [ANSWER 22 Dec]
- (Superseded) **Sculpted style:** "More human (Rec.)": smaller eyes and teeth than the mock-up, softer clay shading, more parts for a rounder face.
- **Office floors:** "Office floors will be added later." So for now they spawn in Level 0 (1 section in 150) and the Studio (1 room in 40); `spawn.office` is in the config but unused until office floors exist.
- **VHS room:** "Keep both (Rec.)": usually the harmless crawler, rarely a Rusher instead.
- **Rusher damage:** "3 hits to kill (Rec.)": about 7 a hit with no armour.
- **Version:** Beta 1.2 (not Rec.).
- **README:** "Fully public" (not Rec.): the section names the Studio, so the Studio is no longer secret.
- **Clothes item:** "Wearable outfit (Rec.)": chest slot, looks only, no armour.
- **The Lodger:** "Not in the Studio" (not Rec.): stays Level 0 only. Supersedes the 12 Dec answer.

## Choices [DEFAULT]
- **Stretching:** the model part itself is scaled, so its skin region stretches with it, nearest-neighbour, never tiled.
- **Face:** 8x8 pixel edits.
- **Conversion:** on the client, cached by skin and seed; scars are drawn on top. The beard and glasses are kept.
- **Skins sent by the server** are size-checked and must be 64x64 PNGs.

## Order
Conversion, models and the 50-variety sheets, shipped skins, behaviour, movement, sound and sanity, spawning, local folder, impostors, config/commands/docs.

## What the reference images show (received 22 Dec, `references/still_life/`)
- **Anatomy sheet:** small head on a long, broad-shouldered body; long fleshy nose; lidded eyes at different heights, small extra eyes with their own brows; the grin is split under the nose; one hand huge and waving, the other hanging with splayed fingers; one boot about twice the other's size; long legs.
- **Collage:** faces are doubled or folded but still fleshy and human; clothes are perfect; dim warm light; stiff poses; the runner is a smear with dropped frames.
- (Superseded, sculpted only) So: small lidded eyes, brows, ears, a layered (rounder) head, two-part arms, a separate small-to-huge hand and foot. No big cube eyes.

## What the two test skins showed
- Skin has to be found by hue, not brightness: yellow legs otherwise count as skin.
- Eye size, mouth width and hair length must be measured from the original face and carried over, or a skin with huge eyes and a face-wide grin stops being recognisable (the mock-up gets this wrong).
- Blood or marks painted on a skin count as "not skin", so they are kept as drawn [DEFAULT].

## The author's skins [ANSWER 22 Dec]
- Four sent: suit, huge eyes and red grin, Herobrine, solid black. **"Ship them all"** (asked to pick only ones whose owner agreed). They go in `assets/backrooms/still_life/skins/` when building starts; until then they are only in the git-ignored local folder. Later skins stay local unless they say so.
- **Solid black skin:** "Pure black shape (Rec.)": no face; only the outline is wrong. So a skin with no findable face or skin colour gets body deformities only.
- Herobrine: blank white eyes are kept and moved like any others.

## Status
**Start building? "Not yet" [ANSWER 22 Dec]:** the author has more skins or changes to send first. Do not build until they say so.
