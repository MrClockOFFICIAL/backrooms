package net.lal.backrooms.level1.halls;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Level1Builder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * Where the settlements are: one of each of the three groups' in every square of about 5,000 blocks, in its own sector; the first explorers' nearer, 1,000 to
 * 1,500 blocks from where everyone arrives. Worked out from the seed (and from what was there before there were any).
 */
public final class Bases {
    public static final int WAYFINDERS = 0, EVEN_TRADE = 1, WARD = 2;
    /** What the groups call themselves, and where they live. */
    public static final String[] GROUPS = {"the Wayfinders", "the Even Trade", "the Ward"}, NAMES = {"Lantern Hall", "the Counting House", "Ward Nine"};
    /** Its walls are so far apart, outside to outside. */
    public static final int W = 62, D = 27;
    /** Regions (of 144 blocks) in a square, each way. */
    static final int SQUARE = Math.max(10, HallsConfig.get().baseEvery / Halls.SIZE);
    private static final int X0 = 24, Z0 = 26;

    /** One of them: whose, its corner in the world, and its floor. */
    public record Base(int group, int x, int z, int f) {
        public int y() { return Halls.floorY(f); }
        public int ri() { return Math.floorDiv(x, Halls.SIZE); }
        public int rj() { return Math.floorDiv(z, Halls.SIZE); }
        /** Just inside the gate, which is in the middle of its south side. */
        public BlockPos gate() { return new BlockPos(x + 31, y(), z + D - 2); }
        public BlockPos middle() { return new BlockPos(x + 31, y(), z + 15); }
        public boolean has(double px, double py, double pz, double more) { return px >= x - more && pz >= z - more && px < x + W + more && pz < z + D + more && py >= y() - 1 && py < y() + Halls.STOREY - 1; }
        public double far(double px, double pz) { return Math.hypot(px - x - 31, pz - z - 13); }
    }

    private final Level1Builder b;
    private final java.util.function.IntBinaryOperator old;
    private final Map<Long, List<Base>> squares = new HashMap<>();

    /** @param old 1 if a cell was built before there were any Halls */
    Bases(Level1Builder b, java.util.function.IntBinaryOperator old) { this.b = b; this.old = old; }

    private synchronized List<Base> square(int si, int sj) {
        return squares.computeIfAbsent((long) si << 32 | sj & 0xffffffffL, k -> {
            List<Base> out = new ArrayList<>();
            HallsConfig c = HallsConfig.get();
            if (!c.settlements) return out;
            for (int g = 0; g < 3; g++) {
                Random r = Halls.dice(b.seed(), si, sj, g, 540);
                boolean first = si == 0 && sj == 0 && g == WAYFINDERS;
                for (int t = 0; t < 6000; t++) {
                    int ri = si * SQUARE - SQUARE / 2 + r.nextInt(SQUARE), rj = sj * SQUARE - SQUARE / 2 + r.nextInt(SQUARE);
                    int x = ri * Halls.SIZE + 8 * (1 + r.nextInt(9)), z = Math.ceilDiv(rj * Halls.SIZE - 14, 40) * 40 + 21 + 40 * r.nextInt(3);
                    int f = g == EVEN_TRADE ? Halls.LOW + 2 * r.nextInt(Halls.FLOORS / 2) : Halls.LOW + 1 + r.nextInt(Halls.FLOORS - 2);
                    Base a = new Base(g, x, z, f);
                    double far = a.far(X0, Z0);
                    if (first ? far < c.firstBaseLeast || far > c.firstBaseMost : far < c.firstBaseLeast) continue;
                    if (fits(a, ri, rj)) { out.add(a); break; }
                }
            }
            return out;
        });
    }

    private boolean fits(Base a, int ri, int rj) {
        if (a.z < rj * Halls.SIZE + 6 || a.z + D + 4 > (rj + 1) * Halls.SIZE - 5 || a.x + W > (ri + 1) * Halls.SIZE - 6 || b.pipes(ri, rj)) return false;
        for (int i = -1; i <= 3; i++) for (int j = -1; j <= 3; j++) if (old.applyAsInt(ri * 3 + i, rj * 3 + j) != 0) return false;
        for (int x : new int[]{a.x - 3, a.x + W / 2, a.x + W + 2}) for (int z : new int[]{a.z - 3, a.z + D + 3}) if (sector(x, z) != a.group) return false;
        return true;
    }

    /** (Aquila, Gild, Gothic: 0, 1, 2, as the groups are.) */
    private int sector(int x, int z) { return b.gild(x, z) ? 1 : b.gothic(x, z) ? 2 : b.ouroboros(x, z) || b.fabled(x, z) || b.garden(x, z) ? 3 : 0; }

    private List<Base> around(double x, double z) {
        int si = Math.floorDiv(Math.floorDiv((int) x, Halls.SIZE) + SQUARE / 2, SQUARE), sj = Math.floorDiv(Math.floorDiv((int) z, Halls.SIZE) + SQUARE / 2, SQUARE);
        List<Base> out = new ArrayList<>();
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) out.addAll(square(si + i, sj + j));
        return out;
    }

    /** Those in or near a region: its own, and any whose colours might be tied up in it. */
    List<Base> near(int ri, int rj) { return around((ri + .5) * Halls.SIZE, (rj + .5) * Halls.SIZE).stream().filter(a -> Math.max(Math.abs(a.ri() - ri), Math.abs(a.rj() - rj)) <= CLOTHS).toList(); }
    /** So many regions out from a settlement its colours are tied to pillars. */
    static final int CLOTHS = 3;

    /** The nearest of a group's (any: -1), or null. */
    public Base nearest(int group, double x, double z) { return around(x, z).stream().filter(a -> group < 0 || a.group == group).min(java.util.Comparator.comparingDouble(a -> a.far(x, z))).orElse(null); }

    /** The one a place is in, or null. */
    public Base at(double x, double y, double z, double more) { for (Base a : around(x, z)) if (a.has(x, y, z, more)) return a; return null; }

    public static Bases of(ServerLevel L) { return Level1.builder(L).halls.bases; }
    /** The settlement something's in, or null (in any other level too). */
    public static Base in(net.minecraft.world.entity.Entity e) { return e.level() instanceof ServerLevel L && L.dimension() == Level1.KEY ? of(L).at(e.getX(), e.getY(), e.getZ(), 0) : null; }
    public static boolean in(ServerLevel L, BlockPos p) { return L.dimension() == Level1.KEY && of(L).at(p.getX(), p.getY(), p.getZ(), 0) != null; }
}
