package net.lal.backrooms.momo;

import java.util.UUID;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * A false sighting: looks exactly like Momo standing far away, but it is only an image.
 * It is sent to one player only (nobody else can see it), has no AI, no collision, can't
 * be hit or targeted, makes no sound, and is gone as soon as that player gets close or
 * after a short while.
 */
public class MomoApparition extends AbstractMomo {
    /** Dancing: the game time her song started (or -1), synced so everyone's client can keep her to the beat. */
    private static final net.minecraft.network.syncher.EntityDataAccessor<Long> DATA_DANCE =
            net.minecraft.network.syncher.SynchedEntityData.defineId(MomoApparition.class, net.minecraft.network.syncher.EntityDataSerializers.LONG);
    /** The intercom panel playing her song: when it stops, she goes. */
    private net.minecraft.core.BlockPos dancePanel;
    private UUID viewer;
    private int lifetime = 200;
    private double fadeDistance = 16;

    public MomoApparition(EntityType<? extends MomoApparition> type, Level level) {
        super(type, level);
        setNoAi(true);
        setNoGravity(true);
        setSilent(true);
        setPermanentlyInvulnerable(true);
        noPhysics = true;
    }

    public void bind(ServerPlayer viewer, int lifetime, double fadeDistance) {
        this.viewer = viewer.getUUID();
        this.lifetime = lifetime;
        this.fadeDistance = fadeDistance;
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_DANCE, -1L);
    }

    /** Listening to her song on the PA (from this panel, which started it at this game time): nodding along, harmless, seen by everyone. */
    public void dance(net.minecraft.core.BlockPos panel, long startedAt) {
        dancePanel = panel.immutable();
        entityData.set(DATA_DANCE, startedAt);
        setFrozen(false);
    }

    public boolean dancing() {
        return entityData.get(DATA_DANCE) >= 0;
    }

    /** How many beats into her song she is (client and server agree, from the game time). */
    public float danceBeat(float partialTick) {
        return MomoDance.beat(level().getGameTime() + partialTick - entityData.get(DATA_DANCE));
    }

    public UUID viewer() {
        return viewer;
    }

    /** Variations (from the encounter director): stays however close you come; gone the moment you look straight at it; looks at
     * this point (or this entity) instead of at you. */
    public boolean stays, shy;
    public net.minecraft.world.phys.Vec3 lookAt;
    public net.minecraft.world.entity.Entity watching;
    private int lookedAt;
    private int lastBeat = -1;

    @Override
    public boolean broadcastToPlayer(ServerPlayer player) {
        return dancing() || player.getUUID().equals(viewer);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel)) return;
        Player p = viewer == null ? null : level().getPlayerByUUID(viewer);
        if (dancePanel != null && !net.lal.backrooms.cassette.Broadcasts.panelPlaying(dancePanel)) {     // the song's over: she's gone
            discard();
            return;
        }
        if (p == null || tickCount > lifetime || !stays && distanceTo(p) < fadeDistance || stays && distanceTo(p) < 2) {
            discard();
            return;
        }
        if (shy && p instanceof ServerPlayer sp && tickCount % 2 == 0) {
            lookedAt = net.lal.backrooms.momo.ai.PlayerObservation.isLookingAt(sp, this, 64) ? lookedAt + 2 : 0;
            if (lookedAt > 6) { discard(); return; }                      // looked at: there's nothing there
        }
        // dancing: her stub wings twitch and a talon taps on the beat, with a soft cluck now and then
        if (dancing() && level() instanceof ServerLevel sl && !net.lal.backrooms.momo.config.MomoConfig.classicSounds(getUUID())) {
            int b = (int) Math.floor(danceBeat(0));
            if (b > lastBeat) {
                lastBeat = b;
                if (b >= 0) {
                    net.lal.backrooms.momo.sound.MomoSoundDirector.playNamed(null, sl, position(), "dance_tap", 0.7f, getRandom());
                    if (b % 2 == 1) net.lal.backrooms.momo.sound.MomoSoundDirector.playNamed(null, sl, position().add(0, 0.8, 0), "dance_wing", 0.7f, getRandom());
                    if (getRandom().nextInt(10) == 0) net.lal.backrooms.momo.sound.MomoSoundDirector.playNamed(null, sl, getEyePosition(), "cluck", 0.5f, getRandom());
                }
            }
        }
        // keep facing the viewer, like she does (or whatever she's watching instead)
        double tx = p.getX(), tz = p.getZ();
        if (watching != null && watching.isAlive()) { tx = watching.getX(); tz = watching.getZ(); }
        else if (lookAt != null) { tx = lookAt.x; tz = lookAt.z; }
        double dx = tx - getX(), dz = tz - getZ();
        float yaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90);
        setYRot(yaw);
        setYHeadRot(yaw);
        yBodyRot = yaw;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        return false;
    }

    @Override
    public void checkDespawn() {}
}
