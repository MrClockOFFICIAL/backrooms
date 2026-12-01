package net.lal.backrooms.pools;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A piece of a tunnel's vaulted ceiling: tile above a smooth curve, below it nothing. The tunnels' ceilings are
 * half circles (radius {@link #RADII}) over a walkway seven wide; each piece is one block of that curve,
 * {@code D} columns out from the middle and {@code DY} blocks up from the springline. FACING points across
 * the tunnel toward its middle. The models (tools/make_arches.py) lay thin facets along the true curve.
 */
public class VaultBlock extends HorizontalDirectionalBlock {
    /** The vault's radius (blocks); the second, a little smaller, is the arch rings every six blocks along. */
    public static final double[] RADII = {3.5, 2.9};
    public static final IntegerProperty PIECE = IntegerProperty.create("piece", 0, 31);

    public VaultBlock(BlockBehaviour.Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PIECE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, PIECE);
    }

    public static int piece(int radius, int d, int dy) {
        return radius * 16 + d * 4 + dy;
    }

    /** The curve's height above the springline (blocks) at a distance z from the tunnel's middle. */
    public static double curve(double r, double z) {
        z = Math.abs(z);
        return z >= r ? 0 : Math.sqrt(r * r - z * z);
    }

    /** What the block d columns out and dy up from the springline is: -1 nothing (air), 1 solid, 0 a vault piece. */
    public static int classify(int radius, int d, int dy) {
        double r = RADII[radius];
        double z0 = Math.max(0, d - 0.5), z1 = d + 0.5;
        double hi = curve(r, z0), lo = curve(r, z1);
        if (dy >= hi) return 1;
        if (dy + 1 <= lo) return -1;
        return 0;
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) {
        int piece = s.getValue(PIECE), radius = piece / 16, d = (piece / 4) % 4, dy = piece % 4;
        double r = RADII[radius];
        VoxelShape out = Shapes.empty();
        for (int k = 0; k < 4; k++) {                                         // four strips across, each solid above the curve
            double zFar = d + 0.5 - k / 4.0, zNear = d + 0.5 - (k + 1) / 4.0;
            double h = Math.max(curve(r, zFar), curve(r, Math.max(0, zNear))) - dy;
            double y0 = Math.max(0, Math.min(16, h * 16));
            if (y0 >= 16) continue;
            VoxelShape strip = switch (s.getValue(FACING)) {                 // canonical: the middle toward +x (east)
                case EAST -> Block.box(k * 4, y0, 0, k * 4 + 4, 16, 16);
                case WEST -> Block.box(16 - k * 4 - 4, y0, 0, 16 - k * 4, 16, 16);
                case SOUTH -> Block.box(0, y0, k * 4, 16, 16, k * 4 + 4);
                default -> Block.box(0, y0, 16 - k * 4 - 4, 16, 16, 16 - k * 4);
            };
            out = Shapes.or(out, strip);
        }
        return out.isEmpty() ? Block.box(0, 15, 0, 16, 16, 16) : out;
    }
}
