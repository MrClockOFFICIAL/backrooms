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
 * Builds the Fisher Mill, on the author's approved plan ({@link MillLayout}): a low white wing of
 * four floors and a concrete tower of fifteen, five different stairs, one muddy basement with
 * Momo's den, and a gallery over the silos, reached by a bridge. No lamp in it works.
 *
 * <p>Mills built before this one (Beta 1.2 and older: ten floors, two basements) stay as they were
 * built; {@link FisherMills} remembers which is which.
 *
 * <p>It's joined to where you came from by a pair of crawl holes: one there, one low in the west
 * wall of the ground floor.
 */
public final class FisherMillGenerator {
    public static final int W = MillLayout.W, D = MillLayout.D, FLOORS = MillLayout.FLOORS, FH = MillLayout.FH, H = FLOORS * FH + 1;
    /** The basement keeps the height the old mill's floors had. */
    public static final int BH = MillLayout.BASEMENT;
    static final int RISE_ABOVE = 70;
    /** The basement's hallways: spines running north-south (x of each, 3 wide), cross hallways east-west (z of each). */
    private static final int[] SPINES = spread(18, W - 22, 22);
    /** Cross corridors every 16 or so blocks; one lines up with the crawl hole. */
    private static final int[] CROSS = crossCorridors();
    /** A sliding door, for the record: its bottom-left panel, and where that goes when it's open. */
    public record StairDoor(BlockPos door, BlockPos open) {}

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

    /** A built mill: its corner (floor 1's floor), and where its inside crawl hole is. */
    public record Mill(BlockPos min, BlockPos max, BlockPos innerHole, int machines, int rooms, int stairRails, int graffitiPieces, int chests,
                       BlockPos basementMin, BlockPos denChest, StairDoor denDoor, int momolings, int basementClosets, int basementGeneratorRooms, List<BlockPos> blobs,
                       BlockPos sewerGrate) {
        /** A spot in the plan's own numbers, in the world. */
        public BlockPos at(int x, int y, int z) {
            return min.offset(x, y, z);
        }
    }

    /** Test hook: the last mill built. */
    public static volatile Mill last;

    final ServerLevel level;
    final RandomSource r;
    private final int x0, y0, z0;
    private final boolean[][][] reserved = new boolean[W][FLOORS + 2][D];     // floor f (from 0) at index f + 2; the basement is -1
    private final boolean[][][] room = new boolean[FLOORS][W][D];             // which cells are rooms' (floors from 0)
    private final boolean[][][] cols = new boolean[W][FLOORS + 2][D];         // where the columns are, the same way
    private int machines, rails, decals;
    int rooms;
    private int chests, momolings, shelving;
    int posters, closets, generators;
    private final List<BlockPos> blobs = new ArrayList<>();
    /** The sewer grate in the basement's floor: the way down to the Potholes. */
    private BlockPos sewerGrate;
    private boolean torn;
    /** Blobs to a muddy basement. */
    public static final int BLOBS = 5;
    private BlockPos denChest;
    private StairDoor denDoor;
    /** Cells in front of a sliding door's path: never paint or put anything there. */
    private final boolean[][] noPaint = new boolean[W][D];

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
    public static Mill generate(ServerLevel level, BlockPos pos, Direction facing, RandomSource r) { return generate(level, pos, facing, r, false); }

    /** {@code torn}: its way in is a hole ripped in its wall, with the end of a {@link TornWay} behind it. */
    static Mill generate(ServerLevel level, BlockPos pos, Direction facing, RandomSource r, boolean torn) {
        lastForklifts = 0;
        int y = pos.getY() + RISE_ABOVE;
        if (y + H + 2 > level.getMaxY()) y = pos.getY() - 30 - H;
        if (y + H + 2 > level.getMaxY() || y - BH - MillPlant.PIT - 2 < level.getMinY()) return null;
        FisherMillGenerator g = new FisherMillGenerator(level, r, pos.getX() - W / 2, y, pos.getZ() - D / 2);
        g.torn = torn;
        g.build();
        BlockPos in = g.at(1, 1, D / 2);
        FisherMills.get(level).add(pos, facing, in, Direction.EAST, g.at(0, -BH, 0), g.at(W - 1, H - 1, D - 1));
        last = new Mill(g.at(0, 0, 0), g.at(W - 1, H - 1, D - 1), in, g.machines, g.rooms, g.rails, g.decals, g.chests,
                g.at(0, -BH, 0), g.denChest, g.denDoor, g.momolings, g.closets, g.generators, List.copyOf(g.blobs), g.sewerGrate);
        return last;
    }

    BlockPos at(int x, int y, int z) {
        return new BlockPos(x0 + x, y0 + y, z0 + z);
    }

    void set(int x, int y, int z, BlockState s) {
        level.setBlock(at(x, y, z), s, Block.UPDATE_CLIENTS);
        if (s.getBlock() instanceof JointedPipe || s.is(MillBlocks.SPOUT) || s.is(MillBlocks.CREAM_SPOUT) || s.is(MillBlocks.SLOPING_DUCT) || s.is(MillBlocks.FIXTURE)) pipework.laid.add(new BlockPos(x, y, z));
    }

    private final MillPipes pipework = new MillPipes(this);

    /** Whether a pipe can come down here: open floor nothing else has been kept clear for. */
    boolean clearFor(BlockPos p) {
        int f = p.getY() < 0 ? -1 : p.getY() / FH;
        return free(p.getX(), f, p.getZ()) && p.getY() == base(f) + 1;
    }

    BlockState get(int x, int y, int z) {
        return level.getBlockState(at(x, y, z));
    }

    /** Where the door of Momo's den is, in a mill whose basement's floor is {@code y} (its lowest corner's x and z): the south-west corner. */
    static BlockPos denDoor(int x0, int y, int z0) {
        return new BlockPos(x0 + DEN_DOOR_X, y + 1, z0 + DEN_Z0);
    }

    private static int base(int f) {
        return f < 0 ? -BH : f * FH;
    }

    /** From a floor's floor blocks to the ceiling's. */
    private static int high(int f) {
        return f < 0 ? BH : FH;
    }

    boolean isColumn(int f, int x, int z) {
        return cols[x][f + 2][z];
    }

    private void build() {
        shell();
        basement = new MillBasement(this);
        basement.shell();
        stairs();
        den();
        dragged();
        basement.rooms();
        baseHead = basement.head;
        grate();
        columns();
        entrance();
        MillAreas.cut(this);
        MillYards.cut(this, r);
        MillFloors floors = new MillFloors(this);
        floors.gallery();
        floors.holes();
        floors.dress();
        dynamo();
        for (int f = 0; f < FLOORS; f++) {
            wallThings(f);
            debris(f);
        }
        camps();
        MillAreas.speakers(this);
        clearSlides();
        MillRooms.dust(this, r);
        pipework.fit();
        sealBasement();
        blobs();
    }

    /** Where the basement's machines stand that were put there as generators: one of them still has something in its tank. */
    private final List<int[]> generatorSpots = new ArrayList<>();
    /** Test hook: the last mill's old generator. */
    public static volatile BlockPos lastDynamo;

