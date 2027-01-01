package net.lal.backrooms.level1.halls;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import net.lal.backrooms.level1.Level1Decor;
import net.lal.backrooms.level94.DecorBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A plain stretch of the Aquila Sector: 48 by 40 blocks of one floor (six pillars by two rows), which joins on to itself on every side. A region's floor is
 * one of these, over and over. Nothing in it depends on where in the world it is.
 */
final class Motif {
    static final int W = Drift.STEP_X, D = Drift.STEP_Z, H = 5;
    final Halls.Sector sector;
    /** The Gild Sector's halls are two storeys high: this is the upper one of the two. */
    final boolean upper;
    /** What's in it, from the floor up; null is air. (The row above the fifth is the next floor's slab: only the Gild Sector has anything of its own there.) */
    final BlockState[] at = new BlockState[W * D * (H + 1)];
    /** Where water stands, and which picture each 4 x 4 blocks of floor have. */
    final boolean[] wet = new boolean[W * D];
    final int[] floor = new int[(W / 4) * (D / 4)], roof = new int[floor.length];
    /** Which gap between pillars the stairwell is in (0 to 4): the same on every floor of a region. */
    final int stair, kind, f;
    final boolean lettered;
    final Block wall, second;
    final double dead;
    private final Random r;

    static int i(int x, int z) { return Math.floorMod(z, D) * W + Math.floorMod(x, W); }
    BlockState get(int x, int y, int z) { return at[y * W * D + i(x, z)]; }
    void set(int x, int y, int z, BlockState s) { at[y * W * D + i(x, z)] = s; }

    static boolean pillarAt(int x, int z) { return Math.floorMod(x, 8) < 2 && Math.floorMod(z, 20) < 2; }

    /** Kept clear, for the stairwell, its way in and the door on its side. */
    boolean kept(int x, int z) { int mx = Math.floorMod(x, W), mz = Math.floorMod(z, D), a = stair * 8 + 1; return mx >= a - 1 && mx <= a + 11 && mz >= 9 && mz <= 19; }

    Motif(long seed, int ri, int rj, int f, int stair, Halls.Sector sector) {
        this.sector = sector;
        upper = Halls.upper(sector, f);
        this.f = f;
        this.stair = stair;
        r = Halls.dice(seed, ri, rj, f, 501);
        dead = Halls.dead(f);
        double k = r.nextDouble() + (Halls.TOP - f) * .03;
        kind = k < .28 ? HallBlocks.PLAIN : k < .42 ? HallBlocks.WHITE_PAINT : k < .5 ? HallBlocks.OF_BLOCKS : HallBlocks.FLAKED;
        lettered = kind == HallBlocks.FLAKED || r.nextInt(3) > 0;
        double w = r.nextDouble();
        wall = sector == Halls.Sector.GOTHIC ? HallBlocks.VAULT_WALL : sector == Halls.Sector.GILD ? upper ? HallBlocks.CONCRETE : HallBlocks.CLEAN_WHITE : w < .55 ? HallBlocks.CONCRETE : w < .75 ? HallBlocks.WHITE : HallBlocks.CINDER;
        second = r.nextInt(3) == 0 ? HallBlocks.CINDER : HallBlocks.CONCRETE;
        for (int q = 0; q < floor.length; q++) { double u = r.nextDouble(); floor[q] = u < .5 ? 0 : u < .75 ? 1 : u < .87 ? 2 : 3; roof[q] = r.nextInt(3) == 0 ? 1 : 0; }
        if (sector == Halls.Sector.GILD) { warehouse(); return; }
        if (sector == Halls.Sector.GOTHIC) { vaults(); return; }
        pillars();
        walls();
        connect();
        overhead();
        lights();
        paint();
        fittings();
        water();
    }

    // ------------------------------------------------------------------ the Gild Sector

