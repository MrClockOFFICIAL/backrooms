package net.lal.backrooms.pools;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.pools.DeckLayout.Raw;
import net.lal.backrooms.pools.PoolMaze.Run;
import net.lal.backrooms.pools.PoolMaze.Space;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import static net.lal.backrooms.pools.DeckLayout.D;

/**
 * The maze's own spaces in columns [22 Dec]: the special stretches of passage, the small enclosed rooms, and the twenty one-of-a-kind areas. A room is worked out in its own
 * terms, u along its long way and v across. Inner walls stand on the lines between nodes (every fourth column), so a doorway never opens onto one.
 */
final class MazeKinds {
    private MazeKinds() {}

    /** The floor tile of the dark areas below the main floor. */
    static final int M = D - 12;
    /** The bottom of the pool the Diving Bell is in. */
    static final int BELL = D - 14;

    /** A little maze inside a room: which of its cells are joined. */
    static final class Grid {
        final int w, d;
        private final boolean[] east, south;

        Grid(int w, int d, long seed, double loose) {
            this.w = w;
            this.d = d;
            east = new boolean[w * d];
            south = new boolean[w * d];
            Random r = new Random(seed ^ 0x6D617A65L);
            boolean[] seen = new boolean[w * d];
            List<int[]> path = new ArrayList<>();
            path.add(new int[]{r.nextInt(w), r.nextInt(d)});
            seen[path.get(0)[0] * d + path.get(0)[1]] = true;
            while (!path.isEmpty()) {
                int[] p = path.getLast();
                List<int[]> next = new ArrayList<>();
                for (int k = 0; k < 4; k++) {
                    int a = p[0] + PoolMaze.DX[k], b = p[1] + PoolMaze.DZ[k];
                    if (a >= 0 && b >= 0 && a < w && b < d && !seen[a * d + b]) next.add(new int[]{a, b});
                }
                if (next.isEmpty()) {
                    path.removeLast();
                    continue;
                }
                int[] q = next.get(r.nextInt(next.size()));
                seen[q[0] * d + q[1]] = true;
                if (q[0] != p[0]) east[Math.min(p[0], q[0]) * d + p[1]] = true;
                else south[p[0] * d + Math.min(p[1], q[1])] = true;
                path.add(q);
            }
            for (int k = 0; k < w * d; k++) {
                if (k / d < w - 1 && r.nextDouble() < loose) east[k] = true;
                if (k % d < d - 1 && r.nextDouble() < loose) south[k] = true;
            }
        }

        boolean east(int a, int b) {
            return a >= 0 && b >= 0 && a < w - 1 && b < d && east[a * d + b];
        }

        boolean south(int a, int b) {
            return a >= 0 && b >= 0 && a < w && b < d - 1 && south[a * d + b];
        }

        /** Whether a column on a line between cells is part of a way through (middle: only its middle column). */
        boolean gap(int u, int v, boolean middle) {
            boolean pu = (u & 3) == 3, pv = (v & 3) == 3;
            if (pu && pv) return false;
            if (pu) return east(u >> 2, v >> 2) && (!middle || (v & 3) == 1);
            return !pv || south(u >> 2, v >> 2) && (!middle || (u & 3) == 1);
        }
    }

    private static BlockState dark() {
        return BackroomsMod.DARK_POOL_TILE.defaultBlockState();
    }

    private static BlockState pool() {
        return PoolStyle.POOL_FLOOR.defaultBlockState();
    }

    private static void lamp(Raw r, int down) {
        r.cm = MazeRooms.light(3);
        r.glow = down;
    }

    // ------------------------------------------------------------------ stretches of passage

    /** How far a column is along a stretch, the way it leads. */
    static int along(Run q, int lx, int lz) {
        int i = q.alongX() ? lx - q.a() * 4 : lz - q.b() * 4;
        return q.flip() ? q.n() * 4 - 1 - i : i;
    }

    /** The headroom of a low stretch: two high, or one and a half. */
    static boolean crouch(Run q) {
        return Math.floorMod(q.a() * 7 + q.b() * 13, 10) < 3;
    }

