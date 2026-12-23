package net.lal.backrooms.pools;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import static net.lal.backrooms.pools.DeckLayout.*;

/**
 * Stage 4, the rest of the families: the photo families (light corridors 08/13/10, narrow pool corridors 19, split-level channels 11, the dark deep 09/20, the infinity view 18)
 * and the lore areas that need nothing but the floor plan (tiled corridors, stepped basins, pillar forests, lap halls and the competition hall, drained pools, the long lane,
 * children's pools, wave pools, bathhouses and hot tub rooms). Every number here is a [DEFAULT]: the author gave the family names and the photos, not the sizes.
 * The areas that need lower floors or fittings (plant rooms, service tunnels, undercrofts, deep basins, the glass floor, changing rooms, skylight courts' mezzanines) are
 * stages 5 and 6.
 */
final class DeckFamilies {
    private DeckFamilies() {}

    static void build(int zone, PoolBuilder b, int x, int z, Raw r) {
        switch (zone) {
            case LIGHT -> light(b, x, z, r);
            case NARROW -> narrow(b, x, z, r);
            case CHANNELS -> channels(b, x, z, r);
            case DARK -> dark(b, x, z, r);
            case INFINITY -> infinity(b, x, z, r);
            case CORRIDOR -> corridor(b, x, z, r);
            case BASINS -> basins(b, x, z, r);
            case FOREST -> forest(b, x, z, r);
            case LAP -> lap(b, x, z, r);
            case DRAINED -> drained(b, x, z, r);
            case LANE -> lane(b, x, z, r);
            case CHILDREN -> children(b, x, z, r);
            case WAVE -> wave(b, x, z, r);
            default -> bath(b, x, z, r);
        }
    }

    private static final int R = DeckLayout.R;

    private static BlockState sky(int kind, Direction face) {
        return PoolStyle.SKY.get(kind).defaultBlockState().setValue(PoolStyle.FACE, face);
    }

    /** A pool depth that grows by at most one block per column away from the wall: no cliff between the dry doorway and the water. */
    private static int dep(int want, int e) {
        return Math.max(0, Math.min(want, e - 3));
    }

    private static boolean doorLine(int c) {
        int m = Math.floorMod(c, 32);
        return m >= 12 && m <= 15;
    }

    // ------------------------------------------------------------------------------------------------ light corridors (08, 13, 10)

