package net.lal.backrooms.facility;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A camera on a wall or under a ceiling. FACING is away from what it's fixed to. Use: it pans, or stops where it is. Sneaking: it looks where you're looking. */
public class WatchBlock extends Block implements EntityBlock {
    private static final VoxelShape[] SHAPE = {box(4, 5, 4, 12, 16, 12), box(4, 5, 4, 12, 16, 12), box(4, 4, 4, 12, 13, 16), box(4, 4, 0, 12, 13, 12), box(4, 4, 4, 16, 13, 12), box(0, 4, 4, 12, 13, 12)};

    public WatchBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.FACING, Direction.SOUTH)); }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BlockStateProperties.FACING); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE[s.getValue(BlockStateProperties.FACING).ordinal()]; }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new WatchEntity(p, s); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        Direction f = c.getClickedFace();
        BlockPos w = c.getClickedPos().relative(f.getOpposite());
        return f != Direction.UP && c.getLevel().getBlockState(w).isFaceSturdy(c.getLevel(), w, f, SupportType.CENTER) ? defaultBlockState().setValue(BlockStateProperties.FACING, f) : null;
    }

    @Override
    public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity by, ItemStack st) {
        if (by != null && s.getValue(BlockStateProperties.FACING) == Direction.DOWN && l.getBlockEntity(p) instanceof WatchEntity e) e.point(by.getYRot(), 32);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) {
        if (!l.isClientSide() && l.getBlockEntity(p) instanceof WatchEntity e) e.used(by);
        return InteractionResult.SUCCESS;
    }
}
