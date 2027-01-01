package net.lal.backrooms.level1.halls;

import static net.lal.backrooms.level1.halls.Halls.LOW;
import static net.lal.backrooms.level1.halls.Halls.TOP;
import static net.lal.backrooms.level1.halls.Halls.floorY;

import java.util.Random;

import net.lal.backrooms.level1.Level1Blocks;
import net.lal.backrooms.level94.DecorBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The sectors that are one cell only, all its eight floors: the Ouroboros Sector, for ever being built, and the Fabled Sector, three hundred years old. */
final class Cells {
    private static final int N = Halls.CELL;
    private final Region g;
    private final Random r;
    private final int x0, z0, f, y;

    private Cells(Region g, int i, int j, int f) { this.g = g; this.f = f; x0 = g.x0 + i * N; z0 = g.z0 + j * N; y = floorY(f); r = g.dice(i, j, f, 520); }

    static void place(Region g, int i, int j, Halls.Sector s) {
        if (s != Halls.Sector.OUROBOROS && s != Halls.Sector.FABLED && s != Halls.Sector.GARDEN) return;
        for (int f = LOW; f <= TOP; f++) {
            Cells c = new Cells(g, i, j, f);
            c.bare(switch (s) { case FABLED -> HallBlocks.OLD_FLOOR; case GARDEN -> HallBlocks.GARDEN_FLOOR; default -> HallBlocks.SITE_FLOOR; });
            switch (s) { case FABLED -> c.fabled(); case GARDEN -> c.garden(); default -> c.site(); }
            g.take(c.x0 + 1, c.z0 + 1, c.x0 + N - 2, c.z0 + N - 2, f, false);
        }
        g.mark(s.name().toLowerCase(java.util.Locale.ROOT), g.x0 + i * N + N / 2, floorY(TOP), g.z0 + j * N + N / 2);
    }

    /** Whether something may go here: not the ways through the region's walls, nor where a stairwell will be. */
    private boolean mine(int x, int z) {
        if (x < x0 || z < z0 || x >= x0 + N || z >= z0 + N || g.taken(x, z, f)) return false;
        return !g.motif(f).kept(x, z);
    }

    private boolean free(int x, int z) { return mine(x, z) && g.air(x, y, z) && g.air(x, y + 1, z); }
    private void put(int x, int up, int z, BlockState s) { g.set(x, y + up, z, s); }
    private static BlockState face(Block b, Direction d) { return b.defaultBlockState().setValue(DecorBlock.FACING, d); }
    private Direction any() { return Direction.from2DDataValue(r.nextInt(4)); }

    /** Empties it, but for the region's own walls. */
    private void bare(Block floor) {
        for (int x = x0; x < x0 + N; x++) for (int z = z0; z < z0 + N; z++) {
            put(x, -1, z, Halls.flat(floor, x, z, r.nextInt(4)));
            if (f == TOP) put(x, 5, z, Halls.flat(floor, x, z, 0));
            if (x == g.x0 || z == g.z0) continue;
            g.clear(x, y, z, x, y + 4, z);
        }
    }

    // ------------------------------------------------------------------ the Ouroboros Sector

