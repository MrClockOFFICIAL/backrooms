package net.lal.backrooms.level94;

import static net.lal.backrooms.level94.Level94Blocks.*;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.level94.Level94Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Builds Level 94 the first time anyone comes: a little 1930s town on striped lawns, ringed by
 * round, mown hills, with a floating castle on a mirrored cone above it all.
 *
 * <ul>
 * <li>the town square in the middle, paved, with the fountain of Almond Water; the odd door back
 *     out stands on its north side, in a little white arch;</li>
 * <li>two streets crossing at the square, and a ring road round the town, with sidewalks, stop signs
 *     at the corners and siren poles along them;</li>
 * <li>small clapboard houses on both sides (cream, butter yellow, powder blue, pink, white, mint),
 *     shingled gable roofs, mullioned windows you can see in through, picket fences, a path to the
 *     door, and 1930s-50s furniture inside; old cars and milk vans parked at the kerb;</li>
 * <li>round hills all round, mown in rings, with lollipop trees, a couple of houses, and the water
 *     tower on top of one;</li>
 * <li>the castle: white walls, red roofs and turrets, on an upside-down cone of mirror, hanging in
 *     the sky north of the square.</li>
 * </ul>
 */
public final class Level94Town {
    /** The ground: the grass is at {@code GROUND - 1}, you stand at {@code GROUND}. */
    public static final int GROUND = 64;
    /** Streets every {@code GRID} blocks, {@code BLOCKS} each way from the square: a town 480 blocks across. */
    public static final int GRID = 60, BLOCKS = 4, TOWN = GRID * BLOCKS;
    /** How far out the lawns and the ring of hills go: 800 blocks across in all. */
    public static final int EXTENT = 400;
    /** The streets' half-width; the square's half-width. */
    public static final int ROAD_W = 2, SQUARE = 15;
    /** Kept for anything that still talks about "the ring": the edge of the town's grid. */
    public static final int RING = TOWN;
    private static final int FLAGS = Block.UPDATE_CLIENTS;
    /** Jobs within this distance of the square are done before you arrive; the rest are built while you're there. */
    public static final int FIRST = 140;

    /** What's planned to be where. */
    public record Town(BlockPos spawn, BlockPos door, BlockPos fountain, List<BlockPos> sirens, BlockPos castle, BlockPos ladderFoot, int jobs) {}

    /** One piece of the building: done in order, nearest the square first. */
    private record Job(int dist, int phase, Runnable work) {}

    private final ServerLevel level;
    private final long seed;
    private final RandomSource plan;
    private RandomSource r;
    private final List<Job> jobs = new ArrayList<>();
    private final List<BlockPos> sirens = new ArrayList<>();
    private final java.util.Set<Long> parks = new java.util.HashSet<>();
    private int next;
    /** As they're built: where the hills' cellars open, how many cars and vans, how many houses. */
    public final List<BlockPos> cellars = new ArrayList<>();
    public int cars, vans, houseCount;
    private BlockPos ladderFoot;
    private final BlockPos castleAt = new BlockPos(0, 150, -78);

    public Level94Town(ServerLevel level, long seed) {
        this.level = level;
        this.seed = seed;
        this.plan = RandomSource.create(seed);
        this.r = RandomSource.create(seed ^ 0x5EED);
        planAll();
    }

    /** Builds it all at once (tests, and small worlds): returns what was planned. */
    public static Town build(ServerLevel level, long seed) {
        Level94Town t = new Level94Town(level, seed);
        t.runAll();
        return t.town();
    }

    public Town town() {
        BlockPos door = new BlockPos(0, GROUND, -12);
        return new Town(door.south(3), door, new BlockPos(0, GROUND, 0), List.copyOf(sirens), castleAt.above(1), new BlockPos(castleAt.getX() + 4, GROUND, castleAt.getZ() + 17), jobs.size());
    }

    public int done() {
        return next;
    }

    public int total() {
        return jobs.size();
    }

    public boolean finished() {
        return next >= jobs.size();
    }

    /** Skip ahead (the jobs before this were done before the server stopped). */
    public void skipTo(int n) {
        next = Math.min(n, jobs.size());
    }

    /** Does the jobs near the square: everything within {@link #FIRST} blocks of it. */
    public void runFirst() {
        while (next < jobs.size() && jobs.get(next).dist() <= FIRST) runNext();
    }

    /** Does jobs for up to this long. Returns true when everything's built. */
    public boolean run(long nanos) {
        long until = System.nanoTime() + nanos;
        while (next < jobs.size() && System.nanoTime() < until) runNext();
        return finished();
    }

    public void runAll() {
        while (next < jobs.size()) runNext();
    }

    private void runNext() {
        r = RandomSource.create(seed * 31 + next * 0x9E3779B97F4A7C15L);         // each job its own dice, so a restart rebuilds the same town
        jobs.get(next++).work().run();
    }

    private void job(int x, int z, int phase, Runnable work) {
        jobs.add(new Job((int) Math.hypot(x, z) / 32 * 32, phase, work));
    }

