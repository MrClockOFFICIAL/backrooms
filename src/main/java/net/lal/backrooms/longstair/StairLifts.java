package net.lal.backrooms.longstair;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.Ahead;
import net.lal.backrooms.offices.OfficeSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The lifts: concrete boxes standing alone in the Starting Room, and one on a landing here and there. The doors shut on whoever is in one, the number over them runs, the light
 * goes out for a moment, and they open on another landing, thousands or quintillions of steps away. (The box you get out of is another one: you're put in it in the dark,
 * standing as you stood.) One in five is dead: its doors stand open on the shaft.
 */
public final class StairLifts {
    private StairLifts() {}

    /** A lift: the block its doors' middle stands in, which way in is, and whether it's dead. {@code o} counts from the doors inwards, {@code a} sideways. */
    public record Cab(BlockPos front, Direction in, boolean dead) {
        public BlockPos at(int o, int u, int a) {
            Direction s = in.getClockWise();
            return front.offset(in.getStepX() * o + s.getStepX() * a, u, in.getStepZ() * o + s.getStepZ() * a);
        }

        public Vec3 middle() { return Vec3.atBottomCenterOf(at(2, 0, 0)); }

        /** Whoever is inside, clear of the doors. */
        AABB inside() { return new AABB(at(1, 0, -1)).minmax(new AABB(at(3, 2, 1))); }

        AABB doorway() { return new AABB(at(0, 0, -1)).minmax(new AABB(at(0, 1, 1))).inflate(.05, 0, .05); }
    }

    private static final int CLOSED = 0, OPEN = 1, GOING = 2, DARK = 3;
    /** Ticks: how long the doors stand open for nobody, how long after somebody steps in they shut, and how long the light is out. */
    private static final int STAND = 160, SHUT = 50, OUT = 36;

    private static final class Lift {
        final Cab cab;
        int state = CLOSED, wait;
        /** Somebody has just come in it: it doesn't take them away again until they press something. */
        boolean arrived;
        long start;
        int ticks;
        Num from, to;
        Cab room;
        final List<UUID> riders = new ArrayList<>();

        Lift(Cab c) { cab = c; }
    }

    private static final Map<BlockPos, Lift> LIFTS = new HashMap<>();
    /** Test hooks: rides finished; the next one's length in steps (0: by chance); and the longest a ride may be, in ticks (0: as it is). */
    public static int rides;
    public static long nextJump;
    public static int quick;

    static void init() { ServerTickEvents.END_SERVER_TICK.register(StairLifts::tick); }

    static void clear() { LIFTS.clear(); LATER.clear(); }

    // ------------------------------------------------------------------ what one is made of

