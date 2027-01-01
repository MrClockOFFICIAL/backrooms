package net.lal.backrooms.level0;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Whether what was built is what was planned: no hole in a wall, a floor or a ceiling, and no doorway with something in it [BRIEF 28 Dec]. */
public final class L0Check {
    private L0Check() {}

    private static final int SIZE = BackroomsGenerator.SIZE, TILE = BackroomsGenerator.TILE;

    public record Fault(String what, BlockPos at) {}

    /** How often each kind of fault has turned up since the game started, for the tests; and how long the looking has taken. */
    public static final Map<String, Integer> SEEN = new java.util.TreeMap<>();
    public static long nanos;
    public static int floors;

    /** Looks over a floor the moment it's finished: a hole is filled in before anybody sees it, and the log says where it was. */
    public static void watch(ServerLevel level, Layout L) {
        if (!L.v4) return;
        long t0 = System.nanoTime();
        Map<String, List<Fault>> kinds = new java.util.TreeMap<>();
        for (Fault f : built(level, L, true)) kinds.computeIfAbsent(f.what(), k -> new ArrayList<>()).add(f);
        nanos += System.nanoTime() - t0;
        floors++;
        kinds.forEach((what, at) -> {
            SEEN.merge(L.style + ": " + what, at.size(), Integer::sum);
            BackroomsMod.LOGGER.warn("[level 0] section {},{} floor {} ({}): {} x{}, first at {}", L.tileX, L.tileZ, L.floorIndex, L.style, what, at.size(), at.getFirst().at().toShortString());
        });
    }

