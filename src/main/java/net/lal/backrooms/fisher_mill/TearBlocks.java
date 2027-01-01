package net.lal.backrooms.fisher_mill;

import java.util.List;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** What a wall that's been ripped open is made of (drawn by tools/make_tear.py). */
public final class TearBlocks {
    private TearBlocks() {}

    /** Which bit of the hole's edge: 0 to 3 up its left side (seen from inside the wall: west, or north in the mill), 4 to 6 along the top, 7 to 10 up the other side. */
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 10);
    /** 0 to 15: Level 0's wallpapers, as in {@link BackroomsMod#WALLPAPERS}. 16 to 19: Pipe Dreams' concrete, plaster, brick and warm paint. 20: the wall's other leaf, from behind. */
    public static final IntegerProperty WALL = IntegerProperty.create("wall", 0, 20);
    public static final int INNER = 20;
    public static final IntegerProperty ALT = IntegerProperty.create("alt", 0, 1), V = IntegerProperty.create("v", 0, 2), KIND = IntegerProperty.create("kind", 0, 8);
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** The kinds of {@link #BIT}. */
    public static final int PLASTER_BITS = 0, LATH_BITS = 1, BRICK_BITS = 2, PAPER_BITS = 3, HEAP = 4, STUD = 5, STUD_ABOVE = 6, PIPE = 7, BOARD = 8;

    /** The shape of each part, facing north: roughly where what's left of the wall is. */
    private static final VoxelShape[] SHAPE = new VoxelShape[11], SHAPE_EAST = new VoxelShape[11];

    static {
        for (int k = 0; k < 11; k++) {
            VoxelShape s = Shapes.empty();
            if (k < 4) s = Shapes.or(s, Block.box(0, 0, 0, 8, 16, 16));
            if (k > 6) s = Shapes.or(s, Block.box(8, 0, 0, 16, 16, 16));
            if (k >= 3 && k <= 6 || k == 10) s = Shapes.or(s, Block.box(0, 10, 0, 16, 16, 16));
            SHAPE[k] = s;
            VoxelShape[] t = {Shapes.empty()};
            s.forAllBoxes((x, y, z, X, Y, Z) -> t[0] = Shapes.or(t[0], Shapes.box(1 - Z, y, x, 1 - z, Y, X)));
            SHAPE_EAST[k] = t[0];
        }
    }

    public static final Block TORN_WALL = BackroomsMod.register("torn_wall", Torn::new, BackroomsMod.indestructible(MapColor.SAND, SoundType.WOOD).noOcclusion());
    public static final Block MILL_TORN_WALL = BackroomsMod.register("mill_torn_wall", MillTorn::new, BackroomsMod.indestructible(MapColor.COLOR_LIGHT_GRAY, SoundType.STONE).noOcclusion());
    public static final Block LATH = BackroomsMod.register("tear_lath", Plain::new, BackroomsMod.indestructible(MapColor.WOOD, SoundType.WOOD));
    public static final Block PLASTER = BackroomsMod.register("tear_plaster", Plain::new, BackroomsMod.indestructible(MapColor.SAND, SoundType.STONE));
    public static final Block CAVE = BackroomsMod.register("tear_cave", Plain::new, BackroomsMod.indestructible(MapColor.COLOR_RED, SoundType.GRAVEL));
    public static final Block BIT = BackroomsMod.register("tear_bit", Bit::new, BackroomsMod.indestructible(MapColor.SAND, SoundType.GRAVEL).noOcclusion());
    public static final List<Block> ALL = List.of(TORN_WALL, MILL_TORN_WALL, LATH, PLASTER, CAVE, BIT);

    public static void init() {}

    public static class Torn extends Block {
        public Torn(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(PART, 1).setValue(WALL, 0).setValue(ALT, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(PART, WALL, ALT); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE[s.getValue(PART)]; }
    }

    public static class MillTorn extends Block {
        public MillTorn(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.EAST).setValue(PART, 1).setValue(ALT, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, PART, ALT); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return (s.getValue(FACING).getAxis() == Direction.Axis.X ? SHAPE_EAST : SHAPE)[s.getValue(PART)]; }
    }

    public static class Plain extends Block {
        public Plain(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(V, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(V); }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(V, c.getLevel().getRandom().nextInt(3)); }
    }

    /** Something lying about, or sticking out. Only a stud is in your way. */
    public static class Bit extends Block {
        private static final VoxelShape FLAT = Block.box(0, 0, 0, 16, 2, 16), UP = Block.box(6, 0, 5, 10, 16, 11), WHOLE = Block.box(1, 0, 1, 15, 14, 15);

        public Bit(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(KIND, HEAP));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, KIND); }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite()).setValue(KIND, c.getLevel().getRandom().nextInt(9)); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { int k = s.getValue(KIND); return k < HEAP ? FLAT : k == STUD || k == STUD_ABOVE ? UP : WHOLE; }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(KIND) == STUD ? UP : Shapes.empty(); }
    }
}
