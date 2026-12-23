package net.lal.backrooms.layers;

import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The ways between the layers of the Level 0 dimension, all real [ANSWER 20 Dec: no teleports]: a <b>stairwell</b> (a 5 x 5 tower with a square spiral of
 * concrete steps round a pillar, one block up per step, from the floor of one layer to the floor of the next) and a <b>chute</b> (a square tube you
 * fall down). Each is a pure function of where it is and the two floors it joins, so every layer builds only its own part of it (the blocks in its own
 * range of y, {@link #place}) whenever it likes, and the parts meet.
 */
public final class Shaft {
    /** Salts so two layers agree where a stairwell is: the Basement-Water ones (two a section) and the Studio-Basement one. */
    public static final long SALT_BW = 0xB0A7E0L, SALT_SB = 0x57B0L, SALT_LS = 0x15B0L;

    private Shaft() {}

    /** The ring of cells round the pillar, in the order the steps climb them. */
    private static final int[][] RING = {{-1, -1}, {0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}};
    private static final int FLAGS = Block.UPDATE_CLIENTS;

    /** How many steps a stairwell from floor {@code fBot} up to floor {@code fTop} has (the last step is level with the upper floor). */
    public static int steps(int fBot, int fTop) {
        return fTop - fBot - 1;
    }

    /** Which way the opening at the top faces (out of the ring cell the last step is on). */
    public static Direction topOut(int fBot, int fTop) {
        return outward(RING[Math.floorMod(steps(fBot, fTop), 8)]);
    }

    /** The opening at the foot faces west. */
    public static Direction bottomOut() {
        return outward(RING[0]);
    }

    private static Direction outward(int[] c) {
        return c[0] == -1 ? Direction.WEST : c[0] == 1 ? Direction.EAST : c[1] == -1 ? Direction.NORTH : Direction.SOUTH;
    }

    /** The cell outside the tower where the foot's opening lets out (a floor-level block). */
    public static BlockPos footDoor(int cx, int cz, int fBot) {
        int[] c = RING[0];
        Direction o = outward(c);
        return new BlockPos(cx + c[0] + o.getStepX(), fBot + 1, cz + c[1] + o.getStepZ());
    }

    public static BlockPos headDoor(int cx, int cz, int fBot, int fTop) {
        int[] c = RING[Math.floorMod(steps(fBot, fTop), 8)];
        Direction o = outward(c);
        return new BlockPos(cx + c[0] + o.getStepX(), fTop + 1, cz + c[1] + o.getStepZ());
    }

    /** A spot for a tower in a section: well inside it, picked from the section's coordinates and a salt (so two layers agree). */
    public static int[] position(long seed, int tx, int tz, long salt) {
        long h = Layers.mix(seed, tx, tz, salt);
        int span = BackroomsGenerator.SIZE - 70;
        return new int[]{tx * BackroomsGenerator.TILE + 35 + (int) ((h >>> 8) & 0xFFFF) % span, tz * BackroomsGenerator.TILE + 35 + (int) ((h >>> 28) & 0xFFFF) % span};
    }

    /**
     * Builds the part of a stairwell centred on (cx, cz) that lies in y0..y1: the outer wall, the pillar (with a lamp), the steps, and the two openings.
     * {@code fBot} / {@code fTop} are the floors it joins (the y of the floor block).
     */
    public static void place(ServerLevel L, int cx, int cz, int fBot, int fTop, int y0, int y1) {
        place(L, cx, cz, fBot, fTop, y0, y1, Integer.MIN_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    /** As {@link #place}, but only the blocks with x in minX..maxX and z in minZ..maxZ (a stairwell next to a section that is not built yet). */
    public static void place(ServerLevel L, int cx, int cz, int fBot, int fTop, int y0, int y1, int minX, int maxX, int minZ, int maxZ) {
        BlockState wall = BackroomsMod.BASEMENT_WALL.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        BlockState lamp = net.lal.backrooms.studio.StudioBlocks.LIGHT.defaultBlockState();
        int top = fTop + 4;
        int lo = Math.max(y0, fBot), hi = Math.min(y1, top);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = lo; y <= hi; y++)
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) {
                    if (cx + dx < minX || cx + dx > maxX || cz + dz < minZ || cz + dz > maxZ) continue;
                    boolean outer = Math.abs(dx) == 2 || Math.abs(dz) == 2;
                    BlockState s;
                    if (y == fBot) s = BackroomsMod.BASEMENT_FLOOR.defaultBlockState();
                    else if (y == top) s = BackroomsMod.BASEMENT_CEILING.defaultBlockState();
                    else if (outer) { if (y == fTop) continue; s = wall; }           // the upper floor stays where it is
                    else if (dx == 0 && dz == 0) s = (y - fBot) % 8 == 4 ? lamp : wall;
                    else s = air;
                    L.setBlock(p.set(cx + dx, y, cz + dz), s, FLAGS);
                }
        int n = steps(fBot, fTop);
        for (int i = 0; i <= n; i++) {
            int y = fBot + 1 + i;
            if (y < lo || y > hi) continue;
            int[] c = RING[i % 8], nx = RING[(i + 1) % 8];
            int ddx = nx[0] - c[0], ddz = nx[1] - c[1];
            Direction face = ddx > 0 ? Direction.EAST : ddx < 0 ? Direction.WEST : ddz > 0 ? Direction.SOUTH : Direction.NORTH;
            L.setBlock(p.set(cx + c[0], y, cz + c[1]), BackroomsMod.FISHER_MILL_CONCRETE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, face), FLAGS);
        }
        BlockPos fd = footDoor(cx, cz, fBot);                                   // the foot: three blocks clear in the wall
        for (int y = fd.getY(); y <= fd.getY() + 2; y++) if (y >= lo && y <= hi) L.setBlock(p.set(fd.getX(), y, fd.getZ()), air, FLAGS);
        BlockPos hd = headDoor(cx, cz, fBot, fTop);                              // the head: two clear above the upper floor
        for (int y = hd.getY(); y <= hd.getY() + 1; y++) if (y >= lo && y <= hi) L.setBlock(p.set(hd.getX(), y, hd.getZ()), air, FLAGS);
    }

    /**
     * The middle of one of the Studio's 32-block cells inside a section, picked from the section's coordinates and a salt: a stairwell here stands in the middle of a
     * studio's room (so the Studio side of it needs no corridor), and the layer under it agrees where.
     */
    public static int[] cellCenter(long seed, int tx, int tz, long salt) {
        int[] p = position(seed, tx, tz, salt);
        int cell = net.lal.backrooms.studio.StudioBuilder.CELL;
        return new int[]{Math.floorDiv(p[0], cell) * cell + cell / 2, Math.floorDiv(p[1], cell) * cell + cell / 2};
    }

    /** Whether a floor-level cell is somewhere you can stand: air with headroom, and a floor under it. */
    static boolean standable(ServerLevel L, int x, int y, int z) {
        BlockPos p = new BlockPos(x, y, z);
        return L.getBlockState(p).isAir() && L.getBlockState(p.above()).isAir() && L.getBlockState(p.below()).isSolid();
    }

    /**
     * Joins a tower's door to the nearest place you can stand: a short straight run out of the door first (so a corridor never cuts back along the tower's own
     * wall), then {@link #connect} from there.
     */
    public static void open(ServerLevel L, BlockPos door, Direction out, int floorY, int h, BlockState floor, int reachLimit) {
        Direction side = out.getClockWise();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int k = 1; k <= 2; k++)
            for (int q = -1; q <= 1; q++) {
                int wx = door.getX() + out.getStepX() * k + side.getStepX() * q, wz = door.getZ() + out.getStepZ() * k + side.getStepZ() * q;
                if (L.getBlockState(p.set(wx, floorY, wz)).isAir()) L.setBlock(p, floor, FLAGS);
                for (int y = floorY + 1; y <= floorY + h; y++) if (!L.getBlockState(p.set(wx, y, wz)).isAir()) L.setBlock(p, Blocks.AIR.defaultBlockState(), FLAGS);
            }
        connect(L, door.getX() + out.getStepX() * 2, door.getZ() + out.getStepZ() * 2, floorY, h, out, floor, reachLimit);
    }

    /**
     * Cuts a corridor (3 wide, {@code h} high) from the opening at (dx, dz) outwards, the way {@code out} points and then, if that finds nothing, the other
     * three ways, to the nearest place you can stand: so a tower built into solid wall still has a way in. Takes the shortest of the four.
     */
    public static void connect(ServerLevel L, int ox, int oz, int floorY, int h, Direction out, BlockState floor, int reachLimit) {
        Direction best = null;
        int bestLen = Integer.MAX_VALUE;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (d == out.getOpposite()) continue;                                // never back the way we came
            int len = 1;
            for (; len <= reachLimit; len++)
                if (standable(L, ox + d.getStepX() * len, floorY + 1, oz + d.getStepZ() * len)) break;
            if (len > reachLimit) continue;
            if (d == out) len -= 3;                                              // prefer straight out of the door
            if (len < bestLen) { bestLen = len; best = d; }
        }
        if (best == null) best = out;
        Direction side = best.getClockWise();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int len = 0;
        for (; len <= reachLimit; len++) {
            int x = ox + best.getStepX() * len, z = oz + best.getStepZ() * len;
            boolean open = len > 0 && standable(L, x, floorY + 1, z);
            for (int q = -1; q <= 1; q++) {
                int wx = x + side.getStepX() * q, wz = z + side.getStepZ() * q;
                if (L.getBlockState(p.set(wx, floorY, wz)).isAir()) L.setBlock(p, floor, FLAGS);
                for (int y = floorY + 1; y <= floorY + h; y++) if (!L.getBlockState(p.set(wx, y, wz)).isAir()) L.setBlock(p, Blocks.AIR.defaultBlockState(), FLAGS);
            }
            if (open) break;
        }
    }

    // ------------------------------------------------------------------ chutes

    /**
     * The part in y0..y1 of a square chute of inner radius {@code half} (a 3 x 3 hole is half = 1) centred on (cx, cz), from the floor {@code fTop} of the layer
     * above down to the floor {@code fBot} of the one below: walls round it, air in it, and a hole through the lower layer's ceiling.
     */
    public static void chute(ServerLevel L, int cx, int cz, int half, int fBot, int fTop, int y0, int y1, int roofGap) {
        BlockState wall = BackroomsMod.BASEMENT_WALL.defaultBlockState(), air = Blocks.AIR.defaultBlockState();
        int lo = Math.max(y0, fBot + 1), hi = Math.min(y1, fTop - 1);
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int y = lo; y <= hi; y++)
            for (int dx = -half - 1; dx <= half + 1; dx++)
                for (int dz = -half - 1; dz <= half + 1; dz++) {
                    boolean ring = Math.abs(dx) == half + 1 || Math.abs(dz) == half + 1;
                    if (ring && y <= fBot + roofGap) continue;                  // down in the lower layer's own room: no walls
                    L.setBlock(p.set(cx + dx, y, cz + dz), ring ? wall : air, FLAGS);
                }
    }

    /** A fixed-seed random for a place (so two layers agree on what they cannot share). */
    public static RandomSource rnd(long seed, int x, int z, long salt) {
        return RandomSource.create(Layers.mix(seed, x, z, salt));
    }
}