    /** A block of one: air for the space inside (a dead one has no floor), null where it isn't. */
    static BlockState piece(int o, int u, int a, Direction in, boolean dead) {
        Direction out = in.getOpposite();
        if (o == -1) return a == 2 && u == 1 ? StairBlocks.LIFT_CALL.defaultBlockState().setValue(StairBlocks.Turned.FACING, out).setValue(StairBlocks.Plate.LIT, !dead) : null;
        if (o < -1 || o > 4 || a < -2 || a > 2 || u > 4) return null;
        boolean inside = o >= 1 && o <= 3 && a >= -1 && a <= 1;
        if (u < -1) return dead && inside && u >= -3 ? Blocks.AIR.defaultBlockState() : null;
        if (u == -1) return !inside ? o == 0 && a > -2 && a < 2 ? StairBlocks.LIFT_FLOOR.defaultBlockState() : StairBlocks.PILLAR.defaultBlockState() : dead ? Blocks.AIR.defaultBlockState() : StairBlocks.LIFT_FLOOR.defaultBlockState();
        if (u == 4) return StairBlocks.PILLAR.defaultBlockState();
        if (inside) {
            if (u == 3) return o == 2 && a == 0 ? StairBlocks.LIFT_LAMP.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT, !dead) : StairBlocks.PILLAR.defaultBlockState();
            if (!dead && o == 1 && a == 0 && u == 2) return StairBlocks.LIFT_DISPLAY.defaultBlockState().setValue(StairBlocks.Turned.FACING, in);
            if (o == 2 && a == -1 && u == 1) return StairBlocks.LIFT_PANEL.defaultBlockState().setValue(StairBlocks.Turned.FACING, in.getClockWise()).setValue(StairBlocks.Plate.LIT, !dead);
            return Blocks.AIR.defaultBlockState();
        }
        if (o == 0 && a > -2 && a < 2 && u < 2)
            return StairBlocks.LIFT_DOOR.defaultBlockState().setValue(StairBlocks.Turned.FACING, out).setValue(StairBlocks.LiftDoor.HIGH, u == 1).setValue(StairBlocks.LiftDoor.COL, a + 1).setValue(StairBlocks.LiftDoor.OPEN, dead);
        if (u == 3 || (o == 0 || o == 4) && Math.abs(a) == 2) return StairBlocks.PILLAR.defaultBlockState();
        return StairBlocks.LIFT_WALL.defaultBlockState().setValue(StairBlocks.Turned.FACING, o == 0 ? in : o == 4 ? out : a < 0 ? in.getClockWise() : in.getCounterClockWise());
    }

    // ------------------------------------------------------------------ the Starting Room's

    private static long mix(int i, int j, int salt) { return new Num(j, i).hash(0x64B17L, salt); }

    /** The lift of a square of the Starting Room, or null if it has none. */
    public static Cab roomCab(int i, int j) {
        int S = StairConfig.get().liftEvery, dead = StairConfig.get().deadLifts;
        for (int k = 0; k < 6; k++) {
            long h = mix(i, j, 10 + k);
            int x = i * S + 5 + (int) Math.floorMod(h, (long) (S - 10)), z = j * S + 5 + (int) Math.floorMod(h >> 20, (long) (S - 10));
            if (Math.hypot(x, z) < 34 || x > LongStair.ROOM_END - 64) continue;
            Direction d = Direction.from2DDataValue((int) (h >>> 50 & 3));
            boolean clear = true;
            for (int a = -4; a <= 4; a++) for (int b = -4; b <= 4; b++) clear &= !LongStair.pillar(x + a, z + b);
            if (clear) return new Cab(new BlockPos(x, 0, z).relative(d, -2), d, dead > 0 && Math.floorMod(mix(i, j, 2), dead) == 0);
        }
        return null;
    }

    /** What a lift puts at a place in the Starting Room, or null. */
    static BlockState room(int x, int y, int z) {
        int S = StairConfig.get().liftEvery;
        Cab c = roomCab(Math.floorDiv(x, S), Math.floorDiv(z, S));
        if (c == null) return null;
        int dx = x - c.front.getX(), dz = z - c.front.getZ();
        if (Math.abs(dx) > 4 || Math.abs(dz) > 4) return null;
        Direction s = c.in.getClockWise();
        return piece(dx * c.in.getStepX() + dz * c.in.getStepZ(), y, dx * s.getStepX() + dz * s.getStepZ(), c.in, c.dead);
    }

    /** The nearest lift of the Starting Room to a place. */
    public static Cab nearest(double x, double z, boolean dead) {
        int S = StairConfig.get().liftEvery, i = Math.floorDiv((int) x, S), j = Math.floorDiv((int) z, S);
        Cab best = null;
        for (int a = -6; a <= 6; a++) for (int b = -6; b <= 6; b++) {
            Cab c = roomCab(i + a, j + b);
            if (c != null && c.dead == dead && (best == null || c.front.distToCenterSqr(x, 0, z) < best.front.distToCenterSqr(x, 0, z))) best = c;
        }
        return best;
    }

    // ------------------------------------------------------------------ pressing things

    static void pressed(ServerLevel L, ServerPlayer p, BlockPos at, BlockState s) {
        Direction f = s.getValue(StairBlocks.Turned.FACING);
        boolean call = s.is(StairBlocks.LIFT_CALL);
        sound(L, Vec3.atCenterOf(at), StairSounds.BUTTON, .6f);
        if (!s.getValue(StairBlocks.Plate.LIT) || !LongStair.in(L)) return;
        Direction in = call ? f.getOpposite() : f.getCounterClockWise(), side = in.getClockWise();
        BlockPos front = call ? at.relative(in, 1).relative(side, -2).below() : at.relative(in, -2).relative(side, 1).below();
        if (!L.getBlockState(front).is(StairBlocks.LIFT_DOOR)) return;
        Lift l = LIFTS.computeIfAbsent(front, k -> new Lift(new Cab(front, in, false)));
        if (l.state >= GOING) return;
        if (call || l.state == CLOSED) { open(L, l, STAND); if (!call) l.arrived = false; }
        else { l.arrived = false; l.wait = 8; }
    }

    private static void open(ServerLevel L, Lift l, int stand) {
        if (l.state != OPEN) { doors(L, l.cab, true); sound(L, l.cab.middle(), StairSounds.CHIME, 1.2f); }
        l.state = OPEN;
        l.wait = stand;
    }

    private static void doors(ServerLevel L, Cab c, boolean open) {
        for (int a = -1; a <= 1; a++) for (int u = 0; u < 2; u++) {
            BlockPos p = c.at(0, u, a);
            BlockState s = L.getBlockState(p);
            if (s.is(StairBlocks.LIFT_DOOR)) L.setBlock(p, s.setValue(StairBlocks.LiftDoor.OPEN, open), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        sound(L, Vec3.atCenterOf(c.at(0, 1, 0)), StairSounds.LIFT_DOOR, .9f);
    }

    private static void sound(ServerLevel L, Vec3 at, SoundEvent s, float v) { L.playSound(null, at.x, at.y + 1, at.z, s, SoundSource.BLOCKS, v, 1); }

    // ------------------------------------------------------------------ riding

    private static void tick(MinecraftServer server) {
        if (LIFTS.isEmpty()) return;
        ServerLevel L = LongStair.level(server);
        if (L == null || L.players().isEmpty()) { LIFTS.clear(); return; }
        later(L);
        List<Lift> now = new ArrayList<>(LIFTS.values());
        for (Lift l : now) one(L, l);
        for (Iterator<Lift> i = LIFTS.values().iterator(); i.hasNext(); ) if (i.next().state == CLOSED) i.remove();
    }

    private static List<ServerPlayer> in(ServerLevel L, AABB b) { return L.getPlayers(p -> !p.isSpectator() && p.getBoundingBox().intersects(b)); }

    private static void one(ServerLevel L, Lift l) {
        switch (l.state) {
            case OPEN -> {
                if (!L.isLoaded(l.cab.front)) { l.state = CLOSED; return; }
                boolean inside = !in(L, l.cab.inside()).isEmpty();
                if (!inside) l.arrived = false;
                if (inside && l.arrived) { l.wait = STAND; return; }
                if (inside && l.wait > SHUT) l.wait = SHUT;
                if (--l.wait > 0) return;
                if (!in(L, l.cab.doorway()).isEmpty()) { l.wait = 10; return; }                   // (somebody in the doorway)
                doors(L, l.cab, false);
                l.state = CLOSED;
                if (inside) leave(L, l);
            }
            case GOING -> {
                if (L.getGameTime() - l.start < l.ticks - OUT / 2 || !ready(L, l)) return;
                l.state = DARK;
                l.wait = OUT / 2;
                tell(L, l, 2);
            }
            case DARK -> { if (--l.wait <= 0) arrive(L, l); }
            default -> {}
        }
    }

    /** The doors have shut on somebody: where to, and how long. */
    private static void leave(ServerLevel L, Lift l) {
        l.riders.clear();
        for (ServerPlayer p : in(L, l.cab.inside())) l.riders.add(p.getUUID());
        if (l.riders.isEmpty()) return;
        RandomSource r = L.getRandom();
        ServerPlayer p = L.getServer().getPlayerList().getPlayer(l.riders.getFirst());
        Num here = Columns.number(p);
        l.from = here == null ? Num.ZERO : here;
        boolean landing = l.cab.front.getX() >= LongStair.ROOM_END || Math.hypot(l.cab.front.getX(), l.cab.front.getZ()) < LongStair.WALL;
        int home = StairConfig.get().liftsHome;
        l.room = null;
        if (nextJump == 0 && landing && home > 0 && l.from.real() && Math.abs((double) l.from.n()) < StairConfig.get().noReturn && !Ends.lost(p) && r.nextInt(home) == 0) {
            for (int k = 0; k < 40 && (l.room == null || l.room.dead); k++) l.room = roomCab(r.nextInt(9) - 4, r.nextInt(9) - 4);
            if (l.room != null && l.room.dead) l.room = null;
        }
        l.to = l.room != null ? Num.ZERO : pick(L, l.from, r);
        double digits = Math.log10(1 + Math.abs((double) (l.to == null ? 0 : l.to.minus(l.from))));
        StairConfig g = StairConfig.get();
        l.ticks = (int) (20 * (g.rideShortest + (g.rideLongest - g.rideShortest) * Math.clamp((digits - 3) / 16, 0, 1)));
        if (quick > 0) l.ticks = Math.min(l.ticks, quick);
        l.start = L.getGameTime();
        l.state = GOING;
        tell(L, l, 1);
    }

    /** How long a ride is, in steps: near, far or enormous, and evenly by its digits within that. */
    public static double length(RandomSource r) {
        StairConfig g = StairConfig.get();
        double w = r.nextDouble() * (g.nearRides + g.farRides + g.enormousRides), u = r.nextDouble();
        return Math.pow(10, w < g.nearRides ? 3 + 4 * u : w < g.nearRides + g.farRides ? 9 + 4 * u : 14 + 4.9 * u);
    }

    /** The landing with a working lift nearest to so many steps from here. */
    static Num pick(ServerLevel L, Num from, RandomSource r) {
        long d = nextJump != 0 ? nextJump : (long) length(r) * (r.nextBoolean() ? 1 : -1);
        nextJump = 0;
        if (d > 0 && Num.TOP.minus(from) < d) d = -d;
        Num n = from.plus(d);
        if (from.real() && !n.real()) n = from.plus(-d);                                          // (over the end of the numbers is a way you walk)
        n = n.plus(-(n.inTurn() % Deco.QUARTER));
        long seed = L.getSeed();
        for (long k = 0; k < 40_000; k++) for (int s : new int[]{1, -1}) {
            Num t = n.plus(s * k * Deco.QUARTER);
            if (t.lap() == from.lap() && Math.abs((double) t.minus(from)) > 2 * Columns.SIGHT && Deco.lift(seed, t) == 1) return t;
        }
        return null;
    }

    private static Columns.Column shaft(ServerLevel L, Lift l) {
        Columns.Column c = Columns.find(L, l.to, null, false);
        Columns.Data.get(L).held.put(c.id, L.getGameTime());
        return c;
    }

    private static boolean ready(ServerLevel L, Lift l) {
        if (l.room != null) return Ahead.ready(L, Ahead.Area.around(l.room.front.getX(), l.room.front.getZ(), 40));
        if (l.to == null) { l.to = l.from; return true; }                                         // (there is nowhere: it opens where it was)
        Columns.Column c = shaft(L, l);
        return Ahead.ready(L, Ahead.Area.around(c.x(), c.z(), 47));
    }

    private static void arrive(ServerLevel L, Lift l) {
        Cab to = l.room;
        Columns.Column c = null;
        if (to == null && !l.to.equals(l.from)) {
            c = shaft(L, l);
            int k = (int) l.to.minus(c.base);
            if (!Ahead.loaded(L, Ahead.Area.around(c.x(), c.z(), 47))) { l.wait = 5; return; }
            c.deco.around(L, k / 2.);
            to = c.deco.cab(Math.floorDiv(k, Deco.QUARTER), false);
        }
        if (to == null) to = l.cab;
        int turn = to.in.get2DDataValue() - l.cab.in.get2DDataValue();
        Vec3 a = l.cab.middle(), b = to.middle();
        Lift other = LIFTS.get(to.front);
        if (other != null && other != l && other.state >= GOING) { l.wait = 20; return; }             // (it's on its way somewhere with other people in it)
        tell(L, l, 0);
        for (UUID id : l.riders) {
            ServerPlayer p = L.getServer().getPlayerList().getPlayer(id);
            if (p == null || p.level() != L || !p.getBoundingBox().intersects(l.cab.inside().inflate(.6))) continue;
            Vec3 v = p.position().subtract(a).yRot((float) Math.toRadians(-90 * turn));
            if (c != null) Columns.tell(p, c); else Columns.tell(p, Columns.Data.get(L).column(Columns.UP));
            p.teleportTo(L, b.x + Math.clamp(v.x, -1.1, 1.1), b.y, b.z + Math.clamp(v.z, -1.1, 1.1), Set.of(), p.getYRot() + 90 * turn, p.getXRot(), false);    // [links: stays in the level]
            p.resetFallDistance();
        }
        if (c != null) Columns.Data.get(L).held.remove(c.id);
        l.state = CLOSED;
        l.riders.clear();
        rides++;
        Lift n = other != null ? other : new Lift(to);
        LIFTS.put(to.front, n);
        n.arrived = true;
        n.state = OPEN;
        n.wait = STAND;
        LATER.put(n, L.getServer().getTickCount() + 30);                                          // (the doors: once the light is back)
    }

    private static final Map<Lift, Integer> LATER = new HashMap<>();

    static void later(ServerLevel L) {
        int now = L.getServer().getTickCount();
        LATER.entrySet().removeIf(e -> {
            if (now < e.getValue() && now > e.getValue() - 400) return false;
            if (LIFTS.get(e.getKey().cab.front) == e.getKey()) { doors(L, e.getKey().cab, true); sound(L, e.getKey().cab.middle(), StairSounds.CHIME, 1.2f); }
            return true;
        });
    }

    private static void tell(ServerLevel L, Lift l, int phase) {
        StairNet.Ride r = new StairNet.Ride(phase, l.from, l.to == null ? l.from : l.to, l.start, l.ticks);
        for (UUID id : l.riders) { ServerPlayer p = L.getServer().getPlayerList().getPlayer(id); if (p != null) ServerPlayNetworking.send(p, r); }
    }

    /** Test hook: what a lift is doing (0 shut, 1 open, 2 on its way, 3 in the dark). */
    public static int state(BlockPos front) { Lift l = LIFTS.get(front); return l == null ? 0 : l.state; }
}
