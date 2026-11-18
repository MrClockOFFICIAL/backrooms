package net.lal.backrooms.mill;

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
 * Builds the Fisher Mill: the inside of an abandoned 1940s flour mill, three floors of it,
 * sealed (every window boarded over) and very dark. Brick and stained concrete walls, rows
 * of concrete columns, beams, rusted pipes and pale ducts under the ceilings, worn
 * floorboards upstairs (with gaps where boards are missing), a stairwell up through the
 * floors, and the machinery, all rusted dead: blowers with tall silencer tanks and pipe
 * stubs on the ground floor, rows of roller mills on the first, sifters, hoppers and
 * gearboxes on the second, electrical panels on the walls. Graffiti everywhere, grit on
 * the floors, and the only light from a few bare bulbs and what leaks round the boards.
 *
 * <p>It's built well above (or, failing that, below) the generator, and joined to it by a
 * pair of crawl holes: one where the generator was, one low in the mill's ground-floor
 * wall.
 */
public final class FisherMillGenerator {
    public static final int W = 42, D = 66, FLOORS = 3, FH = 7, H = FLOORS * FH + 1;
    private static final int RISE_ABOVE = 70;

    /** A built mill: its corner, and where its inside crawl hole is. */
    public record Mill(BlockPos min, BlockPos max, BlockPos innerHole, int machines, int boards, int bulbs) {}

    /** Test hook: the last mill built. */
    public static volatile Mill last;

    private final ServerLevel level;
    private final RandomSource r;
    private final int x0, y0, z0;
    private final boolean[][][] reserved = new boolean[W][FLOORS][D];
    private int machines, boards, bulbs;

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
        if (y + H + 2 > level.getMaxY()) y = pos.getY() - RISE_ABOVE + 20 - H;
        if (y + H + 2 > level.getMaxY() || y - 2 < level.getMinY()) return null;
        FisherMillGenerator g = new FisherMillGenerator(level, r, pos.getX() - W / 2, y, pos.getZ() - D / 2);
        g.build();
        BlockPos in = g.at(1, 1, D / 2);
        FisherMills.get(level).add(pos, facing, in, Direction.EAST, g.at(0, 0, 0), g.at(W - 1, H - 1, D - 1));
        last = new Mill(g.at(0, 0, 0), g.at(W - 1, H - 1, D - 1), in, g.machines, g.boards, g.bulbs);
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
        stairs(0, W - 7, D - 15);
        stairs(1, W - 10, D - 15);
        entrance();
        office();
        groundFloor();
        firstFloor();
        secondFloor();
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

    /** A foreman's office in the corner of the ground floor: concrete partitions, one doorway. */
    private void office() {
        BlockState concrete = BackroomsMod.MILL_CONCRETE.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        for (int dy = 1; dy < FH; dy++) {
            for (int z = 2; z <= 11; z++) set(13, dy, z, concrete);
            for (int x = 2; x <= 13; x++) set(x, dy, 11, concrete);
        }
        for (int dy = 1; dy <= 3; dy++) set(13, dy, 6, air);
        for (int x = 2; x <= 14; x++) for (int z = 2; z <= 12; z++) reserved[x][0][z] = true;
        machine(Kind.PANEL, 3, 0, 10, Direction.NORTH);
        machine(Kind.SIFTER, 4, 0, 2, Direction.SOUTH);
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

    /** Ground floor: blowers on stands with tall silencer tanks and pipes up into the ceiling, rows of pipe stubs, ducts overhead. */
    private void groundFloor() {
        int made = 0;
        for (int t = 0; t < 400 && made < 7; t++) {
            int x = 16 + r.nextInt(W - 20), z = 14 + r.nextInt(D - 34);
            if (!free(x, 0, z) || !free(x + 1, 0, z)) continue;
            Direction f = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            machine(Kind.BLOWER, x, 0, z, f);
            set(x, 2, z, BackroomsMod.MACHINES.get(Kind.TANK).defaultBlockState());
            set(x, 3, z, BackroomsMod.MACHINES.get(Kind.TANK).defaultBlockState());
            column(x, z, 4, FH - 1, BackroomsMod.RUSTED_PIPE);
            if (r.nextBoolean()) machine(Kind.GEARBOX, x + 1, 0, z, f);
            machines += 2;
            made++;
        }
        // rows of pipe stubs standing up out of the floor
        for (int row = 0; row < 2; row++) {
            int z = D - 22 - row * 3;
            for (int x = 16; x < W - 12; x += 2)
                if (free(x, 0, z)) column(x, z, 1, 1 + r.nextInt(2), BackroomsMod.RUSTED_PIPE);
        }
        // ducts running the length of the ceiling
        BlockState duct = BackroomsMod.MILL_DUCT.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z);
        for (int x : new int[]{17, 29})
            for (int z = 4; z < D - 18; z++) if (get(x, FH - 2, z).isAir()) set(x, FH - 2, z, duct);
        scatter(0, 6);
    }

    /** First floor: long rows of roller mills, half of them with a duct running up into the ceiling. */
    private void firstFloor() {
        int b = base(1);
        for (int z = 12; z < D - 18; z += 2) {
            for (int[] row : new int[][]{{4, 3}, {22, 1}, {23, 3}, {35, 1}}) {
                Direction f = row[1] == 3 ? Direction.EAST : Direction.WEST;
                if (machine(Kind.ROLLER_MILL, row[0], 1, z, f) && r.nextBoolean())
                    column(row[0], z, b + 2, b + FH - 1, BackroomsMod.MILL_DUCT);
            }
        }
        holes(1);
        scatter(1, 5);
    }

    /** Second floor: sifters along the walls, hoppers feeding ducts, gearboxes. */
    private void secondFloor() {
        int b = base(2);
        for (int z = 6; z < D - 20; z += 2) {
            machine(Kind.SIFTER, 3, 2, z, Direction.EAST);
            machine(Kind.SIFTER, W - 4, 2, z, Direction.WEST);
        }
        for (int t = 0; t < 300; t++) {
            int x = 10 + r.nextInt(W - 22), z = 8 + r.nextInt(D - 30);
            if (machine(Kind.HOPPER, x, 2, z, Direction.NORTH)) column(x, z, b + 2, b + FH - 1, BackroomsMod.MILL_DUCT);
            if (t % 40 == 39) break;
        }
        holes(2);
        scatter(2, 8);
    }

    /** A few stray machines anywhere on a floor. */
    private void scatter(int f, int n) {
        Kind[] any = {Kind.GEARBOX, Kind.BLOWER, Kind.ROLLER_MILL, Kind.SIFTER, Kind.TANK};
        for (int t = 0, made = 0; t < 400 && made < n; t++) {
            int x = 3 + r.nextInt(W - 6), z = 3 + r.nextInt(D - 6);
            if (machine(any[r.nextInt(any.length)], x, f, z, Direction.Plane.HORIZONTAL.getRandomDirection(r))) made++;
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