    /** A warehouse: slender columns, rooms of painted partitions; and, up where the next floor would be, beams, great ducts, trusses and rows of hanging lights. */
    private void warehouse() {
        for (int x = 0; x < W; x += 8) for (int z = 0; z < D; z += 10) if (!kept(x, z)) for (int y = 0; y < H + (upper ? 0 : 1); y++) set(x, y, z, HallBlocks.TAN_COLUMN.defaultBlockState());
        if (upper) {
            int duct = 10 * r.nextInt(4) + 4;
            for (int x = 0; x < W; x++) {
                for (int z = 0; z < D; z += 10) if (!kept(x, z)) set(x, 1, z, Halls.wall(HallBlocks.VAULT_WALL, x, z, 1, true, 0));
                for (int z = 2; z < D; z += 5) set(x, 4, z, HallBlocks.TRUSS.defaultBlockState().setValue(HallBlocks.AXIS, Direction.Axis.X));
                for (int z = duct; z <= duct + 2; z += 2) set(x, 2, z, HallBlocks.ROUND_DUCT.defaultBlockState().setValue(HallBlocks.AXIS, Direction.Axis.X));
                if (x % 8 == 4) for (int z = 0; z < D; z++) if (get(x, 3, z) == null) set(x, 3, z, Halls.over(HallBlocks.RED_PIPE, false, z % 5 == 0));
            }
            for (int x = 2; x < W; x += 4) for (int z = 2; z < D; z += 5) for (int y = 0; y < 4; y++) if (get(x, y, z) == null) set(x, y, z, HallBlocks.RODS.defaultBlockState().setValue(HallBlocks.AXIS, Direction.Axis.X));
            return;
        }
        for (int x = 2; x < W; x += 4) for (int z = 2; z < D; z += 5) set(x, 5, z, HallBlocks.PANEL.defaultBlockState().setValue(HallBlocks.AXIS, Direction.Axis.X).setValue(HallBlocks.LIT, lit()));
        for (int t = 0, n = 3 + r.nextInt(3); t < 60 && n > 0; t++) {                                          // rooms: four high, open above, with one or two doorways
            int w = 8 + r.nextInt(9), d = 7 + r.nextInt(7), x0 = r.nextInt(W), z0 = r.nextInt(D);
            boolean free = true;
            for (int x = x0 - 2; x <= x0 + w + 2 && free; x++) for (int z = z0 - 2; z <= z0 + d + 2 && free; z++) free = !kept(x, z) && (open(x, z) || get(x, 0, z).is(HallBlocks.TAN_COLUMN));
            if (!free) continue;
            int paint = r.nextInt(10), doors = 1 + r.nextInt(2), first = r.nextInt(4), v = look();
            for (int x = x0; x <= x0 + w; x++) for (int z = z0; z <= z0 + d; z++) {
                boolean we = x == x0 || x == x0 + w, ns = z == z0 || z == z0 + d;
                if (!we && !ns) continue;
                int side = z == z0 ? 0 : x == x0 + w ? 1 : z == z0 + d ? 2 : 3, along = side % 2 == 0 ? x - x0 : z - z0, len = side % 2 == 0 ? w : d;
                boolean way = (side == first || doors > 1 && side == (first + 2) % 4) && along >= len / 2 - 1 && along <= len / 2 + 1;
                for (int y = way ? 3 : 0; y < 4; y++) set(x, y, z, paint < 7 ? Halls.wall(HallBlocks.CLEAN_WHITE, Math.floorMod(x, W), Math.floorMod(z, D), y, ns, v) : net.lal.backrooms.level1.Level1Blocks.PARTITIONS.get(paint - 6).defaultBlockState());
            }
            n--;
        }
        connect();
        fittings();
    }

    // ------------------------------------------------------------------ the Gothic Sector

