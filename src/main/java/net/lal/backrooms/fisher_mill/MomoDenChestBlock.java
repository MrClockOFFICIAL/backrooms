package net.lal.backrooms.fisher_mill;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The chest in Momo's den, padlocked. Punch the rusted lock (bare-handed) until it snaps
 * off, then open it: her treasures tumble out, and five seconds later she comes for you.
 */
public class MomoDenChestBlock extends HorizontalDirectionalBlock {
    public static final BooleanProperty LOCKED = BooleanProperty.create("locked"), OPEN = BlockStateProperties.OPEN;
    public static final IntegerProperty HITS = IntegerProperty.create("hits", 0, 4);
    /** Punches it takes to knock the lock off. */
    public static final int PUNCHES = 5;

    public MomoDenChestBlock(BlockBehaviour.Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LOCKED, true).setValue(OPEN, false).setValue(HITS, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LOCKED, OPEN, HITS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return MachineBlock.rotated(new double[]{1, 0, 2, 15, 13, 14}, state.getValue(FACING));
    }

    /** A punch at the lock. */
    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        punch(state, level, pos, player);
    }

    public static void punch(BlockState state, Level level, BlockPos pos, Player player) {
        if (!(level instanceof ServerLevel server) || !state.getValue(LOCKED)) return;
        if (!player.getMainHandItem().isEmpty()) {
            player.sendOverlayMessage(Component.literal("You can't get at the lock with that in your hand."));
            return;
        }
        int hits = state.getValue(HITS) + 1;
        if (hits >= PUNCHES) {
            server.setBlock(pos, state.setValue(LOCKED, false).setValue(HITS, 0), Block.UPDATE_ALL);
            MillSounds.at(server, pos, MillSounds.LOCK_BREAK, 1);
            player.sendOverlayMessage(Component.literal("The rusted lock snaps off and drops into the mud."));
        } else {
            server.setBlock(pos, state.setValue(HITS, hits), Block.UPDATE_ALL);
            server.playSound(null, pos, MillSounds.LOCK, SoundSource.BLOCKS, 0.9f, 0.85f + hits * 0.05f);
            player.sendOverlayMessage(Component.literal("The lock rattles."));
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        if (state.getValue(LOCKED)) {
            player.sendOverlayMessage(Component.literal("Padlocked. The lock's rusted through: you could knock it off with your fists."));
            return InteractionResult.SUCCESS;
        }
        if (state.getValue(OPEN)) {
            player.sendOverlayMessage(Component.literal("Empty. You shouldn't have."));
            return InteractionResult.SUCCESS;
        }
        server.setBlock(pos, state.setValue(OPEN, true), Block.UPDATE_ALL);
        MillSounds.at(server, pos, MillSounds.DEN_CHEST, 1);
        Direction front = state.getValue(FACING);
        Vec3 out = Vec3.atCenterOf(pos).add(front.getStepX() * 0.7, 0.2, front.getStepZ() * 0.7);
        for (ItemStack stack : roll(server.getRandom())) {
            ItemEntity e = new ItemEntity(server, out.x, out.y, out.z, stack);
            e.setDefaultPickUpDelay();
            e.setDeltaMovement(front.getStepX() * 0.1, 0.15, front.getStepZ() * 0.1);
            server.addFreshEntity(e);
        }
        player.sendOverlayMessage(Component.literal("Her treasures... Somewhere, something stops breathing."));
        if (player instanceof ServerPlayer sp) MomoDen.disturbed(server, sp, pos);
        return InteractionResult.SUCCESS;
    }

    /** Momo's treasures: her bell, chalk, the compass, and a few other things. */
    public static List<ItemStack> roll(RandomSource r) {
        List<ItemStack> out = new ArrayList<>();
        out.add(new ItemStack(FisherMillItems.MOMOS_BELL));
        out.add(new ItemStack(FisherMillItems.WALL_CHALK));
        out.add(new ItemStack(FisherMillItems.LOST_COMPASS));
        out.add(new ItemStack(BackroomsMod.WARD_CANDLE));
        if (r.nextBoolean()) out.add(new ItemStack(FisherMillItems.OLD_MEDICINE));
        if (r.nextBoolean()) out.add(new ItemStack(FisherMillItems.CANNED_PEACHES, 2));
        net.lal.backrooms.cassette.Cassettes.maybe(r, out);
        net.lal.backrooms.rdd.Lore.maybe(net.lal.backrooms.rdd.Lore.MILL, r, out);   // and now and then, a paper                    // now and then, a cassette
        return out;
    }

    /** Too much in the way to walk through: whoever's after you goes round it. */
    @Override
    protected boolean isPathfindable(net.minecraft.world.level.block.state.BlockState s, net.minecraft.world.level.pathfinder.PathComputationType t) {
        return MillBlocks.passable(s);
    }
}
