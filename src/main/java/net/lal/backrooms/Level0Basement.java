package net.lal.backrooms;

import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.fisher_mill.MachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The basement of Level 0: under some sections, {@link #DEPTH} blocks below the carpet, a
 * second maze of bare concrete rooms and hallways, laid out by the same planner as the floor
 * above but all of it four blocks high. Water-stained walls, puddles, rusted pipes along the
 * ceilings of the hallways, boilers, tanks, valves and drums against the walls, a supply box
 * or two, and only a few bare bulbs. Reached by a concrete stair, two wide, down from an open
 * stretch of the floor above, inside a little walled stairwell; its top step is flush with the
 * carpet.
 */
public final class Level0Basement {
    /** How far below Level 0's floor the basement's floor is. */
    public static final int DEPTH = 9;
    /** Room height: the same as Level 0's ordinary rooms. */
    public static final int H = 4;
    /** A basement is rare: about one section in twenty-five has one. */
    public static final float CHANCE = 0.06f;
    public static volatile boolean force;
    /** Test hook: every basement is Level 0.11 Water Damage. */
    public static volatile boolean forceWater;
    /** The share of lower floors that are Water Damage instead of the muddy basement [DEFAULT]. */
    public static final float WATER_SHARE = 0f;   // the Level 0 update: Water Damage is its own layer now; old sections keep theirs [DEFAULT]
    /** Test hook: no basements at all (for tests that build poolrooms under a section). */
    public static volatile boolean never;

    private Level0Basement() {}

    /** The basement built under a section: its plan, floor Y and the stair (x, z of the top, descent direction). */
    public record Built(Layout plan, int floorY, int stairX, int stairZ, Direction down, int lights, int machines, int boxes, boolean water) {}

    /** Whether a section could have one (it isn't over pitfalls, and there's room below). */
    public static boolean fits(ServerLevel level, Layout M) {
        for (boolean[] row : M.pit) for (boolean v : row) if (v) return false;
        return M.origin.getY() - DEPTH - 2 > level.getMinY();
    }

    /** Builds the basement under section {@code M}, or returns null if no stair could be fitted. */
    public static Built build(ServerLevel level, Layout M, RandomSource r) {
        final int S = BackroomsGenerator.SIZE;
        int F = M.origin.getY(), B = F - DEPTH;
        // the stair goes down from a straight open stretch of the floor above
        int[] spot = null;
        for (int t = 0; t < 4000 && spot == null; t++) {
            Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            int x0 = 25 + r.nextInt(S - 50), z0 = 25 + r.nextInt(S - 50);
            if (M.v4 && t == 0 && M.stairDown != null) { dir = Direction.values()[M.stairDown[2]]; x0 = M.stairDown[0]; z0 = M.stairDown[1]; }
            if (M.v4 && !round(M, x0, z0, dir)) continue;
            if (M.spawn != null && M.spawn.distManhattan(M.origin.offset(x0, 1, z0)) < 20) continue;
            if (M.staircase != null && Math.abs(M.staircase[0] - x0) + Math.abs(M.staircase[1] - z0) < 30) continue;
            if (stretch(M, x0, z0, dir, -2, 11) && noExtras(M, x0, z0, dir, -2, 11)) spot = new int[]{x0, z0, dir.ordinal()};
        }
        if (spot == null) return null;
        Direction dir = Direction.values()[spot[2]], side = dir.getClockWise();

        // plan it like a section of Level 0, then make it a basement: one height, no pits, closed edges
        Layout P = BackroomsGenerator.plan(r, false, -1, -1, M.tileX * BackroomsGenerator.TILE, M.tileZ * BackroomsGenerator.TILE, level.getSeed() ^ 0x5eedba5eL);
        for (int x = 0; x < S; x++)
            for (int z = 0; z < S; z++) {
                P.pit[x][z] = false;
                boolean edge = x == 0 || z == 0 || x == S - 1 || z == S - 1;
                int a = edge ? 0 : P.airTop[x][z];
                P.airTop[x][z] = a >= 2 ? Math.min(a, a >= BackroomsGenerator.NORMAL ? H : 3) : 0;
                P.ceil[x][z] = H;
            }
        P.extras.clear();
        P.arches.clear();
        // under the stair it's solid; at its foot, a room's worth of open floor, joined to the rest
        for (int k = -1; k <= 15; k++)
            for (int q = -1; q <= 2; q++) {
                int x = spot[0] + dir.getStepX() * k + side.getStepX() * q, z = spot[1] + dir.getStepZ() * k + side.getStepZ() * q;
                P.airTop[x][z] = k <= 9 ? 0 : H;
            }
        BackroomsGenerator.joinUp(P, spot[0] + dir.getStepX() * 12, spot[1] + dir.getStepZ() * 12, r);
        // and anything still cut off is filled in
        boolean[][] reach = reach(P, spot[0] + dir.getStepX() * 12, spot[1] + dir.getStepZ() * 12);
        for (int x = 0; x < S; x++) for (int z = 0; z < S; z++) if (!reach[x][z]) P.airTop[x][z] = 0;
        P.origin = new BlockPos(M.origin.getX(), B, M.origin.getZ());
        P.tileX = M.tileX;
        P.tileZ = M.tileZ;

        boolean water = forceWater || r.nextFloat() < WATER_SHARE;
        int[] counts = water ? net.lal.backrooms.level0.WaterDamage.place(level, P, r, reach, spot[0] + Direction.values()[spot[2]].getStepX() * 12, spot[1] + Direction.values()[spot[2]].getStepZ() * 12)
                : place(level, P, r, reach);
        if (water) net.lal.backrooms.level0.WaterDamage.rottenPatch(level, M, P, B, r);
        stair(level, M, B, spot[0], spot[1], dir);
        BackroomsTiles.get(level).addLayer(M.tileX, M.tileZ, B);
        return new Built(P, B, spot[0], spot[1], dir, counts[0], water ? 0 : counts[1], water ? counts[1] : counts[2], water);
    }

    /** The way down to Level 1: rarer than the poolrooms (about one section in forty, where there's no basement). */
    public static final float LEVEL1_CHANCE = 0.0375f;
    public static volatile boolean forceLevel1;

    /**
     * The stair down to Level 1: the same concrete stair as a basement's, nine steps down from an open
     * stretch of Level 0, but at its foot only a little bare concrete landing, a buzzing tube, and a
     * steel stairwell door. Returns the door, or null if no stair could be fitted.
     */
    public static BlockPos buildLevel1Stair(ServerLevel level, Layout M, RandomSource r) {
        final int S = BackroomsGenerator.SIZE;
        int F = M.origin.getY(), B = F - DEPTH;
        int[] spot = null;
        for (int t = 0; t < 4000 && spot == null; t++) {
            Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            int x0 = 25 + r.nextInt(S - 50), z0 = 25 + r.nextInt(S - 50);
            if (M.v4 && t == 0 && M.stairDown != null) { dir = Direction.values()[M.stairDown[2]]; x0 = M.stairDown[0]; z0 = M.stairDown[1]; }
            if (M.v4 && !round(M, x0, z0, dir)) continue;
            if (M.spawn != null && M.spawn.distManhattan(M.origin.offset(x0, 1, z0)) < 20) continue;
            if (M.staircase != null && Math.abs(M.staircase[0] - x0) + Math.abs(M.staircase[1] - z0) < 30) continue;
            if (stretch(M, x0, z0, dir, -2, 15) && noExtras(M, x0, z0, dir, -2, 11)) spot = new int[]{x0, z0, dir.ordinal()};
        }
        if (spot == null) return null;
        Direction dir = Direction.values()[spot[2]], side = dir.getClockWise();
        int x0 = spot[0], z0 = spot[1], flags = Block.UPDATE_CLIENTS;
        java.util.function.BiFunction<Integer, Integer, BlockPos.MutableBlockPos> col = (k, q) -> new BlockPos.MutableBlockPos(
                M.origin.getX() + x0 + dir.getStepX() * k + side.getStepX() * q, 0, M.origin.getZ() + z0 + dir.getStepZ() * k + side.getStepZ() * q);
        BlockState conc = net.lal.backrooms.level1.Level1Blocks.CONCRETE.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        for (int k = 1; k <= DEPTH + 5; k++)                                 // a floor under it all, and the landing's walls and ceiling
            for (int q = -2; q <= 3; q++) {
                BlockPos.MutableBlockPos c = col.apply(k, q);
                set(level, c.setY(B), conc, flags);
                if (k <= DEPTH) continue;
                boolean wall = q == -2 || q == 3 || k == DEPTH + 5;
                for (int y = B + 1; y <= B + H; y++) set(level, c.setY(y), wall ? wallAt(c, y) : air, flags);
                set(level, c.setY(B + H + 1), conc, flags);
            }
        stair(level, M, B, x0, z0, dir);
        for (int k = DEPTH + 1; k <= DEPTH + 4; k++)                         // (the stair's own end leaves headroom; the landing's under the floor)
            for (int q = -1; q <= 2; q++) set(level, col.apply(k, q).setY(B + H + 1), conc, flags);
        BlockPos door = col.apply(DEPTH + 4, 0).setY(B + 1).immutable();
        set(level, door, net.lal.backrooms.level1.Level1Blocks.STAIR_DOOR.defaultBlockState()
                .setValue(net.lal.backrooms.level94.DecorBlock.FACING, dir.getOpposite()), flags);
        set(level, col.apply(DEPTH + 4, 1).setY(B + 3), net.lal.backrooms.level1.Level1Blocks.EXIT_RIGHT.defaultBlockState()
                .setValue(net.lal.backrooms.level94.DecorBlock.FACING, dir.getOpposite()), flags);
        set(level, col.apply(DEPTH + 2, 0).setY(B + H), net.lal.backrooms.level1.Level1Blocks.TUBE.defaultBlockState()
                .setValue(net.lal.backrooms.level1.Level1Blocks.Tube.AXIS, dir.getAxis()), flags);
        BackroomsTiles.get(level).addLayer(M.tileX, M.tileZ, B);
        return door;
    }

    /** Whether there's a way round a stair there. */
    private static boolean round(Layout M, int x0, int z0, Direction dir) {
        int[] m = net.lal.backrooms.level0.L0Build.rect(new int[]{x0, z0, dir.ordinal()}, -3, 12);
        for (int x = m[0] - 1; x <= m[2] + 1; x++) for (int z = m[1] - 1; z <= m[3] + 1; z++) if (x < 1 || z < 1 || x >= BackroomsGenerator.TILE - 1 || z >= BackroomsGenerator.TILE - 1 || M.airTop[x][z] < 3) return false;
        return true;
    }

    private static BlockState wallAt(BlockPos p, int y) {
        int h = (p.getX() * 31 + y * 17 + p.getZ() * 13) & 15;
        return (h < 2 ? net.lal.backrooms.level1.Level1Blocks.WALL_CRACKED : h < 3 ? net.lal.backrooms.level1.Level1Blocks.WALL_CRACK2
                : net.lal.backrooms.level1.Level1Blocks.WALL).defaultBlockState();
    }

    /** Columns k0..k1 along {@code dir} from (x0, z0), 4 wide, all open floor with an ordinary ceiling. */
    public static boolean stretch(Layout L, int x0, int z0, Direction dir, int k0, int k1) {
        Direction side = dir.getClockWise();
        int S = BackroomsGenerator.SIZE;
        for (int k = k0; k <= k1; k++)
            for (int q = -1; q <= 2; q++) {
                int x = x0 + dir.getStepX() * k + side.getStepX() * q, z = z0 + dir.getStepZ() * k + side.getStepZ() * q;
                if (x < 3 || z < 3 || x >= S - 3 || z >= S - 3) return false;
                // a plain open stretch: the old sections' standard height, or (the new ones) anything at least 3 high with no partial wall
                boolean ok = L.v2 ? L.airTop[x][z] >= 3 && L.airTop[x][z] == L.ceil[x][z] && !L.noFloor[x][z] && !L.noCeil[x][z]
                        : L.airTop[x][z] == BackroomsGenerator.NORMAL && L.ceil[x][z] == BackroomsGenerator.NORMAL;
                if (!ok || L.pit[x][z]) return false;
            }
        return true;
    }

    public static boolean noExtras(Layout L, int x0, int z0, Direction dir, int k0, int k1) {
        Direction side = dir.getClockWise();
        for (int[] e : L.extras)
            for (int k = k0; k <= k1; k++)
                for (int q = -2; q <= 3; q++)
                    if (e[0] == x0 + dir.getStepX() * k + side.getStepX() * q && e[2] == z0 + dir.getStepZ() * k + side.getStepZ() * q) return false;
        return true;
    }

    public static boolean[][] reach(Layout L, int sx, int sz) {
        int S = BackroomsGenerator.SIZE;
        boolean[][] seen = new boolean[S][S];
        java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
        seen[sx][sz] = true;
        q.add(new int[]{sx, sz});
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int x = c[0] + d.getStepX(), z = c[1] + d.getStepZ();
                if (x < 0 || z < 0 || x >= S || z >= S || seen[x][z] || L.airTop[x][z] < 2) continue;
                seen[x][z] = true;
                q.add(new int[]{x, z});
            }
        }
        return seen;
    }

    /** Lays the basement into the world; returns {lights, machines, supply boxes}. */
    public static int[] place(ServerLevel level, Layout P, RandomSource r, boolean[][] open) {
        int S = BackroomsGenerator.SIZE, flags = Block.UPDATE_CLIENTS;
        BlockState air = Blocks.AIR.defaultBlockState(), floor = BackroomsMod.BASEMENT_FLOOR.defaultBlockState();
        BlockState wall = BackroomsMod.BASEMENT_WALL.defaultBlockState(), stained = BackroomsMod.BASEMENT_WALL_STAINED.defaultBlockState();
        BlockState ceiling = BackroomsMod.BASEMENT_CEILING.defaultBlockState();
        int B = P.origin.getY(), ox = P.origin.getX(), oz = P.origin.getZ();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        long seed = r.nextLong();
        for (int x = 0; x < S; x++)
            for (int z = 0; z < S; z++) {
                set(level, p.set(ox + x, B, oz + z), floor, flags);
                int a = P.airTop[x][z];
                for (int dy = 1; dy <= H; dy++) {
                    // water stains run in tall patches, from the floor up
                    boolean wet = noise(seed, x / 3, z / 3) < 0.28f && dy <= 2 + (int) (noise(seed + 7, x, z) * 3);
                    set(level, p.set(ox + x, B + dy, oz + z), dy <= a ? air : wet ? stained : wall, flags);
                }
                // the slab between the basement's ceiling and Level 0's carpet
                for (int y = B + H + 1; y < B + DEPTH; y++) set(level, p.set(ox + x, y, oz + z), ceiling, flags);
            }

        int lights = 0, machines = 0, boxes = 0;
        // a few bare bulbs, far apart: it's dark down here
        for (int x = 2; x < S - 2; x++)
            for (int z = 2; z < S - 2; z++) {
                if (P.airTop[x][z] < H || !open[x][z]) continue;
                if (Math.floorMod(x * 3 + z * 7, 23) != 0 || r.nextFloat() > 0.18f) continue;
                set(level, p.set(ox + x, B + H, oz + z), BackroomsMod.FISHER_MILL_BULB.defaultBlockState(), flags);
                lights++;
            }
        // rusted pipes under the ceiling along every hallway, on one side
        for (var d : P.districts) {
            if (d.kind() != BackroomsGenerator.Kind.HALLWAY) continue;
            boolean alongX = d.x1() - d.x0() > d.z1() - d.z0();
            BlockState pipe = BackroomsMod.RUSTED_PIPE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z);
            for (int k = alongX ? d.x0() : d.z0(); k <= (alongX ? d.x1() : d.z1()); k++) {
                int x = alongX ? k : d.x0(), z = alongX ? d.z0() : k;
                if (P.airTop[x][z] < H || !level.getBlockState(p.set(ox + x, B + H, oz + z)).isAir()) continue;
                set(level, p, pipe, flags);
            }
        }
        // puddles, here and there, never two side by side (each is a pool of its own)
        for (int x = 1; x < S - 1; x++)
            for (int z = 1; z < S - 1; z++)
                if (P.airTop[x][z] >= 2 && noise(seed + 3, x, z) < 0.025f
                        && !level.getBlockState(p.set(ox + x - 1, B + 1, oz + z)).is(BackroomsMod.BASEMENT_PUDDLE)
                        && !level.getBlockState(p.set(ox + x, B + 1, oz + z - 1)).is(BackroomsMod.BASEMENT_PUDDLE)
                        && !level.getBlockState(p.set(ox + x - 1, B + 1, oz + z - 1)).is(BackroomsMod.BASEMENT_PUDDLE)
                        && !level.getBlockState(p.set(ox + x + 1, B + 1, oz + z - 1)).is(BackroomsMod.BASEMENT_PUDDLE))
                    set(level, p.set(ox + x, B + 1, oz + z), BackroomsMod.BASEMENT_PUDDLE.defaultBlockState(), flags);
        // boilers, tanks, valves, drums and crates against the walls of the rooms, and the odd supply box
        MachineBlock.Kind[] junk = {MachineBlock.Kind.BOILER, MachineBlock.Kind.BOILER, MachineBlock.Kind.TANK, MachineBlock.Kind.TANK,
                MachineBlock.Kind.VALVE, MachineBlock.Kind.DRUM, MachineBlock.Kind.DRUM, MachineBlock.Kind.CRATE, MachineBlock.Kind.PIPE_RACK};
        for (int x = 2; x < S - 2; x++)
            for (int z = 2; z < S - 2; z++) {
                if (P.airTop[x][z] < H || !open[x][z] || doorNear(P, x, z)) continue;
                Direction out = null;
                for (Direction d : Direction.Plane.HORIZONTAL)
                    if (P.airTop[x - d.getStepX()][z - d.getStepZ()] == 0) { out = d; break; }
                if (out == null) continue;
                if (!level.getBlockState(p.set(ox + x, B + 1, oz + z)).isAir() && !level.getBlockState(p).is(BackroomsMod.BASEMENT_PUDDLE)) continue;
                float t = r.nextFloat();
                if (t < 0.035f) {
                    MachineBlock.Kind k = junk[r.nextInt(junk.length)];
                    set(level, p, BackroomsMod.MACHINES.get(k).defaultBlockState().setValue(MachineBlock.FACING, out), flags);
                    if (k == MachineBlock.Kind.BOILER || k == MachineBlock.Kind.TANK)        // a pipe up from it to the ceiling
                        for (int y = B + 2; y <= B + H; y++)
                            set(level, p.set(ox + x, y, oz + z), BackroomsMod.RUSTED_PIPE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y), flags);
                    machines++;
                } else if (t < 0.0375f) {
                    set(level, p, BackroomsMod.SUPPLY_BOX.defaultBlockState().setValue(SupplyBoxBlock.FACING, out), flags);
                    boxes++;
                }
            }
        return new int[]{lights, machines, boxes};
    }

    private static boolean doorNear(Layout P, int x, int z) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int a = P.airTop[x + d.getStepX()][z + d.getStepZ()];
            if (a > 0 && a < H) return true;
        }
        return false;
    }

    /**
     * The stair: two wide, concrete, nine steps down from the carpet (the top one flush with
     * it) to the basement floor, in a stairwell walled in wallpaper on the floor above and in
     * concrete below, with a bulb over the middle of the flight.
     */
    private static void stair(ServerLevel level, Layout M, int B, int x0, int z0, Direction dir) {
        int F = M.origin.getY(), flags = Block.UPDATE_CLIENTS;
        Direction side = dir.getClockWise();
        BlockState paper = BackroomsMod.WALLPAPERS.get(M.paperAt(x0, z0)).defaultBlockState();
        BlockState board = BackroomsMod.BASEBOARDS.get(M.paperAt(x0, z0)).defaultBlockState();
        BlockState crown = BackroomsMod.CROWNS.get(M.paperAt(x0, z0)).defaultBlockState();
        BlockState concrete = BackroomsMod.BASEMENT_WALL.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        BlockState step = BackroomsMod.FISHER_MILL_CONCRETE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dir.getOpposite());
        java.util.function.BiFunction<Integer, Integer, BlockPos.MutableBlockPos> col = (k, q) -> new BlockPos.MutableBlockPos(
                M.origin.getX() + x0 + dir.getStepX() * k + side.getStepX() * q, 0, M.origin.getZ() + z0 + dir.getStepZ() * k + side.getStepZ() * q);
        for (int k = 1; k <= DEPTH; k++) {
            int top = F - k + 1;                                         // step k: k = 1 is level with the carpet
            for (int q = 0; q <= 1; q++) {
                BlockPos.MutableBlockPos c = col.apply(k, q);
                for (int y = B + 1; y < top; y++) set(level, c.setY(y), concrete, flags);
                set(level, c.setY(top), step, flags);
                for (int y = top + 1; y <= F + BackroomsGenerator.NORMAL; y++) set(level, c.setY(y), air, flags);
            }
            for (int q : new int[]{-1, 2}) {                              // the stairwell's sides
                BlockPos.MutableBlockPos c = col.apply(k, q);
                for (int y = B + 1; y <= F; y++) set(level, c.setY(y), concrete, flags);
                for (int y = F + 1; y <= F + BackroomsGenerator.NORMAL; y++) set(level, c.setY(y), y == F + 1 ? board : y == F + BackroomsGenerator.NORMAL ? crown : paper, flags);
            }
        }
        // the far end, on the floor above: a wall across, so nobody walks straight off the top
        for (int q = -1; q <= 2; q++) {
            BlockPos.MutableBlockPos c = col.apply(DEPTH + 1, q);
            for (int y = F + 1; y <= F + BackroomsGenerator.NORMAL; y++) set(level, c.setY(y), y == F + 1 ? board : y == F + BackroomsGenerator.NORMAL ? crown : paper, flags);
            if (q == 0 || q == 1) for (int y = B + 1; y <= F; y++) set(level, c.setY(y), air, flags);   // headroom where it comes out below
            else for (int y = B + H + 1; y <= F; y++) set(level, c.setY(y), concrete, flags);
        }
        // the ceiling over the bottom of the flight, where it passes under Level 0's floor
        for (int k = 5; k <= DEPTH + 1; k++)
            for (int q = 0; q <= 1; q++) {
                BlockPos.MutableBlockPos c = col.apply(k, q);
                int top = F - k + 1;
                for (int y = Math.max(top + 4, B + H + 1); y <= F; y++)          // (carpet on top, where it's Level 0's floor)
                    set(level, c.setY(y), (y == F ? BackroomsMod.LEVEL0_CARPET : BackroomsMod.BASEMENT_CEILING).defaultBlockState(), flags);
            }
        set(level, col.apply(7, 0).setY(F - 7 + 1 + 3), BackroomsMod.FISHER_MILL_BULB.defaultBlockState(), flags);
    }

    /** Smooth-ish value noise in [0, 1). */
    private static float noise(long seed, int x, int z) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 40) / (float) (1L << 24);
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state, int flags) {
        level.setBlock(pos, state, flags);
    }
}