    /** The plan: where everything goes, as jobs, sorted nearest-first (and ground before what stands on it). */
    private void planAll() {
        // the parks: a few of the town's blocks are left as green, with a hill and trees
        for (int bx = -BLOCKS; bx < BLOCKS; bx++)
            for (int bz = -BLOCKS; bz < BLOCKS; bz++) {
                boolean centre = (bx == -1 || bx == 0) && (bz == -1 || bz == 0);
                if (!centre && plan.nextInt(6) == 0) parks.add(key(bx, bz));
            }
        // the hills: a wide ring of them round the town, and one in each park
        int n = 44;
        for (int i = 0; i < n; i++) {
            double a = (i + plan.nextDouble() * 0.7) / n * Math.PI * 2;
            double d = TOWN + 50 + plan.nextDouble() * (EXTENT - TOWN - 80);
            hillList.add(new Hill((int) (Math.cos(a) * d), (int) (Math.sin(a) * d), 22 + plan.nextInt(16), 14 + plan.nextInt(20)));
        }
        for (long k : parks) {
            int bx = (int) (k >> 32), bz = (int) k;
            hillList.add(new Hill(bx * GRID + GRID / 2, bz * GRID + GRID / 2, 14 + plan.nextInt(8), 7 + plan.nextInt(7)));
        }
        Hill tallest = hillList.stream().max(java.util.Comparator.comparingInt(Hill::h)).orElseThrow();
        // the ground, chunk by chunk
        for (int cx = Math.floorDiv(-EXTENT, 16); cx <= Math.floorDiv(EXTENT, 16); cx++)
            for (int cz = Math.floorDiv(-EXTENT, 16); cz <= Math.floorDiv(EXTENT, 16); cz++) {
                final int x0 = cx * 16, z0 = cz * 16;
                job(x0 + 8, z0 + 8, 0, () -> ground(x0, z0));
            }
        for (Hill h : hillList) job(h.x, h.z, 1, () -> hill(h, h == tallest));
        // the square, the door, the fountain; the castle overhead
        job(0, 0, 2, this::fountain);
        job(0, 0, 2, this::door);
        job(castleAt.getX(), castleAt.getZ(), 2, () -> castle(castleAt.getX(), castleAt.getY(), castleAt.getZ()));
        // houses along every street, facing it; the parks' trees
        for (int bx = -BLOCKS; bx < BLOCKS; bx++)
            for (int bz = -BLOCKS; bz < BLOCKS; bz++) {
                int x0 = bx * GRID, z0 = bz * GRID;
                if (parks.contains(key(bx, bz))) {
                    for (int t = 0; t < 7; t++) {
                        int tx = x0 + 8 + plan.nextInt(GRID - 16), tz = z0 + 8 + plan.nextInt(GRID - 16);
                        job(tx, tz, 3, () -> { if (hillHeight(tx, tz) == 0 && get(tx, GROUND, tz).isAir()) tree(tx, GROUND, tz, 4 + r.nextInt(2)); });
                    }
                    continue;
                }
                for (int along = 12; along <= GRID - 12; along += 12) {
                    lot(x0 + along, z0 + ROAD_W + 4, Direction.NORTH);                     // facing the street on the north side of the block
                    lot(x0 + along, z0 + GRID - ROAD_W - 4, Direction.SOUTH);
                    lot(x0 + ROAD_W + 4, z0 + along, Direction.WEST);
                    lot(x0 + GRID - ROAD_W - 4, z0 + along, Direction.EAST);
                }
            }
        // stop signs and siren poles at the crossings; cars and milk vans parked along the kerbs
        for (int gx = -BLOCKS; gx <= BLOCKS; gx++)
            for (int gz = -BLOCKS; gz <= BLOCKS; gz++) {
                int x = gx * GRID, z = gz * GRID;
                if (Math.max(Math.abs(x), Math.abs(z)) <= SQUARE + 4) continue;
                BlockPos sirenAt = new BlockPos(x + ROAD_W + 1, GROUND, z + ROAD_W + 1);
                if ((gx + gz) % 2 == 0) sirens.add(sirenAt);
                final boolean siren = (gx + gz) % 2 == 0;
                job(x, z, 4, () -> crossing(x, z, siren));
            }
        for (int[] c : new int[][]{{-SQUARE, -SQUARE}, {SQUARE, -SQUARE}, {-SQUARE, SQUARE}, {SQUARE, SQUARE}}) {
            sirens.add(new BlockPos(c[0], GROUND, c[1]));
            job(0, 0, 4, () -> siren(c[0], c[1]));
        }
        for (int line = -BLOCKS; line <= BLOCKS; line++)
            for (int seg = -BLOCKS; seg < BLOCKS; seg++) {
                int l = line * GRID, s0 = seg * GRID;
                job(l, s0 + GRID / 2, 4, () -> parkAlong(l, s0, Direction.Axis.Z));
                job(s0 + GRID / 2, l, 4, () -> parkAlong(l, s0, Direction.Axis.X));
            }
        jobs.sort(java.util.Comparator.comparingInt(Job::dist).thenComparingInt(Job::phase));
    }

    private static long key(int bx, int bz) {
        return ((long) bx << 32) | (bz & 0xffffffffL);
    }

    private boolean isPark(int x, int z) {
        return parks.contains(key(Math.floorDiv(x, GRID), Math.floorDiv(z, GRID)));
    }

    private void set(int x, int y, int z, BlockState s) {
        level.setBlock(new BlockPos(x, y, z), s, FLAGS);
    }

    private void set(BlockPos p, BlockState s) {
        level.setBlock(p, s, FLAGS);
    }

    private BlockState get(int x, int y, int z) {
        return level.getBlockState(new BlockPos(x, y, z));
    }

    // ------------------------------------------------------------------ the ground: lawns mown in stripes, the streets, the square

    private void ground(int x0, int z0) {
        for (int x = x0; x < x0 + 16; x++)
            for (int z = z0; z < z0 + 16; z++) {
                if (Math.abs(x) > EXTENT || Math.abs(z) > EXTENT || hillHeight(x, z) > 0) continue;
                if (!get(x, GROUND - 1, z).is(GRASS)) continue;                    // something's already built here
                boolean square = Math.max(Math.abs(x), Math.abs(z)) <= SQUARE;
                if (square || isSidewalk(x, z)) set(x, GROUND - 1, z, SIDEWALK.defaultBlockState());
                else if (isRoad(x, z)) set(x, GROUND - 1, z, ROAD.defaultBlockState());
                else if (Math.floorMod(x, 6) < 3) set(x, GROUND - 1, z, GRASS_DARK.defaultBlockState());
            }
    }

