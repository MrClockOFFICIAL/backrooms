# Prompt: Still Lifes

You're working on **linusisthebestfr's backrooms mod** (repo `MrClockOFFICIAL/backrooms`, package `net.lal.backrooms`, Minecraft 26.3, Fabric Loader 0.20.1, Fabric API 0.166.2+26.3, Java 25). This prompt adds a new creature from the Backrooms lore: **the Still Life.**

**What it is:** a copy of a real person, made badly. The clothes are perfect; the body and the face are *off*.

**What makes it work:**
- **Every Still Life is slightly different.** No two share the same face or proportions.
- **They're made from Minecraft skins.** The mod takes an ordinary skin and turns it into a Still Life: the clothes stay exactly as they are, and the person underneath goes wrong.

**My two reference images are the source of truth** for how they look. I'll put them in `references/still_life/` as `01_anatomy_sheet` and `02_collage`. If they aren't there when you start, ask me for them.

**Before you write any code:**
1. Read this prompt in full.
2. Read how the mod builds its mobs, and copy that approach:
   - the Wallflower (`collective/WallflowerEntity`, `client/WallflowerModel`, `WallflowerRenderState`, `WallflowerRenderer`);
   - the Lodger (`lodger/`);
   - Baylin (`baylin/`);
   - their tests;
   - the `tools/make_*.py` scripts that make their textures.
3. Look at:
   - how the mod handles sanity (`sanity/`);
   - the Studio and Level 0 builders, where they'll stand;
   - Momo's impersonation code, if it exists, for the impostor feature.
4. Show me a plan that covers:
   - the model and how it varies;
   - how a skin is converted (5 to 10 example conversions as images, with the original skin next to each);
   - the four behaviour types;
   - where they spawn;
   - the order you'll build in.
5. Ask me anything you're unsure about.

Then **wait for my go-ahead.** After each stage the game must build and every test must pass.

---

## 0. What the images show

These are my reading. Write your own as well.

### 01: the anatomy sheet ("Still Life Anatomy: External Notes")
A man in a black zip-up jacket, blue jeans and brown boots, standing stiffly with one hand raised in a wave.

**His face:**
- A **wide, fixed grin** with too many teeth showing.
- A **long nose.**
- **Big, bulging, uneven eyes**, and **a second, smaller pair of eyes stacked beside one of them**.
- Short dark hair.
- Matte, putty-like skin.

**His body:**
- **Arms too long.** The raised hand is **huge**, the other hangs past the knee with long, spread fingers.
- **One boot enormous,** the other normal.
- Slightly hunched.

**The notes say:**
- **Eyes:** they work and are used, but Still Lifes don't need them. They have **a keen sense of where they are in the Backrooms**, and can travel through it and **find prey** without sight.
- **The other senses do nothing:** ears, nostrils, tongue and the rest are there but useless.
- **Skin:** made of the same material as their insides, coated in "Still Chromatophores" that never die, change colour or replicate. **It's easy to breach, and wounds leave permanent scars.**
- **Hair:** real hair, but it **never grows or decays** from the moment they're made.
- **Clothes:** the clothing is **a separate thing from the Still Life**, and always matches **the exact branding, labels and stitching** of the clothes it was based on, even when distorted.
- **What's missing:** details *under* the clothes, like moles, body hair and scars, are usually missing.

### 02: the collage (six stills)
1. **A man in a pirate costume** (tricorn hat, mint coat, sash) in a classroom-like room. Bearded, his face slightly too small and flat.
2. **A blurred figure running** in a white room with a wooden floor, in jerky motion: VHS footage. It's the same footage as the Studio's VHS speaker room reference.
3. **A man in a dark suit and tie** in a dim, yellowish room. His face is lumpy and squashed, with wide-set eyes.
4. **A red-haired woman in a red blazer** in an office room with a ceiling speaker. Her face is **melted and doubled**: two noses, features sliding.
5. **A heavy old man with a white beard** in a striped shirt. His face is lumpy, with **eyes too far apart** and doubled folds.
6. **A young woman with dark hair in a white top**, sitting on a bed, one hand on her stomach. Her face is pale and blurred, a little too smooth.

