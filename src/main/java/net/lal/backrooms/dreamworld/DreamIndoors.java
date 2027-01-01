package net.lal.backrooms.dreamworld;

import static net.lal.backrooms.dreamworld.DreamCanvas.facing;
import static net.lal.backrooms.dreamworld.DreamCanvas.slab;
import static net.lal.backrooms.dreamworld.DreamCanvas.stairs;
import static net.lal.backrooms.dreamworld.DreamLayout.CLOUD;
import static net.lal.backrooms.dreamworld.DreamLayout.GROUND;
import static net.lal.backrooms.dreamworld.DreamLayout.SKY_FLOOR;
import static net.lal.backrooms.dreamworld.DreamLayout.noise;
import static net.lal.backrooms.dreamworld.DreamLayout.unit;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;

/** The places over the cloud sea that only the slits lead to: the Sky Platform, the Cornflower Corridor, the Wooden Room and the Overgrown Halls. */
final class DreamIndoors {
    private DreamIndoors() {}

    static void draw(DreamCanvas c) {
        int area = DreamLayout.pocketArea(c.minX + 9), cx = DreamLayout.cx(area);
        for (int x = c.minX; x <= c.maxX; x++)
            for (int z = c.minZ; z <= c.maxZ; z++) {
                int qx = Math.floorDiv(x, 4) * 4, qz = Math.floorDiv(z, 4) * 4;                 // in lumps of 4, like the clouds overhead: it's a lot of sea to draw
                int top = CLOUD - 6 + (int) (noise(qx, qz, 34, 201) * 8 + noise(qx, qz, 11, 202) * 3);
                for (int y = top - 2; y <= top; y++) c.put(x, y, z, DreamBlocks.CLOUD);
                if (noise(qx, qz, 15, 203) > 0.62) c.put(x, top + 1, z, DreamBlocks.MIST);
            }
        switch (area) {
            case DreamLayout.SKY -> sky(c, cx);
            case DreamLayout.CORRIDOR -> corridor(c, cx);
            case DreamLayout.ROOM -> room(c, cx);
            case DreamLayout.HALLS -> halls(c, cx);
            default -> DreamPockets.draw(c, area, cx);
        }
    }

    // ------------------------------------------------------------------ the Sky Platform: white rooms with great windows, and open walkway between

    private static void sky(DreamCanvas c, int cx) {
        int len = DreamConfig.get().skyLength, y = SKY_FLOOR;
        if (!c.touches(cx - 8, -9, cx + 8, len + 8)) return;
        for (int z = Math.max(c.minZ, -2); z <= Math.min(c.maxZ, len); z++) {
            int k = Math.floorMod(z + 2, 48);
            boolean room = k < 28 || z > len - 24;
            c.box(cx - 3, y - 1, z, cx + 3, y, z, DreamBlocks.PLASTER);
            if (!room) {                                                                       // open: a rail, with a stretch of it gone
                boolean gone = k >= 36 && k <= 39;
                if (!(gone && unit(Math.floorDiv(z + 2, 48), 1, 204) < 0.5)) c.put(cx - 3, y + 1, z, DreamBlocks.RAILING);
                if (!(gone && unit(Math.floorDiv(z + 2, 48), 1, 204) >= 0.5)) c.put(cx + 3, y + 1, z, DreamBlocks.RAILING);
                continue;
            }
            c.box(cx - 4, y - 1, z, cx + 4, y, z, DreamBlocks.PLASTER);
            c.box(cx - 4, y + 7, z, cx + 4, y + 7, z, DreamBlocks.PLASTER);
            c.box(cx - 5, y + 8, z, cx + 5, y + 8, z, slab(DreamBlocks.WHITE_SLAB, false));
            int w = Math.floorMod(z + 2, 7);
            for (int s : new int[]{-1, 1}) {
                if (w == 0) {                                                                  // a deep white pier
                    c.box(cx + s * 4, y + 1, z, cx + s * 4, y + 6, z, DreamBlocks.PLASTER);
                    c.box(cx + s * 5, y - 1, z, cx + s * 5, y + 7, z, DreamBlocks.PLASTER);
                    c.put(cx + s * 3, y + 6, z, stairs(DreamBlocks.WHITE_STAIRS, s > 0 ? Direction.EAST : Direction.WEST, true));
                } else {
                    c.put(cx + s * 4, y + 1, z, slab(DreamBlocks.WHITE_SLAB, false));
                    c.box(cx + s * 5, y + 1, z, cx + s * 5, y + 1, z, DreamBlocks.PLASTER);
                    c.box(cx + s * 5, y + 2, z, cx + s * 5, y + 6, z, DreamBlocks.PANE);
                    c.box(cx + s * 5, y - 1, z, cx + s * 5, y, z, DreamBlocks.PLASTER);
                    c.put(cx + s * 5, y + 7, z, DreamBlocks.PLASTER);
                }
            }
            if (w == 3 || w == 4) c.put(cx, y + 7, z, DreamBlocks.LAMP);
            boolean first = k == 0 && z > 0, last = k == 27 && z <= len - 24;
            if (first || last) {                                                              // an end wall with a wide way through
                c.walls(cx - 4, y + 1, z, cx + 4, y + 6, z, DreamBlocks.PLASTER);
                c.clear(cx - 1, y + 1, z, cx + 1, y + 4, z);
            }
        }
        for (DreamLayout.Slit s : DreamLayout.slits())
            if (s.area() == DreamLayout.SKY) {
                c.box(cx - 5, y - 1, s.z(), cx + 5, y + 7, s.z(), DreamBlocks.PLASTER);
                c.slit(s, s.x(), s.y(), s.z(), DreamBlocks.SLIT_WHITE, DreamBlocks.PLASTER);
            }
    }

