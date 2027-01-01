package net.lal.backrooms;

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
import net.lal.backrooms.level0.L0Config;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;

/**
 * Builds 201x201 sections of Level 0.
 *
 * <p>Sections sit on a fixed world grid {@link #TILE} blocks apart, so neighbouring
 * sections share a boundary wall. A new section next to existing ones takes their
 * floor height and cuts doorways through each shared wall wherever both sides have
 * room for them, so the whole thing joins up however many generators are used.
 * Every section is planned from fresh randomness, so no two layouts repeat.
 *
 * <p>Each section is a patchwork of districts, like the hand-drawn maps of Level 0
 * ({@link SectionPlanner}): the 201x201 area is cut into rectangles of different sizes,
 * and each becomes its own kind of place ({@link Kind}): a tight maze, a hall full of
 * pillars, long parallel corridors, a grid of little offices, open floor scattered with
 * partitions, rooms within rooms, a big open room, or a 12-high pillared hall (every
 * section has at least one). Hallways run between the districts like streets, and rooms
 * open off them through small doorways (mostly
 * 1x3 or 1x2, rarely wider) join everything up, and nothing is ever left unreachable.
 * Most of it has 4 blocks of headroom; some districts are cramped 2-high crawls and some
 * have 7-high ceilings. Themes ({@link #THEMES}: a wallpaper and a mix of districts) come
 * from large regions laid over the world ({@link #themeAt}), so they vary within a
 * section and carry on across the seams between sections.
 *
 * <p>The structure is described per column (floor, air, wallpaper, ceiling) plus a
 * list of extra blocks, so the plan can be inspected before or without placing it.
 */
public final class BackroomsGenerator {
    public static final int CELLS = 40;
    public static final int PITCH = 5;                       // 4 interior + 1 wall line
    public static final int SIZE = CELLS * PITCH + 1;        // 201 blocks across
    public static final int TILE = SIZE - 1;                 // neighbours share their boundary wall
    public static final int NORMAL = 4, LOW = 2, HIGH = 7, TALL = 12;  // blocks of headroom
    /** The kinds of district a section is made of. */
    public enum Kind { MAZE, PILLAR_HALL, PARALLEL_HALLS, OFFICES, PARTITIONS, NESTED, BIG_ROOM, TALL_HALL, HALLWAY, PITFALLS, CUBICLES, ZIGZAG, ATRIUM, STOCKROOMS }

    /** Chance a section has a Pitfalls district (about 10 sections in 150): dim, wide corridors with holes in the floor. */
    public static final float PITFALLS_CHANCE = 0.065f;
    /** Test hook: every section gets a Pitfalls district. */
    public static volatile boolean forcePitfalls;
    /** Chance a new section has a staircase up or down to another floor of Level 0 (rare). */
    public static final float STAIRS_CHANCE = 0.12f;
    /** About one section in ten has stockrooms, where the loot is. */
    public static final float STOCKROOM_CHANCE = 0.1f;
    public static volatile boolean forceStockrooms;
    /** Test hook: every district in this theme (index into {@link #THEMES}), or -1. */
    public static volatile int forceTheme = -1;
    /** Test hook: no staircases to other floors. */
    public static volatile boolean noStairs;
    /** Test hook: every outlet is a loose one. */
    public static volatile boolean forceLooseOutlets;
    /** Test hook: every section gets a staircase. */
    public static volatile boolean forceStairs;
    /** Test hook: every upper floor that has room gets an atrium. */
    public static volatile boolean forceAtrium;
    /** Chance an upper floor has an atrium with a balcony, a void down to a pool on the floor below [ANSWER 19 Dec: about 1 in 10; water at the bottom]. */
    public static final float V3_ATRIUM_CHANCE = 0.1f;
    /** Floors of Level 0 stacked in one grid square are this far apart. */
    public static final int FLOOR_GAP = 16;
    /**
     * The staircase has a flat landing after every four steps [ANSWER 19 Dec: landings; DEFAULT: every 4 blocks of height, two columns deep, in a straight run,
     * because a landing every 2 blocks would make the stairwell 30 long]: 22 columns to climb {@link #FLOOR_GAP}. Column k is at height {@link #stairH}(k).
     */
    public static final int STAIR_LEN = 22, UP_FROM = 15, UP_TO = STAIR_LEN + 3;

    /** Height (blocks above the lower floor) of stair column k (1..STAIR_LEN): four steps, then two flat columns, and so on. */
    public static int stairH(int k) {
        int c = (k - 1) / 6, r = (k - 1) % 6;
        return r < 4 ? 4 * c + r + 1 : 4 * c + 4;
    }
    /** Whether column k is a landing (flat). */
    public static boolean stairLanding(int k) { return (k - 1) % 6 >= 4; }
    /** How far the pitfalls drop (less where the world doesn't go that deep). */
    public static final int PIT_DEPTH = 40;

    /** One district, in block coordinates relative to the section corner (interior, inclusive). */
    public record District(int x0, int z0, int x1, int z1, Kind kind, int height, int paper) {
        public boolean contains(int x, int z) { return x >= x0 && x <= x1 && z >= z0 && z <= z1; }
    }

    /**
     * Each section is one wallpaper with its own architecture: {@code weights} are the
     * relative odds of MAZE, PILLAR_HALL, PARALLEL_HALLS, OFFICES, PARTITIONS, NESTED, BIG_ROOM,
     * CUBICLES, ZIGZAG and ATRIUM districts; districts are {@code sizeMin}-{@code sizeMax} blocks
     * across. (STOCKROOMS, where the loot is, are picked separately: about one section in two.)
     */
    public record Theme(String name, int paper, int[] weights, int tallMin, int tallMax, float highShare,
                        float lowShare, float darkShare, int sizeMin, int sizeMax, int hallMin, int hallMax) {}

    /** Index = wallpaper index in BackroomsMod.WALLPAPERS. */
    public static final Theme[] THEMES = {
            //                                  maze pill par off part nest big cub zig atr
            new Theme("Level 0", 0, new int[]{3, 2, 2, 2, 4, 1, 1, 1, 1, 1}, 1, 2, 0.12f, 0.08f, 0.12f, 16, 55, 1, 2),
            new Theme("Open office", 1, new int[]{1, 4, 1, 2, 4, 0, 2, 3, 0, 1}, 1, 1, 0.12f, 0.03f, 0.08f, 22, 65, 1, 1),
            new Theme("Apartments", 2, new int[]{2, 0, 1, 6, 2, 3, 0, 0, 1, 0}, 1, 1, 0.05f, 0.08f, 0.15f, 15, 40, 1, 2),
            new Theme("Corridors", 3, new int[]{4, 1, 6, 1, 1, 1, 0, 0, 3, 0}, 1, 1, 0.05f, 0.1f, 0.12f, 16, 50, 2, 3),
            new Theme("High halls", 4, new int[]{1, 3, 1, 1, 2, 1, 2, 0, 1, 2}, 1, 2, 0.5f, 0.0f, 0.08f, 20, 60, 1, 1),
            new Theme("Grand halls", 5, new int[]{0, 3, 1, 1, 1, 1, 3, 0, 0, 3}, 2, 3, 0.25f, 0.0f, 0.05f, 26, 70, 1, 2),
            // and four more, on the new papers
            new Theme("Zigzags", 6, new int[]{2, 1, 2, 1, 1, 1, 0, 0, 6, 0}, 1, 1, 0.1f, 0.08f, 0.12f, 18, 55, 1, 2),
            new Theme("Cubicle farm", 7, new int[]{0, 2, 1, 2, 2, 0, 1, 7, 0, 1}, 1, 1, 0.08f, 0.0f, 0.1f, 22, 60, 1, 2),
            new Theme("Atriums", 8, new int[]{0, 3, 1, 1, 1, 1, 2, 1, 1, 5}, 1, 2, 0.35f, 0.0f, 0.06f, 24, 65, 1, 1),
            new Theme("Water damage", 9, new int[]{3, 1, 2, 2, 4, 1, 1, 0, 1, 0}, 1, 1, 0.05f, 0.15f, 0.35f, 16, 50, 1, 2),
    };

    /** Theme regions are roughly this many blocks across. */
    public static final int REGION = 220;

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    /**
     * The theme at a world position. Themes come in large, irregular regions laid over the
     * whole world (a jittered grid of region centres, nearest wins, with wavy borders), so
     * different areas of one section can have different architecture and wallpaper, and
     * the theme carries straight on across the seam into a neighbouring section. Classic
     * Level 0 regions are the most common (about 30%).
     */
    public static Theme themeAt(long seed, int x, int z) {
        if (forceTheme >= 0) return THEMES[forceTheme];
        double wx = x + 24 * Math.sin(z / 41.0 + (seed & 63)) + 12 * Math.sin(z / 17.0);
        double wz = z + 24 * Math.sin(x / 47.0 + (seed >> 6 & 63)) + 12 * Math.sin(x / 19.0);
        int cx = Math.floorDiv((int) Math.floor(wx), REGION), cz = Math.floorDiv((int) Math.floor(wz), REGION);
        double best = Double.MAX_VALUE;
        long pick = 0;
        for (int i = cx - 1; i <= cx + 1; i++)
            for (int j = cz - 1; j <= cz + 1; j++) {
                long hsh = mix(seed ^ mix(i * 0x9E3779B97F4A7C15L ^ (j * 0xC2B2AE3D27D4EB4FL)));
                double px = i * REGION + Math.floorMod(hsh, REGION), pz = j * REGION + Math.floorMod(hsh >>> 20, REGION);
                double dd = (px - wx) * (px - wx) + (pz - wz) * (pz - wz);
                if (dd < best) { best = dd; pick = hsh >>> 40; }
            }
        int roll = (int) Math.floorMod(pick, 1000L);
        return roll < 300 ? THEMES[0] : THEMES[1 + (roll - 300) % (THEMES.length - 1)];
    }

    private static final int MIN_BOUNDARY_OPENINGS = 3;

    /** The most recently built section (lets tests inspect what a right-click produced). */
    public static volatile Layout lastGenerated;

    /** Everything decided about one generated section; offsets are relative to the floor corner. */
    public static final class Layout {
        public final int[][] ceil = new int[SIZE][SIZE];     // blocks between floor and ceiling
        public final int[][] airTop = new int[SIZE][SIZE];   // air from the floor up; wallpaper above
        /** Part of the open space (the new generator), not of a room: emptier. */
        public final boolean[][] openFloor = new boolean[SIZE][SIZE];
        public final int[][] light = new int[SIZE][SIZE];    // 0 none, 1 light, 2 flickering
        /** The bottomless hole (its 2 x 2 corner), if this section's pit grid has one: it drops you into the Abandoned Studio. */
        public int[] deepPit;
        /** the Level 0 update: the rare staircase down to the Abandoned Studio: {x, z of its top step, direction ordinal}, or null. */
        /** the Level 0 update: shelves cut into the crawlspace tunnel's sides. */
        public int ledges;
        /** Atriums cut through this floor: {x, z of the 12 x 12 corner (local), floor-below Y}. */
        public final List<int[]> atria = new ArrayList<>();
        public final boolean[][] pit = new boolean[SIZE][SIZE];   // a pitfall: no floor, a long drop
        public final int[][] paper = new int[SIZE][SIZE];    // index into BackroomsMod.WALLPAPERS, per column
        /** The new generator's (Beta 1.0): no floor here (an atrium's void, a stairwell's hole, a hole in the floor); no ceiling (open to the floor above); what the floor's made of (0 carpet, 1 concrete, 2 road, 3 road line). */
        public final boolean[][] noFloor = new boolean[SIZE][SIZE], noCeil = new boolean[SIZE][SIZE];
        public final boolean[][] hang = new boolean[SIZE][SIZE];   // V3: a hanging tube light in the top air cell
        /** V3 crawlspace hatches {x, z, direction to the wall} (set when the section is placed). */
        public final java.util.List<int[]> crawl = new java.util.ArrayList<>();
        public final byte[][] hangTilt = new byte[SIZE][SIZE];     // its tilt (HangingTubeBlock.TILT)
        /** V3: the ceiling's look in each column: 0 the tile, 1 pressed tin, 2 a skylight (20 Dec, the attic hall). */
        public final byte[][] ceilStyle = new byte[SIZE][SIZE];
        public final byte[][] lightStyle = new byte[SIZE][SIZE];   // V3: the look of the panel in each column (LightPanelBlock.STYLE)
        public final int[][] floorMat = new int[SIZE][SIZE];
        /** Where The Photo was taken from, if this section has it. */
        public net.lal.backrooms.level0.ThePhoto.Frame photo;
        /** The End Is Near, if this section has it. */
        public net.lal.backrooms.shop.EndShop.Shop shop;
        /** V3 only: each column's floor height above the section's main floor, in half-blocks (even: a full block; odd: a carpet slab on one). Walls hold their lowest neighbour's. */
        public final int[][] rise = new int[SIZE][SIZE];
        /** Block offset of a column's floor block (or the slab on it) from the section's main floor. */
        public int fy(int x, int z) {
            if (!v3) return 0;
            return Math.floorDiv(rise[Math.max(0, Math.min(SIZE - 1, x))][Math.max(0, Math.min(SIZE - 1, z))] + 1, 2);
        }
        /** Where its Exit, odd door and flickering wallpaper go (a section planned whole; worked out just before it's built). */
        public net.lal.backrooms.level0.L0Spots spots;
        /** Rectangles its plan had to leave bare. */
        public final List<int[]> claimed = new ArrayList<>();
        /** Which of the section's floors this is (0 the bottom), and whether it was built by the new generator. */
        public int floorIndex;
        public boolean v2;
        /** Built by the the Level 0 update generator (one main floor, split levels). Also sets v2, which the shared placing code keys on. */
        public boolean v3;
        /** Built by the generator that plans before it builds ({@link net.lal.backrooms.level0.L0Plan}). Also sets v2 and v3. */
        public boolean v4;
        public net.lal.backrooms.level0.L0Style style;
        /** V4: columns that belong to the next section; every way through a wall; the ones in the section's edges {side, at, wide, high}; how much of it is open space; where whoever asked for it arrives. */
        public final boolean[][] theirs = new boolean[SIZE][SIZE];
        public final List<net.lal.backrooms.level0.L0Rooms.Door> doors = new ArrayList<>();
        public final List<int[]> gates = new ArrayList<>();
        public double openShare;
        public int[] arrive;
        /** V4: what's over each side when it was planned (L0Plan.NONE, SAME, OTHER; west, east, north, south), which of those are of the older kind, and stretches set aside for stairs {x, z, direction}. */
        public int[] over = new int[4];
        public boolean[] oldOver = new boolean[4];
        public int[] stairUp, stairDown;
        /** Kept clear for stairs that a floor built over this one later will bring down (the new generator). */
        public int[] well;
        /** Abandoned laboratories on this floor. */
        public int labs;
        /** No pitfalls on this floor (it's to have a basement or a stairwell to Level 1 under it). */
        public boolean noPits;
        /** No crawlspace over this floor (another floor is there already). */
        public boolean noCrawl;
        /** The staircases that came with this floor, up or down: {x, z, direction, lower floor's y, upper floor's y}. */
        public final List<int[]> stairs = new ArrayList<>();
        /** The new generator's zones: {x0, z0, x1, z1, kind ordinal}, and what each one turned out as (its module variant). */
        public final List<int[]> zones = new ArrayList<>();
        public final List<String> zoneVariants = new ArrayList<>();
        /** The theme at the section's centre (areas within it can differ). */
        public Theme theme = THEMES[0];

