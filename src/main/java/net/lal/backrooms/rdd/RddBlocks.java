package net.lal.backrooms.rdd;

import java.util.EnumMap;
import java.util.Map;

import net.lal.backrooms.rdd.Rdd.Part;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The device's blocks: its parts (one set per tier), the rift it opens, and the research pieces found in the facilities. */
public final class RddBlocks {
    private RddBlocks() {}

    /** Anything that is part of a device: which part, of which tier (1-3). */
    public interface PartOf {
        Part part();

        int tier();
    }

    /** Set on a finished ring's casing, coils and core: the machine then draws the whole ring itself, smooth, and the blocks hide. */
    public static final BooleanProperty FORMED = BooleanProperty.create("formed");

    /** The ring's casing. */
    public static class Casing extends Block implements PartOf {
        final int tier;

        public Casing(BlockBehaviour.Properties p, int tier) {
            super(p);
            this.tier = tier;
            registerDefaultState(stateDefinition.any().setValue(FORMED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FORMED);
        }

        @Override
        protected RenderShape getRenderShape(BlockState s) {
            return s.getValue(FORMED) ? RenderShape.INVISIBLE : RenderShape.MODEL;
        }

        public Part part() { return Part.CASING; }

        public int tier() { return tier; }
    }

    /** A coil, a core, a regulator, a control assembly: faces a way. */
    public static class Piece extends HorizontalDirectionalBlock implements PartOf {
        final Part part;
        final int tier;

        public Piece(BlockBehaviour.Properties p, Part part, int tier) {
            super(p);
            this.part = part;
            this.tier = tier;
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FORMED, false));
        }

        @Override
        protected RenderShape getRenderShape(BlockState s) {
            return s.getValue(FORMED) ? RenderShape.INVISIBLE : RenderShape.MODEL;
        }

        public Part part() { return part; }

