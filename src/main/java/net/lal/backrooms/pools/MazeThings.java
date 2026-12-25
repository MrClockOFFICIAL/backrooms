package net.lal.backrooms.pools;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import net.lal.backrooms.pools.PoolBuilder.Col;
import net.lal.backrooms.pools.PoolMaze.Kind;
import net.lal.backrooms.pools.PoolMaze.Run;
import net.lal.backrooms.pools.PoolMaze.Space;
import net.lal.backrooms.studio.StudioProps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;

import static net.lal.backrooms.pools.DeckLayout.D;

/**
 * What stands, hangs and floats in one region of the maze [22 Dec]: what the enclosed rooms and the one-of-a-kind areas are furnished with, a few objects in most other places, and
 * the little scenes, most of them in dead ends and corners. Worked out once for the whole region from its columns, so it does not matter in which order the cells are built. A thing
 * on a wall has that wall behind it, one on a floor has floor under it, one under water is waterlogged, and nothing solid stands in a doorway or shuts a way.
 */
public final class MazeThings {
    private static final int R = DeckLayout.R, N = PoolMaze.N;

    /** An object that was put down, for the tests: its name, its first block, and which way it faces. */
    public record Placed(String name, BlockPos at, Direction facing, boolean forced) {}

    private final MazeRooms m;
    private final PoolBuilder b;
    private final Random r;
    private final Map<BlockPos, BlockState> out = new LinkedHashMap<>();
    private final Set<Long> kept = new HashSet<>();
    /** Columns nothing solid may stand in: doorways, and what keeps a way open past something else. */
    private final boolean[] keep = new boolean[R * R];
    private final Map<Long, Col> cols = new HashMap<>();
    public final List<Placed> placed = new ArrayList<>();
    /** The scenes that were laid out: which, and where. */
    public final List<String> scenes = new ArrayList<>();
    public int wrong;

    MazeThings(MazeRooms m) {
        this.m = m;
        b = m.b;
        r = new Random(b.hash(m.maze.rx, m.maze.rz, 660));
        doorways();
        for (Run q : m.maze.runs) stretch(q);
        for (Space s : m.maze.spaces) if (s.kind != Kind.STACK) furnish(new Frame(s));
        for (Space s : m.maze.spaces) if (s.kind != Kind.STACK) strew(s);
        passages();
    }

    /** Puts down what belongs to a cell (and on the walls it shares with cells that are already there). */
    void build(int i, int j) {
        for (var e : out.entrySet()) {
            BlockPos p = e.getKey();
            int x = p.getX() - i * 64, z = p.getZ() - j * 64;
            boolean in = x >= 0 && z >= 0 && x < 64 && z < 64;
            if (!in && (x < -1 || z < -1 || x > 64 || z > 64)) continue;
            if (in || b.version(PoolBuilder.cellOf(p.getX()), PoolBuilder.cellOf(p.getZ())) >= 3 && Poolrooms.isDeck(b.level(), PoolBuilder.cellOf(p.getX()), PoolBuilder.cellOf(p.getZ()))) b.put(p.getX(), p.getY(), p.getZ(), e.getValue());
        }
    }

    /** Everything, for the tests. */
    public Map<BlockPos, BlockState> all() {
        return out;
    }

    // ------------------------------------------------------------------ what is where

    private boolean inside(int x, int z) {
        return x >= m.x0 && z >= m.z0 && x < m.x0 + R && z < m.z0 + R;
    }

    private Col col(int x, int z) {
        return cols.computeIfAbsent(((long) x << 32) ^ (z & 0xFFFFFFFFL), k -> b.column(PoolBuilder.MAIN, x, z));
    }

    /** Free: open, nothing of the building's own in it, and nothing put there yet. */
    private boolean free(BlockPos p) {
        if (!inside(p.getX(), p.getZ()) || out.containsKey(p) || kept.contains(p.asLong())) return false;
        Col c = col(p.getX(), p.getZ());
        int y = p.getY();
        return c.open(y) && c.mid == Col.NO_MID && c.fin == null && !(c.step != null && y == c.floor + 1) && !(c.bevel != null && y == c.ceil - 1);
    }

    private boolean wet(BlockPos p) {
        Col c = col(p.getX(), p.getZ());
        return c.kind == Col.OPEN && p.getY() > c.floor && p.getY() <= c.water && p.getY() < c.ceil;
    }

    /** Whether there is a whole block of the building here. */
    private boolean full(BlockPos p) {
        if (!inside(p.getX(), p.getZ())) return false;
        BlockState put = out.get(p);
        if (put != null) return put.is(PoolProps.CASING);
        Col c = col(p.getX(), p.getZ());
        if (c.kind == Col.SOLID) return c.post == null && c.win == null;
        return p.getY() <= c.floor && !c.noFloor || p.getY() >= c.ceil;
    }

    private boolean kept(int x, int z) {
        return keep[(x - m.x0) * R + z - m.z0];
    }

    private void keep(int x, int z) {
        if (inside(x, z)) keep[(x - m.x0) * R + z - m.z0] = true;
    }

    /** Whether a column is on the line between two places of the maze, where the way on may be only a block wide. */
    private boolean threshold(int x, int z) {
        int u = x - m.x0, v = z - m.z0;
        if (!inside(x, z)) return false;
        int o = m.maze.owner[u / 4][v / 4];
        return u % 4 == 0 && (o < 0 || u == 0 || m.maze.owner[u / 4 - 1][v / 4] != o) || v % 4 == 0 && (o < 0 || v == 0 || m.maze.owner[u / 4][v / 4 - 1] != o);
    }

