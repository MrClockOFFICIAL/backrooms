package net.lal.backrooms.dreamworld;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;

import static net.lal.backrooms.dreamworld.DreamLayout.*;

/**
 * Builds the Dreamworld one 32 x 32 cell at a time. Every area is drawn by pure functions of (x, z) and the layout, so a cell
 * is the same whenever and from wherever it is built, and the big things (a villa, a turbine, a train) are drawn whole by every
 * cell they touch (see {@link DreamCanvas}).
 */
final class DreamBuilder {
    final DreamCanvas c;

    DreamBuilder(ServerLevel level) {
        c = new DreamCanvas(level);
    }

    /** Builds cell (ci, cj). */
    void build(int ci, int cj) {
        c.cell(ci, cj);
        int area = areaOf(c.minX + 16);
        int lx0 = c.minX - cx(area), lx1 = c.maxX - cx(area);
        switch (area) {
            case HILLS -> hills();
            case SKY -> sky(lx0, lx1);
            case CORRIDOR -> {
                corridor(cx(CORRIDOR), -4, DreamConfig.get().corridorLength);
                slitEnd(CORRIDOR);
            }
            case ROOM -> room();
            case LONELY -> lonely();
            case POPPY -> poppy();
            case HALLS -> halls();
            default -> wind();
        }
        papers();
        c.connectAll();
    }

    /** About one cell in PAPER_ODDS has a sheet of paper lying on the ground, on whatever firm ground its spot has. [DEFAULT] odds. */
    static final int PAPER_ODDS = 10;

    private void papers() {
        if (hash(c.minX, c.minZ, 111) * PAPER_ODDS >= 1) return;
        int x = c.minX + 4 + (int) (hash(c.minX, c.minZ, 112) * (c.maxX - c.minX - 8)), z = c.minZ + 4 + (int) (hash(c.minX, c.minZ, 113) * (c.maxZ - c.minZ - 8));
        for (int y = GROUND + 12; y > GROUND - 40; y--) {
            net.minecraft.core.BlockPos p = new net.minecraft.core.BlockPos(x, y, z);
            if (c.level.getBlockState(p).isAir() || !c.level.getBlockState(p).isFaceSturdy(c.level, p, net.minecraft.core.Direction.UP)) continue;
            if (c.level.getBlockState(p.above()).isAir()) c.put(x, y + 1, z, DreamBlocks.PAPER);
            return;
        }
    }

    private void slitEnd(int area) {
        for (Slit s : slits()) if (s.area() == area) c.slit(s.x(), s.y(), s.z(), area == HILLS ? 2 : (area == SKY ? 3 : 2), 6, DreamBlocks.PLASTER, true);
    }

    private double hash(int x, int z, int salt) {
        return unit(x, z, salt);
    }

    // ------------------------------------------------------------------ a flat plain (a grass slab)

    private void plain(int x0, int z0, int x1, int z1, int thickness) {
        for (int x = Math.max(x0, c.minX); x <= Math.min(x1, c.maxX); x++)
            for (int z = Math.max(z0, c.minZ); z <= Math.min(z1, c.maxZ); z++) {
                c.put(x, GROUND, z, DreamBlocks.GRASS);
                for (int y = GROUND - 1; y > GROUND - thickness; y--) c.put(x, y, z, y >= GROUND - 3 ? DreamBlocks.DIRT : DreamBlocks.STONE);
            }
    }

    private void flora(int x0, int z0, int x1, int z1, double poppy, double tall, double flower, Block flowerBlock) {
        for (int x = Math.max(x0, c.minX); x <= Math.min(x1, c.maxX); x++)
            for (int z = Math.max(z0, c.minZ); z <= Math.min(z1, c.maxZ); z++) {
                double h = hash(x, z, 31);
                if (h < poppy) c.put(x, GROUND + 1, z, DreamBlocks.POPPY);
                else if (h < poppy + tall) c.put(x, GROUND + 1, z, DreamBlocks.SHORT_GRASS);
                else if (h < poppy + tall + flower) c.put(x, GROUND + 1, z, flowerBlock);
                if (tall > 0.05 && h > 0.97) c.tallPlant(x, GROUND + 1, z, DreamBlocks.TALL_GRASS);
            }
    }

    /** Lone dream trees: one possible in each (spacing x spacing) square, with this chance, where the test allows; ground is the hills or flat. */
    private void trees(int originX, int originZ, int spacing, double chance, int salt, java.util.function.BiPredicate<Integer, Integer> ok, boolean hills) {
        for (int gi = Math.floorDiv(c.minX - originX - 14, spacing); gi <= Math.floorDiv(c.maxX - originX + 14, spacing); gi++)
            for (int gj = Math.floorDiv(c.minZ - originZ - 14, spacing); gj <= Math.floorDiv(c.maxZ - originZ + 14, spacing); gj++) {
                if (hash(gi, gj, salt) >= chance) continue;
                int x = originX + gi * spacing + 8 + (int) (hash(gi, gj, salt + 1) * (spacing - 16)), z = originZ + gj * spacing + 8 + (int) (hash(gi, gj, salt + 2) * (spacing - 16));
                if (!ok.test(x, z)) continue;
                DreamTree.draw(c, x, hills ? natural(x, z) : GROUND, z, gi * 7919L + gj * 104729L + salt);
            }
    }

