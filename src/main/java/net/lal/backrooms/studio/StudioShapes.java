package net.lal.backrooms.studio;

import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The Studio redesign's shaped blocks: the half-height partitions, the windows that show nothing, the lit niche, and the flat things on walls. */
public final class StudioShapes {
    private StudioShapes() {}

    /** A box given for a block that faces north, turned to face {@code f}. */
    static VoxelShape turned(Direction f, double x1, double y1, double z1, double x2, double y2, double z2) {
        return switch (f) {
            case SOUTH -> Block.box(16 - x2, y1, 16 - z2, 16 - x1, y2, 16 - z1);
            case EAST -> Block.box(16 - z2, y1, x1, 16 - z1, y2, x2);
            case WEST -> Block.box(z1, y1, 16 - x2, z2, y2, 16 - x1);
            default -> Block.box(x1, y1, z1, x2, y2, z2);
        };
    }

    /** A white partition, six pixels thick, that joins the partitions and walls beside it. CAP: the top piece, half a block high with a wooden cap. */
    public static class Partition extends Block {
        public static final BooleanProperty N = BlockStateProperties.NORTH, E = BlockStateProperties.EAST, S = BlockStateProperties.SOUTH, W = BlockStateProperties.WEST;
        private static final Map<Direction, BooleanProperty> SIDE = Map.of(Direction.NORTH, N, Direction.EAST, E, Direction.SOUTH, S, Direction.WEST, W);
        private final VoxelShape[] shapes = new VoxelShape[16];

        public Partition(BlockBehaviour.Properties p, boolean cap) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(N, false).setValue(E, false).setValue(S, false).setValue(W, false));
            double top = cap ? 8 : 16;
            for (int k = 0; k < 16; k++) {
                VoxelShape s = Block.box(5, 0, 5, 11, top, 11);
                for (Direction d : Direction.Plane.HORIZONTAL) if ((k >> d.get2DDataValue() & 1) == 1) s = Shapes.or(s, turned(d, 5, 0, 0, 11, top, 5));
                shapes[k] = s.optimize();
            }
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(N, E, S, W);
        }

        private static boolean joins(BlockGetter l, BlockPos p, Direction d) {
            BlockPos q = p.relative(d);
            BlockState s = l.getBlockState(q);
            return s.getBlock() instanceof Partition || s.isFaceSturdy(l, q, d.getOpposite());
        }

        /** The partition joined to whatever is round it now (the builder places it without neighbour updates). */
        public BlockState joined(BlockGetter l, BlockPos p) {
            BlockState s = defaultBlockState();
            for (Direction d : Direction.Plane.HORIZONTAL) s = s.setValue(SIDE.get(d), joins(l, p, d));
            return s;
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            return joined(c.getLevel(), c.getClickedPos());
        }

        @Override
        protected BlockState updateShape(BlockState s, LevelReader l, ScheduledTickAccess t, BlockPos p, Direction d, BlockPos np, BlockState ns, RandomSource r) {
            return d.getAxis().isHorizontal() ? s.setValue(SIDE.get(d), joins(l, p, d)) : s;
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            int k = 0;
            for (Direction d : Direction.Plane.HORIZONTAL) if (s.getValue(SIDE.get(d))) k |= 1 << d.get2DDataValue();
            return shapes[k];
        }
    }

    /** Something set into a wall whose front is FACING: a window with nothing behind it, or (HALF-less) the niche. {@code depth}: how far back its face is, in pixels. */
    public static class Inset extends StudioBlocks.Facing {
        private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

        public Inset(BlockBehaviour.Properties p, double depth) {
            super(p);
            for (Direction d : Direction.Plane.HORIZONTAL) shapes.put(d, turned(d, 0, 0, depth, 16, 16, 16));
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return shapes.get(s.getValue(FACING));
        }
    }

    /** A thin thing on a wall, its front FACING the room (the wall is behind it). No collision. */
    public static class Flat extends StudioBlocks.Facing {
        private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

        public Flat(BlockBehaviour.Properties p, double x1, double y1, double x2, double y2, double thick) {
            super(p);
            for (Direction d : Direction.Plane.HORIZONTAL) shapes.put(d, turned(d, x1, y1, 16 - thick, x2, y2, 16));
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            Direction f = c.getClickedFace().getAxis().isHorizontal() ? c.getClickedFace() : c.getHorizontalDirection().getOpposite();
            return defaultBlockState().setValue(FACING, f);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return shapes.get(s.getValue(FACING));
        }
    }

    /** How a piece of conduit runs, seen from the room: left and right are the viewer's. */
    public enum Run implements StringRepresentable {
        VERTICAL, HORIZONTAL, UP_LEFT, UP_RIGHT, DOWN_LEFT, DOWN_RIGHT;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    /** Thin painted conduit along a wall. */
    public static class Conduit extends Flat {
        public static final EnumProperty<Run> RUN = EnumProperty.create("run", Run.class);

        public Conduit(BlockBehaviour.Properties p) {
            super(p, 0, 0, 16, 16, 2);
            registerDefaultState(defaultBlockState().setValue(RUN, Run.VERTICAL));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(RUN);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) {
            BlockState s = super.getStateForPlacement(c);
            Direction side = s.getValue(FACING).getClockWise();
            boolean across = c.getLevel().getBlockState(c.getClickedPos().relative(side)).is(this) || c.getLevel().getBlockState(c.getClickedPos().relative(side.getOpposite())).is(this);
            return s.setValue(RUN, across ? Run.HORIZONTAL : Run.VERTICAL);
        }
    }
}
