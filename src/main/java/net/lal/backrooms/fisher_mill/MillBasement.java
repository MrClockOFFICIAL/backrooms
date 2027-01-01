package net.lal.backrooms.fisher_mill;

import static net.lal.backrooms.fisher_mill.MillBlocks.*;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fisher_mill.FisherMillGenerator.Use;
import net.lal.backrooms.fisher_mill.MachineBlock.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The basement: the plant that ran the mill. Boiler room, generator room, pumps, switches, the bottoms of the silos, tanks, stores and a low hall of columns, joined by short
 * corridors that turn and by pipe tunnels. The same painted block and concrete as upstairs, but wet; and in three places the ground has come in, and it's mud.
 */
final class MillBasement {
    /** A room: its open cells, both ends included, and how high it is. */
    record Room(String id, int x0, int x1, int z0, int z1, int high, boolean muddy) {
        boolean has(int x, int z) { return x >= x0 && x <= x1 && z >= z0 && z <= z1; }
        int area() { return (x1 - x0 + 1) * (z1 - z0 + 1); }
    }

    static final List<Room> ROOMS = List.of(
            new Room("SILOS", 80, 145, 3, 16, 5, false), new Room("BOOTS", 62, 75, 3, 14, 5, false), new Room("BOILERS", 60, 90, 20, 48, 5, false), new Room("GENERATORS", 96, 120, 22, 47, 5, false),
            new Room("PUMPS", 124, 145, 24, 42, 5, false), new Room("SWITCHES", 124, 137, 47, 56, 4, false), new Room("COAL", 44, 56, 24, 38, 4, true), new Room("WORKSHOP", 36, 54, 48, 62, 4, false),
            new Room("COLUMNS", 60, 112, 56, 88, 3, false), new Room("STORE-A", 116, 128, 72, 84, 4, false), new Room("STORE-B", 116, 128, 88, 98, 4, false), new Room("STORE-C", 132, 146, 72, 90, 4, false),
            new Room("LOCKERS", 34, 52, 70, 84, 4, false), new Room("TANKS", 36, 56, 92, 116, 5, false), new Room("PAPER", 62, 84, 96, 118, 4, false),
            new Room("DUG", 4, 24, 10, 44, 5, true), new Room("CAVED", 4, 30, 60, 84, 5, true), new Room("SUMP", 96, 124, 101, 119, 5, true));

    /** The ways between: how wide, how high, then the corners, each the lowest corner of a square that wide. */
    private static final int[][] WAYS = {
            {3, 4, 139, 61, 128, 61, 128, 66, 113, 66}, {2, 4, 128, 60, 128, 57}, {2, 4, 130, 46, 130, 43}, {2, 4, 123, 33, 119, 33}, {2, 4, 95, 34, 91, 34}, {2, 4, 106, 45, 106, 50, 98, 50, 98, 55},
            {2, 4, 110, 17, 110, 19, 104, 19, 104, 23}, {2, 4, 76, 8, 79, 8}, {2, 4, 68, 15, 68, 17, 74, 17, 74, 21}, {3, 4, 61, 30, 57, 30}, {2, 4, 50, 39, 50, 43, 45, 43, 45, 47}, {2, 4, 55, 55, 56, 55, 56, 60, 59, 60},
            {2, 3, 25, 20, 34, 20, 34, 30, 43, 30}, {3, 4, 14, 45, 14, 52, 20, 52, 20, 59}, {2, 4, 31, 74, 33, 74}, {2, 4, 42, 69, 42, 63}, {2, 4, 53, 76, 55, 76, 55, 80, 59, 80}, {2, 4, 44, 85, 44, 91},
            {4, 4, 16, 85, 16, 88, 10, 88, 10, 97}, {2, 3, 35, 104, 29, 104, 29, 94, 14, 94}, {2, 4, 57, 106, 61, 106}, {2, 4, 74, 95, 74, 89}, {2, 3, 85, 104, 90, 104, 90, 110, 95, 110}, {3, 4, 110, 100, 110, 93, 104, 93, 104, 89},
            {2, 4, 121, 100, 121, 99}, {2, 4, 122, 87, 122, 85}, {2, 4, 115, 78, 113, 78}, {2, 4, 129, 78, 131, 78}, {2, 4, 138, 71, 138, 67, 134, 67, 134, 64}, {2, 3, 61, 8, 50, 8, 50, 14, 25, 14}};