    // ------------------------------------------------------------------ 1. Village Hills

    private void hills() {
        DreamConfig k = DreamConfig.get();
        for (int x = c.minX; x <= c.maxX; x++)
            for (int z = c.minZ; z <= c.maxZ; z++) {
                boolean pit = inPit(x, z);
                int g = pit ? pitGround(x, z) : natural(x, z);
                if (g == Integer.MIN_VALUE) continue; // the shaft
                int bottom = pit ? pitInnerGround(x, z) : g - 4;
                if (pit) bottom = Math.min(bottom, g - 1);
                for (int y = bottom; y < g; y++) c.put(x, y, z, y >= g - 3 ? DreamBlocks.DIRT : DreamBlocks.STONE);
                c.put(x, g, z, pit ? DreamBlocks.GRASS : (Math.floorMod(Math.floorDiv(x, 6), 2) == 0 ? DreamBlocks.TURF_LIGHT : DreamBlocks.TURF_DARK));   // mown in stripes
                if (!pit && hash(x, z, 5) < 0.012) c.put(x, g + 1, z, DreamBlocks.WILDFLOWER);
                else if (!pit && hash(x, z, 6) < 0.02) c.put(x, g + 1, z, DreamBlocks.SHORT_GRASS);
            }
        // the houses, far apart
        int hs = k.houseSpacing;
        for (int gi = Math.floorDiv(c.minX - 40, hs); gi <= Math.floorDiv(c.maxX, hs); gi++)
            for (int gj = Math.floorDiv(c.minZ - 40, hs); gj <= Math.floorDiv(c.maxZ, hs); gj++) {
                int[] h = hillHouse(gi, gj);
                if (h != null) {
                    pad(h[0] - 1, h[1] - 1, h[0] + 9, h[1] + 7, h[2], false);
                    c.house(h[0], h[1], h[2], DreamBlocks.PLASTER, DreamBlocks.ROOF_STAIRS_GRAY, DreamBlocks.ROOF_GRAY, DreamBlocks.WINDOW_BLACK);
                    c.put(h[0] - 2, h[2] + 1, h[1] - 2, DreamBlocks.POST_LAMP);                    // a lamp at each corner of the yard, and a pot of flowers
                    c.put(h[0] + 10, h[2] + 1, h[1] + 8, DreamBlocks.POST_LAMP);
                    c.put(h[0] - 2, h[2] + 1, h[1] + 8, Blocks.POTTED_RED_TULIP);
                }
            }
        // the houses sunk into the hole's slopes
        for (int[] h : pitHouses()) {
            if (!c.touches(h[0] - 2, h[1] - 2, h[0] + 10, h[1] + 8)) continue;
            pad(h[0] - 1, h[1] - 1, h[0] + 9, h[1] + 7, h[2], true);
            c.house(h[0], h[1], h[2], DreamBlocks.PLASTER, DreamBlocks.ROOF_STAIRS_GRAY, DreamBlocks.ROOF_GRAY, DreamBlocks.WINDOW_BLACK);
        }
        trees(0, 0, 200, 0.22, 1000, (x, z) -> !inPit(x, z) && Math.abs(x - SLIT_HILLS_X) > 14 && (Math.abs(x) > 24 || Math.abs(z) > 24)
                && hillHouse(Math.floorDiv(x, DreamConfig.get().houseSpacing), Math.floorDiv(z, DreamConfig.get().houseSpacing)) == null
                && Math.hypot(x - DreamConfig.get().pitX, z - DreamConfig.get().pitZ) > DreamConfig.get().pitRadius + 12, true);
        // the way to the Sky Platform
        Slit s = slitOf(HILLS);
        pad(s.x() - 4, s.z() - 2, s.x() + 4, s.z() + 5, s.y() - 1, false);
        c.slit(s.x(), s.y(), s.z(), 2, 6, DreamBlocks.PLASTER, true);
    }

    /** Levels a patch to a given ground height: filled up with dirt, cut down to grass, the air above it cleared. */
    private void pad(int x0, int z0, int x1, int z1, int y, boolean solidBelow) {
        for (int x = Math.max(x0, c.minX); x <= Math.min(x1, c.maxX); x++)
            for (int z = Math.max(z0, c.minZ); z <= Math.min(z1, c.maxZ); z++) {
                int g = inPit(x, z) ? pitGround(x, z) : natural(x, z);
                if (g == Integer.MIN_VALUE) g = y;
                int low = solidBelow ? Math.min(g, y) - 2 : Math.min(g, y) - 1;
                if (solidBelow) low = Math.max(5, Math.min(low, y - 12));
                for (int yy = low; yy < y; yy++) c.put(x, yy, z, yy >= y - 3 ? DreamBlocks.DIRT : DreamBlocks.STONE);
                c.put(x, y, z, DreamBlocks.GRASS);
                for (int yy = y + 1; yy <= Math.max(g, y) + 12; yy++) c.air(x, yy, z);
            }
    }

