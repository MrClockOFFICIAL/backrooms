package net.lal.backrooms.pools;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level94.DecorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Builds the poolrooms dimension: endless, one main floor with partial floors over and under it (old ground: five levels), a 64-block cell of one level at a time,
 * around wherever anyone is. Three white levels at the top, two blue levels far below.
 *
 * <p>Everything is worked out per column, from the coordinates alone ({@link #column}): which area this
 * is (each 128-block region of each level is one area), and so where the floor is, the ceiling, the
 * water. So cells and levels join up without seams, and a stairwell, a ladder or a waterfall between two
 * levels is the same whichever level is built first. The whole dimension starts out solid tile (white
 * above, dark blue below), and the builder carves it out.
 *
 * <p>The white areas: bright pool halls (square pillars, pools, arched outlets), arched tunnels (long
 * flooded tile tunnels, arch after arch), round-pillar halls (wading water among tall round columns,
 * sunlight from above), wavy terraces (cream tiers and pools under a layered, wavy ceiling), shaft rooms
 * (tall rooms round a deep pool, a ladder up to the level above), a dark waterpark (checkered floors,
 * lagoons, hot tubs, mushroom and rock fountains, slides), a giant atrium (two levels tall, walled in lit
 * balcony windows, a slide tower in its great pool) and lit-window corridors (narrow, flooded, round
 * glowing windows down one wall). The blue ones: deep night pools (narrow walkways between pools eight
 * deep, lit from the bottom), drowned halls (water to just under the ceiling, a few islands), the blue
 * grotto (rough caves of tile, glowing pools) and the blue cathedral (vaulted halls, a shaft of light).
 */
public final class PoolBuilder {
    public static final int CELL = 64, REGION = 128, LEVELS = 5;
    /** The new main floor (the Deep Poolrooms' redesign): one level of its own, at the old top level's walking height so an old cell and a new one meet at the same height. */
    public static final int MAIN = 5;
    /** The partial floors under the new main floor: a second layer of columns, carved after it ({@link DeckFloors}). It has no unit of its own: it is part of the main floor's cell. */
    public static final int LOWER = 6;
    /** Each level's walkway (feet) height: three white levels, then two blue ones. */
    public static final int[] WALK = {160, 136, 112, 80, 52, 160, 139};
    /** The areas. */
    public static final int BRIGHT = 0, TUNNELS = 1, PILLARS = 2, TERRACES = 3, SHAFTS = 4, WATERPARK = 5, ATRIUM = 6, WINDOWS = 7,
            DEEP = 8, DROWNED = 9, GROTTO = 10, CATHEDRAL = 11;
    public static final String[] AREA_NAMES = {"bright_halls", "arched_tunnels", "pillar_halls", "wavy_terraces", "shaft_rooms", "dark_waterpark", "giant_atrium",
            "window_corridors", "deep_night_pools", "drowned_halls", "blue_grotto", "blue_cathedral"};
    public static final String[] AREA_TITLES = {"the Bright Pool Halls", "the Arched Tunnels", "the Round-Pillar Halls", "the Wavy Terraces", "the Shaft Rooms",
            "the Dark Waterpark", "the Giant Atrium", "the Lit-Window Corridors", "the Deep Night Pools", "the Drowned Halls", "the Blue Grotto", "the Blue Cathedral"};
    private static final int FLAGS = Block.UPDATE_CLIENTS;

    private final ServerLevel level;
    private final long seed;
    private final Deque<Runnable> work = new ArrayDeque<>();
    private boolean busy;
    private int ci, cj, cl;
    /** What's been built, for tests. */
    public int unitsBuilt, stairs, ladders, waterfalls, drains, slides, fittings, exits, baskets;
    /** The stains put down (for tests). */
    public final List<BlockPos> stains = new ArrayList<>();
    /** The main floor's plans, a region each, and which region of each square of regions has the manhole. */
    final java.util.Map<Long, DeckFloors.Plan> plans = new java.util.HashMap<>();
    final java.util.Map<Long, int[]> manholes = new java.util.HashMap<>();
    public final int[] areaUnits = new int[AREA_NAMES.length];
    public final List<BlockPos> stairSpots = new ArrayList<>(), ladderSpots = new ArrayList<>(), waterfallSpots = new ArrayList<>(), drainSpots = new ArrayList<>(),
            slideSpots = new ArrayList<>(), exitSpots = new ArrayList<>(), fittingSpots = new ArrayList<>(), basketSpots = new ArrayList<>();

    /** The stack of floors this is one of, which one, what it is like, and how far over the main floor's height it is built (0 and null: the poolrooms from before the floors). */
    final Stack stack;
    public final int floor, dy;
    public final Floors.Kind kind;
    /** What is put before a region's key in what is written down. */
    final String tag;

    public PoolBuilder(ServerLevel level, long seed) {
        this(level, seed, null, -1);
    }

    PoolBuilder(ServerLevel level, long seed, Stack stack, int floor) {
        this.level = level;
        this.seed = seed;
        this.stack = stack;
        this.floor = floor;
        dy = stack == null ? 0 : Floors.rise(stack.count, floor);
        kind = stack == null ? null : stack.kinds[floor];
        tag = stack == null ? "" : "f" + dy + "|";
    }

    /** What its floors are laid with, where nothing says otherwise. */
    BlockState floorTile() {
        return (kind == Floors.Kind.LOWER ? PoolStyle.POOL_FLOOR : PoolStyle.TILE).defaultBlockState();
    }

    /** Whether the way out, in one region of 64, is on this floor. */
    boolean hasExit() {
        return kind == null || kind == Floors.Kind.MAIN;
    }

    public ServerLevel level() {
        return level;
    }

    public static boolean blue(int L) {
        return L >= 3 && L < LEVELS;
    }

    /** The heights this builder may write to, for a level. */
    private int low(int L) {
        return stack == null ? bandBottom(L) : kind == Floors.Kind.DEEP ? WALK[MAIN] - 63 : WALK[MAIN] - 16;
    }

    private int high(int L) {
        return stack == null ? bandTop(L) : floor == 0 ? WALK[MAIN] + 45 : WALK[MAIN] + Floors.HIGHEST;
    }

    public static int bandBottom(int L) {
        return L >= MAIN ? WALK[MAIN] - 100 : WALK[L] - (blue(L) ? 10 : 7);
    }

    public static int bandTop(int L) {
        return L == LOWER ? WALK[MAIN] - 2 : L == MAIN ? WALK[MAIN] + 45 : WALK[L] + (blue(L) ? 19 : 16);
    }

    /** Which level a height is in (the nearest). */
    public static int levelOf(double y) {
        int best = 0;
        for (int L = 1; L < LEVELS; L++) if (Math.abs(y - WALK[L]) < Math.abs(y - WALK[best])) best = L;
        return best;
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

    /** Smooth value noise, 0..1, at (x, z) / scale. */
    double noise(double x, double z, double scale, int salt) {
        double fx = x / scale, fz = z / scale;
        int gx = (int) Math.floor(fx), gz = (int) Math.floor(fz);
        double tx = fx - gx, tz = fz - gz;
        tx = tx * tx * (3 - 2 * tx);
        tz = tz * tz * (3 - 2 * tz);
        double a = unit(gx, gz, salt), b = unit(gx + 1, gz, salt), c = unit(gx, gz + 1, salt), d = unit(gx + 1, gz + 1, salt);
        return (a * (1 - tx) + b * tx) * (1 - tz) + (c * (1 - tx) + d * tx) * tz;
    }

    private final java.util.Map<Long, Integer> seals = new java.util.HashMap<>();

    /** Which sides of this cell meet a cell that was built the old way (1 west, 2 east, 4 north, 8 south): the new floor shuts those sides with a wall and one doorway. */
    int sealMask(int i, int j) {
        return seals.computeIfAbsent(((long) i << 32) ^ (j & 0xFFFFFFFFL), k -> {
            Poolrooms.Data d = Poolrooms.Data.get(level);
            return (d.isOld(i - 1, j) ? 1 : 0) | (d.isOld(i + 1, j) ? 2 : 0) | (d.isOld(i, j - 1) ? 4 : 0) | (d.isOld(i, j + 1) ? 8 : 0);
        });
    }

    // ------------------------------------------------------------------ which floor plan

    /** The window a maze's room is looking through while its columns are worked out, or null. */
    MazeRooms.Window window;
    private final java.util.Map<Long, Integer> versions = new java.util.HashMap<>();
    private final java.util.Map<Long, Integer> opens = new java.util.HashMap<>();
    private final java.util.Map<Long, MazeRooms> mazes = new java.util.HashMap<>();
    private String versionsFor = "";

    long seed() {
        return seed;
    }

    private static long key(int i, int j) {
        return ((long) i << 32) ^ (j & 0xFFFFFFFFL);
    }

    /** How a cell was built, or will be: 1 the old five levels, 2 the open main floor, 3 the maze (with its open regions). */
    int version(int i, int j) {
        String now = PoolConfig.get().layout;
        if (!now.equals(versionsFor)) {
            versions.clear();
            versionsFor = now;
        }
        return versions.computeIfAbsent(key(i, j), k -> {
            int v = real(i, j);
            return stack == null ? Math.min(v, 3) : v == 4 ? 3 : Math.min(v, 2);              // (3: a maze like this one; less: ground from before it)
        });
    }

    /** The same, by its own number: 4 the six floors, and to those the maze of one floor (3) is ground from before. */
    int real(int i, int j) {
        return Poolrooms.Data.get(level).version(i, j);
    }

    void forgetVersion(int i, int j) {
        versions.remove(key(i, j));
    }

    /**
     * Whether a region is one big open space among the mazes: -1 it isn't, {@link GreatHalls#STYLES} it is one the way its zone always was, else a great pool hall and its style. Written down for
     * it and those round it as soon as one of them is planned, so a changed config never shuts a door (as 0, 1, or "g" and the style).
     */
    private int openAs(int rx, int rz) {
        return opens.computeIfAbsent(key(rx, rz), k -> {
            String s = Poolrooms.Data.get(level).find("o|" + tag + rx + "|" + rz + "|");
            if (s != null) return s.equals("0") ? -1 : s.equals("1") ? GreatHalls.STYLES : s.charAt(1) - '0';
            // built, and nothing written down: a maze always is, so it was open, from before the great halls
            Poolrooms.Data d = Poolrooms.Data.get(level);
            if (stack == null && wasOpen(d, rx, rz)) return GreatHalls.STYLES;
            if (!PoolMaze.open(seed, rx, rz, this::couldOpen)) return -1;
            if (stack == null) for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) if ((i | j) != 0 && wasOpen(d, rx + i, rz + j)) return -1;      // (one from before, chosen by an older config)
            return ordinary(DeckLayout.rolled(this, rx, rz)) ? GreatHalls.style(unit(rx, rz, 712)) : GreatHalls.STYLES;
        });
    }

    /** Whether a region was settled as open before now: written down so, or built and nothing written down. */
    private static boolean wasOpen(Poolrooms.Data d, int rx, int rz) {
        String s = d.find("o|" + rx + "|" + rz + "|");
        if (s != null) return !s.equals("0");
        for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) if (d.isMaze(rx * 2 + i, rz * 2 + j)) return true;
        return false;
    }

    boolean open(int rx, int rz) {
        return openAs(rx, rz) >= 0;
    }

    /** The style of a region that is a great pool hall, or -1. */
    int great(int rx, int rz) {
        int o = openAs(rx, rz);
        return o < GreatHalls.STYLES ? o : -1;
    }

    /** For tests: the style and height of a region's great pool hall, or null. */
    public int[] greatAt(int rx, int rz) {
        int g = great(rx, rz);
        return g < 0 ? null : new int[]{g, GreatHalls.height(this, rx, rz)};
    }

    /** Written down as soon as anything of the region or of a maze beside it is built. */
    void note(int rx, int rz) {
        Poolrooms.Data d = Poolrooms.Data.get(level);
        if (stack != null) stack.note(rx, rz);
        String k = "o|" + tag + rx + "|" + rz + "|";
        if (d.find(k) != null) return;
        int o = openAs(rx, rz);
        d.write(k + (o < 0 ? "0" : o == GreatHalls.STYLES ? "1" : "g" + o));
    }

    /** A zone that is a maze, or a great pool hall if it is open. */
    private static boolean ordinary(int zone) {
        return switch (zone) {
            case DeckLayout.HALL, DeckLayout.FLOOD, DeckLayout.COURT, DeckLayout.TUNNEL, DeckLayout.VAULT, DeckLayout.TERRACE, DeckLayout.FOREST, DeckLayout.BASINS -> true;
            default -> false;
        };
    }

    private boolean couldOpen(int rx, int rz) {
        if (rx == 0 && rz == 0) return false;                                              // where you come in
        if (stack != null) {
            if (PoolMaze.roll(seed, rx, rz, 0x0BE6L) >= Floors.LARGE[kind.ordinal()]) return false;
            for (Stack.Feature f : stack.of(rx, rz)) if (f.on(floor) && !f.type.small()) return false;      // (an area needs its walls, and passages to it)
        }
        double u = PoolMaze.roll(seed, rx, rz, 0x0BE5L);
        boolean could = switch (DeckLayout.rolled(this, rx, rz)) {
            case DeckLayout.LAP, DeckLayout.DRAINED, DeckLayout.LANE, DeckLayout.CHILDREN, DeckLayout.WAVE, DeckLayout.INFINITY -> true;      // (they are nothing without their size)
            case DeckLayout.CHANNELS -> u < 0.35;
            case DeckLayout.LIGHT, DeckLayout.NARROW, DeckLayout.CORRIDOR, DeckLayout.BATH, DeckLayout.MINT -> false;
            default -> u < PoolConfig.get().maze.openHalls;
        };
        if (!could) return false;
        for (int i = rx * 2 - 2; i < rx * 2 + 4; i++) for (int j = rz * 2 - 2; j < rz * 2 + 4; j++) if (version(i, j) < 3) return false;
        return true;
    }

    /** Whether any of a region is maze. */
    boolean mazeRegion(int rx, int rz) {
        if (version(rx * 2, rz * 2) < 3 && version(rx * 2 + 1, rz * 2) < 3 && version(rx * 2, rz * 2 + 1) < 3 && version(rx * 2 + 1, rz * 2 + 1) < 3) return false;
        return !open(rx, rz);
    }

    boolean inMaze(int x, int z) {
        return version(cellOf(x), cellOf(z)) >= 3 && !open(Math.floorDiv(x, REGION), Math.floorDiv(z, REGION));
    }

    /** Whether a column is on a wall line of the maze: not a pillar or the like inside a room. */
    private boolean mazeWall(int x, int z) {
        return inMaze(x, z) && maze(Math.floorDiv(x, REGION), Math.floorDiv(z, REGION)).wallLine(x, z);
    }

    MazeRooms maze(int rx, int rz) {
        MazeRooms m = mazes.get(key(rx, rz));
        if (m == null) {
            if (mazes.size() > 48) mazes.clear();
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) note(rx + i, rz + j);
            mazes.put(key(rx, rz), m = MazeRooms.make(this, rx, rz));
        }
        return m;
    }

    /** The room of the maze a column is in, or null: a passage, or not the maze. */
    PoolMaze.Space spaceAt(int x, int z) {
        return inMaze(x, z) ? maze(Math.floorDiv(x, REGION), Math.floorDiv(z, REGION)).space(x, z) : null;
    }

    /** Which lower floor someone is on ({@link DeckFloors#under}), or 0: down in the diving bell's pool is still the main floor's. */
    int under(int x, double y, int z) {
        PoolMaze.Space s = y > WALK[MAIN] - 16 ? spaceAt(x, z) : null;
        return s != null && s.kind == PoolMaze.Kind.DIVING_BELL ? 0 : DeckFloors.under(this, x, y, z);
    }

    /** Which loop a place in the maze has ({@link PoolSounds#SPACES}), or -1: its family's own, or not the maze. */
    int ambience(int x, int y, int z) {
        if (!inMaze(x, z)) return -1;
        if (stack != null) {
            Stack.Feature f = stack.within(x, y + dy, z);
            String own = f == null ? null : f.type.sound();
            if (own != null) return PoolSounds.space(own);
        }
        MazeRooms m = maze(Math.floorDiv(x, REGION), Math.floorDiv(z, REGION));
        PoolMaze.Space s = m.space(x, z);
        if (s == null) {
            int k = m.maze.run[(x - m.x0) >> 2][(z - m.z0) >> 2];
            PoolMaze.Way w = k > 0 ? m.maze.runs.get(k - 1).way() : null;
            return PoolSounds.space(w == PoolMaze.Way.CULVERT || w == PoolMaze.Way.SWIM ? "culvert" : w == PoolMaze.Way.CATWALK ? "pumps" : "tight");
        }
        String n = switch (s.kind) {
            case SHOWERS, SHOWER_HALL -> "showers";
            case PUMPS -> "pumps";
            case PUMP_HEART -> "pump_heart";
            case CISTERN -> y < WALK[MAIN] - 1 ? "cistern" : "tight";
            case MIRROR_POOL -> y < WALK[MAIN] - 1 ? "mirror" : "tight";
            case TUBE_MAZE -> y < WALK[MAIN] - 1 ? "tubes" : "tight";
            case OVERFLOW -> "overflow";
            case STEAM -> "steam";
            case QUIET_ROOM -> "quiet";
            case DRAIN_CHAPEL -> "chapel";
            case VIEWING_GALLERY, DIVING_BELL -> "gallery";
            case TILE_STORE, LOST_PROPERTY, GUARD_OFFICE -> "dry";
            case NURSERY -> "nursery";
            case LOCKERS, CUBICLES, LOCKER_LABYRINTH, CLOCK_ROOM, ROPE_ROOM, ENDLESS_BENCH, CLOSET, VESTIBULE -> "hush";
            case STAIRWELL, PLUNGE, FLOODED_STAIR, JUNCTION -> "tight";
            default -> null;
        };
        if (kind != null && (n == null || n.equals("tight")) && (kind == Floors.Kind.UNDERCROFT || kind == Floors.Kind.DEEP)) n = kind == Floors.Kind.DEEP ? "deep" : "undercroft";
        return n == null ? -1 : PoolSounds.space(n);
    }

    /** The fog of a place in the maze: 2 dark (the areas below the main floor), 5 steam, or 0. */
    int tint(int x, int y, int z) {
        if (stack != null) {
            Stack.Feature f = stack.within(x, y + dy, z);
            if (f != null) return f.type == Ways.HAMMAM || f.type == Ways.GREENHOUSE ? 7 : f.top != f.bottom && !f.type.joins() ? 6 : 0;
        }
        PoolMaze.Space s = spaceAt(x, z);
        return s == null ? 0 : s.kind == PoolMaze.Kind.STEAM ? 5 : s.kind.below() && y < WALK[MAIN] - 4 ? 2 : 0;
    }

    /** What a place in the maze is called, if it has a name of its own. */
    public String placeName(int x, int z) {
        PoolMaze.Space s = spaceAt(x, z);
        if (s == null) return null;
        return s.kind.unique() ? s.kind.title : switch (s.kind) {
            case SHOWERS -> "the showers";
            case LOCKERS -> "the locker rows";
            case CUBICLES -> "the changing cubicles";
            case STAIRWELL -> "a stairwell";
            case PUMPS -> "a pump room";
            case PLUNGE -> "a plunge closet";
            case VESTIBULE -> "a vestibule";
            case JUNCTION -> "a crossing";
            case GREAT -> DeckLayout.title(maze(Math.floorDiv(x, REGION), Math.floorDiv(z, REGION)).windows[s.id].zone());
            default -> {                                                               // (a room is of the family its own window looks into, not always its region's)
                MazeRooms.Window w = maze(Math.floorDiv(x, REGION), Math.floorDiv(z, REGION)).windows[s.id];
                yield w == null ? null : DeckLayout.title(w.zone());
            }
        };
    }

    /** For tests: what is in a region of the maze. */
    public MazeThings thingsOf(int rx, int rz) {
        return maze(rx, rz).things();
    }

    /** For tests: the plan of a region of the maze, or null if it is not one. */
    public PoolMaze mazeOf(int rx, int rz) {
        return mazeRegion(rx, rz) ? maze(rx, rz).maze : null;
    }

    /** Whether the second column is in a cell built with an older floor plan than the first's: never written into. */
    private boolean older(int x, int z, int nx, int nz) {
        int i = cellOf(nx), j = cellOf(nz);
        return (i != cellOf(x) || j != cellOf(z)) && (version(i, j) < version(cellOf(x), cellOf(z)) || real(i, j) != real(cellOf(x), cellOf(z)));
    }

    // ------------------------------------------------------------------ which area

    private int rawArea(int L, int rx, int rz) {
        if (L == 0 && rx == 0 && rz == 0) return BRIGHT;                           // where you come in
        if (blue(L)) return DEEP + (int) Math.floorMod(hash(rx, rz, 100 + L), 4);
        int[] white = {BRIGHT, TUNNELS, PILLARS, TERRACES, SHAFTS, WATERPARK, ATRIUM, WINDOWS, BRIGHT, PILLARS};
        int a = white[(int) Math.floorMod(hash(rx, rz, 100 + L), white.length)];
        if (a == ATRIUM && (L == 0 || rawArea(L - 1, rx, rz) == ATRIUM)) a = PILLARS;   // an atrium takes the level above too
        return a;
    }

    /** The area at a spot on a level (the level above an atrium is the atrium too: its upper half). */
    public int area(int L, int x, int z) {
        if (L == MAIN) return DeckLayout.area(this, x, z);
        int rx = Math.floorDiv(x, REGION), rz = Math.floorDiv(z, REGION);
        if (L < 2 && rawArea(L + 1, rx, rz) == ATRIUM) return ATRIUM;
        return rawArea(L, rx, rz);
    }

    /** Whether this level's column here is the top half of the atrium on the level below. */
    private boolean atriumAbove(int L, int x, int z) {
        return L < 2 && rawArea(L + 1, Math.floorDiv(x, REGION), Math.floorDiv(z, REGION)) == ATRIUM;
    }

    // ------------------------------------------------------------------ one column

    /** A column of one level: solid, carved (floor, ceiling, water, and what they're made of), or left to the level below. */
    public static final class Col {
        public static final int SOLID = 0, OPEN = 1, SKIP = 2;
        public int kind = OPEN, floor, ceil, water = Integer.MIN_VALUE, fallLo, fallHi = Integer.MIN_VALUE;
        public BlockState fm, cm, wm;
        /** A window set into a solid wall column (facing the open space beside it) from winLo to winHi blocks over that space's floor, or null. */
        public BlockState win;
        public int winLo, winHi;
        public boolean noFloor, noCeil;
        /** A second floor hung in this column: its top block's y (or {@link #NO_MID}), how many blocks thick, and of what. */
        public static final int NO_MID = Integer.MIN_VALUE;
        public int mid = NO_MID, thick = 1;
        public BlockState midm;
        /** Below this height the walls are dark tile (a deep basin). */
        public int dark = Integer.MIN_VALUE;
        /** Part of a stairwell, a basin, a walkway's stair...: its drops are meant. */
        public boolean built;
        /** A stair block set on the floor (one half-step up toward a floor a block higher next to it), or null. */
        public BlockState step;
        /** An upside-down stair set just under the ceiling (a half-step where the ceiling drops by a block next to it), or null: it rounds a tube's vault. */
        public BlockState bevel;
        /** An unseen glow block this many blocks under the ceiling (0: none), so a skylight reaches the floor. */
        public int glowDrop;
        /** A shaped block (a round column's piece) that fills this solid column from the floor to the ceiling of the open space round it, or null. */
        public BlockState post;
        /** A thin slab standing in this open column from finLo up to the ceiling (a vault's rib), or null. */
        public BlockState fin;
        public int finLo;
        /** A tunnel's vaulted ceiling: how many columns out from the middle (-1: none), which radius, toward the middle, the springline. */
        public int vaultD = -1, vaultR, vaultBase;
        public Direction vaultFace;

        boolean open(int y) {
            return kind == OPEN && y > floor && y < ceil;
        }
    }

    private BlockState base(int L) {
        return (blue(L) ? BackroomsMod.DARK_POOL_TILE : BackroomsMod.POOL_TILE).defaultBlockState();
    }

    private Col solid() {
        Col c = new Col();
        c.kind = Col.SOLID;
        return c;
    }

    private Col open(int L, int floor, int ceil, int water) {
        Col c = new Col();
        c.floor = floor;
        c.ceil = ceil;
        c.water = water;
        c.fm = c.cm = c.wm = base(L);
        return c;
    }

    /** The gateways where regions meet: short corridors through the border, every 32 blocks, lined up with the tunnels. */
    private boolean gate(int x, int z) {
        int lx = Math.floorMod(x, REGION), lz = Math.floorMod(z, REGION);
        boolean nearX = lx < 10 || lx >= REGION - 10, nearZ = lz < 10 || lz >= REGION - 10;
        int mz = Math.floorMod(z, 32), mx = Math.floorMod(x, 32);
        return nearX && mz >= 6 && mz <= 9 || nearZ && mx >= 6 && mx <= 9;
    }

    public Col column(int L, int x, int z) {
        if (L == MAIN) return DeckLayout.column(this, x, z);
        if (L == LOWER) return DeckLayout.steps(this, DeckFloors.lower(this, x, z), x, z);
        int W = WALK[L];
        Col t = transition(L, x, z);
        if (t != null) return t;
        if (atriumAbove(L, x, z) && !gate(x, z)) {
            Col c = new Col();
            c.kind = Col.SKIP;
            return c;
        }
        if (gate(x, z)) {
            Col c = open(L, W - 1, W + 5, Integer.MIN_VALUE);
            if (area(L, x, z) == ATRIUM || atriumAbove(L, x, z)) c.cm = PoolBlocks.TILE_GLOW.defaultBlockState();
            return c;
        }
        return switch (rawArea(L, Math.floorDiv(x, REGION), Math.floorDiv(z, REGION))) {
            case BRIGHT -> bright(L, x, z);
            case TUNNELS -> tunnels(L, x, z);
            case PILLARS -> pillars(L, x, z);
            case TERRACES -> terraces(L, x, z);
            case SHAFTS -> shafts(L, x, z);
            case WATERPARK -> waterpark(L, x, z);
            case ATRIUM -> atrium(L, x, z);
            case WINDOWS -> windows(L, x, z);
            case DEEP -> deep(L, x, z);
            case DROWNED -> drowned(L, x, z);
            case GROTTO -> grotto(L, x, z);
            default -> cathedral(L, x, z);
        };
    }

    private Col bright(int L, int x, int z) {
        int W = WALK[L];
        if (Math.floorMod(x, 12) < 2 && Math.floorMod(z, 12) < 2) return solid();
        if (wallBetween(L, x, z, 12, 2, 5, 6, 82)) return solid();               // walls between many of the piers, doorways in most
        boolean pool = noise(x, z, 10, 1) > 0.56;
        Col c = open(L, pool ? W - 4 : W - 1, W + 6, pool ? W - 1 : Integer.MIN_VALUE);
        if (Math.floorMod(x, 6) == 3 && Math.floorMod(z, 6) == 3) c.cm = BackroomsMod.POOL_LIGHT.defaultBlockState();
        return c;
    }

    private Col tunnels(int L, int x, int z) {
        int W = WALK[L];
        int dz = Math.abs(Math.floorMod(z, 16) - 8), dx = Math.abs(Math.floorMod(x, 16) - 8);
        int d = Math.min(dx, dz);
        if (d > 3) return solid();
        boolean alongX = dz <= dx;
        int along = alongX ? x : z;
        boolean junction = dx <= 3 && dz <= 3;
        boolean ring = Math.floorMod(along, 6) == 0;                              // the arch rings
        boolean deeper = unit(Math.floorDiv(along, 24), (alongX ? z : x) / 16, 2) < 0.3;
        Col c = open(L, deeper ? W - 3 : W - 1, W + 7, deeper ? W - 1 : W);
        if (!junction) {                                                           // a smooth half-round vault over the walkway
            int off = alongX ? Math.floorMod(z, 16) - 8 : Math.floorMod(x, 16) - 8;
            c.vaultD = d;
            c.vaultR = ring ? 1 : 0;
            c.vaultBase = W + 3;
            c.vaultFace = alongX ? (off > 0 ? Direction.NORTH : Direction.SOUTH) : (off > 0 ? Direction.WEST : Direction.EAST);
        }
        if (d == 0 && Math.floorMod(along, 12) == 6) c.cm = BackroomsMod.POOL_LIGHT.defaultBlockState();
        return c;
    }

    private Col pillars(int L, int x, int z) {
        int W = WALK[L];
        double px = Math.floorMod(x, 12) - 5.5, pz = Math.floorMod(z, 12) - 5.5;
        if (px * px + pz * pz <= 5.3) return solid();
        if (wallBetween(L, x, z, 24, 1, 10, 13, 86)) return solid();             // and walls closing the halls off, now and then
        Col c = open(L, W - 2, W + 11, W - 1);
        if (Math.floorMod(x, 24) >= 10 && Math.floorMod(x, 24) <= 13 && Math.floorMod(z, 24) >= 10 && Math.floorMod(z, 24) <= 13
                || Math.floorMod(x, 12) == 0 && Math.floorMod(z, 12) == 6)
            c.cm = PoolBlocks.TILE_GLOW.defaultBlockState();                     // sunlight, from somewhere above
        return c;
    }

    private Col terraces(int L, int x, int z) {
        int W = WALK[L];
        if (noise(x, z, 18, 3) > 0.8) return solid();
        double v = Math.sin(x * 0.07 + 1.3 * Math.sin(z * 0.05)) + 0.6 * Math.sin(z * 0.09 + x * 0.02);
        int k = v < -0.6 ? -1 : v < 0 ? 0 : v < 0.7 ? 1 : 2;
        int ceil = W + 9 + 2 * (int) Math.floor((Math.sin(x * 0.06 + z * 0.025) + 1) * 1.5);
        Col c = k < 0 ? open(L, W - 3, ceil, W - 1) : open(L, W - 1 + k, ceil, Integer.MIN_VALUE);
        c.fm = c.cm = c.wm = PoolBlocks.TILE_CREAM.defaultBlockState();
        if (Math.floorMod(x * 3 + z * 7, 19) == 0) c.cm = PoolBlocks.TILE_GLOW.defaultBlockState();
        return c;
    }

    private Col shafts(int L, int x, int z) {
        int W = WALK[L];
        int mx = Math.floorMod(x, 20), mz = Math.floorMod(z, 16);
        boolean wallX = mx < 2, wallZ = mz < 2;
        if (wallX || wallZ) {
            if (wallX && !wallZ && (mz == 7 || mz == 8) || wallZ && !wallX && (mx == 9 || mx == 10)) return open(L, W - 1, W + 3, Integer.MIN_VALUE);
            return solid();
        }
        boolean pool = mx >= 5 && mx <= 14 && mz >= 4 && mz <= 11;
        Col c = open(L, pool ? W - 6 : W - 1, W + 15, pool ? W - 1 : Integer.MIN_VALUE);
        if ((mx == 9 || mx == 10) && (mz == 7 || mz == 8) || (mx == 3 || mx == 16) && (mz == 3 || mz == 12)) c.cm = BackroomsMod.POOL_LIGHT.defaultBlockState();
        if (pool && (mx == 5 || mx == 14 || mz == 4 || mz == 11) && Math.floorMod(mx + mz, 3) == 0) c.fm = PoolBlocks.BLUE_GLOW.defaultBlockState();
        return c;
    }

    private Col waterpark(int L, int x, int z) {
        int W = WALK[L];
        if (Math.floorMod(x, 16) < 2 && Math.floorMod(z, 16) < 2 || wallBetween(L, x, z, 16, 2, 7, 9, 90)) {
            Col c = solid();
            return c;
        }
        double tx = Math.floorMod(x, 24) - 12 - (unit(Math.floorDiv(x, 24), Math.floorDiv(z, 24), 4) - 0.5) * 6;
        double tz = Math.floorMod(z, 24) - 12 - (unit(Math.floorDiv(x, 24), Math.floorDiv(z, 24), 5) - 0.5) * 6;
        boolean tub = tx * tx + tz * tz <= 7;
        boolean lagoon = noise(x, z, 14, 6) > 0.62;
        Col c = tub || lagoon ? open(L, W - 3, W + 8, W - 1) : open(L, W - 1, W + 8, Integer.MIN_VALUE);
        c.fm = tub || lagoon ? BackroomsMod.POOL_TILE.defaultBlockState() : PoolBlocks.CHECKER.defaultBlockState();
        c.wm = PoolBlocks.TILE_MINT.defaultBlockState();
        if (Math.floorMod(x, 16) == 8 && Math.floorMod(z, 16) == 8) c.cm = PoolBlocks.TILE_GLOW.defaultBlockState();
        if ((tub || lagoon) && Math.floorMod(x * 5 + z, 7) == 0) c.fm = PoolBlocks.BLUE_GLOW.defaultBlockState();
        return c;
    }

    private Col atrium(int L, int x, int z) {
        int W = WALK[L];
        int lx = Math.floorMod(x, REGION), lz = Math.floorMod(z, REGION);
        int e = Math.min(Math.min(lx, lz), Math.min(REGION - 1 - lx, REGION - 1 - lz));
        if (e < 3) {
            Col c = solid();
            c.wm = atriumWall(L, x, z);
            return c;
        }
        int ceil = WALK[L - 1] + 12;
        if (gate(x, z)) ceil = WALK[L - 1] - 2;                                  // under the balconies (the level above's gateways)
        boolean pool = e >= 8;
        Col c = pool ? open(L, W - 4, ceil, W - 1) : open(L, W - 1, ceil, Integer.MIN_VALUE);
        c.wm = atriumWall(L, x, z);
        if (Math.floorMod(x, 10) == 5 && Math.floorMod(z, 10) == 5) c.cm = PoolBlocks.TILE_GLOW.defaultBlockState();
        return c;
    }

    /** The atrium's walls: plain white tile (dark tile in the blue levels); no windows. */
    private static BlockState atriumWall(int L, int x, int z) {
        return (blue(L) ? BackroomsMod.DARK_POOL_TILE : BackroomsMod.POOL_TILE).defaultBlockState();
    }

    private Col windows(int L, int x, int z) {
        int W = WALK[L];
        int mz = Math.floorMod(z, 16), mx = Math.floorMod(x, 32);
        boolean corridor = mz >= 7 && mz <= 9, cross = mx >= 7 && mx <= 9;
        if (!corridor && !cross) return solid();
        Col c = open(L, W - 3, W + 4, W - 1);
        c.wm = PoolBlocks.TILE_MINT.defaultBlockState();
        return c;
    }

    private Col deep(int L, int x, int z) {
        int W = WALK[L];
        int mx = Math.floorMod(x, 16), mz = Math.floorMod(z, 16);
        if (mx < 3 && mz < 3) return solid();
        if (wallBetween(L, x, z, 16, 2, 7, 9, 70)) return solid();             // walls between many of the pillars, gaps in some
        boolean walk = mx >= 7 && mx <= 9 || mz >= 7 && mz <= 9;
        Col c = walk ? open(L, W - 1, W + 9, Integer.MIN_VALUE) : open(L, W - 9, W + 9, W - 1);
        if (!walk && Math.floorMod(x + z, 5) == 0) c.fm = PoolBlocks.BLUE_GLOW.defaultBlockState();
        return c;
    }

    /**
     * Whether (x, z) is in a wall run between two pillars of a grid (pillars every `step`, `thick` wide): about half the
     * runs are walled, and most of those keep a doorway at g0..g1 (the lane down the middle) so it closes in without shutting off.
     */
    private boolean wallBetween(int L, int x, int z, int step, int thick, int g0, int g1, int salt) {
        int mx = Math.floorMod(x, step), mz = Math.floorMod(z, step), ci = Math.floorDiv(x, step), cj = Math.floorDiv(z, step);
        if (mz < thick && mx >= thick && unit(ci, cj, salt + L) < 0.5 && !(mx >= g0 && mx <= g1 && unit(ci, cj, salt + 2 + L) < 0.7)) return true;
        return mx < thick && mz >= thick && unit(ci, cj, salt + 1 + L) < 0.5 && !(mz >= g0 && mz <= g1 && unit(ci, cj, salt + 3 + L) < 0.7);
    }

    private Col drowned(int L, int x, int z) {
        int W = WALK[L];
        if (noise(x, z, 9, 7) > 0.7) return solid();
        if (wallBetween(L, x, z, 12, 1, 5, 7, 74)) return solid();             // and straight drowned walls, broken here and there
        boolean island = noise(x, z, 11, 8) > 0.66;
        Col c = island ? open(L, W + 4, W + 9, Integer.MIN_VALUE) : open(L, W - 1, W + 6, W + 4);
        if (Math.floorMod(x, 8) == 4 && Math.floorMod(z, 8) == 4) c.cm = PoolBlocks.BLUE_GLOW.defaultBlockState();
        if (!island && Math.floorMod(x * 3 + z * 5, 11) == 0) c.fm = PoolBlocks.BLUE_GLOW.defaultBlockState();
        return c;
    }

    private Col grotto(int L, int x, int z) {
        int W = WALK[L];
        double v = noise(x, z, 11, 9), u = noise(x, z, 6, 10);
        if (v < 0.3) {
            Col c = solid();
            c.wm = PoolBlocks.GROTTO.defaultBlockState();
            return c;
        }
        boolean pool = u < 0.3;
        Col c = pool ? open(L, W - 4, W + 6 + (int) (v * 7), W - 1) : open(L, W - 1 + (int) (u * 3), W + 6 + (int) (v * 7), Integer.MIN_VALUE);
        c.fm = pool && Math.floorMod(x * 7 + z * 3, 2) == 0 ? PoolBlocks.BLUE_GLOW.defaultBlockState() : PoolBlocks.GROTTO.defaultBlockState();
        c.cm = c.wm = PoolBlocks.GROTTO.defaultBlockState();
        return c;
    }

    private Col cathedral(int L, int x, int z) {
        int W = WALK[L];
        int mx = Math.floorMod(x, 20), mz = Math.floorMod(z, 20);
        if (mx < 3 && mz < 3 || wallBetween(L, x, z, 20, 2, 10, 12, 78)) {       // the piers, and walls between many of them
            Col c = solid();
            c.wm = PoolBlocks.TILE_BLUE.defaultBlockState();
            return c;
        }
        double a = Math.abs(mx - 11) / 9.0, b = Math.abs(mz - 11) / 9.0;
        int ceil = W + 9 + (int) Math.round(9 * (1 - Math.pow(Math.max(a, b), 2)));
        int lx = Math.floorMod(x, REGION), lz = Math.floorMod(z, REGION);
        boolean shaft = Math.abs(lx - 64) <= 1 && Math.abs(lz - 64) <= 1;
        boolean lane = mx >= 10 && mx <= 12;
        Col c = lane ? open(L, W - 2, ceil, W - 1) : open(L, W - 1, ceil, Integer.MIN_VALUE);
        c.wm = c.cm = PoolBlocks.TILE_BLUE.defaultBlockState();
        if (mx >= 10 && mx <= 12 && mz >= 10 && mz <= 12) c.cm = PoolBlocks.BLUE_GLOW.defaultBlockState();     // a lamp in each vault's crown
        if (lane && Math.floorMod(z, 4) == 0) c.fm = PoolBlocks.BLUE_GLOW.defaultBlockState();
        if (shaft) {                                                             // the single shaft of light, from far above
            c.ceil = bandTop(L);
            c.cm = PoolBlocks.TILE_GLOW.defaultBlockState();
        }
        return c;
    }

    // ------------------------------------------------------------------ the ways between levels

    /** The level pairs a stairwell or a waterfall joins: the upper of each pair. */
    private static boolean joined(int upper) {
        return upper == 0 || upper == 1 || upper == 3;
    }

    /** The stairwell (a 7 x 7 spiral) from level u down to u+1 in this cell, as its corner; or null. */
    public int[] stair(int i, int j, int u) {
        if (!joined(u) || unit(i, j, 20 + u) > 0.6) return null;
        for (int t = 0; t < 12; t++) {
            int x = i * CELL + 10 + (int) Math.floorMod(hash(i, j, 30 + u * 13 + t), CELL - 24), z = j * CELL + 10 + (int) Math.floorMod(hash(i, j, 31 + u * 13 + t), CELL - 24);
            Col a = areaColumn(u, x + 3, z + 3), b = areaColumn(u + 1, x + 3, z + 3);
            if (a.kind == Col.OPEN && b.kind == Col.OPEN && a.water == Integer.MIN_VALUE && b.water == Integer.MIN_VALUE) return new int[]{x, z};
        }
        return null;
    }

    /** A waterfall from level u's pool down into u+1's, in this cell; or null. */
    public int[] waterfall(int i, int j, int u) {
        if (!joined(u) || unit(i, j, 40 + u) > 0.55) return null;
        for (int t = 0; t < 24; t++) {
            int x = i * CELL + 4 + (int) Math.floorMod(hash(i, j, 50 + u * 29 + t), CELL - 8), z = j * CELL + 4 + (int) Math.floorMod(hash(i, j, 51 + u * 29 + t), CELL - 8);
            Col a = areaColumn(u, x, z), b = areaColumn(u + 1, x, z);
            if (a.kind == Col.OPEN && b.kind == Col.OPEN && a.water != Integer.MIN_VALUE && b.water != Integer.MIN_VALUE && b.ceil < bandTop(u + 1) + 1) return new int[]{x, z};
        }
        return null;
    }

    /** A shaft room's ladder up to the level above (or, from the top level, out through a manhole), as its column; or null. */
    public int[] ladder(int L, int x, int z) {
        if (area(L, x, z) != SHAFTS) return null;
        int rx = Math.floorDiv(x, 20), rz = Math.floorDiv(z, 16);
        int lx = rx * 20 + 2, lz = rz * 16 + 13;
        if (L == 0) return unit(rx, rz, 60) < 0.25 ? new int[]{lx, lz} : null;
        if (blue(L - 1) || unit(rx, rz, 61 + L) > 0.6) return null;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                Col up = areaColumn(L - 1, lx + dx, lz + dz);
                if (up.kind != Col.OPEN || up.water != Integer.MIN_VALUE || up.floor != WALK[L - 1] - 1) return null;
            }
        return new int[]{lx, lz};
    }

    /** The column ignoring the ways between levels (for planning them). */
    private Col areaColumn(int L, int x, int z) {
        if (atriumAbove(L, x, z) && !gate(x, z)) {
            Col c = new Col();
            c.kind = Col.SKIP;
            return c;
        }
        if (gate(x, z)) return open(L, WALK[L] - 1, WALK[L] + 5, Integer.MIN_VALUE);
        return switch (rawArea(L, Math.floorDiv(x, REGION), Math.floorDiv(z, REGION))) {
            case BRIGHT -> bright(L, x, z);
            case TUNNELS -> tunnels(L, x, z);
            case PILLARS -> pillars(L, x, z);
            case TERRACES -> terraces(L, x, z);
            case SHAFTS -> shafts(L, x, z);
            case WATERPARK -> waterpark(L, x, z);
            case ATRIUM -> atrium(L, x, z);
            case WINDOWS -> windows(L, x, z);
            case DEEP -> deep(L, x, z);
            case DROWNED -> drowned(L, x, z);
            case GROTTO -> grotto(L, x, z);
            default -> cathedral(L, x, z);
        };
    }

    /** The overrides the ways between levels make to a column, or null. */
    private Col transition(int L, int x, int z) {
        int i = Math.floorDiv(x, CELL), j = Math.floorDiv(z, CELL);
        // a stairwell: on its lower level, a tall open shaft round a solid core (the steps go in later); on the upper, left open to it
        for (int u : new int[]{L - 1, L}) {
            if (u < 0 || u >= LEVELS - 1) continue;
            int[] s = stair(i, j, u);
            if (s == null) continue;
            int lx = x - s[0], lz = z - s[1];
            boolean in = lx >= 0 && lx < 7 && lz >= 0 && lz < 7, core = lx >= 2 && lx <= 4 && lz >= 2 && lz <= 4;
            boolean apron = lx >= -2 && lx < 9 && lz >= -2 && lz < 9;
            if (in && core) return solid();
            if (in) {
                if (L == u) {
                    Col c = new Col();
                    c.kind = Col.SKIP;
                    return c;
                }
                return open(L, WALK[L] - 1, WALK[u] + 5, Integer.MIN_VALUE);
            }
            if (apron) return open(L, WALK[L] - 1, WALK[L] + 5, Integer.MIN_VALUE);
        }
        // a waterfall: the upper pool's water runs down a shaft into the lower pool
        for (int u : new int[]{L - 1, L}) {
            if (u < 0 || u >= LEVELS - 1) continue;
            int[] f = waterfall(i, j, u);
            if (f == null || f[0] != x || f[1] != z) continue;
            Col up = areaColumn(u, x, z), lo = areaColumn(u + 1, x, z);
            if (L == u) {                                                        // the upper pool, open (and full) down through the slab
                Col c = open(L, lo.ceil - 1, up.ceil, up.water);
                c.noFloor = true;
                c.fm = up.fm;
                c.cm = up.cm;
                return c;
            }
            Col c = open(L, lo.floor, lo.ceil, lo.water);                        // the lower: falling water from the ceiling to the pool
            c.fm = lo.fm;
            c.noCeil = true;
            c.fallLo = lo.water + 1;
            c.fallHi = lo.ceil;
            return c;
        }
        // a ladder: from a shaft room up through the slab to the level above (or a manhole, from the top level)
        int[] lad = ladder(L, x, z);
        if (lad != null && lad[0] == x && lad[1] == z) {
            Col c = open(L, WALK[L] - 1, L == 0 ? bandTop(0) : WALK[L - 1], Integer.MIN_VALUE);
            if (L == 0) c.cm = PoolBlocks.MANHOLE.defaultBlockState();
            else c.noCeil = true;
            return c;
        }
        if (L + 1 < LEVELS) {
            int[] below = ladder(L + 1, x, z);
            if (below != null && below[0] == x && below[1] == z) {
                Col c = new Col();
                c.kind = Col.SKIP;
                return c;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ building, a cell of a level at a time

    public boolean busy() {
        return busy;
    }

    public int[] current() {
        return busy ? new int[]{ci, cj, cl} : null;
    }

    public void start(int i, int j, int L) {
        work.clear();
        ci = i;
        cj = j;
        cl = L;
        busy = true;
        if (L == MAIN)                                                       // a world made before the dimension was made taller has no tile above y 192 in its old chunks
            for (int sx = 0; sx < CELL; sx += 16)
                for (int sz = 0; sz < CELL; sz += 16) {
                    final int x0 = i * CELL + sx, z0 = j * CELL + sz;
                    work.add(() -> solidify(x0, z0, low(MAIN) + dy, high(MAIN) + dy));
                }
        for (int sx = 0; sx < CELL; sx += 16)
            for (int sz = 0; sz < CELL; sz += 16) {
                final int x0 = i * CELL + sx, z0 = j * CELL + sz;
                work.add(() -> carve(L, x0, z0, 16));
            }
        if (L == MAIN) {                                                     // the floor under it, if this region has one, then the ways between them (fittings come in stage 6)
            if (DeckFloors.planAt(this, i * CELL, j * CELL).lower != DeckFloors.NONE)
                for (int sx = 0; sx < CELL; sx += 16)
                    for (int sz = 0; sz < CELL; sz += 16) {
                        final int x0 = i * CELL + sx, z0 = j * CELL + sz;
                        work.add(() -> carve(LOWER, x0, z0, 16));
                    }
            work.add(() -> DeckFloors.things(this, i, j));
            if (stack != null)
                for (int sx = 0; sx < CELL; sx += 16)
                    for (int sz = 0; sz < CELL; sz += 16) {
                        final int x0 = i * CELL + sx, z0 = j * CELL + sz;
                        work.add(() -> stack.build(this, floor, x0, z0));
                    }
            return;
        }
        work.add(() -> features(i, j, L));
        work.add(() -> fittings(i, j, L));
    }

    public boolean run(long nanos) {
        long until = System.nanoTime() + nanos;
        while (!work.isEmpty() && System.nanoTime() < until) work.poll().run();
        if (busy && work.isEmpty()) {
            busy = false;
            unitsBuilt++;
            areaUnits[area(cl, ci * CELL + CELL / 2, cj * CELL + CELL / 2)]++;
            resendLight(ci * CELL - 16, cj * CELL - 16, (ci + 1) * CELL + 16, (cj + 1) * CELL + 16);
            return true;
        }
        return false;
    }

    /**
     * The 16 x 16 chunk column at (x0, z0), between y lo and hi: if it was made before the dimension grew (nothing but air above the old top at y 192, or below y 0), fills the
     * missing part with tile, as the flat generator does in new chunks (dark tile below y 96, white above).
     */
    private void solidify(int x0, int z0, int lo, int hi) {
        BlockState dark = BackroomsMod.DARK_POOL_TILE.defaultBlockState(), white = BackroomsMod.POOL_TILE.defaultBlockState();
        int[][] spans = {{Math.max(lo, 192), hi}, {lo, Math.min(hi, -1)}};
        for (int[] s : spans) {
            if (s[0] > s[1]) continue;
            if (!level.getBlockState(new BlockPos(x0 + 8, s[1], z0 + 8)).isAir()) continue;          // already tile: a chunk made after the change
            for (int x = x0; x < x0 + 16; x++)
                for (int z = z0; z < z0 + 16; z++)
                    for (int y = s[0]; y <= s[1]; y++) level.setBlock(new BlockPos(x, y, z), y < 96 ? dark : white, FLAGS);
        }
    }

    public void build(int i, int j, int L) {
        start(i, j, L);
        run(Long.MAX_VALUE / 4);
    }

    void put(int x, int y, int z, BlockState s) {
        set(x, y, z, s);
    }

    private void set(int x, int y, int z, BlockState s) {
        if (stack != null) {
            if (Floors.lamp(s) && !(kind == Floors.Kind.DEEP && s.is(PoolBlocks.BLUE_GLOW)) && unit(x >> 3, z >> 3, 720) >= Floors.LAMPS[kind.ordinal()]) s = s.is(BackroomsMod.POOL_GLOW) ? Blocks.AIR.defaultBlockState() : PoolStyle.TILE.defaultBlockState();
            s = Floors.skin(kind, s);
        }
        level.setBlock(new BlockPos(x, y + dy, z), s, FLAGS);
    }

    private BlockState get(int x, int y, int z) {
        return level.getBlockState(new BlockPos(x, y + dy, z));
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

    /** Carves a square of columns: air, water, the floor and ceiling in their materials, and the walls round it skinned in this area's. */
    private void carve(int L, int x0, int z0, int n) {
        BlockState air = Blocks.AIR.defaultBlockState(), water = Blocks.WATER.defaultBlockState();
        BlockState falling = stack != null ? FloorBlocks.fall(FloorBlocks.Fall.Part.COLUMN) : Blocks.WATER.defaultBlockState().setValue(BlockStateProperties.LEVEL, 8);
        BlockState def = base(L);
        int lo = low(L), hi = high(L);
        for (int x = x0; x < x0 + n; x++)
            for (int z = z0; z < z0 + n; z++) {
                Col c = column(L, x, z);
                if (c.kind != Col.OPEN) {
                    if (c.kind == Col.SOLID && c.post != null) {
                        int y0 = Integer.MAX_VALUE, y1 = Integer.MIN_VALUE;
                        for (Direction d : Direction.Plane.HORIZONTAL) {
                            Col nb = column(L, x + d.getStepX(), z + d.getStepZ());
                            if (nb.kind == Col.OPEN) {
                                y0 = Math.min(y0, nb.floor + 1);
                                y1 = Math.max(y1, nb.ceil - 1);
                            }
                        }
                        for (int y = Math.max(lo, y0); y <= Math.min(hi, y1); y++) set(x, y, z, c.post);
                        continue;
                    }
                    if (c.kind == Col.SOLID && c.wm != null) {                    // a wall: skinned where it faces something open
                        boolean mazeWall = L == MAIN && mazeWall(x, z);           // (between two places of the maze: a room's own material wins over a passage's)
                        BlockState plain = PoolStyle.TILE.defaultBlockState();
                        for (int pass = 0; pass < (mazeWall ? 3 : 1); pass++) for (Direction d : Direction.Plane.HORIZONTAL) {
                            int nx = x + d.getStepX(), nz = z + d.getStepZ();
                            Col nb = column(L, nx, nz);
                            if (nb.kind != Col.OPEN) continue;
                            int rank = !mazeWall || spaceAt(nx, nz) == null ? 0 : nb.wm == null || nb.wm == plain ? 1 : 2;      // (a passage's, a plain room's, a special room's)
                            if (rank != pass) continue;
                            BlockState skin = mazeWall && nb.wm != null && (rank == 2 || c.wm == plain) ? nb.wm : c.wm;
                            for (int y = Math.max(lo, nb.floor + 1); y < Math.min(hi + 1, nb.ceil); y++)
                                set(x, y, z, c.win != null && y >= nb.floor + c.winLo && y <= nb.floor + c.winHi ? c.win.setValue(PoolStyle.FACE, d) : skin);
                        }
                    }
                    continue;
                }
                for (int y = c.floor + 1; y < c.ceil; y++) {
                    BlockState s = y <= c.water ? water : y >= c.fallLo && y < c.fallHi ? falling : air;
                    set(x, y, z, s);
                }
                if (c.step != null) set(x, c.floor + 1, z, c.step);
                if (c.bevel != null && c.ceil - 1 > c.floor + 3) set(x, c.ceil - 1, z, c.bevel);
                if (c.glowDrop > 0 && c.ceil - c.glowDrop > c.floor + 1 && c.ceil - c.glowDrop > c.water) set(x, c.ceil - c.glowDrop, z, BackroomsMod.POOL_GLOW.defaultBlockState());
                if (!c.noFloor && c.fm != null) set(x, c.floor, z, kind == Floors.Kind.DEEP && c.water > c.floor + 1 && Math.floorMod(x, 7) == 3 && Math.floorMod(z, 7) == 3
                        && PoolStyle.fullTile(c.fm) ? PoolBlocks.BLUE_GLOW.defaultBlockState() : c.fm);   // (the Deep's only real light is under its water)
                if (c.mid != Col.NO_MID) for (int k = 0; k < c.thick; k++) set(x, c.mid - k, z, c.midm);
                if (!c.noCeil && c.cm != null) set(x, c.ceil, z, c.cm);
                if (c.fin != null)
                    for (int y = Math.max(c.floor + 1, c.finLo); y < c.ceil; y++) set(x, y, z, c.fin.setValue(BlockStateProperties.WATERLOGGED, y <= c.water));
                if (c.vaultD >= 0)                                                 // the vault: tile above the curve, smooth pieces along it
                    for (int dy = 0; dy < 4; dy++) {
                        int k = VaultBlock.classify(c.vaultR, c.vaultD, dy);
                        if (k >= 0 && c.vaultD == 0 && c.cm != null && c.cm != c.wm && VaultBlock.classify(c.vaultR, 0, dy + 1) > 0) {
                            set(x, c.vaultBase + dy, z, c.cm);                       // a lamp in the crown: down in the curve, where you can see it
                            continue;
                        }
                        if (k > 0) set(x, c.vaultBase + dy, z, c.wm);
                        else if (k == 0) set(x, c.vaultBase + dy, z, PoolBlocks.VAULT.defaultBlockState()
                                .setValue(VaultBlock.FACING, c.vaultFace).setValue(VaultBlock.PIECE, VaultBlock.piece(c.vaultR, c.vaultD, dy)));
                    }
                // the walls of this column's space, where its neighbours are solid: in this area's material
                if (c.wm == def && c.fm == def) continue;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    Col nb = column(L, x + d.getStepX(), z + d.getStepZ());
                    if (nb.kind == Col.SKIP) continue;
                    if (L == MAIN && nb.kind == Col.SOLID && mazeWall(x + d.getStepX(), z + d.getStepZ())) continue;      // (it skins itself)
                    if (L >= MAIN && older(x, z, x + d.getStepX(), z + d.getStepZ())) continue;   // (never write into a cell made the old way)
                    boolean over = stack != null && (cellOf(x + d.getStepX()) != cellOf(x) || cellOf(z + d.getStepZ()) != cellOf(z));
                    for (int y = Math.max(c.floor, lo); y <= Math.min(c.ceil, hi); y++)
                        if (!(over && skinned(L, x + d.getStepX(), z + d.getStepZ(), y, nb.kind == Col.SOLID && nb.wm != null)) && !(nb.kind == Col.SOLID && nb.post != null) && !(nb.kind == Col.SOLID && nb.win != null && y > c.floor + nb.winLo - 1 && y <= c.floor + nb.winHi) && !nb.open(y) && !(nb.kind == Col.OPEN && (y == nb.floor || y == nb.ceil))) set(x + d.getStepX(), y, z + d.getStepZ(), y < c.dark ? BackroomsMod.DARK_POOL_TILE.defaultBlockState() : c.dark != Integer.MIN_VALUE ? c.wm : y <= c.water ? c.fm : c.wm);   // (never the neighbour's own floor and ceiling blocks)
                }
            }
    }

    /** Whether a wall in the next cell gets its skin from its own cell at this height (from itself, or from what is open beside it there): then it is left alone, so that it looks the same
     *  whichever of the two cells is built first. */
    private boolean skinned(int L, int x, int z, int y, boolean itself) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int ox = x + d.getStepX(), oz = z + d.getStepZ();
            Col o = column(L, ox, oz);
            if (o.kind != Col.OPEN) continue;
            if (itself && y > o.floor && y < o.ceil) return true;
            if (cellOf(ox) == cellOf(x) && cellOf(oz) == cellOf(z) && y >= o.floor && y <= o.ceil) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ what goes in: steps, ladders, drains, slides, fountains, chairs

    private void features(int i, int j, int L) {
        int x0 = i * CELL, z0 = j * CELL, W = WALK[L];
        // the spiral stairs: on the lower level of each pair, rising round the core to the level above
        if (L >= 1) {
            int[] s = stair(i, j, L - 1);
            if (s != null) spiral(s[0], s[1], W, WALK[L - 1], L);
        }
        if (L + 1 < LEVELS) {
            int[] s = stair(i, j, L);
            if (s != null) {                                                     // the top of a stairwell: a low tiled wall round the opening
                stairs++;
                stairSpots.add(new BlockPos(s[0], W, s[1]));
                for (int k = -1; k <= 7; k++)
                    for (int[] q : new int[][]{{s[0] + k, s[1] - 1}, {s[0] + k, s[1] + 7}, {s[0] - 1, s[1] + k}, {s[0] + 7, s[1] + k}}) {
                        boolean exit = q[0] == s[0] + 3 && q[1] == s[1] - 1;     // where the steps come out
                        if (!exit && get(q[0], W, q[1]).isAir()) set(q[0], W, q[1], BackroomsMod.POOL_TILE_SLAB.defaultBlockState());
                    }
            }
        }
        // waterfalls (counted on the upper level)
        if (L + 1 < LEVELS) {
            int[] f = waterfall(i, j, L);
            if (f != null) {
                waterfalls++;
                waterfallSpots.add(new BlockPos(f[0], W, f[1]));
            }
        }
        // ladders, in the shaft rooms
        for (int x = x0; x < x0 + CELL; x++)
            for (int z = z0; z < z0 + CELL; z++) {
                int[] lad = ladder(L, x, z);
                if (lad == null || lad[0] != x || lad[1] != z) continue;
                int top = L == 0 ? bandTop(0) - 1 : WALK[L - 1] - 1;
                for (int y = W; y <= top; y++) {
                    if (get(x - 1, y, z).isAir() || !get(x - 1, y, z).getFluidState().isEmpty()) set(x - 1, y, z, BackroomsMod.POOL_TILE.defaultBlockState());
                    set(x, y, z, PoolBlocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST));
                }
                ladders++;
                ladderSpots.add(new BlockPos(x, W, z));
                if (L == 0) {
                    exits++;
                    exitSpots.add(new BlockPos(x, bandTop(0), z));
                }
            }
        // drains in the deep pools (not on the bottom level), a few per cell
        if (L + 1 < LEVELS)
            for (int t = 0; t < 30 && drainsIn(x0, z0, L) < 1; t++) {
                int x = x0 + (int) Math.floorMod(hash(i * 5 + L, j, 70 + t), CELL), z = z0 + (int) Math.floorMod(hash(i, j * 5 + L, 71 + t), CELL);
                Col c = column(L, x, z);
                if (c.kind != Col.OPEN || c.water == Integer.MIN_VALUE || c.water - c.floor < 3) continue;
                set(x, c.floor, z, PoolBlocks.DRAIN.defaultBlockState());
                drains++;
                drainSpots.add(new BlockPos(x, c.floor, z));
            }
        int a = rawArea(L, Math.floorDiv(x0, REGION), Math.floorDiv(z0, REGION));
        if (atriumAbove(L, x0, z0)) a = -1;                                      // the upper half of an atrium: nothing stands in mid-air
        switch (a) {
            case WATERPARK -> waterparkThings(i, j, L);
            case ATRIUM -> {
                if (Math.floorMod(x0, REGION) == 0 && Math.floorMod(z0, REGION) == 0) slideTower(x0 + REGION / 2 - 3, z0 + REGION / 2 - 3, L);
            }
            case SHAFTS -> shaftThings(i, j, L);
            case CATHEDRAL -> {
                if (Math.floorMod(x0, REGION) == 0 && Math.floorMod(z0, REGION) == 0)          // the shaft of light: unseen light blocks down it
                    for (int y = W + 2; y < bandTop(L); y += 3)
                        set(x0 + REGION / 2, y, z0 + REGION / 2, Blocks.LIGHT.defaultBlockState().setValue(BlockStateProperties.LEVEL, 15));
            }
            case BRIGHT, PILLARS -> {
                for (int t = 0; t < 4; t++) {                                     // pool balls, adrift
                    int x = x0 + (int) Math.floorMod(hash(i, j * 3 + L, 80 + t), CELL), z = z0 + (int) Math.floorMod(hash(i * 3 + L, j, 81 + t), CELL);
                    Col c = column(L, x, z);
                    if (c.kind == Col.OPEN && c.water != Integer.MIN_VALUE && get(x, c.water + 1, z).isAir())
                        set(x, c.water + 1, z, (t % 2 == 0 ? PoolBlocks.BALL_RED : PoolBlocks.BALL_BLUE).defaultBlockState());
                }
            }
            default -> {}
        }
    }

    private int drainsIn(int x0, int z0, int L) {
        int n = 0;
        for (BlockPos p : drainSpots) if (p.getX() >= x0 && p.getX() < x0 + CELL && p.getZ() >= z0 && p.getZ() < z0 + CELL && levelOf(p.getY() + 1) == L) n++;
        return n;
    }

    /**
     * A spiral stair up round the stairwell's core: a turn every 16 steps, two wide, the steps' stair
     * blocks facing round the way you climb, solid underneath.
     */
    void spiral(int sx, int sz, int lowW, int highW) {
        spiral(sx, sz, lowW, highW, MAIN);
    }

    private void spiral(int sx, int sz, int lowW, int highW, int L) {
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) for (int h = 0; h < highW - lowW; h++) {
            BlockState s = RoundStair.free(x, z, h, highW - lowW);
            if (s != null) set(sx + x, lowW + h, sz + z, s);
        }
    }

    // ------------------------------------------------------------------ mending the round stairs [ANSWER 24 Dec]

    /** Puts right one block that is still as it was built, if it should be another now (null: nothing there). */
    private int mend(int x, int y, int z, BlockState old, BlockState now) {
        BlockState air = Blocks.AIR.defaultBlockState();
        if (old == null) old = air;
        if (now == null) now = air;
        if (stack != null) { old = Floors.skin(kind, old); now = Floors.skin(kind, now); }
        BlockState is = get(x, y, z);
        if (is.hasProperty(StairBlock.SHAPE)) is = is.setValue(StairBlock.SHAPE, net.minecraft.world.level.block.state.properties.StairsShape.STRAIGHT);      // (stairs join up with what is next to them)
        if (old == now || is != old) return 0;
        set(x, y, z, now);
        return 1;
    }

    private int mend(int sx, int sz, int lowW, int highW) {
        int n = 0;
        for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++) for (int h = 0; h < highW - lowW; h++) {
            BlockState now = RoundStair.free(x, z, h, highW - lowW), old;
            RoundStair.OLD.set(true);
            try { old = RoundStair.free(x, z, h, highW - lowW); } finally { RoundStair.OLD.set(false); }
            n += mend(sx + x, lowW + h, sz + z, old, now);
        }
        return n;
    }

    /** The round stairs of a cell that was built before they were level, made level. How many blocks it changed. */
    int mendStairs(int i, int j, int lv) {
        if (stack != null) return stack.mend(this, floor, i * CELL, j * CELL);
        if (lv != MAIN) {
            int[] s = lv >= 1 && lv < LEVELS ? stair(i, j, lv - 1) : null;
            return s == null ? 0 : mend(s[0], s[1], WALK[lv], WALK[lv - 1]);
        }
        int n = 0, x0 = i * CELL, z0 = j * CELL;
        DeckFloors.Plan p = DeckFloors.planAt(this, x0, z0);
        if (DeckFloors.in(p.well, x0, z0)) n += mend(p.well[0], p.well[1], DeckFloors.LW, WALK[MAIN]);
        if (DeckFloors.in(p.spiral, x0, z0)) {
            n += mend(p.spiral[0], p.spiral[1], WALK[MAIN], DeckFloors.TERRACE_TOP + 1);
            for (int x = 0; x < 7; x++) for (int z = 0; z < 7; z++)                          // (the terrace's floor reaches over what is no longer a step)
                if (!RoundStair.core(x, z) && RoundStair.step(x, z) >= 7 && RoundStair.was(x, z) < 7) n += mend(p.spiral[0] + x, DeckFloors.TERRACE_TOP, p.spiral[1] + z, null, PoolStyle.TILE.defaultBlockState());
        }
        return n;
    }

    /** For {@link Stack#mend}. */
    int mendAt(int x, int y, int z, BlockState old, BlockState now) {
        return mend(x, y, z, old, now);
    }

    static Direction tangent(double ang) {
        double tx = -Math.sin(ang), tz = Math.cos(ang);                         // counter-clockwise round the core, seen from above
        if (Math.abs(tx) > Math.abs(tz)) return tx > 0 ? Direction.EAST : Direction.WEST;
        return tz > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    private void shaftThings(int i, int j, int L) {
        int x0 = i * CELL, z0 = j * CELL, W = WALK[L];
        for (int x = x0; x < x0 + CELL; x++)
            for (int z = z0; z < z0 + CELL; z++) {
                int mx = Math.floorMod(x, 20), mz = Math.floorMod(z, 16);
                if (mz == 13 && (mx == 6 || mx == 9 || mx == 12) && get(x, W, z).isAir())              // deck chairs along the pool
                    set(x, W, z, PoolBlocks.DECK_CHAIR.defaultBlockState().setValue(DecorBlock.FACING, Direction.NORTH));
                if (mz == 3 && mx == 16 && get(x, W, z).isAir())
                    set(x, W, z, PoolBlocks.LIFEGUARD_CHAIR.defaultBlockState().setValue(DecorBlock.FACING, Direction.SOUTH));
            }
    }

    private void waterparkThings(int i, int j, int L) {
        int x0 = i * CELL, z0 = j * CELL, W = WALK[L];
        for (int x = x0; x < x0 + CELL; x++)
            for (int z = z0; z < z0 + CELL; z++) {
                Col c = column(L, x, z);
                if (c.kind != Col.OPEN) continue;
                // hot tubs: jets in the floor
                double tx = Math.floorMod(x, 24) - 12 - (unit(Math.floorDiv(x, 24), Math.floorDiv(z, 24), 4) - 0.5) * 6;
                double tz = Math.floorMod(z, 24) - 12 - (unit(Math.floorDiv(x, 24), Math.floorDiv(z, 24), 5) - 0.5) * 6;
                if (tx * tx + tz * tz <= 7 && Math.floorMod(x + z, 3) == 0 && c.water != Integer.MIN_VALUE) set(x, c.floor, z, PoolBlocks.JET.defaultBlockState());
                // mushroom and rock fountains standing in the lagoons
                if (c.water != Integer.MIN_VALUE && noise(x, z, 14, 6) > 0.7 && unit(x, z, 90) < 0.012)
                    set(x, c.floor + 1, z, (unit(x, z, 91) < 0.5 ? PoolBlocks.MUSHROOM : PoolBlocks.ROCK_FOUNTAIN).defaultBlockState());
            }
        // a slide: a little tower of coloured plastic with the slide's mouth on top
        if (unit(i, j, 92 + L) < 0.6 && L + 1 < LEVELS) {
            for (int t = 0; t < 10; t++) {
                int x = x0 + 6 + (int) Math.floorMod(hash(i, j, 93 + t), CELL - 12), z = z0 + 6 + (int) Math.floorMod(hash(j, i, 94 + t), CELL - 12);
                boolean ok = true;
                for (int dx = 0; dx < 3 && ok; dx++)
                    for (int dz = 0; dz < 3 && ok; dz++) {
                        Col c = column(L, x + dx, z + dz);
                        ok = c.kind == Col.OPEN && c.water == Integer.MIN_VALUE && c.floor == W - 1 && c.ceil >= W + 7;
                    }
                if (!ok) continue;
                slideTower(x, z, L);
                break;
            }
        }
    }

    /** A slide tower: stacked coloured blocks, steps up the side, the slide's mouth on top (it takes you down a level). */
    private void slideTower(int x, int z, int L) {
        int W = WALK[L];
        int h = area(L, x, z) == ATRIUM ? 7 : 4;
        for (int dx = 0; dx < 3; dx++)
            for (int dz = 0; dz < 3; dz++)
                for (int dy = 0; dy < h; dy++)
                    set(x + dx, W + dy, z + dz, PoolBlocks.SLIDES.get((dx + dz + dy) % 4).defaultBlockState());
        set(x + 1, W + h, z + 1, PoolBlocks.SLIDE_MOUTH.defaultBlockState());
        for (int k = 0; k < h; k++)                                              // steps up the north face
            set(x + 1, W + k, z - 1 - (h - 1 - k), BackroomsMod.POOL_TILE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
        slides++;
        slideSpots.add(new BlockPos(x + 1, W + h, z + 1));
    }

    // ------------------------------------------------------------------ the fittings on the walls

    private void fittings(int i, int j, int L) {
        int x0 = i * CELL, z0 = j * CELL, W = WALK[L];
        int a = area(L, x0 + CELL / 2, z0 + CELL / 2);
        for (int x = x0; x < x0 + CELL; x++)
            for (int z = z0; z < z0 + CELL; z++) {
                if (Math.floorMod(x * 3 + z * 7, 5) != 0) continue;
                Col c = column(L, x, z);
                if (c.kind != Col.OPEN || c.floor != W - 1 || c.water != Integer.MIN_VALUE || !get(x, W, z).isAir()) continue;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    // only on a real wall: one the plan says is solid, so it can't be carved away when the next cell over is built
                    if (column(L, x + d.getStepX(), z + d.getStepZ()).kind != Col.SOLID) continue;
                    BlockState wall = get(x + d.getStepX(), W + 1, z + d.getStepZ());
                    if (wall.isAir() || !wall.getFluidState().isEmpty() || !wall.isCollisionShapeFullBlock(level, new BlockPos(x + d.getStepX(), W + 1, z + d.getStepZ()))) continue;
                    if (unit(x * 5 + d.ordinal(), z * 3 + L, 95) > 0.2) continue;
                    double k = unit(x, z * 11 + L + d.ordinal(), 96);
                    Block b;
                    int dy;
                    if (k < 0.12) { b = PoolBlocks.LIFEBUOY; dy = 1; }
                    else if (k < 0.22) { b = unit(x, z, 97) < 0.5 ? PoolBlocks.DEPTH_LOW : PoolBlocks.DEPTH_HIGH; dy = 1; }
                    else if (k < 0.32) { b = PoolBlocks.SHOWER; dy = 1; }
                    else if (k < 0.40) { b = PoolBlocks.DRINKING_FOUNTAIN; dy = 0; }
                    else if (k < 0.47) { b = PoolBlocks.HAND_DRYER; dy = 1; }
                    else if (k < 0.53) { b = PoolBlocks.FIRST_AID; dy = 1; }
                    else if (k < 0.60) { b = PoolBlocks.SPEAKER; dy = 3; }
                    else if (k < 0.67) { b = PoolBlocks.CLOCK; dy = 2; }
                    else if (k < 0.74) { b = PoolBlocks.SKIMMER; dy = 0; }
                    else if (k < 0.82) { b = PoolBlocks.TOWELS; dy = 1; }
                    else if (k < 0.88) { b = PoolBlocks.PUMP_PANEL; dy = 1; }
                    else { b = PoolBlocks.RAIL; dy = 0; }
                    if (a == DEEP || a == DROWNED || a == GROTTO || a == CATHEDRAL) {      // the blue levels: fewer, and only the plainest
                        if (k > 0.3) continue;
                        b = unit(x, z, 98) < 0.5 ? PoolBlocks.RAIL : PoolBlocks.DEPTH_HIGH;
                    }
                    BlockPos wp = new BlockPos(x + d.getStepX(), W + dy, z + d.getStepZ());
                    if (!get(x, W + dy, z).isAir() || !level.getBlockState(wp).isCollisionShapeFullBlock(level, wp)) continue;
                    set(x, W + dy, z, b.defaultBlockState().setValue(DecorBlock.FACING, d.getOpposite()));
                    fittings++;
                    fittingSpots.add(new BlockPos(x, W + dy, z));
                    break;
                }
            }
        // lost property baskets, on dry floor by a wall, one or two a cell
        for (int t = 0, put = 0; t < 40 && put < 2; t++) {
            int x = x0 + (int) Math.floorMod(hash(i * 7 + L, j, 110 + t), CELL), z = z0 + (int) Math.floorMod(hash(i, j * 7 + L, 111 + t), CELL);
            Col c = column(L, x, z);
            if (c.kind != Col.OPEN || c.water != Integer.MIN_VALUE || !get(x, c.floor + 1, z).isAir()) continue;
            boolean wall = false;
            for (Direction d : Direction.Plane.HORIZONTAL) if (column(L, x + d.getStepX(), z + d.getStepZ()).kind == Col.SOLID) wall = true;
            if (!wall) continue;
            set(x, c.floor + 1, z, PoolBlocks.LOST_PROPERTY.defaultBlockState());
            baskets++;
            basketSpots.add(new BlockPos(x, c.floor + 1, z));
            put++;
        }
        // the lit-window corridors: big round glowing windows down the north wall
        if (a == WINDOWS)
            for (int x = x0; x < x0 + CELL; x++)
                for (int z = z0; z < z0 + CELL; z++) {
                    if (Math.floorMod(z, 16) != 6) continue;
                    int cx = Math.floorMod(x, 8) - 4;
                    for (int y = W - 1; y <= W + 3; y++) {
                        double cy = y - (W + 1);
                        boolean faces = get(x, y, z + 1).isAir() || !get(x, y, z + 1).getFluidState().isEmpty();
                        if (cx * cx + cy * cy <= 4.5 && faces && !get(x, y, z).isAir()) set(x, y, z, PoolBlocks.TILE_GLOW.defaultBlockState());
                    }
                    if (Math.floorMod(x, 8) == 0 && get(x, W, z + 4).isAir()) set(x, W, z + 4, PoolBlocks.RAIL.defaultBlockState().setValue(DecorBlock.FACING, Direction.NORTH));
                }
        // the wavy terraces: lit window recesses in the walls
        if (a == TERRACES)
            for (int x = x0; x < x0 + CELL; x++)
                for (int z = z0; z < z0 + CELL; z++) {
                    if (unit(x, z, 99) > 0.05) continue;
                    Col c = column(L, x, z);
                    if (c.kind != Col.SOLID) continue;
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        Col n = column(L, x + d.getStepX(), z + d.getStepZ());
                        if (n.kind != Col.OPEN || n.water != Integer.MIN_VALUE) continue;
                        for (int y = n.floor + 2; y <= n.floor + 4 && y < n.ceil; y++) set(x, y, z, PoolBlocks.TILE_GLOW.defaultBlockState());
                        break;
                    }
                }
    }
}