        public int tier() { return tier; }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, FORMED);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }
    }

    /**
     * A rudimentary part that wears with use: wear 0-2, and at 3 it has burnt out (it stops counting as part of the machine until
     * it's mended). Mended, all the way, with an iron ingot. Nothing is ever destroyed.
     */
    public static class Worn extends Piece {
        public static final IntegerProperty WEAR = IntegerProperty.create("wear", 0, 3);

        public Worn(BlockBehaviour.Properties p, Part part, int tier) {
            super(p, part, tier);
            registerDefaultState(defaultBlockState().setValue(WEAR, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, FORMED, WEAR);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!stack.is(Items.IRON_INGOT) || state.getValue(WEAR) == 0) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (level instanceof ServerLevel s) {
                s.setBlock(pos, state.setValue(WEAR, 0), Block.UPDATE_ALL);
                stack.consume(1, player);
                s.playSound(null, pos, SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.5f, 1.4f);
                player.sendOverlayMessage(Component.translatable("rdd.backrooms.repaired", state.getBlock().getName()));
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** The computer interface: the machine's brain (it holds the machine's state and runs it). */
    public static class Computer extends BaseEntityBlock implements PartOf {
        public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
        /** A cassette in its drive (it shows in the slot). */
        public static final BooleanProperty LOADED = BooleanProperty.create("loaded");
        final int tier;

        public Computer(BlockBehaviour.Properties p, int tier) {
            super(p);
            this.tier = tier;
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LOADED, false));
        }

        public Part part() { return Part.COMPUTER; }

        public int tier() { return tier; }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, LOADED);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return RenderShape.MODEL;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new RddController(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return level.isClientSide() ? null : createTickerHelper(type, Rdd.CONTROLLER, RddController::serverTick);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (net.lal.backrooms.cassette.Cassettes.isTape(stack)) {                   // a cassette into the drive
                if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof RddController c && !c.insertCassette(stack, player))
                    player.sendOverlayMessage(Component.translatable("cassette.backrooms.drive_full"));
                return InteractionResult.SUCCESS;
            }
            if (!(stack.getItem() instanceof Rdd.Module)) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (level instanceof ServerLevel && level.getBlockEntity(pos) instanceof RddController c) c.install(stack, player);
            return InteractionResult.SUCCESS;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof RddController c) {
                if (sp.isShiftKeyDown() && !c.cassette().isEmpty()) c.ejectCassette(sp);           // sneak: the tape out
                else c.openDesktop(sp);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** A generator: burns fuel into its store of power. */
    public static class Generator extends BaseEntityBlock implements PartOf {
        public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
        public static final BooleanProperty LIT = BlockStateProperties.LIT;
        final int tier;

        public Generator(BlockBehaviour.Properties p, int tier) {
            super(p);
            this.tier = tier;
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
        }

        public Part part() { return Part.GENERATOR; }

        public int tier() { return tier; }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, LIT);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return RenderShape.MODEL;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new RddGenerator(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return level.isClientSide() ? null : createTickerHelper(type, Rdd.GENERATOR, RddGenerator::serverTick);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (level.getBlockEntity(pos) instanceof RddGenerator g) {
                if (!g.accepts(stack)) {
                    if (!stack.isEmpty() && !level.isClientSide()) player.sendOverlayMessage(Component.translatable("rdd.backrooms.fuel_refused", Component.translatable("rdd.backrooms.tier." + tier)));
                    return stack.isEmpty() ? InteractionResult.TRY_WITH_EMPTY_HAND : InteractionResult.SUCCESS;
                }
                if (level instanceof ServerLevel) g.feed(stack, player);
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide() && level.getBlockEntity(pos) instanceof RddGenerator g) player.sendOverlayMessage(g.describe());
            return InteractionResult.SUCCESS;
        }
    }

    /** Insulated cable: joins up with its neighbours (other cable, and any part of a device). */
    public static class Cable extends Block implements PartOf {
        public static final Map<Direction, BooleanProperty> SIDES = new EnumMap<>(Map.of(Direction.NORTH, BlockStateProperties.NORTH,
                Direction.SOUTH, BlockStateProperties.SOUTH, Direction.EAST, BlockStateProperties.EAST, Direction.WEST, BlockStateProperties.WEST,
                Direction.UP, BlockStateProperties.UP, Direction.DOWN, BlockStateProperties.DOWN));
        private static final VoxelShape CORE = Block.box(5, 5, 5, 11, 11, 11);
        private static final Map<Direction, VoxelShape> ARMS = new EnumMap<>(Direction.class);
        static {
            ARMS.put(Direction.NORTH, Block.box(5, 5, 0, 11, 11, 5));
            ARMS.put(Direction.SOUTH, Block.box(5, 5, 11, 11, 11, 16));
            ARMS.put(Direction.WEST, Block.box(0, 5, 5, 5, 11, 11));
            ARMS.put(Direction.EAST, Block.box(11, 5, 5, 16, 11, 11));
            ARMS.put(Direction.DOWN, Block.box(5, 0, 5, 11, 5, 11));
            ARMS.put(Direction.UP, Block.box(5, 11, 5, 11, 16, 11));
        }
        final int tier;

        public Cable(BlockBehaviour.Properties p, int tier) {
            super(p);
            this.tier = tier;
            BlockState s = stateDefinition.any();
            for (BooleanProperty b : SIDES.values()) s = s.setValue(b, false);
            registerDefaultState(s);
        }

        public Part part() { return Part.CABLE; }

        public int tier() { return tier; }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            for (BooleanProperty p : SIDES.values()) b.add(p);
        }

        static boolean joins(BlockState s) {
            return s.getBlock() instanceof PartOf || s.getBlock() instanceof RddInstall.Wired;
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            BlockState s = defaultBlockState();
            for (Direction d : Direction.values()) s = s.setValue(SIDES.get(d), joins(ctx.getLevel().getBlockState(ctx.getClickedPos().relative(d))));
            return s;
        }

        @Override
        protected BlockState updateShape(BlockState s, LevelReader l, ScheduledTickAccess t, BlockPos p, Direction d, BlockPos np, BlockState ns, RandomSource r) {
            return s.setValue(SIDES.get(d), joins(ns));
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            VoxelShape v = CORE;
            for (Direction d : Direction.values()) if (s.getValue(SIDES.get(d))) v = Shapes.or(v, ARMS.get(d));
            return v;
        }
    }

    /**
     * The rift: a sheet of blocks in the machine's opening (5 x 7) or a narrower one at the far end (1 x 3). Each block shows its
     * piece of one big animated picture of where it goes (PART is its column * 7 + row). Walk into it to go through.
     */
    public static class Rift extends Block {
        public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 34);
        public static final BooleanProperty OUTWARD = BooleanProperty.create("outward");
        /** In a machine's ring the rift is drawn by the machine itself (a round window); these blocks only take you through. */
        public static final BooleanProperty HIDDEN = BooleanProperty.create("hidden");
        private static final VoxelShape X = Block.box(0, 0, 7, 16, 16, 9), Z = Block.box(7, 0, 0, 9, 16, 16);

        public Rift(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(PART, 0).setValue(OUTWARD, false).setValue(HIDDEN, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(AXIS, PART, OUTWARD, HIDDEN);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return s.getValue(AXIS) == Direction.Axis.X ? X : Z;
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return Shapes.empty();
        }

        @Override
        protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier fx, boolean b) {
            if (level instanceof ServerLevel s && entity instanceof ServerPlayer p) RddPortals.enter(s, pos, p);
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
            if (r.nextInt(state.getValue(HIDDEN) ? 30 : 6) != 0) return;
            level.addParticle(net.minecraft.core.particles.ParticleTypes.END_ROD, pos.getX() + r.nextDouble(), pos.getY() + r.nextDouble(), pos.getZ() + r.nextDouble(),
                    (r.nextDouble() - 0.5) * 0.02, (r.nextDouble() - 0.5) * 0.02, (r.nextDouble() - 0.5) * 0.02);
        }
    }
}