    // ------------------------------------------------------------------ the Cornflower Corridor

    private static void corridor(DreamCanvas c, int cx) {
        int len = DreamConfig.get().corridorLength, y = GROUND;
        if (!c.touches(cx - 8, -9, cx + 8, len + 8)) return;
        Block wall = DreamBlocks.BEAM;
        for (int z = Math.max(c.minZ, -2); z <= Math.min(c.maxZ, len); z++) {
            c.box(cx - 5, y - 1, z, cx + 5, y - 1, z, wall);
            c.box(cx - 2, y, z, cx + 3, y, z, DreamBlocks.GRASS);
            c.box(cx + 4, y, z, cx + 4, y + 8, z, wall);
            // the ceiling: panels let into its middle, a band of dark boards down the right
            c.box(cx - 1, y + 7, z, cx + 3, y + 8, z, wall);
            c.box(cx - 2, y + 7, z, cx - 2, y + 7, z, DreamBlocks.DARK_BOARDS);
            c.box(cx - 1, y + 7, z, cx - 1, y + 7, z, DreamBlocks.DARK_BOARDS);
            c.box(cx - 5, y + 8, z, cx - 1, y + 8, z, wall);
            int p = Math.floorMod(z, 7);
            if (p >= 2 && p <= 3) for (int x = 1; x <= 2; x++) c.put(cx + x, y + 7, z, slab(DreamBlocks.WHITE_SLAB, true));      // (nothing in them is lit)
            // the right: a sill, then tall windows set deep between piers, each with a white board hung beside it
            int w = Math.floorMod(z, 6);
            c.box(cx - 4, y, z, cx - 3, y + 1, z, wall);
            c.box(cx - 4, y + 7, z, cx - 3, y + 7, z, wall);
            c.box(cx - 5, y, z, cx - 5, y + 7, z, wall);
            if (w == 0 || w == 5 || z < 0 || z > len - 2) c.box(cx - 4, y + 2, z, cx - 3, y + 6, z, wall);
            else {
                c.box(cx - 4, y + 2, z, cx - 4, y + 5, z, DreamBlocks.PANE);
                c.box(cx - 4, y + 6, z, cx - 3, y + 6, z, wall);
                c.box(cx - 5, y + 2, z, cx - 5, y + 5, z, net.minecraft.world.level.block.Blocks.AIR);
            }
            if (w == 0 && z > 0 && z < len - 2) c.box(cx - 2, y + 3, z, cx - 2, y + 5, z, facing(DreamBlocks.CURTAIN, Direction.EAST));
            // the left: iron-white doors, flush, going nowhere
            if (z > 2 && z < len - 2 && Math.floorMod(z, 7) == 6) {
                c.door(cx + 4, y + 1, z, DreamBlocks.DOOR_WHITE, Direction.WEST);
                c.box(cx + 5, y, z, cx + 5, y + 2, z, wall);
            }
            // the meadow
            for (int x = cx - 2; x <= cx + 3; x++) {
                double u = unit(x, z, 211), n = noise(x, z, 4, 212);
                if (z < 0 || Math.abs(x - cx) <= 0 && z < 6) continue;
                if (u < 0.10 + 0.34 * n) c.put(x, y + 1, z, DreamBlocks.CORNFLOWER);
                else if (u < 0.86) c.put(x, y + 1, z, u < 0.66 ? DreamBlocks.TALL_GRASS : DreamBlocks.SHORT_GRASS);
            }
        }
        for (DreamLayout.Slit s : DreamLayout.slits())
            if (s.area() == DreamLayout.CORRIDOR) {
                c.box(cx - 5, y, s.z(), cx + 4, y + 8, s.z(), wall);
                if (s.dir() > 0) {                                                             // the white light at the far end
                    c.box(cx - 2, y + 1, s.z(), cx + 2, y + 5, s.z(), DreamBlocks.LAMP);
                    c.box(cx - 2, y + 1, s.z() - 1, cx + 2, y + 1, s.z() - 1, net.minecraft.world.level.block.Blocks.AIR);
                }
                c.slit(s, s.x(), s.y(), s.z(), DreamBlocks.SLIT_WHITE, wall);
            }
    }

