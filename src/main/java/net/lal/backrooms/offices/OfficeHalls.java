package net.lal.backrooms.offices;

import net.lal.backrooms.offices.OfficePlan.Kind;
import net.lal.backrooms.studio.StudioProps;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The big spaces of the Office Floors that go through more than one floor [ANSWER 23 Dec]: the atrium (three floors or more, with galleries round it and open stairs), the auditorium (two:
 * the stage is on the lower, the way in at the back on the upper) and the mezzanine (two). At most one in a section, never in one with a core. Each is worked out in its own
 * numbers: u across (0 to A), v along (0 to B), and Y up from the lowest floor, so each floor builds its own slice of one thing.
 */
public final class OfficeHalls {
    private static final int P = 7;
    /** Of a hundred sections without a core, how many have one of these. [DEFAULT] The config sets it. */
    public static volatile int IN_HUNDRED = 16;

    private OfficeHalls() {}

    /** Where one is: its walls' corner, turned rot quarters, and its floors. */
    public record Hall(Kind kind, int x, int z, int A, int B, int rot, int lo, int hi) {
        public int w() { return rot % 2 == 0 ? A : B; }

        public int d() { return rot % 2 == 0 ? B : A; }

        /** From its own numbers to a cell of the section. */
        public int[] cell(int u, int v) {
            return switch (rot) { case 0 -> new int[]{x + u, z + v}; case 1 -> new int[]{x + B - v, z + u}; case 2 -> new int[]{x + A - u, z + B - v}; default -> new int[]{x + v, z + A - u}; };
        }

        /** And back. */
        public int[] own(int cx, int cz) {
            int a = cx - x, b = cz - z;
            return switch (rot) { case 0 -> new int[]{a, b}; case 1 -> new int[]{b, B - a}; case 2 -> new int[]{A - a, B - b}; default -> new int[]{A - b, a}; };
        }

        /** The way that is "along" (towards bigger v), and f quarters clockwise from its opposite: 0 towards smaller v, 1 bigger u, 2 bigger v, 3 smaller u. */
        public int face(int f) { return f + rot & 3; }

        public boolean on(int floor) { return floor >= lo && floor <= hi; }
    }

    static Hall at(long seed, int i, int j) {
        if (IN_HUNDRED <= 0 || OfficePlan.old(i, j) || OfficePlan.coreAt(seed, i, j) != null) return null;
        java.util.Random r = new java.util.Random(OfficePlan.mix(seed, i, j, 0xA721A3L));
        if (r.nextInt(100) >= IN_HUNDRED) return null;
        int n = r.nextInt(10), rot = r.nextInt(4), last = net.lal.backrooms.Strata.OFFICE_COUNT - 1;
        Kind k = n < 4 ? Kind.ATRIUM : n < 7 ? Kind.MEZZANINE : Kind.AUDITORIUM;
        int A = k == Kind.ATRIUM ? 26 : k == Kind.MEZZANINE ? 32 : 22, B = k == Kind.ATRIUM ? 26 : k == Kind.MEZZANINE ? 26 : 30;
        int lo = k == Kind.ATRIUM ? r.nextInt(3) : r.nextInt(last), hi = k == Kind.ATRIUM ? Math.min(last, lo + 2 + r.nextInt(3)) : lo + 1;
        int w = rot % 2 == 0 ? A : B, d = rot % 2 == 0 ? B : A;
        for (int f = lo; f <= hi; f++) if (OfficePlan.endless(seed, f, i, j)) return null;
        return new Hall(k, 12 + 4 * r.nextInt((OfficePlan.S - 24 - w) / 4 + 1), 12 + 4 * r.nextInt((OfficePlan.S - 24 - d) / 4 + 1), A, B, rot, lo, hi);
    }