    static void run(Run q, int lx, int lz, Raw r) {
        int len = q.n() * 4, i = q.alongX() ? lx - q.a() * 4 : lz - q.b() * 4, t = (q.alongX() ? lz : lx) & 3, in = Math.min(i, len - 1 - i);     // (t: 1 to 3 across; in: from the nearer end)
        boolean odd = Math.floorMod(q.a() * 3 + q.b() * 5, 2) == 1;
        r.built = true;
        switch (q.way()) {
            case LOW -> {
                r.built = false;
                if (crouch(q)) r.ceil = D + (in >= 2 ? 2 : 3);                                 // (with slabs under the ceiling)
                else if (odd && in > 0) {                                                    // a few inches of water
                    r.floor = D - 2;
                    r.water = D - 1;
                    r.fm = pool();
                    r.ceil = D + (in < 2 ? 2 : 1);                                         // (head room to step down into it)
                } else r.ceil = D + 2;
            }
            case CULVERT -> {
                if (in < 1) return;                                                         // (three blocks of open water first: a swimmer needs a run at it)
                r.floor = D - 3;
                r.water = D - 1;
                r.fm = r.wm = r.cm = dark();
                if (in >= 4) r.ceil = D - 1;
                else {
                    r.wm = r.cm = null;
                    if (in == 2 && t == 2) lamp(r, 1);
                }
            }
            case SWIM -> {
                if (in < 1) return;
                r.floor = D - 6;
                r.water = D - 1;
                r.fm = r.wm = dark();
                if (in >= 4) {
                    r.cm = dark();
                    boolean air = Math.floorMod(q.a() * 11 + q.b() * 17, 5) != 0 && Math.abs(i - len / 2) <= 1;
                    r.ceil = air ? D + 2 : D - 3;
                    if (t == 2 && (i - 5) % 5 == 0) r.fm = PoolBlocks.BLUE_GLOW.defaultBlockState();
                } else {
                    r.wm = null;
                    if (in == 2 && t == 2) {
                        lamp(r, 1);
                        r.fm = PoolBlocks.BLUE_GLOW.defaultBlockState();
                    }
                }
            }
            case CATWALK -> {                                                                // behind the walls: bare concrete, a channel, a grating down the middle
                r.fm = r.cm = r.wm = PoolProps.BARE.defaultBlockState();
                if (in == 1 && t != 2) {
                    r.floor = D - 2;
                    r.built = false;
                } else if (in >= 1) {
                    r.floor = D - 3;
                    r.water = D - 2;
                    r.built = false;
                }
                if (t == 2 && i % 8 == 4) lamp(r, 1);
            }
            case STAIRS -> {                                                                 // up three and down again, or down and up
                int h = Math.min(in, 3);
                r.built = false;
                r.floor = D - 1 + (odd ? h : -h);
                r.ceil = r.floor + 5;
                if (t == 2 && i == len / 2) lamp(r, 1);
            }
            case DROP -> {                                                                   // up a stair to a ledge, and off it into deep water: too high to climb back
                int k = q.flip() ? len - 1 - i : i;
                r.ceil = D + 6;
                if (k <= 5) {
                    r.built = false;
                    r.floor = D - 1 + Math.min(k, 3);
                    r.ceil = Math.min(D + 6, r.floor + 5);
                    if (k == 5) r.fm = PoolStyle.COPING.defaultBlockState();
                } else if (k <= 8) {
                    r.floor = D - 5;
                    r.water = D - 1;
                    r.fm = dark();
                    if (k == 7 && t == 2) {
                        lamp(r, 2);
                        r.fm = PoolBlocks.BLUE_GLOW.defaultBlockState();
                    }
                }
            }
            case SHUT -> {                                                                   // a door that opens from one side
                if (i != 4) return;
                if (t != 2) MazeRooms.solid(r);
                else r.ceil = D + 2;
            }
        }
    }

    // ------------------------------------------------------------------ rooms

