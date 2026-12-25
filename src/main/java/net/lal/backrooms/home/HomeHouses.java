package net.lal.backrooms.home;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.lal.backrooms.home.HomePlan.Kind;

/**
 * The floor plans of the houses Liminal Home is made of [ANSWER 23 Dec: "a real floor plan that matches architecture, not just random rooms"; houses joined to houses]. A house is 20 x 20 blocks, a quarter of a
 * section, walls on its lines 0 and 20 (the last ones its neighbours'). They are drawn facing south: the front door in the middle of the south side, the entry hall behind it with the stairs up its west side, the
 * living rooms by it and the kitchen at the back. Every storey has its stairs in the same place, so they stand over one another, and a house is turned or mirrored as a whole.
 *
 * <p>The rooms in a house's four corners go at least seven blocks each way: that is where the ways through to other houses are.
 */
final class HomeHouses {
    private HomeHouses() {}

    /** A house's size, and where its front door is along its front. */
    static final int H = 20, FRONT = 10;
    static final int MAIN = 0, BEDS = 1, ATTIC = 2, BASEMENT = 3, GALLERY = 4;

    record Room(Kind kind, int x0, int z0, int x1, int z1) {}

    /** A doorway: its cell, whether you walk north or south through it, and what it is (as {@link HomePlan.Door}). */
    record Way(int x, int z, boolean ns, int type) {}

    /** One storey: its rooms, its doorways, the walls that aren't there ({x0, z0, x1, z1}, cells), and the part of the storey over it that is open to it (or null). */
    record Storey(String name, List<Room> rooms, List<Way> ways, List<int[]> open, int[] tall) {}