    // ------------------------------------------------------------------ 2. Sky Platform

    private void sky(int lx0, int lx1) {
        DreamConfig k = DreamConfig.get();
        int cx = cx(SKY), len = k.skyLength;
        if (!c.touches(cx - 6, -30, cx + 6, len + 6)) return;
        for (int x = cx - 3; x <= cx + 3; x++)
            for (int z = Math.max(c.minZ, -20); z <= Math.min(c.maxZ, len + 2); z++) {
                if (!c.in(x, z)) continue;
                boolean stripe = x == cx - 2 || x == cx + 2;
                c.put(x, SKY_FLOOR, z, stripe ? DreamBlocks.STRIPE : DreamBlocks.PLASTER_GRAY);
                c.put(x, SKY_FLOOR - 1, z, DreamBlocks.ASPHALT);
            }
        for (int z = Math.max(c.minZ, -20); z <= Math.min(c.maxZ, len + 2); z++) {
            boolean gap = Math.floorMod(z, 12) >= 5 && Math.floorMod(z, 12) <= 6;
            if (!gap) {
                c.putU(cx - 3, SKY_FLOOR + 1, z, DreamBlocks.RAILING);
                c.putU(cx + 3, SKY_FLOOR + 1, z, DreamBlocks.RAILING);
                c.putU(cx - 3, SKY_FLOOR + 2, z, DreamBlocks.RAILING);
                c.putU(cx + 3, SKY_FLOOR + 2, z, DreamBlocks.RAILING);
            }
            // the lamp arches, repeating
            if (z >= 0 && Math.floorMod(z, 24) == 0 && z < len) {
                for (int y = SKY_FLOOR + 1; y <= SKY_FLOOR + 7; y++) {
                    c.put(cx - 3, y, z, DreamBlocks.RAILING);
                    c.put(cx + 3, y, z, DreamBlocks.RAILING);
                }
                for (int x = cx - 3; x <= cx + 3; x++) c.put(x, SKY_FLOOR + 8, z, DreamBlocks.PLASTER_GRAY);
                for (int y = SKY_FLOOR + 5; y <= SKY_FLOOR + 7; y++) c.put(cx, y, z, Blocks.IRON_CHAIN);
                c.put(cx, SKY_FLOOR + 4, z, DreamBlocks.HANGING_LAMP);
                c.put(cx - 2, SKY_FLOOR + 7, z, Blocks.IRON_CHAIN);
                c.put(cx + 2, SKY_FLOOR + 7, z, Blocks.IRON_CHAIN);
                c.put(cx - 2, SKY_FLOOR + 6, z, DreamBlocks.HANGING_LAMP);
                c.put(cx + 2, SKY_FLOOR + 6, z, DreamBlocks.HANGING_LAMP);
            }
        }
        // the end: a wall with a slit in it
        Slit s = slitOf(SKY);
        c.slit(s.x(), s.y(), s.z(), 3, 6, DreamBlocks.PLASTER, true);
    }

    // ------------------------------------------------------------------ 3. Cornflower Corridor (and the stub beyond the Wooden Room)

    /** A long, dim, white hallway: grass and cornflowers underfoot, iron doors on the west, tall windows with curtains on the east. */
    private void corridor(int cx, int z0, int z1) {
        if (!c.touches(cx - 4, z0 - 1, cx + 4, z1 + 4)) return;
        int top = GROUND + 7;
        for (int z = Math.max(z0, c.minZ); z <= Math.min(z1, c.maxZ); z++)
            for (int x = cx - 3; x <= cx + 3; x++) {
                if (!c.in(x, z)) continue;
                boolean wall = x == cx - 3 || x == cx + 3;
                for (int y = GROUND; y <= top; y++) {
                    if (wall) c.put(x, y, z, DreamBlocks.PLASTER);
                    else if (y == GROUND) c.put(x, y, z, DreamBlocks.GRASS);
                    else if (y == top) c.put(x, y, z, DreamBlocks.PLASTER);
                    else c.air(x, y, z);
                }
                if (wall) continue;
                double h = hash(x, z, 41);
                if (h < 0.22) c.put(x, GROUND + 1, z, DreamBlocks.CORNFLOWER);
                else if (h < 0.34) c.put(x, GROUND + 1, z, DreamBlocks.SHORT_GRASS);
                else if (h > 0.985) c.tallPlant(x, GROUND + 1, z, DreamBlocks.TALL_GRASS);
            }
        for (int z = Math.max(z0 + 1, c.minZ); z <= Math.min(z1 - 1, c.maxZ); z++) {
            int m = Math.floorMod(z, 16);
            // west: an iron door in an alcove every sixteen
            if (m == 8 && c.in(cx - 3, z)) {
                c.door(cx - 3, GROUND + 1, z, Blocks.IRON_DOOR, Direction.EAST);
                c.put(cx - 3, GROUND + 3, z, DreamBlocks.PLASTER);
            }
            // east: tall windows, two panes wide, with curtains either side
            int w = Math.floorMod(z, 8);
            if (w >= 2 && w <= 5) for (int y = GROUND + 2; y <= GROUND + 6; y++) c.putU(cx + 3, y, z, Blocks.GLASS_PANE);
            if (w == 1 || w == 6) for (int y = GROUND + 2; y <= GROUND + 6; y++) c.put(cx + 2, y, z, DreamBlocks.CURTAIN);
        }
        // the closed start; the other end is the slit's wall
        if (z0 <= c.maxZ && z0 >= c.minZ - 0) c.box(cx - 3, GROUND, z0, cx + 3, top, z0, DreamBlocks.PLASTER);
    }

