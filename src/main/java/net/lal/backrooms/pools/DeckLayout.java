package net.lal.backrooms.pools;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.StairsShape;

/**
 * The Deep Poolrooms' new main floor (the 20 Dec redesign): one deck that runs on for ever at the old top level's height, with real height changes (a stair block
 * at every one-block rise, so you walk it either way without a jump), sunk pools with a shallow and a deep end, and ceilings that differ with the room. Each 128-block
 * region is one zone kind; regions are walled apart, with four-block doorways. Stage 2 has three kinds (pool halls, flooded halls of round pillars, courts of raised
 * platforms, sunken lounges and basins); the photo families and the lore areas join them in later stages. Everything is worked out per column from the position and
 * the seed alone, like the old levels, so cells meet without seams.
 */
final class DeckLayout {
    private DeckLayout() {}

    /** The walking height (feet) of the deck; the deck's floor tile is one below. */
    static final int D = PoolBuilder.WALK[PoolBuilder.MAIN];
    static final int HALL = 0, FLOOD = 1, COURT = 2, TUNNEL = 3, VAULT = 4, TERRACE = 5, MINT = 6,
            LIGHT = 7, NARROW = 8, CHANNELS = 9, DARK = 10, INFINITY = 11,
            CORRIDOR = 12, BASINS = 13, FOREST = 14, LAP = 15, DRAINED = 16, LANE = 17, CHILDREN = 18, WAVE = 19, BATH = 20,
            GREAT = 21;                                                                     // and the styles of GreatHalls after it: never rolled by weight
    static final int R = PoolBuilder.REGION, EDGE = 2;
    static final String[] ZONE_TITLES = {"the pool halls", "the flooded halls", "the sunken courts", "the ring tunnels", "the vaults", "the terraces", "the mint rooms", "the light corridors",
            "the narrow pool corridors", "the split channels", "the dim halls", "the infinity view", "the tiled corridors", "the stepped basins", "the pillar forest", "a lap hall",
            "a drained pool", "the long lane", "a children's pool", "a wave pool", "the bathhouse"};

    /** What a column is before its stairs are worked out. */
    static final class Raw {
        boolean solid;
        /** A window set into this wall column, facing the open space beside it: the block, and the heights over that space's floor. */
        BlockState win;
        int winLo, winHi;
        int floor, ceil, water = Integer.MIN_VALUE;
        BlockState cm, fm, post, wm;
        int glow;
        /** A second floor hung in this column (see Col.mid), a shaft with no floor, dark walls below a height, and whether a way between floors made this column. */
        int mid = PoolBuilder.Col.NO_MID, thick = 1, dark = Integer.MIN_VALUE;
        BlockState midm;
        /** A thin slab standing in this open column from {@code finLo} up to its ceiling (a vault's rib), or null. */
        BlockState fin;
        int finLo;
        boolean noFloor, built;
        /** In the maze: the family this column is of. */
        int zone = -1;
    }

    /** What a region is: a great pool hall (GREAT and its style), or what its weights rolled. */
    static int zone(PoolBuilder b, int rx, int rz) {
        int g = b.great(rx, rz);
        return g >= 0 ? GREAT + g : rolled(b, rx, rz);
    }

    static String title(int zone) {
        return zone >= GREAT ? GreatHalls.TITLES[zone - GREAT] : ZONE_TITLES[zone];
    }

    static int rolled(PoolBuilder b, int rx, int rz) {
        double[] w = PoolConfig.get().weights();
        if (b.kind != null) for (int k = 0; k < w.length; k++) w[k] *= Floors.zone(b.kind, k);
        double sum = 0;
        for (double v : w) sum += v;
        double u = b.unit(rx, rz, 300) * sum;
        if (rx == 0 && rz == 0) return HALL;                                        // where you come in
        for (int k = 0; k < w.length; k++) {
            if (u < w[k]) return k == DARK ? HALL : k;                              // [ANSWER 22 Dec] the dark is only below: its share goes to the pool halls (the roll keeps its place, so no other region changes kind)
            u -= w[k];
        }
        return w.length - 1;
    }

    private static final int[] GREAT_AREA = {PoolBuilder.BRIGHT, PoolBuilder.PILLARS, PoolBuilder.DEEP, PoolBuilder.TUNNELS};

    static int area(PoolBuilder b, int x, int z) {
        int zone = zone(b, Math.floorDiv(x, R), Math.floorDiv(z, R));
        return zone >= GREAT ? GREAT_AREA[zone - GREAT] : switch (zone) {
            case FLOOD -> PoolBuilder.PILLARS;
            case COURT, TERRACE -> PoolBuilder.TERRACES;
            case MINT, BATH -> PoolBuilder.BRIGHT;
            case TUNNEL, VAULT, NARROW, LANE -> PoolBuilder.TUNNELS;
            case LIGHT, CORRIDOR -> PoolBuilder.WINDOWS;
            case CHANNELS, BASINS -> PoolBuilder.TERRACES;
            case DARK -> PoolBuilder.DEEP;
            case INFINITY -> PoolBuilder.ATRIUM;
            case FOREST -> PoolBuilder.PILLARS;
            case LAP, CHILDREN, WAVE -> PoolBuilder.WATERPARK;
            case DRAINED -> PoolBuilder.SHAFTS;
            default -> PoolBuilder.BRIGHT;
        };
    }

