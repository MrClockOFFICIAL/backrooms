package net.lal.backrooms.fisher_mill;

import static net.lal.backrooms.fisher_mill.MillBlocks.*;
import static net.lal.backrooms.fisher_mill.MillLayout.D;
import static net.lal.backrooms.fisher_mill.MillLayout.FH;
import static net.lal.backrooms.fisher_mill.MillLayout.FLOORS;
import static net.lal.backrooms.fisher_mill.MillLayout.W;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.fisher_mill.FisherMillGenerator.Use;
import net.lal.backrooms.fisher_mill.MachineBlock.Kind;
import net.lal.backrooms.fisher_mill.MillLayout.Room;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What's in the mill's rooms, floor by floor (docs/fisher_mill_research/spaces.md): what was seen in
 * the real place where it was seen, and what fits where it wasn't. {@code f} is a floor counted from 0.
 */
final class MillFloors {
    private final FisherMillGenerator g;
    private final RandomSource r;
    /** Glass fibres in the air: {x, floor, z, radius} of each patch, in the old part of the tower. */
    final List<int[]> dust = new ArrayList<>();

    MillFloors(FisherMillGenerator g) {
        this.g = g;
        this.r = g.r;
    }

    // ------------------------------------------------------------------ what the walls and floors are made of

    /** Which of a picture's four looks a stretch of wall has: mostly clean, now and then cracked, streaked or peeling. */
    private static int look(int x, int y, int z, int clean) {
        int h = (x * 73856093 ^ y * 19349663 ^ z * 83492791) * 0x9E3779B1 >>> 8, k = h % 100;
        return k < clean ? 0 : 1 + h / 100 % 3;
    }

    /** The block the solid of the building has at (x, y, z), counted from floor 1's floor. */
    static BlockState wall(int x, int y, int z) {
        int f = Math.min(y / FH, FLOORS - 1), dy = y % FH;
        boolean old = x >= 80 && y > 0 && y < 4 * FH || x >= 80 && y == 0;
        if (dy == 0) return MillBlocks.at(old ? OLD_FLOOR : FLOOR, x, 0, z, look(x >> 2, f, z >> 2, 62));
        if (x >= 80 && f < 4) return MillBlocks.at(OLD, x, dy, z, look(x + z >> 2, f, x - z >> 5, 40));
        boolean stair = x >= 139 && z >= 58 && z <= 66, landing = f >= 7 && f < 14 && x >= 131 && z >= 55 && z <= 69;
        return MillBlocks.at(stair || landing ? GREY : WHITE, x, dy, z, look(x + z >> 2, f, x - z >> 5, 50));
    }

    // ------------------------------------------------------------------ small tools

    private static BlockState facing(Block b, Direction d) {
        return b.defaultBlockState().setValue(FACING, d);
    }

    private static BlockState along(Block b, Direction.Axis a) {
        return b.defaultBlockState().setValue(RotatedPillarBlock.AXIS, a);
    }

    private boolean air(int x, int y, int z) {
        return g.get(x, y, z).isAir();
    }

    private boolean put(int x, int f, int dy, int z, BlockState s) {
        if (!g.inside(f, x, z) || !air(x, f * FH + dy, z)) return false;
        g.set(x, f * FH + dy, z, s);
        return true;
    }

    /** Stands something on the floor, where there's room; nothing else goes there after. */
    private boolean stand(int x, int f, int z, BlockState s) {
        if (!g.free(x, f, z)) return false;
        g.set(x, f * FH + 1, z, s);
        g.res(f, x, z);
        return true;
    }

    private void litter(int f, int x, int z, int what) {
        if (g.free(x, f, z)) g.set(x, f * FH + 1, z, FLOOR_LITTER.defaultBlockState().setValue(LITTER, what));
    }

    private void scatter(Room m, int n, int... what) {
        for (int i = 0; i < n; i++) litter(m.floor() - 1, m.x0() + r.nextInt(m.x1() - m.x0() + 1), m.z0() + r.nextInt(m.z1() - m.z0() + 1), what[r.nextInt(what.length)]);
    }

    private boolean sign(int f, int x, int dy, int z, Direction out, int what) {
        if (!g.get(x - out.getStepX(), f * FH + dy, z - out.getStepZ()).isSolidRender()) return false;
        return put(x, f, dy, z, facing(SIGNS, out).setValue(SIGN, what));
    }

    /** A pipe under the ceiling, from wall to wall. */
    private void overhead(Room m, Direction.Axis a, int at, int dy, Block pipe) {
        BlockState s = along(pipe, a);
        if (a == Direction.Axis.X) for (int x = m.x0(); x <= m.x1(); x++) put(x, m.floor() - 1, dy, at, s);
        else for (int z = m.z0(); z <= m.z1(); z++) put(at, m.floor() - 1, dy, z, s);
    }

    /** The red sprinkler main, under the ceiling from end to end. */
    private void redMain(Room m, int z) {
        for (int x = m.x0(); x <= m.x1(); x++) put(x, m.floor() - 1, 4, z, fixture(MillFixture.RED_MAIN, Direction.EAST));
    }

    /** A pipe from floor to ceiling. */
    private void riser(int x, int f, int z, Block pipe) {
        if (!g.free(x, f, z)) return;
        for (int dy = 1; dy < FH; dy++) g.set(x, f * FH + dy, z, along(pipe, Direction.Axis.Y));
        g.res(f, x, z);
    }

    /** Yellow kerb along a wall, wherever nothing's in front of it. {@code out}: the way out from the wall. */
    private void kerb(Room m, Direction out) {
        BlockState s = facing(KERB, out);
        boolean z = out.getAxis() == Direction.Axis.Z;
        int at = switch (out) { case SOUTH -> m.z0(); case NORTH -> m.z1(); case EAST -> m.x0(); default -> m.x1(); };
        for (int i = z ? m.x0() : m.z0(); i <= (z ? m.x1() : m.z1()); i++) {
            int x = z ? i : at, zz = z ? at : i;
            if (g.get(x - out.getStepX(), (m.floor() - 1) * FH + 1, zz - out.getStepZ()).isSolidRender()) stand(x, m.floor() - 1, zz, s);
        }
    }

    private List<int[]> cells(Room m) {
        List<int[]> out = new ArrayList<>();
        for (int x = m.x0(); x <= m.x1(); x++) for (int z = m.z0(); z <= m.z1(); z++) out.add(new int[]{x, z});
        return out;
    }