    // ------------------------------------------------------------------ 4. Wooden Room

    private void room() {
        int cx = cx(ROOM);
        if (c.touches(cx - 6, -1, cx + 6, 13)) {
            // the room: 11 x 9 inside, oak walls, spruce floor, blue-framed windows, a lamp
            c.box(cx - 6, GROUND, -1, cx + 6, GROUND, 13, DreamBlocks.OAK_FLOOR);
            c.box(cx - 6, GROUND + 1, -1, cx + 6, GROUND + 6, 13, DreamBlocks.OAK_PANEL.defaultBlockState(), true);
            c.box(cx - 5, GROUND + 1, 0, cx + 5, GROUND + 5, 12, Blocks.AIR);
            c.box(cx - 6, GROUND + 6, -1, cx + 6, GROUND + 6, 13, DreamBlocks.OAK_PANEL);
            for (int z : new int[]{3, 9})
                for (int x : new int[]{cx - 6, cx + 6}) {
                    for (int y = GROUND + 2; y <= GROUND + 4; y++) c.putU(x, y, z, Blocks.GLASS_PANE);
                    for (int y = GROUND + 1; y <= GROUND + 5; y++) {
                        c.put(x, y, z - 1, DreamBlocks.TRIM_BLUE);
                        c.put(x, y, z + 1, DreamBlocks.TRIM_BLUE);
                    }
                    c.put(x, GROUND + 1, z, DreamBlocks.TRIM_BLUE);
                    c.put(x, GROUND + 5, z, DreamBlocks.TRIM_BLUE);
                }
            c.put(cx, GROUND + 5, 6, DreamBlocks.HANGING_LAMP);
            c.put(cx - 4, GROUND + 1, 11, DreamBlocks.WOOD_FENCE);
            c.put(cx - 4, GROUND + 2, 11, Blocks.OAK_PRESSURE_PLATE);
            // the slit: a one-block gap through the thick north wall (z 12 .. 14) into the corridor beyond
            c.box(cx - 6, GROUND + 1, 12, cx + 6, GROUND + 6, 14, DreamBlocks.OAK_PANEL);
            for (int z = 12; z <= 14; z++) for (int y = GROUND + 1; y <= GROUND + 3; y++) c.air(cx, y, z);
        }
        corridor(cx, 15, ROOM_STUB_END);
        Slit s = slitOf(ROOM);
        c.slit(s.x(), s.y(), s.z(), 2, 6, DreamBlocks.PLASTER, true);
    }

    // ------------------------------------------------------------------ 5. Lonely Houses

    private void lonely() {
        int cx = cx(LONELY);
        int x0 = cx - 80, x1 = cx + 120, z0 = -80, z1 = 1100;
        // the plateau, its edges sheer, flat-faced (stone shows)
        for (int x = Math.max(x0, c.minX); x <= Math.min(x1, c.maxX); x++)
            for (int z = Math.max(z0, c.minZ); z <= Math.min(z1, c.maxZ); z++) {
                c.put(x, GROUND, z, stripeBlock(x, z, cx));
                for (int y = GROUND - 1; y >= 20; y--) c.put(x, y, z, y >= GROUND - 3 ? DreamBlocks.DIRT : DreamBlocks.CLIFF);
                if (hash(x, z, 51) < 0.03 && z < 200) c.put(x, GROUND + 1, z, DreamBlocks.SHORT_GRASS);
            }
        // (a) the blue house with a white roof, in a fenced yard at the cliff's edge, a lantern post at the fence gap
        c.house(cx - 60, -4, GROUND, DreamBlocks.PLASTER_BLUE, DreamBlocks.ROOF_STAIRS_WHITE, DreamBlocks.BEAM, DreamBlocks.WINDOW_BLACK);
        for (int x = cx - 72; x <= cx - 44; x++) for (int z : new int[]{-14, 12}) fence(x, z);
        for (int z = -14; z <= 12; z++) {
            fence(cx - 44, z);
            if (z < -1 || z > 1) fence(cx - 72, z); // the gap faces the cliff
        }
        for (int y = GROUND + 1; y <= GROUND + 3; y++) c.put(cx - 72, y, -2, DreamBlocks.WOOD_FENCE);
        c.put(cx - 72, GROUND + 4, -2, DreamBlocks.POST_LAMP);
        // (b) the pink house with a black roof, down a path between two deep square pits, beside a road with a yellow edge line
        for (int z = 60; z <= 150; z++) {
            for (int x = cx + 12; x <= cx + 16; x++) c.put(x, GROUND, z, DreamBlocks.PATH_DIRT);
        }
        carvePit(cx + 4, 80, 6);
        carvePit(cx + 20, 80, 6);
        carvePit(cx + 4, 112, 6);
        carvePit(cx + 20, 112, 6);
        c.house(cx + 10, 150, GROUND, DreamBlocks.PLASTER_PINK, DreamBlocks.ROOF_STAIRS_BLACK, DreamBlocks.ROOF_BLACK, DreamBlocks.WINDOW_BLACK);
        for (int z = -40; z <= 1000; z++) {
            for (int x = cx + 36; x <= cx + 42; x++) c.put(x, GROUND, z, DreamBlocks.ASPHALT);
            c.put(cx + 36, GROUND, z, DreamBlocks.STRIPE);
        }
        // (c) the distant white house at the end of the striped field, the way on beside it
        c.house(cx + 4, LONELY_HOUSE_Z - 8, GROUND, DreamBlocks.PLASTER, DreamBlocks.ROOF_STAIRS_GRAY, DreamBlocks.CLIFF, DreamBlocks.WINDOW_BLACK);
        int lcx = cx;
        trees(0, 0, 60, 0.25, 2000, (x, z) -> z > 200 && z < 1000 && ((x > lcx - 74 && x < lcx - 36) || (x > lcx + 50 && x < lcx + 112)), false);
        Slit s = slitOf(LONELY);
        c.slit(s.x(), s.y(), s.z(), 2, 6, DreamBlocks.PLASTER, true);
    }

