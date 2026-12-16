package net.lal.backrooms.fisher_mill;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fisher_mill.MachineBlock.Kind;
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
 * Builds the Fisher Mill: the inside of an abandoned 1940s flour mill, ten floors of it,
 * sealed (every window boarded over) and very dark. Brick and stained concrete walls, a
 * grid of concrete columns and beams, worn floorboards upstairs (with gaps where boards are
 * missing), stairs zig-zagging up the south-east corner, bucket-elevator legs running up
 * through the upper floors, graffiti, grit, and the only light from a few bare bulbs.
 *
 * <p>The lower floors ({@link #STORAGE_FLOORS}) are mostly hallways: a spine corridor with
 * cross corridors, pipes along their ceilings, and storage rooms off them (pipe stores, tool
 * rooms, general stores, electrical rooms, a workshop), with a big machine room on some of
 * them. The floors above are big open halls, each with its own machinery: roller mills,
 * purifiers, sifters, packing, bins and dust collectors, and the drive floor at the top.
 * All of it is rusted dead.
 *
 * <p>It's built well above (or, failing that, below) the generator, and joined to it by a
 * pair of crawl holes: one where the generator was, one low in the mill's ground-floor
 * wall.
 */
public final class FisherMillGenerator {
    public static final int W = 150, D = 125, FLOORS = 10, FH = 7, H = FLOORS * FH + 1;
    /** Floors below this one are hallways and storage rooms. */
    public static final int STORAGE_FLOORS = 4;
    private static final int RISE_ABOVE = 70;
    /** The lower floors' corridors: spines running north-south (x of each, 3 wide), cross corridors east-west (z of each). */
    private static final int[] SPINES = spread(18, W - 22, 22);
    private static final int SX = SPINES[0];
    /** Cross corridors every 16 or so blocks; one lines up with the crawl hole. */
    private static final int[] CROSS = crossCorridors();
    /** Where the bucket-elevator legs run up through the upper floors. */
    private static final int[][] LEGS = {{11, 29}, {25, 21}};
    /** Chances: a stair door is rusted shut; an open one leads into an asbestos area. */
    public static final float STUCK_CHANCE = 0.3f, ASBESTOS_CHANCE = 0.3f;

    /**
     * An area behind a sliding door: the door's bottom-left panel ({@code open}: where that
     * panel goes when the door slides open), the way the door faces, and the area's inside.
     */
    public record Area(BlockPos door, BlockPos open, Direction facing, boolean stuck, boolean asbestos, BlockPos min, BlockPos max) {}

    /** A stairwell's door onto its hallway: its bottom-left panel, and where that goes when it's open. */
    public record StairDoor(BlockPos door, BlockPos open) {}

    /** A stairwell, for the record: the corner its frame starts from (at the ground floor) and its axes. */
    public record Stairwell(BlockPos origin, Direction across, Direction in) {}

    private static int[] spread(int from, int to, int step) {
        int n = Math.max(1, Math.round((to - from) / (float) step));
        int[] c = new int[n + 1];
        for (int i = 0; i <= n; i++) c[i] = from + (to - from) * i / n;
        return c;
    }

    private static int[] crossCorridors() {
        int[] c = spread(14, D - 17, 16);
        int n = c.length - 1;
        int best = 0;                                                       // the one nearest the crawl hole runs right past it
        for (int i = 1; i < n; i++) if (Math.abs(c[i] + 1 - D / 2) < Math.abs(c[best] + 1 - D / 2)) best = i;
        if (best > 0) c[best] = D / 2 - 1;
        return c;
    }

    /** A built mill: its corner, and where its inside crawl hole is. */
    public record Mill(BlockPos min, BlockPos max, BlockPos innerHole, int machines, int boards, int bulbs, int rooms, List<Area> areas,
                       int stairRails, int stairwellTags, List<StairDoor> stairDoors, int graffitiPieces, int chests, List<Stairwell> stairwells,
                       BlockPos basementMin, BlockPos denChest, StairDoor denDoor, int momolings, int basementClosets, int basementGeneratorRooms, List<BlockPos> blobs,
                       BlockPos sewerGrate) {}

    /** Test hook: the last mill built. */
    public static volatile Mill last;

    private final ServerLevel level;
    private final RandomSource r;
    private final int x0, y0, z0;
    private final boolean[][][] reserved = new boolean[W][FLOORS + 2][D];     // floor f at index f + 2 (the basements are -1 and -2)
    private int machines, boards, bulbs, rooms, rails, stairTags, decals;
    private final List<Area> areas = new ArrayList<>();
    private final List<StairDoor> stairDoors = new ArrayList<>();
    private int chests, momolings, posters, closets, generators, shelving;
    private final List<BlockPos> blobs = new ArrayList<>();
    /** The sewer grate under the flooded basement's water: the way down to the Potholes. */
    private BlockPos sewerGrate;
    /** Blobs to a muddy basement. */
    public static final int BLOBS = 5;
    private BlockPos denChest;
    private StairDoor denDoor;
    /** Cells in front of a sliding door's path: never paint or put anything there. */
    private final boolean[][] noPaint = new boolean[W][D];

    /**
     * One stairwell, laid out in its own frame: {@code lx} across ({@code u}) and {@code lz}
     * in from the outside wall ({@code v}). Inside: lx 0..9, lz 0..10 (walls at lx -1 and 10,
     * lz 11; the building's wall behind at lz -1). The flights go up toward +v in two columns
     * (lx 1..2 from even floors, 4..5 from odd ones). The door onto the hallway is in the
     * inner wall (lz 11, lx 7..8); the door into the area beside it in the side wall (lx 10,
     * lz 4..5); the area is lx 11..17, lz 0..10.
     */
    private static final class Well {
        final int ox, oz;
        final Direction u, v;

        Well(int ox, int oz, Direction v) {
            this.ox = ox;
            this.oz = oz;
            this.v = v;
            this.u = v.getCounterClockWise();
        }

        int x(int lx, int lz) {
            return ox + u.getStepX() * lx + v.getStepX() * lz;
        }

        int z(int lx, int lz) {
            return oz + u.getStepZ() * lx + v.getStepZ() * lz;
        }

        /** A direction in the frame (north = -v, east = +u) in the world. */
        Direction d(Direction local) {
            return switch (local) {
                case EAST -> u;
                case WEST -> u.getOpposite();
                case SOUTH -> v;
                case NORTH -> v.getOpposite();
                default -> local;
            };
        }
    }

    /** One stairwell in the middle of each side of the building (the west one north of the crawl hole). */
    private final Well[] wells = {new Well(W / 2 - 5, 2, Direction.SOUTH), new Well(W - 3, D / 2 - 5, Direction.WEST),
            new Well(W / 2 + 4, D - 3, Direction.NORTH), new Well(2, D / 2 - 8, Direction.EAST)};
    /** Every graffiti piece sprayed so far, by piece: {x, y, z}. */
    private final java.util.Map<Integer, List<int[]>> sprayed = new java.util.HashMap<>();

    private List<int[]> sprayedBy(int piece) {
        return sprayed.computeIfAbsent(piece, k -> new ArrayList<>());
    }
    /** The same piece is never sprayed closer than this (blocks, walking distance) to another of itself. */
    public static final int REPEAT_GAP = 20;

    private FisherMillGenerator(ServerLevel level, RandomSource r, int x0, int y0, int z0) {
        this.level = level;
        this.r = r;
        this.x0 = x0;
        this.y0 = y0;
        this.z0 = z0;
    }

    /** Builds a mill for a generator at {@code pos} whose hole will open toward {@code facing}. Null if there's no room. */
    public static Mill generate(ServerLevel level, BlockPos pos, Direction facing, RandomSource r) {
        lastForklifts = 0;
        int y = pos.getY() + RISE_ABOVE;
        if (y + H + 2 > level.getMaxY()) y = pos.getY() - 30 - H;
        if (y + H + 2 > level.getMaxY() || y - 2 * FH - 2 < level.getMinY()) return null;
        FisherMillGenerator g = new FisherMillGenerator(level, r, pos.getX() - W / 2, y, pos.getZ() - D / 2);
        g.build();
        BlockPos in = g.at(1, 1, D / 2);
        FisherMills.get(level).add(pos, facing, in, Direction.EAST, g.at(0, -2 * FH, 0), g.at(W - 1, H - 1, D - 1));
        last = new Mill(g.at(0, 0, 0), g.at(W - 1, H - 1, D - 1), in, g.machines, g.boards, g.bulbs, g.rooms, List.copyOf(g.areas), g.rails, g.stairTags,
                List.copyOf(g.stairDoors), g.decals, g.chests,
                java.util.Arrays.stream(g.wells).map(w -> new Stairwell(g.at(w.ox, 0, w.oz), w.u, w.v)).toList(),
                g.at(0, -2 * FH, 0), g.denChest, g.denDoor, g.momolings, g.closets, g.generators, List.copyOf(g.blobs), g.sewerGrate);
        return last;
    }

    private BlockPos at(int x, int y, int z) {
        return new BlockPos(x0 + x, y0 + y, z0 + z);
    }

    private void set(int x, int y, int z, BlockState s) {
        level.setBlock(at(x, y, z), s, Block.UPDATE_CLIENTS);
    }

    private BlockState get(int x, int y, int z) {
        return level.getBlockState(at(x, y, z));
    }

    /** Where the door of Momo's den is, in the mill whose lowest corner (two floors under the ground floor) is {@code min}: the muddy basement's south-west corner. */
    public static BlockPos denDoorFrom(BlockPos min) {
        return new BlockPos(min.getX() + DEN_DOOR_X, min.getY() + FH + 1, min.getZ() + DEN_Z0);
    }

    private static int base(int f) {
        return f * FH;
    }

    private static boolean isColumn(int x, int z) {
        return x >= 8 && x <= W - 6 && (x - 8) % 6 == 0 && z >= 9 && z <= D - 8 && (z - 9) % 8 == 0;
    }

    private void build() {
        shell();
        windows();
        structure();
        entrance();
        elevatorLegs();
        basementShell();
        // the stairwells, one on each side, all the way up, with their doors onto hallways and into the areas beside them
        for (Well w : wells) {
            clearColumns(w);
            for (int f = 0; f < FLOORS; f++) reserveWell(f, w);
            for (int f = 0; f + 1 < FLOORS; f++) flight(f, w, f % 2 == 0 ? 1 : 4);
            for (int f = 0; f < FLOORS; f++) buildWell(f, w);
        }
        // the north stairwell also goes down: to the muddy basement, and the flooded one under it
        flight(-2, wells[0], 1);
        flight(-1, wells[0], 4);
        for (int f = -2; f <= -1; f++) basementWell(f, wells[0]);
        den();
        basementRooms();
        for (int f = -2; f <= -1; f++) basementDressing(f);
        flood();
        for (int f = 0; f < FLOORS; f++) {
            if (f < STORAGE_FLOORS) storageFloor(f);
            else switch (f) {
                case 4 -> rollerHall(f, 4, W - 7, 4, D - 5);
                case 5 -> purifierHall(f);
                case 6 -> sifterHall(f);
                case 7 -> packingHall(f);
                case 8 -> binHall(f);
                default -> driveFloor(f);
            }
        }
        for (Well w : wells) for (int f = 0; f < FLOORS; f++) dressWell(f, w);
        for (int f = 0; f < FLOORS; f++) {
            panels(f);
            wallThings(f);
            graffiti(f);
            lights(f);
            lamps(f);
            hallChests(f);
            for (Well w : wells) spray(f, Math.min(w.x(0, 0), w.x(9, 10)), Math.max(w.x(0, 0), w.x(9, 10)),
                    Math.min(w.z(0, 0), w.z(9, 10)), Math.max(w.z(0, 0), w.z(9, 10)), 40);     // the stairwells get it worst
            spray(f, 2, W - 3, 2, D - 3, 70 * W * D / (42 * 66));               // and everywhere else, as much for the size
            debris(f);
        }
        for (Area a : areas) if (a.asbestos()) fillAsbestos(a);
        camps();
        sealBasement();
        blobs();
    }

    /**
     * The blobs: five to a mill, each somewhere open in the muddy basement, well apart, and away from the stairs and from Momo's door. They beat like hearts; punch one and see.
     */
    private void blobs() {
        int b = base(-1);
        Well w = wells[0];
        int wx = w.x(7, 12), wz = w.z(7, 12);
        List<int[]> spots = new ArrayList<>();
        for (int x = 4; x < W - 4; x++)
            for (int z = 4; z < D - 4; z++) {
                if (Math.hypot(x - wx, z - wz) < 25 || Math.hypot(x - DEN_DOOR_X, z - DEN_Z0) < 22) continue;
                boolean clear = true;
                for (int dx = -2; dx <= 2 && clear; dx++)
                    for (int dz = -2; dz <= 2 && clear; dz++) {
                        if (baseHead == null || baseHead[x + dx][z + dz] < 4) { clear = false; break; }
                        for (int dy = 1; dy <= 2; dy++) {
                            BlockState st = get(x + dx, b + dy, z + dz);
                            if (!st.isAir() && !st.is(BackroomsMod.MOSS_CARPET)) clear = false;
                        }
                    }
                if (clear) spots.add(new int[]{x, z});
            }
        java.util.Collections.shuffle(spots, new java.util.Random(r.nextLong()));
        List<int[]> chosen = new ArrayList<>();
        for (int gap = 40; gap >= 0 && chosen.size() < BLOBS; gap -= 8)               // as far apart as they'll go
            for (int[] at : spots) {
                if (chosen.size() >= BLOBS) break;
                boolean farEnough = !chosen.contains(at);
                for (int[] o : chosen) if (Math.hypot(o[0] - at[0], o[1] - at[1]) < Math.max(gap, 1)) farEnough = false;
                if (farEnough) chosen.add(at);
            }
        for (int[] at : chosen) {
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) set(at[0] + dx, b + 1, at[1] + dz, Blocks.AIR.defaultBlockState());
            SlimeBlobEntity e = net.lal.backrooms.momo.MomoEntities.SLIME_BLOB.create(level, net.minecraft.world.entity.EntitySpawnReason.STRUCTURE);
            if (e == null) return;
            BlockPos p = at(at[0], b + 1, at[1]);
            e.snapTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, r.nextFloat() * 360, 0);
            e.setHome(p);
            level.addFreshEntity(e);
            blobs.add(p);
        }
    }

    /** Whatever got cut through the outside wall up top, the basements stay shut: nothing gets in or out but the stairs. */
    private void sealBasement() {
        for (int x = 0; x < W; x++)
            for (int z = 0; z < D; z++)
                if (x == 0 || z == 0 || x == W - 1 || z == D - 1)
                    for (int y = -2 * FH; y < 0; y++) if (!get(x, y, z).isSolidRender()) set(x, y, z, dampBrick());
    }

    // ------------------------------------------------------------------ the building

    private void shell() {
        BlockState brick = BackroomsMod.FISHER_MILL_BRICK.defaultBlockState(), concrete = BackroomsMod.FISHER_MILL_CONCRETE.defaultBlockState();
        BlockState planks = BackroomsMod.FISHER_MILL_PLANKS.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        BlockState kick = BackroomsMod.FISHER_MILL_CONCRETE_BASE.defaultBlockState(), brickTop = BackroomsMod.FISHER_MILL_BRICK_TOP.defaultBlockState();
        for (int x = 0; x < W; x++)
            for (int z = 0; z < D; z++)
                for (int y = 0; y < H; y++) {
                    boolean outer = x == 0 || z == 0 || x == W - 1 || z == D - 1;
                    boolean inner = x == 1 || z == 1 || x == W - 2 || z == D - 2;
                    int f = Math.min(FLOORS - 1, y / FH), dy = y - base(f);
                    BlockState s;
                    if (outer) s = brick;
                    else if (y == 0 || y == H - 1) s = concrete;
                    else if (dy == 0) s = planks;                                // the upper floors are boards
                    else if (inner) s = dy == 1 ? kick : dy <= 2 ? concrete : dy == FH - 1 ? brickTop : brick;   // concrete to waist height, trim bands
                    else s = air;
                    set(x, y, z, s);
                }
    }

    /** Windows all round every floor, boarded over with plywood. */
    private void windows() {
        BlockState board = BackroomsMod.PLYWOOD.defaultBlockState();
        for (int f = 0; f < FLOORS; f++) {
            int b = base(f);
            for (int t = 4; t < W - 4; t += 6)
                for (int k = 0; k < 2; k++)
                    for (int dy = 2; dy <= 4; dy++) {
                        set(t + k, b + dy, 1, board.setValue(PlywoodBlock.FACING, Direction.SOUTH));
                        set(t + k, b + dy, D - 2, board.setValue(PlywoodBlock.FACING, Direction.NORTH));
                        boards += 2;
                    }
            for (int t = 5; t < D - 5; t += 6) {
                if (f == 0 && Math.abs(t - D / 2) < 4) continue;                // not over the crawl hole
                for (int k = 0; k < 2; k++)
                    for (int dy = 2; dy <= 4; dy++) {
                        set(1, b + dy, t + k, board.setValue(PlywoodBlock.FACING, Direction.EAST));
                        set(W - 2, b + dy, t + k, board.setValue(PlywoodBlock.FACING, Direction.WEST));
                        boards += 2;
                    }
            }
        }
    }

    /** Concrete columns in a grid on every floor, and beams under each ceiling along the column lines. */
    private void structure() {
        BlockState concrete = BackroomsMod.FISHER_MILL_CONCRETE.defaultBlockState();
        for (int f = 0; f < FLOORS; f++) {
            int b = base(f);
            for (int x = 2; x < W - 2; x++)
                for (int z = 2; z < D - 2; z++) {
                    if (isColumn(x, z)) for (int dy = 1; dy < FH; dy++) set(x, b + dy, z, concrete);
                    if (x >= 8 && x <= W - 6 && (x - 8) % 6 == 0) set(x, b + FH - 1, z, concrete);   // beam
                }
        }
    }

    /**
     * A flight of worn concrete stairs in a stairwell, from floor {@code f} up to the next, two
     * wide (columns lx {@code xs}..{@code xs}+1), with yellow pipe handrails up both edges and a
     * guard rail round the opening on the floor above, joined at the top step.
     */
    private void flight(int f, Well w, int xs) {
        int b = base(f), zs = 1;
        Direction up = w.v;
        BlockState step = BackroomsMod.FISHER_MILL_CONCRETE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, up);
        BlockState under = BackroomsMod.FISHER_MILL_CONCRETE.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        for (int k = 1; k <= FH; k++)
            for (int q = 0; q < 2; q++) {
                int x = w.x(xs + q, zs + k - 1), z = w.z(xs + q, zs + k - 1);
                for (int dy = 1; dy < k; dy++) set(x, b + dy, z, under);
                set(x, b + k, z, step);
                for (int dy = k + 1; dy <= k + 3 && dy < FH * 2; dy++) set(x, b + dy, z, air);
            }
        BlockState rail = BackroomsMod.STAIR_RAIL.defaultBlockState().setValue(StairRailBlock.FACING, up);
        for (int k = 1; k <= FH; k++)
            for (int q = 0; q < 2; q++) {
                int x = w.x(xs + q, zs + k - 1), z = w.z(xs + q, zs + k - 1);
                if (get(x, b + k + 1, z).isAir()) {
                    set(x, b + k + 1, z, rail.setValue(StairRailBlock.RIGHT, q == 0).setValue(StairRailBlock.TOP, k == FH));
                    rails++;
                }
            }
        int top = b + FH + 1;
        BlockState guard = BackroomsMod.GUARD_RAIL.defaultBlockState();
        for (int lz = zs + 2; lz <= zs + FH - 1; lz++) {
            if (get(w.x(xs - 1, lz), top, w.z(xs - 1, lz)).isAir()) set(w.x(xs - 1, lz), top, w.z(xs - 1, lz), guard.setValue(GuardRailBlock.FACING, w.d(Direction.EAST)));
            if (get(w.x(xs + 2, lz), top, w.z(xs + 2, lz)).isAir()) set(w.x(xs + 2, lz), top, w.z(xs + 2, lz), guard.setValue(GuardRailBlock.FACING, w.d(Direction.WEST)));
        }
        for (int lx = xs; lx <= xs + 1; lx++)
            if (get(w.x(lx, zs + 2), top, w.z(lx, zs + 2)).isAir()) set(w.x(lx, zs + 2), top, w.z(lx, zs + 2), guard.setValue(GuardRailBlock.FACING, up));
    }

    /** The crawl hole, low in the middle of the west wall, with a little clear space in front of it. */
    private void entrance() {
        set(1, 1, D / 2, BackroomsMod.FISHER_MILL_CRAWL_HOLE.defaultBlockState().setValue(CrawlHoleBlock.FACING, Direction.EAST));
        for (int x = 1; x <= 6; x++)
            for (int z = D / 2 - 3; z <= D / 2 + 3; z++) reserved[x][2][z] = true;
    }

    // ------------------------------------------------------------------ machinery

    private boolean free(int x, int f, int z) {
        if (x < 2 || z < 2 || x >= W - 2 || z >= D - 2 || reserved[x][f + 2][z] || isColumn(x, z)) return false;
        int b = base(f);
        return get(x, b + 1, z).isAir() && get(x, b + 2, z).isAir() && !get(x, b, z).isAir();
    }

    private boolean machine(Kind kind, int x, int f, int z, Direction facing) {
        int dy = kind == Kind.PANEL ? 2 : Math.max(1, kind.wallY);
        if (kind == Kind.PANEL || kind.wallY > 0) {
            if (x < 2 || z < 2 || x >= W - 2 || z >= D - 2 || !get(x, base(f) + dy, z).isAir()) return false;
        } else if (!free(x, f, z)) return false;
        set(x, base(f) + dy, z, BackroomsMod.MACHINES.get(kind).defaultBlockState().setValue(MachineBlock.FACING, facing));
        reserved[x][f + 2][z] = true;
        machines++;
        return true;
    }

    private void column(int x, int z, int fromY, int toY, Block block) {
        BlockState s = block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        for (int y = fromY; y <= toY; y++) {
            if (!get(x, y, z).isAir()) return;
            set(x, y, z, s);
        }
    }

    // ------------------------------------------------------------------ the lower floors: hallways and storage rooms

    private static final char ROOM = 'R', HALL = 'C', STAIR = 'S', WALL = 'W', DOOR = 'D', AREA = 'A';

    private enum Use { PIPES, TOOLS, STORE, ELECTRICAL, WORKSHOP, OFFICE, CONTROL, UTILITY, ASBESTOS, MACHINES, SUPPLY, GENERATOR }

    /**
     * A spine corridor down the middle with cross corridors off it, pipes along their
     * ceilings, and storage rooms either side (on floors 0 and 3 the east side is one big
     * machine room instead). Every room gets a doorway to a corridor or to a room that has
     * one.
     */
    private void storageFloor(int f) {
        int b = base(f);
        // floors 1 and 4 have one big machine room in the middle, where the corridors don't go
        boolean big = f == 0 || f == 3;
        int bx0 = SPINES[Math.min(1, SPINES.length - 1)] + 3, bx1 = SPINES[Math.min(3, SPINES.length - 1)] - 1;
        int bz0 = CROSS[Math.min(1, CROSS.length - 1)] + 3, bz1 = CROSS[Math.min(3, CROSS.length - 1)] - 1;
        java.util.function.BiPredicate<Integer, Integer> inBig = (x, z) -> big && x >= bx0 && x <= bx1 && z >= bz0 && z <= bz1;
        char[][] plan = new char[W][D];
        for (int x = 2; x < W - 2; x++) for (int z = 2; z < D - 2; z++) plan[x][z] = ROOM;
        for (int sx : SPINES)
            for (int x = sx; x <= sx + 2; x++) for (int z = 2; z < D - 2; z++) if (!inBig.test(x, z)) plan[x][z] = HALL;
        for (int c : CROSS)
            for (int z = c; z <= c + 2; z++) for (int x = 2; x < W - 2; x++) if (!inBig.test(x, z)) plan[x][z] = HALL;
        // the stairwells and their areas aren't rooms; a corridor runs from each stairwell's door to the nearest corridor
        for (Well w : wells)
            for (int lx = -1; lx <= 18; lx++)
                for (int lz = -1; lz <= 11; lz++) {
                    int x = w.x(lx, lz), z = w.z(lx, lz);
                    if (x >= 2 && z >= 2 && x < W - 2 && z < D - 2) plan[x][z] = AREA;
                }
        for (Well w : wells)
            for (int lz = 12; lz < 60; lz++) {
                boolean reached = false, blocked = false;
                for (int lx = 6; lx <= 9; lx++) {
                    int x = w.x(lx, lz), z = w.z(lx, lz);
                    if (x < 2 || z < 2 || x >= W - 2 || z >= D - 2 || plan[x][z] == AREA) blocked = true;
                    else if (plan[x][z] == HALL) reached = true;
                }
                if (reached || blocked) break;
                for (int lx = 6; lx <= 9; lx++) plan[w.x(lx, lz)][w.z(lx, lz)] = HALL;
            }

        // the blocks between the corridors, split into rooms
        int[] bands = new int[2 * CROSS.length + 2];
        bands[0] = 2;
        for (int i = 0; i < CROSS.length; i++) {
            bands[2 * i + 1] = CROSS[i] - 1;
            bands[2 * i + 2] = CROSS[i] + 3;
        }
        bands[bands.length - 1] = D - 3;
        int[] cols = new int[2 * SPINES.length + 2];
        cols[0] = 2;
        for (int i = 0; i < SPINES.length; i++) {
            cols[2 * i + 1] = SPINES[i] - 1;
            cols[2 * i + 2] = SPINES[i] + 3;
        }
        cols[cols.length - 1] = W - 3;
        for (int i = 0; i < bands.length; i += 2)
            for (int j = 0; j < cols.length; j += 2) {
                if (inBig.test(cols[j], bands[i]) && inBig.test(cols[j + 1], bands[i + 1])) continue;     // the big room: one room
                split(plan, cols[j], cols[j + 1], bands[i], bands[i + 1], 2);
            }
        // a wall wherever a room meets a corridor
        for (int x = 2; x < W - 2; x++)
            for (int z = 2; z < D - 2; z++) {
                if (plan[x][z] != ROOM) continue;
                boolean edge = false;
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++) {
                        char n = plan[x + dx][z + dz];
                        if (n == HALL || n == STAIR) edge = true;
                    }
                if (edge) plan[x][z] = WALL;
            }

        // find the rooms
        int[][] id = new int[W][D];
        List<List<int[]>> cells = new ArrayList<>();
        for (int x = 2; x < W - 2; x++)
            for (int z = 2; z < D - 2; z++) {
                if (plan[x][z] != ROOM || id[x][z] != 0) continue;
                List<int[]> room = new ArrayList<>();
                ArrayDeque<int[]> todo = new ArrayDeque<>();
                int n = cells.size() + 1;
                id[x][z] = n;
                todo.add(new int[]{x, z});
                while (!todo.isEmpty()) {
                    int[] c = todo.poll();
                    room.add(c);
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        int nx = c[0] + d.getStepX(), nz = c[1] + d.getStepZ();
                        if (plan[nx][nz] == ROOM && id[nx][nz] == 0) {
                            id[nx][nz] = n;
                            todo.add(new int[]{nx, nz});
                        }
                    }
                }
                cells.add(room);
            }

        // doorways: to a corridor where there's one, otherwise into a room that's already reachable
        boolean[] linked = new boolean[cells.size() + 1];
        for (int i = 1; i <= cells.size(); i++) {
            List<int[]> spots = doorSpots(plan, id, i, null);
            if (spots.isEmpty()) continue;
            boolean large = cells.get(i - 1).size() > 150;
            for (int k = 0; k < (large ? 3 : 1) && !spots.isEmpty(); k++) door(plan, f, spots.remove(r.nextInt(spots.size())), large);
            linked[i] = true;
        }
        for (boolean changed = true; changed; ) {
            changed = false;
            for (int i = 1; i <= cells.size(); i++) {
                if (linked[i]) continue;
                List<int[]> spots = doorSpots(plan, id, i, linked);
                if (spots.isEmpty()) continue;
                door(plan, f, spots.get(r.nextInt(spots.size())), false);
                linked[i] = changed = true;
            }
        }

        // build the walls: a kick plate, concrete to waist height, brick or concrete above, a band at the top, the odd tag
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int x = 2; x < W - 2; x++)
            for (int z = 2; z < D - 2; z++) {
                char c = plan[x][z];
                if (c != WALL && c != DOOR) continue;
                for (int dy = 1; dy < FH; dy++) {
                    if (c == DOOR && dy <= 3) set(x, b + dy, z, air);
                    else wallBlock(x, b, dy, z, f % 2 == 1);
                }
            }
        // steel trim in the doorways
        for (int x = 2; x < W - 2; x++)
            for (int z = 2; z < D - 2; z++)
                if (plan[x][z] == DOOR)
                    trim(x, b, z, plan[x - 1][z] == WALL || plan[x + 1][z] == WALL ? Direction.Axis.Z : Direction.Axis.X);

        // pipes along the corridor ceilings, and a couple of bulbs
        BlockState pz = BackroomsMod.RUSTED_PIPE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        BlockState px = BackroomsMod.RUSTED_PIPE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int z = 2; z < D - 2; z++)
            for (int dy : new int[]{FH - 2, FH - 3})
                if (plan[SX][z] == HALL && get(SX, b + dy, z).isAir()) set(SX, b + dy, z, pz);
        for (int c : CROSS)
            for (int x = 2; x < W - 2; x++)
                if (plan[x][c] == HALL && get(x, b + FH - 2, c).isAir()) set(x, b + FH - 2, c, px);
        for (int t = 0, made = 0; t < 40 && made < 2; t++) {
            int z = 4 + r.nextInt(D - 8);
            if (plan[SX + 1][z] != HALL || !get(SX + 1, b + FH - 1, z).isAir()) continue;
            set(SX + 1, b + FH - 1, z, BackroomsMod.FISHER_MILL_BULB.defaultBlockState());
            bulbs++;
            made++;
        }

        // and fill the rooms: the west side of the second floor is the offices
        boolean workshop = f != 2;
        for (List<int[]> room : cells) {
            rooms++;
            Use use;
            boolean west = room.stream().allMatch(c -> c[0] < SX);
            if (room.size() > 150) use = Use.MACHINES;
            else if (f == 1 && west) use = Use.OFFICE;
            else if (!workshop && room.size() >= 40) { use = Use.WORKSHOP; workshop = true; }
            else use = randomUse();
            if (use == Use.MACHINES) {
                int xa = W, xb = 0, za = D, zb = 0;
                for (int[] c : room) { xa = Math.min(xa, c[0]); xb = Math.max(xb, c[0]); za = Math.min(za, c[1]); zb = Math.max(zb, c[1]); }
                if (f == 0) blowerHall(f, xa + 2, xb - 2, za + 2, zb - 2);
                else rollerHall(f, xa + 2, xb - 3, za + 2, zb - 2);
            } else furnish(f, room, use);
        }
    }

    /** Splits a block of rooms with a wall across its longer side, and maybe the halves again. */
    private void split(char[][] plan, int xa, int xb, int za, int zb, int depth) {
        int w = xb - xa + 1, d = zb - za + 1;
        if (depth == 0 || (depth == 1 && r.nextFloat() < 0.5f)) return;
        if (w >= d && w >= 10) {
            int m = xa + w / 2 - 1 + r.nextInt(3);
            for (int z = za; z <= zb; z++) if (plan[m][z] == ROOM) plan[m][z] = WALL;
            split(plan, xa, m - 1, za, zb, depth - 1);
            split(plan, m + 1, xb, za, zb, depth - 1);
        } else if (d >= 10) {
            int m = za + d / 2 - 1 + r.nextInt(3);
            for (int x = xa; x <= xb; x++) if (plan[x][m] == ROOM) plan[x][m] = WALL;
            split(plan, xa, xb, za, m - 1, depth - 1);
            split(plan, xa, xb, m + 1, zb, depth - 1);
        }
    }

    /**
     * Straight bits of wall with room {@code i} on one side and, on the other, a corridor
     * ({@code linked} null) or a room that's already reachable. {x, z, dx, dz} where (dx, dz)
     * points across the wall.
     */
    private static List<int[]> doorSpots(char[][] plan, int[][] id, int i, boolean[] linked) {
        List<int[]> out = new ArrayList<>();
        for (int x = 3; x < W - 3; x++)
            for (int z = 3; z < D - 3; z++) {
                if (plan[x][z] != WALL) continue;
                for (int[] a : new int[][]{{1, 0}, {0, 1}}) {
                    int dx = a[0], dz = a[1];
                    if (plan[x + dz][z + dx] != WALL || plan[x - dz][z - dx] != WALL) continue;     // a straight run, not a corner
                    if (isColumn(x - dx, z - dz) || isColumn(x + dx, z + dz)) continue;              // not opening onto a column
                    char p = plan[x - dx][z - dz], q = plan[x + dx][z + dz];
                    int ip = id[x - dx][z - dz], iq = id[x + dx][z + dz];
                    boolean ok;
                    if (linked == null) ok = ip == i && (q == HALL || q == STAIR) || iq == i && (p == HALL || p == STAIR);
                    else ok = ip == i && iq > 0 && linked[iq] || iq == i && ip > 0 && linked[ip];
                    if (ok) out.add(new int[]{x, z, dx, dz});
                }
            }
        return out;
    }

    private void door(char[][] plan, int f, int[] s, boolean wide) {
        int x = s[0], z = s[1], dx = s[2], dz = s[3];
        plan[x][z] = DOOR;
        reserved[x - dx][f + 2][z - dz] = reserved[x + dx][f + 2][z + dz] = true;
        int nx = x + dz, nz = z + dx;
        if (wide && plan[nx][nz] == WALL && plan[nx - dx][nz - dz] != WALL && plan[nx + dx][nz + dz] != WALL) {
            plan[nx][nz] = DOOR;
            reserved[nx - dx][f + 2][nz - dz] = reserved[nx + dx][f + 2][nz + dz] = true;
        }
    }

    /** The way out from a wall, if (x, z) has one right behind it. */
    private Direction awayFromWall(int x, int b, int z) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int wx = x - d.getStepX(), wz = z - d.getStepZ();
            if (get(wx, b + 1, wz).isSolidRender() && get(wx, b + 2, wz).isSolidRender()) return d;
        }
        return null;
    }

    private static boolean nearColumn(int x, int z, int d) {
        for (int dx = -d; dx <= d; dx++)
            for (int dz = -d; dz <= d; dz++) if (isColumn(x + dx, z + dz)) return true;
        return false;
    }

    private boolean clearAround(int x, int f, int z) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                if (reserved[x + dx][f + 2][z + dz] || isColumn(x + dx, z + dz)) return false;
        return true;
    }

    private Use randomUse() {
        float t = r.nextFloat();
        return t < 0.2f ? Use.PIPES : t < 0.33f ? Use.TOOLS : t < 0.5f ? Use.STORE : t < 0.58f ? Use.ELECTRICAL
                : t < 0.75f ? Use.UTILITY : t < 0.87f ? Use.CONTROL : Use.OFFICE;
    }

    /** One block of wall: a kick plate at the bottom, concrete to waist height, brick (or concrete) above, a band at the top. */
    private void wallBlock(int x, int b, int dy, int z, boolean allConcrete) {
        BlockState s;
        if (dy == 1) s = BackroomsMod.FISHER_MILL_CONCRETE_BASE.defaultBlockState();
        else if (dy == FH - 1) s = (allConcrete ? BackroomsMod.FISHER_MILL_CONCRETE_TOP : BackroomsMod.FISHER_MILL_BRICK_TOP).defaultBlockState();
        else if (dy == 2 || allConcrete) s = r.nextFloat() < 0.025f ? tag(true, x, b + dy, z) : null;
        else s = dy == 3 && r.nextFloat() < 0.025f ? tag(false, x, b + dy, z) : null;
        if (s == null) s = (dy == 2 || allConcrete ? BackroomsMod.FISHER_MILL_CONCRETE : BackroomsMod.FISHER_MILL_BRICK).defaultBlockState();
        set(x, b + dy, z, s);
    }

    /** Steel trim up the sides of a doorway (where there's wall beside it) and across its top. {@code axis}: the way through. */
    private void trim(int x, int b, int z, Direction.Axis axis) {
        int ax = axis == Direction.Axis.Z ? 1 : 0, az = 1 - ax;          // along the wall
        boolean a = get(x - ax, b + 1, z - az).isSolidRender(), bb = get(x + ax, b + 1, z + az).isSolidRender();
        for (int dy = 1; dy <= 3; dy++) {
            if (!get(x, b + dy, z).isAir()) continue;
            set(x, b + dy, z, BackroomsMod.DOOR_TRIM.defaultBlockState().setValue(DoorTrimBlock.AXIS, axis)
                    .setValue(DoorTrimBlock.POST_A, a).setValue(DoorTrimBlock.POST_B, bb).setValue(DoorTrimBlock.TOP, dy == 3));
        }
    }

    /** Racks, shelves, desks, consoles and junk: along the walls mostly, a few things standing in the middle. */
    /** How many industrial research sites this mill has (the device's intermediate research: benches and a terminal). */
    private int researchSites;
    public static float RESEARCH_SITE_CHANCE = 0.35f;

    private void furnish(int f, List<int[]> room, Use use) {
        int b = base(f);
        if ((use == Use.CONTROL || use == Use.OFFICE) && researchSites < 2 && r.nextFloat() < RESEARCH_SITE_CHANCE) {
            int placed = 0;
            for (int[] c : room) {
                int x = c[0], z = c[1];
                Direction away = awayFromWall(x, b, z);
                if (away == null || !free(x, f, z) || placed >= 4) continue;
                BlockState st = placed < 3
                        ? net.lal.backrooms.rdd.RddResearch.LAB_BENCH.defaultBlockState().setValue(net.lal.backrooms.rdd.RddResearch.Bench.TIER, 2)
                        : net.lal.backrooms.rdd.RddResearch.TERMINAL.defaultBlockState().setValue(net.lal.backrooms.rdd.RddResearch.Terminal.DOC, 6 + r.nextInt(3));
                set(x, b + 1, z, st.setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, away));
                reserved[x][f + 2][z] = true;
                placed++;
                if (placed == 1) researchSites++;
            }
        }
        BlockState crate = BackroomsMod.MACHINES.get(Kind.CRATE).defaultBlockState();
        for (int[] c : room) {
            int x = c[0], z = c[1];
            if (reserved[x][f + 2][z] || isColumn(x, z)) continue;
            Direction away = awayFromWall(x, b, z);
            float t = r.nextFloat(), u = r.nextFloat();
            if (away != null && r.nextFloat() < (use == Use.ASBESTOS ? 0.06f : 0.011f) && chest(f, x, z, away)) continue;
            if (away != null) {
                Kind k = switch (use) {
                    case PIPES -> t < 0.35f ? Kind.PIPE_SHELF : t < 0.55f ? Kind.PIPE_RACK : t < 0.6f ? Kind.DRUM : null;
                    case TOOLS -> t < 0.3f ? Kind.TOOL_RACK : t < 0.45f ? Kind.WORKBENCH : t < 0.6f ? Kind.SHELF : null;
                    case WORKSHOP -> t < 0.35f ? Kind.WORKBENCH : t < 0.6f ? Kind.TOOL_RACK : t < 0.7f ? Kind.PIPE_SHELF : null;
                    case STORE -> t < 0.3f ? Kind.SHELF : t < 0.4f ? Kind.PIPE_SHELF : t < 0.55f ? Kind.CRATE : t < 0.65f ? Kind.SACKS : null;
                    case ELECTRICAL -> t < 0.25f ? Kind.PANEL : t < 0.35f ? Kind.MOTOR : t < 0.45f ? Kind.LEVER_BOX : null;
                    case OFFICE -> t < 0.3f ? Kind.FILING_CABINET : t < 0.42f ? Kind.DESK : t < 0.5f ? Kind.SHELF : null;
                    case CONTROL -> t < 0.4f ? Kind.CONTROL_DESK : t < 0.5f ? Kind.FILING_CABINET : null;
                    case UTILITY -> t < 0.15f ? Kind.BOILER : t < 0.3f ? Kind.TANK : t < 0.4f ? Kind.DRUM : t < 0.48f ? Kind.PIPE_SHELF : null;
                    case ASBESTOS -> t < 0.25f ? Kind.PIPE_RACK : t < 0.35f ? Kind.BOILER : t < 0.45f ? Kind.DRUM : t < 0.55f ? Kind.PIPE_SHELF : null;
                    case SUPPLY -> t < 0.35f ? Kind.SHELF : t < 0.5f ? Kind.PIPE_SHELF : t < 0.62f ? Kind.CRATE : t < 0.7f ? Kind.SACKS : t < 0.76f ? Kind.DRUM : null;
                    case GENERATOR -> t < 0.2f ? Kind.GENERATOR : t < 0.32f ? Kind.PANEL : t < 0.42f ? Kind.DRUM : t < 0.48f ? Kind.TANK : null;
                    default -> null;
                };
                if (k != null) {
                    machine(k, x, f, z, away);
                    if (k == Kind.DESK || k == Kind.CONTROL_DESK) machine(Kind.CHAIR, x + away.getStepX(), f, z + away.getStepZ(), away.getOpposite());
                }
                // and something on the wall above
                Kind onWall = switch (use) {
                    case OFFICE -> u < 0.06f ? Kind.CALENDAR : u < 0.1f ? Kind.CLOCK : u < 0.16f ? Kind.WALL_SHELF : null;
                    case CONTROL -> u < 0.12f ? Kind.LEVER_BOX : u < 0.24f ? Kind.BUTTON_STATION : u < 0.32f ? Kind.PANEL : u < 0.36f ? Kind.CLOCK : null;
                    case UTILITY, ELECTRICAL, GENERATOR -> u < 0.12f ? Kind.PANEL : u < 0.2f ? Kind.LEVER_BOX : u < 0.26f ? Kind.OUTLET : null;
                    case TOOLS, WORKSHOP, STORE, PIPES, SUPPLY -> u < 0.1f ? Kind.WALL_SHELF : u < 0.14f ? Kind.OUTLET : null;
                    default -> null;
                };
                if (onWall != null) machine(onWall, x, f, z, away);
            } else if (clearAround(x, f, z)) {
                Kind k = switch (use) {
                    case PIPES -> t < 0.06f ? Kind.PIPE_RACK : t < 0.1f ? Kind.PIPE_SHELF : t < 0.13f ? Kind.DRUM : null;
                    case TOOLS, WORKSHOP -> t < 0.06f ? Kind.WORKBENCH : t < 0.09f ? Kind.CRATE : null;
                    case STORE -> t < 0.08f ? Kind.CRATE : t < 0.13f ? Kind.SACKS : t < 0.15f ? Kind.DRUM : null;
                    case ELECTRICAL -> t < 0.05f ? Kind.MOTOR : null;
                    case OFFICE -> t < 0.14f ? Kind.DESK : null;
                    case CONTROL -> t < 0.06f ? Kind.CONTROL_DESK : null;
                    case UTILITY, ASBESTOS -> t < 0.07f ? Kind.VALVE : t < 0.1f ? Kind.BOILER : null;
                    case SUPPLY -> t < 0.1f ? Kind.CRATE : t < 0.15f ? Kind.SACKS : t < 0.18f ? Kind.DRUM : null;
                    case GENERATOR -> t < 0.14f ? Kind.GENERATOR : t < 0.18f ? Kind.TANK : t < 0.21f ? Kind.DRUM : null;
                    default -> null;
                };
                Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
                if (k != null && machine(k, x, f, z, d)) {
                    if (k == Kind.CRATE && r.nextFloat() < 0.4f) set(x, b + 2, z, crate);
                    if (k == Kind.DESK || k == Kind.CONTROL_DESK) machine(Kind.CHAIR, x + d.getStepX(), f, z + d.getStepZ(), d.getOpposite());
                } else if (k == null && (use == Use.PIPES || use == Use.UTILITY) && t > 0.96f && free(x, f, z)) {
                    column(x, z, b + 1, use == Use.UTILITY ? b + FH - 1 : b + 1 + r.nextInt(3), BackroomsMod.RUSTED_PIPE);   // pipe lengths, or a riser
                    reserved[x][f + 2][z] = true;
                }
            }
        }
    }

    // ------------------------------------------------------------------ the stairwells, their hallways and their areas

    private void res(int f, int x, int z) {
        if (x >= 0 && z >= 0 && x < W && z < D) reserved[x][f + 2][z] = true;
    }

    /** The stairwell and the area beside it, and on the open floors the hallway out of it, kept clear of everything else. */
    private void reserveWell(int f, Well w) {
        for (int lx = -1; lx <= 18; lx++) for (int lz = -1; lz <= 11; lz++) res(f, w.x(lx, lz), w.z(lx, lz));
        if (f >= STORAGE_FLOORS) for (int lx = 5; lx <= 10; lx++) for (int lz = 12; lz <= 21; lz++) res(f, w.x(lx, lz), w.z(lx, lz));
        // nothing painted or put in a sliding door's way
        for (int lx = 5; lx <= 8; lx++) noPaint[w.x(lx, 10)][w.z(lx, 10)] = true;
        for (int lz = 2; lz <= 5; lz++) noPaint[w.x(9, lz)][w.z(9, lz)] = true;
    }

    // ------------------------------------------------------------------ the basements

    /** Whether (x, z) is in a stairwell's box or the area beside it. */
    private static boolean inWell(Well w, int x, int z) {
        int dx = x - w.ox, dz = z - w.oz;
        int lx = dx * w.u.getStepX() + dz * w.u.getStepZ(), lz = dx * w.v.getStepX() + dz * w.v.getStepZ();
        return lx >= -1 && lx <= 18 && lz >= -1 && lz <= 11;
    }

    /** Momo's den, in the muddy basement's south-west corner: inside x DEN_X0..DEN_X1, z DEN_Z0..DEN_Z1, the door in its north wall. */
    private static final int DEN_X0 = 3, DEN_X1 = 24, DEN_Z0 = D - 22, DEN_Z1 = D - 4, DEN_DOOR_X = 12;

    private static boolean inDen(int x, int z) {
        return x >= DEN_X0 - 1 && x <= DEN_X1 + 1 && z >= DEN_Z0 - 2 && z <= DEN_Z1 + 1;
    }

    /**
     * Two basements under the mill: the muddy one (floor -1), mud underfoot, and the flooded
     * one under it (floor -2), two blocks of black water. Damp brick and concrete, with moss
     * growing up every wall, columns, and hardly any light.
     */
    private static final float MOSSY = 0.15f;

    /** Damp brick: plain mostly, mossy here and there. */
    private BlockState dampBrick() {
        return (r.nextFloat() < MOSSY ? BackroomsMod.FISHER_MILL_MOSSY_BRICK : BackroomsMod.FISHER_MILL_BRICK).defaultBlockState();
    }

    private BlockState dampConcrete() {
        return (r.nextFloat() < MOSSY ? BackroomsMod.FISHER_MILL_MOSSY_CONCRETE : BackroomsMod.FISHER_MILL_CONCRETE).defaultBlockState();
    }

    private void basementShell() {
        BlockState mud = BackroomsMod.FISHER_MILL_MUD.defaultBlockState(), floor = BackroomsMod.FISHER_MILL_CONCRETE.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        for (int x = 0; x < W; x++)
            for (int z = 0; z < D; z++)
                for (int y = -2 * FH; y < 0; y++) {
                    boolean outer = x == 0 || z == 0 || x == W - 1 || z == D - 1, inner = x == 1 || z == 1 || x == W - 2 || z == D - 2;
                    BlockState s;
                    if (outer) s = dampBrick();
                    else if (y == -2 * FH) s = floor;
                    else if (y == -FH) s = mud;
                    else if (inner) s = r.nextFloat() < 0.3f ? dampBrick() : dampConcrete();
                    else s = air;
                    set(x, y, z, s);
                }
        for (int f = -2; f <= -2; f++) {                                  // the flooded one: columns (the muddy one gets a Level 0 plan)
            int b = base(f);
            for (int x = 2; x < W - 2; x++)
                for (int z = 2; z < D - 2; z++)
                    if (isColumn(x, z) && !inWell(wells[0], x, z) && !inDen(x, z))
                        for (int dy = 1; dy < FH; dy++) set(x, b + dy, z, dampConcrete());
        }
    }

    /** The muddy basement's plan, per column: -1 kept out of it (the stairwell, the den), 0 wall, else the headroom. */
    private int[][] baseHead;

    private boolean basementKeptOut(int x, int z) {
        Well w = wells[0];
        int dx = x - w.ox, dz = z - w.oz;
        int lx = dx * w.u.getStepX() + dz * w.u.getStepZ(), lz = dx * w.v.getStepX() + dz * w.v.getStepZ();
        return lx >= -1 && lx <= 10 && lz >= -1 && lz <= 11 || inDen(x, z);
    }

    /**
     * The muddy basement: hallways and rooms, like the floors above, with Level 0 in among them.
     * The same grid of hallways as upstairs (three wide, pipes along the ceilings), a corridor
     * from the stairwell's door and one up to Momo's door. A few big stretches (two or three
     * blocks each way, no hallways through them) and about three in ten of the other blocks are
     * filled with a piece of a Level 0 floor plan (mazes,
     * pillar halls, parallel halls, offices, partitions, nested rings of rooms, big rooms, and
     * Level 0's crawlspaces and low doorways under a low concrete ceiling) opening onto the
     * hallways through doorways of their own; the rest are walled rooms with trimmed doorways
     * (supply closets, generator rooms, equipment rooms). Anything left cut off is joined back on.
     */
    private void basementRooms() {
        int f = -1, b = base(f);
        Well w = wells[0];
        int iw = W - 4, id = D - 4;
        int S = net.lal.backrooms.BackroomsGenerator.SIZE;
        net.lal.backrooms.BackroomsGenerator.Layout L = net.lal.backrooms.BackroomsGenerator.plan(r, false, -1, -1,
                x0 - 4000, z0 - 4000, level.getSeed() ^ 0x5EEDL);
        int ox = 1 + r.nextInt(S - 2 - iw), oz = 1 + r.nextInt(S - 2 - id);
        final char LZ = 'L';                                              // a Level 0 column: its headroom says wall or not
        char[][] plan = new char[W][D];
        int[][] head = new int[W][D];
        for (int x = 2; x < W - 2; x++)
            for (int z = 2; z < D - 2; z++) {
                if (basementKeptOut(x, z)) { plan[x][z] = AREA; head[x][z] = -1; continue; }
                plan[x][z] = LZ;
                int a = L.airTop[ox + x - 2][oz + z - 2];
                head[x][z] = a <= 0 ? 0 : Math.min(a, FH - 1);
            }
        int[] bands = new int[2 * CROSS.length + 2];
        bands[0] = 2;
        for (int i = 0; i < CROSS.length; i++) { bands[2 * i + 1] = CROSS[i] - 1; bands[2 * i + 2] = CROSS[i] + 3; }
        bands[bands.length - 1] = D - 3;
        int[] cols = new int[2 * SPINES.length + 2];
        cols[0] = 2;
        for (int i = 0; i < SPINES.length; i++) { cols[2 * i + 1] = SPINES[i] - 1; cols[2 * i + 2] = SPINES[i] + 3; }
        cols[cols.length - 1] = W - 3;
        int rows = CROSS.length + 1, ncols = SPINES.length + 1;
        // a few big stretches of Level 0: 2 x 2 or 3 x 2 blocks with no hallways through them
        int[][] zone = new int[rows][ncols];
        List<int[]> zones = new ArrayList<>();
        for (int t = 0; t < 60 && zones.size() < 4; t++) {
            int zw = r.nextBoolean() ? 3 : 2, zh = 2;
            int i0 = r.nextInt(rows - zh + 1), j0 = r.nextInt(ncols - zw + 1);
            boolean free = true;
            for (int i = i0; i < i0 + zh; i++) for (int j = j0; j < j0 + zw; j++) if (zone[i][j] != 0) free = false;
            if (!free) continue;
            zones.add(new int[]{i0, j0, i0 + zh - 1, j0 + zw - 1});
            for (int i = i0; i < i0 + zh; i++) for (int j = j0; j < j0 + zw; j++) zone[i][j] = zones.size();
        }
        // which block row (or -1 - n for the n-th cross hallway) a z is in, and block column for an x
        java.util.function.IntUnaryOperator rowOf = z -> {
            for (int i = 0; i < rows; i++) if (z >= bands[2 * i] && z <= bands[2 * i + 1]) return i;
            for (int m = 0; m < CROSS.length; m++) if (z >= CROSS[m] && z <= CROSS[m] + 2) return -1 - m;
            return Integer.MIN_VALUE;
        };
        java.util.function.IntUnaryOperator colOf = x -> {
            for (int j = 0; j < ncols; j++) if (x >= cols[2 * j] && x <= cols[2 * j + 1]) return j;
            for (int m = 0; m < SPINES.length; m++) if (x >= SPINES[m] && x <= SPINES[m] + 2) return -1 - m;
            return Integer.MIN_VALUE;
        };
        java.util.function.BiPredicate<int[], int[]> sameZone = (rs, cs) -> {     // all these blocks in one zone
            int zid = zone[rs[0]][cs[0]];
            if (zid == 0) return false;
            for (int i : rs) for (int j : cs) if (zone[i][j] != zid) return false;
            return true;
        };
        // the hallways (not through the big stretches of Level 0)
        for (int k = 0; k < SPINES.length; k++)
            for (int x = SPINES[k]; x <= SPINES[k] + 2; x++)
                for (int z = 2; z < D - 2; z++) {
                    if (plan[x][z] == AREA) continue;
                    int ro = rowOf.applyAsInt(z);
                    boolean inside = ro >= 0 ? sameZone.test(new int[]{ro}, new int[]{k, k + 1})
                            : ro != Integer.MIN_VALUE && sameZone.test(new int[]{-1 - ro, -ro}, new int[]{k, k + 1});
                    if (!inside) plan[x][z] = HALL;
                }
        for (int m = 0; m < CROSS.length; m++)
            for (int z = CROSS[m]; z <= CROSS[m] + 2; z++)
                for (int x = 2; x < W - 2; x++) {
                    if (plan[x][z] == AREA) continue;
                    int co = colOf.applyAsInt(x);
                    boolean inside = co >= 0 ? sameZone.test(new int[]{m, m + 1}, new int[]{co})
                            : co != Integer.MIN_VALUE && sameZone.test(new int[]{m, m + 1}, new int[]{-1 - co, -co});
                    if (!inside) plan[x][z] = HALL;
                }
        for (int lz = 12; lz < 60; lz++) {                                 // from the stairwell's door
            boolean reached = false, blocked = false;
            for (int lx = 6; lx <= 9; lx++) {
                int x = w.x(lx, lz), z = w.z(lx, lz);
                if (x < 2 || z < 2 || x >= W - 2 || z >= D - 2 || plan[x][z] == AREA) blocked = true;
                else if (plan[x][z] == HALL) reached = true;
            }
            if (reached || blocked) break;
            for (int lx = 6; lx <= 9; lx++) plan[w.x(lx, lz)][w.z(lx, lz)] = HALL;
        }
        for (int z = DEN_Z0 - 3; z > 2; z--) {                             // up to her door
            boolean reached = false;
            for (int x = DEN_DOOR_X - 2; x <= DEN_DOOR_X + 1; x++) if (plan[x][z] == HALL) reached = true;
            if (reached) break;
            for (int x = DEN_DOOR_X - 2; x <= DEN_DOOR_X + 1; x++) plan[x][z] = HALL;
        }
        // a wall along every hallway (and round the stairwell and the den)
        for (int x = 2; x < W - 2; x++)
            for (int z = 2; z < D - 2; z++) {
                if (plan[x][z] == HALL || plan[x][z] == AREA) continue;
                boolean edge = false;
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++) {
                        char n = plan[x + dx][z + dz];
                        if (n == HALL || n == AREA) edge = true;
                    }
                if (edge) plan[x][z] = WALL;
            }
        // the blocks between the hallways: the big stretches of Level 0, then each other block walled rooms or a little piece of Level 0
        List<int[]> level0Blocks = new ArrayList<>();
        for (int[] zn : zones) level0Blocks.add(new int[]{cols[2 * zn[1]], cols[2 * zn[3] + 1], bands[2 * zn[0]], bands[2 * zn[2] + 1]});
        for (int i = 0; i < bands.length; i += 2)
            for (int j = 0; j < cols.length; j += 2) {
                int xa = cols[j], xb = cols[j + 1], za = bands[i], zb = bands[i + 1];
                if (xb - xa < 4 || zb - za < 4 || zone[i / 2][j / 2] != 0) continue;
                if (r.nextFloat() < 0.7f) {
                    for (int x = xa; x <= xb; x++) for (int z = za; z <= zb; z++) if (plan[x][z] == LZ) plan[x][z] = ROOM;
                    split(plan, xa, xb, za, zb, 2);
                } else level0Blocks.add(new int[]{xa, xb, za, zb});
            }
        // the walled rooms: find them, and give each a doorway (to a hallway, or into a room that has one)
        int[][] ids = new int[W][D];
        List<List<int[]>> cells = new ArrayList<>();
        for (int x = 2; x < W - 2; x++)
            for (int z = 2; z < D - 2; z++) {
                if (plan[x][z] != ROOM || ids[x][z] != 0) continue;
                List<int[]> room = new ArrayList<>();
                ArrayDeque<int[]> todo = new ArrayDeque<>();
                int n = cells.size() + 1;
                ids[x][z] = n;
                todo.add(new int[]{x, z});
                while (!todo.isEmpty()) {
                    int[] c = todo.poll();
                    room.add(c);
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        int nx = c[0] + d.getStepX(), nz = c[1] + d.getStepZ();
                        if (plan[nx][nz] == ROOM && ids[nx][nz] == 0) { ids[nx][nz] = n; todo.add(new int[]{nx, nz}); }
                    }
                }
                cells.add(room);
            }
        boolean[] linked = new boolean[cells.size() + 1];
        for (int i = 1; i <= cells.size(); i++) {
            List<int[]> spots = doorSpots(plan, ids, i, null);
            if (spots.isEmpty()) continue;
            door(plan, f, spots.get(r.nextInt(spots.size())), cells.get(i - 1).size() > 150);
            linked[i] = true;
        }
        for (boolean changed = true; changed; ) {
            changed = false;
            for (int i = 1; i <= cells.size(); i++) {
                if (linked[i]) continue;
                List<int[]> spots = doorSpots(plan, ids, i, linked);
                if (spots.isEmpty()) continue;
                door(plan, f, spots.get(r.nextInt(spots.size())), false);
                linked[i] = changed = true;
            }
        }
        // the Level 0 blocks: doorways onto the hallways round them (more for the big stretches)
        for (int[] bl : level0Blocks) {
            int doors = (bl[1] - bl[0]) * (bl[3] - bl[2]) > 600 ? 6 : 3;
            List<int[]> spots = new ArrayList<>();
            for (int x = bl[0] - 1; x <= bl[1] + 1; x++)
                for (int z = bl[2] - 1; z <= bl[3] + 1; z++) {
                    if (x < 3 || z < 3 || x >= W - 3 || z >= D - 3 || plan[x][z] != WALL) continue;
                    for (int[] a : new int[][]{{1, 0}, {0, 1}}) {
                        int dx = a[0], dz = a[1];
                        char p1 = plan[x - dx][z - dz], p2 = plan[x + dx][z + dz];
                        boolean in1 = p1 == LZ && head[x - dx][z - dz] >= 3, in2 = p2 == LZ && head[x + dx][z + dz] >= 3;
                        if (plan[x + dz][z + dx] == WALL && plan[x - dz][z - dx] == WALL && (in1 && p2 == HALL || in2 && p1 == HALL))
                            spots.add(new int[]{x, z, dx, dz});
                    }
                }
            java.util.Collections.shuffle(spots, new java.util.Random(r.nextLong()));
            List<int[]> made = new ArrayList<>();
            for (int[] sp : spots) {
                if (made.size() >= doors) break;
                if (made.stream().anyMatch(m -> Math.abs(m[0] - sp[0]) + Math.abs(m[1] - sp[1]) < 12)) continue;
                door(plan, f, sp, true);
                made.add(sp);
            }
        }
        // headroom from the plan
        for (int x = 2; x < W - 2; x++)
            for (int z = 2; z < D - 2; z++)
                switch (plan[x][z]) {
                    case 'C' -> { head[x][z] = FH - 1; res(f, x, z); }          // hallways: kept clear
                    case 'R' -> head[x][z] = FH - 1;
                    case 'W' -> head[x][z] = 0;
                    case 'D' -> head[x][z] = 3;
                    default -> { }
                }
        // join up anything cut off: dig the cheapest way through to the rest
        int sx = w.x(7, 13), sz = w.z(7, 13);
        for (int pass = 0; pass < 200; pass++) {
            boolean[][] reached = new boolean[W][D];
            ArrayDeque<int[]> q = new ArrayDeque<>();
            reached[sx][sz] = true;
            q.add(new int[]{sx, sz});
            while (!q.isEmpty()) {
                int[] c = q.poll();
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int nx = c[0] + d.getStepX(), nz = c[1] + d.getStepZ();
                    if (nx < 2 || nz < 2 || nx >= W - 2 || nz >= D - 2 || reached[nx][nz] || head[nx][nz] < 2) continue;
                    reached[nx][nz] = true;
                    q.add(new int[]{nx, nz});
                }
            }
            int[] lost = null;
            for (int x = 2; x < W - 2 && lost == null; x++)
                for (int z = 2; z < D - 2 && lost == null; z++) if (head[x][z] >= 2 && !reached[x][z]) lost = new int[]{x, z};
            if (lost == null) break;
            int[][] cost = new int[W][D];
            int[][][] from = new int[W][D][];
            for (int[] row : cost) java.util.Arrays.fill(row, Integer.MAX_VALUE);
            ArrayDeque<int[]> dq = new ArrayDeque<>();
            cost[lost[0]][lost[1]] = 0;
            dq.add(lost);
            int[] hit = null;
            while (!dq.isEmpty()) {
                int[] c = dq.pollFirst();
                if (reached[c[0]][c[1]]) { hit = c; break; }
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int nx = c[0] + d.getStepX(), nz = c[1] + d.getStepZ();
                    if (nx < 2 || nz < 2 || nx >= W - 2 || nz >= D - 2 || head[nx][nz] < 0) continue;
                    int step = head[nx][nz] >= 2 ? 0 : 1, nc = cost[c[0]][c[1]] + step;
                    if (nc >= cost[nx][nz]) continue;
                    cost[nx][nz] = nc;
                    from[nx][nz] = c;
                    if (step == 0) dq.addFirst(new int[]{nx, nz}); else dq.addLast(new int[]{nx, nz});
                }
            }
            if (hit == null) {
                for (int x = 2; x < W - 2; x++) for (int z = 2; z < D - 2; z++) if (head[x][z] >= 2 && !reached[x][z]) head[x][z] = 0;
                continue;
            }
            for (int[] c = hit; c != null; c = from[c[0]][c[1]])
                if (head[c[0]][c[1]] >= 0 && head[c[0]][c[1]] < 3) { head[c[0]][c[1]] = 3; res(f, c[0], c[1]); }
        }
        baseHead = head;

        // build it
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int x = 2; x < W - 2; x++)
            for (int z = 2; z < D - 2; z++) {
                int h = head[x][z];
                if (h < 0) continue;
                for (int dy = 1; dy < FH; dy++) {
                    if (dy <= h) set(x, b + dy, z, air);
                    else if (h > 0) set(x, b + dy, z, dampConcrete());                         // a low ceiling, or a lintel
                    else if (dy == 1) set(x, b + dy, z, BackroomsMod.FISHER_MILL_CONCRETE_BASE.defaultBlockState());
                    else if (dy == FH - 1) set(x, b + dy, z, BackroomsMod.FISHER_MILL_CONCRETE_TOP.defaultBlockState());
                    else set(x, b + dy, z, dy <= 2 ? dampConcrete() : dampBrick());
                }
            }
        for (int x = 2; x < W - 2; x++)
            for (int z = 2; z < D - 2; z++)
                if (plan[x][z] == DOOR)
                    trim(x, b, z, plan[x - 1][z] == WALL || plan[x + 1][z] == WALL ? Direction.Axis.Z : Direction.Axis.X);
        BlockState px = BackroomsMod.RUSTED_PIPE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int c : CROSS)
            for (int x = 2; x < W - 2; x++)
                if (plan[x][c] == HALL && get(x, b + FH - 2, c).isAir()) set(x, b + FH - 2, c, px);

        // what's in the walled rooms
        for (List<int[]> room : cells) {
            rooms++;
            float t = r.nextFloat();
            Use use = room.size() < 40 ? Use.SUPPLY
                    : room.size() > 150 ? Use.GENERATOR
                    : t < 0.2f ? Use.SUPPLY : t < 0.55f ? Use.GENERATOR : t < 0.72f ? Use.UTILITY : t < 0.86f ? Use.ELECTRICAL : t < 0.94f ? Use.PIPES : Use.TOOLS;
            furnish(f, room, use);
            if (use == Use.GENERATOR) generators++;
            else if (use == Use.SUPPLY) closets++;
        }
        // and in the Level 0 blocks, by what kind of district each bit is
        for (int[] bl : level0Blocks)
            for (var dist : L.districts) {
                Use use = switch (dist.kind()) {
                    case OFFICES, NESTED -> Use.SUPPLY;
                    case PARTITIONS, BIG_ROOM, TALL_HALL -> Use.GENERATOR;
                    case PILLAR_HALL -> Use.UTILITY;
                    case PARALLEL_HALLS -> Use.PIPES;
                    default -> null;                                      // mazes and hallways: bare, like Level 0
                };
                if (use == null) continue;
                List<int[]> here = new ArrayList<>();
                for (int x = bl[0]; x <= bl[1]; x++)
                    for (int z = bl[2]; z <= bl[3]; z++)
                        if (plan[x][z] == LZ && dist.contains(ox + x - 2, oz + z - 2) && head[x][z] >= 4 && roomy(head, x, z)) here.add(new int[]{x, z});
                if (here.size() < 12) continue;
                furnish(f, here, use);
            }
    }

    /** Somewhere with room round it (not a narrow passage), so furniture there can't block the way. */
    private static boolean roomy(int[][] head, int x, int z) {
        int open = 0;
        for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
                int nx = x + dx, nz = z + dz;
                if (nx >= 2 && nz >= 2 && nx < W - 2 && nz < D - 2 && head[nx][nz] >= 4) open++;
            }
        return open >= 17;
    }

    /** The north stairwell's walls down in the basements, with a plain doorway out. */
    private void basementWell(int f, Well w) {
        int b = base(f);
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int lx = -1; lx <= 10; lx++)
            for (int lz = 0; lz <= 11; lz++) {
                if (!(lx == -1 || lx == 10 || lz == 11)) continue;
                for (int dy = 1; dy < FH; dy++) set(w.x(lx, lz), b + dy, w.z(lx, lz), dampConcrete());
            }
        for (int lx = 7; lx <= 8; lx++) {
            for (int dy = 1; dy <= 3; dy++) set(w.x(lx, 11), b + dy, w.z(lx, 11), air);
            trim(w.x(lx, 11), b, w.z(lx, 11), w.v.getAxis());
        }
    }

    /** Moss on the walls and hanging from the ceiling, moss on the mud, the odd printed picture of her, junk, two or three dim lamps. */
    private void basementDressing(int f) {
        int b = base(f);
        boolean muddy = f == -1;
        for (int x = 2; x < W - 2; x++)
            for (int z = 2; z < D - 2; z++) {
                boolean den = muddy && inDen(x, z);
                if (den || inWell(wells[0], x, z)) continue;
                for (int dy = 1; dy <= FH - 2; dy++) {
                    if (!get(x, b + dy, z).isAir()) continue;
                    Direction away = null;
                    for (Direction d : Direction.Plane.HORIZONTAL)
                        if (get(x - d.getStepX(), b + dy, z - d.getStepZ()).isSolidRender()) { away = d; break; }
                    if (away != null && r.nextFloat() < 0.05f)
                        set(x, b + dy, z, BackroomsMod.MOSS_DRAPE.defaultBlockState().setValue(WallDecalBlock.FACING, away).setValue(WallDecalBlock.VARIANT, r.nextInt(4)));
                }
                if (get(x, b + FH - 1, z).isAir() && get(x, b + FH, z).isSolidRender() && r.nextFloat() < 0.025f)
                    set(x, b + FH - 1, z, BackroomsMod.HANGING_MOSS.defaultBlockState().setValue(PileBlock.VARIANT, r.nextInt(4)));
                if (muddy && get(x, b + 1, z).isAir() && r.nextFloat() < 0.07f) set(x, b + 1, z, BackroomsMod.MOSS_CARPET.defaultBlockState());
            }
        // junk left to rot
        Kind[] junk = {Kind.DRUM, Kind.CRATE, Kind.SACKS, Kind.TANK, Kind.PIPE_RACK, Kind.BOILER, Kind.VALVE};
        for (int t = 0, made = 0; t < 4000 && made < (muddy ? 0 : 140); t++) {
            int x = 3 + r.nextInt(W - 6), z = 3 + r.nextInt(D - 6);
            if ((muddy && inDen(x, z)) || inWell(wells[0], x, z) || isColumn(x, z)) continue;
            BlockState here = get(x, b + 1, z);
            if (!(here.isAir() || here.is(BackroomsMod.MOSS_CARPET)) || !get(x, b + 2, z).isAir()) continue;
            set(x, b + 1, z, BackroomsMod.MACHINES.get(junk[r.nextInt(junk.length)]).defaultBlockState()
                    .setValue(MachineBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(r)));
            machines++;
            made++;
        }
        // printed pictures of her, taped to the walls: rare
        for (int t = 0, made = 0; t < 3000 && made < 4; t++) {
            int x = 3 + r.nextInt(W - 6), z = 3 + r.nextInt(D - 6), y = b + 2;
            if ((muddy && inDen(x, z)) || !get(x, y, z).isAir() && !get(x, y, z).is(BackroomsMod.MOSS_DRAPE)) continue;
            for (Direction d : Direction.Plane.HORIZONTAL)
                if (get(x - d.getStepX(), y, z - d.getStepZ()).isSolidRender() && !isColumn(x - d.getStepX(), z - d.getStepZ())) {
                    set(x, y, z, BackroomsMod.MOMO_POSTER.defaultBlockState().setValue(WallDecalBlock.FACING, d).setValue(WallDecalBlock.VARIANT, r.nextInt(4)));
                    posters++;
                    made++;
                    break;
                }
        }
        // barely any light
        for (int t = 0, made = 0; t < 3000 && made < (muddy ? 4 : 2); t++) {
            int x = 4 + r.nextInt(W - 8), z = 4 + r.nextInt(D - 8), y = b + FH - 1;
            if ((muddy && inDen(x, z)) || !get(x, y, z).isAir() || !get(x, y - 1, z).isAir() || !get(x, y + 1, z).isSolidRender()) continue;
            set(x, y, z, BackroomsMod.INDUSTRIAL_LAMP.defaultBlockState().setValue(IndustrialLampBlock.LIT, true));
            made++;
        }
    }

    /** The lower basement is flooded: two blocks of standing water everywhere. */
    private void flood() {
        int b = base(-2);
        BlockState water = Blocks.WATER.defaultBlockState();
        for (int x = 2; x < W - 2; x++)
            for (int z = 2; z < D - 2; z++)
                for (int dy = 1; dy <= 2; dy++) {
                    BlockState s = get(x, b + dy, z);
                    if (s.isAir()) set(x, b + dy, z, water);
                    else if (s.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED))
                        set(x, b + dy, z, s.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, true));
                }
        // one sewer grate, somewhere out in the open under the water
        for (int t = 0; t < 2000 && sewerGrate == null; t++) {
            int x = 6 + r.nextInt(W - 12), z = 6 + r.nextInt(D - 12);
            boolean open = true;
            for (int dx = -1; dx <= 1 && open; dx++)
                for (int dz = -1; dz <= 1; dz++)
                    if (!get(x + dx, b + 1, z + dz).is(Blocks.WATER) || !get(x + dx, b + 2, z + dz).is(Blocks.WATER) || get(x + dx, b, z + dz).isAir()) { open = false; break; }
            if (!open) continue;
            set(x, b + 1, z, BackroomsMod.SEWER_GRATE.defaultBlockState().setValue(net.lal.backrooms.potholes.SewerGrateBlock.WATERLOGGED, true));
            sewerGrate = at(x, b + 1, z);
        }
    }

    /**
     * Momo's den: one to a mill, in the muddy basement, behind a sliding door painted PLEASE
     * NO DONT OPEN. No graffiti in here: blood on the walls, her hoard heaped on the floor
     * and crammed on shelves, her nest, her momolings, and a padlocked chest.
     */
    private void den() {
        int b = base(-1);
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int x = DEN_X0 - 1; x <= DEN_X1 + 1; x++)
            for (int z = DEN_Z0 - 1; z <= DEN_Z1 + 1; z++) {
                boolean wall = x == DEN_X0 - 1 || x == DEN_X1 + 1 || z == DEN_Z0 - 1 || z == DEN_Z1 + 1;
                for (int dy = 1; dy < FH; dy++) set(x, b + dy, z, wall ? dampConcrete() : air);
            }
        // the door, outside it: PLEASE NO DONT OPEN
        int dz = DEN_Z0 - 1;
        for (int x = DEN_DOOR_X; x <= DEN_DOOR_X + 1; x++) {
            for (int dy = 1; dy <= 3; dy++) set(x, b + dy, dz, air);
            trim(x, b, dz, Direction.Axis.Z);
        }
        for (int x = DEN_DOOR_X - 2; x <= DEN_DOOR_X + 1; x++) for (int dy = 1; dy <= 4; dy++) set(x, b + dy, dz - 1, air);
        hangDoor(b, new int[]{DEN_DOOR_X + 1, dz - 1}, new int[]{DEN_DOOR_X, dz - 1}, new int[]{DEN_DOOR_X - 1, dz - 1},
                new int[]{DEN_DOOR_X - 2, dz - 1}, Direction.NORTH, false, false, SlidingDoorBlock.DEN_SHEET);
        denDoor = new StairDoor(at(DEN_DOOR_X + 1, b + 1, dz - 1), at(DEN_DOOR_X - 1, b + 1, dz - 1));

        // its shape: not a box. The walls wander in and out, a corner is cut off in steps, lumps of wall
        // stand about inside, and the ceiling hangs low in places. Kept in local coordinates, 0..dw-1 x 0..dd-1.
        int dw = DEN_X1 - DEN_X0 + 1, dd = DEN_Z1 - DEN_Z0 + 1;
        int ex = DEN_DOOR_X - DEN_X0;                                    // the way in, at the north wall
        boolean[][] solid = null;
        int[][] dist = null;
        int[] spot = null;
        for (int attempt = 0; attempt < 60; attempt++) {
            solid = attempt < 59 ? denShape(dw, dd, ex) : new boolean[dw][dd];     // (a plain box, if nothing works out)
            dist = denDistances(solid, dw, dd, ex);
            int reached = 0;
            for (int x = 0; x < dw; x++) for (int z = 0; z < dd; z++) if (!solid[x][z]) { if (dist[x][z] >= 0) reached++; else solid[x][z] = true; }  // fill in cut-off bits
            if (reached < dw * dd * 0.45) continue;
            spot = denNestSpot(solid, dist, dw, dd);
            if (spot != null) break;
        }
        int[][] low = new int[dw][dd];                                   // ceiling hanging down this many blocks
        for (int k = 0, n = 3 + r.nextInt(3); k < n; k++) {
            int x0 = r.nextInt(dw - 3), z0 = 3 + r.nextInt(dd - 5), sw = 2 + r.nextInt(5), sd = 2 + r.nextInt(4), depth = 1 + r.nextInt(3);
            for (int x = x0; x < Math.min(dw, x0 + sw); x++) for (int z = z0; z < Math.min(dd, z0 + sd); z++) low[x][z] = Math.max(low[x][z], depth);
        }
        for (int x = 0; x < dw; x++)
            for (int z = 0; z < dd; z++) {
                int wx = DEN_X0 + x, wz = DEN_Z0 + z;
                if (solid[x][z]) for (int dy = 1; dy < FH; dy++) set(wx, b + dy, wz, r.nextFloat() < 0.3f ? dampBrick() : dampConcrete());
                else for (int dy = FH - low[x][z]; dy < FH; dy++) set(wx, b + dy, wz, dampConcrete());
            }

        // the nest in the deepest part, furthest from the door; her chest beside it
        int bx = spot[0], bz = spot[1], cx = spot[2], cz = spot[3];
        Direction chestFace = Direction.from2DDataValue(spot[4]);
        boolean[][] keep = new boolean[dw][dd];                          // the nest, the chest and the way to them: nothing else goes here
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) {
            keep[bx + i][bz + j] = true;
            set(DEN_X0 + bx + i, b + 1, DEN_Z0 + bz + j, BackroomsMod.MOMO_NEST.defaultBlockState().setValue(PileBlock.VARIANT, r.nextInt(4)));
        }
        denChest = at(DEN_X0 + cx, b + 1, DEN_Z0 + cz);
        set(DEN_X0 + cx, b + 1, DEN_Z0 + cz, BackroomsMod.DEN_CHEST.defaultBlockState().setValue(MomoDenChestBlock.FACING, chestFace));
        // keep the way from the door to the chest clear (and a cell either side of it)
        keep[cx][cz] = true;
        for (int x = cx + chestFace.getStepX(), z = cz + chestFace.getStepZ(); dist[x][z] > 0; ) {
            for (int a = -1; a <= 1; a++) for (int c = -1; c <= 1; c++) if (x + a >= 0 && z + c >= 0 && x + a < dw && z + c < dd) keep[x + a][z + c] = true;
            int nx = x, nz = z;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int fx = x + d.getStepX(), fz = z + d.getStepZ();
                if (fx >= 0 && fz >= 0 && fx < dw && fz < dd && dist[fx][fz] >= 0 && dist[fx][fz] < dist[nx][nz]) { nx = fx; nz = fz; }
            }
            if (nx == x && nz == z) break;
            x = nx;
            z = nz;
        }
        for (int a = -1; a <= 2; a++) for (int c = 0; c <= 1; c++) if (ex + a >= 0 && ex + a < dw) keep[ex + a][c] = true;     // just inside the door

        // pipes: runs across the ceiling, and up the walls
        BlockState pipeX = BackroomsMod.RUSTED_PIPE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        BlockState pipeZ = BackroomsMod.RUSTED_PIPE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        BlockState pipeY = BackroomsMod.RUSTED_PIPE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        for (int k = 0; k < 3; k++) {
            int zz = 1 + r.nextInt(dd - 2);
            for (int x = 0; x < dw; x++) if (get(DEN_X0 + x, b + FH - 1, DEN_Z0 + zz).isAir()) set(DEN_X0 + x, b + FH - 1, DEN_Z0 + zz, pipeX);
        }
        for (int k = 0; k < 2; k++) {
            int xx = 1 + r.nextInt(dw - 2), y = b + FH - 1 - (k == 0 ? 0 : 1);
            for (int z = 0; z < dd; z++) if (get(DEN_X0 + xx, y, DEN_Z0 + z).isAir()) set(DEN_X0 + xx, y, DEN_Z0 + z, pipeZ);
        }
        for (int t = 0, made = 0; t < 400 && made < 9; t++) {
            int x = r.nextInt(dw), z = r.nextInt(dd);
            if (solid[x][z] || keep[x][z] || denWallDir(solid, dw, dd, x, z) == null) continue;
            for (int dy = 1; dy < FH; dy++) if (get(DEN_X0 + x, b + dy, DEN_Z0 + z).isAir()) set(DEN_X0 + x, b + dy, DEN_Z0 + z, pipeY);
            keep[x][z] = true;
            made++;
        }

        // steel shelving units against the walls, mostly crammed with her things
        for (int t = 0, made = 0; t < 600 && made < 6; t++) {
            int x = r.nextInt(dw), z = r.nextInt(dd);
            Direction out = denWallDir(solid, dw, dd, x, z);
            if (out == null || solid[x][z] || keep[x][z]) continue;
            Direction right = out.getCounterClockWise();
            int x2 = x + right.getStepX(), z2 = z + right.getStepZ();
            if (x2 < 0 || z2 < 0 || x2 >= dw || z2 >= dd || solid[x2][z2] || keep[x2][z2] || denWallDir(solid, dw, dd, x2, z2) != out) continue;
            boolean free = true;
            for (int[] c : new int[][]{{x, z}, {x2, z2}}) for (int dy = 1; dy <= 2; dy++) free &= get(DEN_X0 + c[0], b + dy, DEN_Z0 + c[1]).isAir();
            if (!free) continue;
            int load = r.nextFloat() < 0.7f ? 2 : 1;
            BlockPos bl = at(DEN_X0 + x, b + 1, DEN_Z0 + z);
            for (int p = 0; p < 4; p++)
                level.setBlock(SteelShelvingBlock.partPos(bl, out, p), BackroomsMod.STEEL_SHELVING.defaultBlockState()
                        .setValue(SteelShelvingBlock.FACING, out).setValue(SteelShelvingBlock.PART, p).setValue(SteelShelvingBlock.LOAD, load), Block.UPDATE_CLIENTS);
            keep[x][z] = keep[x2][z2] = true;
            shelving++;
            made++;
        }
        // little wall shelves crammed with her things
        for (int x = 0; x < dw; x++)
            for (int z = 0; z < dd; z++) {
                Direction out = denWallDir(solid, dw, dd, x, z);
                if (out == null || solid[x][z] || r.nextFloat() > 0.22f || !get(DEN_X0 + x, b + 3, DEN_Z0 + z).isAir()) continue;
                set(DEN_X0 + x, b + 3, DEN_Z0 + z, BackroomsMod.MACHINES.get(Kind.WALL_SHELF).defaultBlockState().setValue(MachineBlock.FACING, out));
            }
        bleed(b, 110);
        // clutter: her hoard heaped everywhere, crates (some stacked), drums, sacks, broken chairs, debris
        Kind[] junk = {Kind.CRATE, Kind.CRATE, Kind.DRUM, Kind.SACKS, Kind.CHAIR, Kind.FILING_CABINET, Kind.CRATE};
        BlockState debris = BackroomsMod.FISHER_MILL_DEBRIS.defaultBlockState();
        for (int x = 0; x < dw; x++)
            for (int z = 0; z < dd; z++) {
                int wx = DEN_X0 + x, wz = DEN_Z0 + z;
                if (solid[x][z] || !get(wx, b + 1, wz).isAir()) continue;
                if (keep[x][z]) { if (r.nextFloat() < 0.15f) set(wx, b + 1, wz, debris); continue; }
                float t = r.nextFloat();
                if (t < 0.55f) set(wx, b + 1, wz, BackroomsMod.MOMO_HOARD.defaultBlockState().setValue(PileBlock.VARIANT, r.nextInt(4)));
                else if (t < 0.68f) {
                    Kind k = junk[r.nextInt(junk.length)];
                    set(wx, b + 1, wz, BackroomsMod.MACHINES.get(k).defaultBlockState().setValue(MachineBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(r)));
                    if (k == Kind.CRATE && r.nextFloat() < 0.5f && get(wx, b + 2, wz).isAir())
                        set(wx, b + 2, wz, BackroomsMod.MACHINES.get(Kind.CRATE).defaultBlockState().setValue(MachineBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(r)));
                } else if (t < 0.78f) set(wx, b + 1, wz, debris);
            }
        // one lamp, near the middle, under open ceiling
        for (int rad = 0; rad < 10; rad++) {
            boolean done = false;
            for (int x = dw / 2 - rad; x <= dw / 2 + rad && !done; x++)
                for (int z = dd / 2 - rad; z <= dd / 2 + rad && !done; z++) {
                    if (x < 0 || z < 0 || x >= dw || z >= dd || solid[x][z] || low[x][z] > 0) continue;
                    if (!get(DEN_X0 + x, b + FH - 1, DEN_Z0 + z).isAir() && !get(DEN_X0 + x, b + FH - 1, DEN_Z0 + z).is(BackroomsMod.RUSTED_PIPE)) continue;
                    set(DEN_X0 + x, b + FH - 1, DEN_Z0 + z, BackroomsMod.INDUSTRIAL_LAMP.defaultBlockState().setValue(IndustrialLampBlock.LIT, true));
                    done = true;
                }
            if (done) break;
        }
        // her young
        int n = 6 + r.nextInt(4);
        for (int k = 0, tries = 0; k < n && tries < 400; tries++) {
            int x = r.nextInt(dw), z = r.nextInt(dd);
            if (solid[x][z]) continue;
            BlockPos at = at(DEN_X0 + x, b + 1, DEN_Z0 + z);
            if (!level.getBlockState(at.above()).isAir()) continue;
            BlockState here = level.getBlockState(at);
            if (!(here.isAir() || here.is(BackroomsMod.MOMO_HOARD) || here.is(BackroomsMod.FISHER_MILL_DEBRIS))) continue;
            MomolingEntity m = net.lal.backrooms.momo.MomoEntities.MOMOLING.create(level, net.minecraft.world.entity.EntitySpawnReason.STRUCTURE);
            if (m == null) break;
            m.setHeightBlocks(0.25 + r.nextDouble() * 0.25);
            m.snapTo(at.getX() + 0.5, at.getY() + (here.isAir() ? 0 : 0.4), at.getZ() + 0.5, r.nextFloat() * 360, 0);
            m.setPersistenceRequired();
            level.addFreshEntity(m);
            momolings++;
            k++;
        }
    }

    /**
     * The den's shape, in local cells (true = wall): the walls wander in and out by up to three
     * blocks (with the odd alcove), one or two corners cut off in steps, and lumps of wall
     * standing about inside. The way in (at the north wall, around {@code ex}) is left clear.
     */
    private boolean[][] denShape(int dw, int dd, int ex) {
        boolean[][] s = new boolean[dw][dd];
        // the four walls, each a wandering depth
        for (int side = 0; side < 4; side++) {
            int len = side % 2 == 0 ? dw : dd, depth = r.nextInt(2);
            for (int i = 0; i < len; i++) {
                float t = r.nextFloat();
                if (t < 0.18f) depth = Math.min(3, depth + 1);
                else if (t < 0.36f) depth = Math.max(0, depth - 1);
                else if (t < 0.4f) depth = 0;                              // an alcove
                for (int k = 0; k < depth; k++) {
                    int x, z;
                    switch (side) {
                        case 0 -> { x = i; z = k; }                       // north
                        case 1 -> { x = dw - 1 - k; z = i; }              // east
                        case 2 -> { x = i; z = dd - 1 - k; }              // south
                        default -> { x = k; z = i; }                      // west
                    }
                    if (side == 0 && Math.abs(i - ex - 0.5) < 3.5) continue;   // the way in
                    s[x][z] = true;
                }
            }
        }
        // a corner or two cut off in steps
        for (int k = 0, n = 1 + r.nextInt(2); k < n; k++) {
            int c = 1 + r.nextInt(3), size = 4 + r.nextInt(4);            // not the north-west/north-east by the door at random: any but 0
            for (int i = 0; i < size; i++)
                for (int j = 0; j < size - i; j++) {
                    int x = (c == 1 || c == 2) ? dw - 1 - i : i, z = (c >= 2) ? dd - 1 - j : j;
                    if (z <= 2 && Math.abs(x - ex - 0.5) < 4.5) continue;
                    s[x][z] = true;
                }
        }
        // lumps of wall standing about inside: blocks, L shapes, odd spurs
        for (int k = 0, n = 2 + r.nextInt(3); k < n; k++) {
            int x0 = 3 + r.nextInt(dw - 7), z0 = 4 + r.nextInt(dd - 8), a = 1 + r.nextInt(3), c = 1 + r.nextInt(3);
            for (int x = x0; x < x0 + a; x++) for (int z = z0; z < z0 + c; z++) s[x][z] = true;
            if (r.nextBoolean()) {                                         // and a spur off it
                int len = 2 + r.nextInt(3);
                boolean along = r.nextBoolean();
                for (int i = 0; i < len; i++) {
                    int x = along ? x0 + a + i : x0, z = along ? z0 : z0 + c + i;
                    if (x < dw - 1 && z < dd - 1) s[x][z] = true;
                }
            }
        }
        return s;
    }

    /** {nest x, nest z, chest x, chest z, chest facing} in the den's local cells: the reachable 3 x 3 furthest from the door, the chest beside it facing back the way in; or null. */
    private static int[] denNestSpot(boolean[][] solid, int[][] dist, int dw, int dd) {
        int bx = -1, bz = -1, best = -1;
        for (int x = 0; x + 2 < dw; x++)
            for (int z = 0; z + 2 < dd; z++) {
                boolean ok = true;
                int far = Integer.MAX_VALUE;
                for (int i = 0; i < 3 && ok; i++)
                    for (int j = 0; j < 3 && ok; j++) {
                        ok = !solid[x + i][z + j] && dist[x + i][z + j] >= 0;
                        if (ok) far = Math.min(far, dist[x + i][z + j]);
                    }
                if (ok && far > best) { best = far; bx = x; bz = z; }
            }
        if (bx < 0) return null;
        int cx = -1, cz = -1, face = 0, cBest = -1;
        for (int i = -1; i <= 3; i++)
            for (int j = -1; j <= 3; j++) {
                if (i >= 0 && i < 3 && j >= 0 && j < 3) continue;
                if (Math.abs(i - 1) == 2 && Math.abs(j - 1) == 2) continue;
                int x = bx + i, z = bz + j;
                if (x < 0 || z < 0 || x >= dw || z >= dd || solid[x][z] || dist[x][z] < 0) continue;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int fx = x + d.getStepX(), fz = z + d.getStepZ();
                    if (fx < 0 || fz < 0 || fx >= dw || fz >= dd || solid[fx][fz] || dist[fx][fz] < 0 || dist[fx][fz] >= dist[x][z]) continue;
                    if (fx >= bx && fx < bx + 3 && fz >= bz && fz < bz + 3) continue;          // not facing into the nest
                    if (dist[x][z] > cBest) { cBest = dist[x][z]; cx = x; cz = z; face = d.get2DDataValue(); }
                }
            }
        return cx < 0 ? null : new int[]{bx, bz, cx, cz, face};
    }

    /** Steps from just inside the den's door to each open cell (-1: can't get there). */
    private static int[][] denDistances(boolean[][] solid, int dw, int dd, int ex) {
        int[][] dist = new int[dw][dd];
        for (int[] row : dist) java.util.Arrays.fill(row, -1);
        ArrayDeque<int[]> q = new ArrayDeque<>();
        for (int x = ex; x <= ex + 1; x++) if (!solid[x][0]) { dist[x][0] = 0; q.add(new int[]{x, 0}); }
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int x = c[0] + d.getStepX(), z = c[1] + d.getStepZ();
                if (x < 0 || z < 0 || x >= dw || z >= dd || solid[x][z] || dist[x][z] >= 0) continue;
                dist[x][z] = dist[c[0]][c[1]] + 1;
                q.add(new int[]{x, z});
            }
        }
        return dist;
    }

    /** If an open den cell has wall right behind it, the way out from that wall. */
    private static Direction denWallDir(boolean[][] solid, int dw, int dd, int x, int z) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int wx = x - d.getStepX(), wz = z - d.getStepZ();
            if (wx < 0 || wz < 0 || wx >= dw || wz >= dd || solid[wx][wz]) return d;
        }
        return null;
    }

    /** Blood stains placed so far, by stain: {x, y, z}. */
    private final java.util.Map<Integer, List<int[]>> bled = new java.util.HashMap<>();
    /** The same stain never closer than this (blocks) to another of itself. */
    public static final int BLOOD_REPEAT_GAP = 12;

    /**
     * Blood on the den's walls: up to {@code n} stains, each one of the fifty (see BloodPieces),
     * one to four blocks of it, at one of eight offsets within its blocks so they don't line up,
     * and never the same stain within 12 blocks of another of itself.
     */
    private void bleed(int b, int n) {
        for (int t = 0, made = 0; t < n * 30 && made < n; t++) {
            int pi = r.nextInt(BloodPieces.PIECES.length);
            int[] p = BloodPieces.PIECES[pi];
            int pw = p[0], ph = p[1];
            int off = r.nextInt(BloodPieces.OFFSETS.length);
            int ox = Integer.signum(BloodPieces.OFFSETS[off][0]);
            int x = DEN_X0 + r.nextInt(DEN_X1 - DEN_X0 + 1), z = DEN_Z0 + r.nextInt(DEN_Z1 - DEN_Z0 + 1);
            Direction out = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            Direction right = out.getCounterClockWise();
            int dy0 = 1 + r.nextInt(Math.max(1, FH - 1 - ph));
            if (dy0 + ph - 1 > FH - 2) continue;
            BlockPos here = at(x, b + dy0, z);
            boolean near = false;
            for (int[] q : bled.computeIfAbsent(pi, k -> new ArrayList<>()))
                if (Math.sqrt(here.distSqr(new BlockPos(q[0], q[1], q[2]))) < BLOOD_REPEAT_GAP) { near = true; break; }
            if (near) continue;
            boolean ok = true;
            for (int c = Math.min(0, ox); c < pw + Math.max(0, ox) && ok; c++)
                for (int row = 0; row < ph && ok; row++) {
                    int cx = x + right.getStepX() * c, cz = z + right.getStepZ() * c, y = b + dy0 + row;
                    boolean own = c >= 0 && c < pw;
                    if (cx < DEN_X0 || cz < DEN_Z0 || cx > DEN_X1 || cz > DEN_Z1) { ok = false; break; }
                    BlockPos behind = at(cx - out.getStepX(), y, cz - out.getStepZ());
                    BlockState wall = level.getBlockState(behind);
                    boolean masonry = wall.is(BackroomsMod.FISHER_MILL_CONCRETE) || wall.is(BackroomsMod.FISHER_MILL_BRICK)
                            || wall.is(BackroomsMod.FISHER_MILL_MOSSY_CONCRETE) || wall.is(BackroomsMod.FISHER_MILL_MOSSY_BRICK);
                    ok = masonry && (!own || get(cx, y, cz).isAir());
                }
            if (!ok) continue;
            for (int c = 0; c < pw; c++)
                for (int row = 0; row < ph; row++) {
                    int tile = p[2] + (ph - 1 - row) * pw + c;
                    set(x + right.getStepX() * c, b + dy0 + row, z + right.getStepZ() * c, BackroomsMod.BLOOD_STAIN.defaultBlockState()
                            .setValue(BloodDecalBlock.FACING, out).setValue(BloodDecalBlock.TILE, tile).setValue(BloodDecalBlock.OFFSET, off));
                }
            bled.get(pi).add(new int[]{here.getX(), here.getY(), here.getZ()});
            made++;
        }
    }

    /** No columns standing in a stairwell or its area. */
    private void clearColumns(Well w) {
        for (int lx = 0; lx <= 17; lx++)
            for (int lz = 0; lz <= 10; lz++) {
                int x = w.x(lx, lz), z = w.z(lx, lz);
                if (!isColumn(x, z)) continue;
                for (int f = 0; f < FLOORS; f++) for (int dy = 1; dy < FH - 1; dy++) set(x, base(f) + dy, z, Blocks.AIR.defaultBlockState());
            }
    }

    /** Hangs a 2 x 3 sliding door: panels in cells c0 (left as you face it) and c1, on a rail running on to r0 and r1. */
    private void hangDoor(int b, int[] c0, int[] c1, int[] r0, int[] r1, Direction facing, boolean stuck, boolean taped, int sheet) {
        int[][] cells = {c0, c1};
        for (int col = 0; col < 2; col++)
            for (int row = 0; row < 3; row++)
                set(cells[col][0], b + 1 + row, cells[col][1], BackroomsMod.SLIDING_DOOR.defaultBlockState().setValue(SlidingDoorBlock.FACING, facing)
                        .setValue(SlidingDoorBlock.PART, col + 2 * row).setValue(SlidingDoorBlock.STUCK, stuck)
                        .setValue(SlidingDoorBlock.TAPED, taped).setValue(SlidingDoorBlock.VARIANT, sheet));
        for (int[] c : new int[][]{c0, c1, r0, r1})
            set(c[0], b + 4, c[1], BackroomsMod.DOOR_RAIL.defaultBlockState().setValue(DoorRailBlock.FACING, facing));
    }

    private int sheet() {
        return r.nextFloat() < 0.35f ? 0 : 1 + r.nextInt(SlidingDoorBlock.VARIANTS - 1);
    }

    /**
     * A stairwell's walls on one floor, its sliding door onto the hallway (they always open),
     * its sliding door into the area beside it (some rusted shut, some taped off, asbestos
     * behind), the area itself, and on the open upper floors a walled hallway out to the hall.
     */
    private void buildWell(int f, Well w) {
        int b = base(f);
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int lx = -1; lx <= 18; lx++)
            for (int lz = 0; lz <= 11; lz++) {
                boolean wall = (lx == -1 || lx == 10 || lx == 18) || lz == 11;
                if (!wall) continue;
                for (int dy = 1; dy < FH; dy++) wallBlock(w.x(lx, lz), b, dy, w.z(lx, lz), true);
            }
        Direction across = w.u, in = w.v;
        // the door onto the hallway
        for (int lx = 7; lx <= 8; lx++) {
            for (int dy = 1; dy <= 3; dy++) set(w.x(lx, 11), b + dy, w.z(lx, 11), air);
            trim(w.x(lx, 11), b, w.z(lx, 11), in.getAxis());
        }
        hangDoor(b, new int[]{w.x(8, 10), w.z(8, 10)}, new int[]{w.x(7, 10), w.z(7, 10)}, new int[]{w.x(6, 10), w.z(6, 10)},
                new int[]{w.x(5, 10), w.z(5, 10)}, w.d(Direction.NORTH), false, false, sheet());
        stairDoors.add(new StairDoor(at(w.x(8, 10), b + 1, w.z(8, 10)), at(w.x(6, 10), b + 1, w.z(6, 10))));
        // the door into the area
        for (int lz = 4; lz <= 5; lz++) {
            for (int dy = 1; dy <= 3; dy++) set(w.x(10, lz), b + dy, w.z(10, lz), air);
            trim(w.x(10, lz), b, w.z(10, lz), across.getAxis());
        }
        boolean stuck = r.nextFloat() < STUCK_CHANCE, asbestos = !stuck && r.nextFloat() < ASBESTOS_CHANCE;
        Direction facing = w.d(Direction.WEST);
        hangDoor(b, new int[]{w.x(9, 4), w.z(9, 4)}, new int[]{w.x(9, 5), w.z(9, 5)}, new int[]{w.x(9, 3), w.z(9, 3)},
                new int[]{w.x(9, 2), w.z(9, 2)}, facing, stuck, asbestos, sheet());
        if (asbestos)
            for (int lz = 4; lz <= 5; lz++) set(w.x(8, lz), b + 1, w.z(8, lz), BackroomsMod.FALLEN_TAPE.defaultBlockState());
        // the area
        List<int[]> room = new ArrayList<>();
        int ax0 = W, ax1 = 0, az0 = D, az1 = 0;
        for (int lx = 11; lx <= 17; lx++)
            for (int lz = 0; lz <= 10; lz++) {
                int x = w.x(lx, lz), z = w.z(lx, lz);
                for (int dy = 1; dy < FH - 1; dy++) set(x, b + dy, z, air);
                room.add(new int[]{x, z});
                ax0 = Math.min(ax0, x); ax1 = Math.max(ax1, x); az0 = Math.min(az0, z); az1 = Math.max(az1, z);
            }
        for (int[] c : room) reserved[c[0]][f][c[1]] = false;
        for (int lz = 4; lz <= 5; lz++) reserved[w.x(11, lz)][f + 2][w.z(11, lz)] = true;   // keep the way in clear
        Use use;
        if (asbestos) {
            use = Use.ASBESTOS;
            BlockState lag = BackroomsMod.FISHER_MILL_DUCT.defaultBlockState().setValue(RotatedPillarBlock.AXIS, in.getAxis());
            for (int lx : new int[]{12, 16})
                for (int lz = 0; lz <= 10; lz++) set(w.x(lx, lz), b + FH - 2, w.z(lx, lz), lag);
        } else {
            Use[] uses = {Use.UTILITY, Use.CONTROL, Use.PIPES, Use.STORE, Use.OFFICE, Use.ELECTRICAL};
            use = uses[r.nextInt(uses.length)];
        }
        furnish(f, room, use);
        if (asbestos)
            for (int[] c : room)
                if (get(c[0], b + 1, c[1]).isAir() && r.nextFloat() < 0.55f) set(c[0], b + 1, c[1], BackroomsMod.FISHER_MILL_DEBRIS.defaultBlockState());
        for (int[] c : room) reserved[c[0]][f][c[1]] = true;
        areas.add(new Area(at(w.x(9, 4), b + 1, w.z(9, 4)), at(w.x(9, 2), b + 1, w.z(9, 2)), facing, stuck, asbestos,
                at(ax0, b + 1, az0), at(ax1, b + FH - 1, az1)));
        rooms++;
        if (f < STORAGE_FLOORS) return;                                         // below, the door opens onto the corridors

        // a walled hallway from the door out to the hall, a pipe along its ceiling
        BlockState pipe = BackroomsMod.RUSTED_PIPE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, in.getAxis());
        for (int lz = 12; lz <= 20; lz++) {
            for (int lx = 6; lx <= 9; lx++) {
                int x = w.x(lx, lz), z = w.z(lx, lz);
                if (!isColumn(x, z)) for (int dy = 1; dy < FH - 1; dy++) set(x, b + dy, z, air);
            }
            for (int lx : new int[]{5, 10}) for (int dy = 1; dy < FH; dy++) wallBlock(w.x(lx, lz), b, dy, w.z(lx, lz), false);
            set(w.x(6, lz), b + FH - 2, w.z(6, lz), pipe);
        }
        for (int lx = 6; lx <= 9; lx++) trim(w.x(lx, 20), b, w.z(lx, 20), in.getAxis());
    }

    /**
     * Dresses a stairwell (inside x0..x1, z0..z1): graffiti and corrugated sheets on every wall
     * facing in, a concrete floor, pipes up the corners.
     */
    private void dress(int f, int x0, int x1, int z0, int z1, boolean southEast) {
        int b = base(f);
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++)
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int wx = x + d.getStepX(), wz = z + d.getStepZ();
                    boolean onWall = wx == x0 - 1 || wx == x1 + 1 || wz == z0 - 1 || wz == z1 + 1;
                    if (!onWall) continue;
                    for (int dy = 1; dy < FH; dy++) {
                        BlockState cur = get(wx, b + dy, wz);
                        boolean concrete = cur.is(BackroomsMod.FISHER_MILL_CONCRETE) || cur.is(BackroomsMod.FISHER_MILL_CONCRETE_BASE) || cur.is(BackroomsMod.FISHER_MILL_CONCRETE_TOP);
                        boolean brick = cur.is(BackroomsMod.FISHER_MILL_BRICK) || cur.is(BackroomsMod.FISHER_MILL_BRICK_TOP);
                        if (!concrete && !brick) continue;
                        float t = r.nextFloat();
                        boolean sheetWall = true;
                        if (sheetWall && dy <= 4 && t < 0.18f) {
                            set(wx, b + dy, wz, BackroomsMod.FISHER_MILL_CORRUGATED.get(r.nextInt(3)).defaultBlockState());
                            stairTags++;
                        } else if (dy <= 5 && t < 0.12f && tag(concrete, wx, b + dy, wz) instanceof BlockState tg) {
                            set(wx, b + dy, wz, tg);
                            stairTags++;
                        }
                    }
                }
        // a concrete floor, not boards
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++)
                if (get(x, b, z).is(BackroomsMod.FISHER_MILL_PLANKS)) set(x, b, z, BackroomsMod.FISHER_MILL_CONCRETE.defaultBlockState());
    }

    /** A stairwell's walls covered in tags and sheets of metal, a concrete floor, pipes up two corners. */
    private void dressWell(int f, Well w) {
        int x0 = Math.min(w.x(0, 0), w.x(9, 10)), x1 = Math.max(w.x(0, 0), w.x(9, 10));
        int z0 = Math.min(w.z(0, 0), w.z(9, 10)), z1 = Math.max(w.z(0, 0), w.z(9, 10));
        dress(f, x0, x1, z0, z1, true);
        int b = base(f);
        BlockState pipe = BackroomsMod.RUSTED_PIPE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        for (int[] c : new int[][]{{9, 0}, {0, 10}})
            for (int dy = 1; dy < FH; dy++) {
                int x = w.x(c[0], c[1]), z = w.z(c[0], c[1]);
                if (get(x, b + dy, z).isAir()) set(x, b + dy, z, pipe);
            }
    }

    /** The fibre-filled air of an asbestos area, from chest height up. */
    private void fillAsbestos(Area a) {
        BlockState fibres = BackroomsMod.ASBESTOS_AIR.defaultBlockState();
        for (int x = a.min().getX(); x <= a.max().getX(); x++)
            for (int z = a.min().getZ(); z <= a.max().getZ(); z++)
                for (int y = a.min().getY() + 1; y <= a.min().getY() + 3; y++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (level.getBlockState(p).isAir()) level.setBlock(p, fibres, Block.UPDATE_CLIENTS);
                }
    }

    // ------------------------------------------------------------------ things on the walls, lamps, forklifts

    /** Outlets, clocks, levers, start/stop stations, shelves and the odd calendar on the walls of every floor. */
    private void wallThings(int f) {
        int b = base(f);
        for (int t = 0, made = 0; t < 4000 && made < 30 * W * D / 5760; t++) {
            int x = 2 + r.nextInt(W - 4), z = 2 + r.nextInt(D - 4);
            if (reserved[x][f + 2][z] || nearColumn(x, z, 2)) continue;     // a column and a fitting either side could close a hallway
            float k = r.nextFloat();
            Kind kind = k < 0.32f ? Kind.OUTLET : k < 0.45f ? Kind.CLOCK : k < 0.6f ? Kind.LEVER_BOX : k < 0.75f ? Kind.BUTTON_STATION
                    : k < 0.94f ? Kind.WALL_SHELF : Kind.CALENDAR;
            Direction away = null;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int wx = x - d.getStepX(), wz = z - d.getStepZ();
                if (isColumn(wx, wz)) continue;                                  // a real wall, not a column standing in a hallway
                if (get(wx, b + 1, wz).isSolidRender() && get(wx, b + kind.wallY, wz).isSolidRender() && get(wx, b + 3, wz).isSolidRender()) { away = d; break; }
            }
            if (away == null || !get(x, b + 1, z).isAir()) continue;
            if (machine(kind, x, f, z, away)) made++;
        }
    }

    /** Old enamel-shaded lamps hanging from the ceiling: most dead, about a third still glowing dimly. */
    private void lamps(int f) {
        int b = base(f), y = b + FH - 1;
        for (int t = 0, made = 0; t < 3000 && made < 12 * W * D / 5760; t++) {
            int x = 3 + r.nextInt(W - 6), z = 3 + r.nextInt(D - 6);
            if (!get(x, y, z).isAir() || !get(x, y - 1, z).isAir() || !get(x, y + 1, z).isSolidRender()) continue;
            set(x, y, z, BackroomsMod.INDUSTRIAL_LAMP.defaultBlockState().setValue(IndustrialLampBlock.LIT, r.nextFloat() < 0.3f));
            made++;
        }
    }

    /** A rusted chest against a wall, its front to the room. */
    private boolean chest(int f, int x, int z, Direction facing) {
        if (!free(x, f, z)) return false;
        set(x, base(f) + 1, z, BackroomsMod.RUSTED_CHEST.defaultBlockState().setValue(RustedChestBlock.FACING, facing));
        reserved[x][f + 2][z] = true;
        chests++;
        return true;
    }

    /** A few rusted chests left against the walls of the open floors and corridors too. */
    private void hallChests(int f) {
        int b = base(f);
        for (int t = 0, made = 0; t < 600 && made < 3 * W * D / 5760; t++) {
            int x = 3 + r.nextInt(W - 6), z = 3 + r.nextInt(D - 6);
            if (reserved[x][f + 2][z] || noPaint[x][z]) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int wx = x - d.getStepX(), wz = z - d.getStepZ();
                if (!isColumn(wx, wz) && get(wx, b + 1, wz).isSolidRender() && get(wx, b + 2, wz).isSolidRender()) {
                    if (chest(f, x, z, d)) made++;
                    break;
                }
            }
        }
    }

    /** Test hook: how many full-size forklifts the last mill got. */
    public static volatile int lastForklifts;

    /** Dead forklifts, full size (2 wide, 3 long, 2 tall), parked wherever they were left, forks down, with room in front of them. */
    private void forklifts(int f, int xa, int xb, int za, int zb, int n) {
        net.lal.backrooms.level94.VehicleBlock fork = (net.lal.backrooms.level94.VehicleBlock) BackroomsMod.BIG_FORKLIFT;
        for (int t = 0, made = 0; t < 400 && made < n; t++) {
            int x = xa + r.nextInt(Math.max(1, xb - xa)), z = za + r.nextInt(Math.max(1, zb - za));
            Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r), right = d.getClockWise(), back = d.getOpposite();
            boolean ok = true;
            for (int j = 0; j < fork.length && ok; j++)
                for (int i = 0; i < fork.width && ok; i++) {
                    int cx = x + right.getStepX() * i + back.getStepX() * j, cz = z + right.getStepZ() * i + back.getStepZ() * j;
                    ok = free(cx, f, cz) && clearAround(cx, f, cz);
                }
            int fx = x + d.getStepX(), fz = z + d.getStepZ();                          // and room to stand in front of the forks
            if (!ok || !free(fx, f, fz)) continue;
            net.lal.backrooms.level94.VehicleBlock.place(level, at(x, base(f) + 1, z), d, fork, Block.UPDATE_CLIENTS);
            for (int j = 0; j < fork.length; j++)
                for (int i = 0; i < fork.width; i++)
                    reserved[x + right.getStepX() * i + back.getStepX() * j][f + 2][z + right.getStepZ() * i + back.getStepZ() * j] = true;
            machines += 6;
            made++;
            lastForklifts++;
        }
    }

    // ------------------------------------------------------------------ the big machine rooms and halls

    /** Blowers on stands with tall silencer tanks and pipes up into the ceiling, rows of pipe stubs, ducts overhead. */
    private void blowerHall(int f, int xa, int xb, int za, int zb) {
        int b = base(f);
        BlockState tank = BackroomsMod.MACHINES.get(Kind.TANK).defaultBlockState();
        for (int t = 0, made = 0; t < 400 && made < 7; t++) {
            int x = xa + r.nextInt(Math.max(1, xb - xa)), z = za + r.nextInt(Math.max(1, zb - za - 6));
            if (!free(x, f, z) || !free(x + 1, f, z)) continue;
            Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            machine(Kind.BLOWER, x, f, z, d);
            set(x, b + 2, z, tank);
            set(x, b + 3, z, tank);
            column(x, z, b + 4, b + FH - 1, BackroomsMod.RUSTED_PIPE);
            if (r.nextBoolean()) machine(Kind.GEARBOX, x + 1, f, z, d);
            machines += 2;
            made++;
        }
        for (int row = 0; row < 2; row++) {
            int z = zb - row * 3;
            for (int x = xa; x < xb; x += 2)
                if (free(x, f, z)) column(x, z, b + 1, b + 1 + r.nextInt(2), BackroomsMod.RUSTED_PIPE);
        }
        BlockState duct = BackroomsMod.FISHER_MILL_DUCT.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        for (int x : new int[]{xa + 1, xb - 2})
            for (int z = za; z <= zb; z++) if (get(x, b + FH - 2, z).isAir()) set(x, b + FH - 2, z, duct);
        place(f, xa, xb, za, zb, 6, Kind.MOTOR, Kind.DUST_COLLECTOR, Kind.DRUM);
        forklifts(f, xa, xb, za, zb, 1 + r.nextInt(2));
    }

    /** Long rows of roller mills back to back, half with a duct running up into the ceiling. */
    private void rollerHall(int f, int xa, int xb, int za, int zb) {
        int b = base(f);
        for (int x = xa; x + 1 <= xb; x += 9)
            for (int z = za; z <= zb; z++) {
                if (z % 5 == 0) continue;                                    // cross aisles
                for (int k = 0; k < 2; k++)
                    if (machine(Kind.ROLLER_MILL, x + k, f, z, k == 0 ? Direction.WEST : Direction.EAST) && r.nextFloat() < 0.4f)
                        column(x + k, z, b + 2, b + FH - 1, BackroomsMod.FISHER_MILL_DUCT);
            }
        if (f >= STORAGE_FLOORS) holes(f);
        place(f, xa, xb, za, zb, 6, Kind.GEARBOX, Kind.MOTOR, Kind.SCALE);
        forklifts(f, xa, xb, za, zb, 1);
    }

    /** Purifiers in rows with ducts to the ceiling, dust collectors along the north wall. */
    private void purifierHall(int f) {
        int b = base(f);
        for (int x = 5; x < W - 6; x += 7)
            for (int z = 5; z < D - 6; z++) {
                if (z % 4 == 0) continue;
                if (machine(Kind.PURIFIER, x, f, z, Direction.EAST) && z % 4 == 2) column(x, z, b + 2, b + FH - 1, BackroomsMod.FISHER_MILL_DUCT);
            }
        for (int x = 4; x < W - 4; x += 3) machine(Kind.DUST_COLLECTOR, x, f, 2, Direction.SOUTH);
        holes(f);
        place(f, 3, W - 4, 3, D - 4, 8, Kind.GEARBOX, Kind.MOTOR, Kind.SIFTER);
    }

    /** Sifters along the walls, hoppers feeding ducts in the middle. */
    private void sifterHall(int f) {
        int b = base(f);
        for (int z = 4; z < D - 20; z++) {
            if (z % 6 == 0) continue;
            machine(Kind.SIFTER, 2, f, z, Direction.EAST);
            machine(Kind.SIFTER, W - 3, f, z, Direction.WEST);
        }
        for (int x = 9; x < W - 8; x += 5)
            for (int z = 7; z < D - 7; z += 6)
                if (machine(Kind.HOPPER, x, f, z, Direction.NORTH)) column(x, z, b + 2, b + FH - 1, BackroomsMod.FISHER_MILL_DUCT);
        holes(f);
        place(f, 3, W - 4, 3, D - 4, 8, Kind.GEARBOX, Kind.SIFTER, Kind.BELT_WHEEL);
    }

    /** The packing floor: bagging machines under ducts, each with a scale, sacks and crates piled up. */
    private void packingHall(int f) {
        int b = base(f);
        for (int z = 5; z < D - 7; z += 4)
            for (int x = 8; x < W - 10; x += 18)
                if (machine(Kind.BAG_PACKER, x, f, z, Direction.EAST)) {
                    column(x, z, b + 2, b + FH - 1, BackroomsMod.FISHER_MILL_DUCT);
                    machine(Kind.SCALE, x + 1, f, z, Direction.WEST);
                }
        BlockState crate = BackroomsMod.MACHINES.get(Kind.CRATE).defaultBlockState();
        for (int t = 0, made = 0; t < 600 && made < 30; t++) {
            int x = 3 + r.nextInt(W - 6), z = 3 + r.nextInt(D - 6);
            Kind k = r.nextFloat() < 0.6f ? Kind.SACKS : Kind.CRATE;
            if (!machine(k, x, f, z, Direction.Plane.HORIZONTAL.getRandomDirection(r))) continue;
            if (k == Kind.CRATE && r.nextBoolean()) set(x, b + 2, z, crate);
            made++;
        }
        holes(f);
        place(f, 3, W - 4, 3, D - 4, 4, Kind.DRUM, Kind.SHELF, Kind.MOTOR);
        forklifts(f, 3, W - 4, 3, D - 6, 3);
    }

    /** Bins: a grid of hoppers on ducts, dust collectors, motors. */
    private void binHall(int f) {
        int b = base(f);
        for (int x = 5; x < W - 5; x += 4)
            for (int z = 5; z < D - 7; z += 5)
                if (machine(Kind.HOPPER, x, f, z, Direction.NORTH)) column(x, z, b + 2, b + FH - 1, BackroomsMod.FISHER_MILL_DUCT);
        holes(f);
        place(f, 3, W - 4, 3, D - 4, 12, Kind.DUST_COLLECTOR, Kind.MOTOR, Kind.TANK);
        forklifts(f, 3, W - 4, 3, D - 6, 1);
    }

    /**
     * The drive floor at the top: line shafts under the ceiling with belt wheels and motors
     * beneath, gearboxes, and the heads of the elevator legs. A brick wall splits it into two
     * big rooms.
     */
    private void driveFloor(int f) {
        int b = base(f);
        BlockState brick = BackroomsMod.FISHER_MILL_BRICK.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        int wz = D / 2 - 2;
        for (int x = 2; x < W - 2; x++)
            for (int dy = 1; dy < FH; dy++) {
                boolean gap = (x - 5) % 13 <= 2 && x >= 5 && x < W - 5 && dy <= 3;
                if (gap) set(x, b + dy, wz, air);
                else wallBlock(x, b, dy, wz, false);
                if (gap) reserved[x][f + 2][wz - 1] = reserved[x][f + 2][wz + 1] = true;
            }
        for (int x = 2; x < W - 2; x++) if (get(x, b + 1, wz).isAir()) trim(x, b, wz, Direction.Axis.Z);
        BlockState shaft = BackroomsMod.RUSTED_PIPE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int z : new int[]{12, D - 22}) {
            for (int x = 3; x < W - 3; x++) if (get(x, b + 4, z).isAir() && !reserved[x][f + 2][z]) set(x, b + 4, z, shaft);
            for (int x = 4; x < W - 5; x += 5)
                if (machine(Kind.BELT_WHEEL, x, f, z, Direction.EAST)) machine(Kind.MOTOR, x, f, z + 1, Direction.NORTH);
        }
        holes(f);
        place(f, 3, W - 4, 3, D - 4, 10, Kind.GEARBOX, Kind.MOTOR, Kind.TANK, Kind.DRUM);
    }

    /** The bucket elevator legs: tall wooden trunks up through the upper floors, a drive on top. */
    private void elevatorLegs() {
        BlockState leg = BackroomsMod.MACHINES.get(Kind.ELEVATOR).defaultBlockState().setValue(MachineBlock.FACING, Direction.SOUTH);
        BlockState head = BackroomsMod.MACHINES.get(Kind.GEARBOX).defaultBlockState().setValue(MachineBlock.FACING, Direction.SOUTH);
        for (int[] l : LEGS) {
            int x = l[0], z = l[1];
            for (int y = base(STORAGE_FLOORS) + 1; y <= base(FLOORS - 1) + 2; y++) set(x, y, z, leg);
            set(x, base(FLOORS - 1) + 3, z, head);
            for (int f = STORAGE_FLOORS; f < FLOORS; f++) reserved[x][f + 2][z] = true;
            machines += FLOORS - STORAGE_FLOORS + 1;
        }
    }

    /** A few machines of the given kinds anywhere free in a box. */
    private void place(int f, int xa, int xb, int za, int zb, int n, Kind... kinds) {
        for (int t = 0, made = 0; t < 400 && made < n; t++) {
            int x = xa + r.nextInt(Math.max(1, xb - xa + 1)), z = za + r.nextInt(Math.max(1, zb - za + 1));
            if (machine(kinds[r.nextInt(kinds.length)], x, f, z, Direction.Plane.HORIZONTAL.getRandomDirection(r))) made++;
        }
    }

    /** Electrical panels on the walls. */
    private void panels(int f) {
        for (int t = 0, made = 0; t < 200 && made < 5; t++) {
            boolean ns = r.nextBoolean();
            int x = ns ? 3 + r.nextInt(W - 6) : (r.nextBoolean() ? 2 : W - 3);
            int z = ns ? (r.nextBoolean() ? 2 : D - 3) : 3 + r.nextInt(D - 6);
            Direction facing = ns ? (z == 2 ? Direction.SOUTH : Direction.NORTH) : (x == 2 ? Direction.EAST : Direction.WEST);
            int y = base(f) + 2;
            if (reserved[x][f + 2][z] || !get(x, y, z).isAir() || !get(x, y - 1, z).isAir()) continue;
            if (!get(x - facing.getStepX(), y, z - facing.getStepZ()).isSolidRender()) continue;   // needs the wall behind it
            set(x, y, z, BackroomsMod.MACHINES.get(Kind.PANEL).defaultBlockState().setValue(MachineBlock.FACING, facing));
            machines++;
            made++;
        }
    }

    /** Missing boards: small holes in an upper floor, never next to the stairs or under machinery. */
    private void holes(int f) {
        int b = base(f);
        for (int t = 0, made = 0; t < 200 && made < 3; t++) {
            int x = 4 + r.nextInt(W - 8), z = 4 + r.nextInt(D - 8);
            boolean ok = true;
            for (int dx = -1; dx <= 1 && ok; dx++)
                for (int dz = -1; dz <= 1 && ok; dz++) ok = !reserved[x + dx][f + 2][z + dz] && !isColumn(x + dx, z + dz) && get(x + dx, b + 1, z + dz).isAir()
                        && get(x + dx, b - 1, z + dz).isAir();
            if (!ok) continue;
            set(x, b, z, Blocks.AIR.defaultBlockState());
            if (r.nextBoolean()) set(x + 1, b, z, Blocks.AIR.defaultBlockState());
            made++;
        }
    }

    // ------------------------------------------------------------------ dressing

    /** Patches of graffiti on the walls and some of the columns. */
    private void graffiti(int f) {
        int b = base(f);
        for (int t = 0, made = 0; t < 300 && made < 9; t++) {
            int side = r.nextInt(4), along = 3 + r.nextInt((side < 2 ? W : D) - 8), dy = 1 + r.nextInt(3);
            int x = side < 2 ? along : side == 2 ? 1 : W - 2;
            int z = side == 0 ? 1 : side == 1 ? D - 2 : along;
            BlockState cur = get(x, b + dy, z);
            boolean brick = cur.is(BackroomsMod.FISHER_MILL_BRICK);
            if ((brick || cur.is(BackroomsMod.FISHER_MILL_CONCRETE)) && tag(!brick, x, b + dy, z) instanceof BlockState tg) set(x, b + dy, z, tg);
            made++;
        }
        for (int x = 8; x <= W - 6; x += 6)
            for (int z = 9; z <= D - 8; z += 8)
                if (r.nextFloat() < 0.3f) {
                    int y = b + 1 + r.nextInt(3);
                    if (tag(true, x, y, z) instanceof BlockState tg) set(x, y, z, tg);
                }
    }

    /**
     * Sprays about {@code n} graffiti pieces on walls facing into the box: each a decal of
     * one of the hundred pieces, of whatever size fits the stretch of wall it lands on.
     */
    private void spray(int f, int x0, int x1, int z0, int z1, int n) {
        int b = base(f);
        for (int t = 0, made = 0; t < n * 14 && made < n; t++) {
            int pi = r.nextInt(GraffitiPieces.PIECES.length);
            int[] p = GraffitiPieces.PIECES[pi];
            int pw = p[0], ph = p[1];
            int off = r.nextInt(GraffitiPieces.OFFSETS.length);
            int ox = Integer.signum(GraffitiPieces.OFFSETS[off][0]);           // which side it hangs over, if any
            int x = x0 + r.nextInt(x1 - x0 + 1), z = z0 + r.nextInt(z1 - z0 + 1);
            Direction out = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            Direction right = out.getCounterClockWise();                       // the way across the piece, as you face it
            int dy0 = 1 + r.nextInt(Math.max(1, FH - 1 - ph));                // its bottom row
            if (dy0 + ph - 1 > FH - 2) continue;
            // never the same piece close to another of itself
            BlockPos here = at(x, b + dy0, z);
            boolean near = false;
            for (int[] q : sprayedBy(pi)) if (here.distManhattan(new BlockPos(q[0], q[1], q[2])) < REPEAT_GAP) { near = true; break; }
            if (near) continue;
            boolean ok = true;
            for (int c = Math.min(0, ox); c < pw + Math.max(0, ox) && ok; c++)       // its blocks, and the one it overhangs
                for (int row = 0; row < ph && ok; row++) {
                    int cx = x + right.getStepX() * c, cz = z + right.getStepZ() * c, y = b + dy0 + row;
                    boolean own = c >= 0 && c < pw;
                    if (cx < 2 || cz < 2 || cx > W - 3 || cz > D - 3 || (own && noPaint[cx][cz])) { ok = false; break; }
                    BlockPos behind = at(cx - out.getStepX(), y, cz - out.getStepZ());
                    ok = level.getBlockState(behind).isSolidRender() && (!own || get(cx, y, cz).isAir());
                }
            if (!ok) continue;
            for (int c = 0; c < pw; c++)
                for (int row = 0; row < ph; row++) {
                    int tile = p[2] + (ph - 1 - row) * pw + c;                  // texture rows run from the top
                    set(x + right.getStepX() * c, b + dy0 + row, z + right.getStepZ() * c, BackroomsMod.GRAFFITI_DECAL.defaultBlockState()
                            .setValue(GraffitiDecalBlock.FACING, out).setValue(GraffitiDecalBlock.TILE, tile).setValue(GraffitiDecalBlock.OFFSET, off));
                }
            sprayedBy(pi).add(new int[]{here.getX(), here.getY(), here.getZ()});
            decals++;
            made++;
        }
    }

    /** Every old-style tag block placed so far, by tag: {x, y, z}. */
    private final java.util.Map<Integer, List<int[]>> tags = new java.util.HashMap<>();

    private List<int[]> tagsBy(int tag) {
        return tags.computeIfAbsent(tag, k -> new ArrayList<>());
    }

    /**
     * A tag sprayed on concrete (any of the six) or brick (any of the four), one not used
     * within {@link #REPEAT_GAP} of here; null if every one is (then the wall stays bare).
     */
    private BlockState tag(boolean concrete, int x, int y, int z) {
        int first = concrete ? 4 : 0, n = concrete ? 6 : 4, start = r.nextInt(n);
        for (int k = 0; k < n; k++) {
            int i = first + (start + k) % n;
            boolean near = false;
            for (int[] q : tagsBy(i)) if (Math.abs(q[0] - x) + Math.abs(q[1] - y) + Math.abs(q[2] - z) < REPEAT_GAP) { near = true; break; }
            if (near) continue;
            tagsBy(i).add(new int[]{x, y, z});
            return BackroomsMod.FISHER_MILL_GRAFFITI.get(i).defaultBlockState();
        }
        return null;
    }

    /** A few bare bulbs hanging from the ceiling: the only real light. The rest is dark. */
    private void lights(int f) {
        int b = base(f);
        BlockState bulb = BackroomsMod.FISHER_MILL_BULB.defaultBlockState();
        for (int t = 0, made = 0; t < 2000 && made < 6 * W * D / 5760; t++) {
            int x = 4 + r.nextInt(W - 8), z = 4 + r.nextInt(D - 8);
            int y = b + FH - 1;
            if (!get(x, y, z).isAir() || !get(x, y - 1, z).isAir() || !get(x, y + 1, z).isSolidRender()) continue;
            set(x, y, z, bulb);
            bulbs++;
            made++;
        }
        if (f == 0 && get(4, FH - 1, D / 2).isAir()) { set(4, FH - 1, D / 2, bulb); bulbs++; }   // a dim one by the way in
    }

    /** Grit, flaked paint and old flour on the floors. */
    /** One mill in this many has a camp in it, somewhere. */
    public static int CAMP_RARITY = 3;
    /** Test hook: where the last mill's camp is (null if none). */
    public static BlockPos lastCamp;

    /** Building stuff lying about on some floors; and in some mills, somebody's camp. */
    private void camps() {
        lastCamp = null;
        for (int f = 0; f < FLOORS; f++)
            for (int t = 0, n = r.nextInt(3); t < 40 && n > 0; t++) {
                int x = 2 + r.nextInt(W - 4), z = 2 + r.nextInt(D - 4);
                if (!reserved[x][f + 2][z] && net.lal.backrooms.camp.Camps.pile(level, at(x, base(f) + 1, z), r, Block.UPDATE_CLIENTS)) n--;
            }
        if (r.nextInt(CAMP_RARITY) != 0) return;
        for (int t = 0; t < 600; t++) {
            int f = r.nextInt(FLOORS), x = 6 + r.nextInt(W - 12), z = 6 + r.nextInt(D - 12);
            if (reserved[x][f + 2][z]) continue;
            BlockPos p = at(x, base(f) + 1, z);
            if (level.getBlockState(p).isAir() && net.lal.backrooms.camp.Camps.tryBuild(level, p, r, Block.UPDATE_CLIENTS, t >= 450) != null) {
                lastCamp = p;
                return;
            }
        }
    }

    private void debris(int f) {
        int b = base(f);
        BlockState grit = BackroomsMod.FISHER_MILL_DEBRIS.defaultBlockState();
        for (int x = 2; x < W - 2; x++)
            for (int z = 2; z < D - 2; z++)
                if (r.nextFloat() < 0.12f && !reserved[x][f + 2][z] && get(x, b + 1, z).isAir() && get(x, b, z).isSolidRender()) set(x, b + 1, z, grit);
    }
}
