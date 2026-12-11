package net.lal.backrooms;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A piece of a round arch, in any of the wall materials. The curve lies in the plane of
 * the wall and runs straight through it; {@code FACING} points along the wall toward the
 * middle of the opening (it doesn't matter for the 1-wide {@link Shape#ROUND} piece).
 *
 * <ul>
 *   <li>{@link Shape#ROUND}: a half circle cut out of the bottom, over a 1-wide opening</li>
 *   <li>{@link Shape#CORNER}: a quarter circle; two facing each other top a 2-wide opening</li>
 *   <li>{@link Shape#BASE}, {@link Shape#HAUNCH}, {@link Shape#TOP}: a big quarter circle
 *       (radius 2 blocks) in three pieces; two mirrored sets top a 4-wide opening. BASE sits
 *       on the wall at the springline over the outer column, HAUNCH above it, TOP above the
 *       inner column.</li>
 * </ul>
 * The curve is stepped one pixel at a time, which reads as smooth in game.
 */
public class ArchBlock extends HorizontalDirectionalBlock {
    public enum Shape {
        ROUND(8, 8, 0), CORNER(16, 16, 0), BASE(32, 32, 0), HAUNCH(32, 32, 16), TOP(32, 16, 16), CHAMFER(-1, 0, 0);

        /** Radius of the curve, and where its centre sits relative to this block's left-bottom corner (pixels). */
        final int radius, cx, lift;

        Shape(int radius, int cx, int lift) {
            this.radius = radius;
            this.cx = cx;
            this.lift = lift;
        }

        public String suffix() {
            return this == ROUND ? "arch" : "arch_" + name().toLowerCase(Locale.ROOT);
        }

        /**
         * Whether pixel (x, y) is solid, in the canonical orientation: opening toward +x,
         * curve in the x-y plane. The centre of the circle is at (cx, -lift).
         */
        public boolean solid(int x, int y) {
            if (radius < 0) return y >= x;                       // the chamfer: a straight 45 degree cut
            double u = x + 0.5 - cx, v = y + 0.5 + lift;
            return u * u + v * v >= (double) radius * radius;
        }

        /** The solid part as boxes {x0, y0, x1, y1}: rows with the same solid spans merged. */
        public List<int[]> boxes() {
            List<int[]> out = new ArrayList<>();
            List<int[]> prev = null;
            int prevStart = 0;
            for (int y = 0; y <= 16; y++) {
                List<int[]> spans = new ArrayList<>();
                if (y < 16) {
                    int x = 0;
                    while (x < 16) {
                        if (!solid(x, y)) { x++; continue; }
                        int s = x;
                        while (x < 16 && solid(x, y)) x++;
                        spans.add(new int[]{s, x});
                    }
                }
                if (prev != null && !sameSpans(prev, spans)) {
                    for (int[] sp : prev) out.add(new int[]{sp[0], prevStart, sp[1], y});
                    prev = null;
                }
                if (prev == null && y < 16) { prev = spans; prevStart = y; }
            }
            return out;
        }

        private static boolean sameSpans(List<int[]> a, List<int[]> b) {
            if (a.size() != b.size()) return false;
            for (int i = 0; i < a.size(); i++) if (a.get(i)[0] != b.get(i)[0] || a.get(i)[1] != b.get(i)[1]) return false;
            return true;
        }
    }

    public final Shape shape;
    private final Map<Direction, VoxelShape> shapes = new EnumMap<>(Direction.class);

    public ArchBlock(BlockBehaviour.Properties props, Shape shape) {
        super(props);
        this.shape = shape;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.EAST));
        for (Direction d : Direction.Plane.HORIZONTAL) {
            VoxelShape v = Shapes.empty();
            for (int[] b : shape.boxes()) {
                VoxelShape box = switch (d) {
                    case EAST -> Block.box(b[0], b[1], 0, b[2], b[3], 16);
                    case WEST -> Block.box(16 - b[2], b[1], 0, 16 - b[0], b[3], 16);
                    case SOUTH -> Block.box(0, b[1], b[0], 16, b[3], b[2]);
                    default -> Block.box(0, b[1], 16 - b[2], 16, b[3], 16 - b[0]);
                };
                v = Shapes.or(v, box);
            }
            shapes.put(d, v.optimize());
        }
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return shapes.get(state.getValue(FACING));
    }

    /**
     * Placed by hand while facing the wall: the curve runs toward your right (sneak to
     * make it run toward your left), so build the left side normally and the right side
     * sneaking.
     */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction look = ctx.getHorizontalDirection();
        boolean sneak = ctx.getPlayer() != null && ctx.getPlayer().isShiftKeyDown();
        return defaultBlockState().setValue(FACING, sneak ? look.getCounterClockWise() : look.getClockWise());
    }
}