    /**
     * A grid of corridors 6 wide every 32 blocks (the region doorways open into them), ceiling 8 over the deck, lit by windows set into the walls: round portholes (08), tall
     * slits with a skylight strip in the ceiling (13) or pairs of tall arched windows (10). Flooded to the knee, dry with a narrow gutter, or over dark still water.
     */
    private static void light(PoolBuilder b, int x, int z, Raw r) {
        int rx = Math.floorDiv(x, R), rz = Math.floorDiv(z, R);
        int kind = (int) (b.unit(rx, rz, 400) * 3), wet = (int) (b.unit(rx, rz, 401) * 3);
        int mx = Math.floorMod(x, 32), mz = Math.floorMod(z, 32);
        boolean cx = mx >= 11 && mx <= 16, cz = mz >= 11 && mz <= 16;
        if (cx || cz) {
            int e = edge(b, x, z);
            r.floor = D - 1;
            r.ceil = D + 8;
            if (e > 3) {
                if (wet == 0) {                                                       // flooded to the knee
                    r.floor = D - 2;
                    r.water = D - 1;
                } else if (wet == 1) {                                                // dry, with a narrow gutter of water down the middle
                    boolean gutter = cx && !cz ? mx >= 13 && mx <= 14 : cz && !cx ? mz >= 13 && mz <= 14 : false;
                    if (gutter) {
                        r.floor = D - 2;
                        r.water = D - 1;
                        r.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
                    }
                } else {                                                              // dark still water
                    r.floor = D - 1 - dep(2, e);
                    r.water = D - 1;
                    r.fm = BackroomsMod.DARK_POOL_TILE.defaultBlockState();
                }
            }
            if (kind == 1 && cx != cz) {                                              // a strip of skylight along the ceiling of a slit corridor
                int t = cx ? z : x;
                int m = cx ? mx : mz;
                if (m >= 13 && m <= 14 && Math.floorMod(t, 8) < 5) {
                    r.cm = sky(2, Direction.DOWN);
                    r.glow = 4;
                }
            }
            return;
        }
        r.solid = true;
        // a window in a wall column beside a corridor
        boolean beside = mx == 10 || mx == 17 || mz == 10 || mz == 17;
        if (!beside) return;
        int t = mx == 10 || mx == 17 ? z : x;
        int a = Math.floorMod(t, 4);
        switch (kind) {
            case 0 -> {
                if (a == 2) {
                    r.win = sky(3, Direction.NORTH);
                    r.winLo = 3;
                    r.winHi = 3;
                }
            }
            case 1 -> {
                if (a == 1) {
                    r.win = sky(1, Direction.NORTH);
                    r.winLo = 2;
                    r.winHi = 5;
                }
            }
            default -> {
                if (a == 1 || a == 2) {
                    r.win = sky(4, Direction.NORTH);
                    r.winLo = 2;
                    r.winHi = 6;
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ narrow pool corridors (19)

    /**
     * Narrow corridors of warm cream tile, 4 wide, along both axes every 32 blocks. Every 64 blocks a corridor widens into a pool that steps down into the water
     * (one block every 2 columns, to 3 deep) and up again beyond it, with a big lamp hanging over it and a round hole in the ceiling, a shaft of light, over the middle.
     */
    private static void narrow(PoolBuilder b, int x, int z, Raw r) {
        boolean ax = doorLine(z), az = doorLine(x);
        if (!ax && !az) {
            r.solid = true;
            r.wm = PoolStyle.CREAM.defaultBlockState();
            return;
        }
        BlockState cream = PoolStyle.CREAM.defaultBlockState();
        r.wm = cream;
        r.fm = cream;
        r.floor = D - 1;
        r.ceil = D + 5;
        if (ax == az) return;                                                         // a crossing
        int u = ax ? x : z, v = ax ? z : x;
        int pu = Math.floorMod(u, 64), m = Math.floorMod(v, 32);
        int e = edge(b, x, z);
        if (pu >= 18 && pu <= 29 && e > 3) {                                          // the pool: three steps down and up again
            int depth = Math.min(3, Math.min((pu - 18 + 2) / 2, (29 - pu + 2) / 2));
            if (depth > 0) {
                r.floor = D - 1 - depth;
                r.water = D - 1;
            }
            if (pu >= 22 && pu <= 25 && m >= 13 && m <= 14) {                         // the hole, with its shaft of light and the lamp
                r.ceil = D + 11;
                r.cm = sky(3, Direction.DOWN);
                r.glow = 6;
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ split-level channels (11)

    /** The floor offsets over the deck of one 24-block period across the channels: a low channel, a bank, steps up to a plateau, an upper channel, and back down. */
    private static final int[] CH = {-2, -2, -2, -2, -1, 0, 0, 1, 2, 3, 3, 2, 1, 1, 2, 3, 3, 2, 1, 0, 0, -1, -2, -2};

    /**
     * Turquoise channels at two heights (photo 11): a low channel 6 wide and 2 deep, banks, three steps up to a plateau three blocks higher with an upper channel 2 deep
     * running along it, all along x or z. The water of each channel stands level with its banks. Flat by the doorways.
     */
    private static void channels(PoolBuilder b, int x, int z, Raw r) {
        int rx = Math.floorDiv(x, R), rz = Math.floorDiv(z, R);
        boolean alongX = b.unit(rx, rz, 410) < 0.5;
        int u = alongX ? x : z, v = alongX ? z : x;
        int i = Math.floorMod(v, 24);
        int f0 = CH[i], calm = calm(b, x, z);
        boolean up = i >= 11 && i <= 14;
        if (up) f0 = calm <= 5 ? 3 : calm == 6 ? Math.max(f0, 2) : f0;                  // the upper channel's ends: closed by the plateau, so its water stays in
        int f = Math.max(-calm, Math.min(calm, f0));
        r.floor = D - 1 + f;
        r.ceil = D + 11;
        if (f < 0 || f == f0) {
            if (f < 0) r.water = D - 1;                                               // the low channel
            else if (up && calm >= 6) r.water = D + 2;                                // the upper one
            if (r.water != Integer.MIN_VALUE) r.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
        }
        if ((f0 == -2 || f0 == 1 && i >= 12 && i <= 13) && Math.floorMod(u, 8) >= 1 && Math.floorMod(u, 8) <= 5 && f == f0) {
            r.cm = sky(2, Direction.DOWN);
            r.glow = 5;
        }
    }

    // ------------------------------------------------------------------------------------------------ the dark deep (09, 20)

    /**
     * The dark deep, on the main floor for now (the lower floors it belongs under are stage 5): a pool hall in dark tile, dim and low. Dim warm (09): square pillars, lamps
     * in the pool floor and square ceiling light boxes, few. Dark green (20): fat round columns, a few fluorescent strips in the ceiling.
     */
    private static void dark(PoolBuilder b, int x, int z, Raw r) {
        int rx = Math.floorDiv(x, R), rz = Math.floorDiv(z, R);
        boolean green = b.unit(rx, rz, 420) < 0.5;
        BlockState dark = (green ? PoolStyle.GREEN : PoolStyle.CREAM).defaultBlockState();   // (dark green tile for 20; the warm cream of 09 goes dim under the deep's own light)
        hall(b, x, z, r);
        r.cm = null;
        r.glow = 0;
        r.wm = dark;
        if (r.solid) return;
        r.fm = dark;
        r.ceil = Math.min(r.ceil, D + 8);
        int mx = Math.floorMod(x, 16), mz = Math.floorMod(z, 16);
        if (green) {
            if (mz == 8 && mx >= 4 && mx <= 11 && Math.floorMod(Math.floorDiv(x, 16), 2) == 0) {   // a fluorescent strip
                r.cm = sky(2, Direction.DOWN);
                r.glow = 3;
            }
        } else {
            if (mx == 8 && mz == 8) {                                                // a square ceiling light box
                r.cm = BackroomsMod.POOL_LIGHT.defaultBlockState();
                r.glow = 3;
            } else if (r.water != Integer.MIN_VALUE && mx == 4 && mz == 4) {         // a lamp in the pool floor
                r.fm = BackroomsMod.POOL_LIGHT.defaultBlockState();
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ the infinity view (18)

    /**
     * A wall across the region, four thick, with a ten-wide arch in it. On one side a dim hall with a deep pool; through the arch, a bright hall twelve blocks higher
     * under a roof of skylight slats, shin-deep in water. It is a dead end: the far hall has no other way on than the region's own doorways.
     */
    private static void infinity(PoolBuilder b, int x, int z, Raw r) {
        int rx = Math.floorDiv(x, R), rz = Math.floorDiv(z, R);
        boolean alongX = b.unit(rx, rz, 430) < 0.5;
        int u = Math.floorMod(alongX ? x : z, R), v = Math.floorMod(alongX ? z : x, R);
        int e = edge(b, x, z);
        if (u >= 56 && u <= 59) {                                                     // the dividing wall, with its arch
            double cu = v + 0.5 - 64.0;
            if (Math.abs(cu) < 5.0) {
                r.floor = D - 2;
                r.water = D - 1;
                r.ceil = D + 3 + (int) Math.floor(Math.sqrt(25 - cu * cu)) + 1;
                r.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
                return;
            }
            r.solid = true;
            return;
        }
        if (u < 56) {                                                                 // the dim hall with a deep pool
            r.floor = D - 1;
            r.ceil = D + 9;
            int pd = Math.min(3, Math.min(e - 3, Math.min(u - 8, 52 - u)));
            if (pd > 0) {
                r.floor = D - 1 - pd;
                r.water = D - 1;
                r.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
            }
            return;
        }
        r.floor = D - 1;                                                              // the bright hall
        r.ceil = D + 18;
        if (e > 3) {
            r.floor = D - 2;
            r.water = D - 1;
            r.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
        }
        int uu = u - 60;
        if (Math.floorMod(uu, 4) < 2 && Math.floorMod(v, 16) >= 3 && Math.floorMod(v, 16) <= 12 && e > 3) {   // the slatted roof
            r.cm = sky(2, Direction.DOWN);
            r.glow = 5;
        }
    }

    // ------------------------------------------------------------------------------------------------ lore areas

    /** Tiled corridors: 4 wide along both axes every 32, a running gutter in some stretches, raised sections that need a few steps, a lamp now and then. */
    private static void corridor(PoolBuilder b, int x, int z, Raw r) {
        boolean ax = doorLine(z), az = doorLine(x);
        if (!ax && !az) {
            r.solid = true;
            return;
        }
        r.floor = D - 1;
        r.ceil = D + 4;
        if (ax == az) return;
        int t = ax ? x : z, m = Math.floorMod(ax ? z : x, 32);
        int pt = Math.floorMod(t, 32);
        int e = edge(b, x, z);
        if (e <= 3) return;
        if (pt >= 18 && pt <= 27) r.floor = D;                                        // a raised stretch (steps at both ends)
        else if (pt >= 2 && pt <= 9 && m >= 13 && m <= 14) {                          // the gutter
            r.floor = D - 2;
            r.water = D - 1;
            r.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
        }
        if (Math.floorMod(t, 16) == 8 && m >= 13 && m <= 14) {
            r.cm = sky(0, Direction.DOWN);
            r.glow = 2;
        }
    }

    /** How many blocks under the deck the stepped basins' water stands here (-1: this is the level deck by a wall or a stairwell). */
    private static int basinStep(PoolBuilder b, int x, int z, boolean alongX) {
        int calm = calm(b, x, z), step = Math.floorMod(Math.floorDiv(alongX ? x : z, 10), 8);
        return calm == 0 ? -1 : Math.min(step <= 4 ? step : 8 - step, calm - 1);
    }

    /** Stepped basins: shallow pools in a row, each one block lower than the last for four, then back up, a low lip of coping between each and the next. All the way across, along x or z. */
    private static void basins(PoolBuilder b, int x, int z, Raw r) {
        int rx = Math.floorDiv(x, R), rz = Math.floorDiv(z, R);
        boolean alongX = b.unit(rx, rz, 440) < 0.5;
        int u = alongX ? x : z;
        r.ceil = D + 8;
        int kk = basinStep(b, x, z, alongX);
        if (kk < 0) r.floor = D - 1;
        else {
            boolean lip = false;                                                       // where one pool meets the next, a dry step of coping on both sides keeps each one's water in
            for (int dx = -1; dx <= 1 && !lip; dx++)
                for (int dz = -1; dz <= 1 && !lip; dz++) {
                    int n = (dx | dz) == 0 ? kk : basinStep(b, x + dx, z + dz, alongX);
                    lip = n >= 0 && n != kk;
                }
            if (lip) {
                r.floor = D - 1 - kk;
                r.fm = PoolStyle.COPING.defaultBlockState();
            } else {
                r.floor = D - 2 - kk;
                r.water = D - 1 - kk;
                r.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
            }
        }
        if (Math.floorMod(u, 10) == 4 && Math.floorMod(alongX ? z : x, 12) == 6) {
            r.cm = sky(0, Direction.DOWN);
            r.glow = 3;
        }
    }

    /** Pillar forests: a tall hall of thin round columns every 6 blocks in sheet water, a ceiling 24 up with a few skylights far above. */
    private static void forest(PoolBuilder b, int x, int z, Raw r) {
        int rx = Math.floorDiv(x, R), rz = Math.floorDiv(z, R);
        int mx = Math.floorMod(x, 6), mz = Math.floorMod(z, 6);
        int e = edge(b, x, z);
        if (e > 3 && mx == 0 && mz == 0 && b.unit(x / 6, z / 6, 450 + rx * 7 + rz) < 0.9) {
            r.solid = true;
            r.post = PoolStyle.plan(PoolStyle.Plan.COLUMN_SLIM).defaultBlockState();
            return;
        }
        r.floor = D - 1;
        r.ceil = D + 24;
        if (e > 3) {
            r.floor = D - 2;
            r.water = D - 1;
        }
        if (Math.floorMod(x, 18) == 9 && Math.floorMod(z, 18) == 9) {
            r.cm = sky(0, Direction.DOWN);
            r.glow = 5;
        }
    }

    /**
     * Lap halls: a long pool, 96 by 68, with deck round it, a shallow end and a deep end, lane lines on the floor every 8 blocks, a ceiling strip of light over each lane. One
     * region in three is the competition hall: deeper, with tiered stands (a block up every two) down one long side, under a ceiling 20 up.
     */
    private static void lap(PoolBuilder b, int x, int z, Raw r) {
        int rx = Math.floorDiv(x, R), rz = Math.floorDiv(z, R);
        boolean alongX = b.unit(rx, rz, 460) < 0.5, comp = b.unit(rx, rz, 461) < 0.34;
        int u = Math.floorMod(alongX ? x : z, R), v = Math.floorMod(alongX ? z : x, R);
        r.floor = D - 1;
        r.ceil = D + (comp ? 20 : 11);
        int e = edge(b, x, z);
        boolean pool = u >= 16 && u <= 111 && v >= 30 && v <= 97 && e > 3;
        if (pool) {
            int ring = Math.min(Math.min(u - 16, 111 - u), Math.min(v - 30, 97 - v)) + 1;
            int depth = Math.min(ring, comp ? 2 + (u - 16) / 32 : 1 + (u - 16) / 40);
            r.floor = D - 1 - depth;
            r.water = D - 1;
            r.fm = (v - 30) % 8 == 4 ? BackroomsMod.DARK_POOL_TILE.defaultBlockState() : PoolStyle.POOL_FLOOR.defaultBlockState();   // a lane line
        } else if (e > 3 && ((u == 15 || u == 112) && v >= 30 && v <= 97 || (v == 29 || v == 98) && u >= 16 && u <= 111)) {
            r.fm = PoolStyle.COPING.defaultBlockState();
        } else if (comp && v <= 27) {                                                // the stands, flat by the walls
            r.floor = D - 1 + Math.min(calm(b, x, z), (27 - v) / 2);
        }
        if ((v - 30) % 8 == 4 && u % 8 >= 2 && u % 8 <= 5 && v >= 30 && v <= 97 && u >= 16 && u <= 111) {
            r.cm = sky(2, Direction.DOWN);
            r.glow = comp ? 8 : 5;
        }
    }

    /** The drained pool: a pit 96 by 96 and six deep, its walls sloping in at one block in two, no water at all, a skylight strip down the middle. */
    private static void drained(PoolBuilder b, int x, int z, Raw r) {
        int u = Math.floorMod(x, R), v = Math.floorMod(z, R);
        int e = edge(b, x, z);
        r.floor = D - 1;
        r.ceil = D + 13;
        int rim = Math.min(Math.min(u - 16, 111 - u), Math.min(v - 16, 111 - v));
        if (rim >= 0 && e > 3) {
            int depth = Math.min(6, rim / 2 + 1);
            r.floor = D - 1 - depth;
            r.fm = depth == 6 && (Math.floorMod(u, 8) == 0 || Math.floorMod(v, 8) == 0) ? BackroomsMod.DARK_POOL_TILE.defaultBlockState() : PoolStyle.POOL_FLOOR.defaultBlockState();
        }
        if (Math.floorMod(u, 16) >= 4 && Math.floorMod(u, 16) <= 10 && v == 64) {
            r.cm = sky(2, Direction.DOWN);
            r.glow = 7;
        }
    }

    /** The long lane: one lap lane 4 wide and 2 deep with a lane line down it and deck 3 wide each side, a low ceiling and a lamp every 8, straight across the region. */
    private static void lane(PoolBuilder b, int x, int z, Raw r) {
        int rx = Math.floorDiv(x, R), rz = Math.floorDiv(z, R);
        boolean alongX = b.unit(rx, rz, 470) < 0.5;
        int u = alongX ? x : z, v = Math.floorMod(alongX ? z : x, 32);
        if (v < 9 || v > 18) {
            DeckLayout.sidePassage(alongX ? x : z, alongX ? z : x, r);
            return;
        }
        r.floor = D - 1;
        r.ceil = D + 6;
        int e = edge(b, x, z);
        if (v >= 12 && v <= 15 && dep(1, e) > 0) {
            r.floor = D - 1 - dep(v == 13 || v == 14 ? 2 : 1, e);
            r.water = D - 1;
            r.fm = v == 13 || v == 14 ? BackroomsMod.DARK_POOL_TILE.defaultBlockState() : PoolStyle.POOL_FLOOR.defaultBlockState();
        } else if (e > 3 && (v == 11 || v == 16)) r.fm = PoolStyle.COPING.defaultBlockState();
        if (Math.floorMod(u, 8) == 3 && (v == 13 || v == 14)) {
            r.cm = sky(0, Direction.DOWN);
            r.glow = 3;
        }
    }

    /** The children's pool: a round wading pool 20 across (one block deep) with four round islands, a dim ceiling 9 up and a few lamps; muted, nothing bright. */
    private static void children(PoolBuilder b, int x, int z, Raw r) {
        int u = Math.floorMod(x, R), v = Math.floorMod(z, R);
        int e = edge(b, x, z);
        double d = Math.hypot(u + 0.5 - 64, v + 0.5 - 64);
        r.floor = D - 1;
        r.ceil = D + 9;
        if (d < 22 && e > 3) {
            r.floor = D - 2;
            r.water = D - 1;
            r.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
            for (int k = 0; k < 4; k++) {
                double a = k * Math.PI / 2 + 0.7;
                if (Math.hypot(u + 0.5 - (64 + 11 * Math.cos(a)), v + 0.5 - (64 + 11 * Math.sin(a))) < 1.5) {
                    r.solid = true;
                    r.post = PoolStyle.plan(PoolStyle.Plan.COLUMN_FAT).defaultBlockState();
                    return;
                }
            }
        } else if (d < 24 && e > 3) r.fm = PoolStyle.COPING.defaultBlockState();
        if (Math.floorMod(u, 16) == 8 && Math.floorMod(v, 16) == 8) {
            r.cm = sky(0, Direction.DOWN);
            r.glow = 2;
        }
    }

    /** The wave pool: a tile beach sloping into the water (a block lower every 5) to a deep end nine down against the far wall, a high ceiling. */
    private static void wave(PoolBuilder b, int x, int z, Raw r) {
        int rx = Math.floorDiv(x, R), rz = Math.floorDiv(z, R);
        boolean alongX = b.unit(rx, rz, 480) < 0.5;
        int u = Math.floorMod(alongX ? x : z, R);
        int calm = calm(b, x, z);
        r.ceil = D + 12;
        int depth = Math.min(Math.min(9, calm), Math.max(0, (u - 20) / 5 + 1));
        r.floor = D - 1 - depth;
        if (depth > 0) {
            r.water = D - 1;
            r.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
        }
        if (Math.floorMod(u, 16) == 8 && Math.floorMod(alongX ? z : x, 16) == 8) {
            r.cm = sky(0, Direction.DOWN);
            r.glow = 6;
        }
    }

    /**
     * Bathhouses: round domed rooms 22 across every 32 blocks in warm cream tile, linked by corridors 4 wide, each with a round plunge pool (the dome arches over it). One
     * region in three is the hot tub room instead: square low rooms with a round tub each, dim.
     */
    private static void bath(PoolBuilder b, int x, int z, Raw r) {
        int rx = Math.floorDiv(x, R), rz = Math.floorDiv(z, R);
        boolean tubs = b.unit(rx, rz, 490) < 0.34;
        BlockState cream = PoolStyle.CREAM.defaultBlockState();
        int mx = Math.floorMod(x, 32), mz = Math.floorMod(z, 32);
        double dx = mx + 0.5 - 14.0, dz = mz + 0.5 - 14.0, d = Math.hypot(dx, dz);
        boolean room = tubs ? mx >= 8 && mx <= 19 && mz >= 8 && mz <= 19 : d <= 11.0;
        boolean link = (mx >= 12 && mx <= 15) || (mz >= 12 && mz <= 15);
        r.wm = cream;
        if (!room && !link) {
            r.solid = true;
            return;
        }
        r.fm = cream;
        r.floor = D - 1;
        int e = edge(b, x, z);
        if (room) {
            r.ceil = tubs ? D + 4 : D + 3 + (int) Math.floor(Math.sqrt(Math.max(0, 121 - d * d))) + 1;
            if (e > 3) {
                if (tubs ? d < 3.6 : d < 6.0) {
                    r.floor = D - 2 - (!tubs && d < 5.0 ? 1 : 0);
                    r.water = D - 1;
                    r.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
                }
                if (!tubs && d < 1.5) {
                    r.cm = sky(3, Direction.DOWN);
                    r.glow = 8;
                }
            }
        } else {
            r.ceil = D + 4;
        }
    }
}
