package net.lal.backrooms.dreamworld;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * What the Dreamworld's builders draw with: one 32 x 32 cell at a time. Every write is clipped to the cell being built, so a big
 * thing (a villa, a turbine, a train) is simply drawn whole by every cell it touches and never writes outside the cell.
 */
final class DreamCanvas {
    static final int CELL = 32;
    static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    final ServerLevel level;
    int minX, minZ, maxX, maxZ;
    private final BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
    /** Panes, railings and fences placed in this cell, to be joined up once the whole cell is drawn. */
    final java.util.List<BlockPos> connectors = new java.util.ArrayList<>();

    DreamCanvas(ServerLevel level) {
        this.level = level;
    }

    void cell(int ci, int cj) {
        minX = ci * CELL;
        minZ = cj * CELL;
        maxX = minX + CELL - 1;
        maxZ = minZ + CELL - 1;
    }

    boolean in(int x, int z) {
        return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
    }

    /** Does the box (x0..x1, z0..z1) touch this cell? */
    boolean touches(int x0, int z0, int x1, int z1) {
        return x1 >= minX && x0 <= maxX && z1 >= minZ && z0 <= maxZ;
    }

    /** For a sapling's tree: no cell to clip to. */
    void unbounded() {
        minX = minZ = -30_000_000;
        maxX = maxZ = 30_000_000;
    }

    void putIfAir(int x, int y, int z, BlockState s) {
        if (!in(x, z) || y < 0 || y > 319) return;
        if (level.getBlockState(m.set(x, y, z)).isAir()) level.setBlock(m, s, FLAGS);
    }

    void put(int x, int y, int z, BlockState s) {
        if (!in(x, z) || y < 0 || y > 319) return;
        level.setBlock(m.set(x, y, z), s, FLAGS);
    }

    void put(int x, int y, int z, Block b) {
        put(x, y, z, b.defaultBlockState());
    }

    /** For panes, bars and fences: connects to what's already there, and tells its neighbours. */
    void putU(int x, int y, int z, Block b) {
        if (!in(x, z) || y < 0 || y > 319) return;
        BlockPos p = new BlockPos(x, y, z);
        connectors.add(p);
        BlockState s = Block.updateFromNeighbourShapes(b.defaultBlockState(), level, p);
        level.setBlock(p, s, FLAGS);
    }

    /** Joins a pane, railing or fence to whatever is round it now. */
    void connect(BlockPos p) {
        BlockState st = level.getBlockState(p);
        if (!(st.getBlock() instanceof net.minecraft.world.level.block.IronBarsBlock || st.getBlock() instanceof net.minecraft.world.level.block.FenceBlock)) return;
        BlockState ns = Block.updateFromNeighbourShapes(st, level, p);
        if (ns != st) level.setBlock(p, ns, FLAGS);
    }

    /** After a cell is drawn: join up everything in it, and the connectors along the edges of the cells round it. */
    void connectAll() {
        for (BlockPos p : connectors) connect(p);
        connectors.clear();
        BlockPos.MutableBlockPos q = new BlockPos.MutableBlockPos();
        for (int i = -1; i <= CELL; i++)
            for (int[] band : new int[][]{{60, 74}, {196, 212}})
                for (int y = band[0]; y <= band[1]; y++) {
                    if (i >= 0 && i < CELL) {
                        connect(q.set(minX - 1, y, minZ + i).immutable());
                        connect(q.set(maxX + 1, y, minZ + i).immutable());
                        connect(q.set(minX + i, y, minZ - 1).immutable());
                        connect(q.set(minX + i, y, maxZ + 1).immutable());
                    }
                }
    }

    void air(int x, int y, int z) {
        put(x, y, z, Blocks.AIR.defaultBlockState());
    }

    void box(int x0, int y0, int z0, int x1, int y1, int z1, Block b) {
        box(x0, y0, z0, x1, y1, z1, b.defaultBlockState(), false);
    }

    void box(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s, boolean hollow) {
        for (int x = Math.max(x0, minX); x <= Math.min(x1, maxX); x++)
            for (int z = Math.max(z0, minZ); z <= Math.min(z1, maxZ); z++)
                for (int y = y0; y <= y1; y++) {
                    boolean shell = x == x0 || x == x1 || y == y0 || y == y1 || z == z0 || z == z1;
                    if (!hollow || shell) put(x, y, z, s);
                }
    }

