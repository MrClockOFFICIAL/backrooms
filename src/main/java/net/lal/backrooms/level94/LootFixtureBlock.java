package net.lal.backrooms.level94;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Something in Level 94 you can open and find things in, once: a kitchen hutch, a chest of drawers,
 * a cellar's shelf of preserves, a castle coffer. What's in it depends on what it is.
 */
public class LootFixtureBlock extends DecorBlock {
    public enum Kind { HUTCH, DRESSER, CELLAR, COFFER }

    public static final BooleanProperty OPENED = BooleanProperty.create("opened");
    private final Kind kind;

    public LootFixtureBlock(BlockBehaviour.Properties props, Kind kind, double x0, double y0, double z0, double x1, double y1, double z1) {
        super(props, x0, y0, z0, x1, y1, z1);
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(OPENED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(OPENED);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        if (state.getValue(OPENED)) {
            player.sendOverlayMessage(Component.literal("Empty. Somebody's been through it already."));
            return InteractionResult.SUCCESS;
        }
        server.setBlock(pos, state.setValue(OPENED, true), Block.UPDATE_CLIENTS);
        List<ItemStack> loot = loot(kind, server.getRandom());
        for (ItemStack s : loot) if (!player.getInventory().add(s)) player.spawnAtLocation(server, s);
        server.playSound(null, pos, kind == Kind.COFFER ? SoundEvents.CHEST_OPEN : SoundEvents.BARREL_OPEN, SoundSource.BLOCKS, 0.8f, 1.1f);
        player.sendOverlayMessage(Component.literal(switch (kind) {
            case HUTCH -> "Tins, bottles, a checked cloth... you take what's useful.";
            case DRESSER -> "Folded things smelling of lavender, and something tucked under them.";
            case CELLAR -> "Jars of fruit, a basket, a tool or two.";
            case COFFER -> "The lid creaks up. Inside, on red velvet:";
        } + (loot.isEmpty() ? " Nothing much." : "")));
        return InteractionResult.SUCCESS;
    }

    /** What's inside, by kind. */
    public static List<ItemStack> loot(Kind kind, RandomSource r) {
        List<ItemStack> out = new ArrayList<>();
        switch (kind) {
            case HUTCH -> {
                out.add(new ItemStack(SanityItems.ALMOND_MILK, 1 + r.nextInt(2)));
                if (r.nextInt(2) == 0) out.add(new ItemStack(Level94Items.PICNIC_BASKET));
                if (r.nextInt(3) == 0) out.add(new ItemStack(Items.GLASS_BOTTLE, 2));
                if (r.nextInt(8) == 0) out.add(new ItemStack(Level94Items.TIN_WHISTLE));
            }
            case DRESSER -> {
                if (r.nextInt(3) == 0) out.add(new ItemStack(Level94Items.TIN_WHISTLE));
                if (r.nextInt(4) == 0) out.add(new ItemStack(Level94Items.FILM_SPLICER));
                if (r.nextInt(5) == 0) out.add(new ItemStack(Level94Items.POCKET_SUNBEAM));
                out.add(new ItemStack(SanityItems.ALMOND_WATER));
            }
            case CELLAR -> {
                out.add(new ItemStack(Level94Items.PICNIC_BASKET, 1 + r.nextInt(2)));
                if (r.nextInt(3) == 0) out.add(new ItemStack(Level94Items.CLAY_MALLET));
                if (r.nextInt(4) == 0) out.add(new ItemStack(Level94Items.FILM_SPLICER));
                out.add(new ItemStack(SanityItems.ALMOND_MILK));
            }
            case COFFER -> {
                out.add(new ItemStack(Level94Items.POCKET_SUNBEAM, 1 + r.nextInt(2)));
                if (r.nextInt(2) == 0) out.add(new ItemStack(Level94Items.CLAY_MALLET));
                out.add(new ItemStack(Level94Items.FILM_SPLICER));
                out.add(new ItemStack(Level94Items.TIN_WHISTLE));
            }
        }
        net.lal.backrooms.cassette.Cassettes.maybe(r, out);
        net.lal.backrooms.rdd.Lore.maybe(net.lal.backrooms.rdd.Lore.MOTION, r, out);   // and now and then, a paper                    // now and then, a cassette
        return out;
    }
}
