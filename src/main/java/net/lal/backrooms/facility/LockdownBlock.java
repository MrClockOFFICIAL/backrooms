package net.lal.backrooms.facility;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;

/** The big red button under its cover. */
public class LockdownBlock extends BoxBlock implements Opener.Part {
    public LockdownBlock(Properties p) { super(Kind.LOCKDOWN, 10, 10, 5, p); }

    private static LockdownEntity of(BlockGetter l, BlockPos p) { return l.getBlockEntity(p) instanceof LockdownEntity e ? e : null; }

    @Override public Opener opener(BlockGetter l, BlockPos p, BlockState s) { return of(l, p); }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new LockdownEntity(p, s); }

    @Override
    public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity by, ItemStack st) {}

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) { return (lv, p, st, e) -> { if (e instanceof LockdownEntity b) b.tick(); }; }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player by, BlockHitResult hit) {
        if (l instanceof ServerLevel && of(l, p) instanceof LockdownEntity e) e.used(by);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void neighborChanged(BlockState s, Level l, BlockPos p, Block from, Orientation o, boolean moved) { if (l instanceof ServerLevel && of(l, p) instanceof LockdownEntity e) e.power(); }

    @Override
    protected boolean triggerEvent(BlockState s, Level l, BlockPos p, int what, int n) { return of(l, p) instanceof LockdownEntity e && e.triggerEvent(what, n); }

    @Override protected boolean isSignalSource(BlockState s) { return true; }
    @Override protected int getSignal(BlockState s, BlockGetter l, BlockPos p, Direction d) { return of(l, p) instanceof LockdownEntity e && e.on() ? 15 : 0; }
    @Override protected int getDirectSignal(BlockState s, BlockGetter l, BlockPos p, Direction d) { return d == s.getValue(FACING) ? getSignal(s, l, p, d) : 0; }

    @Override
    protected float getDestroyProgress(BlockState s, Player by, BlockGetter l, BlockPos p) { return of(l, p) instanceof LockdownEntity e && !e.mayBreak(by) ? 0 : super.getDestroyProgress(s, by, l, p); }

    @Override
    public BlockState playerWillDestroy(Level l, BlockPos p, BlockState s, Player by) {
        if (!l.isClientSide() && !by.isCreative() && by.hasCorrectToolForDrops(s)) popResource(l, p, new ItemStack(this));
        return super.playerWillDestroy(l, p, s, by);
    }
}
