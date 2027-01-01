package net.lal.backrooms.facility;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A screen for cameras. Use: the next camera. Sneaking: they come round by themselves. The linking tool joins it to cameras, and one screen to another beside it to make a big one. */
public class MonitorBlock extends Block implements EntityBlock {
    private static final VoxelShape S = box(0, 0, 0, 16, 16, 7), N = box(0, 0, 9, 16, 16, 16), E = box(0, 0, 0, 7, 16, 16), W = box(9, 0, 0, 16, 16, 16);

    public MonitorBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)); }

    static Direction facing(BlockState s) { return s.getValue(BlockStateProperties.HORIZONTAL_FACING); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BlockStateProperties.HORIZONTAL_FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, c.getClickedFace().getAxis() == Direction.Axis.Y ? c.getHorizontalDirection().getOpposite() : c.getClickedFace()); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return switch (facing(s)) { case NORTH -> N; case EAST -> E; case WEST -> W; default -> S; }; }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new MonitorEntity(p, s); }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) {
        if (!l.isClientSide() && l.getBlockEntity(p) instanceof MonitorEntity e) e.wall().mind().used(by);
        return InteractionResult.SUCCESS;
    }
}
