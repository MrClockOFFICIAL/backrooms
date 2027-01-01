package net.lal.backrooms.level1.halls;

import static net.lal.backrooms.level1.halls.Halls.HIGH;
import static net.lal.backrooms.level1.halls.Halls.LOW;
import static net.lal.backrooms.level1.halls.Halls.SIZE;
import static net.lal.backrooms.level1.halls.Halls.TOP;
import static net.lal.backrooms.level1.halls.Halls.Y0;
import static net.lal.backrooms.level1.halls.Halls.floorY;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Goes over a {@link Region} before it's built, and finds what's wrong with it: floor nobody can get to, gaps in the slabs, a way out into nothing, things that hang on a wall that
 * isn't there. The same for every region, so it can be run over thousands of cells without building one.
 */
public final class Check {
    /** What was found: up to so many of each, as "what at x, y, z". */
    public final List<String> wrong = new ArrayList<>();
    /** Floor that can be stood on, and how much of it can be walked to from the first stairwell. */
    public int floor, walked;
    private final Region g;
    private int more;

    public Check(Region g) {
        this.g = g;
        shell();
        hung();
        walk();
        if (more > 0) wrong.add("and " + more + " more");
    }

    private void bad(String what, int x, int y, int z) { if (wrong.size() < 12) wrong.add(what + " at " + x + ", " + y + ", " + z); else more++; }

    private double tall(int x, int y, int z) { return Halls.tall(g.get(x, y, z)); }

    /** The bottom and the top are whole, and so is every floor but where a stairwell or a ramp goes through. */
    private void shell() {
        for (int z = g.z0; z < g.z0 + SIZE; z++) for (int x = g.x0; x < g.x0 + SIZE; x++) {
            if (g.old(x, z)) continue;
            for (int y : new int[]{Y0, floorY(LOW) - 1, floorY(TOP + 1) - 1, Y0 + HIGH - 1}) if (tall(x, y, z) < 1 && !(y == floorY(LOW) - 1 && g.fixed(x, z, LOW) && tall(x, y, z) == .5)) bad("a hole in the shell", x, y, z);
            for (int f = LOW + 1; f <= TOP; f++) if (!g.motif(f).upper && tall(x, floorY(f) - 1, z) <= 0 && !g.fixed(x, z, f) && !g.fixed(x, z, f - 1)) bad("a hole in floor " + Halls.letter(f), x, floorY(f) - 1, z);
        }
    }

    /** Whatever is on a wall has a wall behind it. */
    private void hung() {
        for (int y = Y0; y < Y0 + HIGH; y++) for (int z = g.z0; z < g.z0 + SIZE; z++) for (int x = g.x0; x < g.x0 + SIZE; x++) {
            BlockState s = g.get(x, y, z);
            if (s.isAir() || g.old(x, z)) continue;
            boolean on = Region.hung(s);
            if (on) {
                Direction d = s.getValue(HallBlocks.FACING).getOpposite();
                int bx = x + d.getStepX(), bz = z + d.getStepZ();
                if (g.in(bx, bz) && tall(bx, y, bz) < 1) bad(s.getBlock().getDescriptionId() + " on nothing", x, y, z);
            }
            if (s.is(HallBlocks.WATER) && tall(x, y - 1, z) < 1) bad("water on nothing", x, y, z);
        }
    }

    /** Where feet are, in sixteenths above the lowest block, if you can stand in this block; else -1. */
    private int feet(int x, int y, int z) {
        double t = tall(x, y, z);
        if (t >= 1 || t == 0 && tall(x, y - 1, z) < 1 || tall(x, y + 1, z) > 0 || t > .2 && tall(x, y + 2, z) > 0) return -1;
        return (int) Math.round((y - Y0 + t) * 16);
    }

    private void walk() {
        BitSet been = new BitSet(SIZE * SIZE * HIGH);
        var q = new ArrayDeque<int[]>();
        var stairs = g.marks.get("stairs");
        if (stairs == null) { if (!g.spec.old().contains(true)) wrong.add("no stairwell"); return; }                      // (what's left between old ground may have none, and is come to from there)
        for (var s : g.spec.old().contains(true) ? stairs : stairs.subList(0, 1)) {                              // (parts with old ground between them are each come to from there)
            q.add(new int[]{s.getX(), s.getY(), s.getZ()});
            been.set(i(s.getX(), s.getY(), s.getZ()));
        }
        while (!q.isEmpty()) {
            int[] p = q.poll();
            int h = feet(p[0], p[1], p[2]);
            for (Direction d : Direction.Plane.HORIZONTAL) for (int y = p[1] + 1; y >= p[1] - 1; y--) {
                int x = p[0] + d.getStepX(), z = p[2] + d.getStepZ();
                if (!g.in(x, z) || g.old(x, z) || y < Y0 + 1 || been.get(i(x, y, z))) continue;
                int o = feet(x, y, z);
                if (o < 0 || Math.abs(o - h) > 17) continue;
                been.set(i(x, y, z));
                q.add(new int[]{x, y, z});
            }
        }
        for (int f = LOW; f <= TOP; f++) {
            boolean[] seen = new boolean[SIZE * SIZE];
            int y = floorY(f);
            for (int a = 0; a < SIZE * SIZE; a++) {
                int x = g.x0 + a % SIZE, z = g.z0 + a / SIZE;
                if (seen[a] || g.old(x, z) || !g.stand(x, z, f)) continue;
                int c = 0, got = 0;
                var w = new ArrayDeque<Integer>(List.of(a));
                seen[a] = true;
                while (!w.isEmpty()) {
                    int p = w.poll(), px = p % SIZE, pz = p / SIZE;
                    c++;
                    if (been.get(i(g.x0 + px, y, g.z0 + pz))) got++;
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        int nx = px + d.getStepX(), nz = pz + d.getStepZ(), n = nz * SIZE + nx;
                        if (nx < 0 || nz < 0 || nx >= SIZE || nz >= SIZE || seen[n] || g.old(g.x0 + nx, g.z0 + nz) || !g.stand(g.x0 + nx, g.z0 + nz, f)) continue;
                        seen[n] = true;
                        w.add(n);
                    }
                }
                if (c < 6) continue;                                                                           // a nook behind something
                floor += c;
                walked += got;
                if (got == 0) bad(c + " blocks of floor " + Halls.letter(f) + " shut off", x, y, z);
            }
        }
    }

    private int i(int x, int y, int z) { return ((y - Y0) * SIZE + z - g.z0) * SIZE + x - g.x0; }
}
