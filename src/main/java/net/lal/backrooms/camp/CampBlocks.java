package net.lal.backrooms.camp;

import static net.lal.backrooms.BackroomsMod.register;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * What people who got lost in the backrooms build with: eight scavenged materials, each as a full block, a
 * slab, a vertical slab and a thin slab (a sheet two pixels thick, on any face). Unlike the backrooms
 * themselves, all of it can be broken and picked up, and placed again. Cloth and tarp also come as tent
 * slopes and ridges (a 45-degree sheet), and there are lashed poles to frame them with (tools/make_camp.py).
 */
public final class CampBlocks {
    private CampBlocks() {}

    public enum Mat {
        PLYWOOD("camp_plywood", "Plywood", MapColor.WOOD, BlockSoundSets.WOOD, 1.0f),
        CLOTH("camp_cloth", "Grey Cloth", MapColor.COLOR_LIGHT_GRAY, BlockSoundSets.WOOL, 0.5f),
        TARP("camp_tarp", "Blue Tarp", MapColor.COLOR_BLUE, BlockSoundSets.WOOL, 0.5f),
        CARDBOARD("camp_cardboard", "Cardboard", MapColor.SAND, BlockSoundSets.WOOL, 0.3f),
        SCRAP("camp_scrap_metal", "Corrugated Scrap", MapColor.METAL, BlockSoundSets.METAL, 1.5f),
        PALLET("camp_pallet", "Pallet Boards", MapColor.WOOD, BlockSoundSets.WOOD, 0.9f),
        CARPET("camp_carpet_scrap", "Carpet Scraps", MapColor.SAND, BlockSoundSets.WOOL, 0.4f),
        PATCHWORK("camp_patchwork", "Taped Patchwork", MapColor.COLOR_GRAY, BlockSoundSets.WOOL, 0.5f);

        public final String id, title;
        final MapColor color;
        final net.minecraft.resources.ResourceKey<net.minecraft.world.level.block.sounds.BlockSoundSet> sound;
        final float strength;

        Mat(String id, String title, MapColor color, net.minecraft.resources.ResourceKey<net.minecraft.world.level.block.sounds.BlockSoundSet> sound, float strength) {
            this.id = id;
            this.title = title;
            this.color = color;
            this.sound = sound;
            this.strength = strength;
        }

        BlockBehaviour.Properties props() {
            return BlockBehaviour.Properties.of().mapColor(color).sound(sound).strength(strength, strength * 3);
        }
    }