    /** The floor height (the floor tile's y) of an open column: used for the stairs, so it must agree with {@link #raw}. */
    static Raw raw(PoolBuilder b, int x, int z) {
        Raw r = anyRaw(b, x, z);
        if (b.stack != null && !r.solid) {                                              // a floor of six: never out of its own band, so never near the next one's rooms or water
            if (b.floor > 0) r.ceil = Math.min(r.ceil, D + Floors.HIGHEST);
            if (b.kind != Floors.Kind.DEEP) r.floor = Math.max(r.floor, D + Floors.DEEPEST);
        }
        return r;
    }

    private static Raw anyRaw(PoolBuilder b, int x, int z) {
        if (b.inMaze(x, z)) return b.maze(Math.floorDiv(x, R), Math.floorDiv(z, R)).raw(x, z);
        Raw r = new Raw();
        int rx = Math.floorDiv(x, R), rz = Math.floorDiv(z, R), lx = Math.floorMod(x, R), lz = Math.floorMod(z, R);
        int i = Math.floorDiv(x, PoolBuilder.CELL), j = Math.floorDiv(z, PoolBuilder.CELL);
        int cx = Math.floorMod(x, PoolBuilder.CELL), cz = Math.floorMod(z, PoolBuilder.CELL);
        // the edge of a region: a wall, with a four-wide doorway every 32 blocks
        boolean wallX = lx < EDGE || lx >= R - EDGE, wallZ = lz < EDGE || lz >= R - EDGE;
        if (wallX || wallZ) {
            boolean door = wallX && !wallZ ? Math.floorMod(z, 32) >= 12 && Math.floorMod(z, 32) <= 15
                    : wallZ && !wallX ? Math.floorMod(x, 32) >= 12 && Math.floorMod(x, 32) <= 15 : false;
            if (door && b.version(i, j) >= 3) door = openDoor(b, rx, rz, wallX ? lx < EDGE ? 0 : 1 : lz < EDGE ? 2 : 3, Math.floorDiv(wallX ? lz : lx, 32));
            if (!door) {
                r.solid = true;
                return r;
            }
            r.floor = D - 1;
            r.ceil = D + 4;
            return r;
        }
        // a seam against a cell that was built the old way: a wall, with one doorway
        int seal = b.sealMask(i, j);
        if (seal != 0) {
            boolean w = (seal & 1) != 0 && cx < EDGE, e = (seal & 2) != 0 && cx >= PoolBuilder.CELL - EDGE,
                    n = (seal & 4) != 0 && cz < EDGE, s = (seal & 8) != 0 && cz >= PoolBuilder.CELL - EDGE;
            if (w || e || n || s) {
                boolean door = (w || e) ? cz >= 30 && cz <= 33 : cx >= 30 && cx <= 33;
                if (!door) {
                    r.solid = true;
                    return r;
                }
                r.floor = D - 1;
                r.ceil = D + 4;
                return r;
            }
        }
        DeckFloors.Plan p = DeckFloors.plan(b, rx, rz);
        if (b.stack != null && b.stack.at(b.floor, x, z) != null) {
            MazeRooms.deck(r, D + 4);
            return r;
        }
        natural(b, p.zone, x, z, r);
        if (!DeckFloors.island(b, p, x, z, r)) DeckFloors.upper(b, p, x, z, r);
        return r;
    }

    /** Whether an open region among the mazes has this one of its sixteen doorways: it has two or three of them. */
    private static boolean openDoor(PoolBuilder b, int rx, int rz, int side, int k) {
        for (int[] d : PoolMaze.doors(b.seed(), rx, rz)) if (d[0] == side && d[1] / 8 == k) return true;
        return false;
    }

    /** The zone's own column here, before any way between floors. */
    static void natural(PoolBuilder b, int zone, int x, int z, Raw r) {
        if (zone >= GREAT) {
            GreatHalls.build(zone - GREAT, b, x, z, r);
            return;
        }
        switch (zone) {
            case FLOOD -> flood(b, x, z, r);
            case COURT -> court(b, x, z, r);
            case TUNNEL -> tunnel(b, x, z, r);
            case VAULT -> vault(b, x, z, r);
            case TERRACE -> terrace(b, x, z, r);
            case MINT -> mint(b, x, z, r);
            case HALL -> hall(b, x, z, r);
            default -> DeckFamilies.build(zone, b, x, z, r);
        }
    }

