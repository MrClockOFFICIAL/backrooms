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

    /** A Studio cell has just been built: whatever goes up or down through the middle of it is put (back) in, and opened on this level. */
    static void afterCell(ServerLevel L, int level, int i, int j) {
        int cx = i * StudioBuilder.CELL + StudioBuilder.CELL / 2, cz = j * StudioBuilder.CELL + StudioBuilder.CELL / 2;
        int tx = Math.floorDiv(cx, Layers.TILE), tz = Math.floorDiv(cz, Layers.TILE);
        int f = StudioLevels.floor(level);
        if (level != StudioLevels.TOP && StudioLevels.through(L, i, j, Shaft.SALT_SB)) basement(L, cx, cz, level);
        if (level == StudioLevels.MIDDLE && hasLevel0Stair(L.getSeed(), tx, tz)) tryLevel0(L, tx, tz, i, j);
        if (level == StudioLevels.TOP && StudioLevels.through(L, i, j, Shaft.SALT_LS) && Studio.Data.get(L).hasKey("ls1|" + tx + "|" + tz)) {
            Shaft.place(L, cx, cz, Strata.STUDIO_FLOOR, ABOVE, StudioLevels.floor(StudioLevels.MIDDLE) + StudioRender.HIGH + 1, Strata.STUDIO_TOP - 1);
            openAt(L, cx, cz, Strata.STUDIO_FLOOR, level);
        }
        if (level == StudioLevels.TOP) {                                                        // an old drop goes on down through this level
            int x0 = i * StudioBuilder.CELL, z0 = j * StudioBuilder.CELL;
            for (int[] p : oldPits(L, x0 - 3, z0 - 3, x0 + StudioBuilder.CELL + 3, z0 + StudioBuilder.CELL + 3))
                Shaft.chute(L, p[0], p[1], 1, Strata.STUDIO_FLOOR, ABOVE, f + StudioRender.LOW, f + StudioRender.HIGH, 14);
        }
        StudioLevels.Links l = StudioLevels.links(L, Math.floorDiv(i, 4), Math.floorDiv(j, 4));
        int c = Math.floorMod(i, 4) * 4 + Math.floorMod(j, 4);
        if (level < StudioLevels.TOP && l.stairs(level).contains(c) && (level == StudioLevels.BOTTOM || l.up().contains(c))) flight(L, cx, cz, level, level);
        if (level > StudioLevels.BOTTOM && (level == StudioLevels.TOP ? l.up() : l.down()).contains(c)) flight(L, cx, cz, level - 1, level);
        if (l.hatch(level) == c) for (int y = f + StudioRender.LOW - 1; y > f - StudioLevels.GAP + StudioRender.LOFT; y--) ladder(L, cx, y, cz);
    }

    /** A height no part of a stairwell in the Studio's band depends on: only that Level 0 is somewhere up there. */
    private static final int ABOVE = 64;

    /** The stairwell between two levels, {@code from} and the one over it: all of it but the part standing in the other one, which is that one's to build. */
    private static void flight(ServerLevel L, int cx, int cz, int from, int built) {
        int bot = StudioLevels.floor(from), top = StudioLevels.floor(from + 1);
        boolean low = built == from;
        Shaft.place(L, cx, cz, bot, top, low ? bot : bot + StudioRender.HIGH + 1, low ? top + StudioRender.LOW - 1 : top + 4);
        if (low) Shaft.open(L, Shaft.footDoor(cx, cz, bot), Shaft.bottomOut(), bot, 3, StudioBlocks.FLOOR.defaultBlockState(), 20);
        else Shaft.open(L, Shaft.headDoor(cx, cz, bot, top), Shaft.topOut(bot, top), top, 3, StudioBlocks.FLOOR.defaultBlockState(), 20);
    }

    /** The way out of a stairwell that goes on past a level. */
    private static void openAt(ServerLevel L, int cx, int cz, int fBot, int level) {
        int f = StudioLevels.floor(level);
        BlockPos d = Shaft.headDoor(cx, cz, fBot, f);
        for (int y = 0; y < 2; y++) L.setBlock(d.above(y), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        Shaft.open(L, d, Shaft.topOut(fBot, f), f, 3, StudioBlocks.FLOOR.defaultBlockState(), 20);
    }

    /** The one down to the Basement: from the middle level, through the bottom one, with a way out on each. */
    private static void basement(ServerLevel L, int cx, int cz, int built) {
        int fBot = Strata.BASEMENT_FLOOR, fTop = Strata.STUDIO_FLOOR;
        Studio.Data d = Studio.Data.get(L);
        int i = Math.floorDiv(cx, StudioBuilder.CELL), j = Math.floorDiv(cz, StudioBuilder.CELL);
        if (built == StudioLevels.MIDDLE) {
            net.lal.backrooms.Landmarks.add(L, "l0:basement_stair", new BlockPos(cx, fTop + 1, cz));
            Shaft.place(L, cx, cz, fBot, fTop, Strata.BASEMENT_TOP, fTop + 4);
            Shaft.open(L, Shaft.headDoor(cx, cz, fBot, fTop), Shaft.topOut(fBot, fTop), fTop, 3, StudioBlocks.FLOOR.defaultBlockState(), 20);
        } else Shaft.place(L, cx, cz, fBot, fTop, Strata.BASEMENT_TOP, fTop + StudioRender.LOW - 1);
        if (built == StudioLevels.BOTTOM || d.has(StudioLevels.BOTTOM, i, j)) openAt(L, cx, cz, fBot, StudioLevels.BOTTOM);
    }

    /** A block of the tube a ladder goes up in, from the Rigging to the floor of the level over it. */
    static void ladder(ServerLevel L, int cx, int y, int cz) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
            L.setBlock(p.set(cx + dx, y, cz + dz), dx == 0 && dz == 0 ? StudioRender.LADDER : StudioBlocks.WALL.defaultBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS | net.minecraft.world.level.block.Block.UPDATE_KNOWN_SHAPE);
    }

    /** The deep pits' drops that go all the way to the middle level (dug before there was one over it), near a region: {x, z}. */
    static java.util.List<int[]> oldPits(ServerLevel L, int x0, int z0, int x1, int z1) {
        java.util.List<int[]> out = new java.util.ArrayList<>();
        for (int[] c : Strata.Chutes.get(L).all())
            if (c[0] >= x0 && c[0] <= x1 && c[1] >= z0 && c[1] <= z1 && !Studio.Data.get(L).hasKey("tp|" + c[0] + "|" + c[1])) out.add(c);
        return out;
    }

    /**
     * The bottomless pit in a Level 0 section's pit grid is a real drop: its 2 x 2 hole goes on, walled, from under the pit (y = fTop) down to the Studio's top level, where a
     * landing is cut for it (the Studio cells under it are built now, so there is a floor to land on) and joined to the nearest studio room or corridor. Falling
     * in it costs nothing.
     */
    public static void deepPit(ServerLevel L, int cx, int cz, int fTop) {
        if (L.dimension() != net.lal.backrooms.BackroomsDims.LEVEL0) return;               // (only Level 0's own dimension has a Studio under it)
        for (int dx = -2; dx <= 2; dx += 4) for (int dz = -2; dz <= 2; dz += 4) Studio.ensure(L, StudioLevels.TOP, Math.floorDiv(cx + dx, StudioBuilder.CELL), Math.floorDiv(cz + dz, StudioBuilder.CELL));
        int fBot = StudioLevels.floor(StudioLevels.TOP);
        Studio.Data.get(L).addKey("tp|" + cx + "|" + cz);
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
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {   // what of it stands in Level 0 is papered like the walls round it
                if (Math.abs(dx) < 2 && Math.abs(dz) < 2) continue;
                for (int y = 1; y <= 4; y++) {
                    BlockPos q = new BlockPos(c[0] + dx, fTop + y, c[1] + dz);
                    if (L.getBlockState(q).isAir()) continue;
                    L.setBlock(q, (y == 1 ? BackroomsMod.BASEBOARDS : y == 4 ? BackroomsMod.CROWNS : BackroomsMod.WALLPAPERS).get(0).defaultBlockState(), 2);
                }
            }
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
            if (d.has(StudioLevels.TOP, ci, cj)) openAt(L, c[0], c[1], fBot, StudioLevels.TOP);        // (it goes through the top level: there is a way out on that too)
        }
    }
}
