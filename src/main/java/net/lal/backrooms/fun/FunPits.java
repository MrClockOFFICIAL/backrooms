package net.lal.backrooms.fun;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.lal.backrooms.fun.FunPlan.Kind;
import net.lal.backrooms.fun.FunPlan.Room;

/**
 * What is where in a Play Room, from its plan: four parts, one of them always pits. SHALLOW you can stand up in; DEEP (10 to 15) comes up in another; DEEPEST (28 to 30) comes up a long way off, and one
 * in three of them in another level altogether; NET looks shallow, and falls 20 blocks into the dark.
 */
public final class FunPits {
    private FunPits() {}

    public enum Pit { SHALLOW, DEEP, NET, DEEPEST }

    public enum Part { PITS, FRAME, BOUNCE, TOYS, FOAM }

    /** The cells a pit covers (inclusive) and how many blocks of it there are under the floor. */
    public record Hole(Pit kind, int x0, int z0, int x1, int z1, int depth) {
        public boolean has(int x, int z) { return x >= x0 && x <= x1 && z >= z0 && z <= z1; }
        /** Whether it lets out into another level at the bottom. */
        public boolean out(FunPlan p) { return kind == Pit.DEEPEST && FunPlan.dice(OUT_IN, p.seed, p.i, p.j, x0, z0, 0x007) == 0; }
    }

    /** One of the four parts of a Play Room (cells, inclusive), and what's in it. */
    public record Zone(Part part, int x0, int z0, int x1, int z1, long roll) {}

    public static volatile int OUT_IN = 3;

    public static List<Zone> zones(FunPlan p, Room m) {
        List<Zone> out = new ArrayList<>();
        Random r = new Random(m.roll);
        List<Part> parts = new ArrayList<>(List.of(Part.PITS, Part.FRAME, r.nextBoolean() ? Part.PITS : Part.BOUNCE, new Part[]{Part.BOUNCE, Part.TOYS, Part.FOAM}[r.nextInt(3)]));
        java.util.Collections.shuffle(parts, r);
        int mx = (m.x0 + m.x1) / 2, mz = (m.z0 + m.z1) / 2;
        for (int q = 0; q < 4; q++) out.add(new Zone(parts.get(q), q % 2 == 0 ? m.x0 + 3 : mx + 2, q / 2 == 0 ? m.z0 + 3 : mz + 2, q % 2 == 0 ? mx - 2 : m.x1 - 3, q / 2 == 0 ? mz - 2 : m.z1 - 3, r.nextLong()));
        return out;
    }

    /** The corners of a section's pits: {x0, z0, x1, z1}. */
    public static List<int[]> pits(FunPlan p) { return holes(p).stream().map(h -> new int[]{h.x0, h.z0, h.x1, h.z1}).toList(); }

    public static List<Hole> holes(FunPlan p) {
        List<Hole> out = new ArrayList<>();
        for (Room m : p.rooms) if (m.kind == Kind.PLAY) for (Zone z : zones(p, m)) if (z.part == Part.PITS) {
            Random r = new Random(z.roll);
            int w = z.x1 - z.x0 + 1, d = z.z1 - z.z0 + 1, cut = w / 2;                           // two pits side by side, and a way to walk between them
            for (int q = 0; q < 2; q++) {
                int x0 = q == 0 ? z.x0 : z.x0 + cut + 1, x1 = q == 0 ? z.x0 + cut - 2 : z.x1, z0 = z.z0 + r.nextInt(3), z1 = Math.min(z.z1, z0 + 5 + r.nextInt(Math.max(1, d - 6)));
                int n = r.nextInt(100);
                Pit k = q == 0 ? n < 60 ? Pit.DEEP : Pit.DEEPEST : n < 55 ? Pit.SHALLOW : n < 75 ? Pit.DEEP : n < 90 ? Pit.NET : Pit.DEEPEST;
                if (x1 - x0 >= 3 && z1 - z0 >= 3) out.add(new Hole(k, x0, z0, x1, z1, switch (k) { case SHALLOW -> 2; case DEEP -> 10 + r.nextInt(6); case NET -> 20; case DEEPEST -> 28 + r.nextInt(3); }));
            }
        }
        return out;
    }

    /** Whether a cell has a pit under it, or a rim round one. */
    static boolean over(FunPlan p, int x, int z) {
        for (Hole h : holes(p)) if (x >= h.x0 - 1 && x <= h.x1 + 1 && z >= h.z0 - 1 && z <= h.z1 + 1) return true;
        return false;
    }

    /** The pit at a cell of an area, or null. */
    public static Hole at(FunPlan p, int x, int z) {
        for (Hole h : holes(p)) if (h.has(x, z)) return h;
        return null;
    }

    /** Where a pit comes up: another of an area's, or of one near it, as deep or deeper, and never the same one. {area i, area j, index}, or null. */
    public static int[] other(FunPlan p, Hole from) {
        int least = from.kind == Pit.DEEPEST ? 2 : 0;
        List<int[]> can = new ArrayList<>();
        for (int q = least; q <= 9 && can.size() < 3; q++) for (int a = -q; a <= q; a++) for (int b = -q; b <= q; b++) {
            if (Math.max(Math.abs(a), Math.abs(b)) != q || FunPlan.dice(FunPlan.PLAY_IN, p.seed, p.i + a, p.j + b, 1) != 0) continue;
            List<Hole> hs = holes(FunPlan.of(p.seed, p.i + a, p.j + b));
            for (int k = 0; k < hs.size(); k++) if (hs.get(k).depth >= 10 && hs.get(k).kind != Pit.NET && !(q == 0 && hs.get(k).equals(from))) can.add(new int[]{p.i + a, p.j + b, k});
        }
        return can.isEmpty() ? null : can.get(Math.floorMod(FunPlan.mix(p.seed, p.i, p.j, from.x0, from.z0), can.size()));
    }
}
