package net.lal.backrooms.mill;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.mill.MachineBlock.Kind;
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
    public static final int W = 42, D = 66, FLOORS = 10, FH = 7, H = FLOORS * FH + 1;
    /** Floors below this one are hallways and storage rooms. */
    public static final int STORAGE_FLOORS = 4;
    private static final int RISE_ABOVE = 70;
    /** The spine corridor (x SX..SX+2), the cross corridors (z c..c+2) and the stair hall's corner. */
    private static final int SX = 18, HALL_X = W - 13, HALL_Z = D - 18;
    private static final int[] CROSS = {14, 32, 48};
    /** Where the bucket-elevator legs run up through the upper floors. */
    private static final int[][] LEGS = {{11, 29}, {25, 21}};

    /** A built mill: its corner, and where its inside crawl hole is. */
    public record Mill(BlockPos min, BlockPos max, BlockPos innerHole, int machines, int boards, int bulbs, int rooms) {}

    /** Test hook: the last mill built. */
    public static volatile Mill last;

    private final ServerLevel level;
    private final RandomSource r;
    private final int x0, y0, z0;
    private final boolean[][][] reserved = new boolean[W][FLOORS][D];
    private int machines, boards, bulbs, rooms;

    private FisherMillGenerator(ServerLevel level, RandomSource r, int x0, int y0, int z0) {
        this.level = level;
        this.r = r;
        this.x0 = x0;
        this.y0 = y0;
        this.z0 = z0;
    }

    /** Builds a mill for a generator at {@code pos} whose hole will open toward {@code facing}. Null if there's no room. */
    public static Mill generate(ServerLevel level, BlockPos pos, Direction facing, RandomSource r) {
        int y = pos.getY() + RISE_ABOVE;
        if (y + H + 2 > level.getMaxY()) y = pos.getY() - 30 - H;
        if (y + H + 2 > level.getMaxY() || y - 2 < level.getMinY()) return null;
        FisherMillGenerator g = new FisherMillGenerator(level, r, pos.getX() - W / 2, y, pos.getZ() - D / 2);
        g.build();
        BlockPos in = g.at(1, 1, D / 2);
        FisherMills.get(level).add(pos, facing, in, Direction.EAST, g.at(0, 0, 0), g.at(W - 1, H - 1, D - 1));
        last = new Mill(g.at(0, 0, 0), g.at(W - 1, H - 1, D - 1), in, g.machines, g.boards, g.bulbs, g.rooms);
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
        for (int f = 0; f + 1 < FLOORS; f++) stairs(f, f % 2 == 0 ? W - 7 : W - 10, D - 15);
        entrance();
        elevatorLegs();
        for (int f = 0; f < FLOORS; f++) {
            if (f < STORAGE_FLOORS) storageFloor(f);
            else switch (f) {
                case 4 -> rollerHall(f, 4, W - 7, 4, HALL_Z - 1);
                case 5 -> purifierHall(f);
                case 6 -> sifterHall(f);
                case 7 -> packingHall(f);
                case 8 -> binHall(f);
                default -> driveFloor(f);
            }
        }
        for (int f = 0; f < FLOORS; f++) {
            panels(f);
            graffiti(f);
            lights(f);
            debris(f);
        }
    }

    // ------------------------------------------------------------------ the building

    private void shell() {
        BlockState brick = BackroomsMod.MILL_BRICK.defaultBlockState(), concrete = BackroomsMod.MILL_CONCRETE.defaultBlockState();
        BlockState planks = BackroomsMod.MILL_PLANKS.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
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
                    else if (inner) s = dy <= 2 ? concrete : brick;              // concrete up to waist height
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
        BlockState concrete = BackroomsMod.MILL_CONCRETE.defaultBlockState();
        for (int f = 0; f < FLOORS; f++) {
            int b = base(f);
            for (int x = 2; x < W - 2; x++)
                for (int z = 2; z < D - 2; z++) {
                    if (isColumn(x, z)) for (int dy = 1; dy < FH; dy++) set(x, b + dy, z, concrete);
                    if (x >= 8 && x <= W - 6 && (x - 8) % 6 == 0) set(x, b + FH - 1, z, concrete);   // beam
                }
        }
    }

    /** A flight of worn wooden stairs from floor {@code f} up to the next, two wide, with a pipe railing round the top. */
    private void stairs(int f, int xs, int zs) {
        int b = base(f);
        BlockState step = BackroomsMod.MILL_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
        BlockState under = BackroomsMod.MILL_PLANKS.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        for (int k = 1; k <= FH; k++)
            for (int q = 0; q < 2; q++) {
                int x = xs + q, z = zs + k - 1;
                for (int dy = 1; dy < k; dy++) set(x, b + dy, z, under);
                set(x, b + k, z, step);
                for (int dy = k + 1; dy <= k + 3 && dy < FH * 2; dy++) set(x, b + dy, z, air);
            }
        // keep the stairs and their landings clear of machinery
        for (int x = xs - 2; x <= xs + 3; x++)
            for (int z = zs - 3; z <= zs + FH + 2; z++) {
                if (x < 0 || z < 0 || x >= W || z >= D) continue;
                reserved[x][f][z] = true;
                if (f + 1 < FLOORS) reserved[x][f + 1][z] = true;
            }
        // a railing of pipe round the opening on the floor above
        BlockState railX = BackroomsMod.RUSTED_PIPE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        BlockState railZ = BackroomsMod.RUSTED_PIPE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        int top = b + FH + 1;
        for (int z = zs + 2; z <= zs + FH - 2; z++) {
            set(xs - 1, top, z, railZ);
            set(xs + 2, top, z, railZ);
        }
        for (int x = xs - 1; x <= xs + 2; x++) set(x, top, zs + 2, railX);
    }

    /** The crawl hole, low in the middle of the west wall, with a little clear space in front of it. */
    private void entrance() {
        set(1, 1, D / 2, BackroomsMod.MILL_CRAWL_HOLE.defaultBlockState().setValue(CrawlHoleBlock.FACING, Direction.EAST));
        for (int x = 1; x <= 6; x++)
            for (int z = D / 2 - 3; z <= D / 2 + 3; z++) reserved[x][0][z] = true;
    }

    // ------------------------------------------------------------------ machinery

    private boolean free(int x, int f, int z) {
        if (x < 2 || z < 2 || x >= W - 2 || z >= D - 2 || reserved[x][f][z] || isColumn(x, z)) return false;
        int b = base(f);
        return get(x, b + 1, z).isAir() && get(x, b + 2, z).isAir() && !get(x, b, z).isAir();
    }

    private boolean machine(Kind kind, int x, int f, int z, Direction facing) {
        if (!free(x, f, z) && kind != Kind.PANEL) return false;
        set(x, base(f) + (kind == Kind.PANEL ? 2 : 1), z, BackroomsMod.MACHINES.get(kind).defaultBlockState().setValue(MachineBlock.FACING, facing));
        reserved[x][f][z] = true;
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

    private static final char ROOM = 'R', HALL = 'C', STAIR = 'S', WALL = 'W', DOOR = 'D';

    private enum Use { PIPES, TOOLS, STORE, ELECTRICAL, WORKSHOP, MACHINES }

    /**
     * A spine corridor down the middle with cross corridors off it, pipes along their
     * ceilings, and storage rooms either side (on floors 0 and 3 the east side is one big
     * machine room instead). Every room gets a doorway to a corridor or to a room that has
     * one.
     */
    private void storageFloor(int f) {
        int b = base(f);
        boolean bigEast = f == 0 || f == 3;
        char[][] plan = new char[W][D];
        for (int x = 2; x < W - 2; x++) for (int z = 2; z < D - 2; z++) plan[x][z] = ROOM;
        for (int x = SX; x <= SX + 2; x++) for (int z = 2; z < D - 2; z++) plan[x][z] = HALL;
        for (int c : CROSS)
            for (int z = c; z <= c + 2; z++)
                for (int x = 2; x < W - 2; x++)
                    if (x < SX || !bigEast || c == CROSS[2]) plan[x][z] = HALL;     // the last one always reaches the stairs
        for (int x = HALL_X; x < W - 2; x++) for (int z = HALL_Z; z < D - 2; z++) plan[x][z] = STAIR;

        // the blocks between the corridors, split into rooms
        int[] bands = {2, CROSS[0] - 1, CROSS[0] + 3, CROSS[1] - 1, CROSS[1] + 3, CROSS[2] - 1, CROSS[2] + 3, D - 3};
        for (int i = 0; i < bands.length; i += 2) {
            split(plan, 2, SX - 1, bands[i], bands[i + 1], 2);
            if (!bigEast || i == 6) split(plan, SX + 3, W - 3, bands[i], bands[i + 1], 2);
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
            boolean big = cells.get(i - 1).size() > 150;
            for (int k = 0; k < (big ? 3 : 1) && !spots.isEmpty(); k++) door(plan, f, spots.remove(r.nextInt(spots.size())), big);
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

        // build the walls: concrete to waist height, brick or concrete above, the odd tag
        BlockState concrete = BackroomsMod.MILL_CONCRETE.defaultBlockState(), brick = BackroomsMod.MILL_BRICK.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int x = 2; x < W - 2; x++)
            for (int z = 2; z < D - 2; z++) {
                char c = plan[x][z];
                if (c != WALL && c != DOOR) continue;
                for (int dy = 1; dy < FH; dy++) {
                    BlockState s = dy <= 2 || f % 2 == 1 ? concrete : brick;
                    if (c == DOOR && dy <= 3) s = air;
                    else if (dy <= 3 && r.nextFloat() < 0.025f)
                        s = BackroomsMod.MILL_GRAFFITI.get(s == brick ? r.nextInt(4) : 4 + r.nextInt(2)).defaultBlockState();
                    set(x, b + dy, z, s);
                }
            }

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
            set(SX + 1, b + FH - 1, z, BackroomsMod.MILL_BULB.defaultBlockState());
            bulbs++;
            made++;
        }

        // and fill the rooms
        boolean workshop = f != 1;
        for (List<int[]> room : cells) {
            rooms++;
            Use use;
            if (room.size() > 150) use = Use.MACHINES;
            else if (!workshop && room.size() >= 40) { use = Use.WORKSHOP; workshop = true; }
            else {
                float t = r.nextFloat();
                use = t < 0.3f ? Use.PIPES : t < 0.55f ? Use.TOOLS : t < 0.85f ? Use.STORE : Use.ELECTRICAL;
            }
            if (use == Use.MACHINES) {
                int xa = W, xb = 0, za = D, zb = 0;
                for (int[] c : room) { xa = Math.min(xa, c[0]); xb = Math.max(xb, c[0]); za = Math.min(za, c[1]); zb = Math.max(zb, c[1]); }
                if (f == 0) blowerHall(f, xa + 2, xb - 2, za + 2, Math.min(zb, HALL_Z) - 3);
                else rollerHall(f, xa + 2, xb - 3, za + 2, Math.min(zb, HALL_Z) - 3);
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
        reserved[x - dx][f][z - dz] = reserved[x + dx][f][z + dz] = true;
        int nx = x + dz, nz = z + dx;
        if (wide && plan[nx][nz] == WALL && plan[nx - dx][nz - dz] != WALL && plan[nx + dx][nz + dz] != WALL) {
            plan[nx][nz] = DOOR;
            reserved[nx - dx][f][nz - dz] = reserved[nx + dx][f][nz + dz] = true;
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

    private boolean clearAround(int x, int f, int z) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                if (reserved[x + dx][f][z + dz] || isColumn(x + dx, z + dz)) return false;
        return true;
    }

    /** Racks, shelves, benches and junk: along the walls mostly, a few things standing in the middle. */
    private void furnish(int f, List<int[]> room, Use use) {
        int b = base(f);
        BlockState crate = BackroomsMod.MACHINES.get(Kind.CRATE).defaultBlockState();
        for (int[] c : room) {
            int x = c[0], z = c[1];
            if (reserved[x][f][z] || isColumn(x, z)) continue;
            Direction away = awayFromWall(x, b, z);
            float t = r.nextFloat();
            if (away != null) {
                Kind k = switch (use) {
                    case PIPES -> t < 0.5f ? Kind.PIPE_RACK : t < 0.6f ? Kind.DRUM : null;
                    case TOOLS -> t < 0.3f ? Kind.TOOL_RACK : t < 0.45f ? Kind.WORKBENCH : t < 0.6f ? Kind.SHELF : null;
                    case WORKSHOP -> t < 0.35f ? Kind.WORKBENCH : t < 0.6f ? Kind.TOOL_RACK : t < 0.7f ? Kind.SHELF : null;
                    case STORE -> t < 0.45f ? Kind.SHELF : t < 0.6f ? Kind.CRATE : t < 0.7f ? Kind.SACKS : null;
                    case ELECTRICAL -> t < 0.25f ? Kind.PANEL : t < 0.35f ? Kind.MOTOR : null;
                    default -> null;
                };
                if (k != null) machine(k, x, f, z, away);
            } else if (clearAround(x, f, z)) {
                Kind k = switch (use) {
                    case PIPES -> t < 0.06f ? Kind.PIPE_RACK : t < 0.09f ? Kind.DRUM : null;
                    case TOOLS, WORKSHOP -> t < 0.06f ? Kind.WORKBENCH : t < 0.09f ? Kind.CRATE : null;
                    case STORE -> t < 0.08f ? Kind.CRATE : t < 0.13f ? Kind.SACKS : t < 0.15f ? Kind.DRUM : null;
                    case ELECTRICAL -> t < 0.05f ? Kind.MOTOR : null;
                    default -> null;
                };
                if (k != null && machine(k, x, f, z, Direction.Plane.HORIZONTAL.getRandomDirection(r))) {
                    if (k == Kind.CRATE && r.nextFloat() < 0.4f) set(x, b + 2, z, crate);
                } else if (k == null && use == Use.PIPES && t > 0.96f && free(x, f, z)) {
                    column(x, z, b + 1, b + 1 + r.nextInt(3), BackroomsMod.RUSTED_PIPE);     // pipe lengths stood on end
                    reserved[x][f][z] = true;
                }
            }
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
        BlockState duct = BackroomsMod.MILL_DUCT.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        for (int x : new int[]{xa + 1, xb - 2})
            for (int z = za; z <= zb; z++) if (get(x, b + FH - 2, z).isAir()) set(x, b + FH - 2, z, duct);
        place(f, xa, xb, za, zb, 6, Kind.MOTOR, Kind.DUST_COLLECTOR, Kind.DRUM);
    }

    /** Long rows of roller mills back to back, half with a duct running up into the ceiling. */
    private void rollerHall(int f, int xa, int xb, int za, int zb) {
        int b = base(f);
        for (int x = xa; x + 1 <= xb; x += 9)
            for (int z = za; z <= zb; z++) {
                if (z % 5 == 0) continue;                                    // cross aisles
                for (int k = 0; k < 2; k++)
                    if (machine(Kind.ROLLER_MILL, x + k, f, z, k == 0 ? Direction.WEST : Direction.EAST) && r.nextFloat() < 0.4f)
                        column(x + k, z, b + 2, b + FH - 1, BackroomsMod.MILL_DUCT);
            }
        if (f >= STORAGE_FLOORS) holes(f);
        place(f, xa, xb, za, zb, 6, Kind.GEARBOX, Kind.MOTOR, Kind.SCALE);
    }

    /** Purifiers in rows with ducts to the ceiling, dust collectors along the north wall. */
    private void purifierHall(int f) {
        int b = base(f);
        for (int x = 5; x < W - 6; x += 7)
            for (int z = 5; z < HALL_Z - 2; z++) {
                if (z % 4 == 0) continue;
                if (machine(Kind.PURIFIER, x, f, z, Direction.EAST) && z % 4 == 2) column(x, z, b + 2, b + FH - 1, BackroomsMod.MILL_DUCT);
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
            for (int z = 7; z < HALL_Z - 3; z += 6)
                if (machine(Kind.HOPPER, x, f, z, Direction.NORTH)) column(x, z, b + 2, b + FH - 1, BackroomsMod.MILL_DUCT);
        holes(f);
        place(f, 3, W - 4, 3, D - 4, 8, Kind.GEARBOX, Kind.SIFTER, Kind.BELT_WHEEL);
    }

    /** The packing floor: bagging machines under ducts, each with a scale, sacks and crates piled up. */
    private void packingHall(int f) {
        int b = base(f);
        for (int z = 5; z < HALL_Z - 3; z += 4)
            for (int x : new int[]{8, 26})
                if (machine(Kind.BAG_PACKER, x, f, z, Direction.EAST)) {
                    column(x, z, b + 2, b + FH - 1, BackroomsMod.MILL_DUCT);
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
    }

    /** Bins: a grid of hoppers on ducts, dust collectors, motors. */
    private void binHall(int f) {
        int b = base(f);
        for (int x = 5; x < W - 5; x += 4)
            for (int z = 5; z < HALL_Z - 3; z += 5)
                if (machine(Kind.HOPPER, x, f, z, Direction.NORTH)) column(x, z, b + 2, b + FH - 1, BackroomsMod.MILL_DUCT);
        holes(f);
        place(f, 3, W - 4, 3, D - 4, 12, Kind.DUST_COLLECTOR, Kind.MOTOR, Kind.TANK);
    }

    /**
     * The drive floor at the top: line shafts under the ceiling with belt wheels and motors
     * beneath, gearboxes, and the heads of the elevator legs. A brick wall splits it into two
     * big rooms.
     */
    private void driveFloor(int f) {
        int b = base(f);
        BlockState brick = BackroomsMod.MILL_BRICK.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        int wz = D / 2 - 2;
        for (int x = 2; x < W - 2; x++)
            for (int dy = 1; dy < FH; dy++) {
                boolean gap = (x >= 5 && x <= 7 || x >= 18 && x <= 20 || x >= 31 && x <= 33) && dy <= 3;
                set(x, b + dy, wz, gap ? air : brick);
                if (gap) reserved[x][f][wz - 1] = reserved[x][f][wz + 1] = true;
            }
        BlockState shaft = BackroomsMod.RUSTED_PIPE.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        for (int z : new int[]{12, 44}) {
            for (int x = 3; x < W - 3; x++) if (get(x, b + 4, z).isAir()) set(x, b + 4, z, shaft);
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
            for (int f = STORAGE_FLOORS; f < FLOORS; f++) reserved[x][f][z] = true;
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
            if (reserved[x][f][z] || !get(x, y, z).isAir() || !get(x, y - 1, z).isAir()) continue;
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
                for (int dz = -1; dz <= 1 && ok; dz++) ok = !reserved[x + dx][f][z + dz] && !isColumn(x + dx, z + dz) && get(x + dx, b + 1, z + dz).isAir()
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
        List<Block> tags = BackroomsMod.MILL_GRAFFITI;
        for (int t = 0, made = 0; t < 300 && made < 9; t++) {
            int side = r.nextInt(4), along = 3 + r.nextInt((side < 2 ? W : D) - 8), w = 2 + r.nextInt(3);
            Block tag = tags.get(r.nextInt(4));
            for (int k = 0; k < w; k++)
                for (int dy = 1; dy <= 3; dy++) {
                    int x = side == 0 ? along + k : side == 1 ? along + k : side == 2 ? 1 : W - 2;
                    int z = side == 0 ? 1 : side == 1 ? D - 2 : along + k;
                    if (x < 1 || z < 1 || x > W - 2 || z > D - 2) continue;
                    BlockState cur = get(x, b + dy, z);
                    if (cur.is(BackroomsMod.MILL_BRICK) || cur.is(BackroomsMod.MILL_CONCRETE)) set(x, b + dy, z, tag.defaultBlockState());
                }
            made++;
        }
        for (int x = 8; x <= W - 6; x += 6)
            for (int z = 9; z <= D - 8; z += 8)
                if (r.nextFloat() < 0.3f) set(x, b + 1 + r.nextInt(3), z, tags.get(4 + r.nextInt(2)).defaultBlockState());
    }

    /** A few bare bulbs hanging from the ceiling: the only real light. The rest is dark. */
    private void lights(int f) {
        int b = base(f);
        BlockState bulb = BackroomsMod.MILL_BULB.defaultBlockState();
        for (int t = 0, made = 0; t < 300 && made < 4; t++) {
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
    private void debris(int f) {
        int b = base(f);
        BlockState grit = BackroomsMod.MILL_DEBRIS.defaultBlockState();
        for (int x = 2; x < W - 2; x++)
            for (int z = 2; z < D - 2; z++)
                if (r.nextFloat() < 0.12f && get(x, b + 1, z).isAir() && get(x, b, z).isSolidRender()) set(x, b + 1, z, grit);
    }
}
