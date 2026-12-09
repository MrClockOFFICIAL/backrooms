package net.lal.backrooms.lattice;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.collective.CollectiveBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * Oosna's den: one per world, in one stretch of beam of the Lattice picked from the world seed, 2000 or more blocks from the origin
 * (OosnaConfig). The stretch is the 12 x 12 x 36 run of beam between two joints, hollowed out to 8 x 8 inside, and everything is cut
 * into the beam as each chunk is built (the beam's own colour stays on the outside).
 *
 * Plan along the beam (rx 0..35, ry 0..11 up, rz 0..11 across; the inside is ry 2..9, rz 2..9):
 *   rx 3..8    a hole in the roof (4 x 4 at rx 4..7, rz 4..7) over a low pile of blocks: you drop in from the beam's top
 *   rx 10..25  the corridor: gaps cut through the floor (a fall out of the bottom wraps you back in at the top, like anywhere in the
 *              Lattice), a mattress-less table, scattered paper, scratched walls, drag marks leading to the cage
 *   rx 27..33  the cage: iron bars 7 x 7 and 5 high, an iron door on its west face, a lever beside it outside and another inside
 *
 * Every number in this layout is a [DEFAULT]; the author specified the 12 x 12 hollow platform, the 7 x 7 x 5 cage and the drop-in.
 */
public final class OosnaDen {
    private OosnaDen() {}

    public static final int LEN = 36, W = 12;
    private static final int CELL_Y = 1;

    /** The den's west end (the lowest corner): x and z from the seed, y one cell up. */
    public static int[] origin(long seed) {
        OosnaConfig c = OosnaConfig.get();
        long h = CollectiveBuilder.hash(seed, 31, 53, 5150);
        double ang = (h & 0xffff) / 65536.0 * Math.PI * 2;
        double dist = c.denMinDistance + (((h >> 16) & 0xfff) / 4096.0) * Math.max(0, c.denMaxDistance - c.denMinDistance);
        int cx = (int) Math.round(dist * Math.cos(ang) / Lattice.PERIOD), cz = (int) Math.round(dist * Math.sin(ang) / Lattice.PERIOD);
        return new int[] {cx * Lattice.PERIOD + Lattice.THICK, CELL_Y * Lattice.PERIOD, cz * Lattice.PERIOD};
    }

    /** The middle of the cage (x, z). */
    public static double[] centre(long seed) {
        int[] o = origin(seed);
        return new double[] {o[0] + 30.5, o[2] + 5.5};
    }

    /** Where a visitor should stand to look at him: the corridor end, in front of the door. */
    public static BlockPos doorSpot(long seed) {
        int[] o = origin(seed);
        return new BlockPos(o[0] + 24, o[1] + 2, o[2] + 5);
    }

    /** Where he stands. */
    public static BlockPos oosnaSpot(long seed) {
        int[] o = origin(seed);
        return new BlockPos(o[0] + 30, o[1] + 2, o[2] + 5);
    }

    /** Where you drop in. */
    public static BlockPos entrance(long seed) {
        int[] o = origin(seed);
        return new BlockPos(o[0] + 5, o[1] + 12, o[2] + 5);
    }

    private static boolean floorHole(int rx, int rz) {
        return (rx >= 12 && rx <= 14 && rz >= 2 && rz <= 5) || (rx >= 17 && rx <= 19 && rz >= 6 && rz <= 9)
                || (rx >= 20 && rx <= 22 && rz >= 2 && rz <= 5) || (rx == 10 && rz >= 7 && rz <= 8);
    }

    private static boolean paper(long seed, int rx, int rz) {
        if (rx < 9 || rx > 26 || floorHole(rx, rz) || rz < 2 || rz > 9) return false;
        return Math.floorMod(CollectiveBuilder.hash(seed, rx, rz, 5151), 9L) == 0;
    }

    /** Called as chunk (cx, cz) of the Lattice is built: cuts and furnishes the part of the den that lies in it. */
    public static void decorate(ServerLevel L, int cx, int cz) {
        long seed = L.getSeed();
        int[] o = origin(seed);
        int x0 = Math.max(cx * 16, o[0]), x1 = Math.min(cx * 16 + 15, o[0] + LEN - 1);
        int z0 = Math.max(cz * 16, o[2]), z1 = Math.min(cz * 16 + 15, o[2] + W - 1);
        if (x0 > x1 || z0 > z1) return;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++)
            for (int z = z0; z <= z1; z++)
                for (int ry = 0; ry < W; ry++) {
                    int rx = x - o[0], rz = z - o[2];
                    BlockState s = state(seed, rx, ry, rz);
                    if (s == null) continue;
                    p.set(x, o[1] + ry, z);
                    boolean shaped = s.getBlock() == Blocks.IRON_BARS || s.getBlock() instanceof DoorBlock || s.getBlock() instanceof LeverBlock;
                    L.setBlock(p, s, shaped ? 3 : 2 | 16);
                }
        // the one Oosna: spawned when the chunk with his cage is built, once
        BlockPos at = oosnaSpot(seed);
        if (Math.floorDiv(at.getX(), 16) == cx && Math.floorDiv(at.getZ(), 16) == cz) {
            if (L.getEntitiesOfClass(OosnaEntity.class, new net.minecraft.world.phys.AABB(at).inflate(16)).isEmpty()) {
                OosnaEntity e = Oosna.TYPE.create(L, EntitySpawnReason.TRIGGERED);
                e.setPos(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
                e.setYRot(90f);                                                 // facing the door, west
                e.yBodyRot = e.yHeadRot = 90f;
                L.addFreshEntity(e);
            }
        }
    }

    // The "clock men" the author drew (front: a round clock body marked L under a bar; back: the body filled in).
    // Carved into the cage's two long walls: air in the wall's inner layer, a dark block behind it. [DEFAULT] sizes and places.
    private static final String[][] CLOCK_FRONT = {
        {"xxxxxxx", "..xxx..", ".x...x.", ".x.x.x.", ".x.xxx.", "x.xxx.x", "x.....x", "x.....x"},
        {"xxxxxxx", ".xxxxx.", "x.....x", "x..x..x", "x..xxxx", ".xxxxx.", "x.x.x.x", ".x...x."},
        {"xxxxxxx", "..xxx..", "..x.x..", "..x.xx.", "..xxx..", "x.x.x.x", ".x.x.x.", ".x...x."}};
    private static final String[][] CLOCK_BACK = {
        {"xxxxxxx", "..xxx..", ".xxxxx.", ".xxxxx.", ".xxxxx.", "x.xxx.x", "x.....x", "x.....x"},
        {"xxxxxxx", ".xxxxx.", "xxxxxxx", "xxxxxxx", "xxxxxxx", ".xxxxx.", "x.x.x.x", ".x...x."},
        {"xxxxxxx", "..xxx..", "..xxx..", "..xxx..", "..xxx..", "x.x.x.x", ".x.x.x.", ".x...x."}};
    private static final int[] CLOCK_X = {27, 18, 10};

    private static BlockState carving(long seed, int rx, int ry, int rz) {
        boolean north = rz == 1 || rz == 0, south = rz == 10 || rz == 11;
        if (!north && !south) return null;
        if (ry < 2 || ry > 9) return null;
        for (int i = 0; i < CLOCK_X.length; i++) {
            int col = rx - CLOCK_X[i], row = 9 - ry;
            if (col < 0 || col > 6) continue;
            String[] f = (north ? CLOCK_FRONT : CLOCK_BACK)[i];
            if (f[row].charAt(col) != 'x') continue;
            boolean face = rz == 1 || rz == 10;
            return face ? Blocks.AIR.defaultBlockState() : Blocks.CONCRETE.pick(DyeColor.BLACK).defaultBlockState();
        }
        return null;
    }

    /** What the den puts at (rx, ry, rz), or null to leave the beam as it is. */
    private static BlockState state(long seed, int rx, int ry, int rz) {
        BlockState air = Blocks.AIR.defaultBlockState();
        boolean inside = ry >= 2 && ry <= 9 && rz >= 2 && rz <= 9;
        // the roof's hole, and the floor's gaps
        if (rx >= 4 && rx <= 7 && rz >= 4 && rz <= 7 && ry >= 10) return air;
        if (ry <= 1 && floorHole(rx, rz) && rz >= 2 && rz <= 9) return air;
        if (!inside) {
            BlockState carved = carving(seed, rx, ry, rz);
            if (carved != null) return carved;
            // scratched walls: light strips in the dark wall's inner face, and drag marks on the floor from the door
            if ((rz == 1 || rz == 10) && ry >= 3 && ry <= 5 && Math.floorMod(CollectiveBuilder.hash(seed, rx, rz, 5152), 7L) == 0) return Blocks.CONCRETE.pick(DyeColor.LIGHT_GRAY).defaultBlockState();
            if (ry == 1 && rx >= 9 && rx <= 26 && (rz == 5 || rz == 6) && Math.floorMod(CollectiveBuilder.hash(seed, rx, rz, 5153), 3L) != 0) return Blocks.CONCRETE.pick(DyeColor.GRAY).defaultBlockState();
            return null;
        }
        // inside: air first, then what stands in it
        // the pile you land on
        if (rx >= 3 && rx <= 8 && rz >= 3 && rz <= 8 && ry <= 3) return Blocks.CONCRETE.pick(DyeColor.GRAY).defaultBlockState();
        if (rx >= 4 && rx <= 7 && rz >= 4 && rz <= 7 && ry == 4) return Blocks.CONCRETE.pick(DyeColor.LIGHT_GRAY).defaultBlockState();
        // no lights: this is the inside of an obelisk [ANSWER 9 Dec]
        // the table
        if (rx >= 19 && rx <= 20 && rz == 9 && ry == 2) return Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState();
        if (rx >= 19 && rx <= 20 && rz == 9 && ry == 3) return Blocks.POLISHED_BLACKSTONE_SLAB.defaultBlockState();
        // paper on the floor
        if (ry == 2 && paper(seed, rx, rz)) return Blocks.CARPET.pick(DyeColor.WHITE).defaultBlockState();
        // the posts holding the levers, outside and inside the cage
        if (rx == 25 && rz == 5 && (ry == 2 || ry == 3)) return Blocks.CONCRETE.pick(DyeColor.GRAY).defaultBlockState();
        if (rx == 28 && rz == 6 && (ry == 2 || ry == 3)) return Blocks.CONCRETE.pick(DyeColor.GRAY).defaultBlockState();
        if (rx == 26 && rz == 5 && ry == 3) return Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL).setValue(LeverBlock.FACING, Direction.EAST);
        if (rx == 28 && rz == 5 && ry == 3) return Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.WALL).setValue(LeverBlock.FACING, Direction.NORTH);
        // the cage: bars on the shell, a roof of bars, an iron door on the west face
        if (rx >= 27 && rx <= 33 && rz >= 2 && rz <= 8 && ry >= 2 && ry <= 7) {
            boolean shell = rx == 27 || rx == 33 || rz == 2 || rz == 8;
            if (rx == 27 && rz == 5 && (ry == 2 || ry == 3)) {
                return Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, Direction.WEST).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT)
                        .setValue(DoorBlock.HALF, ry == 2 ? DoubleBlockHalf.LOWER : DoubleBlockHalf.UPPER);
            }
            if (ry == 7) return Blocks.IRON_BARS.defaultBlockState();
            // [ANSWER 9 Dec] three sides bars, a solid ring round the door, and the fourth side the obelisk's own wall
            if (rx == 33 && ry <= 6) return LatticeBlocks.GRAY.defaultBlockState();
            if (rx == 27 && ry <= 4 && rz >= 4 && rz <= 6) return LatticeBlocks.GRAY.defaultBlockState();
            if (shell && ry <= 6) return Blocks.IRON_BARS.defaultBlockState();
            // inside the cage: a mattress, scattered paper
            if (ry == 2 && rx >= 30 && rx <= 32 && rz >= 6 && rz <= 7) return Blocks.WOOL.pick(DyeColor.LIGHT_GRAY).defaultBlockState();
            if (ry == 3 && rx == 30 && rz == 6) return Blocks.CARPET.pick(DyeColor.WHITE).defaultBlockState();
            return air;
        }
        return air;
    }
}
