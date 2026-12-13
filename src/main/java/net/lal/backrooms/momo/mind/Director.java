package net.lal.backrooms.momo.mind;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.momo.MomoApparition;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.ai.LurkPointFinder;
import net.lal.backrooms.momo.ai.MomoState;
import net.lal.backrooms.momo.ai.PlayerObservation;
import net.lal.backrooms.momo.encounter.EncounterTracker;
import net.lal.backrooms.momo.spawn.MomoSpawner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The encounter director: everything uncanny that isn't Momo's own behaviour. It paces small, deniable things for each player (every
 * 10 to 15 minutes in Level 0, more often in the Fisher Mill, and around research computers): false memories, places not quite as
 * you left them, sounds from where nothing is, doors that weren't open, silences, a friend where your friend isn't, a friend who isn't
 * there, interference. It runs the ten extremely rare encounters, each on its own long cooldown. With players together it splits an
 * encounter between them, so each sees a different part of it. Everything it shows is shown to one player only (an image sent to
 * them alone, or an effect drawn on their screen): nothing in the world is ever changed, and none of it can be farmed.
 */
public final class Director {
    private Director() {}

    /** The ten extremely rare encounters. */
    public enum Rare { STARE, DUPLICATE, PASSENGER, WITNESS, RETURN, INTERRUPTION, SIGNAL, LOOP, SILENCE, SURVEILLANCE }

    /** The small things. */
    public enum Small { FALSE_SIGHTING, SOUND, DOOR, FAMILIARITY, SILENCE, DOPPELGANGER, MISSING_PLAYER, INTERFERENCE, UNFINISHED, IMPOSSIBLE }

    /** Per player: time spent where things happen, and when the next is due. */
    static final class Pace {
        long zoneTicks, nextAt = -1;
    }

    static final Map<UUID, Pace> PACE = new HashMap<>();
    /** What's going on for each player now (for /momo debug), and the latest events. */
    static final Map<UUID, String> ACTIVE = new HashMap<>();
    static final List<String> EVENTS = new ArrayList<>();
    /** Selective attention: the player she's currently fixed on, and until when (game time). */
    static UUID focus;
    static long focusUntil;
    /** Test hooks: how many of each have happened. */
    public static final Map<String, Integer> COUNT = new HashMap<>();

    static void log(ServerPlayer p, String what) {
        String line = p.getGameProfile().name() + ": " + what;
        EVENTS.add(line);
        while (EVENTS.size() > 30) EVENTS.removeFirst();
        ACTIVE.put(p.getUUID(), what);
        COUNT.merge(what.split(" ")[0], 1, Integer::sum);
    }

    public static List<String> events() {
        return List.copyOf(EVENTS);
    }

    public static String active(UUID p) {
        return ACTIVE.getOrDefault(p, "-");
    }

    public static String focus() {
        return focus == null ? "-" : focus.toString().substring(0, 8);
    }

    // ---------------------------------------------------------------- where things happen

    /** Level 0 or the Fisher Mill (her levels), or by a working research computer or a camera anywhere. */
    public static int zone(ServerPlayer p) {
        var dim = p.level().dimension();
        if (dim == BackroomsDims.FISHER_MILL) return 2;
        if (dim == BackroomsDims.LEVEL0) return 1;
        return nearInstallation(p) ? 3 : 0;
    }

    static boolean nearInstallation(ServerPlayer p) {
        BlockPos b = p.blockPosition();
        ServerLevel L = (ServerLevel) p.level();
        for (BlockPos q : BlockPos.betweenClosed(b.offset(-8, -3, -8), b.offset(8, 3, 8))) {
            BlockState s = L.getBlockState(q);
            if (s.getBlock() instanceof net.lal.backrooms.rdd.RddBlocks.Computer || s.is(net.lal.backrooms.rdd.RddInstall.MONITOR)
                    || s.getBlock() instanceof net.lal.backrooms.rdd.Cameras.Camera) return true;
        }
        return false;
    }

    public static long interval(int zone, RandomSource r) {
        MindConfig c = MindConfig.get();
        long a = zone == 2 ? c.perceptionIntervalMillMin : c.perceptionIntervalLevel0Min, b = zone == 2 ? c.perceptionIntervalMillMax : c.perceptionIntervalLevel0Max;
        long t = a + (long) (r.nextDouble() * Math.max(1, b - a));
        if (zone == 3) t = (long) (t / Math.max(0.05, c.rddRateFactor));
        return t;
    }

