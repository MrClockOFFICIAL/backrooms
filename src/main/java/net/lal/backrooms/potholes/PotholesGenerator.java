package net.lal.backrooms.potholes;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.SupplyBoxBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.lal.backrooms.potholes.GlyphBlock;
import net.lal.backrooms.potholes.ReliquaryBlock;

/**
 * The Potholes: an ultra-rare level reached only through a Potholes Generator. A vast, closed
 * lot of broken pavement under a concrete roof fifty blocks up, held up by board-formed
 * pillars four blocks square, about every twenty blocks. The ground is asphalt (plain, cracked,
 * alligator-cracked, patched, worn, with faded painted lines) and concrete slabs (plain,
 * cracked, oil-stained), and it is riddled with potholes: lots of them, from shallow dips a
 * couple of blocks across to great craters eighteen wide and fifteen deep, ragged-edged,
 * bowl-shaped or sheer, some with stagnant water in the bottom, cut down through the asphalt,
 * the gravel road base and the broken concrete under it. Black obelisks shoot up out of the
 * ground between the pillars, from a few blocks to nearly the roof, thin as a post or seven
 * wide, with pointed tops; about one in ten is hollow, with a doorway, storeys reached by
 * ladder, lamps, and a supply box at the bottom and the top. Sodium lamps in the roof and on the
 * pillars give it a dim orange light. Each one is built far out in the world, away from
 * everything; manhole covers lead in and back out.
 */
public final class PotholesGenerator {
    public static final int SIZE = 200;              // blocks across, walls included
    public static final int HEADROOM = 50;           // floor to roof
    public static final int UNDER = 18;              // solid ground under the floor (potholes are cut into it)
    public static final int MAX_DEPTH = 15;
    public static final int FLOOR_Y = 120;
    public static final int PILLAR = 4, PILLAR_SPACING = 20;
    public static final int ORIGIN = 3_000_000, SPACING = 512;

    private PotholesGenerator() {}

    public record Pothole(int x, int z, double r, int depth, double steep, int water, double[] wobble) {}
    public record Obelisk(int x0, int z0, int w, int d, int h, boolean interior, Direction door) {}

    public static final class Plan {
        public BlockPos origin;                       // the (0, 0) corner, at floor level
        public BlockPos spawn, exit;                  // feet; the manhole out
        public final List<int[]> pillars = new ArrayList<>();      // {x0, z0} of each 9x9 pillar
        public final List<Pothole> potholes = new ArrayList<>();
        public final List<Obelisk> obelisks = new ArrayList<>();
        public final List<int[]> posts = new ArrayList<>();          // street lamps: {x, z, height}
        /** The strange rooms inside the hollow obelisks: {centre x, floor dy (first air), centre z, kind, ceiling dy}. */
        public final List<int[]> rooms = new ArrayList<>();
        public final int[][] hole = new int[SIZE][SIZE];         // how deep the ground is dug out, per column
        public final int[][] water = new int[SIZE][SIZE];        // water surface (blocks below the floor) or 0
        public final int[][] occ = new int[SIZE][SIZE];          // 0 open, 1 pillar, 2 obelisk, 3 wall
        public final Block[][] surface = new Block[SIZE][SIZE];
        public int lamps;

        public BlockPos world(int x, int dy, int z) {
            return origin.offset(x, dy, z);
        }

        public boolean inside(double x, double z) {
            return x >= origin.getX() && z >= origin.getZ() && x < origin.getX() + SIZE && z < origin.getZ() + SIZE;
        }
    }

    public static BlockPos originOf(int index) {
        return new BlockPos(ORIGIN + index * SPACING, FLOOR_Y, ORIGIN);
    }

    // ------------------------------------------------------------------ planning

