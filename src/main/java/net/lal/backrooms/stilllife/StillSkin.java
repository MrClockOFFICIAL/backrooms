package net.lal.backrooms.stilllife;

import java.util.Arrays;
import java.util.Random;

/**
 * Turns an ordinary 64x64 skin (ARGB) into a Still Life's: the clothes are left exactly as they are, pixel for pixel, and the person
 * in them is made of putty, with a face put together from their own eyes and mouth by somebody who had only seen it once.
 * No game classes: the game, the tests and {@code tools/make_still_life.py} all use this one.
 */
public final class StillSkin {
    /** The result is {@link #K} times as fine as a skin, with two more rows of 16 pixels under it: the neck and the second head, then the
     * four hands' and feet's ends, base and outer layer, laid out as cubes of their own so that a fist can be bigger than its arm. */
    public static final int K = 4, W = 64, H = 96, NECK_U = 0, NECK_V = 64, HEAD2_U = 16, HEAD2_V = 64;
    /** The parts of a skin that are drawn: x, y, width, height, and which part of the body (0 head, 1 body, 2 right arm, 3 left arm, 4 right leg, 5 left leg). */
    static final int[][] AREAS = {{0, 0, 32, 16, 0}, {16, 16, 24, 16, 1}, {40, 16, 16, 16, 2}, {32, 48, 16, 16, 3}, {0, 16, 16, 16, 4}, {16, 48, 16, 16, 5},
            {32, 0, 32, 16, 0}, {16, 32, 24, 16, 1}, {40, 32, 16, 16, 2}, {48, 48, 16, 16, 3}, {0, 32, 16, 16, 4}, {0, 48, 16, 16, 5}};

    public final int[] px;
    public final boolean slim;
    /** Which pixels are the person and not what they wear, by {@code y * 64 + x}. */
    public final boolean[] skin = new boolean[4096];
    /** No face to be found: a skin of one colour, a mask, a blank. Only its shape is ever wrong. */
    public final boolean faceless;
    /** The skin's colour, the hair's, and the darkest of the mouth. */
    public final int tone, hair, mouth;
    /** Each eye in the 8x8 face, as x, y, width, height; and the pixels that are mouth or beard. */
    public final int[][] eye = new int[2][];
    private final boolean[] eyePx = new boolean[64], low = new boolean[64];

    public StillSkin(int[] argb, boolean slim) {
        this(argb, slim, 0);
    }

    /** @param mode 0 look at the skin to tell slim from classic, 1 it is classic, 2 it is slim */
    public StillSkin(int[] argb, boolean slim, int mode) {
        px = argb.length == 2048 ? old(argb) : argb.clone();
        if (px.length != 4096) throw new IllegalArgumentException("not a 64x64 skin");
        this.slim = mode == 2 || mode == 0 && (slim || looksSlim(px));
        int[] f = new int[64];
        for (int i = 0; i < 64; i++) f[i] = px[(8 + i / 8) * 64 + 8 + i % 8];
        tone = findTone(f);
        faceless = blank(f);
        hair = median(8, 0, 8, 8);
        if (!faceless) for (int[] a : AREAS) {
            boolean head = a[4] == 0 || a[4] == 2 || a[4] == 3;
            for (int y = a[1]; y < a[1] + a[3]; y++) for (int x = a[0]; x < a[0] + a[2]; x++) {
                int c = px[y * 64 + x];
                skin[y * 64 + x] = alpha(c) > 200 && (head ? like(c, tone, 0.085) : like(c, tone, 0.07, 0.72, 1.45));
            }
            // below the neck a darker pixel of the same colour is a shadow on the skin only with skin on two sides of it: brown and khaki clothes are that colour too
            if (!head) for (int n = 0; n < 2; n++) {
                boolean[] was = skin.clone();
                for (int y = a[1]; y < a[1] + a[3]; y++) for (int x = a[0]; x < a[0] + a[2]; x++) {
                    if (was[y * 64 + x] || alpha(px[y * 64 + x]) <= 200 || !like(px[y * 64 + x], tone, 0.085)) continue;
                    int by = 0;
                    if (x > a[0] && was[y * 64 + x - 1]) by++;
                    if (x < a[0] + a[2] - 1 && was[y * 64 + x + 1]) by++;
                    if (y > a[1] && was[y * 64 - 64 + x]) by++;
                    if (y < a[1] + a[3] - 1 && was[y * 64 + 64 + x]) by++;
                    if (by >= 2) skin[y * 64 + x] = true;
                }
            }
        }
        int m = shade(tone, 0.45);
        if (!faceless) {
            findEyes(f);
            for (int i = 40; i < 64; i++) low[i] = !eyePx[i] && !skin[(8 + i / 8) * 64 + 8 + i % 8] && !(i / 8 == 5 && (i % 8 == 3 || i % 8 == 4)) && !like(f[i], hair, 0.05, 0.75, 1.3) ;
            double dark = 1e9;
            for (int i = 48; i < 64; i++) if (low[i] && lum(f[i]) < dark) { dark = lum(f[i]); m = f[i]; }
        }
        mouth = m;
    }