    private void dynamo() {
        if (basement.board != null) { lastDynamo = at(basement.board.getX(), basement.board.getY(), basement.board.getZ()); return; }
        int b = base(-1);
        int[] at = generatorSpots.isEmpty() ? null : generatorSpots.get(r.nextInt(generatorSpots.size()));
        for (int t = 0; t < 4000 && at == null; t++) {
            int x = 4 + r.nextInt(W - 8), z = 4 + r.nextInt(D - 8);
            if (free(x, -1, z) && awayFromWall(x, b, z) != null) at = new int[]{x, z};
        }
        if (at == null) return;
        BlockState was = get(at[0], b + 1, at[1]);
        Direction d = was.getBlock() instanceof MachineBlock ? was.getValue(MachineBlock.FACING) : awayFromWall(at[0], b, at[1]);
        set(at[0], b + 1, at[1], MillBlocks.DYNAMO.defaultBlockState().setValue(MillBlocks.FACING, d));
        lastDynamo = at(at[0], b + 1, at[1]);
    }

    /**
     * The blobs: five to a mill, each somewhere open in the muddy basement, well apart, and away from the stairs and from Momo's door. They beat like hearts; punch one and see.
     */
    private void blobs() {
        int b = base(-1);
        int wx = 138, wz = 62;                                            // the stair's door
        List<int[]> spots = new ArrayList<>();
        for (int x = 4; x < W - 4; x++)
            for (int z = 4; z < D - 4; z++) {
                if (Math.hypot(x - wx, z - wz) < 25 || Math.hypot(x - DEN_DOOR_X, z - DEN_Z0) < 22) continue;
                boolean clear = true;
                for (int dx = -2; dx <= 2 && clear; dx++)
                    for (int dz = -2; dz <= 2 && clear; dz++) {
                        if (baseHead == null || baseHead[x + dx][z + dz] < 4 || !basement.muddy(x + dx, z + dz)) { clear = false; break; }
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
                    for (int y = -BH; y < 0; y++) if (!get(x, y, z).isSolidRender()) set(x, y, z, MillBasement.wall(x, y, z));
    }

    // ------------------------------------------------------------------ the building

    /** The solid of the wing, the tower and Stair B's box, with every room and doorway left open in it. */
    private void shell() {
        BlockState air = Blocks.AIR.defaultBlockState();
        byte[][][] open = new byte[FLOORS][W][D];                          // how many blocks up it's open
        for (MillLayout.Room m : MillLayout.ROOMS) {
            if (m.floor() == 0) continue;
            rooms++;
            for (int x = m.x0(); x <= m.x1(); x++) for (int z = m.z0(); z <= m.z1(); z++) { open[m.floor() - 1][x][z] = FH - 1; room[m.floor() - 1][x][z] = true; }
        }
        for (MillLayout.Door d : MillLayout.DOORS) {
            if (d.kind().equals("bridge door")) continue;
            for (int x = d.x0(); x <= d.x1(); x++) for (int z = d.z0(); z <= d.z1(); z++) open[d.floor() - 1][x][z] = 3;
            for (int x = d.x0() - 2; x <= d.x1() + 2; x++) for (int z = d.z0() - 2; z <= d.z1() + 2; z++) res(d.floor() - 1, x, z);   // nothing put in the way
        }
        for (int x = 0; x < W; x++) for (int z = 0; z < D; z++) set(x, 0, z, MillFloors.wall(x, 0, z));          // over the basement
        for (int[] s : MillLayout.SOLID)
            for (int x = s[0]; x <= s[1]; x++)
                for (int z = s[2]; z <= s[3]; z++)
                    for (int y = Math.max(1, s[4]); y <= s[5]; y++) {
                        int f = y / FH, dy = y % FH;
                        set(x, y, z, dy != 0 && f < FLOORS && dy <= open[f][x][z] ? air : MillFloors.wall(x, y, z));
                    }
    }

    /** The five stairs, in their boxes, with rails wherever there's a drop beside you. */
    private void stairs() {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (MillLayout.Stair s : MillLayout.STAIRS) {
            java.util.Map<Long, List<MillLayout.Tread>> by = new java.util.HashMap<>();
            for (MillLayout.Tread t : MillLayout.TREADS) if (t.stair() == s.id()) by.computeIfAbsent(key(t.x(), t.z()), k -> new ArrayList<>()).add(t);
            for (int x = s.x0(); x <= s.x1(); x++)
                for (int z = s.z0(); z <= s.z1(); z++) {
                    int low = s.y0();
                    List<MillLayout.Tread> here = by.getOrDefault(key(x, z), List.of());
                    int first = here.stream().mapToInt(MillLayout.Tread::y).min().orElse(s.y0());
                    if (first - s.y0() <= BH && s.id() != 'B') low = first;   // solid under the lowest flight (B's is open steel)
                    for (int y = s.y0(); y < s.y1(); y++) set(x, y, z, y > low ? air : y == low ? MillBlocks.at(MillBlocks.FLOOR, x, 0, z, 0) : MillBlocks.at(MillBlocks.GREY, x, Math.floorMod(y, FH), z, 0));
                    for (MillLayout.Tread t : here) set(x, t.y(), z, t.up() == null ? MillBlocks.at(MillBlocks.FLOOR, x, 0, z, (x + z + t.y()) % 5 == 0 ? 1 : 0) : step(t, by).setValue(StairBlock.FACING, t.up()));
                }
            for (List<MillLayout.Tread> l : by.values()) for (MillLayout.Tread t : l) rail(s, by, t);
            putRails();
        }
        // down in the basement: walls round Stair C, and a plain doorway out of it
        int b = -BH;
        for (int x = STAIR_X0; x <= W - 2; x++)
            for (int z = STAIR_Z0; z <= STAIR_Z1; z++)
                if (x == STAIR_X0 || x == W - 2 || z == STAIR_Z0 || z == STAIR_Z1)
                    for (int dy = 1; dy < BH; dy++) set(x, b + dy, z, MillBasement.wall(x, b + dy, z));
        for (int z = 62; z <= 63; z++) {
            for (int dy = 1; dy <= 3; dy++) set(STAIR_X0, b + dy, z, air);
            trim(STAIR_X0, b, z, Direction.Axis.X);
        }
    }

    /** Each stair's own steps: A's white with red ends, B's open steel, C's bare, D's bare and then chipped cream, E's ochre. */
    private static BlockState step(MillLayout.Tread t, java.util.Map<Long, List<MillLayout.Tread>> by) {
        return switch (t.stair()) {
            case 'A' -> {
                Direction right = t.up().getClockWise();
                boolean more = by.getOrDefault(key(t.x() + right.getStepX(), t.z() + right.getStepZ()), List.of()).stream().anyMatch(o -> o.y() == t.y() && o.up() == t.up());
                yield MillBlocks.PAINTED_STAIRS.defaultBlockState().setValue(MillBlocks.RIGHT, !more);
            }
            case 'B' -> MillBlocks.STEEL_STAIRS.defaultBlockState();
            case 'D' -> (t.x() > 95 ? MillBlocks.CREAM_STAIRS : MillBlocks.BARE_STAIRS).defaultBlockState();
            case 'E' -> MillBlocks.OCHRE_STAIRS.defaultBlockState();
            default -> MillBlocks.BARE_STAIRS.defaultBlockState();
        };
    }

    private static long key(int x, int z) {
        return (long) x << 32 | z;
    }

    /** Which sides of a tread want a rail: those with nothing beside them to step onto. */
    private void rail(MillLayout.Stair s, java.util.Map<Long, List<MillLayout.Tread>> by, MillLayout.Tread t) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (t.up() != null && d.getAxis() == t.up().getAxis()) continue;
            int nx = t.x() + d.getStepX(), nz = t.z() + d.getStepZ();
            if (!s.has(nx, nz) || get(nx, t.y(), nz).isSolidRender() || !get(t.x(), t.y() + 1, t.z()).isAir()) continue;
            if (by.getOrDefault(key(nx, nz), List.of()).stream().anyMatch(o -> Math.abs(o.y() - t.y()) <= 1)) continue;
            sides.add(new Side(new BlockPos(t.x(), t.y(), t.z()), t.up(), d));
        }
    }

