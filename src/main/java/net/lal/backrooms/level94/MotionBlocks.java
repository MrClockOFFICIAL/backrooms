package net.lal.backrooms.level94;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Motion's blocks since the remodel of 27 Dec 2026 (tools/make_motion_remodel.py). */
public final class MotionBlocks {
    private MotionBlocks() {}

    public static final List<Block> ALL = new ArrayList<>();

    private static <T extends Block> Block add(String name, Function<BlockBehaviour.Properties, T> f, BlockBehaviour.Properties p) {
        Block b = register(name, f::apply, p);
        ALL.add(b);
        return b;
    }

    private static Block cube(String name, MapColor c, SoundType s) { return add(name, Block::new, indestructible(c, s)); }

    private static Block decor(String name, MapColor c, SoundType s, double x0, double y0, double z0, double x1, double y1, double z1) {
        return add(name, p -> new DecorBlock(p, x0, y0, z0, x1, y1, z1), indestructible(c, s).noOcclusion());
    }

    // ------------------------------------------------------------------ the ground, in eighths of a block

    /** Ground, from an eighth of a block thick to a whole one: what makes the hills smooth. */
    public static class Layer extends Block {
        public static final IntegerProperty LAYERS = BlockStateProperties.LAYERS;
        private static final VoxelShape[] SHAPES = new VoxelShape[9];
        static { for (int i = 1; i <= 8; i++) SHAPES[i] = Block.box(0, 0, 0, 16, i * 2, 16); }

        public Layer(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(LAYERS, 8));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(LAYERS); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPES[s.getValue(LAYERS)]; }