    /**
     * Classic pool halls (photos 06 and 17): square tiled pillars on a grid, rectangular or round pools sunk into the deck with coping round them, flat ceilings,
     * flush round lights or a line of strip skylights. Each region of halls has its own pillar spacing (8, 10 or 12), ceiling height (4 to 12), light kind and
     * pool depths, so two halls are never alike.
     */
    static void hall(PoolBuilder b, int x, int z, Raw r) {
        int rx = Math.floorDiv(x, R), rz = Math.floorDiv(z, R);
        int S = 8 + 2 * (int) (b.unit(rx, rz, 340) * 3);
        if (Math.floorMod(x, S) < 2 && Math.floorMod(z, S) < 2) {
            r.solid = true;
            return;
        }
        int h0 = 4 + (int) (b.unit(rx, rz, 341) * 9);                                   // this region's ceiling: 4 to 12 over the deck
        int B = 2 * S, bx = Math.floorDiv(x, B), bz = Math.floorDiv(z, B);
        r.ceil = D + Math.min(14, h0 + (b.unit(bx, bz, 310) > 0.6 ? 1 + (int) (b.unit(bx, bz, 315) * 2) : 0));
        int depth = poolDepth(b, x, z, S);
        r.floor = D - 1 - depth;
        if (depth > 0) {
            r.water = D - 1;
            r.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
            if (b.unit(bx, bz, 316) < 0.35 && darkHole(b, x, z, S, bx, bz)) r.fm = BackroomsMod.DARK_POOL_TILE.defaultBlockState();
        } else {
            for (Direction d : Direction.Plane.HORIZONTAL)                              // coping on the deck round a pool's lip
                if (poolDepth(b, x + d.getStepX(), z + d.getStepZ(), S) > 0) {
                    r.fm = PoolStyle.COPING.defaultBlockState();
                    break;
                }
        }
        int kind = (int) (b.unit(rx, rz, 342) * 3);                                     // 0 round flush lights, 1 strip skylights, 2 both
        int mx = Math.floorMod(x, S), mz = Math.floorMod(z, S);
        boolean round = kind != 1 && mx == S / 2 && mz == S / 2, strip = kind != 0 && mz == S / 2 + 0 && Math.floorMod(Math.floorDiv(x, S), 2) == 0 && mx >= 3 && mx <= S - 1;
        if (round) r.cm = PoolStyle.SKY.get(3).defaultBlockState().setValue(PoolStyle.FACE, Direction.DOWN);
        else if (strip) r.cm = PoolStyle.SKY.get(2).defaultBlockState().setValue(PoolStyle.FACE, Direction.DOWN);
        if (r.cm != null && (mx == S / 2 || Math.floorMod(x, 4) == 0) && r.ceil - D >= 6) r.glow = r.ceil - (D + 3);       // the glow hangs 4 blocks over the deck, however high the ceiling
    }

    /** The depth of the pool at this column (0: deck): in half of the 2S bays, a pool of 3 shapes, shallow at one end, with a step down every 2 or 3 columns. */
    private static int poolDepth(PoolBuilder b, int x, int z, int S) {
        int B = 2 * S, bx = Math.floorDiv(x, B), bz = Math.floorDiv(z, B), px = Math.floorMod(x, B), pz = Math.floorMod(z, B);
        if (b.unit(bx, bz, 311) >= PoolConfig.get().poolBay) return 0;
        int m = S / 2 - 1 + (b.unit(bx, bz, 317) < 0.3 ? 1 : 0), w = B - 2 * m;
        if (px < m || px >= B - m || pz < m || pz >= B - m) return 0;
        double u = px - m + 0.5 - w / 2.0, v = pz - m + 0.5 - w / 2.0;
        double shape = b.unit(bx, bz, 318);
        if (shape < 0.25 && u * u + v * v > (w / 2.0) * (w / 2.0)) return 0;              // a round pool
        if (shape >= 0.25 && shape < 0.45 && Math.abs(u) + Math.abs(v) > w * 0.62) return 0;   // a pool with cut corners
        int max = 2 + (int) (b.unit(bx, bz, 312) * 4);                                  // the deep end: 2 to 5
        boolean alongX = b.unit(bx, bz, 313) < 0.5, flip = b.unit(bx, bz, 314) < 0.5;
        int t = (alongX ? px : pz) - m;
        if (flip) t = w - 1 - t;
        int len = 2 + (int) (b.unit(bx, bz, 319) * 2);
        return Math.min(max, 1 + t / len);
    }

    /** A dark round hole in the pool floor (photos 09 and 17), where the pool is deepest and about two columns wide. */
    private static boolean darkHole(PoolBuilder b, int x, int z, int S, int bx, int bz) {
        int B = 2 * S, px = Math.floorMod(x, B), pz = Math.floorMod(z, B);
        double cx = B / 2.0 + (b.unit(bx, bz, 320) - 0.5) * 3, cz = B / 2.0 + (b.unit(bx, bz, 321) - 0.5) * 3;
        return (px + 0.5 - cx) * (px + 0.5 - cx) + (pz + 0.5 - cz) * (pz + 0.5 - cz) <= 3.2;
    }