    /** Test hook: nothing happens on its own (and in the test runs, it doesn't, unless a test asks). */
    public static boolean paused = net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded("backrooms-test");

    public static void tick(MinecraftServer server) {
        if (paused || server.getTickCount() % 20 != 0) return;
        PACE.keySet().removeIf(u -> server.getPlayerList().getPlayer(u) == null);              // safe on disconnect
        ACTIVE.keySet().removeIf(u -> server.getPlayerList().getPlayer(u) == null);
        if (focus != null && (server.overworld().getGameTime() > focusUntil || server.getPlayerList().getPlayer(focus) == null)) focus = null;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.isSpectator() || !p.isAlive()) continue;
            int z = zone(p);
            if (z == 0) continue;
            Pace pace = PACE.computeIfAbsent(p.getUUID(), k -> new Pace());
            RandomSource r = p.getRandom();
            if (pace.nextAt < 0) pace.nextAt = interval(z, r);
            pace.zoneTicks += 20;
            if (pace.zoneTicks < pace.nextAt) continue;
            pace.zoneTicks = 0;
            pace.nextAt = interval(z, r);
            happen(p, r, null, null);
        }
    }

    /** Something happens to this player now: a rare encounter if one's due (and the dice say so), else a small thing. Forced from /momo trigger. */
    public static String happen(ServerPlayer p, RandomSource r, Rare forceRare, Small forceSmall) {
        ServerLevel L = (ServerLevel) p.level();
        long now = L.getGameTime();
        BehavioralMemory mem = BehavioralMemory.get(L.getServer());
        MindConfig c = MindConfig.get();
        if (forceRare != null) return rare(p, forceRare, r) ? "rare " + forceRare : "couldn't: " + forceRare;
        if (forceSmall != null) return small(p, forceSmall, r) ? "small " + forceSmall : "couldn't: " + forceSmall;
        long lastRare = mem.lastTime(p.getUUID(), "rare");
        if (now - lastRare > c.rareEncounterGlobalCooldown && r.nextDouble() < c.rareEncounterChance) {
            List<Rare> open = new ArrayList<>();
            for (Rare k : Rare.values()) if (now - mem.lastTime(p.getUUID(), "rare:" + k) > c.rareEncounterEachCooldown) open.add(k);
            java.util.Collections.shuffle(open, new java.util.Random(r.nextLong()));
            for (Rare k : open) if (rare(p, k, r)) {
                mem.stamp(p.getUUID(), "rare", now);
                mem.stamp(p.getUUID(), "rare:" + k, now);
                return "rare " + k;
            }
        }
        // a small thing, by what fits here and what hasn't happened to them lately
        List<Small> open = new ArrayList<>();
        List<Double> w = new ArrayList<>();
        boolean others = !othersNear(p, 40).isEmpty();
        for (Small k : Small.values()) {
            double weight = switch (k) {
                case DOPPELGANGER, MISSING_PLAYER -> others ? c.multiplayerDeceptionFrequency * 1.2 : 0;
                case INTERFERENCE -> c.interferenceFrequency * (nearInstallation(p) || hasTapeThing(p) ? 1.5 : 0.4);
                case UNFINISHED -> mem.unfinished(p.getUUID()) != null ? 1.5 : 0;
                case FAMILIARITY, DOOR -> c.environmentFrequency;
                default -> c.hallucinationFrequency;
            };
            if (p.level().dimension() == BackroomsDims.FISHER_MILL && (k == Small.FALSE_SIGHTING || k == Small.SOUND)) weight *= 1.4;
            weight *= Math.pow(0.4, mem.recentCount(p.getUUID(), "small:" + k, 6));
            if (weight > 0) { open.add(k); w.add(weight); }
        }
        for (int tries = 0; tries < 4 && !open.isEmpty(); tries++) {
            double sum = 0;
            for (double x : w) sum += x;
            double x = r.nextDouble() * sum;
            int i = 0;
            for (; i < open.size() - 1; i++) { x -= w.get(i); if (x < 0) break; }
            Small k = open.get(i);
            if (small(p, k, r)) {
                mem.did(p.getUUID(), "small:" + k);
                return "small " + k;
            }
            open.remove(i);
            w.remove(i);
        }
        return "nothing fit";
    }

    static boolean hasTapeThing(ServerPlayer p) {
        for (var s : p.getInventory().getNonEquipmentItems())
            if (s.getItem() instanceof net.lal.backrooms.cassette.Walkman || s.is(net.lal.backrooms.rdd.Cameras.RADIO)) return true;
        return false;
    }

    static List<ServerPlayer> othersNear(ServerPlayer p, double within) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer o : ((ServerLevel) p.level()).players()) if (o != p && !o.isSpectator() && o.distanceTo(p) < within) out.add(o);
        return out;
    }

    // ---------------------------------------------------------------- the small things

    static boolean small(ServerPlayer p, Small k, RandomSource r) {
        ServerLevel L = (ServerLevel) p.level();
        switch (k) {
            case FALSE_SIGHTING -> {
                // a glimpse of her somewhere you've already been (behind you, round a corner you passed)
                List<ServerPlayer> group = othersNear(p, 24);
                if (!group.isEmpty() && r.nextFloat() < 0.6f) return split(p, group, r);
                BlockPos at = behind(L, p, 18, 34, r);
                if (at == null) return false;
                ghost(L, p, at, 80 + r.nextInt(80), 10, g -> g.shy = true);
                sound(p, Vec3.atCenterOf(at), "backrooms:entity.momo.footstep", 0.5f);
                log(p, "false_sighting " + at.toShortString());
                return true;
            }
            case SOUND -> {
                // a familiar sound from where nothing could make it
                String[] sounds = {"backrooms:entity.momo.footstep", "backrooms:block.backrooms.intercom.chime", "minecraft:block.wooden_door.open",
                        "minecraft:block.gravel.step", "backrooms:entity.momo.whisper", "minecraft:block.chest.close"};
                Vec3 at = p.position().add(p.getLookAngle().scale(-6 - r.nextInt(10))).add(0, r.nextBoolean() ? 4 : 0, 0);
                String s = sounds[r.nextInt(sounds.length)];
                sound(p, at, s, 0.7f);
                log(p, "sound " + s);
                return true;
            }
            case DOOR -> {
                BlockPos door = find(L, p.blockPosition(), 16, st -> st.hasProperty(BlockStateProperties.OPEN) && !st.getValue(BlockStateProperties.OPEN));
                if (door == null) return false;
                CompoundTag t = percept("door");
                t.putLong("pos", door.asLong());
                t.putInt("ticks", 40 + r.nextInt(60));
                send(p, t);
                log(p, "door " + door.toShortString());
                return true;
            }
            case FAMILIARITY -> { if (!familiarity(p, r, false)) return false; log(p, "familiarity"); return true; }
            case SILENCE -> {
                silence(p, 200 + r.nextInt(200), false);
                log(p, "silence");
                return true;
            }
            case DOPPELGANGER -> {
                List<ServerPlayer> others = othersNear(p, 120);
                others.removeIf(o -> o.distanceTo(p) < 25);                    // never one you could check on right away
                if (others.isEmpty()) others = othersNear(p, 400);
                others.removeIf(o -> o.distanceTo(p) < 25);
                if (others.isEmpty()) return false;
                ServerPlayer who = others.get(r.nextInt(others.size()));
                BlockPos end = LurkPointFinder.hallwayEnd(L, p, 20, 40, r);
                if (end == null) end = behind(L, p, 20, 36, r);
                if (end == null) return false;
                CompoundTag t = percept("doppel");
                t.putString("who", who.getUUID().toString());
                t.putLong("pos", end.asLong());
                t.putInt("ticks", 80 + r.nextInt(120));
                t.putBoolean("walk", r.nextBoolean());
                send(p, t);
                log(p, "doppelganger of " + who.getGameProfile().name());
                return true;
            }
            case MISSING_PLAYER -> {
                List<ServerPlayer> others = othersNear(p, 48);
                if (others.isEmpty()) return false;
                ServerPlayer who = others.get(r.nextInt(others.size()));
                CompoundTag t = percept("hide");
                t.putInt("entity", who.getId());
                t.putInt("ticks", 300 + r.nextInt(400));
                send(p, t);
                log(p, "missing_player " + who.getGameProfile().name());
                return true;
            }
            case INTERFERENCE -> {
                CompoundTag t = percept("static");
                t.putInt("ticks", 40 + r.nextInt(80));
                send(p, t);
                rddAnomaly(p, r.nextInt(4), 300 + r.nextInt(600));
                // a radio picks something up; a camera that can see them turns to follow
                net.lal.backrooms.rdd.Cameras.radio(p, r.nextInt(3) == 0 ? 2 : 0, null);
                if (r.nextBoolean()) net.lal.backrooms.rdd.Cameras.trackPlayer(p, 200 + r.nextInt(300));
                log(p, "interference");
                return true;
            }
            case UNFINISHED -> {
                // an encounter that was never really over: a sign of her, where it was, when you're near it again
                BehavioralMemory mem = BehavioralMemory.get(L.getServer());
                BehavioralMemory.Note n = mem.unfinished(p.getUUID());
                if (n == null || !n.dim().equals(L.dimension().identifier().toString())) return false;
                BlockPos at = n.blockPos();
                if (at.distSqr(p.blockPosition()) > 60 * 60) return false;
                if (PlayerObservation.inView(p, Vec3.atCenterOf(at).add(0, 1, 0), 64)) sound(p, Vec3.atCenterOf(at), "backrooms:entity.momo.whisper", 0.8f);
                else ghost(L, p, at, 200, 8, g -> g.shy = true);
                mem.closeUnfinished(p.getUUID());
                log(p, "unfinished " + at.toShortString());
                return true;
            }
            case IMPOSSIBLE -> {
                // where she couldn't be: across a gap, behind glass, somewhere sealed
                BlockPos at = impossibleSpot(L, p, r);
                if (at == null) return false;
                ghost(L, p, at, 120 + r.nextInt(120), 0, g -> { g.stays = true; g.shy = true; });
                log(p, "impossible_appearance " + at.toShortString());
                return true;
            }
        }
        return false;
    }

    /** A split encounter: each player in the group gets a different part of it. */
    static boolean split(ServerPlayer p, List<ServerPlayer> group, RandomSource r) {
        ServerLevel L = (ServerLevel) p.level();
        List<ServerPlayer> all = new ArrayList<>(group);
        all.add(p);
        java.util.Collections.shuffle(all, new java.util.Random(r.nextLong()));
        ServerPlayer seer = all.get(0), other = all.get(1);
        // the first sees her behind the second
        Vec3 behindOther = other.position().add(other.getLookAngle().multiply(1, 0, 1).normalize().scale(-4));
        BlockPos at = BlockPos.containing(behindOther);
        if (!L.getBlockState(at).isAir()) at = other.blockPosition().relative(Direction.getApproximateNearest(other.getLookAngle()).getOpposite(), 3);
        ghost(L, seer, at, 60 + r.nextInt(40), 3, g -> { g.shy = true; g.watching = other; });
        log(seer, "split_saw_behind " + other.getGameProfile().name());
        for (int i = 1; i < all.size(); i++) {
            ServerPlayer q = all.get(i);
            if (i == 1) { log(q, "split_nothing"); continue; }                 // the one she stood behind sees nothing
            if (i % 2 == 0) {
                sound(q, q.position().add(q.getLookAngle().scale(-14)), "backrooms:entity.momo.footstep", 0.6f);
                log(q, "split_footsteps");
            } else log(q, "split_empty_hall");
        }
        return true;
    }

    // ---------------------------------------------------------------- the ten rare encounters

    static boolean rare(ServerPlayer p, Rare k, RandomSource r) {
        ServerLevel L = (ServerLevel) p.level();
        MomoEntity active = activeFor(L, p);
        switch (k) {
            case STARE -> {
                BlockPos at = LurkPointFinder.hallwayEnd(L, p, 40, 64, r);
                if (at == null) at = far(L, p, 40, 64, r);
                if (at == null) return false;
                ghost(L, p, at, 1800 + r.nextInt(1200), 14, g -> {});             // a minute and a half or more, watching
                log(p, "THE_STARE");
                return true;
            }
            case DUPLICATE -> {
                BlockPos at = behind(L, p, 16, 30, r);
                if (at == null) return false;
                if (active == null) {
                    BlockPos other = LurkPointFinder.hallwayEnd(L, p, 18, 34, r);
                    if (other == null) return false;
                    ghost(L, p, other, 160, 10, g -> {});
                }
                ghost(L, p, at, 100, 8, g -> g.shy = true);
                log(p, "THE_DUPLICATE");
                return true;
            }
            case PASSENGER -> {
                // just at the edge of your view, behind and to the side: gone when you look
                Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
                Vec3 side = new Vec3(-look.z, 0, look.x).scale(r.nextBoolean() ? 1 : -1);
                BlockPos at = BlockPos.containing(p.position().add(side.scale(5)).add(look.scale(-2)));
                if (!L.getBlockState(at).isAir() || L.getBlockState(at.below()).isAir()) return false;
                ghost(L, p, at, 60, 0, g -> { g.stays = true; g.shy = true; });
                log(p, "THE_PASSENGER");
                return true;
            }
            case WITNESS -> {
                // she watches something else: another creature, or another person
                List<Entity> others = L.getEntities(p, new AABB(p.blockPosition()).inflate(32), e -> e instanceof LivingEntity && !(e instanceof MomoApparition) && !(e instanceof MomoEntity) && e.isAlive());
                if (others.isEmpty()) return false;
                Entity w = others.get(r.nextInt(others.size()));
                BlockPos at = LurkPointFinder.find(L, p, w.position(), 8, 16, LurkPointFinder.Visibility.PEEK, null, r);
                if (at == null) return false;
                ghost(L, p, at, 600, 10, g -> g.watching = w);
                log(p, "THE_WITNESS watching " + BuiltInRegistries.ENTITY_TYPE.getKey(w.getType()).getPath());
                return true;
            }
            case RETURN -> {
                BehavioralMemory mem = BehavioralMemory.get(L.getServer());
                List<BehavioralMemory.Note> notes = mem.notes(p.getUUID());
                for (int i = notes.size() - 1; i >= 0; i--) {
                    BehavioralMemory.Note n = notes.get(i);
                    if (!n.dim().equals(L.dimension().identifier().toString())) continue;
                    BlockPos at = n.blockPos();
                    double d = Math.sqrt(at.distSqr(p.blockPosition()));
                    if (d < 12 || d > 70) continue;
                    ghost(L, p, at, 400, 9, g -> {});
                    log(p, "THE_RETURN " + at.toShortString());
                    return true;
                }
                return false;
            }
            case INTERRUPTION -> {
                if (active == null || active.brainState() != MomoState.HUNTING) return false;
                Tactics.start(active, p, r.nextBoolean() ? Tactic.TURN_AROUND : Tactic.STAND_STILL);
                log(p, "THE_INTERRUPTION");
                return true;
            }
            case SIGNAL -> {
                rddAnomaly(p, 2, 1200);
                CompoundTag t = percept("static");
                t.putInt("ticks", 30);
                send(p, t);
                // the radio reads out numbers: where she was left unfinished, if anywhere; else where she is (or will be)
                BehavioralMemory.Note n = BehavioralMemory.get(L.getServer()).unfinished(p.getUUID());
                BlockPos where = n != null ? n.blockPos() : active != null ? active.blockPosition() : far(L, p, 30, 60, r);
                if (where != null) net.lal.backrooms.rdd.Cameras.radio(p, 1, where.getX() + " " + where.getZ());
                log(p, "THE_SIGNAL");
                return true;
            }
            case LOOP -> { if (!familiarity(p, r, true)) return false; log(p, "THE_LOOP"); return true; }
            case SILENCE -> {
                silence(p, 500 + r.nextInt(400), true);
                if (active != null) Tactics.start(active, p, Tactic.STAND_STILL);  // and she stands quite still
                log(p, "THE_SILENCE");
                return true;
            }
            case SURVEILLANCE -> {
                if (!net.lal.backrooms.rdd.Cameras.surveillance(p)) return false;
                log(p, "THE_SURVEILLANCE");
                return true;
            }
        }
        return false;
    }

    static MomoEntity activeFor(ServerLevel L, ServerPlayer p) {
        for (MomoEntity m : L.getEntities(MomoEntities.MOMO, e -> e.isAlive())) if (p.equals(m.targetPlayer())) return m;
        return null;
    }

    // ---------------------------------------------------------------- the pieces

    /** An image of her that only this player can see. */
    static MomoApparition ghost(ServerLevel L, ServerPlayer viewer, BlockPos at, int lifetime, double fade, java.util.function.Consumer<MomoApparition> how) {
        MomoApparition g = MomoEntities.MOMO_APPARITION.create(L, EntitySpawnReason.EVENT);
        if (g == null) return null;
        Vec3 pos = Vec3.atBottomCenterOf(at);
        float yaw = (float) (Math.toDegrees(Math.atan2(viewer.getZ() - pos.z, viewer.getX() - pos.x)) - 90);
        g.snapTo(pos.x, pos.y, pos.z, yaw, 0);
        g.bind(viewer, lifetime, fade);
        g.syncState(MomoState.OBSERVING);
        how.accept(g);
        L.addFreshEntity(g);
        return g;
    }

    static CompoundTag percept(String type) {
        CompoundTag t = new CompoundTag();
        t.putString("type", type);
        return t;
    }

    static void send(ServerPlayer p, CompoundTag t) {
        ServerPlayNetworking.send(p, new Perception.Payload(t));
    }

    static void sound(ServerPlayer p, Vec3 at, String id, float vol) {
        CompoundTag t = percept("sound");
        t.putDouble("x", at.x);
        t.putDouble("y", at.y);
        t.putDouble("z", at.z);
        t.putString("sound", id);
        t.putFloat("volume", vol);
        send(p, t);
    }

    /**
     * What weed does to a mind that has had too much of it [ANSWER 13 Dec: "Momo-related paranoia must be EXTREMELY RARE"]. Mostly it has
     * nothing to do with her: a sound from too far off to name, a door that isn't open, a stretch of wall that isn't quite the pattern,
     * a breath of silence. Only "momo" is hers, and then it is only a sound, never her (no apparition, no spawn, nothing that follows).
     * Returns whether something happened. Not part of her mind: it leaves her memory, her pace and her spawn rate alone.
     */
    public static boolean weed(ServerPlayer p, RandomSource r, String kind) {
        ServerLevel L = (ServerLevel) p.level();
        switch (kind) {
            case "sound" -> {
                String[] sounds = {"minecraft:block.chest.close", "minecraft:block.iron_door.close", "minecraft:block.gravel.step", "minecraft:block.wooden_door.open",
                        "minecraft:block.metal.hit", "minecraft:block.chain.step", "minecraft:block.wool.step", "minecraft:block.glass.break"};
                Vec3 at = p.position().add(Vec3.directionFromRotation(0, r.nextFloat() * 360).scale(14 + r.nextInt(14))).add(0, r.nextInt(3) - 1, 0);
                sound(p, at, sounds[r.nextInt(sounds.length)], 0.2f + r.nextFloat() * 0.25f);
                return true;
            }
            case "door" -> { return small(p, Small.DOOR, r); }
            case "shift" -> { return familiarity(p, r, false); }
            case "silence" -> {
                silence(p, 30 + r.nextInt(50), false);
                return true;
            }
            case "momo" -> {
                // a sound that could be hers; it proves nothing, and nothing follows it
                Vec3 at = p.position().add(Vec3.directionFromRotation(0, r.nextFloat() * 360).scale(16 + r.nextInt(14)));
                sound(p, at, r.nextBoolean() ? "backrooms:entity.momo.footstep" : "backrooms:entity.momo.whisper", 0.18f + r.nextFloat() * 0.14f);
                return true;
            }
            default -> { return false; }
        }
    }

    /** A sound only this player hears, at a place (public for the weed's echoes). */
    public static void phantom(ServerPlayer p, Vec3 at, String id, float vol) {
        sound(p, at, id, vol);
    }

    static void silence(ServerPlayer p, int ticks, boolean deep) {
        CompoundTag t = percept("silence");
        t.putInt("ticks", ticks);
        t.putBoolean("deep", deep);                                         // the frozen moment: particles still, everything still
        send(p, t);
    }

    /**
     * The place isn't quite as you left it: a chair moved, a patch of wallpaper not the pattern it was, a light out (the loop: the
     * stretch of hall ahead made to look like the stretch behind you). Only ever a swap that changes nothing you could bump into, far
     * enough off that you can't touch it before it's gone (it goes back as you come near, or after a while).
     */
    static boolean familiarity(ServerPlayer p, RandomSource r, boolean loop) {
        ServerLevel L = (ServerLevel) p.level();
        Vec3 look = p.getLookAngle().multiply(1, 0, 1).normalize();
        BlockPos ahead = BlockPos.containing(p.position().add(look.scale(12 + r.nextInt(8))));
        BlockPos behind = BlockPos.containing(p.position().add(look.scale(-(12 + r.nextInt(8)))));
        ListTag swaps = new ListTag();
        for (BlockPos q : BlockPos.betweenClosed(ahead.offset(-4, -1, -4), ahead.offset(4, 3, 4))) {
            if (swaps.size() >= (loop ? 160 : 24)) break;
            BlockState s = L.getBlockState(q);
            BlockState to = null;
            if (loop) {
                // the matching block behind you (mirrored through you), where both are solid walls or both open
                BlockPos m = behind.offset(q.getX() - ahead.getX(), q.getY() - ahead.getY(), q.getZ() - ahead.getZ());
                BlockState ms = L.getBlockState(m);
                boolean solidA = !s.getCollisionShape(L, q).isEmpty(), solidB = !ms.getCollisionShape(L, m).isEmpty();
                if (solidA && solidB && s != ms && !s.hasBlockEntity() && !ms.hasBlockEntity() && ms.isSolidRender()) to = ms;
            } else {
                int wi = BackroomsMod.WALLPAPERS.indexOf(s.getBlock());
                if (wi >= 0 && r.nextInt(3) == 0) to = BackroomsMod.WALLPAPERS.get((wi + 1 + r.nextInt(BackroomsMod.WALLPAPERS.size() - 1)) % BackroomsMod.WALLPAPERS.size()).defaultBlockState();
                else if (s.is(BackroomsMod.LEVEL0_LIGHT) && r.nextInt(2) == 0) to = BackroomsMod.LEVEL0_CEILING_TILE.defaultBlockState();
            }
            if (to == null) continue;
            CompoundTag e = new CompoundTag();
            e.putLong("pos", q.asLong());
            e.putInt("state", Block.getId(to));
            swaps.add(e);
        }
        if (swaps.isEmpty()) return false;
        CompoundTag t = percept("shift");
        t.put("swaps", swaps);
        t.putInt("ticks", loop ? 400 : 1200);
        send(p, t);
        return true;
    }

    /** A spot behind the player (out of their view), some way off, that she could stand on. */
    static BlockPos behind(ServerLevel L, ServerPlayer p, double min, double max, RandomSource r) {
        for (int i = 0; i < 40; i++) {
            BlockPos c = LurkPointFinder.find(L, p, p.position(), min, max, LurkPointFinder.Visibility.ANY, null, r);
            if (c == null) continue;
            Vec3 to = Vec3.atCenterOf(c).subtract(p.position());
            if (to.normalize().dot(p.getLookAngle()) < -0.2) return c;
        }
        return null;
    }

    static BlockPos far(ServerLevel L, ServerPlayer p, double min, double max, RandomSource r) {
        return LurkPointFinder.find(L, p, p.position(), min, max, LurkPointFinder.Visibility.PEEK, null, r);
    }

    /** Behind glass, or across a pit, or in a sealed room: where she couldn't have got to. */
    static BlockPos impossibleSpot(ServerLevel L, ServerPlayer p, RandomSource r) {
        BlockPos b = p.blockPosition();
        for (BlockPos q : BlockPos.betweenClosed(b.offset(-14, -2, -14), b.offset(14, 3, 14))) {
            BlockState s = L.getBlockState(q);
            if (!(s.getBlock() instanceof net.minecraft.world.level.block.TransparentBlock) && !(s.getBlock() instanceof net.minecraft.world.level.block.IronBarsBlock)) continue;
            Vec3 toGlass = Vec3.atCenterOf(q).subtract(p.position()).normalize();
            BlockPos beyond = BlockPos.containing(Vec3.atCenterOf(q).add(toGlass.scale(2.5)));
            if (L.getBlockState(beyond).isAir() && L.getBlockState(beyond.above()).isAir() && !L.getBlockState(beyond.below()).isAir()) return beyond;
        }
        return far(L, p, 30, 50, r);
    }

    static BlockPos find(ServerLevel L, BlockPos c, int r, java.util.function.Predicate<BlockState> what) {
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-r, -3, -r), c.offset(r, 3, r))) if (what.test(L.getBlockState(q))) return q.immutable();
        return null;
    }

    // ---------------------------------------------------------------- the research computer, seen by one player

    /** Anomalies on a player's view of a research computer, until when: kind 0 interference, 1 false coordinates, 2 unknown presence, 3 system event. */
    static final Map<UUID, long[]> RDD = new HashMap<>();

    public static void rddAnomaly(ServerPlayer p, int kind, int ticks) {
        RDD.put(p.getUUID(), new long[]{kind, p.level().getGameTime() + ticks});
    }

    /** Adds what this player's screen shows that isn't so (if anything). */
    public static void decorateSnapshot(ServerPlayer p, CompoundTag t) {
        long[] a = RDD.get(p.getUUID());
        if (a == null || p.level().getGameTime() > a[1]) return;
        RandomSource r = p.getRandom();
        t.putInt("anomaly", (int) a[0]);
        switch ((int) a[0]) {
            case 1 -> t.putString("dest", String.format("%s (%d, %d)", r.nextBoolean() ? "Level 0" : "???", r.nextInt(20000) - 10000, r.nextInt(20000) - 10000));
            case 2 -> {
                t.putString("presence", String.format("UNIDENTIFIED PRESENCE  %d, %d, %d", p.getBlockX() + r.nextInt(5) - 2, p.getBlockY(), p.getBlockZ() + r.nextInt(5) - 2));
                ListTag log = t.getListOrEmpty("log").copy();
                log.addFirst(net.minecraft.nbt.StringTag.valueOf("??: proximity sensor 3 tripped: no personnel logged in area"));
                t.put("log", log);
            }
            case 3 -> {
                ListTag log = t.getListOrEmpty("log").copy();
                String[] ev = {"SYS: user session opened (operator: <blank>)", "SYS: tape drive read 0 bytes from empty drive", "SYS: clock skew -00:13:00 corrected",
                        "SYS: camera 2 feed resumed after 0 s outage", "SYS: diagnostic requested by local terminal"};
                log.addFirst(net.minecraft.nbt.StringTag.valueOf(ev[r.nextInt(ev.length)]));
                t.put("log", log);
            }
            default -> {}
        }
    }

    // ---------------------------------------------------------------- hooks from her encounters

    /** An encounter began: she's fixed on this player for a while (selective attention). */
    public static void noteEncounterStart(ServerPlayer p) {
        focus = p.getUUID();
        focusUntil = p.level().getGameTime() + 36000;
    }

    /** An encounter ended: remembered, and some endings are left unfinished (to be picked up, much later). */
    public static void noteEncounterEnd(MomoEntity m, ServerPlayer p, String outcome) {
        boolean unfinished = (outcome.startsWith("walked_off") || outcome.startsWith("held") || outcome.startsWith("turned_away")
                || outcome.startsWith("hunt_turned") || outcome.startsWith("hunt_stood") || outcome.equals("hunt_interrupted")) && m.getRandom().nextFloat() < 0.6f;
        BehavioralMemory.get(p.level().getServer()).noteEncounter(p.getUUID(), m.level().dimension().identifier().toString(), m.blockPosition(),
                m.level().getGameTime(), outcome, unfinished);
    }

    /**
     * Selective attention, for the spawner: how likely she is to come for this player now. She leaves groups alone (mostly), and
     * while she's fixed on someone, others matter less to her.
     */
    public static double attention(ServerLevel L, ServerPlayer p) {
        double f = 1;
        int near = othersNear(p, 24).size();
        if (near >= 2) f *= 0.3;
        else if (near == 1) f *= 0.7;
        if (focus != null && !focus.equals(p.getUUID())) f *= 0.5;
        if (focus != null && focus.equals(p.getUUID())) f *= 1.3;
        return f;
    }

    public static void init() {
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(Director::tick);
    }

    public static void clear() {
        PACE.clear();
        ACTIVE.clear();
        EVENTS.clear();
        RDD.clear();
        focus = null;
    }
}
