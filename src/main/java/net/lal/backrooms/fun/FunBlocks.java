package net.lal.backrooms.fun;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import net.lal.backrooms.FlickeringLightBlock;
import net.lal.backrooms.LightPanelBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** What Level Fun is built of (tools/make_fun.py). All indestructible. WEAR: 0 bright, 1 faded, 2 dull, peeling and stained. */
public final class FunBlocks {
    private FunBlocks() {}

    public static void init() {}

    /** The finishes a side of a wall can have, by their numbers in the wall block. */
    public static final int ORANGE = 0, ORANGE_RED = 1, YELLOW = 2, YELLOW_RED = 3, PEACH = 4, BLUE = 5, GREEN = 6, PINK = 7, STRIPES = 8, PAPER = 9, FOAMED = 10, NEON = 11, TILED = 12, PADS = 13, MUSIC = 14, VINYL = 15;
    public static final int MESSAGES = 76, PICTURES = 20;
    public static final IntegerProperty WEAR = IntegerProperty.create("wear", 0, 2), HUE = IntegerProperty.create("hue", 0, 5);

    private static Block plain(String n, MapColor c, SoundType s) { return register("lf_" + n, Worn::new, indestructible(c, s)); }

    private static Block hardly(String n) { return register("lf_" + n, Block::new, indestructible(MapColor.COLOR_BLACK, SoundType.WOOL)); }

    private static Block hued(String n, SoundType s) { return register("lf_" + n, Hued::new, indestructible(MapColor.COLOR_ORANGE, s)); }