    // ------------------------------------------------------------------ the Wooden Room

    private static void room(DreamCanvas c, int cx) {
        int y = GROUND, b = DreamLayout.ROOM_BACK;
        if (!c.touches(cx - 12, -9, cx + 12, b + 9)) return;
        // stone footing, boards, logs at the corners, a dark ceiling on beams
        c.box(cx - 9, y - 2, -1, cx + 9, y - 1, b, DreamBlocks.COBBLE);
        c.box(cx - 8, y, 0, cx + 8, y, b - 1, DreamBlocks.OAK_FLOOR);
        c.walls(cx - 9, y, -1, cx + 9, y, b, DreamBlocks.COBBLE);
        c.walls(cx - 9, y + 1, -1, cx + 9, y + 7, b, DreamBlocks.OAK_PANEL);
        c.box(cx - 10, y + 8, -2, cx + 10, y + 8, b + 1, DreamBlocks.DARK_BOARDS);
        c.box(cx - 9, y + 9, -1, cx + 9, y + 9, b, slab(DreamBlocks.WOOD_SLAB, false));
        for (int x : new int[]{-9, 9}) for (int z : new int[]{-1, b}) c.box(cx + x, y + 1, z, cx + x, y + 7, z, DreamBlocks.STRIPPED_LOG);
        for (int z = 2; z < b; z += 4)
            c.box(cx - 8, y + 7, z, cx + 8, y + 7, z, DreamBlocks.STRIPPED_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X));
        // great framed windows, on the front both sides of the slit, and round the sides
        for (int k = 1; k <= 6; k++) {
            for (int x = -8; x <= 8; x++) if (x < -1 || x > 4) c.put(cx + x, y + k, -1, DreamBlocks.PANE);
            for (int x = 1; x <= 7; x++) c.put(cx + x, y + k, b, DreamBlocks.PANE);
            for (int z = 2; z <= b - 3; z++) for (int s : new int[]{-9, 9}) if (z != 6) c.put(cx + s, y + k, z, DreamBlocks.PANE);
        }
        // a half wall of boards, furniture
        c.box(cx + 4, y + 1, 7, cx + 4, y + 3, 11, DreamBlocks.OAK_PANEL);
        c.box(cx + 5, y + 1, 9, cx + 7, y + 1, 11, slab(DreamBlocks.WHITE_SLAB, false));
        c.box(cx - 7, y + 1, 5, cx - 5, y + 1, 8, DreamBlocks.RUG);
        for (int z = 5; z <= 8; z++) c.put(cx - 8, y + 1, z, stairs(DreamBlocks.SEAT_STAIRS, Direction.WEST, false));
        c.put(cx + 7, y + 1, 1, DreamBlocks.BAMBOO);
        c.put(cx + 7, y + 2, 1, DreamBlocks.POT_WHITE);
        c.put(cx - 7, y + 1, 1, DreamBlocks.POT_FERN);
        for (int x : new int[]{-5, 5}) c.put(cx + x, y + 6, 6, DreamBlocks.HANGING_LAMP);
        for (DreamLayout.Slit s : DreamLayout.slits())
            if (s.area() == DreamLayout.ROOM) {
                c.box(s.x() - 2, y + 1, s.z(), s.x() + 2, y + 7, s.z(), DreamBlocks.OAK_PANEL);
                c.slit(s, s.x(), s.y(), s.z(), DreamBlocks.SLIT_OAK, DreamBlocks.OAK_PANEL);
            }
    }

    // ------------------------------------------------------------------ the Overgrown Halls

    private static final int BAY = 20, HIGH = 12;

    /** Is the wall on this side of a bay there? (0: its west side, 1: its north) */
    private static boolean wall(int i, int j, int side) {
        if (i == 0 && j == 0 || side == 0 && i == 1 && j == 0 || side == 1 && i == 0 && j == 1) return false;
        return unit(i * 2L + side, j, 221) < 0.55;
    }

    private static void halls(DreamCanvas c, int cx) {
        int H = DreamLayout.HALLS_HALF, y = GROUND, top = y + HIGH;
        if (!c.touches(cx - H - 8, -H - 8, cx + H + 8, H + 8)) return;
        for (int x = Math.max(c.minX, cx - H); x <= Math.min(c.maxX, cx + H); x++)
            for (int z = Math.max(c.minZ, -H); z <= Math.min(c.maxZ, H); z++) {
                int a = x - cx + BAY / 2, b = z + BAY / 2, i = Math.floorDiv(a, BAY), j = Math.floorDiv(b, BAY), u = Math.floorMod(a, BAY), v = Math.floorMod(b, BAY);
                c.put(x, y - 1, z, DreamBlocks.STONE);
                c.put(x, y, z, DreamBlocks.GRASS);
                boolean edge = Math.abs(x - cx) == H || Math.abs(z) == H;
                boolean pillar = (u < 3 || u >= BAY - 1) && (v < 3 || v >= BAY - 1);
                boolean west = u < 3 && wall(i, j, 0) && !(v > 7 && v < 14 && unit(i, j, 222) < 0.62);
                boolean north = v < 3 && wall(i, j, 1) && !(u > 7 && u < 14 && unit(i, j, 223) < 0.62);
                // some walls stop short of the roof
                int h = edge || pillar ? HIGH : west ? unit(i, j, 224) < 0.25 ? 8 : HIGH : north ? unit(i, j, 225) < 0.25 ? 8 : HIGH : 0;
                if (h > 0) for (int k = 1; k <= h; k++) c.put(x, y + k, z, DreamBlocks.PLASTER_GRAY);
                // the roof: deep beams, square openings to the sky
                int p = Math.floorMod(x - cx + 3, 8), q = Math.floorMod(z + 3, 8);
                if (p < 3 || q < 3 || edge) for (int k = 0; k < 2; k++) c.put(x, top + k, z, DreamBlocks.PLASTER_GRAY);
                if (h > 0) continue;
                double n = noise(x, z, 9, 226), g = unit(x, z, 227), hump = noise(x, z, 12, 228);
                boolean clear = Math.hypot(x - cx, z) < 2.5;
                if (hump > 0.80 && !clear) {
                    int bush = 1 + (int) ((hump - 0.80) * 16);
                    for (int k = 1; k <= bush; k++) c.put(x, y + k, z, DreamBlocks.LEAVES);
                } else if (g < 0.60 + 0.34 * n && !clear) c.put(x, y + 1, z, DreamBlocks.TALL_GRASS);
                else if (g < 0.96) c.put(x, y + 1, z, DreamBlocks.SHORT_GRASS);
            }
        for (DreamLayout.Slit s : DreamLayout.slits())
            if (s.area() == DreamLayout.HALLS) {
                c.box(s.x() - 3, s.y(), s.z(), s.x() + 3, s.y() + 4, s.z(), DreamBlocks.PLASTER_GRAY);
                c.box(s.x() - 2, s.y(), s.z() - s.dir() * 3 - 1, s.x() + 2, s.y() + 3, s.z() - s.dir() * 3 + 1, net.minecraft.world.level.block.Blocks.AIR);
                c.clear(s.x(), s.y(), Math.min(s.z() - s.dir(), s.z() - s.dir() * 2), s.x(), s.y() + 2, Math.max(s.z() - s.dir(), s.z() - s.dir() * 2));
                c.slit(s, s.x(), s.y(), s.z(), DreamBlocks.SLIT_WHITE, DreamBlocks.PLASTER_GRAY);
            }
    }
}
