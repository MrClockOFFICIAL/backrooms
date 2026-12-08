package net.lal.backrooms.dreamworld;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The dream tree: a tall, slim, slightly leaning pale trunk, thick at the foot, with three or four long arms that reach out and
 * up, each ending in a flat pad of leaves, under a layered crown. A pure function of (x, z, seed), so every cell it touches draws
 * the same tree.
 */
final class DreamTree {
    private DreamTree() {}

    static final int REACH = 11;

    private static BlockState log(Direction.Axis axis) {
        return DreamBlocks.LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    /** Draws a tree rooted in the ground block at (x, groundY, z). */
    static void draw(DreamCanvas c, int x, int groundY, int z, long seed) {
        if (!c.touches(x - REACH, z - REACH, x + REACH, z + REACH)) return;
        double u1 = DreamLayout.unit(x, z, seed ^ 11), u2 = DreamLayout.unit(x, z, seed ^ 12), u3 = DreamLayout.unit(x, z, seed ^ 13);
        int height = 9 + (int) (u1 * 5);
        double leanAngle = u2 * Math.PI * 2, lean = 0.12 + 0.18 * u3;
        int y0 = groundY + 1;
        // the trunk: 2 x 2 for the first three blocks, then single, leaning
        int topX = x, topZ = z;
        for (int k = 0; k < height; k++) {
            int tx = x + (int) Math.round(Math.cos(leanAngle) * lean * k), tz = z + (int) Math.round(Math.sin(leanAngle) * lean * k);
            c.put(tx, y0 + k, tz, log(Direction.Axis.Y));
            if (k < 3) {
                c.put(tx + 1, y0 + k, tz, log(Direction.Axis.Y));
                c.put(tx, y0 + k, tz + 1, log(Direction.Axis.Y));
                c.put(tx + 1, y0 + k, tz + 1, log(Direction.Axis.Y));
            }
            topX = tx;
            topZ = tz;
        }
        // the arms
        int arms = 3 + (u1 > 0.5 ? 1 : 0);
        for (int a = 0; a < arms; a++) {
            double ang = leanAngle + Math.PI + a * (Math.PI * 2 / arms) + (DreamLayout.unit(x, z, seed ^ (20 + a)) - 0.5);
            int startK = (int) (height * (0.45 + 0.12 * a)), len = 4 + (int) (DreamLayout.unit(x, z, seed ^ (30 + a)) * 3);
            int sx = x + (int) Math.round(Math.cos(leanAngle) * lean * startK), sz = z + (int) Math.round(Math.sin(leanAngle) * lean * startK);
            int ex = sx, ey = y0 + startK, ez = sz;
            for (int i = 1; i <= len; i++) {
                ex = sx + (int) Math.round(Math.cos(ang) * i);
                ez = sz + (int) Math.round(Math.sin(ang) * i);
                ey = y0 + startK + i / 2 + 1;
                c.put(ex, ey, ez, log(Math.abs(Math.cos(ang)) > Math.abs(Math.sin(ang)) ? Direction.Axis.X : Direction.Axis.Z));
            }
            pad(c, ex, ey + 1, ez, 3);
            pad(c, ex, ey + 2, ez, 2);
        }
        // the crown
        pad(c, topX, y0 + height, topZ, 3);
        pad(c, topX, y0 + height + 1, topZ, 4);
        pad(c, topX, y0 + height + 2, topZ, 2);
    }

    /** A round flat pad of leaves (only into air), a little ragged. */
    private static void pad(DreamCanvas c, int cx, int y, int cz, int r) {
        for (int dx = -r; dx <= r; dx++)
            for (int dz = -r; dz <= r; dz++) {
                double d = Math.hypot(dx, dz);
                if (d > r + 0.3) continue;
                if (d > r - 0.8 && DreamLayout.unit(cx + dx, cz + dz, y) < 0.35) continue;
                c.putIfAir(cx + dx, y, cz + dz, DreamBlocks.LEAVES.defaultBlockState());
            }
    }
}
