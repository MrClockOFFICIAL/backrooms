package net.lal.backrooms.level1.halls;

import static net.lal.backrooms.level1.halls.Halls.LOW;
import static net.lal.backrooms.level1.halls.Halls.TOP;
import static net.lal.backrooms.level1.halls.Halls.floorY;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import net.lal.backrooms.level1.Level1Blocks;
import net.lal.backrooms.level94.DecorBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What isn't plain in the Halls: the ramps, the places made after the author's pictures (docs/level1/recreations says what's where in each), and what's
 * been left standing about. All of it stands in the half of the 48 x 40 pattern the stairwells aren't in: 48 long and, between two rows of pillars, 18 wide.
 */
final class Pieces {
    /** The pictures of the Aquila Sector, and the floor each is on: the one its pillars say, if they say one (100: any; 101: D or lower). */
    static final String[] NAMES = {"01", "02", "03", "04", "05", "nav"};
    private static final int[] ON = {-3, 1, 100, 100, -2, 101};
    /** The other sectors' own: each is wherever there's room for it in a region (or cell) of the kind. */
    static final java.util.Map<String, Halls.Sector> OF = new java.util.LinkedHashMap<>();
    static { OF.put("06", Halls.Sector.GILD); OF.put("07", Halls.Sector.GOTHIC); OF.put("08", Halls.Sector.OUROBOROS); OF.put("10", Halls.Sector.FABLED); OF.put("09", Halls.Sector.GARDEN); }
    /** Each is in about one region in so many (a region is nine cells). */
    static final double ONE_IN = 40 / 9.;

    private Pieces() {}

    private record Slot(int x, int z, int f) {}

    static void place(Region g) {
        Random r = g.dice(510);
        List<Slot> slots = new ArrayList<>();
        for (int u = 0; u < 3; u++) for (int v = Math.floorDiv(g.z0, 40); v * 40 < g.z0 + Halls.SIZE; v++) for (int f = LOW; f <= TOP; f++) slots.add(new Slot(g.x0 + u * 48, v * 40 + 20, f));
        slots.removeIf(s -> s.z < g.z0 + 3 || s.z + 20 > g.z0 + Halls.SIZE);
        Collections.shuffle(slots, r);
        for (int k = 0; k < NAMES.length; k++) {
            if (g.spec.sector() != Halls.Sector.AQUILA || !may(g.spec.seed(), g.spec.ri(), g.spec.rj(), NAMES[k])) continue;
            for (Slot s : slots) {
                if (ON[k] == 101 ? s.f > 0 : ON[k] != 100 && s.f != ON[k]) continue;
                if (!g.free(s.x + 1, s.z + 2, s.x + 47, s.z + 19, s.f)) continue;
                new Pieces.Set(g, s, r).draw(NAMES[k]);
                break;
            }
        }
        OF.forEach((name, of) -> {
            if (of == Halls.Sector.GARDEN) return;                                                             // (all of it's the picture: {@link Cells})
            for (Slot s : slots) {
                int j = Math.floorDiv(s.z - g.z0, Halls.CELL);
                if (g.spec.cells().get(Math.floorDiv(s.x - g.x0, Halls.CELL) + 3 * j) != of || g.old(s.x, s.z) || g.motif(s.f).upper || s.z < g.z0 + j * Halls.CELL + 1 || s.z + 20 >= g.z0 + (j + 1) * Halls.CELL || !g.loose(s.x + 1, s.z, s.x + 47, s.z + 20, s.f)) continue;
                new Pieces.Set(g, s, r).draw(name);
                break;
            }
        });
        if (g.spec.sector() != Halls.Sector.AQUILA) slots.removeIf(s -> g.motif(s.f).upper);
        ways(g, slots, r);
        int ramps = g.spec.sector() == Halls.Sector.AQUILA ? 0 : 3;                                          // (vaults and high roofs leave no room for any)
        for (Slot s : slots) if (ramps < 3 && s.f < TOP && ramp(g, s, r)) ramps++;
        // what's lying about is in the same places all over a floor, wherever there's room for it: one more thing that makes everywhere look like where you were ({@link Drift})
        for (Slot s : slots) { Random same = g.same(s.f, 523); if (same.nextInt(100) < 55) clutter(g, s, same); }
        landmarks(g, new Random(Halls.hash(g.spec.seed(), g.spec.ri(), g.spec.rj(), 521)));
        fittings(g, r);
        shelves(g, new Random(Halls.hash(g.spec.seed(), g.spec.ri(), g.spec.rj(), 519)));
    }

    /** The warehouse's shelving, three bays deep and standing free, with crates on it; and in one run in three another underneath, in the middle, where you'd have to stoop to see it. */
    private static void shelves(Region g, Random r) {
        for (int c = 0; c < 9; c++) {
            if (g.spec.cells().get(c) != Halls.Sector.GILD) continue;
            for (int f = LOW; f <= TOP; f++) {
                if (g.motif(f).upper) continue;
                for (int t = 0, n = 2; t < 40 && n > 0; t++) {
                    boolean along = r.nextBoolean();
                    int len = 4 + r.nextInt(3), w = along ? len : 3, d = along ? 3 : len, x0 = g.x0 + c % 3 * Halls.CELL + 2 + r.nextInt(Halls.CELL - w - 4), z0 = g.z0 + c / 3 * Halls.CELL + 2 + r.nextInt(Halls.CELL - d - 4), y = floorY(f);
                    boolean ok = g.free(x0 - 2, z0 - 2, x0 + w + 1, z0 + d + 1, f);
                    for (int x = x0 - 2; ok && x < x0 + w + 2; x++) for (int z = z0 - 2; ok && z < z0 + d + 2; z++) ok = g.air(x, y, z) && g.air(x, y + 1, z) && g.air(x, y + 2, z) && Halls.tall(g.get(x, y - 1, z)) >= 1;
                    if (!ok) continue;
                    int under = r.nextInt(3) == 0 ? 1 + r.nextInt(len - 2) : -1;
                    for (int x = 0; x < w; x++) for (int z = 0; z < d; z++) {
                        boolean mid = (along ? z : x) == 1;
                        Direction q = Direction.from2DDataValue(r.nextInt(4));
                        if (mid && (along ? x : z) == under) { g.set(x0 + x, y, z0 + z, Crates.state(r.nextInt(6), 2, q)); g.mark("under", x0 + x, y, z0 + z); continue; }
                        g.set(x0 + x, y, z0 + z, Crates.RACK.defaultBlockState().setValue(HallBlocks.AXIS, along ? Direction.Axis.X : Direction.Axis.Z));
                        if (r.nextInt(100) < 38) g.set(x0 + x, y + 1, z0 + z, Crates.state(r.nextInt(6), r.nextInt(3), q));
                    }
                    g.take(x0 - 1, z0 - 1, x0 + w, z0 + d, f, false);
                    g.mark("shelf", x0, y, z0);
                    n--;
                }
            }
        }
    }

    /** Whether a region is one of those that should have a picture's place in it. */
    static boolean may(long seed, int ri, int rj, String name) { return Halls.unit(seed, ri, rj, 511, name.hashCode()) < 1 / ONE_IN; }

    // ------------------------------------------------------------------ the ways into the Corridors

    /** A block of concrete between the pillars with push doors in one end: about one a cell, never one over another. */
    private static void ways(Region g, List<Slot> slots, Random r) {
        java.util.Set<Integer> cells = new java.util.HashSet<>(), spots = new java.util.HashSet<>();
        for (Slot s : slots) {
            if (g.motif(s.f).upper || spots.contains(s.x * 31 + s.z)) continue;
            for (int t = 0; t < 12; t++) {
                boolean south = r.nextBoolean();
                int k = 1 + r.nextInt(4), z = s.z + 4 + r.nextInt(12), j = Math.floorDiv(z, Halls.CELL), on = south ? 1 : -1, m = Math.floorDiv(z - j * Halls.CELL + 8 * on, 8);
                if (Math.floorMod(z, 8) != (south ? 3 : 5) || m - on < 1 || m - on > 4) continue;
                Ways.Way w = new Ways.Way(s.x + 8 * k + 4, z, south, s.f, r.nextInt(Passages.STOREYS));
                int far = w.z(Ways.DEEP + 1), a = Math.min(z, far), b = Math.max(z, far), xa = w.x() - 3, xb = w.x() + 4, y = floorY(s.f), cell = Math.floorDiv(s.x - g.x0, Halls.CELL) + 3 * Math.floorDiv(z - g.z0, Halls.CELL);
                if (a < s.z + 2 || b > s.z + 18 || Math.floorDiv(far, Halls.CELL) != j || cells.contains(cell) || !g.free(xa - 1, Math.min(a, w.z(-3)), xb + 1, Math.max(b, w.z(-3)), s.f)) continue;
                Block of = g.motif(s.f).wall;
                g.clear(xa, y, Math.min(a, w.z(-3)), xb, y + 4, Math.max(b, w.z(-3)));
                for (int x = xa; x <= xb; x++) for (int q = a; q <= b; q++) for (int up = 0; up < 5; up++) g.set(x, y + up, q, Halls.wall(of, x, q, up, q == a || q == b, (x + q >> 2) & 3));
                Ways.build(w, y, g::set);
                for (int x = xa + 1; x < xb; x++) for (int up = 0; up < 5; up++) if (up > 1 || x != w.x() && x != w.x() + 1) g.set(x, y + up, z, Halls.wall(of, x, z, up, true, (x + z >> 2) & 3));   // (its front's like the rest of it)
                for (int x = w.x() - 2; x <= w.x() + 3; x++) for (int q = a; q <= b; q++) if (q != z) g.set(x, y + 4, q, Halls.wall(of, x, q, 4, true, 0));
                Direction out = w.in().getOpposite();
                if (r.nextInt(5) < 2) g.set(w.x() + r.nextInt(2), y + 2, w.z(-1), (r.nextBoolean() ? Level1Blocks.EXIT_LEFT : Level1Blocks.EXIT_RIGHT).defaultBlockState().setValue(DecorBlock.FACING, out));
                g.set(w.x() - 2, y + 2, w.z(-1), Halls.tube(out, true));
                if (r.nextInt(3) == 0) g.set(w.x() + r.nextInt(3) - 1, y, w.z(-2), Halls.facing(HallBlocks.PAINTING, Direction.from2DDataValue(r.nextInt(4))).setValue(HallBlocks.ART, r.nextInt(6)).setValue(HallBlocks.POSE, 2));
                g.take(xa - 1, Math.min(a, w.z(-3)), xb + 1, Math.max(b, w.z(-3)), s.f, false);
                g.take(xa, a, xb, b, s.f, true);
                g.ways.add(w);
                g.mark("push", w.x(), y, w.z(-2));
                cells.add(cell);
                spots.add(s.x * 31 + s.z);
                break;
            }
        }
    }

    // ------------------------------------------------------------------ ramps

    /** From this floor up to the next: six wide, 24 long, along the aisle between two rows of pillars; walled in once you're under the floor above. */
    private static boolean ramp(Region g, Slot s, Random r) {
        int xa = s.x + 8 * (1 + r.nextInt(2)), xb = xa + 23, za = s.z + 8, zb = za + 5, y = floorY(s.f), f = s.f;
        if (!g.free(xa - 3, s.z + 2, xb + 3, s.z + 19, f) || !g.free(xa - 3, s.z + 2, xb + 3, s.z + 19, f + 1)) return false;
        for (int q = 0; q < 2; q++) g.clear(xa - 3, y + 6 * q, s.z + 2, xb + 3, y + 6 * q + 4, s.z + 19);
        boolean east = r.nextBoolean();
        Direction up = east ? Direction.EAST : Direction.WEST;
        Block b = g.motif(f).wall;
        for (int k = 0; k < 24; k++) {
            int x = east ? xa + k : xb - k, h = k / 4;
            if (k >= 8) {
                for (int e = 0; e < 5; e++) { g.set(x, y + e, za - 1, Halls.wall(b, x, za - 1, e, true, 0)); g.set(x, y + e, zb + 1, Halls.wall(b, x, zb + 1, e, true, 2)); }
                g.set(x, y + 6, za - 1, Halls.facing(HallBlocks.RAIL, Direction.SOUTH));
                g.set(x, y + 6, zb + 1, Halls.facing(HallBlocks.RAIL, Direction.NORTH));
            }
            for (int z = za; z <= zb; z++) {
                for (int e = 0; e < h; e++) g.set(x, y + e, z, Halls.flat(HallBlocks.CEILING, x, z, 0));
                g.set(x, y + h, z, Halls.facing(HallBlocks.RAMP, up).setValue(HallBlocks.STEP, k % 4));
                if (k >= 8 && h < 5) g.clear(x, y + 5, z);
            }
            if (k == 7) for (int z = za - 1; z <= zb + 1; z++) g.set(x, y + 6, z, Halls.facing(HallBlocks.RAIL, up));
            if (k == 9) g.set(x, y + h + 2, za, Halls.tube(Direction.SOUTH, true));
        }
        g.take(xa - 3, s.z + 2, xb + 3, s.z + 19, f, false);
        g.take(xa - 3, s.z + 2, xb + 3, s.z + 19, f + 1, false);
        g.take(xa, za - 1, xb, zb + 1, f, true);
        g.take(xa, za - 1, xb, zb + 1, f + 1, true);
        g.mark("ramp", east ? xa - 2 : xb + 2, y, za + 2);
        return true;
    }

    // ------------------------------------------------------------------ what's been left about

    private static void clutter(Region g, Slot s, Random r) {
        for (int t = 0; t < 30; t++) {
            int x = s.x + 2 + r.nextInt(44), z = s.z - 17 + r.nextInt(35), f = s.f, y = floorY(f);
            if (!g.free(x - 1, z - 1, x + 2, z + 1, f)) continue;
            Direction d = Direction.from2DDataValue(r.nextInt(4));
            boolean leaning = false;
            for (Direction q : Direction.Plane.HORIZONTAL) leaning |= Halls.tall(g.get(x + q.getStepX(), y, z + q.getStepZ())) >= 1;
            int kind = r.nextInt(10);
            if (kind > 1 && !leaning || !g.air(x, y, z) || !g.air(x, y + 1, z)) continue;
            switch (kind) {
                case 0 -> {                                                                                    // a dead car, in a bay
                    int cz = s.z + (r.nextBoolean() ? 3 : 14) - 20 * r.nextInt(2), cx = s.x + 8 * r.nextInt(6) + 3;
                    if (!g.free(cx - 2, cz - 1, cx + 4, cz + 5, f) || !clear(g, cx, y, cz, 3, 4)) continue;
                    g.late.add(new Region.Late(new net.minecraft.core.BlockPos(cx, y, cz), Direction.NORTH, r.nextInt(4)));
                    g.take(cx - 1, cz, cx + 3, cz + 4, f, false);
                }
                case 1, 2 -> { g.set(x, y, z, Halls.facing(HallBlocks.RUBBLE, d)); if (g.air(x + 1, y, z)) g.set(x + 1, y, z, Halls.facing(HallBlocks.REBAR, d)); }
                case 3, 4 -> g.set(x, y, z, Halls.facing(HallBlocks.SACK, d));
                case 5 -> { g.set(x, y, z, Halls.facing(HallBlocks.SACK_STACK, d)); if (g.air(x + 1, y, z)) g.set(x + 1, y, z, Halls.facing(HallBlocks.SACK, d)); }
                case 6 -> g.set(x, y, z, Halls.facing(HallBlocks.CHAIR, d));
                case 7 -> g.set(x, y, z, Halls.facing(HallBlocks.LOUVRE, d));
                default -> { g.set(x, y, z, Halls.facing(HallBlocks.REBAR, d)); }
            }
            g.take(x, z, x + 1, z, f, false);
            return;
        }
    }

    /** Something to walk towards, every so often: a pillar painted a colour, or a table and chairs under a light of their own. Two or three a floor of each region. */
    private static void landmarks(Region g, Random r) {
        for (int f = LOW; f <= TOP; f++) {
            if (g.motif(f).upper) continue;
            int y = floorY(f), left = 1 + r.nextInt(2);
            for (int t = 0; t < 60 && left > 0; t++) {
                int x = g.x0 + 8 * r.nextInt(18), z = Math.ceilDiv(g.z0, 20) * 20 + 20 * r.nextInt(7);
                if (!g.in(x + 1, z + 1) || g.old(x, z) || !g.get(x, y, z).is(HallBlocks.PILLAR) || !g.get(x + 1, y, z + 1).is(HallBlocks.PILLAR)) continue;
                int c = HallBlocks.RED + r.nextInt(3);
                for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) for (int up = 0; up < 5; up++) if (g.get(x + a, y + up, z + b).is(HallBlocks.PILLAR)) g.set(x + a, y + up, z + b, Halls.pillar(c, a, b, up));
                g.mark("coloured", x, y, z);
                left--;
            }
            if (r.nextInt(3) != 0) continue;
            for (int t = 0; t < 60; t++) {
                int x = g.x0 + 4 + r.nextInt(Halls.SIZE - 9), z = g.z0 + 4 + r.nextInt(Halls.SIZE - 9);
                if (!g.free(x - 2, z - 2, x + 3, z + 2, f)) continue;
                boolean ok = true;
                for (int a = -2; a <= 3 && ok; a++) for (int b = -2; b <= 2 && ok; b++) for (int up = 0; up < 5 && ok; up++) ok = g.air(x + a, y + up, z + b);
                if (!ok) continue;
                Direction d = Direction.NORTH;
                g.set(x, y, z, Halls.facing(HallBlocks.TABLE, d)); g.set(x + 1, y, z, Halls.facing(HallBlocks.TABLE, d));
                g.set(x, y, z + 1, Halls.facing(HallBlocks.CHAIR, r.nextBoolean() ? d : Direction.EAST)); g.set(x + 1, y, z - 1, Halls.facing(HallBlocks.CHAIR, d.getOpposite()));
                g.set(x, y + 4, z, Halls.batten(true, true)); g.set(x + 1, y + 4, z, Halls.batten(true, true));
                g.take(x - 1, z - 1, x + 2, z + 1, f, false);
                g.mark("table", x, y, z);
                break;
            }
        }
    }

    private static boolean clear(Region g, int x, int y, int z, int w, int l) { for (int a = 0; a < w; a++) for (int b = 0; b < l; b++) if (Halls.tall(g.get(x + a, y, z + b)) > 0 || !g.air(x + a, y + 1, z + b)) return false; return true; }

    /** Lockers and live outlets by the stairwells, and here and there a sign that points to a way out. */
    private static void fittings(Region g, Random r) {
        for (var p : List.copyOf(g.marks.getOrDefault("stairs", List.of()))) {
            int wx = p.getX() - 2, y = p.getY(), sz = p.getZ() + 2;
            Random same = g.same(Halls.floorOf(y + .5), 524);
            if (same.nextInt(100) < 40 && g.air(wx - 1, y, sz + 3) && !Lifts.by(g, wx, sz)) { g.set(wx - 1, y, sz + 3, Level1Blocks.LOCKER.defaultBlockState().setValue(DecorBlock.FACING, Direction.WEST)); g.mark("locker", wx - 1, y, sz + 3); }
            if (same.nextInt(100) < 50) { g.set(wx + 8, y, sz + 1, Level1Blocks.OUTLET.defaultBlockState().setValue(DecorBlock.FACING, Direction.EAST)); g.mark("outlet", wx + 8, y, sz + 1); }
        }
        boolean glyphs = Math.floorMod(Halls.hash(g.spec.seed(), g.spec.ri() >> 1, g.spec.rj() >> 1, 507), 3L) == 0;
        for (int f = LOW; f <= TOP; f++) {                                                                     // signs: one or none in each stretch of the pattern, the same one all over a floor
            Random same = g.same(f, 525);
            if (same.nextInt(5) < 2) continue;
            int u = 8 * same.nextInt(6), v = 20 * same.nextInt(2) + 2, y = floorY(f) + 3;
            boolean left = same.nextBoolean();
            for (int x = g.x0 + u; x < g.x0 + Halls.SIZE; x += Motif.W) for (int z = Math.ceilDiv(g.z0 - v, Motif.D) * Motif.D + v; z < g.z0 + Halls.SIZE; z += Motif.D) {
                if (!g.in(x, z) || !g.in(x, z - 1) || !g.get(x, y, z - 1).is(HallBlocks.PILLAR) || !g.air(x, y, z)) continue;
                g.set(x, y, z, (glyphs ? left ? Level1Blocks.GLYPH_LEFT : Level1Blocks.GLYPH_RIGHT : left ? Level1Blocks.EXIT_LEFT : Level1Blocks.EXIT_RIGHT).defaultBlockState().setValue(DecorBlock.FACING, Direction.SOUTH));
                g.mark("sign", x, y, z);
            }
        }
    }

    // ------------------------------------------------------------------ the pictures

    /** One picture's place. Everything in it is given as seen from the camera: so far to the right (or, less than 0, left), up from the floor, and ahead. */
    private static final class Set {
        final Region g;
        final Slot s;
        final Random r;
        final int cx, cz, y;
        /** Ahead, back, right and left, as the camera sees them. */
        static final Direction ON = Direction.EAST, BACK = Direction.WEST, RIGHT = Direction.SOUTH, LEFT = Direction.NORTH;

        Set(Region g, Slot s, Random r) { this.g = g; this.s = s; this.r = r; cx = s.x + 2; cz = s.z + 10; y = floorY(s.f); }

        void put(int right, int up, int on, BlockState b) { g.set(cx + on, y + up, cz + right, b); }
        void wallAcross(int on, int a, int b, Block w) { g.wall(cx + on, cz + a, cx + on, cz + b, s.f, w, r); }
        void wallAlong(int right, int a, int b, Block w) { g.wall(cx + a, cz + right, cx + b, cz + right, s.f, w, r); }
        void pillar(int right, int on, int kind) { for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) for (int up = 0; up < 5; up++) put(right + b, up, on + a, Halls.pillar(kind, a, b, up)); }
        void round(int right, int on, boolean dark) { for (int up = 0; up < 5; up++) put(right, up, on, HallBlocks.ROUND.defaultBlockState().setValue(HallBlocks.DARK, dark).setValue(HallBlocks.FOOT, up == 0)); }
        void tube(int right, int up, int on, Direction d) { put(right, up, on, Halls.tube(d, true)); }
        void across(Block b, int on, int a, int c, int every) { for (int q = a; q <= c; q++) if (g.air(cx + on, y + 4, cz + q)) put(q, 4, on, Halls.over(b, false, Math.floorMod(q, every) == 0)); }
        void along(Block b, int right, int a, int c, int every) { for (int q = a; q <= c; q++) if (g.air(cx + q, y + 4, cz + right)) put(right, 4, q, Halls.over(b, true, q % every == 0)); }
        void floor(int v, int to) { for (int q = -1; q <= to; q++) for (int k = -8; k <= 9; k++) if (g.get(cx + q, y - 1, cz + k).is(HallBlocks.FLOOR)) put(k, -1, q, Halls.flat(HallBlocks.FLOOR, cx + q, cz + k, r.nextInt(3) == 0 ? 0 : v)); }
        void water(int right, int on) { g.pour(cx + on, cz + right, s.f); }
        void thing(int right, int on, Block b, Direction d) { put(right, 0, on, Halls.facing(b, d)); }
        void shot(double right, double on, float down, int fov) { g.shots.add(new Region.Shot(name, cx + on + .5, y, cz + right + .5, -90, down, fov)); }
        /** Puts out what lights there are round about. */
        void dark() { for (int x = s.x - 6; x < s.x + 54; x++) for (int z = s.z - 6; z < s.z + 26; z++) for (int up = 0; up < 5; up++) { BlockState b = g.get(x, y + up, z); if (b.hasProperty(HallBlocks.LIT) && b.getValue(HallBlocks.LIT)) g.set(x, y + up, z, b.setValue(HallBlocks.LIT, false)); } }

        private String name;

        void draw(String n) {
            name = n;
            if (n.equals("07")) { vaults(); g.take(s.x, s.z, s.x + 47, s.z + 19, s.f, false); g.mark("picture 07", cx, y, cz); return; }
            g.clear(s.x + 1, y, s.z + 2, s.x + 47, y + 4, s.z + 19);
            for (int x = s.x; x < s.x + 48; x++) for (int up = 0; up < 5; up++) for (int z : new int[]{s.z, s.z + 1}) if (!g.get(x, y + up, z).is(HallBlocks.PILLAR) && Halls.isWall(g.get(x, y + up, z))) g.clear(x, y + up, z);
            switch (n) {
                case "01" -> wetGarage();
                case "02" -> longHall();
                case "03" -> whiteHall();
                case "04" -> blockWalls();
                case "05" -> endless();
                case "06" -> warehouse();
                case "08" -> site();
                case "10" -> oldRoom();
                default -> tableInTheLight();
            }
            g.take(s.x, s.z, s.x + 47, s.z + 19, s.f, false);
            g.mark("picture " + n, cx, y, cz);
        }

        void low(int right, int on, int high, Block w, boolean across) { for (int up = 0; up < high; up++) put(right, up, on, Halls.wall(w, cx + on, cz + right, up, !across, 1)); }

        void warehouse() {
            for (int on = 6; on <= 38; on += 8) for (int up = 0; up < 6; up++) put(0, up, on, HallBlocks.TAN_COLUMN.defaultBlockState());
            for (int up = 0; up < 6; up++) put(-5, up, 8, HallBlocks.TAN_COLUMN.defaultBlockState());
            for (int q = -9; q <= -6; q++) low(q, 8, 4, HallBlocks.CLEAN_WHITE, true);
            for (int q = -9; q <= 9; q++) if (q != 3 && q != 4) low(q, 42, 4, HallBlocks.CLEAN_WHITE, true);
            for (int q = 4; q <= 9; q++) if (q != 6 && q != 8) low(q, 34, 4, HallBlocks.CLEAN_WHITE, true); else for (int up = 2; up < 4; up++) put(q, up, 34, Halls.wall(HallBlocks.CLEAN_WHITE, cx + 34, cz + q, up, false, 0));
            for (int on = 35; on <= 38; on++) low(4, on, 4, HallBlocks.CLEAN_WHITE, false);
            for (int x = s.x; x < s.x + 48; x++) for (int z = s.z - 10; z < s.z + 30; z++) if (g.in(x, z) && g.get(x, y + 5, z).is(HallBlocks.PANEL)) g.set(x, y + 5, z, g.get(x, y + 5, z).setValue(HallBlocks.LIT, true));
            shot(3, 0, -4, 74);
        }

        void vaults() {
            for (int x = s.x + 1; x < s.x + 47; x++) for (int z = s.z; z <= s.z + 20; z++) for (int up = 0; up < 5; up++) if (Halls.isWall(g.get(x, y + up, z))) g.set(x, y + up, z, Motif.vault(x, z, up));
            for (int x = s.x + 1; x < s.x + 47; x++) for (int z = s.z; z < s.z + 20; z++) if (g.get(x, y + 4, z).is(HallBlocks.BULKHEAD)) g.set(x, y + 4, z, HallBlocks.BULKHEAD.defaultBlockState().setValue(HallBlocks.LIT, true));
            thing(6, 30, HallBlocks.SACK_STACK, BACK); thing(7, 30, HallBlocks.LOUVRE, BACK); thing(5, 31, HallBlocks.SACK_STACK, LEFT);
            g.shots.add(new Region.Shot(name, cx + 4.1, y, cz + 3.7, -90, -3, 62));                          // (the near column just to the left, its flare across the top)
        }

        void column(int right, int on, int v) { for (int up = 0; up < 5; up++) put(right, up, on, Halls.wall(HallBlocks.SITE_WALL, on + 2, right, Math.min(up, 3), true, v)); }
        void strip(int right, int a, int b) { for (int q = a; q <= b; q++) if (g.air(cx + q, y + 4, cz + right)) put(right, 4, q, Level1Blocks.STRING_LIGHT.defaultBlockState().setValue(Level1Blocks.Tube.AXIS, Direction.Axis.X).setValue(Level1Blocks.Tube.LIT, true)); }

        void site() {
            BlockState pad = Level1Blocks.INSULATION.defaultBlockState(), duct = Level1Blocks.INSULATED_DUCT.defaultBlockState();
            column(4, 5, 1); column(-4, 14, 0); column(-3, 18, 0); column(-2, 22, 1); column(1, 26, 0);
            for (int up = 0; up < 4; up++) put(0, up, 9, pad);
            for (int q = -3; q <= 3; q++) put(q, 4, 9, duct.setValue(Level1Blocks.Overhead.AXIS, Direction.Axis.Z));
            for (int on = 8; on <= 18; on++) put(-6, 4, on, duct.setValue(Level1Blocks.Overhead.AXIS, Direction.Axis.X));
            for (int q = 1; q <= 4; q++) for (int up = 0; up < 5; up++) put(q, up, 12, Halls.wall(HallBlocks.SITE_WALL, cx + 12, q - 1, up, false, 2));
            for (int on = 2; on <= 12; on++) for (int up = 0; up < 5; up++) put(7, up, on, Halls.wall(HallBlocks.SITE_WALL, cx + on, cz + 7, up, true, 3));
            for (int q = -8; q <= 6; q++) for (int up = 0; up < 5; up++) put(q, up, 32, Halls.wall(HallBlocks.SITE_WALL, cx + 32, cz + q, up, false, 3));
            put(1, 0, 11, Level1Blocks.DOOR.defaultBlockState().setValue(DecorBlock.FACING, BACK)); put(-7, 0, 31, Level1Blocks.DOOR.defaultBlockState().setValue(DecorBlock.FACING, BACK)); put(-6, 0, 31, Level1Blocks.DOOR.defaultBlockState().setValue(DecorBlock.FACING, BACK));
            thing(3, 11, HallBlocks.LOUVRE, BACK);
            strip(-7, 1, 30); strip(5, 0, 11); strip(1, 13, 30);
            across(HallBlocks.RED_PIPE, 7, 1, 6, 4); across(HallBlocks.RED_PIPE, 15, -8, 6, 6); across(HallBlocks.RED_PIPE, 21, -8, 6, 6);
            put(6, 0, 1, Level1Blocks.WORK_LIGHT.defaultBlockState().setValue(DecorBlock.FACING, ON)); put(-7, 0, 3, Level1Blocks.WORK_LIGHT.defaultBlockState().setValue(DecorBlock.FACING, ON)); put(3, 0, 8, Level1Blocks.WORK_LIGHT.defaultBlockState().setValue(DecorBlock.FACING, ON));
            for (int t = 0; t < 34; t++) { int q = r.nextInt(14) - 7, on = 1 + (int) (28 * r.nextDouble() * r.nextDouble()); if (g.air(cx + on, y, cz + q)) put(q, 0, on, Level1Blocks.DEBRIS.defaultBlockState()); }
            shot(0, 0, 0, 72);
        }

        void oldRoom() {
            BlockState post = Level1Blocks.FABLED_POST.defaultBlockState(), glass = Level1Blocks.FABLED_WINDOW.defaultBlockState(), dado = Level1Blocks.BEADBOARD.defaultBlockState();
            for (int q = -8; q <= 8; q++) {
                boolean door = q == -5 || q == 2;
                for (int up = 0; up < 5; up++) put(q, up, 12, q == -8 || q == -2 ? post : up == 0 ? dado : up == 4 ? dado : glass);
                if (door) { put(q, 1, 12, null); put(q, 0, 12, Level1Blocks.FABLED_DOOR.defaultBlockState().setValue(DecorBlock.FACING, BACK)); g.mark("fabled_door", cx + 12, y, cz + q); }
            }
            for (int on = -1; on <= 12; on++) for (int up = 0; up < 5; up++) put(9, up, on, Halls.wall(HallBlocks.RED_PLANKS, cx + on, cz + 9, up, true, 0));
            for (int on = 7; on <= 12; on++) for (int up = 0; up < 5; up++) put(-8, up, on, Level1Blocks.OCHRE_WALL.defaultBlockState());
            for (int up = 0; up < 5; up++) { put(-7, up, 11, Level1Blocks.OCHRE_WALL.defaultBlockState()); put(-7, up, 12, Level1Blocks.OCHRE_WALL.defaultBlockState()); }
            for (int q = -7; q <= 8; q += 2) put(q, 4, 13, Halls.batten(false, true));                       // (what the glass glows with)
            put(-7, 0, 9, Level1Blocks.CARDBOARD.defaultBlockState().setValue(DecorBlock.FACING, RIGHT)); put(-7, 0, 10, Level1Blocks.CARDBOARD.defaultBlockState().setValue(DecorBlock.FACING, BACK));
            for (int[] p : new int[][]{{-6, 3}, {-3, 6}, {2, 4}, {2, 8}}) for (int k = 0; k < 2; k++) put(p[0] + k, 4, p[1], Halls.batten(false, true));
            for (int on = 1; on <= 11; on += 3) for (int q = -7; q <= 8; q++) if (g.air(cx + on, y + 4, cz + q)) put(q, 4, on, Level1Blocks.JOIST.defaultBlockState().setValue(Level1Blocks.Overhead.AXIS, Direction.Axis.Z));
            shot(0, 0, 4, 78);
        }

        void wetGarage() {
            dark();
            floor(1, 27);
            pillar(3, 7, HallBlocks.FLAKED);
            pillar(-6, 13, HallBlocks.FLAKED);
            pillar(0, 20, HallBlocks.FLAKED);
            pillar(7, 20, HallBlocks.PLAIN);
            put(3, 2, 6, Halls.letter(s.f, BACK, false));
            tube(2, 2, 8, LEFT); tube(5, 2, 8, RIGHT);
            put(-5, 2, 12, Halls.number(9, BACK)); put(-4, 2, 13, Halls.number(9, RIGHT)); tube(-4, 2, 14, RIGHT); tube(-6, 2, 12, BACK);
            put(-6, 4, 12, Level1Blocks.EXIT_LEFT.defaultBlockState().setValue(DecorBlock.FACING, BACK));
            put(0, 2, 19, Halls.number(8, BACK)); tube(1, 2, 19, BACK); tube(-1, 2, 21, LEFT); tube(6, 2, 21, LEFT);
            for (int q = -8; q <= 9; q++) if (g.air(cx + 17, y, cz + q)) put(q, 0, 17, HallBlocks.KERB.defaultBlockState().setValue(HallBlocks.AXIS, Direction.Axis.Z));
            thing(-3, 18, HallBlocks.SACK_STACK, RIGHT); thing(-4, 18, HallBlocks.SACK_STACK, LEFT); thing(-2, 18, HallBlocks.RUBBLE, ON); thing(-1, 18, HallBlocks.SACK, ON);
            for (int q = -8; q <= -3; q++) for (int up = 0; up < 2; up++) put(q, up, 24, Halls.wall(HallBlocks.WHITE, cx + 24, cz + q, up, false, 2));
            wallAcross(27, -8, 9, HallBlocks.WHITE);
            for (int q = -8; q <= -3; q += 5) put(q, 4, 26, Halls.batten(false, true));
            for (int q = 3; q <= 8; q += 2) put(q, 0, 26, Level1Blocks.DOOR.defaultBlockState().setValue(DecorBlock.FACING, BACK));
            tube(2, 2, 26, BACK);
            tube(4, 2, 6, BACK);
            for (int on = 2; on <= 5; on++) water(4, on);
            for (int on = 7; on <= 11; on++) water(-5, on);
            across(HallBlocks.RED_PIPE, 11, -8, 9, 8); across(HallBlocks.TRAY, 16, -8, 9, 8);
            for (int on = 1; on <= 11; on++) for (int q = -8; q <= 9; q++) { double w = 3.2 * Math.sin(q * .55 + 1) + 1.7 * Math.sin(q * 1.3); if (on > 2.5 - w * .4 + (q < -4 ? 2 : 0) && on < 9 + w * .7 - (q > 5 ? 3 : 0)) water(q, on); }
            water(1, 14); water(2, 14); water(1, 15);
            shot(-1, 0, 8, 70);
        }

        void longHall() {
            floor(0, 43);
            wallAlong(5, -1, 43, HallBlocks.CONCRETE);
            for (int q = 6; q <= 6; q += 6) for (int up = 0; up < 5; up++) put(4, up, q, Halls.wall(HallBlocks.CONCRETE, cx + q, cz + 4, up, true, 0));
            for (int q = 9; q <= 42; q += 5) tube(4, 2, q, LEFT);
            for (int q = 13; q <= 41; q += 7) tube(-7, 2, q, RIGHT);
            wallAlong(-8, 6, 43, HallBlocks.RIBBED);
            pillar(-6, 5, HallBlocks.PLAIN);
            round(-4, 10, false); round(-4, 15, false); round(-4, 20, false);
            for (int q = 25; q <= 41; q += 5) round(-4, q, false);
            put(-4, 2, 14, Halls.letter(s.f, BACK, false)); put(-4, 2, 24, Halls.letter(s.f, BACK, true));
            along(HallBlocks.PIPE_BUNDLE, -2, -1, 43, 8); along(HallBlocks.TRAY, 0, -1, 43, 8); along(HallBlocks.TRAY, 1, -1, 43, 8); along(HallBlocks.FAT_PIPE, -6, -1, 43, 8); along(HallBlocks.RED_PIPE, 3, -1, 43, 8);
            thing(-6, 9, HallBlocks.SACK, ON); thing(2, 5, HallBlocks.REBAR, RIGHT); thing(3, 5, HallBlocks.RUBBLE, ON); thing(2, 6, HallBlocks.REBAR, ON); thing(-6, 18, HallBlocks.SACK_STACK, ON); thing(-6, 19, HallBlocks.SACK_STACK, RIGHT);
            for (int q : new int[]{13, 27}) put(-5, 4, q, HallBlocks.BULKHEAD.defaultBlockState().setValue(HallBlocks.LIT, true));
            wallAcross(44, -8, 5, HallBlocks.CONCRETE);
            shot(0, 0, 2, 75);
        }

        void whiteHall() {
            floor(3, 41);
            wallAcross(42, -8, 9, HallBlocks.WHITE);
            wallAlong(-8, 14, 41, HallBlocks.WHITE);
            pillar(4, 4, HallBlocks.WHITE_PAINT);
            for (int on = 11; on <= 35; on += 8) for (int q : new int[]{-6, 0, 6}) pillar(q, on, HallBlocks.WHITE_PAINT);
            wallAcross(20, -7, -4, HallBlocks.WHITE);
            put(-5, 2, 19, Halls.facing(HallBlocks.HOSE_REEL, BACK));
            across(HallBlocks.RED_PIPE, 10, -8, 9, 6); across(HallBlocks.RED_PIPE, 18, -7, 9, 6);
            for (int up = 0; up < 4; up++) put(-7, up, 10, Halls.facing(HallBlocks.PIPE_DROP, RIGHT));
            for (int q = -7; q <= -5; q++) put(q, 0, 15, Halls.over(HallBlocks.RED_PIPE, false, false));
            for (int on = 15; on <= 40; on += 8) for (int q : new int[]{-3, 3}) put(q, 4, on, Halls.batten(true, true));
            for (int on = 22; on <= 40; on += 4) tube(-7, 2, on, RIGHT);
            for (int q = -6; q <= 8; q += 4) tube(q, 2, 41, BACK);
            for (int on = 19; on <= 35; on += 8) for (int q : new int[]{0, 6}) { tube(q, 2, on + 2, ON); tube(q + 1, 2, on - 1, BACK); }
            put(-1, 4, 23, HallBlocks.BULKHEAD.defaultBlockState().setValue(HallBlocks.LIT, true));
            shot(-1, 0, 0, 65);
        }

        void blockWalls() {
            dark();
            floor(0, 24);
            wallAcross(7, -8, -3, HallBlocks.CONCRETE);
            wallAlong(-2, 9, 23, HallBlocks.CONCRETE);
            wallAlong(2, 7, 17, HallBlocks.CINDER);
            wallAlong(1, 18, 21, HallBlocks.CINDER);
            for (int q = 9; q <= 21; q += 4) tube(-1, 2, q, RIGHT);
            for (int q = 13; q <= 17; q += 4) tube(3, 2, q, RIGHT);
            tube(8, 2, 23, BACK); tube(4, 2, 23, BACK);
            round(7, 14, false);
            wallAcross(24, -8, 9, HallBlocks.WHITE);
            put(5, 3, 23, Level1Blocks.EXIT_RIGHT.defaultBlockState().setValue(DecorBlock.FACING, BACK));
            along(HallBlocks.PIPE_BUNDLE, 0, -1, 22, 8); along(HallBlocks.PIPE_BUNDLE, -1, -1, 19, 8); across(HallBlocks.PIPE_BUNDLE, 23, -8, 4, 8);
            along(HallBlocks.TRAY, -4, -1, 6, 8); along(HallBlocks.TRAY, -6, -1, 6, 8); along(HallBlocks.FAT_PIPE, -5, -1, 6, 8);
            pillar(8, 4, HallBlocks.OF_BLOCKS);
            thing(3, 8, HallBlocks.RUBBLE, ON);
            shot(1, 0, 0, 70);
        }

        void endless() {
            floor(1, 45);
            wallAlong(6, -1, 45, HallBlocks.RIBBED);
            for (int q = 2; q <= 45; q += 4) tube(5, 2, q, LEFT);
            for (int q = 6; q <= 40; q += 8) {
                pillar(-6, q, HallBlocks.FLAKED);
                put(-5, 2, q - 1, Halls.letter(s.f, BACK, false));
                if (q > 6) put(-5, 1, q - 1, Halls.number(q / 8 + 11, BACK));
                tube(-4, 2, q + 1, RIGHT);
            }
            for (int q = 1; q <= 45; q += 3) across(HallBlocks.CREAM_PIPE, q, -8, 5, 5);
            for (int q = -4; q <= -3; q++) along(HallBlocks.FAT_PIPE, q, 0, 45, 8);
            for (int k = 0; k < 5; k++) for (int up = 0; up < 4; up++) if (up < 3 - k * 0 && k < 3) put(-8 + k, up, 13, up + k < 4 ? Halls.wall(HallBlocks.CONCRETE, cx + 13, cz - 8 + k, up, false, 0) : null);
            for (int on = -1; on <= 45; on++) for (int q = -8; q <= 5; q++) {
                double n = Math.sin(on * .37 + q * .21) + Math.sin(on * .19 - q * .83 + 2) + .7 * Math.sin(on * .71 + q * 1.3 + 4);
                boolean track = q == Math.round(1 + 1.4 * Math.sin(on * .11)) && on % 19 < 15 || q == Math.round(3 + 1.2 * Math.sin(on * .13 + 1)) && (on + 7) % 23 < 16;      // where wheels went through it
                if (track || n > (q < -2 ? .5 : 1.25)) water(q, on);
            }
            shot(0, -1, -6, 75);
        }

        void tableInTheLight() {
            floor(0, 27);
            wallAcross(27, -8, 9, HallBlocks.WHITE);
            wallAlong(-8, 0, 26, HallBlocks.CONCRETE);
            wallAlong(9, 6, 26, HallBlocks.CONCRETE);
            dark();
            for (int q = -7; q <= 8; q++) { put(q, 4, 25, Halls.wall(HallBlocks.CONCRETE, cx + 25, cz + q, 3, false, 0)); if (q % 2 == 0) put(q, 4, 26, Halls.batten(false, true)); }
            for (int q = -7; q <= 8; q++) for (int up = 2; up <= 3; up++) put(q, up, 26, Halls.over(HallBlocks.FAT_PIPE, false, Math.floorMod(q, 5) == 0));
            pillar(-7, 16, HallBlocks.PLAIN); pillar(6, 16, HallBlocks.PLAIN);
            thing(4, 17, HallBlocks.LOUVRE, BACK); thing(5, 17, HallBlocks.LOUVRE, BACK); thing(8, 18, HallBlocks.LOUVRE, BACK);
            thing(0, 21, HallBlocks.TABLE, LEFT); thing(1, 21, HallBlocks.TABLE, LEFT);
            thing(0, 22, HallBlocks.CHAIR, ON); thing(1, 22, HallBlocks.CHAIR, ON); thing(-1, 21, HallBlocks.CHAIR, LEFT); thing(2, 20, HallBlocks.CHAIR, ON);
            across(HallBlocks.FAT_PIPE, 10, -7, 6, 5); along(HallBlocks.FAT_PIPE, 6, 11, 24, 8);
            g.set(cx + 21, y + 4, cz, Halls.batten(false, true));
            shot(0, 7, 0, 65);
        }
    }
}
