package net.lal.backrooms.pipes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import com.mojang.serialization.Codec;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.pipes.Maze.Kind;
import net.lal.backrooms.pipes.Maze.Plan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Heat, steam, hot pipes, bursts, and the lamps. There's always a warning, and never a message. */
public final class Dangers {
    private Dangers() {}

    // ------------------------------------------------------------------ what a stretch has: worked out once, from its plan

    /** The lamps, the leaking joints and the valves of one stretch at one depth, wherever its builder puts them. */
    public record Things(List<BlockPos> lamps, List<BlockPos> leaks, List<BlockPos> valves, List<BlockPos> fuses) {}

    private record Key(int i, int j, int d) {}

    private static final Map<Key, Things> THINGS = new ConcurrentHashMap<>();

    public static Things things(Plan p) {
        if (THINGS.size() > 400) THINGS.clear();
        return THINGS.computeIfAbsent(new Key(p.i, p.j, p.d), k -> {
            Things t = new Things(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
            int f = Maze.floorY(p.d);
            for (int x = p.i * Maze.S; x < p.i * Maze.S + Maze.S; x++) for (int z = p.j * Maze.S; z < p.j * Maze.S + Maze.S; z++) {
                if (p.at(x, z) == 0) continue;
                for (int ly = 0; ly < 7; ly++) {
                    BlockState s = PipeDreams.at(p, x, f + ly, z);
                    if (isLamp(s)) { if (s.getValue(PipeBlocks.LIT)) t.lamps.add(new BlockPos(x, f + ly, z)); }
                    else if (s.is(PipeBlocks.LEAK)) t.leaks.add(new BlockPos(x, f + ly, z));
                    else if (s.is(PipeBlocks.VALVE)) t.valves.add(new BlockPos(x, f + ly, z));
                    else if (s.is(PipeBlocks.FUSE_BOX)) t.fuses.add(new BlockPos(x, f + ly, z));
                }
            }
            return t;
        });
    }

    public static boolean isLamp(BlockState s) { return s.is(PipeBlocks.STRIP) || s.is(PipeBlocks.BULB) || s.is(PipeBlocks.WORK_LIGHT); }

    /** The stretches within a distance of a place, at its depth. */
    private static List<Plan> about(ServerLevel L, Vec3 at, int r) {
        int d = Maze.depthAt((int) Math.floor(at.y));
        List<Plan> o = new ArrayList<>();
        for (int i = Math.floorDiv((int) at.x - r, Maze.S); i <= Math.floorDiv((int) at.x + r, Maze.S); i++) for (int j = Math.floorDiv((int) at.z - r, Maze.S); j <= Math.floorDiv((int) at.z + r, Maze.S); j++) o.add(Maze.of(L.getSeed(), i, j, d));
        return o;
    }

    static Kind kindAt(ServerLevel L, BlockPos at) {
        Plan p = Maze.at(L.getSeed(), at.getX(), at.getZ(), Maze.depthAt(at.getY()));
        int c = p.at(at.getX(), at.getZ());
        if (c == 0) c = p.wall(at.getX(), at.getZ());
        return c == 0 ? null : p.kindOf(c);
    }

    // ------------------------------------------------------------------ heat

    /** How hot it is: 25 degrees in the dark passages, up to 43 deep down or near a boiler. No hard line between two kinds of tunnel. */
    public static float temperature(ServerLevel L, BlockPos at) {
        float sum = 0;
        int n = 0;
        for (int a = -8; a <= 8; a += 8) for (int b = -8; b <= 8; b += 8) {
            Kind k = kindAt(L, at.offset(a, 0, b));
            if (k == null && (a != 0 || b != 0)) continue;
            int w = a == 0 && b == 0 ? 4 : 1;
            sum += w * (k == null ? 27 : switch (k) { case DARK -> 25; case SQUEEZE -> 28.5f; case STEAM -> 32.5f; case WARM -> 34; case DIG -> 23; case GARAGE -> 21; });
            n += w;
        }
        float t = sum / n + 1.5f * Maze.depthAt(at.getY());
        t += 8 * Rooms.near(L, at, Rooms.What.BOILER) - 7 * Rooms.near(L, at, Rooms.What.MILL);
        if (full(L, Vec3.atCenterOf(at)) > 0) t += 5;
        return Math.clamp(t, 18, 43);
    }

    /** How much faster you get thirsty: as usual up to 25 degrees, two and a half times as fast at 43. */
    public static float thirst(ServerPlayer p) {
        return !PipeDreams.in(p.level()) ? 1 : 1 + 1.5f * Math.clamp((temperature((ServerLevel) p.level(), p.blockPosition()) - 25) / 18, 0, 1);
    }

    // ------------------------------------------------------------------ steam

    /** A leaking joint: quiet, then it rattles and drips (that's the warning), then it blows across the tunnel. */
    static final int RATTLE = 32, BLOW = 36;

    /** Where a joint is in its round: below 0 it's quiet, up to RATTLE it rattles, up to RATTLE + BLOW it blows. */
    static int phase(BlockPos leak, long now) {
        int round = 130 + Maze.dice(110, leak.asLong(), 84);
        return (int) Math.floorMod(now + Maze.dice(round, leak.asLong(), 85), (long) round) - (round - RATTLE - BLOW);
    }

    private static void leaks(ServerLevel L, ServerPlayer p, long now, Set<BlockPos> done) {
        for (Plan plan : about(L, p.position(), 18)) for (BlockPos q : things(plan).leaks) {
            if (q.distSqr(p.blockPosition()) > 18 * 18 || !done.add(q)) continue;
            int t = phase(q, now);
            if (t < 0 || !L.isLoaded(q)) continue;
            BlockState s = L.getBlockState(q);
            if (!s.is(PipeBlocks.LEAK) || !s.getValue(PipeBlocks.OPEN)) continue;
            Direction out = s.getValue(PipeBlocks.FACING);                                                   // (drawn on a wall to the south, looking north)
            Vec3 c = Vec3.atCenterOf(q).add(out.getStepX() * -.2, 0, out.getStepZ() * -.2);
            if (t == 0) sound(L, c, PipeSounds.RATTLE, .8f);
            if (t < RATTLE) {
                if (t % 4 == 0) L.sendParticles(ParticleTypes.DRIPPING_WATER, c.x, c.y - .2, c.z, 1, .15, .02, .15, 0);
                if (t % 7 == 0) L.sendParticles(ParticleTypes.CLOUD, c.x, c.y, c.z, 1, .05, .05, .05, .01);
                continue;
            }
            if (t == RATTLE) sound(L, c, PipeSounds.JET, 1.1f);
            for (int k = 0; k < 4; k++) {
                double f = k * .9 + L.getRandom().nextDouble() * .9;
                L.sendParticles(ParticleTypes.CLOUD, c.x + out.getStepX() * f, c.y - .16 * f, c.z + out.getStepZ() * f, 1, .08 + .07 * f, .06 + .07 * f, .08 + .07 * f, .02);
            }
            if (t % 10 == 0) for (Player w : L.getEntitiesOfClass(Player.class, jet(q, out))) w.hurtServer(L, L.damageSources().hotFloor(), 1);
        }
    }

    /** Where a jet reaches. */
    static AABB jet(BlockPos q, Direction out) { return new AABB(q).inflate(-.25).expandTowards(out.getStepX() * 3.4, -.7, out.getStepZ() * 3.4); }                           // (at head height; crouch, and it goes over you)

    // ------------------------------------------------------------------ hot pipes

    private static final Map<UUID, Integer> PRESSED = new HashMap<>();

    /** Whether a bare pipe is one of the hot ones: about one line of them in four, a whole tunnel at a time. */
    public static boolean hot(ServerLevel L, BlockPos q, BlockState s) {
        if (!s.is(PipeBlocks.UPRIGHT) && !s.is(PipeBlocks.WALL_PIPES)) return false;                         // (the wrapped ones never are)
        Plan p = Maze.at(L.getSeed(), q.getX(), q.getZ(), Maze.depthAt(q.getY()));
        int c = p.at(q.getX(), q.getZ());
        return c > 0 && Maze.unit(L.getSeed(), p.seg(c).id(), 86) < PipeConfig.get().hotPipes;
    }

    /** Against one for a moment it hisses; stay there, and it burns a little. */
    private static void press(ServerLevel L, ServerPlayer p) {
        AABB b = p.getBoundingBox().inflate(.04, -.05, .04);
        boolean at = false;
        for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(b.minX, b.minY, b.minZ), BlockPos.containing(b.maxX, b.maxY, b.maxZ))) {
            BlockState s = L.getBlockState(q);
            if (at || !hot(L, q, s)) continue;
            for (AABB x : s.getCollisionShape(L, q).toAabbs()) if (x.move(q).intersects(b)) at = true;
        }
        int n = at ? PRESSED.merge(p.getUUID(), 1, Integer::sum) : 0;
        if (!at) { PRESSED.remove(p.getUUID()); return; }
        if (n == 1) { sound(L, p.position().add(0, .8, 0), PipeSounds.SINGE, .5f); L.sendParticles(ParticleTypes.SMOKE, p.getX(), p.getY() + .9, p.getZ(), 2, .2, .2, .2, 0); }
        if (n % 6 == 0) { p.hurtServer(L, L.damageSources().hotFloor(), 1); sound(L, p.position().add(0, .8, 0), PipeSounds.SINGE, .8f); }
    }

    // ------------------------------------------------------------------ a pipe that bursts

    private static final class Burst { Vec3 at; Direction out; boolean alongX; long from; int line; double lo, hi; }

    private static final List<Burst> BURSTS = new ArrayList<>();
    static final int SHAKE = 100, FULL = 1200;
    /** Test hooks. */
    public static int bursts, cuts;

    /** How full of steam a place is, from 0 to 1. */
    static float full(ServerLevel L, Vec3 at) {
        float most = 0;
        for (Burst b : BURSTS) {
            long t = L.getGameTime() - b.from - SHAKE;
            double along = b.alongX ? at.x : at.z, across = b.alongX ? at.z : at.x;
            if (t < 0 || Math.abs(at.y - b.at.y) > 5 || Math.abs(across - b.line - .5) > 3.5) continue;
            double away = Math.max(0, Math.max(b.lo - along, along - b.hi));
            most = (float) Math.max(most, Math.clamp(t / 60., 0, 1) * Math.clamp((FULL - t) / 300., 0, 1) * Math.clamp(1 - away / 6, 0, 1));
        }
        return most;
    }

    /** Starts one at a leaking joint near a player (not right beside them). It shakes for five seconds first. */
    public static boolean burst(ServerLevel L, ServerPlayer p) {
        for (Plan plan : about(L, p.position(), 24)) for (BlockPos q : things(plan).leaks) {
            double d = Math.sqrt(q.distSqr(p.blockPosition()));
            BlockState s = L.getBlockState(q);
            if (d < 7 || d > 24 || !s.is(PipeBlocks.LEAK)) continue;
            int c = plan.at(q.getX(), q.getZ());
            if (c <= 0) continue;
            Maze.Seg g = plan.seg(c);
            Burst b = new Burst();
            b.at = Vec3.atCenterOf(q); b.out = s.getValue(PipeBlocks.FACING); b.alongX = g.alongX(); b.from = L.getGameTime(); b.line = g.line(); b.lo = g.from(); b.hi = g.to() + 1;
            BURSTS.add(b);
            bursts++;
            return true;
        }
        return false;
    }

    private static void burst(ServerLevel L, long now) {
        BURSTS.removeIf(b -> now - b.from > SHAKE + FULL || now < b.from);
        for (Burst b : BURSTS) {
            long t = now - b.from;
            RandomSource r = L.getRandom();
            if (t < SHAKE) {
                if (t % 20 == 0) sound(L, b.at, PipeSounds.RATTLE, .8f + t / 100f);
                if (t % 3 == 0) L.sendParticles(ParticleTypes.CLOUD, b.at.x, b.at.y, b.at.z, 1, .1, .1, .1, .02 + t * .0006);
                continue;
            }
            if (t == SHAKE) {
                sound(L, b.at, PipeSounds.BURST, 4);
                L.sendParticles(ParticleTypes.LARGE_SMOKE, b.at.x, b.at.y, b.at.z, 20, .4, .4, .4, .08);
            }
            if (t % 60 == 0 && t < SHAKE + FULL - 200) sound(L, b.at, PipeSounds.JET, 1.4f);
            float thin = Math.clamp((SHAKE + FULL - t) / 300f, 0, 1);
            if (r.nextFloat() < thin) for (int k = 0; k < 6; k++) {
                double a = b.lo + r.nextDouble() * (b.hi - b.lo), c = b.line + .5 + (r.nextDouble() - .5) * 3.4;
                L.sendParticles(ParticleTypes.CLOUD, b.alongX ? a : c, b.at.y - 2 + r.nextDouble() * 3, b.alongX ? c : a, 1, .3, .3, .3, .015);
            }
            if (t % 20 == 0 && thin > .5) for (Player w : L.getEntitiesOfClass(Player.class, jet(b.at == null ? BlockPos.ZERO : BlockPos.containing(b.at), b.out).inflate(.8))) w.hurtServer(L, L.damageSources().hotFloor(), 2);
        }
    }

    // ------------------------------------------------------------------ the lamps

    /** A lamp that is going out or coming on, and when. */
    private record Turn(BlockPos at, long when, boolean on) {}

    private static final List<Turn> TURNS = new ArrayList<>();

    /** Which stretches have no power, and until when. Kept with the world, so that no lamp stays out for good. */
    public static class Data extends SavedData {
        private static final Codec<Data> CODEC = Codec.STRING.listOf().xmap(Data::new, d -> d.cuts.entrySet().stream().map(e -> e.getKey().i + "|" + e.getKey().j + "|" + e.getKey().d + "|" + e.getValue()).toList());
        public static final SavedDataType<Data> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "pipe_dreams"), Data::new, CODEC, null);
        private final Map<Key, Long> cuts = new HashMap<>();

        public Data() {}

        private Data(List<String> e) { for (String s : e) { String[] v = s.split("\\|"); cuts.put(new Key(Integer.parseInt(v[0]), Integer.parseInt(v[1]), Integer.parseInt(v[2])), Long.parseLong(v[3])); } }

        static Data get(ServerLevel L) { return L.getDataStorage().computeIfAbsent(TYPE); }
    }

    /** Whether the power's out in the stretch a place is in. */
    public static boolean out(ServerLevel L, BlockPos at) { return Data.get(L).cuts.containsKey(new Key(Math.floorDiv(at.getX(), Maze.S), Math.floorDiv(at.getZ(), Maze.S), Maze.depthAt(at.getY()))); }

    /** The power goes in the stretches round a player: lamp by lamp, away from them or towards them. */
    public static void cut(ServerLevel L, ServerPlayer p, int ticks) {
        RandomSource r = L.getRandom();
        boolean towards = r.nextInt(3) == 0;
        long now = L.getGameTime();
        List<BlockPos> lamps = new ArrayList<>();
        Data data = Data.get(L);
        for (Plan plan : about(L, p.position(), 40)) {
            lamps.addAll(things(plan).lamps);
            data.cuts.put(new Key(plan.i, plan.j, plan.d), now + ticks);
        }
        data.setDirty();
        lamps.sort(java.util.Comparator.comparingDouble(q -> q.distSqr(p.blockPosition()) * (towards ? -1 : 1)));
        sound(L, p.position().add(0, 2, 0), PipeSounds.POWER, 1);
        int k = 0;
        for (BlockPos q : lamps) TURNS.add(new Turn(q, now + 30 + 2L * k++, false));
        cuts++;
    }

    /** The power is back: at a fuse box, or by itself. */
    public static void back(ServerLevel L, int i, int j, int d) {
        Data data = Data.get(L);
        if (data.cuts.remove(new Key(i, j, d)) == null) return;
        data.setDirty();
        long now = L.getGameTime();
        List<BlockPos> lamps = things(Maze.of(L.getSeed(), i, j, d)).lamps;
        TURNS.removeIf(t -> !t.on && Math.floorDiv(t.at.getX(), Maze.S) == i && Math.floorDiv(t.at.getZ(), Maze.S) == j && Maze.depthAt(t.at.getY()) == d);
        for (BlockPos q : lamps) TURNS.add(new Turn(q, now + L.getRandom().nextInt(30), true));
    }

    static void light(ServerLevel L, BlockPos q, boolean on, boolean loud) {
        BlockState s = L.getBlockState(q);
        if (!isLamp(s) || s.getValue(PipeBlocks.LIT) == on) return;
        L.setBlock(q, s.setValue(PipeBlocks.LIT, on), Block.UPDATE_CLIENTS);
        if (loud) sound(L, Vec3.atCenterOf(q), on ? PipeSounds.LAMP_ON : PipeSounds.LAMP_OUT, .7f);
    }

    private static void lamps(ServerLevel L, long now) {
        if (!TURNS.isEmpty()) {
            List<Turn> later = new ArrayList<>();
            for (Turn t : TURNS) {
                if (t.when > now) later.add(t);
                else if (L.isLoaded(t.at)) light(L, t.at, t.on, L.getNearestPlayer(t.at.getX(), t.at.getY(), t.at.getZ(), 24, false) != null);
                else if (t.on && now - t.when < 100_000) later.add(t);                                       // (nobody's near: when somebody is)
            }
            TURNS.clear();
            TURNS.addAll(later);
        }
        if (now % 20 != 0) return;
        for (Map.Entry<Key, Long> e : List.copyOf(Data.get(L).cuts.entrySet())) if (e.getValue() <= now) back(L, e.getKey().i, e.getKey().j, e.getKey().d);
    }

    /** One lamp near a player flickers: off for a moment, and on again. */
    private static void flicker(ServerLevel L, ServerPlayer p, long now) {
        if (net.lal.backrooms.panel.PanelConfig.steady()) return;
        RandomSource r = L.getRandom();
        List<BlockPos> near = new ArrayList<>();
        for (Plan plan : about(L, p.position(), 20)) if (!out(L, new BlockPos(plan.i * Maze.S, Maze.floorY(plan.d), plan.j * Maze.S))) for (BlockPos q : things(plan).lamps) if (q.distSqr(p.blockPosition()) < 400) near.add(q);
        if (near.isEmpty()) return;
        BlockPos q = near.get(r.nextInt(near.size()));
        if (!L.isLoaded(q) || !isLamp(L.getBlockState(q)) || !L.getBlockState(q).getValue(PipeBlocks.LIT)) return;
        for (int k = 0, t = 0; k <= r.nextInt(3); k++) { TURNS.add(new Turn(q, now + t, false)); t += 2 + r.nextInt(5); TURNS.add(new Turn(q, now + t, true)); t += 2 + r.nextInt(7); }
    }

    // ------------------------------------------------------------------ all of it

    /** Test hook: nothing happens by itself. */
    public static volatile boolean still;

    static void tick(ServerLevel L) {
        long now = L.getGameTime();
        lamps(L, now);
        burst(L, now);
        if (L.players().isEmpty()) return;
        PipeConfig c = PipeConfig.get();
        RandomSource r = L.getRandom();
        Set<BlockPos> done = new HashSet<>();
        for (ServerPlayer p : List.copyOf(L.players())) {
            if (p.isSpectator() || !p.isAlive()) continue;
            if (c.steam) leaks(L, p, now, done);
            if (now % 5 == 0 && !p.isCreative()) press(L, p);
            if (still) continue;
            int off = p.getId() * 7;
            if ((now + off) % 100 == 0 && r.nextInt(3) == 0) flicker(L, p, now);
            if ((now + off) % 1200 == 0) {
                if (c.burstMinutes > 0 && r.nextDouble() * c.burstMinutes < 1) burst(L, p);
                if (c.powerCutMinutes > 0 && r.nextDouble() * c.powerCutMinutes < 1 && !out(L, p.blockPosition())) cut(L, p, 1200 + r.nextInt(1600));
            }
        }
    }

    static void sound(ServerLevel L, Vec3 at, SoundEvent s, float volume) { L.playSound(null, at.x, at.y, at.z, s, SoundSource.BLOCKS, volume, .95f + L.getRandom().nextFloat() * .1f); }

    static void clear() { THINGS.clear(); TURNS.clear(); BURSTS.clear(); PRESSED.clear(); }
}