    // ------------------------------------------------------------------ the hills

    private record Hill(int x, int z, int rad, int h) {}

    private final List<Hill> hillList = new ArrayList<>();

    private int hillHeight(int x, int z) {
        int best = 0;
        for (Hill h : hillList) {
            double d = Math.hypot(x - h.x, z - h.z) / h.rad;
            if (d >= 1) continue;
            int y = (int) Math.round(h.h * Math.cos(d * Math.PI / 2));            // a smooth round dome
            best = Math.max(best, y);
        }
        return best;
    }

    /** One hill: its dome (just the shell: they're hollow inside), mown in rings; then on top the water tower, a tree or a house; and a cellar in the bigger ones. */
    private void hill(Hill h, boolean tallest) {
        for (int x = h.x - h.rad; x <= h.x + h.rad; x++)
            for (int z = h.z - h.rad; z <= h.z + h.rad; z++) {
                int hh = hillHeight(x, z);
                if (hh <= 0) continue;
                int low = Math.min(Math.min(hillHeight(x + 1, z), hillHeight(x - 1, z)), Math.min(hillHeight(x, z + 1), hillHeight(x, z - 1)));
                for (int y = Math.max(0, low - 1); y < hh; y++) set(x, GROUND - 1 + y, z, DIRT.defaultBlockState());
                set(x, GROUND - 1 + hh, z, (hh / 3) % 2 == 0 ? GRASS.defaultBlockState() : GRASS_DARK.defaultBlockState());
            }
        int top = GROUND + hillHeight(h.x, h.z);
        if (tallest) waterTower(h.x, top, h.z);
        else if (h.h >= 14 && r.nextInt(3) == 0) {
            int ox = h.x - 4, oz = h.z - 4;
            for (int x = ox - 1; x <= ox + 10; x++) for (int z = oz - 1; z <= oz + 10; z++) {        // a level pad for it
                for (int y = top; y < top + 12; y++) set(x, y, z, Blocks.AIR.defaultBlockState());
                set(x, top - 1, z, GRASS.defaultBlockState());
                for (int y = GROUND; y < top - 1; y++) if (get(x, y, z).isAir()) set(x, y, z, DIRT.defaultBlockState());
            }
            house(ox, top, oz, 9, 9, Direction.SOUTH, false);
        } else tree(h.x + r.nextInt(5) - 2, top, h.z + r.nextInt(5) - 2, 4 + r.nextInt(2));
        if (h.h >= 14 && h.rad >= 22) cellar(h);
    }


    /**
     * A root cellar dug into a hill: a timbered tunnel in from the side facing the town, to a plank
     * room in the hill's heart, lit by hanging lanterns, with barrels, shelves of preserves, a
     * workbench with tools on it, and a rug.
     */
    private void cellar(Hill h) {
        int cx = h.x, cz = h.z, y = GROUND;
        BlockState planks = Blocks.SPRUCE_PLANKS.defaultBlockState(), log = LOG.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        // the room: 9 x 9 outside, 4 high inside
        for (int dx = -4; dx <= 4; dx++)
            for (int dz = -4; dz <= 4; dz++)
                for (int dy = -1; dy <= 4; dy++) {
                    boolean shell = Math.abs(dx) == 4 || Math.abs(dz) == 4 || dy == -1 || dy == 4;
                    boolean post = Math.abs(dx) == 4 && Math.abs(dz) == 4;
                    set(cx + dx, y + dy, cz + dz, post ? log : shell ? planks : air);
                }
        // the tunnel out, toward the town
        Direction out = Math.abs(cx) > Math.abs(cz) ? (cx > 0 ? Direction.WEST : Direction.EAST) : (cz > 0 ? Direction.NORTH : Direction.SOUTH);
        Direction side = out.getClockWise();
        BlockPos p = new BlockPos(cx, y, cz).relative(out, 4);
        for (int k = 0; k < 60; k++) {
            boolean outside = hillHeight(p.getX(), p.getZ()) < 3;
            for (int s2 = -1; s2 <= 1; s2++)
                for (int dy = -1; dy <= 3; dy++) {
                    BlockPos q = p.relative(side, s2).above(dy);
                    boolean inside = s2 == 0 && dy >= 0 && dy <= 1;
                    if (outside && !inside && dy >= 0) continue;
                    set(q, inside ? air : (k % 4 == 0 && s2 != 0 && dy < 3) || (k % 4 == 0 && dy == 2) ? log : planks);
                }
            if (outside) {
                set(p.below(), Level94Blocks.SIDEWALK.defaultBlockState());
                cellars.add(p.immutable());
                break;
            }
            if (k % 6 == 3) set(p.above(1), LANTERN.defaultBlockState().setValue(DecorBlock.FACING, out));
            p = p.relative(out);
        }
        // inside
        Direction in = out.getOpposite();
        BlockPos c = new BlockPos(cx, y, cz);
        for (int dz = -3; dz <= 3; dz += 2) place(c.relative(in, 3).relative(side, dz), r.nextBoolean() ? PRESERVES_SHELF : BARREL, out);
        place(c.relative(side, 3), WORKBENCH, side.getOpposite());
        place(c.relative(side, 3).relative(in, -1), BARREL, side.getOpposite());
        place(c.relative(side, -3), PRESERVES_SHELF, side);
        place(c.relative(side, -3).relative(in, 1), BARREL, side);
        place(c, RUG, out);
        set(c.above(3), LANTERN.defaultBlockState().setValue(DecorBlock.FACING, out));
        set(c.relative(in, 2).above(3), LANTERN.defaultBlockState().setValue(DecorBlock.FACING, out));
    }

