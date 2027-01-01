package net.lal.backrooms.level1.halls;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.concurrent.CompletableFuture;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import net.lal.backrooms.level1.Level1;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** A way to walk from one place in the Halls to another, stairs and all, worked out from the plans (so none of it need be built) and off to one side (so nobody waits for it). */
final class Route {
    private static final int MOST = 1_500_000;
    private final Map<Long, Region> regions = new HashMap<>();

    /** The way, as straight stretches: the ends of each. Empty if there's none. */
    static CompletableFuture<List<Vec3>> find(ServerLevel L, BlockPos from, BlockPos to) {
        HallBuilder h = Level1.builder(L).halls;
        Route r = new Route();
        List<CompletableFuture<?>> wait = new ArrayList<>();
        int S = Halls.SIZE;
        double dx = to.getX() - from.getX(), dz = to.getZ() - from.getZ(), len = Math.max(1, Math.hypot(dx, dz));
        for (int i = Math.floorDiv(Math.min(from.getX(), to.getX()), S); i <= Math.floorDiv(Math.max(from.getX(), to.getX()), S); i++) for (int j = Math.floorDiv(Math.min(from.getZ(), to.getZ()), S); j <= Math.floorDiv(Math.max(from.getZ(), to.getZ()), S); j++) {
            double mx = (i + .5) * S - from.getX(), mz = (j + .5) * S - from.getZ();
            if (Math.abs(mx * dz - mz * dx) / len > S * .75) continue;                                       // (only what's near the straight line)
            long k = (long) i << 32 | j & 0xffffffffL;
            wait.add(h.plan(i, j).thenAccept(g -> { synchronized (r) { r.regions.put(k, g); } }));
        }
        return CompletableFuture.allOf(wait.toArray(CompletableFuture[]::new)).thenApplyAsync(q -> { synchronized (r) { return r.walk(from, to); } }, HallBuilder.WORK).exceptionally(e -> { net.lal.backrooms.BackroomsMod.LOGGER.warn("No route from {} to {}", from, to, e); return List.of(); });
    }

    private Region last;
    private Region at(int x, int z) {
        if (last != null && last.in(x, z)) return last;
        Region g = regions.get((long) Math.floorDiv(x, Halls.SIZE) << 32 | Math.floorDiv(z, Halls.SIZE) & 0xffffffffL);
        if (g != null) last = g;
        return g;
    }

    /** As {@link Check} has it. */
    private int feet(int x, int y, int z) {
        Region g = at(x, z);
        if (g == null || y <= Halls.Y0 || g.old(x, z)) return -1;
        double t = Halls.tall(g.get(x, y, z));
        if (t >= 1 || t == 0 && Halls.tall(g.get(x, y - 1, z)) < 1 || Halls.tall(g.get(x, y + 1, z)) > 0 || t > .2 && Halls.tall(g.get(x, y + 2, z)) > 0) return -1;
        return (int) Math.round((y - Halls.Y0 + t) * 16);
    }

    /** Test hook: how much can be walked to from here in the same parts of the plan, and which floors, and stairs. */
    static String reach(ServerLevel L, BlockPos from, BlockPos to) {
        HallBuilder h = Level1.builder(L).halls;
        Route r = new Route();
        int S = Halls.SIZE;
        var stairs = new ArrayList<BlockPos>();
        for (int i = Math.floorDiv(Math.min(from.getX(), to.getX()), S); i <= Math.floorDiv(Math.max(from.getX(), to.getX()), S); i++) for (int j = Math.floorDiv(Math.min(from.getZ(), to.getZ()), S); j <= Math.floorDiv(Math.max(from.getZ(), to.getZ()), S); j++) {
            Region g = h.plan(i, j).join();
            r.regions.put((long) i << 32 | j & 0xffffffffL, g);
            stairs.addAll(g.marks.getOrDefault("stairs", List.of()));
        }
        var been = new it.unimi.dsi.fastutil.longs.LongOpenHashSet();
        var q = new it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue();
        if (r.feet(from.getX(), from.getY(), from.getZ()) < 0) return "can't stand at " + from.toShortString();
        been.add(from.asLong());
        q.enqueue(from.asLong());
        var floors = new java.util.TreeMap<Integer, Integer>();
        while (!q.isEmpty()) {
            long k = q.dequeueLong();
            int x = BlockPos.getX(k), y = BlockPos.getY(k), z = BlockPos.getZ(k), a = r.feet(x, y, z);
            floors.merge(Halls.floorOf(y + .5), 1, Integer::sum);
            for (Direction d : Direction.Plane.HORIZONTAL) for (int dy = 1; dy >= -1; dy--) {
                int o = r.feet(x + d.getStepX(), y + dy, z + d.getStepZ());
                if (o < 0 || Math.abs(o - a) > 10 && !r.stair(x, y, z, a, x + d.getStepX(), y + dy, z + d.getStepZ(), o, d) || !been.add(BlockPos.asLong(x + d.getStepX(), y + dy, z + d.getStepZ()))) continue;
                q.enqueue(BlockPos.asLong(x + d.getStepX(), y + dy, z + d.getStepZ()));
            }
        }
        return from.toShortString() + ": " + been.size() + " blocks " + floors + ", " + stairs.stream().filter(p -> been.contains(p.asLong())).count() + " of " + stairs.size() + " stairs, there: " + been.contains(to.asLong());
    }

