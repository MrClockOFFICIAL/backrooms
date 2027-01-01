package net.lal.backrooms.level1.halls;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Halls, as they're built since Beta 1.3: eight floors, A at the top to H at the bottom, in regions of 3 x 3 cells ({@link Region}), each worked out whole
 * before any of it is built. The top four floors are at the heights the old garage's four were, and the pillars stand on the same grid, so that new ground
 * meets old. Everything plain repeats every {@link Drift#STEP_X} by {@link Drift#STEP_Z} blocks ({@link Motif}), which is what lets {@link Drift} work.
 */
public final class Halls {
    private Halls() {}

    public static final int CELL = 48, SIZE = CELL * 3, STOREY = 6, BASE = 64;
    /** The author's pictures some places are made after: each has a place it's seen from. */
    public static final java.util.List<String> PICTURES = java.util.List.of("01", "02", "03", "04", "05", "06", "07", "08", "09", "10", "11a", "11b", "nav");
    /** Floors are numbered from the old garage's bottom one, 0: so H is -4 and A is 3. */
    public static final int LOW = -4, TOP = 3, FLOORS = TOP - LOW + 1;
    /** The lowest block of all, and how many layers there are up to the top of the roof. */
    public static final int Y0 = floorY(LOW) - 2, HIGH = floorY(TOP + 1) + 1 - Y0;

    public enum Sector { AQUILA, GILD, GOTHIC, OUROBOROS, FABLED, GARDEN }

    /** Feet height on a floor. */
    public static int floorY(int f) { return BASE + f * STOREY; }
    public static int floorOf(double y) { return Math.clamp((int) Math.floor((y - BASE) / STOREY), LOW, TOP); }
    public static char letter(int f) { return (char) ('A' + TOP - f); }
    /** Whether a floor is only the upper half of a hall two storeys high (every other one in the Gild Sector). */
    static boolean upper(Sector s, int f) { return s == Sector.GILD && (f - LOW & 1) == 1; }
    /** How many of a floor's lights are dead: a twelfth on A, six in ten on H. */
    public static double dead(int f) { return 1 / 12. + (TOP - f) / 7. * (.6 - 1 / 12.); }

    // ------------------------------------------------------------------ dice, the same for the same place always

    static long hash(long seed, int... v) {
        long h = seed * 0x9E3779B97F4A7C15L;
        for (int a : v) { h ^= a * 0xC2B2AE3D27D4EB4FL; h = Long.rotateLeft(h, 29) * 0xBF58476D1CE4E5B9L; h ^= h >>> 32; }
        h = (h ^ h >>> 30) * 0x94D049BB133111EBL;
        return h ^ h >>> 31;
    }

    static double unit(long seed, int... v) { return (hash(seed, v) >>> 11) * 0x1.0p-53; }
    static java.util.Random dice(long seed, int... v) { return new java.util.Random(hash(seed, v)); }

    // ------------------------------------------------------------------ what blocks are like

    private static final Map<BlockState, Double> TALL = new ConcurrentHashMap<>();

    /** How high a block stands in your way, 0 (you walk through it) to 1 or more. */
    static double tall(BlockState s) {
        if (s == null || s.isAir()) return 0;
        if (s.getBlock() instanceof PushDoor) return 0;                                                    // (you only have to walk into them)
        return TALL.computeIfAbsent(s, q -> { var v = q.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO); return v.isEmpty() ? 0 : v.max(Direction.Axis.Y); });
    }

    private static final Map<Block, Boolean> WALLS = new IdentityHashMap<>();
    static { for (Block b : new Block[]{HallBlocks.CONCRETE, HallBlocks.WHITE, HallBlocks.CINDER, HallBlocks.RIBBED, HallBlocks.VAULT_WALL, HallBlocks.SITE_WALL, HallBlocks.RED_PLANKS, HallBlocks.CLEAN_WHITE, HallBlocks.MOSS, HallBlocks.SUN_WALL, HallBlocks.PALE, HallBlocks.BRICK, HallBlocks.PADDING, net.lal.backrooms.level1.Level1Blocks.BEADBOARD, net.lal.backrooms.level1.Level1Blocks.OCHRE_WALL}) WALLS.put(b, true); for (Block b : net.lal.backrooms.level1.Level1Blocks.PARTITIONS) WALLS.put(b, true); }
    public static boolean isWall(BlockState s) { return s != null && WALLS.containsKey(s.getBlock()); }

    /** A wall's block: running along x or z, so high above its floor. */
    static BlockState wall(Block b, int x, int z, int up, boolean alongX, int v) {
        if (!b.defaultBlockState().hasProperty(HallBlocks.A)) return b.defaultBlockState();                  // (one that looks the same everywhere)
        return b.defaultBlockState().setValue(HallBlocks.A, (alongX ? x : z) & 3).setValue(HallBlocks.B, Math.min(up, 3)).setValue(HallBlocks.V, v);
    }

    static BlockState flat(Block b, int x, int z, int v) { return b.defaultBlockState().setValue(HallBlocks.A, x & 3).setValue(HallBlocks.B, z & 3).setValue(HallBlocks.V, v); }
    static BlockState pillar(int kind, int px, int pz, int up) { return HallBlocks.PILLAR.defaultBlockState().setValue(HallBlocks.KIND, kind).setValue(HallBlocks.PART, px + 2 * pz).setValue(HallBlocks.ROW, up); }
    static BlockState facing(Block b, Direction d) { return b.defaultBlockState().setValue(HallBlocks.FACING, d); }
    static BlockState tube(Direction d, boolean lit) { return facing(HallBlocks.UPRIGHT_TUBE, d).setValue(HallBlocks.LIT, lit); }
    static BlockState over(Block b, boolean alongX, boolean head) { return b.defaultBlockState().setValue(HallBlocks.AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z).setValue(HallBlocks.HEAD, head); }
    static BlockState batten(boolean alongX, boolean lit) { return HallBlocks.BATTEN.defaultBlockState().setValue(HallBlocks.AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z).setValue(HallBlocks.LIT, lit); }
    static BlockState letter(int f, Direction d, boolean worn) { return facing(HallBlocks.LETTER, d).setValue(HallBlocks.LETTER_OF, TOP - f).setValue(HallBlocks.WORN, worn); }
    static BlockState number(int n, Direction d) { return facing(HallBlocks.NUMBER, d).setValue(HallBlocks.NUMBER_OF, Math.floorMod(n, 100)); }
}
