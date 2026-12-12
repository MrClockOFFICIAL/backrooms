package net.lal.backrooms.collective;

import static net.lal.backrooms.BackroomsMod.indestructible;
import static net.lal.backrooms.BackroomsMod.register;

import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level94.DecorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;

/** The Collective's blocks (tools/make_collective.py): concrete in its moods, institutional finishes, fittings, and its few working parts. */
public final class CollectiveBlocks {
    private CollectiveBlocks() {}

    static BlockBehaviour.Properties stone() {
        return indestructible(MapColor.STONE, BlockSoundSets.STONE);
    }

    // concrete: raw board-marked, smooth, stained, cracked, damp, dark; and the floor
    public static final Block CONCRETE = register("col_concrete", Block::new, stone());
    public static final Block CONCRETE_BOARD = register("col_concrete_board", Block::new, stone());
    public static final Block CONCRETE_STAINED = register("col_concrete_stained", Block::new, stone());
    public static final Block CONCRETE_CRACKED = register("col_concrete_cracked", Block::new, stone());
    public static final Block CONCRETE_DAMP = register("col_concrete_damp", Block::new, stone());
    public static final Block CONCRETE_DARK = register("col_concrete_dark", Block::new, stone());
    public static final Block FLOOR = register("col_floor", Block::new, stone());
    public static final Block FLOOR_SLABS = register("col_floor_slabs", Block::new, stone());
    public static final Block STAIRS = register("col_concrete_stairs", p -> new BackroomsMod.IndestructibleStairBlock(CONCRETE.defaultBlockState(), p), stone());
    public static final Block ROCK = register("col_rock", Block::new, stone());
    // institutional: tiles, plaster, the yellow ward
    public static final Block TILE = register("col_tile", Block::new, stone());
    public static final Block CHECKER = register("col_checker_tile", Block::new, stone());
    public static final Block PLASTER = register("col_plaster", Block::new, indestructible(MapColor.SAND, BlockSoundSets.STONE));
    public static final Block PLASTER_DARK = register("col_plaster_dark", Block::new, indestructible(MapColor.COLOR_GRAY, BlockSoundSets.STONE));
    public static final Block YELLOW_PLASTER = register("col_yellow_plaster", Block::new, indestructible(MapColor.COLOR_YELLOW, BlockSoundSets.STONE));
    public static final Block CEILING_TILE = register("col_ceiling_tile", Block::new, stone());
    public static final Block WINDOW = register("col_window", Block::new, indestructible(MapColor.SNOW, BlockSoundSets.GLASS).lightLevel(s -> 15));
    // lights: bulbs on a wire (some failing), fluorescent panels, emergency lamps, the slots of daylight in the halls
    public static final BooleanProperty LIT = net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
    public static final BooleanProperty FAILING = BooleanProperty.create("failing");
    public static final Block BULB = register("col_bulb", Bulb::new, indestructible(MapColor.SNOW, BlockSoundSets.GLASS).noOcclusion().noCollision()
            .lightLevel(s -> s.getValue(LIT) ? 12 : 0).randomTicks());
    public static final Block FLUORESCENT = register("col_fluorescent", Fluorescent::new, indestructible(MapColor.SNOW, BlockSoundSets.GLASS).lightLevel(s -> s.getValue(LIT) ? 15 : 0).randomTicks());
    public static final Block EMERGENCY_LIGHT = register("col_emergency_light", p -> new DecorBlock.Ghost(p, 4, 6, 13, 12, 10, 16), indestructible(MapColor.COLOR_RED, BlockSoundSets.METAL).noOcclusion().lightLevel(s -> 7));
    public static final Block SKYLIGHT = register("col_skylight", Block::new, indestructible(MapColor.SNOW, BlockSoundSets.GLASS).lightLevel(s -> 15));
    public static final Block WIRE = register("col_wire", p -> new DecorBlock.Ghost(p, 7, 14, 0, 9, 16, 16), stone().noOcclusion().noCollision());
    // fittings
    public static final Block STEEL_DOOR = register("col_steel_door", p -> new DecorBlock(p, 0, 0, 13, 16, 16, 16), indestructible(MapColor.METAL, BlockSoundSets.METAL).noOcclusion());
    public static final Block STEEL_DOOR_TOP = register("col_steel_door_top", p -> new DecorBlock(p, 0, 0, 13, 16, 16, 16), indestructible(MapColor.METAL, BlockSoundSets.METAL).noOcclusion());
    public static final Block DARK_DOOR = register("col_dark_door", p -> new DecorBlock(p, 0, 0, 14, 16, 16, 16), indestructible(MapColor.COLOR_BLACK, BlockSoundSets.WOOD).noOcclusion());
    public static final Block BARRIER = register("col_crowd_barrier", p -> new DecorBlock(p, 0, 0, 7, 16, 14, 9), indestructible(MapColor.METAL, BlockSoundSets.METAL).noOcclusion());
    public static final Block PANEL = register("col_electrical_panel", p -> new DecorBlock(p, 3, 2, 13, 13, 14, 16), indestructible(MapColor.METAL, BlockSoundSets.METAL).noOcclusion());
    public static final Block VENT = register("col_vent", p -> new DecorBlock.Ghost(p, 2, 2, 15, 14, 14, 16), indestructible(MapColor.METAL, BlockSoundSets.METAL).noOcclusion());
    public static final Block DRAIN = register("col_drain", p -> new DecorBlock.Ghost(p, 3, 0, 3, 13, 0.5, 13), stone().noOcclusion());
    public static final Block HATCH = register("col_hatch", p -> new DecorBlock(p, 1, 0, 1, 15, 1, 15), indestructible(MapColor.METAL, BlockSoundSets.METAL).noOcclusion());
    public static final Block RAILING = register("col_railing", p -> new DecorBlock(p, 0, 0, 14, 16, 16, 16), indestructible(MapColor.METAL, BlockSoundSets.METAL).noOcclusion());
    public static final Block BENCH = register("col_bench", p -> new DecorBlock(p, 1, 0, 4, 15, 9, 12), indestructible(MapColor.WOOD, BlockSoundSets.WOOD).noOcclusion());
    public static final Block RADIATOR = register("col_radiator", p -> new DecorBlock(p, 1, 2, 12, 15, 12, 16), indestructible(MapColor.SNOW, BlockSoundSets.METAL).noOcclusion());
    public static final Block PLANT = register("col_potted_tree", p -> new DecorBlock.Ghost(p, 2, 0, 2, 14, 16, 14), indestructible(MapColor.PLANT, BlockSoundSets.GRASS).noOcclusion());
    /** The middle of the three-block Christmas tree (above {@link #PLANT}, below {@link #PLANT_TOP}). */
    public static final Block PLANT_MID = register("col_potted_tree_mid", p -> new DecorBlock.Ghost(p, 2, 0, 2, 14, 16, 14), indestructible(MapColor.PLANT, BlockSoundSets.GRASS).noOcclusion());
    /** The top of the three-block Christmas tree (placed above {@link #PLANT_MID}, or above {@link #PLANT} in an older world's two-block tree). */
    public static final Block PLANT_TOP = register("col_potted_tree_top", p -> new DecorBlock.Ghost(p, 3, 0, 3, 13, 16, 13), indestructible(MapColor.PLANT, BlockSoundSets.GRASS).noOcclusion());
    public static final Block DEBRIS = register("col_debris", p -> new DecorBlock.Ghost(p, 0, 0, 0, 16, 2, 16), stone().noOcclusion().replaceable());
    public static final Block PUDDLE = register("col_puddle", p -> new DecorBlock.Ghost(p, 0, 0, 0, 16, 0.5, 16), indestructible(MapColor.WATER, BlockSoundSets.MUD).noOcclusion().replaceable());
    /**
     * A mine's timber post: a square post thinner than the block. (It used to be a full opaque cube with this thin model, so the game
     * hid the faces of the floor and walls round it, and the sky showed through the gaps beside every post.)
     */
    public static class TimberPost extends RotatedPillarBlock {
        public TimberPost(BlockBehaviour.Properties p) {
            super(p);
        }

