package net.lal.backrooms.fun;

import java.util.ArrayDeque;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The Afterparty's smoke: it hangs from the ceiling down to 1.3 blocks from the floor, thinner towards its edges. Crouch and you're under it. */
public class FunSmoke extends Block {
    /** The lowest layer: only its upper part has smoke in it. */
    public static final BooleanProperty LOW = BooleanProperty.create("low"), THIN = BooleanProperty.create("thin");
    public static final double FROM = .3;
    /** One area in so many has some, from the second step on. */
    public static volatile int IN = 4;

    public FunSmoke(BlockBehaviour.Properties p) { super(p); registerDefaultState(stateDefinition.any().setValue(LOW, false).setValue(THIN, false)); }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(LOW, THIN); }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos p, CollisionContext c) { return Shapes.empty(); }

    @Override
    protected boolean skipRendering(BlockState s, BlockState n, Direction d) { return n.is(this) && (d.getAxis() == Direction.Axis.Y || n.getValue(LOW) == s.getValue(LOW)); }

    @Override
    public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) { if (r.nextInt(40) == 0) l.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, p.getX() + r.nextDouble(), p.getY() + .4, p.getZ() + r.nextDouble(), 0, -.004, 0); }

    /** Whether a point is in it. */
    public static boolean in(Level l, double x, double y, double z) {
        BlockState s = l.getBlockState(BlockPos.containing(x, y, z));
        return s.is(FunBlocks.SMOKE) && (!s.getValue(LOW) || Mth.frac(y) >= FROM);
    }

    /** Where an area's smoke comes in: {x, z, how far it has got}, or null. */
    public static int[] source(FunPlan p) {
        if (FunPlan.dice(IN, p.seed, p.i, p.j, 0x5A0CEL) != 0) return null;
        java.util.List<int[]> can = new java.util.ArrayList<>();
        for (int a = 2; a < FunPlan.N - 2; a++) for (int b = 2; b < FunPlan.N - 2; b++) if (p.node[a][b] == -1 && FunPlan.step(p.i * FunPlan.S + a * 4 + 2., p.j * FunPlan.S + b * 4 + 2.) >= 2) can.add(new int[]{a * 4 + 2, b * 4 + 2});
        if (can.isEmpty()) return null;
        int[] c = can.get(Math.floorMod(FunPlan.mix(p.seed, p.i, p.j, 0x5A), can.size()));
        return new int[]{c[0], c[1], 12 + FunPlan.dice(8, p.seed, p.i, p.j, 0x5B)};
    }

    /** Fills the halls round a source, and what opens off them, as far as it has got on foot. Never in the Entrance Room, a camp, or where it's quiet by a real way out. */
    static void fill(FunPlan p, FunPlay.Set set, java.util.function.BiPredicate<Integer, int[]> air) {
        int[] c = source(p);
        if (c == null) return;
        int S = FunPlan.S;
        int[][] far = new int[S][S];
        for (int[] q : far) java.util.Arrays.fill(q, 99);
        ArrayDeque<int[]> todo = new ArrayDeque<>();
        todo.add(new int[]{c[0], c[1]});
        far[c[0]][c[1]] = 0;
        while (!todo.isEmpty()) {
            int[] q = todo.poll();
            int d = far[q[0]][q[1]];
            FunPlan.Room m = p.at(q[0], q[1]);
            int high = m == null ? 4 : m.high;
            if (high <= 5) for (int y = 2; y <= high; y++) if (air.test(y, q)) set.at(q[0], y, q[1], FunBlocks.SMOKE.defaultBlockState().setValue(LOW, y == 2).setValue(THIN, d > c[2] - 4));
            if (d >= c[2]) continue;
            for (int f = 0; f < 4; f++) {
                int x = q[0] + FunPlan.DX[f], z = q[1] + FunPlan.DZ[f];
                if (x < 0 || z < 0 || x >= S || z >= S || far[x][z] < 99 || !air.test(2, new int[]{x, z})) continue;
                FunPlan.Room n = p.at(x, z);
                if (n != null && (n.kind == FunPlan.Kind.ENTRANCE || n.kind == FunPlan.Kind.FOYER || n.kind == FunPlan.Kind.CAMP || n.kind == FunPlan.Kind.PLAY)) continue;
                boolean quiet = false;
                for (FunPlan.Exit e : p.exits) quiet |= e.real() && Math.hypot(e.x() - x, e.z() - z) < 8;
                if (quiet) continue;
                far[x][z] = d + 1;
                todo.add(new int[]{x, z});
            }
        }
    }

    // ------------------------------------------------------------------ where it wants you

    private static final int R = 40, W = 2 * R + 1;

    private static boolean free(ServerLevel L, BlockPos.MutableBlockPos m, int x, int z) {
        for (int y = 1; y <= 2; y++) { BlockState s = L.getBlockState(m.set(x, Fun.FLOOR + y, z)); if (!s.getCollisionShape(L, m).isEmpty() && !(s.getBlock() instanceof net.minecraft.world.level.block.DoorBlock && FunBlocks.inside(s))) return false; }
        return true;
    }

    /** The way to the nearest party on foot, in degrees, or 999. */
    public static int toParty(ServerLevel L, Player p) {
        int px = p.getBlockX(), pz = p.getBlockZ();
        int[] from = new int[W * W];
        java.util.Arrays.fill(from, -1);
        ArrayDeque<Integer> todo = new ArrayDeque<>();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int start = R * W + R;
        from[start] = start;
        todo.add(start);
        while (!todo.isEmpty()) {
            int q = todo.poll(), x = q / W - R, z = q % W - R;
            FunPlan.Room a = Fun.room(L, m.set(px + x, Fun.FLOOR + 1, pz + z).immutable());
            if (a != null && (a.kind == FunPlan.Kind.PARTY || a.kind == FunPlan.Kind.LONG || a.kind == FunPlan.Kind.MUSIC || a.kind == FunPlan.Kind.DARK) && Math.hypot(x, z) > 2) {
                int c = q;
                java.util.List<Integer> way = new java.util.ArrayList<>();
                while (c != start) { way.add(c); c = from[c]; }
                int k = way.get(Math.max(0, way.size() - 3));                                       // three steps on, so it doesn't rub along the walls
                return Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(-(px + k / W - R + .5 - p.getX()), pz + k % W - R + .5 - p.getZ()))), 360);
            }
            for (int f = 0; f < 4; f++) {
                int u = x + FunPlan.DX[f], v = z + FunPlan.DZ[f], n = (u + R) * W + v + R;
                if (Math.abs(u) > R || Math.abs(v) > R || from[n] >= 0 || !free(L, m, px + u, pz + v)) continue;
                from[n] = q;
                todo.add(n);
            }
        }
        return 999;
    }
}