    /** Whether the way between two places a block apart in height is up or down a stair (which is two half steps). */
    private boolean stair(int x, int y, int z, int h, int nx, int ny, int nz, int o, Direction d) {
        if (Math.abs(o - h) > 17) return false;
        boolean up = o > h;
        Region g = up ? at(nx, nz) : at(x, z);
        var s = g.get(up ? nx : x, (up ? ny : y) - 1, up ? nz : z);
        return s != null && s.getBlock() instanceof net.minecraft.world.level.block.StairBlock && s.getValue(net.minecraft.world.level.block.StairBlock.FACING) == (up ? d : d.getOpposite());
    }

    private record Step(long at, float worth) {}

    private List<Vec3> walk(BlockPos from, BlockPos to) {
        var cost = new Long2IntOpenHashMap();
        cost.defaultReturnValue(Integer.MAX_VALUE);
        var back = new Long2LongOpenHashMap();
        var q = new PriorityQueue<Step>((a, b) -> Float.compare(a.worth, b.worth));
        if (feet(from.getX(), from.getY(), from.getZ()) < 0) return List.of();
        cost.put(from.asLong(), 0);
        q.add(new Step(from.asLong(), 0));
        long end = to.asLong();
        while (!q.isEmpty() && cost.size() < MOST) {
            Step s = q.poll();
            int x = BlockPos.getX(s.at), y = BlockPos.getY(s.at), z = BlockPos.getZ(s.at), c = cost.get(s.at), h = feet(x, y, z);
            if (Math.abs(x - to.getX()) + Math.abs(z - to.getZ()) <= 2 && y == to.getY()) { end = s.at; break; }
            for (Direction d : Direction.Plane.HORIZONTAL) for (int dy = 1; dy >= -1; dy--) {
                int nx = x + d.getStepX(), nz = z + d.getStepZ(), ny = y + dy, o = feet(nx, ny, nz);
                if (o < 0 || Math.abs(o - h) > 10 && !stair(x, y, z, h, nx, ny, nz, o, d)) continue;           // (half a step at a time: nobody has to jump)
                int by = c + 2;
                for (Direction e : Direction.Plane.HORIZONTAL) if (feet(nx + e.getStepX(), ny, nz + e.getStepZ()) < 0) { by++; break; }                // (not along the walls)
                long n = BlockPos.asLong(nx, ny, nz);
                if (by >= cost.get(n)) continue;
                cost.put(n, by);
                back.put(n, s.at);
                q.add(new Step(n, by + 2.2f * (Math.abs(nx - to.getX()) + Math.abs(nz - to.getZ())) + 6f * Math.abs(ny - to.getY())));
            }
        }
        if (end == to.asLong() && !back.containsKey(end)) return List.of();
        List<Vec3> all = new ArrayList<>();
        for (long k = end; k != from.asLong(); k = back.get(k)) all.add(place(k));
        all.add(place(from.asLong()));
        Collections.reverse(all);
        List<Vec3> out = new ArrayList<>();
        for (int i = 0; i < all.size() - 1; ) {
            int j = i + 1;
            for (int k = Math.min(all.size() - 1, i + 12); k > i + 1; k--) if (clear(all.get(i), all.get(k))) { j = k; break; }
            out.add(all.get(j));
            i = j;
        }
        return out;
    }

    private Vec3 place(long k) { int x = BlockPos.getX(k), y = BlockPos.getY(k), z = BlockPos.getZ(k); return new Vec3(x + .5, Halls.Y0 + feet(x, y, z) / 16., z + .5); }

    /** Whether it's level and open all the way between two places, for somebody as wide as people are. */
    private boolean clear(Vec3 a, Vec3 b) {
        if (a.y != b.y) return false;
        double dx = b.x - a.x, dz = b.z - a.z, l = Math.hypot(dx, dz);
        int h = (int) Math.round((a.y - Halls.Y0) * 16), y = (int) Math.floor(a.y + .01);
        for (double t = 0; t <= l; t += .3) for (double s = -.4; s <= .4; s += .4) if (feet((int) Math.floor(a.x + dx * t / l - dz * s / l), y, (int) Math.floor(a.z + dz * t / l + dx * s / l)) != h) return false;
        return true;
    }
}
