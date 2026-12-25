package net.lal.backrooms.offices;

import java.util.Random;

import net.lal.backrooms.Ahead;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.BackroomsTiles;
import net.lal.backrooms.Landmarks;
import net.lal.backrooms.Strata;
import net.lal.backrooms.layers.Shaft;
import net.lal.backrooms.studio.StudioRender;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * The ways from Level 0 up to the first office floor [BRIEF 23 Dec: every one physical; ANSWER 23 Dec: the rates]: a long stairwell, a hatch in the ceiling with a ladder, and a lift.
 * Each stands on the highest floor a Level 0 section has, only where a patch 7 x 7 is empty floor both there and in the offices and nothing at all is in between, so nothing that was
 * there is changed and no way past is shut. A section that has one never gets another floor on top.
 */
public final class OfficeLinks {
    public static final int STAIR = 0, HATCH = 1, LIFT = 2;
    private static final String[] NAME = {"stairwell_up", "hatch_up", "lift"};
    private static final int SIZE = BackroomsGenerator.SIZE, TILE = BackroomsGenerator.TILE, FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    /** One in so many: stairwells in sections with upper floors, hatches in the same, lifts in any. The config sets them. */
    public static volatile int STAIRS_IN = 5, HATCH_IN = 25, LIFT_IN = 60;
    /** Test hook: every section wants this one. */
    public static volatile int force = -1;

    /** Test hook: why the last one that was wanted wasn't built. */
    public static volatile String why = "";

    private OfficeLinks() {}

    /** Whether nothing more may be built over a section's floors. */
    public static boolean capped(ServerLevel L, int tx, int tz) {
        return Strata.isLevel0Dim(L) && Offices.Data.get(L).hasKey("cap|" + tx + "|" + tz);
    }

    static int wants(long seed, int tx, int tz, int k) {
        if (force >= 0) return force;
        Random r = new Random(OfficePlan.mix(seed, tx, tz, k, 0x0FF1CE57A1L));
        if (LIFT_IN > 0 && r.nextInt(LIFT_IN) == 0) return LIFT;
        if (k == 0) return -1;
        if (STAIRS_IN > 0 && r.nextInt(STAIRS_IN) == 0) return STAIR;
        return HATCH_IN > 0 && r.nextInt(HATCH_IN) == 0 ? HATCH : -1;
    }

    /** Now and then, for the sections round a player on Level 0: whichever should have a way up and hasn't. */
    static void tick(ServerLevel L, ServerPlayer p) {
        if ((p.tickCount + p.getId()) % 40 != 7 || p.isSpectator() || Strata.at(p.getY()) != Strata.LEVEL0) return;
        int tx = Math.floorDiv(p.getBlockX(), TILE), tz = Math.floorDiv(p.getBlockZ(), TILE);
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (ensure(L, tx + a, tz + b)) return;
    }

    /** Builds a section's way up if it wants one, has none, and there's room. True if it built one. */
    public static boolean ensure(ServerLevel L, int tx, int tz) {
        BackroomsTiles tiles = BackroomsTiles.get(L);
        Integer f = tiles.floorY(tx, tz);
        if (f == null || !tiles.isV3(tx, tz) || !tiles.hasFloor(tx, tz, f)) { why = "floor " + f + ", v3 " + tiles.isV3(tx, tz); return false; }
        Offices.Data d = Offices.Data.get(L);
        if (d.hasKey("cap|" + tx + "|" + tz)) return false;
        int k = 0;
        for (int n = 1; n <= net.lal.backrooms.UpperFloors.TOP; n++) if (tiles.hasFloor(tx, tz, f + n * BackroomsGenerator.FLOOR_GAP)) k = n;
        String tried = "no|" + tx + "|" + tz + "|" + k;
        if (d.hasKey(tried)) return false;
        int what = wants(L.getSeed(), tx, tz, k);
        if (what < 0) return false;
        if (!Ahead.ready(L, Ahead.Area.tile(tx, tz))) { why = "not loaded"; return false; }
        int y = f + k * BackroomsGenerator.FLOOR_GAP;
        int[] miss = new int[4];
        int[] at = spot(L, miss, tx, tz, y, new Random(OfficePlan.mix(L.getSeed(), tx, tz, k, L.getGameTime() / 6000, 0x5907L)));
        if (at == null) { d.addKey(tried); why = "no room at " + y + ": " + java.util.Arrays.toString(miss) + " (offices, floor, a player, between)"; return false; }
        d.addKey("cap|" + tx + "|" + tz);
        d.addKey("up|" + what + "|" + at[0] + "|" + at[1] + "|" + y);
        Offices.ensure(L, 0, Math.floorDiv(at[0], OfficePlan.S), Math.floorDiv(at[1], OfficePlan.S));
        build(L, what, at[0], at[1], y);
        Strata.Chutes.get(L).add(at[0], at[1], 1);
        Landmarks.add(L, "l0:" + NAME[what], new BlockPos(at[0], y + 1, at[1] + (what == LIFT ? 3 : 0)));
        Landmarks.add(L, "of:down", new BlockPos(at[0], Strata.OFFICE_FLOOR + 1, at[1]));
        return true;
    }