    void hbox(int x0, int y0, int z0, int x1, int y1, int z1, Block b) {
        box(x0, y0, z0, x1, y1, z1, b.defaultBlockState(), true);
    }

    static BlockState stairs(Block b, Direction facing, boolean top) {
        return b.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    /** Tall grass: one block of it (the dream grass is drawn tall already). */
    void tallPlant(int x, int y, int z, Block b) {
        put(x, y, z, DreamBlocks.TALL_GRASS);
    }

    void door(int x, int y, int z, Block b, Direction facing) {
        put(x, y, z, b.defaultBlockState().setValue(DoorBlock.FACING, facing).setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER));
        put(x, y + 1, z, b.defaultBlockState().setValue(DoorBlock.FACING, facing).setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
    }

    /**
     * A small house: 9 wide (x) and 7 deep (z) from (x0, z0), the floor at padY, walls four high, a stepped gable roof. The door gap is
     * in the south face (z0 + 6), black windows front, back and sides.
     */
    void house(int x0, int z0, int padY, Block wall, Block roofStairs, Block roofBlock, Block window) {
        if (!touches(x0 - 1, z0 - 1, x0 + 9, z0 + 7)) return;
        box(x0, padY, z0, x0 + 8, padY, z0 + 6, DreamBlocks.PLASTER_GRAY);
        box(x0, padY + 1, z0, x0 + 8, padY + 5, z0 + 6, wall.defaultBlockState(), true);
        box(x0 + 1, padY + 1, z0 + 1, x0 + 7, padY + 4, z0 + 5, Blocks.AIR);
        // the door gap, windows
        air(x0 + 4, padY + 1, z0 + 6);
        air(x0 + 4, padY + 2, z0 + 6);
        for (int wx : new int[]{x0 + 2, x0 + 6}) {
            put(wx, padY + 2, z0 + 6, window);
            put(wx, padY + 3, z0 + 6, window);
            put(wx, padY + 2, z0, window);
            put(wx, padY + 3, z0, window);
        }
        put(x0, padY + 2, z0 + 3, window);
        put(x0, padY + 3, z0 + 3, window);
        put(x0 + 8, padY + 2, z0 + 3, window);
        put(x0 + 8, padY + 3, z0 + 3, window);
        // the roof, a step at a time, a block of overhang along the eaves
        for (int k = 0; k <= 3; k++) {
            int y = padY + 6 + k;
            for (int x = x0 - 1; x <= x0 + 9; x++) {
                put(x, y - 1 + 0, z0 - 1 + k, stairs(roofStairs, Direction.NORTH, false));
                put(x, y - 1 + 0, z0 + 7 - k, stairs(roofStairs, Direction.SOUTH, false));
            }
            if (k >= 1) for (int z = z0 + k; z <= z0 + 6 - k; z++) {
                put(x0, y - 1, z, wall);
                put(x0 + 8, y - 1, z, wall);
            }
            if (k < 3) for (int z = z0 + k; z <= z0 + 6 - k; z++)
                if (z > z0 + k && z < z0 + 6 - k) for (int x = x0 + 1; x <= x0 + 7; x++) put(x, y - 1, z, Blocks.AIR);
        }
        for (int x = x0 - 1; x <= x0 + 9; x++) put(x, padY + 9, z0 + 3, roofBlock);
    }

    /**
     * A slit: a wall {@code halfWidth * 2 + 1} wide (x) and 3 thick (z) from (x, y, z), with a one-block-wide, three-high gap through the middle
     * of it. Stepping into the gap is how you leave an area. With {@code lantern}, a sea lantern shines at the far end of the gap.
     */
    void slit(int x, int y, int z, int halfWidth, int height, Block wall, boolean lantern) {
        if (!touches(x - halfWidth, z - 1, x + halfWidth, z + 4)) return;
        box(x - halfWidth, y, z, x + halfWidth, y + height - 1, z + 2, wall);
        for (int dy = 0; dy < 3; dy++) for (int dz = 0; dz < 3; dz++) air(x, y + dy, z + dz);
        if (lantern) for (int dy = 0; dy < 3; dy++) put(x, y + dy, z + 3, DreamBlocks.LAMP);
    }
}