    /** A 64x32 skin from before 1.8: the left limbs are the right ones mirrored. */
    private static int[] old(int[] a) {
        int[] o = new int[4096];
        System.arraycopy(a, 0, o, 0, 2048);
        for (int[] c : new int[][]{{0, 16, 16, 48}, {40, 16, 32, 48}}) for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int sx = x;
            if (y < 4) { if (x >= 4 && x < 12) sx = x < 8 ? 11 - x : 19 - x; if (x >= 4 && x < 8) sx = 11 - x; else if (x >= 8 && x < 12) sx = 19 - x; }
            else sx = x < 4 ? 11 - x : x < 8 ? 11 - x : x < 12 ? 11 - x : 27 - x;
            o[(c[3] + y) * 64 + c[2] + x] = a[(c[1] + y) * 64 + c[0] + Math.floorMod(sx, 16)];
        }
        return o;
    }

    static boolean looksSlim(int[] p) {
        for (int y = 20; y < 32; y++) for (int x = 54; x < 56; x++) if (alpha(p[y * 64 + x]) > 10) return false;
        return true;
    }

    // ------------------------------------------------------------------ colours

    static int alpha(int c) { return c >>> 24; }
    static int r(int c) { return c >> 16 & 255; }
    static int g(int c) { return c >> 8 & 255; }
    static int b(int c) { return c & 255; }
    static double lum(int c) { return 0.3 * r(c) + 0.59 * g(c) + 0.11 * b(c); }
    static int rgb(double r, double g, double b) { return 0xFF000000 | cl(r) << 16 | cl(g) << 8 | cl(b); }
    private static int cl(double v) { return (int) Math.max(0, Math.min(255, Math.round(v))); }
    static int shade(int c, double k) { return rgb(r(c) * k, g(c) * k, b(c) * k); }
    private static int max(int c) { return Math.max(r(c), Math.max(g(c), b(c))); }
    private static double grey(int c) { int m = max(c); return m == 0 ? 0 : (m - Math.min(r(c), Math.min(g(c), b(c)))) / (double) m; }
    /** The white of an eye, or near it. */
    private static boolean white(int c) { return max(c) > 170 && grey(c) < 0.12; }

    /** The same stuff in a different light: the same hue, and neither much brighter nor much darker. */
    static boolean like(int c, int to, double tol) { return like(c, to, tol, 0.52, 1.6); }

    private static boolean like(int c, int to, double tol, double lo, double hi) {
        double s = r(c) + g(c) + b(c) + 1e-6, t = r(to) + g(to) + b(to) + 1e-6, l = lum(c) / Math.max(1, lum(to));
        double d = Math.abs(r(c) / s - r(to) / t) + Math.abs(g(c) / s - g(to) / t) + Math.abs(b(c) / s - b(to) / t);
        return d < tol && l > lo && l < hi && !(white(c) && !white(to));
    }

    private int median(int x0, int y0, int w, int h) {
        int[] a = new int[w * h], q = new int[w * h], z = new int[w * h];
        for (int i = 0; i < w * h; i++) { int c = px[(y0 + i / w) * 64 + x0 + i % w]; a[i] = r(c); q[i] = g(c); z[i] = b(c); }
        Arrays.sort(a); Arrays.sort(q); Arrays.sort(z);
        return rgb(a[a.length / 2], q[q.length / 2], z[z.length / 2]);
    }

    /** The colour most of the lower face and the hands agree on; whites only if there is nothing else. */
    private int findTone(int[] f) {
        int[] s = new int[72];
        int n = 0;
        for (int y = 2; y < 8; y++) for (int x = 1; x < 7; x++) s[n++] = f[y * 8 + x];
        for (int x = 40; x < 54; x++) s[n++] = px[31 * 64 + x];
        for (int x = 32; x < 46; x++) s[n++] = px[63 * 64 + x];
        int best = f[3 * 8 + 3];
        double most = -1;
        for (int i = 0; i < n; i++) {
            if (alpha(s[i]) < 200) continue;
            double v = 0;
            for (int j = 0; j < n; j++) if (alpha(s[j]) > 200 && like(s[j], s[i], 0.07, 0.75, 1.3)) v += j < 36 ? 1 : 0.3;
            if (white(s[i])) v *= 0.35;
            if (lum(s[i]) < 34) v *= 0.4;                                            // hair or a mask, sooner than a face
            if (v > most) { most = v; best = s[i]; }
        }
        // the middle of everything like it
        double a = 0, q = 0, z = 0, k = 0;
        int face = 0;
        for (int i = 0; i < 36; i++) if (like(s[i], best, 0.085)) face++;
        if (face >= 6) n = 36;                                                        // the face knows best what colour it is; the hands only help where it is hidden
        for (int i = 0; i < n; i++) if (alpha(s[i]) > 200 && like(s[i], best, 0.085, 0.75, 1.6)) { a += r(s[i]); q += g(s[i]); z += b(s[i]); k++; }
        return k == 0 ? best : rgb(a / k, q / k, z / k);
    }

    /** All one colour, or near it. */
    private static boolean blank(int[] f) {
        double lo = 1e9, hi = -1;
        for (int i = 8; i < 64; i++) { lo = Math.min(lo, lum(f[i]) ); hi = Math.max(hi, lum(f[i])); }
        return hi - lo < 14;
    }

    private void findEyes(int[] f) {
        // the row where both halves of the face are least like skin: eyes are the brightest or darkest things there
        double best = -1;
        int row = 4;
        for (int y = 2; y < 6; y++) {
            double[] h = new double[2];
            for (int x = 0; x < 8; x++) {
                int c = f[y * 8 + x];
                if (skin[(8 + y) * 64 + 8 + x] || x == 3 && y > 4 || x == 4 && y > 4) continue;
                double v = white(c) ? 2 : Math.min(1.2, Math.abs(lum(c) - lum(tone)) / Math.max(30, lum(tone)));
                if (!white(c) && (x == 0 || x == 7)) v *= 0.2;                       // more likely hair at the sides
                h[x / 4] += v;
            }
            double v = Math.min(h[0], h[1]) + (y == 4 ? 0.15 : y == 3 ? 0.05 : 0);
            if (v > best) { best = v; row = y; }
        }
        boolean found = best > 0.35;
        for (int s = 0; s < 2; s++) {
            boolean[] in = new boolean[64];
            boolean any = false;
            if (found) {
                for (int x = s * 4; x < s * 4 + 4; x++) {
                    int c = f[row * 8 + x];
                    if (white(c)) { in[row * 8 + x] = true; any = true; }
                }
                boolean whites = any;
                if (whites) {
                    for (int go = 0; go < 4; go++) for (int y = 2; y < 6; y++) for (int x = s * 4; x < s * 4 + 4; x++)          // all the white that hangs together
                        if (!in[y * 8 + x] && white(f[y * 8 + x]) && (x > s * 4 && in[y * 8 + x - 1] || x < s * 4 + 3 && in[y * 8 + x + 1] || in[y * 8 - 8 + x] || y < 7 && in[y * 8 + 8 + x])) in[y * 8 + x] = true;
                    boolean[] w = in.clone();
                    for (int y = 2; y < 6; y++) for (int x = s * 4; x < s * 4 + 4; x++)                                         // and the pupil beside or inside it
                        if (!w[y * 8 + x] && !(x == 3 || x == 4) && !skin[(8 + y) * 64 + 8 + x] && (x > s * 4 && w[y * 8 + x - 1] || x < s * 4 + 3 && w[y * 8 + x + 1])) in[y * 8 + x] = true;
                } else for (int x = s * 4; x < s * 4 + 4; x++)
                    if (!skin[(8 + row) * 64 + 8 + x] && !(x == 0 || x == 7) && Math.abs(lum(f[row * 8 + x]) - lum(tone)) > 0.18 * lum(tone)) { in[row * 8 + x] = true; any = true; }
            }
            if (!any) { in[row * 8 + (s == 0 ? 1 : 5)] = true; in[row * 8 + (s == 0 ? 2 : 6)] = true; }
            int x0 = 8, y0 = 8, x1 = -1, y1 = -1;
            for (int i = 0; i < 64; i++) if (in[i]) { x0 = Math.min(x0, i % 8); x1 = Math.max(x1, i % 8); y0 = Math.min(y0, i / 8); y1 = Math.max(y1, i / 8); eyePx[i] = true; }
            eye[s] = new int[]{x0, y0, x1 - x0 + 1, y1 - y0 + 1};
        }
    }

    // ------------------------------------------------------------------ making it wrong

    /** The whole texture, {@code 64K x 96K} ARGB. {@code shift} moves the putty's colour: above 0 warmer, below 0 greyer. */
    public int[] convert(StillTraits t, double shift) {
        int w = W * K, h = H * K;
        int[] o = new int[w * h];
        for (int y = 0; y < 64 * K; y++) for (int x = 0; x < w; x++) o[y * w + x] = px[y / K * 64 + x / K];
        if (faceless) {
            int c = tone;
            fill(o, NECK_U, NECK_V, 16, 8, c);
            copyHead(o, w);
            ends(o);
            return o;
        }
        for (int a = 0; a < AREAS.length; a++) {
            int[] q = AREAS[a];
            double[] n = clay(q[2] * K, q[3] * K, t.seed + a * 31L);
            for (int y = 0; y < q[3] * K; y++) for (int x = 0; x < q[2] * K; x++)
                if (skin[(q[1] + y / K) * 64 + q[0] + x / K]) o[(q[1] * K + y) * w + q[0] * K + x] = putty(n[y * q[2] * K + x], shift);
        }
        double[] n = clay(16 * K, 8 * K, t.seed + 99);
        for (int y = 0; y < 8 * K; y++) for (int x = 0; x < 16 * K; x++) o[(NECK_V * K + y) * w + x] = putty(n[y * 16 * K + x] - 0.05, shift);
        copyHead(o, w);
        face(o, w, 8, 8, t, shift, false);
        face(o, w, HEAD2_U + 8, HEAD2_V + 8, t, shift, true);
        ends(o);
        return o;
    }

    private static void copyHead(int[] o, int w) {
        for (int y = 0; y < 16 * K; y++) for (int x = 0; x < 32 * K; x++) o[(HEAD2_V * K + y) * w + HEAD2_U * K + x] = o[y * w + x];
    }

    /** Where a limb's end is drawn: limb 0, 1 the right and left arm, 2, 3 the legs. */
    public static int endU(int limb) { return limb * 16; }
    public static int endV(boolean outer) { return outer ? 88 : 80; }

    private void ends(int[] o) {
        for (int limb = 0; limb < 4; limb++) for (int outer = 0; outer < 2; outer++) {
            int[] a = AREAS[limb + 2 + outer * 6];
            int fw = limb < 2 && slim ? 3 : 4, u = endU(limb), v = endV(outer == 1);
            copy(o, a[0], a[1] + 12, u, v + 4, 8 + 2 * fw, 4);
            copy(o, a[0] + 4 + fw, a[1], u + 4 + fw, v, fw, 4);
            copy(o, a[0] + 4 + fw, a[1], u + 4, v, fw, 4);
        }
    }

    private static void copy(int[] o, int u, int v, int u2, int v2, int w, int h) {
        for (int y = 0; y < h * K; y++) System.arraycopy(o, (v * K + y) * W * K + u * K, o, (v2 * K + y) * W * K + u2 * K, w * K);
    }

    private int putty(double n, double shift) {
        double k = 1 + n;
        return rgb(r(tone) * (1.02 + 0.5 * shift) * k, g(tone) * k, b(tone) * (0.96 - 0.5 * shift) * k);
    }

    /** Thumbprints: soft dents and lumps, about -0.05 to 0.05. */
    private static double[] clay(int w, int h, long seed) {
        Random r = new Random(seed);
        double[] n = new double[w * h];
        int lumps = Math.max(4, w * h / 90);
        for (int i = 0; i < lumps; i++) {
            double cx = r.nextDouble() * w, cy = r.nextDouble() * h, s = 1.6 + r.nextDouble() * 3.2, a = (r.nextBoolean() ? 1 : -1) * (0.012 + r.nextDouble() * 0.022);
            int m = (int) Math.ceil(s * 3);
            for (int y = Math.max(0, (int) cy - m); y < Math.min(h, (int) cy + m); y++) for (int x = Math.max(0, (int) cx - m); x < Math.min(w, (int) cx + m); x++)
                n[y * w + x] += a * Math.exp(-((x - cx) * (x - cx) + (y - cy) * (y - cy)) / (2 * s * s));
        }
        return n;
    }

    private static void fill(int[] o, int u, int v, int w, int h, int c) {
        for (int y = v * K; y < (v + h) * K; y++) for (int x = u * K; x < (u + w) * K; x++) o[y * W * K + x] = c;
    }

    /** The face at (u, v): smoothed over, then its own eyes, mouth and beard put back where they shouldn't quite be. */
    private void face(int[] o, int w, int u, int v, StillTraits t, double shift, boolean second) {
        int[] f = new int[64], from = new int[64];
        boolean[] set = new boolean[64];
        for (int i = 0; i < 64; i++) from[i] = px[(8 + i / 8) * 64 + 8 + i % 8];
        for (int i = 0; i < 64; i++) {
            boolean hairish = i < 40 && !eyePx[i] && !skin[(8 + i / 8) * 64 + 8 + i % 8] && !nose(i);
            if (hairish) { f[i] = from[i]; set[i] = true; }
        }
        boolean beard = false;
        int n = 0;
        for (int i = 40; i < 64; i++) if (low[i]) n++;
        beard = n >= 12;
        // the beard, one flat shade, a little too far down
        if (beard) {
            double a = 0, q = 0, z = 0;
            for (int i = 40; i < 64; i++) if (low[i]) { a += r(from[i]); q += g(from[i]); z += b(from[i]); }
            int c = rgb(a / n, q / n, z / n);
            for (int i = 48; i < 64; i++) if (low[i - (i >= 56 ? 0 : 8)] || low[i]) { f[i] = c; set[i] = true; }
        }
        put(f, set, 5 * 8 + 3, shade(tone, 0.84)); put(f, set, 5 * 8 + 4, shade(tone, 0.84));                              // the nose, or where one was
        int grin = second ? (t.grin + 1) % 3 : t.grin;
        if (grin > 0) {
            int lip = shade(mouth, lum(mouth) > 60 ? 0.6 : 1), tooth = 0xFFDED6C0;
            for (int x = 0; x < 8; x++) { put(f, set, 48 + x, x == 0 || x == 7 ? lip : tooth); if (x > 0 && x < 7) put(f, set, 56 + x, grin == 2 ? tooth : lip); }
            if (grin == 2) { put(f, set, 40, lip); put(f, set, 47, lip); }
        } else {
            int m0 = 0;
            for (int i = 40; i < 64; i++) if (low[i]) {
                boolean m = !beard || lum(from[i]) < lum(mouth) * 1.25 + 4;
                if (m) { put(f, set, i, from[i]); m0++; }
            }
            if (m0 == 0) for (int x = 2; x < 6; x++) put(f, set, 48 + x, shade(tone, 0.55));
        }
        for (int s = 0; s < 2; s++) {
            int q = second ? 1 - s : s;                                                                                  // the other head has them the other way about
            int dx = second ? -t.eyeX[q] : t.eyeX[s], dy = second ? -t.eyeY[s] : t.eyeY[s], tall = (second ? 1 - s : s) == t.bigEye ? 2 : 1;
            eyeAt(f, set, from, eye[s], eye[s][0] + dx, eye[s][1] + dy - (tall == 2 && eye[s][3] > 1 ? 1 : 0), tall);
        }
        if (t.thirdX >= 0 && !second) {
            int[] e = eye[t.thirdX < 4 ? 0 : 1];
            int y = e[1] + e[3] / 2, a = from[y * 8 + e[0]], c = from[y * 8 + e[0] + e[2] - 1];
            if (e[2] > 2) c = from[y * 8 + e[0] + 1];
            int ty = t.thirdY < e[1] || t.thirdY >= e[1] + e[3] ? t.thirdY : e[1] > 2 ? e[1] - 1 : Math.min(6, e[1] + e[3]);
            put(f, set, ty * 8 + t.thirdX, a); if (e[2] > 1) put(f, set, ty * 8 + t.thirdX + 1, c);
        }
        double up = 0, down = 0;
        int nu = 0, nd = 0;
        for (int i = 16; i < 64; i++) if (skin[(8 + i / 8) * 64 + 8 + i % 8] || i >= 48 && low[i] && like(from[i], tone, 0.24, 0.2, 1.3)) { if (i < 40) { up += lum(from[i]); nu++; } else if (i >= 48) { down += lum(from[i]); nd++; } }
        double stubble = !beard && nu > 0 && nd > 0 ? Math.min(1, down / nd / (up / nu)) : 1;                                // a beard that is only a darker skin: kept, as one even shade
        double[] n2 = clay(8 * K, 8 * K, t.seed + (second ? 777 : 555));
        int[] big = new int[64 * K * K];
        for (int y = 0; y < 8 * K; y++) for (int x = 0; x < 8 * K; x++) {
            int i = y / K * 8 + x / K;
            big[y * 8 * K + x] = set[i] ? f[i] : putty(n2[y * 8 * K + x] + (i >= 48 && stubble < 0.88 ? stubble - 1 : 0), shift);
        }
        if (t.doubled) {                                                                                                 // it slid while it was wet: the lower half is a copy of the upper, put on crooked
            int[] was = big.clone();
            for (int y = 5 * K; y < 8 * K; y++) for (int x = 0; x < 8 * K; x++) big[y * 8 * K + x] = was[(y - 2 * K) * 8 * K + Math.floorMod(x - K, 8 * K)];
        }
        for (int y = 0; y < 8 * K; y++) for (int x = 0; x < 8 * K; x++) o[(v * K + y) * w + u * K + x] = big[y * 8 * K + x];
    }

    private boolean nose(int i) { return i >= 32 && (i % 8 == 3 || i % 8 == 4) && !eyePx[i]; }

    private static void put(int[] f, boolean[] set, int i, int c) { if (i >= 0 && i < 64) { f[i] = c; set[i] = true; } }

    private void eyeAt(int[] f, boolean[] set, int[] from, int[] e, int x0, int y0, int tall) {
        for (int y = 0; y < e[3] * tall; y++) for (int x = 0; x < e[2]; x++) {
            int src = (e[1] + y / tall) * 8 + e[0] + x, tx = x0 + x, ty = y0 + y;
            if (eyePx[src] && tx >= 0 && tx < 8 && ty >= 1 && ty < 8) put(f, set, ty * 8 + tx, from[src]);
        }
    }

    // ------------------------------------------------------------------ scars, and what was worn

    /** Draws one sealed cut: {@code part} as in {@link #AREAS}, {@code side} 0 right 1 front 2 left 3 back, {@code at} 0..1 down it, and a number to draw it by. */
    public static void scar(int[] o, int part, int side, double at, int n) {
        int[] q = AREAS[part];
        int d = part == 0 ? 8 : 4, fw = part == 0 || part == 1 ? 8 : 4, h = part == 0 ? 8 : 12, u = q[0] + (side == 0 ? 0 : side == 1 ? d : side == 2 ? d + fw : 2 * d + fw), sw = side % 2 == 0 ? d : fw;
        Random r = new Random(n * 7919L + part * 31L + side);
        double x = (0.15 + r.nextDouble() * 0.35) * sw * K, y = Math.max(1, Math.min(h * K - 4, at * h * K + r.nextInt(7) - 3)), a = (r.nextDouble() - 0.5) * 1.5;
        int len = (int) ((0.35 + r.nextDouble() * 0.3) * sw * K);
        for (int i = 0; i < len; i++) {
            int xx = (int) x, yy = (int) y;
            for (int e = -1; e <= 1; e++) if (xx >= 0 && xx < sw * K && yy + e >= 0 && yy + e < h * K) {
                int j = ((q[1] + d) * K + yy + e) * W * K + u * K + xx;
                if (alpha(o[j]) > 0) o[j] = e == 0 ? 0xFFE9DCCB : shade(o[j], e < 0 ? 0.72 : 1.12);
            }
            x += Math.cos(a);
            y += Math.sin(a) + (r.nextInt(5) == 0 ? r.nextInt(3) - 1 : 0);
        }
    }

    /** The skin as it came, on the finer sheet. */
    public int[] whole() {
        int[] o = new int[W * K * H * K];
        for (int y = 0; y < 64 * K; y++) for (int x = 0; x < W * K; x++) o[y * W * K + x] = px[y / K * 64 + x / K];
        copyHead(o, W * K);
        ends(o);
        return o;
    }

    /** What is left when the clothes have gone: a figure of blank clay, with a face. */
    public int[] bare(StillTraits t, double shift) {
        int[] o = convert(t, shift);
        for (int i = 1; i < AREAS.length; i++) {
            int[] a = AREAS[i];
            if (a[4] == 0) continue;
            double[] n = clay(a[2] * K, a[3] * K, t.seed + i * 31L);
            for (int y = 0; y < a[3] * K; y++) for (int x = 0; x < a[2] * K; x++) o[(a[1] * K + y) * W * K + a[0] * K + x] = i >= 6 ? 0 : faceless ? tone : putty(n[y * a[2] * K + x], shift);
        }
        ends(o);
        // dried out: whatever colour the person was, most of it goes
        if (!faceless) for (int p = 0; p < o.length; p++) if (o[p] >>> 24 > 0) {
            double l = lum(o[p]);
            o[p] = rgb(r(o[p]) * 0.25 + (l * 0.86 + 24) * 0.77, g(o[p]) * 0.25 + (l * 0.86 + 22) * 0.75, b(o[p]) * 0.25 + (l * 0.86 + 16) * 0.73);
        }
        return o;
    }

    /** Only what was worn above the waist: everything that is the person is clear. A plain 64x64 skin texture, for arms of either width. */
    public int[] clothes(boolean thin) {
        int[] o = clothes();
        if (thin == slim) return o;
        int[] q = o.clone();
        int from = slim ? 3 : 4, to = thin ? 3 : 4;
        for (int[] a : AREAS) if (a[4] == 2 || a[4] == 3) for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int sx = -1;
            if (y < 4) { if (x >= 4 && x < 4 + 2 * to) sx = x < 4 + to ? 4 + (x - 4) * from / to : 4 + from + (x - 4 - to) * from / to; }
            else sx = x < 4 ? x : x < 4 + to ? 4 + (x - 4) * from / to : x < 8 + to ? x - to + from : x < 8 + 2 * to ? 8 + from + (x - 8 - to) * from / to : -1;
            q[(a[1] + y) * 64 + a[0] + x] = sx < 0 ? 0 : o[(a[1] + y) * 64 + a[0] + sx];
        }
        return q;
    }

    private int[] clothes() {
        int[] o = new int[4096];
        for (int[] a : AREAS) if (a[4] >= 1 && a[4] <= 3) for (int y = a[1]; y < a[1] + a[3]; y++) for (int x = a[0]; x < a[0] + a[2]; x++)
            if (!skin[y * 64 + x]) o[y * 64 + x] = px[y * 64 + x];
        return o;
    }

    /** The colours of the shirt and of the trousers, for the folded pile. */
    public int[] cloth() {
        return new int[]{mean(20, 20, 8, 12), mean(4, 20, 4, 10)};
    }

    private int mean(int x0, int y0, int w, int h) {
        double a = 0, q = 0, z = 0, n = 0;
        for (int y = y0; y < y0 + h; y++) for (int x = x0; x < x0 + w; x++) if (!skin[y * 64 + x] && alpha(px[y * 64 + x]) > 200) { int c = px[y * 64 + x]; a += r(c); q += g(c); z += b(c); n++; }
        return n == 0 ? shade(tone, 0.8) : rgb(a / n, q / n, z / n);
    }
}