    /** Rails and steps for a set of treads of the basement's own. */
    void railed(MillLayout.Stair s, List<MillLayout.Tread> treads) {
        java.util.Map<Long, List<MillLayout.Tread>> by = new java.util.HashMap<>();
        for (MillLayout.Tread t : treads) by.computeIfAbsent(key(t.x(), t.z()), k -> new ArrayList<>()).add(t);
        for (MillLayout.Tread t : treads) if (t.up() != null) set(t.x(), t.y(), t.z(), MillBlocks.STEEL_STAIRS.defaultBlockState().setValue(StairBlock.FACING, t.up()));
        for (MillLayout.Tread t : treads) rail(s, by, t);
        putRails();
        sides.clear();
    }

    /** A length of rail wanted on the {@code side} of a tread going {@code up} (null: flat). */
    private record Side(BlockPos at, Direction up, Direction side) {}

    private final java.util.Set<Side> sides = new java.util.LinkedHashSet<>();

    /** Puts the rails up, each end of each made to meet the next: up a flight, round a landing, on up the next. One with nothing to meet loops back on itself. */
    private void putRails() {
        for (Side a : sides) {
            BlockPos p = a.at;
            Direction u = a.up, d = a.side;
            if (!get(p.getX(), p.getY() + 1, p.getZ()).isAir()) continue;       // the other half of a corner
            BlockState s;
            if (u == null) {
                Direction second = d.getClockWise();
                if (sides.contains(new Side(p, null, d.getCounterClockWise())) && !sides.contains(new Side(p, null, second))) { second = d; d = d.getCounterClockWise(); }
                boolean corner = sides.contains(new Side(p, null, second));
                s = BackroomsMod.GUARD_RAIL.defaultBlockState().setValue(GuardRailBlock.FACING, d).setValue(GuardRailBlock.CORNER, corner)
                        .setValue(GuardRailBlock.LEFT, guardEnd(p, d, d.getCounterClockWise())).setValue(GuardRailBlock.RIGHT, corner ? guardEnd(p, second, second.getClockWise()) : guardEnd(p, d, second));
            } else {
                BlockPos lo = p.relative(u.getOpposite()), hi = p.relative(u);
                int low = sides.contains(new Side(lo.below(), u, d)) ? 0 : sides.contains(new Side(lo.relative(d).below(), null, u)) ? 1 : sides.contains(new Side(lo.relative(d).below(2), null, u)) ? 2
                        : sides.contains(new Side(lo.relative(d).below(), d.getOpposite(), u)) ? 1 : 3;
                int high = sides.contains(new Side(hi.above(), u, d)) ? 0 : sides.contains(new Side(hi.relative(d), null, u.getOpposite())) ? 1 : sides.contains(new Side(hi.relative(d).above(), null, u.getOpposite())) ? 2
                        : sides.contains(new Side(hi.relative(d).above(), d, u.getOpposite())) ? 4 : 3;
                s = BackroomsMod.STAIR_RAIL.defaultBlockState().setValue(StairRailBlock.FACING, u).setValue(StairRailBlock.RIGHT, d == u.getClockWise()).setValue(StairRailBlock.LOW, low).setValue(StairRailBlock.HIGH, high);
            }
            set(p.getX(), p.getY() + 1, p.getZ(), s);
            rails++;
        }
    }

    /** How the rail on side d of a flat tread goes on past its end e: 0 on along, 1 round a corner to a flight's rail, 2 back on itself, 3 into the rail across it. */
    private int guardEnd(BlockPos p, Direction d, Direction e) {
        BlockPos n = p.relative(e), c = n.relative(d);
        if (sides.contains(new Side(n, null, d))) return 0;
        for (int dy = 1; dy <= 2; dy++) if (sides.contains(new Side(c.above(dy), d, e.getOpposite()))) return 1;
        for (int dy = 0; dy <= 1; dy++) if (sides.contains(new Side(c.below(dy), d.getOpposite(), e.getOpposite()))) return 1;
        if (sides.contains(new Side(c, null, e.getOpposite()))) return 3;
        return get(n.getX(), n.getY() + 1, n.getZ()).isSolidRender() ? 0 : 2;
    }

    /** The columns, each room's own kind. */
    private void columns() {
        for (MillLayout.Room m : MillLayout.ROOMS) {
            if (MillLayout.columns(m) == MillLayout.Columns.NONE) continue;
            for (int x = m.x0(); x <= m.x1(); x++)
                for (int z = m.z0(); z <= m.z1(); z++)
                    if (MillLayout.column(m, x, z)) {
                        cols[x][m.floor() + 1][z] = true;
                        boolean octagon = MillLayout.columns(m) == MillLayout.Columns.OCTAGON, round = MillLayout.columns(m) == MillLayout.Columns.ROUND_AND_SQUARE && (x - m.x0() + z - m.z0()) % 12 == 0;
                        Block kind = octagon ? MillBlocks.OCTAGON : round ? MillBlocks.ROUND : MillBlocks.COLUMN;
                        for (int dy = 1; dy < FH; dy++)
                            set(x, m.y() + dy, z, m.zone() == MillLayout.Zone.OLD ? MillFloors.wall(x, m.y() + dy, z)
                                    : kind.defaultBlockState().setValue(MillBlocks.PART, dy == 1 ? 0 : dy == FH - 1 ? 2 : 1));
                    }
        }
    }

    /** The crawl hole, low in the middle of the west wall, with a little clear space in front of it. */
    private void entrance() {
        if (torn) TornWay.mill(this);
        else set(1, 1, D / 2, BackroomsMod.FISHER_MILL_CRAWL_HOLE.defaultBlockState().setValue(CrawlHoleBlock.PAPER, CrawlHoleBlock.WHITE).setValue(CrawlHoleBlock.FACING, Direction.EAST));
        for (int x = 1; x <= 6; x++)
            for (int z = D / 2 - 3; z <= D / 2 + 3; z++) reserved[x][2][z] = true;
    }

    // ------------------------------------------------------------------ machinery

    /** Whether (x, z) is in one of floor {@code f}'s rooms (a door or a stair isn't one). */
    boolean inside(int f, int x, int z) {
        return f >= 0 && x >= 0 && z >= 0 && x < W && z < D && room[f][x][z];
    }

    boolean free(int x, int f, int z) {
        if (f >= 0 && !inside(f, x, z)) return false;
        if (x < 2 || z < 2 || x >= W - 2 || z >= D - 2 || reserved[x][f + 2][z] || isColumn(f, x, z)) return false;
        int b = base(f);
        return get(x, b + 1, z).isAir() && get(x, b + 2, z).isAir() && !get(x, b, z).isAir();
    }