    /** The middle of a patch 7 x 7 that's empty floor on both sides, with nothing between, and nobody near enough to see it come. */
    private static int[] spot(ServerLevel L, int[] miss, int tx, int tz, int y, Random r) {
        int top = Strata.OFFICE_FLOOR;
        if (y + 14 > Strata.OLD_ROOF) return null;
        BlockPos o = new BlockPos(tx * TILE, y, tz * TILE);
        OfficePlan p = null;
        next:
        for (int t = 0; t < 6000; t++) {
            int x = 8 + r.nextInt(SIZE - 16), z = 8 + r.nextInt(SIZE - 16), wx = o.getX() + x, wz = o.getZ() + z;
            int i = Math.floorDiv(wx, OfficePlan.S), j = Math.floorDiv(wz, OfficePlan.S), u = wx - i * OfficePlan.S, v = wz - j * OfficePlan.S;
            if (u < 5 || v < 5 || u > OfficePlan.S - 6 || v > OfficePlan.S - 6) continue;
            if (p == null || p.i != i || p.j != j) p = OfficePlan.of(L.getSeed(), 0, i, j);
            for (int a = -3; a <= 3; a++) for (int b = -3; b <= 3; b++) if (p.cell[u + a][v + b] != OfficePlan.FREE || p.area[u + a][v + b] != p.area[u][v] || p.areas.get(p.area[u][v]).rare != null) { miss[0]++; continue next; }
            for (int a = -3; a <= 3; a++) for (int b = -3; b <= 3; b++) if (!floor(L, o, x + a, z + b)) { miss[1]++; continue next; }
            for (ServerPlayer q : L.players()) if (q.blockPosition().distSqr(new BlockPos(wx, y, wz)) < 34 * 34) { miss[2]++; continue next; }
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) for (int h = y + BackroomsGenerator.NORMAL + 3; h < Strata.OFFICES_FROM; h++) if (!L.getBlockState(m.set(wx + a, h, wz + b)).isAir()) { miss[3]++; continue next; }
            return new int[]{wx, wz};
        }
        return null;
    }

    private static boolean floor(ServerLevel L, BlockPos o, int x, int z) {
        BlockPos b = o.offset(x, 0, z);
        if (!L.getBlockState(b).isCollisionShapeFullBlock(L, b)) return false;
        for (int dy = 1; dy <= BackroomsGenerator.NORMAL; dy++) if (!L.getBlockState(b.above(dy)).isAir()) return false;
        return true;
    }

    /** What the inside of the walls is like at a height: Level 0's paper at first, then bare concrete. */
    private static BlockState skin(int y, int from) {
        return y < from + 34 && (y < from + 22 || (y * 7 & 3) > 0) ? BackroomsMod.LEVEL0_WALLPAPER.defaultBlockState() : OfficeBlocks.CONCRETE.defaultBlockState();
    }

    private static void build(ServerLevel L, int what, int cx, int cz, int y) {
        int F = Strata.OFFICE_FLOOR;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        if (what == STAIR) {
            Shaft.place(L, cx, cz, y, F, y, F + 4);
            for (int h = y + 1; h < F + 4; h++) for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) {
                if (h == F || !L.getBlockState(m.set(cx + a, h, cz + b)).is(BackroomsMod.BASEMENT_WALL)) continue;
                L.setBlock(m, h > F ? OfficeBlocks.WHITE.plain().defaultBlockState() : skin(h, y), FLAGS);
            }
            return;
        }
        boolean lift = what == LIFT;
        int ring = lift ? 2 : 1;
        int from = lift ? y + 1 : y + BackroomsGenerator.NORMAL + 1;                              // (a hatch: only a hole in the ceiling, and a ladder hanging out of it)
        for (int h = from; h <= F + 4; h++) for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) {
            int d = Math.max(Math.abs(a), Math.abs(b));
            boolean closet = !lift && h > F;                                                     // at the top a hatch comes up in a closet of its own
            int wall = closet ? 2 : ring;
            if (d > wall || h == F && d >= ring) continue;
            BlockState s = d == wall ? h > F ? OfficeBlocks.WHITE.plain().defaultBlockState() : skin(h, y) : h == F + 4 ? OfficeBlocks.CEILING.defaultBlockState() : AIR;
            if (h == F + 1 && d == wall) s = OfficeBlocks.WHITE.base().defaultBlockState();
            L.setBlock(m.set(cx + a, h, cz + b), s, FLAGS);
        }
        if (lift) {
            for (int g : new int[]{y, F}) for (int a = -1; a <= 1; a++) for (int q = 0; q < 2; q++)
                L.setBlock(m.set(cx + a, g + 1 + q, cz + 2), OfficeProps.liftDoor(a, q == 1), FLAGS);
            for (int g : new int[]{y, F}) {
                L.setBlock(m.set(cx + 2, g + 2, cz + 3), OfficeProps.state("call", Direction.SOUTH, 0), FLAGS);
                L.setBlock(m.set(cx, g + 3, cz + 3), OfficeProps.state("indicator", Direction.SOUTH, 0), FLAGS);
            }
            OfficeLift.put(L, cx, cz, y, F - y, 2, 0);
        } else {
            for (int h = y + 1; h <= F; h++) L.setBlock(m.set(cx, h, cz), StudioRender.LADDER, FLAGS);
            for (int q = 0; q < 2; q++) L.setBlock(m.set(cx - 2, F + 1 + q, cz), OfficeProps.DOOR_WOOD.defaultBlockState().setValue(DoorBlock.FACING, Direction.WEST).setValue(DoorBlock.HALF, q == 0 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER), FLAGS);
            L.setBlock(m.set(cx + 1, F + 1, cz + 1), OfficeProps.state("cleaning", Direction.WEST, 0), FLAGS);
            L.setBlock(m.set(cx + 1, F + 1, cz - 1), OfficeProps.state("box", Direction.WEST, 0), FLAGS);
            L.setBlock(m.set(cx, F + 4, cz), net.lal.backrooms.studio.StudioBlocks.LIGHT.defaultBlockState(), FLAGS);
        }
    }
}
