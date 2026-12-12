package net.lal.backrooms.lattice;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Oosna: half a man and half something else, caged in his den deep in the Lattice. He is a neutral presence: tall, thin, grinning, two
 * long tentacles from his back. There is exactly one per world (OosnaDen places him when the den is built).
 *
 * States (all harmless): IDLE (he stands, sways, tilts his head); NOTICE (a player within the notice range: he stops, turns and watches,
 * his tentacles drift towards them and stop at the bars, his belly glows brighter the nearer they come, the lights stutter); CALM (they
 * leave, he goes back to idle). Struck, he flinches and is healed back; he never dies and never retaliates. Right-click: a twitch and a
 * sound only. Aggression and release are config hooks, off by default (OosnaConfig, OosnaStrikeGoal).
 */
public class OosnaEntity extends Mob {
    private static final EntityDataAccessor<Integer> DATA_WATCH = SynchedEntityData.defineId(OosnaEntity.class, EntityDataSerializers.INT);      // the player entity id he is watching, or -1
    private static final EntityDataAccessor<Integer> DATA_GLOW = SynchedEntityData.defineId(OosnaEntity.class, EntityDataSerializers.INT);       // the belly's glow, 0 to 100
    private static final EntityDataAccessor<Integer> DATA_TWITCH = SynchedEntityData.defineId(OosnaEntity.class, EntityDataSerializers.INT);     // ticks left of a tentacle twitch
    private static final EntityDataAccessor<Integer> DATA_GAIT = SynchedEntityData.defineId(OosnaEntity.class, EntityDataSerializers.INT);       // 0 still, 1 walking, 2 running
    private static final EntityDataAccessor<Integer> DATA_RETRACT = SynchedEntityData.defineId(OosnaEntity.class, EntityDataSerializers.INT);    // 0..100: tentacles drawn into his back
    private static final EntityDataAccessor<Integer> DATA_GRAB = SynchedEntityData.defineId(OosnaEntity.class, EntityDataSerializers.INT);       // entity id held in a tentacle, or -1
    private static final EntityDataAccessor<Integer> DATA_LASH = SynchedEntityData.defineId(OosnaEntity.class, EntityDataSerializers.INT);        // entity id the tentacle is reaching for or holds, or -1
    private static final EntityDataAccessor<Integer> DATA_LASH_SIDE = SynchedEntityData.defineId(OosnaEntity.class, EntityDataSerializers.INT);   // which tentacle: 0 his right, 1 his left
    private static final EntityDataAccessor<Integer> DATA_TIP = SynchedEntityData.defineId(OosnaEntity.class, EntityDataSerializers.INT);         // how far the tentacle's tip is from his shoulder, in centimetres
    private static final EntityDataAccessor<Integer> DATA_FLINCH = SynchedEntityData.defineId(OosnaEntity.class, EntityDataSerializers.INT);     // ticks left of a flinch
    /** Test hook: hold him in one state (no noticing, no calming). */
    public boolean hold;
    /** Raising hell in the overworld after coming through the Clock RDD: hunts any player in range, breaks what he can, fires and lightning (OosnaRaid). */
    public boolean rampage;
    /** The Clock RDD is open: make for this spot (set every half second by ClockRdd; the brain follows it while ringTicks last). */
    public net.minecraft.world.phys.Vec3 ringTarget;
    public int ringTicks;
    /** His brain once the cage is broken (OosnaBrain): the phase (0 caged ... 4 out), the climb's step, the grab, the wander. */
    public int phase, climbStep, grabTicks, grabCool, wanderTicks;
    public float struggle;
    /** The tentacle in flight [ANSWER 11 Dec: it must really reach you, and may not pass through blocks]: whom it reaches for, which side, how far out (blocks), and 0 extending / 1 coming back empty. */
    public net.minecraft.world.entity.LivingEntity lashTarget;
    public int lashSide, lashPhase;
    public double lashDist;
    /** Smoothed tip distance (blocks) for drawing, on both sides. */
    public float tipS, tipSO;
    public boolean lastJump, crawling, hunting;
    public net.minecraft.world.entity.LivingEntity grabbed;
    public net.minecraft.world.phys.Vec3 wanderTo;
    private int noticeCooldown, rivalCooldown;
    /** 0 to 1: how far his tentacles have drifted towards the player he watches (smoothed, on both sides, for drawing). */
    public float reach, reachO;
    /** 0 to 1: how far his tentacles are drawn into his back, smoothed (the synced value is the target). */
    public float retractS, retractSO;

