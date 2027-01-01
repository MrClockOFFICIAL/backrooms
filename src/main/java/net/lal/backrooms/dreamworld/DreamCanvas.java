package net.lal.backrooms.dreamworld;

import java.util.Arrays;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * What the Dreamworld is drawn with: one chunk and the ring of blocks round it, held in memory. Every write is clipped to that, so a big
 * thing (a villa, a turbine, a train) is drawn whole by every chunk it touches; the ring is only there so panes and fences know what they
 * join. Given a level instead, it writes straight into it (a sapling growing).
 */
public class DreamCanvas {
    public static final int HIGH = 320, W = 18;
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private final ServerLevel level;
    private final BlockState[] mem;
    public int minX, minZ, maxX, maxZ;
    private final BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();

    public DreamCanvas(ServerLevel level) {
        this.level = level;
        mem = null;
        minX = minZ = -30_000_000;
        maxX = maxZ = 30_000_000;
    }

    public DreamCanvas() {
        level = null;
        mem = new BlockState[W * W * HIGH];
    }

    public void chunk(int x0, int z0) {
        Arrays.fill(mem, AIR);
        minX = x0 - 1;
        minZ = z0 - 1;
        maxX = x0 + 16;
        maxZ = z0 + 16;
    }

    public boolean in(int x, int z) {
        return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
    }

    public boolean touches(int x0, int z0, int x1, int z1) {
        return x1 >= minX && x0 <= maxX && z1 >= minZ && z0 <= maxZ;
    }

    private int at(int x, int y, int z) {
        return ((x - minX) * W + z - minZ) * HIGH + y;
    }

    public BlockState get(int x, int y, int z) {
        if (!in(x, z) || y < 0 || y >= HIGH) return AIR;
        return mem == null ? level.getBlockState(m.set(x, y, z)) : mem[at(x, y, z)];
    }

    public void put(int x, int y, int z, BlockState s) {
        if (!in(x, z) || y < 0 || y >= HIGH) return;
        if (mem == null) level.setBlock(m.set(x, y, z), s, FLAGS);
        else mem[at(x, y, z)] = s;
    }

    public void put(int x, int y, int z, Block b) {
        put(x, y, z, b.defaultBlockState());
    }

    public void putIfAir(int x, int y, int z, BlockState s) {
        if (in(x, z) && get(x, y, z).isAir()) put(x, y, z, s);
    }

    public void air(int x, int y, int z) {
        put(x, y, z, AIR);
    }

    public void box(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        for (int x = Math.max(x0, minX); x <= Math.min(x1, maxX); x++)
            for (int z = Math.max(z0, minZ); z <= Math.min(z1, maxZ); z++)
                for (int y = y0; y <= y1; y++) put(x, y, z, s);
    }

    public void box(int x0, int y0, int z0, int x1, int y1, int z1, Block b) {
        box(x0, y0, z0, x1, y1, z1, b.defaultBlockState());
    }

    public void clear(int x0, int y0, int z0, int x1, int y1, int z1) {
        box(x0, y0, z0, x1, y1, z1, AIR);
    }

    /** Four walls, no floor or ceiling. */
    public void walls(int x0, int y0, int z0, int x1, int y1, int z1, Block b) {
        box(x0, y0, z0, x1, y1, z0, b);
        box(x0, y0, z1, x1, y1, z1, b);
        box(x0, y0, z0, x0, y1, z1, b);
        box(x1, y0, z0, x1, y1, z1, b);
    }

    public static BlockState stairs(Block b, Direction facing, boolean top) {
        return b.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    public static BlockState slab(Block b, boolean top) {
        return b.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM);
    }

