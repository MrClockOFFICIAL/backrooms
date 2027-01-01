package net.lal.backrooms;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Backrooms Generator: place it, then right-click it. Outside the backrooms it builds
 * the 201x201 section it stands in (joined to any neighbouring sections) and drops
 * the player into it; inside the backrooms it builds the next section along. It is
 * used up either way. See {@link BackroomsGenerator}.
 */
public class GeneratorBlock extends Block {
    public static final LevelLinks.Link WAY = LevelLinks.way("level0_generator", "overworld", "level0", "A Backrooms Generator", "one that's been placed", false);

    public GeneratorBlock(BlockBehaviour.Properties props) {
        super(props);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            // outside Level 0's dimension, it takes you there: the same spot, in Level 0
            ServerLevel L0 = Level0Dimension.level(server.getServer());
            if (L0 != null && !server.dimension().equals(BackroomsDims.LEVEL0)) {
                server.removeBlock(pos, false);
                LevelLinks.by(player, WAY);
                Level0Dimension.enter(player, pos, server.getRandom());
                player.sendOverlayMessage(Component.literal("You noclipped out of reality..."));
                return InteractionResult.SUCCESS;
            }
            BackroomsGenerator.Layout layout = BackroomsGenerator.generate(server, pos, server.getRandom(), false);
            if (layout == null) {
                player.sendOverlayMessage(Component.literal("The backrooms already surround this section on every side."));
            } else if (layout.extended) {
                player.sendOverlayMessage(Component.literal(
                        "The backrooms stretch further to the " + layout.extendedToward.getName() + "..."));
            } else {
                BlockPos spawn = layout.spawn;
                player.teleportTo(spawn.getX() + 0.5, spawn.getY(), spawn.getZ() + 0.5);
                player.sendOverlayMessage(Component.literal(layout.connected.isEmpty()
                        ? "You noclipped out of reality..."
                        : "You noclipped out of reality... the halls connect to somewhere you've been."));
            }
        }
        return InteractionResult.SUCCESS;
    }
}
