package net.lal.backrooms.level94;

import net.lal.backrooms.dreamworld.DreamCanvas;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** What Motion's chunks are drawn on, and {@link Frame}: a house's own directions, so it can be drawn once and stand any way round. */
final class MotionCanvas extends DreamCanvas {
    /** The land under this chunk. */
    MotionPlan.Near near;

    static BlockState layer(Block b, int n) { return b.defaultBlockState().setValue(MotionBlocks.Layer.LAYERS, n); }

    /** Level ground under something that stands here: filled up to a whole block below {@code y}, nothing above. */
    void seat(int x, int y, int z, BlockState under) {
        if (!in(x, z)) return;
        put(x, y - 1, z, under);
        for (int d = 2; d < 8 && !get(x, y - d, z).isCollisionShapeFullBlock(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, net.minecraft.core.BlockPos.ZERO); d++) put(x, y - d, z, under);
        if (get(x, y, z).getBlock() instanceof MotionBlocks.Layer || get(x, y, z).getBlock() instanceof MotionBlocks.Tuft) air(x, y, z);
        if (get(x, y + 1, z).getBlock() instanceof MotionBlocks.Tuft) air(x, y + 1, z);
    }

    Frame frame(int x, int y, int z, Direction face, boolean mirror) { return new Frame(x, y, z, face, mirror); }

    /**
     * Local directions: north is the front, the way the thing faces; {@code u} runs to its east, {@code v} into it, from the middle.
     * Mirrored, east and west change places.
     */
    final class Frame {
        final int x, y, z;
        final Direction face;
        final boolean mirror;

        Frame(int x, int y, int z, Direction face, boolean mirror) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.face = face;
            this.mirror = mirror;
        }

        Direction dir(Direction d) {
            if (d.getAxis().isVertical()) return d;
            if (mirror && d.getAxis() == Direction.Axis.X) d = d.getOpposite();
            for (Direction k = Direction.NORTH; k != face; k = k.getClockWise()) d = d.getClockWise();
            return d;
        }

        int wx(int u, int v) {
            Direction e = dir(Direction.EAST), s = dir(Direction.SOUTH);
            return x + e.getStepX() * u + s.getStepX() * v;
        }

        int wz(int u, int v) {
            Direction e = dir(Direction.EAST), s = dir(Direction.SOUTH);
            return z + e.getStepZ() * u + s.getStepZ() * v;
        }

        void set(int u, int dy, int v, BlockState s) { put(wx(u, v), y + dy, wz(u, v), s); }

        void set(int u, int dy, int v, Block b) { set(u, dy, v, b.defaultBlockState()); }

        BlockState at(int u, int dy, int v) { return get(wx(u, v), y + dy, wz(u, v)); }

        void air(int u, int dy, int v) { MotionCanvas.this.air(wx(u, v), y + dy, wz(u, v)); }

        void box(int u0, int y0, int v0, int u1, int y1, int v1, BlockState s) {
            int ax = wx(u0, v0), az = wz(u0, v0), bx = wx(u1, v1), bz = wz(u1, v1);
            MotionCanvas.this.box(Math.min(ax, bx), y + y0, Math.min(az, bz), Math.max(ax, bx), y + y1, Math.max(az, bz), s);
        }

        void box(int u0, int y0, int v0, int u1, int y1, int v1, Block b) { box(u0, y0, v0, u1, y1, v1, b.defaultBlockState()); }

        void clear(int u0, int y0, int v0, int u1, int y1, int v1) { box(u0, y0, v0, u1, y1, v1, net.minecraft.world.level.block.Blocks.AIR); }

        /** A thing that faces a way (local). */
        void put_(int u, int dy, int v, Block b, Direction f) { set(u, dy, v, b.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, dir(f))); }

        /** The same, if there's nothing there yet. */
        void thing(int u, int dy, int v, Block b, Direction f) { if (at(u, dy, v).isAir()) put_(u, dy, v, b, f); }

        void stairs(int u, int dy, int v, Block b, Direction up) { set(u, dy, v, b.defaultBlockState().setValue(StairBlock.FACING, dir(up))); }

        void door(int u, int dy, int v, Block b, Direction f, boolean left) {
            BlockState s = b.defaultBlockState().setValue(DoorBlock.FACING, dir(f)).setValue(DoorBlock.HINGE, left != mirror ? DoorHingeSide.LEFT : DoorHingeSide.RIGHT);
            set(u, dy, v, s.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER));
            set(u, dy + 1, v, s.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
        }

        void window(int u, int dy, int v, Direction f) {
            BlockState s = MotionBlocks.WINDOW.defaultBlockState().setValue(DecorBlock.FACING, dir(f));
            set(u, dy, v, s);
            set(u, dy + 1, v, s.setValue(MotionBlocks.Window.HALF, DoubleBlockHalf.UPPER));
        }

        /** Clapboard at an outer corner, whose faces look these ways. */
        void corner(int u, int dy, int v, Block b, Direction a, Direction c) { set(u, dy, v, b.defaultBlockState().setValue(MotionBlocks.Siding.CORNER, MotionBlocks.Corner.of(dir(a), dir(c)))); }

        /** A piece of roof, uphill that way; {@code open} is the way its open end looks, if it has one. */
        void slope(int u, int dy, int v, Block b, Direction up, Direction open, int boards) {
            Direction d = dir(up);
            MotionBlocks.Edge e = open == null ? MotionBlocks.Edge.NONE : dir(open) == d.getCounterClockWise() ? MotionBlocks.Edge.LEFT : MotionBlocks.Edge.RIGHT;
            BlockState s = b.defaultBlockState().setValue(DecorBlock.FACING, d);
            if (s.getBlock() instanceof MotionBlocks.Slope k) s = s.setValue(k.edge(), e).setValue(MotionBlocks.Slope.BOARDS, boards);
            set(u, dy, v, s);
        }
    }
}