        /** The wallpaper for a column (its district's, from that district's theme). */
        public int paperAt(int x, int z) {
            return paper[Math.max(0, Math.min(SIZE - 1, x))][Math.max(0, Math.min(SIZE - 1, z))];
        }
        public final List<District> districts = new ArrayList<>();
        /** Round-arch pieces: {x, dy, z, ArchBlock.Shape ordinal, facing ordinal}; papered like their column. */
        public final List<int[]> arches = new ArrayList<>();
        /** The long hallways (60+ blocks): {axis (0 = along x, 1 = along z), from, to, first row/column, width}. */
        public final List<int[]> hallways = new ArrayList<>();
        public final List<int[]> extras = new ArrayList<>();  // {dx, dy, dz, kind, facingOrdinal(, part, load)}
        /** Supply boxes in the stockrooms. */
        public int supplyBoxes;
        public BlockPos origin;                               // floor block at the (0,0) corner
        public BlockPos spawn;                                // where the player ends up (feet), or null
        public int spawnI = -1, spawnJ = -1;                  // cell kept clear for the player, or -1
        public int tileX, tileZ;
        public boolean extended;                              // built next to the one the generator was in
        public Direction extendedToward;                      // which way, when extended
        public final List<Direction> connected = new ArrayList<>();
        public int boundaryOpenings;
        /** The other floor reached by this section's staircase, if it has one. */
        public Layout otherFloor;
        /** Where the odd door to Level 94 is, if this section has one. */
        public BlockPos oddDoor;
        /** Where the flickering wallpaper is, if this section has some. */
        public BlockPos flicker;
        /** A crawl hole into a Fisher Mill, if this section has one. */
        public BlockPos crawlHole;
        /** Where a {@link net.lal.backrooms.fisher_mill.TornWay torn wall} starts in this section, {x, z}, or null. */
        public int[] tear;
        /** The PA's tape input panel, if this section has one. */
        public BlockPos intercomInput;
        /** How many intercom speakers it got. */
        public int speakers;
        /** How many pieces of stray furniture were left about. */
        public int props;
        /** The staircase: {x, z of its foot, ascent direction ordinal, lower floor Y, upper floor Y}, or null. */
        public int[] staircase;
        /** The basement under this section, if it has one. */
        public Level0Basement.Built basement;
        /** The Exit's door (its lowest block), real or fake, if this section has one. */
        public BlockPos exitDoor;
        /** Whether {@link #exitDoor} is the real Exit (else a fake). */
        public boolean exitReal;
        /** The steel door at the foot of the stairwell down to Level 1, if this section has one. */
        public BlockPos level1Door;
    }

    // extra-block kinds
    public static final int K_WALL = 0, K_CARPET = 1, K_STAIRS = 2, K_SLAB = 3, K_AIR = 4, K_BOX = 5, K_SHELVING = 6, K_CAP = 7, K_PROP = 8, K_BLOCK = 9, K_HOME = 10, K_SUPPLY = 11;

    private BackroomsGenerator() {}

