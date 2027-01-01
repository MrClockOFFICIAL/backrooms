package net.lal.backrooms.collective.plan;

/**
 * A block of the level while it's being worked out: everything starts as rock, spaces are opened in it, things are put in them, and
 * at the end every bit of rock that touches an opening gets that opening's lining. So there can be no hole in a wall: a wall is
 * simply where an opening stops. One block more on every side than is wanted, so that what's next door counts too.
 */
public final class Vox {
    public static final int LOW = 0, HIGH = 176, H = HIGH - LOW;

    public final int x0, z0, X, Z;
    final long seed;
    final byte[] pal;
    final short[] put;
    /** Only here may the sector now drawing touch anything. */
    int ax, az, bx, bz;

    public Vox(long seed, int x0, int z0, int x1, int z1) {
        this.seed = seed;
        this.x0 = x0 - 1; this.z0 = z0 - 1;
        X = x1 - x0 + 3; Z = z1 - z0 + 3;
        pal = new byte[X * Z * H]; put = new short[X * Z * H];
        clip(this.x0, this.z0, this.x0 + X - 1, this.z0 + Z - 1);
    }

    void clip(int x0, int z0, int x1, int z1) {
        ax = Math.max(x0, this.x0); az = Math.max(z0, this.z0); bx = Math.min(x1, this.x0 + X - 1); bz = Math.min(z1, this.z0 + Z - 1);
    }

    int at(int x, int y, int z) { return ((x - x0) * Z + z - z0) * H + y - LOW; }

    boolean in(int x, int y, int z) { return x >= ax && x <= bx && z >= az && z <= bz && y >= LOW && y < HIGH; }

    private interface Each { void at(int i); }

    private void box(int x0, int y0, int z0, int x1, int y1, int z1, Each e) {
        int a = Math.max(ax, x0), b = Math.min(bx, x1), c = Math.max(az, z0), d = Math.min(bz, z1), lo = Math.max(LOW, y0), hi = Math.min(HIGH - 1, y1);
        for (int x = a; x <= b; x++) for (int z = c; z <= d; z++) for (int i = at(x, lo, z), n = i + hi - lo; i <= n; i++) e.at(i);
    }

    /** An opening. */
    void open(int x0, int y0, int z0, int x1, int y1, int z1, Pal p) {
        byte q = (byte) p.ordinal();
        box(x0, y0, z0, x1, y1, z1, i -> { pal[i] = q; put[i] = 0; });
    }

    /** The same, but leaves what's open already as it is. */
    void dig(int x0, int y0, int z0, int x1, int y1, int z1, Pal p) {
        byte q = (byte) p.ordinal();
        box(x0, y0, z0, x1, y1, z1, i -> { if (pal[i] == 0) { pal[i] = q; put[i] = 0; } });
    }

    /** Rock again: a pillar, a wall across. It gets the lining of whatever is round it. */
    void rock(int x0, int y0, int z0, int x1, int y1, int z1) { box(x0, y0, z0, x1, y1, z1, i -> { pal[i] = 0; put[i] = 0; }); }

    /** Solid, of one material. */
    void fill(int x0, int y0, int z0, int x1, int y1, int z1, Mat m) {
        short c = m.code();
        box(x0, y0, z0, x1, y1, z1, i -> { pal[i] = 0; put[i] = c; });
    }

    /** Something standing in an opening (nothing happens in rock, or where something is already). */
    void put(int x, int y, int z, Mat m, int data) {
        if (!in(x, y, z)) return;
        int i = at(x, y, z);
        if (pal[i] != 0 && put[i] == 0) put[i] = m.code(data);
    }

    /** The same, in place of whatever is there. */
    void set(int x, int y, int z, Mat m, int data) {
        if (!in(x, y, z)) return;
        int i = at(x, y, z);
        if (pal[i] == 0) pal[i] = (byte) Pal.STAIR.ordinal();
        put[i] = m.code(data);
    }

    /** A part of a thing (its code comes from Things). */
    void place(int x, int y, int z, short code) {
        if (!in(x, y, z)) return;
        int i = at(x, y, z);
        if (pal[i] != 0 && put[i] == 0) put[i] = code;
    }