    /**
     * Round-pillar floods (photos 03 and 01). Two moods per region: a hall flooded shin-deep over the tile with fat round columns on a grid and a low flat ceiling, or a
     * river-like pool winding between the columns over a dry deck, with coping along its lip. Columns are one block (fat), one block (slender) or a 2 x 2 round tower
     * (four curved pieces); the spacing, the column kind and the lights change from region to region.
     */
    private static void flood(PoolBuilder b, int x, int z, Raw r) {
        int rx = Math.floorDiv(x, R), rz = Math.floorDiv(z, R);
        boolean river = b.unit(rx, rz, 350) < 0.4;
        int G = 8 + 2 * (int) (b.unit(rx, rz, 351) * 4);                           // column spacing 8 to 14
        int kind = (int) (b.unit(rx, rz, 352) * 3);                                // 0 fat, 1 round tower, 2 slender
        int mx = Math.floorMod(x, G), mz = Math.floorMod(z, G);
        boolean inRiver = river && riverDepth(b, x, z, rx, rz) > 0;
        boolean margin = river && riverDepth(b, x, z, rx, rz, 2) > 0;
        if (!margin) {                                                              // (no columns standing in or at the edge of the channel)
            if (kind == 1 && mx < 2 && mz < 2) {
                Direction[] f = {Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.NORTH};
                r.solid = true;
                r.post = PoolStyle.plan(PoolStyle.Plan.CURVE_OUT).defaultBlockState().setValue(PoolStyle.PlanBlock.FACING, f[mx + 2 * mz]);
                return;
            }
            if (kind != 1 && mx == 0 && mz == 0) {
                r.solid = true;
                r.post = PoolStyle.plan(kind == 0 ? PoolStyle.Plan.COLUMN_FAT : PoolStyle.Plan.COLUMN_SLIM).defaultBlockState();
                return;
            }
        }
        r.floor = D - 1;
        r.ceil = D + 5 + (b.unit(Math.floorDiv(x, 28), Math.floorDiv(z, 28), 320) < 0.4 ? 1 : 0) + (river ? 1 : 0);
        int e = edge(b, x, z);                                                       // dry by the walls and doorways
        if (river) {
            int d = inRiver && e > 3 ? riverDepth(b, x, z, rx, rz) : 0;
            if (d > 0) {
                r.floor = D - 1 - d;
                r.water = D - 1;
                r.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
            } else if (riverDepth(b, x, z, rx, rz, 1) > 0 && e > 3) r.fm = PoolStyle.COPING.defaultBlockState();
        } else {
            if (e == 4) r.floor = D;                                                 // a kerb of tile (one up) holds the water in
            else if (e > 4) r.water = D;
        }
        int gx = Math.floorMod(x - G / 2, G), gz = Math.floorMod(z - G / 2, G);
        if (gx == 0 && gz == 0) r.cm = PoolStyle.SKY.get(b.unit(rx, rz, 353) < 0.5 ? 0 : 1).defaultBlockState().setValue(PoolStyle.FACE, Direction.DOWN);
    }


    /**
     * Ring tunnels (photos 04 and 15): long round tubes of tile, 12 to 16 blocks across, in parallel rows 32 apart (along x or along z, by region), each with a water
     * channel between two dry ledges and a ring frame standing out of the tube every 8, 10 or 12 blocks. Four-wide cross passages every 32 blocks join the tubes and
     * the region doorways. A tube's round walls are built in whole blocks (a stepped circle); the true curve would need the ring pieces of a later pass.
     */
    private static void tunnel(PoolBuilder b, int x, int z, Raw r) {
        int rx = Math.floorDiv(x, R), rz = Math.floorDiv(z, R);
        boolean alongX = b.unit(rx, rz, 360) < 0.5;
        int u = alongX ? x : z, v = alongX ? z : x;                                 // u along the tubes, v across them
        int rad = 6 + (int) (b.unit(rx, rz, 361) * 3);                              // 6 to 8
        int S = 8 + 2 * (int) (b.unit(rx, rz, 362) * 3);                            // ring spacing 8, 10 or 12
        boolean wide = b.unit(rx, rz, 363) < 0.4;                                   // a shin-deep floor from ledge to ledge, or a narrow channel
        int cy = D + 1 + (rad - 6) / 2;
        double dv = Math.floorMod(v, 32) + 0.5 - 14.0;                              // from the tube's centre line (aligned with the doorways, 12 to 15 mod 32)
        double ad = Math.abs(dv);
        int up = Math.floorMod(u, S);
        boolean ring = up < 2;
        double rr = ring ? rad - 1.0 : rad;
        if (ad < rr && (cy + Math.floor(Math.sqrt(rr * rr - ad * ad))) - (D + 1) >= 3) {
            r.ceil = (int) (cy + Math.floor(Math.sqrt(rr * rr - ad * ad)));
            r.floor = D - 1;
            double w = wide ? rad - 2.5 : 3.0;
            int d;
            if (ad < w - 1.5) d = wide ? 1 : 2;
            else if (ad < w) d = 1;
            else d = 0;
            int e = edge(b, x, z);
            if (e <= 4) d = 0;                                                       // dry by the doorways
            if (d > 0) {
                r.floor = D - 1 - d;
                r.water = D - 1;
                r.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
            } else if (ad < w + 1.0 && e > 4) r.fm = PoolStyle.COPING.defaultBlockState();
            if (ring) r.cm = PoolStyle.COPING.defaultBlockState();
            if (!ring && up == S / 2 + 1 && ad < 1.0) {                              // a globe lamp hung from the crown
                r.cm = PoolStyle.SKY.get(3).defaultBlockState().setValue(PoolStyle.FACE, Direction.DOWN);
                r.glow = 2;
            }
            return;
        }
        int pu = Math.floorMod(u, 32);                                              // cross passages, lined up with the doorways
        if (pu >= 12 && pu <= 15) {
            r.floor = D - 1;
            r.ceil = D + 4;
            if (ad < rad - 1 && Math.floorMod(v, 32) % 8 == 6) r.cm = BackroomsMod.POOL_LIGHT.defaultBlockState();
            return;
        }
        r.solid = true;
        if (up < 2) r.wm = PoolStyle.COPING.defaultBlockState();                   // the ring frame runs on into the walls
    }

