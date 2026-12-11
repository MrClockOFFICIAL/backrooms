package net.lal.backrooms.level0;

import java.util.ArrayDeque;

import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.SupplyBoxBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Level 0.11 "Water Damage" (Beta 1.2): Level 0's own rooms, rotting more the further in you go. It is a lower floor
 * (built like the basement, in its place: {@link net.lal.backrooms.Level0Basement}); the way down is the same stair.
 * Each column picks a stage from how far it is (by walking) from the floor's wettest point, the sump, which is put as
 * far from the stair as it will go: 1 Damp at the dry edges, 2 Stripped, 3 Rotten, 4 Flooded in the middle. The stage
 * only follows the walking distance, so it blends and never jumps two at once.
 *
 * <p>First version: walls, floors, ceilings, lights and the water, by stage; supply boxes. Not yet: furniture and
 * clutter, painted arrows, dripping and sounds, the rotten floor above, papers, the title card.
 */
public final class WaterDamage {
    private WaterDamage() {}

    private static final int H = 4;

    /** The stage (1 to 4) a column is in, from its walking distance to the sump. */
    public static int stage(int dist, int max) {
        double f = dist / (double) Math.max(1, max);
        return f < 0.2 ? 4 : f < 0.45 ? 3 : f < 0.72 ? 2 : 1;
    }

