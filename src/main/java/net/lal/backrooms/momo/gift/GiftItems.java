package net.lal.backrooms.momo.gift;

import java.util.Map;
import java.util.function.Function;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.camp.CampBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** What Momo leaves for people (see {@link Gifts}): the blocks, and the things only she gives. Models by tools/make_momo_gifts.py. */
public final class GiftItems {
    private GiftItems() {}

    /** Opens her note, or the photo (set by the client). */
    public interface Client {
        void note(String text);
        void photo();
    }

    public static Client client;

    /** What a note says. */
    public static final DataComponentType<String> NOTE_TEXT = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id("note_text"),
            DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());
    /** On everything she gives that can be eaten or drunk, real or not, so that nothing about a stack tells which: a random number, below zero if she put something in it. */
    public static final DataComponentType<Integer> FROM_HER = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, id("from_her"),
            DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.INT).build());

    public static final Item NOTE = item("momo_note", new Item.Properties().stacksTo(1), Note::new);
    public static final Item PHOTO = item("sleeping_photo", new Item.Properties().stacksTo(1), Photo::new);
    public static final Item TOOTH = item("human_tooth", new Item.Properties(), Item::new);
    public static final Item HAIR = item("lock_of_hair", new Item.Properties(), Item::new);

    private static Identifier id(String n) {
        return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n);
    }

    private static Item item(String name, Item.Properties props, Function<Item.Properties, Item> make) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id(name));
        return Registry.register(BuiltInRegistries.ITEM, key, make.apply(props.setId(key)));
    }

    private static GiftBlock block(Gifts.Kind k, double[] up, double[] side) {
        ResourceKey<Block> key = ResourceKey.create(Registries.BLOCK, id("momo_gift_" + k.id));
        GiftBlock b = new GiftBlock(BlockBehaviour.Properties.of().mapColor(MapColor.NONE).noCollision().noOcclusion().instabreak().noLootTable()
                .sound(k == Gifts.Kind.WATER || k == Gifts.Kind.BATTERY ? BlockSoundSets.GLASS : BlockSoundSets.WOOL).setId(key), k, up, side);
        return Registry.register(BuiltInRegistries.BLOCK, key, b);
    }

    /** One for each kind; no items of their own (picking one up gives the real thing). */
    public static final Map<Gifts.Kind, GiftBlock> BLOCKS = new java.util.EnumMap<>(Map.of(
            Gifts.Kind.WATER, block(Gifts.Kind.WATER, new double[]{6, 0, 6, 10, 7, 10}, new double[]{5.5, 0, 4, 10.5, 4, 12}),
            Gifts.Kind.CRACKERS, block(Gifts.Kind.CRACKERS, new double[]{4, 0, 3, 13, 6, 12}, new double[]{4, 0, 4, 12, 4, 12}),
            Gifts.Kind.BATTERY, block(Gifts.Kind.BATTERY, new double[]{6.5, 0, 5, 9.5, 2.5, 11}, new double[]{5, 0, 6, 11, 5, 10}),
            Gifts.Kind.CHLORINE, block(Gifts.Kind.CHLORINE, new double[]{4, 0, 5, 13, 6, 12}, new double[]{4, 0, 5, 13, 6, 12}),
            Gifts.Kind.NOTE, block(Gifts.Kind.NOTE, new double[]{5, 0, 4, 11, 1, 12}, new double[]{5, 0, 5, 11, 2, 11}),
            Gifts.Kind.PHOTO, block(Gifts.Kind.PHOTO, new double[]{5, 0, 5.5, 11, 1, 10.5}, new double[]{5, 0, 5.5, 11, 1, 10.5}),
            Gifts.Kind.TOOTH, block(Gifts.Kind.TOOTH, new double[]{6.5, 0, 6.5, 9.5, 1.5, 9.5}, new double[]{6.5, 0, 6.5, 9.5, 1.5, 9.5}),
            Gifts.Kind.HAIR, block(Gifts.Kind.HAIR, new double[]{5, 0, 5, 11, 1.5, 13}, new double[]{5, 0, 5, 11, 1.5, 13}),
            Gifts.Kind.DRAWING, block(Gifts.Kind.DRAWING, new double[]{1, 1, 15, 15, 15, 16}, new double[]{1, 1, 15, 15, 15, 16})));

    public static final BlockEntityType<GiftEntity> ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("momo_gift"),
            net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder.create(GiftEntity::new, BLOCKS.values().toArray(Block[]::new)).build());

    public static void init() {}

    /** A gift lying there. Right-click: you have it, and the block is gone. It never gets in anyone's way (nothing collides with it). */
    public static final class GiftBlock extends BaseEntityBlock {
        public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
        public static final IntegerProperty POSE = IntegerProperty.create("pose", 0, 4);
        public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
        final Gifts.Kind kind;
        private final Map<Direction, VoxelShape> up, side;

        GiftBlock(Properties p, Gifts.Kind kind, double[] up, double[] side) {
            super(p);
            this.kind = kind;
            this.up = CampBlocks.turned(up);
            this.side = CampBlocks.turned(side);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POSE, 0).setValue(WATERLOGGED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, POSE, WATERLOGGED);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return (s.getValue(POSE) == 0 ? up : side).get(s.getValue(FACING));
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
            return Shapes.empty();
        }

        @Override
        protected RenderShape getRenderShape(BlockState s) {
            return RenderShape.MODEL;
        }

        @Override
        protected FluidState getFluidState(BlockState s) {
            return s.getValue(WATERLOGGED) ? Fluids.WATER.getSource() : super.getFluidState(s);
        }

        @Override
        protected BlockState rotate(BlockState s, net.minecraft.world.level.block.Rotation r) {
            return s.setValue(FACING, r.rotate(s.getValue(FACING)));
        }

        @Override
        protected boolean canSurvive(BlockState s, LevelReader l, BlockPos p) {
            if (kind != Gifts.Kind.DRAWING) return Block.canSupportCenter(l, p.below(), Direction.UP);
            BlockPos wall = p.relative(s.getValue(FACING).getOpposite());
            return l.getBlockState(wall).isFaceSturdy(l, wall, s.getValue(FACING));
        }

        @Override
        protected BlockState updateShape(BlockState s, LevelReader l, net.minecraft.world.level.ScheduledTickAccess t, BlockPos p, Direction d, BlockPos q, BlockState n, net.minecraft.util.RandomSource r) {
            if (s.getValue(WATERLOGGED)) t.scheduleTick(p, Fluids.WATER, Fluids.WATER.getTickDelay(l));
            return s.canSurvive(l, p) ? super.updateShape(s, l, t, p, d, q, n, r) : (s.getValue(WATERLOGGED) ? net.minecraft.world.level.block.Blocks.WATER : net.minecraft.world.level.block.Blocks.AIR).defaultBlockState();
        }

        /** Pick block gives the plain thing: nothing about what is in this one. */
        @Override
        protected ItemStack getCloneItemStack(LevelReader l, BlockPos p, BlockState s, boolean data) {
            return kind.item();
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new GiftEntity(pos, state);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (kind == Gifts.Kind.DRAWING) return InteractionResult.PASS;
            if (level instanceof ServerLevel L && player instanceof ServerPlayer p) Gifts.take(L, pos, p);
            return InteractionResult.SUCCESS;
        }

        /** Hitting it picks it up as well. */
        @Override
        public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
            if (kind != Gifts.Kind.DRAWING && level instanceof ServerLevel L && player instanceof ServerPlayer p) Gifts.take(L, pos, p);
            return super.playerWillDestroy(level, pos, state, player);
        }
    }

    /** What the block knows and the player doesn't (it is never sent to clients). */
    public static final class GiftEntity extends BlockEntity {
        String trap = "real", text = "", owner = "";

        public GiftEntity(BlockPos pos, BlockState state) {
            super(ENTITY, pos, state);
        }

        @Override
        protected void saveAdditional(ValueOutput out) {
            super.saveAdditional(out);
            out.putString("trap", trap);
            out.putString("text", text);
            out.putString("owner", owner);
        }

        @Override
        protected void loadAdditional(ValueInput in) {
            super.loadAdditional(in);
            trap = in.getStringOr("trap", "real");
            text = in.getStringOr("text", "");
            owner = in.getStringOr("owner", "");
        }
    }

    public static final class Note extends Item {
        public Note(Properties p) {
            super(p);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level.isClientSide() && client != null) client.note(player.getItemInHand(hand).getOrDefault(NOTE_TEXT, ":)"));
            return InteractionResult.SUCCESS;
        }
    }

    public static final class Photo extends Item {
        public Photo(Properties p) {
            super(p);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (level.isClientSide() && client != null) client.photo();
            return InteractionResult.SUCCESS;
        }
    }
}