    /**
     * Between rows of rooms that all run one way (u along them, v across): solid, but for low passages 4 wide from the side walls' doorways in to the nearest row, and one that
     * joins all the rows, so no doorway is a dead end.
     */
    static void sidePassage(int u, int v, Raw r) {
        int lu = Math.floorMod(u, R), lv = Math.floorMod(v, R);
        if (lu % 32 >= 12 && lu % 32 <= 15 && (lv < 9 || lv > R - 14 || lu / 32 == 2)) {
            r.floor = D - 1;
            r.ceil = D + 4;
        } else r.solid = true;
    }

    /**
     * Mint rooms (photo 05): a long enfilade of square rooms, 16 blocks long and 10 wide, in a straight row along x or z (by region) through the middle of the region, each
     * joined to the next by a 4-wide, 5-tall square doorway in the same line, so you see through them all. Shin-deep water, a skylight slot over each room. The mint is
     * only a fog tint (the client tints the fog while you are in this kind of region); the blocks are ordinary tile.
     */
    private static void mint(PoolBuilder b, int x, int z, Raw r) {
        int rx = Math.floorDiv(x, R), rz = Math.floorDiv(z, R);
        boolean alongX = b.unit(rx, rz, 390) < 0.5;
        int u = alongX ? x : z, v = alongX ? z : x;
        int m = Math.floorMod(v, 32), pu = Math.floorMod(u, 16);
        int e = edge(b, x, z);
        boolean row = m >= 9 && m <= 18;                                              // the 10-wide row of rooms (the doorway lines up at 12 to 15)
        if (row) {
            boolean wall = pu < 2;
            boolean door = m >= 12 && m <= 15;
            if (!wall || door) {
                r.floor = wall ? D - 1 : D - 2;
                r.ceil = wall ? D + 5 : D + 7;
                if (!wall && e > 3) r.water = D - 1;
                if (!wall && pu == 9 && m >= 13 && m <= 14) {
                    r.cm = PoolStyle.SKY.get(3).defaultBlockState().setValue(PoolStyle.FACE, Direction.DOWN);
                    r.glow = 3;
                }
                if (!wall && e <= 3) r.floor = D - 1;
                return;
            }
        }
        sidePassage(u, v, r);
    }

    /**
     * Sculpted terraces (photo 02): one big hall whose floor is a smooth winding height field (sines of different wavelengths, rounded to whole blocks and kept under one
     * block of rise per column, so every step has its stair): basins to 4 blocks deep, flat decks and terraces up to 4 blocks high, flat by the doorways. The ceiling is high.
     * Along the region walls (not in corners) runs an arcade of arched alcoves: dark niches 4 deep, 7 wide, split by a thin panel, with 2-thick fronts and flat floor before them.
     */
    private static void terrace(PoolBuilder b, int x, int z, Raw r) {
        int rx = Math.floorDiv(x, R), rz = Math.floorDiv(z, R);
        double p1 = b.unit(rx, rz, 380) * 6.283, p2 = b.unit(rx, rz, 381) * 6.283, p3 = b.unit(rx, rz, 382) * 6.283, p4 = b.unit(rx, rz, 383) * 6.283;
        double f = 1.6 * Math.sin(x * 6.283 / 38 + p1) + 1.4 * Math.sin(z * 6.283 / 32 + p2) + 1.2 * Math.sin((x + z) * 6.283 / 46 + p3) + 0.9 * Math.sin((x - z) * 6.283 / 28 + p4);
        int h = (int) Math.round(f * 0.8);
        int lx = Math.floorMod(x, R), lz = Math.floorMod(z, R), dx = Math.min(lx, R - 1 - lx), dz = Math.min(lz, R - 1 - lz), dw = Math.min(dx, dz);
        boolean arcade = Math.max(dx, dz) > 9 && edge(b, x, z) == dw;                  // along a region wall (not a corner, not by a seam): an arcade of arched alcoves
        if (arcade && dw >= EDGE && dw <= 7) {
            int t = dx < dz ? z : x, t8 = Math.floorMod(t, 8), t32 = Math.floorMod(t, 32);
            if (t32 >= 12 && t32 <= 15) {                                              // the region's doorway runs straight through
                r.floor = D - 1;
                r.ceil = D + 5;
                return;
            }
            if (t8 == 0) {                                                             // a pier
                r.solid = true;
                return;
            }
            r.floor = D - 1;
            if (dw <= 5) {                                                             // the alcove: dark, four deep, split by a thin panel
                r.ceil = D + 7;
                if (t8 == 4 && dw >= 3 && dw <= 4) {
                    r.solid = true;
                    r.floor = 0;
                    r.post = PoolStyle.plan(dx < dz ? PoolStyle.Plan.PANEL_X : PoolStyle.Plan.PANEL_Z).defaultBlockState();
                }
            } else {                                                                   // the arch through the front wall: a stepped semicircle 7 wide
                double cu = t8 + 0.5 - 4.5;
                r.ceil = D + 3 + (int) Math.floor(Math.sqrt(12.25 - cu * cu)) + 1;
            }
            return;
        }
        int calm = calm(b, x, z);
        calm = Math.min(calm, Math.max(0, dw - 9));                                      // flat floor in front of the arcade (and round the corners, so the two meet)
        h = (int) Math.signum(h) * Math.min(Math.abs(h), calm);
        r.floor = D - 1 + h;
        r.ceil = D + 13;
        if (h < 0) r.water = D - 1;
        else if (h == 0 && Math.abs(f) < 0.35) r.fm = PoolStyle.COPING.defaultBlockState();    // a band of coping where deck meets water
        if (Math.floorMod(x, 10) == 5 && Math.floorMod(z, 10) == 5) {
            r.cm = BackroomsMod.POOL_LIGHT.defaultBlockState();
        }
    }

