package net.lal.backrooms.facility;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A small box on a wall that works a door: a panel, a keypad, a card reader. It needs the wall to be put up, not to stay (or a keypad could be got off its door by breaking what's behind it). */
public class BoxBlock extends Block implements EntityBlock {
    public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;
    public enum Kind { PANEL, KEYPAD, READER, STATUS, LOCKDOWN }

    public final Kind kind;
    private final VoxelShape[] shape = new VoxelShape[4];

    public BoxBlock(Kind kind, double w, double h, double d, BlockBehaviour.Properties p) {
        super(p);
        this.kind = kind;
        double x = 8 - w / 2, y = 8 - h / 2;
        shape[Direction.SOUTH.get2DDataValue()] = box(x, y, 0, x + w, y + h, d);
        shape[Direction.NORTH.get2DDataValue()] = box(x, y, 16 - d, x + w, y + h, 16);
        shape[Direction.EAST.get2DDataValue()] = box(0, y, x, d, y + h, x + w);
        shape[Direction.WEST.get2DDataValue()] = box(16 - d, y, x, 16, y + h, x + w);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return shape[s.getValue(FACING).get2DDataValue()]; }

    @Override
    protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }

    public static boolean wall(BlockGetter l, BlockPos at, Direction facing) {
        BlockPos w = at.relative(facing.getOpposite());
        return l.getBlockState(w).isFaceSturdy(l, w, facing) && !(l.getBlockState(w).getBlock() instanceof DoorBlock);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        Direction f = c.getClickedFace();
        return f.getAxis().isHorizontal() && wall(c.getLevel(), c.getClickedPos(), f) ? defaultBlockState().setValue(FACING, f) : null;
    }

    @Override
    public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity by, ItemStack st) {
        if (l instanceof ServerLevel && l.getBlockEntity(p) instanceof BoxEntity b) b.up(by instanceof Player q ? q : null);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return kind == Kind.KEYPAD ? new KeypadEntity(p, s) : kind == Kind.READER ? new ReaderEntity(p, s) : new BoxEntity(p, s); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
        return (lv, p, st, e) -> { if (e instanceof BoxEntity b) b.tick(); };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) {
        if (l.getBlockEntity(p) instanceof BoxEntity b && by instanceof ServerPlayer q) b.used(q);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void neighborChanged(BlockState s, Level l, BlockPos p, Block from, Orientation o, boolean moved) {
        if (l instanceof ServerLevel && l.getBlockEntity(p) instanceof BoxEntity b && b.door() instanceof Opener d) d.power();
    }

    @Override
    protected boolean triggerEvent(BlockState s, Level l, BlockPos p, int what, int n) { return l.getBlockEntity(p) instanceof BoxEntity b && b.triggerEvent(what, n); }

    @Override
    protected float getDestroyProgress(BlockState s, Player by, BlockGetter l, BlockPos p) {
        return l.getBlockEntity(p) instanceof BoxEntity b && !b.mayBreak(by) ? 0 : super.getDestroyProgress(s, by, l, p);
    }

    @Override
    public BlockState playerWillDestroy(Level l, BlockPos p, BlockState s, Player by) {
        if (!l.isClientSide() && !by.isCreative() && by.hasCorrectToolForDrops(s) && l.getBlockEntity(p) instanceof BoxEntity b && !b.given()) popResource(l, p, new ItemStack(this));
        return super.playerWillDestroy(l, p, s, by);
    }
}
