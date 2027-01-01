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
import net.minecraft.world.level.block.SoundType;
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
        return indestructible(MapColor.STONE, SoundType.STONE);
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
    public static final Block PLASTER = register("col_plaster", Block::new, indestructible(MapColor.SAND, SoundType.STONE));
    public static final Block PLASTER_DARK = register("col_plaster_dark", Block::new, indestructible(MapColor.COLOR_GRAY, SoundType.STONE));
    public static final Block YELLOW_PLASTER = register("col_yellow_plaster", Block::new, indestructible(MapColor.COLOR_YELLOW, SoundType.STONE));
    public static final Block CEILING_TILE = register("col_ceiling_tile", Block::new, stone());
    public static final Block WINDOW = register("col_window", Block::new, indestructible(MapColor.SNOW, SoundType.GLASS).lightLevel(s -> 15));
    // lights: bulbs on a wire (some failing), fluorescent panels, emergency lamps, the slots of daylight in the halls
    public static final BooleanProperty LIT = net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;
    public static final BooleanProperty FAILING = BooleanProperty.create("failing");
    public static final Block BULB = register("col_bulb", Bulb::new, indestructible(MapColor.SNOW, SoundType.GLASS).noOcclusion().noCollision()
            .lightLevel(s -> s.getValue(LIT) ? 12 : 0).randomTicks());
    public static final Block FLUORESCENT = register("col_fluorescent", Fluorescent::new, indestructible(MapColor.SNOW, SoundType.GLASS).lightLevel(s -> s.getValue(LIT) ? 15 : 0).randomTicks());
    public static final Block EMERGENCY_LIGHT = register("col_emergency_light", p -> new DecorBlock.Ghost(p, 4, 6, 13, 12, 10, 16), indestructible(MapColor.COLOR_RED, SoundType.METAL).noOcclusion().lightLevel(s -> 7));
    public static final Block SKYLIGHT = register("col_skylight", Block::new, indestructible(MapColor.SNOW, SoundType.GLASS).lightLevel(s -> 15));
    public static final Block WIRE = register("col_wire", p -> new DecorBlock.Ghost(p, 7, 14, 0, 9, 16, 16), stone().noOcclusion().noCollision());
    // fittings
    public static final Block STEEL_DOOR = register("col_steel_door", p -> new DecorBlock(p, 0, 0, 13, 16, 16, 16), indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    public static final Block STEEL_DOOR_TOP = register("col_steel_door_top", p -> new DecorBlock(p, 0, 0, 13, 16, 16, 16), indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    public static final Block DARK_DOOR = register("col_dark_door", p -> new DecorBlock(p, 0, 0, 14, 16, 16, 16), indestructible(MapColor.COLOR_BLACK, SoundType.WOOD).noOcclusion());
    public static final Block BARRIER = register("col_crowd_barrier", p -> new DecorBlock(p, 0, 0, 7, 16, 14, 9), indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    public static final Block PANEL = register("col_electrical_panel", p -> new DecorBlock(p, 3, 2, 13, 13, 14, 16), indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    public static final Block VENT = register("col_vent", p -> new DecorBlock.Ghost(p, 2, 2, 15, 14, 14, 16), indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    public static final Block DRAIN = register("col_drain", p -> new DecorBlock.Ghost(p, 3, 0, 3, 13, 0.5, 13), stone().noOcclusion());
    public static final Block HATCH = register("col_hatch", p -> new DecorBlock(p, 1, 0, 1, 15, 1, 15), indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    public static final Block RAILING = register("col_railing", p -> new DecorBlock(p, 0, 0, 14, 16, 16, 16), indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    /** Two sides of a block: the one the plain rail has, and the next clockwise. */
    public static final Block RAILING_CORNER = register("col_railing_corner", CornerRail::new, indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    public static final Block BENCH = register("col_bench", p -> new DecorBlock(p, 1, 0, 4, 15, 9, 12), indestructible(MapColor.WOOD, SoundType.WOOD).noOcclusion());
    public static final Block RADIATOR = register("col_radiator", p -> new DecorBlock(p, 1, 2, 12, 15, 12, 16), indestructible(MapColor.SNOW, SoundType.METAL).noOcclusion());
    public static final Block PLANT = register("col_potted_tree", p -> new DecorBlock.Ghost(p, 2, 0, 2, 14, 16, 14), indestructible(MapColor.PLANT, SoundType.GRASS).noOcclusion());
    /** The middle of the three-block Christmas tree (above {@link #PLANT}, below {@link #PLANT_TOP}). */
    public static final Block PLANT_MID = register("col_potted_tree_mid", p -> new DecorBlock.Ghost(p, 2, 0, 2, 14, 16, 14), indestructible(MapColor.PLANT, SoundType.GRASS).noOcclusion());
    /** The top of the three-block Christmas tree (placed above {@link #PLANT_MID}, or above {@link #PLANT} in an older world's two-block tree). */
    public static final Block PLANT_TOP = register("col_potted_tree_top", p -> new DecorBlock.Ghost(p, 3, 0, 3, 13, 16, 13), indestructible(MapColor.PLANT, SoundType.GRASS).noOcclusion());
    public static final Block DEBRIS = register("col_debris", p -> new DecorBlock.Ghost(p, 0, 0, 0, 16, 2, 16), stone().noOcclusion().replaceable());
    public static final Block PUDDLE = register("col_puddle", p -> new DecorBlock.Ghost(p, 0, 0, 0, 16, 0.5, 16), indestructible(MapColor.WATER, SoundType.MUD).noOcclusion().replaceable());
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

    public static final Block TIMBER_POST = register("col_timber_post", TimberPost::new, indestructible(MapColor.WOOD, SoundType.WOOD).noOcclusion());
    public static final Block CABLE_RUN = register("col_cable_run", p -> new DecorBlock.Ghost(p, 0, 12, 14, 16, 15, 16), stone().noOcclusion());
    public static final Block COT = register("col_cot", p -> new DecorBlock(p, 0, 0, 2, 16, 7, 14), indestructible(MapColor.COLOR_GREEN, SoundType.WOOL).noOcclusion());
    public static final Block MAP_BOARD = register("col_map_board", p -> new DecorBlock(p, 0, 0, 14, 16, 16, 16), indestructible(MapColor.WOOD, SoundType.WOOD).noOcclusion());

    /** A sector's code, stencilled on the wall: CODE is the letter (0-7, A-H) times 8 plus the number (0-7). */
    public static final IntegerProperty CODE = IntegerProperty.create("code", 0, 63);
    public static final Block SIGN = register("col_sector_sign", Sign::new, stone().noOcclusion().noCollision());
    /** A survey crew's note pinned to the wall: take it to read it. */
    public static final IntegerProperty NOTE = IntegerProperty.create("note", 0, 15);
    public static final Block SURVEY_NOTE = register("col_survey_note", Note::new, stone().noOcclusion().noCollision());
    /** A framed photograph of her, on a tunnel wall below the Collective (PHOTO 5 is the rare one). Strike it and she cries out. */
    public static final IntegerProperty PHOTO = IntegerProperty.create("photo", 0, 5);
    public static final Block MOMO_PHOTO = register("col_momo_photo", Photo::new, indestructible(MapColor.WOOD, SoundType.WOOD).noOcclusion().noCollision());
    /** The way in from the Potholes: a concrete stair going down into the dark. */
    public static final Block SHAFT = register("col_shaft", Shaft::new, stone().noOcclusion().lightLevel(s -> 2));
    /** The way out: the steel door at the top of a stairwell up to Level 0. */
    public static final Block EXIT_DOOR = register("col_exit_door", Exit::new, indestructible(MapColor.METAL, SoundType.METAL).noOcclusion().lightLevel(s -> 4));
    public static final Block EXIT_DOOR_TOP = register("col_exit_door_top", Exit::new, indestructible(MapColor.METAL, SoundType.METAL).noOcclusion().lightLevel(s -> 4));
    // the redone level's parts (tools/make_collective_parts.py): on a wall unless they say otherwise
    /** A tube in a wire guard under a ceiling, along x or z; a failing one goes on and off like {@link #BULB}. */
    public static final Block STRIP_LIGHT = register("col_strip_light", StripLight::new, indestructible(MapColor.SNOW, SoundType.GLASS).noOcclusion().noCollision()
            .lightLevel(s -> s.getValue(LIT) ? 14 : 0).randomTicks());
    public static final Block LITTLE_ROOM = register("col_little_room", LittleRoom::new, BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(.6f).noOcclusion().lightLevel(s -> 12));
    public static final Block BULKHEAD_LIGHT = register("col_bulkhead_light", p -> new DecorBlock.Ghost(p, 3, 4, 12, 13, 16, 16), indestructible(MapColor.METAL, SoundType.METAL).noOcclusion().lightLevel(s -> 11));
    /** The top quarter of a block, all the way across: the edge of a floor, a shelf along a wall. */
    public static final Block LEDGE = register("col_ledge", p -> new DecorBlock(p, 0, 12, 0, 16, 16, 16), stone().noOcclusion());
    public static final Block FIN = register("col_fin", p -> new DecorBlock(p, 5.5, 0, 6, 10.5, 16, 16), stone().noOcclusion());
    public static final Block PARAPET = register("col_parapet", p -> new DecorBlock(p, 0, 0, 10, 16, 16, 16), stone().noOcclusion());
    public static final Block COFFER = register("col_coffer", Block::new, stone().noOcclusion());
    /** A steel walkway's floor, level with the top of the block. */
    public static final Block GRATING = register("col_grating", p -> new DecorBlock(p, 0, 14, 0, 16, 16, 16), indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    public static final Block PIPES = register("col_pipes", p -> new DecorBlock.Ghost(p, 0, 2, 10, 16, 15, 16), indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    public static final Block DUCT = register("col_duct", p -> new DecorBlock(p, 0, 4, 1, 16, 16, 15), indestructible(MapColor.METAL, SoundType.METAL).noOcclusion());
    /** The survey crews' chalk: 0 nothing this way, 1 left, 2 right, 3 on up. (As you face the wall.) */
    public static final IntegerProperty WAY = IntegerProperty.create("way", 0, 3);
    public static final Block CHALK = register("col_chalk", Chalk::new, stone().noOcclusion().noCollision().replaceable());

    public static class StripLight extends Bulb {
        public static final net.minecraft.world.level.block.state.properties.EnumProperty<Direction.Axis> AXIS = net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_AXIS;

        public StripLight(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(LIT, true).setValue(FAILING, false).setValue(AXIS, Direction.Axis.X));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(AXIS);
        }

        @Override
        public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c) {
            return defaultBlockState().setValue(AXIS, c.getHorizontalDirection().getAxis());
        }

        @Override
        protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState s, net.minecraft.world.level.BlockGetter l, BlockPos p, net.minecraft.world.phys.shapes.CollisionContext c) {
            return s.getValue(AXIS) == Direction.Axis.X ? Block.box(0, 11, 5, 16, 16, 11) : Block.box(5, 11, 0, 11, 16, 16);
        }
    }

    public static class Chalk extends OnWall {
        public Chalk(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(WAY, 1));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, WAY);
        }
    }

    /** The endless stair: stepping on its top landing puts you back on the identical landing at its foot. */
    public static final Block LOOP = register("col_stair_loop", Loop::new, stone().noOcclusion().noCollision().replaceable());

    // the four newer areas (tools/make_collective_copies.py)
    public static final Block PRESSED = register("col_pressed", Block::new, stone()), PEBBLEDASH = register("col_pebbledash", Block::new, stone()),
            STEEL_PLATE = register("col_steel_plate", Block::new, indestructible(MapColor.METAL, SoundType.METAL)), SLATS = register("col_slats", Block::new, indestructible(MapColor.WOOD, SoundType.WOOD)),
            RUNNER = register("col_runner", Block::new, indestructible(MapColor.COLOR_RED, SoundType.WOOL)), FLAT_WINDOW = register("col_flat_window", Block::new, indestructible(MapColor.COLOR_BLACK, SoundType.GLASS)),
            FLAT_WINDOW_LIT = register("col_flat_window_lit", Block::new, indestructible(MapColor.COLOR_YELLOW, SoundType.GLASS).lightLevel(s -> 9));

    /** The underside of a drain, at the top of the long ladder: pushed, it opens beside a pool. */
    public static final Block WAY_UP = register("col_way_up", WayUp::new, indestructible(MapColor.METAL, SoundType.METAL));

    public static class WayUp extends Block {
        public WayUp(BlockBehaviour.Properties p) {
            super(p);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (player instanceof ServerPlayer sp) net.lal.backrooms.pools.Poolrooms.enterFromBelow(sp);
            return InteractionResult.SUCCESS;
        }
    }

    public static final List<Block> ALL = List.of(CONCRETE, CONCRETE_BOARD, CONCRETE_STAINED, CONCRETE_CRACKED, CONCRETE_DAMP, CONCRETE_DARK, FLOOR, FLOOR_SLABS, STAIRS, ROCK,
            TILE, CHECKER, PLASTER, PLASTER_DARK, YELLOW_PLASTER, CEILING_TILE, WINDOW, BULB, FLUORESCENT, EMERGENCY_LIGHT, SKYLIGHT, WIRE, STEEL_DOOR, STEEL_DOOR_TOP,
            DARK_DOOR, BARRIER, PANEL, VENT, DRAIN, HATCH, RAILING, RAILING_CORNER, BENCH, RADIATOR, PLANT, PLANT_MID, PLANT_TOP, DEBRIS, PUDDLE, TIMBER_POST, CABLE_RUN, COT, MAP_BOARD, SIGN, SURVEY_NOTE,
            SHAFT, EXIT_DOOR, EXIT_DOOR_TOP, LITTLE_ROOM, STRIP_LIGHT, BULKHEAD_LIGHT, LEDGE, FIN, PARAPET, COFFER, GRATING, PIPES, DUCT, CHALK, WAY_UP, PRESSED, PEBBLEDASH, STEEL_PLATE, SLATS, RUNNER, FLAT_WINDOW, FLAT_WINDOW_LIT);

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
                player.getInventory().placeItemBackInInventory(net.lal.backrooms.rdd.Rdd.document(Collective.note(s, state.getValue(NOTE))),
                        net.minecraft.util.Prediction.SERVER_ONLY);
                s.removeBlock(pos, false);
                s.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1f, 1f);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** The first room, very small, in a box with no front. There's one in a world, and it stands on the floor of the room it's of. */
    public static class LittleRoom extends DecorBlock {
        /** Where it was found, as against wherever somebody has put it. */
        public static final net.minecraft.world.level.block.state.properties.BooleanProperty FIRST = net.minecraft.world.level.block.state.properties.BooleanProperty.create("first");

        public LittleRoom(BlockBehaviour.Properties p) {
            super(p, 1, 0, 2, 15, 10, 14);
            registerDefaultState(defaultBlockState().setValue(FIRST, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(FIRST);
        }

        @Override
        protected void affectNeighborsAfterRemoval(BlockState s, ServerLevel L, BlockPos at, boolean moved) {
            super.affectNeighborsAfterRemoval(s, L, at, moved);
            if (s.getValue(FIRST)) Collective.littleTaken(L);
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

    public static void init() { CollectiveThings.init(); }
}