    public static Plan plan(RandomSource r, BlockPos origin) {
        Plan P = new Plan();
        P.origin = origin;
        int S = SIZE, c = S / 2;
        for (int i = 0; i < S; i++) for (int k = 0; k < 2; k++) { P.occ[i][k] = P.occ[i][S - 1 - k] = P.occ[k][i] = P.occ[S - 1 - k][i] = 3; }

        // the pillars, about every twenty blocks, each nudged a little off the grid
        for (int i = 0; i * PILLAR_SPACING + 10 < S; i++)
            for (int j = 0; j * PILLAR_SPACING + 10 < S; j++) {
                int cx = 10 + i * PILLAR_SPACING + r.nextInt(7) - 3, cz = 10 + j * PILLAR_SPACING + r.nextInt(7) - 3;
                int x0 = Math.max(2, Math.min(S - 2 - PILLAR, cx - PILLAR / 2)), z0 = Math.max(2, Math.min(S - 2 - PILLAR, cz - PILLAR / 2));
                if (Math.abs(cx - c) <= 6 && Math.abs(cz - c) <= 6) continue;            // never on top of the way in
                P.pillars.add(new int[]{x0, z0});
                for (int x = x0; x < x0 + PILLAR; x++) for (int z = z0; z < z0 + PILLAR; z++) P.occ[x][z] = 1;
            }
        P.spawn = origin.offset(c, 1, c);
        P.exit = origin.offset(c + 2, 1, c);

        // obelisks: all sizes; about one in ten hollow
        int want = 26 + r.nextInt(12);
        int hollow = 0;
        for (int t = 0; t < 4000 && P.obelisks.size() < want; t++) {
            boolean interior = hollow * 10 + r.nextInt(10) < P.obelisks.size() + 1;       // about one in ten, never none
            int w = interior ? 9 + r.nextInt(3) : pickWidth(r);
            int d = interior ? w : Math.max(1, w + (r.nextFloat() < 0.3f ? r.nextInt(3) - 1 : 0));
            int h = interior ? 18 + r.nextInt(26) : pickHeight(r, w);
            int x0 = 3 + r.nextInt(S - 6 - w), z0 = 3 + r.nextInt(S - 6 - d);
            if (!clear(P, x0 - 3, z0 - 3, x0 + w + 2, z0 + d + 2) || near(x0, z0, w, d, c, c, 8)) continue;
            Direction door = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            P.obelisks.add(new Obelisk(x0, z0, w, d, h, interior, door));
            if (interior) hollow++;
            for (int x = x0; x < x0 + w; x++) for (int z = z0; z < z0 + d; z++) P.occ[x][z] = 2;
            if (interior) {                                                          // keep the doorstep firm
                int fx = x0 + w / 2 + door.getStepX() * (w / 2 + 1), fz = z0 + d / 2 + door.getStepZ() * (d / 2 + 1);
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) P.occ[fx + dx][fz + dz] = Math.max(P.occ[fx + dx][fz + dz], 4);
            }
        }

        // street lamps: a rusted post with a sodium lamp on top, about every twenty-odd blocks
        for (int i = 0; i * 24 + 14 < S; i++)
            for (int j = 0; j * 24 + 14 < S; j++) {
                for (int t = 0; t < 12; t++) {
                    int x = 14 + i * 24 + r.nextInt(9) - 4, z = 14 + j * 24 + r.nextInt(9) - 4;
                    if (!clear(P, x - 1, z - 1, x + 1, z + 1)) continue;
                    P.posts.add(new int[]{x, z, 5 + r.nextInt(3)});
                    P.occ[x][z] = 5;
                    break;
                }
            }

        // potholes: lots, of every size and shape
        int holes = 170 + r.nextInt(70);
        for (int t = 0; t < 6000 && P.potholes.size() < holes; t++) {
            double u = r.nextDouble();
            double rad = 1.0 + 9.0 * Math.pow(u, 2.3);                           // mostly small, a few huge
            int depth = (int) Math.round(Math.min(MAX_DEPTH, 1 + rad * (0.45 + r.nextDouble() * 1.3) + r.nextInt(2)));
            double steep = r.nextFloat() < 0.25f ? 5 + r.nextDouble() * 4 : 1.2 + r.nextDouble() * 2.5;   // sheer shafts, or bowls
            int water = depth >= 3 && r.nextFloat() < 0.3f ? 1 + r.nextInt(Math.min(3, depth - 1)) : 0;
            double[] wob = {r.nextDouble() * 0.28, r.nextDouble() * 6.3, r.nextDouble() * 0.16, r.nextDouble() * 6.3, r.nextDouble() * 0.09, r.nextDouble() * 6.3};
            int x = 3 + r.nextInt(S - 6), z = 3 + r.nextInt(S - 6);
            int reach = (int) Math.ceil(rad * 1.45) + 1, core = (int) Math.min(3, Math.ceil(rad * 0.5));
            // only its middle has to be clear: its edges can eat right up to the foot of a pillar (they never go under one)
            if (x - reach < 3 || z - reach < 3 || x + reach >= S - 3 || z + reach >= S - 3) continue;
            if (!clear(P, x - core, z - core, x + core, z + core) || Math.hypot(x - c, z - c) < reach + 6) continue;
            if (nearHollowDoor(P, x, z, reach)) continue;
            Pothole h = new Pothole(x, z, rad, depth, steep, water, wob);
            P.potholes.add(h);
            dig(P, h);
        }