**What they share:**
- ordinary people;
- ordinary rooms that fit them;
- **perfect, everyday clothes;**
- faces like clay sculpted from a bad memory: wrong spacing, doubled or melted features, too smooth or too lumpy;
- **stiff, still poses;**
- warm, dim office light.

---

## 1. The model

There are **two body styles**, and each Still Life is one or the other, chosen when it spawns (shares in the config, default about half each):
- **The sculpted style** (1a): a custom humanoid with 3D eyes, nose, grin, hands and feet, like the reference images.
- **The blocky style** (1d): **a normal Minecraft player model, made wrong**, with stretched limbs, a head slightly off, two heads clipped together and more.

Both use the same skin conversion (Section 2), the same behaviour and the same sounds. The blocky style is the one that looks most like **a player who's gone wrong**, so **impostors (Section 5) use the blocky style more often** (about 70%).

### 1a. The sculpted style
- **A custom humanoid model,** not the vanilla player model, built like the Wallflower: Java model parts, a render state and a renderer.
- **It starts from the player body:** head, body, two arms and two legs, with the outer layer (hat, jacket, sleeves, trousers), so any skin maps onto it. It then adds parts the player model doesn't have:
  - **3D eyes:** eyeballs that **bulge out** of the face, each a small cube or two with its own texture, able to look around and track the player;
  - **a 3D nose** that sticks out, its length varying;
  - **a 3D mouth and teeth:** a grin that can be wider than the head, with a row of teeth;
  - **hands as separate parts** at the ends of the arms, so they can be scaled on their own: big, long-fingered, sometimes different sizes;
  - **feet as separate parts,** so one can be huge;
  - **a neck,** which can be stretched.

  Tell me if any of these can't be done in the mod's model system.
- **Height:** about the height of a player, or slightly taller.
- **Proportions:** never so broken that it stops reading as a person. **Wrong, not monstrous.**