    boolean isOpen(int x, int y, int z) { return x >= x0 && x < x0 + X && z >= z0 && z < z0 + Z && y >= LOW && y < HIGH && pal[at(x, y, z)] != 0; }

    /** Whether something could be fixed to the wall on side {@code d} of an open place. */
    boolean wall(int x, int y, int z, int d) {
        int a = x + Gen.DX[d], b = z + Gen.DZ[d];
        return isOpen(x, y, z) && a >= x0 && a < x0 + X && b >= z0 && b < z0 + Z && !isOpen(a, y, b);
    }

    /** What ends up at a place: a code, or 0 for air, or -1 for rock nobody can see. */
    public int result(int x, int y, int z) {
        int i = at(x, y, z);
        if (put[i] != 0) return put[i];
        if (pal[i] != 0) return 0;
        if (y + 1 < HIGH && pal[i + 1] != 0) return tone(Pal.ALL[pal[i + 1]].floor, x, y, z);
        if (y > LOW && pal[i - 1] != 0) return tone(Pal.ALL[pal[i - 1]].ceil, x, y, z);
        int best = 0;
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                int a = x + dx, b = z + dz;
                if (a < x0 || a >= x0 + X || b < z0 || b >= z0 + Z) continue;
                for (int dy = -1; dy <= 1; dy++) {
                    if (y + dy < LOW || y + dy >= HIGH) continue;
                    int q = pal[at(a, y + dy, b)];
                    if (q == 0) continue;
                    if (dy == 0 && (dx == 0 || dz == 0)) return wall(Pal.ALL[q], x, y, z, dx, dz);
                    best = q;
                }
            }
        return best == 0 ? -1 : tone(Pal.ALL[best].wall, x, y, z);
    }

    /** Wards and institutions have a dark band along the foot of the wall; the wards, tall windows of light down their south side. */
    private int wall(Pal p, int x, int y, int z, int dx, int dz) {
        if (p == Pal.WARD || p == Pal.INSTITUTION) {
            if (y == Gen.MAIN + 1) return Mat.PLASTER_DARK.code();
            if (p == Pal.WARD && dz == -1 && dx == 0 && y > Gen.MAIN + 1 && y < Gen.MAIN + 6 && (x & 3) != 0 && isOpen(x - 1, y, z - 1) && isOpen(x + 1, y, z - 1) && z + 1 < z0 + Z && !isOpen(x, y, z + 1)) return Mat.WINDOW.code();
        }
        return tone(p.wall, x, y, z);
    }

    /** Concrete isn't the same all over: patches of it are stained, cracked or damp. */
    private int tone(Mat m, int x, int y, int z) {
        if (m != Mat.BOARD && m != Mat.CONCRETE && m != Mat.STAINED) return m.code();
        double u = Gen.unit(Gen.hash(seed ^ 0x51AFL, x >> 3, z >> 3, y / 11));
        if (m == Mat.STAINED) return (u < .16 ? Mat.DAMP : u < .5 ? Mat.BOARD : Mat.STAINED).code();
        if (u < .10) return (m == Mat.BOARD ? Mat.STAINED : Mat.CRACKED).code();
        return m.code();
    }

    // ---------------------------------------------------------------- walking about in it (for the checks)

    boolean solid(int x, int y, int z) {
        int i = at(x, y, z);
        return pal[i] == 0 || put[i] != 0 && Mat.of(put[i]).solid && Mat.of(put[i]) != Mat.RAILING;
    }

    boolean blocks(int x, int y, int z) { return solid(x, y, z) || put[at(x, y, z)] != 0 && Mat.of(put[at(x, y, z)]) == Mat.RAILING; }

    public boolean stand(int x, int y, int z) {
        return x >= x0 && x < x0 + X && z >= z0 && z < z0 + Z && y > LOW && y + 1 < HIGH && solid(x, y - 1, z) && !solid(x, y, z) && !solid(x, y + 1, z);
    }
}
