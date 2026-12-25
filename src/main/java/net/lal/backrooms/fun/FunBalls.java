package net.lal.backrooms.fun;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Plastic balls, as deep as you like. You sink in them slowly, sooner if you sneak; holding jump swims you up again. */
public class FunBalls extends Block {
    public static final BooleanProperty DEEP = BooleanProperty.create("deep");

    public FunBalls(BlockBehaviour.Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(DEEP, false)); }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(DEEP); }

    @Override
    protected VoxelShape getCollisionShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) { return Shapes.empty(); }

    @Override
    protected boolean skipRendering(BlockState s, BlockState n, Direction d) { return n.is(this); }

    @Override
    protected void entityInside(BlockState s, Level l, BlockPos p, Entity e, InsideBlockEffectApplier a, boolean b) {
        e.fallDistance = 0;
        if (e.tickCount == LAST.get()[0] && e.getId() == LAST.get()[1]) return;                 // once a tick, however many blocks of it you're in
        LAST.get()[0] = e.tickCount;
        LAST.get()[1] = e.getId();
        Vec3 v = e.getDeltaMovement();
        boolean up = e instanceof LivingEntity q && q.isJumping(), down = e.isShiftKeyDown();
        double y = up ? Math.min(.17, Math.max(v.y, -.05) + .11) : Math.max(v.y * .7, down ? -.3 : -.11);
        e.setDeltaMovement(v.x * .62, y, v.z * .62);
        e.setOnGround(false);
        if (l.isClientSide() && l.getRandom().nextInt(14) == 0 && v.lengthSqr() > .003) l.playLocalSound(e.getX(), e.getY(), e.getZ(), FunSounds.BALLS, net.minecraft.sounds.SoundSource.BLOCKS, .4f, .85f + l.getRandom().nextFloat() * .3f, false);
    }

    private static final ThreadLocal<int[]> LAST = ThreadLocal.withInitial(() -> new int[]{-1, -1});

    /** One block of slope: high at its back, low towards FACING. Nothing gets a grip on it. */
    public static class Slide extends Block {
        public static final EnumProperty<Direction> FACING = HorizontalDirectionalBlock.FACING;
        private static final VoxelShape[] SHAPES = new VoxelShape[4];
        static {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                VoxelShape s = Shapes.empty();
                for (int q = 0; q < 8; q++) {
                    int h = 16 - 2 * q - 1;
                    s = Shapes.or(s, switch (d) { case SOUTH -> Block.box(0, 0, 2 * q, 16, h, 2 * q + 2); case NORTH -> Block.box(0, 0, 14 - 2 * q, 16, h, 16 - 2 * q); case EAST -> Block.box(2 * q, 0, 0, 2 * q + 2, h, 16); default -> Block.box(14 - 2 * q, 0, 0, 16 - 2 * q, h, 16); });
                }
                SHAPES[d.get2DDataValue()] = s.optimize();
            }
        }

        public Slide(BlockBehaviour.Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(FunBlocks.HUE, 0)); }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, FunBlocks.HUE); }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) { return SHAPES[s.getValue(FACING).get2DDataValue()]; }

        @Override
        public void stepOn(Level l, BlockPos p, BlockState s, Entity e) {
            Direction d = s.getValue(FACING);
            Vec3 v = e.getDeltaMovement();
            if (!e.isShiftKeyDown() && v.horizontalDistanceSqr() < .5) e.setDeltaMovement(v.x + d.getStepX() * .07, v.y, v.z + d.getStepZ() * .07);
            super.stepOn(l, p, s, e);
        }
    }
}
