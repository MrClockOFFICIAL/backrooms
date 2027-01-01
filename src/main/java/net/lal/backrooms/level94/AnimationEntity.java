package net.lal.backrooms.level94;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * The Animations: what walks Motion's hills and streets at night. Tall, thin, sea-green figures with a square head and
 * nothing on it, no eyes and no mouth, and arms and legs that run out to points. No two are quite the same height or shade.
 *
 * <p>They glide about, silent but for a giggle now and then. One that sees you doesn't come at once: it stands where it is and
 * stares. Then it comes a little closer, and stares again. After the third time it shrieks and runs at you, and hits hard.
 * Go right up to one, or hurt it, and it doesn't wait. It ducks to follow you through a door. At sunrise they're gone.
 */
public class AnimationEntity extends Monster {
    /** How many different ones there are (height, reach, tilt of the head, shade). */
    public static final int VARIANTS = 60;
    /** How far off it can notice you, how many times it stops to stare, and how near it comes for each. */
    public static final double SEES = 48;
    public static final int STARES = 3;
    private static final double[] NEAR = {99, 17, 9};
    /** Nearer than this and it stops waiting. */
    private static final double TOO_NEAR = 5;
    private static final int LOST = 300;
    private static final EntityDimensions DUCKED = EntityDimensions.scalable(0.7f, 1.9f).withEyeHeight(1.45f);
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(AnimationEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_CHASING = SynchedEntityData.defineId(AnimationEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_FROZEN = SynchedEntityData.defineId(AnimationEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_WATCHING = SynchedEntityData.defineId(AnimationEntity.class, EntityDataSerializers.BOOLEAN);
    private LivingEntity lastTarget;
    private int frozenTicks, stare, unseen, stuckDuck;
    /** Client: ducked and chasing, eased, with last tick's for smoothing. */
    /** Client, for pictures only: 1 holds it running, 2 ducked. */
    public int debugPose;
    /** Tests: let them stand about by day, for a picture. */
    public static boolean stayByDay;
    public float duck, duckO, rush, rushO, stareAnim, stareAnimO;

    public AnimationEntity(EntityType<? extends AnimationEntity> type, Level level) {
        super(type, level);
        xpReward = 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 30)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.ATTACK_KNOCKBACK, 1.2)
                .add(Attributes.FOLLOW_RANGE, 56)
                .add(Attributes.STEP_HEIGHT, 1.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_VARIANT, 0);
        b.define(DATA_CHASING, false);
        b.define(DATA_FROZEN, false);
        b.define(DATA_WATCHING, false);
    }

    public int getVariant() {
        return entityData.get(DATA_VARIANT);
    }

    public void setVariant(int v) {
        entityData.set(DATA_VARIANT, Math.floorMod(v, VARIANTS));
    }

    /** The Tin Whistle: stuck on one frame for a while, not moving, not chasing. */
    public void freeze(int ticks) {
        frozenTicks = Math.max(frozenTicks, ticks);
        stare = STARES - 1;                                                    // after it, one last stare
        setNoAi(true);
        setTarget(null);
        getNavigation().stop();
        setDeltaMovement(0, getDeltaMovement().y, 0);
        entityData.set(DATA_FROZEN, true);
    }

    public boolean isFrozen() {
        return entityData.get(DATA_FROZEN);
    }

    public boolean isChasing() {
        return entityData.get(DATA_CHASING);
    }

    /** Standing still, staring at someone. */
    public boolean isWatching() {
        return entityData.get(DATA_WATCHING);
    }

    /** How many times it has stopped to stare so far (tests). */
    public int stares() {
        return stare;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.75, true));             // flat out, once it's done staring
        goalSelector.addGoal(3, new StalkGoal());
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    /** Stare; come closer; stare; come closer; stare; and then it runs. */
    private final class StalkGoal extends Goal {
        private Player prey;
        private int left, lost, path;
        private boolean closing;

