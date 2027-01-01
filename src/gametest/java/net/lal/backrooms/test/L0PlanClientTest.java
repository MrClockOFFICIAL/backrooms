package net.lal.backrooms.test;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.level0.L0Build;
import net.lal.backrooms.level0.L0Plan;
import net.lal.backrooms.level0.L0Rooms;
import net.lal.backrooms.level0.L0Style;

/** The new Level 0's plans, without building any: hundreds of sections of each style, every doorway whole, everything reachable, the edges agreed on from both sides. Draws maps of them. */
public class L0PlanClientTest implements FabricClientGameTest {
    static final int T = BackroomsGenerator.TILE;
    static final Map<String, Integer> bad = new TreeMap<>();

    private static int dumped;

    static void bad(String what, Layout L, int x, int z) {
        if ((what.startsWith("doorway") || what.equals("single post")) && dumped++ < 12) {
            StringBuilder b = new StringBuilder("[near]").append(L.tear == null ? "" : " torn wall at " + L.tear[0] + "," + L.tear[1]);
            for (int[] m : L.zones) if (x >= m[0] - 1 && x <= m[2] + 1 && z >= m[1] - 1 && z <= m[3] + 1) b.append(" zone ").append(java.util.Arrays.toString(m)).append(L.zoneVariants.get(L.zones.indexOf(m)));
            for (L0Rooms.Door d : L.doors) if (Math.abs(d.x - x) < 7 && Math.abs(d.z - z) < 7) b.append(" door ").append(d.x).append(",").append(d.z).append(d.alongX ? " x" : " z").append(" w").append(d.wide).append(" h").append(d.high).append(" d").append(d.deep).append(" k").append(d.kind);
            for (int i = z - 6; i <= z + 6; i++) {
                b.append(" |");
                for (int a = x - 8; a <= x + 8; a++) b.append(a < 0 || i < 0 || a >= T || i >= T ? '?' : L.airTop[a][i] == 0 ? '#' : (char) ('0' + Math.min(9, L.airTop[a][i])));
            }
            System.out.println(b);
        }

        if (bad.merge(what, 1, Integer::sum) <= 3) System.out.println("[plan] " + what + " at " + x + "," + z + " of section " + L.tileX + "," + L.tileZ + " " + L.style + " floor " + L.floorIndex);
    }

    /** A main floor as it's planned with nothing round it yet and no stairs. */
    static Layout plain(long seed, L0Style st, int tx, int tz) { return make(seed, st, tx, tz, 0, new int[4], false); }

    static Layout make(long seed, L0Style st, int tx, int tz, int k, int[] over) { return make(seed, st, tx, tz, k, over, true); }

