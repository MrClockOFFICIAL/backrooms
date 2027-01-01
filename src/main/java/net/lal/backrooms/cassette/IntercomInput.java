package net.lal.backrooms.cassette;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The PA's tape input: a grey steel panel set in a Level 0 wall at chest height, with a cassette deck behind a smoked flap, a
 * level meter and a red ON AIR lamp. About one section in four has one. Put a tape in and it plays over every speaker within about a
 * hundred blocks instead of the usual broadcast, through the static of the old wiring, until it runs out or you take it back out.
 */
public final class IntercomInput {
    private IntercomInput() {}

    public static final BooleanProperty LOADED = BooleanProperty.create("loaded"), ON_AIR = BooleanProperty.create("on_air");

    public static class Panel extends BaseEntityBlock {
        public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
        static final VoxelShape[] SHAPES = {
                Block.box(3, 2, 0, 13, 14, 4), Block.box(12, 2, 3, 16, 14, 13), Block.box(3, 2, 12, 13, 14, 16), Block.box(0, 2, 3, 4, 14, 13)};   // facing S, W, N, E

        public Panel(BlockBehaviour.Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LOADED, false).setValue(ON_AIR, false));
        }


        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, LOADED, ON_AIR);
        }

        @Override
        public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
            Direction d = ctx.getClickedFace().getAxis().isHorizontal() ? ctx.getClickedFace() : ctx.getHorizontalDirection().getOpposite();
            return defaultBlockState().setValue(FACING, d);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return SHAPES[s.getValue(FACING).get2DDataValue()];
        }

        @Override
        protected RenderShape getRenderShape(BlockState s) {
            return RenderShape.MODEL;
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new Deck(pos, state);
        }

        @Override
        protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!Cassettes.isTape(stack)) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (level instanceof ServerLevel s) insert(s, pos, stack, player);
            return InteractionResult.SUCCESS;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel s) eject(s, pos, player);
            return InteractionResult.SUCCESS;
        }

        @Override
        protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean moved) {
            Broadcasts.stopPanel(pos);
            super.affectNeighborsAfterRemoval(state, level, pos, moved);
        }
    }

    /** The deck behind the flap: the tape in it. */
    public static class Deck extends BlockEntity {
        ItemStack tape = ItemStack.EMPTY;

        public Deck(BlockPos pos, BlockState state) {
            super(DECK, pos, state);
        }

        @Override
        protected void saveAdditional(ValueOutput out) {
            super.saveAdditional(out);
            if (!tape.isEmpty()) out.store("tape", ItemStack.CODEC, tape);
        }

        @Override
        protected void loadAdditional(ValueInput in) {
            super.loadAdditional(in);
            tape = in.read("tape", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        }
    }

    /** A tape into a panel's deck: on air if there's anything on it. */
    public static void insert(ServerLevel level, BlockPos pos, ItemStack stack, Player player) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(PANEL) || !(level.getBlockEntity(pos) instanceof Deck d)) return;
        if (!d.tape.isEmpty()) {
            player.sendOverlayMessage(Component.translatable("block.backrooms.intercom_input.full"));
            return;
        }
        d.tape = stack.split(1);
        d.setChanged();
        level.playSound(null, pos, TapeNet.INSERT, SoundSource.BLOCKS, 0.9f, 0.9f);
        Cassettes.Tape t = Cassettes.tapeOf(d.tape);
        if (t == null) {
            player.sendOverlayMessage(Component.translatable("block.backrooms.intercom_input.blank"));
            level.setBlock(pos, state.setValue(LOADED, true).setValue(ON_AIR, false), Block.UPDATE_ALL);
        } else {
            Broadcasts.startPanel(level.getServer(), pos, t);
            level.setBlock(pos, state.setValue(LOADED, true).setValue(ON_AIR, true), Block.UPDATE_ALL);
            player.sendOverlayMessage(Component.translatable("block.backrooms.intercom_input.on_air", t.title()));
            started++;
        }
    }

    /** The tape back out of a panel (it goes off air). */
    public static void eject(ServerLevel level, BlockPos pos, Player player) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(PANEL) || !(level.getBlockEntity(pos) instanceof Deck d) || d.tape.isEmpty()) return;
        Broadcasts.stopPanel(pos);
        player.getInventory().placeItemBackInInventory(d.tape, net.minecraft.util.Prediction.SERVER_ONLY);
        d.tape = ItemStack.EMPTY;
        d.setChanged();
        level.playSound(null, pos, TapeNet.EJECT, SoundSource.BLOCKS, 0.9f, 0.9f);
        level.setBlock(pos, state.setValue(LOADED, false).setValue(ON_AIR, false), Block.UPDATE_ALL);
    }

    /** Test hook: tapes put on air. */
    public static int started;

    /** A tape ran out: the panel goes off air (the tape stays in until it's taken out). */
    static void finished(MinecraftServer server, BlockPos pos) {
        ServerLevel L0 = net.lal.backrooms.Level0Dimension.level(server);
        if (L0 == null || !L0.isLoaded(pos)) return;
        BlockState s = L0.getBlockState(pos);
        if (s.is(PANEL)) L0.setBlock(pos, s.setValue(ON_AIR, false), Block.UPDATE_ALL);
    }

    public static final Block PANEL = BackroomsMod.register("intercom_input", Panel::new,
            BackroomsMod.indestructible(MapColor.METAL, SoundType.METAL).noOcclusion().lightLevel(s -> s.getValue(ON_AIR) ? 4 : 0));

    public static final BlockEntityType<Deck> DECK = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "intercom_input"), new BlockEntityType<>(Deck::new, java.util.Set.of(PANEL)));

    /** Puts a panel on a wall of this section at chest height, near where the speakers are. */
    public static BlockPos place(ServerLevel level, BlockPos origin, int size, int floorY, java.util.Random r, int flags) {
        for (int t = 0; t < 600; t++) {
            BlockPos q = new BlockPos(origin.getX() + 2 + r.nextInt(size - 4), floorY + 1, origin.getZ() + 2 + r.nextInt(size - 4));
            if (!level.getBlockState(q).isAir() || !level.getBlockState(q.below()).isAir()) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                Block wall = level.getBlockState(q.relative(d)).getBlock();
                if (!BackroomsMod.WALLPAPERS.contains(wall)) continue;
                level.setBlock(q, PANEL.defaultBlockState().setValue(Panel.FACING, d.getOpposite()), flags);
                net.lal.backrooms.Intercoms.near(level, q, d.getOpposite(), flags);
                return q;
            }
        }
        return null;
    }

    public static void init() {}
}