    public static final Block ARCADE = plain("carpet_arcade", MapColor.COLOR_PURPLE, SoundType.WOOL), LOUD = plain("carpet_loud", MapColor.COLOR_RED, SoundType.WOOL), CARPET_ORANGE = plain("carpet_orange", MapColor.COLOR_ORANGE, SoundType.WOOL),
            CARPET_BLUE = plain("carpet_blue", MapColor.COLOR_BLUE, SoundType.WOOL), CARPET_GREEN = plain("carpet_green", MapColor.COLOR_GREEN, SoundType.WOOL), KITCHEN_TILE = plain("kitchen_tile", MapColor.SNOW, SoundType.STONE),
            MAT = plain("black_mat", MapColor.COLOR_BLACK, SoundType.WOOL), CEILING = plain("ceiling", MapColor.SAND, SoundType.STONE), CEILING_DARK = plain("ceiling_dark", MapColor.COLOR_BLACK, SoundType.STONE), CEILING_TILE = plain("ceiling_tile", MapColor.SAND, SoundType.STONE);
    public static final Block SQUARES = hued("squares", SoundType.WOOL), FOAM = hued("foam", SoundType.WOOL), INFLATE = register("lf_inflate", Hued::new, indestructible(MapColor.COLOR_RED, SoundType.SLIME_BLOCK).friction(.8f).bounceRestitution(.9f)), BLOCK = hued("block", SoundType.WOOL);
    /** Plastic balls; what is under and round the deep ones; nets; slides. */
    public static final Block BALLS = register("lf_balls", FunBalls::new, indestructible(MapColor.COLOR_RED, SoundType.CANDLE).noOcclusion().lightLevel(s -> 4).isViewBlocking((a, b, c, d) -> true).isSuffocating((a, b, c) -> false)), SHAFT = hardly("shaft"),
            NET = register("lf_net", p -> new net.minecraft.world.level.block.LadderBlock(p) { @Override protected boolean canSurvive(BlockState s, net.minecraft.world.level.LevelReader l, BlockPos q) { return true; } }, indestructible(MapColor.NONE, SoundType.WOOL).noOcclusion()),
            NET_FLAT = register("lf_net_flat", Block::new, indestructible(MapColor.NONE, SoundType.WOOL).noOcclusion().noCollision()), SLIDE = register("lf_slide", FunBalls.Slide::new, indestructible(MapColor.COLOR_YELLOW, SoundType.WOOD).noOcclusion().friction(.99f));
    public static final Block SMOKE = register("lf_smoke", FunSmoke::new, indestructible(MapColor.NONE, SoundType.WOOL).noOcclusion().noCollision().replaceable());
    public static final Block ROAD = register("lf_road", Road::new, indestructible(MapColor.COLOR_GREEN, SoundType.WOOL));
    public static final Block WALL = register("lf_wall", Wall::new, indestructible(MapColor.COLOR_ORANGE, SoundType.STONE));
    /** The ceiling lights. STYLE: 0 a tray of tubes, 1 a warm bowl, 2 one bare strip, 3 a purple tube, which hardly lights anything. */
    public static final Block LIGHT = register("lf_light", LightPanelBlock::new, indestructible(MapColor.SNOW, SoundType.STONE).lightLevel(s -> !s.getValue(LightPanelBlock.LIT) ? 0 : s.getValue(LightPanelBlock.STYLE) == 3 ? 7 : s.getValue(LightPanelBlock.STYLE) == 2 ? 12 : 14));
    public static final Block LIGHT_FLICKER = register("lf_light_flicker", FlickeringLightBlock::new, indestructible(MapColor.SNOW, SoundType.STONE).lightLevel(s -> s.getValue(FlickeringLightBlock.LIT) ? 13 : 0));
    public static final Block DOOR_RED = door("red"), DOOR_BLUE = door("blue"), DOOR_YELLOW = door("yellow"), DOOR_GREEN = door("green"), DOOR_STEEL = door("steel");
    public static final Block[] DOORS = {DOOR_RED, DOOR_BLUE, DOOR_YELLOW, DOOR_GREEN};
    /** The Entrance Room's double doors, and the one a child painted. */
    public static final Block DOOR_GRAND = register("lf_door_grand", FunDoors.Grand::new, indestructible(MapColor.COLOR_RED, SoundType.WOOD).noOcclusion()), DOOR_PAINTED = register("lf_door_painted", FunDoors.Painted::new, indestructible(MapColor.COLOR_ORANGE, SoundType.WOOD).noOcclusion());
    /** The walls of the Blacklight Tunnel: they glow. */
    public static final Block TUBE = register("lf_tube", Block::new, indestructible(MapColor.COLOR_GREEN, SoundType.SLIME_BLOCK).lightLevel(s -> 5));
    /** The one in the Studio. */
    public static final Block DOOR_BACKSTAGE = register("lf_door_backstage", FunDoors.Painted::new, indestructible(MapColor.WOOD, SoundType.WOOD).noOcclusion());
    public static final Block DOOR_EXIT = register("lf_door_exit", FunDoors.Out::new, indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    public static final Block WRITING = register("lf_writing", Writing::new, indestructible(MapColor.NONE, SoundType.STONE).noOcclusion().noCollision()), MURAL = register("lf_mural", Mural::new, indestructible(MapColor.NONE, SoundType.STONE).noOcclusion().noCollision());

    /** Whether a door is one of the ones between rooms: not the way in, not one that says EXIT. */
    public static boolean inside(BlockState s) { for (Block b : DOORS) if (s.is(b)) return true; return s.is(DOOR_STEEL); }

    private static Block door(String n) { return register("lf_door_" + n, p -> new DoorBlock(BlockSetType.OAK, p) {}, indestructible(MapColor.WOOD, SoundType.WOOD).noOcclusion()); }

    public static class Worn extends Block {
        public Worn(BlockBehaviour.Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(WEAR, 0)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(WEAR); }
    }

    public static class Hued extends Block {
        public Hued(BlockBehaviour.Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(WEAR, 0).setValue(HUE, 0)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(WEAR, HUE); }
    }

    /** One of the sixteen pieces of the carpet with roads on it. */
    public static class Road extends Block {
        public static final IntegerProperty TILE = IntegerProperty.create("tile", 0, 15);

        public Road(BlockBehaviour.Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(WEAR, 0).setValue(TILE, 5)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(WEAR, TILE); }
    }

    /** A wall with a finish on each side: A looks north or west, B south or east. ROW 0 is the bottom, 3 the fourth and everything over it. */
    public static class Wall extends Block {
        public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
        public static final IntegerProperty A = IntegerProperty.create("a", 0, 15), B = IntegerProperty.create("b", 0, 15), ROW = IntegerProperty.create("row", 0, 3);

        public Wall(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.Z).setValue(A, 1).setValue(B, 1).setValue(ROW, 2).setValue(WEAR, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(AXIS, A, B, ROW, WEAR); }
    }

    /** A picture on the wall behind it, three blocks by three, this one its middle. */
    private static abstract class Picture extends Block {
        public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;

        Picture(BlockBehaviour.Properties p) { super(p); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return switch (s.getValue(FACING)) { case NORTH -> Block.box(0, 0, 15, 16, 16, 16); case SOUTH -> Block.box(0, 0, 0, 16, 16, 1); case EAST -> Block.box(0, 0, 0, 1, 16, 16); default -> Block.box(15, 0, 0, 16, 16, 16); };
        }

        @Override
        protected VoxelShape getInteractionShape(BlockState s, BlockGetter l, BlockPos p) { return net.minecraft.world.phys.shapes.Shapes.empty(); }
    }

    public static class Writing extends Picture {
        public static final IntegerProperty TEXT = IntegerProperty.create("text", 0, MESSAGES - 1);

        public Writing(BlockBehaviour.Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(TEXT, 0)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, TEXT); }
    }

    public static class Mural extends Picture {
        public static final IntegerProperty PIC = IntegerProperty.create("pic", 0, PICTURES - 1);

        public Mural(BlockBehaviour.Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PIC, 0).setValue(WEAR, 0)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, PIC, WEAR); }
    }
}
