package net.lal.backrooms.pools;

import java.util.List;
import java.util.function.Consumer;

import net.lal.backrooms.panel.map.PlanMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * The poolrooms' plans, for whoever only wants to look (the map): worked out by the same builders, with a copy of the world's notes, on whatever thread, one at a time.
 * Nothing it does is written down or built.
 */
public final class PoolLook {
    private static PoolLook last;
    private static long since;
    private static int size;

    final Poolrooms.Data notes;
    PoolBuilder builder;
    Stack stack;

    private PoolLook(ServerLevel L, Poolrooms.Data d) {
        notes = d;
        String n = d.find("n|");
        with(() -> {
            builder = new PoolBuilder(L, L.getSeed() ^ 0x37L);
            stack = new Stack(L, L.getSeed() ^ 0x37L, n == null ? PoolConfig.get().floors.count : Integer.parseInt(n));
            return null;
        });
    }

    /** On the server's thread. The copy is made anew once the notes have grown, but not more than every half minute: what's written down since is what would be planned anyway. */
    public static PoolLook of(ServerLevel L) {
        Poolrooms.Data d = Poolrooms.Data.get(L);
        long now = L.getServer().getTickCount();
        if (last == null || last.builder.level() != L || d.entries.size() != size && (now - since > 600 || now < since)) {
            last = new PoolLook(L, d.copy());
            since = now;
            size = d.entries.size();
        }
        return last;
    }

    /** The settings have changed, or the server has stopped. */
    public static void forget() { last = null; }

    /** How many floors a world has, and what they're called, from the top. */
    public static int floors(ServerLevel L) { return Poolrooms.stack(L).count; }
    public static Floors.Kind kind(ServerLevel L, int f) { return Poolrooms.stack(L).kinds[f]; }
    public static int walk(ServerLevel L, int f) { return Poolrooms.stack(L).walk(f); }
    public static int highest() { return Floors.HIGHEST; }
    /** The bottom of the deepest pool, from its floor's deck. */
    public static int deepest() { return Floors.DEEPEST; }

    /** How a cell of 64 is, or would be, built: 1 the old five levels, 2 one open floor, 3 a maze of one floor, 4 the stack. On the server's thread. */
    public static int version(ServerLevel L, int i, int j) { return Poolrooms.Data.get(L).version(i, j); }

    /** Whether a cell of 64 is finished on a floor. On the server's thread. */
    public static boolean built(ServerLevel L, int f, int i, int j) {
        Poolrooms.Data d = Poolrooms.Data.get(L);
        int v = d.version(i, j);
        return d.has(i, j, v == 4 ? Poolrooms.FLOOR + f : v == 1 ? 0 : PoolBuilder.MAIN);
    }

    private synchronized <T> T with(java.util.function.Supplier<T> what) {
        PoolLook was = Poolrooms.LOOKING.get();
        Poolrooms.LOOKING.set(this);
        try { return what.get(); } finally { if (was == null) Poolrooms.LOOKING.remove(); else Poolrooms.LOOKING.set(was); }
    }

    /** What's in every column of a cell, on a floor of the stack. */
    public void cell(int f, int i, int j, PlanMap.Cut to) {
        with(() -> {
            int v = notes.version(i, j);
            boolean main = f == stack.main();
            if (v < 4 && !main) return null;                                        // (ground from before there were other floors: this map only has its main one)
            PoolBuilder b = v == 4 ? stack.floor(f) : builder;
            int L = v == 1 ? 0 : PoolBuilder.MAIN, W = PoolBuilder.WALK[L];
            for (int x = 0; x < PoolBuilder.CELL; x++) for (int z = 0; z < PoolBuilder.CELL; z++) to.set(x, z, sort(b.column(L, i * PoolBuilder.CELL + x, j * PoolBuilder.CELL + z), W));
            if (v == 4) for (Stack.Feature q : stack.of(Math.floorDiv(i, 2), Math.floorDiv(j, 2))) if (q.top <= f && q.bottom >= f) {      // (a way between floors puts in its own walls, seats and glass)
                if (to.loose == null) to.loose = new boolean[PoolBuilder.CELL * PoolBuilder.CELL];
                for (int x = Math.max(0, q.x0 - 1 - i * PoolBuilder.CELL); x <= Math.min(PoolBuilder.CELL - 1, q.x0 + q.wide - i * PoolBuilder.CELL); x++)
                    for (int z = Math.max(0, q.z0 - 1 - j * PoolBuilder.CELL); z <= Math.min(PoolBuilder.CELL - 1, q.z0 + q.deep - j * PoolBuilder.CELL); z++) to.loose[x * PoolBuilder.CELL + z] = true;
            }
            return null;
        });
    }

    private static byte sort(PoolBuilder.Col c, int W) {
        if (c.kind == PoolBuilder.Col.SOLID) return c.post != null ? PlanMap.THING : PlanMap.WALL;
        if (c.kind == PoolBuilder.Col.SKIP) return PlanMap.DROP;
        if (c.mid != PoolBuilder.Col.NO_MID && Math.abs(c.mid - W + 1) <= 1) return PlanMap.FLOOR;
        if (c.ceil <= W + 1) return PlanMap.UNSURE;                                 // (the water, or the way, goes on under a ceiling lower than your head)
        if (c.step != null) return PlanMap.STAIR;
        if (c.water != Integer.MIN_VALUE && c.water > c.floor) return PlanMap.WATER;
        if (c.floor >= W + 1) return PlanMap.LOW;
        return c.noFloor || c.floor < W - 5 ? PlanMap.DROP : PlanMap.FLOOR;
    }

    /** What sort of place a region of 128 is, on a floor: the number of its zone. */
    public int zone(int f, int rx, int rz) { return with(() -> DeckLayout.zone(stack.floor(f), rx, rz)); }
    public static String title(int zone) { return DeckLayout.title(zone); }

    /** The ways between the floors in a region, and its one-of-a-kind area. {@code way}: whether it's a way. */
    public void places(int f, int rx, int rz, boolean rooms, java.util.function.BiConsumer<String, BlockPos> way, java.util.function.BiConsumer<String, BlockPos> area) {
        with(() -> {
            for (int c = 0; c < 4; c++) if (notes.version(rx * 2 + (c & 1), rz * 2 + (c >> 1)) != 4) return null;
            for (Stack.Feature q : stack.of(rx, rz)) if (q.top <= f && q.bottom >= f) way.accept(q.type.title == null ? "a stairwell" : q.type.title, new BlockPos(q.x0 + q.wide / 2, stack.walk(f), q.z0 + q.deep / 2));
            if (!rooms) return null;
            PoolBuilder b = stack.floor(f);
            if (b.mazeRegion(rx, rz)) for (PoolMaze.Space q : b.maze(rx, rz).maze.spaces) if (q.kind.unique())
                area.accept(q.kind.title, new BlockPos(rx * PoolBuilder.REGION + q.a * 4 + 1 + q.wide() / 2, stack.walk(f), rz * PoolBuilder.REGION + q.b * 4 + 1 + q.deep() / 2));
            return null;
        });
    }
}