    static final List<List<Storey>> PLANS = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());

    /** Rooms "KIND x0 z0 x1 z1", ways "x z n|w type" (n: you walk north or south through it), openings "x0 z0 x1 z1"; each list with commas. */
    private static void plan(int of, String name, String rooms, String ways, String open, int... tall) {
        List<Room> r = new ArrayList<>();
        for (String s : rooms.split(",")) { String[] q = s.trim().split(" +"); r.add(new Room(Kind.valueOf(q[0].toUpperCase(Locale.ROOT)), Integer.parseInt(q[1]), Integer.parseInt(q[2]), Integer.parseInt(q[3]), Integer.parseInt(q[4]))); }
        List<Way> w = new ArrayList<>();
        if (!ways.isBlank()) for (String s : ways.split(",")) { String[] q = s.trim().split(" +"); w.add(new Way(Integer.parseInt(q[0]), Integer.parseInt(q[1]), q[2].equals("n"), Integer.parseInt(q[3]))); }
        List<int[]> o = new ArrayList<>();
        if (!open.isBlank()) for (String s : open.split(",")) { String[] q = s.trim().split(" +"); o.add(new int[]{Integer.parseInt(q[0]), Integer.parseInt(q[1]), Integer.parseInt(q[2]), Integer.parseInt(q[3])}); }
        PLANS.get(of).add(new Storey(name, List.copyOf(r), List.copyOf(w), List.copyOf(o), tall.length == 0 ? null : tall));
    }

    static {
        // ---- the main floor
        plan(MAIN, "centre hall",
                "hall 7 8 13 20, living 0 8 7 20, dining 13 8 20 20, normal 0 0 8 8, kitchen 8 0 20 8",
                "7 18 w 2, 13 17 w 2, 11 8 n 1, 4 8 n 0, 16 8 n 1, 13 10 w 0", "8 2 8 6");
        plan(MAIN, "attached garage",
                "hall 7 8 13 20, living 0 8 7 20, dining 0 0 7 8, kitchen 7 0 20 8, laundry 13 8 20 12, garage 13 12 20 20",
                "7 18 w 2, 11 8 n 1, 13 10 w 0, 16 12 n 0, 17 8 n 0", "2 8 5 8, 7 2 7 6");
        plan(MAIN, "great room",
                "hall 7 8 13 20, great 0 0 7 20, dining 7 0 13 8, kitchen 13 0 20 12, bed 13 12 20 20",
                "7 18 w 2, 11 8 n 2, 7 4 w 2, 13 17 w 0", "13 2 13 6", 0, 0, 7, 20);
        plan(MAIN, "open plan",
                "hall 7 8 13 20, living 0 8 7 20, sunroom 0 0 9 8, dining 9 0 20 8, kitchen 13 8 20 20",
                "7 18 w 2, 11 8 n 1, 13 17 w 1, 3 8 n 0, 9 4 w 0", "15 8 18 8");
        plan(MAIN, "study",
                "hall 7 8 13 20, living 0 8 7 20, bath 13 8 20 11, nook 13 11 20 20, dining 0 0 9 8, kitchen 9 0 20 8",
                "7 18 w 2, 11 8 n 1, 13 10 w 0, 13 16 w 0, 3 8 n 1", "9 2 9 6");
        plan(MAIN, "parlour",
                "hall 7 8 13 20, normal 0 8 7 20, living 13 8 20 20, dining 13 0 20 8, kitchen 0 0 13 8",
                "7 18 w 2, 13 17 w 2, 10 8 n 1, 4 8 n 0, 13 4 w 1, 16 8 n 1", "");
        // ---- upstairs
        plan(BEDS, "three bedrooms",
                "hall 7 8 13 20, bed 0 11 7 20, closet 0 8 7 11, bed 0 0 10 8, bed 10 0 20 8, bath 13 8 20 12, bed 13 12 20 20",
                "7 18 w 0, 3 11 n 0, 8 8 n 0, 12 8 n 0, 13 10 w 0, 13 15 w 0", "");
        plan(BEDS, "two bedrooms and a den",
                "hall 7 8 13 20, bed 0 8 7 20, bath 0 0 8 8, bed 8 0 20 8, living 13 8 20 20",
                "7 18 w 0, 4 8 n 0, 11 8 n 0, 13 16 w 1", "");
        plan(BEDS, "four bedrooms",
                "hall 7 8 13 20, bed 0 10 7 20, bed 0 0 7 10, bath 7 0 13 8, bed 13 0 20 9, closet 13 9 20 12, bed 13 12 20 20",
                "7 18 w 0, 11 8 n 0, 7 4 w 0, 13 4 w 0, 13 10 w 0, 13 17 w 0", "");
        plan(BEDS, "master suite",
                "hall 7 8 13 20, bed 0 0 7 20, bath 7 0 13 8, closet 13 0 20 7, laundry 13 7 20 11, bed 13 11 20 20",
                "7 18 w 0, 7 3 w 0, 11 8 n 0, 13 4 w 0, 13 10 w 0, 13 16 w 0", "");
        plan(GALLERY, "over a great room",
                "hall 7 8 13 20, great 0 0 7 20, bath 7 0 13 8, bed 13 0 20 9, closet 13 9 20 12, bed 13 12 20 20",
                "7 18 w 2, 11 8 n 0, 7 4 w 0, 13 4 w 0, 13 10 w 0, 13 17 w 0", "");
        // ---- under the roof
        plan(ATTIC, "two eaves",
                "hall 7 8 13 20, attic 0 0 7 20, attic 13 0 20 20, attic 7 0 13 8", "7 18 w 0, 13 14 w 0, 10 8 n 1, 7 4 w 1", "");
        plan(ATTIC, "attic bedroom",
                "hall 7 8 13 20, bed 0 8 7 20, attic 0 0 20 8, closet 13 8 20 11, attic 13 11 20 20", "7 18 w 0, 11 8 n 0, 13 10 w 0, 13 15 w 0", "");
        plan(ATTIC, "one long room",
                "hall 7 8 13 20, attic 0 0 20 8, attic 0 8 7 20, renovation 13 8 20 20", "7 18 w 1, 11 8 n 1, 13 14 w 0, 4 8 n 0", "");
        // ---- the basement
        plan(BASEMENT, "rec room",
                "basement 0 8 13 20, basement 8 0 20 8, laundry 0 0 8 8, bath 13 8 20 11, bed 13 11 20 20",
                "4 8 n 0, 11 8 n 1, 13 10 w 0, 13 16 w 0", "");
        plan(BASEMENT, "home theatre",
                "hall 7 8 13 20, theatre 0 0 7 20, laundry 7 0 13 8, basement 13 0 20 20", "7 18 w 0, 10 8 n 0, 13 15 w 1", "");
        plan(BASEMENT, "unfinished",
                "basement 7 8 20 20, renovation 0 8 7 20, basement 0 0 10 8, laundry 10 0 20 8", "7 18 w 1, 8 8 n 1, 16 8 n 0", "");
        plan(BASEMENT, "low rooms",
                "hall 7 8 13 20, basement 0 0 7 10, odd 0 10 7 20, closet 7 0 10 8, basement 10 0 20 8, garage 13 8 20 20",
                "7 18 w 0, 3 10 n 0, 8 8 n 0, 12 8 n 1, 13 14 w 0", "");
        plan(BASEMENT, "one big room",
                "basement 0 0 20 20", "", "");
    }

    // ------------------------------------------------------------------ turned

    /** A place in a turned house: 1 mirrored east to west, 2 north to south, 4 with its sides changed over. */
    static int[] turn(int t, int x, int z) {
        if ((t & 1) != 0) x = H - x;
        if ((t & 2) != 0) z = H - z;
        return (t & 4) != 0 ? new int[]{z, x} : new int[]{x, z};
    }

    /** Which way a way points once turned. */
    static int turn(int t, int f) {
        int[] a = turn(t, 10, 10), b = turn(t, 10 + HomePlan.DX[f], 10 + HomePlan.DZ[f]);
        for (int g = 0; g < 4; g++) if (b[0] - a[0] == HomePlan.DX[g] && b[1] - a[1] == HomePlan.DZ[g]) return g;
        return f;
    }

    static int[] rect(int t, int x0, int z0, int x1, int z1) {
        int[] a = turn(t, x0, z0), b = turn(t, x1, z1);
        return new int[]{Math.min(a[0], b[0]), Math.min(a[1], b[1]), Math.max(a[0], b[0]), Math.max(a[1], b[1])};
    }

    /** A cell of the stairs, unturned: a across (0 the wall, 1 and 2 the steps, 3 the half wall), b along (0, 1 before them, 2 to 6 the steps, 7, 8 past them). They go up northward. */
    static int[] stairs(int t, int a, int b) { return turn(t, 7 + a, 17 - b); }

    /** The turns that put the front on a wall that is the section's own, for each quarter. */
    static int[] turns(int q) {
        List<Integer> out = new ArrayList<>();
        for (int t = 0; t < 8; t++) {
            int f = turn(t, 2);                                                                      // the way the front looks
            if (q % 2 == 1 && f == 1 || q / 2 == 1 && f == 2) continue;
            out.add(t);
        }
        return out.stream().mapToInt(Integer::intValue).toArray();
    }
}
