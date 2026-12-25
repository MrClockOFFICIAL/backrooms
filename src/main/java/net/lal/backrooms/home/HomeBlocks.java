package net.lal.backrooms.home;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import net.lal.backrooms.FlickeringLightBlock;
import net.lal.backrooms.LightPanelBlock;
import net.lal.backrooms.studio.StudioShapes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** What Liminal Home is built of (tools/make_home.py). All indestructible. */
public final class HomeBlocks {
    private HomeBlocks() {}

    public static void init() {}

    /** The finishes a side of a wall can have, by their numbers in the wall block. */
    public static final int CREAM = 0, WHITE = 1, TERRACOTTA = 2, DAMASK = 3, STONE = 4, PANEL = 5, BLUE = 6, DINGY = 7, SIDING = 8, ROSE = 9, CONCRETE_WALL = 10, BLACK = 11, SIDING_BLUE = 12, SIDING_RED = 13, SIDING_GREY = 14, YELLOW = 15;

    private static Block hard(String n, MapColor c) { return register("lh_" + n, Block::new, indestructible(c, SoundType.STONE)); }

    private static Block wood(String n, MapColor c) { return register("lh_" + n, Block::new, indestructible(c, SoundType.WOOD)); }

    private static Block carpet(String n, MapColor c) { return register("lh_carpet_" + n, Block::new, indestructible(c, SoundType.WOOL)); }

    private static Block stairs(String n, Block of, MapColor c, boolean soft) {
        return register("lh_stairs_" + n, p -> new StairBlock(of.defaultBlockState(), p) {}, indestructible(c, soft ? SoundType.WOOL : SoundType.WOOD));
    }