    /**
     * Vaults and arcades (photos 07, 12 and 14): long barrel vaults 12 blocks across, in pairs 16 apart (along x or z, by region), with shin-deep water from wall to
     * wall, a thin arch rib (a 4-pixel slab on edge) standing out of the vault every 8 blocks, a globe lamp at the crown, and 4-wide arched openings through the pier between the two vaults of a
     * pair (and the next pair) every 8 blocks. The arches are stepped semicircles (round arch corner blocks at the springing); doorways of the region line up with the first vault.
     */
    private static void vault(PoolBuilder b, int x, int z, Raw r) {
        int rx = Math.floorDiv(x, R), rz = Math.floorDiv(z, R);
        boolean alongX = b.unit(rx, rz, 370) < 0.5;
        int u = alongX ? x : z, v = alongX ? z : x;
        int m = Math.floorMod(v, 32);
        int spring = D + 2;
        int up = Math.floorMod(u, 8);
        boolean rib = up < 1;
        double c1 = Math.abs(m + 0.5 - 14.0), c2 = Math.abs(Math.floorMod(v + 16, 32) + 0.5 - 14.0);   // from the centre of a vault of each pair (14 and 30 mod 32)
        double ad = Math.min(c1, c2);
        double rr = 6.0;
        int e = edge(b, x, z);
        if (ad < rr) {
            r.ceil = spring + (int) Math.floor(Math.sqrt(rr * rr - ad * ad)) + 1;
            r.floor = D - 1;
            if (e > 3) {                                                               // shin-deep water wall to wall, dry by the doorways
                r.floor = D - 2;
                r.water = D - 1;
                r.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
            }
            if (rib) {                                                                 // the rib: a thin upright slab filling the last block under the curve, and down the wall
                r.fin = PoolStyle.plan(alongX ? PoolStyle.Plan.RIB_Z : PoolStyle.Plan.RIB_X).defaultBlockState();
                r.finLo = ad < 5.0 ? spring + Math.min((int) Math.floor(Math.sqrt(25.0 - ad * ad)) + 1, (int) Math.floor(Math.sqrt(36.0 - (ad + 1) * (ad + 1)))) : r.floor + 1;   // (down to the top of the next piece out, so the pieces join along an edge and not only at a corner)
                if (ad >= 5.0) r.wm = PoolStyle.COPING.defaultBlockState();
            }
            if (rib) r.cm = Math.floorMod(v + 2, 4) < 1 ? BackroomsMod.POOL_LIGHT.defaultBlockState() : PoolStyle.COPING.defaultBlockState();   // a lit block in the rib every 4 across the crown
            if (!rib && (up == 2 || up == 6) && ad < 1.5) {                          // pendant globe lamps along the crown, every 4 blocks
                r.cm = PoolStyle.SKY.get(3).defaultBlockState().setValue(PoolStyle.FACE, Direction.DOWN);
                r.glow = 3;
            }
            return;
        }
        boolean pier = (m >= 20 && m <= 23) || (m >= 4 && m <= 7);
        if (pier && up >= 2 && up <= 5 && e > 3) {                                      // an arched opening through the pier
            double cu = up - 3.5;
            r.ceil = spring + (int) Math.floor(Math.sqrt(6.25 - cu * cu)) + 1;
            r.floor = D - 2;
            r.water = D - 1;
            r.fm = PoolStyle.POOL_FLOOR.defaultBlockState();
            return;
        }
        r.solid = true;
        if (rib) r.wm = PoolStyle.COPING.defaultBlockState();
    }

    /** The depth (0: dry deck) of the winding river of this region at (x, z); grow widens the channel (to find its lip). */
    private static int riverDepth(PoolBuilder b, int x, int z, int rx, int rz) {
        return riverDepth(b, x, z, rx, rz, 0);
    }

