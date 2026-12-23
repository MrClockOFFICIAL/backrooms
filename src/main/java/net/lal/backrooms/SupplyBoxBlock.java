package net.lal.backrooms;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.sanity.SanityItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A taped-up cardboard supply box, in Level 0's stockrooms. Open it (once) and whatever's in it
 * spills out: Almond Water mostly, crackers, sometimes a torch or two, chalk, paper.
 */
public class SupplyBoxBlock extends HorizontalDirectionalBlock {
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 12, 15);

    public SupplyBoxBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        if (state.getValue(OPEN)) {
            player.sendOverlayMessage(Component.literal("Empty. Someone got here first, or you did."));
            return InteractionResult.SUCCESS;
        }
        server.setBlock(pos, state.setValue(OPEN, true), Block.UPDATE_ALL);
        server.playSound(null, pos, SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.BLOCKS, 0.8f, 0.8f);
        server.playSound(null, pos, net.lal.backrooms.Snd.WOOL_BREAK, SoundSource.BLOCKS, 0.6f, 1.3f);
        Vec3 out = Vec3.atCenterOf(pos).add(0, 0.5, 0);
        List<ItemStack> loot = roll(server.getRandom(), net.lal.backrooms.Strata.of(server, pos.getY()) == net.lal.backrooms.Strata.BASEMENT);
        for (ItemStack stack : loot) {
            ItemEntity e = new ItemEntity(server, out.x, out.y, out.z, stack);
            e.setDefaultPickUpDelay();
            e.setDeltaMovement((server.getRandom().nextDouble() - 0.5) * 0.12, 0.2, (server.getRandom().nextDouble() - 0.5) * 0.12);
            server.addFreshEntity(e);
        }
        player.sendOverlayMessage(Component.literal(loot.stream().anyMatch(s -> s.is(SanityItems.ALMOND_WATER))
                ? "The tape tears. Bottles, still sealed." : "The tape tears."));
        return InteractionResult.SUCCESS;
    }

    /** One box in this many has a Potholes Generator in it. */
    public static final int POTHOLES_ODDS = 500;

    /** What's in a box: one to three things, about half of them Almond Water (and, once in a blue moon, a Potholes Generator). */
    public static List<ItemStack> roll(RandomSource r) {
        return roll(r, false);
    }

    /** {@code basement}: the boxes down in the Basement give its own papers. */
    public static List<ItemStack> roll(RandomSource r, boolean basement) {
        List<ItemStack> out = new ArrayList<>();
        int n = 1 + r.nextInt(3);
        if (r.nextInt(POTHOLES_ODDS) == 0) out.add(new ItemStack(BackroomsMod.POTHOLES_GENERATOR));   // ultra rare
        for (int i = 0; i < n; i++) {
            int t = r.nextInt(100);
            if (t < 50) out.add(new ItemStack(SanityItems.ALMOND_WATER, 1 + r.nextInt(2)));
            else if (t < 72) out.add(new ItemStack(SanityItems.CRACKERS, 1 + r.nextInt(3)));
            else if (t < 78) out.add(new ItemStack(Items.TORCH, 2 + r.nextInt(4)));
            else if (t < 81) out.add(new ItemStack(net.lal.backrooms.lights.Lights.FLASHLIGHT));
            else if (t < 87) out.add(new ItemStack(net.lal.backrooms.lights.Lights.BATTERY, 1 + r.nextInt(2)));
            else if (t < 90) out.add(new ItemStack(net.lal.backrooms.fisher_mill.FisherMillItems.WALL_CHALK));
            else if (t < 95) out.add(new ItemStack(Items.PAPER, 1 + r.nextInt(4)));
            else out.add(new ItemStack(Items.STRING, 1 + r.nextInt(3)));
        }
        net.lal.backrooms.cassette.Cassettes.maybe(r, out);
        net.lal.backrooms.rdd.Lore.maybe(basement ? net.lal.backrooms.rdd.Lore.BASEMENT : net.lal.backrooms.rdd.Lore.LEVEL0, r, out);   // and now and then, a paper                    // now and then, a cassette
        return out;
    }
}