    public static final Block BEIGE = carpet("beige", MapColor.SAND), PALE = carpet("pale", MapColor.SNOW), RED = carpet("red", MapColor.COLOR_RED), OLIVE = carpet("olive", MapColor.TERRACOTTA_GREEN);
    public static final Block WOOD_LIGHT = wood("wood_light", MapColor.WOOD), WOOD_DARK = wood("wood_dark", MapColor.PODZOL), SUBFLOOR = wood("subfloor", MapColor.WOOD), VINYL = hard("vinyl", MapColor.SAND),
            BATH = hard("bath_tile", MapColor.SNOW), CONCRETE = hard("concrete", MapColor.STONE), BEAM = wood("beam", MapColor.WOOD);
    public static final Block CEILING = hard("ceiling", MapColor.SNOW), CEILING_BEAM = wood("ceiling_beam", MapColor.WOOD), CEILING_DROP = hard("ceiling_drop", MapColor.SNOW), CEILING_STAINED = hard("ceiling_drop_stained", MapColor.SNOW);
    /** A street's ground, and the roofs of its houses. */
    public static final Block ASPHALT = hard("asphalt", MapColor.STONE), MANHOLE = hard("manhole", MapColor.STONE), PAVEMENT = hard("pavement", MapColor.STONE), GRASS = register("lh_grass", Block::new, indestructible(MapColor.GRASS, SoundType.GRASS)),
            SHINGLE = hard("shingle", MapColor.COLOR_GRAY), TRIM = wood("gutter", MapColor.SNOW), ASPHALT_LINE = register("lh_asphalt_line", Line::new, indestructible(MapColor.STONE, SoundType.STONE)),
            SHINGLE_SLAB = register("lh_shingle_slab", Low::new, indestructible(MapColor.COLOR_GRAY, SoundType.STONE));
    /** A ceiling with a summer sky painted on it, eight blocks by eight; and one that hangs half a block lower. */
    public static final Block SKY = register("lh_sky", Sky::new, indestructible(MapColor.COLOR_LIGHT_BLUE, SoundType.STONE).lightLevel(s -> 13)), CEILING_LOW = register("lh_ceiling_low", Hung::new, indestructible(MapColor.SNOW, SoundType.STONE));
    /** The laundry room off the carpeted basement: everything in it is blue with cold light. */
    public static final Block COLD_WALL = hard("cold_wall", MapColor.COLOR_LIGHT_BLUE), COLD_CEILING = hard("cold_ceiling", MapColor.COLOR_LIGHT_BLUE), COLD_FLOOR = hard("cold_floor", MapColor.COLOR_LIGHT_BLUE),
            WALL_COLD = register("lh_wall_cold", Cold::new, indestructible(MapColor.SAND, SoundType.STONE)), WALL_WARM = register("lh_wall_warm", Cold::new, indestructible(MapColor.SAND, SoundType.STONE));
    public static final Block CREAM_CARPET = carpet("cream", MapColor.SAND);
    /** Low steps, four to a block; the four blocks where they turn to the left; and a wall at half a right angle. */
    public static final Block STEPS = register("lh_steps", Steps::new, indestructible(MapColor.SAND, SoundType.WOOL).noOcclusion()), WINDER = register("lh_winder", Winder::new, indestructible(MapColor.SAND, SoundType.WOOL).noOcclusion()),
            STEPS_HALF = register("lh_steps_half", p -> new Half(p, true), indestructible(MapColor.SAND, SoundType.WOOL).noOcclusion()), WALL_HALF = register("lh_wall_half", p -> new Half(p, false), indestructible(MapColor.SAND, SoundType.STONE).noOcclusion()),
            WALL_SLANT = register("lh_wall_slant", Slant::new, indestructible(MapColor.SAND, SoundType.STONE).noOcclusion());
    public static final Block VOID = hard("void", MapColor.COLOR_BLACK);
    public static final Block STAIRS_BEIGE = stairs("beige", BEIGE, MapColor.SAND, true), STAIRS_RED = stairs("red", RED, MapColor.COLOR_RED, true), STAIRS_WOOD = stairs("wood", WOOD_LIGHT, MapColor.WOOD, false),
            STAIRS_DARK = stairs("dark", WOOD_DARK, MapColor.PODZOL, false);
    public static final Block WALL = register("lh_wall", Wall::new, indestructible(MapColor.SAND, SoundType.STONE));
    public static final Block WINDOW = register("lh_window", Window::new, indestructible(MapColor.SNOW, SoundType.GLASS).lightLevel(s -> s.getValue(Window.KIND) == 1 || s.getValue(Window.KIND) == 2 ? 7 : s.getValue(Window.KIND) == 3 ? 3 : 0));
    public static final Block DUNE = register("lh_dune", Dune::new, indestructible(MapColor.SAND, SoundType.WOOL));
    /** The ceiling lights, worked by the switches. STYLE: 0 a downlight, 1 a glass dome, 2 an office's tray, 3 a cold tube. */
    public static final Block LIGHT = register("lh_light", LightPanelBlock::new, indestructible(MapColor.SNOW, SoundType.STONE).lightLevel(s -> s.getValue(LightPanelBlock.LIT) ? 14 : 0));
    public static final Block LIGHT_FLICKER = register("lh_light_flicker", FlickeringLightBlock::new, indestructible(MapColor.SNOW, SoundType.STONE).lightLevel(s -> s.getValue(FlickeringLightBlock.LIT) ? 14 : 0));
    public static final Block RAIL = register("lh_rail", p -> new StudioShapes.Partition(p, false), indestructible(MapColor.WOOD, SoundType.WOOD).noOcclusion()),
            RAIL_RED = register("lh_rail_red", p -> new StudioShapes.Partition(p, false), indestructible(MapColor.WOOD, SoundType.WOOD).noOcclusion());
    public static final Block FENCE_WHITE = register("lh_fence_white", p -> new StudioShapes.Partition(p, false), indestructible(MapColor.SNOW, SoundType.WOOD).noOcclusion()),
            FENCE_RED = register("lh_fence_red", p -> new StudioShapes.Partition(p, false), indestructible(MapColor.WOOD, SoundType.WOOD).noOcclusion());
    public static final Block ARCH = register("lh_arch", Arch::new, indestructible(MapColor.SAND, SoundType.STONE).noOcclusion());
    public static final Block DOOR_WHITE = door("white"), DOOR_OAK = door("oak"), DOOR_CLOSET = door("closet"), DOOR_FRONT = door("front");
    /** The glowing door between the Office Floors and the house. */
    public static final Block DOOR_GLOW = register("lh_door_glow", GlowDoor::new, indestructible(MapColor.SNOW, SoundType.WOOD).noOcclusion().lightLevel(s -> 12));
    /** The one front door that is real. */
    public static final Block DOOR_WAY_OUT = register("lh_door_way_out", WayOut::new, indestructible(MapColor.WOOD, SoundType.WOOD).noOcclusion().lightLevel(s -> 9));

