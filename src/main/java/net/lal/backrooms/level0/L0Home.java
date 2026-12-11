package net.lal.backrooms.level0;

import static net.lal.backrooms.BackroomsGenerator.K_HOME;
import static net.lal.backrooms.BackroomsGenerator.K_PROP;
import static net.lal.backrooms.level0.HomeBlocks.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.level0.L0Planner.Ctx;
import net.lal.backrooms.level0.L0Planner.Zone;
import net.minecraft.core.Direction;

/**
 * The furnished rooms (a new kind of zone, Beta 1.1.1): lived-in rooms with the furniture of an old house, each kind its
 * own zone [ANSWER 11 Dec: "Make each area separate. They can spawn wherever, even multiple inside a section. They can connect."]:
 * a piano room, a dining room, a laundry and storeroom, a lounge, a conference room and a red-carpet hall. A zone is split
 * into several rooms of its kind (as the offices are), which open onto one another and, like every zone, onto the zones
 * round them. Furniture stands against the walls and in the middle of the bigger rooms, but never in front of a doorway:
 * the cells near a door stay clear.
 */
public final class L0Home {
    private L0Home() {}

    static final String[] THEMES = {"piano_room", "dining_room", "laundry_storage", "lounge", "conference_room", "red_hall", "waiting_room", "manor_suite", "study"};
    /** Test hook: make every furnished zone this kind. */
    public static volatile String force;

    private static final int H = 5;

    /** What one zone is built from. */
    private static final class St {
        final Ctx c;
        final Zone z;
        final boolean[][] occ = new boolean[BackroomsGenerator.SIZE][BackroomsGenerator.SIZE];      // something stands here
        final boolean[][] art = new boolean[BackroomsGenerator.SIZE][BackroomsGenerator.SIZE];      // something hangs on the wall here
        final boolean[][] lane = new boolean[BackroomsGenerator.SIZE][BackroomsGenerator.SIZE];     // near a doorway: kept clear
        final List<int[]> doors = new ArrayList<>();

        St(Ctx c, Zone z) {
            this.c = c;
            this.z = z;
        }

        Random r() {
            return c.r;
        }

        boolean free(int x, int q) {
            return c.mine(z, x, q) && c.L.airTop[x][q] >= 4 && !occ[x][q] && !lane[x][q] && !c.L.pit[x][q] && !c.L.noFloor[x][q];
        }

        void put(int x, int dy, int q, int idx, Direction face, int var) {
            c.L.extras.add(new int[]{x, dy, q, K_HOME, face.ordinal(), idx, var});
        }

        /** Stands a piece on a free cell; false if it can't. */
        boolean stand(int x, int q, int idx, Direction face, int var) {
            if (!free(x, q)) return false;
            put(x, 1, q, idx, face, var);
            occ[x][q] = true;
            return true;
        }

        /** Hangs a painting at the second block of a free interior cell against a wall (the wall behind it is solid). */
        boolean hang(int x, int q, Direction face, int artIndex) {
            int bx = x - face.getStepX(), bq = q - face.getStepZ();
            if (!c.mine(z, x, q) || c.L.airTop[x][q] < 4 || art[x][q] || c.L.airTop[bx][bq] != 0) return false;
            if (lane[x][q]) return false;
            put(x, 2, q, I_PAINTING, face, artIndex);
            art[x][q] = true;
            return true;
        }

        void rug(int x0, int q0, int w, int d) {
            for (int x = x0; x < x0 + w; x++)
                for (int q = q0; q < q0 + d; q++)
                    if (c.mine(z, x, q) && c.L.airTop[x][q] >= 4 && !c.L.pit[x][q]) put(x, 1, q, I_RUG, Direction.NORTH, 0);
        }
    }

    // ------------------------------------------------------------------------------------------------