### 1b. Every one is different
Each Still Life gets **its own set of features, chosen from a seed** (its UUID, or for a skin-based one, the skin's file plus a seed). It's saved with the entity, synced to clients, and always the same for that individual.

**Each one gets several features in small amounts, and a few in large amounts:**

| Feature | Range |
|---|---|
| Head size | 85% to 125% of normal |
| Head shape | Squashed, stretched tall, wide, or slightly lopsided |
| Neck length | Normal to about +60% |
| Eye size | Normal to very large and bulging |
| Eye spacing | Too close to far too wide |
| Eye height | Each eye's height can differ, so they're uneven |
| Extra eyes | Rare: 1 or 2 smaller extra eyes beside, above or below a normal one |
| Nose | Short and flat to very long. Sometimes doubled |
| Mouth | A tight line to a grin wider than the face. Teeth from none to too many |
| Arm length | Normal to hanging past the knees |
| Hand size | Normal to huge. **Each hand sized on its own** |
| Finger length | Normal to long and spread |
| Shoulders | Level, hunched, or one higher than the other |
| Legs | Normal to slightly too long or too short |
| Feet | Normal; sometimes **one foot or shoe far bigger** than the other |
| Posture | Upright and stiff, leaning, or hunched |

- **Signature features:** each Still Life gets **2 to 4 strong features** from the table (big hands, extra eyes, a huge grin, a giant boot, a melted face...) and slight changes everywhere else.
- **No two the same:** across any 50, there should be no two that look alike at a glance.
- **Config:** the ranges and how extreme they can get (`config/backrooms_still_life.json`).

### 1d. The blocky style: a player model made wrong
- **It starts from the exact vanilla player model:** the same cuboids, the same skin layout (classic or slim), the base and outer layers, so at first glance it's **a Minecraft player.** Then the parts are deformed.
- **Each one rolls several deformities** from this list, with 2 to 4 strong ones, from its seed like the sculpted style:

| Deformity | What it looks like |
|---|---|
| **Stretched limbs** | One or more arms or legs far too long: 1.5× to 3× their length. Arms hang to the ankles or drag on the floor |
| **Uneven limbs** | Left and right arm or leg at different lengths, so it stands crooked |
| **Stretched torso** | The body far too tall, legs normal; or the body squashed short with long legs |
| **Head off** | The head **slightly misplaced**: a pixel or two to one side, too far forward, sunk into the shoulders, floating a little above the neck, or **turned or tilted** at a wrong angle that never straightens |
| **Long neck** | A stretched block of skin between head and body, the head carried high |
| **Two heads clipped together** | **A second head overlapping the first,** offset and rotated a little, the two faces clipping through each other. Rarely, two heads side by side on one neck |
| **Extra limbs** | Rare: a third arm clipping out of the side or back, or a second arm overlapping the first, slightly out of sync |
| **Wrong joints** | An arm or leg bent the wrong way at the shoulder or hip, held like that |
| **Scaled parts** | A head too big or too small; one hand-end of an arm (the bottom 4 pixels) scaled up into a block of a fist; one leg's foot end scaled up into a huge boot |
| **Inside out** | Rare: one limb rendered with its outer layer missing, or with the outer layer floating a little away from it |
| **Flat** | Rare: one part squashed nearly flat, like a card, so it vanishes when seen from the side |

- **Same rules as the sculpted style:** still reads as a Minecraft player, wrong but not a monster.
- **The blocky face** is the skin's own 8×8 face, run through the face part of the conversion (2c): putty skin, eyes moved apart, enlarged or doubled, the mouth stretched into a grin. At 8×8, those changes are made **in pixels**: eyes a pixel too far apart, an extra eye pixel, a mouth stretched across the face.
- **Movement:** blocky Still Lifes move with the **stiff player animation, but wrong.** Arms swing too little or out of time, legs too even, the head not following the body. A second head turns on its own. The rush snaps between poses like the sculpted style.

### 1e. Stretch the skin texture
**When any part is stretched or scaled, in either style, the skin texture is stretched with it.** This rule covers:
- longer arms, legs, torso and neck;
- bigger heads, fists and boots;
- every other deformity that changes a part's size.

**How:**
- **Map the original skin region onto the larger part by stretching it,** not by tiling or repeating it. A 4-pixel-wide, 12-pixel-tall arm stretched to 30 pixels shows the **same 12 rows, each pulled taller**, so a sleeve's cuff, a hand and a stripe all stretch out long.
- **Use nearest-neighbour scaling,** so the pixels stay sharp and visibly stretched into tall or wide rectangles. Never blur them. The stretched pixels are part of the look: it should look like **the skin file itself has been pulled.**
- **Faces stretch too:** a stretched head stretches the face, and a long neck uses stretched skin from the bottom of the face or the top of the body.
- **Do it in the texture or in the UVs,** whichever the mod's model system handles best:
  - build a per-individual texture with each region resampled to its part's new size;
  - or keep the original texture and stretch the UVs over the bigger cuboid.

  Tell me which you choose. Both styles must look the same either way.

### 1f. Movement (both styles)
- **Standing:** perfectly still. **No breathing, no sway, no idle animation.** That's the point.
- **Moving:** stiff and slightly wrong. Arms swing too little or not at all, steps a bit too even, the head stays level as if carried.
- **The rush** (2c): a sudden jerky sprint. Limbs snap between poses with almost no in-between frames, like a stop-motion figure with frames missing, a little like the blurred runner in collage image 2.
- **Head and eyes:** the head turns slowly to follow the player. The eyeballs track them on their own, sometimes each eye looking somewhere slightly different.
- **Waving:** some wave at the player, slowly and stiffly, like the anatomy sheet, and keep waving too long.

---

## 2. Converting a skin into a Still Life

This is the core of the feature. **The input is a normal 64×64 Minecraft skin, classic or slim.** The output is a Still Life texture set with the clothes untouched and the person made *off*.

### 2a. Read the skin
- **Find the regions:**
  - the face (front of the head);
  - the rest of the head and the hat layer;
  - the body and arms (base and outer layers);
  - the legs.
- **Work out what's skin and what's clothes:**
  - skin is the colour found on the face and hands;
  - pixels close to that colour elsewhere (bare arms, a neck, legs in shorts) are skin;
  - everything else is clothing, hair or accessories.
- **Sample from the face:**
  - the **skin tone** (the most common face colour and its shades);
  - the **hair colour** (top and sides of the head);
  - the **eye colour** (the face's small coloured pixels at eye height);
  - the **mouth colour**, if there is one;
  - any **beard or glasses** (colours on the lower face or across the eyes that aren't skin).
- **Classic vs slim arms:** detect them from the skin's layout, or take them from the file name or config, and keep them.

### 2b. Keep the clothes perfect
- **Leave every clothing pixel exactly as it is:**
  - the body, arms and legs, base and outer layers;
  - hats and hoods;
  - logos, text and stitching.

  That's the lore: the clothes match the original perfectly.
- **Never blur, recolour or distort clothing.** If a part of the model is stretched (long arms, a big foot), the clothing texture on it is **stretched to fit, never tiled** (1e). It's the same jacket or boots, pulled long over a wrong body. Keep the pixels sharp.

### 2c. Make the person wrong
**The skin itself:**
- **Re-texture every skin-coloured area** (face, hands, neck, bare arms and legs) as **putty or wax**:
  - smooth;
  - matte;
  - slightly too uniform, from the skin tone;
  - a faint sculpted unevenness, like thumbprints in clay;
  - very slightly too warm or too grey (a small shift, configurable).
- **Wipe out details under the clothes:** moles, freckles, body hair, tattoos and scars on bare skin are removed (the lore says they're missing). The face keeps its main features but loses small details.

**The face:**
- The 8×8 skin face is too small for this, so the face is **rebuilt at a higher resolution** on the new head and its 3D parts. Use 32×32 or 64×64, whatever the mod's models allow. Tell me which.
- **Built from the sampled colours:**
  - **skin:** putty, in the skin tone;
  - **eyes:** the 3D eyeballs, white with the sampled eye colour as the iris, sized and placed by the individual's features. Extra eyes use the same colour, slightly smaller;
  - **nose:** the 3D nose, in the skin tone with a little shading;
  - **mouth:** the grin, with teeth, in the mouth colour (or a darker skin shade). **A grin is the default.** Some have a flat line or a slightly open mouth;
  - **hair:** the original hair colour and roughly its shape (top, sides, fringe), from the skin's head and hat layer. It's slightly too neat, as if sculpted, because it never grows;
  - **beard and glasses:** if the original has them, keep them, slightly misplaced: glasses a little too high, a beard a little too far down.
- **Melted or doubled faces** (signature features): sometimes the face texture is **blended with a shifted copy of itself**, so features double or slide, like the red-haired woman. Keep it rare and strong when it happens.

**What it looks like overall:**
- From a distance, it's the original skin.
- Up close, it's that person sculpted by someone who'd only seen them once.
- **The face must always be recognisably based on the original's colours,** so a friend can tell whose skin it came from.

### 2d. Where the conversion runs
- **At runtime, on the client,** in Java, so it works for any skin, including players' skins (Section 5) and my local folder:
  1. load the skin PNG;
  2. run the conversion;
  3. make a dynamic texture set.

  Cache the result per skin and seed.
- **Deterministic:** the same skin and the same seed always give the same result.
- **A Python version in `tools/`** (`tools/make_still_life.py`) for testing and for the shipped originals, built to match the Java version.
- **A preview command,** `/stilllife preview <skin>`, that shows a converted skin beside its original, for checking.

### 2e. Where the skins come from

**1. Shipped originals:**
- Make a set of **original skins** (about 20) of ordinary people who fit the places they spawn:
  - office workers in shirts and ties, in blazers, in cardigans;
  - a cleaner;
  - a security guard;
  - a delivery driver;
  - for the Studio: a sound engineer with headphones round the neck, a musician in a band T-shirt (an **invented band**, no real logos), a dancer in a tracksuit, a figure all in black;
  - a man in a pirate costume (a performer);
  - an old man in a striped shirt;
  - a woman in a red blazer;
  - a young woman in a white top.
- Make them with a script in `tools/`, as **original art.** No real brands and no real people's skins.
- They're converted like any other skin and **ship with the mod.**

**2. My local folder:**
- I drop skin PNGs into `config/backrooms_still_life_skins/` in my own game, and each becomes a Still Life.
- **Classic or slim:** name a file `slim_name.png` to mark slim arms, or use auto-detect.
- `/stilllife reload` picks up new files, and `/stilllife list` lists them.
- **Multiplayer:** the server sends the skin to clients that don't have it, so friends on my server see them too.
- **Never committed or shipped.** Add the folder to `.gitignore`. Friends' skins stay private.

**3. Skins I tell you to ship:**
- Sometimes I'll send a skin and say **"ship this one"**, only when its owner has agreed. Put those in `assets/backrooms/still_life/skins/` and they ship with the mod.
- **Skins I send without saying that go to my local folder only.** If you're unsure which, ask.

**How they're mixed:** each spawn picks a skin from the pool for that place (the shipped originals suited to it, plus the folder ones), with folder skins at a weight I can set (`local_skin_weight`).

---

## 3. Behaviour

### 3a. The four types (you can't tell which until it moves)
Every Still Life is one of four types, chosen when it spawns. **They all look the same kind of wrong**, so nothing in its look gives away its type. **Most are harmless:** some attack, but many are just curious.

| Type | Share (config) | Attacks? | What it does |
|---|---|---|---|
| **The Poser** | about 30% | No | **Stands perfectly still** where it spawned, in its pose. Its head and eyes follow the player. It never moves its feet unless the player looks away for a while, and then it's **a little closer, or turned to face them**, or has changed pose. It can block a doorway. If hit, it becomes a Follower |
| **The Follower** | about 35% | **No, never** | **Curious.** When it notices the player, it **follows them around on foot, walking slowly:** slower than the player walks, always at a distance of about 4 to 10 blocks. It stops when they stop and keeps watching, its head tilting a little as if trying to understand them. If they turn and walk towards it, it stops and stands still, or takes a slow step back. If they run, it falls behind, then keeps walking after them at the same slow pace, and turns up again later. **It never attacks, even if hit.** When hit, it flinches, takes a few steps back, scars, and goes on following. It gives up after the player goes far enough (about 48 blocks), through a closed door, or to another level |
| **The Mimic** | about 20% | Only if provoked | **Acts out a life, badly.** It types at a desk with no computer, pours from an empty jug, waves, paces a set route, opens and closes the same drawer, sits on a chair facing a wall. If it notices the player, it **copies them** for a while (stopping when they stop, crouching when they crouch, a few seconds late), then goes back to its routine. It **only attacks if the player gets very close (about 2 blocks) or hits it,** with a slow grab and a hit |
| **The Rusher** | about 15% | **Yes** | Looks and stands exactly like a Poser **until it rushes.** It rushes when the player comes within about 10 to 16 blocks, or after they've been in its room a while, or when they turn their back. The rush is a **sudden, jerky, very fast sprint** straight at them, and its hits do heavy damage. After a rush, it stops dead and stands still again, wherever it ended up, until it rushes again |

**Followers are meant to be unsettling, not dangerous.** A slow figure behind you, always there when you look back. Players should learn that most Still Lifes won't hurt them, so a Rusher is a shock. Followers walk with the stiff, wrong walk (1f), and their clothes rustle and their shoes scuff, so you hear them behind you.

### 3b. They always know where you are
- **Sight doesn't matter.** A Still Life knows exactly where its target is in the Backrooms, whether it can see them or not. **Hiding out of sight doesn't work.**
- **What does work:**
  - **distance:** Rushers and Followers give up beyond about 48 blocks, Mimics beyond 24;
  - **doors:** Still Lifes **can't open doors**. A closed door stops them, until something else opens it;
  - **changing level:** they never follow across levels or layers.
- **They don't hear:** noise, footsteps and sprinting don't draw them, since their ears are useless. Only closeness and time do.
- **Watching them doesn't stop them.** This isn't a weeping-angel rule: Rushers rush whether watched or not, and Posers only move when unwatched because it's creepier.

### 3c. Hurting them
- **Easy to hurt:** they take extra damage. The skin is easy to breach.
- **But every wound leaves a scar:** each hit adds a **permanent scar** to that individual, drawn on its texture where it was hit as a pale, sealed line. The scars are saved, so you can recognise a Still Life you fought before.
- **No blood:** wounds show the **same putty material inside**, with no blood and no gore. If the mod has a gore setting, it changes nothing here.
- **Death:**
  - when killed, a Still Life **goes completely still** and stays standing, frozen in its last pose;
  - **its clothes drop** as a pile on the floor, because they were never part of it (Section 4);
  - the body stays as a statue for a while, then is gone the next time no one is looking.
- **Health:** fairly low for Posers, Followers and Mimics, a bit more for Rushers. Put it in the config.

### 3d. Sound (or its absence)
- **They make no voice sounds,** because the tongue and nostrils are useless. **No breathing, no groans, no screams,** ever. Their mouths can move, but silently.
- **The clothes make sound:**
  - fabric rustle when they move;
  - shoes on the floor (one heavier footstep for the giant foot);
  - a zip, a belt buckle.

  That's how you hear them coming.
- **Their bodies:** a soft, wet-clay creak when a joint bends far, and a dull putty thud when hit.
- **The rush:** fast, uneven, heavy footsteps that start with no warning.
- **Near them:** the room's ambience **dulls slightly**, as if something is soaking up the sound. It's subtle.
- **Death:** silence, then the soft fall of the clothes.

Make the sounds as the mod makes its others: original synthesised or processed sounds, made with a script in `tools/`.

### 3e. Sanity
- **Seeing one:**
  - seeing a Still Life's face **up close** (within about 6 blocks, looking at it) costs a small amount of sanity;
  - a Rusher's rush costs more;
  - a Still Life wearing a friend's face costs more again (Section 5).
- **Tie it to the mod's existing sanity system.**

---

## 4. The clothes as a separate thing
The lore says the clothes are separate from the Still Life. Use that:
- **When a Still Life dies, its clothes drop** as a new **"Still Life's clothes"** item.
  - **Its icon** is a folded pile in the Still Life's clothing colours, taken from its skin's body region.
  - **Its tooltip** names whose clothes they were, if it came from a known skin ("Clothes copied from {skin name}").
  - It does nothing, or can be worn as a cosmetic chestplate that shows that skin's shirt. Tell me which you can do.
- **Very rarely,** a pile of these clothes is found folded on a chair or a desk in the office floors, with no Still Life nearby.

---

## 5. Impostors: copying real players (rare)

Very rarely, a Still Life copies **a player who's online.**

- **What it copies:**
  - **their skin,** run through the same conversion, so it's recognisably them with the person gone wrong;
  - **their visible armour, held item and offhand item, exactly.** That's the clothing rule: the clothes match perfectly. These are visual copies only: no real items, and nothing drops but the "clothes" item.
- **Its nametag:**
  - **it shows the player's name above its head,** like a real player;
  - but it doesn't appear in the tab list;
  - and its name is drawn very slightly wrong: a tiny bit too low, or with one letter's colour a shade off.
- **Where it appears:**
  - near **other players** on the server, never near the player it copies;
  - in a place where that player might plausibly be: the same level, or near where they were last seen;
  - in singleplayer, very rarely, it copies **you** and stands somewhere ahead.
- **How it behaves:**
  - always a **Mimic** or a **Rusher**, never a Poser;
  - a Mimic impostor **imitates that player's last actions:** the item they were holding, crouching, looking around;
  - it **never chats.** If a real player types to it, nothing happens.
- **Getting the skin:** use the skin the client already has for that player (`SkinManager` or the equivalent), so no extra downloads. If the skin isn't available, use a shipped original instead.
- **Momo tie-in:** if Momo's phone and impersonation features exist, her impersonation texts can mention it ("your friend is in the office two rooms over" when an impostor of that friend is there). Only if those features are built.
- **How rare:**
  - about 1 in 20 Still Life spawns, when another player is online (`impostor_chance`);
  - never more than one impostor per player at a time;
  - a switch to turn it off (`impostors`).

---

## 6. Where they spawn

**The Studio** (as redesigned in my Studio prompt, if built):
- **Who:**
  - sound engineers at mixing desks;
  - musicians standing in speaker rooms;
  - dancers in front of the mirror walls;
  - a performer in a costume on a stage;
  - crew standing in long halls;
  - a figure in black **in the VHS speaker rooms**.
- **The VHS rooms:** if the Studio redesign is built, **the figure in black there becomes a Still Life Rusher.** Its rush is the blurred, jerky runner from the reference footage, and the VHS effect glitches as it moves.
- **How often:** **rare, but slightly more common than on Level 0.** About 1 room in 40 has one (`spawn.studio`, configurable). Carpet rooms more rarely still. A player exploring the Studio for half an hour should usually meet one to three, some sessions none.

**Level 0 and the office floors:**
- **Who:**
  - office workers posed at desks, facing a wall, standing in a doorway, sitting in a chair in an empty room;
  - a cleaner with a mop and nothing to clean;
  - a security guard standing at the end of a hall.
- **How often:**
  - **Level 0's yellow rooms: rare.** About 1 section in 150 has one (`spawn.level0`). It's usually a single office worker standing in an empty room. Most visits to Level 0 should never see one.
  - **The office floors:** about as rare as the Studio (`spawn.office`).

**How they're placed:**
- **Posed in a spot that fits them:** at a desk, by a wall, in a doorway, in a corner, on a stage, at the end of a hall.
- **The skin fits the place:** office skins in offices, Studio skins in the Studio. Folder skins go anywhere.
- **Spawning:**
  - spawned with the room when it's built, or later in rooms the player hasn't seen yet;
  - **never in sight of a player;**
  - never in the first few minutes of a world, never in creative, and never in the overworld.
- **Limits:** no more than about **2 within 48 blocks of a player**, and at most one Rusher in that range (config). They should always feel rare: seeing two at once should be a big moment.
- **Momo:** they leave Momo alone, and she ignores them. If the Bacteria exists, they freeze and go dormant when it passes.

---

## 7. Config and commands

**Config** (`config/backrooms_still_life.json`):
- on or off;
- spawn rates per place;
- type shares;
- the variation ranges and extremeness;
- the putty colour shift;
- health and damage per type;
- the distances: rush range, give-up range, door behaviour;
- the sanity costs;
- `local_skin_weight`;
- `impostors` and `impostor_chance`;
- the clothes drop.

**Commands** (operators):
- `/stilllife spawn [type] [skin|player]`: spawn one in front of you, optionally from a skin or an online player;
- `/stilllife preview <skin>`: show a converted skin next to its original;
- `/stilllife reload` and `/stilllife list`: the local skin folder;
- `/stilllife sheet <count>`: lay out a row of that many random Still Lifes, all different, for checking variety.

**Spawn egg:** add one, like the mod's other mobs.

---

## 8. Tests

- **Conversion:**
  - classic and slim skins convert without errors;
  - **every clothing pixel is unchanged;**
  - skin areas become putty;
  - small details on bare skin are gone;
  - the face is rebuilt from the sampled colours;
  - the same skin and seed always give the same result.

  Include skins with hats, glasses, beards, shorts, hoods and odd colours.
- **Variety:** make 50 from the same skin, in each style. No two are identical; each has 2 to 4 strong features. **Proportions stay within limits,** so it still reads as a person. Save a contact sheet for each style to `samples/still_life/` and show me.
- **Stretching:** a part stretched to 2× shows its skin region stretched 2× with sharp, nearest-neighbour pixels, and no tiling or blurring. Check it on a limb, the torso, the head and the neck.
- **Blocky style:** two clipped heads render without flickering, a displaced head stays displaced, and extra limbs move.
- **Types:**
  - Posers stay still while watched and move only while unwatched;
  - Followers follow at a slow walk, keep their distance, stop when the player stops, step back when approached, fall behind when the player runs and turn up again later, give up at the set distance, and **never attack, even when hit**;
  - Mimics act out routines, copy the player, and attack only when very close or hit;
  - Rushers rush at the set range and stop dead after.
- **Sense:**
  - they track their target through walls and in the dark;
  - **closed doors stop them;**
  - they give up at the set distance;
  - noise doesn't draw them;
  - they never cross levels.
- **Damage:**
  - hits leave scars that stay after reloading;
  - no blood;
  - death freezes the body and drops the clothes item;
  - the body is gone when unseen.
- **Sound:** no voice or breathing sounds, ever; clothing and footstep sounds while moving.
- **Impostors:**
  - copy an online player's converted skin, armour and items;
  - show the name but aren't in the tab list;
  - never appear near the player they copy;
  - stay within the rate and limits;
  - can be switched off.
- **Spawning:**
  - only in the Studio, Level 0 and the office floors;
  - never in sight, never in creative or the overworld;
  - limits respected;
  - skins fit the place.
- **The local folder:**
  - files there become Still Lifes;
  - `reload` and `list` work;
  - a second player without the file sees them;
  - **nothing from the folder is in git or the built jar** (check the jar).
- **Screenshots:**
  - a Still Life next to its original skin, for several skins;
  - a Poser in an office;
  - a Mimic at a desk;
  - a Rusher mid-rush;
  - an impostor next to the real player;
  - the 50-variety sheet.

  Put them in `samples/still_life/`.

---

## 9. README

Add a **Still Lifes** section under the mobs:
- copies of people, made wrong, found in the Studio, Level 0 and the office floors;
- some stand still, some act out a life, and some don't stay still at all;
- they always know where you are, but they can't open doors;
- wounds scar them;
- how to make your own from skins in `config/backrooms_still_life_skins/` (say it's for your own game only).

**Don't explain** the four types or impostors in detail. Add the changelog entry in the mod's usual style, in the version I tell you.

---

## 10. Order of work

1. **Plan:** read the code and show me the model plan, five to ten example skin conversions as images (original next to converted), and your plan. **Ask questions. Wait.**
2. **The skin conversion:**
   - in Python first, then Java;
   - the putty skin, the rebuilt face, clothes untouched;
   - the preview command;
   - the conversion tests.
3. **The models:** the sculpted style and the blocky style, with texture stretching:
   - its parts and the variation system;
   - the 50-variety sheet.
4. **The shipped original skins.**
5. **Behaviour:**
   - the four types, their sense and doors;
   - damage, scars, death and the clothes.
6. **Movement:** the stillness, the stiff walk, the jerky rush, head and eye tracking, waving.
7. **Sound** and **sanity.**
8. **Spawning** in the Studio, Level 0 and the office floors (and the VHS-room figure, if the Studio redesign exists).
9. **The local skin folder** and the "ship this one" folder.
10. **Impostors.**
11. **Config,** commands, spawn egg, README, screenshots and the changelog.

After each step: build, run every test, and tell me what you did and anything you changed from this prompt and why. Don't commit or push unless I ask.