    /** Doors with nothing behind them. */
    public static final Block FALSE = register("lh_false", False::new, indestructible(MapColor.WOOD, SoundType.WOOD));

    private static Block door(String n) { return register("lh_door_" + n, p -> new DoorBlock(BlockSetType.OAK, p) {}, indestructible(MapColor.WOOD, SoundType.WOOD).noOcclusion()); }

    public static boolean isCarpet(BlockState s) { return s.is(BEIGE) || s.is(PALE) || s.is(RED) || s.is(OLIVE) || s.is(CREAM_CARPET) || s.is(DUNE); }

    /** Asphalt with half of a double yellow line along the side it faces. */
    public static class Line extends Block {
        public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;

        public Line(BlockBehaviour.Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    }

    /** One piece of the painted sky: its row and its column in the picture. */
    public static class Sky extends Block {
        public static final IntegerProperty TILE = IntegerProperty.create("tile", 0, 63);

        public Sky(BlockBehaviour.Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(TILE, 9)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(TILE); }

        static BlockState at(int row, int col) { return SKY.defaultBlockState().setValue(TILE, (row & 7) * 8 + (col & 7)); }
    }

    /** A warm white wall, or one that is cold on the side it faces. ROW as in {@link Wall}. */
    public static class Cold extends Block {
        public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
        public static final IntegerProperty ROW = IntegerProperty.create("row", 0, 1);