        @Override
        protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter l, BlockPos p, net.minecraft.world.phys.shapes.CollisionContext c) {
            return switch (s.getValue(AXIS)) {
                case X -> Block.box(0, 3, 3, 16, 13, 13);
                case Z -> Block.box(3, 3, 0, 13, 13, 16);
                default -> Block.box(3, 0, 3, 13, 16, 13);
            };
        }
    }

    public static final Block TIMBER_POST = register("col_timber_post", TimberPost::new, indestructible(MapColor.WOOD, BlockSoundSets.WOOD).noOcclusion());
    public static final Block CABLE_RUN = register("col_cable_run", p -> new DecorBlock.Ghost(p, 0, 12, 14, 16, 15, 16), stone().noOcclusion());
    public static final Block COT = register("col_cot", p -> new DecorBlock(p, 0, 0, 2, 16, 7, 14), indestructible(MapColor.COLOR_GREEN, BlockSoundSets.WOOL).noOcclusion());
    public static final Block MAP_BOARD = register("col_map_board", p -> new DecorBlock(p, 0, 0, 14, 16, 16, 16), indestructible(MapColor.WOOD, BlockSoundSets.WOOD).noOcclusion());

    /** A sector's code, stencilled on the wall: CODE is the letter (0-7, A-H) times 8 plus the number (0-7). */
    public static final IntegerProperty CODE = IntegerProperty.create("code", 0, 63);
    public static final Block SIGN = register("col_sector_sign", Sign::new, stone().noOcclusion().noCollision());
    /** A survey crew's note pinned to the wall: take it to read it. */
    public static final IntegerProperty NOTE = IntegerProperty.create("note", 0, 15);
    public static final Block SURVEY_NOTE = register("col_survey_note", Note::new, stone().noOcclusion().noCollision());
    /** A framed photograph of her, on a tunnel wall below the Collective (PHOTO 5 is the rare one). Strike it and she cries out. */
    public static final IntegerProperty PHOTO = IntegerProperty.create("photo", 0, 5);
    public static final Block MOMO_PHOTO = register("col_momo_photo", Photo::new, indestructible(MapColor.WOOD, BlockSoundSets.WOOD).noOcclusion().noCollision());
    /** The way in from the Potholes: a concrete stair going down into the dark. */
    public static final Block SHAFT = register("col_shaft", Shaft::new, stone().noOcclusion().lightLevel(s -> 2));
    /** The way out: the steel door at the top of a stairwell up to Level 0. */
    public static final Block EXIT_DOOR = register("col_exit_door", Exit::new, indestructible(MapColor.METAL, BlockSoundSets.METAL).noOcclusion().lightLevel(s -> 4));
    public static final Block EXIT_DOOR_TOP = register("col_exit_door_top", Exit::new, indestructible(MapColor.METAL, BlockSoundSets.METAL).noOcclusion().lightLevel(s -> 4));
    /** The endless stair: stepping on its top landing puts you back on the identical landing at its foot. */
    public static final Block LOOP = register("col_stair_loop", Loop::new, stone().noOcclusion().noCollision().replaceable());

    public static final List<Block> ALL = List.of(CONCRETE, CONCRETE_BOARD, CONCRETE_STAINED, CONCRETE_CRACKED, CONCRETE_DAMP, CONCRETE_DARK, FLOOR, FLOOR_SLABS, STAIRS, ROCK,
            TILE, CHECKER, PLASTER, PLASTER_DARK, YELLOW_PLASTER, CEILING_TILE, WINDOW, BULB, FLUORESCENT, EMERGENCY_LIGHT, SKYLIGHT, WIRE, STEEL_DOOR, STEEL_DOOR_TOP,
            DARK_DOOR, BARRIER, PANEL, VENT, DRAIN, HATCH, RAILING, BENCH, RADIATOR, PLANT, PLANT_MID, PLANT_TOP, DEBRIS, PUDDLE, TIMBER_POST, CABLE_RUN, COT, MAP_BOARD, SIGN, SURVEY_NOTE,
            SHAFT, EXIT_DOOR, EXIT_DOOR_TOP);

    /** A bulb on its wire: a failing one goes out (and comes back) now and then. */
    public static class Bulb extends Block {
        public Bulb(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(LIT, true).setValue(FAILING, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(LIT, FAILING);
        }

        @Override
        protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter l, BlockPos p, net.minecraft.world.phys.shapes.CollisionContext c) {
            return Block.box(6, 6, 6, 10, 16, 10);
        }

        @Override
        protected boolean isRandomlyTicking(BlockState s) {
            return s.getValue(FAILING);
        }

        @Override
        protected void randomTick(BlockState s, ServerLevel level, BlockPos pos, RandomSource r) {
            if (r.nextInt(3) == 0) {
                level.setBlock(pos, s.setValue(LIT, !s.getValue(LIT)), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.REDSTONE_TORCH_BURNOUT, SoundSource.BLOCKS, 0.3f, 1.6f);
            }
        }
    }

    public static class Fluorescent extends Bulb {
        public Fluorescent(BlockBehaviour.Properties p) {
            super(p);
        }

        @Override
        protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter l, BlockPos p, net.minecraft.world.phys.shapes.CollisionContext c) {
            return net.minecraft.world.phys.shapes.Shapes.block();
        }
    }

    /** Something flat on a wall (a sign, a note). */
    public abstract static class OnWall extends net.minecraft.world.level.block.HorizontalDirectionalBlock {
        protected OnWall(BlockBehaviour.Properties p) {
            super(p);
        }

        @Override
        protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter l, BlockPos p, net.minecraft.world.phys.shapes.CollisionContext c) {
            return switch (s.getValue(FACING)) {
                case SOUTH -> Block.box(0, 0, 0, 16, 16, 1);
                case EAST -> Block.box(0, 0, 0, 1, 16, 16);
                case WEST -> Block.box(15, 0, 0, 16, 16, 16);
                default -> Block.box(0, 0, 15, 16, 16, 16);
            };
        }
    }

    public static class Sign extends OnWall {
        public Sign(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CODE, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, CODE);
        }
    }

    public static class Photo extends OnWall {
        public Photo(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PHOTO, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, PHOTO);
        }

        @Override
        protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
            if (level instanceof ServerLevel s && player instanceof ServerPlayer sp) net.lal.backrooms.fisher_mill.MomoDen.struck(s, pos, sp);
        }
    }

    public static class Note extends OnWall {
        public Note(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(NOTE, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, NOTE);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel s) {
                player.getInventory().placeItemBackInInventory(net.lal.backrooms.rdd.Rdd.document(Collective.NOTE_BASE + state.getValue(NOTE) % Collective.NOTES),
                        net.minecraft.util.Prediction.SERVER_ONLY);
                s.removeBlock(pos, false);
                s.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1f, 1f);
            }
            return InteractionResult.SUCCESS;
        }
    }

    public static class Shaft extends Block {
        public Shaft(BlockBehaviour.Properties p) {
            super(p);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (player instanceof ServerPlayer sp) Collective.enterFromShaft(sp, pos);
            return InteractionResult.SUCCESS;
        }
    }

    /** A door out is two blocks tall and has no collision: walk into it (or use it) and you are out. */
    public static class Exit extends DecorBlock.Ghost {
        public Exit(BlockBehaviour.Properties p) {
            super(p, 0, 0, 13, 16, 16, 16);
        }

        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier fx, boolean b) {
            if (entity instanceof ServerPlayer sp && !sp.isSpectator()) Collective.leave(sp);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (player instanceof ServerPlayer sp) Collective.leave(sp);
            return InteractionResult.SUCCESS;
        }
    }

    public static class Loop extends Block {
        public Loop(BlockBehaviour.Properties p) {
            super(p);
        }

        @Override
        protected net.minecraft.world.level.block.RenderShape getRenderShape(BlockState s) {
            return net.minecraft.world.level.block.RenderShape.INVISIBLE;
        }

        @Override
        protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter l, BlockPos p, net.minecraft.world.phys.shapes.CollisionContext c) {
            return net.minecraft.world.phys.shapes.Shapes.empty();
        }

        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier fx, boolean b) {
            if (level instanceof ServerLevel s && entity instanceof ServerPlayer p) Collective.loopStair(s, pos, p);
        }
    }

    public static void init() {}
}