        StalkGoal() {
            setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        private boolean fair(Player p) {
            return p != null && p.isAlive() && !p.isCreative() && !p.isSpectator() && p.level() == level() && distanceToSqr(p) < (SEES + 8) * (SEES + 8);
        }

        @Override
        public boolean canUse() {
            if (getTarget() != null || !(level() instanceof ServerLevel server)) return false;
            Player best = null;
            for (Player p : server.players())
                if (fair(p) && distanceToSqr(p) < SEES * SEES && (best == null || distanceToSqr(p) < distanceToSqr(best)) && hasLineOfSight(p)) best = p;
            prey = best;
            return best != null;
        }

        @Override
        public boolean canContinueToUse() {
            return getTarget() == null && fair(prey) && lost < LOST;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            lost = 0;
            stop(true);
        }

        /** Stand and stare: the first time longest. */
        private void stop(boolean first) {
            closing = false;
            left = first && stare == 0 ? 200 + random.nextInt(120) : 100 + random.nextInt(80);
            getNavigation().stop();
        }

        @Override
        public void stop() {
            if (getTarget() == null) stare = 0;                              // it lost you: all over again, next time
            entityData.set(DATA_WATCHING, false);
            getNavigation().stop();
        }

        @Override
        public void tick() {
            getLookControl().setLookAt(prey, 30, 30);
            boolean seen = hasLineOfSight(prey);
            lost = seen ? 0 : lost + 1;
            double d = distanceTo(prey);
            if (seen && d < TOO_NEAR) {
                setTarget(prey);
                return;
            }
            entityData.set(DATA_WATCHING, !closing);
            if (!closing) {
                yBodyRot = yHeadRot;                                           // square on to you
                if (--left > 0) return;
                if (++stare >= STARES) {
                    setTarget(prey);
                    return;
                }
                closing = true;
                left = 300;
                path = 0;
            }
            if (seen && d <= NEAR[Math.min(stare, STARES - 1)] || --left <= 0) stop(false);
            else if (--path <= 0) {
                path = 10;
                getNavigation().moveTo(prey, 0.9);
            }
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return pose == Pose.CROUCHING ? DUCKED : super.getDefaultDimensions(pose);
    }

    /** It ducks under anything lower than itself, and to follow someone who's gone in where it can't stand. */
    private void duckOrStand(ServerLevel level) {
        LivingEntity t = getTarget();
        boolean ducked = hasPose(Pose.CROUCHING);
        if (stuckDuck > 0) stuckDuck--;
        if (!ducked && t != null && tickCount % 20 == 0) {
            var path = getNavigation().createPath(t, 0);
            if ((path == null || !path.canReach()) && distanceToSqr(t) > 4) stuckDuck = 100;
        }
        Vec3 dir = getDeltaMovement().horizontalDistanceSqr() > 1e-4 ? getDeltaMovement() : getLookAngle();
        BlockPos ahead = BlockPos.containing(getX() + Math.signum(dir.x) * 0.9, getY() + 0.1, getZ() + Math.signum(dir.z) * 0.9);
        boolean want = stuckDuck > 0 || room(blockPosition()) < 3 || room(ahead) == 2;
        if (want == ducked || !want && !level.noCollision(this, getDimensions(Pose.STANDING).makeBoundingBox(position()))) return;
        setPose(want ? Pose.CROUCHING : Pose.STANDING);
        getNavigation().stop();                                                // and find the way again at its new height
    }

    private int room(BlockPos at) {
        for (int y = 0; y < 3; y++) if (!level().getBlockState(at.above(y)).getCollisionShape(level(), at.above(y)).isEmpty()) return y;
        return 3;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        duckOrStand(level);
        LivingEntity t = getTarget();
        if (t == null) {
            unseen = 0;
            return;
        }
        unseen = hasLineOfSight(t) ? 0 : unseen + 1;
        if (!t.isAlive() || unseen > LOST || distanceTo(t) > SEES + 8 || t instanceof Player p && (p.isCreative() || p.isSpectator())) {
            setTarget(null);
            stare = 0;
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hit = super.hurtServer(level, source, amount);
        if (hit && !isNoAi() && source.getEntity() instanceof Player p && !p.isCreative()) setTarget(p);        // that's the end of waiting
        return hit;
    }

    private static float ease(float now, float to, float step) {
        return now + Math.max(-step, Math.min(step, to - now));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            duckO = duck;
            rushO = rush;
            stareAnimO = stareAnim;
            if (!isFrozen()) {
                duck = ease(duck, hasPose(Pose.CROUCHING) || debugPose == 2 ? 1 : 0, 0.12f);
                rush = ease(rush, isChasing() || debugPose == 1 ? 1 : 0, 0.1f);
                stareAnim = ease(stareAnim, isWatching() ? 1 : 0, 0.02f);
            }
        }
        if (level() instanceof ServerLevel server) {
            if (frozenTicks > 0 && --frozenTicks == 0) {
                setNoAi(false);
                entityData.set(DATA_FROZEN, false);
            }
            LivingEntity t = getTarget();
            boolean chasing = t != null && t.isAlive();
            entityData.set(DATA_CHASING, chasing);
            if (chasing || isFrozen()) entityData.set(DATA_WATCHING, false);
            if (chasing && t != lastTarget) playSound(Level94Sounds.ANIMATION_SHRIEK, 1.6f, 0.9f + random.nextFloat() * 0.2f);   // spotted you
            lastTarget = t;
            if (server.dimension() == Level94.KEY && !Level94.isNight(server) && tickCount > 20 && !stayByDay) fadeAway();
        }
    }

    /** Gone in a puff, like the end of a reel. */
    public void fadeAway() {
        if (net.lal.backrooms.facility.CellEntity.kept(this)) return;
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.POOF, getX(), getY() + 1, getZ(), 16, 0.3, 0.6, 0.3, 0.02);
            server.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 1, getZ(), 10, 0.3, 0.6, 0.3, 0.01);
        }
        discard();
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean hit = super.doHurtTarget(level, target);
        if (hit && target instanceof LivingEntity le) {
            le.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1, false, false));
            playSound(Level94Sounds.HONK, 1.0f, 0.7f + random.nextFloat() * 0.4f);       // a cartoon wallop
        }
        return hit;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isWatching() ? null : Level94Sounds.ANIMATION_GIGGLE;           // nothing at all, while it stares
    }

    @Override
    public int getAmbientSoundInterval() {
        return isChasing() ? 60 : 160;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return Level94Sounds.ANIMATION_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return Level94Sounds.ANIMATION_SHRIEK;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        // not a sound
    }

    @Override
    public boolean removeWhenFarAway(double dist) {
        return true;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("Variant", getVariant());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        setVariant(in.getIntOr("Variant", 0));
    }

    @Override
    public SoundSource getSoundSource() {
        return SoundSource.HOSTILE;
    }
}