    /** Vaults: a round column every eight blocks each way, spreading into the ceiling; about a third of the arches walled up, most of those with a doorway; a lamp in the crown of each bay. */
    private void vaults() {
        for (int x = 0; x < W; x++) for (int z = 0; z < D; z++) {
            int a = x % 8, b = z % 8;
            if (a == 0 && b == 0 && !kept(x, z)) { set(x, 0, z, HallBlocks.SHAFT.defaultBlockState().setValue(HallBlocks.SHAFT_PART, 0)); set(x, 1, z, HallBlocks.SHAFT.defaultBlockState().setValue(HallBlocks.SHAFT_PART, 1)); }
            for (int t = 0; t < 3; t++) if (reaches(a, b, t)) set(x, 2 + t, z, HallBlocks.VAULT.defaultBlockState().setValue(HallBlocks.BAY_X, a).setValue(HallBlocks.BAY_Z, b).setValue(HallBlocks.TIER, t));
            if (a == 4 && b == 4) set(x, 4, z, HallBlocks.BULKHEAD.defaultBlockState().setValue(HallBlocks.LIT, lit()));
            if (a == 4 && b != 0 && z % 16 < 12 && !kept(x, z)) set(x, 0, z, HallBlocks.YELLOW_LINE.defaultBlockState().setValue(HallBlocks.AXIS, Direction.Axis.Z));
        }
        for (int x = 0; x < W; x += 8) for (int z = 0; z < D; z += 8) for (int side = 0; side < 2; side++) {
            if (r.nextInt(100) >= 32) continue;
            boolean way = r.nextInt(100) < 70;
            int v = look();
            for (int q = 1; q < 8; q++) {
                int ax = side == 0 ? x + q : x, az = side == 0 ? z : z + q;
                if (kept(ax, az)) continue;
                for (int y = way && q >= 3 && q <= 5 ? 3 : 0; y < H; y++) set(ax, y, az, Halls.wall(HallBlocks.VAULT_WALL, ax, az, y, side == 0, v));
            }
        }
        connect();
        fittings();
        water();
    }

    /** What there is of the vault at a place, so high above the floor, or null. */
    static BlockState vault(int x, int z, int up) {
        int a = Math.floorMod(x, 8), b = Math.floorMod(z, 8);
        return up >= 2 && up < 5 && reaches(a, b, up - 2) ? HallBlocks.VAULT.defaultBlockState().setValue(HallBlocks.BAY_X, a).setValue(HallBlocks.BAY_Z, b).setValue(HallBlocks.TIER, up - 2) : null;
    }