    private void site() {
        BlockState pad = Level1Blocks.INSULATION.defaultBlockState();
        for (int x = x0; x < x0 + N; x++) for (int z = z0; z < z0 + N; z++) {
            int a = Math.floorMod(x, 8), b = Math.floorMod(z, 8);
            if (a == 0 && b == 0 && mine(x, z)) {
                boolean wrapped = r.nextInt(3) == 0;
                int v = r.nextInt(2);
                for (int up = 0; up < 5; up++) put(x, up, z, wrapped ? pad : Halls.wall(HallBlocks.SITE_WALL, x + 2 * (x / 8 & 1), z, Math.min(up, 3), true, v));
                continue;
            }
            if (!g.air(x, y + 4, z)) continue;
            if (b == 0 && Math.floorMod(z, 16) == 0) put(x, 4, z, Level1Blocks.INSULATED_DUCT.defaultBlockState().setValue(Level1Blocks.Overhead.AXIS, Direction.Axis.X));
            else if (b == 4) put(x, 4, z, Level1Blocks.STRING_LIGHT.defaultBlockState().setValue(Level1Blocks.Tube.AXIS, Direction.Axis.X).setValue(Level1Blocks.Tube.LIT, r.nextInt(8) > 0));
            else if (a == 6) put(x, 4, z, Halls.over(HallBlocks.RED_PIPE, false, b == 2));
        }
        for (int t = 0, n = 5 + r.nextInt(3); t < 60 && n > 0; t++) {                                          // walls that never get finished: whole courses, stepping down in twos to the open end, a tower beside each
            boolean alongX = r.nextBoolean(), plaster = r.nextInt(3) == 0;
            int len = 8 + r.nextInt(7), sx = x0 + 3 + r.nextInt(N - 8 - (alongX ? len : 0)), sz = z0 + 3 + r.nextInt(N - 8 - (alongX ? 0 : len));
            boolean ok = true;
            for (int k = -1; k <= len && ok; k++) for (int w = -2; w <= 3 && ok; w++) ok = free(alongX ? sx + k : sx + w, alongX ? sz + w : sz + k);
            if (!ok) continue;
            for (int k = 0; k < len; k++) {
                int x = alongX ? sx + k : sx, z = alongX ? sz : sz + k, high = plaster ? 5 : Math.max(1, Math.min(4, (len - k + 1) / 2));
                for (int up = 0; up < high; up++) if (g.air(x, y + up, z) || up == 4) put(x, up, z, plaster ? Halls.wall(HallBlocks.SITE_WALL, x, z, up, alongX, 2 + (sx + sz & 1)) : Level1Blocks.CINDER_BLOCK.defaultBlockState());
            }
            Direction out = alongX ? Direction.SOUTH : Direction.EAST;
            if (plaster) { int k = len / 2; put(alongX ? sx + k : sx + 1, 0, alongX ? sz + 1 : sz + k, face(Level1Blocks.DOOR, out)); }
            else {
                for (int k = 0; k < 3; k++) for (int up = 0; up < 3; up++) put(alongX ? sx + k + 2 : sx + 1, up, alongX ? sz + 1 : sz + k + 2, Level1Blocks.SCAFFOLD.defaultBlockState());
                g.mark("scaffold", alongX ? sx + 2 : sx + 1, y + 3, alongX ? sz + 1 : sz + 2);
            }
            n--;
        }
        for (Block m : new Block[]{Level1Blocks.CUTTER, Level1Blocks.WELDER}) for (int t = 0; t < 60; t++) {
            int x = x0 + 3 + r.nextInt(N - 6), z = z0 + 3 + r.nextInt(N - 6);
            if (!free(x, z) || !free(x + 1, z) || !free(x - 1, z) || !free(x, z + 1) || !free(x, z - 1)) continue;
            put(x, 0, z, face(m, any()));
            g.mark("machine", x, y, z);
            break;
        }
        for (int x = Math.ceilDiv(x0, 8) * 8; x < x0 + N; x += 8) for (int z = Math.ceilDiv(z0, 8) * 8; z < z0 + N; z += 8) {
            int u = r.nextInt(100);
            if (g.air(x, y, z)) continue;
            if (u < 20 && free(x - 1, z)) put(x - 1, 0, z, face(Level1Blocks.GRILLE, Direction.WEST));
            else if (u < 32 && free(x + 3, z + 3)) put(x + 3, 0, z + 3, face(Level1Blocks.WORK_LIGHT, any()));
        }
        for (int t = 0; t < 150; t++) {
            int x = x0 + 1 + r.nextInt(N - 2), z = z0 + 1 + r.nextInt(N - 2);
            if (free(x, z)) put(x, 0, z, t % 9 == 0 ? Halls.facing(HallBlocks.SACK, any()) : t % 9 == 1 ? Halls.facing(HallBlocks.RUBBLE, any()) : Level1Blocks.DEBRIS.defaultBlockState());
        }
    }

    // ------------------------------------------------------------------ the Garden

    private static BlockState look(Block b, int v) { return b.defaultBlockState().setValue(HallBlocks.LOOK, v); }

    /** Something hanging from the ceiling, so many blocks long. */
    private void strand(int x, int z, int len) {
        int v = r.nextInt(2);
        for (int k = 0; k < len && g.air(x, y + 4 - k, z); k++)
            put(x, 4 - k, z, HallBlocks.STRAND_IVY.defaultBlockState().setValue(HallBlocks.STRAND, v).setValue(HallBlocks.TIP, k == len - 1 || !g.air(x, y + 3 - k, z)));
    }