    static void room(MazeRooms m, Space s, int u, int v, int L, int W, Raw r) {
        int e = 1 + Math.min(Math.min(u, L - 1 - u), Math.min(v, W - 1 - v));
        boolean mid = u == L / 2 && v == W / 2, spot = u % 8 == 5 && (W < 8 ? v == W / 2 : v % 8 == 5), line = (u & 3) == 3 || (v & 3) == 3;
        MazeRooms.deck(r, D + 3);
        switch (s.kind) {
            case SHOWERS -> {
                if ((u & 3) == 3 && (v < 2 || v > W - 3)) MazeRooms.solid(r);
                else if (v == W / 2 && u == 1) r.fm = PoolBlocks.DRAIN.defaultBlockState();
                r.wm = r.solid ? null : PoolStyle.MINT.defaultBlockState();
                if (spot || mid) lamp(r, 1);
            }
            case LOCKERS -> {
                if (u % 4 == 1 && v % 4 == 1 && (u / 4 + v / 4) % 2 == 0) lamp(r, 1);
            }
            case CUBICLES -> {
                Grid g = m.grid(s, (L + 1) / 4, (W + 1) / 4, 0.25);
                r.wm = PoolStyle.CREAM.defaultBlockState();
                if (line && !g.gap(u, v, true)) MazeRooms.solid(r);
                else if (line) r.ceil = D + 2;
                else if (u % 4 == 1 && v % 4 == 1 && (u / 4 * 3 + v / 4) % 3 != 1) lamp(r, 1);
            }
            case STAIRWELL -> {                                                             // two flights side by side: one up and over, one down and under
                int h = Math.clamp(Math.min(u - 1, L - 2 - u), 0, 4);
                if (v == 3 && h > 0) MazeRooms.solid(r);
                else {
                    r.floor = D - 1 + (v < 3 == ((s.salt & 2) == 0) ? h : -h);
                    r.ceil = h == 0 ? D + 4 : r.floor + 5;
                }
                if (mid || u == L / 2 && (v == 1 || v == 5)) lamp(r, 1);
            }
            case PUMPS -> {
                bare(r);
                r.ceil = D + 4;
                if (spot || mid) lamp(r, 1);
            }
            case LOCKER_LABYRINTH -> {
                r.ceil = D + 4;
                if ((u & 3) == 1 && (v & 3) == 1 && (u / 4 * 5 + v / 4 * 3) % 7 < 3) lamp(r, 1);
            }
            case SHOWER_HALL -> {                                                           // a bay each side of every node, and shin-deep water
                r.ceil = D + 4;
                r.wm = PoolStyle.MINT.defaultBlockState();
                if ((u & 3) == 3 && (v < 3 || v > W - 4)) {
                    MazeRooms.solid(r);
                    return;
                }
                r.floor = D - 2;
                r.water = D - 1;
                r.fm = v == W / 2 && u % 8 == 5 ? PoolBlocks.DRAIN.defaultBlockState() : pool();
                if (v == W / 2 && u % 6 == 3) lamp(r, 1);
            }
            case PUMP_HEART -> {
                bare(r);
                r.ceil = D + 13;
                if ((u == 3 || u == L - 4) && (v == 3 || v == W - 4)) lamp(r, 3);
            }
            case CISTERN, MIRROR_POOL, TUBE_MAZE -> below(m, s, u, v, L, W, r);
            case OVERFLOW -> {
                int h = Math.min(Math.min(u, L - 1 - u), 3);
                if (v == 6 || v == 5 && (u < 4 || u > L - 5)) {
                    MazeRooms.solid(r);
                    return;
                }
                r.fm = pool();
                r.ceil = D + 4;
                if (v == 5) {                                                               // the weir, running over
                    r.water = D;
                    r.ceil = D + 2;
                    r.built = true;
                    r.fm = PoolStyle.COPING.defaultBlockState();
                    return;
                }
                r.floor = D - 1 - h;
                if (h == 3) r.water = D - 3;
                if (v == 1 && u % 9 == 4) lamp(r, 1);
            }
            case VIEWING_GALLERY -> {                                                       // a dim corridor along a deep, lit pool nobody can find the way to
                if (v < 3) {
                    if (v == 1 && u == 2) lamp(r, 1);
                    return;
                }
                if (v == 3 || u == 0 || u == L - 1 || v == W - 1) {
                    MazeRooms.solid(r);
                    return;
                }
                r.built = true;
                r.floor = D - 6;
                r.water = D + 3;
                r.ceil = D + 7;
                r.fm = u % 4 == 1 && v % 3 == 0 ? PoolBlocks.BLUE_GLOW.defaultBlockState() : PoolStyle.RIPPLE.defaultBlockState();
                if (u % 6 == 3 && v == 7) lamp(r, 1);
            }
            case STEAM -> {
                Grid g = m.grid(s, (L + 1) / 4, (W + 1) / 4, 0.2);
                r.ceil = D + 2;
                r.wm = r.fm = PoolStyle.CREAM.defaultBlockState();
                if (line && !g.gap(u, v, false)) MazeRooms.solid(r);
                else if ((u & 3) == 1 && (v & 3) == 1 && (u / 4 + v / 4) % 2 == 0) r.cm = MazeRooms.light(3);
            }
            case LOST_PROPERTY, CLOCK_ROOM, ROPE_ROOM -> {
                if (s.kind != PoolMaze.Kind.LOST_PROPERTY) r.ceil = D + (s.kind == PoolMaze.Kind.ROPE_ROOM ? 3 : 4);
                else r.fm = r.wm = PoolStyle.CREAM.defaultBlockState();
                if (mid || L > 8 && v == 2 && u == 2 || L > 8 && v == W - 3 && u == L - 3) lamp(r, 1);
            }
            case FLOODED_STAIR -> {                                                         // down under the water from either end
                int h = Math.clamp(Math.min(u - 1, L - 2 - u), 0, 8);
                r.floor = D - 1 - h;
                r.fm = h >= 4 ? dark() : null;
                if (h >= 4) r.water = D - 5;
                r.ceil = h >= 8 ? D - 6 : D + 4;                                             // (one step lower than the way in, or there is no way in)
                if (v == W / 2 && (u == 3 || u == L - 4)) lamp(r, 1);
                if (v == W / 2 && h == 8 && u % 4 == 1) r.fm = PoolBlocks.BLUE_GLOW.defaultBlockState();
            }
            case TILE_STORE -> {
                bare(r);
                r.ceil = D + 5;
                if ((u * 3 + v * 5) % 11 < 3 && u < L / 2) r.fm = PoolStyle.TILE.defaultBlockState();
                if (mid) lamp(r, 1);
            }
            case QUIET_ROOM -> {
                r.fm = r.wm = r.cm = PoolProps.PAD.defaultBlockState();
                if (mid) lamp(r, 1);
            }
            case DIVING_BELL -> {
                r.ceil = D + 5;
                if (e == 1) r.fm = PoolStyle.COPING.defaultBlockState();
                else {
                    r.built = true;
                    r.floor = BELL;
                    r.water = D - 1;
                    r.fm = (u == 2 || u == L - 3) && (v == 2 || v == W - 3) ? PoolBlocks.BLUE_GLOW.defaultBlockState() : dark();
                }
                if ((u == 3 || u == L - 4) && (v == 3 || v == W - 4)) lamp(r, 1);
            }
            case NURSERY -> {
                Grid g = m.grid(s, (L + 1) / 4, (W + 1) / 4, 0.25);
                r.ceil = D + 4;
                if (line) {
                    if (!g.gap(u, v, true)) MazeRooms.solid(r);
                    else r.ceil = D + 2;
                    return;
                }
                if (((u & 3) == 1 || (v & 3) == 1) && (u / 4 * 5 + v / 4 * 3 + (int) (s.salt & 7)) % 4 != 0) {
                    r.floor = D - 2;
                    r.water = D - 1;
                    r.fm = PoolStyle.RIPPLE.defaultBlockState();
                }
                if ((u & 3) == 1 && (v & 3) == 1) lamp(r, 1);
            }
            case GUARD_OFFICE -> {                                                          // an office, and a pool behind its window
                r.ceil = D + 4;
                if (v == 6 || v > 6 && (u == 0 || u == L - 1 || v == W - 1)) {
                    MazeRooms.solid(r);
                    return;
                }
                if (v > 6) {
                    r.built = true;
                    r.floor = D - 4;
                    r.water = D - 1;
                    r.fm = PoolStyle.RIPPLE.defaultBlockState();
                    if (u % 5 == 2 && v == 8) lamp(r, 1);
                } else {
                    r.fm = PoolStyle.CREAM.defaultBlockState();
                    if (v == 2 && u == L / 2) lamp(r, 1);
                }
            }
            case DRAIN_CHAPEL -> {
                r.ceil = D + 13 - Math.abs(v - W / 2);
                double far = Math.hypot(u - (L - 5), v - W / 2);
                if (far <= 2.6) {                                                            // the drain: a shaft under a grating
                    r.built = true;
                    r.floor = D - 9;
                    r.fm = BackroomsMod.DARK_POOL_TILE.defaultBlockState();
                    if (far < 0.5) lamp(r, 3);
                } else if (far <= 3.7) r.fm = PoolStyle.COPING.defaultBlockState();
                if (v == W / 2 && u == 3) lamp(r, 3);
            }
            case ENDLESS_BENCH -> {
                if (v == 1 && u % 11 == 5) lamp(r, 1);
            }
            default -> {}
        }
    }