    /** A shape given as boxes in pixels for a block facing north, turned to face d (the same way DecorBlock turns). */
    static VoxelShape turn(Direction d, double[]... boxes) {
        VoxelShape s = Shapes.empty();
        for (double[] b : boxes) {
            double x0 = b[0], y0 = b[1], z0 = b[2], x1 = b[3], y1 = b[4], z1 = b[5];
            VoxelShape t = switch (d) {
                case SOUTH -> Block.box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0);
                case EAST -> Block.box(16 - z1, y0, x0, 16 - z0, y1, x1);
                case WEST -> Block.box(z0, y0, 16 - x1, z1, y1, 16 - x0);
                default -> Block.box(x0, y0, z0, x1, y1, z1);
            };
            s = Shapes.or(s, t);
        }
        return s;
    }

    public static Map<Direction, VoxelShape> turned(double[]... boxes) {
        Map<Direction, VoxelShape> m = new EnumMap<>(Direction.class);
        for (Direction d : Direction.Plane.HORIZONTAL) m.put(d, turn(d, boxes));
        return m;
    }

    /** Half a block thick, standing up against one side (the side it faces away from). */
    public static class VerticalSlab extends HorizontalDirectionalBlock {
        private static final Map<Direction, VoxelShape> SHAPES = turned(new double[]{0, 0, 0, 16, 16, 8});

        public VerticalSlab(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        /** FACING is the side it's flat against: the face you clicked, or else the far side of the block from you. */
        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            Direction c = ctx.getClickedFace();
            return defaultBlockState().setValue(FACING, c.getAxis().isHorizontal() ? c.getOpposite() : ctx.getHorizontalDirection());
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPES.get(s.getValue(FACING));
        }
    }

    /** A sheet two pixels thick, flat against any face: a floor mat, a wall panel, a ceiling sheet. */
    public static class ThinSlab extends DirectionalBlock {
        private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

        static {
            SHAPES.put(Direction.DOWN, Block.box(0, 0, 0, 16, 2, 16));
            SHAPES.put(Direction.UP, Block.box(0, 14, 0, 16, 16, 16));
            SHAPES.put(Direction.NORTH, Block.box(0, 0, 0, 16, 16, 2));
            SHAPES.put(Direction.SOUTH, Block.box(0, 0, 14, 16, 16, 16));
            SHAPES.put(Direction.WEST, Block.box(0, 0, 0, 2, 16, 16));
            SHAPES.put(Direction.EAST, Block.box(14, 0, 0, 16, 16, 16));
        }

        public ThinSlab(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.DOWN));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getClickedFace().getOpposite());
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPES.get(s.getValue(FACING));
        }
    }

    /**
     * A sheet pitched at 45 degrees, rising toward the way it faces: a tent's side (or, as a lashed pole, the
     * pole along a tent's end). Stacked one up and one over, they make a long straight slope.
     */
    public static class Slope extends HorizontalDirectionalBlock {
        private static final Map<Direction, VoxelShape> SHAPES = turned(
                new double[]{0, 0, 12, 16, 4, 16}, new double[]{0, 4, 8, 16, 8, 12}, new double[]{0, 8, 4, 16, 12, 8}, new double[]{0, 12, 0, 16, 16, 4});

        public Slope(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        /** It rises away from you. */
        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection());
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPES.get(s.getValue(FACING));
        }
    }

    /** The top of a tent: two sheets meeting at a ridge, along an axis; for poles, two poles crossed over it. */
    public static class Ridge extends Block {
        public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
        private static final VoxelShape X = Shapes.or(Block.box(0, 0, 0, 16, 4, 4), Block.box(0, 0, 12, 16, 4, 16), Block.box(0, 4, 4, 16, 10, 12));
        private static final VoxelShape Z = Shapes.or(Block.box(0, 0, 0, 4, 4, 16), Block.box(12, 0, 0, 16, 4, 16), Block.box(4, 4, 0, 12, 10, 16));

        public Ridge(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Z));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(AXIS);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(AXIS, ctx.getHorizontalDirection().getAxis());
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return s.getValue(AXIS) == Direction.Axis.X ? X : Z;
        }

        @Override
        protected BlockState rotate(BlockState s, net.minecraft.world.level.block.Rotation r) {
            return r == net.minecraft.world.level.block.Rotation.CLOCKWISE_90 || r == net.minecraft.world.level.block.Rotation.COUNTERCLOCKWISE_90
                    ? s.setValue(AXIS, s.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X) : s;
        }
    }

    /** A pole, lashed with rope at the joins: up, or lying along x or z. */
    public static class Pole extends RotatedPillarBlock {
        private static final VoxelShape Y = Block.box(6, 0, 6, 10, 16, 10), X = Block.box(0, 6, 6, 16, 10, 10), Z = Block.box(6, 6, 0, 10, 10, 16);

        public Pole(BlockBehaviour.Properties p) {
            super(p);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return switch (s.getValue(AXIS)) {
                case X -> X;
                case Z -> Z;
                default -> Y;
            };
        }
    }

    /** Each material's four shapes: full, slab, vertical slab, thin slab. */
    public static final Map<Mat, Block[]> SETS = new EnumMap<>(Mat.class);
    public static final List<Block> ALL = new ArrayList<>();

    static {
        for (Mat m : Mat.values()) {
            Block full = register(m.id, Block::new, m.props());
            Block slab = register(m.id + "_slab", SlabBlock::new, m.props());
            Block vert = register(m.id + "_vertical_slab", VerticalSlab::new, m.props());
            Block thin = register(m.id + "_thin_slab", ThinSlab::new, m.props().noOcclusion());
            SETS.put(m, new Block[]{full, slab, vert, thin});
            ALL.addAll(List.of(full, slab, vert, thin));
        }
    }

    public static Block full(Mat m) {
        return SETS.get(m)[0];
    }

    public static Block slab(Mat m) {
        return SETS.get(m)[1];
    }

    public static Block vertical(Mat m) {
        return SETS.get(m)[2];
    }

    public static Block thin(Mat m) {
        return SETS.get(m)[3];
    }

    public static final Block CLOTH_SLOPE = register("camp_cloth_slope", Slope::new, Mat.CLOTH.props().noOcclusion());
    public static final Block TARP_SLOPE = register("camp_tarp_slope", Slope::new, Mat.TARP.props().noOcclusion());
    public static final Block CLOTH_RIDGE = register("camp_cloth_ridge", Ridge::new, Mat.CLOTH.props().noOcclusion());
    public static final Block TARP_RIDGE = register("camp_tarp_ridge", Ridge::new, Mat.TARP.props().noOcclusion());
    public static final Block POLE = register("camp_lashed_pole", Pole::new, Mat.PALLET.props().noOcclusion());
    public static final Block POLE_SLOPE = register("camp_lashed_pole_slope", Slope::new, Mat.PALLET.props().noOcclusion());
    public static final Block POLE_CROSS = register("camp_lashed_pole_cross", Ridge::new, Mat.PALLET.props().noOcclusion());

    static {
        ALL.addAll(List.of(CLOTH_SLOPE, TARP_SLOPE, CLOTH_RIDGE, TARP_RIDGE, POLE, POLE_SLOPE, POLE_CROSS));
    }

    /** Whether this is one of the camp-building blocks (so a camp builder knows not to build over another camp). */
    public static boolean isCampBlock(BlockState s) {
        return ALL.contains(s.getBlock());
    }

    public static void init() {}
}