    /**
     * Builds the section for a generator at {@code pos}. Outside any section, that is the
     * grid tile containing {@code pos}, with the generator's cell kept clear as the
     * spawn. Inside an existing section, it is the unbuilt neighbour whose shared edge is
     * nearest. Returns null when every neighbour is already built.
     */
    public static Layout generate(ServerLevel level, BlockPos pos, RandomSource random, boolean forceTallHall) {
        BackroomsTiles tiles = BackroomsTiles.get(level);
        int tx = Math.floorDiv(pos.getX(), TILE), tz = Math.floorDiv(pos.getZ(), TILE);
        if (!legacyPlanner && !(tiles.has(tx, tz) && !tiles.isNew(tx, tz))) return generateV2(level, pos, random);
        boolean extended = tiles.has(tx, tz);
        int floorY;
        int si = -1, sj = -1;
        Direction extendDir = null;
        if (extended) {
            floorY = tiles.floorY(tx, tz);
            Direction best = null;
            int bestDist = Integer.MAX_VALUE;
            int lx = pos.getX() - tx * TILE, lz = pos.getZ() - tz * TILE;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                if (tiles.has(tx + d.getStepX(), tz + d.getStepZ())) continue;
                int dist = switch (d) {
                    case EAST -> TILE - lx;
                    case WEST -> lx;
                    case SOUTH -> TILE - lz;
                    default -> lz;
                };
                if (dist < bestDist) { bestDist = dist; best = d; }
            }
            if (best == null) return null;
            extendDir = best;
            tx += best.getStepX();
            tz += best.getStepZ();
            if (!legacyPlanner) {                                             // new areas are built the new way, lined up with the old floor
                Layout n = generateFloor(level, tx, tz, 0, floorY, null, random);
                if (n != null) {
                    n.extended = true;
                    n.extendedToward = best;
                }
                return n;
            }
        } else {
            // line up with a neighbouring section if there is one, else sit on the generator's floor
            Integer snapped = null;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                Integer f = tiles.floorY(tx + d.getStepX(), tz + d.getStepZ());
                if (f != null) { snapped = f; break; }
            }
            floorY = snapped != null ? snapped : pos.getY() - 1;
            si = Math.min(CELLS - 1, Math.max(0, (pos.getX() - tx * TILE - 1) / PITCH));
            sj = Math.min(CELLS - 1, Math.max(0, (pos.getZ() - tz * TILE - 1) / PITCH));
        }

        Layout L = plan(random, forceTallHall, si, sj, tx * TILE, tz * TILE, level.getSeed());
        L.tileX = tx;
        L.tileZ = tz;
        L.extended = extended;
        L.extendedToward = extendDir;
        L.origin = new BlockPos(tx * TILE, floorY, tz * TILE);
        if (si >= 0) L.spawn = L.origin.offset(si * PITCH + 2, 1, sj * PITCH + 2);

        for (Direction d : Direction.Plane.HORIZONTAL) {
            Integer f = tiles.floorY(tx + d.getStepX(), tz + d.getStepZ());
            if (f != null && f == floorY) {
                L.boundaryOpenings += stitch(level, L, d, random);
                L.connected.add(d);
            }
        }
        place(level, L);
        if (level.getBlockState(pos).is(BackroomsMod.BACKROOMS_GENERATOR))
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        tiles.add(tx, tz, floorY);
        // about one section in three has a basement under it (and then no other floor below it)
        boolean basement = !Level0Basement.never && (Level0Basement.force || random.nextFloat() < Level0Basement.CHANCE) && Level0Basement.fits(level, L);
        // rarer still, where there's no basement: a stairwell down to Level 1
        boolean level1 = !basement && !Level0Basement.never && (Level0Basement.forceLevel1 || random.nextFloat() < Level0Basement.LEVEL1_CHANCE)
                && Level0Basement.fits(level, L);
        if (forceStairs || (!noStairs && random.nextFloat() < STAIRS_CHANCE)) addFloor(level, L, random, tiles, !basement && !level1);
        if (basement) L.basement = Level0Basement.build(level, L, random);
        if (level1) L.level1Door = Level0Basement.buildLevel1Stair(level, L, random);
        net.lal.backrooms.level0.L0Check.watch(level, L);
        lastGenerated = L;
        return L;
    }

    /** Every floor the new generator built, by section and height, for tests: "tx,tz@y". Cleared by tests. */
    public static final java.util.Map<String, Layout> builtFloors = java.util.Collections.synchronizedMap(new java.util.HashMap<>());
    public static volatile boolean recordFloors;

    /** Test hook: build new sections as the Beta 1.0 twelve-floor tower (V2) instead of the the Level 0 update layout (V3). */
    public static volatile boolean v2Only;

    /** Test hook: plan sections the old (alpha) way. */
    public static volatile boolean legacyPlanner;

    /** Which floor of a new-style section a height is on. */
    public static int floorOf(int base, double y) {
        return Math.max(0, Math.min(L0Config.FLOORS - 1, (int) Math.floor((y - 1 - base) / L0Config.PITCH)));
    }

    /**
     * The new generator: the floor of the section containing {@code pos} (built for you, with your spot kept clear, if
     * it isn't yet); if it's built, the nearest unbuilt neighbour on that floor. A new section lines up with a
     * neighbour's floors, or else has its bottom floor just under {@code pos}.
     */
    public static Layout generateV2(ServerLevel level, BlockPos pos, RandomSource random) {
        BackroomsTiles tiles = BackroomsTiles.get(level);
        int tx = Math.floorDiv(pos.getX(), TILE), tz = Math.floorDiv(pos.getZ(), TILE);
        Integer base = tiles.floorY(tx, tz);
        if (base == null) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                Integer f = tiles.floorY(tx + d.getStepX(), tz + d.getStepZ());
                if (f != null) { base = f; break; }
            }
            if (base == null) base = pos.getY() - 1;
        }
        int k = tiles.isV3(tx, tz) ? 0 : floorOf(base, pos.getY());
        int y0 = base + k * L0Config.PITCH;
        if (!tiles.hasFloor(tx, tz, y0)) return generateFloor(level, tx, tz, k, base, pos, random);
        int lx = pos.getX() - tx * TILE, lz = pos.getZ() - tz * TILE;
        Direction best = null;
        int bestDist = Integer.MAX_VALUE;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int nx = tx + d.getStepX(), nz = tz + d.getStepZ();
            Integer nb = tiles.floorY(nx, nz);
            if (nb != null && (!tiles.isNew(nx, nz) || tiles.hasFloor(nx, nz, y0))) continue;
            int dist = switch (d) {
                case EAST -> TILE - lx;
                case WEST -> lx;
                case SOUTH -> TILE - lz;
                default -> lz;
            };
            if (dist < bestDist) { bestDist = dist; best = d; }
        }
        if (best == null) return null;
        Layout n = generateFloor(level, tx + best.getStepX(), tz + best.getStepZ(), k, base, null, random);
        if (n != null) {
            n.extended = true;
            n.extendedToward = best;
        }
        return n;
    }

    /** Builds floor {@code k} of section (tx, tz) the new way (if it isn't already), with a spot kept clear at {@code spawnAt} if given. */
    public static Layout generateFloor(ServerLevel level, int tx, int tz, int k, int baseHint, BlockPos spawnAt, RandomSource random) {
        BackroomsTiles tiles = BackroomsTiles.get(level);
        Integer base = tiles.floorY(tx, tz);
        if (base == null) {
            base = baseHint;
            tiles.add(tx, tz, base);
            if (legacyPlanner || v2Only) { tiles.markV2(tx, tz); k = Math.max(0, k); } else { tiles.markV3(tx, tz); k = 0; }
        } else if (!tiles.isNew(tx, tz)) return null;                         // an old section: left as it was
        else if (tiles.isV3(tx, tz) && k != 0) return null;                  // (upper and lower wings: later)
        int y0 = base + k * L0Config.PITCH;
        if (tiles.hasFloor(tx, tz, y0) || y0 + L0Config.PITCH >= Strata.roof(level)) return null;
        Layout L = new Layout();
        L.v2 = true;
        L.v3 = tiles.isV3(tx, tz);
        L.tileX = tx;
        L.tileZ = tz;
        L.origin = new BlockPos(tx * TILE, y0, tz * TILE);
        L.theme = themeAt(level.getSeed(), tx * TILE + SIZE / 2, tz * TILE + SIZE / 2);
        int sx = -1, sz = -1;
        if (spawnAt != null) {
            sx = Math.max(3, Math.min(SIZE - 4, spawnAt.getX() - tx * TILE));
            sz = Math.max(3, Math.min(SIZE - 4, spawnAt.getZ() - tz * TILE));
        }
        random = net.lal.backrooms.level0.L0Dice.source(level.getSeed(), tx, tz, 82000 + k);      // [ANSWER 31 Dec] the seed's dice, not whatever the game's happen to be at
        // the bottom floor: decide first whether there's a basement or a stairwell down to Level 1 (then it has no pitfalls)
        boolean basement = false, level1 = false;
        if (k == 0) {
            basement = net.lal.backrooms.level0.L0Dice.basement(level.getSeed(), tx, tz);
            level1 = net.lal.backrooms.level0.L0Dice.lot(level.getSeed(), tx, tz);
            L.noPits = basement || level1;
        }
        boolean upper = L.v3 && k == 0 && (net.lal.backrooms.level0.L0Dice.up(level.getSeed(), tx, tz, 0));
        if (L.v3 && !net.lal.backrooms.level0.L0Build.before) {                // planned whole before any of it is built (28 Dec)
            L.floorIndex = k;
            net.lal.backrooms.level0.L0Style.Section sec = net.lal.backrooms.level0.L0Style.section(level.getSeed(), tiles.style(), tx, tz, k);
            List<int[]> claims = new ArrayList<>();
            net.lal.backrooms.level0.L0Build.stairs(L, level.getSeed(), sec, tiles.style(), claims, sx, sz, upper, basement || level1);
            net.lal.backrooms.level0.L0Build.plan(level, L, k, sx, sz, claims);
            if (L.arrive != null) { sx = L.arrive[0]; sz = L.arrive[1]; }
        } else net.lal.backrooms.level0.L0Planner.plan(L, level.getSeed(), tx, tz, k, sx, sz);
        if (L.photo != null || L.shop != null) basement = level1 = false;            // no stair cut through The Photo, or the shop
        if (sx > 0) L.spawn = L.origin.offset(sx, 1, sz);
        if (!L.v4) for (Direction d : Direction.Plane.HORIZONTAL)
            if (tiles.hasFloor(tx + d.getStepX(), tz + d.getStepZ(), y0)) {
                L.boundaryOpenings += stitch(level, L, d, random);
                L.connected.add(d);
            }
        long t0 = System.nanoTime();
        place(level, L);
        lastPlaceMs = (System.nanoTime() - t0) / 1_000_000;
        BackroomsMod.LOGGER.debug("[l0-timing] floor {} of {},{}: placed in {} ms", k, tx, tz, lastPlaceMs);
        tiles.addFloor(tx, tz, y0);
        if (L.v4) tiles.markPlanned(tx, tz, y0, L.style);
        // the Level 0 update: now and then a whole upper floor, up a staircase (not where the crawlspace's tunnel already runs above the ceilings)
        if (L.shop != null) net.lal.backrooms.shop.EndShops.built(level, L.shop, y0);
        if (L.tear != null) net.lal.backrooms.fisher_mill.TornWay.level0(level, L.origin.offset(L.tear[0], 1, L.tear[1]));
        if (L.v3 && k == 0 && L.photo == null && L.shop == null && (L.v4 || L.crawl.isEmpty()) && upper) addFloor(level, L, random, tiles, false);
        if (L.v3 && k == 0) net.lal.backrooms.studio.StudioLinks.tryLevel0(level, tx, tz);          // the stairwell down to the Studio, in one section in four
        if (recordFloors) builtFloors.put(tx + "," + tz + "@" + y0, L);
        // a tall space through this floor is built all the way up at once, so you never look up (or down) into nothing
        for (net.lal.backrooms.level0.L0Tower.Tall t : net.lal.backrooms.level0.L0Tower.cached(level.getSeed(), tx, tz).talls)
            if (t.covers(k))
                for (int j = t.floor(); j < t.floor() + t.floors(); j++)
                    if (j != k) generateFloor(level, tx, tz, j, base, null, random);
        if (k == 0) {
            if (basement && Level0Basement.fits(level, L)) L.basement = Level0Basement.build(level, L, random);
            if (level1 && Level0Basement.fits(level, L)) L.level1Door = Level0Basement.buildLevel1Stair(level, L, random);
        }
        lastGenerated = L;
        return L;
    }

    /**
     * Prepares the boundary shared with an existing neighbour in direction {@code d}:
     * keeps the wall at least as tall as the neighbour built it, and opens doorways
     * where both sides have at least 2 blocks of headroom. Returns the openings made.
     */
    static int stitch(ServerLevel level, Layout L, Direction d, RandomSource r) {
        // local coordinate of the shared line, and of the first column inside the neighbour
        boolean alongZ = d.getAxis() == Direction.Axis.X;    // east/west boundaries run along z
        int line = (d == Direction.EAST || d == Direction.SOUTH) ? TILE : 0;
        int outside = line + (line == 0 ? -1 : 1), inside = line + (line == 0 ? 1 : -1);
        BlockPos o = L.origin;

        // 1. never lower what the neighbour built on the shared line
        for (int k = 0; k < SIZE; k++) {
            int x = alongZ ? line : k, z = alongZ ? k : line;
            int existing = 0;
            while (existing < TALL + 1) {
                BlockState st = level.getBlockState(o.offset(x, existing + 1, z));
                if (BackroomsMod.isWallpaper(st) || st.isAir()) existing++;
                else break;
            }
            L.ceil[x][z] = Math.max(L.ceil[x][z], existing);
            L.airTop[x][z] = 0;
        }

        int made = 0;
        if (L.v2) {                                                           // the new generator: the doorways both sides planned for
            int side = d == Direction.WEST ? 0 : d == Direction.EAST ? 1 : d == Direction.NORTH ? 2 : 3;
            long seed = level.getSeed();
            for (int pc : net.lal.backrooms.level0.L0Tower.ports(seed, L.tileX, L.tileZ, side, L.floorIndex)) {
                boolean any = false;
                for (int q = pc - 1; q <= pc + 1; q++) {
                    int xi = alongZ ? inside : q, zi = alongZ ? q : inside;
                    int xo = alongZ ? outside : q, zo = alongZ ? q : outside;
                    int theirs = 0;
                    while (theirs < 6 && level.getBlockState(o.offset(xo, theirs + 1, zo)).isAir()) theirs++;
                    int h = Math.min(3, Math.min(theirs, L.airTop[xi][zi]));
                    if (h < 2) continue;
                    int x = alongZ ? line : q, z = alongZ ? q : line;
                    L.airTop[x][z] = h;
                    any = true;
                }
                if (any) made++;
            }
        }
        // 2. doorways: per cell along the boundary, where both sides are open
        List<Integer> order = new ArrayList<>();
        for (int c = 0; c < CELLS; c++) order.add(c);
        java.util.Collections.shuffle(order, new java.util.Random(r.nextLong()));
        for (int c : order) {
            if (made >= MIN_BOUNDARY_OPENINGS && r.nextFloat() > 0.3f) continue;
            int[] air = new int[5];
            boolean any = false;
            for (int k = 1; k <= 4; k++) {
                int p = c * PITCH + k;
                int xi = alongZ ? inside : p, zi = alongZ ? p : inside;
                int xo = alongZ ? outside : p, zo = alongZ ? p : outside;
                int theirs = 0;
                while (theirs < TALL && level.getBlockState(o.offset(xo, theirs + 1, zo)).isAir()) theirs++;
                int ours = L.airTop[xi][zi];
                for (int[] e : L.extras) if (e[0] == xi && e[2] == zi) ours = Math.min(ours, e[1] - 1);
                air[k] = Math.min(Math.min(ours, theirs), 3 + (Math.min(ours, theirs) >= NORMAL ? 1 : 0));
                if (air[k] >= 2) any = true;
            }
            if (!any) continue;
            // a framed doorway (mostly 1 wide, 3 or 2 high), rarely the whole segment
            boolean full = r.nextFloat() < 0.1f;
            int w = r.nextFloat() < 0.15f ? 2 : 1, doorH = r.nextFloat() < 0.25f ? 2 : 3;
            List<Integer> fits = new ArrayList<>();
            for (int k = 1; k + w - 1 <= 4; k++) {
                boolean ok = true;
                for (int q = k; q < k + w; q++) ok &= air[q] >= 2;
                if (ok) fits.add(k);
            }
            if (!full && fits.isEmpty()) continue;
            int from = full ? 1 : fits.get(r.nextInt(fits.size()));
            for (int k = 1; k <= 4; k++) {
                if (air[k] < 2 || (!full && (k < from || k > from + w - 1))) continue;
                int p = c * PITCH + k;
                int x = alongZ ? line : p, z = alongZ ? p : line;
                L.airTop[x][z] = full ? air[k] : Math.min(air[k], doorH);
            }
            made++;
        }
        return made;
    }

    // ------------------------------------------------------------------ other floors

    /**
     * Rarely: another whole floor of Level 0 in the same grid square, {@link #FLOOR_GAP}
     * blocks up or down, reached by an enclosed staircase from an open stretch of this one.
     * Up if this floor has pitfalls (they'd fall into a floor below), or if there's no room
     * below; down if there's no room above. The other floor is closed off from the
     * neighbouring sections: the staircase is the only way there.
     */
    private static void addFloor(ServerLevel level, Layout M, RandomSource r, BackroomsTiles tiles, boolean mayGoDown) {
        addFloor(level, M, r, tiles, mayGoDown, 0);
    }

    private static void addFloor(ServerLevel level, Layout M, RandomSource r, BackroomsTiles tiles, boolean mayGoDown, int depth) {
        if (M.v3) {                                                           // an upper floor of the Level 0 update
            Layout O = UpperFloors.build(level, M.tileX, M.tileZ, depth + 1, r, M);
            if (O == null) return;
            M.otherFloor = O;
            if (!O.v4 && (net.lal.backrooms.level0.L0Dice.atrium(level.getSeed(), M.tileX, M.tileZ, depth + 1))) buildAtrium(level, M, O, M.staircase, r);
            // [ANSWER 19 Dec: most sections 2-3 floors, a few up to 6] the new floor may have another above it
            if (net.lal.backrooms.level0.L0Dice.up(level.getSeed(), M.tileX, M.tileZ, depth + 1)) addFloor(level, O, r, tiles, false, depth + 1);
            return;
        }
        int F = M.origin.getY();
        boolean pits = false;
        for (boolean[] row : M.pit) for (boolean v : row) pits |= v;
        boolean roomUp = F + FLOOR_GAP + TALL + 3 < Strata.roof(level), roomDown = mayGoDown && !pits && F - FLOOR_GAP - 4 > level.getMinY();
        if (!roomUp && !roomDown) return;
        boolean up = roomUp && (!roomDown || r.nextBoolean());
        // the stretch it starts from (this floor is the lower one going up, the upper one going down)
        int[] spot = null;
        for (int t = 0; t < 4000 && spot == null; t++) {
            Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            int x0 = 25 + r.nextInt(SIZE - 50), z0 = 25 + r.nextInt(SIZE - 50);
            if (M.spawn != null && M.spawn.distManhattan(M.origin.offset(x0, 1, z0)) < 30) continue;
            if (openStretch(M, x0, z0, dir, up ? -2 : UP_FROM, up ? STAIR_LEN : UP_TO)) spot = new int[]{x0, z0, dir.ordinal()};
        }
        if (spot == null) return;
        Direction dir = Direction.values()[spot[2]];
        // the other floor: planned like any section, then the stair's end of it cleared and joined up
        Layout O = plan(r, false, -1, -1, M.tileX * TILE, M.tileZ * TILE, level.getSeed());
        for (boolean[] row : O.pit) java.util.Arrays.fill(row, false);
        O.origin = M.origin.above(up ? FLOOR_GAP : -FLOOR_GAP);
        O.tileX = M.tileX;
        O.tileZ = M.tileZ;
        int k0 = up ? UP_FROM : -2, k1 = up ? UP_TO : STAIR_LEN;
        Direction side = dir.getClockWise();
        for (int k = k0; k <= k1; k++)
            for (int q = -1; q <= 2; q++) {
                int x = spot[0] + dir.getStepX() * k + side.getStepX() * q, z = spot[1] + dir.getStepZ() * k + side.getStepZ() * q;
                O.airTop[x][z] = O.ceil[x][z] = NORMAL;
                final int fx = x, fz = z;
                O.extras.removeIf(e -> e[0] == fx && e[2] == fz);
                O.arches.removeIf(e -> e[0] == fx && e[2] == fz);
            }
        joinUp(O, spot[0] + dir.getStepX() * (up ? STAIR_LEN + 2 : -1), spot[1] + dir.getStepZ() * (up ? STAIR_LEN + 2 : -1), r);
        place(level, O);
        tiles.addLayer(M.tileX, M.tileZ, O.origin.getY());
        Layout lower = up ? M : O;
        buildStairs(level, lower, spot[0], spot[1], dir);
        M.otherFloor = O;
        M.staircase = new int[]{spot[0], spot[1], dir.ordinal(), lower.origin.getY(), lower.origin.getY() + FLOOR_GAP};
    }

    /**
     * An atrium on the upper floor {@code O}: a 12 x 12 patch of open floor of which the middle 8 x 8 is cut away, a void down the sixteen blocks to the floor
     * {@code lo} below, walled in wallpaper, with a pool at the bottom (three deep: a drop into it is safe), a ladder up one side, a few lights in the walls, and a
     * balcony three wide round the edge with iron-bar railings. [ANSWER 19 Dec: water at the bottom of the void; about 1 upper floor in 10]
     */
    private static void buildAtrium(ServerLevel level, Layout lo, Layout O, int[] stair, RandomSource r) {
        int[] at = null;
        for (int t = 0; t < 3000 && at == null; t++) {
            int x0 = 8 + r.nextInt(SIZE - 28), z0 = 8 + r.nextInt(SIZE - 28);
            boolean ok = true;
            for (int x = x0; x < x0 + 12 && ok; x++)
                for (int z = z0; z < z0 + 12 && ok; z++) {
                    if (O.airTop[x][z] != NORMAL || O.ceil[x][z] != NORMAL || O.pit[x][z] || lo.pit[x][z]) ok = false;
                    else if (O.v3 && (O.rise[x][z] != 0 || O.noFloor[x][z] || O.hang[x][z])) ok = false;
                    else if (Math.abs(x - stair[0]) < 30 && Math.abs(z - stair[1]) < 30) ok = false;     // keep clear of the stairwell
                }
            for (int[] e : O.extras) if (e[0] >= x0 && e[0] < x0 + 12 && e[2] >= z0 && e[2] < z0 + 12) ok = false;
            for (int[] a : lo.atria) if (Math.abs(a[0] - x0) < 14 && Math.abs(a[1] - z0) < 14) ok = false;
            if (ok) at = new int[]{x0, z0};
        }
        if (at != null) buildAtrium(level, lo, O, at);
    }

    /** The same, at a place already chosen ({x, z} of the 12 x 12 corner). */
    static void buildAtrium(ServerLevel level, Layout lo, Layout O, int[] at) {
        int Fl = lo.origin.getY(), Fu = O.origin.getY(), flags = Block.UPDATE_CLIENTS;
        int x0 = at[0], z0 = at[1];
        Landmarks.add(level, "l0:atrium", new BlockPos(O.origin.getX() + x0 + 6, Fu + 1, O.origin.getZ() + z0 + 6));
        BlockState wall = BackroomsMod.WALLPAPERS.get(O.paperAt(x0, z0)).defaultBlockState();
        BlockState board = BackroomsMod.BASEBOARDS.get(O.paperAt(x0, z0)).defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState(), water = Blocks.WATER.defaultBlockState(), bars = Blocks.IRON_BARS.defaultBlockState();
        BlockState lamp = BackroomsMod.LEVEL0_LIGHT.defaultBlockState(), carpet = BackroomsMod.LEVEL0_CARPET.defaultBlockState();
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.SOUTH);
        int ladderX = x0 + 5;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = x0 + 1; x <= x0 + 10; x++)
            for (int z = z0 + 1; z <= z0 + 10; z++) {
                boolean ring = x == x0 + 1 || x == x0 + 10 || z == z0 + 1 || z == z0 + 10;
                int wx = lo.origin.getX() + x, wz = lo.origin.getZ() + z;
                set(level, p.set(wx, Fl, wz), carpet, flags);
                for (int y = Fl + 1; y <= Fl + 15; y++) {
                    BlockState b;
                    if (ring) b = y == Fl + 1 ? board : ((y == Fl + 5 || y == Fl + 10 || y == Fl + 14) && (x == x0 + 5 || x == x0 + 6 || z == z0 + 5 || z == z0 + 6)) ? lamp : wall;
                    else b = y <= Fl + 3 ? water : air;
                    set(level, p.set(wx, y, wz), b, flags);
                }
                if (!ring) set(level, p.set(wx, Fu, wz), air, flags);                       // the floor of the upper floor, cut away
                else set(level, p.set(wx, Fu, wz), carpet, flags);                          // the balcony rim, three wide with the two outer cells
            }
        // the ladder: up the inside of the north wall, from the pool to the balcony
        for (int y = Fl + 1; y <= Fu; y++) set(level, p.set(lo.origin.getX() + ladderX, y, lo.origin.getZ() + z0 + 2), ladder, flags);
        // railings on the balcony rim, with a gap at the ladder
        for (int x = x0 + 1; x <= x0 + 10; x++)
            for (int z = z0 + 1; z <= z0 + 10; z++) {
                if (!(x == x0 + 1 || x == x0 + 10 || z == z0 + 1 || z == z0 + 10)) continue;
                if (z == z0 + 1 && x == ladderX) continue;
                set(level, p.set(O.origin.getX() + x, Fu + 1, O.origin.getZ() + z), bars, flags);
            }
        lo.atria.add(new int[]{x0, z0, Fl});
        O.atria.add(new int[]{x0, z0, Fl});
    }

    /** Columns k0..k1 along {@code dir} from (x0, z0), 4 wide, all open floor with an ordinary ceiling. */
    private static boolean openStretch(Layout L, int x0, int z0, Direction dir, int k0, int k1) {
        Direction side = dir.getClockWise();
        for (int k = k0; k <= k1; k++)
            for (int q = -1; q <= 2; q++) {
                int x = x0 + dir.getStepX() * k + side.getStepX() * q, z = z0 + dir.getStepZ() * k + side.getStepZ() * q;
                if (x < 2 || z < 2 || x >= SIZE - 2 || z >= SIZE - 2) return false;
                if (L.airTop[x][z] != NORMAL || L.ceil[x][z] != NORMAL || L.pit[x][z]) return false;
                if (L.v3 && (L.rise[x][z] != 0 || L.noFloor[x][z] || L.hang[x][z])) return false;      // (a lit panel over the stretch is fine: the stairwell has its own roof)
                for (int[] e : L.extras) if (e[0] == x && e[2] == z) return false;          // a free-standing wall, shelving, a box...
            }
        return true;
    }

    /** Make sure everything open on a planned floor can be walked to from (sx, sz): cut doorways where needed. */
    static void joinUp(Layout L, int sx, int sz, RandomSource r) {
        boolean[][] seen = new boolean[SIZE][SIZE];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        seen[sx][sz] = true;
        q.add(new int[]{sx, sz});
        for (int guard = 0; guard < 3000; guard++) {
            while (!q.isEmpty()) {
                int[] c = q.poll();
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int x = c[0] + d.getStepX(), z = c[1] + d.getStepZ();
                    if (x < 1 || z < 1 || x >= SIZE - 1 || z >= SIZE - 1 || seen[x][z] || L.airTop[x][z] < 2) continue;
                    seen[x][z] = true;
                    q.add(new int[]{x, z});
                }
            }
            List<int[]> cand = new ArrayList<>();
            for (int x = 2; x < SIZE - 2; x++)
                for (int z = 2; z < SIZE - 2; z++) {
                    if (L.airTop[x][z] != 0) continue;
                    if (L.airTop[x - 1][z] >= 2 && L.airTop[x + 1][z] >= 2 && seen[x - 1][z] != seen[x + 1][z]) cand.add(new int[]{x, z, x - 1, z, x + 1, z});
                    else if (L.airTop[x][z - 1] >= 2 && L.airTop[x][z + 1] >= 2 && seen[x][z - 1] != seen[x][z + 1]) cand.add(new int[]{x, z, x, z - 1, x, z + 1});
                }
            if (cand.isEmpty()) break;
            int[] c = cand.get(r.nextInt(cand.size()));
            L.airTop[c[0]][c[1]] = Math.max(2, Math.min(3, Math.min(L.airTop[c[2]][c[3]], L.airTop[c[4]][c[5]])));
            seen[c[0]][c[1]] = true;
            q.add(new int[]{c[0], c[1]});
        }
    }

    /**
     * The staircase: two wide, sixteen carpet steps up from the lower floor, solid under the
     * steps, in a shaft of wallpaper with a stepped ceiling (and a light in it), coming up
     * through the upper floor inside a little walled landing.
     */
    static void buildStairs(ServerLevel level, Layout lower, int x0, int z0, Direction dir) {
        int F = lower.origin.getY(), flags = Block.UPDATE_CLIENTS;
        Direction side = dir.getClockWise();
        BlockState wall = BackroomsMod.WALLPAPERS.get(lower.paperAt(x0, z0)).defaultBlockState();
        BlockState board = BackroomsMod.BASEBOARDS.get(lower.paperAt(x0, z0)).defaultBlockState();   // walls on the floor get a baseboard
        BlockState crown = BackroomsMod.CROWNS.get(lower.paperAt(x0, z0)).defaultBlockState();       // and crown molding where they meet the upper floor's ceiling
        BlockState step = BackroomsMod.LEVEL0_CARPET_STAIRS.defaultBlockState().setValue(StairBlock.FACING, dir);
        BlockState roof = BackroomsMod.LEVEL0_CEILING_TILE.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        java.util.function.BiFunction<Integer, Integer, BlockPos.MutableBlockPos> col = (k, q) -> new BlockPos.MutableBlockPos(
                lower.origin.getX() + x0 + dir.getStepX() * k + side.getStepX() * q, 0, lower.origin.getZ() + z0 + dir.getStepZ() * k + side.getStepZ() * q);
        BlockState flat = BackroomsMod.LEVEL0_CARPET.defaultBlockState();
        for (int k = 1; k <= STAIR_LEN; k++) {
            int h = stairH(k);
            boolean landing = stairLanding(k);
            for (int q = 0; q <= 1; q++) {
                BlockPos.MutableBlockPos p = col.apply(k, q);
                for (int y = F + 1; y < F + h; y++) set(level, p.setY(y), y == F + 1 ? board : wall, flags);
                set(level, p.setY(F + h), landing ? flat : step, flags);
                for (int y = F + h + 1; y <= F + h + 4; y++) set(level, p.setY(y), air, flags);
                if (h <= 10) set(level, p.setY(F + h + 5), k == 5 && q == 0 ? BackroomsMod.LEVEL0_LIGHT.defaultBlockState() : roof, flags);
            }
            for (int q : new int[]{-1, 2}) {
                BlockPos.MutableBlockPos p = col.apply(k, q);
                int top = h <= 10 ? F + h + 5 : F + FLOOR_GAP + 4;
                for (int y = F + 1; y <= top; y++) set(level, p.setY(y), y == F + 1 ? board : y == F + FLOOR_GAP + 4 ? crown : wall, flags);
            }
        }
        // the landing on the upper floor: a wall across the far side of the stairwell's opening
        for (int q = -1; q <= 2; q++) {
            BlockPos.MutableBlockPos p = col.apply(UP_FROM, q);
            for (int y = F + FLOOR_GAP + 1; y <= F + FLOOR_GAP + 4; y++) set(level, p.setY(y), y == F + FLOOR_GAP + 1 ? board : y == F + FLOOR_GAP + 4 ? crown : wall, flags);
        }
    }

    // ------------------------------------------------------------------ planning

    /** Plans a section; (si, sj) is the cell (5-block grid square) to keep clear for the player, or (-1, -1). */
    public static Layout plan(RandomSource r, boolean forceTallHall, int si, int sj) {
        // somewhere random in a random world: for tests that only need a plan
        return plan(r, forceTallHall, si, sj, (r.nextInt(2000) - 1000) * TILE, (r.nextInt(2000) - 1000) * TILE, r.nextLong());
    }

    /** Plans the section whose corner is at world (x0, z0), in the world with this seed. */
    public static Layout plan(RandomSource r, boolean forceTallHall, int si, int sj, int x0, int z0, long seed) {
        Layout L = new Layout();
        L.spawnI = si;
        L.spawnJ = sj;
        L.theme = themeAt(seed, x0 + SIZE / 2, z0 + SIZE / 2);
        SectionPlanner.plan(r, L, si, sj, x0, z0, seed);       // always at least one 12-high hall
        return L;
    }

    // ------------------------------------------------------------------ placing

    static void place(ServerLevel level, Layout L) {
        placing = true;
        try {
            placeAll(level, L);
        } finally {
            placing = false;
            chunk = null;
        }
    }

    /** While a floor is being placed (and only then: a chunk may be unloaded between ticks), the chunk the last block went into: looking it up every time took a sixth of the whole. */
    private static boolean placing;
    private static net.minecraft.world.level.chunk.LevelChunk chunk;

    private static void placeAll(ServerLevel level, Layout L) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState[] papers = BackroomsMod.WALLPAPERS.stream().map(Block::defaultBlockState).toArray(BlockState[]::new);
        BlockState[] boards = BackroomsMod.BASEBOARDS.stream().map(Block::defaultBlockState).toArray(BlockState[]::new);
        BlockState[] crowns = BackroomsMod.CROWNS.stream().map(Block::defaultBlockState).toArray(BlockState[]::new);
        BlockState carpet = BackroomsMod.LEVEL0_CARPET.defaultBlockState();
        BlockState ceiling = BackroomsMod.LEVEL0_CEILING_TILE.defaultBlockState();
        BlockState lamp = BackroomsMod.LEVEL0_LIGHT.defaultBlockState();
        BlockState flicker = BackroomsMod.LEVEL0_FLICKERING_LIGHT.defaultBlockState();
        int flags = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;      // no neighbour shape updates: every block is placed as it should look
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();

        BlockState[] floors = {carpet, BackroomsMod.LEVEL0_CONCRETE.defaultBlockState(), BackroomsMod.POTHOLES_ASPHALT.defaultBlockState(),
                BackroomsMod.POTHOLES_ASPHALT_LINE.defaultBlockState(), net.lal.backrooms.level0.HomeBlocks.RED_CARPET.defaultBlockState(),
                BackroomsMod.LEVEL0_FLOOR_WOOD.defaultBlockState(), BackroomsMod.LEVEL0_CARPET_MUSTARD.defaultBlockState(), BackroomsMod.LEVEL0_CARPET_PALE.defaultBlockState(), BackroomsMod.LEVEL0_CARPET_STORE.defaultBlockState(), BackroomsMod.LEVEL0_CARPET_TAN.defaultBlockState()};
        if (L.v3) placeColumnsV3(level, L, flags, p, air, papers, boards, crowns, floors, ceiling, lamp, flicker);
        else
        for (int x = 0; x < SIZE; x++)
            for (int z = 0; z < SIZE; z++) {
                int c = L.ceil[x][z], a = L.airTop[x][z];
                set(level, p.set(L.origin.getX() + x, L.origin.getY(), L.origin.getZ() + z), L.noFloor[x][z] ? air : floors[L.floorMat[x][z]], flags);
                for (int dy = 1; dy <= c; dy++)
                    set(level, p.set(L.origin.getX() + x, L.origin.getY() + dy, L.origin.getZ() + z),
                            dy <= a ? air : (dy == 1 ? boards : dy == c ? crowns : papers)[L.paperAt(x, z)], flags);   // baseboard at the floor, crown molding at the ceiling
                if (L.noCeil[x][z]) {                                         // open to the floor above: nothing between
                    for (int dy = c + 1; dy < L0Config.PITCH; dy++) set(level, p.set(L.origin.getX() + x, L.origin.getY() + dy, L.origin.getZ() + z), air, flags);
                    continue;
                }
                BlockState top = L.light[x][z] == 2 ? flicker : L.light[x][z] == 1 ? lamp : ceiling;   // (3, a missing tile, used to open a hole to the void: 16 Dec, now a plain tile)
                set(level, p.set(L.origin.getX() + x, L.origin.getY() + c + 1, L.origin.getZ() + z), top, flags);
                if (L.v2) {                                                   // round a hole up through the floors, the gap between them walled in
                    boolean byHole = false;
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        int nx = x + d.getStepX(), nz = z + d.getStepZ();
                        if (nx >= 0 && nz >= 0 && nx < SIZE && nz < SIZE && L.noCeil[nx][nz]) byHole = true;
                    }
                    if (byHole)
                        for (int dy = c + 2; dy < L0Config.PITCH; dy++)
                            set(level, p.set(L.origin.getX() + x, L.origin.getY() + dy, L.origin.getZ() + z), ceiling, flags);
                }
            }

        // where a ceiling drops next to a higher one (round an atrium's high middle), wall up the step between them
        if (!L.v3)
        for (int x = 0; x < SIZE; x++)
            for (int z = 0; z < SIZE; z++) {
                if (L.noCeil[x][z]) continue;
                int c = L.ceil[x][z], top = c;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int nx = x + d.getStepX(), nz = z + d.getStepZ();
                    if (nx >= 0 && nz >= 0 && nx < SIZE && nz < SIZE && L.airTop[nx][nz] > 0) top = Math.max(top, L.ceil[nx][nz]);
                }
                for (int dy = c + 2; dy <= top + 1; dy++)
                    set(level, p.set(L.origin.getX() + x, L.origin.getY() + dy, L.origin.getZ() + z), papers[L.paperAt(x, z)], flags);
            }

        for (int[] e : L.extras) {
            BlockState s = switch (e[3]) {
                case K_WALL -> (e[1] == 1 ? boards : e[1] == L.ceil[e[0]][e[2]] ? crowns : papers)[L.paperAt(e[0], e[2])];
                case K_CARPET -> carpet;
                case K_STAIRS -> BackroomsMod.LEVEL0_CARPET_STAIRS.defaultBlockState()
                        .setValue(StairBlock.FACING, Direction.values()[e[4]]);
                case K_SLAB -> BackroomsMod.LEVEL0_CARPET_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
                case K_BOX -> BackroomsMod.SUPPLY_BOX.defaultBlockState().setValue(SupplyBoxBlock.FACING, Direction.values()[e[4]]);
                case K_SHELVING -> BackroomsMod.STEEL_SHELVING.defaultBlockState().setValue(net.lal.backrooms.fisher_mill.SteelShelvingBlock.FACING, Direction.values()[e[4]])
                        .setValue(net.lal.backrooms.fisher_mill.SteelShelvingBlock.PART, e[5]).setValue(net.lal.backrooms.fisher_mill.SteelShelvingBlock.LOAD, e[6]);
                case K_SUPPLY -> net.lal.backrooms.level0.SupplyShelfBlock.state(e);
                case K_CAP -> net.lal.backrooms.level0.L0Blocks.PARTITION_CAP.defaultBlockState();
                case K_PROP -> BackroomsMod.LEVEL0_PROPS.get(e[5] % BackroomsMod.LEVEL0_PROPS.size()).defaultBlockState().setValue(PropBlock.FACING, Direction.values()[e[4]])
                        .setValue(PropBlock.STYLE, PropBlock.Style.values()[e[6] % PropBlock.Style.values().length]);
                case K_BLOCK -> extraBlock(e);
                case K_HOME -> net.lal.backrooms.level0.HomeBlocks.state(e);
                default -> air;
            };
            set(level, p.set(L.origin.getX() + e[0], L.origin.getY() + L.fy(e[0], e[2]) + e[1], L.origin.getZ() + e[2]), s, flags);
            if (e[3] == K_SUPPLY && level.getBlockEntity(p) instanceof net.lal.backrooms.level0.SupplyShelfBlock.Stock b) b.stock(e[5], e[6] == 1);
        }
        if (L.v3) for (int[] e : L.extras)                                                                  // not every box is the same box
            if (e[3] == K_BOX) SupplyBoxBlock.vary(level, L.origin.offset(e[0], L.fy(e[0], e[2]) + e[1], e[2]).immutable(), L.origin.asLong() + e[4],
                    b -> b.getX() > L.origin.getX() && b.getZ() > L.origin.getZ() && b.getX() < L.origin.getX() + SIZE - 1 && b.getZ() < L.origin.getZ() + SIZE - 1, flags);
        for (int[] a : L.arches) {
            BlockPos at = L.origin.offset(a[0], L.fy(a[0], a[2]) + a[1], a[2]);
            ArchBlock.Shape shape = ArchBlock.Shape.values()[a[3]];
            BlockState below = level.getBlockState(at.below());
            // only where the opening under it is really there (or, for a haunch, its base)
            if (shape == ArchBlock.Shape.HAUNCH ? !BackroomsMod.isArch(below) : !below.isAir()) continue;
            Block arch = BackroomsMod.arch(BackroomsMod.WALLPAPERS.get(L.paperAt(a[0], a[2])), shape);
            level.setBlock(at, arch.defaultBlockState().setValue(ArchBlock.FACING, Direction.values()[a[4]]), flags);
        }
        if (L.v4) L.spots = net.lal.backrooms.level0.L0Spots.of(L, level.getSeed());
        digPitfalls(level, L, flags);
        if (L.v4) net.lal.backrooms.level0.L0Build.join(level, L);
        frameDoorways(level, L, flags);
        placeOutlets(level, L, flags);
        placeProps(level, L, flags);
        if (L.v3) placeCrawl(level, L, flags);
        if (L.v3) placeExit(level, L, flags);
        if (L.v3) recordLandmarks(level, L);
        if (L.v4 ? L.spots.odd != null : net.lal.backrooms.level0.L0Dice.odd(level.getSeed(), L.tileX, L.tileZ, L.floorIndex)) placeOddDoor(level, L, flags);
    }



    /** What {@code /backrooms locate level0 <thing>} can find from anywhere: where this V3 section's rooms, stairs and doors are, written down as they're built. */
    private static void recordLandmarks(ServerLevel level, Layout L) {
        if (level.getServer() == null) return;
        int ox = L.origin.getX(), oy = L.origin.getY(), oz = L.origin.getZ();
        for (int i = 0; i < L.zones.size() && i < L.zoneVariants.size(); i++) {
            int[] z = L.zones.get(i);
            String v = L.zoneVariants.get(i);
            BlockPos c = new BlockPos(ox + (z[0] + z[2]) / 2, oy + L.fy((z[0] + z[2]) / 2, (z[1] + z[3]) / 2) + 1, oz + (z[1] + z[3]) / 2);
            if (v != null && v.equals(net.lal.backrooms.level0.ThePhoto.NAME) && L.photo != null) c = new BlockPos(ox + L.photo.x(), oy + 1, oz + L.photo.z());   // where it was taken from
            if (v != null && v.equals(net.lal.backrooms.shop.EndShop.NAME) && L.shop != null) c = net.lal.backrooms.shop.EndShop.arrive(L.shop, oy);                      // just inside its glass front
            if (v != null && !v.isEmpty()) Landmarks.add(level, "l0:" + v, c);
            if (z[4] == net.lal.backrooms.level0.L0Planner.Kind.FURNISHED.ordinal()) Landmarks.add(level, "l0:furnished", c);
        }
        for (int[] h : L.crawl) Landmarks.add(level, "l0:crawl_ladder", new BlockPos(ox + h[0], oy + L.fy(h[0], h[1]) + 1, oz + h[1]));
        if (L.deepPit != null) Landmarks.add(level, "l0:deep_pit", new BlockPos(ox + L.deepPit[0], oy + 1, oz + L.deepPit[1]));
        if (L.exitDoor != null) Landmarks.add(level, L.exitReal ? "l0:exit" : "l0:fake_exit", L.exitDoor);
    }

    /** Chance a V3 section has a stairwell down to the Abandoned Studio [DEFAULT, not set by the author: about half of sections now (20 Dec [ANSWER 20 Dec: "About half of sections"]; author: "staircases connect them ... you can walk between them easily"); was 1 in 25]: a real spiral stairwell, built by {@code StudioLinks}. */
    public static final double STUDIO_STAIR_CHANCE = 0.75;
    /** Test hook: every V3 section gets one (if it has room). */
    public static volatile boolean forceStudioStair;
    /** Chance a V3 section without a crawlspace has a whole upper floor with a staircase up to it [DEFAULT]. */
    public static final float V3_UPPER_CHANCE = 0.5f;
    /** Chance that an upper floor has yet another above it (so a few sections reach six floors) [ANSWER 19 Dec: most sections 2-3 floors, a few up to 6]. */
    public static final float V3_MORE_FLOORS = 0.4f;

    /** Test hook: every V3 section gets a crawlspace. */
    public static volatile boolean forceCrawl;
    /** The crawlspace's floor, this many blocks above the section's main floor: above every ceiling the section can have. */
    public static final int CRAWL_Y = 17;
    /** The same in a section that was planned whole: under the floor above, so there can be one, and only over ceilings low enough. */
    public static final int CRAWL_UNDER = 11;

    /**
     * the Level 0 update crawlspace (V3 only, [DEFAULT] about 1 section in 3): ladders against walls rising through a hole in the ceiling to a dark
     * two-high tunnel of planks above the ceilings, which joins the section's hatches (the ladders climb both ways). Not built yet: loose
     * tiles to look and drop through, muffled sound, ceiling clutter, the Showroom or upper-floor exits, and keeping Momo out.
     */
    /** Whether a spot is in one of the doorways, where nothing may stand. */
    private static boolean doorway(Layout L, BlockPos at) {
        int x = at.getX() - L.origin.getX(), z = at.getZ() - L.origin.getZ();
        for (var d : L.doors) if (x >= d.x && z >= d.z && x < d.x + (d.alongX ? d.wide : d.deep) && z < d.z + (d.alongX ? d.deep : d.wide)) return true;
        return false;
    }

    private static void placeCrawl(ServerLevel level, Layout L, int flags) {
        java.util.Random r = new java.util.Random(L.origin.asLong() * 31 + 7);
        L0Config cfg = L0Config.get();
        if (L.noCrawl || !forceCrawl && r.nextDouble() >= cfg.crawl) return;
        java.util.Set<Long> taken = new java.util.HashSet<>();
        for (int[] e : L.extras) taken.add((long) e[0] * 1000 + e[2]);
        for (int[] a : L.arches) taken.add((long) a[0] * 1000 + a[2]);
        java.util.List<int[]> hatches = new java.util.ArrayList<>();       // {x, z, dir to the wall}
        for (int t = 0; t < 4000 && hatches.size() < cfg.crawlHatches; t++) {
            int x = 6 + r.nextInt(SIZE - 12), z = 6 + r.nextInt(SIZE - 12);
            boolean far = true;
            for (int[] h : hatches) far &= Math.abs(h[0] - x) + Math.abs(h[1] - z) >= 30;
            if (!far || L.floorMat[x][z] == net.lal.backrooms.level0.ThePhoto.CARPET || L.airTop[x][z] < 3 || L.ceil[x][z] < 3 || (L.rise[x][z] & 1) != 0 || L.pit[x][z] || L.noFloor[x][z] || L.light[x][z] != 0 || L.hang[x][z] || L.v4 && !crawlOver(L, x, z)) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int bx = x + d.getStepX(), bz = z + d.getStepZ(), fx = x - d.getStepX(), fz = z - d.getStepZ();
                if (L.airTop[bx][bz] != 0 || L.airTop[fx][fz] < 3 || L.rise[fx][fz] != L.rise[x][z] || L.pit[fx][fz]) continue;
                if (taken.contains((long) x * 1000 + z) || taken.contains((long) fx * 1000 + fz)) continue;
                if (L.light[fx][fz] != 0 || L.noFloor[fx][fz]) continue;
                boolean clearSides = true;
                for (Direction e : Direction.Plane.HORIZONTAL) if (e.getAxis() != d.getAxis()) clearSides &= !taken.contains((long) (x + e.getStepX()) * 1000 + (z + e.getStepZ()));
                if (!clearSides) continue;
                hatches.add(new int[]{x, z, d.ordinal()});
                break;
            }
        }
        if (hatches.size() < 2) return;
        java.util.List<int[]> way = L.v4 ? crawlWay(L, hatches) : null;
        if (L.v4 && way == null) return;
        L.crawl.addAll(hatches);
        int oy = L.origin.getY(), ox = L.origin.getX(), oz = L.origin.getZ(), y0 = oy + (L.v4 ? CRAWL_UNDER : CRAWL_Y);
        BlockState plank = net.minecraft.world.level.block.Blocks.DARK_OAK_PLANKS.defaultBlockState(), roof = net.minecraft.world.level.block.Blocks.OAK_PLANKS.defaultBlockState();
        BlockState air = net.minecraft.world.level.block.Blocks.AIR.defaultBlockState();
        java.util.Set<Long> tunnel = new java.util.HashSet<>(), shafts = new java.util.HashSet<>();
        java.util.List<int[]> mouths = new java.util.ArrayList<>();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int[] h : hatches) {
            Direction d = Direction.values()[h[2]];
            int x = h[0], z = h[1], base = oy + L.fy(x, z);
            // the ladder, from the floor to the tunnel, with the shaft's back and sides walled above the ceiling
            for (int y = base + 1; y <= y0 + 2; y++)                        // the walls first (a ladder with nothing behind it pops off)
                for (Direction w : Direction.Plane.HORIZONTAL) {
                    if (w == d.getOpposite() || y <= base + L.ceil[x][z]) continue;               // (only above the ceiling: the room's own sides are open)
                    if (level.getBlockState(p.set(ox + x + w.getStepX(), y, oz + z + w.getStepZ())).isAir()) set(level, p.set(ox + x + w.getStepX(), y, oz + z + w.getStepZ()), plank, flags);
                }
            // the open side (the one you step off to) was left bare above the ceiling: wall it from the ceiling tile up to the tunnel's floor, so the shaft is closed all round
            int fx = x - d.getStepX(), fz = z - d.getStepZ(), fbase = oy + L.fy(fx, fz);
            for (int y = fbase + L.ceil[fx][fz] + 1; y < y0; y++)
                if (level.getBlockState(p.set(ox + fx, y, oz + fz)).isAir()) set(level, p.set(ox + fx, y, oz + fz), plank, flags);
            for (int y = base + 1; y <= y0 + 2; y++)
                set(level, p.set(ox + x, y, oz + z), net.lal.backrooms.level0.HomeBlocks.METAL_LADDER.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.LadderBlock.FACING, d.getOpposite()), flags);
            set(level, p.set(ox + x, y0 + 3, oz + z), roof, flags);
            shafts.add((long) x * 1000 + z);
            mouths.add(new int[]{x - d.getStepX(), z - d.getStepZ()});
        }
        if (way != null) for (int[] c : way) tunnel.add((long) c[0] * 1000 + c[1]);
        else for (int i = 0; i + 1 < mouths.size(); i++) {                    // join each mouth to the next: along x, then along z
            int cx = mouths.get(i)[0], cz = mouths.get(i)[1], tx = mouths.get(i + 1)[0], tz = mouths.get(i + 1)[1];
            tunnel.add((long) cx * 1000 + cz);
            while (cx != tx) { cx += Integer.signum(tx - cx); tunnel.add((long) cx * 1000 + cz); }
            while (cz != tz) { cz += Integer.signum(tz - cz); tunnel.add((long) cx * 1000 + cz); }
        }
        for (int[] m : mouths) tunnel.add((long) m[0] * 1000 + m[1]);
        for (long key : tunnel) {
            int x = (int) (key / 1000), z = (int) (key % 1000);
            if (shafts.contains(key)) continue;                           // (another hatch's ladder: leave it standing)
            set(level, p.set(ox + x, y0, oz + z), plank, flags);
            set(level, p.set(ox + x, y0 + 1, oz + z), air, flags);
            set(level, p.set(ox + x, y0 + 2, oz + z), air, flags);
            set(level, p.set(ox + x, y0 + 3, oz + z), roof, flags);
        }
        for (long key : tunnel)
            for (Direction w : Direction.Plane.HORIZONTAL) {
                int x = (int) (key / 1000) + w.getStepX(), z = (int) (key % 1000) + w.getStepZ();
                long nk = (long) x * 1000 + z;
                if (tunnel.contains(nk) || shafts.contains(nk)) continue;
                for (int y = y0; y <= y0 + 3; y++) if (level.getBlockState(p.set(ox + x, y, oz + z)).isAir()) set(level, p.set(ox + x, y, oz + z), plank, flags);
            }
        // ledges: now and then a shelf cut into the side of the tunnel, half a block up, with a wall behind it (somewhere to sit out of the way)
        BlockState shelf = net.minecraft.world.level.block.Blocks.DARK_OAK_SLAB.defaultBlockState();
        java.util.List<Long> cells = new java.util.ArrayList<>(tunnel);
        java.util.Collections.sort(cells);
        int n = 0;
        for (long key : cells) {
            if (shafts.contains(key) || (n++ % 4) != 1) continue;
            int x = (int) (key / 1000), z = (int) (key % 1000);
            for (Direction w : Direction.Plane.HORIZONTAL) {
                int sx = x + w.getStepX(), sz = z + w.getStepZ(), bx = sx + w.getStepX(), bz = sz + w.getStepZ();
                if (tunnel.contains((long) sx * 1000 + sz) || shafts.contains((long) sx * 1000 + sz)) continue;
                if (tunnel.contains((long) bx * 1000 + bz) || shafts.contains((long) bx * 1000 + bz)) continue;
                if (sx < 2 || sz < 2 || bx < 1 || bz < 1 || sx >= SIZE - 2 || sz >= SIZE - 2 || bx >= SIZE - 1 || bz >= SIZE - 1 || L.v4 && !crawlOver(L, sx, sz)) continue;
                set(level, p.set(ox + sx, y0 + 1, oz + sz), shelf, flags);
                set(level, p.set(ox + sx, y0 + 2, oz + sz), air, flags);
                for (int y = y0; y <= y0 + 3; y++) if (level.getBlockState(p.set(ox + bx, y, oz + bz)).isAir()) set(level, p.set(ox + bx, y, oz + bz), plank, flags);
                L.ledges++;
                break;
            }
        }
    }

    /** Whether the crawlspace can pass over a column and those round it: nothing but ceilings under it, and nobody's stairs. */
    private static boolean crawlOver(Layout L, int x, int z) {
        for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) {
            int i = x + a, j = z + b;
            if (i < 1 || j < 1 || i >= TILE - 1 || j >= TILE - 1 || L.theirs[i][j] || L.noCeil[i][j] || L.fy(i, j) + L.ceil[i][j] + 2 > CRAWL_UNDER) return false;
        }
        if (L.stairUp != null || L.well != null) {
            int[] m = net.lal.backrooms.level0.L0Build.rect(L.stairUp != null ? L.stairUp : L.well, -2, UP_TO);
            if (x >= m[0] - 3 && x <= m[2] + 3 && z >= m[1] - 3 && z <= m[3] + 3) return false;
        }
        return true;
    }

    /** The way from each hatch's mouth to the next, over low ceilings only; hatches that can't be got to are dropped. Null if fewer than two are left. */
    private static java.util.List<int[]> crawlWay(Layout L, java.util.List<int[]> hatches) {
        java.util.List<int[]> way = new java.util.ArrayList<>(), ok = new java.util.ArrayList<>();
        java.util.Set<Integer> ladders = new java.util.HashSet<>();
        for (int[] h : hatches) ladders.add(h[0] * SIZE + h[1]);
        ok.add(hatches.get(0));
        for (int n = 1; n < hatches.size(); n++) {
            int[] a = ok.getLast(), b = hatches.get(n);
            Direction da = Direction.values()[a[2]], db = Direction.values()[b[2]];
            int from = (a[0] - da.getStepX()) * SIZE + a[1] - da.getStepZ(), to = (b[0] - db.getStepX()) * SIZE + b[1] - db.getStepZ();
            int[] back = new int[SIZE * SIZE];
            java.util.Arrays.fill(back, -1);
            ArrayDeque<Integer> q = new ArrayDeque<>();
            q.add(from);
            back[from] = from;
            while (!q.isEmpty() && back[to] < 0) {
                int c = q.poll();
                for (int t = 0; t < 2; t++) {                                  // straight on first, so that it runs in long straight lengths
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        if ((c - back[c] == d.getStepX() * SIZE + d.getStepZ()) != (t == 0)) continue;
                        int x = c / SIZE + d.getStepX(), z = c % SIZE + d.getStepZ(), i = x * SIZE + z;
                        if (x < 1 || z < 1 || x >= SIZE - 1 || z >= SIZE - 1 || back[i] >= 0 || ladders.contains(i) || !crawlOver(L, x, z)) continue;
                        back[i] = c;
                        q.add(i);
                    }
                }
            }
            if (back[to] < 0) continue;
            ok.add(b);
            for (int c = to; ; c = back[c]) { way.add(new int[]{c / SIZE, c % SIZE}); if (c == from) break; }
        }
        if (ok.size() < 2) return null;
        hatches.clear();
        hatches.addAll(ok);
        return way;
    }

    /** V3's floors, walls and ceilings: every column stands on its own floor height (half-block steps: a slab on a block), and the walls and soffits are built to match. */
    private static void placeColumnsV3(ServerLevel level, Layout L, int flags, BlockPos.MutableBlockPos p, BlockState air, BlockState[] papers, BlockState[] boards,
                                       BlockState[] crowns, BlockState[] floors, BlockState ceiling, BlockState lamp, BlockState flicker) {
        int ox = L.origin.getX(), oy = L.origin.getY(), oz = L.origin.getZ();
        BlockState carpetSlab = BackroomsMod.LEVEL0_CARPET_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        BlockState[] slabs = {carpetSlab, BackroomsMod.LEVEL0_CONCRETE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM), carpetSlab, carpetSlab, carpetSlab,                      // (the slab matching each floorMat)
                BackroomsMod.LEVEL0_FLOOR_WOOD_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM),
                BackroomsMod.LEVEL0_CARPET_MUSTARD_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM),
                BackroomsMod.LEVEL0_CARPET_PALE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM),
                BackroomsMod.LEVEL0_CARPET_STORE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM),
                BackroomsMod.LEVEL0_CARPET_TAN_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM)};
        int[][] base = new int[SIZE][SIZE], top = new int[SIZE][SIZE];           // absolute: the floor block, and the ceiling tile
        for (int x = 0; x < SIZE; x++)
            for (int z = 0; z < SIZE; z++) {
                base[x][z] = oy + L.fy(x, z);
                top[x][z] = base[x][z] + L.ceil[x][z] + 1;
            }
        for (int x = 0; x < SIZE; x++)
            for (int z = 0; z < SIZE; z++) {
                if (L.theirs[x][z]) continue;
                int b = base[x][z], c = L.ceil[x][z], a = L.airTop[x][z];
                boolean odd = (L.rise[x][z] & 1) != 0 && a > 0;
                if (odd) {                                                    // a half step: a slab on a full block
                    set(level, p.set(ox + x, b - 1, oz + z), floors[L.floorMat[x][z]], flags);
                    set(level, p.set(ox + x, b, oz + z), slabs[L.floorMat[x][z]], flags);
                } else set(level, p.set(ox + x, b, oz + z), L.noFloor[x][z] ? air : floors[L.floorMat[x][z]], flags);
                for (int dy = 1; dy <= c; dy++)
                    set(level, p.set(ox + x, b + dy, oz + z), dy <= a ? air : (dy == 1 ? boards : dy == c ? crowns : papers)[L.paperAt(x, z)], flags);
                BlockState tile = L.light[x][z] == 2 ? flicker : L.light[x][z] == 1 ? lamp : ceiling;      // (kind 3, a missing tile, left a hole to the void: now a recess with the slab above it)
                if (L.light[x][z] == 3) {
                    if (!L.v4) set(level, p.set(ox + x, top[x][z] + 1, oz + z), ceiling, flags);
                    tile = L.v4 ? BackroomsMod.LEVEL0_CEILING_DARK.defaultBlockState() : air;                // (flush: from the side you'd see the pale edges of its neighbours)
                }
                if (L.light[x][z] == 0 && L.ceilStyle[x][z] != 0) tile = (L.ceilStyle[x][z] == 6 ? BackroomsMod.LEVEL0_CEILING_STAINED : L.ceilStyle[x][z] == 3 ? BackroomsMod.LEVEL0_CEILING_PLAIN : L.ceilStyle[x][z] == 2 ? BackroomsMod.LEVEL0_SKYLIGHT : BackroomsMod.LEVEL0_CEILING_TIN).defaultBlockState();
                if (L.light[x][z] == 1 || L.light[x][z] == 2) tile = tile.setValue(LightPanelBlock.STYLE, (int) L.lightStyle[x][z]);
                set(level, p.set(ox + x, top[x][z], oz + z), tile, flags);
                if (L.hang[x][z] && a >= c && c >= 4) set(level, p.set(ox + x, top[x][z] - 1, oz + z), BackroomsMod.LEVEL0_HANGING_TUBE.defaultBlockState().setValue(HangingTubeBlock.TILT, L.hangTilt[x][z] == 0 ? 1 : (int) L.hangTilt[x][z] - 1), flags);
            }
        // where a ceiling is lower than its neighbour's, wall up the step (to the higher ceiling), and trim the lower room's side of it with crown molding
        for (int x = 0; x < SIZE; x++)
            for (int z = 0; z < SIZE; z++) {
                if (L.theirs[x][z]) continue;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int nx = x + d.getStepX(), nz = z + d.getStepZ();
                    if (nx < 0 || nz < 0 || nx >= SIZE || nz >= SIZE || L.theirs[nx][nz]) continue;
                    boolean open = L.airTop[x][z] > 0, nOpen = L.airTop[nx][nz] > 0;
                    if (top[nx][nz] > top[x][z] && (open || nOpen))
                        for (int y = top[x][z] + 1; y <= top[nx][nz]; y++) set(level, p.set(ox + x, y, oz + z), papers[L.paperAt(x, z)], flags);
                    if (!open && nOpen) {                                      // a wall beside an open cell: the baseboard at that floor, the crown at that ceiling
                        if (base[nx][nz] > base[x][z]) set(level, p.set(ox + x, base[nx][nz] + 1, oz + z), boards[L.paperAt(x, z)], flags);
                        if (top[nx][nz] < top[x][z]) set(level, p.set(ox + x, top[nx][nz] - 1, oz + z), crowns[L.paperAt(x, z)], flags);
                    }
                }
            }
    }

    /** A block in column (x, z), {@code dy} above that column's own floor block (V3 columns can be higher or lower than the main floor). */
    static BlockPos at(Layout L, int x, int dy, int z) {
        return L.origin.offset(x, L.fy(x, z) + dy, z);
    }

    /** The new generator's odd blocks (K_BLOCK extras): {x, dy, z, K_BLOCK, facing, which}. */
    private static BlockState extraBlock(int[] e) {
        Direction f = Direction.values()[e[4]];
        return switch (e[5]) {
            case net.lal.backrooms.level0.L0Modules.B_STOP -> net.lal.backrooms.level94.Level94Blocks.STOP_SIGN.defaultBlockState().setValue(net.lal.backrooms.level94.DecorBlock.FACING, f);
            case net.lal.backrooms.level0.L0Modules.B_GARAGE -> net.lal.backrooms.level0.L0Blocks.GARAGE_DOOR.defaultBlockState().setValue(net.lal.backrooms.level94.DecorBlock.FACING, f);
            case net.lal.backrooms.level0.L0Modules.B_FENCE -> net.lal.backrooms.level94.Level94Blocks.PICKET_FENCE.defaultBlockState();
            case net.lal.backrooms.level0.L0Modules.B_LAB -> net.lal.backrooms.rdd.RddResearch.LAB_BENCH.defaultBlockState().setValue(net.lal.backrooms.rdd.RddResearch.Bench.FACING, f);
            case net.lal.backrooms.level0.L0Modules.B_TERMINAL -> net.lal.backrooms.rdd.RddResearch.TERMINAL.defaultBlockState().setValue(net.lal.backrooms.rdd.RddResearch.Terminal.FACING, f)
                    .setValue(net.lal.backrooms.rdd.RddResearch.Terminal.DOC, e.length > 6 ? e[6] : 3);
            case net.lal.backrooms.level0.L0Modules.B_RESEARCH -> net.lal.backrooms.rdd.RddResearch.RESEARCH_COMPUTER.defaultBlockState().setValue(net.lal.backrooms.rdd.RddResearch.Computer.FACING, f);
            case net.lal.backrooms.level0.L0Modules.B_LEAN -> {
                int v = e.length > 6 ? e[6] : 40;
                yield net.lal.backrooms.level0.HomeBlocks.LEANING_PILLAR.defaultBlockState().setValue(net.lal.backrooms.level0.HomeBlocks.LeaningPillar.PAPER, v / 81)
                        .setValue(net.lal.backrooms.level0.HomeBlocks.LeaningPillar.DX, (v % 81) / 9).setValue(net.lal.backrooms.level0.HomeBlocks.LeaningPillar.DZ, v % 9);
            }
            case net.lal.backrooms.level0.L0Modules.B_LADDER -> net.lal.backrooms.level0.HomeBlocks.METAL_LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, f);
            case net.lal.backrooms.level0.L0Modules.B_RAIL -> net.lal.backrooms.level0.L0Blocks.WALL_RAIL.defaultBlockState().setValue(net.lal.backrooms.level94.DecorBlock.FACING, f);
            case net.lal.backrooms.level0.L0Modules.B_RAIL_CORNER -> net.lal.backrooms.level0.L0Blocks.WALL_RAIL_CORNER.defaultBlockState().setValue(net.lal.backrooms.level94.DecorBlock.FACING, f);
            case net.lal.backrooms.level0.L0Modules.B_OLIVE -> net.lal.backrooms.level0.L0Blocks.WALL_OLIVE.defaultBlockState().setValue(net.lal.backrooms.level94.DecorBlock.FACING, f);
            case net.lal.backrooms.level0.L0Modules.B_OUTLET -> net.lal.backrooms.level0.L0Blocks.SMALL_OUTLET.defaultBlockState().setValue(net.lal.backrooms.level94.DecorBlock.FACING, f);
            case net.lal.backrooms.level0.L0Modules.B_LOW -> BackroomsMod.LEVEL0_CEILING_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
            case net.lal.backrooms.level0.L0Modules.B_THIN -> net.lal.backrooms.level0.L0Blocks.THIN_WALL.defaultBlockState().setValue(net.lal.backrooms.level0.ThinWallBlock.SIDES, e[6])
                    .setValue(net.lal.backrooms.level0.ThinWallBlock.LOW, e[1] == 1 ? 1 : 0);
            default -> Blocks.AIR.defaultBlockState();
        };
    }

    /** The Exit (the Level 0 update): a real one in about 1 section in 300, a fake in about 1 in 30; the same wall search as the odd door, but the door is set into the wall. */
    private static void placeExit(ServerLevel level, Layout L, int flags) {
        java.util.Random r = net.lal.backrooms.level0.L0Dice.in(level.getSeed(), L.origin, 83004);
        int roll = net.lal.backrooms.level0.L0Dice.exit(level.getSeed(), L.origin);
        boolean real = roll == 1, fake = roll == 2;
        if (!real && !fake) return;
        if (L.v4 && L.spots.exit != null) {                                    // where the plan says, unless something has got in the way of it since
            BlockPos w = net.lal.backrooms.level0.L0Spots.at(L, L.spots.exit);
            Direction out = net.lal.backrooms.level0.L0Spots.out(L.spots.exit);
            if (papered(level, w) && open(level, w.relative(out)) && open(level, w.relative(out, 2)) && open(level, w.relative(out, 3))) {
                net.lal.backrooms.level0.ExitDoors.place(level, w, out, real, flags);
                L.exitDoor = w;
                L.exitReal = real;
                return;
            }
        }
        int y = L.origin.getY() + 1;
        for (int t = 0; t < 3000; t++) {
            BlockPos p = new BlockPos(L.origin.getX() + 3 + r.nextInt(SIZE - 6), y, L.origin.getZ() + 3 + r.nextInt(SIZE - 6));
            if (!open(level, p) || !level.getBlockState(p.above(2)).isAir() || !level.getBlockState(p.below()).is(BackroomsMod.LEVEL0_CARPET)) continue;
            if (L.spawn != null && L.spawn.distManhattan(p) < 12) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos w = p.relative(d);
                boolean wall = true;
                for (int k = 0; k < 3 && wall; k++) {
                    Block b = level.getBlockState(w.above(k)).getBlock();
                    wall = BackroomsMod.WALLPAPERS.contains(b) || BackroomsMod.BASEBOARDS.contains(b);
                }
                Direction out = d.getOpposite();
                if (!wall || !open(level, p.relative(out)) || !open(level, p.relative(out, 2))) continue;
                net.lal.backrooms.level0.ExitDoors.place(level, w, out, real, flags);
                L.exitDoor = w;
                L.exitReal = real;
                return;
            }
        }
    }

    /** About one section in this many has the odd door to Level 94 somewhere on a wall. */
    public static final int ODD_DOOR_RARITY = 28;
    /** Test hook: every section gets the odd door. */
    public static volatile boolean forceOddDoor;

    /** The odd door: mint green, with a round window, set against a wall at least three high, with room in front. */
    private static void placeOddDoor(ServerLevel level, Layout L, int flags) {
        java.util.Random r = net.lal.backrooms.level0.L0Dice.in(level.getSeed(), L.origin, 83002);
        int y = L.origin.getY() + 1;
        if (L.v4 && L.spots.odd != null) {
            BlockPos w = net.lal.backrooms.level0.L0Spots.at(L, L.spots.odd);
            Direction out = net.lal.backrooms.level0.L0Spots.out(L.spots.odd);
            BlockPos p = w.relative(out);
            if (papered(level, w) && open(level, p) && open(level, p.relative(out)) && open(level, p.relative(out, 2))) {
                level.setBlock(p, net.lal.backrooms.level94.Level94Blocks.DOOR.defaultBlockState().setValue(net.lal.backrooms.level94.DecorBlock.FACING, out), flags);
                level.setBlock(p.above(), Blocks.AIR.defaultBlockState(), flags);
                L.oddDoor = p;
                return;
            }
        }
        for (int t = 0; t < 600; t++) {
            BlockPos p = new BlockPos(L.origin.getX() + 3 + r.nextInt(SIZE - 6), y, L.origin.getZ() + 3 + r.nextInt(SIZE - 6));
            if (!open(level, p) || !level.getBlockState(p.above(2)).isAir()) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos w = p.relative(d);
                boolean wall = true;
                for (int k = 0; k < 3 && wall; k++) {
                    Block b = level.getBlockState(w.above(k)).getBlock();
                    wall = BackroomsMod.WALLPAPERS.contains(b) || BackroomsMod.BASEBOARDS.contains(b);
                }
                Direction out = d.getOpposite();
                if (!wall || !open(level, p.relative(out)) || !open(level, p.relative(out, 2))) continue;
                level.setBlock(p, net.lal.backrooms.level94.Level94Blocks.DOOR.defaultBlockState().setValue(net.lal.backrooms.level94.DecorBlock.FACING, out), flags);
                level.setBlock(p.above(), Blocks.AIR.defaultBlockState(), flags);
                L.oddDoor = p;
                return;
            }
        }
    }

    /** How many pieces of stray furniture a section gets: between these. */
    public static final int PROPS_MIN = 4, PROPS_MAX = 14;

    /**
     * Furniture left where it doesn't belong: chairs, desks, filing cabinets, lamps. Against a
     * wall, most are clipped halfway into it at a skew; out in the open they stand about, now
     * and then knocked over or sunk into the carpet. Never in a narrow passage, so nothing's blocked.
     */
    private static void placeProps(ServerLevel level, Layout L, int flags) {
        java.util.Random r = net.lal.backrooms.level0.L0Dice.in(level.getSeed(), L.origin, 83003);
        int want = PROPS_MIN + r.nextInt(PROPS_MAX - PROPS_MIN + 1), y = L.origin.getY() + 1;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        List<BlockPos> placed = new ArrayList<>();
        for (int t = 0; t < want * 40 && placed.size() < want; t++) {
            p.set(L.origin.getX() + 3 + r.nextInt(SIZE - 6), y, L.origin.getZ() + 3 + r.nextInt(SIZE - 6));
            if (!open(level, p) || kept(L, p)) continue;
            if (sparse(L, p, r, L0Config.get().openProps)) { want--; continue; }
            BlockPos here = p.immutable();
            if (L.spawn != null && L.spawn.distManhattan(here) < 4) continue;
            if (placed.stream().anyMatch(q -> q.distManhattan(here) < 5)) continue;
            Direction wall = null;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                Block b = level.getBlockState(here.relative(d)).getBlock();
                if (BackroomsMod.WALLPAPERS.contains(b) || BackroomsMod.BASEBOARDS.contains(b)) { wall = d; break; }
            }
            PropBlock.Style style;
            Direction facing;
            if (wall != null) {
                // against a wall: the room in front of it, and to both sides, must be open
                Direction out = wall.getOpposite();
                if (!open(level, here.relative(out)) || !open(level, here.relative(out, 2)) || !open(level, here.relative(out.getClockWise()))
                        || !open(level, here.relative(out.getCounterClockWise()))) continue;
                style = r.nextInt(4) != 0 ? PropBlock.Style.CLIPPED : PropBlock.Style.STANDING;
                facing = out;
            } else {
                // out in the open: only in a roomy spot, so it never blocks a way through
                boolean roomy = true;
                for (int dx = -2; dx <= 2 && roomy; dx++)
                    for (int dz = -2; dz <= 2 && roomy; dz++) roomy = open(level, here.offset(dx, 0, dz));
                if (!roomy) continue;
                int k = r.nextInt(10);
                style = k < 6 ? PropBlock.Style.STANDING : k < 8 ? PropBlock.Style.TOPPLED : PropBlock.Style.SUNK;
                facing = Direction.Plane.HORIZONTAL.getRandomDirection(net.minecraft.util.RandomSource.create(r.nextLong()));
            }
            Block prop = BackroomsMod.LEVEL0_PROPS.get(r.nextInt(BackroomsMod.LEVEL0_PROPS.size()));
            level.setBlock(here, prop.defaultBlockState().setValue(PropBlock.FACING, facing).setValue(PropBlock.STYLE, style), flags);
            placed.add(here);
        }
        L.props = placed.size();
        // now and then, somebody's left building stuff lying about; and very rarely, there's a camp
        net.minecraft.util.RandomSource rs = net.minecraft.util.RandomSource.create(r.nextLong());
        if (r.nextInt(3) == 0)
            for (int t = 0, n = 1 + r.nextInt(3); t < 60 && n > 0; t++) {
                p.set(L.origin.getX() + 3 + r.nextInt(SIZE - 6), y, L.origin.getZ() + 3 + r.nextInt(SIZE - 6));
                if (open(level, p) && !kept(L, p) && !doorway(L, p) && net.lal.backrooms.camp.Camps.pile(level, p.immutable(), rs, flags)) n--;
            }
        L.speakers = Intercoms.place(level, L.origin, SIZE, y, r, flags, q -> kept(L, q) || sparse(L, q, r, L0Config.get().openSpeakers));   // the PA: about ten speakers to a section
        java.util.Random pr = new java.util.Random(L.origin.asLong() * 31 + y);      // (its own dice, so the rest of the section doesn't change)
        if (pr.nextInt(INPUT_RARITY) == 0) L.intercomInput = net.lal.backrooms.cassette.IntercomInput.place(level, L.origin, SIZE, y, pr, flags);
        if (L.v4 ? L.spots.flicker != null : r.nextInt(FLICKER_RARITY) == 0) {
            if (L.v4) L.flicker = Noclip.cut(level, net.lal.backrooms.level0.L0Spots.at(L, L.spots.flicker), net.lal.backrooms.level0.L0Spots.out(L.spots.flicker), flags);
            if (L.flicker == null) L.flicker = Noclip.place(level, L.origin, SIZE, y, r, flags);
        }
        boolean hole = r.nextInt(CRAWL_RARITY) == 0;
        if (L.v4) {                                                      // (new ground has walls torn open instead: see L0Plan. One hole in FunWays.CRAWL_IN never led to the mill, and there still are those)
            java.util.Random odd = new java.util.Random(L.origin.asLong() * 37 + y);
            if (hole && net.lal.backrooms.fun.FunWays.CRAWL_IN > 0 && odd.nextInt(net.lal.backrooms.fun.FunWays.CRAWL_IN) == 0) Landmarks.add(level, "fun_hole", placeCrawlHole(level, L.origin, SIZE, y, odd, flags));
        } else if (hole) {
            L.crawlHole = placeCrawlHole(level, L.origin, SIZE, y, r, flags);
            Landmarks.add(level, "crawl_hole", L.crawlHole);          // (so /backrooms locate can find it from anywhere)
        }
        if (r.nextInt(CAMP_RARITY) == 0)
            for (int t = 0; t < 900; t++) {                                     // a proper camp if there's room anywhere; a lean-to if not
                p.set(L.origin.getX() + 6 + r.nextInt(SIZE - 12), y, L.origin.getZ() + 6 + r.nextInt(SIZE - 12));
                if (L.spawn != null && L.spawn.distManhattan(p) < 12) continue;
                if (open(level, p) && net.lal.backrooms.camp.Camps.tryBuild(level, p.immutable(), rs, flags, t >= 700) != null) break;
            }
    }

    /** One section in this many has a tape input panel for the PA. */
    public static int INPUT_RARITY = 4;

    /** One section in this many has a wall torn open (in ground from before 1.3, a crawl hole low in a wall), into a Fisher Mill (built the first time someone crawls in). */
    public static int CRAWL_RARITY = 14;

    /** A crawl hole where a wall meets the carpet, with open floor in front of it. Returns where, or null. */
    public static BlockPos placeCrawlHole(ServerLevel level, BlockPos origin, int size, int floorY, java.util.Random r, int flags) {
        for (int t = 0; t < 400; t++) {
            BlockPos q = new BlockPos(origin.getX() + 2 + r.nextInt(size - 4), floorY, origin.getZ() + 2 + r.nextInt(size - 4));
            if (BackroomsMod.BASEBOARDS.indexOf(level.getBlockState(q).getBlock()) < 0 || BackroomsMod.WALLPAPERS.indexOf(level.getBlockState(q.above()).getBlock()) < 0) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos f = q.relative(d);
                if (level.getBlockState(f).isAir() && level.getBlockState(f.above()).isAir() && level.getBlockState(f.below()).is(BackroomsMod.LEVEL0_CARPET)) {
                    int paper = net.lal.backrooms.fisher_mill.CrawlHoleBlock.paperOf(level, q, d);
                    level.setBlock(q, BackroomsMod.CRAWL_HOLE.defaultBlockState().setValue(net.lal.backrooms.fisher_mill.CrawlHoleBlock.FACING, d)
                            .setValue(net.lal.backrooms.fisher_mill.CrawlHoleBlock.PAPER, paper), flags);
                    return q;
                }
            }
        }
        return null;
    }

    /** One section in this many has a patch of flickering wallpaper (a way through to the Parking Lot). */
    public static int FLICKER_RARITY = 4;

    /** One section in this many has a camp somewhere in it. */
    public static int CAMP_RARITY = 24;

    /** Plain wallpaper, three high. */
    private static boolean papered(ServerLevel level, BlockPos w) {
        for (int k = 0; k < 3; k++) {
            Block b = level.getBlockState(w.above(k)).getBlock();
            if (!BackroomsMod.WALLPAPERS.contains(b) && !BackroomsMod.BASEBOARDS.contains(b)) return false;
        }
        return true;
    }

    /** Kept bare: something the plan has put on the wall is there. */
    private static boolean kept(Layout L, BlockPos p) { return L.spots != null && L.spots.kept(p.getX() - L.origin.getX(), p.getZ() - L.origin.getZ()); }

    /** Bare carpet with nothing on it, and headroom. */
    private static boolean open(ServerLevel level, BlockPos p) {
        return level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir() && level.getBlockState(p.below()).is(BackroomsMod.LEVEL0_CARPET);
    }

    /**
     * Frames every doorway with door-frame blocks: jambs either side, a head above, and
     * corners where they meet. A doorway is an opening 1 or 2 wide and 2 or 3 high in a
     * wall, with wallpaper above it and on both sides, and open floor in front and behind.
     * Read from the blocks themselves, so it also finds doorways cut along section seams.
     */
    private static void frameDoorways(ServerLevel level, Layout L, int flags) {
        BlockPos o = L.origin;
        int[][] open = new int[SIZE + 2][SIZE + 2];          // air above the floor, per column (-1 = not floor)
        for (int x = -1; x <= SIZE; x++)
            for (int z = -1; z <= SIZE; z++) {
                int a = 0;
                boolean edge = x < 0 || z < 0 || x >= SIZE || z >= SIZE;
                // just outside the section: only if that chunk's already loaded (reading it would load it, and the whole
                // neighbouring section's chunks with it: that was most of the freeze when a section was built)
                if (edge && level.getChunkSource().getChunkNow((o.getX() + x) >> 4, (o.getZ() + z) >> 4) == null) { open[x + 1][z + 1] = 0; continue; }
                while (a < 5 && level.getBlockState(at(L, x, a + 1, z)).isAir()) a++;
                open[x + 1][z + 1] = a;
            }
        java.util.function.BiFunction<Integer, Integer, Integer> air = (x, z) -> open[x + 1][z + 1];
        java.util.function.BiPredicate<Integer, Integer> isDoor = (x, z) -> {
            int a = air.apply(x, z);
            return (a == 2 || a == 3) && BackroomsMod.isWallpaper(level.getBlockState(at(L, x, a + 1, z)));
        };
        boolean[][] done = new boolean[SIZE][SIZE];
        for (int axis = 0; axis < 2; axis++) {
            // axis 0: the wall runs along x (open to the north and south); axis 1: along z
            Direction along = axis == 0 ? Direction.EAST : Direction.SOUTH;
            for (int x = 0; x < SIZE; x++)
                for (int z = 0; z < SIZE; z++) {
                    if (done[x][z] || L.theirs[x][z] || !isDoor.test(x, z)) continue;
                    int px = x - along.getStepX(), pz = z - along.getStepZ();
                    if (air.apply(px, pz) != 0) continue;                         // start of a run: wall before it
                    List<int[]> run = new ArrayList<>();
                    int cx = x, cz = z, h = 0;
                    while (cx < SIZE && cz < SIZE && isDoor.test(cx, cz) && run.size() <= 2) {
                        int sideA = air.apply(cx - along.getStepZ(), cz - along.getStepX());
                        int sideB = air.apply(cx + along.getStepZ(), cz + along.getStepX());
                        if (sideA < 2 || sideB < 2) break;                        // must open onto floor both ways
                        run.add(new int[]{cx, cz});
                        h = Math.max(h, air.apply(cx, cz));
                        cx += along.getStepX();
                        cz += along.getStepZ();
                    }
                    if (run.isEmpty() || run.size() > 2 || air.apply(cx, cz) != 0) continue;   // too wide, or no wall after
                    int[] j0 = {px, pz}, j1 = {cx, cz};
                    boolean ok = true;
                    for (int[] j : new int[][]{j0, j1}) {
                        if (level.getChunkSource().getChunkNow((o.getX() + j[0]) >> 4, (o.getZ() + j[1]) >> 4) == null) { ok = false; break; }
                        for (int dy = 1; dy <= h + 1 && ok; dy++) ok = BackroomsMod.isWallpaper(level.getBlockState(at(L, j[0], dy, j[1])));
                    }
                    for (int[] c : run) ok &= BackroomsMod.isWallpaper(level.getBlockState(at(L, c[0], h + 1, c[1])));
                    if (!ok) continue;
                    for (int[] c : run) {
                        if (c[0] < SIZE && c[1] < SIZE) done[c[0]][c[1]] = true;
                        DoorFrameBlock frame = frameFor(L, c[0], c[1]);
                        level.setBlock(at(L, c[0], h + 1, c[1]), frame.frame(DoorFrameBlock.Part.HEAD, along, h + 1, ceilAt(L, c[0], c[1])), flags);
                    }
                    for (int[] j : new int[][]{j0, j1}) {
                        Direction toward = j == j0 ? along : along.getOpposite();
                        DoorFrameBlock frame = frameFor(L, j[0], j[1]);
                        int ceil = ceilAt(L, j[0], j[1]);
                        for (int dy = 1; dy <= h; dy++)
                            level.setBlock(at(L, j[0], dy, j[1]), frame.frame(DoorFrameBlock.Part.JAMB, toward, dy, ceil), flags);
                        level.setBlock(at(L, j[0], h + 1, j[1]), frame.frame(DoorFrameBlock.Part.CORNER, toward, h + 1, ceil), flags);
                    }
                }
        }
    }

    private static DoorFrameBlock frameFor(Layout L, int x, int z) {
        int cx = Math.max(0, Math.min(SIZE - 1, x)), cz = Math.max(0, Math.min(SIZE - 1, z));
        return (DoorFrameBlock) BackroomsMod.DOOR_FRAMES.get(L.paperAt(cx, cz));
    }

    private static int ceilAt(Layout L, int x, int z) {
        return L.ceil[Math.max(0, Math.min(SIZE - 1, x))][Math.max(0, Math.min(SIZE - 1, z))];
    }

    /**
     * Opens the pitfalls: each hole drops {@link #PIT_DEPTH} blocks (less if the world
     * isn't that deep) down a shaft of damp concrete into the dark. Where there isn't room
     * for a real drop, the floor is left whole.
     */
    private static void digPitfalls(ServerLevel level, Layout L, int flags) {
        if (L.floorIndex > 0) {
            dropHoles(level, L, flags);
            return;
        }
        int floor = L.origin.getY();
        int depth = Math.min(PIT_DEPTH, floor - level.getMinY() - 2);
        if (depth < 10) return;
        BlockState air = Blocks.AIR.defaultBlockState(), wall = BackroomsMod.PITFALL_WALL.defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = 0; x < SIZE; x++)
            for (int z = 0; z < SIZE; z++) {
                if (!L.pit[x][z]) continue;
                for (int y = floor - depth; y <= floor; y++) set(level, p.set(L.origin.getX() + x, y, L.origin.getZ() + z), air, flags);
                boolean deep = L.deepPit != null && x >= L.deepPit[0] && x <= L.deepPit[0] + 1 && z >= L.deepPit[1] && z <= L.deepPit[1] + 1;
                set(level, p.set(L.origin.getX() + x, floor - depth - 1, L.origin.getZ() + z), deep ? air : wall, flags);        // the bottomless one has no bottom
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++) {
                        int nx = x + dx, nz = z + dz;
                        if ((dx == 0 && dz == 0) || (nx >= 0 && nz >= 0 && nx < SIZE && nz < SIZE && L.pit[nx][nz])) continue;
                        for (int y = floor - depth - 1; y <= floor - 1; y++)
                            set(level, p.set(L.origin.getX() + nx, y, L.origin.getZ() + nz), wall, flags);
                    }
            }
        if (L.deepPit != null) net.lal.backrooms.studio.StudioLinks.deepPit(level, L.origin.getX() + L.deepPit[0], L.origin.getZ() + L.deepPit[1], floor - depth - 1);
    }

    /**
     * On an upper floor, a pit is a hole through the floor into the room underneath: cut down through the floor and the ceiling
     * below until it opens into that room. Where there's no room under it (a wall, or a floor not built yet) the floor stays whole.
     */
    private static void dropHoles(ServerLevel level, Layout L, int flags) {
        int floor = L.origin.getY();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = 0; x < SIZE; x++)
            for (int z = 0; z < SIZE; z++) {
                if (!L.pit[x][z]) continue;
                int wx = L.origin.getX() + x, wz = L.origin.getZ() + z, bottom = Integer.MIN_VALUE;
                for (int y = floor - 1; y >= floor - net.lal.backrooms.level0.L0Config.PITCH - 1; y--)
                    if (level.getBlockState(p.set(wx, y, wz)).isAir()) { bottom = y; break; }
                if (bottom == Integer.MIN_VALUE) continue;                         // nothing open underneath: no hole here
                for (int y = bottom + 1; y <= floor; y++) {
                    BlockState was = level.getBlockState(p.set(wx, y, wz));
                    if (!was.hasBlockEntity()) set(level, p, air, flags);
                }
                pitHoles++;
            }
    }

    /** Test hook: how long the last floor took to put into the world. */
    public static long lastPlaceMs;

    /** Test hook: holes cut through to the floor below. */
    public static int pitHoles;

    /** About one wall-side spot in this many gets an outlet. */
    private static final int OUTLET_RARITY = 140;

    /**
     * Now and then, an outlet low on a wall: on a baseboard, facing an open spot on bare
     * carpet, never two close together. Also drops any outlet just outside the section
     * whose wall was opened up by a doorway into this one.
     */
    private static void placeOutlets(ServerLevel level, Layout L, int flags) {
        BlockState outlet = BackroomsMod.WALL_OUTLET.defaultBlockState();
        java.util.Random r = net.lal.backrooms.level0.L0Dice.in(level.getSeed(), L.origin, 83001);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int y = L.origin.getY() + 1;
        List<BlockPos> placed = new ArrayList<>();
        for (int x = 1; x < SIZE - 1; x++)
            for (int z = 1; z < SIZE - 1; z++) {
                p.set(L.origin.getX() + x, y, L.origin.getZ() + z);
                if (!level.getBlockState(p).isAir() || !level.getBlockState(p.below()).is(BackroomsMod.LEVEL0_CARPET) || kept(L, p)) continue;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockState wall = level.getBlockState(p.relative(d));
                    if (!BackroomsMod.BASEBOARDS.contains(wall.getBlock()) || r.nextInt(OUTLET_RARITY) != 0) continue;
                    if (sparse(L, p, r, L0Config.get().openFixtures)) continue;
                    BlockPos here = p.immutable();
                    if (placed.stream().anyMatch(q -> q.distManhattan(here) < 6)) break;
                    level.setBlock(here, outlet.setValue(OutletBlock.FACING, d.getOpposite())
                            .setValue(OutletBlock.LOOSE, forceLooseOutlets || r.nextInt(OutletBlock.LOOSE_RARITY) == 0), flags);
                    placed.add(here);
                    break;
                }
            }
        placeSwitchesAndThermostats(level, L, flags, r, placed);
        // fixtures in a neighbouring section whose wall just became our doorway
        for (int k = -1; k <= SIZE; k++)
            for (int[] c : new int[][]{{-1, k}, {SIZE, k}, {k, -1}, {k, SIZE}})
                for (int dy = 0; dy <= 1; dy++) {
                    p.set(L.origin.getX() + c[0], y + dy, L.origin.getZ() + c[1]);
                    if (level.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4) == null) break;   // not built yet: nothing there to fix
                    BlockState st = level.getBlockState(p);
                    if (WallFixtureBlock.isFixture(st) && !st.canSurvive(level, p)) level.setBlock(p, Blocks.AIR.defaultBlockState(), flags);
                }
    }

    /** About one doorway side in this many gets a light switch; about one wall spot in this many a thermostat. */
    private static final int SWITCH_RARITY = 6, THERMOSTAT_RARITY = 1500;

    /**
     * Light switches go at switch height beside an opening in the wall they're on (the
     * side of a doorway); thermostats, rarely, anywhere along a wall a little higher up.
     * Neither goes right above an outlet, and none crowd each other.
     */
    private static void placeSwitchesAndThermostats(ServerLevel level, Layout L, int flags, java.util.Random r, List<BlockPos> outlets) {
        BlockState sw = BackroomsMod.LIGHT_SWITCH.defaultBlockState(), th = BackroomsMod.THERMOSTAT.defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int y = L.origin.getY() + 1;
        List<BlockPos> switches = new ArrayList<>(), thermostats = new ArrayList<>();
        for (int x = 1; x < SIZE - 1; x++)
            for (int z = 1; z < SIZE - 1; z++) {
                p.set(L.origin.getX() + x, y, L.origin.getZ() + z);
                if (!level.getBlockState(p).isAir() || !level.getBlockState(p.above()).isAir()
                        || !level.getBlockState(p.below()).is(BackroomsMod.LEVEL0_CARPET)) continue;
                BlockPos foot = p.immutable(), at = foot.above();
                if (outlets.contains(foot)) continue;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    if (!BackroomsMod.isWallpaper(level.getBlockState(at.relative(d)))
                            || !BackroomsMod.isWallpaper(level.getBlockState(foot.relative(d)))) continue;
                    // a doorway right beside us in this same wall?
                    boolean besideDoor = false;
                    for (Direction side : new Direction[]{d.getClockWise(), d.getCounterClockWise()}) {
                        BlockPos next = foot.relative(side);
                        if (level.getBlockState(next).isAir() && level.getBlockState(next.relative(d)).isAir()
                                && level.getBlockState(next.relative(d).above()).isAir()) besideDoor = true;
                    }
                    if (besideDoor && r.nextInt(SWITCH_RARITY) == 0 && !sparse(L, p, r, L0Config.get().openFixtures) && switches.stream().noneMatch(q -> q.distManhattan(at) < 12)) {
                        BlockPos put = at;                                            // in the open space, now and then a block too high
                        if (L.openFloor[x][z] && r.nextInt(Math.max(1, L0Config.get().openWrongHeight)) == 0 && level.getBlockState(at.above()).isAir()
                                && BackroomsMod.WALLPAPERS.contains(level.getBlockState(at.above().relative(d)).getBlock())) put = at.above();
                        level.setBlock(put, sw.setValue(WallFixtureBlock.FACING, d.getOpposite())
                                .setValue(LightSwitchBlock.WIRED, r.nextFloat() < LightSwitchBlock.WIRED_CHANCE), flags);
                        switches.add(at);
                        break;
                    }
                    if (!besideDoor && r.nextInt(THERMOSTAT_RARITY) == 0 && thermostats.stream().noneMatch(q -> q.distManhattan(at) < 40)
                            && switches.stream().noneMatch(q -> q.distManhattan(at) < 3)) {
                        level.setBlock(at, th.setValue(WallFixtureBlock.FACING, d.getOpposite()), flags);
                        thermostats.add(at);
                        break;
                    }
                }
            }
    }

    /** Whether to leave this spot bare because it's in the open space, which keeps only {@code share} of such things. */
    private static boolean sparse(Layout L, BlockPos p, java.util.Random r, double share) {
        int x = p.getX() - L.origin.getX(), z = p.getZ() - L.origin.getZ();
        return x >= 0 && z >= 0 && x < SIZE && z < SIZE && L.openFloor[x][z] && r.nextDouble() >= share;
    }

    private static void set(ServerLevel level, BlockPos pos, BlockState state, int flags) {
        if (placing && !level.isOutsideBuildHeight(pos)) {
            int cx = pos.getX() >> 4, cz = pos.getZ() >> 4;
            if (chunk == null || chunk.getLevel() != level || chunk.getPos().x() != cx || chunk.getPos().z() != cz) chunk = level.getChunk(cx, cz);
            if (chunk.getBlockState(pos) == state) return;
        } else if (level.getBlockState(pos) == state) return;
        level.setBlock(pos, state, flags);
    }
}
