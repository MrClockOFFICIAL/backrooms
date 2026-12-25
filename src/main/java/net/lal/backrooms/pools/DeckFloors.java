package net.lal.backrooms.pools;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.pools.PoolBuilder.Col;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

import static net.lal.backrooms.pools.DeckLayout.*;

/**
 * Stage 5, between floors. Each 128-block region may have, planned from its position and the seed alone: a lower floor (plant rooms, service tunnels, a flooded undercroft or
 * the dark deep) 21 blocks under the deck, reached by a spiral stair, a ladder and a waterfall you can swim; a deep basin (or, very rarely, a glass floor over one); a walkway
 * round a tall hall's walls, with stairs up and sometimes a slide down into a pool; a round terrace on a spiral stair; and, one region in 64, a ladder up to a manhole, the way out.
 *
 * <p>Three mechanisms: what stands in the deck's own rooms (stairwells' landings, basins, walkways as a slab in a tall column) is written into the deck's columns; the lower floor
 * is a second layer of columns ({@link PoolBuilder#LOWER}), carved after the deck; rails, ladders, steps and slides go in last. Each way between floors lies wholly inside one
 * 64-block cell. A region with any cell built the old way gets none of it (but may keep its manhole). Rates are in {@link PoolConfig}; every size here is a [DEFAULT].
 */
public final class DeckFloors {
    private DeckFloors() {}

    public static final int NONE = 0, PLANT = 1, SERVICE = 2, UNDERCROFT = 3, DARKDEEP = 4;
    public static final String[] LOWER_NAMES = {"", "plant_rooms", "service_tunnels", "undercroft", "dark_deep"};
    public static final String[] LOWER_TITLES = {"", "the plant rooms", "the service tunnels", "the flooded undercroft", "the dark deep"};
    /** The lower floor's walking height, the underside of the rock over it, and the ceiling over a waterfall's pool down there. */
    static final int LW = PoolBuilder.WALK[PoolBuilder.LOWER], TOP = D - 12, FALL_CEIL = LW + 6;
    /** The walkways' floor tile, and a round terrace's. */
    static final int GALLERY = D + 5, TERRACE_TOP = D + 6;
    /** How far a walkway's strip (the walk, its stairs and a clear way past them) reaches from the region's wall. */
    static final int STRIP = 8;
    private static final int CELL = PoolBuilder.CELL;

    /** What one region has. Positions are in the world; null if it has none. */
    public static final class Plan {
        public int zone, lower, depth;
        public boolean basin, glass, manhole;
        /** The corner of the stairwell's 7 x 7, the ladder's column, the waterfall's column, the basin's centre (a block corner), the round terrace's stairwell corner. */
        public int[] well, ladder, fall, hole, spiral;
        /** Which of the region's sides have a walkway (1 west, 2 east, 4 north, 8 south; 0: no upper floor), and which one has a slide (-1: none). */
        public int sides, slide = -1;
        int rx, rz;
        /** The plan of a region of the maze. */
        boolean maze;

        String save() {
            return lower + "," + (basin ? "b" : glass ? "g" : "n") + "," + depth + "," + (manhole ? 1 : 0);
        }

        public boolean upper() {
            return sides != 0;
        }

        /** The manhole's ladder column. */
        public int[] exit() {
            return maze ? new int[]{rx * R + 4, rz * R + 77} : upper() ? new int[]{rx * R + 2, rz * R + 60} : new int[]{rx * R + 3, rz * R + 76};
        }
    }

    // ------------------------------------------------------------------------------------------------ the plan

    /** Zones whose floor is one level hall or a grid of corridors, with room for a stairwell where the corridors cross. */
    private static boolean lowerZone(int z) {
        return z < DeckLayout.GREAT && z != INFINITY && z != LAP && z != DRAINED && z != CHILDREN && z != WAVE;
    }

    /** Zones tall enough by the walls for a walkway five blocks up. */
    private static boolean upperZone(PoolBuilder b, int zone, int rx, int rz) {
        if (zone >= DeckLayout.GREAT) return GreatHalls.height(b, rx, rz) >= 10;
        return switch (zone) {
            case HALL -> 4 + (int) (b.unit(rx, rz, 341) * 9) >= 10;
            case COURT, CHANNELS, FOREST, LAP, DRAINED, CHILDREN, WAVE -> true;
            default -> false;
        };
    }

    private static boolean clean(PoolBuilder b, int rx, int rz) {
        if (b.stack != null) {
            for (int i = rx * 2; i <= rx * 2 + 1; i++) for (int j = rz * 2; j <= rz * 2 + 1; j++) if (b.version(i, j) < 3) return false;
            return true;
        }
        Poolrooms.Data d = Poolrooms.Data.get(b.level());
        for (int i = rx * 2; i <= rx * 2 + 1; i++) for (int j = rz * 2; j <= rz * 2 + 1; j++) if (d.isOld(i, j)) return false;
        return true;
    }

    /** The one region of each square of regions (8 x 8, by default) that has a manhole: one that can have a walkway, if there is any. */
    public static int[] manholeRegion(PoolBuilder b, int rx, int rz) {
        int n = Math.max(1, (int) Math.round(Math.sqrt(PoolConfig.get().manholeEvery)));
        int gx = Math.floorDiv(rx, n), gz = Math.floorDiv(rz, n);
        return b.manholes.computeIfAbsent(((long) gx << 32) ^ (gz & 0xFFFFFFFFL), k -> {
            int[] best = null;
            double bu = 9;
            for (int x = gx * n; x < gx * n + n; x++)
                for (int z = gz * n; z < gz * n + n; z++) {
                    double u = b.unit(x, z, 500);
                    if (!(upperZone(b, DeckLayout.rolled(b, x, z), x, z) && clean(b, x, z))) u += 1;
                    if (x == 0 && z == 0) u += 2;                                       // not where you come in, unless it is the only one
                    if (u < bu) {
                        bu = u;
                        best = new int[]{x, z};
                    }
                }
            return best;
        });
    }

    public static Plan plan(PoolBuilder b, int rx, int rz) {
        long key = ((long) rx << 32) ^ (rz & 0xFFFFFFFFL);
        Plan p = b.plans.get(key);
        if (p == null) b.plans.put(key, p = make(b, rx, rz));
        return p;
    }

