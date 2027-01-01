package net.lal.backrooms.fisher_mill;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.longstair.StairSounds;
import net.lal.backrooms.pipes.PipeBlocks.Thing;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The remastered mill's own blocks (tools/make_mill13.py). Things on a wall face away from it. */
public final class MillBlocks {
    private MillBlocks() {}

    /** Where a wall or floor block is in its picture, 4 x 4 blocks (one storey high): along, and up; and which picture: clean, cracked, rust-streaked, peeling. */
    public static final IntegerProperty A = IntegerProperty.create("a", 0, 3), B = IntegerProperty.create("b", 0, 3), V = IntegerProperty.create("v", 0, 3);
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 2), SIGN = IntegerProperty.create("sign", 0, 32), LITTER = IntegerProperty.create("litter", 0, 7);
    public static final BooleanProperty HIGH = BooleanProperty.create("high"), CAGED = BooleanProperty.create("caged"), RIGHT = BooleanProperty.create("right");
    /** The signs after the floors' numbers (which are number - 1), in {@link #SIGN}. */
    public static final int DRIVE = 15, KEEP_CLOSED = 16, PERMIT = 17, HOPPER = 18, EXIT = 19, EXIT_ARROW = 20, DUST = 21, DISC = 22, FIRE_BOX = 23, RIBBON = 24, CAUTION = 25, BELTS = 26, PLATE = 27, NAME = 28, NO_FLAME = 32;
    /** What's in {@link #LITTER}. */
    public static final int PAPERS = 0, SHEETS = 1, FLAKES = 2, THICK_FLAKES = 3, TAPE = 4, PUDDLE = 5, RUBBLE = 6, SCRIBBLE = 7;

    public static final Block WHITE = mural("white", MapColor.TERRACOTTA_WHITE), OLD = mural("old", MapColor.COLOR_BROWN), GREY = mural("grey", MapColor.STONE),
            FLOOR = mural("floor", MapColor.STONE), OLD_FLOOR = mural("old_floor", MapColor.COLOR_BROWN),
            DAMP = mural("damp", MapColor.TERRACOTTA_LIGHT_GRAY), DAMP_FLOOR = mural("damp_floor", MapColor.COLOR_BROWN), MUD = mural("trodden_mud", MapColor.DIRT);
    public static final Block TIMBER = register("mill_timber", Block::new, indestructible(MapColor.WOOD, SoundType.WOOD)), VAT = register("mill_vat", Block::new, indestructible(MapColor.COLOR_BROWN, SoundType.WOOD)),
            SHEET = register("mill_sheet", Block::new, indestructible(MapColor.METAL, SoundType.METAL));
    /** A window's glass and bars (two panes by two), and what's behind it: a sealed panel with a town a long way off painted on it, hardly brighter than the dark. */
    public static final Block WINDOW = register("mill_window", p -> new Thing(p, Block.box(0, 0, 0, 16, 16, 3), FACING, V), thing(MapColor.METAL, SoundType.GLASS)),
            GLOW = register("mill_glow", p -> new Thing(p, Shapes.block(), A, B), indestructible(MapColor.COLOR_BLACK, SoundType.GLASS).lightLevel(s -> 3).emissiveRendering(s -> true));

    public static final Block PAINTED_STAIRS = register("mill_painted_stairs", PaintedStairs::new, indestructible(MapColor.TERRACOTTA_WHITE, StairSounds.CONCRETE)),
            CREAM_STAIRS = stairs("cream_stairs", StairSounds.CONCRETE), OCHRE_STAIRS = stairs("ochre_stairs", StairSounds.CONCRETE),
            STEEL_STAIRS = register("mill_steel_stairs", p -> new BackroomsMod.IndestructibleStairBlock(BackroomsMod.FISHER_MILL_CONCRETE.defaultBlockState(), p), thing(MapColor.METAL, SoundType.METAL));

    /** Columns, one block square: 0 the foot, 1 the shaft, 2 the head, flaring out under the slab over the blocks round it. */
    public static final Block COLUMN = register("mill_column", p -> new Thing(p, Block.box(1, 0, 1, 15, 16, 15), PART), thing(MapColor.TERRACOTTA_WHITE, StairSounds.CONCRETE)),
            OCTAGON = register("mill_octagon_column", p -> new Thing(p, Block.box(.5, 0, .5, 15.5, 16, 15.5), PART), thing(MapColor.TERRACOTTA_WHITE, StairSounds.CONCRETE)),
            ROUND = register("mill_round_column", p -> new Thing(p, Block.box(1, 0, 1, 15, 16, 15), PART), thing(MapColor.TERRACOTTA_WHITE, StairSounds.CONCRETE));

    /** The truck kerb along the foot of a wall; or, high, a steel beam at your waist. */
    public static final Block KERB = register("mill_kerb_rail", p -> new Thing(p, Block.box(0, 0, 11, 16, 8, 16), FACING, HIGH) {
        private final VoxelShape x = Block.box(0, 9, 4, 16, 14, 9), z = Block.box(4, 9, 0, 9, 14, 16), x2 = Block.box(0, 9, 7, 16, 14, 12), z2 = Block.box(7, 9, 0, 12, 14, 16);

        @Override
        protected VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter l, net.minecraft.core.BlockPos p, net.minecraft.world.phys.shapes.CollisionContext c) {
            if (!s.getValue(HIGH)) return super.getShape(s, l, p, c);
            return switch (s.getValue(FACING)) { case NORTH -> x; case SOUTH -> x2; case EAST -> z2; default -> z; };
        }
    }, thing(MapColor.COLOR_YELLOW, SoundType.METAL));
    public static final Block LADDER = register("mill_ladder", p -> new Thing(p, Block.box(2, 0, 13, 14, 16, 16), FACING, CAGED), thing(MapColor.COLOR_YELLOW, SoundType.METAL)),
            YELLOW_TRIM = register("mill_yellow_trim", DoorTrimBlock::new, thing(MapColor.COLOR_YELLOW, SoundType.METAL).noCollision());

    public static final Block TEAL_PIPE = pipe("teal_pipe", MapColor.COLOR_CYAN, 1.8), GREEN_PIPE = pipe("green_pipe", MapColor.COLOR_GREEN, 1.4), CREAM_PIPE = pipe("cream_pipe", MapColor.SAND, 2.2),
            BLACK_PIPE = pipe("black_pipe", MapColor.COLOR_BLACK, 1.5), SPOUT_PIPE = pipe("spout_pipe", MapColor.COLOR_ORANGE, 2.4), RIBBED = pipe("ribbed_tube", MapColor.COLOR_ORANGE, 3.6), DUCT = pipe("white_duct", MapColor.QUARTZ, 5), STEAM_MAIN = pipe("steam_main", MapColor.SAND, 5.5);
    /** How a slanting spout's low and high ends go on: 0 at a slant, 1 straight down (or up), 2 left, 3 right, 4 ahead (see {@link MillPipes}). */
    public static final IntegerProperty FOOT = IntegerProperty.create("foot", 0, 4), HEAD = IntegerProperty.create("head", 0, 4);
    /** Pipes going down at 45 degrees: their top is at the back, away from the way they face. */
    public static final Block SPOUT = slope("spout", MapColor.COLOR_ORANGE), CREAM_SPOUT = slope("cream_spout", MapColor.SAND), SLOPING_DUCT = slope("sloping_duct", MapColor.QUARTZ);
    public static final Block MESH = register("mill_mesh", p -> new Thing(p, Block.box(0, 0, 7, 16, 16, 9), FACING), thing(MapColor.METAL, SoundType.METAL)),
            SHUTTER = register("mill_shutter", p -> new Thing(p, Block.box(0, 0, 7, 16, 16, 8), FACING, PART), thing(MapColor.QUARTZ, SoundType.METAL));

    public static final Block SIGNS = register("mill_sign", p -> new Thing(p, Block.box(0, 0, 15.5, 16, 16, 16), FACING, SIGN), thing(MapColor.NONE, SoundType.METAL).noCollision()),
            FLOOR_LITTER = register("mill_litter", p -> new Thing(p, Block.box(0, 0, 0, 16, 1, 16), LITTER), thing(MapColor.NONE, SoundType.WOOL).noCollision());

    /** Stair C's steps, and D's lower ones: bare concrete. */
    public static final Block BARE_STAIRS = stairs("bare_stairs", StairSounds.CONCRETE);
    /** The power (see {@link MillPower}), the conveyor over the silos, the grain gone hard in them, and the bridge's half steps. */
    public static final BooleanProperty ON = BooleanProperty.create("on");
    public static final Block FIXTURE = register("mill_fixture", MillFixture::new, thing(MapColor.METAL, SoundType.METAL).dynamicShape());
    public static final Block BONES = register("mill_bones", MillBones::new, thing(MapColor.SAND, SoundType.BONE_BLOCK));
    public static final Block DYNAMO = register("mill_dynamo", MillPower.Dynamo::new, thing(MapColor.COLOR_RED, SoundType.METAL)), BREAKER = register("mill_breaker", MillPower.Breaker::new, thing(MapColor.METAL, SoundType.METAL)),
            CONVEYOR = register("mill_conveyor", p -> new Thing(p, Block.box(0, 0, 0, 16, 12, 16), FACING, MachineBlock.RUNNING), thing(MapColor.METAL, SoundType.METAL)),
            GRAIN = register("mill_grain", Block::new, indestructible(MapColor.WOOD, SoundType.GRAVEL)),
            HOOKS = register("mill_hooks", MillSearch.Hooks::new, thing(MapColor.WOOD, SoundType.WOOD)),
            FLOOR_SLAB = register("mill_floor_slab", net.minecraft.world.level.block.SlabBlock::new, thing(MapColor.STONE, StairSounds.CONCRETE));

    public static final List<Block> ALL = List.of(WHITE, OLD, GREY, FLOOR, OLD_FLOOR, DAMP, DAMP_FLOOR, MUD, TIMBER, VAT, SHEET, WINDOW, GLOW, PAINTED_STAIRS, CREAM_STAIRS, OCHRE_STAIRS, STEEL_STAIRS, COLUMN, OCTAGON, ROUND, KERB, LADDER, YELLOW_TRIM,
            TEAL_PIPE, GREEN_PIPE, CREAM_PIPE, BLACK_PIPE, SPOUT_PIPE, RIBBED, DUCT, SPOUT, CREAM_SPOUT, SLOPING_DUCT, MESH, SHUTTER, SIGNS, FLOOR_LITTER, DYNAMO, BREAKER, CONVEYOR, GRAIN, FLOOR_SLAB, BARE_STAIRS, HOOKS, FIXTURE, STEAM_MAIN, BONES);

    /** Whether this is something you'd stand on in the mill: its floors, stairs, and what lies on them. */
    public static boolean underfoot(BlockState s) {
        return s.is(FLOOR) || s.is(OLD_FLOOR) || s.is(PAINTED_STAIRS) || s.is(CREAM_STAIRS) || s.is(OCHRE_STAIRS) || s.is(STEEL_STAIRS) || s.is(FLOOR_LITTER) || s.is(FLOOR_SLAB) || s.is(BARE_STAIRS) || s.is(GRAIN) || s.is(DAMP_FLOOR) || s.is(MUD) || s.is(MillPlant.GRATING);
    }

    public static void init() {}

    static BlockBehaviour.Properties thing(MapColor c, SoundType s) { return indestructible(c, s).noOcclusion(); }

    private static Block mural(String n, MapColor c) { return register("mill_" + n, p -> new Thing(p, Shapes.block(), A, B, V), indestructible(c, StairSounds.CONCRETE)); }

    private static Block pipe(String n, MapColor c, double r) { return register("mill_" + n, p -> new JointedPipe(p, r), thing(c, SoundType.METAL)); }

    private static Block slope(String n, MapColor c) { return register("mill_" + n, p -> new Thing(p, Shapes.or(Block.box(5, 0, 0, 11, 7, 7), Block.box(5, 5, 5, 11, 11, 11), Block.box(5, 9, 9, 11, 16, 16)), FACING, FOOT, HEAD), thing(c, SoundType.METAL).noCollision()); }

    private static Block stairs(String n, SoundType s) {
        return register("mill_" + n, p -> new BackroomsMod.IndestructibleStairBlock(BackroomsMod.FISHER_MILL_CONCRETE.defaultBlockState(), p), indestructible(MapColor.STONE, s));
    }

    /** Stair A's steps: white risers with a red square at one end, the right or the left as you climb. */
    public static class PaintedStairs extends StairBlock {
        public PaintedStairs(BlockBehaviour.Properties p) {
            super(BackroomsMod.FISHER_MILL_CONCRETE.defaultBlockState(), p);
            registerDefaultState(defaultBlockState().setValue(RIGHT, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(RIGHT);
        }
    }

    /** A wall or floor block as it goes at (x, y, z) in the mill: y counted from its floor's floor. */
    static BlockState at(Block mural, int x, int up, int z, int look) {
        boolean flat = mural == FLOOR || mural == OLD_FLOOR || mural == DAMP_FLOOR || mural == MUD;
        return mural.defaultBlockState().setValue(A, Math.floorMod(flat ? x : x + z, 4)).setValue(B, Math.floorMod(flat ? z : up - 1, 4)).setValue(V, look);
    }

    private static final net.minecraft.world.phys.shapes.VoxelShape IN_THE_WAY = net.minecraft.world.level.block.Block.box(3.2, 9.6, 3.2, 12.8, 16, 12.8);

    /** Whether something Momo's size can walk through (or step over) what's left of the block's room. */
    public static boolean passable(net.minecraft.world.level.block.state.BlockState s) {
        return !net.minecraft.world.phys.shapes.Shapes.joinIsNotEmpty(s.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, net.minecraft.core.BlockPos.ZERO), IN_THE_WAY, net.minecraft.world.phys.shapes.BooleanOp.AND);
    }
}