    /** What a cell inside one is on a floor, q floors up: FREE where somebody can walk about on that floor, HALL everywhere else. */
    static byte cell(Hall h, int q, int u, int v) {
        int top = h.hi - h.lo;
        return switch (h.kind) {
            case ATRIUM -> {
                if (q == 0) yield flight(u, v, 10, 16) || u == 7 && v >= 10 && v <= 17 ? OfficePlan.HALL : OfficePlan.FREE;
                if (Math.min(Math.min(u, v), Math.min(h.A - u, h.B - v)) <= 3) yield OfficePlan.FREE;
                boolean arrive = v == 8 || v == 9, leave = q < top && (v == 17 || v == 18);
                yield u >= 4 && u <= 6 && (arrive || leave) ? OfficePlan.FREE : OfficePlan.HALL;
            }
            case MEZZANINE -> {
                if (q == 0) yield u <= 4 && v >= 13 && v <= 19 ? OfficePlan.HALL : OfficePlan.FREE;
                yield v < 12 || v == 12 && u <= 3 ? OfficePlan.FREE : OfficePlan.HALL;
            }
            default -> q == 0 ? v >= 6 && v <= 9 ? OfficePlan.FREE : OfficePlan.HALL : v >= 24 ? OfficePlan.FREE : OfficePlan.HALL;
        };
    }