    private final FisherMillGenerator g;
    private final RandomSource r;
    private final int W = MillLayout.W, D = MillLayout.D, BH = MillLayout.BASEMENT, b = -MillLayout.BASEMENT;
    /** Per column: -1 not the basement's (the stair, the den), 0 wall, else how high it's open. */
    final int[][] head = new int[W][D];
    private final Room[][] room = new Room[W][D];
    private final boolean[][] mud = new boolean[W][D], doorway = new boolean[W][D];

    MillBasement(FisherMillGenerator g) {
        this.g = g;
        this.r = g.r;
    }

    static BlockState wall(int x, int y, int z) {
        int h = hash(Math.floorDiv(x + z, 4), x >> 4, z >> 4) % 20;
        return MillBlocks.at(DAMP, x, Math.min(4, Math.max(1, y + MillLayout.BASEMENT)), z, h < 8 ? 0 : h < 13 ? 1 : h < 16 ? 2 : 3);
    }

    /** The floor, and (its underside) a lowered ceiling. */
    static BlockState floor(int x, int z, boolean mud) {
        int h = hash(x >> 2, z >> 2, mud ? 7 : 3) % 20;
        return MillBlocks.at(mud ? MUD : DAMP_FLOOR, x, 0, z, h < 8 ? 0 : h < 12 ? 1 : h < 16 ? 2 : 3);
    }

    private static int hash(int a, int c, int e) {
        int h = a * 73428767 ^ c * 912931 ^ e * 42317861;
        h = (h ^ h >>> 15) * 0x2c1b3c6d;
        return (h ^ h >>> 13) & 0x7fffffff;
    }

    /** Before the stair and the den: outside wall, floor, and everything else solid. */
    void shell() {
        for (int x = 0; x < W; x++)
            for (int z = 0; z < D; z++) {
                boolean outer = x == 0 || z == 0 || x == W - 1 || z == D - 1;
                g.set(x, b, z, outer ? wall(x, b + 1, z) : floor(x, z, false));
                for (int dy = 1; dy < BH; dy++) g.set(x, b + dy, z, wall(x, b + dy, z));
            }
    }

