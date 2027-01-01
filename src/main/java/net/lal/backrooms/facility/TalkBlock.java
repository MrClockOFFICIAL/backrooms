package net.lal.backrooms.facility;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SupportType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A wall intercom. Held: the line's open. Sneaking: its buzzer sounds at the others. LIT while its line's open. */
public class TalkBlock extends Block implements EntityBlock {
    private static final VoxelShape S = box(4, 2, 0, 12, 14, 3), N = box(4, 2, 13, 12, 14, 16), E = box(0, 2, 4, 3, 14, 12), W = box(13, 2, 4, 16, 14, 12);

    public TalkBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH).setValue(BlockStateProperties.LIT, false)); }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.LIT); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return switch (s.getValue(BlockStateProperties.HORIZONTAL_FACING)) { case NORTH -> N; case EAST -> E; case WEST -> W; default -> S; }; }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new TalkEntity(p, s); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        Direction f = c.getClickedFace();
        BlockPos w = c.getClickedPos().relative(f.getOpposite());
        return f.getAxis() != Direction.Axis.Y && c.getLevel().getBlockState(w).isFaceSturdy(c.getLevel(), w, f, SupportType.CENTER) ? defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, f) : null;
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) { return l.isClientSide() ? null : (lv, p, st, e) -> { if (e instanceof TalkEntity b) b.tick((ServerLevel) lv); }; }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) {
        if (!l.isClientSide() && l.getBlockEntity(p) instanceof TalkEntity e) e.used(by);
        return InteractionResult.SUCCESS;
    }
}
