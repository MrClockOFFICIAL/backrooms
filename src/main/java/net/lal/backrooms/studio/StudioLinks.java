package net.lal.backrooms.studio;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.BackroomsTiles;
import net.lal.backrooms.Strata;
import net.lal.backrooms.layers.Layers;
import net.lal.backrooms.layers.Shaft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * The real stairwells that join the Abandoned Studio to the layers over and under it (see {@link Shaft}): to the Basement under every section, and, in
 * about one Level 0 section in 25 [DEFAULT], up to Level 0. A stairwell stands in the middle of one of the Studio's cells, so each side of it is built by whoever
 * is built first and the other side follows when the other one is.
 */
public final class StudioLinks {

    private StudioLinks() {}

    public static boolean hasLevel0Stair(long seed, int tx, int tz) {
        if (net.lal.backrooms.BackroomsGenerator.forceStudioStair) return true;
        long h = Layers.mix(seed, tx, tz, 0x15B1L);
        return ((h >>> 11) & 0xFFFF) / 65536.0 < net.lal.backrooms.BackroomsGenerator.STUDIO_STAIR_CHANCE;
    }

    /** A Studio cell has just been built: the Studio's half of the stairwell down to the Basement if it stands here, and of the one up to Level 0. */
    static void afterCell(ServerLevel L, int i, int j) {
        int cx = i * StudioBuilder.CELL + StudioBuilder.CELL / 2, cz = j * StudioBuilder.CELL + StudioBuilder.CELL / 2;
        int tx = Math.floorDiv(cx, Layers.TILE), tz = Math.floorDiv(cz, Layers.TILE);
        int[] c = Shaft.cellCenter(L.getSeed(), tx, tz, Shaft.SALT_SB);
        if (c[0] == cx && c[1] == cz) {
            int fBot = Strata.BASEMENT_FLOOR, fTop = Strata.STUDIO_FLOOR;
            net.lal.backrooms.Landmarks.add(L, "l0:basement_stair", new BlockPos(cx, fTop + 1, cz));
            Shaft.place(L, cx, cz, fBot, fTop, Strata.BASEMENT_TOP, fTop + 4);
            BlockPos hd = Shaft.headDoor(cx, cz, fBot, fTop);
            Shaft.open(L, hd, Shaft.topOut(fBot, fTop), fTop, 3, StudioBlocks.FLOOR.defaultBlockState(), 20);
        }
        if (hasLevel0Stair(L.getSeed(), tx, tz)) tryLevel0(L, tx, tz, i, j);
    }

    /**
     * The bottomless pit in a Level 0 section's pit grid is a real drop: its 2 x 2 hole goes on, walled, from under the pit (y = fTop) down to the Studio, where a
     * landing is cut for it (the Studio cells under it are built now, so there is a floor to land on) and joined to the nearest studio room or corridor. Falling
     * in it costs nothing.
     */
    public static void deepPit(ServerLevel L, int cx, int cz, int fTop) {
        if (L.dimension() != net.lal.backrooms.BackroomsDims.LEVEL0) return;               // (only Level 0's own dimension has a Studio under it)
        for (int dx = -2; dx <= 2; dx += 4) for (int dz = -2; dz <= 2; dz += 4) Studio.ensure(L, Math.floorDiv(cx + dx, StudioBuilder.CELL), Math.floorDiv(cz + dz, StudioBuilder.CELL));
        int fBot = Strata.STUDIO_FLOOR;
        Shaft.chute(L, cx, cz, 1, fBot, fTop, fBot + 1, fTop - 1, 14);
        Shaft.connect(L, cx + 2, cz, fBot, 3, net.minecraft.core.Direction.EAST, StudioBlocks.FLOOR.defaultBlockState(), 40);
        Strata.Chutes.get(L).add(cx, cz, 1);
    }

    /**
     * For a Level 0 section that was built before its stairwell existed (an older world, or the chance was raised): places the stairwell now and builds the Studio
     * cell under it, so it can be walked down. Cheap when there is nothing to do.
     */
    public static void ensureStair(ServerLevel L, int tx, int tz) {
        if (L.dimension() != net.lal.backrooms.BackroomsDims.LEVEL0 || !hasLevel0Stair(L.getSeed(), tx, tz)) return;
        Studio.Data d = Studio.Data.get(L);
        if (d.hasKey("ls1|" + tx + "|" + tz)) return;
        if (!BackroomsTiles.get(L).has(tx, tz)) return;
        if (!net.lal.backrooms.Ahead.ready(L, net.lal.backrooms.Ahead.Area.tile(tx, tz))) return;           // next time, once its ground is loaded
        tryLevel0(L, tx, tz);
        if (!d.hasKey("ls0|" + tx + "|" + tz)) return;
        int[] c = Shaft.cellCenter(L.getSeed(), tx, tz, Shaft.SALT_LS);
        Studio.ensure(L, Math.floorDiv(c[0], StudioBuilder.CELL), Math.floorDiv(c[1], StudioBuilder.CELL));
        tryLevel0(L, tx, tz);
    }

    /** Called when a Level 0 section is built, and when a Studio cell is: places whichever halves of the stairwell between them can be placed now. */
    public static void tryLevel0(ServerLevel L, int tx, int tz) {
        tryLevel0(L, tx, tz, Integer.MIN_VALUE, 0);
    }

    /** As above; (builtI, builtJ) is a Studio cell that has only just been built (it is recorded as built a moment after). */
    private static void tryLevel0(ServerLevel L, int tx, int tz, int builtI, int builtJ) {
        if (L.dimension() != net.lal.backrooms.BackroomsDims.LEVEL0) return;
        if (!hasLevel0Stair(L.getSeed(), tx, tz)) return;
        BackroomsTiles tiles = BackroomsTiles.get(L);
        Integer f = tiles.floorY(tx, tz);
        if (f == null || !tiles.isV3(tx, tz) || !tiles.hasFloor(tx, tz, f)) return;
        int[] c = Shaft.cellCenter(L.getSeed(), tx, tz, Shaft.SALT_LS);
        Studio.Data d = Studio.Data.get(L);
        int fBot = Strata.STUDIO_FLOOR, fTop = f;
        String k0 = "ls0|" + tx + "|" + tz, k1 = "ls1|" + tx + "|" + tz;
        if (!d.hasKey(k0)) {                                                    // Level 0's half: the top of it, from the Studio's band up to the floor
            d.addKey(k0);
            Shaft.place(L, c[0], c[1], fBot, fTop, Strata.STUDIO_TOP, fTop + 4);
            BlockPos hd = Shaft.headDoor(c[0], c[1], fBot, fTop);
            Shaft.open(L, hd, Shaft.topOut(fBot, fTop), fTop, 3, BackroomsMod.LEVEL0_CARPET.defaultBlockState(), 40);
            net.lal.backrooms.Landmarks.add(L, "l0:studio_stair", new BlockPos(c[0], fTop + 1, c[1]));
        }
        int ci = Math.floorDiv(c[0], StudioBuilder.CELL), cj = Math.floorDiv(c[1], StudioBuilder.CELL);
        if (!d.hasKey(k1) && (d.has(ci, cj) || (ci == builtI && cj == builtJ))) {   // the Studio's half, once its cell is there
            d.addKey(k1);
            Shaft.place(L, c[0], c[1], fBot, fTop, Strata.BASEMENT_TOP, Strata.STUDIO_TOP - 1);
            BlockPos fd = Shaft.footDoor(c[0], c[1], fBot);
            Shaft.open(L, fd, Shaft.bottomOut(), fBot, 3, StudioBlocks.FLOOR.defaultBlockState(), 20);
        }
    }
}