    void rooms() {
        BlockState air = Blocks.AIR.defaultBlockState();
        for (Room m : ROOMS) for (int x = m.x0; x <= m.x1; x++) for (int z = m.z0; z <= m.z1; z++) { head[x][z] = m.high; room[x][z] = m; }
        for (int[] w : WAYS)
            for (int i = 2; i + 3 < w.length; i += 2)
                for (int x = Math.min(w[i], w[i + 2]); x < Math.max(w[i], w[i + 2]) + w[0]; x++)
                    for (int z = Math.min(w[i + 1], w[i + 3]); z < Math.max(w[i + 1], w[i + 3]) + w[0]; z++)
                        if (room[x][z] == null && !g.basementKeptOut(x, z)) { head[x][z] = Math.max(head[x][z], w[1]); g.res(-1, x, z); }
        for (int x = 10; x <= 13; x++) for (int z = 98; z <= 99; z++) head[x][z] = 4;                    // in front of her door
        for (int x = 2; x < W - 2; x++) for (int z = 2; z < D - 2; z++) if (g.basementKeptOut(x, z)) head[x][z] = -1;
        for (int x = 2; x < W - 2; x++)
            for (int z = 2; z < D - 2; z++) {
                if (head[x][z] <= 0) continue;
                if (room[x][z] == null) for (Direction d : Direction.Plane.HORIZONTAL) if (room[x + d.getStepX()][z + d.getStepZ()] != null) doorway[x][z] = true;
                if (doorway[x][z]) head[x][z] = 3;
                // the mud: in three rooms, and trodden a little way out of them
                int near = 99;
                for (Room m : ROOMS) if (m.muddy) near = Math.min(near, Math.max(Math.max(m.x0 - x, x - m.x1), Math.max(m.z0 - z, z - m.z1)));
                mud[x][z] = near <= 0 ? !room[x][z].id.equals("COAL") || x + z < 82 + r.nextInt(4) : near < 7 && r.nextInt(7) >= near;
            }
        for (int x = 2; x < W - 2; x++)
            for (int z = 2; z < D - 2; z++) {
                int h = head[x][z];
                if (h <= 0) continue;
                for (int dy = 1; dy < BH; dy++) if (dy <= h) g.set(x, b + dy, z, air); else if (dy == h + 1) g.set(x, b + dy, z, floor(x, z, false));
                if (mud[x][z]) g.set(x, b, z, floor(x, z, true));
            }
        for (int x = 2; x < W - 2; x++)
            for (int z = 2; z < D - 2; z++)
                if (doorway[x][z]) {
                    boolean ew = room[x - 1][z] != null || room[x + 1][z] != null;
                    g.trim(x, b, z, ew ? Direction.Axis.X : Direction.Axis.Z);
                    for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) if (head[x + i][z + k] > 0) g.res(-1, x + i, z + k);
                }
        pipes();
        for (Room m : ROOMS) { fit(m); g.rooms++; }
        dress();
    }

    // ------------------------------------------------------------------ what's in them

    private boolean air(int x, int dy, int z) { return g.get(x, b + dy, z).isAir(); }
    private void put(int x, int dy, int z, BlockState s) { if (air(x, dy, z)) g.set(x, b + dy, z, s); }
    private static BlockState along(Block p, Direction.Axis a) { return p.defaultBlockState().setValue(RotatedPillarBlock.AXIS, a); }
    private static BlockState machine(Kind k, Direction d) { return BackroomsMod.MACHINES.get(k).defaultBlockState().setValue(MachineBlock.FACING, d); }

    /** Pipes along every corridor, up in the corner under the ceiling: one, or in the tunnels two. */
    private void pipes() {
        Block[] kinds = {CREAM_PIPE, BackroomsMod.RUSTED_PIPE, BLACK_PIPE, GREEN_PIPE};
        for (int[] w : WAYS) {
            Block k = kinds[r.nextInt(kinds.length)], k2 = kinds[r.nextInt(kinds.length)];
            for (int i = 2; i + 3 < w.length; i += 2) {
                boolean ew = w[i + 1] == w[i + 3];
                int from = Math.min(w[ew ? i : i + 1], w[ew ? i + 2 : i + 3]), to = Math.max(w[ew ? i : i + 1], w[ew ? i + 2 : i + 3]) + w[0] - 1;
                for (int q = from; q <= to; q++) {
                    int x = ew ? q : w[i], z = ew ? w[i + 1] : q;
                    if (head[x][z] < w[1] || room[x][z] != null) continue;
                    put(x, w[1], z, along(k, ew ? Direction.Axis.X : Direction.Axis.Z));
                    int x2 = ew ? q : w[i] + w[0] - 1, z2 = ew ? w[i + 1] + w[0] - 1 : q;
                    if (w[1] == 3 && head[x2][z2] == 3 && room[x2][z2] == null) put(x2, 3, z2, along(k2, ew ? Direction.Axis.X : Direction.Axis.Z));
                }
            }
        }
    }

    private List<int[]> cells(Room m) {
        List<int[]> l = new ArrayList<>();
        for (int x = m.x0; x <= m.x1; x++) for (int z = m.z0; z <= m.z1; z++) l.add(new int[]{x, z});
        return l;
    }

    private void overhead(Room m, boolean ew, int at, Block k) {
        for (int q = ew ? m.x0 : m.z0; q <= (ew ? m.x1 : m.z1); q++) put(ew ? q : at, m.high, ew ? at : q, along(k, ew ? Direction.Axis.X : Direction.Axis.Z));
    }

    /** A pipe from the floor (or whatever's there) up to the ceiling. */
    private void riser(int x, int from, int z, Block k) {
        for (int dy = from; dy <= head[x][z]; dy++) put(x, dy, z, along(k, Direction.Axis.Y));
    }

    private void rows(Room m, Kind... kinds) {
        for (int z = m.z0 + 2; z < m.z1 - 1; z += 4)
            for (int x = m.x0 + 2; x <= m.x1 - 2; x++) {
                if ((x - m.x0) % 9 > 6 || r.nextFloat() < .2f) continue;
                g.machine(kinds[r.nextInt(kinds.length)], x, -1, z, Direction.SOUTH);
                g.machine(kinds[r.nextInt(kinds.length)], x, -1, z + 1, Direction.NORTH);
            }
    }

    private void scatterMachines(Room m, int n, Kind... kinds) {
        for (int t = 0, made = 0; t < n * 12 && made < n; t++)
            if (g.machine(kinds[r.nextInt(kinds.length)], m.x0 + r.nextInt(m.x1 - m.x0 + 1), -1, m.z0 + r.nextInt(m.z1 - m.z0 + 1), Direction.Plane.HORIZONTAL.getRandomDirection(r))) made++;
    }

    private void fit(Room m) {
        int cx = (m.x0 + m.x1) / 2, cz = (m.z0 + m.z1) / 2;
        switch (m.id) {
            case "SILOS" -> {                                               // each bin's concrete foot coming through the ceiling, its spout, and the belt that carried the grain away
                for (int x = 82; x <= 143; x++) { g.set(x, b + 1, 9, CONVEYOR.defaultBlockState().setValue(FACING, Direction.WEST).setValue(MachineBlock.RUNNING, false)); }
                for (int sx : MillLayout.SILO_X) {
                    for (int dy = 4; dy <= 5; dy++) { int q = dy - 3; for (int x = -q; x <= q; x++) for (int z = -q; z <= q; z++) g.set(sx + x, b + dy, 9 + z, MillBlocks.at(GREY, sx + x, dy - 1, 9 + z, 2)); }
                    for (int dy = 2; dy <= 3; dy++) g.set(sx, b + dy, 9, along(RIBBED, Direction.Axis.Y));
                    if (r.nextFloat() < .55f) for (int i = 0; i < 3; i++) { int x = sx + r.nextInt(3) - 1, z = 9 + (r.nextBoolean() ? 1 : -1) * (1 + r.nextInt(2)); put(x, 1, z, FIXTURE.defaultBlockState().setValue(MillFixture.KIND, MillFixture.GRAIN_HEAP).setValue(MillFixture.FACING, Direction.Plane.HORIZONTAL.getRandomDirection(r))); }
                }
                overhead(m, true, 15, CREAM_PIPE);
                scatterMachines(m, 5, Kind.MOTOR, Kind.GEARBOX, Kind.SACKS);
            }
            case "BOOTS" -> {                                               // the feet of the bucket elevators
                for (int x = m.x0 + 2; x <= m.x1 - 2; x += 3) for (int dy = 1; dy <= 5; dy++) g.set(x, b + dy, 6, machine(Kind.ELEVATOR, Direction.SOUTH));
                for (int x = m.x0 + 2; x <= m.x1 - 2; x += 3) if (r.nextBoolean()) put(x, 1, 7, machine(Kind.MOTOR, Direction.SOUTH));
                scatterMachines(m, 3, Kind.SACKS, Kind.GEARBOX);
            }
            case "BOILERS" -> boilers(m);
            case "GENERATORS" -> generators(m);
            case "PUMPS" -> {
                Block[] col = {GREEN_PIPE, TEAL_PIPE, CREAM_PIPE, BLACK_PIPE};
                for (int k = 0; k < 4; k++) {
                    int x = m.x0 + 3 + k * 5, z = cz;
                    g.machine(Kind.BLOWER, x, -1, z, Direction.SOUTH);
                    g.machine(Kind.MOTOR, x + 1, -1, z, Direction.WEST);
                    riser(x, 2, z, col[k]);
                    riser(x, 1, z - 3, col[k]);
                    for (int q = z - 2; q < z; q++) put(x, 1, q, along(col[k], Direction.Axis.Z));
                    g.machine(Kind.VALVE, x, -1, z + 2, Direction.SOUTH);
                    overhead(m, false, x, col[k]);
                }
                g.furnish(-1, cells(m).stream().filter(c -> c[1] > m.z1 - 3).toList(), Use.PIPES);
            }
            case "SWITCHES" -> g.furnish(-1, cells(m), Use.ELECTRICAL);
            case "WORKSHOP" -> { g.furnish(-1, cells(m), Use.TOOLS); scatterMachines(m, 4, Kind.CRATE, Kind.GEARBOX); }
            case "COLUMNS" -> {
                for (int x = m.x0 + 4; x < m.x1 - 1; x += 6)
                    for (int z = m.z0 + 4; z < m.z1 - 1; z += 6) for (int p = 0; p < 3; p++) g.set(x, b + 1 + p, z, OCTAGON.defaultBlockState().setValue(PART, p));
                scatterMachines(m, 14, Kind.CRATE, Kind.CRATE, Kind.DRUM, Kind.CHAIR);
            }
            case "STORE-A", "STORE-B", "STORE-C", "PAPER" -> {
                rows(m, m.id.equals("PAPER") ? new Kind[]{Kind.FILING_CABINET, Kind.SHELF, Kind.CRATE} : new Kind[]{Kind.SHELF, Kind.SHELF, Kind.PIPE_SHELF, Kind.CRATE});
                g.furnish(-1, cells(m).stream().filter(c -> c[0] == m.x0 || c[0] == m.x1).toList(), Use.SUPPLY);
                g.closets++;
            }
            case "LOCKERS" -> {
                for (int z = m.z0 + 3; z < m.z1 - 2; z += 5) for (int x = m.x0 + 3; x < m.x1 - 3; x++) if (x % 7 != 0) { g.machine(Kind.FILING_CABINET, x, -1, z, Direction.SOUTH); if (r.nextFloat() < .3f) g.machine(Kind.CHAIR, x, -1, z + 2, Direction.NORTH); }
            }
            case "TANKS" -> {
                for (int x = m.x0 + 3; x < m.x1 - 3; x += 7)
                    for (int z = m.z0 + 3; z < m.z1 - 3; z += 7) {
                        int high = 3 + r.nextInt(2);
                        for (int dx = 0; dx < 3; dx++) for (int dz = 0; dz < 3; dz++) for (int dy = 1; dy <= high; dy++) g.set(x + dx, b + dy, z + dz, dy == 1 ? MillBlocks.at(GREY, x + dx, 1, z + dz, 1) : SHEET.defaultBlockState());
                        riser(x + 1, high + 1, z + 1, CREAM_PIPE);
                        g.machine(Kind.VALVE, x + 3, -1, z + 1, Direction.EAST);
                    }
                overhead(m, true, m.z0 + 4, CREAM_PIPE);
            }
            case "COAL" -> {
                for (int x = m.x0; x < m.x0 + 5; x++) for (int z = m.z0; z < m.z0 + 5; z++) if (x - m.x0 + z - m.z0 < 4 + r.nextInt(2)) g.set(x, b + 1, z, heap(4 - (x - m.x0 + z - m.z0) / 2));
            }
            case "DUG", "CAVED", "SUMP" -> bank(m);
            default -> { }
        }
    }

    // ------------------------------------------------------------------ the giant rooms

    /** The generators' switchboard nearest the way in, once it's there. */
    BlockPos board;

    private BlockState heap(int n) { return MillPlant.HEAPS.defaultBlockState().setValue(MillPlant.HEAP, Math.clamp(n, 1, 4)); }

    /** Where there's still a floor at the basement's own height: a gallery three wide round the room, and the walk across it. */
    private static boolean gallery(Room m, int x, int z) { return x < m.x0 + 3 || x > m.x1 - 3 || z < m.z0 + 3 || z > m.z1 - 3; }

    /** Digs a room five deeper, but for the gallery round it, with steps down. Each flight: its top step's x and z, and the way up; two wide. */
    private void sink(Room m, int[] walk, Object[]... flights) {
        BlockState air = Blocks.AIR.defaultBlockState();
        List<MillLayout.Tread> treads = new ArrayList<>();
        for (int x = m.x0 - 1; x <= m.x1 + 1; x++)
            for (int z = m.z0 - 1; z <= m.z1 + 1; z++) {
                boolean in = m.has(x, z), ring = in && gallery(m, x, z), over = in && walk != null && x >= walk[0] && x <= walk[1];
                for (int y = -MillPlant.PIT; y < 0; y++) g.set(x, b + y, z, !in ? wall(x, b + y, z) : y == -MillPlant.PIT ? floor(x, z, false) : air);
                if (!in) continue;
                if (!ring) { head[x][z] = 0; g.set(x, b, z, over ? MillPlant.GRATING.defaultBlockState() : air); }
                if (ring || over) treads.add(new MillLayout.Tread(x, z, b, null, 'P'));
            }
        for (int x : new int[]{m.x0 + 2, m.x1 - 2}) for (int z = m.z0 + 2; z <= m.z1 - 2; z++) if (z == m.z0 + 2 || z == m.z1 - 2 || z == m.z0 + 9 || z == m.z1 - 9) post(x, z);
        for (int z : new int[]{m.z0 + 2, m.z1 - 2}) for (int x = m.x0 + 10; x < m.x1 - 5; x += 8) post(x, z);
        for (Object[] f : flights) {
            Direction up = (Direction) f[2], side = Direction.fromAxisAndDirection(up.getClockWise().getAxis(), Direction.AxisDirection.POSITIVE);
            for (int k = 0; k < MillPlant.PIT; k++) for (int w = 0; w < 2; w++)
                treads.add(new MillLayout.Tread((int) f[0] - up.getStepX() * k + side.getStepX() * w, (int) f[1] - up.getStepZ() * k + side.getStepZ() * w, b - k, up, 'P'));
        }
        g.railed(new MillLayout.Stair('P', m.x0, m.x1, m.z0, m.z1, b - MillPlant.PIT, b + m.high), treads);
        for (int x = m.x0; x <= m.x1; x++) for (int z = m.z0; z <= m.z1; z++) {
            if (!air(x, 1 - MillPlant.PIT, z)) continue;
            float t = r.nextFloat();
            if (t < .07f) g.set(x, b + 1 - MillPlant.PIT, z, FLOOR_LITTER.defaultBlockState().setValue(LITTER, t < .035f ? PUDDLE : t < .055f ? RUBBLE : FLAKES));
        }
    }

    private void post(int x, int z) { for (int k = 1; k < MillPlant.PIT; k++) g.set(x, b - MillPlant.PIT + k, z, COLUMN.defaultBlockState().setValue(PART, k == 1 ? 0 : k == MillPlant.PIT - 1 ? 2 : 1)); }

    /** Lays a fat steam pipe from one spot to another. */
    private void main(int x0, int y0, int z0, int x1, int y1, int z1) {
        Direction.Axis a = x0 != x1 ? Direction.Axis.X : y0 != y1 ? Direction.Axis.Y : Direction.Axis.Z;
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) if (air(x, y, z)) g.set(x, b + y, z, along(STEAM_MAIN, a));
    }

    /** A leaking joint, in a pipe up the wall behind it. */
    private void joint(MillPlant.Joint j) {
        for (int y = MillPlant.FEET; y < b; y++)
            g.set(j.at().getX(), y, j.at().getZ(), y == j.at().getY() ? MillPlant.STEAM_JOINT.defaultBlockState().setValue(FACING, j.out()) : along(STEAM_MAIN, Direction.Axis.Y));
    }

    /** Four giant boilers side by side in a pit, their fires to the east where the coal is, and a walk across over the stokers' heads. */
    private void boilers(Room m) {
        sink(m, new int[]{79, 81}, new Object[]{87, 25, Direction.EAST}, new Object[]{87, 42, Direction.EAST});
        for (BlockPos at : MillPlant.BOILERS) {
            MillPlant.place(g, MillPlant.BOILER, at);
            g.set(at.getX() + MillPlant.FIRE.getX(), at.getY() + MillPlant.FIRE.getY(), at.getZ() + MillPlant.FIRE.getZ(), MillPlant.FIREBOX.defaultBlockState().setValue(FACING, Direction.EAST));
            main(69, 3, at.getZ() + 2, 69, 4, at.getZ() + 2);
        }
        main(69, 5, 25, 69, 5, 43);                                       // the steam, all together, and away through the wall to the generators
        main(70, 5, 34, 90, 5, 34);
        for (int z = 29; z <= 39; z++) for (int x = 84; x <= 90; x++) {   // the coal, thrown down in two heaps, clear of the way through
            int n = 5 - Math.abs(z < 34 ? z - 30 : z - 38) * 2 - Math.max(0, 87 - x) - Math.max(0, x - 88) + r.nextInt(2);
            if (n > 0 && (z < 32 || z > 36) && air(x, 1 - MillPlant.PIT, z)) g.set(x, b + 1 - MillPlant.PIT, z, heap(n));
        }
        overhead(m, true, 21, CREAM_PIPE);
        overhead(m, true, 47, BLACK_PIPE);
        g.furnish(-1, cells(m).stream().filter(c -> c[0] == m.x0 || c[1] == m.z1).toList(), Use.PIPES);
        // the way through to the generators: low, five wide, with the pipes along it
        for (int x = m.x1 + 1; x < 96; x++) for (int z = 31; z <= 37; z++) for (int y = -MillPlant.PIT; y < 0; y++)
            g.set(x, b + y, z, z == 31 || z == 37 ? wall(x, b + y, z) : y == -MillPlant.PIT ? floor(x, z, false) : Blocks.AIR.defaultBlockState());
        for (MillPlant.Joint j : MillPlant.JOINTS.subList(0, 4)) joint(j);
        main(m.x1, -1, 32, 95, -1, 32);
        for (int x = m.x1; x < 96; x++) put(x, -1, 33, along(BLACK_PIPE, Direction.Axis.X));
    }

    /** Two giant steam generators side by side in a pit of their own, each with its switchboard, and a row of small dead ones up on the gallery. */
    private void generators(Room m) {
        sink(m, null, new Object[]{107, 25, Direction.NORTH}, new Object[]{108, 44, Direction.SOUTH});
        for (BlockPos at : MillPlant.ENGINES) {
            MillPlant.place(g, MillPlant.ENGINE, at);
            BlockPos q = at.offset(MillPlant.BOARD);
            g.set(q.getX(), q.getY(), q.getZ(), MillPlant.SWITCHBOARD.defaultBlockState().setValue(FACING, Direction.NORTH));
            if (board == null) board = q;
            main(at.getX() + 1, 2, 29, at.getX() + 1, 5, 29);
            main(at.getX() + 1, 5, 30, at.getX() + 1, 5, 33);
        }
        main(m.x0, 5, 34, 111, 5, 34);
        for (int k = 4; k < 6; k++) joint(MillPlant.JOINTS.get(k));
        for (int z = m.z0 + 3; z <= m.z1 - 3; z += 2) if (z < 31 || z > 36) g.machine(Kind.GENERATOR, m.x1, -1, z, Direction.WEST);
        g.furnish(-1, cells(m).stream().filter(c -> c[1] == m.z0 || c[1] == m.z1).toList(), Use.ELECTRICAL);
        overhead(m, true, 23, BLACK_PIPE);
        overhead(m, true, 46, BLACK_PIPE);
        g.generators++;
    }

    /** Where the ground's come in: a bank of it against the far wall, down in steps, and a few lumps of the wall. */
    private void bank(Room m) {
        for (int x = m.x0; x <= m.x1; x++)
            for (int z = m.z0; z <= m.z1; z++) {
                int d = m.id.equals("SUMP") ? m.z1 - z : x - m.x0, along = m.id.equals("SUMP") ? x : z;
                double edge = 3.2 + 1.8 * Math.sin(along * .55) + 1.1 * Math.sin(along * 1.7 + 2);
                for (int dy = 1; dy <= 2; dy++) if (d < edge - (dy - 1) * 2.4) g.set(x, b + dy, z, floor(x, z, true));
            }
        for (int i = 0; i < 9; i++) {
            int x = m.x0 + r.nextInt(m.x1 - m.x0 + 1), z = m.z0 + r.nextInt(m.z1 - m.z0 + 1);
            if (g.free(x, -1, z)) g.set(x, b + 1, z, BackroomsMod.FISHER_MILL_DEBRIS.defaultBlockState());
        }
    }

    /** Puddles, rubble, flakes, moss where it's wettest, a few dead lamps, and the odd printed picture of her. */
    private void dress() {
        for (int x = 2; x < W - 2; x++)
            for (int z = 2; z < D - 2; z++) {
                if (head[x][z] <= 0) continue;
                boolean wet = mud[x][z];
                if (air(x, 1, z) && !doorway[x][z]) {
                    float t = r.nextFloat();
                    if (wet ? t < .05f : t < .008f) g.set(x, b + 1, z, BackroomsMod.MOSS_CARPET.defaultBlockState());
                    else if (!wet && t < .075f) g.set(x, b + 1, z, FLOOR_LITTER.defaultBlockState().setValue(LITTER, t < .03f ? PUDDLE : t < .045f ? RUBBLE : t < .07f ? FLAKES : PAPERS));
                }
                for (int dy = 1; dy <= Math.min(4, head[x][z]); dy++) {
                    if (!air(x, dy, z) || r.nextFloat() > (wet ? .06f : .012f)) continue;
                    for (Direction d : Direction.Plane.HORIZONTAL)
                        if (g.get(x - d.getStepX(), b + dy, z - d.getStepZ()).isSolidRender()) {
                            g.set(x, b + dy, z, BackroomsMod.MOSS_DRAPE.defaultBlockState().setValue(WallDecalBlock.FACING, d).setValue(WallDecalBlock.VARIANT, r.nextInt(4)));
                            break;
                        }
                }
                if (wet && head[x][z] > 3 && air(x, head[x][z], z) && r.nextFloat() < .03f) g.set(x, b + head[x][z], z, BackroomsMod.HANGING_MOSS.defaultBlockState().setValue(PileBlock.VARIANT, r.nextInt(4)));
            }
        for (int t = 0, made = 0; t < 4000 && made < 4; t++) {
            int x = 3 + r.nextInt(W - 6), z = 3 + r.nextInt(D - 6);
            if (head[x][z] < 3 || doorway[x][z] || !air(x, 2, z)) continue;
            for (Direction d : Direction.Plane.HORIZONTAL)
                if (g.get(x - d.getStepX(), b + 2, z - d.getStepZ()).isSolidRender()) {
                    g.set(x, b + 2, z, BackroomsMod.MOMO_POSTER.defaultBlockState().setValue(WallDecalBlock.FACING, d).setValue(WallDecalBlock.VARIANT, r.nextInt(4)));
                    g.posters++;
                    made++;
                    break;
                }
        }
        for (Room m : ROOMS)
            for (int t = 0; t < 40; t++) {
                int x = m.x0 + r.nextInt(m.x1 - m.x0 + 1), z = m.z0 + r.nextInt(m.z1 - m.z0 + 1);
                if (m.high < 4 || !air(x, m.high, z) || !air(x, m.high - 1, z)) continue;
                g.set(x, b + m.high, z, BackroomsMod.INDUSTRIAL_LAMP.defaultBlockState().setValue(IndustrialLampBlock.LIT, false));
                break;
            }
    }

    boolean muddy(int x, int z) { return mud[x][z]; }
}