        public Cold(BlockBehaviour.Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ROW, 0)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, ROW); }
    }

    /** Four steps, going up the way it faces. */
    public static class Steps extends Block {
        public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
        private static final java.util.Map<Direction, VoxelShape> SHAPES = new java.util.EnumMap<>(Direction.class);

        static {
            for (Direction f : Direction.Plane.HORIZONTAL) {
                VoxelShape s = net.minecraft.world.phys.shapes.Shapes.empty();
                for (int k = 0; k < 4; k++) {
                    int far = 16 - 4 * k, y = 4 * k + 4;
                    s = net.minecraft.world.phys.shapes.Shapes.or(s, switch (f) { case NORTH -> Block.box(0, 0, 0, 16, y, far); case SOUTH -> Block.box(0, 0, 16 - far, 16, y, 16); case WEST -> Block.box(0, 0, 0, far, y, 16); default -> Block.box(16 - far, 0, 0, 16, y, 16); });
                }
                SHAPES.put(f, s);
            }
        }

        public Steps(BlockBehaviour.Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPES.get(s.getValue(FACING)); }
    }

    /** Four steps that fan round a corner over a square of two blocks by two, up from the south and out to the west. PART: 1 the east half, + 2 the north half. The far corner is cut off by a wall. */
    public static class Winder extends Block {
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);
        private static final VoxelShape[] SHAPES = new VoxelShape[4];

        static {
            for (int n = 0; n < 4; n++) {
                VoxelShape s = net.minecraft.world.phys.shapes.Shapes.empty();
                for (int x = 0; x < 16; x += 2) for (int z = 0; z < 16; z += 2) {
                    int k = Math.clamp((int) (Math.toDegrees(Math.atan2(15 - z + n / 2 * 16, x - 7 + n % 2 * 16)) / 22.5), 0, 3);
                    s = net.minecraft.world.phys.shapes.Shapes.joinUnoptimized(s, Block.box(x, 0, z, x + 2, n == 3 && x - z > 2 ? 16 : 4 * k + 4, z + 2), net.minecraft.world.phys.shapes.BooleanOp.OR);
                }
                SHAPES[n] = s.optimize();
            }
        }

        public Winder(BlockBehaviour.Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(PART, 0)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(PART); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPES[s.getValue(PART)]; }
    }

    /** The west half of a block, of wall; with four steps going up north by it, or not. */
    public static class Half extends Block {
        public static final IntegerProperty ROW = Cold.ROW;
        private final VoxelShape shape;

        public Half(BlockBehaviour.Properties p, boolean steps) {
            super(p);
            shape = steps ? net.minecraft.world.phys.shapes.Shapes.or(Block.box(0, 0, 0, 8, 16, 16), Steps.SHAPES.get(Direction.NORTH)) : Block.box(0, 0, 0, 8, 16, 16);
            registerDefaultState(stateDefinition.any().setValue(ROW, 1));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(ROW); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return shape; }
    }

    /** A wall from one corner of its block to the opposite one. FACING south, its open side is the south-west; and so round. */
    public static class Slant extends Block {
        public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
        /** 0 with a skirting board, 1 without, 2 with a low ceiling over its open side. */
        public static final IntegerProperty ROW = IntegerProperty.create("row", 0, 2);
        private static final VoxelShape[] SHAPES = new VoxelShape[4];

        static {
            for (int f = 0; f < 4; f++) {                                                            // south, west, north, east: a quarter turn each
                VoxelShape s = net.minecraft.world.phys.shapes.Shapes.empty();
                for (int k = 0; k < 16; k += 2) s = net.minecraft.world.phys.shapes.Shapes.or(s, switch (f) { case 0 -> Block.box(k, 0, k, 16, 16, k + 2); case 1 -> Block.box(14 - k, 0, k, 16 - k, 16, 16); case 2 -> Block.box(0, 0, 14 - k, 16 - k, 16, 16 - k); default -> Block.box(k, 0, 0, k + 2, 16, 16 - k); });
                SHAPES[f] = s.optimize();
            }
        }

        public Slant(BlockBehaviour.Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(ROW, 0)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, ROW); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPES[s.getValue(FACING).get2DDataValue()]; }
    }

    /** The upper half of a block, of ceiling. */
    public static class Hung extends Block {
        private static final VoxelShape SHAPE = Block.box(0, 8, 0, 16, 16, 16);

        public Hung(BlockBehaviour.Properties p) { super(p.noOcclusion()); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
    }

    /** Half a block of roof. */
    public static class Low extends Block {
        private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 8, 16);

        public Low(BlockBehaviour.Properties p) { super(p.noOcclusion()); }

        @Override
        protected VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }
    }

    /** A wall with a finish on each side: A looks north or west, B south or east. ROW 0 is the bottom, with the baseboard. */
    public static class Wall extends Block {
        public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
        public static final IntegerProperty A = IntegerProperty.create("a", 0, 15), B = IntegerProperty.create("b", 0, 15), ROW = IntegerProperty.create("row", 0, 1);

        public Wall(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Z).setValue(A, 0).setValue(B, 0).setValue(ROW, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(AXIS, A, B, ROW); }
    }

    /** A window in a wall: glass on the side it faces, and BACK, the other rooms' finish, on the rest. KIND 0 night, 1 a lamp behind it, 2 flat daylight, 3 a small one high in a basement. */
    public static class Window extends Block {
        public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
        public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, 3), BACK = IntegerProperty.create("back", 0, 15);
        public static final BooleanProperty HIGH = BooleanProperty.create("high");

        public Window(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(KIND, 0).setValue(BACK, 0).setValue(HIGH, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, KIND, BACK, HIGH); }
    }

    /** A door set in a wall that stays a wall. Opened, it is bricked up; a front door (KIND 3) only rattles. */
    public static class False extends Block {
        public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
        public static final IntegerProperty KIND = Window.KIND, BACK = Window.BACK;
        public static final BooleanProperty HIGH = Window.HIGH, OPEN = BlockStateProperties.OPEN;

        public False(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(KIND, 0).setValue(BACK, 0).setValue(HIGH, false).setValue(OPEN, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, KIND, BACK, HIGH, OPEN); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) {
            if (hit.getDirection() != s.getValue(FACING)) return InteractionResult.PASS;
            if (!(l instanceof ServerLevel)) return InteractionResult.SUCCESS;
            if (s.getValue(KIND) == 3) { l.playSound(null, pos, net.minecraft.sounds.SoundEvents.WOODEN_DOOR_CLOSE, net.minecraft.sounds.SoundSource.BLOCKS, .35f, 1.5f); return InteractionResult.SUCCESS; }
            boolean open = !s.getValue(OPEN);
            BlockPos q = s.getValue(HIGH) ? pos.below() : pos.above();
            l.setBlock(pos, s.setValue(OPEN, open), Block.UPDATE_CLIENTS);
            if (l.getBlockState(q).is(this)) l.setBlock(q, l.getBlockState(q).setValue(OPEN, open), Block.UPDATE_CLIENTS);
            l.playSound(null, pos, open ? net.minecraft.sounds.SoundEvents.WOODEN_DOOR_OPEN : net.minecraft.sounds.SoundEvents.WOODEN_DOOR_CLOSE, net.minecraft.sounds.SoundSource.BLOCKS, .7f, .95f);
            return InteractionResult.SUCCESS;
        }
    }

    /** Carpet that has drifted like sand, an eighth of a block a layer. */
    public static class Dune extends Block {
        public static final IntegerProperty LAYERS = BlockStateProperties.LAYERS;
        private static final VoxelShape[] SHAPES = java.util.stream.IntStream.rangeClosed(0, 8).mapToObj(k -> Block.box(0, 0, 0, 16, Math.max(1, 2 * k), 16)).toArray(VoxelShape[]::new);

        public Dune(BlockBehaviour.Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(LAYERS, 8)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(LAYERS); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPES[s.getValue(LAYERS)]; }
    }

    /** The corner of an arch: solid towards FACING and the ceiling. */
    public static class Arch extends Block {
        public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
        public static final IntegerProperty PAINT = IntegerProperty.create("paint", 0, 15);

        public Arch(BlockBehaviour.Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.WEST).setValue(PAINT, 0)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, PAINT); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return Block.box(0, 12, 0, 16, 16, 16); }
    }

    /** Between the Office Floors and the house. Opened, it is only light; through it, you're on the other side. */
    public static class GlowDoor extends DoorBlock {
        public GlowDoor(BlockBehaviour.Properties p) { super(BlockSetType.OAK, p); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) {
            if (p instanceof ServerPlayer sp && l instanceof ServerLevel sl) HomeDoors.through(sl, s.getValue(HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER ? pos.below() : pos, sp);
            return InteractionResult.SUCCESS;
        }
    }

    /** The Front Door: out of the backrooms altogether. */
    public static class WayOut extends DoorBlock {
        public WayOut(BlockBehaviour.Properties p) { super(BlockSetType.OAK, p); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos pos, Player p, BlockHitResult hit) {
            if (l.isClientSide()) HomeDoors.white = System.currentTimeMillis();
            if (p instanceof ServerPlayer sp && l instanceof ServerLevel sl) HomeDoors.leave(sl, pos, sp);
            return InteractionResult.SUCCESS;
        }
    }
}
