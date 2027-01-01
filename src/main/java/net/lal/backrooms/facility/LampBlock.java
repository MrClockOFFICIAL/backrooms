package net.lal.backrooms.facility;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Emergency lighting: beacons that turn, a strip, a caged bulkhead light, an exit sign. On with redstone, a battery, or (beacons) a lockdown; no blackout touches them. FACING is away from what it's fixed to. */
public class LampBlock extends Block implements EntityBlock {
    public enum Kind {
        RED_BEACON(4, 0, 4, 12, 9, 12, 9), AMBER_BEACON(4, 0, 4, 12, 9, 12, 10), STRIP(0, 0, 6, 16, 3, 10, 12), CAGED(4, 0, 3, 12, 5, 13, 11), EXIT(1, 4, 0, 15, 12, 3, 7);
        final AABB box;
        final int light;
        Kind(double a, double b, double c, double d, double e, double f, int light) { box = new AABB(a / 16, b / 16, c / 16, d / 16, e / 16, f / 16); this.light = light; }
        public boolean beacon() { return this == RED_BEACON || this == AMBER_BEACON; }
    }

    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public final Kind kind;
    private final VoxelShape[] shape = new VoxelShape[6];

    public LampBlock(Kind k, Properties p) {
        super(p);
        kind = k;
        for (Direction d : Direction.values()) shape[d.ordinal()] = turned(k.box, d, k == Kind.EXIT);
        registerDefaultState(stateDefinition.any().setValue(FACING, k == Kind.EXIT ? Direction.SOUTH : Direction.UP).setValue(LIT, false));
    }

    /** From standing on the floor to standing out from a face. */
    private static VoxelShape turned(AABB b, Direction d, boolean wall) {
        double x0 = b.minX, x1 = b.maxX, y0 = b.minY, y1 = b.maxY, z0 = b.minZ, z1 = b.maxZ;
        if (wall) return switch (d) {
            case NORTH -> Shapes.box(1 - x1, y0, 1 - z1, 1 - x0, y1, 1 - z0);
            case EAST -> Shapes.box(z0, y0, 1 - x1, z1, y1, 1 - x0);
            case WEST -> Shapes.box(1 - z1, y0, x0, 1 - z0, y1, x1);
            default -> Shapes.create(b);
        };
        return switch (d) {
            case UP -> Shapes.create(b);
            case DOWN -> Shapes.box(x0, 1 - y1, z0, x1, 1 - y0, z1);
            case NORTH -> Shapes.box(x0, z0, 1 - y1, x1, z1, 1 - y0);
            case SOUTH -> Shapes.box(x0, z0, y0, x1, z1, y1);
            case EAST -> Shapes.box(y0, z0, x0, y1, z1, x1);
            case WEST -> Shapes.box(1 - y1, z0, x0, 1 - y0, z1, x1);
        };
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, LIT); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return shape[s.getValue(FACING).ordinal()]; }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        Direction f = c.getClickedFace();
        if (kind == Kind.EXIT && f.getAxis() == Direction.Axis.Y) return null;
        BlockPos w = c.getClickedPos().relative(f.getOpposite());
        return c.getLevel().getBlockState(w).isFaceSturdy(c.getLevel(), w, f, net.minecraft.world.level.block.SupportType.CENTER) ? defaultBlockState().setValue(FACING, f) : null;
    }

    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new LampEntity(p, s); }

    @Override
    public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity by, ItemStack st) { if (l instanceof ServerLevel && l.getBlockEntity(p) instanceof LampEntity e) e.up(); }

    @Override
    protected void neighborChanged(BlockState s, Level l, BlockPos p, Block from, Orientation o, boolean moved) { if (l instanceof ServerLevel && l.getBlockEntity(p) instanceof LampEntity e) e.look(); }
}
