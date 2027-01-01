package net.lal.backrooms.clock;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;

/** What is left of the clockwork ring: its blocks, which are only something to look at now, and the clock parts. */
public final class ClockRdd {
    private ClockRdd() {}

    public static final Block RING = BackroomsMod.register("clock_ring", Block::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).sound(SoundType.COPPER).strength(3.0F, 12.0F).requiresCorrectToolForDrops());
    public static final Block CORE = BackroomsMod.register("clock_ring_core", CoreBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).sound(SoundType.COPPER).strength(3.0F, 12.0F).lightLevel(s -> 8));
    public static final Item PART;

    static {
        var rk = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "clock_part"));
        PART = Registry.register(BuiltInRegistries.ITEM, rk, new Item(new Item.Properties().setId(rk).stacksTo(64)));
    }

    public static void init() {}

    public static class CoreBlock extends Block {
        public CoreBlock(Properties p) { super(p); }

        @Override
        protected InteractionResult useWithoutItem(BlockState s, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel && player instanceof ServerPlayer sp) sp.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("block.backrooms.clock_ring.no_signal"));
            return InteractionResult.SUCCESS;
        }
    }
}
