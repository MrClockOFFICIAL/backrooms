package net.lal.backrooms.pipes;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.util.List;

import net.lal.backrooms.longstair.StairSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** What Pipe Dreams is built of (tools/make_pipes.py). Anything that faces a way faces the middle of its tunnel. */
public final class PipeBlocks {
    private PipeBlocks() {}

    /** Where a block is in its picture, which is 4 x 4 blocks: along, and up (or along and across, on a floor); and which picture. */
    public static final IntegerProperty A = IntegerProperty.create("a", 0, 3), B = IntegerProperty.create("b", 0, 3), V = IntegerProperty.create("v", 0, 1);
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT, HUNG = BooleanProperty.create("hung"), BAND = BooleanProperty.create("band"), TWO = BooleanProperty.create("two");
    public static final IntegerProperty ALONG_X = IntegerProperty.create("along_x", 0, 8), ALONG_Z = IntegerProperty.create("along_z", 0, 8);
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 3), LOOK = IntegerProperty.create("look", 0, 3), HALF = IntegerProperty.create("part", 0, 1), LOOK3 = IntegerProperty.create("look", 0, 2), STEP = IntegerProperty.create("step", 0, 3), HALF_LOOK = IntegerProperty.create("look", 0, 1);

    public static final Block CONCRETE = mural("concrete", MapColor.STONE), FLOOR = mural("floor", MapColor.STONE), PLASTER = mural("plaster", MapColor.QUARTZ), BRICK = mural("brick", MapColor.TERRACOTTA_BROWN),
            WHITE = mural("white", MapColor.TERRACOTTA_WHITE), WARM = mural("warm", MapColor.SAND), PAINT = mural("paint", MapColor.SAND),
            MUD = register("pd_mud", p -> new Thing(p, Shapes.block(), A, B, V), indestructible(MapColor.COLOR_BROWN, SoundType.MUD)), DIRT = register("pd_dirt", p -> new Thing(p, Shapes.block(), A, B, V), indestructible(MapColor.DIRT, SoundType.ROOTED_DIRT)),
            BLOCKWALL = mural("blockwall", MapColor.STONE), SPRAY = mural("spray", MapColor.STONE), GARAGE = register("pd_garage", p -> new Thing(p, Shapes.block(), A, B, V), indestructible(MapColor.QUARTZ, SoundType.METAL));
    /** The squeeze's ceiling: the upper half of a block. */
    public static final Block LOW_CEILING = register("pd_low_ceiling", p -> new Thing(p, Block.box(0, 8, 0, 16, 16, 16), A, B, V), thing(MapColor.SAND, StairSounds.CONCRETE));

    public static final Block BANK = register("pd_bank", p -> new Thing(p, Shapes.block(), FACING, PART, LOOK), thing(MapColor.SAND, SoundType.METAL));
    public static final Block OVERHEAD = register("pd_overhead", p -> new Thing(p, Block.box(0, 6, 0, 16, 16, 16), ALONG_X, ALONG_Z, HUNG), thing(MapColor.METAL, SoundType.METAL));
    public static final Block WALL_PIPES = register("pd_wall_pipes", p -> new Thing(p, Block.box(0, 1, 12, 16, 14, 16), FACING, BAND), thing(MapColor.METAL, SoundType.METAL));
    public static final Block LOW_PIPES = register("pd_low_pipes", p -> new Thing(p, Block.box(0, 0, 5, 16, 16, 16), FACING, HALF, TWO, BAND), thing(MapColor.SAND, SoundType.METAL));
    public static final Block BOARDS = register("pd_boards", p -> new Thing(p, Block.box(0, 0, 12, 16, 16, 16), FACING, STEP), thing(MapColor.WOOD, SoundType.WOOD));
    public static final Block BEAM = register("pd_beam", p -> new Thing(p, Block.box(0, 5.6, 0, 16, 16, 16), AXIS), thing(MapColor.SAND, StairSounds.CONCRETE));
    public static final Block UPRIGHT = register("pd_upright", p -> new Thing(p, Block.box(5.4, 0, 5.4, 10.6, 16, 10.6), LOOK3), thing(MapColor.COLOR_BROWN, SoundType.METAL));
    public static final Block STUB = register("pd_stub", p -> new Thing(p, Block.box(1, 0, 8, 15, 10, 16), FACING, LOOK3), thing(MapColor.COLOR_BROWN, SoundType.METAL));
    public static final Block STRIP = register("pd_strip", p -> new Thing(p, Block.box(0, 10, 0, 16, 16, 16), AXIS, LIT), thing(MapColor.SNOW, SoundType.GLASS).noCollision().lightLevel(s -> s.getValue(LIT) ? 15 : 0));
    public static final Block BULB = register("pd_bulb", p -> new Fittings.Bulb(p, Block.box(6, 8, 6, 10, 16, 10), LIT), thing(MapColor.SAND, SoundType.GLASS).noCollision().lightLevel(s -> s.getValue(LIT) ? 14 : 0));

    // the dig, and the flooded garage
    public static final Block GIRDER = register("pd_girder", p -> new Thing(p, Shapes.block(), AXIS), thing(MapColor.COLOR_BROWN, SoundType.METAL)), BIG_PIPE = register("pd_big_pipe", p -> new Thing(p, Block.box(2, 2, 2, 14, 14, 14), AXIS), thing(MapColor.METAL, SoundType.METAL));
    public static final Block HEAP = register("pd_heap", p -> new Thing(p, null, BlockStateProperties.LAYERS), thing(MapColor.DIRT, SoundType.ROOTED_DIRT));
    public static final Block MARKER = register("pd_marker", p -> new Thing(p, Block.box(5.6, 0, 5.6, 10.4, 16, 10.4), FACING, HALF_LOOK), thing(MapColor.COLOR_ORANGE, SoundType.WOOD));
    public static final Block MACHINE = register("pd_machine", p -> new Thing(p, Shapes.or(Block.box(-7, 0, -12, 23, 15, 26), Block.box(-1, 15, 3, 17, 30, 21)), FACING), thing(MapColor.COLOR_YELLOW, SoundType.METAL));
    public static final Block WORK_LIGHT = register("pd_work_light", p -> new Thing(p, Block.box(4, 6, 4, 12, 16, 12), LIT), thing(MapColor.SNOW, SoundType.METAL).noCollision().lightLevel(s -> s.getValue(LIT) ? 15 : 0));
    public static final Block RED_LAMP = register("pd_red_lamp", p -> new Thing(p, Block.box(5, 6, 11, 11, 12, 16), FACING), thing(MapColor.COLOR_RED, SoundType.GLASS).noCollision().lightLevel(s -> 5));
    public static final Block CLOTH = register("pd_cloth", p -> new Thing(p, Block.box(0, 0, 6, 16, 16, 10), FACING, HALF), thing(MapColor.COLOR_YELLOW, SoundType.WOOL).noCollision());
    public static final Block BIKE = register("pd_bike", p -> new Thing(p, Block.box(0, 0, 5, 16, 14, 11), FACING), thing(MapColor.COLOR_BLACK, SoundType.METAL).noCollision());
    public static final Block CARTON = register("pd_carton", p -> new Fittings.Left(p, Block.box(1, 0, 1, 15, 12, 15), FACING, HALF_LOOK), thing(MapColor.COLOR_BROWN, SoundType.WOOL));
    /** The rings where water comes up from below, drawn on the water under it. */
    public static final Block UPWELLING = register("pd_upwelling", p -> new Thing(p, Shapes.empty()), thing(MapColor.WATER, SoundType.EMPTY).noCollision().replaceable());

    /** A lamp in the water under it. */
    public static final Block GLINT = register("pd_glint", p -> new Thing(p, Shapes.empty(), AXIS), thing(MapColor.WATER, SoundType.EMPTY).noCollision().replaceable());

    /** A cracked joint that blows steam while it's open, and the wheel that shuts the ones near it. */
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final Block LEAK = register("pd_leak", p -> new Thing(p, Block.box(0, 1, 11, 16, 15, 16), FACING, OPEN), thing(MapColor.METAL, SoundType.METAL)), VALVE = register("pd_valve", p -> new Fittings.Valve(p, Block.box(3, 3, 8, 13, 13, 16), FACING, OPEN), thing(MapColor.COLOR_RED, SoundType.METAL)),
            FUSE_BOX = register("pd_fuse_box", p -> new Fittings.FuseBox(p, Block.box(3, 1, 12, 13, 15, 16), FACING), thing(MapColor.METAL, SoundType.METAL));
    public static final Block DOOR = register("pd_door", p -> new net.minecraft.world.level.block.DoorBlock(net.minecraft.world.level.block.state.properties.BlockSetType.OAK, p) {}, indestructible(MapColor.COLOR_GREEN, SoundType.METAL).noOcclusion());
    /** What was left behind: a tool bag, a hard hat, a pair of gloves; and a thermos. */
    public static final Block LEFT = register("pd_left", p -> new Fittings.Left(p, Block.box(3, 0, 3, 13, 7, 13), FACING, LOOK3), thing(MapColor.COLOR_ORANGE, SoundType.WOOL).noCollision()), THERMOS = register("pd_thermos", p -> new Fittings.Left(p, Block.box(6, 0, 6, 10, 9, 10), FACING), thing(MapColor.COLOR_GREEN, SoundType.METAL).noCollision());

    public static final Block FLOUR = register("pd_flour", Fittings.Flour::new, thing(MapColor.SNOW, SoundType.SAND).replaceable());

    public static final List<Block> ALL = List.of(CONCRETE, FLOOR, PLASTER, BRICK, WHITE, WARM, PAINT, LOW_CEILING, BANK, OVERHEAD, WALL_PIPES, LOW_PIPES, BOARDS, BEAM, UPRIGHT, STUB, STRIP, BULB, MUD, DIRT, BLOCKWALL, SPRAY, GARAGE, GIRDER, BIG_PIPE, HEAP, MARKER, MACHINE, WORK_LIGHT, RED_LAMP, CLOTH, BIKE, CARTON, UPWELLING, GLINT, LEAK, VALVE, FUSE_BOX, DOOR, LEFT, THERMOS, FLOUR);

    public static void init() {}

    private static BlockBehaviour.Properties thing(MapColor c, SoundType s) { return indestructible(c, s).noOcclusion(); }

    private static Block mural(String n, MapColor c) { return register("pd_" + n, p -> new Thing(p, Shapes.block(), A, B, V), indestructible(c, StairSounds.CONCRETE)); }

    /** A block with nothing about it but its states and its shape (drawn looking north, and turned with it). */
    public static class Thing extends Block {
        private static List<Property<?>> next;
        private final VoxelShape[] shape = new VoxelShape[4];

        public Thing(BlockBehaviour.Properties p, VoxelShape s, Property<?>... of) {
            super(with(p, of));
            BlockState off = stateDefinition.any();                                 // whatever can be on or off starts off, but for lamps
            for (Property<?> q : of) if (q instanceof BooleanProperty o && o != LIT) off = off.setValue(o, false);
            registerDefaultState(off);
            for (int k = 0; k < 4; k++) shape[k] = s == null || k == 0 || s == Shapes.block() ? s : turn(shape[k - 1]);
        }

        private static VoxelShape turn(VoxelShape s) {
            VoxelShape[] o = {Shapes.empty()};
            s.forAllBoxes((x, y, z, X, Y, Z) -> o[0] = Shapes.or(o[0], Shapes.box(1 - Z, y, x, 1 - z, Y, X)));
            return o[0];
        }

        private static BlockBehaviour.Properties with(BlockBehaviour.Properties p, Property<?>... of) { next = List.of(of); return p; }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { next.forEach(b::add); }

        /** The mill's: whoever's after you goes round it. */
        @Override
        protected boolean isPathfindable(BlockState s, net.minecraft.world.level.pathfinder.PathComputationType t) {
            if (mill == null) mill = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(this).getPath().startsWith("mill_");
            return mill ? net.lal.backrooms.fisher_mill.MillBlocks.passable(s) : super.isPathfindable(s, t);
        }

        private Boolean mill;

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            if (shape[0] == null) return Block.box(0, 0, 0, 16, 2 * s.getValue(BlockStateProperties.LAYERS), 16);
            return shape[s.hasProperty(FACING) ? switch (s.getValue(FACING)) { case EAST -> 1; case SOUTH -> 2; case WEST -> 3; default -> 0; } : 0];
        }
    }
}