    private Block stripeBlock(int x, int z, int cx) {
        if (z > 300 && z < 1060 && x > cx - 30 && x < cx + 34) return Math.floorMod(z / 8, 2) == 0 ? DreamBlocks.GRASS : DreamBlocks.SOFA;
        return DreamBlocks.GRASS;
    }

    private void fence(int x, int z) {
        c.putU(x, GROUND + 1, z, DreamBlocks.WOOD_FENCE);
    }

    /** A deep square pit (side 2 * r + 1) with a ladder down one side and water at the bottom. */
    private void carvePit(int px, int pz, int r) {
        for (int x = Math.max(px - r, c.minX); x <= Math.min(px + r, c.maxX); x++)
            for (int z = Math.max(pz - r, c.minZ); z <= Math.min(pz + r, c.maxZ); z++) {
                for (int y = 41; y <= GROUND; y++) c.air(x, y, z);
                c.put(x, 40, z, DreamBlocks.CLIFF);
                for (int y = 41; y <= 43; y++) c.put(x, y, z, Blocks.WATER);
            }
        for (int y = 41; y <= GROUND; y++)
            c.put(px, y, pz - r, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.SOUTH));
    }

    // ------------------------------------------------------------------ 6. Poppy Line

    private void poppy() {
        DreamConfig k = DreamConfig.get();
        int cx = cx(POPPY), end = k.carriages * 16;
        int x0 = cx - 200, x1 = cx + 200, z0 = -200, z1 = end + 300;
        plain(x0, z0, x1, z1, 8);
        flora(x0, z0, x1, z1, 0.44, 0.14, 0.02, DreamBlocks.WILDFLOWER);
        if (!c.touches(cx + 3, -1, cx + 16, end + 4)) return;
        int wx0 = cx + 5, wx1 = cx + 13, mid = cx + 9;
        for (int z = Math.max(0, c.minZ); z <= Math.min(end, c.maxZ); z++) {
            for (int x = wx0; x <= wx1; x++) {
                if (!c.in(x, z)) continue;
                c.put(x, GROUND, z, DreamBlocks.PLASTER_GRAY);
                for (int y = GROUND + 1; y <= GROUND + 5; y++) c.air(x, y, z);
                c.put(x, GROUND + 6, z, DreamBlocks.PLASTER);
            }
            int m = Math.floorMod(z, 16);
            boolean door = m >= 7 && m <= 8;
            for (int x : new int[]{wx0, wx1}) {
                c.put(x, GROUND + 1, z, DreamBlocks.PLASTER);
                c.put(x, GROUND + 5, z, DreamBlocks.PLASTER);
                for (int y = GROUND + 2; y <= GROUND + 4; y++) {
                    if (door) c.air(x, y, z);
                    else c.putU(x, y, z, Blocks.GLASS_PANE);
                }
                if (door) c.air(x, GROUND + 1, z);
                // ivy on the outside, here and there
                if (!door && hash(x, z, 61) < 0.18) {
                    int vx = x == wx0 ? x - 1 : x + 1;
                    BlockState v = Blocks.VINE.defaultBlockState().setValue(x == wx0 ? VineBlock.EAST : VineBlock.WEST, true);
                    for (int y = GROUND + 1; y <= GROUND + 3 + (int) (hash(x, z, 62) * 3); y++) c.put(vx, y, z, v);
                }
            }
            if (m == 2 || m == 10) c.put(mid, GROUND + 5, z, DreamBlocks.STRIP_LIGHT);
            // the lit strip down the ceiling
            c.put(mid, GROUND + 6, z, DreamBlocks.LAMP);
            // seats along both walls, in bays of four; hanging chains
            if (m >= 1 && m <= 2 || m >= 11 && m <= 12) {
                c.put(wx0 + 1, GROUND + 1, z, DreamCanvas.stairs(DreamBlocks.SEAT_STAIRS, Direction.EAST, false));
                c.put(wx1 - 1, GROUND + 1, z, DreamCanvas.stairs(DreamBlocks.SEAT_STAIRS, Direction.WEST, false));
            }
            if (m == 4 || m == 12) {
                c.put(mid - 2, GROUND + 5, z, Blocks.IRON_CHAIN);
                c.put(mid + 2, GROUND + 5, z, Blocks.IRON_CHAIN);
                c.put(mid - 2, GROUND + 4, z, Blocks.IRON_CHAIN);
                c.put(mid + 2, GROUND + 4, z, Blocks.IRON_CHAIN);
            }
        }
        Slit s = slitOf(POPPY);
        c.slit(s.x(), s.y(), s.z(), 4, 6, DreamBlocks.PLASTER, true);
    }

    // ------------------------------------------------------------------ 7. Overgrown Halls

    private void halls() {
        int cx = cx(HALLS), H = HALLS_HALF;
        int x0 = cx - H, x1 = cx + H, z0 = -H, z1 = H - 1;
        if (!c.touches(x0, z0, x1 + 2, z1 + 2)) return;
        int top = GROUND + 16;
        for (int x = Math.max(x0, c.minX); x <= Math.min(x1, c.maxX); x++)
            for (int z = Math.max(z0, c.minZ); z <= Math.min(z1, c.maxZ); z++) {
                int lx = x - cx, lz = z;
                c.put(x, GROUND, z, DreamBlocks.GRASS);
                for (int y = GROUND - 1; y > GROUND - 5; y--) c.put(x, y, z, y >= GROUND - 2 ? DreamBlocks.DIRT : DreamBlocks.STONE);
                boolean edge = x <= x0 + 2 || x >= x1 - 2 || z <= z0 + 2 || z >= z1 - 2;
                if (edge) {
                    for (int y = GROUND + 1; y <= top + 1; y++) c.put(x, y, z, DreamBlocks.PLASTER);
                    continue;
                }
                double h = hash(x, z, 71);
                if (h < 0.35) c.put(x, GROUND + 1, z, DreamBlocks.SHORT_GRASS);
                else if (h < 0.5) c.tallPlant(x, GROUND + 1, z, DreamBlocks.TALL_GRASS);
                boolean pillar = Math.floorMod(lx, 12) >= 8 && Math.floorMod(lx, 12) <= 10 && Math.floorMod(lz, 12) >= 8 && Math.floorMod(lz, 12) <= 10;
                if (pillar) for (int y = GROUND; y <= top; y++) c.put(x, y, z, DreamBlocks.PLASTER);
                // the grid ceiling: beams one block thick, gaps of sunlight between them
                if (Math.floorMod(lx, 12) == 0 || Math.floorMod(lz, 12) == 0) c.put(x, top, z, DreamBlocks.BEAM);
                // interior walls every 48, a wide doorway through each (it keeps lx = 6 and lz = 4..8 open, where the slits are)
                if (Math.floorMod(lx, 48) == 24 && !(Math.floorMod(lz, 48) >= 4 && Math.floorMod(lz, 48) <= 8))
                    for (int y = GROUND; y <= GROUND + 10; y++) c.put(x, y, z, DreamBlocks.PLASTER);
                if (Math.floorMod(lz, 48) == 24 && !(Math.floorMod(lx, 48) >= 4 && Math.floorMod(lx, 48) <= 8))
                    for (int y = GROUND; y <= GROUND + 10; y++) c.put(x, y, z, DreamBlocks.PLASTER);
            }
        for (Slit s : slits()) if (s.area() == HALLS) c.slit(s.x(), s.y(), s.z(), 2, 6, DreamBlocks.PLASTER, true);
    }

    // ------------------------------------------------------------------ 8. Wind Farm City

    private void wind() {
        DreamConfig k = DreamConfig.get();
        int cx = cx(WIND);
        plain(c.minX, c.minZ, c.maxX, c.maxZ, 8);
        flora(c.minX, c.minZ, c.maxX, c.maxZ, 0.0, 0.08, 0.01, DreamBlocks.DREAMBLOOM);
        // the road to the skyline, gray concrete with a dashed yellow line
        for (int x = Math.max(cx + 30, c.minX); x <= Math.min(cx + 1250, c.maxX); x++)
            for (int z = Math.max(-3, c.minZ); z <= Math.min(3, c.maxZ); z++) {
                c.put(x, GROUND, z, DreamBlocks.ASPHALT);
                for (int y = GROUND + 1; y <= GROUND + 2; y++) c.air(x, y, z);
                if (z == 0 && Math.floorMod(x, 8) < 4) c.put(x, GROUND, z, DreamBlocks.STRIPE);
            }
        villa(cx);
        trees(cx, 0, 140, 0.3, 3000, (x, z) -> Math.hypot(x - cx, z) > 62 && Math.abs(z) > 10 && x - cx < 900, false);
        turbines(cx, k);
        skyline(cx);
        spheres(cx, k);
        Slit s = slitOf(WIND);
        c.slit(s.x(), s.y(), s.z(), 2, 6, DreamBlocks.PLASTER, true);
    }

    /** The curved villa: a crescent round (cx, 0) open to the south, a pool and patio in its crook, hedges and planters outside. */
    private void villa(int cx) {
        int R = 30;
        if (!c.touches(cx - R - 3, -R - 3, cx + R + 3, R + 3)) return;
        for (int x = Math.max(cx - R - 2, c.minX); x <= Math.min(cx + R + 2, c.maxX); x++)
            for (int z = Math.max(-R - 2, c.minZ); z <= Math.min(R + 2, c.maxZ); z++) {
                double dx = x - cx, dz = z, r = Math.hypot(dx, dz);
                boolean crescent = dz <= 6 && r >= 18 && r <= 28;
                if (crescent) {
                    c.put(x, GROUND, z, DreamBlocks.PLASTER);
                    boolean outer = r > 27, inner = r < 19 || (dz > 4);
                    for (int y = GROUND + 1; y <= GROUND + 7; y++) {
                        if (outer) c.put(x, y, z, y >= GROUND + 2 && y <= GROUND + 5 ? Blocks.GLASS : DreamBlocks.PLASTER);
                        else if (r < 19) c.put(x, y, z, y >= GROUND + 2 && y <= GROUND + 6 ? Blocks.STAINED_GLASS.lightBlue() : DreamBlocks.PLASTER);
                        else c.air(x, y, z);
                    }
                    if (dz > 4) for (int y = GROUND + 1; y <= GROUND + 7; y++) c.put(x, y, z, DreamBlocks.PLASTER); // the horns' ends
                    c.put(x, GROUND + 8, z, DreamBlocks.PLASTER);
                    interior(x, z, r, dx, dz);
                } else if (r < 18) {
                    // the patio and pool
                    boolean pool = Math.abs(dx) <= 6 && dz >= -4 && dz <= 3;
                    if (pool) {
                        c.put(x, GROUND, z, DreamBlocks.BEAM);
                        c.put(x, GROUND - 1, z, DreamBlocks.PATH_BLUE);
                        c.put(x, GROUND, z, Blocks.WATER);
                        c.put(x, GROUND - 2, z, DreamBlocks.PATH_BLUE);
                    } else c.put(x, GROUND, z, DreamBlocks.PLASTER_GRAY);
                    // planters round the patio's rim
                    if (r > 16.5 && Math.floorMod((int) Math.round(Math.atan2(dz, dx) * 20), 5) == 0)
                        c.put(x, GROUND + 1, z, hash(x, z, 81) < 0.5 ? Blocks.POTTED_RED_TULIP : Blocks.POTTED_AZURE_BLUET);
                } else if (r >= 30 && r <= 31.4 && dz <= 14 && Math.floorMod((int) Math.round(Math.atan2(dz, dx) * 30), 9) < 7) {
                    // the hedge
                    c.put(x, GROUND + 1, z, DreamBlocks.LEAVES);
                    c.put(x, GROUND + 2, z, DreamBlocks.LEAVES);
                }
            }
        // the way in: an iron door in the inner wall at the crescent's middle
        c.air(cx, GROUND + 2, -18);
        c.door(cx, GROUND + 1, -18, Blocks.IRON_DOOR, Direction.SOUTH);
        c.put(cx, GROUND + 3, -18, DreamBlocks.PLASTER);
        c.air(cx, GROUND + 4, -18);
    }

    /** Inside the villa: hanging roots, moss sofas, a winding blue path, potted flowers on shelves, green light, a few side walls. */
    private void interior(int x, int z, double r, double dx, double dz) {
        if (r < 19.5 || r > 26.5) return;
        double ang = Math.atan2(dz, dx);
        // the winding blue floor path, a stream
        double mid = 22.5 + 1.6 * Math.sin(ang * 9);
        if (Math.abs(r - mid) < 1.2) c.put(x, GROUND, z, DreamBlocks.PATH_BLUE);
        // side rooms: radial walls with doorways
        int seg = (int) Math.floor((ang + Math.PI) / (Math.PI / 9));
        double within = (ang + Math.PI) / (Math.PI / 9) - seg;
        if (within < 0.045 && seg % 2 == 0 && Math.abs(r - mid) > 1.6)
            for (int y = GROUND + 1; y <= GROUND + 6; y++) c.put(x, y, z, DreamBlocks.PLASTER);
        else {
            double h = hash(x, z, 91);
            if (h < 0.05) for (int y = GROUND + 7; y >= GROUND + 6; y--) c.put(x, y, z, Blocks.HANGING_ROOTS);
            else if (h < 0.075 && Math.abs(r - mid) > 1.6) c.put(x, GROUND + 1, z, DreamBlocks.SOFA); // the sofas
            else if (h < 0.09 && r > 25) c.put(x, GROUND + 1, z, Blocks.POTTED_FERN);
            else if (h < 0.10 && Math.abs(r - mid) > 1.6) c.put(x, GROUND + 1, z, Blocks.OAK_SLAB);
        }
        if (hash(x, z, 92) < 0.02) c.put(x, GROUND + 6, z, DreamBlocks.GLOW_GREEN);
    }

    private void turbines(int cx, DreamConfig k) {
        int sp = k.turbineSpacing;
        for (int gi = Math.floorDiv(c.minX - 40 - cx, sp); gi <= Math.floorDiv(c.maxX + 40 - cx, sp); gi++)
            for (int gj = Math.floorDiv(c.minZ - 40, sp); gj <= Math.floorDiv(c.maxZ + 40, sp); gj++) {
                int tx = cx + gi * sp + 20 + (int) (hash(gi, gj, 101) * (sp - 40)), tz = gj * sp + 20 + (int) (hash(gi, gj, 102) * (sp - 40));
                if (Math.hypot(tx - cx, tz) < 50 || Math.abs(tz) < 10 && tx > cx) continue;
                if (hash(gi, gj, 103) > 0.8) continue;
                if (!c.touches(tx - 30, tz - 2, tx + 30, tz + 2)) continue;
                int h = 75 + (int) (hash(gi, gj, 104) * 30);
                for (int y = GROUND + 1; y <= GROUND + h; y++)
                    for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                        if (y > GROUND + h * 2 / 3 && (dx != 0 && dz != 0)) continue;
                        c.put(tx + dx, y, tz + dz, DreamBlocks.PLASTER);
                    }
                int hubY = GROUND + h + 1;
                for (int dx = -1; dx <= 1; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = -1; dy <= 1; dy++) c.put(tx + dx, hubY + dy, tz + dz, DreamBlocks.PLASTER);
                double base = hash(gi, gj, 105) * Math.PI * 2;
                for (int b = 0; b < 3; b++) {
                    double a = base + b * Math.PI * 2 / 3;
                    for (int i = 2; i <= 26; i++) {
                        int bx = tx + (int) Math.round(Math.cos(a) * i), by = hubY + (int) Math.round(Math.sin(a) * i);
                        c.put(bx, by, tz - 3, DreamBlocks.PLASTER);
                        if (i < 20) c.put(bx, by, tz - 3 + 1, DreamBlocks.PLASTER);
                        if (i < 10) c.put(bx, by, tz - 3 + 2, DreamBlocks.PLASTER);
                    }
                }
            }
    }

    private void skyline(int cx) {
        if (c.maxX < cx + 950) return;
        for (int gi = Math.floorDiv(c.minX - cx - 950, 36); gi <= Math.floorDiv(c.maxX - cx - 950, 36); gi++)
            for (int gj = Math.floorDiv(c.minZ + 200, 36); gj <= Math.floorDiv(c.maxZ + 200, 36); gj++) {
                if (gi < 0 || gi > 6 || hash(gi, gj, 111) > 0.55) continue;
                int tx = cx + 950 + gi * 36, tz = gj * 36 - 200, h = 50 + (int) (hash(gi, gj, 112) * 100);
                if (!c.touches(tx, tz, tx + 12, tz + 12)) continue;
                for (int x = tx; x <= tx + 11; x++) for (int z = tz; z <= tz + 11; z++) {
                    boolean wall = x == tx || x == tx + 11 || z == tz || z == tz + 11;
                    for (int y = GROUND + 1; y <= GROUND + h; y++) {
                        if (!wall) { if (y == GROUND + h) c.put(x, y, z, DreamBlocks.TOWER); continue; }
                        c.put(x, y, z, Math.floorMod(y, 4) == 0 ? DreamBlocks.TOWER : Blocks.STAINED_GLASS.lightBlue());
                    }
                }
            }
    }

    /** Huge pale glass spheres, floating. */
    private void spheres(int cx, DreamConfig k) {
        int sq = 160;
        for (int gi = Math.floorDiv(c.minX - 20 - cx, sq); gi <= Math.floorDiv(c.maxX + 20 - cx, sq); gi++)
            for (int gj = Math.floorDiv(c.minZ - 20, sq); gj <= Math.floorDiv(c.maxZ + 20, sq); gj++) {
                if (hash(gi, gj, 121) >= k.sphereChance) continue;
                int R = 9 + (int) (hash(gi, gj, 122) * 8);
                int sx = cx + gi * sq + 30 + (int) (hash(gi, gj, 123) * (sq - 60)), sz = gj * sq + 30 + (int) (hash(gi, gj, 124) * (sq - 60));
                int sy = 120 + (int) (hash(gi, gj, 125) * 40);
                if (!c.touches(sx - R, sz - R, sx + R, sz + R)) continue;
                for (int x = Math.max(sx - R, c.minX); x <= Math.min(sx + R, c.maxX); x++)
                    for (int z = Math.max(sz - R, c.minZ); z <= Math.min(sz + R, c.maxZ); z++)
                        for (int y = sy - R; y <= sy + R; y++) {
                            double d = Math.sqrt((x - sx) * (x - sx) + (y - sy) * (y - sy) + (z - sz) * (z - sz));
                            if (d <= R && d > R - 1.1) c.put(x, y, z, Blocks.STAINED_GLASS.white());
                        }
            }
    }
}
