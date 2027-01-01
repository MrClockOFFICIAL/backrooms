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
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A round hatch with a wheel, for a floor or a ceiling. Its hinge is on the FACING side; HALF is where in the block it lies. */
public class HatchBlock extends Block implements EntityBlock, Opener.Part, Tough.Shuts {
    private static final VoxelShape LOW = box(0, 0, 0, 16, 5, 16), TOP = box(0, 11, 0, 16, 16, 16), LOW_RIM = rim(0), TOP_RIM = rim(11);

    private static VoxelShape rim(double y) { return Shapes.or(box(0, y, 0, 16, y + 5, 2), box(0, y, 14, 16, y + 5, 16), box(0, y, 2, 2, y + 5, 14), box(14, y, 2, 16, y + 5, 14)); }

    public HatchBlock(Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH).setValue(BlockStateProperties.HALF, Half.TOP).setValue(BlockStateProperties.OPEN, false)); }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.HALF, BlockStateProperties.OPEN); }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        Direction f = c.getClickedFace();
        boolean top = f == Direction.DOWN || f != Direction.UP && c.getClickLocation().y - c.getClickedPos().getY() > .5;
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, c.getHorizontalDirection()).setValue(BlockStateProperties.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        boolean top = s.getValue(BlockStateProperties.HALF) == Half.TOP;
        return s.getValue(BlockStateProperties.OPEN) ? top ? TOP_RIM : LOW_RIM : top ? TOP : LOW;
    }

    /** The whole of it can be pointed at when it's open, or it couldn't be shut. */
    @Override protected VoxelShape getInteractionShape(BlockState s, BlockGetter l, BlockPos p) { return s.getValue(BlockStateProperties.HALF) == Half.TOP ? TOP : LOW; }
    @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
    @Override protected boolean isPathfindable(BlockState s, PathComputationType t) { return false; }
    @Override public Opener opener(BlockGetter l, BlockPos p, BlockState s) { return l.getBlockEntity(p) instanceof HatchEntity e ? e : null; }
    @Override public boolean shut(Level level, BlockPos at, BlockState s) { return !s.getValue(BlockStateProperties.OPEN); }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new HatchEntity(p, s); }

    @Override
    public void setPlacedBy(Level l, BlockPos p, BlockState s, net.minecraft.world.entity.LivingEntity by, net.minecraft.world.item.ItemStack st) { if (l instanceof ServerLevel && l.getBlockEntity(p) instanceof HatchEntity e) { e.gather(by instanceof Player q ? q : null); e.power(); } }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) { return (lv, p, st, e) -> { if (e instanceof HatchEntity b) b.tick(); }; }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) {
        if (l instanceof ServerLevel && l.getBlockEntity(p) instanceof HatchEntity e) e.used(by);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void neighborChanged(BlockState s, Level l, BlockPos p, Block from, Orientation o, boolean moved) { if (l instanceof ServerLevel && l.getBlockEntity(p) instanceof HatchEntity e) e.power(); }

    @Override
    protected float getDestroyProgress(BlockState s, Player by, BlockGetter l, BlockPos p) { return l.getBlockEntity(p) instanceof HatchEntity e && !e.mayBreak(by) ? 0 : super.getDestroyProgress(s, by, l, p); }
}
