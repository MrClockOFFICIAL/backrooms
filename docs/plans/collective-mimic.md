# The Collective's mimic: build prompt (draft, not built)

Spoilers: this is for development only (the Collective is a secret level). Nothing here goes in player-facing text.

Source tags: **[ANSWER 8 Dec]** is the author's; **[DEFAULT]** is Claude's own choice and not approved; **OPEN** is waiting for the author.

## The brief

**[ANSWER 8 Dec]** "For the collective, I want a very rare creature that can spawn. It can imitate blocks and blend into surroundings."
**[ANSWER 8 Dec]** Behaviour: **ambusher** (picked over "only watches" and "harmless until touched"). Earlier the author said new creatures should be "mostly harmless, unsettling"; an ambusher is a step harder than that, so **its damage is kept low and it is avoidable [DEFAULT]**.
**[ANSWER 8 Dec]** It copies **blocks and framed paintings** (the Collective's walls already hold Momo's pictures; it can pose as one, and striking a false one does *not* call Momo **[DEFAULT]**). Only the Collective. The author will give any other creature ideas later.

## Prompt (hand this to the build session)

Build one new creature for The Collective (`backrooms:collective`), **the Wallflower** **[ANSWER 8 Dec]**.

1. **Disguise.** It looks exactly like one block of the surroundings: it picks a block type from what is around it (concrete, a pillar, a wall panel, a lamp, a crate, a door) and shows that block's texture and shape. A player looking from any distance cannot tell it from the block unless they know the tell. **[DEFAULT] tells:** while disguised it never breaks a block's light, it is a few percent off in shading/seam against the real block next to it, and it makes a very faint dry click when a player passes within 6 blocks.
2. **Spawning.** Very rare, spawned by the server tick near a player in the Collective only (not in other dimensions, nowhere else). **[ANSWER 8 Dec: "Rare"]** (the author's own pick over very rare and ultra rare); the numbers are **[DEFAULT]**: about one meeting an hour of play in the Collective, set by an `*_ODDS` per two seconds. One at a time per player, none within a few blocks of the arrival point, never inside the first minute after entering.
3. **Ambush.** Stays still as a block until a player comes within **[DEFAULT] 3 blocks** or looks at it for longer than **[DEFAULT] 4 seconds**, then reveals: it peels out of the wall as a tall, thin, grey-white figure the colour of the Collective's concrete, with no face, long limbs, moving in jerky stop-motion (like the Animations). It lunges once, **[DEFAULT] 4 damage**, then retreats.
4. **Blending again.** After a reveal it flees out of sight, picks a new surface at least **[DEFAULT] 24 blocks** away and becomes a block again (a gap of **[DEFAULT] 2 minutes** before it can ambush the same player). If nobody is near for **[DEFAULT] 60 seconds** it despawns.
5. **Cannot be hurt while disguised;** hitting the disguised block reveals it (and it does not retaliate harder). Revealed: **[DEFAULT] 30 HP**, slower than a player's sprint, so it can be outrun.
6. **No messages explaining it.** Never tell the player what it is. No stats on screen. Scary through uncertainty, not numbers (CLAUDE.md §7).
7. **Mechanics to use (existing patterns):** a custom entity with its own renderer, like `RoboManEntity` / `DeathmothEntity`; the disguise is a renderer that draws a block model (or a short-lived real block that is swapped back) chosen from the block state at the spot, synced to the client; spawning in the same style as `Level94`'s night creatures (a server tick with `*_ODDS` per two seconds); a config file `config/backrooms_collective.json` entry for odds and ranges; the death jumpscare uses the existing 3D lunge.
8. **Sound [DEFAULT]:** the dry click as a tell, a low scrape when it reveals; synthesised in `tools/` (never heard by ear; say so).
9. **Not in `/backroomshelp`, the README above the divider, release notes or the mod description.**
10. **Test:** a Fabric client gametest (spawn forced, disguise matches the block beside it, reveal at 3 blocks, lunge does 4 damage, it re-hides 24+ blocks away, nothing spawns outside the Collective). Photos of the disguised and revealed states.
11. **Docs:** update `HANDOFF.md` (§9/§10, §13 with these source tags), `CHANGELOG.md`, `TODO.md`.

## Open questions for the author

* None outstanding for the first build. Still `[DEFAULT]`: the 4 damage, 30 HP, 3-block and 4-second triggers, 24-block hop, 2-minute gap, the tells, and the sounds.
