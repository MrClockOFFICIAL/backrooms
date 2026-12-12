package net.lal.backrooms.level1.client;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** What's between a sound and the listener, and what kind of room it's in (what the client can see of the blocks). */
public final class SiteSpace {
    /** How far a sound carries at all (blocks), and where it starts to fade out of existence. */
    public static final double FADE_FROM = 70;

    private SiteSpace() {}

    /**
     * How muffled the walls make it, 0 (a clear line) to 1: counts the solid blocks along the line (a thin pillar hardly matters, two or
     * three blocks of wall do, and a floor or a ceiling between you always does), up to a block short of the source (so a drill set into a
     * wall isn't muffled by its own wall).
     */
    public static double occlusion(Level lv, Vec3 from, Vec3 to) {
        Vec3 dv = to.subtract(from);
        double len = dv.length();
        if (len < 1.5) return 0;
        int n = (int) Math.ceil(len / 0.6);
        double sx = dv.x / n, sy = dv.y / n, sz = dv.z / n, x = from.x, y = from.y, z = from.z;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        long last = Long.MIN_VALUE;
        double thick = 0;
        for (int i = 1; i < n; i++) {
            x += sx;
            y += sy;
            z += sz;
            if (to.distanceToSqr(x, y, z) < 2.25) break;
            m.set(Mth.floor(x), Mth.floor(y), Mth.floor(z));
            long key = m.asLong();
            if (key == last) continue;
            last = key;
            BlockState s = lv.getBlockState(m);
            if (s.isAir()) continue;
            if (s.isSolidRender()) thick += 1;
            else if (!s.getCollisionShape(lv, m).isEmpty()) thick += 0.4;
        }
        double o = Math.clamp((thick - 0.8) / 1.8, 0, 1);
        o = o * o * (3 - 2 * o);
        if (Math.abs(dv.y) > 2.5 && thick >= 1) o = Math.max(o, 0.85);
        return o;
    }

    /** Whether a spot is in a big open space (the garage floor) rather than a boxed-in one: how far you could see, on average, all the way round. */
    public static boolean hall(Level lv, Vec3 at) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        double total = 0;
        for (int k = 0; k < 8; k++) {
            double a = k * Math.PI / 4, dx = Math.cos(a), dz = Math.sin(a);
            int reach = 0;
            while (reach < 20) {
                m.set(Mth.floor(at.x + dx * (reach + 1)), Mth.floor(at.y + 1.0), Mth.floor(at.z + dz * (reach + 1)));
                if (!lv.isLoaded(m)) return true;
                BlockState s = lv.getBlockState(m);
                if (!s.isAir() && s.isSolidRender()) break;
                reach++;
            }
            total += reach;
        }
        return total / 8 >= 9;
    }

    /** How loud a sound is where you stand, in decibels, compared with being near it (4 blocks): about 5 dB for every doubling of the distance. */
    public static double heardDb(double d) {
        if (d <= 4) return 0;
        return Math.max(-34, -4.8 * Math.log(d / 4) / Math.log(2));
    }

    /** 1 up close, easing to 0 as it passes the edge of what carries. */
    public static double range(double d, double max) {
        double from = Math.min(FADE_FROM, max * 0.72);
        if (d <= from) return 1;
        if (d >= max) return 0;
        double t = (d - from) / (max - from);
        return 1 - t * t * (3 - 2 * t);
    }
}