    /** The same concrete, overgrown: great pillars on plinths, ivy down all of them and hanging free, leaves over the floor, and here and there the sun, coming in slantwise from nowhere. */
    private void garden() {
        for (int x = x0; x < x0 + N; x++) for (int z = z0; z < z0 + N; z++) {
            put(x, 5, z, Halls.flat(HallBlocks.MOSS, x, z, r.nextInt(4)));
            boolean we = x == x0 || x == x0 + N - 1, ns = z == z0 || z == z0 + N - 1;
            if (!we && !ns) continue;                                                                         // walls round it, with three wide ways through each, and a curtain in every one
            int q = we ? z - z0 : x - x0;
            boolean way = Math.floorMod(q, 15) >= 6 && Math.floorMod(q, 15) <= 9 && q < 45 && !(we && ns);
            if (!g.taken(x, z, f)) for (int up = way ? 4 : 0; up < 5; up++) put(x, up, z, Halls.wall(HallBlocks.SUN_WALL, x, z, up, ns, Math.floorMod(q / 4, 2)));
            if (way) { for (int up = 0; up < 4; up++) g.clear(x, y + up, z); if (r.nextInt(3) > 0 && !g.taken(x, z, f)) put(x, 3, z, HallBlocks.STRAND_IVY.defaultBlockState().setValue(HallBlocks.STRAND, r.nextInt(2)).setValue(HallBlocks.TIP, true)); }
        }
        BlockState plinth = HallBlocks.SLAB.defaultBlockState();
        for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) {                                              // three wide, on feet five wide
            int px = x0 + 5 + i * 12, pz = z0 + 5 + j * 12;
            boolean ok = true;
            for (int x = px - 2; x <= px + 2 && ok; x++) for (int z = pz - 2; z <= pz + 2 && ok; z++) ok = free(x, z);
            if (!ok) continue;
            for (int x = px - 2; x <= px + 2; x++) for (int z = pz - 2; z <= pz + 2; z++) {
                if (Math.abs(x - px) < 2 && Math.abs(z - pz) < 2) for (int up = 0; up < 5; up++) put(x, up, z, Halls.wall(HallBlocks.MOSS, x, z, up, Math.abs(z - pz) == 1, i + j & 1));
                else put(x, 0, z, plinth);
            }
            g.mark("great pillar", px, y, pz);
        }
        // the sun: a slit or two across the roof, and a band of it on the floor, where the light, falling slantwise, comes down
        for (int t = 0, n = 3 + r.nextInt(2); t < 80 && n > 0; t++) {
            boolean alongX = r.nextBoolean();
            int len = 12 + r.nextInt(16), a = 3 + r.nextInt(N - len - 6), b = 5 + r.nextInt(N - 10);
            int clear = 0;
            for (int k = 0; k < len; k++) if (free(alongX ? x0 + a + k : x0 + b, alongX ? z0 + b : z0 + a + k)) clear++;
            if (clear < len * 2 / 3) continue;
            for (int k = 0; k < len; k++) {
                int x = alongX ? x0 + a + k : x0 + b, z = alongX ? z0 + b : z0 + a + k;
                if (!free(x, z)) continue;
                put(x, 5, z, HallBlocks.SKYGAP.defaultBlockState());
                for (int up = 0; up < 5; up++) if (g.air(x, y + up, z)) put(x, up, z, HallBlocks.SUNBEAM.defaultBlockState().setValue(HallBlocks.AXIS, alongX ? Direction.Axis.Z : Direction.Axis.X).setValue(HallBlocks.ROW, up));
                for (int w = -1; w <= 1; w++) { int sx = alongX ? x : x - w, sz = alongX ? z + w : z; if (mine(sx, sz) && (w == 0 || k > 0 && k < len - 1 && w == (len & 1) * 2 - 1) && g.get(sx, y - 1, sz).is(HallBlocks.GARDEN_FLOOR)) put(sx, -1, sz, Halls.flat(HallBlocks.SUNLIT_FLOOR, sx, sz, r.nextInt(2))); }
            }
            g.mark("sun", alongX ? x0 + a + len / 2 : x0 + b, y, alongX ? z0 + b : z0 + a + len / 2);
            n--;
        }
        // a bank of ivy, down from the roof to the floor; young trees that have come up through the slab
        for (int t = 0, n = 2 + r.nextInt(2); t < 40 && n > 0; t++) {
            int bx = x0 + 6 + r.nextInt(N - 12), bz = z0 + 6 + r.nextInt(N - 12);
            Direction d = any();
            boolean ok = true;
            for (int k = -1; k <= 5 && ok; k++) for (int w = -2; w <= 2 && ok; w++) ok = free(bx + k * d.getStepX() + w * d.getStepZ(), bz + k * d.getStepZ() + w * d.getStepX());
            if (!ok) continue;
            for (int k = 0; k < 5; k++) for (int w = -1; w <= 1; w++) for (int up = 0; up < 5 - k; up++) if (up >= 4 - k - r.nextInt(2) - (w == 0 ? 1 : 0) || k == 0)
                put(bx + k * d.getStepX() + w * d.getStepZ(), up, bz + k * d.getStepZ() + w * d.getStepX(), (r.nextInt(9) == 0 ? HallBlocks.SUNLIT_LEAVES : HallBlocks.LEAVES).defaultBlockState());
            n--;
        }
        for (int t = 0, n = 3 + r.nextInt(3); t < 60 && n > 0; t++) {
            int x = x0 + 4 + r.nextInt(N - 8), z = z0 + 4 + r.nextInt(N - 8);
            boolean ok = true;
            for (int a = -1; a <= 1 && ok; a++) for (int b = -1; b <= 1 && ok; b++) for (int up = 0; up < 5 && ok; up++) ok = mine(x + a, z + b) && g.air(x + a, y + up, z + b);
            if (!ok) continue;
            for (int up = 0; up < 4; up++) put(x, up, z, HallBlocks.TRUNK.defaultBlockState());
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) { put(x + a, 4, z + b, HallBlocks.LEAVES.defaultBlockState()); if ((a == 0) != (b == 0) && r.nextInt(3) > 0) put(x + a, 3, z + b, HallBlocks.LEAVES.defaultBlockState()); }
            n--;
        }
        // ivy, thickest by the pillars; drifts of leaves, that wind about; tufts
        double ox = r.nextInt(100), oz = r.nextInt(100);
        for (int x = x0 + 1; x < x0 + N - 1; x++) for (int z = z0 + 1; z < z0 + N - 1; z++) {
            if (g.taken(x, z, f)) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                Block on = g.get(x - d.getStepX(), y + 3, z - d.getStepZ()).getBlock();
                if (on != HallBlocks.MOSS && on != HallBlocks.SUN_WALL || r.nextInt(100) >= (on == HallBlocks.MOSS ? 84 : 38)) continue;
                int down = r.nextInt(6);
                for (int up = 4; up >= down; up--) if (g.air(x, y + up, z)) put(x, up, z, look(HallBlocks.IVY, up == down ? 2 : r.nextInt(3) == 0 ? 0 : 1).setValue(HallBlocks.FACING, d));
                break;
            }
            boolean by = false;
            for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) by |= g.get(x + a, y + 2, z + b).is(HallBlocks.MOSS);
            if (r.nextInt(100) < (by ? 20 : 9)) strand(x, z, by ? 2 + r.nextInt(4) : 1 + r.nextInt(5));
            double wave = Math.sin((x + ox) * .21 + 2.2 * Math.sin((z + oz) * .13)) + Math.sin((z + oz) * .24 + 1.7 * Math.sin((x + ox) * .11));
            if (Math.abs(wave) < .16 && g.air(x, y, z)) put(x, 0, z, look(HallBlocks.DRIFT, r.nextInt(4)));
            else if (r.nextInt(100) < 5 && g.air(x, y, z)) put(x, 0, z, look(HallBlocks.TUFT, r.nextInt(4)));
        }
        shot();
    }

    /** Where the picture of it (09) is taken from: the middle, towards whichever wall there's most to see in front of. */
    private void shot() {
        Direction best = null;
        int most = -1, mx = x0 + N / 2, mz = z0 + N / 2;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int n = 0;
            for (int k = 1; k < 23; k++) for (int w = -k / 2; w <= k / 2; w++) { int x = mx + k * d.getStepX() + w * d.getStepZ(), z = mz + k * d.getStepZ() + w * d.getStepX(); if (mine(x, z) && !g.get(x, y + 1, z).is(HallBlocks.LEAVES)) n += g.get(x, y - 1, z).is(HallBlocks.SUNLIT_FLOOR) && k > 6 ? 6 : 1; else n -= 3; }
            if (n > most && g.air(mx, y + 1, mz)) { most = n; best = d; }
        }
        if (best != null) g.shots.add(new Region.Shot("09", mx + .5, y, mz + .5, best.toYRot(), 4, 65));
    }

    // ------------------------------------------------------------------ the Fabled Sector

    private void fabled() {
        BlockState post = Level1Blocks.FABLED_POST.defaultBlockState();
        for (int x = x0; x < x0 + N; x++) for (int z = z0; z < z0 + N; z++) {
            boolean we = x == x0 || x == x0 + N - 1, ns = z == z0 || z == z0 + N - 1;
            if (we || ns) {                                                                                   // walled off, but for a few doorways
                int q = we ? z - z0 : x - x0;
                boolean way = (q == 12 || q == 13 || q == 34 || q == 35) && !(we && ns);
                if (!g.taken(x, z, f)) for (int up = way ? 3 : 0; up < 5; up++) put(x, up, z, (up <= 1 ? Level1Blocks.BEADBOARD : Level1Blocks.OCHRE_WALL).defaultBlockState());
                if (way) for (int up = 0; up < 3; up++) g.clear(x, y + up, z);
                continue;
            }
            int a = Math.floorMod(x, 8), b = Math.floorMod(z, 10);
            if (a == 0 && b == 0 && mine(x, z)) { for (int up = 0; up < 5; up++) put(x, up, z, post); continue; }
            if (b == 5 && a >= 2 && a <= 6 && a != 4) put(x, 4, z, Halls.batten(true, r.nextDouble() >= Halls.dead(f)));
            else if (a == 7) put(x, 4, z, Level1Blocks.CABLES.defaultBlockState().setValue(Level1Blocks.Overhead.AXIS, Direction.Axis.Z));
            else if (b % 3 == 0) put(x, 4, z, Level1Blocks.JOIST.defaultBlockState().setValue(Level1Blocks.Overhead.AXIS, Direction.Axis.X));
        }
        for (int t = 0, n = 6 + r.nextInt(3); t < 120 && n > 0; t++) {
            int w = 8 + r.nextInt(8), d = 7 + r.nextInt(6), rx = x0 + 2 + r.nextInt(N - w - 4), rz = z0 + 2 + r.nextInt(N - d - 4);
            boolean ok = true;
            for (int x = rx - 1; x <= rx + w && ok; x++) for (int z = rz - 1; z <= rz + d && ok; z++) ok = mine(x, z) && (g.air(x, y, z) || g.get(x, y, z) == post);
            if (!ok) continue;
            room(rx, rz, w, d, r.nextInt(3) > 0, r.nextInt(4));
            n--;
        }
        for (int t = 0; t < 7; t++) {
            int x = x0 + 3 + r.nextInt(N - 6), z = z0 + 3 + r.nextInt(N - 6);
            for (int k = 0; k < 3; k++) if (free(x + k % 2, z + k / 2)) put(x + k % 2, 0, z + k / 2, face(Level1Blocks.CARDBOARD, any()));
        }
    }

    /** A room: beadboard below; above, frosted glass in dark frames, or ochre plaster. Neon has been run along one side of it. */
    private void room(int rx, int rz, int w, int d, boolean glazed, int side) {
        BlockState post = Level1Blocks.FABLED_POST.defaultBlockState();
        g.mark("room", rx, y, rz);
        Block neon = Level1Blocks.NEONS.get(r.nextInt(4));
        for (int x = rx; x < rx + w; x++) for (int z = rz; z < rz + d; z++) {
            boolean we = x == rx || x == rx + w - 1, ns = z == rz || z == rz + d - 1;
            if (!we && !ns) continue;
            int s = z == rz ? 0 : z == rz + d - 1 ? 1 : x == rx ? 2 : 3, along = s < 2 ? x - rx : z - rz, len = s < 2 ? w : d;
            Direction out = s == 0 ? Direction.NORTH : s == 1 ? Direction.SOUTH : s == 2 ? Direction.WEST : Direction.EAST;
            boolean corner = we && ns, door = s == side && !corner && along == len / 2;
            for (int up = door ? 2 : 0; up < 5; up++) put(x, up, z, up <= 1 ? Level1Blocks.BEADBOARD.defaultBlockState() : corner || up == 4 ? post : glazed ? Level1Blocks.FABLED_WINDOW.defaultBlockState() : Level1Blocks.OCHRE_WALL.defaultBlockState());
            if (door) { g.clear(x, y, z, x, y + 1, z); put(x, 0, z, face(Level1Blocks.FABLED_DOOR, out)); g.mark("fabled_door", x, y, z); }
            int nx = x + out.getStepX(), nz = z + out.getStepZ();
            if (s == (side + 1) % 4 && !corner && g.air(nx, y + 3, nz) && mine(nx, nz)) { put(nx, 3, nz, face(neon, out)); g.mark("neon", nx, y + 3, nz); }
        }
    }
}
