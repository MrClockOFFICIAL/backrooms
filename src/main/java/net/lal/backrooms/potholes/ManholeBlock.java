package net.lal.backrooms.potholes;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A manhole cover. In the Potholes, the one by where you came in takes you back there, and the rare others lead up into the Parking Lot; where
 * a Potholes Generator was used, it takes you back down. Any other manhole is welded shut.
 */
public class ManholeBlock extends Block {
    public static final net.lal.backrooms.LevelLinks.Link UP = net.lal.backrooms.LevelLinks.way("potholes_manhole", "potholes", "parking_lot", "A manhole that isn't welded shut", "rare", false);

    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 1.5, 15);

    public ManholeBlock(BlockBehaviour.Properties props) {
        super(props);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        PotholesData data = PotholesData.get(server);
        int in = data.leaving(server, pos), entered = data.enteredAt(level, pos);
        if (in >= 0) {
            ServerLevel back = server.getServer().getLevel(data.entryDimension(in));
            if (back == null) back = server.getServer().overworld();
            BlockPos to = data.entry(in);
            server.playSound(null, pos, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 0.8f, 0.6f);
            player.teleportTo(back, to.getX() + 0.5, to.getY() + 0.1, to.getZ() + 0.5, java.util.Set.of(), player.getYRot(), 0, false);
            player.sendOverlayMessage(Component.literal("You haul the cover aside and climb. Daylight, or what passes for it."));
        } else if (entered >= 0) {
            ServerLevel potholes = server.getServer().getLevel(PotholesData.DIMENSION);
            if (potholes == null) {
                player.sendOverlayMessage(Component.literal("It's welded shut."));
                return InteractionResult.SUCCESS;
            }
            server.playSound(null, pos, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 0.8f, 0.6f);
            PotholesGeneratorBlock.enter(potholes, entered, player);
            player.sendOverlayMessage(Component.literal("Down again, into the dark lot under the roof."));
        } else if (level.dimension() == PotholesData.DIMENSION && player instanceof net.minecraft.server.level.ServerPlayer sp) {   // one of the rare ones [ANSWER 30 Dec]
            server.playSound(null, pos, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 0.8f, 0.6f);
            net.lal.backrooms.LevelLinks.by(sp, UP);
            net.lal.backrooms.level1.Level1.enter(sp);
        } else player.sendOverlayMessage(Component.literal("It's welded shut."));
        return InteractionResult.SUCCESS;
    }
}