    private static boolean flight(int u, int v, int from, int to) { return u >= 5 && u <= 6 && v >= from && v <= to; }

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private static BlockState step(Hall h, int f) { return net.lal.backrooms.BackroomsMod.FISHER_MILL_CONCRETE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, OfficeRender.FACES[h.face(f)]); }

    private static BlockState rail() { return OfficeProps.BALUSTRADE.defaultBlockState(); }

    private static BlockState light(int n) { return Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, n); }

    /** What is at a place inside one, for the parts that aren't a floor somebody walks about on; null: an ordinary floor and ceiling (with nothing over it if {@link #over} says so). */
    static BlockState block(Hall h, int u, int v, int Y) {
        int q = Math.floorDiv(Y, P), y = Math.floorMod(Y, P), top = h.hi - h.lo;
        BlockState slab = OfficeBlocks.CONCRETE.defaultBlockState(), white = OfficeBlocks.WHITE.plain().defaultBlockState();
        switch (h.kind) {
            case ATRIUM -> {
                if (cell(h, q, u, v) == OfficePlan.FREE) return null;
                if (q == top && y == 5) return OfficeProps.SKYLIGHT.defaultBlockState();
                if (q == top && y == 6) return slab;
                if (flight(u, v, 10, 16)) {                                                   // the open stairs, one flight over another: up from v = 16 to v = 10
                    int s = 16 - v;
                    if (s == 6 && y == 0) return q > 0 ? step(h, 0) : OfficeProps.TERRAZZO.defaultBlockState();
                    if (q == 0 && y == 0) return OfficeProps.TERRAZZO.defaultBlockState();
                    return q < top && y == 1 + s && s < 6 ? step(h, 0) : AIR;
                }
                boolean side = u == 7 && v >= 10 && v <= 17;
                if (q == 0) return y == 0 ? OfficeProps.TERRAZZO.defaultBlockState() : side && y > 0 && q < top && v < 17 && (y == 17 - v + 1 || y == 17 - v) && y < P ? rail() : AIR;
                boolean ring = Math.min(Math.min(u, v), Math.min(h.A - u, h.B - v)) == 4, bay = u <= 7 && (v >= 7 && v <= 10 || q < top && v >= 16 && v <= 19);
                if (ring || bay) return y == 0 ? white : y == 1 ? rail() : y >= 5 && q < top ? white : AIR;
                if (side && q < top && y > 1 && (y == 17 - v + 1 || y == 17 - v)) return rail();
                return u % 5 == 3 && v % 5 == 3 && y == 3 ? light(13) : AIR;
            }
            case MEZZANINE -> {
                if (cell(h, q, u, v) == OfficePlan.FREE) return null;
                if (u <= 4 && v >= 13 && v <= 19) {                                           // the wide stairs, against one side: up from v = 19 to v = 13
                    int s = 19 - v;
                    if (u == 4) return q == 0 ? y == 0 ? OfficeProps.TERRAZZO.defaultBlockState() : y <= s ? white : y == s + 1 ? rail() : AIR : y == 0 ? s == 6 ? white : AIR : y == 1 && s >= 5 || y == 0 ? rail() : y >= 5 ? ceil(h, u, v, y) : AIR;
                    if (q == 0) return y == 0 ? OfficeProps.TERRAZZO.defaultBlockState() : y <= s ? white : y == s + 1 && s < 6 ? step(h, 0) : AIR;
                    return y == 0 ? s == 6 ? step(h, 0) : AIR : ceil(h, u, v, y);
                }
                if (v == 12) return y == 0 ? white : y == 1 ? rail() : ceil(h, u, v, y);
                return ceil(h, u, v, y);
            }
            default -> {                                                                      // the auditorium: a stage, seven rows going up, and the way out at the back of them
                if (cell(h, q, u, v) == OfficePlan.FREE) return null;
                if (Y >= 12) return Y == 12 ? (u % 6 == 3 && v % 5 == 2 ? OfficeBlocks.TROFFER.defaultBlockState().setValue(net.lal.backrooms.LightPanelBlock.LIT, (u + v) % 4 == 0).setValue(net.lal.backrooms.LightPanelBlock.SWITCHED_OFF, (u + v) % 4 != 0) : OfficeBlocks.CEILING.defaultBlockState()) : slab;
                BlockState wood = OfficeBlocks.PANEL.defaultBlockState(), carpet = OfficeBlocks.BLACK.clean().defaultBlockState();
                if (v < 6) {
                    if (Y <= 1) return Y == 1 && v == 5 && (u == 2 || u == h.A - 2) ? step(h, 0) : wood;
                    if (v == 1 && Y <= 11 && u > 0 && u < h.A) return prop("st:curtain" + (Y == 2 ? "_hem" : ""), h.face(2), 0);
                    return v == 4 && Y == 8 && u % 5 == 1 ? light(12) : AIR;
                }
                if (v < 10) return AIR;
                int row = (v - 10) / 2, front = (v - 10) % 2;
                boolean aisle = u >= 10 && u <= 12 || u == 1 || u == h.A - 1;
                if (Y <= row) return carpet;
                if (Y == row + 1) return aisle && front == 0 ? step(h, 2) : carpet;
                if (!aisle && front == 1 && Y <= row + 3) return prop((u * 7 + v * 5) % 11 == 0 ? "st:theatre_seat" : "st:theatre_seat_up", h.face(0), Y - row - 2);
                return Y == 9 && u % 6 == 3 && v % 6 == 0 ? light(7) : AIR;
            }
        }
    }

    private static BlockState ceil(Hall h, int u, int v, int y) {
        return y == 6 ? OfficeBlocks.CONCRETE.defaultBlockState() : y == 5 ? u % 6 >= 2 && u % 6 <= 3 && v % 5 == 2 ? OfficeBlocks.TROFFER.defaultBlockState().setValue(net.lal.backrooms.LightPanelBlock.STYLE, 1) : OfficeBlocks.CEILING.defaultBlockState()
                : y == 1 && u % 6 == 3 && v % 6 == 3 ? light(11) : AIR;
    }

    /** Whether there's nothing over a walked-on cell till the next floor up (so its floor builds no ceiling there). */
    static boolean over(Hall h, int q, int u, int v) { return q < h.hi - h.lo && cell(h, q + 1, u, v) == OfficePlan.HALL && !(h.kind == Kind.ATRIUM && Math.min(Math.min(u, v), Math.min(h.A - u, h.B - v)) <= 4) && !(h.kind == Kind.MEZZANINE && v <= 12); }

    /** An object of this level, the Studio's ("st:") or Liminal Home's ("lh:"). */
    static BlockState prop(String n, int f, int part) {
        Direction d = OfficeRender.FACES[f];
        return n.startsWith("st:") ? StudioProps.state(n.substring(3), d, part) : n.startsWith("lh:") ? net.lal.backrooms.home.HomeProps.state(n.substring(3), d, part) : OfficeProps.state(n, d, part);
    }

    static StudioProps.Spec spec(String n) {
        return n.startsWith("st:") ? StudioProps.spec(n.substring(3)) : n.startsWith("lh:") ? net.lal.backrooms.home.HomeProps.spec(n.substring(3)) : OfficeProps.spec(n);
    }
}
