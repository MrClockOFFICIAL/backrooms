package net.lal.backrooms.level0;

import java.util.Random;

import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.BackroomsGenerator.Layout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Where on a planned floor's walls its Exit, its odd door and its flickering wallpaper go: worked out from the plan, before anything is built, so that the builder and the
 * map find the same place. Nothing else is put there.
 */
public final class L0Spots {
    private static final int SIZE = BackroomsGenerator.SIZE;
    /** {x, z of the wall's column, direction out of it}, or null: none, or nowhere for it. */
    public int[] exit, odd, flicker;
    public boolean real;
    /** Columns kept bare in front of them. */
    private final boolean[][] kept = new boolean[SIZE][SIZE];

    public boolean kept(int x, int z) { return x >= 0 && z >= 0 && x < SIZE && z < SIZE && kept[x][z]; }

    public static L0Spots of(Layout L, long seed) {
        L0Spots s = new L0Spots();
        int tx = L.tileX, tz = L.tileZ, k = L.floorIndex, e = L0Dice.exit(seed, L.origin);
        boolean flick = L0Dice.flicker(seed, tx, tz, k), door = L0Dice.odd(seed, tx, tz, k);
        if (e == 0 && !flick && !door) return s;
        boolean[][] busy = new boolean[SIZE][SIZE];
        for (int[] q : L.extras) busy[q[0]][q[2]] = true;
        for (int[] q : L.arches) busy[q[0]][q[2]] = true;
        for (var d : L.doors) box(busy, d.x - 2, d.z - 2, d.x + (d.alongX ? d.wide : d.deep) + 1, d.z + (d.alongX ? d.deep : d.wide) + 1);
        for (int[] q : new int[][]{L.stairUp, L.well}) if (q != null) box(busy, L0Build.rect(q, -2, BackroomsGenerator.UP_TO));
        if (L.stairDown != null) box(busy, L0Build.rect(L.stairDown, -2, 15));
        for (int[] q : L.claimed) box(busy, q);
        if (k == 0 && net.lal.backrooms.studio.StudioLinks.hasLevel0Stair(seed, tx, tz)) {
            int[] c = net.lal.backrooms.layers.Shaft.cellCenter(seed, tx, tz, net.lal.backrooms.layers.Shaft.SALT_LS);
            int x = c[0] - tx * BackroomsGenerator.TILE, z = c[1] - tz * BackroomsGenerator.TILE;
            box(busy, x - 7, z - 7, x + 7, z + 7);
        }
        if (L.tear != null) box(busy, L.tear[0] - 8, L.tear[1] - 10, L.tear[0] + 10, L.tear[1] + 12);
        if (e != 0) { s.exit = s.wall(L, busy, L0Dice.at(seed ^ L.origin.getY(), tx, tz, 81080)); s.real = e == 1; }
        if (flick) s.flicker = s.wall(L, busy, L0Dice.at(seed ^ L.origin.getY(), tx, tz, 81081));
        if (door) s.odd = s.wall(L, busy, L0Dice.at(seed ^ L.origin.getY(), tx, tz, 81082));
        return s;
    }

    private static void box(boolean[][] b, int... m) {
        for (int x = Math.max(0, m[0]); x <= Math.min(SIZE - 1, m[2]); x++) for (int z = Math.max(0, m[1]); z <= Math.min(SIZE - 1, m[3]); z++) b[x][z] = true;
    }

    /** A plain wall three high at least, with plain wall either side of it, and three columns of bare carpet in front. */
    private int[] wall(Layout L, boolean[][] busy, Random r) {
        for (int t = 0; t < 6000; t++) {
            int x = 3 + r.nextInt(SIZE - 6), z = 3 + r.nextInt(SIZE - 6), turn = r.nextInt(4);
            if (!bare(L, busy, x, z)) continue;
            if (L.spawn != null && L.spawn.distManhattan(L.origin.offset(x, 1, z)) < 12) continue;
            for (int q = 0; q < 4; q++) {
                Direction d = Direction.from2DDataValue(q + turn & 3), a = d.getClockWise();
                int wx = x + d.getStepX(), wz = z + d.getStepZ();
                boolean ok = bare(L, busy, x - d.getStepX(), z - d.getStepZ()) && bare(L, busy, x - 2 * d.getStepX(), z - 2 * d.getStepZ());
                for (int i = -1; i <= 1 && ok; i++) ok = solid(L, busy, wx + a.getStepX() * i, wz + a.getStepZ() * i);
                if (!ok) continue;
                box(kept, x - 2 * d.getStepX(), z - 2 * d.getStepZ(), x - 2 * d.getStepX(), z - 2 * d.getStepZ());
                box(kept, x - d.getStepX(), z - d.getStepZ(), x - d.getStepX(), z - d.getStepZ());
                box(kept, x - 1, z - 1, x + 1, z + 1);
                box(busy, wx - 2, wz - 2, wx + 2, wz + 2);
                return new int[]{wx, wz, d.getOpposite().ordinal()};
            }
        }
        return null;
    }

    private static boolean in(int x, int z) { return x > 1 && z > 1 && x < BackroomsGenerator.TILE - 2 && z < BackroomsGenerator.TILE - 2; }

    private static boolean bare(Layout L, boolean[][] busy, int x, int z) {
        return in(x, z) && !busy[x][z] && L.airTop[x][z] >= 3 && L.floorMat[x][z] == 0 && L.rise[x][z] == 0 && !L.noFloor[x][z] && !L.pit[x][z] && !L.hang[x][z];
    }

    private static boolean solid(Layout L, boolean[][] busy, int x, int z) {
        return in(x, z) && !busy[x][z] && L.airTop[x][z] == 0 && L.ceil[x][z] >= 3 && L.rise[x][z] == 0 && !L.noFloor[x][z];
    }

    public static BlockPos at(Layout L, int[] s) { return L.origin.offset(s[0], 1, s[1]); }
    public static Direction out(int[] s) { return Direction.values()[s[2]]; }
}