    private static int riverDepth(PoolBuilder b, int x, int z, int rx, int rz, int grow) {
        double lam = 44 + b.unit(rx, rz, 354) * 30, amp = 9 + b.unit(rx, rz, 355) * 12, ph = b.unit(rx, rz, 356) * 6.283;
        double zc = rz * R + R / 2.0 + amp * Math.sin(x * 6.283 / lam + ph);
        double w = 3.2 + 1.4 * Math.sin(x * 6.283 / (lam * 0.7) + ph * 2);
        double dz = Math.abs(z + 0.5 - zc) / Math.sqrt(1 + Math.pow(amp * 6.283 / lam * Math.cos(x * 6.283 / lam + ph), 2));   // (across the channel, not along z)
        if (dz >= w + grow) return 0;
        return dz < w - 1.6 ? 2 : 1;
    }

    /** Courts: 24-block bays, each a raised platform (1 to 3 up), a sunken lounge (1 to 3 down, dry) or a basin (3 to 5 down, full), or plain. One block of height per column, so every rise has its stair. */
    private static void court(PoolBuilder b, int x, int z, Raw r) {
        int bx = Math.floorDiv(x, 24), bz = Math.floorDiv(z, 24), px = Math.floorMod(x, 24), pz = Math.floorMod(z, 24);
        PoolConfig c = PoolConfig.get();
        double u = b.unit(bx, bz, 330) * (c.platform + c.lounge + c.basin + 0.25 * (c.platform + c.lounge + c.basin));
        int h = 0;
        boolean wet = false;
        if (u < c.platform) h = 1 + (int) (b.unit(bx, bz, 331) * 3);
        else if (u < c.platform + c.lounge) h = -(1 + (int) (b.unit(bx, bz, 331) * 3));
        else if (u < c.platform + c.lounge + c.basin) {
            h = -(3 + (int) (b.unit(bx, bz, 331) * 3));
            wet = true;
        }
        int ring = Math.max(Math.max(5 - px, px - 18), Math.max(5 - pz, pz - 18));  // columns out from the inner 14 x 14
        ring = Math.max(0, ring);
        int f = h == 0 ? 0 : (int) Math.signum(h) * Math.max(0, Math.abs(h) - ring);
        int calm = calm(b, x, z);                                                // level by the walls and doorways, rising one block a column away from them
        f = (int) Math.signum(f) * Math.min(Math.abs(f), calm);
        if (f >= 0) wet = false;
        r.floor = D - 1 + f;
        r.ceil = D + 9;
        if (wet && f < 0) r.water = D - 1;
        if (Math.floorMod(x, 12) == 6 && Math.floorMod(z, 12) == 6) r.cm = BackroomsMod.POOL_LIGHT.defaultBlockState();
    }

    /** How far from a region wall or a seal, less two: the most a court's floor may differ from the deck here, so the doorways open onto level floor. */
    static int calm(PoolBuilder b, int x, int z) {
        return Math.max(0, edge(b, x, z) - 2);
    }

    /** How many columns this one is from the nearest region wall or seal (0 is the wall's own column). */
    static int edge(PoolBuilder b, int x, int z) {
        if (b.window != null) return b.window.edge(x, z);
        int lx = Math.floorMod(x, R), lz = Math.floorMod(z, R);
        int d = DeckFloors.edge(b, x, z, Math.min(Math.min(lx, R - 1 - lx), Math.min(lz, R - 1 - lz)));
        if (b.stack != null)
            for (Stack.Feature f : b.stack.of(Math.floorDiv(x, R), Math.floorDiv(z, R)))
                if (f.on(b.floor)) d = Math.min(d, 1 + DeckFloors.out(x, z, f.x0, f.z0, f.x0 + f.wide - 1, f.z0 + f.deep - 1));
        int i = Math.floorDiv(x, PoolBuilder.CELL), j = Math.floorDiv(z, PoolBuilder.CELL), cx = Math.floorMod(x, PoolBuilder.CELL), cz = Math.floorMod(z, PoolBuilder.CELL);
        int seal = b.sealMask(i, j);
        if ((seal & 1) != 0) d = Math.min(d, cx);
        if ((seal & 2) != 0) d = Math.min(d, PoolBuilder.CELL - 1 - cx);
        if ((seal & 4) != 0) d = Math.min(d, cz);
        if ((seal & 8) != 0) d = Math.min(d, PoolBuilder.CELL - 1 - cz);
        return d;
    }

