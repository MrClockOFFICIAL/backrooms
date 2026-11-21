package net.lal.backrooms;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.lal.backrooms.BackroomsGenerator.District;
import net.lal.backrooms.BackroomsGenerator.Kind;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.lal.backrooms.BackroomsGenerator.Theme;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

import static net.lal.backrooms.BackroomsGenerator.HIGH;
import static net.lal.backrooms.BackroomsGenerator.LOW;
import static net.lal.backrooms.BackroomsGenerator.NORMAL;
import static net.lal.backrooms.BackroomsGenerator.SIZE;
import static net.lal.backrooms.BackroomsGenerator.TALL;

/**
 * Plans one 201x201 section as a patchwork of districts, the way the Level 0 maps people
 * draw look: the section is cut into rectangles of different sizes, and each becomes a
 * different kind of place (a tight maze, a pillar hall, long parallel corridors, a grid
 * of offices, open floor with scattered partitions, rooms within rooms, a big open room,
 * a 12-high pillared hall). Most of the cuts are hallways, 2-3 wide with a wall either
 * side, that join up like streets; rooms open off them through small doorways (mostly 1x3
 * or 1x2, rarely wider), and only now and then straight into each other. The theme (and
 * with it the wallpaper and the mix of districts) comes from large regions laid over the
 * whole world ({@link BackroomsGenerator#themeAt}), so it changes from area to area within
 * a section and carries straight on across the seam into the next one. Finally everything
 * is checked to be reachable on foot: any pocket left cut off gets a doorway, or is filled
 * in. The result is written into the layout's per-column arrays.
 */
final class SectionPlanner {
    private static final byte AIR = 0, WALL = 1, DOOR = 2;
    private static final int S = SIZE;

    private final RandomSource r;
    private final Layout L;
    private final int wx0, wz0;
    private final long seed;
    private final byte[][] t = new byte[S][S];
    private final int[][] h = new int[S][S];       // headroom of open columns
    private final int[][] dh = new int[S][S];      // headroom of door columns
    private final int[][] did = new int[S][S];     // district index, -1 for walls
    private final boolean[][] busy = new boolean[S][S];   // no decorations here (spawn, doors)
    private final List<District> ds = new ArrayList<>();
    private int sx = -1, sz = -1;
    private boolean pitfallsChosen;
    /** Hallways made by the partition: {axis (0 = runs along x), from, to, first row/column, width}. */
    private final List<int[]> corridors = new ArrayList<>();

    private SectionPlanner(RandomSource r, Layout L, int wx0, int wz0, long seed) {
        this.r = r;
        this.L = L;
        this.wx0 = wx0;
        this.wz0 = wz0;
        this.seed = seed;
    }

    /** The theme for a spot in this section (from the world-wide theme regions). */
    private Theme themeAt(int x, int z) {
        return BackroomsGenerator.themeAt(seed, wx0 + x, wz0 + z);
    }

    static void plan(RandomSource r, Layout L, int si, int sj, int worldX0, int worldZ0, long seed) {
        SectionPlanner p = new SectionPlanner(r, L, worldX0, worldZ0, seed);
        if (si >= 0) {
            p.sx = si * BackroomsGenerator.PITCH + 2;
            p.sz = sj * BackroomsGenerator.PITCH + 2;
        }
        p.run();
    }

    private int between(int min, int max) {
        return min + r.nextInt(Math.max(1, max - min + 1));
    }

    private boolean inside(int x, int z) {
        return x > 0 && z > 0 && x < S - 1 && z < S - 1;
    }

    private void run() {
        for (byte[] row : t) java.util.Arrays.fill(row, AIR);
        for (int[] row : did) java.util.Arrays.fill(row, -1);
        // the closed perimeter (shared with neighbouring sections)
        for (int k = 0; k < S; k++) { t[0][k] = t[S - 1][k] = t[k][0] = t[k][S - 1] = WALL; }

        List<int[]> leaves = new ArrayList<>();
        split(1, 1, S - 2, S - 2, leaves, 0);
        assignDistricts(leaves);
        for (int i = 0; i < ds.size(); i++) build(i);
        doorsBetweenDistricts();
        clearSpawn();
        connect();
        pitfalls();
        finish();
        stock();
    }

    // ------------------------------------------------------------------ partition

    /**
     * Binary space partition. Most cuts are hallways (a wall, 2-3 blocks of corridor, a
     * wall); the rest are plain one-block walls between neighbouring districts. The very
     * first cut is always a hallway, so every section has one running right across it.
     */
    private void split(int x0, int z0, int x1, int z1, List<int[]> out, int depth) {
        Theme th = themeAt((x0 + x1) / 2, (z0 + z1) / 2);
        int w = x1 - x0 + 1, d = z1 - z0 + 1, min = th.sizeMin(), max = th.sizeMax();
        boolean canX = w >= 2 * min + 1, canZ = d >= 2 * min + 1;
        boolean big = w > max || d > max;
        if ((!canX && !canZ) || (!big && depth >= 2 && r.nextFloat() < 0.35f)) {
            out.add(new int[]{x0, z0, x1, z1});
            return;
        }
        boolean alongX = canX && (!canZ || (w == d ? r.nextBoolean() : w > d));
        int len = alongX ? w : d;
        float hallChance = th.name().equals("Corridors") ? 0.9f : 0.75f;
        boolean hall = len >= 2 * min + 5 && (depth == 0 || r.nextFloat() < hallChance);
        int cw = hall ? (r.nextFloat() < 0.5f ? 3 : 2) : 0, band = hall ? cw + 2 : 1;
        int lo = (alongX ? x0 : z0) + min, hi = (alongX ? x1 : z1) - min - band + 1;
        int s = lo + r.nextInt(Math.max(1, hi - lo + 1));
        for (int k = 0; k < band; k++) {
            boolean wallLine = !hall || k == 0 || k == band - 1;
            if (!wallLine) continue;
            if (alongX) for (int z = z0; z <= z1; z++) t[s + k][z] = WALL;
            else for (int x = x0; x <= x1; x++) t[x][s + k] = WALL;
        }
        // a hallway cut runs along the other axis: along z when the split is across x
        if (hall) corridors.add(alongX ? new int[]{1, z0, z1, s + 1, cw} : new int[]{0, x0, x1, s + 1, cw});
        if (alongX) {
            split(x0, z0, s - 1, z1, out, depth + 1);
            split(s + band, z0, x1, z1, out, depth + 1);
        } else {
            split(x0, z0, x1, s - 1, out, depth + 1);
            split(x0, s + band, x1, z1, out, depth + 1);
        }
    }