    private static void bare(Raw r) {
        r.fm = r.cm = r.wm = PoolProps.BARE.defaultBlockState();
    }

    /** The areas in the dark under the main floor: a landing on the deck along one side, a stair down inside the wall, and the room. */
    private static void below(MazeRooms m, Space s, int u, int v, int L, int W, Raw r) {
        if (v < 3) {
            if (v == 1 && u % 12 == 6) lamp(r, 1);
            return;
        }
        if (v == 3) {
            if (u > 2) MazeRooms.solid(r);
            return;
        }
        r.fm = r.wm = s.kind == PoolMaze.Kind.CISTERN ? PoolProps.BARE.defaultBlockState() : dark();
        r.cm = r.wm;
        if (v < 7) {
            r.floor = Math.max(M, D - 1 - Math.max(0, u - 2));
            r.ceil = Math.min(D + 3, r.floor + 5);
            if (v == 5 && (u == 5 || u == 22)) lamp(r, 1);
            return;
        }
        r.floor = M;
        r.ceil = M + 4;
        if (v == 7) {
            if (u < 20 || u > 22) MazeRooms.solid(r);
            return;
        }
        int w = v - 8, D2 = W - 8;                                                         // (the room's own: L by D2)
        switch (s.kind) {
            case CISTERN -> {
                r.ceil = M + 8;
                if (u % 6 == 3 && w % 6 == 4) {
                    MazeRooms.solid(r);
                    r.wm = PoolProps.BARE.defaultBlockState();
                    return;
                }
                if (w > 0) {
                    r.floor = M - 1;
                    r.water = M;
                }
                if (u % 12 == 6 && w % 12 == 7) r.cm = MazeRooms.light(0);                     // a grate, high up
            }
            case MIRROR_POOL -> {                                                           // as far down to the floor as up to the ceiling, and the same lamps in both
                r.ceil = M + 6;
                int e = Math.min(Math.min(u, L - 1 - u), Math.min(w, D2 - 1 - w));
                boolean lit = u % 9 == 6 && w % 8 == 3;
                if (e >= 2) {
                    r.built = true;
                    r.floor = M - 5;
                    r.water = M;
                    if (lit) r.fm = MazeRooms.light(3).setValue(PoolStyle.FACE, Direction.UP);
                } else r.fm = dark();
                if (lit) r.cm = MazeRooms.light(3);
            }
            default -> {                                                                    // inside the tubes: ribbed, sloping a little, branching
                Grid g = m.grid(s, (L + 1) / 4, (D2 + 1) / 4, 0.12);
                if (((u & 3) == 3 || (w & 3) == 3) && !g.gap(u, w, false)) {
                    MazeRooms.solid(r);
                    return;
                }
                int a = u >> 2, b = w >> 2;
                boolean rib = (u & 3) == 3 || (w & 3) == 3;
                r.floor = M + (b == 0 ? 0 : (int) Math.floorMod(m.b.hash(a, b, 650 + s.id), 2));
                boolean crown = (u & 3) == 1 || (w & 3) == 1;
                r.ceil = r.floor + (crown ? 5 : 4) - (rib ? 1 : 0);
                r.fm = r.wm = r.cm = rib ? PoolStyle.COPING.defaultBlockState() : PoolProps.CASING.defaultBlockState();
                if ((u & 3) == 1 && (w & 3) == 1 && Math.floorMod(m.b.hash(a, b, 651 + s.id), 5) < 2) lamp(r, 1);
            }
        }
    }
}