    static PoolBuilder.Col column(PoolBuilder b, int x, int z) {
        Raw r = raw(b, x, z);
        PoolBuilder.Col c = new PoolBuilder.Col();
        BlockState tile = PoolStyle.TILE.defaultBlockState();
        if (r.solid) {
            c.kind = PoolBuilder.Col.SOLID;
            c.wm = r.wm != null ? r.wm : tile;
            c.post = r.post;
            c.win = r.win;
            c.winLo = r.winLo;
            c.winHi = r.winHi;
            return c;
        }
        c.floor = r.floor;
        c.ceil = r.ceil;
        c.water = r.water;
        c.wm = r.wm != null ? r.wm : tile;
        c.fm = r.fm != null ? r.fm : b.floorTile();
        c.glowDrop = r.glow;
        c.cm = r.cm != null ? r.cm : tile;
        c.mid = r.mid;
        c.midm = r.midm;
        c.thick = r.thick;
        c.dark = r.dark;
        c.noFloor = r.noFloor;
        c.built = r.built;
        if (r.fin != null && !r.built && r.mid == PoolBuilder.Col.NO_MID) {
            c.fin = r.fin;
            c.finLo = r.finLo;
        }
        int zone = r.zone >= 0 ? r.zone : zone(b, Math.floorDiv(x, R), Math.floorDiv(z, R));
        if (zone >= TUNNEL && c.fin == null)               // a half-step in the vault where the ceiling drops one block
            for (Direction d : Direction.Plane.HORIZONTAL) {
                Raw n = raw(b, x + d.getStepX(), z + d.getStepZ());
                if (n.solid || n.ceil != r.ceil - 1 || r.ceil - r.floor < 6) continue;
                c.bevel = BackroomsMod.arch(zone >= GREAT ? GreatHalls.tile(zone - GREAT) : PoolStyle.TILE, net.lal.backrooms.ArchBlock.Shape.CORNER).defaultBlockState()   // a round arch corner: solid up by the lower ceiling, its curve opening away from it
                        .setValue(net.lal.backrooms.ArchBlock.FACING, d.getOpposite());
                break;
            }
        if (c.fin != null && c.finLo <= c.floor + 1) return c;                           // (a rib stands on the floor here: no room for a step, and nobody walks through it)
        // a stair on the lower side of every one-block rise: the neighbour's floor is a block higher, and it is open
        for (Direction d : Direction.Plane.HORIZONTAL) {
            Raw n = raw(b, x + d.getStepX(), z + d.getStepZ());
            if (n.built && !r.built && n.floor > D - 1) continue;                      // (the side of a walkway's stair: no step up into it)
            if (n.solid || r.noFloor || n.noFloor || n.floor != r.floor + 1 || n.ceil - n.floor < 3 || r.ceil - r.floor < 4) continue;
            boolean wet = r.water != Integer.MIN_VALUE && r.floor + 1 <= r.water;
            if (zone == TERRACE && !r.built) break;                                    // (its own steps: below)
            c.step = (zone >= GREAT ? GreatHalls.stairs(zone - GREAT) : PoolStyle.stairs(PoolStyle.TILE)).defaultBlockState().setValue(StairBlock.FACING, d).setValue(BlockStateProperties.WATERLOGGED, wet);
            break;
        }
        if (zone == TERRACE && !r.built) c.step = terraceStep(b, r, x, z);
        return c;
    }

    /** Whether the column beside a terrace column is one block higher, open, and may be stepped up to. */
    private static boolean higher(PoolBuilder b, Raw r, int x, int z) {
        Raw n = raw(b, x, z);
        return !(n.built && n.floor > D - 1) && !n.solid && !n.noFloor && n.floor == r.floor + 1 && n.ceil - n.floor >= 3;
    }

    /**
     * A terrace's step: thin slabs of coping for treads, each with a small lip over the riser under it. Where the edge of a terrace turns, the step turns with it (an inner corner
     * where two sides are higher, an outer one where only the corner is), so the slabs run on round the curve.
     */
    private static BlockState terraceStep(PoolBuilder b, Raw r, int x, int z) {
        if (r.noFloor || r.ceil - r.floor < 4) return null;
        BlockState s = PoolStyle.LIPPED_STAIRS.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, r.water != Integer.MIN_VALUE && r.floor + 1 <= r.water);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (!higher(b, r, x + d.getStepX(), z + d.getStepZ())) continue;
            s = s.setValue(StairBlock.FACING, d);
            Direction cw = d.getClockWise(), ccw = d.getCounterClockWise();
            if (higher(b, r, x + cw.getStepX(), z + cw.getStepZ())) return s.setValue(StairBlock.SHAPE, StairsShape.INNER_RIGHT);
            if (higher(b, r, x + ccw.getStepX(), z + ccw.getStepZ())) return s.setValue(StairBlock.SHAPE, StairsShape.INNER_LEFT);
            return s;
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            Direction cw = d.getClockWise();
            if (higher(b, r, x + d.getStepX() + cw.getStepX(), z + d.getStepZ() + cw.getStepZ())) return s.setValue(StairBlock.FACING, d).setValue(StairBlock.SHAPE, StairsShape.OUTER_RIGHT);
        }
        return null;
    }

    /** The same stairs for a column of the lower floor. */
    static PoolBuilder.Col steps(PoolBuilder b, PoolBuilder.Col c, int x, int z) {
        if (c.kind != PoolBuilder.Col.OPEN || c.built || c.ceil - c.floor < 4) return c;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            PoolBuilder.Col n = DeckFloors.lower(b, x + d.getStepX(), z + d.getStepZ());
            if (n.kind != PoolBuilder.Col.OPEN || n.noFloor || n.floor != c.floor + 1 || n.ceil - n.floor < 3) continue;
            c.step = PoolStyle.stairs(PoolStyle.TILE).defaultBlockState().setValue(StairBlock.FACING, d).setValue(BlockStateProperties.WATERLOGGED, c.water >= c.floor + 1);
            break;
        }
        return c;
    }
}