    /** Hallways become districts of their own; where one ends against another, they join. */
    private void addCorridors() {
        for (int[] c : corridors) {
            boolean alongX = c[0] == 0;
            int a0 = c[1], a1 = c[2], c0 = c[3], cw = c[4];
            int mx = alongX ? (a0 + a1) / 2 : c0, mz = alongX ? c0 : (a0 + a1) / 2;
            District d = alongX ? new District(a0, c0, a1, c0 + cw - 1, Kind.HALLWAY, NORMAL, themeAt(mx, mz).paper())
                    : new District(c0, a0, c0 + cw - 1, a1, Kind.HALLWAY, NORMAL, themeAt(mx, mz).paper());
            int id = ds.size();
            ds.add(d);
            for (int x = d.x0(); x <= d.x1(); x++) for (int z = d.z0(); z <= d.z1(); z++) { did[x][z] = id; h[x][z] = NORMAL; }
            if (a1 - a0 + 1 >= 60) L.hallways.add(c);
        }
        // open each hallway's ends into the hallway it runs into (a T-junction)
        for (int id = 0; id < ds.size(); id++) {
            District d = ds.get(id);
            if (d.kind() != Kind.HALLWAY) continue;
            boolean alongX = d.x1() - d.x0() > d.z1() - d.z0();
            for (int end = 0; end < 2; end++) {
                int wallA = alongX ? (end == 0 ? d.x0() - 1 : d.x1() + 1) : (end == 0 ? d.z0() - 1 : d.z1() + 1);
                int beyond = wallA + (end == 0 ? -1 : 1);
                int c0 = alongX ? d.z0() : d.x0(), c1 = alongX ? d.z1() : d.x1();
                for (int c = c0; c <= c1; c++) {
                    int wx = alongX ? wallA : c, wz = alongX ? c : wallA, bx = alongX ? beyond : c, bz = alongX ? c : beyond;
                    if (!inside(wx, wz) || !inside(bx, bz)) continue;
                    if (t[bx][bz] == AIR && did[bx][bz] >= 0 && ds.get(did[bx][bz]).kind() == Kind.HALLWAY) {
                        t[wx][wz] = AIR;
                        did[wx][wz] = id;
                        h[wx][wz] = NORMAL;
                    }
                }
            }
        }
    }

    private void assignDistricts(List<int[]> leaves) {
        // the 12-high pillared halls go in the biggest districts that suit them (at least one)
        List<int[]> bySize = new ArrayList<>(leaves);
        bySize.sort((a, b) -> Integer.compare((b[2] - b[0]) * (b[3] - b[1]), (a[2] - a[0]) * (a[3] - a[1])));
        List<int[]> tall = new ArrayList<>();
        for (int[] lf : bySize) {
            Theme th = themeAt((lf[0] + lf[2]) / 2, (lf[1] + lf[3]) / 2);
            boolean roomy = lf[2] - lf[0] >= 15 && lf[3] - lf[1] >= 15;
            int cap = Math.max(1, th.tallMax());
            if (roomy && tall.size() < cap && r.nextFloat() < (tall.isEmpty() ? 0.7f : 0.25f * th.tallMax())) tall.add(lf);
        }
        if (tall.isEmpty()) tall.add(bySize.getFirst());

        // rare: about one section in fifteen has a Pitfalls district (decided once per section)
        boolean wantPitfalls = BackroomsGenerator.forcePitfalls || r.nextFloat() < BackroomsGenerator.PITFALLS_CHANCE;
        Kind[] kinds = {Kind.MAZE, Kind.PILLAR_HALL, Kind.PARALLEL_HALLS, Kind.OFFICES, Kind.PARTITIONS, Kind.NESTED, Kind.BIG_ROOM,
                Kind.CUBICLES, Kind.ZIGZAG, Kind.ATRIUM};
        // about one section in two has stockrooms (where the loot is): one middling district, not by the spawn
        int[] stock = null;
        if (r.nextFloat() < BackroomsGenerator.STOCKROOM_CHANCE || BackroomsGenerator.forceStockrooms)
            for (int[] lf : leaves) {
                int w = lf[2] - lf[0] + 1, dep = lf[3] - lf[1] + 1;
                if (tall.contains(lf) || w < 13 || dep < 13 || w > 45 || dep > 45) continue;
                if (sx >= lf[0] - 2 && sx <= lf[2] + 2 && sz >= lf[1] - 2 && sz <= lf[3] + 2) continue;
                stock = lf;
                break;
            }
        for (int[] lf : leaves) {
            Theme th = themeAt((lf[0] + lf[2]) / 2, (lf[1] + lf[3]) / 2);
            int total = 0;
            for (int wgt : th.weights()) total += wgt;
            Kind kind;
            int height = NORMAL;
            if (tall.contains(lf)) {
                kind = Kind.TALL_HALL;
                height = TALL;
            } else {
                int roll = r.nextInt(total), k = 0;
                while (roll >= th.weights()[k]) roll -= th.weights()[k++];
                kind = kinds[k];
                if ((kind == Kind.MAZE || kind == Kind.PARTITIONS) && r.nextFloat() < th.lowShare()) height = LOW;
                else if (kind != Kind.MAZE && kind != Kind.PARALLEL_HALLS && r.nextFloat() < th.highShare()) height = HIGH;
            }
            if (lf == stock) { kind = Kind.STOCKROOMS; height = NORMAL; }
            if (wantPitfalls && !pitfallsChosen && kind != Kind.TALL_HALL && kind != Kind.STOCKROOMS && lf[2] - lf[0] >= 17 && lf[3] - lf[1] >= 17
                    && !(sx >= lf[0] - 2 && sx <= lf[2] + 2 && sz >= lf[1] - 2 && sz <= lf[3] + 2)) {
                pitfallsChosen = true;
                kind = Kind.PITFALLS;
                height = NORMAL;
            }
            District d = new District(lf[0], lf[1], lf[2], lf[3], kind, height, th.paper());
            int id = ds.size();
            ds.add(d);
            for (int x = d.x0(); x <= d.x1(); x++)
                for (int z = d.z0(); z <= d.z1(); z++) { did[x][z] = id; h[x][z] = height; }
        }
        addCorridors();
    }

