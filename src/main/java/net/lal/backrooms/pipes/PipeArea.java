package net.lal.backrooms.pipes;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.Ahead;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Level1Blocks;
import net.lal.backrooms.level1.Level1Builder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Pipe Area: a region of the Parking Lot where the pipes under the ceiling thicken until, in its middle, they go into a tunnel. That tunnel is a real
 * piece of Pipe Dreams, block for block: a stretch, a bend, another stretch, another bend. Round the first bend you are moved to where it really is.
 * Coming back round it, you are moved back.
 */
public final class PipeArea {
    public static final net.lal.backrooms.LevelLinks.Link WAY = net.lal.backrooms.LevelLinks.way("pipe_area", "parking_lot", "pipe_dreams", "A tunnel in the Pipe Area", "about 1 region in 12", true);

    private PipeArea() {}

    /**
     * The piece of tunnel: in from the west at {@code mouth}, round the bend at {@code a}, south to the bend at {@code b}. {@code dx, dy, dz} takes a place
     * in Pipe Dreams to the same place in the Parking Lot. The box (x0, z0 to x1, z1) is all of it that can be seen, in Pipe Dreams' blocks.
     */
    public record Spot(int ri, int rj, int floor, Maze.Plan plan, Maze.Seg first, Maze.Node a, Maze.Node b, int mouth, int x0, int z0, int x1, int z1, int dx, int dy, int dz) {
        /** How far past the first bend a place in Pipe Dreams is, or -1 if it's not in that part of the tunnel. */
        double past(double x, double y, double z) {
            int f = Maze.floorY(0);
            if (y < f - .6 || y > f + 4 || Math.abs(x - a.x - .5) > 3.6 || z > b.z + b.half + 1) return -1;
            double d = z - (a.z + a.half + 1);
            return d < 0 ? -1 : d;
        }

        boolean near(double x, double z) { return x > x0 - NEAR && x < x1 + NEAR && z > z0 - NEAR && z < z1 + NEAR; }
    }

    private static final Map<Long, Spot> SPOTS = new HashMap<>();
    private static long seed;

    public static void clear() { SPOTS.clear(); GOING.clear(); DEEP.clear(); }

    private static long key(int ri, int rj) { return ((long) ri << 32) | (rj & 0xffffffffL); }

    /** The piece of tunnel a region of the Parking Lot has: always the same one, and never one another region has. */
    public static synchronized Spot spot(long s, int ri, int rj) {
        if (s != seed) { SPOTS.clear(); seed = s; }
        return SPOTS.computeIfAbsent(key(ri, rj), k -> find(s, ri, rj));
    }

    private static final int WIDE = 16;                                           // each region has 16 x 16 stretches of its own to look in

