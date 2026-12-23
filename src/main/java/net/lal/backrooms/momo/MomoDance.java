package net.lal.backrooms.momo;

import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.cassette.Cassettes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * When <i>Too Hood</i> comes over Level 0's PA (a tape in an intercom input panel), one time in three she's there: standing in
 * plain sight of whoever's nearest, at least five blocks off, doing nothing at all to anyone, just nodding her head to the beat.
 * When the song ends (or the tape comes out) she's gone. The lights pulse with it, a little (on the client).
 */
public final class MomoDance {
    private MomoDance() {}

    /** The song, its tempo and where its first beat falls. */
    public static final String SONG = "tape_gucci_mane_too_hood";
    public static final float BPM = 84.2f, FIRST_BEAT = 0.19f;
    /** One time in this many she comes to listen. */
    public static int ODDS = 3;
    /** Test hooks: always come; how many times she has. */
    public static boolean force;
    public static int danced;

    public static boolean isSong(Cassettes.Tape t) {
        return t != null && t.kind().equals("song") && SONG.equals(t.source());
    }

    /** How many beats into the song, this many ticks after it started (negative before the first). */
    public static float beat(float ticks) {
        return (ticks / 20f - FIRST_BEAT) * BPM / 60f;
    }

    /** The head's nod: 1 right on the beat, easing back up in between. */
    public static float nod(float beat) {
        float ph = beat - Mth.floor(beat);
        float c = 0.5f + 0.5f * Mth.cos(ph * Mth.TWO_PI);
        return c * c * c;
    }

    /** A slow sway, side to side over two beats. */
    public static float sway(float beat) {
        return Mth.sin(beat * Mth.PI);
    }

    /** Does she come, this time? */
    public static boolean roll(net.minecraft.util.RandomSource r) {
        return force || r.nextInt(ODDS) == 0;
    }

    /** A panel has started playing this tape: maybe she comes to listen. */
    public static void started(MinecraftServer server, BlockPos panel, Cassettes.Tape t, long startedAt) {
        if (!isSong(t)) return;
        ServerLevel L = server.getLevel(BackroomsDims.LEVEL0);
        if (L == null) return;
        // whoever put it on: she likes that, whether or not she comes to listen
        ServerPlayer dj = null;
        for (ServerPlayer q : L.players()) if (!q.isSpectator() && q.distanceToSqr(Vec3.atCenterOf(panel)) < 8 * 8 && (dj == null || q.distanceToSqr(Vec3.atCenterOf(panel)) < dj.distanceToSqr(Vec3.atCenterOf(panel)))) dj = q;
        if (dj != null) net.lal.backrooms.momo.mind.Bonds.event(dj, "played_too_hood", 1, 6000);
        if (!roll(L.getRandom())) return;
        ServerPlayer p = null;
        double best = 100 * 100;
        for (ServerPlayer q : L.players()) {
            if (q.isSpectator()) continue;
            double d = q.distanceToSqr(Vec3.atCenterOf(panel));
            if (d < best) { best = d; p = q; }
        }
        if (p == null) return;
        Vec3 at = spot(L, p);
        if (at == null) return;
        MomoApparition m = MomoEntities.MOMO_APPARITION.create(L, EntitySpawnReason.EVENT);
        if (m == null) return;
        m.snapTo(at.x, at.y, at.z, p.getYRot() + 180, 0);
        m.bind(p, t.seconds() * 20 + 60, 0);
        m.stays = true;
        m.dance(panel, startedAt);
        L.addFreshEntity(m);
        danced++;
    }

    /** Somewhere to stand in plain sight of this player: ahead of them, five to fourteen blocks off, on a floor with room to stand. */
    static Vec3 spot(ServerLevel L, ServerPlayer p) {
        Vec3 eye = p.getEyePosition();
        for (int d : new int[]{8, 7, 10, 6, 12, 9, 14, 5})
            for (int off : new int[]{0, 10, -10, 20, -20, 30, -30}) {
                double yaw = Math.toRadians(p.getYRot() + off);
                double x = eye.x - Math.sin(yaw) * d, z = eye.z + Math.cos(yaw) * d;
                BlockPos col = BlockPos.containing(x, p.getY(), z);
                for (int dy : new int[]{0, 1, -1, 2, -2}) {
                    BlockPos feet = col.above(dy);
                    if (!L.isLoaded(feet) || !L.getBlockState(feet.below()).isFaceSturdy(L, feet.below(), Direction.UP)
                            || !L.getBlockState(feet).getCollisionShape(L, feet).isEmpty() || !L.getBlockState(feet.above()).getCollisionShape(L, feet.above()).isEmpty())
                        continue;
                    Vec3 at = new Vec3(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
                    if (Math.hypot(at.x - p.getX(), at.z - p.getZ()) < 5) continue;
                    // in plain sight: nothing between the player's eyes and her head, or her middle
                    if (clear(L, p, eye, at.add(0, 1.4, 0)) && clear(L, p, eye, at.add(0, 0.8, 0))) return at;
                }
            }
        return null;
    }

    static boolean clear(ServerLevel L, ServerPlayer p, Vec3 from, Vec3 to) {
        return L.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS;
    }
}