    private static int[][] distances(Layout P, boolean[][] open, int sx, int sz) {
        int S = BackroomsGenerator.SIZE;
        int[][] d = new int[S][S];
        for (int[] row : d) java.util.Arrays.fill(row, -1);
        ArrayDeque<int[]> q = new ArrayDeque<>();
        d[sx][sz] = 0;
        q.add(new int[]{sx, sz});
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                int x = c[0] + dir.getStepX(), z = c[1] + dir.getStepZ();
                if (x < 0 || z < 0 || x >= S || z >= S || d[x][z] >= 0 || !open[x][z] || P.airTop[x][z] < 2) continue;
                d[x][z] = d[c[0]][c[1]] + 1;
                q.add(new int[]{x, z});
            }
        }
        return d;
    }

    private static boolean ok(Layout P, int x, int z) {
        return x >= 0 && z >= 0 && x < BackroomsGenerator.SIZE && z < BackroomsGenerator.SIZE && P.airTop[x][z] >= 2;
    }

    private static float noise(long seed, int x, int z) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        return (h >>> 40) / (float) (1 << 24);
    }

    /** Lays the floor into the world; (fx, fz) is the foot of the stair. Returns {lights, supply boxes, deepest stage}. */
    public static int[] place(ServerLevel level, Layout P, RandomSource r, boolean[][] open, int fx, int fz) {
        int S = BackroomsGenerator.SIZE, flags = Block.UPDATE_CLIENTS;
        int B = P.origin.getY(), ox = P.origin.getX(), oz = P.origin.getZ();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        long seed = r.nextLong();
        // the sump: the walkable cell furthest from the stair
        int[][] fromStair = distances(P, open, fx, fz);
        int sx = fx, sz = fz, best = 0;
        for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) if (fromStair[x][z] > best) { best = fromStair[x][z]; sx = x; sz = z; }
        int[][] d = distances(P, open, sx, sz);
        int max = 1;
        for (int[] row : d) for (int v : row) max = Math.max(max, v);

        BlockState air = Blocks.AIR.defaultBlockState(), water = Blocks.WATER.defaultBlockState();
        BlockState plain = BackroomsMod.LEVEL0_WALLPAPER.defaultBlockState(), carpet = BackroomsMod.LEVEL0_CARPET.defaultBlockState();
        BlockState tile = BackroomsMod.LEVEL0_CEILING_TILE.defaultBlockState(), under = BackroomsMod.BASEMENT_CEILING.defaultBlockState();
        int lights = 0, boxes = 0, deepest = 1, sheets = 0;
        for (int x = 0; x < S; x++)
            for (int z = 0; z < S; z++) {
                int a = P.airTop[x][z];
                // a column's stage: its own walking distance, or (for a wall) its nearest walkable neighbour's
                int dd = d[x][z];
                if (dd < 0) for (Direction dir : Direction.Plane.HORIZONTAL) {
                    int nx = x + dir.getStepX(), nz = z + dir.getStepZ();
                    if (nx >= 0 && nz >= 0 && nx < S && nz < S && d[nx][nz] >= 0 && (dd < 0 || d[nx][nz] < dd)) dd = d[nx][nz];
                }
                int st = dd < 0 ? 1 : stage(dd, max);
                if (a > 0) deepest = Math.max(deepest, st);
                float n = 0.7f * noise(seed + 1, x / 3, z / 3) + 0.3f * noise(seed, x, z), room = noise(seed + 5, x / 10, z / 10);
                BlockState floor = switch (st) {
                    case 1 -> n < 0.28f ? WaterBlocks.FLOOR_TERRACOTTA.defaultBlockState() : carpet;
                    case 2 -> WaterBlocks.FLOOR_CONCRETE.defaultBlockState();
                    case 3 -> n < 0.45f ? WaterBlocks.FLOOR_MOSSY.defaultBlockState() : carpet;
                    default -> WaterBlocks.FLOOR_WET.defaultBlockState();
                };
                set(level, p.set(ox + x, B, oz + z), floor, flags);
                for (int dy = 1; dy <= H; dy++) {
                    BlockState s;
                    if (dy <= a) s = air;
                    else s = switch (st) {
                        case 1 -> dy == 1 ? WaterBlocks.DAMP_LOW.defaultBlockState() : dy == 2 ? WaterBlocks.DAMP_HIGH.defaultBlockState() : plain;
                        case 2 -> WaterBlocks.PEELING.defaultBlockState();
                        case 3 -> room < 0.5f ? WaterBlocks.MOULD_PLASTER.defaultBlockState()
                                : dy == 1 ? WaterBlocks.WAINSCOT.defaultBlockState() : WaterBlocks.MOULD_DOTS.defaultBlockState();
                        default -> WaterBlocks.CONCRETE_STAINED.defaultBlockState();
                    };
                    set(level, p.set(ox + x, B + dy, oz + z), s, flags);
                }
                BlockState ceil = switch (st) {
                    case 1 -> n > 0.9f ? WaterBlocks.CEILING_STAINED.defaultBlockState() : tile;
                    case 2 -> WaterBlocks.CEILING_STAINED.defaultBlockState();
                    case 3 -> n > 0.86f ? WaterBlocks.CEILING_JOISTS.defaultBlockState() : WaterBlocks.CEILING_POPCORN.defaultBlockState();
                    default -> WaterBlocks.CEILING_STAINED.defaultBlockState();
                };
                set(level, p.set(ox + x, B + H + 1, oz + z), ceil, flags);
                for (int y = B + H + 2; y < B + net.lal.backrooms.Level0Basement.DEPTH; y++) set(level, p.set(ox + x, y, oz + z), under, flags);

                if (a < H || !open[x][z] || d[x][z] < 0) continue;
                // the water: a film over the whole core, a block or two of it in the sump
                if (st == 4) {
                    boolean deep = d[x][z] <= 2 + (int) (noise(seed + 9, x / 3, z / 3) * 3);
                    if (deep) {
                        set(level, p.set(ox + x, B + 1, oz + z), water, flags);
                        if (d[x][z] <= 1) set(level, p.set(ox + x, B + 2, oz + z), water, flags);
                    } else set(level, p.set(ox + x, B + 1, oz + z), WaterBlocks.FILM.defaultBlockState(), flags);
                }
                // lights: warm and working at the dry edge, fewer and fewer toward the sump
                double alive = switch (st) { case 1 -> 1.0; case 2 -> 0.5; case 3 -> 0.3; default -> 0.12; };
                if (Math.floorMod(x * 3 + z * 5, 7) == 0 && Math.floorMod(x + z * 2, 3) == 0 && noise(seed + 2, x, z) < alive) {
                    set(level, p.set(ox + x, B + H + 1, oz + z), BackroomsMod.LEVEL0_LIGHT.defaultBlockState()
                            .setValue(net.lal.backrooms.LightPanelBlock.STYLE, 1), flags);
                    lights++;
                }
                // a loose sheet on the floor, now and then, in the open (the papers about the people who stayed) [DEFAULT rate]
                if (st <= 3 && noise(seed + 4, x, z) < 0.0004f && level.getBlockState(p.set(ox + x, B + 1, oz + z)).isAir()) {
                    set(level, p, WaterBlocks.PAPER.defaultBlockState(), flags);
                    sheets++;
                }
                // a supply box against a wall, rarely (some would be soaked: not yet)
                if (st <= 3 && noise(seed + 3, x, z) < 0.003f) {
                    for (Direction dir : Direction.Plane.HORIZONTAL)
                        if (P.airTop[x - dir.getStepX()][z - dir.getStepZ()] == 0 && level.getBlockState(p.set(ox + x, B + 1, oz + z)).isAir()) {
                            set(level, p, BackroomsMod.SUPPLY_BOX.defaultBlockState().setValue(SupplyBoxBlock.FACING, dir), flags);
                            boxes++;
                            break;
                        }
                }
            }
        // painted arrows and the things left behind, on the walls of the open cells
        int arrows = 0;
        for (int x = 2; x < S - 2; x++)
            for (int z = 2; z < S - 2; z++) {
                if (P.airTop[x][z] < H || !open[x][z] || d[x][z] < 0 || fromStair[x][z] < 0) continue;
                int st = stage(d[x][z], max);
                for (Direction out : Direction.Plane.HORIZONTAL) {                       // out: from the wall into the room
                    int wx = x - out.getStepX(), wz = z - out.getStepZ();
                    if (P.airTop[wx][wz] != 0) continue;
                    // arrows: the way to the stair up, every so often along the wall (more of them toward the core)
                    float h = noise(seed + 11, x * 7 + out.ordinal(), z * 5);
                    if (h < (st == 4 ? 0.07f : st == 3 ? 0.04f : 0.02f) && level.getBlockState(p.set(ox + x, B + 2, oz + z)).isAir()) {
                        Direction right = out.getCounterClockWise(), left = out.getClockWise();       // the viewer faces the wall
                        int ra = ok(P, x + right.getStepX(), z + right.getStepZ()) ? fromStair[x + right.getStepX()][z + right.getStepZ()] : -1;
                        int la = ok(P, x + left.getStepX(), z + left.getStepZ()) ? fromStair[x + left.getStepX()][z + left.getStepZ()] : -1;
                        boolean toRight = ra >= 0 && (la < 0 || ra <= la);
                        float w = noise(seed + 13, x, z);
                        int variant = w < 0.80f ? (toRight ? 0 : 1) : w < 0.90f ? (toRight ? 1 : 0) : (toRight ? 3 : 2);      // right, wrong, or crossed out the wrong way
                        set(level, p.set(ox + x, B + 2, oz + z), WaterBlocks.ARROW.defaultBlockState()
                                .setValue(net.lal.backrooms.fisher_mill.WallDecalBlock.FACING, out)
                                .setValue(net.lal.backrooms.fisher_mill.WallDecalBlock.VARIANT, variant), flags);
                        arrows++;
                        continue;
                    }
                    // the things left behind
                    float q = noise(seed + 17, x * 3 + out.ordinal(), z * 11);
                    if (!level.getBlockState(p.set(ox + x, B + 1, oz + z)).isAir()) continue;
                    int piece = -1;
                    if (st == 1 && q < 0.012f) piece = q < 0.006f ? HomeBlocks.I_STOOL : HomeBlocks.I_BASKET;
                    else if (st == 3 && q < 0.03f) {
                        int[] kinds = {HomeBlocks.I_ARMCHAIR, HomeBlocks.I_WARDROBE, HomeBlocks.I_BOOKSHELF, HomeBlocks.I_CABINET, HomeBlocks.I_COFFEE, HomeBlocks.I_BASKET};
                        piece = kinds[(int) (q / 0.03f * kinds.length) % kinds.length];
                    }
                    if (piece >= 0) set(level, p, HomeBlocks.state(new int[]{0, 1, 0, net.lal.backrooms.BackroomsGenerator.K_HOME, out.ordinal(), piece, 0}), flags);
                }
            }
        return new int[]{lights, boxes, deepest, arrows};
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state, int flags) {
        level.setBlock(pos, state, flags);
    }

    // ------------------------------------------------------------------ events

    private static final java.util.Map<java.util.UUID, Long> NEXT_ARROW = new java.util.HashMap<>();

    /**
     * The arrows change: every few minutes, while you walk Water Damage, one painted arrow near you (within 24 blocks, behind you or out of your
     * sight) is found pointing the other way when you look again. Never announced.
     */
    public static void events(net.minecraft.server.level.ServerLevel L) {
        long now = L.getGameTime();
        if (now % 40 != 0) return;
        for (net.minecraft.server.level.ServerPlayer p : L.players()) {
            if (p.isSpectator()) continue;
            Long next = NEXT_ARROW.get(p.getUUID());
            if (next == null) { NEXT_ARROW.put(p.getUUID(), now + 3600 + p.getRandom().nextInt(4800)); continue; }
            if (now < next) continue;
            boolean any = turnArrowBehind(L, p);
            NEXT_ARROW.put(p.getUUID(), now + (any ? 3600 + p.getRandom().nextInt(4800) : 600));
        }
    }


    /** Turns one arrow near the player round, if there's one behind them; whether it did. */
    public static boolean turnArrowBehind(net.minecraft.server.level.ServerLevel L, net.minecraft.server.level.ServerPlayer p) {
        BlockPos c = p.blockPosition();
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            net.minecraft.world.phys.Vec3 look = p.getLookAngle();
            boolean any = false;
            for (int dx = -24; dx <= 24 && !any; dx++)
                for (int dz = -24; dz <= 24 && !any; dz++)
                    for (int dy = -2; dy <= 3 && !any; dy++) {
                        BlockState st = L.getBlockState(m.set(c.getX() + dx, c.getY() + dy, c.getZ() + dz));
                        if (!st.is(WaterBlocks.ARROW) || dx * dx + dz * dz < 36) continue;
                        double dot = (dx * look.x + dz * look.z) / Math.sqrt(dx * dx + dz * dz);
                        if (dot > -0.2) continue;                                      // only behind you
                        int v = st.getValue(net.lal.backrooms.fisher_mill.WallDecalBlock.VARIANT);
                        if (v > 1) continue;
                        L.setBlock(m, st.setValue(net.lal.backrooms.fisher_mill.WallDecalBlock.VARIANT, 1 - v), 3);
                        arrowsChanged++;
                        any = true;
                    }
        return any;
    }

    /** How many arrows have been turned round since the game started (for the test). */
    public static int arrowsChanged;
}