    /** The plan that holds at a column: the maze's own where the maze is. */
    static Plan planAt(PoolBuilder b, int x, int z) {
        int rx = Math.floorDiv(x, R), rz = Math.floorDiv(z, R);
        return b.inMaze(x, z) ? b.maze(rx, rz).plan : plan(b, rx, rz);
    }

    /**
     * What a region of the maze has: the same things at the same rates, each in a room of its own, on the maze's grid (so a few blocks from where the open floor would have them). No
     * walkways, slides or round terraces: those need a hall, and are in the open regions. A region with any cell from before the maze gets only its manhole.
     */
    static Plan mazePlan(PoolBuilder b, int rx, int rz, int zone, String saved) {
        PoolConfig c = PoolConfig.get();
        Plan p = new Plan();
        p.rx = rx;
        p.rz = rz;
        p.zone = zone;
        p.maze = true;
        if (saved != null) {
            String[] q = saved.split(",");
            p.lower = Integer.parseInt(q[0]);
            p.basin = q[1].equals("b");
            p.glass = q[1].equals("g");
            p.depth = Integer.parseInt(q[2]);
            p.manhole = q[3].equals("1");
        } else {
            int[] m = manholeRegion(b, rx, rz);
            p.manhole = b.hasExit() && m[0] == rx && m[1] == rz && b.version(rx * 2, rz * 2 + 1) >= 3;
            boolean fresh = b.stack == null;                                            // (the six floors have real floors below, and ways to them of their own)
            for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) fresh &= b.version(rx * 2 + i, rz * 2 + j) >= 3;
            if (fresh && b.unit(rx, rz, 501) < c.lowerRate) {
                double u = b.unit(rx, rz, 502) * (c.plant + c.service + c.undercroft + c.darkDeep);
                p.lower = u < c.plant ? PLANT : u < c.plant + c.service ? SERVICE : u < c.plant + c.service + c.undercroft ? UNDERCROFT : DARKDEEP;
            }
            double v = b.unit(rx, rz, 503);
            p.glass = fresh && v < c.glassRate;
            p.basin = fresh && !p.glass && v < c.glassRate + c.basinRate;
            if (p.glass || p.basin) p.depth = p.glass ? 30 : 30 + (int) (b.unit(rx, rz, 504) * 15);
        }
        int[] cell = {0, 1, 2, 3};
        for (int k = 3; k > 0; k--) {
            int o = (int) Math.floorMod(b.hash(rx, rz, 510 + k), k + 1), t = cell[k];
            cell[k] = cell[o];
            cell[o] = t;
        }
        int[][] at = new int[4][];
        for (int k = 0; k < 4; k++) at[k] = new int[]{rx * R + (cell[k] & 1) * CELL, rz * R + (cell[k] >> 1) * CELL};
        if (p.lower != NONE) {
            p.well = new int[]{at[0][0] + 35, at[0][1] + 43};
            p.ladder = new int[]{at[1][0] + 41, at[1][1] + 47};
            p.fall = new int[]{at[3][0] + 40, at[3][1] + 48};
        }
        if (p.glass || p.basin) p.hole = new int[]{at[2][0] + ((cell[2] & 1) == 0 ? 48 : 16), at[2][1] + ((cell[2] >> 1) == 0 ? 48 : 16)};
        return p;
    }

    private static Plan make(PoolBuilder b, int rx, int rz) {
        PoolConfig c = PoolConfig.get();
        Plan p = new Plan();
        p.rx = rx;
        p.rz = rz;
        p.zone = zone(b, rx, rz);
        int[] m = manholeRegion(b, rx, rz);
        p.manhole = b.hasExit() && m[0] == rx && m[1] == rz;
        if (!clean(b, rx, rz)) return p;
        // which cell of the four each way down is in: a different one for each, so they never meet
        int[] cell = {0, 1, 2, 3};
        for (int k = 3; k > 0; k--) {
            int o = (int) Math.floorMod(b.hash(rx, rz, 510 + k), k + 1), t = cell[k];
            cell[k] = cell[o];
            cell[o] = t;
        }
        int[][] at = new int[4][];
        for (int k = 0; k < 4; k++) at[k] = new int[]{rx * R + (cell[k] & 1) * CELL, rz * R + (cell[k] >> 1) * CELL};
        if (lowerZone(p.zone) && b.stack == null) {
            if (b.unit(rx, rz, 501) < c.lowerRate) {
                double u = b.unit(rx, rz, 502) * (c.plant + c.service + c.undercroft + c.darkDeep);
                p.lower = u < c.plant ? PLANT : u < c.plant + c.service ? SERVICE : u < c.plant + c.service + c.undercroft ? UNDERCROFT : DARKDEEP;
                p.well = new int[]{at[0][0] + 35, at[0][1] + 42};                       // its landing opens on the crossing of the corridors (12 to 15 mod 32)
                p.ladder = new int[]{at[1][0] + 41, at[1][1] + 46};
                p.fall = new int[]{at[3][0] + 41, at[3][1] + 46};
            }
            double v = b.unit(rx, rz, 503);
            p.glass = v < c.glassRate;
            p.basin = !p.glass && v < c.glassRate + c.basinRate;
            if (p.glass || p.basin) {
                p.hole = new int[]{at[2][0] + ((cell[2] & 1) == 0 ? 46 : 14), at[2][1] + ((cell[2] >> 1) == 0 ? 46 : 14)};
                p.depth = p.glass ? 30 : 30 + (int) (b.unit(rx, rz, 504) * 15);         // 30 to 44 blocks down
            }
            if (p.zone == TERRACE && b.unit(rx, rz, 505) < c.terraceRate) {
                p.spiral = new int[]{at[3][0] + 35, at[3][1] + 42};
                p.fall = null;
            }
        }
        if (upperZone(b, p.zone, rx, rz) && (p.manhole || b.unit(rx, rz, 506) < c.upperRate)) {
            double u = b.unit(rx, rz, 507);
            p.sides = u < 0.5 ? 15 : u < 0.62 || p.manhole ? 5 : u < 0.75 ? 9 : u < 0.87 ? 6 : 10;      // all the way round, or an L
            if (p.zone != LAP && b.unit(rx, rz, 508) < c.slideRate) {
                int s = (int) (b.unit(rx, rz, 509) * 4);
                while ((p.sides >> s & 1) == 0) s = (s + 1) & 3;
                p.slide = s;
            }
        }
        return p;
    }

    /** How many columns (x, z) is outside this square (0: in it). */
    static int out(int x, int z, int x0, int z0, int x1, int z1) {
        return Math.max(0, Math.max(Math.max(x0 - x, x - x1), Math.max(z0 - z, z - z1)));
    }

    private static double holeDist(Plan p, int x, int z) {
        return Math.hypot(x + 0.5 - p.hole[0], z + 0.5 - p.hole[1]);
    }

    private static double spiralDist(Plan p, int x, int z) {
        return Math.hypot(x - 3 - p.spiral[0], z - 3 - p.spiral[1]);
    }

    /** Distance from side s's wall (0 west, 1 east, 2 north, 3 south), and along it. */
    private static int from(int s, int x, int z) {
        int lx = Math.floorMod(x, R), lz = Math.floorMod(z, R);
        return switch (s) {
            case 0 -> lx;
            case 1 -> R - 1 - lx;
            case 2 -> lz;
            default -> R - 1 - lz;
        };
    }

    private static int along(int s, int x, int z) {
        return Math.floorMod(s < 2 ? z : x, R);
    }

    private static Direction toWall(int s) {
        return new Direction[]{Direction.WEST, Direction.EAST, Direction.NORTH, Direction.SOUTH}[s];
    }

    private static final int SLIDE_AT = 52, STAIR_AT = 18;

    /** The edge distance (see {@link DeckLayout#edge}) that the things of this region's plan make: 1 beside them, growing by one a column. The region's floors go level and dry toward them. */
    static int edge(PoolBuilder b, int x, int z, int wall) {
        Plan p = plan(b, Math.floorDiv(x, R), Math.floorDiv(z, R));
        int d = p.upper() ? Math.max(Math.min(wall, 2), wall - (STRIP - 2)) : wall;
        if (p.well != null) d = Math.min(d, 1 + out(x, z, p.well[0] - 2, p.well[1] - 2, p.well[0] + 8, p.well[1] + 8));
        if (p.ladder != null) d = Math.min(d, 1 + out(x, z, p.ladder[0] - 2, p.ladder[1] - 2, p.ladder[0] + 2, p.ladder[1] + 2));
        if (p.fall != null) d = Math.min(d, 1 + out(x, z, p.fall[0] - 3, p.fall[1] - 3, p.fall[0] + 3, p.fall[1] + 3));
        if (p.hole != null) d = Math.min(d, 1 + Math.max(0, (int) Math.floor((holeDist(p, x, z) - 11) * 0.7)));     // (0.7: never more than one block in one column, on the diagonals too)
        if (p.spiral != null) d = Math.min(d, 1 + Math.max(0, (int) Math.floor((spiralDist(p, x, z) - 10) * 0.7)));
        if (p.slide >= 0) {
            int a = from(p.slide, x, z), t = along(p.slide, x, z);
            d = Math.min(d, 1 + out(a, t, 9, SLIDE_AT - 4, 18, SLIDE_AT + 4));
        }
        return d;
    }

    // ------------------------------------------------------------------------------------------------ on the deck

    /** The deck's columns that belong to a way down, a basin or a round terrace; false if this one belongs to none. {@code r} comes with the zone's own column in it. */
    static boolean island(PoolBuilder b, Plan p, int x, int z, Raw r) {
        boolean open = !r.solid;
        int ceil = open && r.ceil >= D + 5 ? r.ceil : D + 5;
        if (!open && (p.zone == HALL || p.zone == DARK || p.zone == FLOOD || p.zone == FOREST))      // where a pillar stood: the hall's own ceiling
            for (int k = 1; k <= 2; k++) {
                Raw n = new Raw();
                natural(b, p.zone, x + k, z + k, n);
                if (!n.solid) {
                    ceil = Math.max(ceil, n.ceil);
                    break;
                }
            }
        if (p.well != null) {
            int lx = x - p.well[0], lz = z - p.well[1];
            if (lx >= -2 && lx <= 8 && lz >= -2 && lz <= 8) {
                if (lx >= 2 && lx <= 4 && lz >= 2 && lz <= 4) return solid(r);
                deck(r, ceil);
                r.noFloor = lx >= 0 && lx < 7 && lz >= 0 && lz < 7;
                return true;
            }
        }
        if (p.ladder != null && out(x, z, p.ladder[0] - 2, p.ladder[1] - 2, p.ladder[0] + 2, p.ladder[1] + 2) == 0) {
            deck(r, ceil);
            r.noFloor = x == p.ladder[0] && z == p.ladder[1];
            if (out(x, z, p.ladder[0], p.ladder[1], p.ladder[0], p.ladder[1]) == 1) r.fm = PoolStyle.COPING.defaultBlockState();
            return true;
        }
        if (p.fall != null) {
            int d = out(x, z, p.fall[0], p.fall[1], p.fall[0], p.fall[1]);
            if (d <= 3) {
                deck(r, ceil);
                if (d <= 1) {
                    r.floor = d == 0 ? FALL_CEIL - 1 : D - 3;
                    r.water = D - 1;
                    r.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
                    r.noFloor = d == 0;
                } else if (d == 2) r.fm = PoolStyle.COPING.defaultBlockState();
                return true;
            }
        }
        if (p.hole != null) {
            double d = holeDist(p, x, z);
            if (d < 11) {
                deck(r, Math.max(ceil, D + 10));
                if (d < 8) {
                    r.floor = D - 1 - p.depth;
                    r.water = p.glass ? D - 4 : D - 1;
                    r.fm = BackroomsMod.DARK_POOL_TILE.defaultBlockState();
                    r.dark = D - 14;
                    if (p.glass) {
                        r.mid = D - 1;
                        r.thick = 2;
                        r.midm = PoolStyle.GLASS.defaultBlockState();
                    }
                } else if (d < 9 && p.basin) {                                          // a ledge to stand on, a block down, round the lip
                    r.floor = D - 2;
                    r.water = D - 1;
                    r.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
                } else if (d < 10) r.fm = PoolStyle.COPING.defaultBlockState();
                if (d < 8 && Math.floorMod(x, 4) == 1 && Math.floorMod(z, 4) == 1) {
                    r.cm = PoolStyle.SKY.get(0).defaultBlockState().setValue(PoolStyle.FACE, Direction.DOWN);
                    r.glow = 6;
                }
                return true;
            }
        }
        if (p.spiral != null) {
            double d = spiralDist(p, x, z);
            if (d < 10) {
                int lx = x - p.spiral[0], lz = z - p.spiral[1];
                if (lx >= 2 && lx <= 4 && lz >= 2 && lz <= 4) return solid(r);
                deck(r, ceil);
                boolean in = lx >= 0 && lx < 7 && lz >= 0 && lz < 7;
                if (d < 9 && !(in && RoundStair.step(lx, lz) < 7)) {              // the round terrace, open over the stair's last steps
                    r.mid = TERRACE_TOP;
                    r.midm = (d >= 8 ? PoolStyle.COPING : PoolStyle.TILE).defaultBlockState();
                }
                return true;
            }
        }
        return false;
    }

    private static boolean solid(Raw r) {
        r.solid = true;
        r.post = null;
        r.win = null;
        r.wm = null;
        r.fin = null;
        r.built = true;
        return true;
    }

    /** Plain dry deck at its own height. */
    private static void deck(Raw r, int ceil) {
        r.solid = false;
        r.post = null;
        r.win = null;
        r.floor = D - 1;
        r.ceil = ceil;
        r.water = Integer.MIN_VALUE;
        r.fm = null;
        r.fin = null;
        r.built = true;
    }

    /** Whether this column is under a walkway. */
    static boolean onWalkway(Plan p, int x, int z) {
        for (int s = 0; s < 4; s++) if ((p.sides >> s & 1) != 0 && from(s, x, z) >= EDGE && from(s, x, z) <= 5) return minFrom(x, z) >= EDGE;
        return false;
    }

    private static int minFrom(int x, int z) {
        return Math.min(Math.min(from(0, x, z), from(1, x, z)), Math.min(from(2, x, z), from(3, x, z)));
    }

    /** The step (1 to 6) of a walkway's stair here, 7 on its landing; 0: none. */
    private static int stairAt(Plan p, int x, int z) {
        for (int s = 0; s < 4; s++) {
            if ((p.sides >> s & 1) == 0) continue;
            int a = from(s, x, z), t = along(s, x, z) - STAIR_AT;
            if ((a == 6 || a == 7) && t >= 0 && t <= 7) return Math.min(7, t + 1);
        }
        return 0;
    }

    /** The column a walkway's stair starts from. */
    private static boolean stairFoot(Plan p, int x, int z) {
        for (int s = 0; s < 4; s++) if ((p.sides >> s & 1) != 0 && (from(s, x, z) == 6 || from(s, x, z) == 7) && along(s, x, z) == STAIR_AT - 1) return true;
        return false;
    }

    /** The upper floor's walkway, its stairs and the slide's pool, over the zone's own column; and the manhole's shaft. */
    static void upper(PoolBuilder b, Plan p, int x, int z, Raw r) {
        if (p.upper()) {
            int k = stairAt(p, x, z);
            if (k > 0) {
                int ceil = r.solid ? D + 12 : r.ceil;
                deck(r, ceil);
                r.floor = D - 1 + Math.min(6, k);
                r.cm = null;
                r.glow = 0;
            } else if (!r.solid && minFrom(x, z) <= STRIP) {
                r.built = stairFoot(p, x, z);                            // the strip by the walls is level and dry
                if (r.floor != D - 1 || r.water != Integer.MIN_VALUE) {
                    r.floor = D - 1;
                    r.water = Integer.MIN_VALUE;
                    r.fm = null;
                }
                if (onWalkway(p, x, z) && r.ceil >= GALLERY + 4) {
                    r.mid = GALLERY;
                    r.glow = 0;
                    int t = minFrom(x, z) == from(0, x, z) || minFrom(x, z) == from(1, x, z) ? Math.floorMod(z, 16) : Math.floorMod(x, 16);
                    r.midm = (minFrom(x, z) == 3 && t == 6 ? BackroomsMod.POOL_LIGHT : PoolStyle.TILE).defaultBlockState();
                }
            }
            if (p.slide >= 0) {
                int a = from(p.slide, x, z), t = along(p.slide, x, z) - SLIDE_AT;
                if (a >= 9 && a <= 18 && Math.abs(t) <= 4) {
                    deck(r, r.solid ? D + 12 : r.ceil);
                    if (a >= 12 && a <= 16 && Math.abs(t) <= 2) {
                        r.floor = D - 4;
                        r.water = D - 1;
                        r.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
                    } else if (a >= 11 && a <= 17 && Math.abs(t) <= 3) r.fm = PoolStyle.COPING.defaultBlockState();
                }
            }
        }
        if (p.manhole) {
            int[] q = p.exit();
            if (x == q[0] && z == q[1]) {
                int ceil = (r.solid ? D + 5 : r.ceil) + 6, mid = r.mid;
                deck(r, ceil);
                r.cm = PoolBlocks.MANHOLE.defaultBlockState();
                r.glow = 0;
                if (p.upper()) {
                    r.mid = mid;
                    r.midm = PoolStyle.TILE.defaultBlockState();
                }
            } else if (!p.upper() && x == q[0] && z == q[1] - 1) solid(r);
        }
    }

    // ------------------------------------------------------------------------------------------------ the lower floor

    /** Whether any way down (or the basin's rock) comes within a block of this square of the lower floor. */
    private static boolean busy(Plan p, int x0, int z0, int x1, int z1) {
        int[][] q = {{p.well[0] - 2, p.well[1] - 2, p.well[0] + 8, p.well[1] + 8}, {p.ladder[0] - 2, p.ladder[1] - 2, p.ladder[0] + 2, p.ladder[1] + 2},
                p.fall == null ? null : new int[]{p.fall[0] - 3, p.fall[1] - 3, p.fall[0] + 3, p.fall[1] + 3},
                p.hole == null ? null : new int[]{p.hole[0] - 18, p.hole[1] - 18, p.hole[0] + 18, p.hole[1] + 18}};
        for (int[] s : q) if (s != null && s[0] <= x1 + 1 && s[2] >= x0 - 1 && s[1] <= z1 + 1 && s[3] >= z0 - 1) return true;
        return false;
    }

    /** One column of the lower floor (solid rock if the region has none). */
    static Col lower(PoolBuilder b, int x, int z) {
        Plan p = planAt(b, x, z);
        Col c = new Col();
        c.kind = Col.SOLID;
        if (p.lower == NONE) return c;
        double hd = p.hole == null ? 99 : holeDist(p, x, z);
        if (hd < 8) {                                                                  // the basin itself: the deck's columns go down through here
            c.kind = Col.SKIP;
            return c;
        }
        int u = Math.floorMod(x, R), v = Math.floorMod(z, R);
        boolean green = b.unit(p.rx, p.rz, 520) < 0.5;
        BlockState wall = (switch (p.lower) {
            case PLANT, SERVICE -> PoolStyle.GREY;
            case UNDERCROFT -> BackroomsMod.DARK_POOL_TILE;
            default -> green ? PoolStyle.GREEN : PoolStyle.CREAM;
        }).defaultBlockState();
        // the stairwell: open all the way up through the deck
        int lx = x - p.well[0], lz = z - p.well[1];
        if (lx >= -2 && lx <= 8 && lz >= -2 && lz <= 8) {
            if (lx >= 2 && lx <= 4 && lz >= 2 && lz <= 4) return c;
            boolean in = lx >= 0 && lx < 7 && lz >= 0 && lz < 7;
            open(c, LW - 1, in ? D - 1 : LW + 5, Integer.MIN_VALUE, wall);
            c.noCeil = in;
            c.built = true;
            if (lx == 7 && lz == 7) c.cm = BackroomsMod.POOL_LIGHT.defaultBlockState();
            return c;
        }
        if (out(x, z, p.ladder[0] - 2, p.ladder[1] - 2, p.ladder[0] + 2, p.ladder[1] + 2) == 0) {
            if (z == p.ladder[1] && x == p.ladder[0] - 1) return c;                       // what the ladder is fixed to
            boolean in = x == p.ladder[0] && z == p.ladder[1];
            open(c, LW - 1, in ? D - 1 : LW + 4, Integer.MIN_VALUE, wall);
            c.noCeil = in;
            c.built = true;
            if (x == p.ladder[0] + 1 && z == p.ladder[1] + 1) c.cm = BackroomsMod.POOL_LIGHT.defaultBlockState();
            return c;
        }
        // the swim-through from the basin: out of its wall, under, and up into a square pool
        if (p.basin) {
            boolean south = Math.floorMod(p.hole[1], R) < 64;
            int dx = x - p.hole[0], dz = south ? z - p.hole[1] : p.hole[1] - 1 - z;
            if (dx >= -2 && dx <= 1 && dz >= 7 && dz <= 16) {
                boolean pit = dz >= 14;
                open(c, LW - 7, pit ? LW + 4 : LW - 4, pit ? LW - 1 : LW - 5, wall);
                c.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
                if (dz == 15 && dx == 0) c.fm = PoolBlocks.BLUE_GLOW.defaultBlockState();
                c.built = true;
                return c;
            }
        }
        if (hd < 11) return c;
        boolean inFall = false;
        if (p.fall != null) {
            int d = out(x, z, p.fall[0], p.fall[1], p.fall[0], p.fall[1]);
            inFall = d <= 3;
            if (d <= 1) {
                open(c, LW - 4, FALL_CEIL, LW - 1, wall);
                c.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
                if (d == 0) {
                    c.noCeil = true;
                    c.fallLo = LW;
                    c.fallHi = FALL_CEIL;
                }
                c.built = true;
                return c;
            }
        }
        switch (p.lower) {
            case PLANT -> plant(b, p, x, z, u, v, c, wall);
            case SERVICE -> service(p, x, z, u, v, c, wall);
            case UNDERCROFT -> undercroft(b, p, x, z, u, v, c, wall);
            default -> darkDeep(b, p, x, z, u, v, c, wall);
        }
        if (inFall && (c.kind != Col.OPEN || c.floor != LW - 1)) open(c, LW - 1, FALL_CEIL, Integer.MIN_VALUE, wall);
        return c;
    }

    private static void open(Col c, int floor, int ceil, int water, BlockState m) {
        c.kind = Col.OPEN;
        c.floor = floor;
        c.ceil = ceil;
        c.water = water;
        c.fm = c.cm = c.wm = m;
    }

    /** Plant rooms: a grid of rooms 14 across and 7 high in grey tile, 4-wide openings between them, a balance tank in some (a tiled box of water you can climb into). */
    private static void plant(PoolBuilder b, Plan p, int x, int z, int u, int v, Col c, BlockState wall) {
        if (u < 18 || u > 111 || v < 18 || v > 111) return;
        int mx = u % 16, mz = v % 16;
        boolean wx = mx < 2, wz = mz < 2;
        if (wx && wz || wx && (mz < 7 || mz > 10) || wz && (mx < 7 || mx > 10)) return;
        open(c, LW - 1, LW + (wx || wz ? 4 : 7), Integer.MIN_VALUE, wall);
        if (mx == 9 && mz == 9) c.cm = BackroomsMod.POOL_LIGHT.defaultBlockState();
        int[] t = tank(b, p, x, z);
        if (t != null) {
            int d = Math.max(Math.abs(x - t[0]), Math.abs(z - t[1]));
            if (d <= 3) {
                c.built = true;
                c.floor = d == 3 ? LW + 1 : LW - 1;
                if (d < 3) {
                    c.water = LW + 1;
                    c.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
                } else c.fm = PoolStyle.COPING.defaultBlockState();
            }
        }
    }

    /** The middle of the balance tank of this plant room, or null. */
    private static int[] tank(PoolBuilder b, Plan p, int x, int z) {
        int gx = Math.floorDiv(x, 16), gz = Math.floorDiv(z, 16);
        if (b.unit(gx, gz, 521) > 0.35 || busy(p, gx * 16 + 2, gz * 16 + 2, gx * 16 + 15, gz * 16 + 15)) return null;
        return new int[]{gx * 16 + 12, gz * 16 + 12};
    }

    /** Service tunnels: low passages 4 wide on a grid of 32, a gutter of water along one side of each, a dim lamp now and then. */
    private static void service(Plan p, int x, int z, int u, int v, Col c, BlockState wall) {
        if (u < 12 || u > 111 || v < 12 || v > 111) return;
        int mx = u % 32, mz = v % 32;
        boolean ax = mz >= 12 && mz <= 15, az = mx >= 12 && mx <= 15;
        if (!ax && !az) return;
        open(c, LW - 1, LW + 4, Integer.MIN_VALUE, wall);
        if (ax && az) return;
        int t = ax ? mx : mz, m = ax ? mz : mx;
        if (m == 15 && !busy(p, x, z, x, z)) {
            c.floor = LW - 2;
            c.water = LW - 1;
            c.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
            c.built = true;                                                              // (a gutter: no stair in it)
        }
        if (t == 28 && m == 13) c.cm = BackroomsMod.POOL_LIGHT.defaultBlockState();
    }

    /** The flooded undercroft: a low dark cellar of square piers standing in water, waist deep and in places over your head, almost no light. */
    private static void undercroft(PoolBuilder b, Plan p, int x, int z, int u, int v, Col c, BlockState wall) {
        if (u < 14 || u > 113 || v < 14 || v > 113 || u % 8 < 2 && v % 8 < 2) return;
        int dry = Math.min(out(x, z, p.well[0] - 2, p.well[1] - 2, p.well[0] + 8, p.well[1] + 8), out(x, z, p.ladder[0] - 2, p.ladder[1] - 2, p.ladder[0] + 2, p.ladder[1] + 2));
        int depth = Math.min(dry, b.noise(x, z, 11, 522) > 0.62 ? 2 : 1);
        open(c, LW - 1 - depth, LW + 3, LW - 1, wall);
        if (u % 16 == 12 && v % 16 == 12) c.fm = PoolBlocks.BLUE_GLOW.defaultBlockState();
    }

    /** The dark deep (photos 09 and 20): a dim hall of square pillars, sunk pools with lamps in their floors, light boxes in the ceiling of which half are dead. */
    private static void darkDeep(PoolBuilder b, Plan p, int x, int z, int u, int v, Col c, BlockState wall) {
        if (u < 14 || u > 113 || v < 14 || v > 113 || u % 12 < 2 && v % 12 < 2) return;
        open(c, LW - 1, LW + 7, Integer.MIN_VALUE, wall);
        int gx = Math.floorDiv(x, 24), gz = Math.floorDiv(z, 24), mx = Math.floorMod(x, 24), mz = Math.floorMod(z, 24);
        if (mx == 6 && mz == 6 && b.unit(gx, gz, 523) < 0.5) c.cm = BackroomsMod.POOL_LIGHT.defaultBlockState();
        int ring = Math.min(Math.min(mx - 5, 19 - mx), Math.min(mz - 5, 19 - mz));
        if (ring > 0 && b.unit(gx, gz, 524) < 0.55 && !busy(p, gx * 24 + 5, gz * 24 + 5, gx * 24 + 19, gz * 24 + 19) && gx * 24 >= p.rx * R + 12 && gx * 24 + 24 <= p.rx * R + 116
                && gz * 24 >= p.rz * R + 12 && gz * 24 + 24 <= p.rz * R + 116) {
            c.floor = LW - 1 - Math.min(4, ring);
            c.water = LW - 1;
            c.fm = (mx == 12 && mz % 4 == 0 && ring > 3 ? BackroomsMod.POOL_LIGHT : PoolStyle.POOL_FLOOR).defaultBlockState();
        }
    }

    // ------------------------------------------------------------------------------------------------ what goes in last

    /** Rails, steps, ladders, slides, lamps down a basin, pipes and the stain, for one cell. */
    static void things(PoolBuilder b, int i, int j) {
        int x0 = i * CELL, z0 = j * CELL;
        Plan p = planAt(b, x0, z0);
        BlockState rail = PoolStyle.slab(PoolStyle.COPING).defaultBlockState();
        if (in(p.well, x0, z0)) {
            b.spiral(p.well[0], p.well[1], LW, D);
            for (int k = -1; k <= 7; k++)
                for (int[] q : new int[][]{{p.well[0] + k, p.well[1] - 1}, {p.well[0] + k, p.well[1] + 7}, {p.well[0] - 1, p.well[1] + k}, {p.well[0] + 7, p.well[1] + k}})
                    if (!(q[1] == p.well[1] - 1 && (q[0] == p.well[0] + 3 || q[0] == p.well[0] + 4))) b.put(q[0], D, q[1], rail);      // where the steps come out: no rail
            b.stairs++;
            b.stairSpots.add(new BlockPos(p.well[0], D, p.well[1]));
        }
        if (in(p.ladder, x0, z0)) {
            for (int y = LW; y <= D - 1; y++) b.put(p.ladder[0], y, p.ladder[1], PoolBlocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.EAST));
            b.ladders++;
            b.ladderSpots.add(new BlockPos(p.ladder[0], LW, p.ladder[1]));
        }
        if (in(p.fall, x0, z0)) {
            b.waterfalls++;
            b.waterfallSpots.add(new BlockPos(p.fall[0], D - 1, p.fall[1]));
        }
        if (in(p.hole, x0, z0)) lamps(b, p);
        if (in(p.spiral, x0, z0)) b.spiral(p.spiral[0], p.spiral[1], D, TERRACE_TOP + 1);
        for (int x = x0; x < x0 + CELL; x++)
            for (int z = z0; z < z0 + CELL; z++) {
                Col c = b.column(PoolBuilder.MAIN, x, z);
                if (c.kind != Col.OPEN) continue;
                if (c.mid == TERRACE_TOP && p.spiral != null && spiralDist(p, x, z) >= 8) b.put(x, TERRACE_TOP + 1, z, rail);
                if (c.mid != GALLERY || !p.upper()) continue;
                boolean lip = false;                                                     // a low wall along the walkway's open side, but not at its stairs or its slide
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    int nx = x + d.getStepX(), nz = z + d.getStepZ();
                    Col n = b.column(PoolBuilder.MAIN, nx, nz);
                    if (n.kind != Col.OPEN || n.mid == GALLERY) continue;
                    if (stairAt(p, nx, nz) >= 6 || p.slide >= 0 && from(p.slide, nx, nz) == 6 && along(p.slide, nx, nz) == SLIDE_AT) {
                        lip = false;
                        break;
                    }
                    lip = true;
                }
                if (lip) {
                    b.put(x, GALLERY + 1, z, rail);
                    int t = Math.floorMod(from(0, x, z) == 5 || from(1, x, z) == 5 ? z : x, 8);
                    if (t == 0 && c.floor == D - 1) for (int y = D; y < GALLERY; y++) b.put(x, y, z, PoolStyle.plan(PoolStyle.Plan.COLUMN_SLIM).defaultBlockState());
                }
            }
        if (p.slide >= 0) slide(b, p, x0, z0);
        if (p.manhole && in(p.exit(), x0, z0)) {
            int[] q = p.exit();
            Col c = b.column(PoolBuilder.MAIN, q[0], q[1]);
            for (int y = p.upper() ? GALLERY + 1 : D; y < c.ceil; y++)
                b.put(q[0], y, q[1], PoolBlocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, p.upper() ? Direction.EAST : Direction.SOUTH));
            b.exits++;
            b.exitSpots.add(new BlockPos(q[0], c.ceil, q[1]));
        }
        if (p.lower == PLANT || p.lower == SERVICE) pipes(b, p, x0, z0);
        stain(b, p, i, j);
        if (b.inMaze(x0, z0)) b.maze(Math.floorDiv(i, 2), Math.floorDiv(j, 2)).things().build(i, j);
    }

    static boolean in(int[] q, int x0, int z0) {
        return q != null && q[0] >= x0 && q[0] < x0 + CELL && q[1] >= z0 && q[1] < z0 + CELL;
    }

    /** Lamps set in a basin's wall in rings: eight near the top, fewer and farther between as it goes down, one on the bottom. (Over a glass floor's: as bright all the way.) */
    private static void lamps(PoolBuilder b, Plan p) {
        int[] at = {5, 11, 18, 26, 36}, n = {8, 6, 4, 2, 1};
        for (int k = 0; k < at.length; k++) {
            int y = D - 1 - at[k];
            if (y <= D - 1 - p.depth + 1) continue;
            int m = p.glass ? 8 : n[k];
            for (int q = 0; q < m; q++) {
                double a = (q + 0.5 * k) * 2 * Math.PI / m + 0.4;
                for (double s = 7; s < 10; s += 0.25) {
                    int x = (int) Math.floor(p.hole[0] + Math.cos(a) * s), z = (int) Math.floor(p.hole[1] + Math.sin(a) * s);
                    if (holeDist(p, x, z) < 8) continue;
                    if (y >= LW - 7 && y <= LW - 4 && b.column(PoolBuilder.LOWER, x, z).kind == Col.OPEN) break;       // not in the mouth of the swim-through
                    b.put(x, y, z, PoolBlocks.BLUE_GLOW.defaultBlockState());
                    break;
                }
            }
        }
        b.put(p.hole[0], D - 1 - p.depth, p.hole[1], PoolBlocks.BLUE_GLOW.defaultBlockState());
    }

    /** The slide: a trough of coloured plastic from the walkway's edge down six blocks to the pool under it. It is a real slope, and it carries you. */
    private static void slide(PoolBuilder b, Plan p, int x0, int z0) {
        int s = p.slide;
        for (int a = 6; a <= 11; a++)
            for (int t = -1; t <= 1; t++) {
                int w = s == 0 || s == 2 ? a : R - 1 - a, l = SLIDE_AT + t;
                int x = p.rx * R + (s < 2 ? w : l), z = p.rz * R + (s < 2 ? l : w), y = GALLERY - (a - 6);
                if (x < x0 || x >= x0 + CELL || z < z0 || z >= z0 + CELL) continue;
                BlockState side = PoolBlocks.SLIDES.get(Math.floorMod(p.rx + p.rz, 4)).defaultBlockState();
                b.put(x, y - 1, z, side);
                if (t != 0) {
                    b.put(x, y, z, side);
                    b.put(x, y + 1, z, side);
                } else b.put(x, y, z, PoolStyle.SLIDE.defaultBlockState().setValue(PoolStyle.SlopeBlock.FACING, toWall(s)));
                if (a == 6 && t == 0) {
                    b.slides++;
                    b.slideSpots.add(new BlockPos(x, y, z));
                }
            }
    }

    /** Pipes under the ceilings of the plant rooms and service tunnels, down into the balance tanks, and a pump panel by most openings. */
    private static void pipes(PoolBuilder b, Plan p, int x0, int z0) {
        BlockState pipe = PoolStyle.PIPE.defaultBlockState();
        for (int x = x0; x < x0 + CELL; x++)
            for (int z = z0; z < z0 + CELL; z++) {
                Col c = b.column(PoolBuilder.LOWER, x, z);
                if (c.kind != Col.OPEN || c.noCeil || busy(p, x, z, x, z)) continue;
                int u = Math.floorMod(x, R), v = Math.floorMod(z, R);
                if (p.lower == SERVICE) {
                    boolean ax = v % 32 >= 12 && v % 32 <= 15, az = u % 32 >= 12 && u % 32 <= 15;
                    if (ax && v % 32 == 12) b.put(x, c.ceil - 1, z, pipe.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
                    else if (az && !ax && u % 32 == 12) b.put(x, c.ceil - 1, z, pipe.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
                } else {
                    int[] t = tank(b, p, x, z);
                    if (t != null && x == t[0] - 4 && z == t[1])                          // up the side of the tank
                        for (int y = LW; y <= LW + 1; y++) b.put(x, y, z, PoolBlocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
                    if (t != null && x == t[0] && z == t[1] + 1)
                        for (int y = c.water + 1; y < c.ceil; y++) b.put(x, y, z, pipe.setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
                    else if (c.ceil == LW + 7 && (v % 16 == 4 || v % 16 == 5)) b.put(x, c.ceil - 1, z, pipe.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
                    else if (c.ceil == LW + 7 && u % 16 == 2 && v % 16 == 12 && c.floor == LW - 1)
                        b.put(x, LW + 1, z, PoolBlocks.PUMP_PANEL.defaultBlockState().setValue(net.lal.backrooms.level94.DecorBlock.FACING, Direction.EAST));
                }
            }
    }

    /** The rarest thing of all: a faded reddish patch on a floor of the dark deep or one of the dimmer areas. Nothing comes of it. */
    private static void stain(PoolBuilder b, Plan p, int i, int j) {
        boolean dim = p.lower == DARKDEEP || p.zone == DARK || p.zone == LANE || p.zone == CHILDREN;
        if (!dim || b.unit(i, j, 530) >= PoolConfig.get().stainRate) return;
        int L = p.lower == DARKDEEP ? PoolBuilder.LOWER : PoolBuilder.MAIN;
        for (int k = 0; k < 200; k++) {
            int x = i * CELL + 4 + (int) Math.floorMod(b.hash(i, j * 211 + k, 531), CELL - 8), z = j * CELL + 4 + (int) Math.floorMod(b.hash(i * 211 + k, j, 532), CELL - 8);
            if (!stainable(b, L, x, z)) continue;
            int floor = b.column(L, x, z).floor;
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++)
                    if ((dx == 0 && dz == 0 || b.unit(x + dx, z + dz, 533) < 0.45) && stainable(b, L, x + dx, z + dz) && b.column(L, x + dx, z + dz).floor == floor)
                        b.put(x + dx, floor, z + dz, PoolStyle.FADED.defaultBlockState());
            b.stains.add(new BlockPos(x, floor, z));
            return;
        }
    }

    private static boolean stainable(PoolBuilder b, int L, int x, int z) {
        Col c = b.column(L, x, z);
        return c.kind == Col.OPEN && !c.built && c.step == null && !c.noFloor && c.mid == Col.NO_MID && (c.water == Integer.MIN_VALUE || c.water == c.floor + 1);
    }

    // ------------------------------------------------------------------------------------------------ where you are, and where things are

    /** The kind of lower floor (or -1: in a deep basin, or 0: neither) at a spot. */
    public static int under(PoolBuilder b, int x, double y, int z) {
        if (y >= TOP + 2) return 0;
        Plan p = planAt(b, x, z);
        if (p.basin && holeDist(p, x, z) < 9) return -1;
        return p.lower;
    }

    /** Whether a spot is in the water of a deep basin, at any depth. */
    static boolean inBasin(PoolBuilder b, int x, double y, int z) {
        Plan p = planAt(b, x, z);
        return p.basin && y < D && holeDist(p, x, z) < 8;
    }

    /** The old area kind (for the ambience) of a lower floor. */
    static int area(int under) {
        return switch (under) {
            case PLANT -> PoolBuilder.SHAFTS;
            case SERVICE -> PoolBuilder.TUNNELS;
            case UNDERCROFT -> PoolBuilder.DROWNED;
            default -> PoolBuilder.DEEP;
        };
    }

    public static final List<String> THINGS = List.of("plant_rooms", "service_tunnels", "undercroft", "dark_deep", "deep_basin", "walkway", "manhole");

    /** The nearest regions (worked out, whether or not they are built) with a thing: where to stand for it. */
    public static List<BlockPos> find(PoolBuilder b, String thing, int x, int z) {
        List<BlockPos> out = new ArrayList<>();
        int rx = Math.floorDiv(x, R), rz = Math.floorDiv(z, R);
        long until = System.nanoTime() + 1_500_000_000L;
        for (int d = 0; d <= 40 && out.size() < 4 && System.nanoTime() < until; d++)
            for (int i = -d; i <= d; i++)
                for (int j = -d; j <= d; j++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) != d) continue;
                    if (b.real((rx + i) * 2, (rz + j) * 2) == 4 != (b.stack != null)) continue;         // (the stack's floors, and ground from before, each by its own builder)
                    boolean maze = b.mazeRegion(rx + i, rz + j), open = false;                 // (a region can be part maze, part older floor: each thing counts only where it is)
                    for (int c = 0; c < 4; c++) open |= !b.inMaze((rx + i) * R + (c & 1) * CELL, (rz + j) * R + (c >> 1) * CELL);
                    BlockPos q = maze ? spot(b.maze(rx + i, rz + j).plan, thing) : null;
                    if (q == null && open) {
                        q = spot(plan(b, rx + i, rz + j), thing);
                        if (q != null && b.inMaze(q.getX(), q.getZ())) q = null;
                    }
                    if (q != null) out.add(q);
                }
        return out;
    }

    private static BlockPos spot(Plan p, String thing) {
        for (int k = 1; k < LOWER_NAMES.length; k++)
            if (LOWER_NAMES[k].equals(thing)) return p.lower == k ? new BlockPos(p.well[0] - 1, LW, p.well[1] - 1) : null;
        return switch (thing) {
            case "deep_basin" -> p.basin ? new BlockPos(p.hole[0] - 10, D, p.hole[1]) : null;
            case "glass_floor" -> p.glass ? new BlockPos(p.hole[0] - 10, D, p.hole[1]) : null;
            case "walkway" -> p.upper() ? new BlockPos(stairX(p), D, stairZ(p)) : null;
            case "manhole" -> !p.manhole ? null : p.upper() ? new BlockPos(p.exit()[0] + 1, GALLERY + 1, p.exit()[1]) : new BlockPos(p.exit()[0], D, p.exit()[1] + 1);
            default -> null;
        };
    }

    /** The foot of the first walkway stair. */
    static int stairX(Plan p) {
        int s = Integer.numberOfTrailingZeros(p.sides);
        return p.rx * R + (s == 0 ? 6 : s == 1 ? R - 7 : STAIR_AT - 2);
    }

    static int stairZ(Plan p) {
        int s = Integer.numberOfTrailingZeros(p.sides);
        return p.rz * R + (s == 2 ? 6 : s == 3 ? R - 7 : STAIR_AT - 2);
    }
}