        // what the ground is made of
        surface(P, r);
        return P;
    }

    private static boolean nearHollowDoor(Plan P, int x, int z, int reach) {
        for (int dx = -reach; dx <= reach; dx++)
            for (int dz = -reach; dz <= reach; dz++)
                if (P.occ[x + dx][z + dz] == 4) return true;
        return false;
    }

    private static int pickWidth(RandomSource r) {
        float t = r.nextFloat();
        return t < 0.25f ? 1 + r.nextInt(2) : t < 0.7f ? 3 + r.nextInt(2) : 5 + r.nextInt(3);
    }

    private static int pickHeight(RandomSource r, int w) {
        float t = r.nextFloat();
        int h = t < 0.35f ? 5 + r.nextInt(8) : t < 0.8f ? 13 + r.nextInt(16) : 29 + r.nextInt(18);
        return Math.min(HEADROOM - 3, Math.max(h, w + 3));
    }

    private static boolean clear(Plan P, int x0, int z0, int x1, int z1) {
        if (x0 < 2 || z0 < 2 || x1 >= SIZE - 2 || z1 >= SIZE - 2) return false;
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) if (P.occ[x][z] != 0) return false;
        return true;
    }

    private static boolean near(int x0, int z0, int w, int d, int cx, int cz, int m) {
        return cx >= x0 - m && cx < x0 + w + m && cz >= z0 - m && cz < z0 + d + m;
    }

    /** How far out the pothole's ragged edge is, in this direction. */
    static double edge(Pothole h, double ang) {
        double[] k = h.wobble();
        return h.r() * (1 + k[0] * Math.sin(ang + k[1]) + k[2] * Math.sin(2 * ang + k[3]) + k[4] * Math.sin(5 * ang + k[5]));
    }

    private static void dig(Plan P, Pothole h) {
        int reach = (int) Math.ceil(h.r() * 1.45) + 1;
        for (int x = h.x() - reach; x <= h.x() + reach; x++)
            for (int z = h.z() - reach; z <= h.z() + reach; z++) {
                double dx = x - h.x(), dz = z - h.z(), dist = Math.hypot(dx, dz), R = edge(h, Math.atan2(dz, dx));
                if (dist >= R || P.occ[x][z] != 0) continue;
                double t = dist / R;
                int d = (int) Math.ceil(h.depth() * (1 - Math.pow(t, h.steep())));
                if (d <= 0) continue;
                P.hole[x][z] = Math.max(P.hole[x][z], d);
                if (h.water() > 0) P.water[x][z] = Math.max(P.water[x][z], h.depth() - h.water());   // the water's surface, below the floor
            }
    }

    private static void surface(Plan P, RandomSource r) {
        long seed = r.nextLong();
        int S = SIZE;
        // patches of fresh patching, and a few faded painted lines
        boolean[][] patch = new boolean[S][S], line = new boolean[S][S];
        for (int i = 0; i < 45; i++) {
            int x0 = r.nextInt(S), z0 = r.nextInt(S), w = 2 + r.nextInt(7), d = 2 + r.nextInt(7);
            for (int x = x0; x < Math.min(S, x0 + w); x++) for (int z = z0; z < Math.min(S, z0 + d); z++) patch[x][z] = true;
        }
        for (int i = 0; i < 6; i++) {
            boolean alongX = r.nextBoolean();
            int at = 6 + r.nextInt(S - 12), from = r.nextInt(S / 2), to = from + 40 + r.nextInt(S - 40);
            for (int k = from; k < Math.min(S, to); k++)
                if (Math.floorMod(k, 6) < 4) { if (alongX) line[k][at] = true; else line[at][k] = true; }
        }
        // which columns are near a pothole's rim (the ground there breaks up)
        boolean[][] rim = new boolean[S][S];
        for (int x = 1; x < S - 1; x++)
            for (int z = 1; z < S - 1; z++)
                if (P.hole[x][z] == 0)
                    for (int dx = -2; dx <= 2 && !rim[x][z]; dx++)
                        for (int dz = -2; dz <= 2; dz++)
                            if (x + dx >= 0 && z + dz >= 0 && x + dx < S && z + dz < S && P.hole[x + dx][z + dz] > 0) { rim[x][z] = true; break; }
        for (int x = 0; x < S; x++)
            for (int z = 0; z < S; z++) {
                boolean concrete = noise(seed, x, z, 34) > 0.68;
                double v = noise(seed + 1, x, z, 11), f = hash(seed + 2, x, z);
                Block b;
                if (concrete) {
                    if (rim[x][z] || f < 0.12) b = BackroomsMod.POTHOLES_CONCRETE_CRACKED;
                    else if (noise(seed + 3, x, z, 9) > 0.72) b = BackroomsMod.POTHOLES_CONCRETE_STAINED;
                    else b = BackroomsMod.POTHOLES_CONCRETE;
                } else {
                    if (patch[x][z]) b = BackroomsMod.POTHOLES_ASPHALT_PATCHED;
                    else if (rim[x][z]) b = f < 0.55 ? BackroomsMod.POTHOLES_ASPHALT_GATOR : BackroomsMod.POTHOLES_ASPHALT_CRACKED;
                    else if (line[x][z]) b = BackroomsMod.POTHOLES_ASPHALT_LINE;
                    else if (v > 0.74) b = BackroomsMod.POTHOLES_ASPHALT_GATOR;
                    else if (v < 0.2) b = BackroomsMod.POTHOLES_ASPHALT_WORN;
                    else if (f < 0.14) b = BackroomsMod.POTHOLES_ASPHALT_CRACKED;
                    else b = BackroomsMod.POTHOLES_ASPHALT;
                }
                P.surface[x][z] = b;
            }
    }

    private static double hash(long seed, int x, int z) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL);
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 11) / (double) (1L << 53);
    }

    /** Smooth value noise in [0, 1). */
    private static double noise(long seed, int x, int z, int scale) {
        double fx = x / (double) scale, fz = z / (double) scale;
        int ix = (int) Math.floor(fx), iz = (int) Math.floor(fz);
        double tx = fx - ix, tz = fz - iz;
        tx = tx * tx * (3 - 2 * tx);
        tz = tz * tz * (3 - 2 * tz);
        double a = hash(seed, ix, iz), b = hash(seed, ix + 1, iz), c = hash(seed, ix, iz + 1), d = hash(seed, ix + 1, iz + 1);
        return (a * (1 - tx) + b * tx) * (1 - tz) + (c * (1 - tx) + d * tx) * tz;
    }

    // ------------------------------------------------------------------ building

    /** The last one built (for tests). */
    public static volatile Plan lastBuilt;

    /** Plans and builds Potholes number {@code index}. */
    public static Plan generate(ServerLevel level, int index, RandomSource r) {
        Plan P = plan(r, originOf(index));
        build(level, P, r);
        lastBuilt = P;
        return P;
    }

    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private static void set(ServerLevel level, BlockPos p, BlockState s) {
        level.setBlock(p, s, FLAGS);
    }

    public static void build(ServerLevel level, Plan P, RandomSource r) {
        int S = SIZE, F = P.origin.getY();
        BlockState air = Blocks.AIR.defaultBlockState(), water = Blocks.WATER.defaultBlockState();
        BlockState gravel = BackroomsMod.POTHOLES_GRAVEL.defaultBlockState(), sub = BackroomsMod.POTHOLES_SUBBASE.defaultBlockState();
        BlockState rubble = BackroomsMod.POTHOLES_RUBBLE.defaultBlockState(), roof = BackroomsMod.POTHOLES_ROOF.defaultBlockState();
        BlockState wall = BackroomsMod.POTHOLES_PILLAR.defaultBlockState(), lamp = BackroomsMod.POTHOLES_LAMP.defaultBlockState();
        BlockState asphalt = BackroomsMod.POTHOLES_ASPHALT.defaultBlockState(), concrete = BackroomsMod.POTHOLES_CONCRETE.defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int ox = P.origin.getX(), oz = P.origin.getZ();
        for (int x = 0; x < S; x++)
            for (int z = 0; z < S; z++) {
                int occ = P.occ[x][z];
                Block top = P.surface[x][z];
                boolean isConcrete = top == BackroomsMod.POTHOLES_CONCRETE || top == BackroomsMod.POTHOLES_CONCRETE_CRACKED || top == BackroomsMod.POTHOLES_CONCRETE_STAINED;
                int hole = P.hole[x][z], wl = P.water[x][z];
                for (int dy = -UNDER; dy <= HEADROOM + 2; dy++) {
                    BlockState s;
                    if (occ == 3) s = dy > HEADROOM ? roof : wall;
                    else if (dy > HEADROOM) {
                        boolean lit = dy == HEADROOM + 1 && Math.floorMod(x - 8, 16) == 0 && Math.floorMod(z - 8, 16) == 0 && occ != 1;
                        s = lit ? lamp : roof;
                        if (lit) P.lamps++;
                    } else if (dy > 0) s = occ == 1 ? wall : air;
                    else {
                        int below = -dy;                                                  // 0 is the floor block
                        if (below < hole) s = wl > 0 && below >= wl ? water : air;         // dug out (and maybe flooded)
                        else if (hole > 0 && below == hole) s = rubble;                    // the bottom of a hole
                        else if (below == 0) s = top.defaultBlockState();
                        else if (isConcrete ? below <= 3 : below <= 1) s = isConcrete ? concrete : asphalt;
                        else if (below <= (isConcrete ? 5 : 4)) s = gravel;
                        else s = sub;
                    }
                    set(level, p.set(ox + x, F + dy, oz + z), s);
                }
            }
        // a lamp on each face of each pillar, eight blocks up
        for (int[] pl : P.pillars)
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int mx = d.getStepX() > 0 ? pl[0] + PILLAR - 1 : d.getStepX() < 0 ? pl[0] : pl[0] + PILLAR / 2;
                int mz = d.getStepZ() > 0 ? pl[1] + PILLAR - 1 : d.getStepZ() < 0 ? pl[1] : pl[1] + PILLAR / 2;
                set(level, p.set(ox + mx, F + 8, oz + mz), lamp);
                P.lamps++;
            }
        for (Obelisk o : P.obelisks) obelisk(level, P, o, r);
        BlockState post = BackroomsMod.RUSTED_PIPE.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.Y);
        for (int[] l : P.posts) {
            for (int k = 1; k <= l[2]; k++) set(level, p.set(ox + l[0], F + k, oz + l[1]), post);
            set(level, p.set(ox + l[0], F + l[2] + 1, oz + l[1]), lamp);
            P.lamps++;
        }
        set(level, P.exit.below(), BackroomsMod.POTHOLES_ASPHALT.defaultBlockState());
        set(level, P.exit, BackroomsMod.POTHOLES_MANHOLE.defaultBlockState());
    }

    /** An obelisk: a plinth, a shaft, a pointed cap; hollow ones get a doorway, storeys, ladders and lamps. */
    private static void obelisk(ServerLevel level, Plan P, Obelisk o, RandomSource r) {
        int F = P.origin.getY();
        BlockState stone = BackroomsMod.POTHOLES_OBELISK.defaultBlockState(), inner = BackroomsMod.POTHOLES_OBELISK_INNER.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState(), lamp = BackroomsMod.POTHOLES_LAMP.defaultBlockState();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int cap = Math.max(1, (Math.min(o.w(), o.d()) + 1) / 2), shaft = Math.max(1, o.h() - cap);
        // the foundation, down into the ground, and a plinth one block out round the bottom (for the wider ones)
        for (int x = o.x0(); x < o.x0() + o.w(); x++)
            for (int z = o.z0(); z < o.z0() + o.d(); z++)
                for (int dy = -4; dy <= 0; dy++) set(level, p.set(P.origin.getX() + x, F + dy, P.origin.getZ() + z), stone);
        if (Math.min(o.w(), o.d()) >= 3)
            for (int x = o.x0() - 1; x <= o.x0() + o.w(); x++)
                for (int z = o.z0() - 1; z <= o.z0() + o.d(); z++)
                    if (P.hole[x][z] == 0) set(level, p.set(P.origin.getX() + x, F + 1, P.origin.getZ() + z), stone);
        for (int k = 1; k <= o.h(); k++) {
            int in = k <= shaft ? 0 : k - shaft;                                      // the cap narrows a block a layer
            if (in * 2 >= Math.min(o.w(), o.d())) in = (Math.min(o.w(), o.d()) - 1) / 2;
            for (int x = o.x0() + in; x < o.x0() + o.w() - in; x++)
                for (int z = o.z0() + in; z < o.z0() + o.d() - in; z++)
                    set(level, p.set(P.origin.getX() + x, F + k, P.origin.getZ() + z), stone);
        }
        if (!o.interior()) return;

        // hollow: one block of stone round it, masonry inside, a storey every six blocks
        int top = shaft - 1;                                                          // the top storey's ceiling
        int x0 = o.x0() + 1, z0 = o.z0() + 1, x1 = o.x0() + o.w() - 2, z1 = o.z0() + o.d() - 2;
        for (int k = 1; k < top; k++)
            for (int x = x0; x <= x1; x++)
                for (int z = z0; z <= z1; z++) {
                    boolean liner = x == x0 || x == x1 || z == z0 || z == z1;
                    set(level, p.set(P.origin.getX() + x, F + k, P.origin.getZ() + z), liner ? inner : air);
                }
        // the room inside the liner is air; the liner itself is masonry (two thick walls in all)
        int ix0 = x0 + 1, iz0 = z0 + 1, ix1 = x1 - 1, iz1 = z1 - 1;
        Direction ladderWall = o.door().getOpposite();
        int lx = ladderWall.getAxis() == Direction.Axis.X ? (ladderWall == Direction.EAST ? ix1 : ix0) : ix0;
        int lz = ladderWall.getAxis() == Direction.Axis.Z ? (ladderWall == Direction.SOUTH ? iz1 : iz0) : iz0;
        int lastFloor = 0;
        for (int k = 6; k + 4 < top; k += 6) {                                        // floors, with the ladder's hole
            lastFloor = k;
            for (int x = ix0; x <= ix1; x++)
                for (int z = iz0; z <= iz1; z++)
                    if (!(x == lx && z == lz)) set(level, p.set(P.origin.getX() + x, F + k, P.origin.getZ() + z), inner);
            set(level, p.set(P.origin.getX() + (ix0 + ix1) / 2, F + k, P.origin.getZ() + (iz0 + iz1) / 2), lamp);   // a lamp in each ceiling
        }
        set(level, p.set(P.origin.getX() + (ix0 + ix1) / 2, F + top, P.origin.getZ() + (iz0 + iz1) / 2), lamp);
        // the ladder, up the back wall to the top storey
        BlockState ladder = BackroomsMod.POTHOLES_LADDER.defaultBlockState().setValue(LadderBlock.FACING, ladderWall.getOpposite());
        for (int k = 1; k <= lastFloor + 1; k++) set(level, p.set(P.origin.getX() + lx, F + k, P.origin.getZ() + lz), ladder);
        // the doorway, two wide and three high, through the liner, the stone and the plinth, in the middle of the door side
        int mx = o.x0() + o.w() / 2, mz = o.z0() + o.d() / 2;
        Direction side = o.door().getClockWise();
        boolean pos = o.door().getStepX() + o.door().getStepZ() > 0;
        for (int t = 0; t <= 2; t++) {
            int wx = mx, wz = mz;
            if (o.door().getAxis() == Direction.Axis.X) wx = pos ? o.x0() + o.w() - 2 + t : o.x0() + 1 - t;
            else wz = pos ? o.z0() + o.d() - 2 + t : o.z0() + 1 - t;
            for (int q = 0; q <= 1; q++)
                for (int k = 1; k <= 3; k++)
                    set(level, p.set(P.origin.getX() + wx + side.getStepX() * q, F + k, P.origin.getZ() + wz + side.getStepZ() * q), air);
        }
        // a supply box at the bottom (the top storey has a reliquary instead)
        BlockState box = BackroomsMod.SUPPLY_BOX.defaultBlockState().setValue(SupplyBoxBlock.FACING, o.door());
        // in the other corner along the ladder's wall, out of the way of the doorway
        int bx = ladderWall.getAxis() == Direction.Axis.X ? lx : ix1, bz = ladderWall.getAxis() == Direction.Axis.X ? iz1 : lz;
        set(level, p.set(P.origin.getX() + bx, F + 1, P.origin.getZ() + bz), box);

        // and in every storey, something strange: the top is always a shrine with a reliquary
        Room room = new Room(level, P, ix0, iz0, ix1, iz1, lx, lz, o.door(), r);
        room.keep(bx, bz);
        for (int q = 0; q <= 1; q++) {                                            // the way in from the doorway stays clear
            int fx = mx + side.getStepX() * q, fz = mz + side.getStepZ() * q;
            if (o.door().getAxis() == Direction.Axis.X) fx = pos ? ix1 : ix0; else fz = pos ? iz1 : iz0;
            room.keep(fx, fz);
            room.keep(fx - o.door().getStepX(), fz - o.door().getStepZ());
        }
        List<int[]> storeys = new ArrayList<>();                                  // {first air, ceiling}
        int b = 1;
        for (int k = 6; k <= lastFloor; k += 6) { storeys.add(new int[]{b, k}); b = k + 1; }
        storeys.add(new int[]{b, top});
        for (int si = 0; si < storeys.size(); si++) {
            int[] st = storeys.get(si);
            int kind = si == storeys.size() - 1 ? ROOM_SHRINE : si == 0 ? ROOM_ENTRY
                    : new int[]{ROOM_GLYPHS, ROOM_INVERTED, ROOM_SHRINE, ROOM_EMBERS}[r.nextInt(4)];
            room.build(kind, st[0], st[1], si == 0);
            P.rooms.add(new int[]{(ix0 + ix1) / 2, st[0], (iz0 + iz1) / 2, kind, st[1]});
        }
    }

    public static final int ROOM_ENTRY = 0, ROOM_SHRINE = 1, ROOM_GLYPHS = 2, ROOM_INVERTED = 3, ROOM_EMBERS = 4;
    public static final String[] ROOM_NAMES = {"entry", "shrine", "glyphs", "inverted", "embers"};

    /**
     * The strange rooms inside a hollow obelisk, storey by storey.
     * <ul>
     * <li><b>entry</b>: the ground floor: a supply box, and a few glyphs high on the walls;</li>
     * <li><b>shrine</b>: a pedestal in the middle with a reliquary on it, a ring of glyphs, embers in the corners up by the ceiling;</li>
     * <li><b>glyphs</b>: every wall covered in glowing glyphs, floor to ceiling;</li>
     * <li><b>inverted</b>: the road is on the ceiling: asphalt and a painted line overhead, a street lamp hanging upside down
     * from it, and the floor is the Potholes' roof concrete;</li>
     * <li><b>embers</b>: sodium embers hanging in the air, unsupported, all through the room.</li>
     * </ul>
     */
    private static final class Room {
        final ServerLevel level;
        final Plan P;
        final int ix0, iz0, ix1, iz1, lx, lz, F;
        final Direction door;
        final RandomSource r;
        final java.util.Set<Long> kept = new java.util.HashSet<>();
        final BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();

        Room(ServerLevel level, Plan P, int ix0, int iz0, int ix1, int iz1, int lx, int lz, Direction door, RandomSource r) {
            this.level = level; this.P = P; this.ix0 = ix0; this.iz0 = iz0; this.ix1 = ix1; this.iz1 = iz1; this.lx = lx; this.lz = lz;
            this.door = door; this.r = r; this.F = P.origin.getY();
            keep(lx, lz);
        }

        void keep(int x, int z) {
            kept.add(((long) x << 32) | (z & 0xffffffffL));
        }

        boolean free(int x, int z) {
            return !kept.contains(((long) x << 32) | (z & 0xffffffffL));
        }

        BlockPos at(int x, int dy, int z) {
            return p.set(P.origin.getX() + x, F + dy, P.origin.getZ() + z);
        }

        /** Glyphs on the walls between heights y0 and y1, each spot with this chance (never on the ladder, nor in the doorway). */
        void glyphs(int y0, int y1, float chance, boolean ground) {
            for (int x = ix0; x <= ix1; x++)
                for (int z = iz0; z <= iz1; z++) {
                    if (x == lx && z == lz) continue;
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        int wx = x - d.getStepX(), wz = z - d.getStepZ();
                        if (wx >= ix0 && wx <= ix1 && wz >= iz0 && wz <= iz1) continue;          // not against a wall this way
                        if (ground && d == door.getOpposite() && Math.abs((x + z) - ((ix0 + ix1) / 2 + (iz0 + iz1) / 2)) <= 2) continue;
                        for (int y = y0; y <= y1; y++) {
                            if (r.nextFloat() >= chance || !level.getBlockState(at(x, y, z)).isAir()) continue;
                            if (ground && y <= 3 && !free(x, z)) continue;
                            level.setBlock(at(x, y, z), BackroomsMod.OBELISK_GLYPH.defaultBlockState().setValue(GlyphBlock.FACING, d)
                                    .setValue(GlyphBlock.GLYPH, r.nextInt(GlyphBlock.KINDS)), FLAGS);
                        }
                        break;
                    }
                }
        }

        void build(int kind, int b, int c, boolean ground) {
            int cx = (ix0 + ix1) / 2, cz = (iz0 + iz1) / 2;
            BlockState ember = BackroomsMod.OBELISK_EMBER.defaultBlockState();
            switch (kind) {
                case ROOM_ENTRY -> glyphs(b + 3, c - 1, 0.35f, true);
                case ROOM_SHRINE -> {
                    level.setBlock(at(cx, b, cz), BackroomsMod.POTHOLES_OBELISK.defaultBlockState(), FLAGS);
                    level.setBlock(at(cx, b + 1, cz), BackroomsMod.OBELISK_RELIQUARY.defaultBlockState().setValue(ReliquaryBlock.FACING, door), FLAGS);
                    glyphs(b + 1, b + 2, 0.5f, false);
                    for (int[] k : new int[][]{{ix0, iz0}, {ix0, iz1}, {ix1, iz0}, {ix1, iz1}})
                        if (free(k[0], k[1]) && level.getBlockState(at(k[0], c - 1, k[1])).isAir()) level.setBlock(at(k[0], c - 1, k[1]), ember, FLAGS);
                }
                case ROOM_GLYPHS -> {
                    glyphs(b, c - 1, 0.6f, false);
                    if (r.nextFloat() < 0.3f) level.setBlock(at(cx, b, cz), BackroomsMod.OBELISK_RELIQUARY.defaultBlockState().setValue(ReliquaryBlock.FACING, door), FLAGS);
                }
                case ROOM_INVERTED -> {
                    // the road overhead: asphalt and a line along the middle, except the ladder's hole and the lamp
                    for (int x = ix0; x <= ix1; x++)
                        for (int z = iz0; z <= iz1; z++) {
                            if (x == lx && z == lz) continue;
                            BlockState above = level.getBlockState(at(x, c, z));
                            if (!above.is(BackroomsMod.POTHOLES_LAMP))
                                level.setBlock(at(x, c, z), (door.getAxis() == Direction.Axis.X ? z == cz : x == cx)
                                        ? BackroomsMod.POTHOLES_ASPHALT_LINE.defaultBlockState() : BackroomsMod.POTHOLES_ASPHALT_CRACKED.defaultBlockState(), FLAGS);
                            BlockState below = level.getBlockState(at(x, b - 1, z));
                            if (!below.is(BackroomsMod.POTHOLES_LAMP) && !below.is(BackroomsMod.POTHOLES_LADDER))
                                level.setBlock(at(x, b - 1, z), BackroomsMod.POTHOLES_ROOF.defaultBlockState(), FLAGS);
                        }
                    // a street lamp hanging upside down from it
                    int hx = cx + 1 <= ix1 && free(cx + 1, cz + 1) ? cx + 1 : cx - 1, hz = cz + 1 <= iz1 ? cz + 1 : cz - 1;
                    BlockState pipe = BackroomsMod.RUSTED_PIPE.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.Y);
                    level.setBlock(at(hx, c - 1, hz), pipe, FLAGS);
                    level.setBlock(at(hx, c - 2, hz), BackroomsMod.POTHOLES_LAMP.defaultBlockState(), FLAGS);
                    glyphs(b, b + 1, 0.2f, false);
                }
                case ROOM_EMBERS -> {
                    int n = 4 + r.nextInt(5);
                    for (int t = 0; t < 40 && n > 0; t++) {
                        int x = ix0 + r.nextInt(ix1 - ix0 + 1), z = iz0 + r.nextInt(iz1 - iz0 + 1), y = b + 1 + r.nextInt(Math.max(1, c - b - 2));
                        if (!free(x, z) || !level.getBlockState(at(x, y, z)).isAir()) continue;
                        level.setBlock(at(x, y, z), ember, FLAGS);
                        n--;
                    }
                    glyphs(b, c - 1, 0.15f, false);
                }
                default -> { }
            }
        }
    }
}