    boolean machine(Kind kind, int x, int f, int z, Direction facing) {
        int dy = kind == Kind.PANEL ? 2 : Math.max(1, kind.wallY);
        if (kind == Kind.PANEL || kind.wallY > 0) {
            if (x < 2 || z < 2 || x >= W - 2 || z >= D - 2 || f >= 0 && !inside(f, x, z) || !get(x, base(f) + dy, z).isAir()) return false;
        } else if (!free(x, f, z)) return false;
        set(x, base(f) + dy, z, BackroomsMod.MACHINES.get(kind).defaultBlockState().setValue(MachineBlock.FACING, facing));
        reserved[x][f + 2][z] = true;
        if (kind == Kind.GENERATOR && f == -1) generatorSpots.add(new int[]{x, z});
        machines++;
        return true;
    }

    void column(int x, int z, int fromY, int toY, Block block) {
        BlockState s = block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        for (int y = fromY; y <= toY; y++) {
            if (!get(x, y, z).isAir()) return;
            set(x, y, z, s);
        }
    }

    // ------------------------------------------------------------------ the lower floors: hallways and storage rooms

    private static final char ROOM = 'R', HALL = 'C', STAIR = 'S', WALL = 'W', DOOR = 'D', AREA = 'A';

    enum Use { PIPES, TOOLS, STORE, ELECTRICAL, WORKSHOP, OFFICE, CONTROL, UTILITY, ASBESTOS, MACHINES, SUPPLY, GENERATOR }

