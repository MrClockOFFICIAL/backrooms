package net.lal.backrooms.level94;

import static net.lal.backrooms.level94.Level94Blocks.*;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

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
 * Builds Motion (Level 94): endless round hills, mown in rings, with narrow roads winding through
 * the valleys between them, and on top of the hills little cream houses with red roofs, white
 * picket fences round their yards and worn paths down to the road; here and there a water tower or
 * a lone round tree on a hilltop, now and then a river winding along a valley. Stop signs where
 * roads meet, "no outlet" signs where they don't go anywhere, curve signs on the bends, a few old
 * cars and milk vans parked along the straights. Where you arrive, four roads meet at a paved
 * plaza round the fountain of Almond Water, with the door back out and a big welcome billboard; just
 * north of it, the castle stands on top of a tall cone of mirror.
 *
 * <p>The land is a grid of {@value #CELL}-block cells: one big round hill in each, wide enough to run into its
 * neighbours' (so it's hills everywhere, cut down only for the roads and rivers), roads along their
 * edges. It's built a cell at a time, nearest first, around wherever anyone is, so it never ends.
 * Everything about a cell (its hill, its roads, what's on top) comes from the world seed and the
 * cell's position, so it's the same every time and cells built later meet the earlier ones.
 */
public final class Level94Town {
    /** The ground: the grass is at {@code GROUND - 1}, you stand at {@code GROUND}. */
    public static final int GROUND = 64;
    /** The cells' size; how far either side of a road's middle is asphalt (then a block of kerb). */
    public static final int CELL = 96, ROAD = 3;
    /** The paved plaza round the fountain, where you arrive. */
    public static final int PLAZA = 14;
    /** The cell the castle's in (just north-east of the plaza). */
    public static final int CASTLE_I = 0, CASTLE_J = -1;
    /** The castle's cone: radius at the bottom and the top, and its height. */
    public static final int CONE_R = 34, CONE_TOP_R = 12, CONE_H = 58;
    /** The cell with the terraced pit down to the Dreamworld, out on the hills, and how wide it is at the rim. */
    public static final int PIT_I = 2, PIT_J = 1, PIT_R = 46, PIT_TUBE = 5;
    private static final int FLAGS = Block.UPDATE_CLIENTS;
    private static final int K_HILL = 0, K_CASTLE = 2;

    /** What's where around the plaza (fixed). */
    public record Town(BlockPos spawn, BlockPos door, BlockPos fountain, BlockPos castle, BlockPos ladderFoot) {}

    private final ServerLevel level;
    private final long seed;
    private RandomSource r;
    /** The cell being built, a piece at a time. */
    private final Deque<Runnable> work = new ArrayDeque<>();
    private int ci, cj;
    private boolean busy;
    /** As they're built (drained by {@link Level94}): new siren spots (poles and water towers), cellar doors. */
    public final List<BlockPos> sirens = new ArrayList<>(), cellars = new ArrayList<>();
    /** Running totals, for tests and the curious. */
    public int cars, vans, houseCount, towers, trees, rivers, stopSigns, noOutlets, curveSigns, fences, oddDoors, cellsBuilt;
    /** Where some of it is (for tests and photos): hilltop houses (the yard's middle, on the ground), water towers, signs, rivers. */
    public final List<BlockPos> houseSpots = new ArrayList<>(), towerSpots = new ArrayList<>(), stopSpots = new ArrayList<>(),
            noOutletSpots = new ArrayList<>(), curveSpots = new ArrayList<>(), riverSpots = new ArrayList<>();

    public Level94Town(ServerLevel level, long seed) {
        this.level = level;
        this.seed = seed;
        this.r = RandomSource.create(seed);
    }

    public ServerLevel level() {
        return level;
    }

    /** Where things are round the plaza. */
    public Town town() {
        BlockPos door = new BlockPos(-7, GROUND, -10);
        int cx = castleX(), cz = castleZ();
        return new Town(new BlockPos(-6, GROUND, -6), door, new BlockPos(0, GROUND, 0), new BlockPos(cx, GROUND - 1 + CONE_H + 1, cz),
                new BlockPos(cx + 3, GROUND, cz + 3));
    }

    public static int cellOf(double v) {
        return Math.floorDiv((int) Math.floor(v), CELL);
    }

    // ================================================================== the plan: pure functions of the seed and position

    private long hash(int a, int b, int salt) {
        long h = seed * 0x9E3779B97F4A7C15L + a * 0xC2B2AE3D27D4EB4FL + b * 0x165667B19E3779F9L + salt * 0x27D4EB2F165667C5L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 27;
        h *= 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }

    private double unit(int a, int b, int salt) {
        return (hash(a, b, salt) >>> 11) * 0x1.0p-53;
    }

    private static boolean nearPlaza(int i, int j) {
        return i >= -1 && i <= 0 && j >= -1 && j <= 0;
    }

    /** A road along the cell edge x = i*CELL, for z in cell row j. */
    public boolean vEdge(int i, int j) {
        if ((i == 0 && (j == 0 || j == -1)) || (j == -1 && (i == 1)) || (j == 0 && i == 1)) return true;  // the plaza's four roads, and on round the castle
        return unit(i, j, 1) < 0.66;
    }

    /** A road along the cell edge z = j*CELL, for x in cell column i. */
    public boolean hEdge(int i, int j) {
        if ((j == 0 && (i == 0 || i == -1)) || (j == -1 && i == 0)) return true;
        return unit(i, j, 2) < 0.66;
    }

    /** How far the road along an edge swings out to the side, and how many times. */
    private double amp(int i, int j, int salt) {
        double max = nearPlaza(i, j) || nearPlaza(i - 1, j - 1) ? 3 : 10;
        return (unit(i, j, salt + 10) * 2 - 1) * max;
    }

    private int waves(int i, int j, int salt) {
        return 1 + (int) (hash(i, j, salt + 20) & 1);
    }

    /** The middle of the road along a vertical edge, at z. */
    private double vMid(int i, int j, int z) {
        double t = (z - j * CELL) / (double) CELL;
        return i * CELL + amp(i, j, 1) * Math.sin(Math.PI * waves(i, j, 1) * t);
    }

    private double hMid(int i, int j, int x) {
        double t = (x - i * CELL) / (double) CELL;
        return j * CELL + amp(i, j, 2) * Math.sin(Math.PI * waves(i, j, 2) * t);
    }

    /** How far (across the road) the column is from the nearest road's middle; and whether that road runs along x. */
    private double roadDist(int x, int z) {
        double best = 1e9;
        int i = Math.floorDiv(x + CELL / 2, CELL), j = Math.floorDiv(z, CELL);
        if (vEdge(i, j)) best = Math.abs(x + 0.5 - vMid(i, j, z));
        int jj = Math.floorDiv(z + CELL / 2, CELL), ii = Math.floorDiv(x, CELL);
        if (hEdge(ii, jj)) best = Math.min(best, Math.abs(z + 0.5 - hMid(ii, jj, x)));
        return best;
    }

    private boolean roadAlongX(int x, int z) {
        int i = Math.floorDiv(x + CELL / 2, CELL), j = Math.floorDiv(z, CELL);
        double v = vEdge(i, j) ? Math.abs(x + 0.5 - vMid(i, j, z)) : 1e9;
        int jj = Math.floorDiv(z + CELL / 2, CELL), ii = Math.floorDiv(x, CELL);
        double h = hEdge(ii, jj) ? Math.abs(z + 0.5 - hMid(ii, jj, x)) : 1e9;
        return h < v;
    }

    private static double plazaDist(int x, int z) {
        return Math.hypot(x + 0.5, z + 0.5);
    }

    public boolean isRoad(int x, int z) {
        return roadDist(x, z) <= ROAD && plazaDist(x, z) > PLAZA + 1;
    }

    private boolean isCurb(int x, int z) {
        double d = roadDist(x, z);
        return d > ROAD && d <= ROAD + 1 && plazaDist(x, z) > PLAZA + 1;
    }

    private int kind(int i, int j) {
        return i == CASTLE_I && j == CASTLE_J ? K_CASTLE : K_HILL;
    }

    private double hillX(int i, int j) {
        return i * CELL + CELL / 2.0 + (unit(i, j, 4) * 2 - 1) * 6;
    }

    private double hillZ(int i, int j) {
        return j * CELL + CELL / 2.0 + (unit(i, j, 5) * 2 - 1) * 6;
    }

    /** Each cell's dome is wide enough to run into its neighbours': the hills never stop. */
    private double hillRad(int i, int j) {
        return 54 + unit(i, j, 6) * 12;
    }

    private double hillH(int i, int j) {
        return 16 + unit(i, j, 7) * 14;
    }

    private int castleX() {
        return CASTLE_I * CELL + CELL / 2;
    }

    private int castleZ() {
        return CASTLE_J * CELL + CELL / 2;
    }

    // ------------------------------------------------------------------ rivers: along some of the cell edges that have no road

    public boolean vRiver(int i, int j) {
        return !vEdge(i, j) && !nearPlaza(i, j) && !nearPlaza(i - 1, j) && unit(i, j, 30) < 0.35;
    }

    public boolean hRiver(int i, int j) {
        return !hEdge(i, j) && !nearPlaza(i, j) && !nearPlaza(i, j - 1) && unit(i, j, 31) < 0.35;
    }

    /** Across-the-water distance from the middle of the nearest river (they wind like the roads). */
    private double riverDist(int x, int z) {
        double best = 1e9;
        int i = Math.floorDiv(x + CELL / 2, CELL), j = Math.floorDiv(z, CELL);
        if (vRiver(i, j)) best = Math.abs(x + 0.5 - vMid(i, j, z));
        int jj = Math.floorDiv(z + CELL / 2, CELL), ii = Math.floorDiv(x, CELL);
        if (hRiver(ii, jj)) best = Math.min(best, Math.abs(z + 0.5 - hMid(ii, jj, x)));
        return best;
    }

    /** Water this far either side of a river's middle; its banks are cut down like a road's. */
    public static final double RIVER = 2.6;

    private static double smooth(double t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    /** A slow swell under everything, so even the saddles between hills roll. */
    private double swell(int x, int z) {
        return 3 + 1.6 * Math.sin(x * 0.043 + seed % 7) * Math.cos(z * 0.037 + seed % 5) + 1.2 * Math.sin((x + z) * 0.021 + seed % 3);
    }

    /**
     * How high the ground stands above the road (the level everything's cut down to). It's hills
     * everywhere: each cell's round dome, running into its neighbours' over a gentle swell. Only the
     * roads (with a strip of flat verge either side), the rivers, the plaza and the castle's cone are
     * cut down to the flat; the banks rise from them into the hills.
     */
    private double height(int x, int z) {
        int i = Math.floorDiv(x, CELL), j = Math.floorDiv(z, CELL);
        double h = swell(x, z);
        for (int di = -1; di <= 1; di++)
            for (int dj = -1; dj <= 1; dj++) {
                int ni = i + di, nj = j + dj;
                if (kind(ni, nj) == K_CASTLE) continue;
                double d = Math.hypot(x + 0.5 - hillX(ni, nj), z + 0.5 - hillZ(ni, nj)), rad = hillRad(ni, nj);
                if (d >= rad) continue;
                double q = d / rad;
                h = Math.max(h, hillH(ni, nj) * Math.pow(1 - q * q, 1.15) + 1);
            }
        // cut down to the roads, the rivers, the plaza and the cone
        double cut = smooth((roadDist(x, z) - ROAD - 4) / 20.0);           // a gentle grassy bank up from the verge
        cut = Math.min(cut, smooth((riverDist(x, z) - RIVER - 3) / 16.0));
        cut = Math.min(cut, smooth((plazaDist(x, z) - PLAZA - 6) / 12.0));
        cut = Math.min(cut, smooth((Math.hypot(x + 0.5 - castleX(), z + 0.5 - castleZ()) - CONE_R - 3) / 12.0));
        return h * cut;
    }

    // ================================================================== building, a cell at a time

    public boolean busy() {
        return busy;
    }

    public int[] current() {
        return busy ? new int[]{ci, cj} : null;
    }

    /** Lays out the work for one cell: its ground, a strip at a time, then everything that stands on it. */
    public void startCell(int i, int j) {
        work.clear();
        ci = i;
        cj = j;
        busy = true;
        for (int sx = 0; sx < CELL; sx += 16)
            for (int sz = 0; sz < CELL; sz += 16) {
                final int x0 = i * CELL + sx, z0 = j * CELL + sz;
                work.add(() -> ground(x0, z0));
            }
        work.add(() -> features(i, j));
    }

    /** Does the cell's work for up to this long. True when the cell's done. */
    public boolean run(long nanos) {
        long until = System.nanoTime() + nanos;
        while (!work.isEmpty() && System.nanoTime() < until) work.poll().run();
        if (busy && work.isEmpty()) {
            busy = false;
            cellsBuilt++;
            resendLight(ci * CELL - 16, cj * CELL - 16, (ci + 1) * CELL + 16, (cj + 1) * CELL + 16);
            return true;
        }
        return false;
    }

    /** Builds a whole cell now. */
    public void buildCell(int i, int j) {
        startCell(i, j);
        run(Long.MAX_VALUE / 4);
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

    /**
     * Built under chunks players may already have: once the light engine's caught up, send the
     * chunks again with their light, so nothing's left black on screen.
     */
    private void resendLight(int minX, int minZ, int maxX, int maxZ) {
        var chunks = level.getChunkSource();
        var light = chunks.getLightEngine();
        for (int cx = minX >> 4; cx <= maxX >> 4; cx++)
            for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
                final int fx = cx, fz = cz;
                light.waitForPendingTasks(cx, cz).thenRunAsync(() -> {
                    var pos = new net.minecraft.world.level.ChunkPos(fx, fz);
                    var players = chunks.chunkMap.getPlayers(pos, false);
                    var chunk = chunks.getChunkNow(fx, fz);
                    if (players.isEmpty() || chunk == null) return;
                    var packet = new net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket(chunk, chunks.getLightEngine(), null, null);
                    for (var pl : players) pl.connection.send(packet);
                }, level.getServer());
            }
    }

    // ------------------------------------------------------------------ the ground

    private BlockState grass(boolean dark) {
        return (dark ? GRASS_DARK : GRASS).defaultBlockState();
    }

    private BlockState grassSlab(boolean dark) {
        return (dark ? GRASS_DARK_SLAB : GRASS_SLAB).defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
    }

    /** Mown in rings: up the hills by height, on the flat by distance from the cell's hill. */
    private boolean stripe(int x, int z, int top) {
        if (top >= GROUND) return ((top - GROUND) / 2) % 2 == 1;
        int i = Math.floorDiv(x, CELL), j = Math.floorDiv(z, CELL);
        return ((int) (Math.hypot(x + 0.5 - hillX(i, j), z + 0.5 - hillZ(i, j)) / 3)) % 2 == 1;
    }

    /** A 16 x 16 piece of ground: hill, verge, road, kerb, river, plaza. Only ever at or below the surface, so it never knocks anything down. */
    private void ground(int x0, int z0) {
        for (int x = x0; x < x0 + 16; x++)
            for (int z = z0; z < z0 + 16; z++) {
                BlockState was = get(x, GROUND - 1, z);
                if (was.is(PATH)) continue;                                     // a path laid from a neighbouring cell
                double pd = plazaDist(x, z), rd = roadDist(x, z);
                set(x, GROUND - 3, z, DIRT.defaultBlockState());
                set(x, GROUND - 2, z, DIRT.defaultBlockState());
                if (pd <= PLAZA) { set(x, GROUND - 1, z, SIDEWALK.defaultBlockState()); continue; }
                if (pd <= PLAZA + 1) { set(x, GROUND - 1, z, CURB.defaultBlockState()); continue; }
                if (rd <= ROAD) {
                    boolean line = rd < 0.5 && Math.floorMod(roadAlongX(x, z) ? x : z, 8) < 4;
                    set(x, GROUND - 1, z, (line ? ROAD_LINE : Level94Blocks.ROAD).defaultBlockState());
                    continue;
                }
                if (rd <= ROAD + 1) { set(x, GROUND - 1, z, CURB.defaultBlockState()); continue; }
                double wd = riverDist(x, z);
                if (wd <= RIVER) {                                              // a river: a block below the verge, three deep, on a dark bed
                    set(x, GROUND - 5, z, ROOF_SLATE.defaultBlockState());
                    for (int y = GROUND - 4; y <= GROUND - 2; y++) set(x, y, z, Blocks.WATER.defaultBlockState());
                    continue;
                }
                if (wd <= RIVER + 1.2) set(x, GROUND - 4, z, DIRT.defaultBlockState());   // holding the water in
                double h = height(x, z);
                int hi = (int) Math.floor(h);
                int top = GROUND - 1 + hi;
                // a hill is a shell: from a little under its lowest neighbour up to the top
                int low = hi;
                for (int[] n : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) low = Math.min(low, (int) Math.floor(Math.max(0, height(x + n[0], z + n[1]))));
                boolean dark = stripe(x, z, top);
                for (int y = GROUND - 1 + Math.max(0, low - 2); y < top; y++) set(x, y, z, y >= top - 3 ? grass(dark) : DIRT.defaultBlockState());
                set(x, top, z, grass(dark));
                if (h - hi >= 0.5) set(x, top + 1, z, grassSlab(dark));          // a half step, so the dome's smooth
            }
    }

    /** The top of the ground in a column, as built (the block you'd stand on, slab or not). */
    private int surfaceY(int x, int z) {
        double h = height(x, z);
        if (h <= 0) return GROUND - 1;
        return GROUND - 1 + (int) Math.floor(h);
    }

    // ------------------------------------------------------------------ what stands on a cell

    private void features(int i, int j) {
        r = RandomSource.create(hash(i, j, 99));
        int k = kind(i, j);
        if (i == 0 && j == 0) plaza();
        if (k == K_CASTLE) castle(castleX(), GROUND - 1, castleZ());
        else hilltop(i, j);
        if (nearPit(i, j)) pit(i, j);
        riverside(i, j);
        roadside(i, j);
    }

    /** The castle's middle (x, z). */
    public int[] castleCenter() {
        return new int[]{castleX(), castleZ()};
    }

    /** Where the pit is: the middle of its hill (x, z). */
    public int[] pitCenter() {
        return new int[]{(int) Math.round(hillX(PIT_I, PIT_J)), (int) Math.round(hillZ(PIT_I, PIT_J))};
    }

    /** How far a crater's wall has dropped, this far from the middle: shallow at the rim, steepening to the shaft. */
    private static int pitDepth(double d) {
        if (d <= PIT_TUBE) return 400;
        if (d >= PIT_R) return 0;
        return (int) Math.round(66 * Math.pow(1 - (d - PIT_TUBE) / (PIT_R - PIT_TUBE), 2.4));
    }

    /** Is any of this cell within reach of the pit? */
    private boolean nearPit(int i, int j) {
        int[] c = pitCenter();
        return c[0] + PIT_R >= i * CELL && c[0] - PIT_R < (i + 1) * CELL && c[1] + PIT_R >= j * CELL && c[1] - PIT_R < (j + 1) * CELL;
    }

    /**
     * A huge round crater in the hills: a wide bowl of one-block rings that steepens into a narrow shaft going all the way down.
     * Fall in and you land in the Dreamworld. Each cell carves only its own part of it (the pit is wider than one cell).
     */
    private void pit(int i, int j) {
        int[] c = pitCenter();
        int x0 = Math.max(c[0] - PIT_R, i * CELL), x1 = Math.min(c[0] + PIT_R, (i + 1) * CELL - 1);
        int z0 = Math.max(c[1] - PIT_R, j * CELL), z1 = Math.min(c[1] + PIT_R, (j + 1) * CELL - 1);
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                double d = Math.hypot(x - c[0], z - c[1]);
                if (d >= PIT_R) continue;
                int top = surfaceY(x, z);
                int depth = pitDepth(d);
                int floor = depth >= 400 ? 1 : Math.max(1, top - depth);
                if (depth >= 400) { for (int y = floor; y <= top + 40; y++) set(x, y, z, Blocks.AIR.defaultBlockState()); continue; }
                for (int y = floor + 1; y <= top + 40; y++) set(x, y, z, Blocks.AIR.defaultBlockState());
                int lowest = d <= PIT_TUBE + 2 ? 1 : Math.max(1, floor - 6);          // what shows of a wall is grass, all the way down
                for (int y = lowest; y <= floor; y++) set(x, y, z, grass(((y / 3) & 1) == 0));
            }
    }

    /** The corner of this cell, the roads along its west and north edges, and the verges beside them. */
    private void roadside(int i, int j) {
        int x0 = i * CELL, z0 = j * CELL;
        int deg = corner(i, j);
        // the crossing at the cell's north-west corner
        if (!(i == 0 && j == 0) && deg >= 3) {
            stop(x0 - ROAD - 2, z0 - ROAD - 2, Direction.NORTH);
            stop(x0 + ROAD + 2, z0 + ROAD + 2, Direction.SOUTH);
            if (r.nextInt(3) == 0) siren(x0 + ROAD + 2, z0 - ROAD - 2);
        }
        // the west edge (runs along z) and the north edge (runs along x)
        if (vEdge(i, j)) edgeThings(true, i, j);
        if (hEdge(i, j)) edgeThings(false, i, j);
        // short runs of picket fence along the verges, and a tree or two on the hillsides
        for (int n = 0; n < 2; n++) fenceRun(i, j);
        for (int n = 0; n < 1 + r.nextInt(3); n++) {
            int x = x0 + 8 + r.nextInt(CELL - 16), z = z0 + 8 + r.nextInt(CELL - 16);
            if (roadDist(x, z) < ROAD + 8 || riverDist(x, z) < RIVER + 6 || Math.hypot(x - hillX(i, j), z - hillZ(i, j)) < 16 || height(x, z) < 3) continue;
            int y = standY(x, z);
            if (!get(x, y, z).isAir() || !get(x, y + 6, z).isAir()) continue;
            tree(x, y, z, 3 + r.nextInt(2), 2);
            trees++;
        }
    }

    /** How many roads meet at the corner (i*CELL, j*CELL). */
    private int corner(int i, int j) {
        return (vEdge(i, j - 1) ? 1 : 0) + (vEdge(i, j) ? 1 : 0) + (hEdge(i - 1, j) ? 1 : 0) + (hEdge(i, j) ? 1 : 0);
    }

    /** A point on an edge's road, a fraction t of the way along, and its offset to the side. */
    private int[] onEdge(boolean vertical, int i, int j, double t, int side) {
        if (vertical) {
            int z = j * CELL + (int) (t * CELL);
            return new int[]{(int) Math.floor(vMid(i, j, z)) + side, z};
        }
        int x = i * CELL + (int) (t * CELL);
        return new int[]{x, (int) Math.floor(hMid(i, j, x)) + side};
    }

    private void edgeThings(boolean vertical, int i, int j) {
        // the corners at each end: (i, j) at the start; the far end
        int startDeg = corner(i, j), endDeg = vertical ? corner(i, j + 1) : corner(i + 1, j);
        Direction along = vertical ? Direction.SOUTH : Direction.EAST;
        if (endDeg == 1 && startDeg >= 2) {                                    // this road goes nowhere: say so where it starts
            int[] p = onEdge(vertical, i, j, 0.12, ROAD + 2);
            if (sign(p[0], p[1], NO_OUTLET_SIGN, along.getOpposite())) { noOutlets++; noOutletSpots.add(lastSign); }
        } else if (startDeg == 1 && endDeg >= 2) {
            int[] p = onEdge(vertical, i, j, 0.88, -(ROAD + 2));
            if (sign(p[0], p[1], NO_OUTLET_SIGN, along)) { noOutlets++; noOutletSpots.add(lastSign); }
        }
        double a = amp(i, j, vertical ? 1 : 2);
        if (Math.abs(a) >= 6) {                                                // a bendy one: warn of the curve
            int[] p = onEdge(vertical, i, j, 0.08, ROAD + 2);
            if (sign(p[0], p[1], CURVE_SIGN, along.getOpposite())) { curveSigns++; curveSpots.add(lastSign); }
            int[] q = onEdge(vertical, i, j, 0.92, -(ROAD + 2));
            if (sign(q[0], q[1], CURVE_SIGN, along)) curveSigns++;
        }
        if (Math.abs(a) <= 3.5 && r.nextInt(3) != 0) {                         // a straight one: someone's parked
            int[] p = onEdge(vertical, i, j, 0.3 + r.nextDouble() * 0.4, 1);
            park(p[0], p[1], vertical ? Direction.Axis.Z : Direction.Axis.X);
        }
    }

    /** Where something stands on the ground in this column (any half slab of lawn taken up to make room). */
    private int standY(int x, int z) {
        double h = height(x, z);
        int top = GROUND - 1 + (int) Math.floor(Math.max(0, h));
        BlockState above = get(x, top + 1, z);
        if (above.is(GRASS_SLAB) || above.is(GRASS_DARK_SLAB)) set(x, top + 1, z, Blocks.AIR.defaultBlockState());
        return top + 1;
    }

    private boolean sign(int x, int z, Block b, Direction facing) {
        if (isRoad(x, z) || isCurb(x, z) || height(x, z) > 2.5 || riverDist(x, z) <= RIVER + 1 || plazaDist(x, z) <= PLAZA + 2) return false;
        int y = standY(x, z);
        if (!get(x, y, z).isAir()) return false;
        set(x, y, z, b.defaultBlockState().setValue(DecorBlock.FACING, facing));
        lastSign = new BlockPos(x, y, z);
        return true;
    }

    private BlockPos lastSign;

    private void stop(int x, int z, Direction facing) {
        if (sign(x, z, STOP_SIGN, facing)) { stopSigns++; stopSpots.add(lastSign); }
    }

    private void siren(int x, int z) {
        if (sign(x, z, SIREN_POLE, Direction.Plane.HORIZONTAL.getRandomDirection(r))) sirens.add(lastSign);
    }

    /** A short run of picket fence on the verge, beside one of the cell's roads. */
    private void fenceRun(int i, int j) {
        boolean vertical = r.nextBoolean();
        if (vertical ? !vEdge(i, j) : !hEdge(i, j)) return;
        int side = (r.nextBoolean() ? 1 : -1) * (ROAD + 3 + r.nextInt(3));
        int[] p = onEdge(vertical, i, j, 0.2 + r.nextDouble() * 0.5, side);
        int len = 6 + r.nextInt(6);
        Direction along = vertical ? Direction.SOUTH : Direction.EAST;
        BlockState f = PICKET_FENCE.defaultBlockState().setValue(PicketFenceBlock.AXIS, along.getAxis());
        BlockPos at = new BlockPos(p[0], GROUND, p[1]);
        for (int k = 0; k < len; k++) {
            BlockPos q = at.relative(along, k);
            int qx = q.getX(), qz = q.getZ();
            if (height(qx, qz) > 3 || roadDist(qx, qz) <= ROAD + 1 || riverDist(qx, qz) <= RIVER + 1 || plazaDist(qx, qz) <= PLAZA + 2) break;
            int y = standY(qx, qz);
            if (!get(qx, y, qz).isAir()) break;
            set(qx, y, qz, f);
        }
        fences++;
    }

    /** A full-size car or milk van, parked in the lane from (x, z), lengthways along the road. */
    private void park(int x, int z, Direction.Axis axis) {
        park(x, z, axis, r.nextInt(5) == 0);
    }

    private void park(int x, int z, Direction.Axis axis, boolean van) {
        VehicleBlock b = (VehicleBlock) (van ? MILK_VAN : CARS.get(r.nextInt(CARS.size())));
        Direction facing = axis == Direction.Axis.Z ? Direction.SOUTH : Direction.EAST;
        Direction right = facing.getClockWise(), back = facing.getOpposite();
        for (int shift = -1; shift <= 0; shift++) {
            BlockPos origin = new BlockPos(x, GROUND, z).relative(right, shift);
            boolean ok = VehicleBlock.fits(level, origin, facing, b);
            for (int jj = 0; jj < b.length && ok; jj++)
                for (int ii = 0; ii < b.width && ok; ii++) {
                    BlockPos q = origin.relative(right, ii).relative(back, jj);
                    ok = isRoad(q.getX(), q.getZ());
                }
            if (!ok) continue;
            VehicleBlock.place(level, origin, facing, b, FLAGS);
            if (van) vans++;
            else cars++;
            return;
        }
    }

    // ------------------------------------------------------------------ on top of the hill

    private void hilltop(int i, int j) {
        int hx = (int) Math.floor(hillX(i, j)), hz = (int) Math.floor(hillZ(i, j));
        double rad = hillRad(i, j);
        int top = surfaceY(hx, hz);
        if (top < GROUND + 6) { if (top > GROUND) { tree(hx, top + 1, hz, 4, 3); trees++; } return; }
        double roll = unit(i, j, 8);
        if (i == 0 && j == 0) roll = 0;                                         // a house you can see from the plaza
        if (roll < 0.62) house(i, j, hx, hz, top);
        else if (roll < 0.76) {
            pad(hx, hz, 4, top);
            waterTower(hx, top + 1, hz);
            towers++;
            towerSpots.add(new BlockPos(hx, top, hz));
            sirens.add(new BlockPos(hx, top + 14, hz));
        } else if (roll < 0.94) {
            tree(hx, top + 1, hz, 4, 3);
            trees++;
        }
        if (rad >= 31 && roll >= 0.62 && unit(i, j, 9) < 0.55) cellar(hx, hz, toRoad(i, j, hx, hz));
    }

    /** Levels the hilltop into a yard of this radius, one block below the peak. Returns the yard's ground level. */
    private int pad(int hx, int hz, int rad, int top) {
        int y = top - 1;
        for (int dx = -rad - 1; dx <= rad + 1; dx++)
            for (int dz = -rad - 1; dz <= rad + 1; dz++) {
                if (Math.hypot(dx, dz) > rad + 0.5) continue;
                int x = hx + dx, z = hz + dz;
                for (int yy = y + 1; yy <= y + 3; yy++) set(x, yy, z, Blocks.AIR.defaultBlockState());
                set(x, y, z, grass(stripe(x, z, y)));
                set(x, y - 1, z, DIRT.defaultBlockState());
                set(x, y - 2, z, DIRT.defaultBlockState());
            }
        return y;
    }

    /** Which way's the nearest road from the hilltop. */
    private Direction toRoad(int i, int j, int hx, int hz) {
        Direction best = Direction.SOUTH;
        double bd = 1e9;
        double[] dist = {hz - j * CELL, (j + 1) * CELL - hz, hx - i * CELL, (i + 1) * CELL - hx};
        boolean[] has = {hEdge(i, j), hEdge(i, j + 1), vEdge(i, j), vEdge(i + 1, j)};
        Direction[] dirs = {Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST};
        for (int k = 0; k < 4; k++) if (has[k] && dist[k] < bd) { bd = dist[k]; best = dirs[k]; }
        return best;
    }

    /**
     * A little cream house on the hilltop, facing the nearest road: a yard levelled round it, a white
     * picket fence round the yard (a gap at the front), and a worn path from the gate down the hill
     * to the road. Now and then one has an odd door inside, in the back of the kitchen.
     */
    private void house(int i, int j, int hx, int hz, int top) {
        Direction face = toRoad(i, j, hx, hz);
        int y = pad(hx, hz, 7, top) + 1;
        boolean alongZ = face.getAxis() == Direction.Axis.Z;
        int wx = alongZ ? 8 : 9, wz = alongZ ? 9 : 8;
        int x0 = hx - wx / 2, z0 = hz - wz / 2;
        house(x0, y, z0, wx, wz, face);
        houseSpots.add(new BlockPos(hx, y, hz));
        if (unit(i, j, 11) < 0.12) oddDoor(x0, y, z0, wx, wz, face);
        // the fence round the yard
        for (int dx = -8; dx <= 8; dx++)
            for (int dz = -8; dz <= 8; dz++) {
                double d = Math.hypot(dx, dz);
                if (d < 6.6 || d > 7.4) continue;
                int along = face.getStepX() * dx + face.getStepZ() * dz, across = Math.abs(face.getStepZ() * dx - face.getStepX() * dz);
                if (along > 4 && across <= 1) continue;                         // the gate
                Direction.Axis ax = Math.abs(dx) > Math.abs(dz) ? Direction.Axis.Z : Direction.Axis.X;
                if (level.getBlockState(new BlockPos(hx + dx, y, hz + dz)).isAir())
                    set(hx + dx, y, hz + dz, PICKET_FENCE.defaultBlockState().setValue(PicketFenceBlock.AXIS, ax));
            }
        // the path down to the road, two wide
        BlockPos p = new BlockPos(hx, y - 1, hz).relative(face, 5);
        Direction side = face.getClockWise();
        for (int k = 0; k < 80; k++) {
            int x = p.getX(), z = p.getZ();
            if (roadDist(x, z) <= ROAD + 1 || plazaDist(x, z) <= PLAZA + 1) break;
            for (int s = 0; s <= 1; s++) {
                int qx = x + side.getStepX() * s, qz = z + side.getStepZ() * s;
                if (roadDist(qx, qz) <= ROAD + 1) continue;
                int sy = Math.hypot(qx - hx, qz - hz) <= 7.5 ? y - 1 : surfaceY(qx, qz);
                set(qx, sy, qz, PATH.defaultBlockState());
                BlockState above = get(qx, sy + 1, qz);
                if (above.is(GRASS_SLAB) || above.is(GRASS_DARK_SLAB)) set(qx, sy + 1, qz, Blocks.AIR.defaultBlockState());
            }
            p = p.relative(face);
        }
    }

    /** The odd door back out, in the back wall of the kitchen. */
    private void oddDoor(int x0, int y, int z0, int wx, int wz, Direction face) {
        Direction right = face.getClockWise(), back = face.getOpposite();
        BlockPos origin = switch (face) {
            case NORTH -> new BlockPos(x0, y, z0);
            case SOUTH -> new BlockPos(x0 + wx - 1, y, z0 + wz - 1);
            case WEST -> new BlockPos(x0, y, z0 + wz - 1);
            default -> new BlockPos(x0 + wx - 1, y, z0);
        };
        int W = face.getAxis() == Direction.Axis.Z ? wx : wz, D = face.getAxis() == Direction.Axis.Z ? wz : wx;
        BlockPos at = origin.relative(right, W - 2).relative(back, D - 2);
        if (!level.getBlockState(at).isAir()) return;
        set(at, DOOR.defaultBlockState().setValue(DecorBlock.FACING, face));
        oddDoors++;
    }

    /** A water tower: four tall legs, a round white tank with a band round it, a pointed roof. Its speaker plays the tune by day. */
    private void waterTower(int cx, int y0, int cz) {
        for (int[] l : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}})
            for (int y = y0; y < y0 + 11; y++) set(cx + l[0], y, cz + l[1], POST.defaultBlockState());
        for (int y = y0 + 11; y < y0 + 16; y++)
            for (int dx = -3; dx <= 3; dx++)
                for (int dz = -3; dz <= 3; dz++)
                    if (Math.hypot(dx, dz) <= 3.3) set(cx + dx, y, cz + dz, (y == y0 + 13 ? ROOF_SLATE : TANK).defaultBlockState());
        for (int k = 0; k < 3; k++)
            for (int dx = -3; dx <= 3; dx++)
                for (int dz = -3; dz <= 3; dz++)
                    if (Math.hypot(dx, dz) <= 2.6 - k) set(cx + dx, y0 + 16 + k, cz + dz, ROOF_SLATE.defaultBlockState());
        set(cx, y0 + 19, cz, ROOF_SLATE_SLAB.defaultBlockState());
    }

    /** A lollipop tree: a trunk, then a round ball of leaves. */
    private void tree(int x, int y, int z, int trunk, int rad) {
        for (int k = 0; k < trunk; k++) set(x, y + k, z, LOG.defaultBlockState());
        int cy = y + trunk + rad - 1;
        for (int dx = -rad; dx <= rad; dx++)
            for (int dy = -rad; dy <= rad; dy++)
                for (int dz = -rad; dz <= rad; dz++)
                    if (dx * dx + dy * dy + dz * dz <= rad * rad + rad) set(x + dx, cy + dy, z + dz, LEAVES.defaultBlockState());
    }

    /**
     * A root cellar dug into the hill: a timbered tunnel in from the side facing the road, to a
     * plank room in the hill's heart, lit by hanging lanterns, with barrels, shelves of preserves,
     * a workbench and a rug.
     */
    private void cellar(int cx, int cz, Direction out) {
        int y = GROUND;
        BlockState planks = Blocks.SPRUCE_PLANKS.defaultBlockState(), log = LOG.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        for (int dx = -4; dx <= 4; dx++)
            for (int dz = -4; dz <= 4; dz++)
                for (int dy = -1; dy <= 4; dy++) {
                    boolean shell = Math.abs(dx) == 4 || Math.abs(dz) == 4 || dy == -1 || dy == 4;
                    boolean post = Math.abs(dx) == 4 && Math.abs(dz) == 4;
                    set(cx + dx, y + dy, cz + dz, post ? log : shell ? planks : air);
                }
        Direction side = out.getClockWise();
        BlockPos p = new BlockPos(cx, y, cz).relative(out, 4);
        for (int k = 0; k < 60; k++) {
            boolean outside = height(p.getX(), p.getZ()) < 3;
            for (int s2 = -1; s2 <= 1; s2++)
                for (int dy = -1; dy <= 3; dy++) {
                    BlockPos q = p.relative(side, s2).above(dy);
                    boolean inside = s2 == 0 && dy >= 0 && dy <= 1;
                    if (outside && !inside && dy >= 0) continue;
                    set(q, inside ? air : (k % 4 == 0 && s2 != 0 && dy < 3) || (k % 4 == 0 && dy == 2) ? log : planks);
                }
            if (outside) {
                set(p.below(), PATH.defaultBlockState());
                cellars.add(p.immutable());
                break;
            }
            if (k % 6 == 3) set(p.above(1), LANTERN.defaultBlockState().setValue(DecorBlock.FACING, out));
            p = p.relative(out);
        }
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

    // ------------------------------------------------------------------ rivers: a guardrail where a road runs beside one

    private void riverside(int i, int j) {
        boolean any = vRiver(i, j) || hRiver(i, j);
        if (!any) return;
        rivers++;
        int[] p = onEdge(vRiver(i, j), i, j, 0.5, 0);
        riverSpots.add(new BlockPos(p[0], GROUND - 2, p[1]));
        for (int x = i * CELL - 6; x < (i + 1) * CELL + 6; x++)
            for (int z = j * CELL - 6; z < (j + 1) * CELL + 6; z++) {
                if (!isCurb(x, z) || riverDist(x, z) > RIVER + 9 || !get(x, GROUND, z).isAir()) continue;
                set(x, GROUND, z, GUARDRAIL.defaultBlockState().setValue(PicketFenceBlock.AXIS, roadAlongX(x, z) ? Direction.Axis.X : Direction.Axis.Z));
            }
    }

    // ------------------------------------------------------------------ the plaza: fountain, door, billboard

    private void plaza() {
        int R = 6;
        for (int x = -R; x <= R; x++)
            for (int z = -R; z <= R; z++) {
                double d = Math.hypot(x, z);
                if (d > R + 0.5) continue;
                set(x, GROUND - 1, z, FOUNTAIN_STONE.defaultBlockState());
                if (d > R - 0.7) set(x, GROUND, z, FOUNTAIN_STONE.defaultBlockState());
                else set(x, GROUND, z, ALMOND_WATER.defaultBlockState());
            }
        for (int x = -1; x <= 1; x++)
            for (int z = -1; z <= 1; z++)
                for (int y = GROUND; y <= GROUND + 3; y++) set(x, y, z, FOUNTAIN_STONE.defaultBlockState());
        for (int x = -3; x <= 3; x++)
            for (int z = -3; z <= 3; z++) {
                double d = Math.hypot(x, z);
                if (d > 3.4 || (Math.abs(x) <= 1 && Math.abs(z) <= 1)) continue;
                set(x, GROUND + 3, z, FOUNTAIN_STONE.defaultBlockState());
                set(x, GROUND + 4, z, d > 2.6 ? FOUNTAIN_STONE.defaultBlockState() : ALMOND_WATER.defaultBlockState());
            }
        set(0, GROUND + 4, 0, FOUNTAIN_STONE.defaultBlockState());
        set(0, GROUND + 5, 0, FOUNTAIN_SPOUT.defaultBlockState());
        // the odd door back out, in a little white arch on the plaza's north-west side
        Town t = town();
        BlockPos door = t.door();
        for (int dx = -2; dx <= 2; dx++)
            for (int dy = 0; dy <= 3; dy++) set(door.getX() + dx, GROUND + dy, door.getZ() - 1, TRIM.defaultBlockState());
        for (int dx = -2; dx <= 2; dx++) set(door.getX() + dx, GROUND + 4, door.getZ() - 1, ROOF_RED_SLAB.defaultBlockState());
        set(door, DOOR.defaultBlockState().setValue(DecorBlock.FACING, Direction.SOUTH));
        // siren poles round the plaza
        for (int[] c : new int[][]{{-10, 10}, {10, 10}, {10, -10}}) {
            set(c[0], GROUND, c[1], SIREN_POLE.defaultBlockState().setValue(DecorBlock.FACING, Direction.NORTH));
            sirens.add(new BlockPos(c[0], GROUND, c[1]));
        }
        // the welcome billboard, beside the road south out of the plaza, facing it
        int bx = ROAD + 4, bz = PLAZA + 10;
        for (int dy = 0; dy < 2; dy++) {
            set(bx, GROUND + dy, bz, POST.defaultBlockState());
            set(bx, GROUND + dy, bz + 3, POST.defaultBlockState());
        }
        BillboardBlock.place(level, new BlockPos(bx, GROUND + 3, bz), Direction.WEST, BILLBOARD, FLAGS);
        // the milk van's round on the road south
        park((int) Math.floor(vMid(0, 0, 40)) + 1, 40, Direction.Axis.Z, true);
    }

    // ------------------------------------------------------------------ houses

    /**
     * One little house: x0..x0+wx-1, z0..z0+wz-1, on the ground at y. Cream clapboard (now and then
     * white or butter yellow) with white corner boards, a trim band between the floors, a brick
     * foundation course, windows on both floors, a door on the {@code face} side (open, the door swung
     * in), a dark red or brown shingled gable roof, a chimney, and furniture inside.
     */
    private void house(int x0, int y, int z0, int wx, int wz, Direction face) {
        Block[] sidings = {SIDING_CREAM, SIDING_CREAM, SIDING_CREAM, SIDING_WHITE, SIDING_YELLOW};
        BlockState siding = sidings[r.nextInt(sidings.length)].defaultBlockState();
        int ri = r.nextInt(3) == 0 ? 0 : 1;                                     // brown, or (mostly) red
        int x1 = x0 + wx - 1, z1 = z0 + wz - 1, top = y + 7;
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++) {
                boolean edgeX = x == x0 || x == x1, edgeZ = z == z0 || z == z1;
                set(x, y - 1, z, edgeX || edgeZ ? BRICK.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState());
                for (int yy = y; yy <= top; yy++) {
                    BlockState s = Blocks.AIR.defaultBlockState();
                    if (edgeX || edgeZ) s = (edgeX && edgeZ) ? TRIM.defaultBlockState() : yy == y + 4 ? TRIM.defaultBlockState() : siding;
                    else if (yy == y + 4) s = Blocks.SPRUCE_PLANKS.defaultBlockState();
                    set(x, yy, z, s);
                }
            }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int len = d.getAxis() == Direction.Axis.Z ? wx : wz;
            for (int k = 2; k < len - 2; k += 2) {
                int x = d.getAxis() == Direction.Axis.Z ? x0 + k : (d == Direction.EAST ? x1 : x0);
                int z = d.getAxis() == Direction.Axis.X ? z0 + k : (d == Direction.SOUTH ? z1 : z0);
                if (d == face && Math.abs(k - len / 2) <= 1) continue;
                set(x, y + 1, z, WINDOW.defaultBlockState());
                set(x, y + 2, z, WINDOW.defaultBlockState());
                set(x, y + 5, z, WINDOW.defaultBlockState());
                set(x, y + 6, z, WINDOW.defaultBlockState());
            }
        }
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
        boolean ridgeX = wx >= wz;
        int span = ridgeX ? wz : wx;
        Block roof = ROOFS.get(ri), roofSlab = ROOF_SLABS.get(ri), roofStairs = ROOF_STAIRS.get(ri);
        for (int k = 0; k <= span / 2; k++) {
            int ry = top + 1 + k;
            for (int a = (ridgeX ? x0 : z0) - 1; a <= (ridgeX ? x1 : z1) + 1; a++) {
                int lo = (ridgeX ? z0 : x0) - 1 + k, hi = (ridgeX ? z1 : x1) + 1 - k;
                if (lo > hi) break;
                if (lo == hi) {
                    set(ridgeX ? new BlockPos(a, ry, lo) : new BlockPos(lo, ry, a), roofSlab.defaultBlockState());
                    continue;
                }
                BlockPos pl = ridgeX ? new BlockPos(a, ry, lo) : new BlockPos(lo, ry, a);
                BlockPos ph = ridgeX ? new BlockPos(a, ry, hi) : new BlockPos(hi, ry, a);
                set(pl, roofStairs.defaultBlockState().setValue(StairBlock.FACING, ridgeX ? Direction.SOUTH : Direction.EAST).setValue(StairBlock.HALF, Half.BOTTOM));
                set(ph, roofStairs.defaultBlockState().setValue(StairBlock.FACING, ridgeX ? Direction.NORTH : Direction.WEST).setValue(StairBlock.HALF, Half.BOTTOM));
                for (int m = lo + 1; m < hi; m++) {
                    boolean end = a == (ridgeX ? x0 : z0) || a == (ridgeX ? x1 : z1);
                    if (a < (ridgeX ? x0 : z0) || a > (ridgeX ? x1 : z1)) continue;
                    set(ridgeX ? new BlockPos(a, ry, m) : new BlockPos(m, ry, a), end ? siding : roof.defaultBlockState());
                }
            }
        }
        int cx = ridgeX ? x1 - 1 : x0 + 1, cz = ridgeX ? z0 + 1 : z1 - 1;
        for (int yy = top + 1; yy <= top + span / 2 + 3; yy++) set(cx, yy, cz, BRICK.defaultBlockState());
        interior(x0, y, z0, wx, wz, face);
        houseCount++;
    }

    /**
     * The rooms of a little house. Downstairs, a parlour at the front (a fireplace, an armchair, a
     * radio or piano, a rug, a picture and a clock, a lamp hanging from the ceiling) and the kitchen at
     * the back (range, sink, hutch, refrigerator, a dinette table), through a doorway in a plank
     * partition. A ladder up through a hatch to a bedroom at the front (bed, nightstand, chest of
     * drawers) and a bathroom at the back (clawfoot tub, pedestal sink, toilet).
     */
    private void interior(int x0, int y, int z0, int wx, int wz, Direction face) {
        int W = face.getAxis() == Direction.Axis.Z ? wx : wz, D = face.getAxis() == Direction.Axis.Z ? wz : wx;
        Direction right = face.getClockWise(), back = face.getOpposite(), left = right.getOpposite();
        BlockPos origin = switch (face) {
            case NORTH -> new BlockPos(x0, y, z0);
            case SOUTH -> new BlockPos(x0 + wx - 1, y, z0 + wz - 1);
            case WEST -> new BlockPos(x0, y, z0 + wz - 1);
            default -> new BlockPos(x0 + wx - 1, y, z0);
        };
        java.util.function.BiFunction<Integer, Integer, BlockPos> at = (u, v) -> origin.relative(right, u).relative(back, v);
        int pv = D / 2, mid = W / 2;
        BlockState planks = Blocks.SPRUCE_PLANKS.defaultBlockState();
        for (int u = 1; u <= W - 2; u++)
            for (int dy : new int[]{0, 1, 2, 3, 5, 6, 7}) {
                BlockPos q = at.apply(u, pv).above(dy);
                boolean door = u == mid && (dy == 0 || dy == 1 || dy == 5 || dy == 6);
                set(q, door ? Blocks.AIR.defaultBlockState() : planks);
            }
        BlockPos lad = at.apply(1, pv - 1);
        for (int dy = 0; dy <= 5; dy++)
            set(lad.above(dy), Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, right));
        place(at.apply(W - 2, 1), FIREPLACE, left);
        place(at.apply(W - 2, pv - 1), r.nextBoolean() ? PIANO : RADIO, left);
        place(at.apply(1, 1), r.nextBoolean() ? ARMCHAIR : STANDING_LAMP, right);
        if (W >= 8) place(at.apply(2, 1), ARMCHAIR, back);
        place(at.apply(mid, Math.max(1, pv - 1)), RUG, face);
        wall(at.apply(1, 1).above(2), left, PICTURE, right);
        wall(at.apply(mid, pv - 1).above(2), back, WALL_CLOCK, face);
        set(at.apply(mid, Math.max(1, pv / 2)).above(3), CEILING_LAMP.defaultBlockState().setValue(DecorBlock.FACING, face));
        int kv = D - 2;
        Block[] kit = {STOVE, SINK_COUNTER, CUPBOARD, ICEBOX};
        for (int k = 0; k < kit.length && 1 + k <= W - 2; k++) place(at.apply(1 + k, kv), kit[k], face);
        if (kv - 1 > pv) place(at.apply(W - 2, kv - 1), ROUND_TABLE, face);
        set(at.apply(mid, kv).above(3), CEILING_LAMP.defaultBlockState().setValue(DecorBlock.FACING, face));
        int y2 = 5;
        place(at.apply(W - 2, 1).above(y2), BED, face);
        place(at.apply(W - 3, pv - 1).above(y2), NIGHTSTAND, face);
        place(at.apply(2, 1).above(y2), DRESSER, back);
        place(at.apply(mid, 1).above(y2), RUG, face);
        wall(at.apply(2, 1).above(y2 + 1), face, PICTURE, back);
        place(at.apply(1, kv).above(y2), BATHTUB, right);
        place(at.apply(W - 2, kv).above(y2), TOILET, face);
        place(at.apply(W - 2, pv + 1).above(y2), PEDESTAL_SINK, left);
    }

    private void place(BlockPos p, Block b, Direction facing) {
        BlockState here = level.getBlockState(p);
        if (!here.isAir() && !here.is(RUG)) return;
        set(p, b.defaultBlockState().setValue(DecorBlock.FACING, facing));
    }

    private void wall(BlockPos p, Direction wallDir, Block b, Direction facing) {
        if (!level.getBlockState(p).isAir() || level.getBlockState(p.relative(wallDir)).isAir()) return;
        set(p, b.defaultBlockState().setValue(DecorBlock.FACING, facing));
    }

    // ------------------------------------------------------------------ the castle on its cone

    /**
     * A tall cone of mirror (it shows the sky), and on its flat top a white castle with red roofs. A
     * door at the foot of the cone, on the side toward the plaza, opens into the hollow inside, lit by
     * lanterns; a rope ladder goes up a shaft in the middle and comes out in the throne room.
     */
    private void castle(int cx, int base, int cz) {
        for (int k = 0; k <= CONE_H; k++) {
            int y = base + k;
            double rad = CONE_R - (CONE_R - CONE_TOP_R) * k / (double) CONE_H;
            int ir = (int) Math.ceil(rad);
            for (int dx = -ir; dx <= ir; dx++)
                for (int dz = -ir; dz <= ir; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (k == CONE_H && d <= rad) set(cx + dx, y, cz + dz, GRASS.defaultBlockState());
                    else if (d <= rad && d > rad - 1.8) set(cx + dx, y, cz + dz, MOUNTAIN.defaultBlockState());
                }
        }
        int top = base + CONE_H, y = top + 1;
        // the keep, towers and walls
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
        for (int a = -8; a <= 8; a++)
            for (int[] side : new int[][]{{a, -8}, {a, 8}, {-8, a}, {8, a}}) {
                for (int dy = 0; dy < 7; dy++) set(cx + side[0], y + dy, cz + side[1], CASTLE_WALL.defaultBlockState());
                if (Math.floorMod(a, 2) == 0) set(cx + side[0], y + 7, cz + side[1], CASTLE_WALL.defaultBlockState());
            }
        castleRooms(cx, y, cz);
        // the way up: a door in the cone's foot, on the south (the plaza's) side; a shaft with a rope ladder in the middle
        int sx = cx + 3, sz = cz + 3;
        for (int dz = CONE_R + 1; dz >= 3; dz--)
            for (int dy = 0; dy <= 2; dy++) {
                int z = cz + dz;
                if (level.getBlockState(new BlockPos(sx, GROUND + dy, z)).is(MOUNTAIN)) set(sx, GROUND + dy, z, Blocks.AIR.defaultBlockState());
            }
        for (int dx = -2; dx <= 2; dx++) set(sx + dx, GROUND + 3, cz + CONE_R - 1, TRIM.defaultBlockState());
        for (int z = cz + CONE_R + 1; z <= cz + CONE_R + 5; z++) set(sx, GROUND - 1, z, PATH.defaultBlockState());
        for (int yy = GROUND; yy <= y; yy++) {
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    if (yy <= GROUND + 2 && dz == 1 && dx == 0) continue;       // the way in at the bottom, from the south
                    if (yy >= y - 1) continue;                                   // up into the throne room
                    set(sx + dx, yy, sz + dz, CASTLE_WALL.defaultBlockState());
                }
            set(sx, yy, sz, ROPE_LADDER.defaultBlockState().setValue(DecorBlock.FACING, Direction.SOUTH));
        }
        set(sx, y + 1, sz, ROPE_LADDER.defaultBlockState().setValue(DecorBlock.FACING, Direction.SOUTH));
        for (int[] l : new int[][]{{0, 20}, {-12, 10}, {12, 10}, {0, -6}})
            set(cx + l[0], GROUND + 6, cz + l[1], LANTERN.defaultBlockState().setValue(DecorBlock.FACING, Direction.SOUTH));
        for (int[] l : new int[][]{{0, 20}, {-12, 10}, {12, 10}, {0, -6}})
            for (int yy = GROUND + 7; yy < GROUND + 10; yy++) set(cx + l[0], yy, cz + l[1], POST.defaultBlockState());
    }

    /**
     * Inside the castle, as bright as a funfair. The throne room: a floor checkered blue-and-white and
     * yellow-and-black, a red carpet from the door to a gold throne with a star set into the floor in
     * front of it, red-and-yellow striped pillars, suits of armour, candelabras, tapestries. A ladder up
     * to the great hall: a banquet table, the library along one wall, the armoury along the other.
     */
    private void castleRooms(int cx, int y, int cz) {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int dy = 0; dy <= 2; dy++) {
            set(cx, y + dy, cz + 8, air);
            set(cx, y + dy, cz + 5, air);
        }
        for (int dx = -4; dx <= 4; dx++)
            for (int dz = -4; dz <= 4; dz++) {
                set(cx + dx, y - 1, cz + dz, ((dx + dz) & 1) == 0 ? TILE_BLUE.defaultBlockState() : TILE_YELLOW.defaultBlockState());
                set(cx + dx, y + 7, cz + dz, Blocks.SPRUCE_PLANKS.defaultBlockState());
            }
        set(cx + 3, y - 1, cz + 3, air);                                        // the shaft's top
        for (int dz = -3; dz <= 4; dz++) set(cx, y, cz + dz, Blocks.CARPET.red().defaultBlockState());
        set(cx, y, cz - 2, STAR_RUG.defaultBlockState().setValue(DecorBlock.FACING, Direction.SOUTH));
        place(new BlockPos(cx, y, cz - 4), THRONE, Direction.SOUTH);
        for (int[] pl : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}})
            for (int dy = 0; dy <= 6; dy++) set(cx + pl[0], y + dy, cz + pl[1], CANDY_PILLAR.defaultBlockState());
        for (int dz = -2; dz <= 0; dz += 2) {
            place(new BlockPos(cx - 4, y, cz + dz), SUIT_OF_ARMOR, Direction.EAST);
            place(new BlockPos(cx + 4, y, cz + dz), SUIT_OF_ARMOR, Direction.WEST);
        }
        for (int dx : new int[]{-2, 2}) place(new BlockPos(cx + dx, y, cz - 4), CANDELABRA, Direction.SOUTH);
        for (int dz : new int[]{-3, 0, 3}) {
            wall(new BlockPos(cx - 4, y + 4, cz + dz), Direction.WEST, TAPESTRY, Direction.EAST);
            wall(new BlockPos(cx + 4, y + 4, cz + dz), Direction.EAST, TAPESTRY, Direction.WEST);
        }
        wall(new BlockPos(cx, y + 4, cz - 4), Direction.NORTH, TAPESTRY, Direction.SOUTH);
        for (int dy = 0; dy <= 8; dy++)
            set(cx - 4, y + dy, cz + 3, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.EAST));
        int y2 = y + 8;
        place(new BlockPos(cx, y2, cz), BANQUET_TABLE, Direction.NORTH);
        for (int dz : new int[]{-3, 3}) place(new BlockPos(cx, y2, cz + dz), CANDELABRA, Direction.NORTH);
        for (int dz = -4; dz <= 2; dz++) place(new BlockPos(cx - 4, y2, cz + dz), BOOKSHELF, Direction.EAST);
        place(new BlockPos(cx + 4, y2, cz - 4), WEAPON_RACK, Direction.WEST);
        place(new BlockPos(cx + 4, y2, cz - 3), WEAPON_RACK, Direction.WEST);
        place(new BlockPos(cx + 4, y2, cz - 1), COFFER, Direction.WEST);
        place(new BlockPos(cx + 4, y2, cz + 1), COFFER, Direction.WEST);
        place(new BlockPos(cx + 3, y2, cz - 4), SUIT_OF_ARMOR, Direction.SOUTH);
        place(new BlockPos(cx - 2, y2, cz - 4), COFFER, Direction.SOUTH);
        for (int dz : new int[]{-2, 2}) set(new BlockPos(cx + 2, y2 + 4, cz + dz), CEILING_LAMP.defaultBlockState().setValue(DecorBlock.FACING, Direction.NORTH));
        for (int dz : new int[]{-1, 2}) set(new BlockPos(cx, y + 6, cz + dz), CEILING_LAMP.defaultBlockState().setValue(DecorBlock.FACING, Direction.NORTH));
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