    /** Every fault of a floor that has just been built. {@code repair}: puts right the ones that are holes. */
    public static List<Fault> built(ServerLevel level, Layout L, boolean repair) {
        List<Fault> out = new ArrayList<>();
        if (!L.v4) return out;
        boolean[][] skip = skip(level, L);
        Map<Integer, List<int[]>> on = new HashMap<>();                       // what was meant to stand in a column
        for (int[] e : L.extras) on.computeIfAbsent(e[0] * SIZE + e[2], i -> new ArrayList<>()).add(e);
        for (int[] e : L.arches) on.computeIfAbsent(e[0] * SIZE + e[2], i -> new ArrayList<>()).add(e);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = 0; x < TILE; x++)
            for (int z = 0; z < TILE; z++) {
                if (skip[x][z] || L.theirs[x][z]) continue;
                int a = L.airTop[x][z], c = L.ceil[x][z], f = L.fy(x, z);
                List<int[]> here = on.getOrDefault(x * SIZE + z, List.of());
                var papers = BackroomsMod.WALLPAPERS.get(L.paperAt(x, z)).defaultBlockState();
                for (int dy = a + 1; dy <= c; dy++) {
                    final int y = dy;
                    if (hole(level, at(p, L, x, f + dy, z)) && here.stream().noneMatch(e -> e[1] == y))
                        fault(level, out, repair, a == 0 ? "hole in a wall" : "hole over a doorway", p, dy == 1 ? BackroomsMod.BASEBOARDS.get(L.paperAt(x, z)).defaultBlockState() : dy == c ? BackroomsMod.CROWNS.get(L.paperAt(x, z)).defaultBlockState() : papers);
                }
                if (!L.noFloor[x][z] && !L.pit[x][z] && hole(level, at(p, L, x, f, z)) && here.stream().noneMatch(e -> e[1] == 0))
                    fault(level, out, repair, "hole in the floor", p, BackroomsMod.LEVEL0_CARPET.defaultBlockState());
                if (a == 0) continue;
                if (!L.noCeil[x][z] && L.light[x][z] != 3 && hole(level, at(p, L, x, f + c + 1, z)) && here.stream().noneMatch(e -> e[1] > c))
                    fault(level, out, repair, "hole in the ceiling", p, BackroomsMod.LEVEL0_CEILING_TILE.defaultBlockState());
                for (Direction d : Direction.Plane.HORIZONTAL) {              // the sides of steps, and of lower ceilings
                    int nx = x + d.getStepX(), nz = z + d.getStepZ();
                    if (nx < 0 || nz < 0 || nx >= TILE || nz >= TILE || skip[nx][nz] || L.airTop[nx][nz] == 0) continue;
                    int fn = L.fy(nx, nz), tn = fn + L.ceil[nx][nz] + 1;
                    if (!L.noFloor[x][z] && !L.pit[x][z] && !L.noFloor[nx][nz] && !L.pit[nx][nz])
                        for (int y = fn + 1; y < f; y++) if (hole(level, at(p, L, x, y, z))) fault(level, out, repair, "open side of a step", p, BackroomsMod.LEVEL0_CARPET.defaultBlockState());
                    if (!L.noCeil[x][z] && !L.noCeil[nx][nz])
                        for (int y = f + c + 2; y < tn; y++) if (hole(level, at(p, L, x, y, z)) && L.light[x][z] != 3) fault(level, out, repair, "open side of a lower ceiling", p, papers);
                }
            }
        for (L0Rooms.Door d : L.doors)                                        // the doorways themselves
            for (int n = 0; n < d.deep; n++) for (int w = 0; w < d.wide; w++) {
                int x = d.alongX ? d.x + w : d.x + n, z = d.alongX ? d.z + n : d.z + w;
                if (x >= TILE || z >= TILE || skip[x][z] || L.airTop[x][z] == 0) continue;
                for (int dy = 1; dy <= 2; dy++) {
                    BlockState s = level.getBlockState(at(p, L, x, L.fy(x, z) + dy, z));
                    if (!s.getCollisionShape(level, p).isEmpty() && s.isCollisionShapeFullBlock(level, p)) out.add(new Fault("something in a doorway (" + net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath() + ", door " + d.kind + ", " + d.deep + " deep)", p.immutable()));
                }
            }
        // the edges that are open already: floor on the other side of every way over
        for (int side = 0; side < 4; side++) {
            if (L.over[side] == L0Plan.NONE) continue;
            int seen = 0;
            for (int q = 1; q < TILE - 1; q++) {
                int x = side == 0 ? 0 : side == 1 ? TILE - 1 : q, z = side == 2 ? 0 : side == 3 ? TILE - 1 : q;
                int ox = side == 0 ? -1 : side == 1 ? TILE : q, oz = side == 2 ? -1 : side == 3 ? TILE : q;
                if (skip[x][z]) continue;
                boolean ours = hole(level, at(p, L, x, 1, z)), theirs = hole(level, at(p, L, ox, 1, oz));
                if (ours && theirs) {
                    seen++;
                    if (hole(level, at(p, L, ox, 0, oz))) out.add(new Fault("no floor over the edge", p.immutable()));
                }
            }
            for (int[] g : L.gates) if (g[0] == side) for (int q = g[1]; q < g[1] + g[2]; q++) {
                int x = side == 0 ? 0 : side == 1 ? TILE - 1 : q, z = side == 2 ? 0 : side == 3 ? TILE - 1 : q;
                int ox = side == 0 ? -1 : side == 1 ? TILE : q, oz = side == 2 ? -1 : side == 3 ? TILE : q;
                for (int dy = 1; dy <= 2; dy++) for (int s = 0; s < 2; s++) {
                    BlockState b = level.getBlockState(s == 0 ? at(p, L, x, dy, z) : at(p, L, ox, dy, oz));
                    if (b.isCollisionShapeFullBlock(level, p)) out.add(new Fault(s == 0 ? "edge doorway shut on this side" : "edge doorway shut on the other side", p.immutable()));
                }
            }
            if (seen == 0) out.add(new Fault("no way over an edge", at(p, L, side == 1 ? TILE - 1 : 0, 1, side == 3 ? TILE - 1 : 0).immutable()));
        }
        return out;
    }

    /**
     * Looks over a floor that was built some time ago, by nothing but what stands there now: places with no floor under them, no ceiling over them, and gaps one
     * block big in a wall. The plan is long gone, so a small window counts as a gap too: whoever asked has to go and look.
     */
    public static List<Fault> standing(ServerLevel level, int tx, int tz, int y) { return standing(level, tx, tz, y, 0, TILE, false); }

    /** A strip of it, and only where it's loaded. */
    public static List<Fault> standing(ServerLevel level, int tx, int tz, int y, int from, int to) { return standing(level, tx, tz, y, from, to, true); }

    private static List<Fault> standing(ServerLevel level, int tx, int tz, int y, int from, int to, boolean loaded) {
        List<Fault> out = new ArrayList<>();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int ox = tx * TILE, oz = tz * TILE;
        for (int x = Math.max(1, from); x < Math.min(TILE - 1, to); x++)
            for (int z = 1; z < TILE - 1; z++) {
                if (loaded && level.getChunkSource().getChunkNow(ox + x >> 4, oz + z >> 4) == null) continue;
                if (hole(level, p.set(ox + x, y + 2, oz + z)) && hole(level, p.set(ox + x, y + 1, oz + z))) {
                    int down = 0, up = 2;
                    while (down < 40 && hole(level, p.set(ox + x, y - down, oz + z))) down++;
                    while (up < 60 && hole(level, p.set(ox + x, y + up, oz + z))) up++;
                    if (down == 40 && !chute(level, ox + x, oz + z)) out.add(new Fault("no floor", new BlockPos(ox + x, y, oz + z)));
                    if (up == 60) out.add(new Fault("no ceiling", new BlockPos(ox + x, y + 5, oz + z)));
                }
                for (int dy = 1; dy <= 6; dy++) {
                    if (!hole(level, p.set(ox + x, y + dy, oz + z))) continue;
                    if (!paper(level, p.set(ox + x, y + dy + 1, oz + z)) || dy > 1 && !paper(level, p.set(ox + x, y + dy - 1, oz + z))) continue;
                    for (int axis = 0; axis < 2; axis++)
                        if (paper(level, p.set(ox + x + 1 - axis, y + dy, oz + z + axis)) && paper(level, p.set(ox + x - 1 + axis, y + dy, oz + z - axis))) {
                            out.add(new Fault("a gap in a wall (or a very small window)", new BlockPos(ox + x, y + dy, oz + z)));
                            break;
                        }
                }
            }
        return out;
    }

    /** Whether a pit that goes on down is meant to be there. */
    private static boolean chute(ServerLevel level, int x, int z) {
        for (int[] c : net.lal.backrooms.Strata.Chutes.get(level).all()) if (Math.abs(c[0] - x) <= 3 && Math.abs(c[1] - z) <= 3) return true;
        return false;
    }

    private static boolean paper(ServerLevel level, BlockPos p) {
        return BackroomsMod.WALLPAPERS.contains(level.getBlockState(p).getBlock()) || BackroomsMod.BASEBOARDS.contains(level.getBlockState(p).getBlock()) || BackroomsMod.CROWNS.contains(level.getBlockState(p).getBlock());
    }

    /** What was built into the floor afterwards, and has its own walls: stairs, shafts, the crawlspace's hatches. */
    private static boolean[][] skip(ServerLevel level, Layout L) {
        boolean[][] s = new boolean[SIZE][SIZE];
        if (L.stairUp != null) mark(s, L0Build.rect(L.stairUp, -3, 32), 1);
        if (L.stairDown != null) mark(s, L0Build.rect(L.stairDown, -3, 24), 1);
        if (L.staircase != null) mark(s, L0Build.rect(L.staircase, -3, 32), 1);
        for (int[] a : L.stairs) mark(s, L0Build.rect(a, -3, 32), 1);
        for (int[] a : L.atria) mark(s, new int[]{a[0], a[1], a[0] + 11, a[1] + 11}, 1);
        for (int[] c : L.crawl) mark(s, new int[]{c[0], c[1], c[0], c[1]}, 1);
        L0Style.Section sec = L0Style.section(level.getSeed(), L.style, L.tileX, L.tileZ, L.floorIndex);
        for (int side = 0; side < 4; side++)                                   // a wall that only stands until the next section is there: that one looks at it
            if (L.over[side] == L0Plan.NONE) for (int p = 0; p < TILE; p++) s[side == 0 ? 0 : side == 1 ? TILE - 1 : p][side == 2 ? 0 : side == 3 ? TILE - 1 : p] = true;
        if (sec.shaft != null) mark(s, new int[]{sec.shaft[0] - 7, sec.shaft[1] - 7, sec.shaft[0] + 7, sec.shaft[1] + 7}, 1);
        if (L.tear != null) mark(s, new int[]{L.tear[0] - 1, L.tear[1], L.tear[0] + net.lal.backrooms.fisher_mill.TornWay.WIDE - 2, L.tear[1] + net.lal.backrooms.fisher_mill.TornWay.DEEP - 1}, 0);
        if (L.shop != null) mark(s, new int[]{L.shop.x0(), L.shop.z0(), L.shop.x0() + L.shop.w() - 1, L.shop.z0() + L.shop.d() - 1}, 0);
        return s;
    }

    private static void mark(boolean[][] s, int[] m, int by) {
        for (int x = Math.max(0, m[0] - by); x <= Math.min(SIZE - 1, m[2] + by); x++) for (int z = Math.max(0, m[1] - by); z <= Math.min(SIZE - 1, m[3] + by); z++) s[x][z] = true;
    }

    private static BlockPos.MutableBlockPos at(BlockPos.MutableBlockPos p, Layout L, int x, int y, int z) {
        return p.set(L.origin.getX() + x, L.origin.getY() + y, L.origin.getZ() + z);
    }

    private static boolean hole(ServerLevel level, BlockPos p) {
        return level.getBlockState(p).isAir();
    }

    private static void fault(ServerLevel level, List<Fault> out, boolean repair, String what, BlockPos p, BlockState right) {
        out.add(new Fault(what, p.immutable()));
        if (repair) level.setBlock(p, right, Block.UPDATE_CLIENTS | Block.UPDATE_SUPPRESS_DROPS);
    }
}