    /** Keeps a way clear, so that nothing put down can cut a room in two. */
    private void aisle(int f, int x0, int x1, int z0, int z1) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) g.res(f, x, z);
    }

    /**
     * Part walls across a long room, each with a gap 4 wide (two of them in the old part, where they've started to come down),
     * so that it's a row of rooms and not one shed. The rooms' outlines stay as planned.
     */
    private void partitions(Room m, int every) {
        int f = m.floor() - 1;
        boolean alongX = m.x1() - m.x0() > m.z1() - m.z0(), old = m.zone() == MillLayout.Zone.OLD;
        int a0 = alongX ? m.x0() : m.z0(), a1 = alongX ? m.x1() : m.z1(), c0 = alongX ? m.z0() : m.x0(), c1 = alongX ? m.z1() : m.x1();
        int n = Math.max(1, Math.round((a1 - a0) / (float) every));
        for (int k = 1; k < n; k++) {
            int at = a0 + (a1 - a0) * k / n;
            for (int t = 0; t < 6 && doorNear(f, alongX, at, c0, c1); t++) at++;
            int gap = c0 + 1 + r.nextInt(Math.max(1, c1 - c0 - 5)), gap2 = old ? c0 + 1 + r.nextInt(Math.max(1, c1 - c0 - 5)) : gap;
            for (int c = c0; c <= c1; c++) {
                int x = alongX ? at : c, z = alongX ? c : at;
                boolean open = c >= gap && c < gap + 4 || c >= gap2 && c < gap2 + 4;
                int high = !open ? FH : old && (c == gap || c == gap2) ? 2 : 0;
                for (int dy = 1; dy < Math.min(FH, high); dy++) if (air(x, f * FH + dy, z)) g.set(x, f * FH + dy, z, wall(x, f * FH + dy, z));
                if (open) {
                    if (!old) g.set(x, f * FH + 4, z, wall(x, f * FH + 4, z));
                    for (int q = -2; q <= 2; q++) if (alongX) g.res(f, x + q, z); else g.res(f, x, z + q);
                    if (old && r.nextFloat() < .7f && air(x, f * FH + 1, z)) g.set(x, f * FH + 1, z, FLOOR_LITTER.defaultBlockState().setValue(LITTER, RUBBLE));
                }
            }
        }
    }

    private static boolean doorNear(int f, boolean alongX, int at, int c0, int c1) {
        for (MillLayout.Door d : MillLayout.DOORS)
            if (d.floor() == f + 1 && (alongX ? at >= d.x0() - 1 && at <= d.x1() + 1 && d.z1() >= c0 - 1 && d.z0() <= c1 + 1 : at >= d.z0() - 1 && at <= d.z1() + 1 && d.x1() >= c0 - 1 && d.x0() <= c1 + 1)) return true;
        return false;
    }

    /** Rows of racks down a store, with aisles, thin in places. */
    private void rows(Room m, float full) {
        int f = m.floor() - 1;
        boolean alongX = m.x1() - m.x0() >= m.z1() - m.z0();
        int a0 = (alongX ? m.x0() : m.z0()) + 2, a1 = (alongX ? m.x1() : m.z1()) - 2, c0 = (alongX ? m.z0() : m.x0()) + 3, c1 = (alongX ? m.z1() : m.x1()) - 2;
        Kind[] kinds = {Kind.SHELF, Kind.PIPE_SHELF, Kind.CRATE, Kind.SHELF, Kind.PIPE_RACK, Kind.DRUM};
        for (int c = c0; c <= c1; c += 5)
            for (int a = a0; a <= a1; a++) {
                if ((a - a0) % 9 > 6 || r.nextFloat() > full) continue;
                Kind k = kinds[Math.floorMod((a / 7) * 5 + c, kinds.length)];
                Direction d = alongX ? Direction.SOUTH : Direction.EAST;
                if (g.machine(k, alongX ? a : c, f, alongX ? c : a, d) && k == Kind.CRATE && r.nextBoolean())
                    put(alongX ? a : c, f, 2, alongX ? c : a, BackroomsMod.MACHINES.get(Kind.CRATE).defaultBlockState());
            }
        for (int i = 0; i < m.area() / 340 + 1; i++) wallChest(m);
        scatter(m, m.area() / 40, PAPERS, FLAKES, FLAKES);
    }

    /** A chest against one of a room's walls. */
    private boolean wallChest(Room m) {
        int f = m.floor() - 1;
        for (int t = 0; t < 40; t++) {
            int x = m.x0() + r.nextInt(m.x1() - m.x0() + 1), z = m.z0() + r.nextInt(m.z1() - m.z0() + 1);
            Direction d = g.awayFromWall(x, f * FH, z);
            if (d != null && g.chest(f, x, z, d)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ the silos, the gallery over them, the bridge, the holes

    /** Test hook: where the last mill's drop holes are, each the lowest corner of its two-by-two, in the floor's own blocks; and its breakers. */
    static volatile List<net.minecraft.core.BlockPos> lastHoles = List.of(), lastBreakers = List.of();

    /** The room behind the wall of the silo with no chest in it: seven hooks beside where the way in will be, and one chest inside. */
    private void hidden(int k) {
        int cx = MillLayout.SILO_X[MillLayout.hiddenBeside(k)], cz = MillLayout.SILO_Z, y = MillLayout.GRAIN_TOP;
        Direction in = MillLayout.SILO_X[k] > cx ? Direction.EAST : Direction.WEST;                              // from the room to the open silo
        for (int dx = -4; dx <= 4; dx++)
            for (int dz = -4; dz <= 4; dz++) {
                int d = dx * dx + dz * dz;
                if (d > 24) continue;
                for (int q = y; q <= y + MillLayout.HIDDEN_HIGH + 1; q++)
                    g.set(cx + dx, q, cz + dz, d > 10 || q == y || q > y + MillLayout.HIDDEN_HIGH ? MillBlocks.at(q == y ? FLOOR : GREY, cx + dx, q % FH, cz + dz, q == y ? 1 : look(cx + dx >> 2, q / FH, cz + dz >> 2, 40)) : Blocks.AIR.defaultBlockState());
            }
        int other = MillLayout.SILO_X[MillLayout.hiddenBeside(k == MillLayout.SILO_OPEN_A ? MillLayout.SILO_OPEN_B : MillLayout.SILO_OPEN_A)];    // the shut silo by the other one is solid
        for (int dx = -5; dx <= 5; dx++)
            for (int dz = -4; dz <= 4; dz++)
                if (dx * dx + dz * dz <= 24 || dz == 0) for (int q = y; q <= y + MillLayout.HIDDEN_HIGH + 1; q++)
                    if (MillLayout.hidden(other + dx, q, cz + dz) >= 0) g.set(other + dx, q, cz + dz, MillBlocks.at(GREY, other + dx, q % FH, cz + dz, 0));
        int s = in.getStepX();
        g.chestAt(cx - 3 * s, y + 1, cz, in);
        g.set(cx, y + 1, cz + 3, facing(BackroomsMod.MACHINES.get(Kind.WORKBENCH), Direction.NORTH));
        g.set(cx, y + 1, cz + 2, facing(BackroomsMod.MACHINES.get(Kind.CHAIR), Direction.SOUTH));
        g.set(cx - s, y + 1, cz - 3, BackroomsMod.MACHINES.get(Kind.DRUM).defaultBlockState());
        for (int[] c : new int[][]{{1, 0}, {0, -1}, {-1, 1}, {2, 1}}) g.set(cx + c[0], y + 1, cz + c[1], FLOOR_LITTER.defaultBlockState().setValue(LITTER, c[1] == 0 ? PAPERS : FLAKES));
        g.set(cx, y + MillLayout.HIDDEN_HIGH, cz, BackroomsMod.INDUSTRIAL_LAMP.defaultBlockState().setValue(IndustrialLampBlock.LIT, false));
        int hook = MillLayout.SILO_X[k] - 3 * s;
        g.set(hook, y + 2, cz + 1, facing(MillBlocks.HOOKS, in));
        MillSearch.lastBoard = g.at(hook, y + 2, cz + 1);
    }

    /** The gallery level with floor 9, the two silos you can climb down into, and the conveyor bridge up to floor 11: all shut in. */
    void gallery() {
        BlockState air = Blocks.AIR.defaultBlockState();
        Room m = MillLayout.room(0, "GALLERY");
        int y = MillLayout.GALLERY_Y;
        for (int x = m.x0() - 1; x <= m.x1() + 1; x++)
            for (int z = m.z0() - 1; z <= m.z1() + 1; z++)
                for (int dy = 0; dy <= FH; dy++) g.set(x, y + dy, z, m.has(x, z) && dy > 0 && dy < FH ? air : wall(x, y + dy, z));
        for (int k : new int[]{MillLayout.SILO_OPEN_A, MillLayout.SILO_OPEN_B}) {
            int cx = MillLayout.SILO_X[k], cz = MillLayout.SILO_Z;
            for (int dx = -5; dx <= 5; dx++)
                for (int dz = -5; dz <= 5; dz++) {
                    int d = dx * dx + dz * dz;
                    if (d > 24) continue;
                    for (int q = MillLayout.SILO_BOTTOM; q < y; q++) g.set(cx + dx, q, cz + dz, d > 10 || q == MillLayout.SILO_BOTTOM ? MillBlocks.at(GREY, cx + dx, q % FH, cz + dz, look(cx + dx >> 2, q / FH, cz + dz >> 2, 40)) : q <= MillLayout.GRAIN_TOP ? GRAIN.defaultBlockState() : air);
                }
            for (int q = MillLayout.GRAIN_TOP + 1; q <= y + 2; q++) g.set(cx, q, cz - 3, facing(LADDER, Direction.SOUTH).setValue(CAGED, q > MillLayout.GRAIN_TOP + 3 && q < y));
            g.set(cx + 1, y + 1, cz - 3, facing(KERB, Direction.WEST).setValue(HIGH, true));
            g.set(cx - 1, y + 1, cz - 3, facing(KERB, Direction.EAST).setValue(HIGH, true));
        }
        int in = MillLayout.SILO_X[r.nextBoolean() ? MillLayout.SILO_OPEN_A : MillLayout.SILO_OPEN_B];
        g.chestAt(in + 2, MillLayout.GRAIN_TOP + 1, MillLayout.SILO_Z + 1, Direction.WEST);
        hidden(in == MillLayout.SILO_X[MillLayout.SILO_OPEN_A] ? MillLayout.SILO_OPEN_B : MillLayout.SILO_OPEN_A);
        for (int x = m.x0() + 3; x <= m.x1() - 12; x++) if (x % 23 > 2) g.set(x, y + 1, 11, facing(CONVEYOR, Direction.EAST));
        for (int x = m.x0(); x <= m.x1(); x++) { g.set(x, y + 4, 12, along(DUCT, Direction.Axis.X)); if (x % 5 == 0 && air(x, y + 4, 5)) g.set(x, y + 4, 5, BackroomsMod.INDUSTRIAL_LAMP.defaultBlockState().setValue(IndustrialLampBlock.LIT, false)); }
        for (int x = m.x0() + 2; x < m.x1() - 1; x++) if ((x - m.x0()) % 8 < 5) for (int dy = 2; dy <= 3; dy++) window(x, y + dy, m.z0() - 1, Direction.SOUTH, 8);
        for (int t = 0; t < 60; t++) { int x = m.x0() + r.nextInt(64), z = m.z0() + r.nextInt(10); if (air(x, y + 1, z) && g.get(x, y, z).isSolidRender()) g.set(x, y + 1, z, FLOOR_LITTER.defaultBlockState().setValue(LITTER, t % 3 == 0 ? PAPERS : FLAKES)); }
        g.chestAt(m.x0(), y + 1, m.z0() + 1, Direction.EAST);
        // the bridge, going down half a block at a time
        for (int z = MillLayout.BRIDGE_Z1; z >= MillLayout.BRIDGE_Z0; z--) {
            int k = MillLayout.BRIDGE_Z1 - z, top = Math.max(y, 50 - k / 2);                                 // the block you stand on, or in the half of
            boolean half = k % 2 == 1 && k < 20;
            for (int x = MillLayout.BRIDGE_X0 - 1; x <= MillLayout.BRIDGE_X1 + 1; x++) {
                boolean side = x < MillLayout.BRIDGE_X0 || x > MillLayout.BRIDGE_X1, own = z < MillLayout.BRIDGE_Z1 && z > MillLayout.BRIDGE_Z0;
                for (int q = top - 1; q <= top + 5; q++) {
                    if (side && !own) continue;
                    BlockState s = side || q == top + 5 ? SHEET.defaultBlockState() : q < top ? wall(x, 0, z) : q == top ? half ? FLOOR_SLAB.defaultBlockState() : MillBlocks.at(FLOOR, x, 0, z, 1) : air;
                    if (own || q > top && q < top + 4 || q == top && half) g.set(x, q, z, s);
                }
                if (own && !side && z % 4 == 0) g.set(x, top + 4, z, along(TEAL_PIPE, Direction.Axis.X));             // its frames
            }
            if (z < MillLayout.BRIDGE_Z1 - 1 && z > MillLayout.BRIDGE_Z0 + 1 && z % 4 != 0) for (int x : new int[]{MillLayout.BRIDGE_X0 - 1, MillLayout.BRIDGE_X1 + 1}) window(x, top + 2, z, x < MillLayout.BRIDGE_X0 ? Direction.EAST : Direction.WEST, 9);
        }
        for (int x = MillLayout.BRIDGE_X0; x <= MillLayout.BRIDGE_X1; x++) {
            for (int dy = 1; dy <= 3; dy++) g.set(x, 50 + dy, MillLayout.BRIDGE_Z1 + 1, air);
            g.trim(x, 50, MillLayout.BRIDGE_Z1 + 1, Direction.Axis.Z, YELLOW_TRIM);
        }
        g.res(10, MillLayout.BRIDGE_X0, 38);
    }

    /** One or two holes in the floor of each milling hall from 9 to 14: a fall of one storey onto clear floor, never over another hole. */
    void holes() {
        List<net.minecraft.core.BlockPos> all = new ArrayList<>();
        List<int[]> below = List.of();
        for (int f = 8; f <= 13; f++) {
            Room m = MillLayout.room(f + 1, "HALL");
            List<int[]> here = new ArrayList<>();
            for (int t = 0, n = 1 + r.nextInt(2); t < 400 && here.size() < n; t++) {
                int x = m.x0() + 4 + r.nextInt(m.x1() - m.x0() - 12), z = m.z0() + 4 + r.nextInt(m.z1() - m.z0() - 9);
                boolean ok = z > 66 || z < 58;                                                        // not in the way in from the stair
                for (List<int[]> l : List.of(below, here)) for (int[] o : l) if (Math.abs(o[0] - x) < 7 && Math.abs(o[1] - z) < 7) ok = false;
                for (int dx = -1; dx <= 2 && ok; dx++) for (int dz = -1; dz <= 2 && ok; dz++) for (int q = f - 1; q <= f; q++) if (g.isColumn(q, x + dx, z + dz)) ok = false;
                if (!ok) continue;
                here.add(new int[]{x, z});
                all.add(new net.minecraft.core.BlockPos(x, f * FH, z));
                for (int dx = -2; dx <= 3; dx++) for (int dz = -2; dz <= 3; dz++) {
                    if (dx >= 0 && dx <= 1 && dz >= 0 && dz <= 1) g.set(x + dx, f * FH, z + dz, Blocks.AIR.defaultBlockState());
                    for (int q = f - 1; q <= f; q++) if (g.inside(q, x + dx, z + dz)) g.res(q, x + dx, z + dz);
                }
                g.set(x - 1, f * FH + 1, z, FLOOR_LITTER.defaultBlockState().setValue(LITTER, RUBBLE));
                g.set(x + 2, f * FH + 1, z + 1, FLOOR_LITTER.defaultBlockState().setValue(LITTER, TAPE));
                if (r.nextBoolean()) g.set(x, f * FH + 1, z - 1, facing(KERB, Direction.SOUTH).setValue(HIGH, true));      // what's left of a rail
            }
            below = here;
        }
        lastHoles = List.copyOf(all);
    }

    /** Each milling floor's breaker, on a wall somewhere. */
    private void breakers() {
        List<net.minecraft.core.BlockPos> all = new ArrayList<>();
        for (int n = MillPower.FIRST; n <= MillPower.LAST; n++) {
            Room[] in = {MillLayout.room(n, "HALL"), MillLayout.room(n, "ROOM-N"), MillLayout.room(n, "ROOM-S"), MillLayout.room(n, "HALL")};
            int f = n - 1;
            for (int t = 0; t < 4000; t++) {
                Room m = in[r.nextInt(in.length)];
                int x = m.x0() + r.nextInt(m.x1() - m.x0() + 1), z = m.z0() + r.nextInt(m.z1() - m.z0() + 1);
                Direction d = g.awayFromWall(x, f * FH, z);
                if (d == null || !air(x, f * FH + 2, z) || !air(x, f * FH + 1, z) || !air(x + d.getStepX(), f * FH + 1, z + d.getStepZ()) || !air(x + d.getStepX(), f * FH + 2, z + d.getStepZ())) continue;
                if (g.isColumn(f, x - d.getStepX(), z - d.getStepZ())) continue;
                g.set(x, f * FH + 2, z, facing(BREAKER, d));
                g.res(f, x, z);
                all.add(g.at(x, f * FH + 2, z));
                break;
            }
        }
        lastBreakers = List.copyOf(all);
    }

    // ------------------------------------------------------------------ the whole of it

    void dress() {
        doors();
        for (Room m : MillLayout.ROOMS) if (m.floor() > 0) { room(m); leftBehind(m); }
        stairs();
        breakers();
        for (int f = 0; f < FLOORS; f++) windows(f);
        for (int f = 1; f < 4; f++) asbestos(f);
        for (Room m : MillLayout.ROOMS) {
            if (m.floor() == 0) continue;
            int f = m.floor() - 1;
            boolean old = m.zone() == MillLayout.Zone.OLD;
            g.spray(f, m.x0(), m.x1(), m.z0(), m.z1(), old ? m.area() / 420 : m.area() / 36 + 3);          // little graffiti in the old part
            scatter(m, m.area() / (old ? 26 : 60), old ? new int[]{RUBBLE, PUDDLE, FLAKES, FLAKES} : new int[]{FLAKES, FLAKES, PAPERS, SHEETS});
            deadLamps(m);
            services(m);
            columnWords(m, old ? m.area() / 700 : m.area() / 130 + 1);
        }
        silencers();
        for (MillLayout.Stair s : MillLayout.STAIRS)                                      // the stairs get it worst, all but the old end of the tower's
            for (int f = Math.max(s.id() == 'C' ? 4 : 0, s.y0() / FH); f < Math.min(FLOORS, s.y1() / FH); f++) g.spray(f, s.x0(), s.x1(), s.z0(), s.z1(), 9);
        // most of the tries land where nothing fits, so an unlucky mill comes out cleaner than the rest: a few more in its newer rooms, till it has had its share
        List<Room> newer = MillLayout.ROOMS.stream().filter(m -> m.floor() > 0 && m.zone() != MillLayout.Zone.OLD && m.area() > 60).toList();
        for (int i = 0; i < 400 && g.sprayed() < 625; i++) {
            Room m = newer.get(r.nextInt(newer.size()));
            g.spray(m.floor() - 1, m.x0(), m.x1(), m.z0(), m.z1(), 1);
        }
    }

    private BlockState fixture(int kind, Direction out) {
        return facing(FIXTURE, out).setValue(MillFixture.KIND, kind);
    }

    /** Conduit, cable and old pipes under the ceiling, in runs down the length of a room, stopping where something else is in the way. */
    private void services(Room m) {
        int f = m.floor() - 1, w = m.x1() - m.x0() + 1, d = m.z1() - m.z0() + 1;
        if (m.area() < 40) return;
        boolean alongX = w >= d;
        int across = alongX ? d : w, gap = m.zone() == MillLayout.Zone.OLD ? 13 : 7;
        Direction out = alongX ? Direction.EAST : Direction.NORTH;
        for (int q = 1 + r.nextInt(Math.min(4, across)); q < across; q += gap - 2 + r.nextInt(5)) {
            int from = r.nextInt(4) == 0 ? (alongX ? w : d) / 3 : 0;                                      // some only go part of the way
            for (int k = from; k < (alongX ? w : d); k++) {
                float t = r.nextFloat();
                put(alongX ? m.x0() + k : m.x0() + q, f, 4, alongX ? m.z0() + q : m.z0() + k, fixture(t < .06f ? MillFixture.JUNCTION : t < .15f ? MillFixture.COIL : MillFixture.CONDUIT, out));
            }
        }
    }

    /** Words sprayed down the square columns. */
    private void columnWords(Room m, int n) {
        int f = m.floor() - 1;
        List<int[]> at = new ArrayList<>();
        for (int[] c : cells(m)) if (g.get(c[0], f * FH + 2, c[1]).is(COLUMN)) at.add(c);
        for (int t = 0, made = 0; t < n * 14 && made < n && !at.isEmpty(); t++) {
            int[] c = at.get(r.nextInt(at.size()));
            Direction out = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            int x = c[0] + out.getStepX(), z = c[1] + out.getStepZ(), dy = 1 + r.nextInt(2);
            if (!g.inside(f, x, z) || !air(x, f * FH + dy, z) || !air(x, f * FH + dy + 1, z)) continue;
            int pi = FIRST_DOWN + r.nextInt(GraffitiPieces.PIECES.length - FIRST_DOWN);
            if (!g.fresh(pi, x, f * FH + dy, z)) continue;
            int[] p = GraffitiPieces.PIECES[pi];
            for (int k = 0; k < 2; k++) g.set(x, f * FH + dy + k, z, facing(BackroomsMod.GRAFFITI_DECAL, out).setValue(GraffitiDecalBlock.TILE, p[2] + 1 - k).setValue(GraffitiDecalBlock.OFFSET, 8));
            made++;
        }
    }

    /** The first of the pieces that are words written downwards (tools/make_graffiti.py puts them last). */
    static final int FIRST_DOWN = 100;

    /** The red silencers standing on the blowers, up to the ceiling. */
    private void silencers() {
        Block blower = BackroomsMod.MACHINES.get(Kind.BLOWER);
        for (Room m : MillLayout.ROOMS) {
            if (m.floor() == 0) continue;
            int f = m.floor() - 1, y = f * FH + 1;
            for (int[] c : cells(m)) {
                BlockState s = g.get(c[0], y, c[1]);
                if (!s.is(blower) || !air(c[0], y + 1, c[1]) || !air(c[0], y + 2, c[1]) || !air(c[0], y + 3, c[1]) && !g.get(c[0], y + 3, c[1]).is(FIXTURE)) continue;
                for (int k = 0; k < 3; k++) g.set(c[0], y + 1 + k, c[1], fixture(MillFixture.SILENCER + k, s.getValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING)));
            }
        }
    }

    /** Stands up to n of a thing about a room. */
    private void leave(Room m, int kind, int n) {
        for (int t = 0, made = 0; t < n * 12 && made < n; t++)
            if (stand(m.x0() + r.nextInt(m.x1() - m.x0() + 1), m.floor() - 1, m.z0() + r.nextInt(m.z1() - m.z0() + 1), fixture(kind, Direction.Plane.HORIZONTAL.getRandomDirection(r)))) made++;
    }

    /** A fire door hanging by one roller, against a wall with three blocks clear. */
    private void fireDoor(Room m) {
        int f = m.floor() - 1;
        for (int t = 0; t < 300; t++) {
            int x = m.x0() + r.nextInt(m.x1() - m.x0() + 1), z = m.z0() + r.nextInt(m.z1() - m.z0() + 1);
            Direction out = Direction.Plane.HORIZONTAL.getRandomDirection(r), side = out.getClockWise();
            boolean ok = true;
            for (int k = -1; k <= 1 && ok; k++) {
                int cx = x + side.getStepX() * k, cz = z + side.getStepZ() * k;
                ok = g.free(cx, f, cz);
                for (int dy = 1; dy <= 3 && ok; dy++) ok = air(cx, f * FH + dy, cz) && g.get(cx - out.getStepX(), f * FH + dy, cz - out.getStepZ()).isSolidRender();
            }
            if (!ok) continue;
            for (int k = -1; k <= 1; k++) g.res(f, x + side.getStepX() * k, z + side.getStepZ() * k);
            g.set(x, f * FH + 1, z, fixture(MillFixture.FIRE_DOOR, out));
            return;
        }
    }

    /** What the photographs show lying about, room by room; done last in each room. */
    private void leftBehind(Room m) {
        switch (m.floor() + ":" + m.id()) {
            case "1:FORK" -> { leave(m, MillFixture.STEPS, 1); leave(m, MillFixture.PAILS, 1); }
            case "1:HALL-COL", "1:LOBBY" -> { leave(m, MillFixture.RIBBON, 2); leave(m, MillFixture.SEAT, 1); }
            case "1:OFFICE" -> leave(m, MillFixture.HEAP, 7);
            case "2:ROOM-W", "3:ROOM-W", "4:ROOM-W" -> leave(m, MillFixture.HEAP, 9);
            case "2:ROOM-MID" -> { leave(m, MillFixture.ELBOW, 2); leave(m, MillFixture.PAILS, 1); }
            case "5:ROOM-NE", "15:DUCT" -> leave(m, MillFixture.ELBOW, 2);
            case "6:HALL-BIN" -> { leave(m, MillFixture.PAILS, 3); leave(m, MillFixture.RIBBON, 1); }
            case "7:HALL-E" -> { leave(m, MillFixture.SEAT, 2); leave(m, MillFixture.PAILS, 1); }
            case "7:STORE", "3:ROOM-MID" -> { leave(m, MillFixture.ELBOW, 1); leave(m, MillFixture.STEPS, 1); }
            case "6:LOBBY", "15:LOBBY", "4:ROOM-MID" -> fireDoor(m);
            default -> { if (m.zone() == MillLayout.Zone.TOWER && m.floor() >= 8 && m.id().equals("HALL")) { leave(m, MillFixture.PAILS, 1); leave(m, MillFixture.ELBOW, 1); } }
        }
    }

    /** Yellow frames on the tower stair's doorways, steel ones elsewhere; and doors on rails, some of them. */
    private void doors() {
        for (MillLayout.Door d : MillLayout.DOORS) {
            int f = d.floor() - 1, b = f * FH;
            if (d.kind().equals("bridge door")) continue;
            boolean yellow = d.kind().startsWith("yellow"), x = d.x0() == d.x1();
            if (!d.kind().equals("opening") && !d.kind().equals("torn roller shutter") || d.floor() > 7)
                for (int i = d.x0(); i <= d.x1(); i++) for (int k = d.z0(); k <= d.z1(); k++) g.trim(i, b, k, x ? Direction.Axis.X : Direction.Axis.Z, yellow ? YELLOW_TRIM : BackroomsMod.DOOR_TRIM);
            boolean big = d.kind().contains("sliding"), taped = d.kind().equals("taped door");
            boolean control = d.floor() == MillAreas.CONTROL && d.z0() > 70;                       // (no door on the control room: Momo has to be able to come)
            if (big || taped || d.kind().equals("door") && r.nextFloat() < .4f && !control) hang(f, d, taped);
            if (d.kind().equals("torn roller shutter"))                      // half up, and torn
                for (int i = d.x0(); i <= d.x1(); i++) { g.set(i, b + 3, d.z0(), facing(SHUTTER, Direction.NORTH).setValue(PART, 1)); if (air(i, b + 4, d.z0() + 1)) g.set(i, b + 4, d.z0() + 1, facing(SHUTTER, Direction.NORTH).setValue(PART, 2)); }
        }
    }

    /** A sliding door over a doorway two wide, on the side of it that has wall to slide along. */
    private void hang(int f, MillLayout.Door d, boolean taped) {
        boolean x = d.x0() == d.x1();
        int b = f * FH;
        for (Direction out : x ? new Direction[]{Direction.EAST, Direction.WEST} : new Direction[]{Direction.SOUTH, Direction.NORTH}) {
            Direction cw = out.getClockWise(), on = cw.getOpposite();
            boolean plus = cw.getStepX() + cw.getStepZ() > 0;
            int cx = (x ? d.x0() : plus ? d.x0() + 1 : d.x0()) + out.getStepX(), cz = (x ? plus ? d.z0() + 1 : d.z0() : d.z0()) + out.getStepZ();     // the first panel's cell
            int[][] c = new int[4][];
            boolean ok = true;
            for (int i = 0; i < 4; i++) {
                c[i] = new int[]{cx + on.getStepX() * i, cz + on.getStepZ() * i};
                for (int dy = 1; dy <= 4; dy++) ok &= g.inside(f, c[i][0], c[i][1]) && air(c[i][0], b + dy, c[i][1]);
                ok &= !g.slidesHere(f, c[i][0], c[i][1]);
                if (i > 1) ok &= g.get(c[i][0] - out.getStepX(), b + 1, c[i][1] - out.getStepZ()).isSolidRender();
            }
            if (!ok) continue;
            if (d.x1() - d.x0() == 2) for (int dy = 1; dy <= 3; dy++) g.set(plus ? d.x1() : d.x0() + 2, b + dy, d.z0(), wall(d.x1(), b + dy, d.z0()));      // (a gap three wide: made two)
            if (d.kind().contains("sliding")) g.hangDoor(b, c[2], c[3], c[0], c[1], out, false, false, g.sheet());       // the big ones on the ways through stand open: Momo can't slide a door
            else g.hangDoor(b, c[0], c[1], c[2], c[3], out, false, taped, g.sheet());
            for (int[] q : c) g.res(f, q[0], q[1]);
            if (taped) {
                for (int i = 0; i < 2; i++) {
                    int px = c[i][0] + out.getStepX(), pz = c[i][1] + out.getStepZ();
                    if (air(px, b + 1, pz)) g.set(px, b + 1, pz, BackroomsMod.FALLEN_TAPE.defaultBlockState());
                }
                sign(f, c[0][0] + cw.getStepX(), 2, c[0][1] + cw.getStepZ(), out, DUST);
            }
            return;
        }
    }

    private void room(Room m) {
        int f = m.floor() - 1, x0 = m.x0(), x1 = m.x1(), z0 = m.z0(), z1 = m.z1(), cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
        switch (m.floor() + ":" + m.id()) {
            // ---- floor 1, the low wing
            case "1:FORK" -> {
                g.forklifts(f, x0 + 1, x1 - 1, z0 + 1, z0 + 4, 1);
                kerb(m, Direction.NORTH);
                stand(x1 - 1, f, z0, facing(BackroomsMod.MACHINES.get(Kind.WORKBENCH), Direction.SOUTH));
                g.furnish(f, List.of(new int[]{x0, z0}, new int[]{x0, z0 + 1}, new int[]{x0 + 5, z0}, new int[]{x1, z1 - 2}, new int[]{x1, z1 - 3}), Use.TOOLS);
                scatter(m, 8, PAPERS, FLAKES, SHEETS);
            }
            case "1:HALL-W" -> {
                redMain(m, z0 + 1);
                overhead(m, Direction.Axis.X, z1 - 1, 4, BackroomsMod.RUSTED_PIPE);
                g.place(f, x0, x1, z0, z1, 3, Kind.CRATE, Kind.DRUM);
                scatter(m, 10, FLAKES, PAPERS);
                sign(f, x1, 3, 65, Direction.WEST, EXIT);
            }
            case "1:SLIDE" -> {
                redMain(m, z0);
                overhead(m, Direction.Axis.X, z0 + 1, 4, CREAM_PIPE);
                scatter(m, 16, PAPERS, SHEETS, FLAKES);
                sign(f, 52, 2, z0, Direction.SOUTH, EXIT_ARROW);
            }
            case "1:DRIVE" -> {
                kerb(m, Direction.EAST);
                kerb(m, Direction.WEST);
                for (int z = z0; z <= z1; z++) g.set(cx, 0, z, MillBlocks.at(FLOOR, cx, 0, z, 3));                 // the patched trench
                sign(f, x0, 3, z1 - 1, Direction.EAST, DRIVE);
                sign(f, x1, 3, z0 + 1, Direction.WEST, DRIVE);
                overhead(m, Direction.Axis.Z, x0, 4, BackroomsMod.RUSTED_PIPE);
            }
            case "1:OFFICE", "2:ROOM-W", "4:ROOM-W" -> {
                if (m.area() > 200) partitions(m, 12);
                g.furnish(f, cells(m), Use.OFFICE);
                scatter(m, m.area() / 5, SHEETS, SHEETS, PAPERS);
                if (m.area() > 200) for (int i = 0; i < 5; i++) wallChest(m);
            }
            case "1:LOBBY" -> {
                kerb(m, Direction.SOUTH);
                kerb(m, Direction.WEST);
                for (int x = 64; x < 71; x++) litter(f, x, z0 + 2 + r.nextInt(2), TAPE);
                sign(f, 64, 2, z0, Direction.SOUTH, CAUTION);
                sign(f, 70, 2, z0, Direction.SOUTH, CAUTION);
                chair(f, x1 - 1, z0 + 4, Direction.WEST);
            }
            case "1:HALL-COL" -> {
                overhead(m, Direction.Axis.X, z0 + 6, 4, BackroomsMod.RUSTED_PIPE);
                overhead(m, Direction.Axis.X, z1 - 6, 4, BackroomsMod.RUSTED_PIPE);
                kerb(m, Direction.WEST);
                for (int i = 0; i < 5; i++) frame(f, x0 + 3 + r.nextInt(38), z0 + 2 + r.nextInt(14));
                g.place(f, x0, x1, z0, z1, 7, Kind.CRATE, Kind.CRATE, Kind.PIPE_RACK);
                scatter(m, 40, FLAKES, THICK_FLAKES);
                g.spray(f, x0, x1, z0, z1, 14);                                                                 // big murals
                chair(f, x1 - 2, cz, Direction.WEST);
            }
            case "1:STORE-S", "1:STORE-NW", "1:STORE-MID", "1:STORE-SW", "1:STORE-SE", "4:ROOM-MID", "2:ROOM-E", "3:ROOM-E", "4:ROOM-E", "4:ROOM-SE", "5:STORE", "6:STORE", "7:STORE" -> {
                if (m.floor() == 1 && m.id().equals("STORE-SW")) MillYards.dock(g, r, m);
                else if (m.floor() == 1 && m.id().equals("STORE-NW")) MillYards.scale(g, r);                    // (an open bay: no walls across the plate)
                else if (m.area() > 500) partitions(m, 16);
                rows(m, m.floor() == 1 && m.id().equals("STORE-S") ? .95f : .7f);
            }
            // ---- 2 to 4, the wing's upper floors
            case "2:HALL-N", "3:HALL-N", "4:HALL-N", "2:HALL-S", "3:HALL-S", "4:HALL-S" -> {
                overhead(m, Direction.Axis.X, z0 + 1, 4, CREAM_PIPE);
                g.place(f, x0, x1, z0, z1, m.floor() == 3 ? 9 : 5, Kind.MOTOR, Kind.GEARBOX, Kind.CRATE, Kind.DRUM, Kind.TANK);
                scatter(m, 26, FLAKES, FLAKES, PAPERS, THICK_FLAKES);
                if (m.id().equals("HALL-S") && m.floor() == 4) {                                                // the ledge hall: pipes laid on the floor
                    for (int x = x0 + 2; x < x1 - 3; x++) if (x % 11 < 8) for (int k = 0; k < 2; k++) if (g.free(x, f, z1 - 5 - k)) { g.set(x, f * FH + 1, z1 - 5 - k, along(k == 0 ? CREAM_PIPE : BackroomsMod.RUSTED_PIPE, Direction.Axis.X)); g.res(f, x, z1 - 5 - k); }
                    scatter(m, 20, RUBBLE);
                }
            }
            case "2:ROOM-MID" -> { g.blowerHall(f, x0 + 2, x1 - 2, z0 + 2, z1 - 2); sign(f, x0, 2, 63, Direction.EAST, HOPPER); }
            case "3:ROOM-MID" -> { g.furnish(f, cells(m), Use.WORKSHOP); g.place(f, x0, x1, z0, z1, 6, Kind.MOTOR, Kind.GEARBOX); for (int i = 0; i < 3; i++) wallChest(m); }
            case "3:ROOM-W" -> { partitions(m, 13); g.furnish(f, cells(m), Use.CONTROL); g.panels(m, 10); for (int i = 0; i < 5; i++) wallChest(m); scatter(m, 40, PAPERS, SHEETS); }
            case "2:LINK", "3:LINK", "4:LINK" -> { kerb(m, Direction.WEST); overhead(m, Direction.Axis.Z, x0 + 1, 4, CREAM_PIPE); overhead(m, Direction.Axis.Z, x0 + 2, 4, BackroomsMod.RUSTED_PIPE); scatter(m, 8, FLAKES, PAPERS); }
            // ---- 1 to 4, the old end of the tower
            case "1:T-PASS" -> { kerb(m, Direction.NORTH); lagged(m, z0); overhead(m, Direction.Axis.X, z0 + 1, 4, BackroomsMod.RUSTED_PIPE); scatter(m, 14, RUBBLE, PUDDLE); }
            case "1:T-LOBBY" -> { riser(x0, f, z0, BLACK_PIPE); riser(x0 + 1, f, z0, BLACK_PIPE); scatter(m, 8, RUBBLE, PUDDLE, FLAKES); sign(f, x0, 2, z0 + 8, Direction.EAST, EXIT); }
            case "2:T-LAND", "3:T-LAND", "4:T-LAND" -> { riser(x0, f, z1, BLACK_PIPE); riser(x0 + 1, f, z1, BLACK_PIPE); scatter(m, 8, RUBBLE, PUDDLE, FLAKES); sign(f, x0, 2, 60, Direction.EAST, DUST); }
            case "1:T-OLD", "2:T-OLD", "3:T-OLD", "4:T-OLD" -> old(m);
            // ---- 5 to 7
            case "5:HALL-MACH" -> {
                aisle(f, x0, x1, 60, 61);
                aisle(f, x0, x1, 46, 47);
                aisle(f, 100, 101, 47, z1);
                for (int k = 0; k < 9; k++) {                                                                    // clusters of coloured pipes, floor to ceiling
                    int px = x0 + 3 + r.nextInt(x1 - x0 - 6), pz = z0 + 2 + r.nextInt(z1 - z0 - 4);
                    Block[] p = {CREAM_PIPE, GREEN_PIPE, TEAL_PIPE, CREAM_PIPE};
                    for (int i = 0; i < 4; i++) riser(px + i % 2 * 2, f, pz + i / 2, p[(i + k) % 4]);
                }
                for (int z = 50; z < 58; z += 2) for (int x = 104; x < 114; x++) if (g.free(x, f, z)) { g.set(x, f * FH + 1, z, along(RIBBED, Direction.Axis.X)); g.res(f, x, z); }
                bins(m, 3, 4);
                spouts(m, 5, CREAM_SPOUT);
                scatter(m, 24, FLAKES, THICK_FLAKES);
            }
            case "5:ROOM-WIN" -> {
                stand(x0 + 4, f, z0 + 5, facing(BackroomsMod.MACHINES.get(Kind.WORKBENCH), Direction.NORTH));
                chair(f, x0 + 4, z0 + 6, Direction.NORTH);
                scatter(m, 14, PAPERS, FLAKES);
            }
            case "5:LOBBY-VAT" -> {
                for (int x = 121; x <= 124; x++) for (int z = 65; z <= 68; z++) if (!((x == 121 || x == 124) && (z == 65 || z == 68))) for (int dy = 1; dy <= 2; dy++) if (dy == 2 || stand(x, f, z, VAT.defaultBlockState())) put(x, f, 2, z, VAT.defaultBlockState());
                sign(f, x1, 2, 60, Direction.WEST, KEEP_CLOSED);
                sign(f, x1, 1, 65, Direction.WEST, RIBBON);
                sign(f, x1, 2, 65, Direction.WEST, RIBBON);
                riser(x0, f, z1, CREAM_PIPE);
                riser(x0, f, z1 - 1, TEAL_PIPE);
                for (int z = z0; z < 58; z++) for (int dy = 1; dy < FH; dy++) if (g.get(x1 + 1, f * FH + dy, z).isSolidRender()) g.set(x1 + 1, f * FH + dy, z, (dy == 2 && z % 5 == 2 ? BackroomsMod.FISHER_MILL_CORRUGATED.get(1 + z / 5 % 2) : BackroomsMod.FISHER_MILL_CORRUGATED.getFirst()).defaultBlockState());
                scatter(m, 12, PAPERS, FLAKES);
            }
            case "5:ROOM-NE" -> ducts(m);
            case "6:HALL-BIN" -> {
                aisle(f, x0, x1, 42, 43);
                aisle(f, 90, 91, 43, z1);
                bins(m, 6, 4);
                for (int i = 0; i < 6; i++) riser(x0 + 2 + r.nextInt(x1 - x0 - 4), f, z0 + 2 + r.nextInt(z1 - z0 - 4), i < 3 ? TEAL_PIPE : CREAM_PIPE);
                spouts(m, 5, CREAM_SPOUT);
                scatter(m, 130, THICK_FLAKES, FLAKES, THICK_FLAKES);
            }
            case "6:HOPPER" -> {
                for (int x = x0 + 5; x < x1 - 2; x += 4) {
                    if (!g.machine(Kind.HOPPER, x, f, z0 + 2, Direction.SOUTH)) continue;
                    g.column(x, z0 + 2, f * FH + 2, f * FH + 4, CREAM_PIPE);
                    sign(f, x, 2, z0, Direction.SOUTH, HOPPER);
                }
                for (int i = 0; i < 4; i++) { int x = x0 + 5 + i * 4; put(x + 1, f, 4, z0 + 3, facing(CREAM_SPOUT, Direction.NORTH)); put(x + 1, f, 3, z0 + 2, facing(CREAM_SPOUT, Direction.NORTH)); }
                g.machine(Kind.MOTOR, x1 - 2, f, z0 + 1, Direction.SOUTH);
                g.machine(Kind.GEARBOX, x1 - 3, f, z0 + 1, Direction.SOUTH);
                overhead(m, Direction.Axis.X, z0, 4, DUCT);
                scatter(m, 14, FLAKES, PAPERS);
            }
            case "6:LOBBY" -> { g.place(f, x0, x1, z0, z1, 3, Kind.TANK, Kind.DRUM); riser(x0, f, z1, TEAL_PIPE); chair(f, x0 + 2, z0 + 3, Direction.EAST); scatter(m, 14, FLAKES, THICK_FLAKES); }
            case "7:HALL-COL" -> {
                for (int z : new int[]{z0 + 8, z1 - 9}) for (int x = x0 + 4; x < x1 - 3; x++) if ((x - x0) % 13 < 10) stand(x, f, z, facing(KERB, Direction.NORTH).setValue(HIGH, true));        // the yellow beam, waist high
                g.place(f, x0, x1, z0, z1, 9, Kind.MOTOR, Kind.GEARBOX, Kind.PURIFIER);
                spouts(m, 9, SPOUT);
                scatter(m, 20, FLAKES);
            }
            case "7:HALL-E" -> {
                wet(m);
                overhead(m, Direction.Axis.X, z0, 4, TEAL_PIPE);
                overhead(m, Direction.Axis.X, z0 + 1, 4, TEAL_PIPE);
                for (int i = 0; i < 4; i++) chair(f, x0 + 6 + r.nextInt(20), z0 + 4 + r.nextInt(9), Direction.Plane.HORIZONTAL.getRandomDirection(r));
            }
            case "7:SPOUT" -> { for (int x = x0 + 4; x < x1 - 3; x += 3) { if (r.nextFloat() < .8f) { put(x, f, 4, z0 + 2, facing(SPOUT, Direction.SOUTH)); put(x, f, 3, z0 + 3, facing(SPOUT, Direction.SOUTH)); if (put(x, f, 2, z0 + 4, facing(SPOUT, Direction.SOUTH))) g.res(f, x, z0 + 4); } } g.place(f, x0, x1, z0, z0 + 3, 4, Kind.GEARBOX, Kind.MOTOR); }
            // ---- 8 to 14, the milling floors
            case "8:HALL" -> { name(m, Direction.EAST); name(m, Direction.NORTH); hall(m); MillRooms.packing(g, r, x0, x1, z0, z1); g.packingHall(f, x0, x1, z0, z1); for (int i = 0; i < 8; i++) wallChest(m); }
            case "9:HALL", "10:HALL" -> { hall(m); g.rollerHall(f, x0 + 4, x1 - 5, z0 + 3, z1 - 3); for (int i = 0; i < 5; i++) wallChest(m); }
            case "11:HALL" -> { hall(m); g.purifierHall(f, x0, x1, z0, z1); for (int i = 0; i < 5; i++) wallChest(m); }
            case "12:HALL" -> { hall(m); g.sifterHall(f, x0, x1, z0, z1); for (int i = 0; i < 5; i++) wallChest(m); }
            case "13:HALL" -> { hall(m); g.binHall(f, x0, x1, z0, z1); for (int i = 0; i < 5; i++) wallChest(m); }
            case "14:HALL" -> { hall(m); g.driveFloor(f, x0, x1, z0, z1); for (int i = 0; i < 5; i++) wallChest(m); }
            case "15:LOBBY" -> {
                wet(m);
                for (int z = 65; z <= z1; z++) for (int dy = 1; dy < FH; dy++) if (g.free(x0 + 2, f, z) || dy > 1) put(x0 + 2, f, dy, z, facing(MESH, Direction.EAST));
                for (int z = z0; z < 60; z++) for (int dy = 1; dy < FH; dy++) if (g.get(x1 + 1, f * FH + dy, z).isSolidRender()) g.set(x1 + 1, f * FH + dy, z, SHEET.defaultBlockState());
                litter(f, x1 - 3, 61, SCRIBBLE);
                litter(f, x1 - 4, 62, SCRIBBLE);
                scatter(m, 6, PUDDLE);
            }
            case "15:DUCT" -> { ducts(m); g.place(f, x0, x1, z0, z1, 5, Kind.DUST_COLLECTOR, Kind.MOTOR); wallChest(m); wallChest(m); }
            default -> {
                if (m.id().equals("LAND")) landing(m);
                else if (m.id().startsWith("ROOM-") && m.floor() >= 8) {
                    if (m.floor() == MillAreas.CONTROL && m.id().equals("ROOM-S")) MillAreas.control(g);
                    if (m.floor() == MillRooms.KITCHEN && m.id().equals("ROOM-S")) MillRooms.kitchen(g, r);
                    if (m.floor() == MillRooms.DUST && m.id().equals("ROOM-S")) for (int z : new int[]{76, 81}) onWall(130, f * FH + 2, z, Direction.WEST, NO_FLAME);
                    if (m.floor() == 11 && m.id().equals("ROOM-N")) { aisle(f, 134, 138, z0, 48); g.place(f, x0, x1, z0 + 6, z1, 3, Kind.MOTOR, Kind.ELEVATOR); }
                    else { Use[] u = {Use.STORE, Use.CONTROL, Use.UTILITY, Use.TOOLS, Use.ELECTRICAL, Use.SUPPLY, Use.PIPES}; g.furnish(f, cells(m), u[(f + (m.id().equals("ROOM-S") ? 3 : 0)) % u.length]); }
                    wallChest(m);
                    if (r.nextBoolean()) wallChest(m);
                    scatter(m, 10, PAPERS, FLAKES);
                }
            }
        }
    }

    /** The clear ways through a milling hall: straight in from the stair, and along its east side past the side rooms' doors. */
    private void hall(Room m) {
        int f = m.floor() - 1;
        aisle(f, m.x0(), m.x1(), 62, 63);
        aisle(f, m.x1() - 1, m.x1(), 45, 80);
        g.panels(m, 5);
        scatter(m, 40, FLAKES, FLAKES, THICK_FLAKES);
    }

    /** A chair by itself. */
    private void chair(int f, int x, int z, Direction d) {
        stand(x, f, z, facing(BackroomsMod.MACHINES.get(Kind.CHAIR), d));
    }

    /** A frame of old timber, leaning on nothing. */
    private void frame(int f, int x, int z) {
        boolean clear = true;
        for (int i = 0; i < 4; i++) clear &= g.free(x + i, f, z);
        if (!clear) return;
        for (int i = 0; i < 4; i++) {
            for (int dy = 1; dy <= (i % 3 == 0 ? 3 : 1); dy++) g.set(x + i, f * FH + dy, z, dy == 1 && i % 3 != 0 ? Blocks.AIR.defaultBlockState() : along(BackroomsMod.RUSTED_PIPE, Direction.Axis.Y));
            put(x + i, f, 4, z, along(BackroomsMod.RUSTED_PIPE, Direction.Axis.X));
            if (i % 3 == 0) g.res(f, x + i, z);
        }
    }

    /** Slatted timber bins, floor to ceiling. */
    private void bins(Room m, int n, int size) {
        int f = m.floor() - 1;
        for (int t = 0, made = 0; t < 200 && made < n; t++) {
            int x = m.x0() + 1 + r.nextInt(m.x1() - m.x0() - size - 1), z = m.z0() + 1 + r.nextInt(m.z1() - m.z0() - size - 1);
            boolean ok = true;
            for (int i = -1; i <= size && ok; i++) for (int k = -1; k <= size && ok; k++) ok = g.free(x + i, f, z + k);
            if (!ok) continue;
            for (int i = 0; i < size; i++) for (int k = 0; k < size; k++) { for (int dy = 1; dy < FH; dy++) g.set(x + i, f * FH + dy, z + k, TIMBER.defaultBlockState()); g.res(f, x + i, z + k); }
            made++;
        }
    }

    /** Spouts strapped to the columns, coming down from the ceiling at a slant. */
    private void spouts(Room m, int n, Block kind) {
        int f = m.floor() - 1;
        List<int[]> at = new ArrayList<>();
        for (int[] c : cells(m)) if (g.isColumn(f, c[0], c[1])) at.add(c);
        for (int i = 0; i < n && !at.isEmpty(); i++) {
            int[] c = at.remove(r.nextInt(at.size()));
            Direction in = Direction.Plane.HORIZONTAL.getRandomDirection(r), out = in.getOpposite();                 // it comes down towards the column
            for (int k = 0; k < 3; k++) {
                int x = c[0] + in.getStepX() * (k + 1), z = c[1] + in.getStepZ() * (k + 1);
                if (g.inside(f, x, z) && put(x, f, 2 + k, z, facing(kind, out)) && k == 0) g.res(f, x, z);
            }
        }
    }

    private void wet(Room m) {
        int f = m.floor() - 1;
        for (int[] c : cells(m)) if (g.get(c[0], f * FH, c[1]).is(FLOOR)) g.set(c[0], f * FH, c[1], MillBlocks.at(FLOOR, c[0], 0, c[1], 2));
        scatter(m, m.area() / 14, PUDDLE);
    }

    private void ducts(Room m) {
        int f = m.floor() - 1;
        for (int z = m.z0() + 1; z <= m.z1(); z += 4) overhead(m, Direction.Axis.X, z, 4, DUCT);
        for (int x = m.x0() + 2; x < m.x1(); x += 6) overhead(m, Direction.Axis.Z, x, 3, x % 4 == 0 ? CREAM_PIPE : TEAL_PIPE);
        g.place(f, m.x0(), m.x1(), m.z0(), m.z1(), 3, Kind.DUST_COLLECTOR, Kind.BLOWER);
        scatter(m, m.area() / 20, FLAKES);
    }

    /** Pipes in fat old lagging, along a wall at shoulder height. */
    private void lagged(Room m, int z) {
        for (int x = m.x0(); x <= m.x1(); x++) if (x % 17 < 14) { put(x, m.floor() - 1, 4, z, along(DUCT, Direction.Axis.X)); put(x, m.floor() - 1, 3, z, along(BackroomsMod.FISHER_MILL_DUCT, Direction.Axis.X)); }
    }

    /** A milling floor's landing: a caged ladder that goes nowhere now, corrugated sheet, black pipes, and what marks this floor from the others. */
    private void landing(Room m) {
        int f = m.floor() - 1, n = m.floor(), x0 = m.x0(), x1 = m.x1(), z0 = m.z0(), z1 = m.z1();
        for (int dy = 1; dy < FH; dy++) put(x0 + 2, f, dy, z0, facing(LADDER, Direction.SOUTH).setValue(CAGED, dy > 1));
        g.res(f, x0 + 2, z0);
        for (int x = x0; x <= x1; x++) for (int dy = 1; dy < FH; dy++) if (g.get(x, f * FH + dy, z1 + 1).isSolidRender()) g.set(x, f * FH + dy, z1 + 1, SHEET.defaultBlockState());
        riser(x1, f, z1, BLACK_PIPE);
        riser(x1 - 1, f, z1, BLACK_PIPE);
        if (n == 8) { sign(f, x0, 2, 60, Direction.EAST, PERMIT); put(x0 + 3, f, 2, z0, facing(SIGNS, Direction.SOUTH).setValue(SIGN, RIBBON)); }
        if (n == 9) for (int z = 60; z <= 61; z++) sign(f, x1, 2, z, Direction.WEST, DISC);
        if (n == 11) { for (int[] c : new int[][]{{x1 - 1, 62}, {x1 - 2, 63}, {x1 - 3, 62}}) g.set(c[0], f * FH + 1, c[1], FLOOR_LITTER.defaultBlockState().setValue(LITTER, SCRIBBLE)); }
        if (n == 14) { g.set(x0 + 3, f * FH + 1, z0 + 4, COLUMN.defaultBlockState().setValue(PART, 0)); g.set(x0 + 3, f * FH + 2, z0 + 4, COLUMN.defaultBlockState().setValue(PART, 1)); g.set(x0 + 3, f * FH + 3, z0 + 4, BackroomsMod.FISHER_MILL_CONCRETE.defaultBlockState()); g.set(x0 + 3, f * FH + 4, z0 + 4, COLUMN.defaultBlockState().setValue(PART, 2)); g.res(f, x0 + 3, z0 + 4); }
        scatter(m, 9, PAPERS, FLAKES, RUBBLE);
        if (r.nextFloat() < .4f) chair(f, x0 + 1, z1 - 2, Direction.EAST);
    }

    /** The old end of the tower: lagged pipes, walls coming down, water on the floor; and the best of what's left in the mill. */
    private void old(Room m) {
        int f = m.floor() - 1;
        partitions(m, 13);
        lagged(m, m.z0());
        lagged(m, m.z1());
        overhead(m, Direction.Axis.X, m.z0() + 1, 4, BackroomsMod.RUSTED_PIPE);
        for (int k = 0; k < 6; k++) riser(m.x0() + 1 + r.nextInt(m.x1() - m.x0() - 2), f, m.z0() + 1 + r.nextInt(m.z1() - m.z0() - 2), k % 2 == 0 ? BackroomsMod.RUSTED_PIPE : BackroomsMod.FISHER_MILL_DUCT);
        if (f == 1) g.place(f, m.x0(), m.x1(), m.z0(), m.z1(), 14, Kind.BOILER, Kind.VALVE, Kind.TANK);
        if (f == 2) scatter(m, 90, RUBBLE);
        if (f == 3 || f == 0) g.place(f, m.x0(), m.x1(), m.z0(), m.z1(), 34, Kind.CRATE, Kind.SHELF, Kind.DRUM, Kind.PIPE_RACK, Kind.SACKS);
        if (f == 0) return;
        for (int i = 0; i < 16; i++) if (wallChest(m)) g.richen();
    }

    /** Patches of bad air in the old end of the tower, each with a clear way round it; and a few on the stair there, never on its bottom floor. */
    private void asbestos(int f) {
        BlockState fibres = BackroomsMod.ASBESTOS_AIR.defaultBlockState();
        Room m = MillLayout.room(f + 1, "T-OLD");
        for (int t = 0, made = 0; t < 200 && made < 7; t++) {
            int x = m.x0() + 4 + r.nextInt(m.x1() - m.x0() - 8), z = m.z0() + 4 + r.nextInt(m.z1() - m.z0() - 8), rad = 2 + r.nextInt(3);
            boolean ok = Math.abs(z - 62) > rad + 1 || x < m.x1() - 8;                      // not across the way in
            for (int[] q : dust) if (q[1] == f && Math.hypot(q[0] - x, q[2] - z) < q[3] + rad + 4) ok = false;
            if (!ok) continue;
            dust.add(new int[]{x, f, z, rad});
            for (int dx = -rad; dx <= rad; dx++)
                for (int dz = -rad; dz <= rad; dz++)
                    if (dx * dx + dz * dz <= rad * rad + 1) for (int dy = 1; dy <= 3; dy++) put(x + dx, f, dy, z + dz, fibres);
            for (Direction d : Direction.Plane.HORIZONTAL) {                                 // tape on the floor round it
                int tx = x + d.getStepX() * (rad + 1), tz = z + d.getStepZ() * (rad + 1);
                if (g.free(tx, f, tz)) g.set(tx, f * FH + 1, tz, BackroomsMod.FALLEN_TAPE.defaultBlockState());
            }
            made++;
        }
        for (int z = 60; z <= 61; z++) for (int dy = 4; dy <= 6; dy++) if (f * FH + dy < 4 * FH && air(147, f * FH + dy, z)) g.set(147, f * FH + dy, z, fibres);           // the far corner of the half landing
        if (air(146, f * FH + 4, 64)) g.set(146, f * FH + 4, 64, BackroomsMod.FALLEN_TAPE.defaultBlockState());
        sign(f, 145, 5, 60, Direction.SOUTH, DUST);
    }

    /** What's painted on the stairs' walls, and Stair B's duct. */
    private void stairs() {
        for (int f = 0; f < FLOORS; f++) {
            onWall(141, f * FH + 2, 61, Direction.EAST, f);                                  // the floor's number, by the door inside the stair and out on the landing
            sign(f, 139, 2, 64, Direction.WEST, f);
            if (f == 0) sign(f, 139, 2, 60, Direction.WEST, PLATE);                             // the mill's name, by the main stair
            if (f >= 4) onWall(141, f * FH + 2, 64, Direction.EAST, f == 7 ? PERMIT : f == 8 ? DISC : -1);
        }
        for (int f = 0; f < 4; f++) {
            onWall(32, f * FH + 2, 40, Direction.NORTH, f);
            onWall(26, f * FH + 1, 39, Direction.EAST, FIRE_BOX);
            onWall(32, f * FH + 2, 38, Direction.WEST, DISC);
            for (int dy = 1; dy < FH; dy++) if (air(29, f * FH + dy, 38) && f > 0) g.set(29, f * FH + dy, 38, facing(LADDER, Direction.NORTH).setValue(CAGED, true));      // the caged ladder in the middle
        }
        onWall(98, 30 + 2, 74, Direction.NORTH, EXIT);
        for (int k = 1; k <= 5; k++) if (air(71 + k, 15 + 3 + k, 47)) g.set(71 + k, 15 + 3 + k, 47, facing(SLOPING_DUCT, Direction.WEST));
        for (int[] c : new int[][]{{11, 141, 63}, {11, 142, 63}}) if (air(c[1], (c[0] - 1) * FH + 1, c[2])) g.set(c[1], (c[0] - 1) * FH + 1, c[2], FLOOR_LITTER.defaultBlockState().setValue(LITTER, SCRIBBLE));
        for (int f = 4; f < 14; f++) for (int z = 62; z <= 63; z++) for (int dy = 5; dy <= 6; dy++) window(148, f * FH + dy, z, Direction.WEST, f);        // at each half landing, from 5 up
    }

    /** The mill's name in old paint along a wall, four blocks of it, wherever there's a clear stretch: tries across the wall the room has that way. */
    private void name(Room m, Direction out) {
        int f = m.floor() - 1;
        Direction on = out.getCounterClockWise();                                             // left to right, as you face it
        boolean alongX = out.getAxis() == Direction.Axis.Z;
        int at = switch (out) { case SOUTH -> m.z0(); case NORTH -> m.z1(); case EAST -> m.x0(); default -> m.x1(); };
        int a0 = alongX ? m.x0() : m.z0(), n = (alongX ? m.x1() : m.z1()) - a0 - 3, from = r.nextInt(n);
        for (int t = 0; t < n; t++) {
            int a = a0 + (from + t) % n + (on.getStepX() + on.getStepZ() < 0 ? 3 : 0);
            boolean ok = true;
            for (int k = 0; k < 4 && ok; k++) {
                int q = a + k * (on.getStepX() + on.getStepZ()), x = alongX ? q : at, z = alongX ? at : q;
                ok = air(x, f * FH + 3, z) && g.get(x - out.getStepX(), f * FH + 3, z - out.getStepZ()).isSolidRender();
            }
            if (!ok) continue;
            for (int k = 0; k < 4; k++) {
                int q = a + k * (on.getStepX() + on.getStepZ());
                sign(f, alongX ? q : at, 3, alongX ? at : q, out, NAME + k);
            }
            return;
        }
    }

    private void onWall(int x, int y, int z, Direction out, int what) {
        if (what >= 0 && air(x, y, z) && g.get(x - out.getStepX(), y, z - out.getStepZ()).isSolidRender()) g.set(x, y, z, facing(SIGNS, out).setValue(SIGN, what));
    }

    // ------------------------------------------------------------------ windows

    /** One block of window, in place of a wall's, and the sealed panel behind it. */
    private void window(int x, int y, int z, Direction in, int f) {
        int bx = x - in.getStepX(), bz = z - in.getStepZ();
        if (bx < 0 || bz < 0 || bx >= W || bz >= D || !g.get(x, y, z).isSolidRender()) return;
        g.set(x, y, z, facing(WINDOW, in).setValue(V, r.nextFloat() < .4f ? 0 : 1 + r.nextInt(3)));
        g.set(bx, y, bz, GLOW.defaultBlockState().setValue(A, Math.floorMod(bx + bz, 4)).setValue(B, Math.floorMod(y - 1, FH) & 3));
    }

    /** Rows of steel windows in the outside walls: 4 wide and 3 high upstairs, one long ledge of them in the ledge hall; none on the ground floor, or in the old end. */
    private void windows(int f) {
        if (f == 0) return;
        for (Room m : MillLayout.ROOMS) {
            if (m.floor() != f + 1 || m.zone() == MillLayout.Zone.OLD) continue;
            boolean tower = m.x0() >= 80;
            int west = 1, north = tower ? 37 : 25, south = tower ? 87 : 95, east = 148;
            boolean ledge = f == 3 && m.id().equals("HALL-S"), many = m.id().equals("ROOM-WIN");
            for (int i = m.x0() + 2; i <= m.x1() - 1; i++) {
                boolean at = ledge || many || (i - m.x0()) % 9 >= 3 && (i - m.x0()) % 9 <= 6;
                if (!at || f == 10 && i >= 134 && i <= 138) continue;
                for (int dy = 2; dy <= (many ? 4 : 3); dy++) {
                    if (m.z0() == north + 1 && !blocked(f, i, m.z0())) window(i, f * FH + dy, north, Direction.SOUTH, f);
                    if (m.z1() == south - 1 && !blocked(f, i, m.z1())) window(i, f * FH + dy, south, Direction.NORTH, f);
                }
            }
            for (int i = m.z0() + 2; i <= m.z1() - 1; i++)
                if ((i - m.z0()) % 10 >= 3 && (i - m.z0()) % 10 <= 6 && m.x0() == west + 1) for (int dy = 2; dy <= 3; dy++) window(west, f * FH + dy, i, Direction.EAST, f);
        }
    }

    private boolean blocked(int f, int x, int z) {
        return g.get(x, f * FH + 2, z).isSolidRender();
    }

    private void deadLamps(Room m) {
        int f = m.floor() - 1;
        for (int i = 0; i < m.area() / 160 + 1; i++) {
            int x = m.x0() + r.nextInt(m.x1() - m.x0() + 1), z = m.z0() + r.nextInt(m.z1() - m.z0() + 1);
            if (!g.isColumn(f, x, z) && g.get(x, f * FH + FH, z).isSolidRender()) put(x, f, 4, z, BackroomsMod.INDUSTRIAL_LAMP.defaultBlockState().setValue(IndustrialLampBlock.LIT, false));
        }
    }
}