    public static BlockState facing(Block b, Direction d) {
        return b.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, d);
    }

    public void door(int x, int y, int z, Block b, Direction facing) {
        BlockState s = b.defaultBlockState().setValue(DoorBlock.FACING, facing);
        put(x, y, z, s.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER));
        put(x, y + 1, z, s.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
    }

    /** Panes, railings and fences joined to what stands beside them, all through the chunk. */
    public void connect() {
        for (int x = minX + 1; x < maxX; x++)
            for (int z = minZ + 1; z < maxZ; z++)
                for (int y = 0; y < HIGH; y++) {
                    BlockState s = mem[at(x, y, z)];
                    if (!(s.getBlock() instanceof IronBarsBlock || s.getBlock() instanceof FenceBlock)) continue;
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        BlockState n = mem[at(x + d.getStepX(), y, z + d.getStepZ())];
                        boolean full = n.isFaceSturdy(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, d.getOpposite());
                        boolean j = s.getBlock() instanceof IronBarsBlock p ? p.attachsTo(n, full) || n.getBlock() == DreamBlocks.GLASS : ((FenceBlock) s.getBlock()).connectsTo(n, full, d.getOpposite());
                        s = s.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(d), j);
                    }
                    mem[at(x, y, z)] = s;
                }
    }

    /** Hands the sixteen blocks of height from {@code y0} over to a chunk section. */
    public void into(LevelChunkSection q, int y0) {
        for (int x = 0; x < 16; x++)
            for (int z = 0; z < 16; z++) {
                int i = ((x + 1) * W + z + 1) * HIGH + y0;
                for (int y = 0; y < 16; y++) {
                    BlockState s = mem[i + y];
                    if (s != AIR) q.setBlockState(x, y, z, s, false);
                }
            }
    }

    // ------------------------------------------------------------------ slits

    /** The gap itself in a wall that's already there, and behind it a glimpse of where it goes. */
    void slit(DreamLayout.Slit s, int x, int y, int z, Block slit, Block shell) {
        if (!touches(x - 2, z - 7, x + 2, z + 7)) return;
        for (int dy = 0; dy < 3; dy++) put(x, y + dy, z, facing(slit, Direction.NORTH));
        for (int k = 1; k <= 6; k++) {
            int zz = z + k * s.dir();
            box(x - 2, y - 1, zz, x + 2, y + 3, zz, shell);
            if (k == 6) continue;
            clear(x - 1, y, zz, x + 1, y + 2, zz);
            glimpse(s.to(), x, y, zz, k);
        }
    }

    private void glimpse(int to, int x, int y, int z, int k) {
        boolean end = k == 5;
        switch (to) {
            case DreamLayout.CORRIDOR -> {
                for (int dx = -1; dx <= 1; dx++) {
                    put(x + dx, y - 1, z, DreamBlocks.GRASS);
                    if (k > 1) put(x + dx, y, z, (k + dx & 1) == 0 ? DreamBlocks.CORNFLOWER : DreamBlocks.TALL_GRASS);
                }
                box(x - 2, y, z, x - 2, y + 2, z, DreamBlocks.BEAM);
                put(x + 1, y + 3, z, DreamBlocks.DARK_BOARDS);
            }
            case DreamLayout.ROOM -> {
                box(x - 1, y - 1, z, x + 1, y - 1, z, DreamBlocks.OAK_FLOOR);
                box(x - 2, y, z, x - 2, y + 2, z, DreamBlocks.OAK_PANEL);
                box(x + 2, y, z, x + 2, y + 2, z, DreamBlocks.OAK_PANEL);
                box(x - 1, y + 3, z, x + 1, y + 3, z, DreamBlocks.DARK_BOARDS);
            }
            case DreamLayout.POPPY -> {
                box(x - 1, y - 1, z, x + 1, y - 1, z, DreamBlocks.GRASS);
                if (k > 1) for (int dx = -1; dx <= 1; dx++) put(x + dx, y, z, (k + dx) % 3 == 0 ? DreamBlocks.PALE_GRASS : DreamBlocks.POPPY);
            }
            case DreamLayout.SKYHALL -> {
                box(x - 1, y - 1, z, x + 1, y - 1, z, DreamBlocks.CARPET);
                for (int s : new int[]{-2, 2}) {
                    put(x + s, y, z, DreamBlocks.WAINSCOT);
                    box(x + s, y + 1, z, x + s, y + 2, z, DreamBlocks.WALLPAPER);
                }
            }
            case DreamLayout.CLASS -> {
                box(x - 1, y - 1, z, x + 1, y - 1, z, DreamBlocks.CLASS_FLOOR);
                for (int s : new int[]{-2, 2}) box(x + s, y, z, x + s, y + 2, z, DreamBlocks.PLASTER_CREAM);
                if (k > 1 && k < 5) put(x + (k & 1) * 2 - 1, y + 2, z, (k & 1) == 0 ? DreamBlocks.STARS_YELLOW : DreamBlocks.STARS_BLUE);
            }
            case DreamLayout.GLASS -> {
                put(x, y - 1, z, DreamBlocks.FLOOR_GRAY);
                for (int s : new int[]{-1, 1}) {
                    put(x + s, y - 1, z, DreamBlocks.GRASS);
                    if (k > 1) put(x + s, y, z, s < 0 ? DreamBlocks.CORNFLOWER : DreamBlocks.WILDFLOWER);
                }
            }
            case DreamLayout.MOON -> {
                put(x, y - 1, z, DreamBlocks.FLOOR_GRAY);
                for (int s : new int[]{-1, 1}) {
                    put(x + s, y - 1, z, DreamBlocks.MOON_TURF);
                    if (k > 1) put(x + s, y, z, (k + s & 2) == 0 ? DreamBlocks.MOONFLOWER : DreamBlocks.WHITE_GRASS);
                }
            }
            case DreamLayout.BEACH -> box(x - 1, y - 1, z, x + 1, y - 1, z, DreamBlocks.SAND);
            case DreamLayout.RAIL, DreamLayout.STAIRS -> box(x - 1, y - 1, z, x + 1, y - 1, z, DreamBlocks.PLASTER);
            case DreamLayout.SKY -> box(x - 1, y - 1, z, x + 1, y - 1, z, DreamBlocks.FLOOR_GRAY);
            default -> {
                box(x - 1, y - 1, z, x + 1, y - 1, z, DreamBlocks.GRASS);
                if (k > 1) for (int dx = -1; dx <= 1; dx++) if ((k * 7 + dx * 3) % 4 != 0) put(x + dx, y, z, to == DreamLayout.HILLS || to == DreamLayout.LONELY ? DreamBlocks.SHORT_GRASS : DreamBlocks.TALL_GRASS);
            }
        }
        if (end) box(x - 1, y, z, x + 1, y + 2, z, DreamBlocks.LAMP);
    }
}
