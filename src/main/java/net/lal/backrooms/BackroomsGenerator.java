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
 * <p>Each section is a 40x40 grid of 4x4-block cells separated by one-block wall lines.
 * A randomized depth-first maze carves the hallways, then extra walls are knocked
 * out so the maze loops back on itself, and groups of cells are merged into rooms.
 * Rooms get odd architecture: pillar grids, sealed rooms-within-rooms, stairs that
 * run into the ceiling, hanging beams, half walls and raised platforms. Rarely a
 * section also gets a long straight hallway (lit end to end, narrow side doors)
 * or a big open room with sparse pillars. Ceiling
 * heights vary: most of it has 4 blocks of headroom, cramped 2-high zones run
 * through it, a few rooms have 7-block ceilings, and every section has a 12-high
 * pillared hall (sometimes more). Each section is papered in one of six wallpapers,
 * and the wallpaper sets the architecture ({@link #THEMES}): the classic Level 0 maze, an
 * open office of pillars, cramped apartments, long corridors, high halls, or grand halls. Wherever two
 * heights meet, the opening drops to the lower ceiling and wallpaper fills above.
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
    /**
     * Each section is one wallpaper with its own architecture. Counts are inclusive ranges;
     * {@code braid} is the share of leftover maze walls knocked out (higher = more open),
     * {@code fullOpening} the share of openings that are full-width rather than doorways.
     */
    public record Theme(String name, int paper, float braid, float fullOpening,
                        int roomsMin, int roomsMax, int roomSizeMin, int roomSizeMax, Style[] styles,
                        int hallwaysMin, int hallwaysMax, int bigMin, int bigMax,
                        int lowMin, int lowMax, int highMin, int highMax, int tallMin, int tallMax) {}

    private static final Style[] ALL_STYLES = {Style.OPEN, Style.PILLARS, Style.ROOM_IN_ROOM,
            Style.STAIRS_TO_NOWHERE, Style.BEAMS, Style.HALF_WALLS, Style.PLATFORM};

    /** Index = wallpaper index in BackroomsMod.WALLPAPERS. */
    public static final Theme[] THEMES = {
            new Theme("Level 0", 0, 0.28f, 0.45f, 40, 59, 2, 4, ALL_STYLES,
                    0, 1, 0, 1, 16, 27, 3, 5, 1, 2),
            new Theme("Open office", 1, 0.62f, 0.85f, 24, 34, 2, 5,
                    new Style[]{Style.PILLARS, Style.PILLARS, Style.OPEN, Style.PLATFORM, Style.HALF_WALLS},
                    0, 0, 2, 4, 3, 7, 0, 2, 1, 1),
            new Theme("Apartments", 2, 0.12f, 0.08f, 70, 95, 2, 2,
                    new Style[]{Style.ROOM_IN_ROOM, Style.HALF_WALLS, Style.OPEN, Style.STAIRS_TO_NOWHERE, Style.BEAMS},
                    1, 2, 0, 0, 10, 16, 0, 1, 1, 1),
            new Theme("Corridors", 3, 0.2f, 0.2f, 14, 24, 2, 3, ALL_STYLES,
                    5, 8, 0, 1, 8, 14, 1, 3, 1, 1),
            new Theme("High halls", 4, 0.35f, 0.6f, 40, 55, 2, 4,
                    new Style[]{Style.BEAMS, Style.BEAMS, Style.OPEN, Style.PILLARS, Style.STAIRS_TO_NOWHERE},
                    0, 1, 1, 2, 0, 4, 14, 22, 1, 2),
            new Theme("Grand halls", 5, 0.3f, 0.5f, 28, 42, 3, 5,
                    new Style[]{Style.PILLARS, Style.PLATFORM, Style.STAIRS_TO_NOWHERE, Style.OPEN},
                    1, 2, 2, 3, 4, 8, 4, 8, 2, 4),
    };

    private static int between(RandomSource r, int min, int max) {
        return min + r.nextInt(Math.max(1, max - min + 1));
    }

    /** The classic Level 0 is the most common section; the others share the rest. */
    private static Theme randomTheme(RandomSource r) {
        // scramble the draw: the first outputs of closely seeded generators are correlated
        long x = r.nextLong() * 0x9E3779B97F4A7C15L;
        int roll = (int) Math.floorMod(x ^ (x >>> 29), 1000L);
        return roll < 300 ? THEMES[0] : THEMES[1 + (roll - 300) % (THEMES.length - 1)];
    }
    private static final int MIN_BOUNDARY_OPENINGS = 3;

    /** The most recently built section (lets tests inspect what a right-click produced). */
    public static volatile Layout lastGenerated;

    public enum Style { OPEN, PILLARS, ROOM_IN_ROOM, STAIRS_TO_NOWHERE, BEAMS, HALF_WALLS, PLATFORM, TALL_HALL,
        LONG_HALLWAY, BIG_ROOM }



    /** A merged group of cells, in cell coordinates (inclusive). */
    public record Room(int i0, int j0, int i1, int j1, Style style) {
        boolean contains(int i, int j) { return i >= i0 && i <= i1 && j >= j0 && j <= j1; }
    }

    /** Everything decided about one generated section; offsets are relative to the floor corner. */
    public static final class Layout {
        public final int[][] height = new int[CELLS][CELLS];
        public final int[][] ceil = new int[SIZE][SIZE];     // blocks between floor and ceiling
        public final int[][] airTop = new int[SIZE][SIZE];   // air from the floor up; wallpaper above
        public final int[][] light = new int[SIZE][SIZE];    // 0 none, 1 light, 2 flickering
        public final int[][] cellPaper = new int[CELLS][CELLS];  // index into BackroomsMod.WALLPAPERS
        public Theme theme = THEMES[0];

        /** The wallpaper for a wall column: that of the cell it borders on its low side. */
        public int paperAt(int x, int z) {
            int i = Math.max(0, Math.min(CELLS - 1, (x - 1) / PITCH));
            int j = Math.max(0, Math.min(CELLS - 1, (z - 1) / PITCH));
            return cellPaper[i][j];
        }
        public final List<Room> rooms = new ArrayList<>();
        public final List<int[]> extras = new ArrayList<>();  // {dx, dy, dz, kind, facingOrdinal}
        public BlockPos origin;                               // floor block at the (0,0) corner
        public BlockPos spawn;                                // where the player ends up (feet), or null
        public int spawnI = -1, spawnJ = -1;                  // cell kept clear for the player, or -1
        public int tileX, tileZ;
        public boolean extended;                              // built next to the one the generator was in
        public Direction extendedToward;                      // which way, when extended
        public final List<Direction> connected = new ArrayList<>();
        public int boundaryOpenings;
    }

    // extra-block kinds
    static final int K_WALL = 0, K_CARPET = 1, K_STAIRS = 2, K_SLAB = 3, K_AIR = 4;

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

        Layout L = plan(random, forceTallHall, si, sj);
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
        lastGenerated = L;
        return L;
    }

    /**
     * Prepares the boundary shared with an existing neighbour in direction {@code d}:
     * keeps the wall at least as tall as the neighbour built it, and opens doorways
     * where both sides have at least 2 blocks of headroom. Returns the openings made.
     */
    private static int stitch(ServerLevel level, Layout L, Direction d, RandomSource r) {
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

        // 2. doorways: per cell along the boundary, where both sides are open
        List<Integer> order = new ArrayList<>();
        for (int c = 0; c < CELLS; c++) order.add(c);
        java.util.Collections.shuffle(order, new java.util.Random(r.nextLong()));
        int made = 0;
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

    // ------------------------------------------------------------------ planning

    /** Plans a section; (si, sj) is the cell to keep clear for the player, or (-1, -1). */
    public static Layout plan(RandomSource r, boolean forceTallHall, int si, int sj) {
        Layout L = new Layout();
        L.spawnI = si;
        L.spawnJ = sj;
        int[][] h = L.height;
        for (int[] row : h) java.util.Arrays.fill(row, NORMAL);

        // cramped 2-high zones that run through the level
        Theme theme = L.theme = randomTheme(r);
        int lowZones = between(r, theme.lowMin(), theme.lowMax());
        for (int k = 0; k < lowZones; k++) {
            boolean alongI = r.nextBoolean();
            int len = 3 + r.nextInt(4), wid = 1 + r.nextInt(2);
            int wi = alongI ? len : wid, wj = alongI ? wid : len;
            int i0 = r.nextInt(CELLS - wi + 1), j0 = r.nextInt(CELLS - wj + 1);
            for (int i = i0; i < i0 + wi; i++) for (int j = j0; j < j0 + wj; j++) h[i][j] = LOW;
        }

        // a 12-high pillared hall in every section, sometimes two
        int halls = Math.max(1, between(r, theme.tallMin(), theme.tallMax()));
        for (int k = 0; k < halls; k++) {
            int wi = 3 + r.nextInt(3), wj = 3 + r.nextInt(3);
            if (tryPlace(L, r, wi, wj, Style.TALL_HALL, 100)) {
                Room hall = L.rooms.getLast();
                for (int i = hall.i0; i <= hall.i1; i++) for (int j = hall.j0; j <= hall.j1; j++) h[i][j] = TALL;
            }
        }
        if (si >= 0) h[si][sj] = NORMAL;
        int startI = si >= 0 ? si : r.nextInt(CELLS), startJ = si >= 0 ? sj : r.nextInt(CELLS);

        // maze: eastOpen[i][j] = wall between (i,j) and (i+1,j); southOpen: (i,j)-(i,j+1)
        boolean[][] eastOpen = new boolean[CELLS][CELLS], southOpen = new boolean[CELLS][CELLS];
        boolean[][] seen = new boolean[CELLS][CELLS];
        Deque<int[]> stack = new ArrayDeque<>();
        stack.push(new int[]{startI, startJ});
        seen[startI][startJ] = true;
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!stack.isEmpty()) {
            int[] c = stack.peek();
            List<int[]> next = new ArrayList<>();
            for (int[] d : dirs) {
                int ni = c[0] + d[0], nj = c[1] + d[1];
                if (ni >= 0 && nj >= 0 && ni < CELLS && nj < CELLS && !seen[ni][nj]) next.add(new int[]{ni, nj});
            }
            if (next.isEmpty()) { stack.pop(); continue; }
            int[] n = next.get(r.nextInt(next.size()));
            open(eastOpen, southOpen, c[0], c[1], n[0], n[1]);
            seen[n[0]][n[1]] = true;
            stack.push(n);
        }
        // knock out extra walls so it loops back on itself
        for (int i = 0; i < CELLS; i++)
            for (int j = 0; j < CELLS; j++) {
                if (i + 1 < CELLS && !eastOpen[i][j] && r.nextFloat() < theme.braid()) eastOpen[i][j] = true;
                if (j + 1 < CELLS && !southOpen[i][j] && r.nextFloat() < theme.braid()) southOpen[i][j] = true;
            }

        // rare: long straight hallways and big open rooms (placed first so they get room)
        for (int k = between(r, theme.bigMin(), theme.bigMax()); k > 0; k--) {
            int wi = 6 + r.nextInt(5), wj = 5 + r.nextInt(4);
            if (r.nextBoolean()) { int t = wi; wi = wj; wj = t; }
            tryPlace(L, r, wi, wj, Style.BIG_ROOM, 200);
        }
        int hallways = between(r, theme.hallwaysMin(), theme.hallwaysMax());
        for (int k = 0; k < hallways; k++) {
            int len = 14 + r.nextInt(19);
            boolean alongI = r.nextBoolean();
            tryPlace(L, r, alongI ? len : 1, alongI ? 1 : len, Style.LONG_HALLWAY, 200);
        }
        for (Room room : L.rooms)
            if (room.style == Style.LONG_HALLWAY || room.style == Style.BIG_ROOM)
                for (int i = room.i0; i <= room.i1; i++) for (int j = room.j0; j <= room.j1; j++) h[i][j] = NORMAL;

        // merged rooms with their own architecture
        Style[] styles = theme.styles();
        int roomCount = between(r, theme.roomsMin(), theme.roomsMax());
        for (int k = 0, tries = 0; k < roomCount && tries < 4000; tries++) {
            int wi = between(r, theme.roomSizeMin(), theme.roomSizeMax());
            int wj = between(r, theme.roomSizeMin(), Math.max(theme.roomSizeMin(), theme.roomSizeMax() - 1));
            if (r.nextBoolean()) { int t = wi; wi = wj; wj = t; }
            int i0 = r.nextInt(CELLS - wi + 1), j0 = r.nextInt(CELLS - wj + 1);
            Room room = new Room(i0, j0, i0 + wi - 1, j0 + wj - 1, styles[r.nextInt(styles.length)]);
            boolean overlaps = false;
            for (Room o : L.rooms)
                if (room.i0 <= o.i1 + 1 && room.i1 >= o.i0 - 1 && room.j0 <= o.j1 + 1 && room.j1 >= o.j0 - 1) overlaps = true;
            if (overlaps) continue;
            L.rooms.add(room);
            k++;
        }
        for (Room room : L.rooms)
            for (int i = room.i0; i <= room.i1; i++)
                for (int j = room.j0; j <= room.j1; j++) {
                    if (i < room.i1) eastOpen[i][j] = true;
                    if (j < room.j1) southOpen[i][j] = true;
                }

        // some rooms get high ceilings (7 blocks): a few ordinary rooms and half the big rooms
        List<Room> ordinary = new ArrayList<>();
        for (Room room : L.rooms)
            if (room.style == Style.BIG_ROOM ? r.nextBoolean()
                    : room.style != Style.TALL_HALL && room.style != Style.LONG_HALLWAY && !room.contains(si, sj))
                ordinary.add(room);
        java.util.Collections.shuffle(ordinary, new java.util.Random(r.nextLong()));
        int high = between(r, theme.highMin(), theme.highMax());
        for (Room room : ordinary) {
            if (room.style != Style.BIG_ROOM && high-- <= 0) continue;
            for (int i = room.i0; i <= room.i1; i++) for (int j = room.j0; j <= room.j1; j++) h[i][j] = HIGH;
        }

        // the whole section is papered in its theme's wallpaper
        for (int[] row : L.cellPaper) java.util.Arrays.fill(row, theme.paper());

        // ---- columns: cell interiors
        for (int i = 0; i < CELLS; i++)
            for (int j = 0; j < CELLS; j++)
                for (int a = 1; a <= 4; a++)
                    for (int b = 1; b <= 4; b++) {
                        int x = i * PITCH + a, z = j * PITCH + b;
                        L.ceil[x][z] = h[i][j];
                        L.airTop[x][z] = h[i][j];
                    }

        // ---- wall lines between cells (and the closed perimeter)
        for (int i = 0; i <= CELLS; i++)          // vertical lines at x = i*PITCH
            for (int j = 0; j < CELLS; j++) {
                int hA = i > 0 ? h[i - 1][j] : -1, hB = i < CELLS ? h[i][j] : -1;
                boolean isOpen = i > 0 && i < CELLS && eastOpen[i - 1][j];
                boolean inRoom = i > 0 && i < CELLS && sameRoom(L, i - 1, j, i, j);
                boolean hallSide = i > 0 && i < CELLS && !inRoom && (isHallway(L, i - 1, j) || isHallway(L, i, j));
                segment(L, r, true, i * PITCH, j * PITCH, hA, hB, isOpen, inRoom, hallSide);
            }
        for (int j = 0; j <= CELLS; j++)          // horizontal lines at z = j*PITCH
            for (int i = 0; i < CELLS; i++) {
                int hA = j > 0 ? h[i][j - 1] : -1, hB = j < CELLS ? h[i][j] : -1;
                boolean isOpen = j > 0 && j < CELLS && southOpen[i][j - 1];
                boolean inRoom = j > 0 && j < CELLS && sameRoom(L, i, j - 1, i, j);
                boolean hallSide = j > 0 && j < CELLS && !inRoom && (isHallway(L, i, j - 1) || isHallway(L, i, j));
                segment(L, r, false, j * PITCH, i * PITCH, hA, hB, isOpen, inRoom, hallSide);
            }

        // ---- posts where wall lines cross
        for (int i = 0; i <= CELLS; i++)
            for (int j = 0; j <= CELLS; j++) {
                int x = i * PITCH, z = j * PITCH;
                int max = 0, min = Integer.MAX_VALUE;
                for (int di = -1; di <= 0; di++)
                    for (int dj = -1; dj <= 0; dj++) {
                        int ci = i + di, cj = j + dj;
                        if (ci < 0 || cj < 0 || ci >= CELLS || cj >= CELLS) continue;
                        max = Math.max(max, h[ci][cj]);
                        min = Math.min(min, h[ci][cj]);
                    }
                boolean border = i == 0 || j == 0 || i == CELLS || j == CELLS;
                // the four wall-line columns touching this post
                boolean allOpen = !border
                        && L.airTop[x - 1][z] > 0 && L.airTop[x + 1][z] > 0
                        && L.airTop[x][z - 1] > 0 && L.airTop[x][z + 1] > 0;
                Room room = border ? null : roomAt(L, i - 1, j - 1);
                boolean sameRoomAll = room != null && room.contains(i, j) && room.contains(i - 1, j) && room.contains(i, j - 1);
                boolean keep;
                if (!allOpen) keep = true;
                else if (sameRoomAll) keep = room.style == Style.PILLARS || room.style == Style.TALL_HALL
                        || (room.style == Style.BIG_ROOM && r.nextFloat() < 0.2f);
                else keep = r.nextFloat() < 0.5f;   // stray pillars in open junctions
                L.ceil[x][z] = max;
                L.airTop[x][z] = keep ? 0 : min;
            }

        // ---- architecture inside rooms
        for (Room room : L.rooms) decorate(L, r, room);

        // ---- lights in the ceiling grid
        for (int i = 0; i < CELLS; i++)
            for (int j = 0; j < CELLS; j++) {
                Room room = roomAt(L, i, j);
                boolean tall = room != null && room.style == Style.TALL_HALL;
                boolean hallway = room != null && room.style == Style.LONG_HALLWAY;
                boolean spawnCell = i == si && j == sj;
                float chance = hallway ? 1f : tall ? 0.85f : room != null && room.style == Style.BIG_ROOM ? 0.7f : 0.55f;
                if (!spawnCell && r.nextFloat() > chance) continue;
                int x = i * PITCH + 2 + r.nextInt(2), z = j * PITCH + 2 + r.nextInt(2);
                L.light[x][z] = !spawnCell && r.nextFloat() < 0.12f ? 2 : 1;
            }
        return L;
    }

    private static void open(boolean[][] east, boolean[][] south, int ai, int aj, int bi, int bj) {
        if (ai == bi) south[ai][Math.min(aj, bj)] = true;
        else east[Math.min(ai, bi)][aj] = true;
    }

    private static boolean isHallway(Layout L, int i, int j) {
        Room room = roomAt(L, i, j);
        return room != null && room.style == Style.LONG_HALLWAY;
    }

    /** Tries random positions for a wi x wj room that keeps a one-cell gap from the others. */
    private static boolean tryPlace(Layout L, RandomSource r, int wi, int wj, Style style, int attempts) {
        wi = Math.min(wi, CELLS);
        wj = Math.min(wj, CELLS);
        for (int t = 0; t < attempts; t++) {
            int i0 = r.nextInt(CELLS - wi + 1), j0 = r.nextInt(CELLS - wj + 1);
            Room room = new Room(i0, j0, i0 + wi - 1, j0 + wj - 1, style);
            if (room.contains(L.spawnI, L.spawnJ) && style != Style.LONG_HALLWAY && style != Style.BIG_ROOM) continue;
            boolean overlaps = false;
            for (Room o : L.rooms)
                if (room.i0 <= o.i1 + 1 && room.i1 >= o.i0 - 1 && room.j0 <= o.j1 + 1 && room.j1 >= o.j0 - 1) overlaps = true;
            if (overlaps) continue;
            L.rooms.add(room);
            return true;
        }
        return false;
    }

    private static Room roomAt(Layout L, int i, int j) {
        for (Room room : L.rooms) if (room.contains(i, j)) return room;
        return null;
    }

    private static boolean sameRoom(Layout L, int ai, int aj, int bi, int bj) {
        Room a = roomAt(L, ai, aj);
        return a != null && a.contains(bi, bj);
    }

    /**
     * One 4-block wall segment. {@code vertical}: the line is at x = {@code line} and runs
     * along z from {@code start}+1; otherwise it is at z = {@code line} along x.
     * hA/hB are the two sides' heights (-1 outside the area).
     */
    private static void segment(Layout L, RandomSource r, boolean vertical, int line, int start,
                                int hA, int hB, boolean isOpen, boolean inRoom, boolean narrow) {
        int hi = Math.max(hA, hB), lo = (hA < 0 || hB < 0) ? 0 : Math.min(hA, hB);
        int doorFrom = 0, doorTo = -1;
        // mostly framed doorways, 1 wide and 3 (sometimes 2) high; now and then 2 wide;
        // wide-open segments are rare (the theme's share, cut to a quarter)
        boolean full = inRoom || (!narrow && r.nextFloat() < L.theme.fullOpening() * 0.25f);
        int doorH = r.nextFloat() < 0.25f ? 2 : 3;
        if (isOpen && !full) {
            int w = r.nextFloat() < 0.15f ? 2 : 1;
            doorFrom = 1 + r.nextInt(5 - w);
            doorTo = doorFrom + w - 1;
        }
        for (int k = 1; k <= 4; k++) {
            int x = vertical ? line : start + k, z = vertical ? start + k : line;
            L.ceil[x][z] = hi;
            int air = 0;
            if (isOpen) air = full ? lo : (k >= doorFrom && k <= doorTo ? Math.min(lo, doorH) : 0);
            L.airTop[x][z] = air;
        }
    }

    private static void extra(Layout L, int x, int dy, int z, int kind, Direction facing) {
        L.extras.add(new int[]{x, dy, z, kind, facing == null ? -1 : facing.ordinal()});
    }

    private static void decorate(Layout L, RandomSource r, Room room) {
        // interior block bounds of the merged room (wall lines inside it are open)
        int x0 = room.i0 * PITCH + 1, x1 = room.i1 * PITCH + 4;
        int z0 = room.j0 * PITCH + 1, z1 = room.j1 * PITCH + 4;
        // keep the spawn cell clear
        int sx0 = L.spawnI * PITCH, sx1 = sx0 + PITCH, sz0 = L.spawnJ * PITCH, sz1 = sz0 + PITCH;
        java.util.function.BiPredicate<Integer, Integer> free = (x, z) ->
                !(L.spawnI >= 0 && x >= sx0 && x <= sx1 && z >= sz0 && z <= sz1) && L.airTop[x][z] > 0;

        switch (room.style) {
            case PILLARS -> {
                for (int n = 0; n < 3 + r.nextInt(4); n++) {
                    int x = x0 + 1 + r.nextInt(x1 - x0 - 1), z = z0 + 1 + r.nextInt(z1 - z0 - 1);
                    if (free.test(x, z)) L.airTop[x][z] = 0;
                }
            }
            case TALL_HALL -> {
                // thick columns on a grid, rising the full 12 blocks
                for (int x = x0 + 2; x <= x1 - 2; x += 5)
                    for (int z = z0 + 2; z <= z1 - 2; z += 5)
                        for (int dx = 0; dx < 2; dx++)
                            for (int dz = 0; dz < 2; dz++)
                                if (free.test(x + dx, z + dz)) L.airTop[x + dx][z + dz] = 0;
            }
            case ROOM_IN_ROOM -> {
                // a sealed box with no way in
                int w = Math.min(5, x1 - x0 - 3), d = Math.min(5, z1 - z0 - 3);
                if (w < 3 || d < 3) return;
                int bx = x0 + 2 + r.nextInt(Math.max(1, x1 - x0 - 3 - w + 1));
                int bz = z0 + 2 + r.nextInt(Math.max(1, z1 - z0 - 3 - d + 1));
                // never seal the box around (or against) the cell the player starts in
                if (L.spawnI >= 0 && bx <= sx1 + 1 && bx + w - 1 >= sx0 - 1 && bz <= sz1 + 1 && bz + d - 1 >= sz0 - 1) return;
                for (int x = bx; x < bx + w; x++)
                    for (int z = bz; z < bz + d; z++) {
                        boolean edge = x == bx || z == bz || x == bx + w - 1 || z == bz + d - 1;
                        if (edge && free.test(x, z)) L.airTop[x][z] = 0;
                    }
            }
            case STAIRS_TO_NOWHERE -> {
                // a short flight that climbs straight into the ceiling
                int h = Math.min(3, L.ceil[(x0 + x1) / 2][(z0 + z1) / 2] - 1);
                boolean alongX = r.nextBoolean();
                int len = h + 1;
                int sx = x0 + 1 + r.nextInt(Math.max(1, x1 - x0 - len - 1));
                int sz = z0 + 1 + r.nextInt(Math.max(1, z1 - z0 - len - 1));
                int width = 2 + r.nextInt(2);
                Direction up = alongX ? Direction.EAST : Direction.SOUTH;
                for (int w = 0; w < width; w++)
                    for (int s = 0; s < len; s++) {
                        int x = alongX ? sx + s : sx + w, z = alongX ? sz + w : sz + s;
                        if (!free.test(x, z)) continue;
                        for (int dy = 1; dy <= Math.min(s, h); dy++) extra(L, x, dy, z, K_CARPET, null);
                        if (s < h + 1 && s + 1 <= L.airTop[x][z]) extra(L, x, s + 1, z, K_STAIRS, up);
                    }
            }
            case BEAMS -> {
                // wallpaper beams hanging from the ceiling across the room
                boolean alongX = r.nextBoolean();
                int span0 = alongX ? z0 : x0, span1 = alongX ? z1 : x1;
                int from = alongX ? x0 : z0, to = alongX ? x1 : z1;
                for (int p = from + 1 + r.nextInt(2); p <= to - 1; p += 3 + r.nextInt(3))
                    for (int q = span0; q <= span1; q++) {
                        int x = alongX ? p : q, z = alongX ? q : p;
                        int top = L.airTop[x][z];
                        if (top >= 3 && free.test(x, z)) {
                            extra(L, x, top, z, K_WALL, null);
                            if (top >= 4 && r.nextBoolean()) extra(L, x, top - 1, z, K_WALL, null);
                        }
                    }
            }
            case HALF_WALLS -> {
                for (int n = 0; n < 2 + r.nextInt(3); n++) {
                    boolean alongX = r.nextBoolean();
                    int len = 3 + r.nextInt(4), hgt = 1 + r.nextInt(2);
                    int sx = x0 + r.nextInt(Math.max(1, x1 - x0 - (alongX ? len : 0)));
                    int sz = z0 + r.nextInt(Math.max(1, z1 - z0 - (alongX ? 0 : len)));
                    for (int s = 0; s < len; s++) {
                        int x = alongX ? sx + s : sx, z = alongX ? sz : sz + s;
                        if (x > x1 || z > z1 || !free.test(x, z)) continue;
                        for (int dy = 1; dy <= Math.min(hgt, L.airTop[x][z] - 1); dy++) extra(L, x, dy, z, K_WALL, null);
                    }
                }
            }
            case PLATFORM -> {
                // a raised carpet platform a half-step up
                int w = 3 + r.nextInt(Math.max(1, Math.min(4, x1 - x0 - 3)));
                int d = 3 + r.nextInt(Math.max(1, Math.min(4, z1 - z0 - 3)));
                int px = x0 + 1 + r.nextInt(Math.max(1, x1 - x0 - w));
                int pz = z0 + 1 + r.nextInt(Math.max(1, z1 - z0 - d));
                for (int x = px; x < px + w && x <= x1; x++)
                    for (int z = pz; z < pz + d && z <= z1; z++)
                        if (free.test(x, z) && L.airTop[x][z] >= 3) extra(L, x, 1, z, K_SLAB, null);
            }
            case OPEN, LONG_HALLWAY, BIG_ROOM -> { }
        }
    }

    // ------------------------------------------------------------------ placing

    private static void place(ServerLevel level, Layout L) {
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState[] papers = BackroomsMod.WALLPAPERS.stream().map(Block::defaultBlockState).toArray(BlockState[]::new);
        BlockState[] boards = BackroomsMod.BASEBOARDS.stream().map(Block::defaultBlockState).toArray(BlockState[]::new);
        BlockState[] crowns = BackroomsMod.CROWNS.stream().map(Block::defaultBlockState).toArray(BlockState[]::new);
        BlockState carpet = BackroomsMod.LEVEL0_CARPET.defaultBlockState();
        BlockState ceiling = BackroomsMod.LEVEL0_CEILING_TILE.defaultBlockState();
        BlockState lamp = BackroomsMod.LEVEL0_LIGHT.defaultBlockState();
        BlockState flicker = BackroomsMod.LEVEL0_FLICKERING_LIGHT.defaultBlockState();
        int flags = Block.UPDATE_CLIENTS;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();

        for (int x = 0; x < SIZE; x++)
            for (int z = 0; z < SIZE; z++) {
                int c = L.ceil[x][z], a = L.airTop[x][z];
                set(level, p.set(L.origin.getX() + x, L.origin.getY(), L.origin.getZ() + z), carpet, flags);
                for (int dy = 1; dy <= c; dy++)
                    set(level, p.set(L.origin.getX() + x, L.origin.getY() + dy, L.origin.getZ() + z),
                            dy <= a ? air : (dy == 1 ? boards : dy == c ? crowns : papers)[L.paperAt(x, z)], flags);   // baseboard at the floor, crown molding at the ceiling
                BlockState top = L.light[x][z] == 2 ? flicker : L.light[x][z] == 1 ? lamp : ceiling;
                set(level, p.set(L.origin.getX() + x, L.origin.getY() + c + 1, L.origin.getZ() + z), top, flags);
            }

        for (int[] e : L.extras) {
            BlockState s = switch (e[3]) {
                case K_WALL -> (e[1] == 1 ? boards : e[1] == L.ceil[e[0]][e[2]] ? crowns : papers)[L.paperAt(e[0], e[2])];
                case K_CARPET -> carpet;
                case K_STAIRS -> BackroomsMod.LEVEL0_CARPET_STAIRS.defaultBlockState()
                        .setValue(StairBlock.FACING, Direction.values()[e[4]]);
                case K_SLAB -> BackroomsMod.LEVEL0_CARPET_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
                default -> air;
            };
            set(level, p.set(L.origin.getX() + e[0], L.origin.getY() + e[1], L.origin.getZ() + e[2]), s, flags);
        }
        frameDoorways(level, L, flags);
        placeOutlets(level, L, flags);
    }

    /**
     * Frames every doorway (an opening 1 or 2 wide in a wall line, with wall above it and
     * solid wall either side) with door-frame blocks: jambs either side, a head above, and
     * corners where they meet. Wider or full-height openings are left bare.
     */
    private static void frameDoorways(ServerLevel level, Layout L, int flags) {
        BlockPos o = L.origin;
        for (int m = 0; m <= CELLS; m++)
            for (int v = 0; v < 2; v++) {
                boolean vertical = v == 0;                     // wall line at x = m*PITCH, running along z
                Direction along = vertical ? Direction.SOUTH : Direction.EAST;
                for (int c = 0; c < CELLS; c++) {
                    int k = 1;
                    while (k <= 4) {
                        if (!doorColumn(L, vertical, m, c, k)) { k++; continue; }
                        int k0 = k;
                        while (k <= 4 && doorColumn(L, vertical, m, c, k)) k++;
                        int k1 = k - 1;
                        if (k1 - k0 + 1 > 2) continue;
                        int[] j0 = col(vertical, m, c, k0 - 1), j1 = col(vertical, m, c, k1 + 1);
                        if (L.airTop[j0[0]][j0[1]] != 0 || L.airTop[j1[0]][j1[1]] != 0) continue;
                        int h = 0;
                        for (int q = k0; q <= k1; q++) { int[] cc = col(vertical, m, c, q); h = Math.max(h, L.airTop[cc[0]][cc[1]]); }
                        // check the world really looks like that (room decorations can change things)
                        boolean ok = true;
                        for (int q = k0 - 1; q <= k1 + 1 && ok; q++) {
                            int[] cc = col(vertical, m, c, q);
                            boolean jamb = q < k0 || q > k1;
                            for (int dy = 1; dy <= h + 1 && ok; dy++) {
                                BlockState st = level.getBlockState(o.offset(cc[0], dy, cc[1]));
                                ok = (jamb || dy == h + 1) ? BackroomsMod.isWallpaper(st) : st.isAir();
                            }
                        }
                        if (!ok) continue;
                        for (int q = k0 - 1; q <= k1 + 1; q++) {
                            int[] cc = col(vertical, m, c, q);
                            DoorFrameBlock frame = (DoorFrameBlock) BackroomsMod.DOOR_FRAMES.get(L.paperAt(cc[0], cc[1]));
                            int ceil = L.ceil[cc[0]][cc[1]];
                            if (q < k0 || q > k1) {
                                Direction toward = q < k0 ? along : along.getOpposite();
                                for (int dy = 1; dy <= h; dy++)
                                    level.setBlock(o.offset(cc[0], dy, cc[1]), frame.frame(DoorFrameBlock.Part.JAMB, toward, dy, ceil), flags);
                                level.setBlock(o.offset(cc[0], h + 1, cc[1]), frame.frame(DoorFrameBlock.Part.CORNER, toward, h + 1, ceil), flags);
                            } else {
                                level.setBlock(o.offset(cc[0], h + 1, cc[1]), frame.frame(DoorFrameBlock.Part.HEAD, along, h + 1, ceil), flags);
                            }
                        }
                    }
                }
            }
    }

    /** Column k (0..5) of segment c on wall line m: {x, z}. */
    private static int[] col(boolean vertical, int m, int c, int k) {
        int line = m * PITCH, p = c * PITCH + k;
        return vertical ? new int[]{line, p} : new int[]{p, line};
    }

    /** A doorway column: open at the bottom, with wall above it. */
    private static boolean doorColumn(Layout L, boolean vertical, int m, int c, int k) {
        int[] cc = col(vertical, m, c, k);
        int a = L.airTop[cc[0]][cc[1]];
        return a >= 2 && a < L.ceil[cc[0]][cc[1]];
    }

    /** About one wall-side spot in this many gets an outlet. */
    private static final int OUTLET_RARITY = 140;

    /**
     * Now and then, an outlet low on a wall: on a baseboard, facing an open spot on bare
     * carpet, never two close together. Also drops any outlet just outside the section
     * whose wall was opened up by a doorway into this one.
     */
    private static void placeOutlets(ServerLevel level, Layout L, int flags) {
        BlockState outlet = BackroomsMod.WALL_OUTLET.defaultBlockState();
        java.util.Random r = new java.util.Random(L.origin.asLong() * 31 + System.nanoTime());   // different every time
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int y = L.origin.getY() + 1;
        List<BlockPos> placed = new ArrayList<>();
        for (int x = 1; x < SIZE - 1; x++)
            for (int z = 1; z < SIZE - 1; z++) {
                p.set(L.origin.getX() + x, y, L.origin.getZ() + z);
                if (!level.getBlockState(p).isAir() || !level.getBlockState(p.below()).is(BackroomsMod.LEVEL0_CARPET)) continue;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    BlockState wall = level.getBlockState(p.relative(d));
                    if (!BackroomsMod.BASEBOARDS.contains(wall.getBlock()) || r.nextInt(OUTLET_RARITY) != 0) continue;
                    BlockPos here = p.immutable();
                    if (placed.stream().anyMatch(q -> q.distManhattan(here) < 6)) break;
                    level.setBlock(here, outlet.setValue(OutletBlock.FACING, d.getOpposite()), flags);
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
                    if (besideDoor && r.nextInt(SWITCH_RARITY) == 0 && switches.stream().noneMatch(q -> q.distManhattan(at) < 12)) {
                        level.setBlock(at, sw.setValue(WallFixtureBlock.FACING, d.getOpposite()), flags);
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

    private static void set(ServerLevel level, BlockPos pos, BlockState state, int flags) {
        if (level.getBlockState(pos) != state) level.setBlock(pos, state, flags);
    }
}
