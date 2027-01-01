package net.lal.backrooms.lattice.client;

import net.lal.backrooms.lattice.OosnaEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** What a client keeps of how he has been moving, so that he passes from one way of moving into another instead of jumping, and his feet stay where he puts them. */
public final class OosnaStride {
    /** Sixteenths he goes in one whole stride (two steps), walking and running. */
    public static final float WALK = 27, RUN = 58;
    private static final float CRAWL = 22, CLIMB = 26;

    /** How much he's walking, running, crawling, climbing; and a tentacle's being out after something, and round it. */
    private final float[] now = new float[6], was = new float[6];
    private float stride, strideO;
    /** Where the tentacle last was, from his feet, for drawing it in again. */
    Vec3 shoulder = Vec3.ZERO, tip = Vec3.ZERO;
    int side;
    float girth = 5;
    private int tick = -1;

    /** Once a tick. */
    void tick(OosnaEntity e) {
        if (tick == e.tickCount) return;
        boolean first = tick < 0;
        tick = e.tickCount;
        strideO = stride;
        System.arraycopy(now, 0, was, 0, now.length);
        int g = e.gait();
        double dx = e.getX() - e.xo, dy = e.getY() - e.yo, dz = e.getZ() - e.zo;
        float gone = (float) (g == 4 ? Math.abs(dy) + .4 * Math.sqrt(dx * dx + dz * dz) : Math.sqrt(dx * dx + dz * dz)) * 16;
        if (gone > 24) gone = 0;                                                     // (put somewhere else)
        if (gone < .05f && g > 0) gone = new float[]{0, 1.6f, 4.8f, .9f, 1.1f}[Math.min(4, g)];
        for (int i = 0; i < 4; i++) now[i] = first ? (g == i + 1 ? 1 : 0) : Mth.approach(now[i], g == i + 1 ? 1 : 0, i < 2 ? .16f : .1f);
        float sum = now[0] + now[1] + now[2] + now[3], len = sum < .01f ? WALK : (now[0] * WALK + now[1] * RUN + now[2] * CRAWL + now[3] * CLIMB) / sum;
        stride += gone / len;
        if (stride > 4096) { stride -= 4096; strideO -= 4096; }
        now[4] = Mth.approach(now[4], e.lashId() >= 0 && e.tipS > .02f ? 1 : 0, e.lashId() >= 0 ? .34f : .13f);
        now[5] = Mth.approach(now[5], e.grabId() >= 0 ? 1 : 0, .2f);
    }

    void into(OosnaRenderState s, float pt) {
        float[] v = new float[6];
        for (int i = 0; i < 6; i++) v[i] = Mth.lerp(pt, was[i], now[i]);
        s.walk = v[0]; s.run = v[1]; s.crawl = v[2]; s.climb = v[3]; s.lash = v[4]; s.hold = v[5];
        s.stride = Mth.lerp(pt, strideO, stride);
        s.lashSide = side;
        s.girth = girth;
        s.shX = shoulder.x; s.shY = shoulder.y; s.shZ = shoulder.z;
        s.tipX = tip.x; s.tipY = tip.y; s.tipZ = tip.z;
    }

    /** Where the tentacle is now: exactly as far along the line from his shoulder as the server says it has got. */
    void follow(OosnaEntity e, Entity after, float bodyRot, float pt) {
        side = e.lashSideSynced();
        shoulder = OosnaEntity.shoulderOffset(bodyRot, side);
        Vec3 c = after.getPosition(pt).add(0, after.getBbHeight() * .55, 0).subtract(e.getPosition(pt));
        tip = e.grabId() >= 0 ? c : shoulder.add(c.subtract(shoulder).normalize().scale(Mth.lerp(pt, e.tipSO, e.tipS)));
        girth = Mth.clamp(after.getBbWidth() * 8, 2.5f, 12);
    }
}