        @Override
        protected boolean useShapeForLightOcclusion(BlockState s) { return true; }
    }

    /** Turf, in six tones from deep green to dry gold. */
    public static final class Turf extends Layer {
        public static final int TONES = 6;
        public static final IntegerProperty TONE = IntegerProperty.create("tone", 0, TONES - 1);

        public Turf(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(defaultBlockState().setValue(TONE, 1));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(LAYERS, TONE); }
    }

    /** The castle's mountain: thin layers of glass, clearer the farther you are from it (see {@link MountainFade}). */
    public static final class Glass extends TransparentBlock {
        public static final IntegerProperty LAYERS = BlockStateProperties.LAYERS, STAGE = MountainBlock.STAGE;

        public Glass(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(LAYERS, 8).setValue(STAGE, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(LAYERS, STAGE); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Layer.SHAPES[s.getValue(LAYERS)]; }
    }

    public static final Block TURF = add("motion_turf", Turf::new, indestructible(MapColor.GRASS, SoundType.GRASS));
    public static final Block ROAD = add("motion_road", Layer::new, indestructible(MapColor.STONE, SoundType.STONE));
    public static final Block KERB = add("motion_kerb", Layer::new, indestructible(MapColor.SNOW, SoundType.STONE));
    public static final Block PATH = add("motion_path", Layer::new, indestructible(MapColor.SAND, SoundType.GRAVEL));
    public static final Block PAVING = add("motion_paving", Layer::new, indestructible(MapColor.SAND, SoundType.STONE));
    public static final Block GLASS = add("motion_glass", Glass::new, indestructible(MapColor.COLOR_LIGHT_BLUE, SoundType.GLASS).noOcclusion());

    /** Grass and flowers standing on the turf, let down by however many eighths the ground is short of a whole block. */
    public static final class Tuft extends Block {
        public static final IntegerProperty SINK = IntegerProperty.create("sink", 0, 7);
        private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 5, 14);

        public Tuft(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(SINK, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(SINK); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
    }

    private static Block tuft(String n, MapColor c) {
        return add(n, Tuft::new, BlockBehaviour.Properties.of().mapColor(c).sound(SoundType.GRASS).noCollision().instabreak().replaceable().noLootTable()
                .pushReaction(net.minecraft.world.level.material.PushReaction.POPPED));
    }

    public static final Block TUFT = tuft("motion_tuft", MapColor.PLANT), DRY_TUFT = tuft("motion_dry_tuft", MapColor.SAND), DAISIES = tuft("motion_daisies", MapColor.PLANT);

    // ------------------------------------------------------------------ houses

    public enum Corner implements StringRepresentable {
        NONE, NW, NE, SE, SW;

        @Override
        public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }

        /** The corner whose two outer faces look these ways. */
        public static Corner of(Direction a, Direction b) {
            boolean n = a == Direction.NORTH || b == Direction.NORTH, w = a == Direction.WEST || b == Direction.WEST;
            return n ? w ? NW : NE : w ? SW : SE;
        }
    }

    /** Clapboard, with a white board down its outer corner where the house has one. */
    public static final class Siding extends Block {
        public static final EnumProperty<Corner> CORNER = EnumProperty.create("corner", Corner.class);

        public Siding(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(CORNER, Corner.NONE));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(CORNER); }
    }

    /** The top of a roof, where two slopes meet: they climb from the way it faces, and from behind. */
    public static final class Ridge extends DecorBlock {
        private static final VoxelShape[] SHAPES = new VoxelShape[4];
        static {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                VoxelShape v = Shapes.empty();
                for (int k = 0; k < 4; k++) v = Shapes.or(v, d.getAxis() == Direction.Axis.Z ? Block.box(0, k * 2, k * 2, 16, k * 2 + 2, 16 - k * 2) : Block.box(k * 2, k * 2, 0, 16 - k * 2, k * 2 + 2, 16));
                SHAPES[d.get2DDataValue()] = v.optimize();
            }
        }

        public Ridge(BlockBehaviour.Properties p) {
            super(p, 0, 0, 0, 16, 16, 16);
            registerDefaultState(defaultBlockState().setValue(Slope.BOARDS, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, Slope.BOARDS); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPES[s.getValue(FACING).get2DDataValue()]; }
    }

    /** A step from the uphill side out, {@code out} deep. */
    private static VoxelShape wedge(Direction up, double y0, double y1, double out) {
        return switch (up) {
            case NORTH -> Block.box(0, y0, 0, 16, y1, out);
            case SOUTH -> Block.box(0, y0, 16 - out, 16, y1, 16);
            case WEST -> Block.box(0, y0, 0, out, y1, 16);
            default -> Block.box(16 - out, y0, 0, 16, y1, 16);
        };
    }

    public enum Edge implements StringRepresentable {
        NONE, LEFT, RIGHT, BOTH;

        @Override
        public String getSerializedName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    private static final EnumProperty<Edge> ROOF_EDGE = EnumProperty.create("edge", Edge.class, Edge.NONE, Edge.LEFT, Edge.RIGHT);

    /** A smooth slope at 45 degrees, uphill the way it faces: a roof (with a white board down its open end), or a play slide (with raised sides). */
    public static class Slope extends DecorBlock {
        /** Which of the six sidings shows under an open edge. */
        public static final IntegerProperty BOARDS = IntegerProperty.create("boards", 0, 5);
        private static final VoxelShape[] SHAPES = new VoxelShape[4];
        static {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                VoxelShape v = Shapes.empty();
                for (int k = 0; k < 8; k++) v = Shapes.or(v, wedge(d, k * 2, k * 2 + 2, 16 - k * 2));
                SHAPES[d.get2DDataValue()] = v.optimize();
            }
        }

        public Slope(BlockBehaviour.Properties p) {
            super(p, 0, 0, 0, 16, 16, 16);
            registerDefaultState(defaultBlockState().setValue(edge(), Edge.NONE));
            if (edge() == ROOF_EDGE) registerDefaultState(defaultBlockState().setValue(BOARDS, 0));
        }

        public EnumProperty<Edge> edge() { return ROOF_EDGE; }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, edge());
            if (edge() == ROOF_EDGE) b.add(BOARDS);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPES[s.getValue(FACING).get2DDataValue()]; }
    }

    /** You can't stop on one: it carries you down. */
    public static final class Slide extends Slope {
        public static final EnumProperty<Edge> EDGE = EnumProperty.create("edge", Edge.class);

        public Slide(BlockBehaviour.Properties p) { super(p); }

        @Override
        public EnumProperty<Edge> edge() { return EDGE; }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) { return super.getStateForPlacement(ctx).setValue(EDGE, Edge.BOTH); }

        @Override
        public void stepOn(net.minecraft.world.level.Level l, BlockPos p, BlockState s, net.minecraft.world.entity.Entity e) {
            Direction down = s.getValue(FACING).getOpposite();
            if (!e.isShiftKeyDown()) e.setDeltaMovement(down.getStepX() * .42, Math.min(e.getDeltaMovement().y, -.1), down.getStepZ() * .42);
            super.stepOn(l, p, s, e);
        }
    }

    /** A sash window, two blocks tall, set into the wall. */
    public static final class Window extends DecorBlock {
        public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

        public Window(BlockBehaviour.Properties p) {
            super(p, 0, 0, 0, 16, 16, 16);
            registerDefaultState(defaultBlockState().setValue(HALF, DoubleBlockHalf.LOWER));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, HALF); }
    }

    public static final String[] COLOURS = {"cream", "white", "butter", "tan", "blue", "rose"}, ROOFS = {"brown", "red", "slate"};
    private static final MapColor[] TINT = {MapColor.SAND, MapColor.SNOW, MapColor.COLOR_YELLOW, MapColor.WOOD, MapColor.COLOR_LIGHT_BLUE, MapColor.COLOR_PINK};
    public static final Block[] SIDING = new Block[6], BAND = new Block[6], ROOF = new Block[3], RIDGE = new Block[3];
    static {
        for (int i = 0; i < 6; i++) {
            SIDING[i] = add("motion_siding_" + COLOURS[i], Siding::new, indestructible(TINT[i], SoundType.WOOD));
            BAND[i] = add("motion_band_" + COLOURS[i], Siding::new, indestructible(TINT[i], SoundType.WOOD));
        }
        for (int i = 0; i < 3; i++) {
            ROOF[i] = add("motion_roof_" + ROOFS[i], Slope::new, indestructible(MapColor.COLOR_BROWN, SoundType.WOOD).noOcclusion());
            RIDGE[i] = add("motion_ridge_" + ROOFS[i], Ridge::new, indestructible(MapColor.COLOR_BROWN, SoundType.WOOD).noOcclusion());
        }
    }
    public static final Block TRIM = cube("motion_trim", MapColor.SNOW, SoundType.WOOD), BASE = cube("motion_base", MapColor.COLOR_BROWN, SoundType.STONE);
    public static final Block AWNING = add("motion_awning", p -> new DecorBlock.Ghost(p, 0, 0, 0, 16, 16, 16), indestructible(MapColor.COLOR_RED, SoundType.WOOL).noOcclusion());
    public static final Block VENTS = add("motion_vents", p -> new DecorBlock.Ghost(p, 3, 0, 5, 13, 5, 9), indestructible(MapColor.SNOW, SoundType.METAL).noOcclusion());
    public static final Block WINDOW = add("motion_window", Window::new, indestructible(MapColor.SNOW, SoundType.GLASS).noOcclusion());
    public static final Block SHOPFRONT = decor("motion_shopfront", MapColor.SNOW, SoundType.GLASS, 0, 0, 5, 16, 16, 8);
    public static final Block DOOR_BROWN = door("brown", MapColor.COLOR_BROWN), DOOR_RED = door("red", MapColor.COLOR_RED), DOOR_BLUE = door("blue", MapColor.COLOR_BLUE);
    public static final Block PAPER_ROSE = cube("motion_paper_rose", MapColor.COLOR_PINK, SoundType.WOOD), PAPER_GREEN = cube("motion_paper_green", MapColor.COLOR_LIGHT_GREEN, SoundType.WOOD),
            PAPER_BLUE = cube("motion_paper_blue", MapColor.COLOR_LIGHT_BLUE, SoundType.WOOD), PAPER_GOLD = cube("motion_paper_gold", MapColor.SAND, SoundType.WOOD);
    public static final List<Block> PAPERS = List.of(PAPER_ROSE, PAPER_GREEN, PAPER_BLUE, PAPER_GOLD);
    public static final Block FLOOR = cube("motion_floor", MapColor.WOOD, SoundType.WOOD), LINO = cube("motion_lino", MapColor.SNOW, SoundType.STONE), CEILING = cube("motion_ceiling", MapColor.SNOW, SoundType.WOOD);
    public static final Block STAIRS = add("motion_stairs", p -> new BackroomsMod.IndestructibleStairBlock(FLOOR.defaultBlockState(), p), indestructible(MapColor.WOOD, SoundType.WOOD));
    public static final Block STONE_SLAB = add("motion_stone_slab", SlabBlock::new, indestructible(MapColor.QUARTZ, SoundType.STONE));
    public static final Block FLOOR_SLAB = add("motion_floor_slab", SlabBlock::new, indestructible(MapColor.WOOD, SoundType.WOOD));

    private static Block door(String c, MapColor m) { return add("motion_door_" + c, p -> new DoorBlock(BlockSetType.OAK, p), indestructible(m, SoundType.WOOD).noOcclusion()); }

    // ------------------------------------------------------------------ out of doors
    public static final Block TANK = cube("motion_tank", MapColor.SNOW, SoundType.METAL), LEG = decor("motion_leg", MapColor.SNOW, SoundType.METAL, 5.5, 0, 5.5, 10.5, 16, 10.5),
            RAIL = decor("motion_rail", MapColor.SNOW, SoundType.METAL, 0, 0, 0, 16, 15, 2);
    public static final Block BENCH = decor("motion_bench", MapColor.WOOD, SoundType.WOOD, 0, 0, 5, 16, 8, 14);

    /** A street lamp, three blocks tall. */
    public static final class LampPost extends Block {
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2);
        private static final VoxelShape POST = Block.box(6.5, 0, 6.5, 9.5, 16, 9.5), HEAD = Block.box(4, 0, 4, 12, 14.5, 12);

        public LampPost(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(PART, 2));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(PART); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(PART) == 2 ? HEAD : POST; }
    }

    public static final Block LAMP_POST = add("motion_lamp_post", LampPost::new, indestructible(MapColor.COLOR_GREEN, SoundType.METAL).noOcclusion().lightLevel(s -> s.getValue(LampPost.PART) == 2 ? 14 : 0));

    /** A shop's name, three blocks wide. Part 0 is the reader's left. */
    public static final class ShopSign extends DecorBlock {
        public static final int KINDS = 6;
        public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, KINDS - 1), PART = IntegerProperty.create("part", 0, 2);

        public ShopSign(BlockBehaviour.Properties p) {
            super(p, 0, 0, 13, 16, 16, 16);
            registerDefaultState(defaultBlockState().setValue(KIND, 0).setValue(PART, 1));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, KIND, PART); }
    }

    public static final Block SHOP_SIGN = add("motion_shop_sign", ShopSign::new, indestructible(MapColor.WOOD, SoundType.WOOD).noOcclusion());
    public static final Block LEAVES = cube("motion_leaves_green", MapColor.PLANT, SoundType.GRASS), LEAVES_PALE = cube("motion_leaves_pale", MapColor.GRASS, SoundType.GRASS),
            TRUNK = decor("motion_trunk", MapColor.WOOD, SoundType.WOOD, 3.5, 0, 3.5, 12.5, 16, 12.5);

    // ------------------------------------------------------------------ the castle and the fun-house
    public static final Block CASTLE = cube("motion_castle", MapColor.QUARTZ, SoundType.STONE), CASTLE_DARK = cube("motion_castle_dark", MapColor.STONE, SoundType.STONE);
    public static final Block CASTLE_STAIRS = add("motion_castle_stairs", p -> new BackroomsMod.IndestructibleStairBlock(CASTLE_DARK.defaultBlockState(), p), indestructible(MapColor.STONE, SoundType.STONE));
    public static final Block CASTLE_SLAB = add("motion_castle_slab", SlabBlock::new, indestructible(MapColor.STONE, SoundType.STONE));
    public static final Block ARROWSLIT = decor("motion_arrowslit", MapColor.QUARTZ, SoundType.STONE, 0, 0, 0, 16, 16, 16);
    public static final Block CARPET = decor("motion_carpet", MapColor.COLOR_RED, SoundType.WOOL, 0, 0, 0, 16, 1, 16);
    public static final Block CHECK_BLUE = cube("motion_check_blue", MapColor.COLOR_BLUE, SoundType.STONE), CHECK_BLACK = cube("motion_check_black", MapColor.COLOR_BLACK, SoundType.STONE);
    private static final String[] PLAY = {"red", "blue", "yellow", "green"};
    private static final MapColor[] PLAY_TINT = {MapColor.COLOR_RED, MapColor.COLOR_BLUE, MapColor.COLOR_YELLOW, MapColor.COLOR_GREEN};
    public static final Block[] VINYL = new Block[4], POLE = new Block[4], SLIDE = new Block[4];
    static {
        for (int i = 0; i < 4; i++) {
            VINYL[i] = cube("motion_vinyl_" + PLAY[i], PLAY_TINT[i], SoundType.WOOL);
            POLE[i] = decor("motion_pole_" + PLAY[i], PLAY_TINT[i], SoundType.WOOL, 5.5, 0, 5.5, 10.5, 16, 10.5);
            SLIDE[i] = add("motion_slide_" + PLAY[i], Slide::new, indestructible(PLAY_TINT[i], SoundType.WOOL).noOcclusion().friction(.98f));
        }
    }
    public static final Block NET = decor("motion_net", MapColor.COLOR_BLACK, SoundType.WOOL, 0, 0, 7, 16, 16, 9);

    public static void init() {}
}