    private static Spot find(long s, int ri, int rj) {
        for (int k = 0; k < WIDE * WIDE; k++) {
            Maze.Plan p = Maze.of(s, ri * WIDE + k % WIDE, rj * WIDE + k / WIDE, 0);
            if (p.special != null || k == 0) continue;
            for (Maze.Node a : p.nodes) {
                if (a.west == null || a.south == null || a.north != null || a.east != null || a.kind != Maze.Kind.STEAM || a.west.kind() != Maze.Kind.STEAM || a.south.kind() != Maze.Kind.STEAM) continue;
                if (a.x < p.i * Maze.S || a.z < p.j * Maze.S || a.west.from() < p.i * Maze.S || a.south.to() >= p.j * Maze.S + Maze.S - 8 || p.opening(a.west) != null) continue;
                Maze.Node b = null, w = null;
                for (Maze.Node o : p.nodes) { if (o.x == a.x && o.z == a.south.to()) b = o; if (o.z == a.z && o.x == a.west.from()) w = o; }
                if (b == null || w == null || b.south != null || b.west == null && b.east == null) continue;
                int mouth = w.x + w.half + 1, x0 = Math.min(mouth, b.west != null ? b.x - b.half - 7 : mouth), x1 = b.east != null ? b.x + b.half + 7 : a.x + Math.max(a.half, b.half) + 1;
                int z0 = a.z - a.half - 1, z1 = b.z + b.half + 1;
                if (x0 < p.i * Maze.S || x1 >= p.i * Maze.S + Maze.S || z0 < p.j * Maze.S || x1 - mouth > 31 || a.x - a.half - mouth < 5 || b.z - a.z < 12 || mouth - x0 > 8) continue;
                int f = Maze.dice(Level1Builder.FLOORS, s, ri, rj, 80), C = Level1Builder.CELL;
                return new Spot(ri, rj, f, p, a.west, a, b, mouth, x0, z0, x1, z1, (ri * 3 + 1) * C + C - 3 - x1, Level1Builder.floorY(f) - Maze.floorY(0), (rj * 3 + 1) * C + (C - (z1 - z0)) / 2 - z0);
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ the Parking Lot's side of it

    public interface Set { void at(int x, int y, int z, BlockState s); }

    /** The tunnel itself, into the middle cell of a region: called once its floors, pillars and stairs are there. */
    public static void tunnel(Spot s, Set set, java.util.function.IntBinaryOperator blocked) {
        int y = Maze.floorY(0);
        for (int x = s.x0 - 1; x <= s.x1 + 1; x++) for (int z = s.z0 - 1; z <= s.z1 + 1; z++) {
            boolean shell = x < s.x0 || x > s.x1 || z < s.z0 || z > s.z1;
            if (x < s.mouth && Math.abs(z - s.a.z) <= 3) continue;                                          // (in front of the way in)
            for (int ly = -1; ly <= 4; ly++) {
                BlockState b = shell ? ly < 0 || ly > 4 ? null : Level1Blocks.WALL.defaultBlockState() : PipeDreams.at(s.plan, x, y + ly, z);
                if (b != null) set.at(x + s.dx, y + ly + s.dy, z + s.dz, b);
            }
        }
        for (int x = s.mouth - 16; x < s.mouth; x++) for (int z = s.a.z - 2; z <= s.a.z + 2; z++) {         // its pipes, out over the garage
            int X = x + s.dx, Z = z + s.dz, like = s.mouth + 1 + Math.floorMod(x, Math.max(1, s.a.x - s.a.half - s.mouth - 2));
            if (blocked.applyAsInt(X, Z) != 0) continue;
            if (x >= s.mouth - 8) for (int ly = 0; ly <= 4; ly++) if (Level1Builder.isPillar(X, Z)) set.at(X, y + ly + s.dy, Z, Blocks.AIR.defaultBlockState());
            if (Level1Builder.isPillar(X, Z) && x < s.mouth - 8) continue;
            int left = s.mouth - x;
            if (left > 6 && Maze.unit(s.plan.seed, z, 81) < (left - 6) / 10.) continue;                      // fewer of them, further out
            BlockState b = PipeDreams.at(s.plan, like, y + 3, z);
            if (b.is(PipeBlocks.OVERHEAD)) set.at(X, y + 3 + s.dy, Z, b);
        }
    }

    // ------------------------------------------------------------------ going there, and back

    private static final Map<UUID, Integer> GOING = new HashMap<>();
    private static final Map<UUID, Boolean> DEEP = new HashMap<>();
    /** Test hooks: how often somebody has been moved each way. */
    public static int in, back;
    /** How far past the bend you're moved, and how near it on the way back: neither end of the tunnel can be seen from there. */
    static final double THERE = 4.5, BACK = 2.5;

    public static void tick(MinecraftServer server) {
        ServerLevel lot = server.getLevel(Level1.KEY), pipes = PipeDreams.level(server);
        if (lot == null || pipes == null) return;
        for (ServerPlayer p : java.util.List.copyOf(lot.players())) from(p, lot, pipes, true);
        for (ServerPlayer p : java.util.List.copyOf(pipes.players())) from(p, pipes, lot, false);
    }

    private static void from(ServerPlayer p, ServerLevel here, ServerLevel there, boolean lot) {
        UUID id = p.getUUID();
        Spot s = near(p, here, lot);
        if (s == null || p.isSpectator() || p.isPassenger()) { DEEP.remove(id); GOING.remove(id); return; }
        int sx = lot ? s.dx : 0, sy = lot ? s.dy : 0, sz = lot ? s.dz : 0;
        double x = p.getX() - sx, y = p.getY() - sy, z = p.getZ() - sz, past = s.past(x, y, z);
        int ox = lot ? 0 : s.dx, oz = lot ? 0 : s.dz;
        boolean ready = Ahead.ready(there, Ahead.Area.around(s.a.x + ox, (s.a.z + s.b.z) / 2 + oz, 40));
        if (!lot && past > THERE + 1) DEEP.put(id, true);
        if (!lot && past < 0 && !s.near(x, z)) DEEP.remove(id);
        boolean go = past >= 0 && (lot ? past >= THERE : past <= BACK && DEEP.getOrDefault(id, false));
        if (!go || !ready) { GOING.remove(id); return; }
        int n = GOING.merge(id, 1, Integer::sum);
        if (n == 1) { ServerPlayNetworking.send(p, new PipeNet.Hold()); return; }
        if (n < 4) return;                                                                                  // (their game keeps what it sees now on the screen until it's done)
        GOING.remove(id); DEEP.remove(id);
        Vec3 v = p.getDeltaMovement();
        int k = lot ? -1 : 1;
        net.lal.backrooms.LevelLinks.by(p, WAY);
        p.teleportTo(there, p.getX() + k * s.dx, p.getY() + k * s.dy, p.getZ() + k * s.dz, java.util.Set.of(), p.getYRot(), p.getXRot(), false);
        p.setDeltaMovement(v);
        p.resetFallDistance();
        if (lot) in++; else back++;
    }

    /** The piece of tunnel a player is in or close to, if it's one that has been built in the Parking Lot. */
    private static Spot near(ServerPlayer p, ServerLevel here, boolean lot) {
        int w = lot ? Level1Builder.CELL * 3 : WIDE * Maze.S;
        if (!lot && Maze.depthAt(p.getBlockY()) != 0) return null;
        int ri = Math.floorDiv(p.getBlockX(), w), rj = Math.floorDiv(p.getBlockZ(), w);
        ServerLevel L1 = here.getServer().getLevel(Level1.KEY);
        if (!Level1.builder(L1).pipes(ri, rj) || !Level1.Data.get(L1).hasCell(ri * 3 + 1, rj * 3 + 1)) return null;
        Spot s = spot(here.getSeed(), ri, rj);
        if (s == null || lot && Math.abs(p.getY() - Level1Builder.floorY(s.floor)) > 5) return null;
        return s.near(p.getX() - (lot ? s.dx : 0), p.getZ() - (lot ? s.dz : 0)) ? s : null;
    }

    private static final int NEAR = 30;

    /** The middle of the garage in front of the way in, for finding it. */
    public static BlockPos front(Spot s) { return new BlockPos(s.mouth - 6 + s.dx, Level1Builder.floorY(s.floor), s.a.z + s.dz); }
}
