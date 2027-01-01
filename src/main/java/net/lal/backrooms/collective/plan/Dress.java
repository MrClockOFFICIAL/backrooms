package net.lal.backrooms.collective.plan;

/** The last thing done: what stands about and hangs on the walls. Each place decides for itself, from itself and what's next to it, so it never matters where the drawing starts. */
final class Dress {
    private Dress() {}

    /** What's to be put where, kept until everything has been looked at: so nothing depends on what was put up beside it. */
    private record Item(int x, int y, int z, Mat m, int data) {}

    static void all(Gen g, Vox v) {
        java.util.List<Item> out = new java.util.ArrayList<>();
        for (int x = v.x0 + 1; x < v.x0 + v.X - 1; x++) for (int z = v.z0 + 1; z < v.z0 + v.Z - 1; z++) {
            Sector s = g.sector(Math.floorDiv(x, Gen.SECTOR), Math.floorDiv(z, Gen.SECTOR));
            for (int f : new int[]{Gen.UNDER, Gen.MAIN, Gen.UPPER}) at(g, s, v, out, x, f + 1, z);
        }
        for (Item i : out) v.put(i.x, i.y, i.z, i.m, i.data);
    }

    private static boolean free(Vox v, int x, int y, int z) { return v.isOpen(x, y, z) && v.put[v.at(x, y, z)] == 0; }

    /** Open ground on every side, corners too: so never in front of a door. */
    private static boolean clear(Vox v, int x, int y, int z) {
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (!free(v, x + a, y, z + b)) return false;
        return true;
    }

    private static void at(Gen g, Sector s, Vox v, java.util.List<Item> out, int x, int y, int z) {
        if (!free(v, x, y, z) || !free(v, x, y + 1, z) || v.isOpen(x, y - 1, z)) return;
        Pal p = Pal.ALL[v.pal[v.at(x, y, z)]];
        if (s.first != null && x >= s.first[0] && x <= s.first[0] + 8 && z >= s.first[1] && z <= s.first[1] + 8) return;      // (nobody has been in here)
        if (p == Pal.STAIR || p == Pal.VOID) return;
        double u = Gen.unit(Gen.hash(g.seed, x, z, 7000 + y)), w = Gen.unit(Gen.hash(g.seed, x, z, 8000 + y));
        long h = Gen.hash(g.seed, x, z, 9000 + y);
        int d = -1, walls = 0;
        for (int k = 0; k < 4; k++) if (v.wall(x, y, z, k) && v.wall(x, y + 1, z, k) && v.put[v.at(x + Gen.DX[k], y, z + Gen.DZ[k])] == 0) { walls++; if (d < 0 || (h >> k & 1) == 0) d = k; }
        // nothing may fill a doorway or stand in a corridor two wide
        int o = d < 0 ? 0 : d + 2 & 3;
        boolean room = d >= 0 && walls == 1 && (p != Pal.DARK || d == 0 || d == 3) && free(v, x + Gen.DX[o], y, z + Gen.DZ[o]) && free(v, x + Gen.DX[d + 1 & 3], y, z + Gen.DZ[d + 1 & 3]) && free(v, x + Gen.DX[d + 3 & 3], y, z + Gen.DZ[d + 3 & 3])
                && v.wall(x + Gen.DX[d + 1 & 3], y, z + Gen.DZ[d + 1 & 3], d) && v.wall(x + Gen.DX[d + 3 & 3], y, z + Gen.DZ[d + 3 & 3], d);
        boolean ward = p == Pal.WARD || p == Pal.INSTITUTION;
        if (room) {
            if (w < .012 && y < Gen.UPPER) {                                                      // a door, onto nothing
                out.add(new Item(x, y, z, ward ? Mat.DARK_DOOR : Mat.STEEL_DOOR, d));
                out.add(new Item(x, y + 1, z, ward ? Mat.DARK_DOOR : Mat.STEEL_DOOR_TOP, d));
                return;
            }
            if (w < .017) out.add(new Item(x, y + 1, z, Mat.PANEL, d));
            else if (w < .023 && v.wall(x, y + 2, z, d) && free(v, x, y + 2, z)) out.add(new Item(x, y + 2, z, Mat.VENT, d));
            else if (w < .023 + .003 * g.notes && y < Gen.UPPER) out.add(new Item(x, y + 1, z, Mat.NOTE, d | (int) Long.remainderUnsigned(h >> 8, 12) << 2));
            else if (w > .97 && p == Pal.WARD) { out.add(new Item(x, y, z, Mat.RADIATOR, d)); return; }
            else if (w > .945 && p == Pal.WARD) { out.add(new Item(x, y, z, Mat.BENCH, d)); return; }
            else if (w > .997 && p == Pal.INSTITUTION && free(v, x, y + 2, z)) { for (int k = 0; k < 3; k++) out.add(new Item(x, y + k, z, Mat.PLANT, k)); return; }
        }
        switch (p) {
            case DARK, TUNNEL -> { if (u < .035) out.add(new Item(x, y, z, Mat.DEBRIS, 0)); else if (p == Pal.TUNNEL && u < (s.unsafe ? .12 : .05)) out.add(new Item(x, y, z, Mat.PUDDLE, 0)); }
            case CISTERN, DAMP -> { if (u < .05) out.add(new Item(x, y, z, Mat.PUDDLE, 0)); else if (u < .053) out.add(new Item(x, y, z, Mat.DRAIN, 0)); }
            case INSTITUTION -> { if (u < .006 && clear(v, x, y, z)) out.add(new Item(x, y, z, Mat.BARRIER, (int) (h >> 4 & 3))); }
            case WARD -> {}
            default -> { if (u < .004) out.add(new Item(x, y, z, Mat.DEBRIS, 0)); }
        }
    }
}
