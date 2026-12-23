package net.lal.backrooms.pools;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.pools.DeckLayout.Raw;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The great pool halls [BRIEF 23 Dec: "I want more large pool areas like in the old poolrooms"; ANSWER 23 Dec: a mix, mostly the open pillar halls from before the maze, some big ones in the
 * style of the two older poolrooms; about a quarter of the ground; whole regions and halls 40 to 60 blocks wide; mostly tall]. A whole region ({@link PoolBuilder#great}), or a room of the maze
 * ({@link PoolMaze.Kind#GREAT}) that looks onto one. Every column is worked out from its place and its region's numbers alone.
 */
final class GreatHalls {
    private GreatHalls() {}

    /** Pillars in huge pools; the first endless poolrooms' round pillars and shallow water; their blue levels' walkways over deep water; round arches in cream tile, as under Level 0. */
    static final int PILLARS = 0, ROUND = 1, BLUE = 2, ARCHES = 3, STYLES = 4;
    static final String[] TITLES = {"a great pillar hall", "a hall of round pillars", "a great blue hall", "a hall of arches"};
    private static final int D = PoolBuilder.WALK[PoolBuilder.MAIN], R = PoolBuilder.REGION;

    static int style(double u) {
        return u < 0.60 ? PILLARS : u < 0.75 ? ROUND : u < 0.87 ? BLUE : ARCHES;
    }

    /** How high a region's hall is over the deck: most are tall, one in five is low and dim. */
    static int height(PoolBuilder b, int rx, int rz) {
        double u = b.unit(rx, rz, 700), v = b.unit(rx, rz, 701);
        return u < 0.8 ? 12 + (int) (v * 7) : 5 + (int) (v * 2);
    }

    private static BlockState sky(int kind) {
        return PoolStyle.SKY.get(kind).defaultBlockState().setValue(PoolStyle.FACE, Direction.DOWN);
    }

    /** What a style's ceiling and round corners are made of. */
    static Block tile(int style) {
        return style == ROUND ? BackroomsMod.POOL_TILE : style == BLUE ? BackroomsMod.DARK_POOL_TILE : style == ARCHES ? PoolStyle.CREAM : PoolStyle.TILE;
    }

    /** What the steps down into its pools are made of. */
    static Block stairs(int style) {
        return style == ROUND ? BackroomsMod.POOL_TILE_STAIRS : style == BLUE ? BackroomsMod.DARK_POOL_TILE_STAIRS : PoolStyle.stairs(PoolStyle.TILE);
    }

    static void build(int style, PoolBuilder b, int x, int z, Raw r) {
        int rx = Math.floorDiv(x, R), rz = Math.floorDiv(z, R), h = height(b, rx, rz), e = DeckLayout.edge(b, x, z) - (b.window != null ? 0 : 1);   // 1 against a wall
        r.floor = D - 1;
        r.ceil = D + h;
        switch (style) {
            case ROUND -> round(b, x, z, rx, rz, e, h, r);
            case BLUE -> blue(b, x, z, e, h, r);
            case ARCHES -> arches(b, x, z, e, h, r);
            default -> pillars(b, x, z, rx, rz, e, h, r);
        }
        if (r.cm != null && r.ceil - D >= 6) r.glow = r.ceil - (D + 3);                     // (the light itself hangs low, however high the ceiling)
        if (r.cm == null) r.cm = tile(style).defaultBlockState();
    }

    /** Sinks a pool here: deeper by a block every two columns from its lip, and never right against a wall. */
    private static void water(Raw r, int ring, int most, int e, BlockState floor) {
        int depth = Math.min(Math.min(most, 1 + ring / 2), e - 2);
        if (ring < 0 || depth <= 0) return;
        r.floor = D - 1 - depth;
        r.water = D - 1;
        r.fm = floor;
    }

    private static void pillars(PoolBuilder b, int x, int z, int rx, int rz, int e, int h, Raw r) {
        int S = 10 + 2 * (int) (b.unit(rx, rz, 702) * 3), B = S * (2 + (int) (b.unit(rx, rz, 703) * 3));     // pillars every 10 to 14; pools 15 to 51 across, five of deck between them
        int mx = Math.floorMod(x, S), mz = Math.floorMod(z, S);
        if (mx < 2 && mz < 2) {
            r.solid = true;
            return;
        }
        int px = Math.floorMod(x, B), pz = Math.floorMod(z, B), ring = Math.min(Math.min(px - 5, B - 1 - px), Math.min(pz - 5, B - 1 - pz));
        int most = 2 + (int) (b.unit(Math.floorDiv(x, B), Math.floorDiv(z, B), 704) * 4);
        water(r, ring, most, e, PoolStyle.POOL_FLOOR.defaultBlockState());
        if (r.water == Integer.MIN_VALUE && ring >= -1 && e > 1) r.fm = PoolStyle.COPING.defaultBlockState();
        boolean strips = h > 8 ? b.unit(rx, rz, 705) < 0.7 : b.unit(rx, rz, 705) < 0.3;
        if (strips ? mz == S / 2 + 1 && mx >= 3 && mx <= S - 1 : mx == S / 2 + 1 && mz == S / 2 + 1 && (h > 8 || Math.floorMod(Math.floorDiv(x, S) + Math.floorDiv(z, S), 2) == 0))
            r.cm = sky(strips ? 2 : 3);
    }

    private static void round(PoolBuilder b, int x, int z, int rx, int rz, int e, int h, Raw r) {
        double px = Math.floorMod(x, 12) - 5.5, pz = Math.floorMod(z, 12) - 5.5;
        r.wm = r.fm = BackroomsMod.POOL_TILE.defaultBlockState();
        if (px * px + pz * pz <= 8.5) {
            r.solid = true;
            return;
        }
        double n = b.noise(x, z, 18, 706);
        water(r, n > 0.62 ? 2 + (int) ((n - 0.62) * 24) : 0, 4, e, BackroomsMod.POOL_TILE.defaultBlockState());     // shin-deep all over, with deep places
        int lx = Math.floorMod(x, 24), lz = Math.floorMod(z, 24);
        if (lx >= 11 && lx <= 12 && lz >= 11 && lz <= 12 || Math.floorMod(x, 12) == 0 && Math.floorMod(z, 12) == 6) r.cm = PoolBlocks.TILE_GLOW.defaultBlockState();
    }

    private static void blue(PoolBuilder b, int x, int z, int e, int h, Raw r) {
        BlockState dark = BackroomsMod.DARK_POOL_TILE.defaultBlockState();
        r.wm = r.fm = dark;
        int mx = Math.floorMod(x, 16), mz = Math.floorMod(z, 16);
        if (mx < 3 && mz < 3) {
            r.solid = true;
            return;
        }
        boolean walk = mx >= 8 && mx <= 10 || mz >= 8 && mz <= 10;                       // a grid of walkways, with a pier in the middle of every pool
        if (!walk) {
            water(r, 12, 5, e, dark);
            if (r.water != Integer.MIN_VALUE && Math.floorMod(x + 2 * z, 7) == 0) r.fm = PoolBlocks.BLUE_GLOW.defaultBlockState();
        }
        if (mx == 9 && mz == 9) r.cm = PoolBlocks.BLUE_GLOW.defaultBlockState();
    }

    /** Bays of 18 between arcades two thick: a wide round arch in every bay's wall, or (a third of them) no wall there at all, and a round or a square pool in most. */
    private static void arches(PoolBuilder b, int x, int z, int e, int h, Raw r) {
        BlockState tile = PoolStyle.CREAM.defaultBlockState();
        r.wm = r.fm = tile;
        int B = 20, bx = Math.floorDiv(x, B), bz = Math.floorDiv(z, B), mx = Math.floorMod(x, B), mz = Math.floorMod(z, B);
        boolean wx = mx < 2 && e > 3, wz = mz < 2 && e > 3;                                // (never up against a wall: a doorway may be there)
        if (wx && wz) {
            r.solid = true;
            return;
        }
        if (wx || wz) {
            if (b.unit(bx, bz, wx ? 707 : 708) < 0.35) return;
            double off = Math.abs((wx ? mz : mx) - 10.5);
            int crown = Math.min(D + 4 + (int) Math.round(Math.sqrt(Math.max(0, 36 - off * off))), r.ceil);
            if (off > 5.6) r.solid = true;
            else r.ceil = crown;
            return;
        }
        double u = mx - 10.5, v = mz - 10.5;
        int mid = DeckLayout.edge(b, bx * B + 10, bz * B + 10);
        boolean whole = Math.floorDiv(bx * B + 2, R) == Math.floorDiv(bx * B + B - 1, R) && Math.floorDiv(bz * B + 2, R) == Math.floorDiv(bz * B + B - 1, R);
        if (b.unit(bx, bz, 709) < 0.9 && whole && mid >= 5) {                                 // (none where a wall would cut it in two)
            double ring = b.unit(bx, bz, 710) < 0.5 ? 6.8 - Math.sqrt(u * u + v * v) : 6 - Math.max(Math.abs(u), Math.abs(v)) + 0.5;
            water(r, (int) Math.floor(ring), 2 + (int) (b.unit(bx, bz, 711) * 3), e, PoolStyle.POOL_FLOOR.defaultBlockState());
            if (r.water == Integer.MIN_VALUE && ring >= -1.2) r.fm = PoolStyle.COPING.defaultBlockState();
        }
        if ((mx == 6 || mx == 15) && (mz == 6 || mz == 15)) r.cm = sky(3);
    }
}