    public OosnaEntity(EntityType<? extends OosnaEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 100)
                .add(Attributes.MOVEMENT_SPEED, 0.3)                          // pace goes with the square of (attribute x navigation speed) here; see OosnaBrain.RUN (about 6 blocks/s)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)                  // nothing pushes or pulls him out of the cage
                .add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_WATCH, -1);
        b.define(DATA_GLOW, 0);
        b.define(DATA_TWITCH, 0);
        b.define(DATA_FLINCH, 0);
        b.define(DATA_GAIT, 0);
        b.define(DATA_RETRACT, 0);
        b.define(DATA_GRAB, -1);
        b.define(DATA_LASH, -1);
        b.define(DATA_LASH_SIDE, 0);
        b.define(DATA_TIP, 0);
    }

    @Override
    protected void registerGoals() {
        // no goals: he stays where he is. The aggression hook is only added when the author switches it on.
        if (OosnaConfig.get().oosnaAggressive) goalSelector.addGoal(1, new OosnaStrikeGoal(this));

    }

    public int watching() {
        return entityData.get(DATA_WATCH);
    }

    /** 0 to 1: how brightly his belly glows. */
    public float glow() {
        return entityData.get(DATA_GLOW) / 100f;
    }

    public int twitchTicks() {
        return entityData.get(DATA_TWITCH);
    }

    public int retract() {
        return entityData.get(DATA_RETRACT);
    }

    public void setRetract(int v) {
        if (entityData.get(DATA_RETRACT) != v) entityData.set(DATA_RETRACT, v);
    }

    public int grabId() {
        return entityData.get(DATA_GRAB);
    }

    public void setGrabId(int id) {
        entityData.set(DATA_GRAB, id);
    }

    public int lashId() {
        return entityData.get(DATA_LASH);
    }

    public int lashSideSynced() {
        return entityData.get(DATA_LASH_SIDE);
    }

    public int tipCm() {
        return entityData.get(DATA_TIP);
    }

    /** Server: keep the three synced lash values in step with the fields the brain drives. */
    public void syncLash() {
        int id = lashTarget == null ? -1 : lashTarget.getId();
        if (entityData.get(DATA_LASH) != id) entityData.set(DATA_LASH, id);
        if (entityData.get(DATA_LASH_SIDE) != lashSide) entityData.set(DATA_LASH_SIDE, lashSide);
        int cm = (int) Math.round(lashDist * 100);
        if (entityData.get(DATA_TIP) != cm) entityData.set(DATA_TIP, cm);
    }

    /** Where a tentacle comes over his shoulder: out to its side, a little forward, high. The server and the renderer both use this one formula. */
    public static net.minecraft.world.phys.Vec3 shoulderOffset(float bodyYawDeg, int side) {
        double b = Math.toRadians(bodyYawDeg);
        double fx = -Math.sin(b), fz = Math.cos(b);                         // forward
        double rx = -Math.cos(b), rz = -Math.sin(b);                        // his right
        double sgn = side == 0 ? 1 : -1;
        return new net.minecraft.world.phys.Vec3(rx * 0.55 * sgn + fx * 0.15, 2.3, rz * 0.55 * sgn + fz * 0.15);
    }

    public net.minecraft.world.phys.Vec3 shoulder(int side) {
        return position().add(shoulderOffset(yBodyRot, side));
    }

    /** Which tentacle is nearer to a point: 0 right, 1 left. */
    public int sideOf(net.minecraft.world.phys.Vec3 p) {
        double b = Math.toRadians(yBodyRot);
        return (p.x - getX()) * -Math.cos(b) + (p.z - getZ()) * -Math.sin(b) >= 0 ? 0 : 1;
    }

    public void flinch() {
        entityData.set(DATA_FLINCH, 10);
        play(Oosna.FLINCH, 0.9f, 0.8f);
    }

    /** Out of the cage he still turns to look at, and glows for, whoever is near. */
    public void setWatchFromBrain(Player near) {
        int w = near == null ? -1 : near.getId();
        if (entityData.get(DATA_WATCH) != w) entityData.set(DATA_WATCH, w);
        if (near != null) getLookControl().setLookAt(near, 30f, 30f);
    }

    @Override
    protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("Phase", phase);
        out.putInt("Rampage", rampage ? 1 : 0);
    }

    @Override
    protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) {
        super.readAdditionalSaveData(in);
        phase = in.getIntOr("Phase", 0);
        rampage = in.getIntOr("Rampage", 0) == 1;
    }

    /** 0 still, 1 walking, 2 running, 3 crawling, 4 climbing (synced, for the animations). */
    public int gait() {
        return entityData.get(DATA_GAIT);
    }

    public void setGait(int g) {
        if (entityData.get(DATA_GAIT) != g) entityData.set(DATA_GAIT, g);
    }

    public int flinchTicks() {
        return entityData.get(DATA_FLINCH);
    }

    public void twitch() {
        entityData.set(DATA_TWITCH, 14);
    }

    /** Test hook: show a gait (1 walking, 2 running, 0 still) without moving. */
    public void testGait(int g) {
        hold = true;
        setGait(g);
    }

    /** Test hook: show a given state. */
    public void testState(int watchId, int glow100) {
        hold = true;
        entityData.set(DATA_WATCH, watchId);
        entityData.set(DATA_GLOW, glow100);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean byEntity = source.getEntity() != null;
        if (!byEntity) return false;                                        // no fall, fire or void: only a player's blows reach him
        entityData.set(DATA_FLINCH, 10);
        play(Oosna.FLINCH, 0.9f, 0.9f + random.nextFloat() * 0.2f);
        if (getHealth() - amount <= 1f) {                                   // he cannot die: healed back
            setHealth(getMaxHealth());
            return false;
        }
        return super.hurtServer(level, source, amount);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        // HOOK for later dialogue, trades or quests: right-clicking him is harmless and shows only a reaction.
        if (!level().isClientSide()) {
            twitch();
            entityData.set(DATA_WATCH, player.getId());
            play(Oosna.TWITCH, 0.6f, 1f);
        }
        return InteractionResult.SUCCESS;
    }

    private void play(SoundEvent e, float vol, float pitch) {
        level().playSound(null, getX(), getY() + 1.5, getZ(), e, SoundSource.NEUTRAL, vol, pitch);
    }

    @Override
    public void tick() {
        super.tick();
        reachO = reach;
        retractSO = retractS;
        tipSO = tipS;
        tipS += (entityData.get(DATA_TIP) / 100f - tipS) * 0.6f;
        retractS += (entityData.get(DATA_RETRACT) / 100f - retractS) * 0.15f;
        reach += ((entityData.get(DATA_WATCH) >= 0 ? 1f : 0f) - reach) * 0.04f;
        if (!(level() instanceof ServerLevel L)) return;
        if (entityData.get(DATA_TWITCH) > 0) entityData.set(DATA_TWITCH, entityData.get(DATA_TWITCH) - 1);
        if (entityData.get(DATA_FLINCH) > 0) entityData.set(DATA_FLINCH, entityData.get(DATA_FLINCH) - 1);
        if (noticeCooldown > 0) noticeCooldown--;
        OosnaConfig c = OosnaConfig.get();
        if (c.healBack && getHealth() < getMaxHealth() && tickCount % 20 == 0) heal((float) c.healPerSecond);
        if (hold) return;
        if (OosnaConfig.get().oosnaReleased && phase == OosnaBrain.CAGED) phase = OosnaBrain.BREAKING;
        if (phase == OosnaBrain.CAGED && tickCount % 20 == 5 && OosnaDen.cageBroken(L)) {      // [ANSWER 9 Dec] any bar or the door broken, opened or removed
            phase = OosnaBrain.BREAKING;
            play(Oosna.TWITCH, 1.0f, 0.5f);
        }
        if (phase != OosnaBrain.CAGED) {
            OosnaBrain.tick(this, L);
            syncLash();
            if (grabbed == null && entityData.get(DATA_GRAB) != -1) setGrabId(-1);
            return;
        }

        // his rival: if Momo is near he forgets everyone else, turns to her and lashes out through the bars
        net.lal.backrooms.momo.MomoEntity rival = null;
        for (net.lal.backrooms.momo.MomoEntity m : L.getEntitiesOfClass(net.lal.backrooms.momo.MomoEntity.class, getBoundingBox().inflate(c.noticeRange * 2)))
            if (m.isAlive() && (rival == null || m.distanceToSqr(this) < rival.distanceToSqr(this))) rival = m;
        if (rival != null) {
            entityData.set(DATA_WATCH, rival.getId());
            if (entityData.get(DATA_GLOW) < 100) entityData.set(DATA_GLOW, Math.min(100, entityData.get(DATA_GLOW) + 6));
            getLookControl().setLookAt(rival, 30f, 30f);
            if (rivalCooldown > 0) rivalCooldown--;
            else if (distanceTo(rival) <= c.rivalRange) {
                rival.hurtServer(L, damageSources().mobAttack(this), (float) c.rivalDamage);
                twitch();
                play(Oosna.TWITCH, 0.8f, 0.7f);
                rivalCooldown = c.rivalCooldown;
            }
            return;
        }
        Player near = L.getNearestPlayer(this, c.noticeRange);
        if (near != null && (near.isSpectator() || !near.isAlive())) near = null;
        int watch = near == null ? -1 : near.getId();
        if (watch != entityData.get(DATA_WATCH)) {
            if (watch >= 0 && noticeCooldown == 0) {                       // he has just noticed someone
                play(Oosna.NOTICE, 0.7f, 1f);
                noticeCooldown = 160;
            }
            entityData.set(DATA_WATCH, watch);
        }
        int glow = entityData.get(DATA_GLOW);
        int want = near == null ? 0 : (int) Math.round(100 * Math.max(0, 1 - near.distanceTo(this) / c.noticeRange));
        if (want > glow) glow = Math.min(want, glow + 4);
        else if (want < glow) glow = Math.max(want, glow - 2);
        if (glow != entityData.get(DATA_GLOW)) entityData.set(DATA_GLOW, glow);
        if (near != null) getLookControl().setLookAt(near, 30f, 30f);

        // his own sounds: a slow breath, a hum a little off the wind's pitch, the bars when a tentacle leans on them
        if (tickCount % 140 == 20 && L.getNearestPlayer(this, 24) != null) play(Oosna.BREATH, 0.5f, 0.9f + random.nextFloat() * 0.2f);
        if (tickCount % 440 == 200 && L.getNearestPlayer(this, 24) != null) play(Oosna.HUM, 0.4f, 1f);
        if (near != null && tickCount % 90 == 0 && random.nextInt(2) == 0) play(Oosna.BARS, 0.5f, 0.8f + random.nextFloat() * 0.3f);
    }
}