    static void fill(Ctx c, Zone z) {
        int theme = c.r.nextInt(c.L.v3 ? THEMES.length : 6);                                  // the three new kinds are for V3 sections only (old sections keep their dealing)
        if (force != null) for (int i = 0; i < THEMES.length; i++) if (THEMES[i].equals(force)) theme = i;
        z.variant = THEMES[theme];
        z.height = H;
        St st = new St(c, z);
        if (theme >= 6) {                                                                        // the new kinds bring their own finish: waiting = silver and mustard carpet, manor/study = gilt and wood
            z.fin = theme == 6 ? 4 : 3;
            z.paper = theme == 6 ? 13 : 12;
            for (int x = z.x0; x <= z.x1; x++) for (int q = z.z0; q <= z.z1; q++) c.L.paper[x][q] = z.paper;
        }
        if (theme == 5) {
            hall(st);
            return;
        }
        boolean big = theme == 4;
        List<int[]> rooms = new ArrayList<>();
        L0Modules.rooms(c, z.x0, z.z0, z.x1, z.z1, big ? 11 : 9, big ? 20 : 15, rooms, 0);
        for (int[] rm : rooms) {
            for (int x = rm[0] + 1; x < rm[2]; x++)
                for (int q = rm[1] + 1; q < rm[3]; q++) if (c.mine(z, x, q)) c.open(x, q, H);
            for (int x = rm[0]; x <= rm[2]; x++)
                for (int q = rm[1]; q <= rm[3]; q++) if ((x == rm[0] || x == rm[2] || q == rm[1] || q == rm[3]) && c.mine(z, x, q)) c.wall(x, q, H);
            L0Modules.lightGrid(c, z, rm[0] + 1, rm[1] + 1, rm[2] - 1, rm[3] - 1, 4, 5, false);
        }
        for (int[] a : rooms) for (int[] b : rooms) if (a != b) L0Modules.roomDoor(c, z, a, b, H);
        doorways(st, rooms);
        for (int[] rm : rooms) {
            if (rm[2] - rm[0] < 6 || rm[3] - rm[1] < 6) continue;
            switch (theme) {
                case 0 -> pianoRoom(st, rm);
                case 1 -> diningRoom(st, rm);
                case 2 -> laundry(st, rm);
                case 3 -> lounge(st, rm);
                case 6 -> waitingRoom(st, rm);
                case 7 -> manorSuite(st, rm);
                case 8 -> study(st, rm);
                default -> conference(st, rm);
            }
        }
        nooks(st);
    }

