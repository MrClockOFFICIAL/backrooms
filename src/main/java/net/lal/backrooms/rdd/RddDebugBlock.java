package net.lal.backrooms.rdd;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A debug block, one per tier (creative only): right-click it and a whole working Reality Displacement Device of that tier is built north of it,
 * its tanks full. It clears the box it builds in: 16 wide, 11 deep, 11 high, starting at the block's own height.
 */
public class RddDebugBlock extends Block {
    private final int tier;

    public RddDebugBlock(BlockBehaviour.Properties props, int tier) {
        super(props);
        this.tier = tier;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.phys.BlockHitResult hit) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        if (!player.isCreative()) {
            player.sendOverlayMessage(Component.literal("Creative mode only."));
            return InteractionResult.SUCCESS;
        }
        build(server, pos.offset(-4, 0, -8), tier);
        player.sendOverlayMessage(Component.literal("Built a tier " + tier + " device north of this block. The computer is on this side of it."));
        return InteractionResult.SUCCESS;
    }

    /** Clears a floor and puts a whole machine of one tier on it, its tanks full; o is the ring's bottom left corner. Returns the computer. */
    public static BlockPos build(ServerLevel L, BlockPos o, int t) {
        for (BlockPos q : BlockPos.betweenClosed(o.offset(-7, -1, -4), o.offset(15, 10, 6))) {
            L.getChunk(q);
            L.setBlock(q, q.getY() == o.getY() - 1 ? net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState() : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        return net.lal.backrooms.gate.GateBuild.build(L, o, t, true);
    }
}