    // ------------------------------------------------------------------ districts

    private void wall(int x, int z, District d) {
        if (x >= d.x0() && x <= d.x1() && z >= d.z0() && z <= d.z1()) t[x][z] = WALL;
    }

    private void open(int x, int z, District d) {
        if (x >= d.x0() && x <= d.x1() && z >= d.z0() && z <= d.z1()) t[x][z] = AIR;
    }

    /** A small doorway (1 wide, 3 or now and then 2 high) in an inner wall. */
    private void door(int x, int z) {
        t[x][z] = DOOR;
        dh[x][z] = r.nextFloat() < 0.25f ? 2 : 3;
        busy[x][z] = true;
    }

    private void build(int id) {
        District d = ds.get(id);
        switch (d.kind()) {
            case MAZE -> maze(d, r.nextFloat() < 0.6f ? 3 : 4);
            case PITFALLS -> maze(d, 5);              // wide corridors; the holes come later
            case PILLAR_HALL -> pillars(d, 3 + r.nextInt(3), r.nextFloat() < 0.3f ? 2 : 1, 0.94f);
            case TALL_HALL -> pillars(d, 6, 2, 1f);
            case PARALLEL_HALLS -> parallel(d);
            case OFFICES -> offices(d);
            case PARTITIONS -> partitions(d);
            case NESTED -> nested(d);
            case BIG_ROOM -> bigRoom(d);
            case CUBICLES -> cubicles(d);
            case ZIGZAG -> zigzag(d);
            case ATRIUM -> atrium(d);
            case STOCKROOMS -> offices(d, 5 + r.nextInt(2));          // small storerooms; stocked at the end, once every doorway is cut
            default -> { }
        }
    }