    /** Whether the vault comes down into a block of the bay, in this one of the top three rows (the same curve tools/make_halls.py draws). */
    static boolean reaches(int a, int b, int tier) {
        for (int i = 0; i < 4; i++) for (int j = 0; j < 4; j++) {
            double dx = Math.abs(a + (i + .5) / 4 - .5), dz = Math.abs(b + (j + .5) / 4 - .5), d = Math.hypot(Math.min(dx, 8 - dx), Math.min(dz, 8 - dz));
            double[] xs = {.42, .6, .85, 1.15, 1.6, 2.1, 2.8, 3.6, 4.4, 5.2}, ys = {1.9, 2.5, 3.1, 3.6, 4.05, 4.35, 4.6, 4.78, 4.9, 5};
            double u = 5;
            if (d <= .42) u = 0; else for (int k = 1; k < xs.length; k++) if (d <= xs[k]) { u = ys[k - 1] + (ys[k] - ys[k - 1]) * (d - xs[k - 1]) / (xs[k] - xs[k - 1]); break; }
            if (u - (tier + 2) < .99) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ the Aquila Sector

    private void pillars() {
        for (int x = 0; x < W; x++) for (int z = 0; z < D; z++) if (pillarAt(x, z)) for (int y = 0; y < H; y++) set(x, y, z, Halls.pillar(kind, x % 8, z % 20, y));
    }

    private void block(int x, int z, Block b, boolean alongX, int v) { if (!pillarAt(x, z) && !kept(x, z)) for (int y = 0; y < H; y++) set(x, y, z, Halls.wall(b, x, z, y, alongX, v)); }
    private int look() { double u = r.nextDouble(); return u < .45 ? 0 : u < .65 ? 1 : u < .85 ? 2 : 3; }

    /** Walls from pillar to pillar. Some have a way through. */
    private void walls() {
        int row = r.nextInt(100) < 65 ? 20 * r.nextInt(2) : -1;                                                 // one that goes on for ever, along a row
        if (row >= 0) {
            Block b = r.nextInt(5) < 2 ? HallBlocks.RIBBED : wall;
            int a = 8 * r.nextInt(6) + 2, c = (a + 8 * (2 + r.nextInt(3))) % W, v = look();
            for (int x = 0; x < W; x++) {
                if (x % 4 == 0) v = look();
                if (x >= a && x < a + 6 || x >= c && x < c + 4) continue;
                block(x, row, b, true, v);
            }
        }
        for (int x = 0; x < W; x += 8) for (int z = 0; z < D; z += 20) {                                       // across a bay, from row to row
            if (r.nextInt(100) >= 30) continue;
            Block b = r.nextInt(4) == 0 ? second : wall;
            int gap = r.nextInt(100) < 70 ? 7 + r.nextInt(4) : -9, wide = 3 + r.nextInt(4), v = look();
            boolean half = gap < 0 && r.nextInt(3) == 0;                                                       // or only the near half of it
            for (int q = 2; q < 20; q++) {
                if (q % 4 == 0) v = look();
                if (q >= gap && q < gap + wide || half && q > 9) continue;
                block(x, z + q, b, false, v);
            }
        }
        for (int z = 0; z < D; z += 20) for (int x = 0; x < W; x += 8) {                                       // between two pillars of a row
            if (z == row || r.nextInt(100) >= 20) continue;
            boolean way = r.nextInt(5) < 2;
            int v = look();
            for (int q = 2; q < 8; q++) if (!way || q != 4 && q != 5) block(x + q, z, wall, true, v);
        }
    }

    private boolean open(int x, int z) { return get(x, 0, z) == null; }

    /** Every part of it can be got to from every other, going round and round: where not, a wall is opened. */
    private void connect() {
        for (int guard = 0; guard < 60; guard++) {
            int[] part = new int[W * D];
            int n = 0, best = 0, most = 0;
            for (int s = 0; s < W * D; s++) {
                if (part[s] != 0 || !open(s % W, s / W)) continue;
                n++;
                int c = 0;
                var q = new ArrayDeque<Integer>(List.of(s));
                part[s] = n;
                while (!q.isEmpty()) {
                    int p = q.poll();
                    c++;
                    for (Direction d : Direction.Plane.HORIZONTAL) { int o = i(p % W + d.getStepX(), p / W + d.getStepZ()); if (part[o] == 0 && open(o % W, o / W)) { part[o] = n; q.add(o); } }
                }
                if (c > most) { most = c; best = n; }
            }
            if (n <= 1) return;
            // a wall block with the largest part on one side and another on the other
            List<int[]> ways = new ArrayList<>();
            for (int x = 0; x < W; x++) for (int z = 0; z < D; z++) {
                if (open(x, z) || pillarAt(x, z)) continue;
                int w = part[i(x - 1, z)], e = part[i(x + 1, z)], a = part[i(x, z - 1)], b = part[i(x, z + 1)];
                if (w != e && w * e != 0 && (w == best || e == best)) ways.add(new int[]{x, z, 0, 1});
                else if (a != b && a * b != 0 && (a == best || b == best)) ways.add(new int[]{x, z, 1, 0});
            }
            if (ways.isEmpty()) return;
            int[] g = ways.get(r.nextInt(ways.size()));
            for (int q = -1; q <= 1; q++) if (!pillarAt(g[0] + q * g[2], g[1] + q * g[3])) for (int y = 0; y < 3; y++) set(g[0] + q * g[2], y, g[1] + q * g[3], null);
        }
    }

    private void line(Block b, boolean alongX, int at, int every, int from) {
        for (int q = 0; q < (alongX ? W : D); q++) { int x = alongX ? q : at, z = alongX ? at : q; if (get(x, 4, z) == null) set(x, 4, z, Halls.over(b, alongX, q % every == from)); }
    }

    /** What's slung under the ceiling: only ever one thing in a place. */
    private void overhead() {
        int a = r.nextInt(100), aisle = 6 + 20 * r.nextInt(2);
        if (a < 45) line(HallBlocks.RED_PIPE, true, aisle, 8, 4);
        else if (a < 70) line(HallBlocks.PIPE_BUNDLE, true, aisle, 8, 4);
        else if (a < 85) line(HallBlocks.FAT_PIPE, true, aisle, 8, 4);
        if (r.nextInt(100) < 45) line(HallBlocks.TRAY, true, (aisle + 9) % D, 8, 0);
        if (r.nextInt(100) < 40) for (int x = 5; x < W; x += r.nextInt(3) == 0 ? 8 : 16) line(HallBlocks.CREAM_PIPE, false, x, 5, 2);
        if (r.nextInt(100) < 25) line(HallBlocks.FAT_PIPE, true, (aisle + 20 + 11) % D, 8, 4);
    }

    private boolean lit() { return r.nextDouble() >= dead; }

    /** Upright tubes on the pillars and the longer walls, and in some places battens over the aisle. */
    private void lights() {
        int side = r.nextInt(3);
        for (int x = 0; x < W; x += 8) for (int z = 0; z < D; z += 20) {
            if (side != 1 && r.nextInt(100) < 80 && open(x + 1, z + 2)) set(x + 1, 2, z + 2, Halls.tube(Direction.SOUTH, lit()));
            if (side != 0 && r.nextInt(100) < 80 && open(x, z - 1)) set(x, 2, z - 1, Halls.tube(Direction.NORTH, lit()));
        }
        for (int x = 0; x < W; x++) for (int z = 0; z < D; z++) {
            if (!Halls.isWall(get(x, 2, z))) continue;
            boolean ribs = get(x, 2, z).is(HallBlocks.RIBBED);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int ax = x + d.getStepX(), az = z + d.getStepZ(), along = d.getAxis() == Direction.Axis.X ? z : x;
                if (get(ax, 2, az) != null || kept(ax, az) || Math.floorMod(along, ribs ? 4 : 10) != (ribs ? 0 : 5) || !ribs && r.nextInt(100) > 60) continue;
                set(ax, 2, az, Halls.tube(d, lit()));
            }
        }
        if (r.nextInt(100) < 35) {
            int row = 20 * r.nextInt(2) + 10;
            for (int x = 4; x < W; x += 8) if (get(x, 4, row) == null) set(x, 4, row, Halls.batten(true, lit()));
        }
    }

    private void paint() {
        int first = r.nextInt(60);
        if (lettered) for (int x = 0; x < W; x += 8) for (int z = 0; z < D; z += 20) {
            int n = first + x / 8 + z / 20 * 6, lie = r.nextInt(9);                                           // (now and then one says what the last one did, or skips one)
            n += lie == 0 ? -1 : lie == 1 ? 1 : 0;
            boolean worn = r.nextInt(4) == 0;
            for (Direction d : new Direction[]{Direction.SOUTH, Direction.NORTH}) {
                int zz = d == Direction.SOUTH ? z + 2 : z - 1, xl = d == Direction.SOUTH ? x : x + 1;
                if (get(xl, 2, zz) == null) set(xl, 2, zz, Halls.letter(f, d, worn));
                if (get(xl, 1, zz) == null) set(xl, 1, zz, Halls.number(n, d));
            }
        }
        if (r.nextInt(100) < 45) for (int x = 0; x < W; x++) for (int z = 0; z < D; z++) {                      // what's left of the parking spaces
            int q = z % 20;
            if ((x % 8 == 4 || x % 8 == 0) && (q >= 2 && q <= 7 || q >= 14) && get(x, 0, z) == null && !kept(x, z)) set(x, 0, z, HallBlocks.LINE.defaultBlockState().setValue(HallBlocks.AXIS, Direction.Axis.Z));
        }
    }

    /** Thermostats, switches, alarms and the like, on walls and pillars: a few. Being part of what repeats, they give nothing away. */
    private void fittings() {
        for (int t = 0, n = 3 + r.nextInt(4); t < 400 && n > 0; t++) {
            int x = r.nextInt(W), z = r.nextInt(D), k = r.nextInt(100);
            Direction d = Direction.from2DDataValue(r.nextInt(4));
            Block b = k < 24 ? Level1Decor.THERMOSTAT : k < 40 ? Level1Decor.LIGHT_SWITCH : k < 49 ? Level1Decor.FIRE_ALARM : k < 55 ? Level1Decor.PUSH_BUTTON : k < 61 ? Level1Decor.INTERCOM : k < 66 ? Level1Decor.KEYPAD : k < 71 ? Level1Decor.BREAKER_BOX
                    : k < 75 ? Level1Decor.METER : k < 79 ? Level1Decor.CALL_BOX : k < 84 ? Level1Decor.CLOCK : k < 89 ? Level1Decor.WALL_VENT : k < 93 ? Level1Decor.EMERGENCY_LIGHT : k < 97 ? Level1Decor.EXTINGUISHER : Level1Decor.VALVE;
            int y = k < 79 ? 1 : k < 84 ? 2 : k < 93 ? 3 : 0;
            BlockState on = get(x - d.getStepX(), y, z - d.getStepZ());
            if (kept(x, z) || !open(x, z) || get(x, y, z) != null || on == null || !Halls.isWall(on) && !on.is(HallBlocks.PILLAR)) continue;
            BlockState s = b.defaultBlockState().setValue(DecorBlock.FACING, d);
            if (b == Level1Decor.THERMOSTAT) s = s.setValue(Level1Decor.Thermostat.FAHRENHEIT, r.nextBoolean());
            set(x, y, z, s);
            n--;
        }
    }

    /** Water: in pools, and in long lines down the aisles where wheels have been. */
    private void water() {
        double much = r.nextInt(5) == 0 ? 0 : .04 + .22 * r.nextDouble() * r.nextDouble() + (Halls.TOP - f) * .008;
        double[] n = new double[W * D];
        noise(n, 8, 8, .6);
        noise(n, 4, 4, .3);
        noise(n, 48, 2, .35);
        double[] s = n.clone();
        Arrays.sort(s);
        double from = s[(int) ((W * D - 1) * (1 - much))];
        for (int q = 0; q < W * D; q++) wet[q] = much > 0 && n[q] >= from;
        for (int q = 0; q < W * D; q++) {                                                                      // no single squares
            int x = q % W, z = q / W, c = 0;
            for (Direction d : Direction.Plane.HORIZONTAL) if (n[i(x + d.getStepX(), z + d.getStepZ())] >= from) c++;
            if (c == 0) wet[q] = false;
        }
    }

    private void noise(double[] n, int cx, int cz, double k) {
        int gx = W / cx, gz = D / cz;
        double[] g = new double[gx * gz];
        for (int q = 0; q < g.length; q++) g[q] = r.nextDouble();
        for (int z = 0; z < D; z++) for (int x = 0; x < W; x++) {
            int a = x / cx, b = z / cz;
            double u = (x % cx) / (double) cx, v = (z % cz) / (double) cz;
            double p = g[b * gx + a] * (1 - u) + g[b * gx + (a + 1) % gx] * u, q = g[(b + 1) % gz * gx + a] * (1 - u) + g[(b + 1) % gz * gx + (a + 1) % gx] * u;
            n[z * W + x] += k * (p * (1 - v) + q * v);
        }
    }
}