    /** A cell the furniture has walled in on all four sides (a corner behind a chair, say) gets a basket, so no unreachable gap is left. */
    private static void nooks(St st) {
        Ctx c = st.c;
        Zone z = st.z;
        for (int x = z.x0 + 1; x < z.x1; x++)
            for (int q = z.z0 + 1; q < z.z1; q++) {
                if (!c.mine(z, x, q) || c.L.airTop[x][q] < 4 || st.occ[x][q]) continue;
                boolean shut = true;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int nx = x + d.getStepX(), nq = q + d.getStepZ();
                    shut &= c.L.airTop[nx][nq] < 2 || st.occ[nx][nq];
                }
                if (shut) {
                    st.put(x, 1, q, I_BASKET, Direction.NORTH, 0);
                    st.occ[x][q] = true;
                }
            }
    }

    // ------------------------------------------------------------------------------------------------ doors

    /** Finds the doorways between the rooms, keeps their fronts clear, and gives the single ones a casing. */
    private static void doorways(St st, List<int[]> rooms) {
        Ctx c = st.c;
        Random r = st.r();
        for (int[] rm : rooms)
            for (int x = rm[0]; x <= rm[2]; x++)
                for (int q = rm[1]; q <= rm[3]; q++) {
                    boolean ring = x == rm[0] || x == rm[2] || q == rm[1] || q == rm[3];
                    boolean corner = (x == rm[0] || x == rm[2]) && (q == rm[1] || q == rm[3]);
                    if (!ring || corner || !c.mine(st.z, x, q) || c.L.airTop[x][q] < 2) continue;
                    final int fx = x, fq = q;
                    if (st.doors.stream().noneMatch(d -> d[0] == fx && d[1] == fq)) st.doors.add(new int[]{x, q});
                }
        for (int[] d : st.doors)
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) {
                    int x = d[0] + dx, q = d[1] + dz;
                    if (x >= 0 && q >= 0 && x < BackroomsGenerator.SIZE && q < BackroomsGenerator.SIZE) st.lane[x][q] = true;
                }
        for (int[] d : st.doors) {
            int x = d[0], q = d[1];
            if (c.L.airTop[x][q] != 3) continue;
            boolean alongZ = c.L.airTop[x][q - 1] == 0 && c.L.airTop[x][q + 1] == 0 && c.L.airTop[x - 1][q] >= 2 && c.L.airTop[x + 1][q] >= 2;   // a wall running north-south, passed through east-west
            boolean alongX = c.L.airTop[x - 1][q] == 0 && c.L.airTop[x + 1][q] == 0 && c.L.airTop[x][q - 1] >= 2 && c.L.airTop[x][q + 1] >= 2;
            if (alongZ == alongX) continue;
            Direction face = alongZ ? Direction.EAST : Direction.NORTH;
            int roll = r.nextInt(100);
            int idx = roll < 55 ? I_FRAME_CARVED : roll < 80 ? I_FRAME_PATCH : I_FRAME_MINT;
            for (int dy = 1; dy <= 3; dy++) st.put(x, dy, q, idx, face, dy - 1);
        }
    }

    // ------------------------------------------------------------------------------------------------ walls and cells

    private static int[] ix(int[] rm) {
        return new int[]{rm[0] + 1, rm[1] + 1, rm[2] - 1, rm[3] - 1};
    }

    /** Side 0 north wall, 1 south, 2 west, 3 east: the way a piece standing against it faces. */
    private static Direction face(int side) {
        return switch (side) {
            case 0 -> Direction.SOUTH;
            case 1 -> Direction.NORTH;
            case 2 -> Direction.EAST;
            default -> Direction.WEST;
        };
    }

    private static int len(int[] rm, int side) {
        int[] i = ix(rm);
        return side < 2 ? i[2] - i[0] + 1 : i[3] - i[1] + 1;
    }

    /** The i-th cell along a wall, just inside it. */
    private static int[] cell(int[] rm, int side, int i) {
        int[] k = ix(rm);
        return switch (side) {
            case 0 -> new int[]{k[0] + i, k[1]};
            case 1 -> new int[]{k[0] + i, k[3]};
            case 2 -> new int[]{k[0], k[1] + i};
            default -> new int[]{k[2], k[1] + i};
        };
    }

    /** The cell this many steps in from a wall cell (into the room). */
    private static int[] in(int[] cell, int side, int n) {
        Direction f = face(side);
        return new int[]{cell[0] + f.getStepX() * n, cell[1] + f.getStepZ() * n};
    }

    private static boolean along(St st, int[] rm, int side, int i, int idx, int var) {
        int[] k = cell(rm, side, i);
        return st.stand(k[0], k[1], idx, face(side), var);
    }

    private static void paintings(St st, int[] rm, int n) {
        Random r = st.r();
        for (int t = 0; t < n * 12 && n > 0; t++) {
            int side = r.nextInt(4), i = r.nextInt(len(rm, side));
            int[] k = cell(rm, side, i);
            if (st.hang(k[0], k[1], face(side), r.nextInt(6))) n--;
        }
    }

    /** A leaded window in a wall (two blocks high) that has a room behind it. */
    private static void windows(St st, int[] rm, int n) {
        Random r = st.r();
        Ctx c = st.c;
        for (int t = 0; t < n * 14 && n > 0; t++) {
            int side = r.nextInt(4), i = 1 + r.nextInt(Math.max(1, len(rm, side) - 2));
            int[] k = cell(rm, side, i);
            Direction f = face(side);
            int wx = k[0] - f.getStepX(), wq = k[1] - f.getStepZ(), bx = wx - f.getStepX(), bq = wq - f.getStepZ();
            if (!c.mine(st.z, wx, wq) || c.L.airTop[wx][wq] != 0 || !c.mine(st.z, bx, bq) || c.L.airTop[bx][bq] < 4) continue;
            if (st.lane[k[0]][k[1]] || st.art[k[0]][k[1]]) continue;
            st.put(wx, 2, wq, I_WINDOW, Direction.NORTH, 0);
            st.put(wx, 3, wq, I_WINDOW, Direction.NORTH, 0);
            st.art[k[0]][k[1]] = true;
            n--;
        }
    }

    private static void lamp(St st, int[] rm) {
        Random r = st.r();
        for (int t = 0; t < 12; t++) {
            int side = r.nextInt(4), i = r.nextInt(len(rm, side));
            int[] k = cell(rm, side, i);
            if (st.free(k[0], k[1])) {
                st.c.L.extras.add(new int[]{k[0], 1, k[1], K_PROP, face(side).ordinal(), 5, 0});
                st.occ[k[0]][k[1]] = true;
                return;
            }
        }
    }

    private static void shelves(St st, int[] rm, int n) {
        Random r = st.r();
        for (int t = 0; t < n * 12 && n > 0; t++) {
            int side = r.nextInt(4), i = r.nextInt(len(rm, side));
            int[] k = cell(rm, side, i);
            if (st.free(k[0], k[1]) && st.stand(k[0], k[1], I_BOOKSHELF, face(side), 0)) {
                st.put(k[0], 2, k[1], I_BOOKSHELF, face(side), 0);
                n--;
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ the kinds of room

    private static void pianoRoom(St st, int[] rm) {
        Random r = st.r();
        int[] k = ix(rm);
        int w = k[2] - k[0] + 1, d = k[3] - k[1] + 1;
        if (w >= 6 && d >= 6) st.rug((k[0] + k[2]) / 2 - 1, (k[1] + k[3]) / 2 - 1, 3, 3);
        int s = r.nextInt(4);
        for (int t = 0; t < 4; t++) {
            int side = (s + t) % 4, L = len(rm, side), i = L / 2 + r.nextInt(3) - 1;
            int[] cl = cell(rm, side, i);
            if (!st.free(cl[0], cl[1])) continue;
            int[] sc = in(cl, side, 1);
            if (!st.free(sc[0], sc[1])) continue;
            st.stand(cl[0], cl[1], I_PIANO, face(side), 0);
            st.stand(sc[0], sc[1], I_STOOL, face(side), 0);
            break;
        }
        int easels = 1 + r.nextInt(2);
        int[][] corners = {{k[0], k[1], 0}, {k[2], k[1], 1}, {k[0], k[3], 2}, {k[2], k[3], 3}};
        for (int[] cn : corners) {
            if (easels <= 0 || r.nextInt(2) == 0) continue;
            Direction f = cn[2] % 2 == 0 ? Direction.EAST : Direction.WEST;
            if (st.stand(cn[0], cn[1], I_EASEL, f, r.nextInt(6))) easels--;
        }
        shelves(st, rm, 1 + r.nextInt(2));
        for (int t = 0; t < 3; t++) {
            int side = r.nextInt(4);
            int[] cl = cell(rm, side, r.nextInt(len(rm, side)));
            if (st.stand(cl[0], cl[1], I_ARMCHAIR, face(side), 0)) break;
        }
        lamp(st, rm);
        paintings(st, rm, 2 + r.nextInt(3));
        if (r.nextInt(3) == 0) windows(st, rm, 1);
    }

    private static void diningRoom(St st, int[] rm) {
        Random r = st.r();
        int[] k = ix(rm);
        int w = k[2] - k[0] + 1, d = k[3] - k[1] + 1;
        boolean alongX = w >= d;
        int L = alongX ? w : d, S = alongX ? d : w;
        int n = Math.max(3, Math.min(7, L - 4));
        int c0 = (alongX ? k[0] : k[1]) + (L - n) / 2, mid = (alongX ? k[1] : k[0]) + S / 2;
        if (S >= 6) st.rug(alongX ? c0 - 1 : mid - 2, alongX ? mid - 2 : c0 - 1, alongX ? n + 2 : 5, alongX ? 5 : n + 2);
        for (int i = 0; i < n; i++) {
            int x = alongX ? c0 + i : mid, q = alongX ? mid : c0 + i;
            st.stand(x, q, I_TABLE, Direction.NORTH, 0);
            if (alongX) {
                st.stand(x, q - 1, I_CHAIR, Direction.SOUTH, 0);
                st.stand(x, q + 1, I_CHAIR, Direction.NORTH, 0);
            } else {
                st.stand(x - 1, q, I_CHAIR, Direction.EAST, 0);
                st.stand(x + 1, q, I_CHAIR, Direction.WEST, 0);
            }
        }
        if (alongX) {
            st.stand(c0 - 1, mid, I_CHAIR, Direction.EAST, 0);
            st.stand(c0 + n, mid, I_CHAIR, Direction.WEST, 0);
        } else {
            st.stand(mid, c0 - 1, I_CHAIR, Direction.SOUTH, 0);
            st.stand(mid, c0 + n, I_CHAIR, Direction.NORTH, 0);
        }
        // the fireplace, in the middle of a short wall
        int fside = alongX ? (r.nextBoolean() ? 2 : 3) : (r.nextBoolean() ? 0 : 1);
        int[] fc = cell(rm, fside, len(rm, fside) / 2);
        st.stand(fc[0], fc[1], I_FIREPLACE, face(fside), 0);
        for (int t = 0; t < 2; t++) {                                                                  // a sideboard of books and a bench
            int side = alongX ? (r.nextBoolean() ? 0 : 1) : (r.nextBoolean() ? 2 : 3);
            int[] cl = cell(rm, side, r.nextInt(len(rm, side)));
            st.stand(cl[0], cl[1], t == 0 ? I_BENCH : I_BOOKSHELF, face(side), 0);
        }
        paintings(st, rm, 2 + r.nextInt(2));
        windows(st, rm, 1 + r.nextInt(2));
        lamp(st, rm);
    }

    private static void laundry(St st, int[] rm) {
        Random r = st.r();
        int s = r.nextInt(4);
        int n = 2 + r.nextInt(2);
        for (int t = 0; t < 4; t++) {                                                                  // a row of washing machines
            int side = (s + t) % 4, i0 = 1 + r.nextInt(Math.max(1, len(rm, side) - n - 1));
            boolean ok = true;
            for (int i = 0; i < n; i++) {
                int[] cl = cell(rm, side, i0 + i);
                ok &= st.free(cl[0], cl[1]);
            }
            if (!ok) continue;
            for (int i = 0; i < n; i++) along(st, rm, side, i0 + i, I_WASHER, 0);
            for (int i = 0; i < n; i++) {                                                              // baskets in front of some
                int[] cl = in(cell(rm, side, i0 + i), side, 1);
                if (r.nextInt(2) == 0) st.stand(cl[0], cl[1], I_BASKET, face(side), 0);
            }
            break;
        }
        int[][] corners = {{ix(rm)[0], ix(rm)[1]}, {ix(rm)[2], ix(rm)[1]}, {ix(rm)[0], ix(rm)[3]}, {ix(rm)[2], ix(rm)[3]}};
        int[] cn = corners[r.nextInt(4)];
        for (int dx = 0; dx < 2; dx++)                                                                 // barrels in a corner
            for (int dz = 0; dz < 2; dz++) {
                int x = cn[0] + (cn[0] == ix(rm)[0] ? dx : -dx), q = cn[1] + (cn[1] == ix(rm)[1] ? dz : -dz);
                if (r.nextInt(4) != 0) st.stand(x, q, I_BARREL, Direction.NORTH, 0);
            }
        for (int t = 0; t < 3; t++) {                                                                  // planks, a wheel, a bench against the walls
            int side = r.nextInt(4);
            int[] cl = cell(rm, side, r.nextInt(len(rm, side)));
            st.stand(cl[0], cl[1], t == 0 ? I_PLANKS : t == 1 ? I_WHEEL : I_BENCH, face(side), 0);
        }
        for (int t = 0, tyres = 1 + r.nextInt(2); t < 20 && tyres > 0; t++) {
            int side = r.nextInt(4);
            int[] cl = in(cell(rm, side, r.nextInt(len(rm, side))), side, 1);
            if (st.stand(cl[0], cl[1], I_TYRE, Direction.NORTH, 0)) {
                if (r.nextBoolean()) st.put(cl[0], 2, cl[1], I_TYRE, Direction.NORTH, 0);
                tyres--;
            }
        }
        shelves(st, rm, 1);
        windows(st, rm, 1);
        paintings(st, rm, 1);
    }

    private static void lounge(St st, int[] rm) {
        Random r = st.r();
        int s = r.nextInt(4);
        int n = Math.min(5, 3 + r.nextInt(3));
        for (int t = 0; t < 4; t++) {                                                                  // armchair, sofas, armchair along a wall
            int side = (s + t) % 4, L = len(rm, side);
            if (L < n + 2) continue;
            int i0 = (L - n) / 2;
            boolean ok = true;
            for (int i = 0; i < n; i++) {
                int[] cl = cell(rm, side, i0 + i);
                ok &= st.free(cl[0], cl[1]);
            }
            if (!ok) continue;
            for (int i = 0; i < n; i++) along(st, rm, side, i0 + i, i == 0 || i == n - 1 ? I_ARMCHAIR : I_SOFA, 0);
            for (int i = 1; i < n - 1; i += 2) {                                                       // paintings above the sofas
                int[] cl = cell(rm, side, i0 + i);
                st.hang(cl[0], cl[1], face(side), r.nextInt(6));
            }
            int[] mid = in(cell(rm, side, i0 + n / 2), side, 3);
            if (side < 2) st.rug(mid[0] - 2, mid[1] - 1, 5, 3); else st.rug(mid[0] - 1, mid[1] - 2, 3, 5);
            int[] ct = in(cell(rm, side, i0 + n / 2), side, 3);
            st.stand(ct[0], ct[1], I_COFFEE, Direction.NORTH, 0);
            if (n >= 4) {
                int[] c2 = in(cell(rm, side, i0 + n / 2 - 1), side, 3);
                st.stand(c2[0], c2[1], I_COFFEE, Direction.NORTH, 0);
            }
            break;
        }
        for (int t = 0; t < 3; t++) {
            int side = r.nextInt(4);
            int[] cl = cell(rm, side, r.nextInt(len(rm, side)));
            st.stand(cl[0], cl[1], I_ARMCHAIR, face(side), 0);
        }
        if (r.nextInt(3) == 0) {
            int side = r.nextInt(4);
            int[] fc = cell(rm, side, len(rm, side) / 2);
            st.stand(fc[0], fc[1], I_FIREPLACE, face(side), 0);
        }
        if (st.c.L.v3) {                                                                               // V3: a wardrobe and a wall TV with static
            for (int t = 0; t < 8; t++) {
                int side = r.nextInt(4);
                int[] cl = cell(rm, side, r.nextInt(len(rm, side)));
                if (st.stand(cl[0], cl[1], I_WARDROBE, face(side), 0)) break;
            }
            wallTv(st, rm);
        }
        shelves(st, rm, 1 + r.nextInt(2));
        lamp(st, rm);
        lamp(st, rm);
        paintings(st, rm, 1 + r.nextInt(2));
        windows(st, rm, 1);
    }

    /** A TV hung on a wall cell (second block up) with a solid wall behind it. */
    private static void wallTv(St st, int[] rm) {
        Random r = st.r();
        for (int t = 0; t < 20; t++) {
            int side = r.nextInt(4);
            int[] k = cell(rm, side, r.nextInt(len(rm, side)));
            Direction f = face(side);
            int bx = k[0] - f.getStepX(), bq = k[1] - f.getStepZ();
            if (!st.c.mine(st.z, k[0], k[1]) || st.c.L.airTop[k[0]][k[1]] < 4 || st.art[k[0]][k[1]] || st.lane[k[0]][k[1]] || st.c.L.airTop[bx][bq] != 0) continue;
            st.put(k[0], 2, k[1], I_WALL_TV, f, 0);
            st.art[k[0]][k[1]] = true;
            return;
        }
    }

    /** A waiting room: chairs along the walls and back to back in the middle, a water cooler, radiators, a TV. */
    private static void waitingRoom(St st, int[] rm) {
        Random r = st.r();
        int[] k = ix(rm);
        for (int side = 0; side < 4; side++)
            for (int i = 0; i < len(rm, side); i++)
                if (r.nextInt(8) != 0) along(st, rm, side, i, I_WAIT_CHAIR, 0);
        int w = k[2] - k[0] + 1, d = k[3] - k[1] + 1;
        if (w >= 9 && d >= 9)                                                                          // two rows back to back, facing out
            for (int x = k[0] + 3; x <= k[2] - 3; x++) {
                int q = (k[1] + k[3]) / 2;
                if (r.nextInt(8) != 0) st.stand(x, q, I_WAIT_CHAIR, Direction.NORTH, 0);
                if (r.nextInt(8) != 0) st.stand(x, q + 1, I_WAIT_CHAIR, Direction.SOUTH, 0);
            }
        int[][] corners = {{k[0], k[1]}, {k[2], k[1]}, {k[0], k[3]}, {k[2], k[3]}};
        for (int t = 0; t < 4; t++) {
            int[] cn = corners[(t + r.nextInt(4)) % 4];
            if (st.occ[cn[0]][cn[1]]) {                                                                // chairs took the corner: swap the chair for the cooler
                st.occ[cn[0]][cn[1]] = false;
                st.c.L.extras.removeIf(e -> e[0] == cn[0] && e[2] == cn[1] && e[3] == K_HOME && e[5] == I_WAIT_CHAIR);
            }
            if (st.stand(cn[0], cn[1], I_COOLER, cn[0] == k[0] ? Direction.EAST : Direction.WEST, 0)) break;
        }
        for (int t = 0, n = 1 + r.nextInt(3); t < 30 && n > 0; t++) {
            int side = r.nextInt(4);
            int[] cl = cell(rm, side, r.nextInt(len(rm, side)));
            if (st.free(cl[0], cl[1]) && st.stand(cl[0], cl[1], I_RADIATOR, face(side), 0)) n--;
        }
        wallTv(st, rm);
    }

    /** A manor suite: wardrobes, a cabinet desk with a bentwood chair (now and then knocked over), books, paintings, a rug. */
    private static void manorSuite(St st, int[] rm) {
        Random r = st.r();
        int[] k = ix(rm);
        st.rug((k[0] + k[2]) / 2 - 1, (k[1] + k[3]) / 2 - 1, 3, 3);
        for (int t = 0, n = 1 + r.nextInt(2); t < 30 && n > 0; t++) {
            int side = r.nextInt(4);
            int[] cl = cell(rm, side, r.nextInt(len(rm, side)));
            if (st.stand(cl[0], cl[1], I_WARDROBE, face(side), 0)) n--;
        }
        for (int t = 0; t < 30; t++) {
            int side = r.nextInt(4);
            int[] cl = cell(rm, side, r.nextInt(len(rm, side)));
            int[] ch = in(cl, side, 1);
            if (!st.free(cl[0], cl[1]) || !st.free(ch[0], ch[1])) continue;
            st.stand(cl[0], cl[1], I_CABINET, face(side), 0);
            Direction cf = r.nextInt(4) == 0 ? Direction.values()[2 + r.nextInt(4)] : face(side == 0 ? 1 : side == 1 ? 0 : side == 2 ? 3 : 2);   // a quarter are turned away, as if knocked about
            st.stand(ch[0], ch[1], I_BENTWOOD, cf, 0);
            break;
        }
        shelves(st, rm, r.nextInt(2));
        paintings(st, rm, 2 + r.nextInt(2));
        windows(st, rm, 1);
        lamp(st, rm);
    }

    /** A study: an octagonal table with bentwood chairs round it, shelves, a desk, sometimes a fireplace. */
    private static void study(St st, int[] rm) {
        Random r = st.r();
        int[] k = ix(rm);
        int mx = (k[0] + k[2]) / 2, mq = (k[1] + k[3]) / 2;
        st.rug(mx - 2, mq - 2, 5, 5);
        if (st.stand(mx, mq, I_OCTAGON, Direction.NORTH, 0)) {
            st.stand(mx, mq - 1, I_BENTWOOD, Direction.SOUTH, 0);
            st.stand(mx, mq + 1, I_BENTWOOD, Direction.NORTH, 0);
            if (r.nextBoolean()) st.stand(mx - 1, mq, I_BENTWOOD, Direction.EAST, 0);
            if (r.nextBoolean()) st.stand(mx + 1, mq, I_BENTWOOD, Direction.WEST, 0);
        }
        shelves(st, rm, 2 + r.nextInt(2));
        for (int t = 0; t < 20; t++) {
            int side = r.nextInt(4);
            int[] cl = cell(rm, side, r.nextInt(len(rm, side)));
            if (st.stand(cl[0], cl[1], I_CABINET, face(side), 0)) break;
        }
        if (r.nextInt(3) == 0) {
            int side = r.nextInt(4);
            int[] fc = cell(rm, side, len(rm, side) / 2);
            st.stand(fc[0], fc[1], I_FIREPLACE, face(side), 0);
        }
        paintings(st, rm, 1 + r.nextInt(2));
        lamp(st, rm);
    }

    private static void conference(St st, int[] rm) {
        Random r = st.r();
        int[] k = ix(rm);
        int w = k[2] - k[0] + 1, d = k[3] - k[1] + 1;
        boolean alongX = w >= d;
        int L = alongX ? w : d, S = alongX ? d : w;
        if (S < 6) return;
        int n = Math.max(4, Math.min(10, L - 5));
        int c0 = (alongX ? k[0] : k[1]) + (L - n) / 2, mid = (alongX ? k[1] : k[0]) + (S - 2) / 2;
        for (int i = 0; i < n; i++)
            for (int row = 0; row < 2; row++) {
                int x = alongX ? c0 + i : mid + row, q = alongX ? mid + row : c0 + i;
                st.stand(x, q, I_TABLE, Direction.NORTH, 0);
            }
        for (int i = 0; i < n; i++) {
            if (alongX) {
                st.stand(c0 + i, mid - 1, I_NAVY, Direction.SOUTH, 0);
                st.stand(c0 + i, mid + 2, I_NAVY, Direction.NORTH, 0);
            } else {
                st.stand(mid - 1, c0 + i, I_NAVY, Direction.EAST, 0);
                st.stand(mid + 2, c0 + i, I_NAVY, Direction.WEST, 0);
            }
        }
        if (alongX) {
            st.stand(c0 - 1, mid, I_NAVY, Direction.EAST, 0);
            st.stand(c0 + n, mid + 1, I_NAVY, Direction.WEST, 0);
        } else {
            st.stand(mid, c0 - 1, I_NAVY, Direction.SOUTH, 0);
            st.stand(mid + 1, c0 + n, I_NAVY, Direction.NORTH, 0);
        }
        shelves(st, rm, 1 + r.nextInt(2));
        paintings(st, rm, 2 + r.nextInt(3));
        windows(st, rm, 1 + r.nextInt(2));
        for (int t = 0; t < 8; t++) {
            int side = r.nextInt(4);
            int[] cl = cell(rm, side, r.nextInt(len(rm, side)));
            if (st.stand(cl[0], cl[1], I_SAFE, face(side), 0)) break;
        }
    }

    /** A long hall: red carpet, paintings down both walls, benches, doorways at either end (made with the zone's neighbours). */
    private static void hall(St st) {
        Ctx c = st.c;
        Zone z = st.z;
        Random r = st.r();
        boolean alongX = z.w() >= z.d();
        int s0 = alongX ? z.x0 : z.z0, s1 = alongX ? z.x1 : z.z1, lo = alongX ? z.z0 : z.x0, hi = alongX ? z.z1 : z.x1;
        int width = Math.max(3, Math.min(5, hi - lo - 3));
        int a0 = lo + 1 + r.nextInt(Math.max(1, hi - lo - width - 1));
        for (int s = s0; s <= s1; s++)
            for (int t = a0; t <= a0 + width + 1; t++) {
                int x = alongX ? s : t, q = alongX ? t : s;
                if (!c.mine(z, x, q)) continue;
                boolean wall = t == a0 || t == a0 + width + 1 || s == s0 || s == s1;
                if (wall) c.wall(x, q, H);
                else {
                    c.open(x, q, H);
                    c.L.floorMat[x][q] = 4;
                }
            }
        L0Modules.lightGrid(c, z, alongX ? s0 + 1 : a0 + 1, alongX ? a0 + 1 : s0 + 1, alongX ? s1 - 1 : a0 + width, alongX ? a0 + width : s1 - 1, 5, 4, false);
        int art = r.nextInt(6);
        for (int s = s0 + 3; s < s1 - 2; s += 4)
            for (int side = 0; side < 2; side++) {
                int t = side == 0 ? a0 + 1 : a0 + width;
                int x = alongX ? s : t, q = alongX ? t : s;
                Direction f = alongX ? (side == 0 ? Direction.SOUTH : Direction.NORTH) : (side == 0 ? Direction.EAST : Direction.WEST);
                st.hang(x, q, f, (art + s / 4 + side * 2) % 6);
            }
        for (int s = s0 + 5; s < s1 - 4; s += 11)
            for (int side = 0; side < 2; side++) {
                if (r.nextInt(3) == 0) continue;
                int t = side == 0 ? a0 + 1 : a0 + width;
                int x = alongX ? s : t, q = alongX ? t : s;
                Direction f = alongX ? (side == 0 ? Direction.SOUTH : Direction.NORTH) : (side == 0 ? Direction.EAST : Direction.WEST);
                st.stand(x, q, r.nextInt(5) == 0 ? I_SAFE : I_BENCH, f, 0);
            }
        for (int s = s0 + 8; s < s1 - 6; s += 17) {                                                    // a window onto the room beyond, now and then
            int t = a0, bt = a0 - 1;
            int x = alongX ? s : t, q = alongX ? t : s, bx = alongX ? s : bt, bq = alongX ? bt : s;
            if (bt >= 1 && c.mine(z, x, q) && c.mine(z, bx, bq) && c.L.airTop[bx][bq] >= 4) {
                st.put(x, 2, q, I_WINDOW, Direction.NORTH, 0);
                st.put(x, 3, q, I_WINDOW, Direction.NORTH, 0);
            }
        }
    }
}