    /** A tight maze: corridors 2 (or 3) wide, walls one thick, with a few loops. */
    private void maze(District d, int p) {
        int w = d.x1() - d.x0() + 1, dep = d.z1() - d.z0() + 1;
        int nx = (w + 1) / p, nz = (dep + 1) / p;
        if (nx < 2 || nz < 2) { partitions(d); return; }
        for (int i = 0; i < nx - 1; i++) for (int z = d.z0(); z <= d.z1(); z++) wall(d.x0() + i * p + p - 1, z, d);
        for (int j = 0; j < nz - 1; j++) for (int x = d.x0(); x <= d.x1(); x++) wall(x, d.z0() + j * p + p - 1, d);
        boolean[][] seen = new boolean[nx][nz];
        ArrayDeque<int[]> stack = new ArrayDeque<>();
        int si = r.nextInt(nx), sj = r.nextInt(nz);
        stack.push(new int[]{si, sj});
        seen[si][sj] = true;
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!stack.isEmpty()) {
            int[] c = stack.peek();
            List<int[]> next = new ArrayList<>();
            for (int[] dd : dirs) {
                int ni = c[0] + dd[0], nj = c[1] + dd[1];
                if (ni >= 0 && nj >= 0 && ni < nx && nj < nz && !seen[ni][nj]) next.add(new int[]{ni, nj});
            }
            if (next.isEmpty()) { stack.pop(); continue; }
            int[] n = next.get(r.nextInt(next.size()));
            mazeOpen(d, p, nx, nz, c[0], c[1], n[0], n[1]);
            seen[n[0]][n[1]] = true;
            stack.push(n);
        }
        for (int i = 0; i < nx; i++)
            for (int j = 0; j < nz; j++) {
                if (i + 1 < nx && r.nextFloat() < 0.12f) mazeOpen(d, p, nx, nz, i, j, i + 1, j);
                if (j + 1 < nz && r.nextFloat() < 0.12f) mazeOpen(d, p, nx, nz, i, j, i, j + 1);
            }
    }

    private void mazeOpen(District d, int p, int nx, int nz, int ai, int aj, int bi, int bj) {
        if (ai == bi) {
            int j = Math.min(aj, bj), v = d.z0() + j * p + p - 1;
            int u0 = d.x0() + ai * p, u1 = ai == nx - 1 ? d.x1() : u0 + p - 2;
            for (int x = u0; x <= u1; x++) open(x, v, d);
        } else {
            int i = Math.min(ai, bi), u = d.x0() + i * p + p - 1;
            int v0 = d.z0() + aj * p, v1 = aj == nz - 1 ? d.z1() : v0 + p - 2;
            for (int z = v0; z <= v1; z++) open(u, z, d);
        }
    }

    /** A hall with a regular grid of square pillars; a few are missing. */
    private void pillars(District d, int spacing, int size, float keep) {
        for (int x = d.x0() + spacing - 1; x + size - 1 <= d.x1() - 2; x += spacing)
            for (int z = d.z0() + spacing - 1; z + size - 1 <= d.z1() - 2; z += spacing) {
                if (r.nextFloat() > keep) continue;
                for (int a = 0; a < size; a++) for (int b = 0; b < size; b++) wall(x + a, z + b, d);
            }
    }

    /** Long parallel corridors with gaps and doorways through the walls between them. */
    private void parallel(District d) {
        boolean alongX = d.x1() - d.x0() >= d.z1() - d.z0();
        int s = 3 + r.nextInt(3);
        int u0 = alongX ? d.x0() : d.z0(), u1 = alongX ? d.x1() : d.z1();
        int v0 = alongX ? d.z0() : d.x0(), v1 = alongX ? d.z1() : d.x1();
        for (int v = v0 + s - 1; v <= v1 - 2; v += s) {
            for (int u = u0; u <= u1; u++) {
                if (alongX) wall(u, v, d); else wall(v, u, d);
            }
            int u = u0 + 2 + r.nextInt(8);
            boolean any = false;
            while (u <= u1 - 1) {
                boolean asDoor = r.nextFloat() < 0.45f;
                int gw = asDoor ? 1 : 1 + r.nextInt(3);
                for (int k = 0; k < gw && u + k <= u1; k++) {
                    int x = alongX ? u + k : v, z = alongX ? v : u + k;
                    if (asDoor) door(x, z); else open(x, z, d);
                }
                any = true;
                u += 7 + r.nextInt(16);
            }
            if (!any) {
                int m = (u0 + u1) / 2;
                if (alongX) open(m, v, d); else open(v, m, d);
            }
        }
    }

    /** A grid of small rooms joined by doorways (a spanning tree of them, plus a few extra). */
    private void offices(District d) {
        offices(d, 4 + r.nextInt(4));
    }

    private void offices(District d, int rs) {
        int p = rs + 1;
        int w = d.x1() - d.x0() + 1, dep = d.z1() - d.z0() + 1;
        int nx = (w + 1) / p, nz = (dep + 1) / p;
        if (nx < 2 || nz < 2) { partitions(d); return; }
        for (int i = 0; i < nx - 1; i++) for (int z = d.z0(); z <= d.z1(); z++) wall(d.x0() + i * p + p - 1, z, d);
        for (int j = 0; j < nz - 1; j++) for (int x = d.x0(); x <= d.x1(); x++) wall(x, d.z0() + j * p + p - 1, d);
        boolean[][] seen = new boolean[nx][nz];
        ArrayDeque<int[]> stack = new ArrayDeque<>();
        stack.push(new int[]{0, 0});
        seen[0][0] = true;
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!stack.isEmpty()) {
            int[] c = stack.peek();
            List<int[]> next = new ArrayList<>();
            for (int[] dd : dirs) {
                int ni = c[0] + dd[0], nj = c[1] + dd[1];
                if (ni >= 0 && nj >= 0 && ni < nx && nj < nz && !seen[ni][nj]) next.add(new int[]{ni, nj});
            }
            if (next.isEmpty()) { stack.pop(); continue; }
            int[] n = next.get(r.nextInt(next.size()));
            officeDoor(d, p, nx, nz, c[0], c[1], n[0], n[1]);
            seen[n[0]][n[1]] = true;
            stack.push(n);
        }
        for (int i = 0; i < nx; i++)
            for (int j = 0; j < nz; j++) {
                if (i + 1 < nx && r.nextFloat() < 0.25f) officeDoor(d, p, nx, nz, i, j, i + 1, j);
                if (j + 1 < nz && r.nextFloat() < 0.25f) officeDoor(d, p, nx, nz, i, j, i, j + 1);
            }
    }

    private void officeDoor(District d, int p, int nx, int nz, int ai, int aj, int bi, int bj) {
        if (ai == bi) {
            int j = Math.min(aj, bj), v = d.z0() + j * p + p - 1;
            int u0 = d.x0() + ai * p, u1 = ai == nx - 1 ? d.x1() : u0 + p - 2;
            door(u0 + 1 + r.nextInt(Math.max(1, u1 - u0 - 1)), v);
        } else {
            int i = Math.min(ai, bi), u = d.x0() + i * p + p - 1;
            int v0 = d.z0() + aj * p, v1 = aj == nz - 1 ? d.z1() : v0 + p - 2;
            door(u, v0 + 1 + r.nextInt(Math.max(1, v1 - v0 - 1)));
        }
    }

    /**
     * A cubicle farm: back-to-back rows of cubicles, three by three, with partitions two blocks
     * high (wallpaper, under the room's full ceiling), each open onto an aisle two wide.
     */
    private void cubicles(District d) {
        int x0 = d.x0() + 1, x1 = d.x1() - 1, z0 = d.z0() + 1, z1 = d.z1() - 1;
        for (int z = z0; z + 6 <= z1; z += 9) {                         // a group: a row, a spine, a row, then an aisle
            for (int x = x0; x <= x1; x++) {
                int along = (x - x0) % 4;
                for (int k = 0; k < 7; k++) {
                    int zz = z + k;
                    boolean spine = k == 3, divider = along == 3 && k != 3;
                    if ((spine || divider) && !busy[x][zz] && t[x][zz] == AIR && x < x1)
                        for (int dy = 1; dy <= 2; dy++) L.extras.add(new int[]{x, dy, zz, BackroomsGenerator.K_WALL, -1});
                }
            }
        }
    }

    /**
     * Zigzag halls: walls two thick running diagonally across the district in stair steps, four
     * blocks apart, so the halls between them zigzag along; gaps here and there join them up.
     */
    private void zigzag(District d) {
        int p = 6;
        boolean flip = r.nextBoolean();
        for (int x = d.x0(); x <= d.x1(); x++)
            for (int z = d.z0(); z <= d.z1(); z++) {
                int u = flip ? (x - d.x0()) + (z - d.z0()) : (x - d.x0()) - (z - d.z0()) + 1000 * p;
                if (u % p < 2) wall(x, z, d);
            }
        // gaps through each diagonal wall, every so often, and along the edges
        for (int x = d.x0(); x <= d.x1(); x++)
            for (int z = d.z0(); z <= d.z1(); z++) {
                if (t[x][z] != WALL) continue;
                int along = flip ? x - z : x + z;
                if (Math.floorMod(along * 7 + (flip ? x : z) * 0, 13) < 2 && r.nextFloat() < 0.8f) open(x, z, d);
            }
    }

    /**
     * An atrium: a great open room whose middle rises high (seven or twelve blocks), ringed by a
     * colonnade of square pillars, with a normal-height ceiling over the walk round the edge.
     */
    private void atrium(District d) {
        int m = 4;                                                        // the walk round the edge
        int cx0 = d.x0() + m, cx1 = d.x1() - m, cz0 = d.z0() + m, cz1 = d.z1() - m;
        if (cx1 - cx0 < 4 || cz1 - cz0 < 4) { bigRoom(d); return; }
        int high = r.nextFloat() < 0.5f ? HIGH : TALL;
        for (int x = cx0; x <= cx1; x++) for (int z = cz0; z <= cz1; z++) h[x][z] = high;
        for (int x = d.x0(); x <= d.x1(); x++)
            for (int z = d.z0(); z <= d.z1(); z++) if (x < cx0 || x > cx1 || z < cz0 || z > cz1) h[x][z] = NORMAL;
        // the colonnade: pillars on the edge of the high middle, every third block
        for (int x = cx0; x <= cx1; x += 3) { wall(x, cz0, d); wall(x, cz1, d); }
        for (int z = cz0; z <= cz1; z += 3) { wall(cx0, z, d); wall(cx1, z, d); }
    }

    /**
     * Stock the stockrooms, once every doorway has been cut: steel shelving units against the
     * walls (two wide, two high, crammed), and taped-up supply boxes, never in front of a door.
     */
    private void stock() {
        for (District d : ds) {
            if (d.kind() != Kind.STOCKROOMS) continue;
            for (int x = d.x0(); x <= d.x1(); x++)
                for (int z = d.z0(); z <= d.z1(); z++) {
                    if (t[x][z] != AIR || busy[x][z] || nearDoor(x, z) || L.ceil[x][z] < 3 || taken(x, z)) continue;
                    Direction out = null;
                    for (Direction dir : Direction.Plane.HORIZONTAL) {
                        int wx = x - dir.getStepX(), wz = z - dir.getStepZ();
                        if (t[wx][wz] == WALL) { out = dir; break; }
                    }
                    float roll = r.nextFloat();
                    if (out != null && roll < 0.45f) {                  // a shelving unit, if there's room for its other half
                        Direction right = out.getCounterClockWise();
                        int x2 = x + right.getStepX(), z2 = z + right.getStepZ();
                        if (x2 < d.x0() || x2 > d.x1() || z2 < d.z0() || z2 > d.z1() || t[x2][z2] != AIR || busy[x2][z2] || nearDoor(x2, z2) || taken(x2, z2)
                                || t[x2 - out.getStepX()][z2 - out.getStepZ()] != WALL || L.ceil[x2][z2] < 3) continue;
                        int load = r.nextFloat() < 0.6f ? 2 : 1;
                        for (int part = 0; part < 4; part++) {
                            int px = part % 2 == 0 ? x : x2, pz = part % 2 == 0 ? z : z2;
                            L.extras.add(new int[]{px, 1 + part / 2, pz, BackroomsGenerator.K_SHELVING, out.ordinal(), part, load});
                        }
                    } else if (out != null && roll < 0.5f) {             // a box against the wall: a few per room
                        L.extras.add(new int[]{x, 1, z, BackroomsGenerator.K_BOX, Direction.Plane.HORIZONTAL.getRandomDirection(r).ordinal()});
                        L.supplyBoxes++;
                    }
                }
        }
    }

    private boolean nearDoor(int x, int z) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                if (inside(x + dx, z + dz) && t[x + dx][z + dz] == DOOR) return true;
        return false;
    }

    private boolean taken(int x, int z) {
        for (int[] e : L.extras) if (e[0] == x && e[2] == z) return true;
        return false;
    }

    /** Open floor broken up by stray walls, L-shapes, T-shapes and the odd little closet. */
    private void partitions(District d) {
        int w = d.x1() - d.x0() + 1, dep = d.z1() - d.z0() + 1;
        int n = Math.max(2, w * dep / 38);
        for (int k = 0; k < n; k++) {
            int x = d.x0() + r.nextInt(w), z = d.z0() + r.nextInt(dep);
            int kind = r.nextInt(10);
            Direction a = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            if (kind < 5) line(d, x, z, a, between(3, 9));
            else if (kind < 8) {
                int len = between(3, 7);
                line(d, x, z, a, len);
                line(d, x + a.getStepX() * (len - 1), z + a.getStepZ() * (len - 1), r.nextBoolean() ? a.getClockWise() : a.getCounterClockWise(), between(3, 6));
            } else if (kind == 8) {
                int bw = between(2, 4), bd = between(2, 4);
                for (int i = -1; i <= bw; i++) { wall(x + i, z - 1, d); wall(x + i, z + bd, d); }
                for (int j = -1; j <= bd; j++) { wall(x - 1, z + j, d); wall(x + bw, z + j, d); }
                for (int i = 0; i < bw; i++) for (int j = 0; j < bd; j++) open(x + i, z + j, d);
                int dx = x + r.nextInt(bw), dz = z + bd;
                if (dx >= d.x0() && dx <= d.x1() && dz <= d.z1()) door(dx, dz);
            } else {
                int len = between(4, 8);
                line(d, x, z, a, len);
                int m = len / 2;
                line(d, x + a.getStepX() * m, z + a.getStepZ() * m, a.getClockWise(), between(2, 5));
            }
        }
        if (r.nextFloat() < 0.3f) feature(d);
    }

    private void line(District d, int x, int z, Direction dir, int len) {
        for (int k = 0; k < len; k++) wall(x + dir.getStepX() * k, z + dir.getStepZ() * k, d);
    }

    /** Rooms within rooms: concentric walls two blocks apart, each with a doorway or two. */
    private void nested(District d) {
        for (int o = 2; d.x1() - d.x0() - 2 * o >= 4 && d.z1() - d.z0() - 2 * o >= 4; o += 3) {
            int x0 = d.x0() + o, x1 = d.x1() - o, z0 = d.z0() + o, z1 = d.z1() - o;
            for (int x = x0; x <= x1; x++) { wall(x, z0, d); wall(x, z1, d); }
            for (int z = z0; z <= z1; z++) { wall(x0, z, d); wall(x1, z, d); }
            int doors = 1 + (r.nextFloat() < 0.4f ? 1 : 0);
            for (int k = 0; k < doors; k++) {
                switch (r.nextInt(4)) {
                    case 0 -> door(between(x0 + 1, x1 - 1), z0);
                    case 1 -> door(between(x0 + 1, x1 - 1), z1);
                    case 2 -> door(x0, between(z0 + 1, z1 - 1));
                    default -> door(x1, between(z0 + 1, z1 - 1));
                }
            }
        }
    }

    /** A big open room: a few stray pillars, maybe something odd in it. */
    private void bigRoom(District d) {
        for (int k = between(0, 4); k > 0; k--) {
            int x = between(d.x0() + 2, d.x1() - 3), z = between(d.z0() + 2, d.z1() - 3);
            int s = r.nextFloat() < 0.4f ? 2 : 1;
            for (int a = 0; a < s; a++) for (int b = 0; b < s; b++) wall(x + a, z + b, d);
        }
        if (r.nextFloat() < 0.6f) feature(d);
    }

    /** Stairs that lead into the ceiling, a raised carpet platform, or a run of half wall. */
    private void feature(District d) {
        for (int attempt = 0; attempt < 20; attempt++) {
            int x = between(d.x0() + 1, d.x1() - 5), z = between(d.z0() + 1, d.z1() - 5);
            Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            int kind = r.nextInt(3);
            List<int[]> cells = new ArrayList<>();
            int len = kind == 0 ? 3 : kind == 1 ? 4 : between(3, 6);
            int wid = kind == 1 ? between(3, 4) : 1;
            for (int k = 0; k < len; k++)
                for (int q = 0; q < wid; q++)
                    cells.add(new int[]{x + dir.getStepX() * k + dir.getClockWise().getStepX() * q,
                            z + dir.getStepZ() * k + dir.getClockWise().getStepZ() * q});
            boolean ok = true;
            for (int[] c : cells) ok &= inside(c[0], c[1]) && t[c[0]][c[1]] == AIR && !busy[c[0]][c[1]] && h[c[0]][c[1]] >= NORMAL;
            if (!ok) continue;
            for (int k = 0; k < cells.size(); k++) {
                int[] c = cells.get(k);
                busy[c[0]][c[1]] = true;
                switch (kind) {
                    case 0 -> {   // stairs to nowhere
                        for (int dy = 1; dy <= k; dy++) L.extras.add(new int[]{c[0], dy, c[1], BackroomsGenerator.K_CARPET, -1});
                        L.extras.add(new int[]{c[0], k + 1, c[1], BackroomsGenerator.K_STAIRS, dir.ordinal()});
                    }
                    case 1 -> L.extras.add(new int[]{c[0], 1, c[1], BackroomsGenerator.K_SLAB, -1});
                    default -> L.extras.add(new int[]{c[0], 1, c[1], BackroomsGenerator.K_WALL, -1});
                }
            }
            return;
        }
    }

    // ------------------------------------------------------------------ joining up

    /** Doorways through the walls between neighbouring districts (and into the hallways). */
    private void doorsBetweenDistricts() {
        Map<Long, List<int[]>> cand = new HashMap<>();
        for (int x = 1; x < S - 1; x++)
            for (int z = 1; z < S - 1; z++) {
                if (t[x][z] != WALL) continue;
                for (int axis = 0; axis < 2; axis++) {
                    int ax = axis == 0 ? x - 1 : x, az = axis == 0 ? z : z - 1;
                    int bx = axis == 0 ? x + 1 : x, bz = axis == 0 ? z : z + 1;
                    if (t[ax][az] != AIR || t[bx][bz] != AIR) continue;
                    int da = did[ax][az], db = did[bx][bz];
                    if (da < 0 || db < 0 || da == db) continue;
                    // a straight stretch of wall: the blocks either side along it are wall too
                    int px = axis == 0 ? x : x - 1, pz = axis == 0 ? z - 1 : z, qx = axis == 0 ? x : x + 1, qz = axis == 0 ? z + 1 : z;
                    if (t[px][pz] != WALL || t[qx][qz] != WALL) continue;
                    long key = (long) Math.min(da, db) << 32 | Math.max(da, db);
                    cand.computeIfAbsent(key, k -> new ArrayList<>()).add(new int[]{x, z, axis});
                }
            }
        for (List<int[]> list : cand.values()) {
            java.util.Collections.shuffle(list, new java.util.Random(r.nextLong()));
            int[] c0 = list.getFirst();
            int pa = did[c0[2] == 0 ? c0[0] - 1 : c0[0]][c0[2] == 0 ? c0[1] : c0[1] - 1];
            int pb = did[c0[2] == 0 ? c0[0] + 1 : c0[0]][c0[2] == 0 ? c0[1] : c0[1] + 1];
            boolean viaHall = ds.get(pa).kind() == Kind.HALLWAY || ds.get(pb).kind() == Kind.HALLWAY;
            // rooms open onto hallways; straight from room to room only now and then
            int want = viaHall ? Math.min(4, 1 + list.size() / 25) : (r.nextFloat() < 0.35f ? 1 : 0);
            List<int[]> made = new ArrayList<>();
            for (int[] c : list) {
                if (made.size() >= want) break;
                if (made.stream().anyMatch(m -> Math.abs(m[0] - c[0]) + Math.abs(m[1] - c[1]) < 6)) continue;
                int ax = c[2] == 0 ? c[0] - 1 : c[0], az = c[2] == 0 ? c[1] : c[1] - 1;
                int bx = c[2] == 0 ? c[0] + 1 : c[0], bz = c[2] == 0 ? c[1] : c[1] + 1;
                int lo = Math.max(LOW, Math.min(head(ax, az), head(bx, bz)));
                int stepX = c[2] == 0 ? 0 : 1, stepZ = c[2] == 0 ? 1 : 0;
                Direction along = c[2] == 0 ? Direction.SOUTH : Direction.EAST;
                if (r.nextFloat() < 0.06f) {
                    // rarely: a wide opening; where there's room, a big round arch 4 wide
                    boolean arch = lo >= 4 && straightRun(c[0], c[1], stepX, stepZ, 4);
                    for (int k = 0; k < 4; k++) {
                        int x = c[0] + stepX * k, z = c[1] + stepZ * k;
                        if (!inside(x, z) || t[x][z] != WALL) break;
                        t[x][z] = DOOR;
                        busy[x][z] = true;
                        boolean outer = k == 0 || k == 3;
                        dh[x][z] = arch ? (outer ? lo - 2 : lo - 1) : lo;
                        if (!arch) continue;
                        Direction f = k < 2 ? along : along.getOpposite();
                        if (outer) {
                            L.arches.add(new int[]{x, lo - 1, z, ArchBlock.Shape.BASE.ordinal(), f.ordinal()});
                            L.arches.add(new int[]{x, lo, z, ArchBlock.Shape.HAUNCH.ordinal(), f.ordinal()});
                        } else {
                            L.arches.add(new int[]{x, lo, z, ArchBlock.Shape.TOP.ordinal(), f.ordinal()});
                        }
                    }
                } else if (viaHall && lo >= 4 && r.nextFloat() < 0.18f && straightRun(c[0], c[1], stepX, stepZ, 2)) {
                    // a round-topped doorway, 2 wide, off a hallway
                    for (int k = 0; k < 2; k++) {
                        int x = c[0] + stepX * k, z = c[1] + stepZ * k;
                        t[x][z] = DOOR;
                        busy[x][z] = true;
                        dh[x][z] = Math.min(3, lo - 1);
                        Direction f = k == 0 ? along : along.getOpposite();
                        L.arches.add(new int[]{x, dh[x][z] + 1, z, ArchBlock.Shape.CORNER.ordinal(), f.ordinal()});
                    }
                } else {
                    door(c[0], c[1]);
                    dh[c[0]][c[1]] = Math.min(dh[c[0]][c[1]], lo);
                    if (r.nextFloat() < 0.15f) {   // now and then two wide
                        int x = c[0] + (c[2] == 0 ? 0 : 1), z = c[1] + (c[2] == 0 ? 1 : 0);
                        int ox = x + (c[2] == 0 ? 0 : 1), oz = z + (c[2] == 0 ? 1 : 0);
                        int sax = c[2] == 0 ? x - 1 : x, saz = c[2] == 0 ? z : z - 1, sbx = c[2] == 0 ? x + 1 : x, sbz = c[2] == 0 ? z : z + 1;
                        if (inside(ox, oz) && t[x][z] == WALL && t[ox][oz] == WALL && t[sax][saz] == AIR && t[sbx][sbz] == AIR) {
                            t[x][z] = DOOR;
                            dh[x][z] = dh[c[0]][c[1]];
                            busy[x][z] = true;
                        }
                    }
                }
                made.add(c);
            }
        }
    }

    /** {@code n} wall columns in a row from (x, z), open on both sides, with wall at both ends to spring from. */
    private boolean straightRun(int x, int z, int stepX, int stepZ, int n) {
        int sideX = stepZ, sideZ = stepX;           // perpendicular to the run
        for (int k = -1; k <= n; k++) {
            int cx = x + stepX * k, cz = z + stepZ * k;
            if (!inside(cx, cz) || t[cx][cz] != WALL) return false;
            if (k < 0 || k >= n) continue;
            if (!inside(cx - sideX, cz - sideZ) || !inside(cx + sideX, cz + sideZ)) return false;
            if (t[cx - sideX][cz - sideZ] != AIR || t[cx + sideX][cz + sideZ] != AIR) return false;
        }
        return true;
    }

    private void clearSpawn() {
        if (sx < 0) return;
        int height = did[sx][sz] >= 0 ? ds.get(did[sx][sz]).height() : NORMAL;
        int id = did[sx][sz];
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++) {
                int x = sx + dx, z = sz + dz;
                if (!inside(x, z)) continue;
                if (t[x][z] == WALL) {
                    t[x][z] = AIR;
                    h[x][z] = Math.max(h[x][z], height);
                    if (did[x][z] < 0) did[x][z] = id;
                }
                if (t[x][z] == DOOR) { t[x][z] = AIR; h[x][z] = Math.max(h[x][z], Math.max(dh[x][z], LOW)); }
                busy[x][z] = true;
            }
        L.extras.removeIf(e -> Math.abs(e[0] - sx) <= 2 && Math.abs(e[2] - sz) <= 2);
    }

    /** Headroom of an open column: a doorway's own height, or the room's. */
    private int head(int x, int z) {
        return t[x][z] == DOOR ? dh[x][z] : t[x][z] == AIR ? h[x][z] : 0;
    }

    private boolean walkable(int x, int z) {
        return t[x][z] == AIR ? h[x][z] >= 2 : t[x][z] == DOOR && dh[x][z] >= 2;
    }

    /**
     * Everything must be reachable on foot from the start: wherever a wall separates the
     * reached part from somewhere not yet reached, cut a doorway (preferring straight
     * walls) and carry on; whatever is still cut off at the end is filled in.
     */
    private void connect() {
        int[] start = startPoint();
        boolean[][] seen = new boolean[S][S];
        ArrayDeque<int[]> q = new ArrayDeque<>();
        seen[start[0]][start[1]] = true;
        q.add(start);
        flood(seen, q);
        for (int guard = 0; guard < 5000; guard++) {
            List<int[]> straight = new ArrayList<>(), any = new ArrayList<>();
            for (int x = 1; x < S - 1; x++)
                for (int z = 1; z < S - 1; z++) {
                    if (t[x][z] != WALL) continue;
                    for (int axis = 0; axis < 2; axis++) {
                        int ax = axis == 0 ? x - 1 : x, az = axis == 0 ? z : z - 1;
                        int bx = axis == 0 ? x + 1 : x, bz = axis == 0 ? z : z + 1;
                        if (!walkable(ax, az) || !walkable(bx, bz) || seen[ax][az] == seen[bx][bz]) continue;
                        int px = axis == 0 ? x : x - 1, pz = axis == 0 ? z - 1 : z, qx = axis == 0 ? x : x + 1, qz = axis == 0 ? z + 1 : z;
                        int[] c = {x, z, ax, az, bx, bz};
                        if (t[px][pz] == WALL && t[qx][qz] == WALL) straight.add(c); else any.add(c);
                    }
                }
            List<int[]> pool = straight.isEmpty() ? any : straight;
            if (pool.isEmpty()) break;
            int[] c = pool.get(r.nextInt(pool.size()));
            door(c[0], c[1]);
            dh[c[0]][c[1]] = Math.max(LOW, Math.min(dh[c[0]][c[1]], Math.min(head(c[2], c[3]), head(c[4], c[5]))));
            seen[c[0]][c[1]] = true;
            q.add(new int[]{c[0], c[1]});
            flood(seen, q);
        }
        // sealed pockets nobody can reach are filled in
        for (int x = 1; x < S - 1; x++)
            for (int z = 1; z < S - 1; z++)
                if (t[x][z] != WALL && !seen[x][z]) t[x][z] = WALL;
        L.extras.removeIf(e -> t[e[0]][e[2]] == WALL);
    }

    private int[] startPoint() {
        if (sx >= 0) return new int[]{sx, sz};
        if (!L.hallways.isEmpty()) {
            int[] hw = L.hallways.getFirst();
            int a = (hw[1] + hw[2]) / 2;
            return hw[0] == 0 ? new int[]{a, hw[3]} : new int[]{hw[3], a};
        }
        for (int x = S / 2; x < S - 1; x++) if (walkable(x, S / 2)) return new int[]{x, S / 2};
        return new int[]{S / 2, S / 2};
    }

    private void flood(boolean[][] seen, ArrayDeque<int[]> q) {
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int x = c[0] + d.getStepX(), z = c[1] + d.getStepZ();
                if (!inside(x, z) || seen[x][z] || !walkable(x, z)) continue;
                seen[x][z] = true;
                q.add(new int[]{x, z});
            }
        }
    }

    // ------------------------------------------------------------------ the pitfalls

    /**
     * Holes in the floor of the Pitfalls district: single blocks, 1x2s and 2x2s. Every hole
     * keeps a full ring of floor around it, so none can cut a route off; they just make
     * you watch your step.
     */
    private void pitfalls() {
        for (int id = 0; id < ds.size(); id++) {
            District d = ds.get(id);
            if (d.kind() != Kind.PITFALLS) continue;
            int area = (d.x1() - d.x0() + 1) * (d.z1() - d.z0() + 1), want = area / 22;
            for (int tries = 0, made = 0; tries < want * 30 && made < want; tries++) {
                int w = r.nextFloat() < 0.6f ? 1 : 2, dep = w == 1 && r.nextFloat() < 0.4f ? 2 : w;
                if (r.nextBoolean()) { int tmp = w; w = dep; dep = tmp; }
                int x0 = between(d.x0() + 1, d.x1() - w), z0 = between(d.z0() + 1, d.z1() - dep);
                boolean ok = true;
                for (int x = x0 - 1; x <= x0 + w && ok; x++)
                    for (int z = z0 - 1; z <= z0 + dep && ok; z++)
                        ok = inside(x, z) && t[x][z] == AIR && did[x][z] == id && !busy[x][z] && !L.pit[x][z]
                                && (x < x0 || x >= x0 + w || z < z0 || z >= z0 + dep || !ringOfAnother(x, z));
                if (!ok) continue;
                for (int x = x0; x < x0 + w; x++) for (int z = z0; z < z0 + dep; z++) L.pit[x][z] = true;
                made++;
            }
        }
        L.extras.removeIf(e -> L.pit[e[0]][e[2]]);
    }

    /** Whether a cell is next to an existing hole (its ring must stay floor). */
    private boolean ringOfAnother(int x, int z) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dz = -1; dz <= 1; dz++)
                if (inside(x + dx, z + dz) && L.pit[x + dx][z + dz]) return true;
        return false;
    }

    // ------------------------------------------------------------------ output

    private void finish() {
        for (int x = 0; x < S; x++)
            for (int z = 0; z < S; z++) {
                int max = 0;
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++) {
                        int nx = x + dx, nz = z + dz;
                        if (nx < 0 || nz < 0 || nx >= S || nz >= S || t[nx][nz] != AIR) continue;
                        max = Math.max(max, h[nx][nz]);
                    }
                switch (t[x][z]) {
                    case AIR -> { L.ceil[x][z] = h[x][z]; L.airTop[x][z] = h[x][z]; }
                    case DOOR -> {   // never taller than the rooms either side of it
                        int a = Math.min(dh[x][z], Math.max(LOW, max));
                        L.ceil[x][z] = Math.max(max, a);
                        L.airTop[x][z] = a;
                    }
                    default -> { L.ceil[x][z] = max > 0 ? max : NORMAL; L.airTop[x][z] = 0; }
                }
            }
        lights();
        L.districts.addAll(ds);
        // wallpaper: each district its own (from its theme); a wall takes a neighbouring district's
        for (int x = 0; x < S; x++)
            for (int z = 0; z < S; z++) {
                int id = did[x][z];
                if (id < 0)
                    for (int dx = -1; dx <= 1 && id < 0; dx++)
                        for (int dz = -1; dz <= 1 && id < 0; dz++) {
                            int nx = x + dx, nz = z + dz;
                            if (nx >= 0 && nz >= 0 && nx < S && nz < S && did[nx][nz] >= 0) id = did[nx][nz];
                        }
                L.paper[x][z] = id >= 0 ? ds.get(id).paper() : themeAt(x, z).paper();
            }
    }

    /** Ceiling lights in a regular grid per district; some districts are dim. */
    private void lights() {
        for (District d : ds) {
            int sp = d.kind() == Kind.TALL_HALL ? 6 : d.kind() == Kind.HALLWAY ? 4 : 4 + r.nextInt(3);
            int ox = r.nextInt(sp), oz = r.nextInt(sp);
            boolean dim = d.kind() == Kind.PITFALLS
                    || (d.kind() != Kind.HALLWAY && r.nextFloat() < themeAt((d.x0() + d.x1()) / 2, (d.z0() + d.z1()) / 2).darkShare());
            int id = ds.indexOf(d);
            for (int x = d.x0(); x <= d.x1(); x++)
                for (int z = d.z0(); z <= d.z1(); z++) {
                    if (t[x][z] != AIR || did[x][z] != id) continue;
                    boolean onGrid = d.kind() == Kind.HALLWAY
                            ? (d.x1() - d.x0() > d.z1() - d.z0() ? (x - d.x0()) % sp == ox && z == (d.z0() + d.z1()) / 2
                                                                   : (z - d.z0()) % sp == oz && x == (d.x0() + d.x1()) / 2)
                            : (x - d.x0()) % sp == ox && (z - d.z0()) % sp == oz;
                    if (!onGrid || (dim && r.nextFloat() < 0.7f)) continue;
                    L.light[x][z] = r.nextFloat() < 0.08f ? 2 : 1;
                }
        }
        if (sx >= 0) L.light[sx][sz] = 1;
    }
}