    /** The way out from a wall, if (x, z) has one right behind it. */
    Direction awayFromWall(int x, int b, int z) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int wx = x - d.getStepX(), wz = z - d.getStepZ();
            if (get(wx, b + 1, wz).isSolidRender() && get(wx, b + 2, wz).isSolidRender()) return d;
        }
        return null;
    }

    private boolean nearColumn(int f, int x, int z, int d) {
        for (int dx = -d; dx <= d; dx++)
            for (int dz = -d; dz <= d; dz++) if (x + dx >= 0 && z + dz >= 0 && x + dx < W && z + dz < D && isColumn(f, x + dx, z + dz)) return true;
        return false;
    }

    private boolean clearAround(int x, int f, int z) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                if (reserved[x + dx][f + 2][z + dz] || isColumn(f, x + dx, z + dz)) return false;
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
    void trim(int x, int b, int z, Direction.Axis axis) {
        trim(x, b, z, axis, BackroomsMod.DOOR_TRIM);
    }

    void trim(int x, int b, int z, Direction.Axis axis, Block frame) {
        int ax = axis == Direction.Axis.Z ? 1 : 0, az = 1 - ax;          // along the wall
        boolean a = get(x - ax, b + 1, z - az).isSolidRender(), bb = get(x + ax, b + 1, z + az).isSolidRender();
        for (int dy = 1; dy <= 3; dy++) {
            if (!get(x, b + dy, z).isAir()) continue;
            set(x, b + dy, z, frame.defaultBlockState().setValue(DoorTrimBlock.AXIS, axis)
                    .setValue(DoorTrimBlock.POST_A, a).setValue(DoorTrimBlock.POST_B, bb).setValue(DoorTrimBlock.TOP, dy == 3));
        }
    }

    /** Racks, shelves, desks, consoles and junk: along the walls mostly, a few things standing in the middle. */
    /** How many industrial research sites this mill has (the device's intermediate research: benches and a terminal). */
    private int researchSites;
    public static float RESEARCH_SITE_CHANCE = 0.35f;

    void furnish(int f, List<int[]> room, Use use) {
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
            if (reserved[x][f + 2][z] || isColumn(f, x, z)) continue;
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
                    column(x, z, b + 1, use == Use.UTILITY ? b + high(f) - 1 : b + 1 + r.nextInt(3), BackroomsMod.RUSTED_PIPE);   // pipe lengths, or a riser
                    reserved[x][f + 2][z] = true;
                }
            }
        }
    }

    void res(int f, int x, int z) {
        if (x >= 0 && z >= 0 && x < W && z < D) reserved[x][f + 2][z] = true;
    }

    // ------------------------------------------------------------------ the basements

    /** Momo's den, in the muddy basement's south-west corner: inside x DEN_X0..DEN_X1, z DEN_Z0..DEN_Z1, the door in its north wall. */
    private static final int DEN_X0 = 3, DEN_X1 = 24, DEN_Z0 = D - 22, DEN_Z1 = D - 4, DEN_DOOR_X = 12;

    private static boolean inDen(int x, int z) {
        return x >= DEN_X0 - 1 && x <= DEN_X1 + 1 && z >= DEN_Z0 - 2 && z <= DEN_Z1 + 1;
    }

    /** Stair C's box down in the basement: its walls' outsides (the east one is the mill's own). */
    private static final int STAIR_X0 = 140, STAIR_Z0 = 59, STAIR_Z1 = 65;

    private static boolean inStair(int x, int z) {
        return x >= STAIR_X0 && z >= STAIR_Z0 && z <= STAIR_Z1;
    }

    private MillBasement basement;
    /** The basement's plan, per column: -1 kept out of it (the stairwell, the den), 0 wall, else the headroom. */
    private int[][] baseHead;

    boolean basementKeptOut(int x, int z) {
        return inStair(x, z) || inDen(x, z);
    }

    /** The one sewer grate, on dry floor out in the open: away from the stair and from Momo's door. There's always exactly one. */
    private void grate() {
        List<int[]> spots = new ArrayList<>();
        for (int near = 20; near >= 0 && spots.isEmpty(); near -= 10)
            for (int x = 4; x < W - 4; x++)
                for (int z = 4; z < D - 4; z++) {
                    if (Math.hypot(x - STAIR_X0, z - 62) < near || Math.hypot(x - DEN_DOOR_X, z - DEN_Z0) < near) continue;
                    boolean clear = true;
                    for (int dx = -1; dx <= 1 && clear; dx++)
                        for (int dz = -1; dz <= 1 && clear; dz++) {
                            BlockState st = get(x + dx, 1 - BH, z + dz);
                            clear = baseHead[x + dx][z + dz] >= 3 && !basement.muddy(x + dx, z + dz) && (st.isAir() || st.is(BackroomsMod.MOSS_CARPET) || st.is(MillBlocks.FLOOR_LITTER));
                        }
                    if (clear) spots.add(new int[]{x, z});
                }
        int[] at = spots.get(r.nextInt(spots.size()));
        set(at[0], 1 - BH, at[1], BackroomsMod.SEWER_GRATE.defaultBlockState());
        res(-1, at[0], at[1]);
        sewerGrate = at(at[0], 1 - BH, at[1]);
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
                for (int dy = 1; dy < BH; dy++) set(x, b + dy, z, MillBasement.wall(x, b + dy, z));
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

        // its shape: a way in that turns, a tall round chamber with the nest in the middle of it, hollows round the outside for her young, a side room for the best
        // of what she's found, and a crawl to where she keeps the chest. Kept in local coordinates, 0..dw-1 x 0..dd-1.
        int dw = DEN_X1 - DEN_X0 + 1, dd = DEN_Z1 - DEN_Z0 + 1;
        int ex = DEN_DOOR_X - DEN_X0;                                    // the way in, at the north wall
        int[][] tall = denShape(dw, dd, ex);
        boolean[][] solid = new boolean[dw][dd];
        int[][] low = new int[dw][dd];                                   // ceiling hanging down this many blocks
        for (int x = 0; x < dw; x++)
            for (int z = 0; z < dd; z++) {
                solid[x][z] = tall[x][z] == 0;
                low[x][z] = BH - 1 - tall[x][z];
                int wx = DEN_X0 + x, wz = DEN_Z0 + z;
                for (int dy = 1; dy <= tall[x][z]; dy++) set(wx, b + dy, wz, air);
                if (!solid[x][z]) {
                    if (tall[x][z] < BH - 1) set(wx, b + tall[x][z] + 1, wz, MillBasement.floor(wx, wz, false));
                    set(wx, b, wz, MillBasement.floor(wx, wz, true));
                }
            }
        // the nest; and her chest, at the end of the crawl
        int bx = NEST_X - 1, bz = NEST_Z - 1, cx = 20, cz = 17;
        Direction chestFace = Direction.WEST;
        boolean[][] keep = new boolean[dw][dd];                          // the nest, the chest and the way to them: nothing else goes here
        boolean[][] round = new boolean[dw][dd];                         // (and the nest is walked round)
        for (int x = 0; x < dw; x++) round[x] = solid[x].clone();
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) {
            keep[bx + i][bz + j] = round[bx + i][bz + j] = true;
            set(DEN_X0 + bx + i, b + 1, DEN_Z0 + bz + j, BackroomsMod.MOMO_NEST.defaultBlockState().setValue(PileBlock.VARIANT, r.nextInt(4)));
        }
        int[][] dist = denDistances(round, dw, dd, ex);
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
        // pictures of herself, all the way in
        for (int x = 0, made = 0; x < ex && made < 4; x += 2)
            for (int z = 1; z <= 3 && made < 4; z++) {
                Direction out = denWallDir(solid, dw, dd, x, z);
                if (solid[x][z] || out == null || !get(DEN_X0 + x, b + 2, DEN_Z0 + z).isAir()) continue;
                set(DEN_X0 + x, b + 2, DEN_Z0 + z, BackroomsMod.MOMO_POSTER.defaultBlockState().setValue(WallDecalBlock.FACING, out).setValue(WallDecalBlock.VARIANT, made++ % 4));
                posters++;
            }
        for (int a = -1; a <= 2; a++) for (int c = 0; c <= 1; c++) if (ex + a >= 0 && ex + a < dw) keep[ex + a][c] = true;     // just inside the door

        // pipes: runs across the ceiling, and up the walls
        BlockState pipeX = BackroomsMod.RUSTED_PIPE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        BlockState pipeZ = BackroomsMod.RUSTED_PIPE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        BlockState pipeY = BackroomsMod.RUSTED_PIPE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        for (int zz : new int[]{NEST_Z - 5, NEST_Z - 2, NEST_Z + 3})
            for (int x = 0; x < dw; x++) if (tall[x][zz] >= 4 && get(DEN_X0 + x, b + 4, DEN_Z0 + zz).isAir()) set(DEN_X0 + x, b + 4, DEN_Z0 + zz, pipeX);
        for (int z = 0; z < dd; z++) if (tall[NEST_X - 4][z] >= 5 && get(DEN_X0 + NEST_X - 4, b + 5, DEN_Z0 + z).isAir()) set(DEN_X0 + NEST_X - 4, b + 5, DEN_Z0 + z, pipeZ);
        for (int t = 0, made = 0; t < 400 && made < 9; t++) {
            int x = r.nextInt(dw), z = r.nextInt(dd);
            if (solid[x][z] || keep[x][z] || denWallDir(solid, dw, dd, x, z) == null) continue;
            if (tall[x][z] < 4) continue;
            for (int dy = 1; dy < BH; dy++) if (get(DEN_X0 + x, b + dy, DEN_Z0 + z).isAir()) set(DEN_X0 + x, b + dy, DEN_Z0 + z, pipeY);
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
        remains(b, solid, keep, dw, dd);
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
                if (keep[x][z]) { if (r.nextFloat() < 0.08f) set(wx, b + 1, wz, debris); continue; }
                float t = r.nextFloat();
                if (t < 0.55f) set(wx, b + 1, wz, BackroomsMod.MOMO_HOARD.defaultBlockState().setValue(PileBlock.VARIANT, r.nextInt(4)));
                else if (t < 0.68f) {
                    Kind k = junk[r.nextInt(junk.length)];
                    set(wx, b + 1, wz, BackroomsMod.MACHINES.get(k).defaultBlockState().setValue(MachineBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(r)));
                    if (k == Kind.CRATE && r.nextFloat() < 0.5f && get(wx, b + 2, wz).isAir())
                        set(wx, b + 2, wz, BackroomsMod.MACHINES.get(Kind.CRATE).defaultBlockState().setValue(MachineBlock.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(r)));
                } else if (t < 0.78f) set(wx, b + 1, wz, debris);
            }
        // one dead lamp, near the middle, under open ceiling
        for (int rad = 0; rad < 10; rad++) {
            boolean done = false;
            for (int x = dw / 2 - rad; x <= dw / 2 + rad && !done; x++)
                for (int z = dd / 2 - rad; z <= dd / 2 + rad && !done; z++) {
                    if (x < 0 || z < 0 || x >= dw || z >= dd || solid[x][z] || low[x][z] > 0) continue;
                    if (!get(DEN_X0 + x, b + BH - 1, DEN_Z0 + z).isAir() && !get(DEN_X0 + x, b + BH - 1, DEN_Z0 + z).is(BackroomsMod.RUSTED_PIPE)) continue;
                    set(DEN_X0 + x, b + BH - 1, DEN_Z0 + z, BackroomsMod.INDUSTRIAL_LAMP.defaultBlockState().setValue(IndustrialLampBlock.LIT, false));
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
     * What's left of whoever she's brought here: six slumped against the walls, some short of an arm, a leg or their head, two lying where they
     * were crawling to the door, and loose bones all over the floor.
     */
    private void remains(int b, boolean[][] solid, boolean[][] keep, int dw, int dd) {
        List<Integer> kinds = new ArrayList<>(List.of(0, 1, 2, 3, 4, 5, 6, 7));
        for (int i = kinds.size(); i > 1; i--) java.util.Collections.swap(kinds, i - 1, r.nextInt(i));
        List<int[]> sat = new ArrayList<>();
        for (int gap = 4; gap > 0; gap--)                                  // well apart, if there's room
            for (int t = 0; t < 400 && !kinds.isEmpty(); t++) {
                int x = r.nextInt(dw), z = 2 + r.nextInt(dd - 2), k = kinds.getFirst(), apart = gap;
                Direction out = k < MillBones.SITTING ? denWallDir(solid, dw, dd, x, z) : Direction.Plane.HORIZONTAL.getRandomDirection(r);
                if (out == null || !bare(b, solid, x, z) || k < MillBones.SITTING && !get(DEN_X0 + x - out.getStepX(), b + 1, DEN_Z0 + z - out.getStepZ()).isSolidRender()) continue;
                Direction side = out.getClockWise();                      // (not with an arm through a shelf)
                if (get(DEN_X0 + x + side.getStepX(), b + 1, DEN_Z0 + z + side.getStepZ()).is(BackroomsMod.STEEL_SHELVING) || get(DEN_X0 + x - side.getStepX(), b + 1, DEN_Z0 + z - side.getStepZ()).is(BackroomsMod.STEEL_SHELVING)) continue;
                int fx = x + out.getStepX(), fz = z + out.getStepZ(), gx = x - out.getStepX(), gz = z - out.getStepZ();
                if (!bare(b, solid, fx, fz) || k >= MillBones.SITTING && !bare(b, solid, gx, gz) || sat.stream().anyMatch(s -> Math.abs(s[0] - x) + Math.abs(s[1] - z) < apart)) continue;
                set(DEN_X0 + x, b + 1, DEN_Z0 + z, MillBones.of(k, out));
                keep[x][z] = keep[fx][fz] = true;                         // (nothing heaped on their legs)
                if (k >= MillBones.SITTING) keep[gx][gz] = true;
                sat.add(new int[]{x, z});
                kinds.removeFirst();
            }
        for (int t = 0, made = 0; t < 500 && made < 12; t++) {
            int x = r.nextInt(dw), z = r.nextInt(dd);
            if (!bare(b, solid, x, z) || sat.stream().anyMatch(s -> Math.abs(s[0] - x) + Math.abs(s[1] - z) < 2)) continue;
            set(DEN_X0 + x, b + 1, DEN_Z0 + z, MillBones.of(MillBones.CRAWLING + r.nextInt(MillBones.KINDS - MillBones.CRAWLING), Direction.Plane.HORIZONTAL.getRandomDirection(r)));
            made++;
        }
    }

    private boolean bare(int b, boolean[][] solid, int x, int z) {
        return x >= 0 && z >= 0 && x < solid.length && z < solid[0].length && !solid[x][z] && openFloor(DEN_X0 + x, b, DEN_Z0 + z);
    }

    /** The middle of the nest, in the den's own cells. */
    private static final int NEST_X = 11, NEST_Z = 11;

    /** How high the den is open at each of its cells (0: wall). */
    private int[][] denShape(int dw, int dd, int ex) {
        int[][] h = new int[dw][dd];
        for (int x = 0; x < dw; x++)
            for (int z = 0; z < dd; z++) {
                double d = Math.hypot(x - NEST_X, z - NEST_Z) + (r.nextFloat() < .2f ? .5 : 0);          // the bottom of a round bin, its sides rough
                if (d < 6.3 && z < dd - 1) h[x][z] = d < 3.4 ? 6 : d < 5 ? 5 : 4;
            }
        dig(h, ex, ex + 1, 0, 2, 3);                                      // in at the door, west, and round the corner
        dig(h, 2, ex + 1, 1, 2, 3);
        dig(h, 2, 3, 1, 9, 3);
        dig(h, 2, 6, 8, 9, 3);
        dig(h, 13, 16, 1, 3, 2);                                          // hollows
        dig(h, 14, 15, 4, 5, 2);
        dig(h, 1, 3, 13, 15, 2);
        dig(h, 4, 6, 14, 14, 2);
        dig(h, 8, 10, 17, 18, 2);
        dig(h, 17, 21, 7, 12, 4);                                         // the side room
        dig(h, 16, 17, 9, 10, 3);
        dig(h, 14, 21, 16, 17, 2);                                        // the crawl, and where it ends
        dig(h, 18, 21, 15, 18, 3);
        return h;
    }

    private static void dig(int[][] h, int x0, int x1, int z0, int z1, int high) {
        for (int x = Math.max(0, x0); x <= Math.min(h.length - 1, x1); x++) for (int z = z0; z <= Math.min(h[0].length - 1, z1); z++) h[x][z] = Math.max(h[x][z], high);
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

    /** Old marks on the floor where something was pulled along the passage and in at her door. */
    private void dragged() {
        int b = base(-1), z0 = DEN_Z0 - 2, z1 = DEN_Z0 + 2;
        for (int k = 0; k < 9; k++) if (openFloor(DEN_DOOR_X, b, z0 - 1)) z0--; else break;
        boolean begun = false;
        for (int z = z0; z <= z1; z++) {
            if (z == DEN_Z0 - 2 || !openFloor(DEN_DOOR_X, b, z)) continue;                          // (her door slides across that row)
            set(DEN_DOOR_X, b + 1, z, MillBlocks.FIXTURE.defaultBlockState().setValue(MillFixture.FACING, Direction.NORTH).setValue(MillFixture.KIND, begun ? MillFixture.DRAG : MillFixture.DRAG_START));
            begun = true;
        }
    }

    private boolean openFloor(int x, int b, int z) {
        return get(x, b + 1, z).isAir() && get(x, b, z).isSolidRender();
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
            int dy0 = 1 + r.nextInt(Math.max(1, BH - 1 - ph));
            if (dy0 + ph - 1 > BH - 2) continue;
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
                            || wall.is(BackroomsMod.FISHER_MILL_MOSSY_CONCRETE) || wall.is(BackroomsMod.FISHER_MILL_MOSSY_BRICK) || wall.is(MillBlocks.DAMP);
                    ok = masonry && (!own || get(cx, y, cz).isAir());
                }
            if (!ok || !fresh(pi, x, b + dy0, z)) continue;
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

    /** The floor under every cell a sliding door hangs in or slides through: nothing else goes there. */
    private final java.util.Set<BlockPos> slides = new java.util.HashSet<>();

    boolean slidesHere(int f, int x, int z) {
        return slides.contains(at(x, base(f), z));
    }

    /** Whatever ended up in a door's way after all is gone. */
    private void clearSlides() {
        for (BlockPos q : slides) for (int dy = 1; dy <= 3; dy++) {
            BlockState there = level.getBlockState(q.above(dy));
            if (!there.isAir() && !there.is(BackroomsMod.SLIDING_DOOR)) level.setBlock(q.above(dy), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Hangs a 2 x 3 sliding door: panels in cells c0 (left as you face it) and c1, on a rail running on to r0 and r1. */
    void hangDoor(int b, int[] c0, int[] c1, int[] r0, int[] r1, Direction facing, boolean stuck, boolean taped, int sheet) {
        int[][] cells = {c0, c1};
        for (int col = 0; col < 2; col++)
            for (int row = 0; row < 3; row++)
                set(cells[col][0], b + 1 + row, cells[col][1], BackroomsMod.SLIDING_DOOR.defaultBlockState().setValue(SlidingDoorBlock.FACING, facing)
                        .setValue(SlidingDoorBlock.PART, col + 2 * row).setValue(SlidingDoorBlock.STUCK, stuck)
                        .setValue(SlidingDoorBlock.TAPED, taped).setValue(SlidingDoorBlock.VARIANT, sheet));
        for (int[] c : new int[][]{c0, c1, r0, r1}) slides.add(at(c[0], b, c[1]));
        for (int[] c : new int[][]{c0, c1, r0, r1})
            set(c[0], b + 4, c[1], BackroomsMod.DOOR_RAIL.defaultBlockState().setValue(DoorRailBlock.FACING, facing));
    }

    int sheet() {
        return r.nextFloat() < 0.35f ? 0 : 1 + r.nextInt(SlidingDoorBlock.VARIANTS - 1);
    }

    // ------------------------------------------------------------------ things on the walls, lamps, forklifts

    /** Outlets, clocks, levers, start/stop stations, shelves and the odd calendar on the walls of every floor. */
    private void wallThings(int f) {
        int b = base(f);
        for (int t = 0, made = 0; t < 4000 && made < 30 * W * D / 5760; t++) {
            int x = 2 + r.nextInt(W - 4), z = 2 + r.nextInt(D - 4);
            if (!inside(f, x, z) || reserved[x][f + 2][z] || nearColumn(f, x, z, 2)) continue;     // a column and a fitting either side could close a hallway
            float k = r.nextFloat();
            Kind kind = k < 0.32f ? Kind.OUTLET : k < 0.45f ? Kind.CLOCK : k < 0.6f ? Kind.LEVER_BOX : k < 0.75f ? Kind.BUTTON_STATION
                    : k < 0.94f ? Kind.WALL_SHELF : Kind.CALENDAR;
            Direction away = null;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int wx = x - d.getStepX(), wz = z - d.getStepZ();
                if (isColumn(f, wx, wz)) continue;                                  // a real wall, not a column standing in a hallway
                if (get(wx, b + 1, wz).isSolidRender() && get(wx, b + kind.wallY, wz).isSolidRender() && get(wx, b + 3, wz).isSolidRender()) { away = d; break; }
            }
            if (away == null || !get(x, b + 1, z).isAir()) continue;
            if (machine(kind, x, f, z, away)) made++;
        }
    }

    /** A better chest, exactly here. */
    void chestAt(int x, int y, int z, Direction facing) {
        set(x, y, z, BackroomsMod.RUSTED_CHEST.defaultBlockState().setValue(RustedChestBlock.FACING, facing).setValue(RustedChestBlock.RICH, true));
        chests++;
    }

    private int[] lastChest;

    /** Makes the chest just put down one of the better ones. */
    void richen() {
        set(lastChest[0], lastChest[1], lastChest[2], get(lastChest[0], lastChest[1], lastChest[2]).setValue(RustedChestBlock.RICH, true));
    }

    /** A rusted chest against a wall, its front to the room. */
    boolean chest(int f, int x, int z, Direction facing) {
        if (!free(x, f, z)) return false;
        lastChest = new int[]{x, base(f) + 1, z};
        set(x, base(f) + 1, z, BackroomsMod.RUSTED_CHEST.defaultBlockState().setValue(RustedChestBlock.FACING, facing));
        reserved[x][f + 2][z] = true;
        chests++;
        return true;
    }

    /** Test hook: how many full-size forklifts the last mill got. */
    public static volatile int lastForklifts;

    /** Dead forklifts, full size (2 wide, 3 long, 2 tall), parked wherever they were left, forks down, with room in front of them. */
    void forklifts(int f, int xa, int xb, int za, int zb, int n) {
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
    void blowerHall(int f, int xa, int xb, int za, int zb) {
        int b = base(f);
        for (int t = 0, made = 0; t < 400 && made < 7; t++) {
            int x = xa + r.nextInt(Math.max(1, xb - xa)), z = za + r.nextInt(Math.max(1, zb - za - 6));
            if (!free(x, f, z) || !free(x + 1, f, z)) continue;
            Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            machine(Kind.BLOWER, x, f, z, d);
            for (int k = 0; k < 3; k++) set(x, b + 2 + k, z, MillBlocks.FIXTURE.defaultBlockState().setValue(MillFixture.FACING, d).setValue(MillFixture.KIND, MillFixture.SILENCER + k));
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
    void rollerHall(int f, int xa, int xb, int za, int zb) {
        int b = base(f);
        for (int x = xa; x + 1 <= xb; x += 9)
            for (int z = za; z <= zb; z++) {
                if (z % 5 == 0) continue;                                    // cross aisles
                for (int k = 0; k < 2; k++)
                    if (machine(Kind.ROLLER_MILL, x + k, f, z, k == 0 ? Direction.WEST : Direction.EAST) && r.nextFloat() < 0.4f)
                        column(x + k, z, b + 2, b + FH - 1, BackroomsMod.FISHER_MILL_DUCT);
            }
        place(f, xa, xb, za, zb, 6, Kind.GEARBOX, Kind.MOTOR, Kind.SCALE);
        forklifts(f, xa, xb, za, zb, 1);
    }

    /** Purifiers in rows with ducts to the ceiling, dust collectors along the north wall. */
    void purifierHall(int f, int xa, int xb, int za, int zb) {
        int b = base(f);
        for (int x = xa + 5; x < xb - 3; x += 7)
            for (int z = za + 4; z < zb - 3; z++) {
                if (z % 4 == 0) continue;
                if (machine(Kind.PURIFIER, x, f, z, Direction.EAST) && z % 4 == 2) column(x, z, b + 2, b + FH - 1, BackroomsMod.FISHER_MILL_DUCT);
            }
        for (int x = xa + 2; x < xb - 1; x += 3) machine(Kind.DUST_COLLECTOR, x, f, za, Direction.SOUTH);
        place(f, xa, xb, za, zb, 8, Kind.GEARBOX, Kind.MOTOR, Kind.SIFTER);
    }

    /** Sifters along the walls, hoppers feeding ducts in the middle. */
    void sifterHall(int f, int xa, int xb, int za, int zb) {
        int b = base(f);
        for (int z = za + 2; z < zb - 1; z++) {
            if (z % 6 == 0) continue;
            machine(Kind.SIFTER, xa, f, z, Direction.EAST);
            machine(Kind.SIFTER, xb - 3, f, z, Direction.WEST);
        }
        for (int x = xa + 6; x < xb - 6; x += 5)
            for (int z = za + 5; z < zb - 4; z += 6)
                if (machine(Kind.HOPPER, x, f, z, Direction.NORTH)) column(x, z, b + 2, b + FH - 1, BackroomsMod.FISHER_MILL_DUCT);
        place(f, xa, xb, za, zb, 8, Kind.GEARBOX, Kind.SIFTER, Kind.BELT_WHEEL);
    }

    /** The packing floor: bagging machines under ducts, each with a scale, sacks and crates piled up. */
    void packingHall(int f, int xa, int xb, int za, int zb) {
        int b = base(f);
        for (int z = za + 3; z < zb - 4; z += 4)
            for (int x = xa + 5; x < xb - 5; x += 12)
                if (machine(Kind.BAG_PACKER, x, f, z, Direction.EAST)) {
                    column(x, z, b + 2, b + FH - 1, BackroomsMod.FISHER_MILL_DUCT);
                    machine(Kind.SCALE, x + 1, f, z, Direction.WEST);
                }
        BlockState crate = BackroomsMod.MACHINES.get(Kind.CRATE).defaultBlockState();
        for (int t = 0, made = 0; t < 600 && made < 30; t++) {
            int x = xa + r.nextInt(xb - xa + 1), z = za + r.nextInt(zb - za + 1);
            Kind k = r.nextFloat() < 0.6f ? Kind.SACKS : Kind.CRATE;
            if (!machine(k, x, f, z, Direction.Plane.HORIZONTAL.getRandomDirection(r))) continue;
            if (k == Kind.CRATE && r.nextBoolean()) set(x, b + 2, z, crate);
            made++;
        }
        place(f, xa, xb, za, zb, 4, Kind.DRUM, Kind.SHELF, Kind.MOTOR);
        forklifts(f, xa, xb, za, zb - 3, 3);
    }

    /** Bins: a grid of hoppers on ducts, dust collectors, motors. */
    void binHall(int f, int xa, int xb, int za, int zb) {
        int b = base(f);
        for (int x = xa + 4; x < xb - 3; x += 4)
            for (int z = za + 4; z < zb - 4; z += 5)
                if (machine(Kind.HOPPER, x, f, z, Direction.NORTH)) column(x, z, b + 2, b + FH - 1, BackroomsMod.FISHER_MILL_DUCT);
        place(f, xa, xb, za, zb, 12, Kind.DUST_COLLECTOR, Kind.MOTOR, Kind.TANK);
        forklifts(f, xa, xb, za, zb - 3, 1);
    }

    /**
     * The drive floor at the top: line shafts under the ceiling with belt wheels and motors
     * beneath, and gearboxes. A wall splits it into two
     * big rooms.
     */
    void driveFloor(int f, int xa, int xb, int za, int zb) {
        int b = base(f);
        int wz = (za + zb) / 2 - 5;
        for (int x = xa; x <= xb; x++)
            for (int dy = 1; dy < FH; dy++) {
                boolean gap = (x - xa) % 13 >= 4 && (x - xa) % 13 <= 7 && dy <= 3 || x > xb - 3;
                if (!gap && get(x, b + dy, wz).isAir()) set(x, b + dy, wz, MillFloors.wall(x, b + dy, wz));
                if (gap) for (int k = -1; k <= 1; k++) res(f, x, wz + k);
            }
        BlockState shaft = BackroomsMod.RUSTED_PIPE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int z : new int[]{za + 8, zb - 10}) {
            for (int x = xa; x <= xb; x++) if (get(x, b + 4, z).isAir() && !reserved[x][f + 2][z]) set(x, b + 4, z, shaft);
            for (int x = xa + 2; x < xb - 3; x += 5)
                if (machine(Kind.BELT_WHEEL, x, f, z, Direction.EAST)) machine(Kind.MOTOR, x, f, z + 1, Direction.NORTH);
        }
        place(f, xa, xb, za, zb, 10, Kind.GEARBOX, Kind.MOTOR, Kind.TANK, Kind.DRUM);
    }

    /** A few machines of the given kinds anywhere free in a box. */
    void place(int f, int xa, int xb, int za, int zb, int n, Kind... kinds) {
        for (int t = 0, made = 0; t < 400 && made < n; t++) {
            int x = xa + r.nextInt(Math.max(1, xb - xa + 1)), z = za + r.nextInt(Math.max(1, zb - za + 1));
            if (machine(kinds[r.nextInt(kinds.length)], x, f, z, Direction.Plane.HORIZONTAL.getRandomDirection(r))) made++;
        }
    }

    /** Electrical panels on a room's walls. */
    void panels(MillLayout.Room m, int n) {
        int f = m.floor() - 1;
        for (int t = 0, made = 0; t < 40 * n && made < n; t++) {
            int x = m.x0() + r.nextInt(m.x1() - m.x0() + 1), z = m.z0() + r.nextInt(m.z1() - m.z0() + 1);
            Direction d = awayFromWall(x, base(f), z);
            if (d != null && !reserved[x][f + 2][z] && machine(Kind.PANEL, x, f, z, d)) made++;
        }
    }

    // ------------------------------------------------------------------ dressing

    /** Whether a piece can go here with none of its own kind near; if so it's written down as being here. */
    boolean fresh(int piece, int x, int y, int z) {
        BlockPos here = at(x, y, z);
        for (int[] q : sprayedBy(piece)) if (here.distManhattan(new BlockPos(q[0], q[1], q[2])) < REPEAT_GAP) return false;
        sprayedBy(piece).add(new int[]{here.getX(), here.getY(), here.getZ()});
        return true;
    }

    /** How many pieces so far. */
    int sprayed() { return decals; }

    /**
     * Sprays about {@code n} graffiti pieces on walls facing into the box: each a decal of
     * one of the hundred pieces, of whatever size fits the stretch of wall it lands on.
     */
    void spray(int f, int x0, int x1, int z0, int z1, int n) {
        int b = base(f);
        for (int t = 0, made = 0; t < n * 14 && made < n; t++) {
            int pi = r.nextInt(MillFloors.FIRST_DOWN);                          // the words that run downwards are for columns
            int[] p = GraffitiPieces.PIECES[pi];
            int pw = p[0], ph = p[1];
            int off = r.nextInt(8);                                            // the ninth is for columns
            int ox = Integer.signum(GraffitiPieces.OFFSETS[off][0]);           // which side it hangs over, if any
            int x = x0 + r.nextInt(x1 - x0 + 1), z = z0 + r.nextInt(z1 - z0 + 1);
            Direction out = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            Direction right = out.getCounterClockWise();                       // the way across the piece, as you face it
            int dy0 = 1 + r.nextInt(Math.max(1, FH - 1 - ph));                // its bottom row
            if (dy0 + ph - 1 > FH - 2) continue;
            boolean ok = true;
            for (int c = Math.min(0, ox); c < pw + Math.max(0, ox) && ok; c++)       // its blocks, and the one it overhangs
                for (int row = 0; row < ph && ok; row++) {
                    int cx = x + right.getStepX() * c, cz = z + right.getStepZ() * c, y = b + dy0 + row;
                    boolean own = c >= 0 && c < pw;
                    if (cx < 2 || cz < 2 || cx > W - 3 || cz > D - 3 || (own && noPaint[cx][cz]) || slidesHere(f, cx, cz)) { ok = false; break; }
                    BlockPos behind = at(cx - out.getStepX(), y, cz - out.getStepZ());
                    ok = level.getBlockState(behind).isSolidRender() && (!own || get(cx, y, cz).isAir());
                }
            if (!ok || !fresh(pi, x, b + dy0, z)) continue;
            for (int c = 0; c < pw; c++)
                for (int row = 0; row < ph; row++) {
                    int tile = p[2] + (ph - 1 - row) * pw + c;                  // texture rows run from the top
                    set(x + right.getStepX() * c, b + dy0 + row, z + right.getStepZ() * c, BackroomsMod.GRAFFITI_DECAL.defaultBlockState()
                            .setValue(GraffitiDecalBlock.FACING, out).setValue(GraffitiDecalBlock.TILE, tile).setValue(GraffitiDecalBlock.OFFSET, off));
                }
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
                if (inside(f, x, z) && !reserved[x][f + 2][z] && net.lal.backrooms.camp.Camps.pile(level, at(x, base(f) + 1, z), r, Block.UPDATE_CLIENTS)) n--;
            }
        if (r.nextInt(CAMP_RARITY) != 0) return;
        for (int t = 0; t < 600; t++) {
            int f = r.nextInt(FLOORS), x = 6 + r.nextInt(W - 12), z = 6 + r.nextInt(D - 12);
            if (!inside(f, x, z) || reserved[x][f + 2][z]) continue;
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
                if (r.nextFloat() < 0.09f && inside(f, x, z) && !reserved[x][f + 2][z] && get(x, b + 1, z).isAir() && get(x, b, z).isSolidRender()) set(x, b + 1, z, grit);
    }
}
