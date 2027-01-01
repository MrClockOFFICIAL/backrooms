package net.lal.backrooms.level1;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import net.lal.backrooms.level94.DecorBlock;
import net.lal.backrooms.level94.VehicleBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Builds Level 1, a cell at a time: an endless multi-storey concrete parking garage, {@link #FLOORS}
 * floors deep, every floor the same and never quite the same.
 *
 * <p>The grid is the same everywhere (worked out from world coordinates, so cells join up without
 * seams): square pillars every 8 blocks along x, in rows every 20 along z; between the rows, a bay of
 * parking spaces either side of a 6-wide aisle, with fluorescent tubes over the aisles and the bays.
 * What varies goes by region (3 x 3 cells): the pillars (bare, or painted with a yellow kick band and
 * the floor's letter), the signs' script (EXIT, or one nobody can read), and what's slung under the
 * ceiling (ducts, red sprinkler pipes, cable trays). Each cell has a stairwell up and down through all
 * the floors; some have a ramp; some floors have walls across them, with doors that go nowhere, signs
 * that point at nothing, outlets that still work and padlocked maintenance lockers. Puddles lie where
 * the pipes leak. Here and there a dead car, no badges, no plates.
 */
public final class Level1Builder {
    public static final int CELL = 48, FLOORS = 4, BASE = 64, STOREY = 6;
    /** Rows of pillars every ROW along z; pillars every 8 along x. */
    public static final int ROW = 20;
    private static final int FLAGS = Block.UPDATE_CLIENTS;

    private final ServerLevel level;
    private final long seed;
    private final Deque<Runnable> work = new ArrayDeque<>();
    private boolean busy;
    private int ci, cj;
    /** What's been built, for tests and the curious. */
    public int fabledCells, neons, fabledRooms;
    public final List<BlockPos> neonSpots = new ArrayList<>(), fabledDoorSpots = new ArrayList<>();
    public int thermostats, fittings;
    public final List<BlockPos> thermostatSpots = new ArrayList<>(), switchSpots = new ArrayList<>(), alarmSpots = new ArrayList<>();
    public int gildCells, crates, rooms, panels, gothicCells, gothicColumns, arches, gothicWalls, ouroCells, scaffolds, contraptions, cinderWalls;
    public final List<BlockPos> scaffoldSpots = new ArrayList<>(), contraptionSpots = new ArrayList<>();
    public final List<BlockPos> crateSpots = new ArrayList<>(), roomSpots = new ArrayList<>();
    public int cellsBuilt, cars, stairwells, ramps, walls, lockers, stairDoors, puddles, outlets, signs;
    public final List<BlockPos> carSpots = new ArrayList<>(), stairDoorSpots = new ArrayList<>(), lockerSpots = new ArrayList<>(),
            rampSpots = new ArrayList<>(), stairwellSpots = new ArrayList<>(), outletSpots = new ArrayList<>();
    /** Per cell being built: rectangles (x0, z0, x1, z1, floor or -1 for all) to keep clear of cars, walls and clutter. */
    private final List<int[]> reserved = new ArrayList<>();

    public Level1Builder(ServerLevel level, long seed) {
        this.level = level;
        this.seed = seed;
        halls = new net.lal.backrooms.level1.halls.HallBuilder(this);
    }

    public ServerLevel level() {
        return level;
    }

    /** Feet height on floor f (0 at the bottom). */
    public static int floorY(int f) {
        return BASE + f * STOREY;
    }

    /** Which floor a height is on (clamped): below 0 are the four that only the new ground has. */
    public static int floorOf(double y) {
        return Math.max(net.lal.backrooms.level1.halls.Halls.LOW, Math.min(FLOORS - 1, (int) Math.floor((y - BASE) / STOREY)));
    }

    public static int cellOf(double v) {
        return Math.floorDiv((int) Math.floor(v), CELL);
    }

    // ------------------------------------------------------------------ randomness, fixed by place

    long hash(int a, int b, int salt) {
        long h = seed * 0x9E3779B97F4A7C15L + a * 0xC2B2AE3D27D4EB4FL + b * 0x165667B19E3779F9L + salt * 0x27D4EB2F165667C5L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 27;
        h *= 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }

    double unit(int a, int b, int salt) {
        return (hash(a, b, salt) >>> 11) * 0x1.0p-53;
    }

    /** The region (3 x 3 cells) a cell is in, and its style. */
    private int regionStyle(int i, int j, int salt, int n) {
        return (int) Math.floorMod(hash(Math.floorDiv(i, 3), Math.floorDiv(j, 3), salt), n);
    }

    /** 0 bare pillars, 1 painted and lettered. */
    public int pillarStyle(int x, int z) {
        return regionStyle(Math.floorDiv(x, CELL), Math.floorDiv(z, CELL), 11, 2);
    }

    /** Whether the signs here are in the script nobody can read. */
    public boolean glyphRegion(int x, int z) {
        return regionStyle(Math.floorDiv(x, CELL), Math.floorDiv(z, CELL), 12, 3) == 0;
    }

    /** What runs under the ceiling here: bit 1 ducts, bit 2 sprinkler pipes, bit 4 cable trays. */
    private int overhead(int x, int z) {
        return 1 + regionStyle(Math.floorDiv(x, CELL), Math.floorDiv(z, CELL), 13, 7);
    }

    /**
     * The Gild Sector: about one region in five (never the first one) is a warehouse instead of a garage.
     * Brighter and more colourful: a pale patched floor, slender columns, steel beams, hanging panel
     * lights everywhere, painted partition walls boxing off rooms, and crates, stacks of them.
     */
    public boolean gild(int x, int z) {
        int ri = Math.floorDiv(Math.floorDiv(x, CELL), 3), rj = Math.floorDiv(Math.floorDiv(z, CELL), 3);
        if (ri == 0 && rj == 0) return false;
        return Math.floorMod(hash(ri, rj, 14), net.lal.backrooms.level1.halls.HallsConfig.get().gildOneIn) == 0;
    }

    /**
     * The Gothic Sector: about one region in five (not the first, and not a Gild one) is vaulted: round
     * columns every 8 blocks each way, flaring at the top into broad concrete arches that meet under the
     * ceiling, a lamp in the crown of every bay.
     */
    public boolean gothic(int x, int z) {
        int ri = Math.floorDiv(Math.floorDiv(x, CELL), 3), rj = Math.floorDiv(Math.floorDiv(z, CELL), 3);
        if (ri == 0 && rj == 0 || gild(x, z)) return false;
        return Math.floorMod(hash(ri, rj, 15), net.lal.backrooms.level1.halls.HallsConfig.get().gothicOneIn) == 0;
    }

    /** Where the Gothic Sector's lamps hang: the crown of each bay. */
    public static boolean isGothicLampSpot(int x, int z) {
        return Math.floorMod(x, 8) == 4 && Math.floorMod(z, 8) == 4;
    }

    /** Any light the blackouts put out. */
    public static boolean isLightSpot(int x, int z) {
        return isTubeSpot(x, z) || isPanelSpot(x, z) || isGothicLampSpot(x, z) || Math.floorMod(z, ROW) == 11;
    }

    /**
     * The Ouroboros Sector: the smallest there is, a single cell (all its floors), rare, and forever under
     * construction. Never in the first region, nor in the Gild or Gothic Sectors.
     */
    public boolean ouroboros(int x, int z) {
        int i = Math.floorDiv(x, CELL), j = Math.floorDiv(z, CELL);
        if (Math.floorDiv(i, 3) == 0 && Math.floorDiv(j, 3) == 0) return false;
        if (gild(x, z) || gothic(x, z) || pipes(Math.floorDiv(i, 3), Math.floorDiv(j, 3))) return false;
        return unit(i, j, 16) < net.lal.backrooms.level1.halls.HallsConfig.get().ouroborosCells && !fabledCell(i, j);
    }

    /**
     * The Fabled Sector, the rarest of all: one cell in about seventy, walled off from the rest, where
     * Level 1 still looks the way it did three hundred years ago (dark wood, ochre walls, vermilion
     * posts, frosted glass), but strung now with neon tubes and coloured cables.
     */
    public boolean fabled(int x, int z) {
        int i = Math.floorDiv(x, CELL), j = Math.floorDiv(z, CELL);
        if (Math.floorDiv(i, 3) == 0 && Math.floorDiv(j, 3) == 0) return false;
        return fabledCell(i, j) && !gild(x, z) && !gothic(x, z) && !pipes(Math.floorDiv(i, 3), Math.floorDiv(j, 3));
    }

    /** The Garden: one cell in about fifty, never where something else is, nor on ground that was built before there was one. */
    public boolean garden(int x, int z) {
        int i = Math.floorDiv(x, CELL), j = Math.floorDiv(z, CELL);
        if (Math.floorDiv(i, 3) == 0 && Math.floorDiv(j, 3) == 0 || unit(i, j, 19) >= net.lal.backrooms.level1.halls.HallsConfig.get().gardenCells) return false;   // (.032 of what the other sectors leave: .02 of all)
        if (gild(x, z) || gothic(x, z) || fabledCell(i, j) || ouroboros(x, z) || pipes(Math.floorDiv(i, 3), Math.floorDiv(j, 3))) return false;
        Level1.Data d = Level1.Data.get(level);
        return !d.hasCell(i, j) || d.isHall(i, j);
    }

    private final java.util.Map<Long, Boolean> pipeRegions = new java.util.HashMap<>();

    /**
     * The Pipe Area: one region in twelve (never the first one, nor a Gild or Gothic one), where the pipes thicken and lead into Pipe Dreams. In a world
     * where some of the region was built before there was such a thing, it stays as it is.
     */
    public boolean pipes(int ri, int rj) {
        if (ri == 0 && rj == 0) return false;
        return pipeRegions.computeIfAbsent(((long) ri << 32) | (rj & 0xffffffffL), k -> {
            int one = net.lal.backrooms.pipes.PipeConfig.get().pipeArea, x = ri * 3 * CELL, z = rj * 3 * CELL;
            if (one == 0 || gild(x, z) || gothic(x, z)) return false;
            Level1.Data d = Level1.Data.get(level);
            if (d.hasPipes(ri, rj)) return true;
            if (unit(ri, rj, 18) >= 1 / (one * .516) || net.lal.backrooms.pipes.PipeArea.spot(level.getSeed(), ri, rj) == null) return false;       // (.516: what the Gild and Gothic ones leave, and those with no fitting bend)
            for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) if (d.hasCell(ri * 3 + i, rj * 3 + j)) return false;
            return true;
        });
    }

    /** How near the middle of a Pipe Area a place is, 0 (not in one, or at its edge) to 1. */
    private double pipey(int x, int z) {
        int R = CELL * 3, ri = Math.floorDiv(x, R), rj = Math.floorDiv(z, R);
        if (!pipes(ri, rj)) return 0;
        return Math.clamp(1 - Math.max(Math.abs(x - ri * R - R / 2), Math.abs(z - rj * R - R / 2)) / (R / 2.), 0, 1);
    }

    /** The piece of tunnel in this cell (the middle one of a Pipe Area), or null. */
    private net.lal.backrooms.pipes.PipeArea.Spot tunnel(int i, int j) {
        int ri = Math.floorDiv(i, 3), rj = Math.floorDiv(j, 3);
        return i - ri * 3 == 1 && j - rj * 3 == 1 && pipes(ri, rj) ? net.lal.backrooms.pipes.PipeArea.spot(level.getSeed(), ri, rj) : null;
    }

    private boolean fabledCell(int i, int j) {
        return unit(i, j, 17) < net.lal.backrooms.level1.halls.HallsConfig.get().fabledCells;
    }

    /** Where the Gild Sector's panel lights hang. */
    public static boolean isPanelSpot(int x, int z) {
        int mz = Math.floorMod(z, ROW);
        return Math.floorMod(x, 5) == 2 && (mz == 4 || mz == 8 || mz == 13 || mz == 17);
    }

    public static boolean isPillar(int x, int z) {
        return Math.floorMod(x, 8) < 2 && Math.floorMod(z, ROW) < 2;
    }

    /** Where the fluorescent tubes hang (the floor's tube row, if the stairwell or a ramp hasn't taken it). */
    public static boolean isTubeSpot(int x, int z) {
        int mx = Math.floorMod(x, 8), mz = Math.floorMod(z, ROW);
        return mx >= 3 && mx <= 5 && (mz == 4 || mz == 10 || mz == 16);
    }

    /** Tubes that are dead for good (about one in twelve). */
    public boolean deadTube(int x, int y, int z) {
        return unit(Math.floorDiv(x, 8), z * 7 + y, 21) < 0.08;
    }

    // ------------------------------------------------------------------ a cell at a time

    public boolean busy() {
        return busy;
    }

    public int[] current() {
        return busy ? new int[]{ci, cj} : null;
    }

    public void startCell(int i, int j) {
        work.clear();
        reserved.clear();
        ci = i;
        cj = j;
        busy = true;
        if (legacy) { garage(i, j); return; }
        if (pipes(Math.floorDiv(i, 3), Math.floorDiv(j, 3))) Level1.Data.get(level).addPipes(Math.floorDiv(i, 3), Math.floorDiv(j, 3));
        halls.jobs(i, j, work::add);
        work.add(() -> tunnelIn(i, j));
        for (int f = net.lal.backrooms.level1.halls.Halls.LOW; f < FLOORS; f++) {
            final int ff = f;
            work.add(() -> camp(i, j, ff));
        }
    }

    /** Test hook: builds the garage as it was before the Halls (Beta 1.2 and earlier), to have an old world to try things on. */
    public static boolean legacy;

    private void garage(int i, int j) {
        int x0 = i * CELL, z0 = j * CELL;
        work.add(() -> plan(i, j));
        for (int f = 0; f <= FLOORS; f++) {
            final int ff = f;
            work.add(() -> slab(x0, z0, ff));
        }
        for (int f = 0; f < FLOORS; f++) {
            final int ff = f;
            work.add(() -> floor(i, j, ff));
        }
        work.add(() -> carve(i, j));
        for (int f = 0; f < FLOORS; f++) {
            final int ff = f;
            work.add(() -> clutter(i, j, ff));
        }
        for (int f = 0; f < FLOORS; f++) {
            final int ff = f;
            work.add(() -> decor(i, j, ff));
        }
        for (int f = 0; f < FLOORS; f++) {
            final int ff = f;
            work.add(() -> camp(i, j, ff));
        }
    }

    public final net.lal.backrooms.level1.halls.HallBuilder halls;

    public long seed() { return seed; }

    /** Whether a cell can be begun: its region has been worked out. */
    public boolean ready(int i, int j) { return halls.ready(i, j) != null; }

    /** The mouth of Pipe Dreams, if it's in this cell, and the pipes that gather towards it over the garage. */
    private void tunnelIn(int i, int j) {
        for (int f = 0; f < FLOORS; f++) for (int x = i * CELL; x < (i + 1) * CELL; x++) for (int z = j * CELL; z < (j + 1) * CELL; z++) {
            double thick = pipey(x, z);
            if (thick <= 0 || net.lal.backrooms.level1.halls.Halls.isWall(get(x, floorY(f) + 4, z))) continue;
            int mz = Math.floorMod(z, ROW), top = floorY(f) + 4;
            if (get(x, top, z).isAir() && unit(Math.floorDiv(x, 24), z * 5 + f, 19) < thick * .75) set(x, top, z, net.lal.backrooms.pipes.Dress.runOver(z, Math.floorMod(x, 4) == 2));
            if (thick > .35 && mz != 4 && mz != 10 && mz != 16 && get(x, top - 1, z).isAir() && unit(Math.floorDiv(x, 48), z * 5 + f, 20) < (thick - .35) * .6) set(x, top - 1, z, net.lal.backrooms.pipes.Dress.runOver(z + 3, Math.floorMod(x, 4) == 2));
        }
        var t = tunnel(i, j);
        if (t != null) net.lal.backrooms.pipes.PipeArea.tunnel(t, this::set, (x, z) -> net.lal.backrooms.level1.halls.Halls.isWall(get(x, floorY(t.floor()), z)) ? 1 : 0);
    }

    /** A dead car, if there's still room. */
    public void car(BlockPos at, Direction facing, int kind) {
        VehicleBlock v = (VehicleBlock) Level1Blocks.CARS.get(kind);
        VehicleBlock.place(level, at, facing, v, FLAGS);
        carSpots.add(at);
        cars++;
    }

    /** What a region has in this cell, added to what's known to be built. */
    public void marks(net.lal.backrooms.level1.halls.Region g, int i, int j) {
        g.marks.forEach((what, l) -> {
            for (BlockPos p : l) {
                if (cellOf(p.getX()) != i || cellOf(p.getZ()) != j) continue;
                switch (what) {
                    case "stairs" -> { stairwellSpots.add(p); stairwells++; }
                    case "door" -> { stairDoorSpots.add(p); stairDoors++; }
                    case "ramp" -> { rampSpots.add(p); ramps++; }
                    case "locker" -> { lockerSpots.add(p); lockers++; }
                    case "outlet" -> { outletSpots.add(p); outlets++; }
                    case "sign" -> signs++;
                    case "scaffold" -> { scaffoldSpots.add(p); scaffolds++; }
                    case "machine" -> { contraptionSpots.add(p); contraptions++; }
                    case "room" -> { roomSpots.add(p); fabledRooms++; }
                    case "neon" -> { neonSpots.add(p); neons++; }
                    case "fabled_door" -> fabledDoorSpots.add(p);
                    case "ouroboros" -> ouroCells++;
                    case "fabled" -> fabledCells++;
                    default -> {}
                }
            }
        });
        for (int f = net.lal.backrooms.level1.halls.Halls.LOW; f < FLOORS; f++) for (int x = i * CELL; x < (i + 1) * CELL; x++) for (int z = j * CELL; z < (j + 1) * CELL; z++) {
            BlockState w = g.get(x, floorY(f), z);
            if (w.is(net.lal.backrooms.level1.halls.HallBlocks.WATER)) puddles++;
            else if (net.lal.backrooms.level1.halls.Halls.isWall(w)) walls++;
            for (int up = 0; up < 4; up++) {
                Block b = g.get(x, floorY(f) + up, z).getBlock();
                if (!Level1Decor.FITTINGS.contains(b)) continue;
                BlockPos at = new BlockPos(x, floorY(f) + up, z);
                if (b == Level1Decor.THERMOSTAT) { thermostats++; thermostatSpots.add(at); } else fittings++;
                if (b == Level1Decor.LIGHT_SWITCH) switchSpots.add(at);
                if (b == Level1Decor.FIRE_ALARM) alarmSpots.add(at);
            }
        }
    }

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

    public void buildCell(int i, int j) {
        startCell(i, j);
        run(Long.MAX_VALUE / 4);
    }

    /**
     * For worlds built before the stair fix (Beta 1.0.01): opens the headroom over each of this cell's stairwell landings, where you used to hit
     * your head stepping onto the flight up (new cells are built with it). True if it could (the stairwell's chunks were loaded).
     */
    public boolean headroom(int i, int j) {
        int[] sw = stairwell(i, j);
        if (!level.isLoaded(new BlockPos(sw[0] + 4, floorY(0), sw[1] + 3)) || !level.isLoaded(new BlockPos(sw[0] + 6, floorY(0), sw[1] + 3))) return false;
        for (int f = 0; f < FLOORS - 1; f++)
            for (int x = sw[0] + 4; x <= sw[0] + 6; x++)
                if (!get(x, floorY(f) + 5, sw[1] + 3).isAir()) set(x, floorY(f) + 5, sw[1] + 3, Blocks.AIR.defaultBlockState());
        return true;
    }

    private void set(int x, int y, int z, BlockState s) {
        level.setBlock(new BlockPos(x, y, z), s, FLAGS);
    }

    private BlockState get(int x, int y, int z) {
        return level.getBlockState(new BlockPos(x, y, z));
    }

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

    // ------------------------------------------------------------------ the plan: the stairwell, a ramp

    /** The stairwell's corner in a cell: its west wall's x, and its first step's z. */
    public int[] stairwell(int i, int j) {
        int k = tunnel(i, j) != null ? 0 : (int) Math.floorMod(hash(i, j, 1), 5);   // which gap between pillar columns
        int x = i * CELL + 8 * k + 1;
        int z = j * CELL + 6 + (int) Math.floorMod(hash(i, j, 2), CELL - 18);
        return new int[]{x, z};
    }

    /** A ramp, in about a third of cells: its west end's x, its aisle's north edge z, and the floor it climbs from. Null for none. */
    public int[] ramp(int i, int j) {
        if (unit(i, j, 3) > 0.35 || tunnel(i, j) != null) return null;
        int z = j * CELL;
        int aisle = z + Math.floorMod(9 - z, ROW);                            // the first aisle (ROW 9..12) in the cell
        if (aisle + 4 > (j + 1) * CELL) aisle -= ROW;
        if (aisle < j * CELL) return null;
        int[] sw = stairwell(i, j);
        int x = i * CELL + 2 + (int) Math.floorMod(hash(i, j, 4), CELL - 16);
        if (x <= sw[0] + 8 && x + 12 >= sw[0] - 1 && aisle <= sw[1] + 8 && aisle + 4 >= sw[1] - 2) return null;   // the stairwell's in the way
        return new int[]{x, aisle, (int) Math.floorMod(hash(i, j, 5), FLOORS - 1)};
    }

    /** Whether the cell has a stairwell door back up to Level 0 (always at the start, else about one cell in four). */
    public boolean hasStairDoor(int i, int j) {
        return (i == 0 && j == 0) || unit(i, j, 6) < 0.25;
    }

    private void plan(int i, int j) {
        if (pipes(Math.floorDiv(i, 3), Math.floorDiv(j, 3))) Level1.Data.get(level).addPipes(Math.floorDiv(i, 3), Math.floorDiv(j, 3));
        var t = tunnel(i, j);
        if (t != null) reserved.add(new int[]{t.mouth() - 10 + t.dx(), t.z0() - 2 + t.dz(), t.x1() + 2 + t.dx(), t.z1() + 2 + t.dz(), t.floor()});
        int[] sw = stairwell(i, j);
        reserved.add(new int[]{sw[0] - 2, sw[1] - 3, sw[0] + 9, sw[1] + 9, -1});
        int[] r = ramp(i, j);
        if (r != null) {
            reserved.add(new int[]{r[0] - 2, r[1] - 1, r[0] + 13, r[1] + 4, r[2]});
            reserved.add(new int[]{r[0] - 2, r[1] - 1, r[0] + 13, r[1] + 4, r[2] + 1});
        }
    }

    private boolean isReserved(int x, int z, int f) {
        for (int[] r : reserved)
            if ((r[4] < 0 || r[4] == f) && x >= r[0] && x <= r[2] && z >= r[1] && z <= r[3]) return true;
        return false;
    }

    // ------------------------------------------------------------------ the slabs between floors

    /** Slab n is under floor n (slab FLOORS is the roof); the bottom one's two thick. */
    private void slab(int x0, int z0, int n) {
        int y = floorY(n) - 1;
        BlockState c = Level1Blocks.CONCRETE.defaultBlockState(), ceil = Level1Blocks.CEILING.defaultBlockState();
        for (int x = x0; x < x0 + CELL; x++)
            for (int z = z0; z < z0 + CELL; z++) {
                set(x, y, z, n == 0 ? c : n == FLOORS ? ceil : c);
                if (n == 0) set(x, y - 1, z, c);
                if (n == FLOORS) set(x, y + 1, z, c);
            }
    }

    // ------------------------------------------------------------------ one floor: pillars, lines, lights, what's overhead

    private void floor(int i, int j, int f) {
        int x0 = i * CELL, z0 = j * CELL, y = floorY(f), top = y + 4;
        if (gild(x0, z0)) {
            gildFloor(x0, z0, f);
            return;
        }
        if (gothic(x0, z0)) {
            gothicFloor(x0, z0, f);
            return;
        }
        if (ouroboros(x0, z0)) {
            ouroFloor(x0, z0, f);
            return;
        }
        if (fabled(x0, z0)) {
            fabledFloor(x0, z0, f);
            return;
        }
        int style = pillarStyle(x0, z0), over = overhead(x0, z0) | (pipes(Math.floorDiv(i, 3), Math.floorDiv(j, 3)) ? 7 : 0);
        BlockState line = Level1Blocks.FLOOR_LINE.defaultBlockState();
        for (int x = x0; x < x0 + CELL; x++)
            for (int z = z0; z < z0 + CELL; z++) {
                int mx = Math.floorMod(x, 8), mz = Math.floorMod(z, ROW);
                double thick = pipey(x, z);
                if (isPillar(x, z)) {
                    for (int dy = 0; dy <= 4; dy++) {
                        Block b = Level1Blocks.PILLAR;
                        if (style == 1 && dy == 0) b = Level1Blocks.PILLAR_PAINTED;
                        if (style == 1 && dy == 2) b = Level1Blocks.PILLAR_LETTERS.get(f);
                        set(x, y + dy, z, b.defaultBlockState());
                    }
                    continue;
                }
                // the parking lines: across the bays (between the spaces), and a dashed line down the aisle
                boolean bay = (mz >= 2 && mz <= 7) || mz >= 14;
                if (bay && (mx == 4 || mx == 7)) set(x, y - 1, z, line.setValue(Level1Blocks.AxisCube.AXIS, Direction.Axis.Z));
                else if (mz == 10 && Math.floorMod(x, 6) < 3) set(x, y - 1, z, line.setValue(Level1Blocks.AxisCube.AXIS, Direction.Axis.X));
                // under the ceiling
                if (isTubeSpot(x, z))
                    set(x, top, z, Level1Blocks.TUBE.defaultBlockState().setValue(Level1Blocks.Tube.AXIS, Direction.Axis.X)
                            .setValue(Level1Blocks.Tube.LIT, !deadTube(x, top, z)));
                else if ((over & 1) != 0 && (mz == 7 || mz == 13) && mz == (Math.floorMod(j + f, 2) == 0 ? 7 : 13))
                    set(x, top, z, Level1Blocks.DUCT.defaultBlockState().setValue(Level1Blocks.Overhead.AXIS, Direction.Axis.X));
                else if ((over & 2) != 0 && mz == 12)
                    set(x, top, z, Level1Blocks.SPRINKLER_PIPE.defaultBlockState().setValue(Level1Blocks.Overhead.AXIS, Direction.Axis.X));
                else if ((over & 4) != 0 && mx == 6 && mz > 1)
                    set(x, top, z, Level1Blocks.CABLE_TRAY.defaultBlockState().setValue(Level1Blocks.Overhead.AXIS, Direction.Axis.Z));
                else if (thick > 0 && unit(Math.floorDiv(x, 24), z * 5 + f, 19) < thick * .75) set(x, top, z, net.lal.backrooms.pipes.Dress.runOver(z, Math.floorMod(x, 4) == 2));
                if (thick > .35 && mz != 4 && mz != 10 && mz != 16 && unit(Math.floorDiv(x, 48), z * 5 + f, 20) < (thick - .35) * .6) set(x, top - 1, z, net.lal.backrooms.pipes.Dress.runOver(z + 3, Math.floorMod(x, 4) == 0));
            }
    }

    // ------------------------------------------------------------------ the stairwell and the ramp

    private void carve(int i, int j) {
        int[] sw = stairwell(i, j);
        stairwell(sw[0], sw[1], hasStairDoor(i, j));
        int[] r = ramp(i, j);
        if (r != null) ramp(r[0], r[1], r[2]);
        var t = tunnel(i, j);
        if (t != null) net.lal.backrooms.pipes.PipeArea.tunnel(t, this::set, (x, z) -> x < sw[0] + 9 && z >= sw[1] - 1 && z <= sw[1] + 8 ? 1 : 0);
    }

    private BlockState wall(int x, int y, int z) {
        double u = unit(x * 31 + y, z, 31);
        return (u < 0.12 ? Level1Blocks.WALL_CRACKED : u < 0.2 ? Level1Blocks.WALL_CRACK2 : Level1Blocks.WALL).defaultBlockState();
    }

    private BlockState stair(Direction up) {
        return Level1Blocks.CONCRETE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, up);
    }

    /**
     * A switchback stairwell through every floor. {@code wx} is its west wall; inside it, the flight up
     * is 2 wide (wx+1..wx+2) climbing south from z0, then a landing (z0+3..z0+5), then the flight back
     * north (wx+4..wx+6) up into the floor above, with a wall (wx+3) between the flights. Its north side
     * is open, on every floor. On its back, the steel door up to Level 0 (if it has one).
     */
    private void stairwell(int wx, int z0, boolean door) {
        stairwells++;
        stairwellSpots.add(new BlockPos(wx, floorY(0), z0));
        BlockState air = Blocks.AIR.defaultBlockState(), conc = Level1Blocks.CONCRETE.defaultBlockState();
        for (int f = 0; f < FLOORS; f++) {
            int y = floorY(f);
            for (int x = wx; x <= wx + 7; x++)                                   // clear it out (not the pillars by its door)
                for (int z = z0 - 1; z <= z0 + 6; z++)
                    if (z >= z0 || !isPillar(x, z) && !get(x, y, z).is(Level1Blocks.GOTHIC_COLUMN))
                        for (int dy = 0; dy <= 4; dy++) set(x, y + dy, z, air);
            for (int dy = 0; dy <= 4; dy++) {                                    // the walls
                for (int z = z0; z <= z0 + 6; z++) {
                    set(wx, y + dy, z, wall(wx, y + dy, z));
                    set(wx + 7, y + dy, z, wall(wx + 7, y + dy, z));
                }
                for (int x = wx; x <= wx + 7; x++) set(x, y + dy, z0 + 6, wall(x, y + dy, z0 + 6));
                for (int z = z0; z <= z0 + 2; z++) set(wx + 3, y + dy, z, wall(wx + 3, y + dy, z));
            }
            set(wx + 2, y + 4, z0 - 1, Level1Blocks.TUBE.defaultBlockState().setValue(Level1Blocks.Tube.AXIS, Direction.Axis.X));
            if (f == FLOORS - 1) continue;                                       // the top floor: only the way down
            for (int k = 0; k < 3; k++)                                          // the flight up, south
                for (int x = wx + 1; x <= wx + 2; x++) {
                    set(x, y + k, z0 + k, stair(Direction.SOUTH));
                    for (int d = 0; d < k; d++) set(x, y + d, z0 + k, conc);
                }
            for (int x = wx + 1; x <= wx + 6; x++)                               // the landing
                for (int z = z0 + 3; z <= z0 + 5; z++)
                    for (int dy = 0; dy <= 2; dy++) set(x, y + dy, z, conc);
            for (int x = wx + 4; x <= wx + 6; x++) {                             // the flight up, north, into the floor above
                set(x, y + 3, z0 + 2, stair(Direction.NORTH));
                set(x, y + 4, z0 + 1, stair(Direction.NORTH));
                set(x, y + 5, z0, stair(Direction.NORTH));
                set(x, y + 5, z0 + 1, air);
                set(x, y + 5, z0 + 2, air);
                set(x, y + 5, z0 + 3, air);                                       // headroom stepping off the landing (the landing above roofs it)
            }
            set(wx + 1, y + 4, z0, Level1Blocks.TUBE.defaultBlockState().setValue(Level1Blocks.Tube.AXIS, Direction.Axis.Z));
        }
        if (door) {                                                              // the door back up, on the back wall's outside, on every floor
            for (int f = 0; f < FLOORS; f++) {
                int y = floorY(f);
                BlockPos d = new BlockPos(wx + 3, y, z0 + 7);
                set(d.getX(), y, d.getZ(), Level1Blocks.STAIR_DOOR.defaultBlockState().setValue(DecorBlock.FACING, Direction.SOUTH));
                set(d.getX(), y + 1, d.getZ(), air);
                set(wx + 5, y + 3, z0 + 7, (glyphRegion(wx, z0) ? Level1Blocks.GLYPH_LEFT : Level1Blocks.EXIT_LEFT).defaultBlockState()
                        .setValue(DecorBlock.FACING, Direction.SOUTH));
                stairDoorSpots.add(d);
                stairDoors++;
            }
        }
        for (int f = 0; f < FLOORS; f++) {                                       // a locker or an outlet on the side walls, now and then
            int y = floorY(f);
            if (unit(wx, z0 + f, 7) < 0.4 && get(wx - 1, y, z0 + 3).isAir() && !isPillar(wx - 1, z0 + 3)) {
                set(wx - 1, y, z0 + 3, Level1Blocks.LOCKER.defaultBlockState().setValue(DecorBlock.FACING, Direction.WEST));
                lockerSpots.add(new BlockPos(wx - 1, y, z0 + 3));
                lockers++;
            }
            if (unit(wx, z0 + f, 8) < 0.5 && get(wx + 8, y, z0 + 4).isAir() && !isPillar(wx + 8, z0 + 4)) {
                set(wx + 8, y, z0 + 4, Level1Blocks.OUTLET.defaultBlockState().setValue(DecorBlock.FACING, Direction.EAST));
                outletSpots.add(new BlockPos(wx + 8, y, z0 + 4));
                outlets++;
            }
        }
    }

    /**
     * A ramp up from floor f to the one above, climbing east along an aisle: 4 wide, 12 long, a half
     * block a step (slabs and blocks), solid underneath; the floor above opened over it, with a curb round
     * the opening.
     */
    private void ramp(int x0, int z0, int f) {
        ramps++;
        int y = floorY(f), yu = floorY(f + 1);
        rampSpots.add(new BlockPos(x0, y, z0));
        BlockState conc = Level1Blocks.CONCRETE.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        BlockState slab = Level1Blocks.CONCRETE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        for (int k = 0; k < 12; k++)
            for (int z = z0; z < z0 + 4; z++) {
                int x = x0 + k, h = k / 2;                                         // rises half a block a step
                for (int dy = 0; dy < 5; dy++) set(x, y + dy, z, air);
                for (int d = 0; d < h; d++) set(x, y + d, z, conc);
                set(x, y + h, z, k % 2 == 0 ? slab : conc);
                if (k >= 2 && k <= 9) set(x, yu - 1, z, air);                     // the floor above, opened over it
            }
        for (int k = 1; k <= 10; k++) {                                            // a curb round the opening, up there
            set(x0 + k, yu, z0 - 1, conc);
            set(x0 + k, yu, z0 + 4, conc);
        }
        for (int z = z0; z < z0 + 4; z++) set(x0 + 1, yu, z, conc);
        for (int k = 6; k < 10; k++) {                                             // and a low rail along the ramp's high sides
            int h = k / 2;
            for (int z : new int[]{z0 - 1, z0 + 4})
                if (get(x0 + k, y + h + 1, z).isAir()) set(x0 + k, y + h + 1, z, slab);
        }
    }

    // ------------------------------------------------------------------ walls, doors, signs, outlets, lockers, puddles, cars

    private void clutter(int i, int j, int f) {
        int x0 = i * CELL, z0 = j * CELL, y = floorY(f);
        if (gild(x0, z0)) {
            gildClutter(i, j, f);
            return;
        }
        if (ouroboros(x0, z0)) {
            ouroClutter(i, j, f);
            return;
        }
        if (fabled(x0, z0)) {
            fabledClutter(i, j, f);
            return;
        }
        // a wall across the floor on the cell's west edge (a pillar column), now and then, with gaps to get through
        if (unit(i * 4 + f, j, 9) < 0.3) {
            walls++;
            int x = x0;
            for (int z = z0; z < z0 + CELL; z++) {
                int mz = Math.floorMod(z, ROW);
                if (isReserved(x, z, f) || (mz >= 8 && mz <= 13 && unit(x, z / ROW + f, 10) < 0.7)) continue;
                for (int dy = 0; dy <= 4; dy++) set(x, y + dy, z, isPillar(x, z) ? get(x, y + dy, z) : wall(x, y + dy, z));
            }
            for (int z = z0 + 1; z < z0 + CELL - 1; z++) {                    // what's on it, on its east face
                int mz = Math.floorMod(z, ROW);
                if (!isWall(x, y, z) || isPillar(x, z) || isReserved(x + 1, z, f) || !get(x + 1, y, z).isAir()) continue;
                double u = unit(x + f * 97, z, 14);
                Direction face = Direction.EAST;
                if (u < 0.05) {
                    set(x + 1, y, z, Level1Blocks.DOOR.defaultBlockState().setValue(DecorBlock.FACING, face));
                } else if (u < 0.09 && mz >= 2 && mz <= 7) {
                    set(x + 1, y, z, Level1Blocks.LOCKER.defaultBlockState().setValue(DecorBlock.FACING, face));
                    lockerSpots.add(new BlockPos(x + 1, y, z));
                    lockers++;
                } else if (u < 0.16) {
                    set(x + 1, y, z, Level1Blocks.OUTLET.defaultBlockState().setValue(DecorBlock.FACING, face));
                    outletSpots.add(new BlockPos(x + 1, y, z));
                    outlets++;
                }
                if (unit(x + f * 31, z, 15) < 0.08) sign(x + 1, y + 3, z, face);
            }
        }
        // walls between the pillars, closing the garage off into compartments (not in the vaulted Gothic Sector)
        if (!gothic(x0, z0)) compartments(i, j, f);
        // signs on the pillars, facing the aisles: arrows to exits that aren't there
        if (!gothic(x0, z0)) for (int x = x0; x < x0 + CELL; x += 8)
            for (int z = z0; z < z0 + CELL; z++) {
                int mz = Math.floorMod(z, ROW);
                if (mz != 1 || !isPillar(x, z) || isReserved(x, z + 1, f)) continue;
                double u = unit(x, z + f * 1000, 16);
                if (u < 0.22 && get(x, y + 3, z + 1).isAir()) sign(x + (u < 0.11 ? 0 : 1), y + 3, z + 1, Direction.SOUTH);
                else if (u < 0.45 && get(x + 1, y, z + 1).isAir()) {
                    set(x + 1, y, z + 1, Level1Blocks.OUTLET.defaultBlockState().setValue(DecorBlock.FACING, Direction.SOUTH));
                    outletSpots.add(new BlockPos(x + 1, y, z + 1));
                    outlets++;
                }
            }
        // puddles: under the leaking pipes, and wherever the floor dips
        for (int x = x0; x < x0 + CELL; x++)
            for (int z = z0; z < z0 + CELL; z++) {
                if (isReserved(x, z, f) || isPillar(x, z) || !get(x, y, z).isAir() || get(x, y - 1, z).isAir()) continue;
                double blob = blob(x, z, f);
                if (blob > 0.8) {
                    set(x, y, z, Level1Blocks.PUDDLE.defaultBlockState());
                    puddles++;
                }
            }
        // the cars: in the bays, now and then; one in a while left skewed across the aisle, as if it crashed and was left
        for (int x = x0; x < x0 + CELL; x++)
            for (int z = z0; z < z0 + CELL; z++) {
                int mx = Math.floorMod(x, 8), mz = Math.floorMod(z, ROW);
                if (mx != 2 && mx != 5) continue;
                if (mz == 3 && unit(x, z * 4 + f, 17) < 0.02) car(x, y, z, Direction.NORTH, f);
                else if (mz == 18 && unit(x, z * 4 + f, 18) < 0.02) car(x + 1, y, z, Direction.SOUTH, f);
                else if (mz == 9 && mx == 2 && unit(x, z * 4 + f, 19) < 0.006) car(x, y, z, unit(x, z, 20) < 0.5 ? Direction.EAST : Direction.WEST, f);
            }
    }

    /**
     * Concrete walls from pillar to pillar: along the pillar columns (across the bays and the aisle, so a
     * stretch of garage is shut off from the next) and along the pillar rows (between the bays). Some
     * have a doorway, three wide, somewhere along them; some don't. It breaks the garage up into
     * compartments, so it's never all one open floor.
     */
    private void compartments(int i, int j, int f) {
        int x0 = i * CELL, z0 = j * CELL, y = floorY(f);
        for (int x = x0; x < x0 + CELL; x += 8)                                     // along z, on the pillar columns, row to row
            for (int r = Math.floorDiv(z0, ROW) * ROW; r < z0 + CELL; r += ROW) {
                if (unit(x * 3 + f, r, 120) > 0.34) continue;
                boolean gap = unit(x, r + f * 7, 121) < 0.75;
                int g = r + 4 + (int) Math.floorMod(hash(x, r, 122 + f), ROW - 9);
                for (int z = Math.max(z0, r + 2); z < Math.min(z0 + CELL, r + ROW); z++) {
                    if (gap && z >= g && z < g + 3 || isReserved(x, z, f)) continue;
                    for (int dy = 0; dy <= 4; dy++)
                        if (get(x, y + dy, z).isAir() || get(x, y + dy, z).getBlock() instanceof Level1Blocks.Overhead) set(x, y + dy, z, wall(x, y + dy, z));
                }
                walls++;
            }
        for (int r = Math.floorDiv(z0, ROW) * ROW; r < z0 + CELL; r += ROW)          // along x, on the pillar rows, pillar to pillar
            for (int x = x0; x < x0 + CELL; x += 8) {
                if (r < z0 || unit(x + f * 5, r * 3, 123) > 0.3) continue;
                boolean gap = unit(x * 7, r + f, 124) < 0.4;
                for (int k = 2; k < 8; k++) {
                    int xx = x + k;
                    if (gap && (k == 4 || k == 5) || isReserved(xx, r, f)) continue;
                    for (int dy = 0; dy <= 4; dy++)
                        if (get(xx, y + dy, r).isAir() || get(xx, y + dy, r).getBlock() instanceof Level1Blocks.Overhead) set(xx, y + dy, r, wall(xx, y + dy, r));
                }
                walls++;
            }
    }

    private boolean isWall(int x, int y, int z) {
        BlockState s = get(x, y, z);
        return s.is(Level1Blocks.WALL) || s.is(Level1Blocks.WALL_CRACKED) || s.is(Level1Blocks.WALL_CRACK2);
    }

    private void sign(int x, int y, int z, Direction face) {
        boolean g = glyphRegion(x, z), left = unit(x, z * 3 + y, 22) < 0.5;
        Block b = g ? (left ? Level1Blocks.GLYPH_LEFT : Level1Blocks.GLYPH_RIGHT) : (left ? Level1Blocks.EXIT_LEFT : Level1Blocks.EXIT_RIGHT);
        set(x, y, z, b.defaultBlockState().setValue(DecorBlock.FACING, face));
        signs++;
    }

    /** Smooth-ish noise, 0..1, for where the puddles lie: bigger under the sprinkler pipes' row. */
    private double blob(int x, int z, int f) {
        double v = 0;
        int gx = Math.floorDiv(x, 5), gz = Math.floorDiv(z, 5);
        double fx = Math.floorMod(x, 5) / 5.0, fz = Math.floorMod(z, 5) / 5.0;
        double a = unit(gx, gz * 7 + f, 23), b = unit(gx + 1, gz * 7 + f, 23), c = unit(gx, (gz + 1) * 7 + f, 23), d = unit(gx + 1, (gz + 1) * 7 + f, 23);
        v = (a * (1 - fx) + b * fx) * (1 - fz) + (c * (1 - fx) + d * fx) * fz;
        int mz = Math.floorMod(z, ROW);
        if ((overhead(x, z) & 2) != 0 && mz >= 11 && mz <= 13) v += 0.12;
        return v + unit(x, z + f * 977, 24) * 0.08;
    }

    private void car(int x, int y, int z, Direction facing, int f) {
        Block b = Level1Blocks.CARS.get((int) Math.floorMod(hash(x, z, 25 + f), 4));
        VehicleBlock v = (VehicleBlock) b;
        Direction right = facing.getClockWise(), back = facing.getOpposite();
        for (int jj = 0; jj < v.length; jj++)
            for (int ii = 0; ii < v.width; ii++) {
                BlockPos q = new BlockPos(x, y, z).relative(right, ii).relative(back, jj);
                if (isReserved(q.getX(), q.getZ(), f) || isPillar(q.getX(), q.getZ())) return;
                BlockState s = get(q.getX(), y, q.getZ());
                if (!s.isAir() && !s.is(Level1Blocks.PUDDLE)) return;
                if (!get(q.getX(), y + 1, q.getZ()).isAir()) return;
            }
        VehicleBlock.place(level, new BlockPos(x, y, z), facing, v, FLAGS);
        carSpots.add(new BlockPos(x, y, z));
        cars++;
    }

    // ------------------------------------------------------------------ the Gild Sector

    private void gildFloor(int x0, int z0, int f) {
        if (f == 0) gildCells++;
        int y = floorY(f), top = y + 4;
        BlockState floor = Level1Blocks.GILD_FLOOR.defaultBlockState(), patch = Level1Blocks.GILD_FLOOR_PATCH.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        BlockState beamX = Level1Blocks.BEAM.defaultBlockState().setValue(Level1Blocks.Overhead.AXIS, Direction.Axis.X);
        BlockState beamZ = Level1Blocks.BEAM.defaultBlockState().setValue(Level1Blocks.Overhead.AXIS, Direction.Axis.Z);
        for (int x = x0; x < x0 + CELL; x++)
            for (int z = z0; z < z0 + CELL; z++) {
                int mx = Math.floorMod(x, 8), mz = Math.floorMod(z, ROW);
                // the floor: pale, in patches where it's been resurfaced
                set(x, y - 1, z, unit(Math.floorDiv(x, 7), Math.floorDiv(z, 5) * 5 + f, 41) < 0.3 ? patch : floor);
                if (mx == 0 && mz == 0) {                                          // a slender column
                    for (int dy = 0; dy <= 4; dy++) set(x, y + dy, z, Level1Blocks.COLUMN.defaultBlockState());
                    continue;
                }
                if (isPanelSpot(x, z)) {
                    set(x, top, z, Level1Blocks.PANEL_LIGHT.defaultBlockState().setValue(Level1Blocks.Tube.AXIS, Direction.Axis.X)
                            .setValue(Level1Blocks.Tube.LIT, !deadTube(x, top, z)));
                    panels++;
                } else if (mz == 0) set(x, top, z, beamX);                       // the beams over the columns, and across
                else if (mx == 0) set(x, top, z, beamZ);
                else if (mz == 10 && Math.floorMod(x, 24) < 18)
                    set(x, top, z, Level1Blocks.DUCT.defaultBlockState().setValue(Level1Blocks.Overhead.AXIS, Direction.Axis.X));
                else if (get(x, top, z).getBlock() != Blocks.AIR) set(x, top, z, air);
            }
    }

    private BlockState crateState(int x, int y, int z) {
        double u = unit(x * 13 + y, z, 43);
        int k = u < 0.5 ? 0 : 1 + (int) ((u - 0.5) * 8);
        return Level1Blocks.CRATES.get(Math.min(k, 4)).defaultBlockState();
    }

    private boolean solidFloor(int x, int y, int z) {
        BlockState b = get(x, y - 1, z);
        return b.is(Level1Blocks.GILD_FLOOR) || b.is(Level1Blocks.GILD_FLOOR_PATCH) || b.getBlock() instanceof Level1Blocks.Crate;
    }

    private void gildClutter(int i, int j, int f) {
        int x0 = i * CELL, z0 = j * CELL, y = floorY(f);
        // rooms boxed off by painted partitions, with doorways
        int n = 2 + (int) Math.floorMod(hash(i * 5 + f, j, 44), 3);
        for (int r = 0; r < n; r++) {
            long h = hash(i * 7 + f, j * 11 + r, 45);
            int rw = 8 + (int) Math.floorMod(h, 9), rd = 6 + (int) Math.floorMod(h >> 8, 8);
            int rx = x0 + 2 + (int) Math.floorMod(h >> 16, CELL - rw - 4), rz = z0 + 2 + (int) Math.floorMod(h >> 24, CELL - rd - 4);
            boolean clear = true;
            for (int x = rx - 1; x <= rx + rw && clear; x++)
                for (int z = rz - 1; z <= rz + rd && clear; z++)
                    if (isReserved(x, z, f) || !get(x, y, z).isAir() && !get(x, y, z).is(Level1Blocks.COLUMN)) clear = false;
            if (!clear) continue;
            rooms++;
            roomSpots.add(new BlockPos(rx, y, rz));
            int colour = (int) Math.floorMod(h >> 32, 8);
            BlockState paint = Level1Blocks.PARTITIONS.get(colour < 4 ? 0 : colour - 3).defaultBlockState();
            int doors = (int) Math.floorMod(h >> 40, 16) | 1;                     // which sides have a doorway (at least the north)
            for (int x = rx; x < rx + rw; x++)
                for (int z = rz; z < rz + rd; z++) {
                    boolean edge = x == rx || x == rx + rw - 1 || z == rz || z == rz + rd - 1;
                    if (!edge || get(x, y, z).is(Level1Blocks.COLUMN)) continue;
                    int side = z == rz ? 0 : z == rz + rd - 1 ? 1 : x == rx ? 2 : 3;
                    int along = side < 2 ? x - rx : z - rz, len = side < 2 ? rw : rd;
                    boolean doorway = (doors >> side & 1) != 0 && along >= len / 2 - 1 && along <= len / 2;
                    for (int dy = 0; dy <= 3; dy++) if (!doorway || dy == 3) set(x, y + dy, z, paint);
                }
            // an outlet on its south side, outside, and now and then a sign by the doorway
            int ox = rx + 2, oz = rz + rd;
            if (get(ox, y, oz).isAir() && !isReserved(ox, oz, f)) {
                set(ox, y, oz, Level1Blocks.OUTLET.defaultBlockState().setValue(DecorBlock.FACING, Direction.SOUTH));
                outletSpots.add(new BlockPos(ox, y, oz));
                outlets++;
            }
            if (unit(rx, rz + f, 46) < 0.5 && get(rx + rw / 2 + 1, y + 2, rz - 1).isAir()) sign(rx + rw / 2 + 1, y + 2, rz - 1, Direction.NORTH);
        }
        // crates: stacks of them, in clusters, in the rooms and out
        int clusters = 5 + (int) Math.floorMod(hash(i * 3 + f, j, 47), 5);
        for (int c = 0; c < clusters; c++) {
            long h = hash(i * 13 + f, j * 17 + c, 48);
            int cx = x0 + 3 + (int) Math.floorMod(h, CELL - 6), cz = z0 + 3 + (int) Math.floorMod(h >> 12, CELL - 6);
            int count = 2 + (int) Math.floorMod(h >> 24, 7);
            for (int k = 0; k < count; k++) {
                int x = cx + (int) Math.floorMod(h >> (30 + k * 3), 3) - 1, z = cz + (int) Math.floorMod(h >> (31 + k * 2), 3) - 1;
                if (isReserved(x, z, f) || isPanelColumn(x, z)) continue;
                for (int dy = 0; dy <= 2; dy++) {
                    if (!get(x, y + dy, z).isAir()) continue;
                    if (!solidFloor(x, y + dy, z)) break;
                    set(x, y + dy, z, crateState(x, y + dy, z));
                    crateSpots.add(new BlockPos(x, y + dy, z));
                    crates++;
                    break;
                }
            }
        }
        // a few puddles, even here
        for (int x = x0; x < x0 + CELL; x++)
            for (int z = z0; z < z0 + CELL; z++)
                if (!isReserved(x, z, f) && get(x, y, z).isAir() && solidFloor(x, y, z) && !(get(x, y - 1, z).getBlock() instanceof Level1Blocks.Crate)
                        && blob(x, z, f) > 0.9) {
                    set(x, y, z, Level1Blocks.PUDDLE.defaultBlockState());
                    puddles++;
                }
    }

    private static boolean isPanelColumn(int x, int z) {
        return Math.floorMod(x, 8) == 0 && Math.floorMod(z, ROW) == 0;
    }

    // ------------------------------------------------------------------ the Gothic Sector

    private void gothicFloor(int x0, int z0, int f) {
        if (f == 0) gothicCells++;
        int y = floorY(f), top = y + 4;
        BlockState line = Level1Blocks.FLOOR_LINE.defaultBlockState();
        for (int x = x0; x < x0 + CELL; x++)
            for (int z = z0; z < z0 + CELL; z++) {
                int mx = Math.floorMod(x, 8), mz = Math.floorMod(z, 8);
                if (mx == 0 && mz == 0) {                                          // a round column, flaring out at the top
                    for (int dy = 0; dy <= 4; dy++)
                        set(x, y + dy, z, Level1Blocks.GOTHIC_COLUMN.defaultBlockState().setValue(Level1Blocks.GothicColumn.PART, dy));
                    gothicColumns++;
                    continue;
                }
                // parking lines, between the columns
                if (mz != 0 && (mx == 4) && Math.floorMod(z, 16) < 12) set(x, y - 1, z, line.setValue(Level1Blocks.AxisCube.AXIS, Direction.Axis.Z));
                // the arches, along x on the column rows and along z on the column lines
                if (mz == 0 || mx == 0) {
                    Direction.Axis ax = mz == 0 ? Direction.Axis.X : Direction.Axis.Z;
                    int seg = mz == 0 ? mx : mz;
                    BlockState rib = Level1Blocks.GOTHIC_RIB.defaultBlockState().setValue(Level1Blocks.GothicRib.AXIS, ax).setValue(Level1Blocks.GothicRib.SEG, seg);
                    if (seg <= 2 || seg >= 6) set(x, y + 3, z, rib.setValue(Level1Blocks.GothicRib.UPPER, false));
                    set(x, top, z, rib.setValue(Level1Blocks.GothicRib.UPPER, true));
                    if (seg == 1) arches++;
                    // about half the arches are walled up: the arch taken out, and one clean wall from floor to ceiling; most keep a doorway
                    int si = Math.floorDiv(x, 8), sj = Math.floorDiv(z, 8);
                    if (!isReserved(x, z, f) && unit(si * 2 + (mz == 0 ? 0 : 1), sj + f * 977, 141) < 0.5) {
                        boolean door = unit(si * 2 + (mz == 0 ? 0 : 1), sj + f * 977, 142) < 0.7;
                        for (int dy = 0; dy <= 4; dy++) {
                            if (door && seg >= 3 && seg <= 5 && dy < 3) {
                                set(x, y + dy, z, Blocks.AIR.defaultBlockState());
                                continue;
                            }
                            set(x, y + dy, z, wall(x, y + dy, z));
                        }
                        if (seg == 1) gothicWalls++;
                    }
                    continue;
                }
                if (isGothicLampSpot(x, z))
                    set(x, top, z, Level1Blocks.TUBE.defaultBlockState().setValue(Level1Blocks.Tube.AXIS, Direction.Axis.X)
                            .setValue(Level1Blocks.Tube.LIT, !deadTube(x, top, z)));
            }
    }

    // ------------------------------------------------------------------ the Ouroboros Sector

    private void ouroFloor(int x0, int z0, int f) {
        if (f == 0) ouroCells++;
        int y = floorY(f), top = y + 4;
        BlockState ins = Level1Blocks.INSULATION.defaultBlockState();
        for (int x = x0; x < x0 + CELL; x++)
            for (int z = z0; z < z0 + CELL; z++) {
                int mx = Math.floorMod(x, 8), mz = Math.floorMod(z, ROW);
                set(x, y + 5, z, Level1Blocks.CEILING_DARK.defaultBlockState());     // the bare, dark underside of the floor above
                if (isPillar(x, z)) {                                              // patched pillars, wrapped in insulation up top
                    BlockState patch = (unit(x, z * 5 + f, 60) < 0.5 ? Level1Blocks.PATCHED_WALL : Level1Blocks.PATCHED_WALL_2).defaultBlockState();
                    for (int dy = 0; dy <= 4; dy++) set(x, y + dy, z, dy >= 3 ? ins : patch);
                    continue;
                }
                boolean pad = (mx == 7 || mx == 2) && (mz <= 1 || mz == ROW - 1 || mz == 2) || (mx <= 1 && (mz == ROW - 1 || mz == 2));
                if (pad) {                                                         // the fluffy pad round each pillar's top
                    set(x, y + 3, z, ins);
                    set(x, top, z, ins);
                    continue;
                }
                if (mz == 11)
                    set(x, top, z, Level1Blocks.STRING_LIGHT.defaultBlockState().setValue(Level1Blocks.Tube.AXIS, Direction.Axis.X)
                            .setValue(Level1Blocks.Tube.LIT, unit(x, z + f * 31, 62) > 0.12));
                else if (mz == 7 || mz == 16)
                    set(x, top, z, Level1Blocks.INSULATED_DUCT.defaultBlockState().setValue(Level1Blocks.Overhead.AXIS, Direction.Axis.X));
                else if (mx == 4)
                    set(x, top, z, Level1Blocks.SPRINKLER_PIPE.defaultBlockState().setValue(Level1Blocks.Overhead.AXIS, Direction.Axis.Z));
                if (unit(x, z * 3 + f, 61) < 0.06) set(x, y, z, Level1Blocks.DEBRIS.defaultBlockState());
            }
    }

    private boolean ouroFree(int x, int y, int z, int f) {
        BlockState s = get(x, y, z);
        return !isReserved(x, z, f) && (s.isAir() || s.is(Level1Blocks.DEBRIS)) && !isPillar(x, z);
    }

    private void ouroClutter(int i, int j, int f) {
        int x0 = i * CELL, z0 = j * CELL, y = floorY(f);
        // cinder-block walls, never finished: stepping down at the open end
        int n = 4 + (int) Math.floorMod(hash(i + f, j, 63), 3);
        for (int w = 0; w < n; w++) {
            long h = hash(i * 3 + f, j * 7 + w, 64);
            boolean alongX = (h & 1) == 0;
            int len = 5 + (int) Math.floorMod(h >> 4, 9), sx = x0 + 3 + (int) Math.floorMod(h >> 12, CELL - 18), sz = z0 + 3 + (int) Math.floorMod(h >> 20, CELL - 18);
            boolean patched = Math.floorMod(h >> 28, 3) == 0;
            int built = 0;
            for (int k = 0; k < len; k++) {
                int x = alongX ? sx + k : sx, z = alongX ? sz : sz + k;
                if (!ouroFree(x, y, z, f)) continue;
                int height = patched ? 4 : Math.max(1, Math.min(4, 1 + (len - k) * 4 / len + (int) Math.floorMod(h >> (k + 30), 2)));
                for (int dy = 0; dy < height; dy++)
                    set(x, y + dy, z, (patched ? (unit(x, z + dy, 65) < 0.5 ? Level1Blocks.PATCHED_WALL : Level1Blocks.PATCHED_WALL_2) : Level1Blocks.CINDER_BLOCK).defaultBlockState());
                built++;
            }
            if (built > 0) cinderWalls++;
            if (patched && built >= 5) {                                             // a door in it, going nowhere
                int k = len / 2, x = alongX ? sx + k : sx, z = alongX ? sz : sz + k;
                Direction face = alongX ? Direction.SOUTH : Direction.EAST;
                BlockPos d = new BlockPos(x, y, z).relative(face);
                if (ouroFree(d.getX(), y, d.getZ(), f)) set(d.getX(), y, d.getZ(), Level1Blocks.DOOR.defaultBlockState().setValue(DecorBlock.FACING, face));
            }
        }
        // scaffolding towers, three high
        for (int t = 0; t < 3; t++) {
            long h = hash(i * 5 + f, j * 3 + t, 66);
            int sx = x0 + 4 + (int) Math.floorMod(h, CELL - 10), sz = z0 + 4 + (int) Math.floorMod(h >> 10, CELL - 10);
            int w = (h >> 20 & 1) == 0 ? 2 : 3, d = w == 2 ? 2 : 1;
            boolean ok = true;
            for (int x = sx; x < sx + w && ok; x++)
                for (int z = sz; z < sz + d && ok; z++)
                    for (int dy = 0; dy <= 4; dy++) if (dy < 3 ? !ouroFree(x, y + dy, z, f) : false) ok = false;
            if (!ok) continue;
            for (int x = sx; x < sx + w; x++)
                for (int z = sz; z < sz + d; z++) {
                    for (int dy = 0; dy < 3; dy++) set(x, y + dy, z, Level1Blocks.SCAFFOLD.defaultBlockState());
                    for (int dy = 3; dy <= 4; dy++) if (!get(x, y + dy, z).isAir() && !(get(x, y + dy, z).getBlock() instanceof Level1Blocks.Tube)) set(x, y + dy, z, Blocks.AIR.defaultBlockState());
                }
            scaffoldSpots.add(new BlockPos(sx, y + 3, sz));
            scaffolds++;
        }
        // the machines: a cutting saw and a welding rig
        for (int t = 0; t < 2; t++) {
            long h = hash(i * 9 + f, j * 5 + t, 67);
            for (int tries = 0; tries < 20; tries++) {
                int x = x0 + 3 + (int) Math.floorMod(h + tries * 7919L, CELL - 6), z = z0 + 3 + (int) Math.floorMod((h >> 16) + tries * 104729L, CELL - 6);
                if (!ouroFree(x, y, z, f) || !ouroFree(x + 1, y, z, f) || !ouroFree(x - 1, y, z, f) || !ouroFree(x, y, z + 1, f) || !ouroFree(x, y, z - 1, f)) continue;
                Direction face = Direction.Plane.HORIZONTAL.stream().toList().get((int) Math.floorMod(h >> 30, 4));
                set(x, y, z, (t == 0 ? Level1Blocks.CUTTER : Level1Blocks.WELDER).defaultBlockState().setValue(DecorBlock.FACING, face));
                contraptionSpots.add(new BlockPos(x, y, z));
                contraptions++;
                break;
            }
        }
        // grilles leaning on the pillars, work lights on tripods
        for (int x = x0; x < x0 + CELL; x += 8)
            for (int z = z0; z < z0 + CELL; z++) {
                if (Math.floorMod(z, ROW) != 0 || !isPillar(x, z)) continue;
                double u = unit(x, z + f * 17, 68);
                if (u < 0.25 && ouroFree(x - 1, y, z, f)) set(x - 1, y, z, Level1Blocks.GRILLE.defaultBlockState().setValue(DecorBlock.FACING, Direction.WEST));
                else if (u < 0.4 && ouroFree(x + 3, y, z + 3, f)) set(x + 3, y, z + 3, Level1Blocks.WORK_LIGHT.defaultBlockState()
                        .setValue(DecorBlock.FACING, Direction.Plane.HORIZONTAL.stream().toList().get((int) (u * 40) % 4)));
            }
    }

    // ------------------------------------------------------------------ the Fabled Sector

    private void fabledFloor(int x0, int z0, int f) {
        if (f == 0) fabledCells++;
        int y = floorY(f), top = y + 4;
        for (int x = x0; x < x0 + CELL; x++)
            for (int z = z0; z < z0 + CELL; z++) {
                int mx = Math.floorMod(x, 8), mz = Math.floorMod(z, ROW);
                set(x, y - 1, z, Level1Blocks.FABLED_FLOOR.defaultBlockState());
                set(x, y + 5, z, Level1Blocks.FABLED_CEILING.defaultBlockState());
                boolean edge = x == x0 || z == z0 || x == x0 + CELL - 1 || z == z0 + CELL - 1;
                if (edge) {                                                        // walled off from the rest of the level, but for a few doorways
                    int along = (x == x0 || x == x0 + CELL - 1) ? z - z0 : x - x0;
                    boolean doorway = along == 12 || along == 13 || along == 34 || along == 35;
                    for (int dy = 0; dy <= 4; dy++)
                        set(x, y + dy, z, doorway && dy < 3 ? Blocks.AIR.defaultBlockState() : (dy <= 1 ? Level1Blocks.BEADBOARD : Level1Blocks.OCHRE_WALL).defaultBlockState());
                    continue;
                }
                if (isPillar(x, z)) {
                    for (int dy = 0; dy <= 4; dy++) set(x, y + dy, z, Level1Blocks.FABLED_POST.defaultBlockState());
                    continue;
                }
                if (isTubeSpot(x, z))
                    set(x, top, z, Level1Blocks.TUBE.defaultBlockState().setValue(Level1Blocks.Tube.AXIS, Direction.Axis.X).setValue(Level1Blocks.Tube.LIT, !deadTube(x, top, z)));
                else if (mx == 6)
                    set(x, top, z, Level1Blocks.CABLES.defaultBlockState().setValue(Level1Blocks.Overhead.AXIS, Direction.Axis.Z));
                else if (Math.floorMod(z, 3) == 0)
                    set(x, top, z, Level1Blocks.JOIST.defaultBlockState().setValue(Level1Blocks.Overhead.AXIS, Direction.Axis.X));
                else if (mz == 10 && Math.floorMod(x, 4) == 1)
                    set(x, top, z, Level1Blocks.CABLES.defaultBlockState().setValue(Level1Blocks.Overhead.AXIS, Direction.Axis.X));
            }
    }

    private void fabledClutter(int i, int j, int f) {
        int x0 = i * CELL, z0 = j * CELL, y = floorY(f);
        // rooms: beadboard below, frosted windows above in dark frames; or plain ochre plaster
        int n = 6 + (int) Math.floorMod(hash(i * 5 + f, j, 70), 3);
        for (int r = 0; r < n; r++) {
            long h = hash(i * 7 + f, j * 13 + r, 71);
            int rw = 7 + (int) Math.floorMod(h, 10), rd = 6 + (int) Math.floorMod(h >> 8, 8);
            int rx = x0 + 2 + (int) Math.floorMod(h >> 16, CELL - rw - 4), rz = z0 + 2 + (int) Math.floorMod(h >> 24, CELL - rd - 4);
            boolean clear = true;
            for (int x = rx - 1; x <= rx + rw && clear; x++)
                for (int z = rz - 1; z <= rz + rd && clear; z++)
                    if (isReserved(x, z, f) || !get(x, y, z).isAir() && !get(x, y, z).is(Level1Blocks.FABLED_POST)) clear = false;
            if (!clear) continue;
            fabledRooms++;
            boolean glazed = Math.floorMod(h >> 32, 3) != 0;
            int doorSide = (int) Math.floorMod(h >> 36, 4);
            for (int x = rx; x < rx + rw; x++)
                for (int z = rz; z < rz + rd; z++) {
                    boolean edge = x == rx || x == rx + rw - 1 || z == rz || z == rz + rd - 1;
                    if (!edge || get(x, y, z).is(Level1Blocks.FABLED_POST)) continue;
                    int side = z == rz ? 0 : z == rz + rd - 1 ? 1 : x == rx ? 2 : 3;
                    int along = side < 2 ? x - rx : z - rz, len = side < 2 ? rw : rd;
                    boolean corner = (x == rx || x == rx + rw - 1) && (z == rz || z == rz + rd - 1);
                    boolean door = side == doorSide && along == len / 2 && !corner;
                    for (int dy = 0; dy <= 4; dy++) {
                        BlockState b = dy <= 1 ? Level1Blocks.BEADBOARD.defaultBlockState()
                                : corner || dy == 4 ? Level1Blocks.FABLED_POST.defaultBlockState()
                                : glazed ? Level1Blocks.FABLED_WINDOW.defaultBlockState() : Level1Blocks.OCHRE_WALL.defaultBlockState();
                        if (door && dy <= 1) b = Blocks.AIR.defaultBlockState();
                        set(x, y + dy, z, b);
                    }
                    if (door) {
                        Direction out = side == 0 ? Direction.NORTH : side == 1 ? Direction.SOUTH : side == 2 ? Direction.WEST : Direction.EAST;
                        set(x, y, z, Level1Blocks.FABLED_DOOR.defaultBlockState().setValue(DecorBlock.FACING, out));
                        fabledDoorSpots.add(new BlockPos(x, y, z));
                    }
                }
            // neon run along the room's outside, up high: the modern day, overwhelming the old
            int side = (doorSide + 1) % 4;
            Block neon = Level1Blocks.NEONS.get((int) Math.floorMod(h >> 40, 4));
            Direction out = side == 0 ? Direction.NORTH : side == 1 ? Direction.SOUTH : side == 2 ? Direction.WEST : Direction.EAST;
            int len = side < 2 ? rw : rd;
            for (int k = 1; k < len - 1; k++) {
                int x = side < 2 ? rx + k : (side == 2 ? rx : rx + rw - 1), z = side < 2 ? (side == 0 ? rz : rz + rd - 1) : rz + k;
                BlockPos q = new BlockPos(x, y + 3, z).relative(out);
                if (!get(q.getX(), q.getY(), q.getZ()).isAir() || isReserved(q.getX(), q.getZ(), f)) continue;
                set(q.getX(), q.getY(), q.getZ(), neon.defaultBlockState().setValue(DecorBlock.FACING, out));
                neonSpots.add(q);
                neons++;
            }
        }
        // neon on the posts, and old cardboard boxes left about
        for (int x = x0; x < x0 + CELL; x += 8)
            for (int z = z0; z < z0 + CELL; z++) {
                if (Math.floorMod(z, ROW) != 1 || !isPillar(x, z)) continue;
                double u = unit(x, z + f * 23, 72);
                if (u < 0.5 && get(x, y + 3, z + 1).isAir() && get(x + 1, y + 3, z + 1).isAir() && !isReserved(x, z + 1, f)) {
                    Block neon = Level1Blocks.NEONS.get((int) (u * 8) % 4);
                    for (int k = 0; k < 2; k++) {
                        set(x + k, y + 3, z + 1, neon.defaultBlockState().setValue(DecorBlock.FACING, Direction.SOUTH));
                        neonSpots.add(new BlockPos(x + k, y + 3, z + 1));
                        neons++;
                    }
                }
            }
        for (int c = 0; c < 4; c++) {
            long h = hash(i * 11 + f, j * 3 + c, 73);
            int cx = x0 + 3 + (int) Math.floorMod(h, CELL - 6), cz = z0 + 3 + (int) Math.floorMod(h >> 12, CELL - 6);
            for (int k = 0; k < 3; k++) {
                int x = cx + k % 2, z = cz + k / 2;
                if (get(x, y, z).isAir() && !isReserved(x, z, f) && !isPillar(x, z))
                    set(x, y, z, Level1Blocks.CARDBOARD.defaultBlockState().setValue(DecorBlock.FACING, Direction.Plane.HORIZONTAL.stream().toList().get((int) Math.floorMod(h >> (20 + k), 4))));
            }
        }
    }

    // ------------------------------------------------------------------ the wall fittings, everywhere

    private boolean wallish(BlockState s) {
        Block b = s.getBlock();
        return b == Level1Blocks.WALL || b == Level1Blocks.WALL_CRACKED || b == Level1Blocks.WALL_CRACK2 || b == Level1Blocks.PILLAR || b == Level1Blocks.PILLAR_PAINTED
                || Level1Blocks.PILLAR_LETTERS.contains(b) || Level1Blocks.PARTITIONS.contains(b) || b == Level1Blocks.COLUMN || b == Level1Blocks.PATCHED_WALL
                || b == Level1Blocks.PATCHED_WALL_2 || b == Level1Blocks.CINDER_BLOCK || b == Level1Blocks.OCHRE_WALL || b == Level1Blocks.BEADBOARD
                || b == Level1Blocks.FABLED_POST || b == Level1Blocks.INSULATION;
    }

    /** Thermostats, switches, alarms, buttons, intercoms, keypads, clocks, vents and the rest, on the walls and pillars, here and there. */
    /** One cell-floor in this many has a camp on it. */
    public static int CAMP_RARITY = 90;

    /** Building stuff lying about, now and then; and very rarely, somebody's camp. */
    private void camp(int i, int j, int f) {
        int x0 = i * CELL, z0 = j * CELL, y = floorY(f);
        net.minecraft.util.RandomSource rs = net.minecraft.util.RandomSource.create(hash(i * 5 + f, j, 91));
        if (unit(i * 5 + f, j, 92) < 0.3)
            for (int t = 0, n = 1 + rs.nextInt(2); t < 40 && n > 0; t++) {
                BlockPos p = new BlockPos(x0 + 2 + rs.nextInt(CELL - 4), y, z0 + 2 + rs.nextInt(CELL - 4));
                if (!isReserved(p.getX(), p.getZ(), f) && net.lal.backrooms.camp.Camps.pile(level, p, rs, FLAGS)) n--;
            }
        if (Math.floorMod(hash(i * 5 + f, j, 93), CAMP_RARITY) != 0) return;
        for (int t = 0; t < 300; t++) {
            BlockPos p = new BlockPos(x0 + 4 + rs.nextInt(CELL - 8), y, z0 + 4 + rs.nextInt(CELL - 8));
            boolean free = true;                                                  // never on the way to the stairs or a ramp
            for (int dx = -9; dx <= 9 && free; dx += 3) for (int dz = -9; dz <= 9 && free; dz += 3) free = !isReserved(p.getX() + dx, p.getZ() + dz, f);
            if (free && net.lal.backrooms.camp.Camps.clearable(level, p) && net.lal.backrooms.camp.Camps.tryBuild(level, p, rs, FLAGS, t >= 200) != null) {
                camps.add(p);
                return;
            }
        }

    }

    /** Test hook: the camps built. */
    public final java.util.List<BlockPos> camps = new java.util.ArrayList<>();

    private void decor(int i, int j, int f) {
        int x0 = i * CELL, z0 = j * CELL, y = floorY(f);
        for (int x = x0; x < x0 + CELL; x++)
            for (int z = z0; z < z0 + CELL; z++) {
                if (Math.floorMod(x * 3 + z * 7, 5) != 0) continue;                // spaced out
                if (!get(x, y, z).isAir() && !get(x, y, z).is(Level1Blocks.DEBRIS) || get(x, y - 1, z).isAir()) continue;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    if (!wallish(get(x + d.getStepX(), y + 1, z + d.getStepZ()))) continue;
                    double u = unit(x * 5 + d.ordinal(), z * 3 + f, 80);
                    if (u > 0.16) continue;
                    Direction face = d.getOpposite();
                    double k = unit(x, z * 11 + f + d.ordinal(), 81);
                    Block b;
                    int dy;
                    if (k < 0.24) { b = Level1Decor.THERMOSTAT; dy = 1; }
                    else if (k < 0.40) { b = Level1Decor.LIGHT_SWITCH; dy = 1; }
                    else if (k < 0.49) { b = Level1Decor.FIRE_ALARM; dy = 1; }
                    else if (k < 0.55) { b = Level1Decor.PUSH_BUTTON; dy = 1; }
                    else if (k < 0.61) { b = Level1Decor.INTERCOM; dy = 1; }
                    else if (k < 0.66) { b = Level1Decor.KEYPAD; dy = 1; }
                    else if (k < 0.71) { b = Level1Decor.BREAKER_BOX; dy = 1; }
                    else if (k < 0.75) { b = Level1Decor.METER; dy = 1; }
                    else if (k < 0.79) { b = Level1Decor.CALL_BOX; dy = 1; }
                    else if (k < 0.84) { b = Level1Decor.CLOCK; dy = 2; }
                    else if (k < 0.89) { b = Level1Decor.WALL_VENT; dy = 3; }
                    else if (k < 0.93) { b = Level1Decor.EMERGENCY_LIGHT; dy = 3; }
                    else if (k < 0.97) { b = Level1Decor.EXTINGUISHER; dy = 0; }
                    else { b = Level1Decor.VALVE; dy = 0; }
                    if (!wallish(get(x + d.getStepX(), y + dy, z + d.getStepZ())) || !get(x, y + dy, z).isAir()) continue;
                    BlockState st = b.defaultBlockState().setValue(DecorBlock.FACING, face);
                    BlockPos at = new BlockPos(x, y + dy, z);
                    if (b == Level1Decor.THERMOSTAT) {
                        st = st.setValue(Level1Decor.Thermostat.FAHRENHEIT, Level1Decor.Thermostat.fahrenheitAt(at));
                        thermostats++;
                        thermostatSpots.add(at);
                    } else fittings++;
                    if (b == Level1Decor.LIGHT_SWITCH) switchSpots.add(at);
                    if (b == Level1Decor.FIRE_ALARM) alarmSpots.add(at);
                    set(x, y + dy, z, st);
                    break;
                }
            }
    }
}
