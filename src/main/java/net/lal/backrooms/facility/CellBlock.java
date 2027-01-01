package net.lal.backrooms.facility;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The control of a containment cell: a screen on a wall inside it. Used: its log. */
public class CellBlock extends Block implements EntityBlock {
    private static final VoxelShape S = box(1, 2, 0, 15, 14, 3), N = box(1, 2, 13, 15, 14, 16), E = box(0, 2, 1, 3, 14, 15), W = box(13, 2, 1, 16, 14, 15);

    public CellBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)); }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BlockStateProperties.HORIZONTAL_FACING); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        Direction f = c.getClickedFace();
        return f.getAxis().isHorizontal() && BoxBlock.wall(c.getLevel(), c.getClickedPos(), f) ? defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, f) : null;
    }

    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return switch (s.getValue(BlockStateProperties.HORIZONTAL_FACING)) { case NORTH -> N; case EAST -> E; case WEST -> W; default -> S; }; }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new CellEntity(p, s); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) { return l.isClientSide() ? null : (lv, p, st, e) -> { if (e instanceof CellEntity b) b.tick(); }; }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) {
        if (by instanceof ServerPlayer q && l.getBlockEntity(p) instanceof CellEntity e) e.used(q);
        return InteractionResult.SUCCESS;
    }
}