    private static Layout make(long seed, L0Style st, int tx, int tz, int k, int[] over, boolean stairs) {
        Layout L = new Layout();
        L.v2 = L.v3 = L.v4 = true;
        L.tileX = tx;
        L.tileZ = tz;
        L.origin = new net.minecraft.core.BlockPos(tx * T, 64, tz * T);
        L.over = over;
        List<int[]> claims = new ArrayList<>();
        java.util.Random r = new java.util.Random(L.origin.asLong());
        if (stairs && r.nextBoolean()) L.stairUp = L0Build.reserve(L0Style.section(seed, st, tx, tz, k), -2, 25, claims, -1, -1, r);
        boolean[][] theirs = new boolean[4][T];
        for (boolean[] row : theirs) java.util.Arrays.fill(row, stairs);
        L0Plan.plan(L, seed, st, tx, tz, k, -1, -1, over, theirs, false, false, claims);
        return L;
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        long seed = 20261228L;
        double openCells = 0, n = 0, middle = 0, m = 0;
        for (int i = -80; i < 80; i++) for (int j = -80; j < 80; j++) {
            double s = L0Style.section(seed, L0Style.HYBRID, i, j, 0).share();
            openCells += s; n++;
            if (Math.abs(i) < 3 && Math.abs(j) < 3) { middle += s; m++; }
        }
        System.out.printf("[plan] hybrid: %.1f%% open over 160 x 160 sections, %.1f%% round the middle%n", 100 * openCells / n, 100 * middle / m);
        if (openCells / n < 0.4 || openCells / n > 0.6) throw new AssertionError("Hybrid isn't about half and half");
        for (L0Style st : L0Style.values()) {
            long t0 = System.nanoTime();
            double walls = 0, dark = 0, floor = 0, steps = 0;
            int N = 7;
            Layout[][] all = new Layout[N][N];
            for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) {
                Layout L = all[i][j] = make(seed, st, 3 + i, 5 + j, 0, new int[]{1, 1, 1, 1});
                check(L);
                for (int x = 0; x < T; x++) for (int z = 0; z < T; z++) {
                    if (L.airTop[x][z] == 0) walls++;
                    if (L.rise[x][z] != 0) steps++;
                    floor++;
                }
            }
            System.out.printf("[plan] %s: %d sections in %d ms each; walls %.1f%%, off the main floor %.1f%%%n", st, N * N, (System.nanoTime() - t0) / 1_000_000 / N / N, 100 * walls / floor, 100 * steps / floor);
            for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) for (int p = 0; p < T; p++) {      // both sides of an edge agree
                if (i + 1 < N && open(all[i][j], T - 1, p) != open(all[i + 1][j], 0, p) && !st.equals(L0Style.OPEN) && gate(all[i][j], 1, p) != gate(all[i + 1][j], 0, p)) bad("doorway on one side of an edge only", all[i][j], T - 1, p);
                if (j + 1 < N && gate(all[i][j], 3, p) != gate(all[i][j + 1], 2, p)) bad("doorway on one side of an edge only", all[i][j], p, T - 1);
            }
            draw(all, st.name().toLowerCase(), 3);
            for (int k = 1; k < 4; k++) check(make(seed, st, 40, k, k, new int[]{0, 1, 2, 1}));
        }
        L0Plan.rolls.forEach((k, v) -> { if (v[1] > 0) System.out.println("[plan] " + k + ": " + v[0] + " whole, " + v[1] + " rolled again, " + v[2] + " given up on"); });
        System.out.println("[plan] places filled in because nothing led to them: " + L0Plan.filled);
        System.out.println("[plan] wrong: " + bad);
        if (!bad.isEmpty()) throw new AssertionError("the plans have faults: " + bad);
    }

    /** How high the air goes, from the section's own floor, whatever the floor there does. */
    static int top(Layout L, int x, int z) { return L.airTop[x][z] + Math.floorDiv(L.rise[x][z] + 1, 2); }

    static boolean open(Layout L, int x, int z) { return L.airTop[x][z] >= 2; }

    static boolean gate(Layout L, int side, int p) {
        for (int[] g : L.gates) if (g[0] == side && p >= g[1] && p < g[1] + g[2]) return true;
        return false;
    }

    static void check(Layout L) {
        // every doorway: whole wall either side of it, open floor in front and behind, one height
        for (L0Rooms.Door d : L.doors) {
            int ex = d.alongX ? 1 : 0, ez = 1 - ex;
            for (int n = 0; n < d.deep; n++) {
                int x = d.x + ez * n, z = d.z + ex * n;
                for (int w = -1; w <= d.wide; w += d.wide + 1) {
                    int a = x + ex * w, b = z + ez * w;
                    if (a < 0 || b < 0 || a >= T || b >= T || L.airTop[a][b] != 0) bad("doorway without a wall beside it (kind " + d.kind + ", deep " + d.deep + ")", L, x, z);
                }
                if (d.kind != L0Rooms.Door.ROUND) for (int w = 0; w < d.wide; w++) if (top(L, x + ex * w, z + ez * w) != top(L, x, z)) bad("doorway with an uneven top", L, x, z);
            }
            for (int w = 0; w < d.wide; w++) {
                int a = d.x + ex * w - ez, b = d.z + ez * w - ex, c = d.x + ex * w + ez * d.deep, e = d.z + ez * w + ex * d.deep;
                if (a >= 0 && b >= 0 && L.airTop[a][b] < 2 || c < T && e < T && L.airTop[c][e] < 2) bad("doorway onto a wall (kind " + d.kind + ", deep " + d.deep + ")", L, d.x, d.z);
            }
        }
        // no single posts, and no wall two thick, in the open space
        boolean[][] half = new boolean[T][T];                                  // (the end of a half wall is not a post by itself)
        for (int[] e : L.extras) if (e[1] == 1 && e[3] == BackroomsGenerator.K_WALL) half[e[0]][e[2]] = true;
        for (int x = 1; x < T - 1; x++) for (int z = 1; z < T - 1; z++) {
            if (half[x - 1][z] || half[x + 1][z] || half[x][z - 1] || half[x][z + 1]) continue;
            if (L.airTop[x][z] != 0 || zone(L, x, z) >= 0) continue;
            if (open(L, x - 1, z) && open(L, x + 1, z) && open(L, x, z - 1) && open(L, x, z + 1)) bad("single post", L, x, z);
        }
        // one piece: from the biggest part everything open can be reached, or goes on over an edge
        int[][] id = new int[T][T];
        int[] size = new int[4000];
        boolean[] edge = new boolean[4000];
        List<int[]> first = new ArrayList<>();
        boolean[][] shut = new boolean[T][T];
        for (int[] e : L.extras) if ((e[1] == 1 || e[1] == 2) && e[3] == BackroomsGenerator.K_WALL) shut[e[0]][e[2]] = true;
        java.util.ArrayDeque<int[]> q = new java.util.ArrayDeque<>();
        for (int x = 0; x < T; x++) for (int z = 0; z < T; z++) {
            if (id[x][z] != 0 || !open(L, x, z) || shut[x][z]) continue;
            first.add(new int[]{x, z});
            int k = first.size();
            id[x][z] = k;
            q.add(new int[]{x, z});
            while (!q.isEmpty()) {
                int[] c = q.poll();
                size[k]++;
                if (c[0] <= 1 || c[1] <= 1 || c[0] >= T - 2 || c[1] >= T - 2) edge[k] = true;
                for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                    int a = c[0] + d[0], b = c[1] + d[1];
                    if (a < 0 || b < 0 || a >= T || b >= T || id[a][b] != 0 || !open(L, a, b) || shut[a][b]) continue;
                    id[a][b] = k;
                    q.add(new int[]{a, b});
                }
            }
        }
        int big = 1;
        for (int k = 1; k <= first.size(); k++) if (size[k] > size[big]) big = k;
        for (int k = 1; k <= first.size(); k++) if (k != big && !edge[k] && size[k] > 1) {
            int zn = zone(L, first.get(k - 1)[0], first.get(k - 1)[1]);
            bad("shut in (" + (zn < 0 ? "open" : L.zoneVariants.get(zn) + "/" + L.zones.get(zn)[4]) + ")", L, first.get(k - 1)[0], first.get(k - 1)[1]);
        }
    }

    static int zone(Layout L, int x, int z) {
        for (int i = 0; i < L.zones.size(); i++) { int[] q = L.zones.get(i); if (x >= q[0] && z >= q[1] && x <= q[2] && z <= q[3]) return i; }
        return -1;
    }

    static void draw(Layout[][] all, String name, int from) {
        int N = 4, s = 3;
        BufferedImage im = new BufferedImage(N * T * s, N * T * s, BufferedImage.TYPE_INT_RGB);
        for (int i = 0; i < N * T; i++) for (int j = 0; j < N * T; j++) {
            Layout L = all[i / T][j / T];
            int x = i % T, z = j % T;
            int c = L.airTop[x][z] == 0 ? 0x4a3b16 : L.pit[x][z] ? 0x000000 : 0xd9c065;
            if (L.airTop[x][z] > 0) {
                if (zone(L, x, z) >= 0) c = L.ceil[x][z] >= 8 ? 0xcfe0b0 : L.ceil[x][z] == 3 ? 0xc0a050 : 0xe3d28c;
                if (L.airTop[x][z] < L.ceil[x][z]) c = 0xc04020;
                if (L.rise[x][z] != 0) c = L.rise[x][z] > 0 ? 0xf0b070 : 0x9aa0c0;
                if (L.light[x][z] == 1) c = 0xffffff;
                if (L.light[x][z] == 2) c = 0x60c0ff;
            }
            for (int a = 0; a < s; a++) for (int b = 0; b < s; b++) im.setRGB(i * s + a, j * s + b, c);
        }
        for (int a = 0; a < N; a++) for (int b = 0; b < N; b++) for (int[] e : all[a][b].extras)
            if (e[1] == 1 && e[0] < T && e[2] < T) for (int u = 0; u < s; u++) for (int v = 0; v < s; v++) im.setRGB((a * T + e[0]) * s + u, (b * T + e[2]) * s + v, e[3] == BackroomsGenerator.K_WALL ? 0x8a7030 : 0x30a050);
        try {
            File f = new File("screenshots/look/plan_" + name + ".png");
            f.getParentFile().mkdirs();
            javax.imageio.ImageIO.write(im, "png", f);
        } catch (java.io.IOException e) { throw new RuntimeException(e); }
    }
}
