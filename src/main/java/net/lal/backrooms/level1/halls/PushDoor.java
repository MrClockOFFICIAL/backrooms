package net.lal.backrooms.level1.halls;

import net.lal.backrooms.level1.Level1;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A leaf of a pair of steel doors, two blocks high. You only have to walk into them; they shut themselves behind you. The ones into the Corridors are
 * a pair of pairs, with a few steps between ({@link Ways}).
 */
public final class PushDoor extends net.lal.backrooms.pipes.PipeBlocks.Thing {
    /** How long they stay open, in ticks. */
    public static final int SHUTS = 30;
    private static final VoxelShape ACROSS_Z = Block.box(0, 0, 7, 16, 16, 9), ACROSS_X = Block.box(7, 0, 0, 9, 16, 16);

    public PushDoor(BlockBehaviour.Properties p) { super(p, ACROSS_Z, HallBlocks.FACING, HallBlocks.LEFT, HallBlocks.UPPER, HallBlocks.OPEN); }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(HallBlocks.FACING).getAxis() == Direction.Axis.Z ? ACROSS_Z : ACROSS_X; }

    @Override
    protected VoxelShape getCollisionShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(HallBlocks.OPEN) ? net.minecraft.world.phys.shapes.Shapes.empty() : getShape(s, l, p, c); }

    @Override
    protected InteractionResult useWithoutItem(BlockState s, Level l, BlockPos p, Player who, BlockHitResult hit) {
        if (l instanceof ServerLevel L && who instanceof ServerPlayer sp && !s.getValue(HallBlocks.OPEN)) push(L, p, s, sp);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected void entityInside(BlockState s, Level l, BlockPos p, Entity e, InsideBlockEffectApplier fx, boolean precise) {
        if (l instanceof ServerLevel L && e instanceof ServerPlayer sp && !sp.isSpectator() && !s.getValue(HallBlocks.OPEN)) push(L, p, s, sp);
    }

    private static void push(ServerLevel L, BlockPos p, BlockState s, ServerPlayer who) {
        if (L.dimension() == Level1.KEY && Ways.through(L, p, who)) return;
        open(L, p, s, true);
    }

    /** Both leaves, top and bottom. */
    public static void open(ServerLevel L, BlockPos p, BlockState s, boolean open) {
        if (!(s.getBlock() instanceof PushDoor)) return;
        BlockPos low = s.getValue(HallBlocks.UPPER) ? p.below() : p;
        Direction f = s.getValue(HallBlocks.FACING), other = s.getValue(HallBlocks.LEFT) ? f.getClockWise() : f.getCounterClockWise();
        boolean did = false;
        for (BlockPos q : new BlockPos[]{low, low.above(), low.relative(other), low.above().relative(other)}) {
            BlockState b = L.getBlockState(q);
            if (!(b.getBlock() instanceof PushDoor) || b.getValue(HallBlocks.OPEN) == open) continue;
            L.setBlock(q, b.setValue(HallBlocks.OPEN, open), Block.UPDATE_CLIENTS);
            did = true;
        }
        if (!did) return;
        L.playSound(null, low, open ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, .7f, .8f);
        if (open) L.scheduleTick(low, s.getBlock(), SHUTS);
    }

    @Override
    protected void tick(BlockState s, ServerLevel L, BlockPos p, RandomSource r) {
        if (!s.getValue(HallBlocks.OPEN)) return;
        Direction f = s.getValue(HallBlocks.FACING), other = s.getValue(HallBlocks.LEFT) ? f.getClockWise() : f.getCounterClockWise();
        if (!L.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new AABB(p).minmax(new AABB(p.relative(other).above())).inflate(.1), e -> !e.isSpectator()).isEmpty()) { L.scheduleTick(p, this, 8); return; }
        open(L, p, s, false);
    }
}
