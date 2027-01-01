package net.lal.backrooms.clock;


import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** What was for mending the hidden bunker's ring. That bunker is gone [ANSWER 30 Dec: "Move it to the Base"; see {@link TownGate}]; these stay registered so that worlds which have them still open. */
public final class TownBunker {
    private TownBunker() {}

    public static final Block GAP = BackroomsMod.register("clock_ring_gap", GapBlock::new, BlockBehaviour.Properties.of().sound(SoundType.COPPER).strength(3, 12).noLootTable().noOcclusion());
    /** What's missing: in the order of {@link GapBlock#KIND}. */
    public static final Item[] MISSING = {item("clock_ring_spring"), item("clock_ring_escapement"), item("clock_ring_balance")};

    private static Item item(String n) {
        var k = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, n));
        return Registry.register(BuiltInRegistries.ITEM, k, new Item(new Item.Properties().setId(k).stacksTo(1)));
    }

    public static void init() {}

    /** The hole a piece came out of: it shows the shape of what goes there. */
    public static class GapBlock extends Block {
        public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, 2);

        public GapBlock(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(KIND, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(KIND); }

        @Override
        protected InteractionResult useItemOn(ItemStack st, BlockState s, Level l, BlockPos p, Player by, InteractionHand hand, BlockHitResult hit) {
            if (!st.is(MISSING[s.getValue(KIND)])) return InteractionResult.TRY_WITH_EMPTY_HAND;
            if (l instanceof ServerLevel L) {
                L.setBlock(p, ClockRdd.RING.defaultBlockState(), 3);
                L.playSound(null, p, SoundEvents.COPPER_PLACE, SoundSource.BLOCKS, 1.2f, .7f);
                st.consume(1, by);
            }
            return InteractionResult.SUCCESS;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) {
            if (by instanceof ServerPlayer sp) sp.sendOverlayMessage(Component.translatable("block.backrooms.clock_ring_gap." + s.getValue(KIND)));
            return InteractionResult.SUCCESS;
        }
    }
}