    private void doorways() {
        for (int k = 0; k < R * R; k++) keep[k] = m.way[k];
        for (int a = 0; a < N; a++)
            for (int c = 0; c < N; c++)
                for (int side = 0; side < 4; side++) {
                    int o = m.maze.owner[a][c], p = a + PoolMaze.DX[side], q = c + PoolMaze.DZ[side];
                    boolean in = p >= 0 && q >= 0 && p < N && q < N;
                    if (o == PoolMaze.OLD || in && o >= 0 && m.maze.owner[p][q] == o || m.maze.get(a, c, side) == PoolMaze.WALL) continue;
                    boolean plain = o == PoolMaze.HALL && in && m.maze.owner[p][q] == PoolMaze.HALL && m.maze.get(a, c, side) == PoolMaze.OPEN;
                    if (plain) continue;
                    int dx = PoolMaze.DX[side], dz = PoolMaze.DZ[side];
                    for (int d = o == PoolMaze.HALL ? -1 : 0; d <= 2; d++)                        // (a passage's node is kept clear from side to side: it has a screen in it)
                        for (int t = -1; t <= 1; t++) keep(m.x0 + a * 4 + 2 + dx * d + (dx == 0 ? t : 0), m.z0 + c * 4 + 2 + dz * d + (dz == 0 ? t : 0));
                }
    }

    // ------------------------------------------------------------------ putting things down

    private boolean place(String name, BlockPos at, Direction f) {
        return place(name, at, f, false, false);
    }

    /** Freestanding, on a ledge or a table, or strung in the air: where it is told. */
    private boolean force(String name, BlockPos at, Direction f) {
        return place(name, at, f, true, false);
    }

    private boolean place(String name, BlockPos at, Direction f, boolean force, boolean on) {
        StudioProps.Spec s = PoolProps.spec(name);
        String g = s.group();
        boolean wall = g.equals("wall"), back = wall || g.equals("wall0"), afloat = g.equals("float");
        for (StudioProps.Part q : s.parts()) {
            BlockPos p = at.offset(StudioProps.offset(q, f));
            if (!free(p)) return false;
            if (force) continue;
            if (back && !full(p.relative(f.getOpposite()))) return false;
            if (wall) continue;
            if (s.solid() && (kept(p.getX(), p.getZ()) || threshold(p.getX(), p.getZ()))) return false;
            if (q.y() != 0) continue;
            if (afloat ? wet(p) || !wet(p.below()) : g.equals("sunk") != wet(p) || !full(p.below())) return false;
        }
        for (int k = 0; k < s.parts().size(); k++) {
            BlockPos p = at.offset(StudioProps.offset(s.parts().get(k), f));
            BlockState st = PoolProps.state(name, f, k, wet(p));
            out.put(p, on ? st.setValue(PoolProps.Prop.ON, true) : st);
            if (s.solid() && !force) {                                                       // the next column out stays open, so there is a way past
                keep(p.getX() + f.getStepX(), p.getZ() + f.getStepZ());
                for (Direction d : Direction.Plane.HORIZONTAL) if (!full(p.relative(d)) && full(p.relative(d.getOpposite()))) keep(p.getX() + d.getStepX(), p.getZ() + d.getStepZ());
            }
        }
        placed.add(new Placed(name, at.immutable(), f, force));
        return true;
    }

    /** One of the older fittings, on a wall. */
    private boolean fitting(Block k, BlockPos p, Direction f) {
        if (!free(p) || wet(p) || !full(p.relative(f.getOpposite()))) return false;
        BlockState s = k.defaultBlockState();
        out.put(p, s.hasProperty(HorizontalDirectionalBlock.FACING) ? s.setValue(HorizontalDirectionalBlock.FACING, f) : s);
        return true;
    }

    private String clock() {
        return "clock_" + (1 + r.nextInt(6));
    }

    private Direction any() {
        return Direction.Plane.HORIZONTAL.getRandomDirection(net.minecraft.util.RandomSource.create(r.nextLong()));
    }

    /** Out of the wall beside a column, if there is one, else any way. */
    private Direction fromWall(BlockPos p) {
        List<Direction> l = new ArrayList<>();
        for (Direction d : Direction.Plane.HORIZONTAL) if (full(p.relative(d))) l.add(d.getOpposite());
        return l.isEmpty() ? null : l.get(r.nextInt(l.size()));
    }

    // ------------------------------------------------------------------ a room in its own terms

    /** A room's own directions: u along its long way, v across, y from the walking height of the deck. */
    private final class Frame {
        final Space s;
        final int L, W, bx, bz;
        final boolean ax;

        Frame(Space s) {
            this.s = s;
            ax = s.alongX;
            L = ax ? s.wide() : s.deep();
            W = ax ? s.deep() : s.wide();
            bx = m.x0 + s.a * 4 + 1;
            bz = m.z0 + s.b * 4 + 1;
        }

        BlockPos at(int u, int v, int y) {
            return new BlockPos(bx + (ax ? u : v), D + y, bz + (ax ? v : u));
        }

        final Direction up() {
            return ax ? Direction.EAST : Direction.SOUTH;                                  // +u
        }

        final Direction across() {
            return ax ? Direction.SOUTH : Direction.EAST;                                  // +v
        }

        void put(int u, int v, int y, BlockState s) {
            out.put(at(u, v, y), s);
        }

        /** Along the wall at this v or its neighbours, as near to u as it goes. */
        boolean near(String n, int u, int v, int y, Direction f) {
            for (int k = 0; k < 7; k++) if (place(n, at(u + (k % 2 == 0 ? k / 2 : -k / 2 - 1), v, y), f)) return true;
            return false;
        }
    }

