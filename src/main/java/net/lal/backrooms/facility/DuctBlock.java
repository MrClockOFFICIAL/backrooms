package net.lal.backrooms.facility;

import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Sheet metal duct, big enough to crawl in. It joins any duct beside it (so two side by side make a wide one) and any grate on it; the end of a run is open. */
public class DuctBlock extends Block {
    public static final Map<Direction, BooleanProperty> OPEN = PipeBlock.PROPERTY_BY_DIRECTION;
    private static final VoxelShape[] WALL = {box(0, 0, 0, 16, 1, 16), box(0, 15, 0, 16, 16, 16), box(0, 0, 0, 16, 16, 1), box(0, 0, 15, 16, 16, 16), box(0, 0, 0, 1, 16, 16), box(15, 0, 0, 16, 16, 16)};
    private static final VoxelShape[] SHAPES = new VoxelShape[64];

    public DuctBlock(Properties p) {
        super(p);
        BlockState s = stateDefinition.any().setValue(BlockStateProperties.AXIS, Direction.Axis.Z);
        for (Direction d : Direction.values()) s = s.setValue(OPEN.get(d), d.getAxis() == Direction.Axis.Z);
        registerDefaultState(s);
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BlockStateProperties.AXIS); OPEN.values().forEach(b::add); }

    static boolean joins(BlockGetter l, BlockPos p, Direction d) {
        BlockState n = l.getBlockState(p.relative(d));
        return n.getBlock() instanceof DuctBlock || n.getBlock() instanceof GrateBlock && n.getValue(BlockStateProperties.FACING) == d;
    }

    /** Whether somebody can get into a duct here, coming from that side. */
    public static boolean mouth(BlockGetter l, BlockPos p, Direction from) {
        BlockState s = l.getBlockState(p);
        if (s.getBlock() instanceof GrateBlock) return s.getValue(BlockStateProperties.OPEN) && s.getValue(BlockStateProperties.FACING) == from;
        return s.getBlock() instanceof DuctBlock && s.getValue(OPEN.get(from));
    }

    private BlockState look(BlockGetter l, BlockPos p, BlockState s) {
        int n = 0;
        for (Direction d : Direction.values()) if (joins(l, p, d)) n++;
        for (Direction d : Direction.values()) {
            boolean end = d.getAxis() == s.getValue(BlockStateProperties.AXIS) && (n == 0 || n == 1 && joins(l, p, d.getOpposite()));
            s = s.setValue(OPEN.get(d), joins(l, p, d) || end);
        }
        return s;
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext c) { return look(c.getLevel(), c.getClickedPos(), defaultBlockState().setValue(BlockStateProperties.AXIS, c.getClickedFace().getAxis())); }
    @Override protected BlockState updateShape(BlockState s, LevelReader l, ScheduledTickAccess t, BlockPos p, Direction d, BlockPos q, BlockState n, RandomSource r) { return look(l, p, s); }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        int k = 0;
        for (Direction d : Direction.values()) if (s.getValue(OPEN.get(d))) k |= 1 << d.ordinal();
        if (SHAPES[k] == null) {
            VoxelShape v = Shapes.empty();
            for (Direction d : Direction.values()) if ((k >> d.ordinal() & 1) == 0) v = Shapes.or(v, WALL[d.ordinal()]);
            SHAPES[k] = k == 63 ? Shapes.or(box(0, 0, 0, 1, 16, 1), box(15, 0, 0, 16, 16, 1), box(0, 0, 15, 1, 16, 16), box(15, 0, 15, 16, 16, 16)) : v.optimize();
        }
        return SHAPES[k];
    }

    /** Going along inside it can be heard a long way off. */
    @Override
    public void stepOn(net.minecraft.world.level.Level l, BlockPos p, BlockState s, net.minecraft.world.entity.Entity e) {
        super.stepOn(l, p, s, e);
        if (!(l instanceof net.minecraft.server.level.ServerLevel L) || !(e instanceof net.minecraft.world.entity.player.Player by) || by.isSpectator() || (L.getGameTime() + e.getId()) % 14 != 0) return;
        if (e.getKnownMovement().horizontalDistanceSqr() < 4e-4 || !L.getBlockState(e.blockPosition()).is(this)) return;
        Facility.sound(L, e.position(), "duct_crawl", 1);
        int far = FacilityConfig.get().ductNoise;
        if (far > 0) { net.lal.backrooms.fun.FunThings.noise(L, p, far, by); net.lal.backrooms.bacteria.BacteriaNoise.emit(L, e.position(), 1, net.lal.backrooms.bacteria.BacteriaNoise.Kind.SPRINT, by.getUUID()); }
    }

    @Override protected boolean isPathfindable(BlockState s, PathComputationType t) { return false; }                       // creatures don't go in
}
