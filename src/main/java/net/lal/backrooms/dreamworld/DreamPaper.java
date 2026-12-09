package net.lal.backrooms.dreamworld;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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

/** A sheet of paper lying on the ground. Right-click it and it is yours; one of the Dreamworld's papers (rdd/Lore, place "dreamworld"). */
public class DreamPaper extends Block {
    private static final VoxelShape SHAPE = Block.box(3, 0, 2, 13, 1, 14);

    public DreamPaper(BlockBehaviour.Properties p) {
        super(p);
    }

    /** Which place's papers it holds. */
    protected String place() {
        return net.lal.backrooms.rdd.Lore.DREAM;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    protected boolean canSurvive(BlockState state, net.minecraft.world.level.LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel s) {
            java.util.List<net.minecraft.world.item.ItemStack> out = new java.util.ArrayList<>();
            net.lal.backrooms.rdd.Lore.pick(place(), s.getRandom(), out);
            for (var st : out) player.getInventory().placeItemBackInInventory(st, net.minecraft.util.Prediction.SERVER_ONLY);
            s.removeBlock(pos, false);
            s.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 1f, 1f);
        }
        return InteractionResult.SUCCESS;
    }
}