    private void waterTower(int cx, int y0, int cz) {
        for (int[] l : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}})
            for (int y = y0; y < y0 + 8; y++) set(cx + l[0], y, cz + l[1], POST.defaultBlockState());
        for (int y = y0 + 8; y < y0 + 13; y++)
            for (int dx = -3; dx <= 3; dx++)
                for (int dz = -3; dz <= 3; dz++)
                    if (Math.abs(dx) + Math.abs(dz) <= 5) set(cx + dx, y, cz + dz, TANK.defaultBlockState());
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++)
                if (Math.abs(dx) + Math.abs(dz) <= 3) set(cx + dx, y0 + 13, cz + dz, ROOF_SLATE_SLAB.defaultBlockState());
        set(cx, y0 + 13, cz, ROOF_SLATE.defaultBlockState());
        set(cx, y0 + 14, cz, ROOF_SLATE_SLAB.defaultBlockState());
    }

    private void tree(int x, int y, int z, int trunk) {
        for (int k = 0; k < trunk; k++) set(x, y + k, z, LOG.defaultBlockState());
        int cy = y + trunk + 1;
        for (int dx = -2; dx <= 2; dx++)
            for (int dy = -2; dy <= 2; dy++)
                for (int dz = -2; dz <= 2; dz++)
                    if (dx * dx + dy * dy + dz * dz <= 6) set(x + dx, cy + dy, z + dz, LEAVES.defaultBlockState());
    }

    // ------------------------------------------------------------------ streets

    private boolean isRoad(int x, int z) {
        if (Math.abs(x) > TOWN + ROAD_W || Math.abs(z) > TOWN + ROAD_W) return false;
        int mx = Math.floorMod(x + ROAD_W, GRID), mz = Math.floorMod(z + ROAD_W, GRID);
        return mx <= 2 * ROAD_W || mz <= 2 * ROAD_W;
    }

    private boolean isSidewalk(int x, int z) {
        if (isRoad(x, z)) return false;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (isRoad(x + dx, z + dz)) return true;
        return false;
    }

    // ------------------------------------------------------------------ the fountain

    private BlockPos fountain() {
        int R = 6;
        for (int x = -R; x <= R; x++)
            for (int z = -R; z <= R; z++) {
                double d = Math.hypot(x, z);
                if (d > R + 0.5) continue;
                set(x, GROUND - 1, z, FOUNTAIN_STONE.defaultBlockState());
                if (d > R - 0.7) set(x, GROUND, z, FOUNTAIN_STONE.defaultBlockState());          // the basin's rim
                else set(x, GROUND, z, ALMOND_WATER.defaultBlockState());
            }
        for (int x = -1; x <= 1; x++)                                           // the pedestal
            for (int z = -1; z <= 1; z++)
                for (int y = GROUND; y <= GROUND + 3; y++) set(x, y, z, FOUNTAIN_STONE.defaultBlockState());
        for (int x = -3; x <= 3; x++)                                           // the upper bowl, brimming
            for (int z = -3; z <= 3; z++) {
                double d = Math.hypot(x, z);
                if (d > 3.4 || (Math.abs(x) <= 1 && Math.abs(z) <= 1)) continue;
                set(x, GROUND + 3, z, FOUNTAIN_STONE.defaultBlockState());
                set(x, GROUND + 4, z, d > 2.6 ? FOUNTAIN_STONE.defaultBlockState() : ALMOND_WATER.defaultBlockState());
            }
        set(0, GROUND + 4, 0, FOUNTAIN_STONE.defaultBlockState());
        set(0, GROUND + 5, 0, FOUNTAIN_SPOUT.defaultBlockState());
        for (int[] c : new int[][]{{-9, -9}, {9, -9}, {-9, 9}, {9, 9}}) {        // benches of lawn and trees at the square's corners
            tree(c[0], GROUND, c[1], 4);
        }
        return new BlockPos(0, GROUND, 0);
    }

    /** The odd door back out, in a little white arch on the north side of the square. */
    private BlockPos door() {
        int z = -12;
        for (int x = -2; x <= 2; x++)
            for (int y = GROUND; y <= GROUND + 3; y++) set(x, y, z - 1, TRIM.defaultBlockState());
        for (int x = -2; x <= 2; x++) set(x, GROUND + 4, z - 1, ROOF_RED_SLAB.defaultBlockState());
        BlockPos at = new BlockPos(0, GROUND, z);
        set(at, DOOR.defaultBlockState().setValue(DecorBlock.FACING, Direction.SOUTH));
        return at;
    }

    // ------------------------------------------------------------------ houses

    /** A house lot beside a street: (x, z) on the street-side edge of the lot, the house facing {@code face} (toward the street). */
    private void lot(int sx, int sz, Direction face) {
        job(sx, sz, 3, () -> {
            int w = 9 + r.nextInt(2), d = 9 + r.nextInt(2);
            Direction back = face.getOpposite();
            int fx = sx + back.getStepX() * 3, fz = sz + back.getStepZ() * 3;
            int x0, z0, wx, wz;
            if (face.getAxis() == Direction.Axis.Z) { wx = w; wz = d; x0 = fx - w / 2; z0 = face == Direction.NORTH ? fz : fz - d + 1; }
            else { wx = d; wz = w; z0 = fz - w / 2; x0 = face == Direction.WEST ? fx : fx - d + 1; }
            if (!clearLot(x0 - 1, z0 - 1, x0 + wx, z0 + wz)) return;
            house(x0, GROUND, z0, wx, wz, face, true);
        });
    }

    private boolean clearLot(int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                if (isRoad(x, z) || isSidewalk(x, z) || Math.max(Math.abs(x), Math.abs(z)) <= SQUARE + 1 || hillHeight(x, z) > 0) return false;
                if (!get(x, GROUND, z).isAir()) return false;
            }
        return true;
    }

    /**
     * One little house: x0..x0+wx-1, z0..z0+wz-1, on the ground at y. Clapboard walls with white
     * corner boards, a trim band between the floors, a brick foundation course, windows on both
     * floors, a door on the {@code face} side (open, with the door swung in), a shingled gable roof,
     * a chimney, and furniture inside. With {@code yard}, a picket fence and a path out front.
     */
    private void house(int x0, int y, int z0, int wx, int wz, Direction face, boolean yard) {
        BlockState siding = SIDINGS.get(r.nextInt(SIDINGS.size())).defaultBlockState();
        int ri = r.nextInt(ROOFS.size());
        int x1 = x0 + wx - 1, z1 = z0 + wz - 1, top = y + 7;
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                boolean edgeX = x == x0 || x == x1, edgeZ = z == z0 || z == z1;
                set(x, y - 1, z, edgeX || edgeZ ? BRICK.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
                for (int yy = y; yy <= top; yy++) {
                    BlockState s = Blocks.AIR.defaultBlockState();
                    if (edgeX || edgeZ) {
                        s = (edgeX && edgeZ) ? TRIM.defaultBlockState() : yy == y + 4 ? TRIM.defaultBlockState() : siding;
                    } else if (yy == y + 4) s = Blocks.SPRUCE_PLANKS.defaultBlockState();            // the upstairs floor
                    set(x, yy, z, s);
                }
            }
        // windows: on every wall, both floors, between the corners
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int len = d.getAxis() == Direction.Axis.Z ? wx : wz;
            for (int k = 2; k < len - 2; k += 2) {
                int x = d.getAxis() == Direction.Axis.Z ? x0 + k : (d == Direction.EAST ? x1 : x0);
                int z = d.getAxis() == Direction.Axis.X ? z0 + k : (d == Direction.SOUTH ? z1 : z0);
                if (d == face && Math.abs(k - len / 2) <= 1) continue;                // leave room for the door
                set(x, y + 1, z, WINDOW.defaultBlockState());
                set(x, y + 2, z, WINDOW.defaultBlockState());
                set(x, y + 5, z, WINDOW.defaultBlockState());
                set(x, y + 6, z, WINDOW.defaultBlockState());
            }
        }
        // the front door: an open doorway, the door itself swung in against the wall inside
        int mid = (face.getAxis() == Direction.Axis.Z ? wx : wz) / 2;
        int dx = face.getAxis() == Direction.Axis.Z ? x0 + mid : (face == Direction.EAST ? x1 : x0);
        int dz = face.getAxis() == Direction.Axis.X ? z0 + mid : (face == Direction.SOUTH ? z1 : z0);
        BlockPos doorway = new BlockPos(dx, y, dz);
        set(doorway, Blocks.AIR.defaultBlockState());
        set(doorway.above(), Blocks.AIR.defaultBlockState());
        set(doorway.above(2), TRIM.defaultBlockState());
        BlockPos swing = doorway.relative(face.getOpposite()).relative(face.getClockWise());
        set(swing, HOUSE_DOOR.defaultBlockState());
        set(swing.above(), HOUSE_DOOR_TOP.defaultBlockState());
        // the gable roof, along the house's longer side
        boolean ridgeX = wx >= wz;
        int span = ridgeX ? wz : wx;
        for (int k = 0; k <= span / 2; k++) {
            int ry = top + 1 + k;
            for (int a = (ridgeX ? x0 : z0) - 1; a <= (ridgeX ? x1 : z1) + 1; a++) {
                int lo = (ridgeX ? z0 : x0) - 1 + k, hi = (ridgeX ? z1 : x1) + 1 - k;
                if (lo > hi) break;
                if (lo == hi) {
                    BlockPos p = ridgeX ? new BlockPos(a, ry, lo) : new BlockPos(lo, ry, a);
                    set(p, ROOF_SLABS.get(ri).defaultBlockState());
                    continue;
                }
                BlockPos pl = ridgeX ? new BlockPos(a, ry, lo) : new BlockPos(lo, ry, a);
                BlockPos ph = ridgeX ? new BlockPos(a, ry, hi) : new BlockPos(hi, ry, a);
                set(pl, ROOF_STAIRS.get(ri).defaultBlockState().setValue(StairBlock.FACING, ridgeX ? Direction.SOUTH : Direction.EAST).setValue(StairBlock.HALF, Half.BOTTOM));
                set(ph, ROOF_STAIRS.get(ri).defaultBlockState().setValue(StairBlock.FACING, ridgeX ? Direction.NORTH : Direction.WEST).setValue(StairBlock.HALF, Half.BOTTOM));
                // the gable ends filled in with siding, the rest of the inside under the roof with the roof itself
                for (int m = lo + 1; m < hi; m++) {
                    boolean end = a == (ridgeX ? x0 : z0) || a == (ridgeX ? x1 : z1);
                    BlockPos q = ridgeX ? new BlockPos(a, ry, m) : new BlockPos(m, ry, a);
                    if (a < (ridgeX ? x0 : z0) || a > (ridgeX ? x1 : z1)) continue;
                    set(q, end ? siding : ROOFS.get(ri).defaultBlockState());
                }
            }
        }
        // a brick chimney
        int cx = ridgeX ? x1 - 1 : x0 + 1, cz = ridgeX ? z0 + 1 : z1 - 1;
        for (int yy = top + 1; yy <= top + span / 2 + 3; yy++) set(cx, yy, cz, BRICK.defaultBlockState());
        interior(x0, y, z0, wx, wz, face);
        if (yard) {
            // a picket fence along the front of the yard, with a gap for the path; the path itself
            BlockPos out = doorway.relative(face);
            Direction along = face.getClockWise();
            BlockPos fenceMid = doorway.relative(face, 3);
            for (int k = -(Math.max(wx, wz) / 2) - 1; k <= Math.max(wx, wz) / 2 + 1; k++) {
                BlockPos f = fenceMid.relative(along, k);
                if (k == 0) continue;
                if (!get(f.getX(), y, f.getZ()).isAir() || isRoad(f.getX(), f.getZ()) || isSidewalk(f.getX(), f.getZ())) continue;
                set(f, PICKET_FENCE.defaultBlockState().setValue(PicketFenceBlock.AXIS, along.getAxis()));
            }
            for (int k = 1; k <= 4; k++) {
                BlockPos q = doorway.relative(face, k).below();
                if (isRoad(q.getX(), q.getZ())) break;
                set(q, SIDEWALK.defaultBlockState());
            }
        }
        houseCount++;
    }

    /**
     * The rooms of a little house. Downstairs, a parlour at the front (a fireplace, an armchair or
     * sofa, a radio or piano, a rug, a picture and a clock on the walls, a lamp hanging from the
     * ceiling) and the kitchen at the back (range, sink, hutch, refrigerator, a dinette table),
     * through a doorway in a plank partition. A ladder in the parlour's back corner goes up through
     * a hatch to a bedroom at the front (a quilted bed, a nightstand with its lamp, a chest of
     * drawers) and a bathroom at the back (a clawfoot tub, a pedestal sink, a toilet).
     */
    private void interior(int x0, int y, int z0, int wx, int wz, Direction face) {
        int W = face.getAxis() == Direction.Axis.Z ? wx : wz, D = face.getAxis() == Direction.Axis.Z ? wz : wx;
        Direction right = face.getClockWise(), back = face.getOpposite(), left = right.getOpposite();
        BlockPos origin = switch (face) {                                       // (u, v) = (0, 0): the front wall's left end, from inside
            case NORTH -> new BlockPos(x0, y, z0);
            case SOUTH -> new BlockPos(x0 + wx - 1, y, z0 + wz - 1);
            case WEST -> new BlockPos(x0, y, z0 + wz - 1);
            default -> new BlockPos(x0 + wx - 1, y, z0);
        };
        java.util.function.BiFunction<Integer, Integer, BlockPos> at = (u, v) -> origin.relative(right, u).relative(back, v);
        int pv = D / 2, mid = W / 2;
        BlockState planks = Blocks.SPRUCE_PLANKS.defaultBlockState();
        // the partitions, downstairs and up, each with a doorway in the middle
        for (int u = 1; u <= W - 2; u++)
            for (int dy : new int[]{0, 1, 2, 3, 5, 6, 7}) {
                BlockPos q = at.apply(u, pv).above(dy);
                boolean door = u == mid && (dy == 0 || dy == 1 || dy == 5 || dy == 6);
                set(q, door ? Blocks.AIR.defaultBlockState() : planks);
            }
        java.util.function.Function<Block, BlockState> f = b -> b.defaultBlockState();
        // the ladder up, in the parlour's back left corner, through a hatch
        BlockPos lad = at.apply(1, pv - 1);
        for (int dy = 0; dy <= 5; dy++)
            set(lad.above(dy), Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, right));
        // ---- the parlour
        place(at.apply(W - 2, 1), FIREPLACE, left);
        place(at.apply(W - 2, pv - 1), r.nextBoolean() ? PIANO : RADIO, left);
        place(at.apply(1, 1), r.nextBoolean() ? ARMCHAIR : STANDING_LAMP, right);
        if (W >= 8) place(at.apply(2, 1), ARMCHAIR, back);
        place(at.apply(mid, Math.max(1, pv - 1)), RUG, face);
        wall(at.apply(1, 1).above(2), left, PICTURE, right);
        wall(at.apply(mid, pv - 1).above(2), back, WALL_CLOCK, face);
        set(at.apply(mid, Math.max(1, pv / 2)).above(3), f.apply(CEILING_LAMP).setValue(DecorBlock.FACING, face));
        // ---- the kitchen, along the back wall
        int kv = D - 2;
        Block[] kit = {STOVE, SINK_COUNTER, CUPBOARD, ICEBOX};
        for (int k = 0; k < kit.length && 1 + k <= W - 2; k++) place(at.apply(1 + k, kv), kit[k], face);
        if (kv - 1 > pv) place(at.apply(W - 2, kv - 1), ROUND_TABLE, face);
        set(at.apply(mid, kv).above(3), f.apply(CEILING_LAMP).setValue(DecorBlock.FACING, face));
        // ---- upstairs
        int y2 = 5;
        place(at.apply(W - 2, 1).above(y2), BED, face);                          // foot to the front, head against the partition
        place(at.apply(W - 3, pv - 1).above(y2), NIGHTSTAND, face);
        place(at.apply(2, 1).above(y2), DRESSER, back);
        place(at.apply(mid, 1).above(y2), RUG, face);
        wall(at.apply(2, 1).above(y2 + 1), face, PICTURE, back);
        place(at.apply(1, kv).above(y2), BATHTUB, right);                        // along the back wall
        place(at.apply(W - 2, kv).above(y2), TOILET, face);
        place(at.apply(W - 2, pv + 1).above(y2), PEDESTAL_SINK, left);
    }

    /** A piece of furniture, if the spot's free (or just a rug or lamp). */
    private void place(BlockPos p, Block b, Direction facing) {
        BlockState here = level.getBlockState(p);
        if (!here.isAir() && !here.is(RUG)) return;
        set(p, b.defaultBlockState().setValue(DecorBlock.FACING, facing));
    }

    /** Something hung on the wall in direction {@code wallDir} from p (p itself being in the room). */
    private void wall(BlockPos p, Direction wallDir, Block b, Direction facing) {
        if (!level.getBlockState(p).isAir() || level.getBlockState(p.relative(wallDir)).isAir()) return;
        set(p, b.defaultBlockState().setValue(DecorBlock.FACING, facing));
    }

    // ------------------------------------------------------------------ cars, vans, siren poles, stop signs

    /** A crossing: stop signs on two corners, and (every other crossing) a siren pole on another. */
    private void crossing(int x, int z, boolean siren) {
        set(x - ROAD_W - 1, GROUND, z - ROAD_W - 1, STOP_SIGN.defaultBlockState().setValue(DecorBlock.FACING, Direction.NORTH));
        set(x + ROAD_W + 1, GROUND, z - ROAD_W - 1, STOP_SIGN.defaultBlockState().setValue(DecorBlock.FACING, Direction.EAST));
        if (siren) siren(x + ROAD_W + 1, z + ROAD_W + 1);
    }

    /** Cars and milk vans parked along both kerbs of one stretch of street, nose to tail with gaps. */
    private void parkAlong(int line, int s0, Direction.Axis axis) {
        for (int a = s0 + ROAD_W + 4; a <= s0 + GRID - ROAD_W - 9; a += 7 + r.nextInt(6))
            for (int side : new int[]{-1, 1}) {
                if (r.nextInt(3) == 0) continue;
                int across = line + side * (ROAD_W - 1);                       // the kerb lane, two blocks wide
                if (axis == Direction.Axis.Z) park(across, a, axis, side);
                else park(a, across, axis, side);
            }
    }

    private void siren(int x, int z) {
        set(x, GROUND, z, SIREN_POLE.defaultBlockState().setValue(DecorBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(r)));
    }

    /** A full-size car or milk van, parked with its side to the kerb on {@code side}, in the two lanes from (x, z). */
    private void park(int x, int z, Direction.Axis axis, int side) {
        if (Math.max(Math.abs(x), Math.abs(z)) <= SQUARE + 4) return;
        boolean van = r.nextInt(5) == 0;
        VehicleBlock b = (VehicleBlock) (van ? MILK_VAN : CARS.get(r.nextInt(CARS.size())));
        Direction facing = axis == Direction.Axis.Z ? (r.nextBoolean() ? Direction.NORTH : Direction.SOUTH) : (r.nextBoolean() ? Direction.EAST : Direction.WEST);
        // part 0 is the front-left: shift across so the car sits in the two cells (x, x+side) / (z, z+side) whichever way it faces
        Direction right = facing.getClockWise();
        for (int shift = -1; shift <= 0; shift++) {
            BlockPos origin = new BlockPos(x, GROUND, z).relative(right, shift);
            boolean ok = VehicleBlock.fits(level, origin, facing, b);
            Direction backDir = facing.getOpposite();
            for (int j = 0; j < b.length && ok; j++)
                for (int i = 0; i < b.width && ok; i++) {
                    BlockPos q = origin.relative(right, i).relative(backDir, j);
                    ok = isRoad(q.getX(), q.getZ()) && Math.max(Math.abs(q.getX()), Math.abs(q.getZ())) > SQUARE + 2;
                }
            if (!ok) continue;
            VehicleBlock.place(level, origin, facing, b, FLAGS);
            if (van) vans++;
            else cars++;
            return;
        }
    }

    // ------------------------------------------------------------------ the floating castle

    /** A white castle on an upside-down cone of mirror, hanging in the sky. Returns the middle of the castle's floor. */
    private BlockPos castle(int cx, int base, int cz) {
        int R = 17;
        // the cone, point down, 34 tall: just its shell
        for (int k = 0; k <= 34; k++) {
            int y = base - 34 + k;
            double rad = R * k / 34.0;
            int ir = (int) Math.ceil(rad);
            for (int dx = -ir; dx <= ir; dx++)
                for (int dz = -ir; dz <= ir; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d <= rad && d > rad - 1.6) set(cx + dx, y, cz + dz, MIRROR.defaultBlockState());
                }
        }
        for (int dx = -R; dx <= R; dx++)                                      // the cone's top, a floor of grass
            for (int dz = -R; dz <= R; dz++)
                if (Math.hypot(dx, dz) <= R) set(cx + dx, base, cz + dz, GRASS.defaultBlockState());
        int y = base + 1;
        // the keep: 11 x 11, 14 high, windows, a hipped red roof
        box(cx - 5, y - 1, cz - 5, cx + 5, y + 13, cz + 5, CASTLE_WALL.defaultBlockState(), true);
        for (int k = 0; k <= 6; k++)
            for (int dx = -6 + k; dx <= 6 - k; dx++)
                for (int dz = -6 + k; dz <= 6 - k; dz++)
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == 6 - k || k == 6) set(cx + dx, y + 14 + k, cz + dz, CASTLE_ROOF.defaultBlockState());
        for (int k = 2; k <= 11; k += 3)
            for (int s = -4; s <= 4; s += 4) {
                set(cx + s, y + k, cz - 5, CASTLE_WINDOW.defaultBlockState());
                set(cx + s, y + k, cz + 5, CASTLE_WINDOW.defaultBlockState());
                set(cx - 5, y + k, cz + s, CASTLE_WINDOW.defaultBlockState());
                set(cx + 5, y + k, cz + s, CASTLE_WINDOW.defaultBlockState());
            }
        // four round towers at the corners, taller, with pointed red roofs
        for (int[] c : new int[][]{{-8, -8}, {8, -8}, {-8, 8}, {8, 8}}) {
            int tx = cx + c[0], tz = cz + c[1], th = 18;
            for (int dy = 0; dy < th; dy++)
                for (int dx = -2; dx <= 2; dx++)
                    for (int dz = -2; dz <= 2; dz++)
                        if (Math.hypot(dx, dz) <= 2.3) set(tx + dx, y + dy, tz + dz, dy % 5 == 3 && Math.hypot(dx, dz) > 1.6 && (dx == 0 || dz == 0)
                                ? CASTLE_WINDOW.defaultBlockState() : CASTLE_WALL.defaultBlockState());
            for (int k = 0; k <= 6; k++) {
                double rr = 3 - k * 0.5;
                for (int dx = -3; dx <= 3; dx++)
                    for (int dz = -3; dz <= 3; dz++)
                        if (Math.hypot(dx, dz) <= rr) set(tx + dx, y + th + k, tz + dz, CASTLE_ROOF.defaultBlockState());
            }
        }
        // curtain walls between the towers, crenellated
        for (int a = -8; a <= 8; a++)
            for (int[] side : new int[][]{{a, -8}, {a, 8}, {-8, a}, {8, a}}) {
                for (int dy = 0; dy < 7; dy++) set(cx + side[0], y + dy, cz + side[1], CASTLE_WALL.defaultBlockState());
                if (Math.floorMod(a, 2) == 0) set(cx + side[0], y + 7, cz + side[1], CASTLE_WALL.defaultBlockState());
            }
        castleRooms(cx, y, cz);
        // a rope ladder hangs from the rim of the island all the way down to the ground, just off the north street
        int lx = cx + 4, lz = cz + R;
        for (int ly = GROUND; ly <= base + 1; ly++) set(lx, ly, lz, ROPE_LADDER.defaultBlockState().setValue(DecorBlock.FACING, Direction.SOUTH));
        set(lx, base, lz - 1, GRASS.defaultBlockState());
        ladderFoot = new BlockPos(lx, GROUND, lz);
        return new BlockPos(cx, y, cz);
    }


    /**
     * Inside the castle. A gate in the south curtain wall, a door in the keep's south side. Downstairs
     * the throne room: a red carpet from the door to a gold throne, suits of armour down both walls,
     * candelabras, tapestries. A ladder up to the great hall above: a long banquet table, candelabras;
     * the library along one wall, the armoury (weapon racks, and coffers with things in them) along the other.
     */
    private void castleRooms(int cx, int y, int cz) {
        BlockState air = Blocks.AIR.defaultBlockState(), stone = CASTLE_WALL.defaultBlockState();
        for (int dy = 0; dy <= 2; dy++) {
            set(cx, y + dy, cz + 8, air);                                        // the gate
            set(cx, y + dy, cz + 5, air);                                        // the keep's door
        }
        for (int dx = -4; dx <= 4; dx++)
            for (int dz = -4; dz <= 4; dz++) {
                set(cx + dx, y - 1, cz + dz, stone);                             // the throne room's floor
                set(cx + dx, y + 7, cz + dz, Blocks.SPRUCE_PLANKS.defaultBlockState());   // the great hall's
            }
        // ---- the throne room
        for (int dz = -3; dz <= 4; dz++) set(cx, y, cz + dz, Blocks.CARPET.red().defaultBlockState());
        place(new BlockPos(cx, y, cz - 4), THRONE, Direction.SOUTH);
        for (int dz = -2; dz <= 3; dz += 2) {
            place(new BlockPos(cx - 4, y, cz + dz), SUIT_OF_ARMOR, Direction.EAST);
            place(new BlockPos(cx + 4, y, cz + dz), SUIT_OF_ARMOR, Direction.WEST);
        }
        for (int dx : new int[]{-2, 2}) place(new BlockPos(cx + dx, y, cz - 4), CANDELABRA, Direction.SOUTH);
        for (int dz : new int[]{-3, 0, 3}) {
            wall(new BlockPos(cx - 4, y + 4, cz + dz), Direction.WEST, TAPESTRY, Direction.EAST);
            wall(new BlockPos(cx + 4, y + 4, cz + dz), Direction.EAST, TAPESTRY, Direction.WEST);
        }
        wall(new BlockPos(cx, y + 4, cz - 4), Direction.NORTH, TAPESTRY, Direction.SOUTH);
        // the ladder up, in the south-east corner
        for (int dy = 0; dy <= 8; dy++)
            set(cx + 4, y + dy, cz + 3, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.WEST));
        // ---- the great hall
        int y2 = y + 8;
        place(new BlockPos(cx, y2, cz), BANQUET_TABLE, Direction.NORTH);
        for (int dz : new int[]{-3, 3}) place(new BlockPos(cx, y2, cz + dz), CANDELABRA, Direction.NORTH);
        for (int dz = -4; dz <= 4; dz++) place(new BlockPos(cx - 4, y2, cz + dz), BOOKSHELF, Direction.EAST);       // the library
        place(new BlockPos(cx + 4, y2, cz - 4), WEAPON_RACK, Direction.WEST);                                   // the armoury
        place(new BlockPos(cx + 4, y2, cz - 3), WEAPON_RACK, Direction.WEST);
        place(new BlockPos(cx + 4, y2, cz - 1), COFFER, Direction.WEST);
        place(new BlockPos(cx + 4, y2, cz + 1), COFFER, Direction.WEST);
        place(new BlockPos(cx + 3, y2, cz - 4), SUIT_OF_ARMOR, Direction.SOUTH);
        place(new BlockPos(cx - 2, y2, cz - 4), COFFER, Direction.SOUTH);
        for (int dz : new int[]{-2, 2}) set(new BlockPos(cx + 2, y2 + 4, cz + dz), CEILING_LAMP.defaultBlockState().setValue(DecorBlock.FACING, Direction.NORTH));
    }

    private void box(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s, boolean hollow) {
        for (int x = x0; x <= x1; x++)
            for (int y = y0; y <= y1; y++)
                for (int z = z0; z <= z1; z++) {
                    boolean shell = x == x0 || x == x1 || y == y0 || y == y1 || z == z0 || z == z1;
                    if (!hollow || shell) set(x, y, z, s);
                }
    }
}
