package net.lal.backrooms.clock;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ways through the town on foot. Ring roads and avenues are a net with a pavement either side; from everywhere else a field of steps leads to
 * the nearest of them, so a way from door to door is: out to a big street, along the net, and in again.
 */
final class TownRoads {
    /** A way: its corners, how far each is from the start, and the whole length. */
    record Way(float[] x, float[] z, float[] at) {
        float length() { return at[at.length - 1]; }

        /** Where you are after so many blocks, and the corner you're making for. */
        double[] point(double far) {
            int i = Arrays.binarySearch(at, (float) far);
            if (i < 0) i = -i - 1;
            if (i <= 0) return new double[]{x[0], z[0], Math.min(1, x.length - 1)};
            if (i >= at.length) return new double[]{x[x.length - 1], z[x.length - 1], x.length - 1};
            double k = (far - at[i - 1]) / Math.max(1e-3, at[i] - at[i - 1]);
            return new double[]{x[i - 1] + (x[i] - x[i - 1]) * k, z[i - 1] + (z[i] - z[i - 1]) * k, i};
        }
    }

    private static final int H = TownPlan.half(), N = H * 2, RINGS = TownPlan.RINGS.length, SPOKES = 24, NODES = RINGS * SPOKES;
    private final TownPlan p;
    /** For every cell the way to the nearest pavement of the net: 1 to 4 a direction, 5 there already, 0 no way. */
    private final byte[] step = new byte[N * N];
    private final short[][] next = new short[NODES][NODES];
    private final float[][] dist = new float[NODES][NODES];
    private final Map<Long, Way> known = Collections.synchronizedMap(new LinkedHashMap<>(256, .75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, Way> e) { return size() > 3000; }
    });

    TownRoads(TownPlan p) {
        this.p = p;
        field();
        net();
    }

    private static double ring(int i) { return TownPlan.RINGS[i][0] + TownPlan.RINGS[i][1] / 2.0 + 1.6; }

    private static double off(int s) { return s % 2 == 0 ? 8.4 : 4.9; }

    /** Whether you can walk there at all, and like to. */
    private boolean walk(int x, int z) {
        byte g = p.ground(x, z);
        return TownPlan.street(g) || g == TownPlan.FREE;
    }

    private void field() {
        int[] q = new int[N * N];
        int head = 0, tail = 0;
        for (int x = -H; x < H; x++) for (int z = -H; z < H; z++) {
            byte g = p.ground(x, z);
            if (g != TownPlan.WALK && g != TownPlan.KERB && g != TownPlan.PAVED) continue;
            double f = TownPlan.far(x + .5, z + .5);
            boolean on = false;
            for (int i = 0; i < RINGS && !on; i++) on = Math.abs(f - ring(i)) < 1.2;
            if (!on && f > 70 && f < 604) {
                double d = TownPlan.dial(x + .5, z + .5) * 2;
                int s = (int) Math.round(d);
                on = Math.abs(Math.abs(Math.sin(Math.toRadians((d - s) * 15)) * f) - off(s)) < 1.1;
            }
            if (on) { step[(x + H) * N + z + H] = 5; q[tail++] = (x + H) * N + z + H; }
        }
        // streets first, then across the grass from there
        for (int pass = 0; pass < 2; pass++) {
            if (pass == 1) { head = 0; tail = 0; for (int i = 0; i < step.length; i++) if (step[i] != 0) q[tail++] = i; }
            while (head < tail) {
                int i = q[head++], x = i / N - H, z = i % N - H;
                for (int k = 0; k < 4; k++) {
                    int a = x + (k == 0 ? 1 : k == 1 ? -1 : 0), b = z + (k == 2 ? 1 : k == 3 ? -1 : 0);
                    if (!TownPlan.inside(a, b) || step[(a + H) * N + b + H] != 0) continue;
                    if (pass == 0 ? !TownPlan.street(p.ground(a, b)) : !walk(a, b)) continue;
                    step[(a + H) * N + b + H] = (byte) (k == 0 ? 2 : k == 1 ? 1 : k == 2 ? 4 : 3);
                    q[tail++] = (a + H) * N + b + H;
                }
            }
        }
    }

    private void net() {
        for (float[] d : dist) Arrays.fill(d, 1e9f);
        for (int i = 0; i < RINGS; i++) for (int s = 0; s < SPOKES; s++) {
            int a = i * SPOKES + s, b = i * SPOKES + (s + 1) % SPOKES;
            dist[a][a] = 0;
            link(a, b, (float) (ring(i) * Math.toRadians(15)));
            if (i + 1 < RINGS && !(s % 2 == 1 && i == 0 && ring(0) < 70) && !(s == TownPlan.BASE * 2 && i >= 4)) link(a, a + SPOKES, (float) (ring(i + 1) - ring(i)));
        }
        for (int k = 0; k < NODES; k++) for (int a = 0; a < NODES; a++) {
            float d = dist[a][k];
            if (d > 1e8f) continue;
            for (int b = 0; b < NODES; b++) if (d + dist[k][b] < dist[a][b] - 1e-3f) { dist[a][b] = d + dist[k][b]; next[a][b] = next[a][k]; }
        }
    }

    private void link(int a, int b, float d) {
        dist[a][b] = dist[b][a] = d;
        next[a][b] = (short) b;
        next[b][a] = (short) a;
    }

    Way way(int x0, int z0, int x1, int z1) {
        long key = ((long) (x0 + 2048) << 36) | ((long) (z0 + 2048) << 24) | ((x1 + 2048) << 12) | (z1 + 2048);
        Way w = known.get(key);
        if (w == null) known.put(key, w = make(x0, z0, x1, z1));
        return w;
    }

    /** The steps out to the net; the last one is on it. */
    private List<double[]> out(int x, int z) {
        List<double[]> l = new ArrayList<>();
        l.add(new double[]{x + .5, z + .5});
        List<double[]> cells = new ArrayList<>(l);
        for (int k = 0; k < 400 && TownPlan.inside(x, z); k++) {
            byte s = step[(x + H) * N + z + H];
            if (s == 0 || s == 5) break;
            x += s == 1 ? 1 : s == 2 ? -1 : 0;
            z += s == 3 ? 1 : s == 4 ? -1 : 0;
            cells.add(new double[]{x + .5, z + .5});
        }
        // cut the corners you can see across, never the ones with a house on them
        for (int i = 0; i < cells.size() - 1; ) {
            int j = Math.min(cells.size() - 1, i + 6);
            while (j > i + 1 && !sees(cells.get(i), cells.get(j))) j--;
            l.add(cells.get(j));
            i = j;
        }
        return l;
    }

    /** Whether the straight line between two points keeps to ground you can walk, with room for your elbows. */
    private boolean sees(double[] a, double[] b) {
        double d = Math.max(1e-6, Math.hypot(b[0] - a[0], b[1] - a[1]));
        for (double t = 0; t <= d; t += .25) {
            double x = a[0] + (b[0] - a[0]) * t / d, z = a[1] + (b[1] - a[1]) * t / d;
            for (int k = 0; k < 4; k++) if (!walk((int) Math.floor(x + (k < 2 ? .4 : -.4)), (int) Math.floor(z + ((k & 1) == 0 ? .4 : -.4)))) return false;
        }
        return true;
    }

    /** Which street of the net a point lies on: {spoke or -1, ring or -1, side}. */
    private static int[] on(double x, double z) {
        double f = TownPlan.far(x, z), best = 99, d = TownPlan.dial(x, z) * 2;
        int[] o = {-1, 0, 1};
        for (int i = 0; i < RINGS; i++) if (Math.abs(f - ring(i)) < best) { best = Math.abs(f - ring(i)); o = new int[]{-1, i, 1}; }
        int s = (int) Math.round(d);
        double across = Math.sin(Math.toRadians((d - s) * 15)) * f, e = Math.abs(Math.abs(across) - off(s));
        if (e < best && f > ring(0) && f < ring(RINGS - 1)) o = new int[]{s % SPOKES, -1, across < 0 ? -1 : 1};
        return o;
    }

    private static double[] node(int n, int side) {
        int s = n % SPOKES;
        double f = ring(n / SPOKES), a = Math.toRadians(s * 15), o = off(s) * side;
        return new double[]{Math.sin(a) * f + Math.cos(a) * o, -Math.cos(a) * f + Math.sin(a) * o};
    }

    /** From the edge of the pavement, where the houses' corners are, on to its middle. */
    private void middle(List<double[]> l) {
        double[] q = l.get(l.size() - 1);
        int[] o = on(q[0], q[1]);
        double f = TownPlan.far(q[0], q[1]);
        double[] m;
        if (o[0] < 0) m = new double[]{q[0] / f * ring(o[1]), q[1] / f * ring(o[1])};
        else {
            double t = Math.toRadians(o[0] * 15), e = off(o[0]) * o[2], in = Math.sqrt(Math.max(0, f * f - e * e));
            m = new double[]{Math.sin(t) * in + Math.cos(t) * e, -Math.cos(t) * in + Math.sin(t) * e};
        }
        if (Math.hypot(m[0] - q[0], m[1] - q[1]) < 2.5) l.add(m);
    }

    /** The two corners of the net either side of a point on it. */
    private static int[] ends(int[] o, double x, double z) {
        if (o[0] < 0) { int s = (int) Math.floor(TownPlan.dial(x, z) * 2); return new int[]{o[1] * SPOKES + s % SPOKES, o[1] * SPOKES + (s + 1) % SPOKES}; }
        double f = TownPlan.far(x, z);
        int i = 0;
        while (i + 2 < RINGS && ring(i + 1) < f) i++;
        return new int[]{i * SPOKES + o[0], (i + 1) * SPOKES + o[0]};
    }

    private Way make(int x0, int z0, int x1, int z1) {
        List<double[]> a = out(x0, z0), b = out(x1, z1);
        // the same lane or yard: turn back where the two ways out meet
        for (int i = 0; i < a.size(); i++) for (int j = 0; j < b.size(); j++) if (Math.abs(a.get(i)[0] - b.get(j)[0]) + Math.abs(a.get(i)[1] - b.get(j)[1]) < 4.5 && sees(a.get(i), b.get(j))) {
            List<double[]> l = new ArrayList<>(a.subList(0, i + 1));
            for (int k = j; k >= 0; k--) l.add(b.get(k));
            return finish(l);
        }
        middle(a);
        middle(b);
        double[] p0 = a.get(a.size() - 1), p1 = b.get(b.size() - 1);
        int[] o0 = on(p0[0], p0[1]), o1 = on(p1[0], p1[1]), e0 = ends(o0, p0[0], p0[1]), e1 = ends(o1, p1[0], p1[1]);
        List<double[]> l = new ArrayList<>(a);
        boolean same = o0[0] == o1[0] && o0[1] == o1[1] && e0[0] == e1[0] && e0[1] == e1[1];
        if (!same) {
            int m0 = 0, m1 = 0;
            double best = 1e18;
            for (int i : e0) for (int j : e1) {
                double[] q = node(i, 1), t = node(j, 1);
                double d = Math.hypot(q[0] - p0[0], q[1] - p0[1]) + dist[i][j] + Math.hypot(t[0] - p1[0], t[1] - p1[1]);
                if (d < best) { best = d; m0 = i; m1 = j; }
            }
            int side = o0[0] >= 0 ? o0[2] : o1[0] >= 0 ? o1[2] : 1;
            along(l, p0, node(m0, side), o0[0] < 0);
            for (int n = m0; n != m1; ) {
                int t = next[n][m1];
                along(l, node(n, side), node(t, side), t / SPOKES == n / SPOKES);
                n = t;
            }
            along(l, node(m1, side), p1, o1[0] < 0);
        } else along(l, p0, p1, o0[0] < 0);
        for (int k = b.size() - 1; k >= 0; k--) l.add(b.get(k));
        return finish(l);
    }

    /** From one point of the net to the next in steps of about six blocks, round the bend if it's a ring road. */
    private static void along(List<double[]> l, double[] a, double[] b, boolean round) {
        double d = Math.hypot(b[0] - a[0], b[1] - a[1]);
        int n = Math.max(1, (int) (d / 6));
        double f0 = TownPlan.far(a[0], a[1]), f1 = TownPlan.far(b[0], b[1]), t0 = TownPlan.dial(a[0], a[1]), t1 = ((TownPlan.dial(b[0], b[1]) - t0) % 12 + 18) % 12 - 6;
        for (int k = 1; k <= n; k++) {
            double u = (double) k / n;
            l.add(round ? new double[]{TownPlan.px(t0 + t1 * u, f0 + (f1 - f0) * u), TownPlan.pz(t0 + t1 * u, f0 + (f1 - f0) * u)} : new double[]{a[0] + (b[0] - a[0]) * u, a[1] + (b[1] - a[1]) * u});
        }
    }

    private static Way finish(List<double[]> l) {
        float[] x = new float[l.size()], z = new float[l.size()], at = new float[l.size()];
        for (int i = 0; i < x.length; i++) {
            x[i] = (float) l.get(i)[0];
            z[i] = (float) l.get(i)[1];
            if (i > 0) at[i] = at[i - 1] + (float) Math.hypot(x[i] - x[i - 1], z[i] - z[i - 1]);
        }
        return new Way(x, z, at);
    }
}