    private void furnish(Frame q) {
        Space s = q.s;
        int L = q.L, W = q.W;
        Direction pu = q.up(), nu = pu.getOpposite(), pv = q.across(), nv = pv.getOpposite();
        switch (s.kind) {
            case SHOWERS, SHOWER_HALL -> {
                boolean hall = s.kind == Kind.SHOWER_HALL;
                for (int k = 0; k * 4 + 1 < L; k++)
                    for (int side = 0; side < 2; side++) {
                        int v = side == 0 ? 0 : W - 1;
                        Direction f = side == 0 ? pv : nv;
                        boolean run = hall || r.nextInt(8) == 0;
                        if (hall && k * 4 + 5 > L && side == 1) continue;                      // (the last bay has none)
                        place("shower", q.at(k * 4 + 1, v, 1), f, false, run);
                        if (r.nextInt(3) == 0) place(r.nextBoolean() ? "soap" : "grab_rail", q.at(k * 4 + (r.nextBoolean() ? 0 : 2), v, 1), f);
                    }
                if (!hall && r.nextBoolean()) place("sign_shower", q.at(0, W / 2, 1), pu);
            }
            case LOCKERS -> {
                for (int v = 3; v < W; v += 4) {
                    int shut = r.nextInt(3), gap = 1 + 4 * (1 + r.nextInt(Math.max(1, L / 4 - 1)));   // one end shut or neither, and a way through somewhere
                    for (int u = 0; u < L; u++) {
                        if (u == 0 && shut != 1 || u == L - 1 && shut != 2 || Math.abs(u - gap) < 1) continue;
                        lockers(q, u, v, u % 9 == 4, r.nextBoolean() ? pv : nv, 3);
                    }
                }
                for (int k = 0; k < 2; k++) force("bench", q.at(5 + 4 * r.nextInt(2), 1 + 4 * k, 0), pv);
            }
            case LOCKER_LABYRINTH -> {
                MazeKinds.Grid g = m.grid(s, (L + 1) / 4, (W + 1) / 4, 0.12);
                for (int u = 0; u < L; u++)
                    for (int v = 0; v < W; v++) {
                        boolean au = (u & 3) == 3, av = (v & 3) == 3;
                        if (!au && !av || g.gap(u, v, false) && !(u * 31 + v * 17 + s.salt % 100 > 0 && (u / 4 * 7 + v / 4 * 5 + (au ? 1 : 0)) % 4 == 0 && !g.gap(u, v, true))) continue;
                        Direction f = au && !av ? r.nextBoolean() ? pu : nu : av && !au ? r.nextBoolean() ? pv : nv : any();
                        lockers(q, u, v, r.nextInt(14) == 0 || g.gap(u, v, false), f, 4);
                    }
                for (int u = 1; u < L; u += 4) for (int v = 1; v < W; v += 4) if (r.nextInt(6) == 0) force("bench", q.at(u, v, 0), r.nextBoolean() ? pu : pv);
            }
            case CUBICLES -> {
                MazeKinds.Grid g = m.grid(s, (L + 1) / 4, (W + 1) / 4, 0.25);
                for (int u = 1; u < L; u++)
                    for (int v = 1; v < W; v++) {
                        boolean au = (u & 3) == 3, av = (v & 3) == 3;
                        if (au == av || !g.gap(u, v, true)) continue;
                        if (r.nextInt(3) != 0) door(q.at(u, v, 0), au ? r.nextBoolean() ? pu : nu : r.nextBoolean() ? pv : nv, false);
                    }
                for (int a = 0; a * 4 < L; a++)
                    for (int c = 0; c * 4 < W; c++) {
                        int u = a * 4 + 1, v = c * 4 + 1;
                        if (r.nextInt(3) == 0) wallAround(q.at(u, v, 1), "hooks", "hooks_towel", "hooks_bag", "mirror");
                        if (r.nextInt(4) == 0) small(q.at(u, v, 0), 1, "flip_flops", "shoes", "towel_heap", "bottle", "can", "towel_folded");
                    }
            }
            case VESTIBULE -> {
                Direction f = r.nextBoolean() ? pv : nv;
                int v = f == pv ? 0 : W - 1;
                q.near("tile_bench", L / 2, v, 0, f);
                q.near(pick("hooks", "hooks", "hooks_towel", "hooks_bag"), L / 2, v, 1, f);
            }
            case STAIRWELL -> {
                place("lamp", q.at(L / 2, 0, 4), pv);
                if (r.nextInt(3) == 0) place("sign_run", q.at(0, W / 2, 1), pu);
            }
            case PUMPS -> {
                for (int k = 0; k < 4; k++) {
                    int u = 1 + r.nextInt(L - 2), v = r.nextBoolean() ? 0 : W - 1;
                    q.near(pick("small_pump", "filter_tank", "small_pump", "chlorine_drum"), u, v, 0, v == 0 ? pv : nv);
                }
                for (int u = 0; u < L; u++) for (int v : new int[]{0, W - 1}) if (r.nextInt(3) != 0) place("pipe_wall", q.at(u, v, 3), v == 0 ? pv : nv);
                for (int v = 0; v < W; v++) for (int u : new int[]{0, L - 1}) if (r.nextInt(3) == 0) place("pipes", q.at(u, v, 1), u == 0 ? pu : nu);
                fitting(PoolBlocks.PUMP_PANEL, q.at(L / 2, 0, 1), pv);
                fitting(PoolBlocks.PUMP_PANEL, q.at(L / 2 + 1, W - 1, 1), nv);
                place("emergency_stop", q.at(L / 2 - 1, 0, 1), pv);
            }
            case PLUNGE -> {
                q.near("depth_m", L / 2, 0, 1, pv);
                if (r.nextBoolean()) q.near(pick("sign_deep", "sign_dive", "life_ring"), L / 2, W - 1, 1, nv);
                place("underwater_light", q.at(L / 2, 1, -3), pv);
            }
            case PUMP_HEART -> pumpHeart(q, pu, nu, pv, nv);
            case CISTERN -> {
                for (int u = 6; u < L; u += 12) for (int v = 15; v < W; v += 12) {                      // the grates, high above, with the light over them
                    q.put(u, v, MazeKinds.M + 7 - D, PoolProps.state("grating", pu, 0, false));
                    for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) if (v + d[1] < W) q.put(u + d[0], v + d[1], MazeKinds.M + 7 - D, PoolProps.BARE.defaultBlockState());
                }
                for (int k = 0; k < 4; k++) sink(q.at(r.nextInt(L), 9 + r.nextInt(W - 10), MazeKinds.M - D), "coin", "key", "drain_cover");
            }
            case TUBE_MAZE -> {
                for (int k = 0; k < 3; k++) small(q.at(2 + 4 * r.nextInt(L / 4), 9 + 4 * r.nextInt((W - 8) / 4), MazeKinds.M + 1 - D), 1, "duck", "goggles", "toys");
            }
            case OVERFLOW -> {
                for (int u = 4; u <= L - 5; u++) {                                                 // over the weir, down the side of the trench
                    boolean still = b.stack != null;                                               // (falling water that cannot run, on the six floors)
                    q.put(u, 4, 0, still ? FloorBlocks.fall(FloorBlocks.Fall.Part.FILM) : Blocks.WATER.defaultBlockState().setValue(BlockStateProperties.LEVEL, 1));
                    for (int y = -1; y > -3; y--) q.put(u, 4, y, still ? FloorBlocks.fall(FloorBlocks.Fall.Part.COLUMN) : Blocks.WATER.defaultBlockState().setValue(BlockStateProperties.LEVEL, 8));
                    if (u % 8 == 4) q.put(u, 6, 1, PoolStyle.SKY.get(3).defaultBlockState().setValue(PoolStyle.FACE, nv));
                }
                for (int u = 6; u < L - 5; u += 7) place("grille", q.at(u, 0, -2), pv);
            }
            case VIEWING_GALLERY -> {
                for (int u = 1; u < L - 1; u++) for (int y = 0; y < 3; y++) q.put(u, 3, y, PoolStyle.GLASS.defaultBlockState());
                for (int u = 3; u < L - 2; u += 5) place("underwater_light", q.at(u, W - 2, -3), nv);
                q.near("hatch", L / 2, W - 2, -5, nv);
                sink(q.at(L / 3, 6, -5), "goggles_sunk", "key");
                force("bench", q.at(L / 2, 0, 0), pv);
            }
            case STEAM -> {
                for (int a = 0; a * 4 < L; a++)
                    for (int c = 0; c * 4 < W; c++) {
                        BlockPos p = q.at(a * 4 + 1, c * 4 + 1, 0);
                        for (Direction d : Direction.Plane.HORIZONTAL) if (full(p.relative(d, 2)) && r.nextInt(3) != 0) {
                            for (int t = -1; t <= 1; t++) place(r.nextInt(12) == 0 ? "tile_bench_towel" : "tile_bench", p.relative(d).relative(d.getClockWise(), t), d.getOpposite());
                            break;
                        }
                    }
            }
            case LOST_PROPERTY -> {
                for (int u = 0; u < L - 3; u++) force("counter", q.at(u, 5, 0), nv);
                force("logbook", q.at(2, 5, 1), nv);
                place("sign_staff", q.at(L - 1, 7, 1), nu);
                for (int u = 0; u < L; u += 2) place("shelf", q.at(u, W - 1, 0), nv);
                for (int v = 7; v < W - 1; v += 2) place(r.nextBoolean() ? "shelf" : "bin", q.at(0, v, 0), pu);
                for (int k = 0; k < 3; k++) {
                    BlockPos p = q.at(3 + 2 * k, 7, 0);
                    if (free(p) && k != 1) out.put(p, PoolBlocks.LOST_PROPERTY.defaultBlockState());
                    else place("bin", p, nv);
                }
                q.near("bench", 3, 0, 0, pv);
                small(q.at(L - 2, 7, 0), 2, "phone");
                small(q.at(L / 2, 8, 0), 3, "shoes", "swim_bag", "goggles", "towel_folded", "backpack", "duck");
            }
            case CLOCK_ROOM -> {
                for (int y = 0; y < 4; y++)
                    for (int k = 0; k < L; k++) {
                        place(clock(), q.at(k, 0, y), pv);
                        place(clock(), q.at(k, W - 1, y), nv);
                    }
                for (int y = 0; y < 4; y++) for (int k = 1; k < W - 1; k++) {
                    place(clock(), q.at(0, k, y), pu);
                    place(clock(), q.at(L - 1, k, y), nu);
                }
            }
            case FLOODED_STAIR -> {
                q.near("depth_m", 4, 0, 0, pv);
                q.near("depth_ft", L - 5, W - 1, 0, nv);
                place("grab_rail", q.at(5, 0, -3), pv);
                place("sign_deep", q.at(3, W - 1, 0), nv);
            }
            case TILE_STORE -> {
                for (int u = L / 2; u < L; u++) for (int y = 0; y < 5; y++) if (y < 2 + (u * 7 % 3) - (u - L / 2) / 3) wallBlock(q.at(u, W, y), PoolStyle.TILE.defaultBlockState());   // half a wall of tile
                for (int k = 0; k < 7; k++) {
                    int u = 1 + r.nextInt(L - 2), v = r.nextInt(2) == 0 ? 0 : W - 1;
                    if (q.near("tile_boxes", u, v, 0, v == 0 ? pv : nv) && r.nextBoolean()) {
                        BlockPos p = placed.getLast().at();
                        force("tile_boxes", p.above(), pv);
                    }
                }
                q.near("grout_bucket", L / 2 + 2, W - 1, 0, nv);
                q.near("tile_cutter", L / 2 + 4, W - 2, 0, nv);
                q.near("step_ladder", L / 2 - 1, W - 1, 0, nv);
                q.near("grout_bucket", 2, 0, 0, pv);
            }
            case QUIET_ROOM -> {
                q.near("cot", 2, W - 1, 0, nv);
                q.near("medicine_cabinet", L - 1, 0, 0, pv);
                if (!place("sink", q.at(0, 2, 0), pu)) q.near("sink", 1, 0, 0, pv);
                fitting(PoolBlocks.FIRST_AID, q.at(L - 1, W / 2, 1), nu);
            }
            case ROPE_ROOM -> {
                for (int u = 0; u < L; u++) for (int v = 0; v < W; v++) for (int y = 0; y < 3; y++) {
                    boolean x = (v * 5 + y * 3) % 7 < 2, z = (u * 3 + y * 5) % 7 < 2;
                    if (x || z) force("lane_rope", q.at(u, v, y), x && (!z || (u + v) % 2 == 0) ? pv : pu);
                }
            }
            case DIVING_BELL -> bell(q, pv, nv);
            case NURSERY -> {
                MazeKinds.Grid g = m.grid(s, (L + 1) / 4, (W + 1) / 4, 0.25);
                for (int u = 0; u < L; u++) for (int v = 0; v < W; v++) {
                    boolean au = (u & 3) == 3, av = (v & 3) == 3;
                    if (au != av && !g.gap(u, v, true) && ((au ? v : u) & 3) == 1) q.put(u, v, 1, PoolProps.ANIMALS.get(r.nextInt(4)).defaultBlockState());
                }
                for (int u = 1; u < L; u += 4) { wallBlock(q.at(u, -1, 1), PoolProps.ANIMALS.get(r.nextInt(4)).defaultBlockState()); wallBlock(q.at(u, W, 1), PoolProps.ANIMALS.get(r.nextInt(4)).defaultBlockState()); }
                for (int k = 0; k < 6; k++) {
                    BlockPos p = q.at(1 + 4 * r.nextInt((L + 1) / 4), 1 + 4 * r.nextInt((W + 1) / 4), 0);
                    if (!place("duck", p, any())) small(p, 1, "toys", "flip_flops", "towel_folded");
                }
            }
            case GUARD_OFFICE -> {
                for (int u = 2; u < L - 2; u++) for (int y = 0; y < 3; y++) if (y > 0) q.put(u, 6, y, PoolStyle.GLASS.defaultBlockState());
                int u0 = L / 2 - 1;
                for (int k = 0; k < 6; k++) {                                                 // under the window, facing the room
                    int u = u0 + (k % 2 == 0 ? k / 2 : -k / 2 - 1);
                    if (!place("desk", q.at(u, 5, 0), nv)) continue;
                    BlockPos one = q.at(u, 5, 0);
                    BlockPos two = one.offset(StudioProps.offset(PoolProps.spec("desk").parts().get(1), nv));
                    force("logbook", one.above(), nv);
                    force("radio", two.above(), nv);
                    force("chair", one.relative(nv), pv);
                    break;
                }
                q.near("whistle_hook", L - 2, 5, 1, nv);
                place("whistle_hook", q.at(L - 1, 3, 1), nu);
                fitting(PoolBlocks.FIRST_AID, q.at(L - 1, 4, 1), nu);
                place("rules", q.at(0, 4, 1), pu);
                place("rescue_hook", q.at(L / 2, 0, 1), pv);
                place(clock(), q.at(1, 0, 1), pv);
                q.near("locker", L - 2, 0, 0, pv);
                place("underwater_light", q.at(3, W - 2, -2), nv);
                place("life_ring", q.at(L / 2, W - 2, 1), nv);
            }
            case DRAIN_CHAPEL -> {
                for (int u = L - 8; u <= L - 2; u++) for (int v = 0; v < W; v++)
                    if (Math.hypot(u - (L - 5), v - W / 2) <= 2.6) q.put(u, v, -1, PoolProps.state("grating", pu, 0, false));
                for (int u = 4; u < L - 8; u += 3) for (int side = -1; side <= 1; side += 2) for (int t = 2; t <= 3; t++) place("tile_bench", q.at(u, W / 2 + side * t, 0), pu, true, false);
                place("lamp", q.at(L - 1, W / 2 - 3, 3), nu);
                place("lamp", q.at(L - 1, W / 2 + 3, 3), nu);
            }
            case ENDLESS_BENCH -> {
                for (int u = 2; u < L - 2; u++) place(u % 9 == 6 ? "tile_bench_towel" : "tile_bench", q.at(u, 2, 0), nv, true, false);
            }
            default -> {}
        }
    }

    /** One place in a row of lockers: a locker, its top built in up to the ceiling; or an open one. */
    private void lockers(Frame q, int u, int v, boolean open, Direction f, int high) {
        BlockPos p = q.at(u, v, 0);
        if (kept(p.getX(), p.getZ()) || !force(open ? "locker_open" : "locker", p, f)) return;
        for (int y = 2; y < high; y++) if (free(p.above(y)) || out.get(p.above(y)) == null) out.put(p.above(y), PoolStyle.TILE.defaultBlockState());
    }

    /** A block of the building's own wall, in something else. */
    private void wallBlock(BlockPos p, BlockState s) {
        if (full(p) && inside(p.getX(), p.getZ()) && col(p.getX(), p.getZ()).kind == Col.SOLID) out.put(p, s);
    }

    private void door(BlockPos p, Direction f, boolean one) {
        BlockState s = (one ? PoolProps.DOOR_ONEWAY : PoolProps.DOOR).defaultBlockState().setValue(DoorBlock.FACING, f);
        out.put(p, s);
        out.put(p.above(), s.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    private void pumpHeart(Frame q, Direction pu, Direction nu, Direction pv, Direction nv) {
        int c = q.L / 2, k = q.W / 2;
        BlockState casing = PoolProps.CASING.defaultBlockState(), grate = PoolProps.state("grating", pu, 0, false), thick = PoolStyle.plan(PoolStyle.Plan.COLUMN_FAT).defaultBlockState();
        for (int u = -4; u <= 4; u++) for (int v = -4; v <= 4; v++) {
            double far = Math.hypot(u, v);
            for (int y = 0; y < 13; y++) {
                double wide = y == 0 || y == 4 || y == 8 ? 3.9 : y < 9 ? 3.3 : y < 11 ? 2.3 : 1.2;
                if (far <= wide) q.put(c + u, k + v, y, casing);
            }
        }
        for (int[] d : new int[][]{{-7, -7}, {7, -7}, {-7, 7}, {7, 7}}) for (int y = 0; y < 13; y++) if (!kept(q.at(c + d[0], k + d[1], 0).getX(), q.at(c + d[0], k + d[1], 0).getZ())) q.put(c + d[0], k + d[1], y, thick);      // pipes as thick as pillars
        for (int lvl = 0; lvl < 3; lvl++)
            for (int u = -5; u <= 5; u++) for (int v = -5; v <= 5; v++) if (Math.max(Math.abs(u), Math.abs(v)) == 5) q.put(c + u, k + v, 2 + 3 * lvl, grate);
        // a ladder up a wall, and a way across from it at each height
        for (int side = 0; side < 4; side++) {
            boolean au = side < 2;
            int s = side % 2 == 0 ? -1 : 1, end = au ? c : k;
            BlockPos foot = q.at(au ? c + s * end : c, au ? k : k + s * end, 0);
            Direction out1 = au ? s < 0 ? pu : nu : s < 0 ? pv : nv;
            if (kept(foot.getX(), foot.getZ()) || !full(foot.relative(out1.getOpposite()))) continue;
            for (int y = 0; y < 9; y++) out.put(foot.above(y), PoolBlocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, out1));
            for (int lvl = 0; lvl < 3; lvl++) for (int t = 6; t < end; t++) q.put(au ? c + s * t : c, au ? k : k + s * t, 2 + 3 * lvl, grate);
            break;
        }
        for (int u = 1; u < q.L - 1; u++) {
            if (r.nextInt(3) != 0) place("pipe_wall", q.at(u, 0, 4), pv);
            if (r.nextInt(3) != 0) place("pipe_wall", q.at(u, q.W - 1, 7), nv);
        }
        for (int t = 0; t < 4; t++) {
            fitting(PoolBlocks.PUMP_PANEL, q.at(2 + r.nextInt(q.L - 4), 0, 1), pv);
            fitting(PoolBlocks.PUMP_PANEL, q.at(0, 2 + r.nextInt(q.W - 4), 1), pu);
        }
        place("emergency_stop", q.at(q.L - 1, k - 2, 1), nu);
    }

    /** A bell of air on the bottom of the pool: in from under its rim. */
    private void bell(Frame q, Direction pv, Direction nv) {
        int c = q.L / 2, k = q.W / 2, F = MazeKinds.BELL - D;
        BlockState casing = PoolProps.CASING.defaultBlockState(), glass = PoolStyle.GLASS.defaultBlockState();
        for (int u = -2; u <= 2; u++)
            for (int v = -2; v <= 2; v++) {
                int far = Math.max(Math.abs(u), Math.abs(v));
                boolean corner = Math.abs(u) == 2 && Math.abs(v) == 2;
                for (int y = F + 3; y <= F + 6; y++)
                    q.put(c + u, k + v, y, far == 2 ? !corner && (u == 0 || v == 0) && (y == F + 4 || y == F + 5) ? glass : casing : Blocks.AIR.defaultBlockState());
                q.put(c + u, k + v, F + 7, casing);
                if (far < 2 && v == 1) q.put(c + u, k + v, F + 2, casing);                          // a ledge, for the bench
            }
        for (int u = -1; u <= 1; u++) bellThing(q.at(c + u, k + 1, F + 3), u == 0 ? "tile_bench_towel" : "tile_bench", nv);
        bellThing(q.at(c - 1, k, F + 5), "lamp", q.up());
        for (int[] d : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) for (int y = F + 1; y <= F + 2; y++) q.put(c + d[0], k + d[1], y, casing);     // its legs
        place("depth_m", q.at(c, 0, 1), pv);
        q.near("sign_deep", c + 2, 0, 1, pv);
        sink(q.at(3, 3, F + 1), "coin", "goggles_sunk");
    }

    private void bellThing(BlockPos p, String n, Direction f) {
        out.put(p, PoolProps.state(n, f, 0, false));
        placed.add(new Placed(n, p, f, true));
    }

    private void stretch(Run q) {
        int len = q.n() * 4;
        Direction f = q.alongX() ? Direction.EAST : Direction.SOUTH, side = q.alongX() ? Direction.SOUTH : Direction.EAST;
        BlockPos o = new BlockPos(m.x0 + q.a() * 4, D, m.z0 + q.b() * 4);
        java.util.function.BiFunction<Integer, Integer, BlockPos> at = (i, t) -> o.relative(f, i).relative(side, t);
        for (int i = 0; i < len; i++) for (int t = 1; t <= 3; t++) {                               // nothing else goes in one
            BlockPos p = at.apply(i, t);
            keep(p.getX(), p.getZ());
        }
        switch (q.way()) {
            case LOW -> {
                if (!MazeKinds.crouch(q)) return;
                BlockState slab = PoolStyle.slab(PoolStyle.TILE).defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE, SlabType.TOP);
                for (int i = 3; i <= len - 4; i++) for (int t = 1; t <= 3; t++) out.put(at.apply(i, t).above(), slab);
            }
            case CATWALK -> {
                for (int i = 1; i < len - 1; i++) force("grating", at.apply(i, 2).below(), f);
                for (int i = 1; i < len - 1; i++) for (int t : new int[]{1, 3}) {
                    Direction in = t == 1 ? side : side.getOpposite();
                    if (r.nextInt(4) != 0) place("pipe_wall", at.apply(i, t).above(2), in);
                    else if (r.nextInt(6) == 0) fitting(PoolBlocks.PUMP_PANEL, at.apply(i, t).above(), in);
                }
            }
            case SWIM -> {
                for (int i : new int[]{2, len - 3}) place("underwater_light", at.apply(i, 1).below(3), side);
                place("depth_m", at.apply(2, 3).above(), side.getOpposite());
            }
            case SHUT -> door(at.apply(4, 2), q.flip() ? f.getOpposite() : f, true);
            default -> {}
        }
    }

    // ------------------------------------------------------------------ a few things in most places

    private String pick(String... n) {
        return n[r.nextInt(n.length)];
    }

    private void wallAround(BlockPos p, String... names) {
        for (int t = 0; t < 4; t++) {
            Direction d = any();
            for (int k = 0; k < 3; k++) if (full(p.relative(d, k + 1))) {
                if (place(pick(names), p.relative(d, k), d.getOpposite())) return;
                break;
            }
        }
    }

    /** One of these on the floor within so many columns, against a wall if there is one. */
    private boolean small(BlockPos p, int far, String... names) {
        String n = pick(names);
        for (int t = 0; t < 14; t++) {
            BlockPos q = p.offset(r.nextInt(2 * far + 1) - far, 0, r.nextInt(2 * far + 1) - far);
            if (!inside(q.getX(), q.getZ())) continue;
            Col c = col(q.getX(), q.getZ());
            if (c.kind != Col.OPEN || Math.abs(c.floor + 1 - p.getY()) > 1) continue;
            q = new BlockPos(q.getX(), c.floor + 1, q.getZ());
            Direction f = fromWall(q);
            if (PoolProps.spec(n).solid() && f == null) continue;                              // (something you bump into stands at the side)
            if (place(n, q, f == null ? any() : f)) return true;
        }
        return false;
    }

    private void sink(BlockPos p, String... names) {
        for (int t = 0; t < 8; t++) {
            BlockPos q = p.offset(r.nextInt(5) - 2, 0, r.nextInt(5) - 2);
            if (inside(q.getX(), q.getZ()) && col(q.getX(), q.getZ()).kind == Col.OPEN && place(pick(names), new BlockPos(q.getX(), col(q.getX(), q.getZ()).floor + 1, q.getZ()), any())) return;
        }
    }

    private static final String[] WALL = {"clock", "clock", "clock", "thermometer", "telephone", "life_ring", "life_ring", "rescue_hook", "extinguisher", "extinguisher", "emergency_stop", "vent", "vent", "pipes", "pipe_wall",
            "soap", "paper_towels", "mirror", "hooks", "hooks_towel", "hooks_bag", "lamp", "lamp", "depth_m", "depth_ft", "rules", "sign_dive", "sign_run", "sign_shower", "sign_deep", "sign_staff", "noticeboard",
            "grab_rail", "photo", "tap", "sink", "first_aid", "speaker", "dryer"},
            FLOOR = {"noodles", "noodle_rack", "kickboards", "kickboard_rack", "flip_flops", "shoes", "towel_heap", "towel_folded", "bottle", "can", "swim_bag", "goggles", "toys", "wet_floor_sign", "cone", "mop_bucket",
                    "pool_robot", "hose_reel", "chlorine_drum", "chairs_stacked", "chair", "starting_block", "lane_rope_reel", "cover_roller", "plant", "plant", "vending", "barrier", "step_ladder", "laundry_cart", "radio", "bench", "bench"};

    private boolean hang(BlockPos p, Direction f) {
        String n = pick(WALL);
        return switch (n) {
            case "clock" -> place(clock(), p, f);
            case "first_aid" -> fitting(PoolBlocks.FIRST_AID, p, f);
            case "speaker" -> fitting(PoolBlocks.SPEAKER, p.above(), f);
            case "dryer" -> fitting(PoolBlocks.HAND_DRYER, p, f);
            case "sink" -> place(n, p.below(), f);
            default -> place(n, p, f);
        };
    }

    /** How many of something there are, on average n. */
    private int count(double n) {
        int k = (int) n;
        return k + (r.nextDouble() < n - k ? 1 : 0);
    }

    private void strew(Space s) {
        if (s.kind.unique()) return;
        int w = s.wide(), d = s.deep(), bx = m.x0 + s.a * 4 + 1, bz = m.z0 + s.b * 4 + 1;
        boolean big = s.kind == Kind.HALL || s.kind == Kind.GREAT, tiny = s.kind.small() || s.kind == Kind.JUNCTION;
        double k = (big ? m.density[2] : m.density[0]) * (s.kind == Kind.GREAT ? 2.5 : 1);
        if (s.kind == Kind.JUNCTION) k *= 0.25;                                               // (they are all alike: what little there is, is a mark to go by)
        List<int[]> edge = new ArrayList<>(), all = new ArrayList<>();
        for (int x = bx; x < bx + w; x++) for (int z = bz; z < bz + d; z++) if (col(x, z).kind == Col.OPEN) {
            all.add(new int[]{x, z});
            for (Direction f : Direction.Plane.HORIZONTAL) if (col(x + f.getStepX(), z + f.getStepZ()).kind == Col.SOLID) edge.add(new int[]{x, z, f.getOpposite().get2DDataValue()});
        }
        if (edge.isEmpty()) return;
        int hung = count(k * (tiny ? 0.8 : 2.5)), stood = count(k * (tiny ? 0.5 : 1.6)), swum = count(k * 1.4);
        for (int t = 0; t < 40 && hung > 0; t++) {
            int[] q = edge.get(r.nextInt(edge.size()));
            Col c = col(q[0], q[1]);
            Direction f = Direction.from2DDataValue(q[2]);
            if (c.water != Integer.MIN_VALUE && c.water - c.floor >= 2) {
                if (r.nextInt(3) == 0 ? place("skimmer_opening", new BlockPos(q[0], c.water, q[1]), f) : place("underwater_light", new BlockPos(q[0], c.floor + 1 + r.nextInt(c.water - c.floor), q[1]), f)) hung--;
            } else if (c.ceil - c.floor >= 4 && hang(new BlockPos(q[0], c.floor + 2 + (c.water > c.floor ? 1 : 0), q[1]), f)) hung--;
        }
        for (int t = 0; t < 30 && stood > 0; t++) {
            int[] q = r.nextInt(4) == 0 ? all.get(r.nextInt(all.size())) : edge.get(r.nextInt(edge.size()));
            if (small(new BlockPos(q[0], col(q[0], q[1]).floor + 1, q[1]), 0, FLOOR)) stood--;
        }
        for (int t = 0; t < 30 && swum > 0; t++) {
            int[] q = all.get(r.nextInt(all.size()));
            Col c = col(q[0], q[1]);
            if (c.water == Integer.MIN_VALUE || c.water <= c.floor || c.ceil - c.water < 3) continue;
            BlockPos top = new BlockPos(q[0], c.water + 1, q[1]);
            boolean ok;
            if (r.nextInt(2) == 0) ok = place(pick("coin", "coin", "goggles_sunk", "key", "drain_cover", "drain_cover"), new BlockPos(q[0], c.floor + 1, q[1]), any());
            else if (r.nextInt(3) == 0) {
                ok = free(top) && wet(top.below());
                if (ok) out.put(top, (r.nextBoolean() ? PoolBlocks.BALL_RED : PoolBlocks.BALL_BLUE).defaultBlockState());
            } else ok = place(pick("noodle_adrift", "ring_adrift", "duck"), top, any());
            if (ok) swum--;
        }
        // a scene: in a closet more often than not, else in a corner
        double u = r.nextDouble();
        if (u < m.density[3] * (s.kind == Kind.CLOSET ? 1.2 : big ? 0.3 : s.kind == Kind.JUNCTION ? 0.05 : tiny ? 0.25 : 0.4)) {
            int[] q = edge.get(r.nextInt(edge.size()));
            scene(new BlockPos(q[0], col(q[0], q[1]).floor + 1, q[1]));
        }
    }

    private void passages() {
        for (int a = 0; a < N; a++)
            for (int c = 0; c < N; c++) {
                if (m.maze.owner[a][c] != PoolMaze.HALL || m.maze.run[a][c] > 0) continue;
                BlockPos p = new BlockPos(m.x0 + a * 4 + 2, D, m.z0 + c * 4 + 2);
                int ways = 0;
                for (int s = 0; s < 4; s++) if (m.maze.get(a, c, s) != PoolMaze.WALL) ways++;
                if (m.end[a][c] - 1 == PoolMaze.END_GRILLE) {                                    // a way on, that is shut
                    for (Direction d : Direction.Plane.HORIZONTAL) if (full(p.relative(d, 2)) && place("grille", p.relative(d), d.getOpposite())) break;
                } else if (ways == 1 && m.end[a][c] - 1 != PoolMaze.END_POOL && r.nextDouble() < m.density[3] * 1.1) scene(p);
                else if (r.nextDouble() < 0.09 * m.density[1]) {
                    Direction d = any();
                    if (full(p.relative(d, 2))) hang(p.relative(d).above(), d.getOpposite());
                } else if (r.nextDouble() < 0.035 * m.density[1]) small(p, 1, "wet_floor_sign", "cone", "mop_bucket", "flip_flops", "can", "bottle", "towel_heap", "plant", "hose_reel", "chlorine_drum");
            }
    }

    // ------------------------------------------------------------------ little scenes

    /** Every scene, by name. The last three are the ones that are not quite right. */
    public static final List<String> SCENES = List.of("got_in", "mid_job", "left_behind", "facing_the_wall", "shoes_outside", "nobody_on_duty", "tiling", "listening", "robot", "laundry", "chemicals", "toys", "changing", "closed_off",
            "waiting", "still_wet", "all_one_size", "missed_call");
    /** For the tests: which scene comes next, or null. */
    public static String forced;

    private void scene(BlockPos p) {
        boolean odd = r.nextDouble() < m.density[4];
        String n = forced != null ? forced : odd ? SCENES.get(15 + r.nextInt(3)) : SCENES.get(r.nextInt(15));
        int had = placed.size();
        switch (n) {
            case "got_in" -> set(p, "towel_heap", "flip_flops", "bottle");
            case "mid_job" -> set(p, "cleaning_cart", "mop_bucket", "wet_floor_sign");
            case "left_behind" -> set(p, "backpack", "phone");
            case "facing_the_wall" -> {
                for (Direction d : Direction.Plane.HORIZONTAL)
                    for (int k = 0; k < 2; k++) if (full(p.relative(d, k + 1)) && !kept(p.relative(d, k).getX(), p.relative(d, k).getZ()) && full(p.relative(d, k).below()) && !wet(p.relative(d, k)) && placed.size() == had) force("chair", p.relative(d, k), d);
            }
            case "shoes_outside" -> {
                for (Direction d : Direction.Plane.HORIZONTAL)
                    if (placed.size() == had && full(p.relative(d, 2)) && place("hatch", p.relative(d), d.getOpposite())) {
                        place("shoe_row", p, d.getOpposite());
                        place("shoes", p.relative(d.getClockWise()), d);
                    }
            }
            case "nobody_on_duty" -> set(p, "tower_whistle", "towel_folded");
            case "tiling" -> set(p, "tile_boxes", "grout_bucket", "tile_cutter");
            case "listening" -> set(p, "chair", "radio", "can");
            case "robot" -> set(p, "pool_robot", "hose_reel");
            case "laundry" -> set(p, "laundry_cart", "towel_folded", "towel_folded");
            case "chemicals" -> set(p, "chlorine_drum", "chlorine_drum", "cone");
            case "toys" -> set(p, "noodles", "kickboards", "toys");
            case "changing" -> set(p, "swim_bag", "shoes", "goggles", "towel_folded");
            case "closed_off" -> set(p, "barrier", "cone", "wet_floor_sign");
            case "waiting" -> set(p, "bench", "bottle", "shoes");
            case "still_wet" -> set(p, "towel_wet", "flip_flops");
            case "all_one_size" -> set(p, "shoe_row", "shoe_row", "shoe_row");
            default -> {
                set(p, "phone");
                if (placed.size() > had) {
                    BlockPos q = placed.getLast().at();
                    out.put(q, out.get(q).setValue(PoolProps.Prop.ON, true));
                }
            }
        }
        if (placed.size() == had) return;
        scenes.add(n + "@" + placed.get(had).at().toShortString());
        if (SCENES.indexOf(n) >= 15) wrong++;
    }

    private void set(BlockPos p, String... names) {
        for (String n : names) if (!small(p, 1, n)) small(p, 2, n);
    }
}
