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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The Animations: what walks Level 94's streets at night. Old cartoon figures come loose from their
 * film, all rubber-hose arms, white gloves, big shoes and a fixed painted grin, moving in jerky
 * stop-motion. They amble about and giggle, harmless enough while they haven't seen you; but if one
 * spots you, it shrieks and comes at you flat out, arms flailing, and hits hard. At sunrise they're gone.
 */
public class AnimationEntity extends Monster {
    public static final int VARIANTS = 3;
    /** Textures: the three Animations, then the Animated King's (variant 3, never spawned as a wanderer). */
    public static final int TEXTURES = 4;
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(AnimationEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_CHASING = SynchedEntityData.defineId(AnimationEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_FROZEN = SynchedEntityData.defineId(AnimationEntity.class, EntityDataSerializers.BOOLEAN);
    private LivingEntity lastTarget;
    private int frozenTicks;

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
                .add(Attributes.FOLLOW_RANGE, 28)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.4);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_VARIANT, 0);
        b.define(DATA_CHASING, false);
        b.define(DATA_FROZEN, false);
    }

    public int getVariant() {
        return entityData.get(DATA_VARIANT);
    }

    public void setVariant(int v) {
        entityData.set(DATA_VARIANT, Math.floorMod(v, TEXTURES));
    }

    /** The Tin Whistle: stuck on one frame for a while, not moving, not chasing. */
    public void freeze(int ticks) {
        frozenTicks = Math.max(frozenTicks, ticks);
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

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.75, true));             // flat out, once it's seen you
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        // only once it has actually seen you (line of sight)
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 5, true, false, null));
    }

    @Override
    public void tick() {
        super.tick();
        if (level() instanceof ServerLevel server) {
            if (frozenTicks > 0 && --frozenTicks == 0) {
                setNoAi(false);
                entityData.set(DATA_FROZEN, false);
            }
            LivingEntity t = getTarget();
            boolean chasing = t != null && t.isAlive();
            entityData.set(DATA_CHASING, chasing);
            if (chasing && t != lastTarget) playSound(Level94Sounds.ANIMATION_SHRIEK, 1.6f, 0.9f + random.nextFloat() * 0.2f);   // spotted you
            lastTarget = t;
            if (server.dimension() == Level94.KEY && !Level94.isNight(server) && tickCount > 20) fadeAway();
        }
    }

    /** Gone in a puff, like the end of a reel. */
    public void fadeAway() {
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
        return Level94Sounds.ANIMATION_GIGGLE;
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
        playSound(Level94Sounds.ANIMATION_STEP, 0.4f, 1.0f + random.nextFloat() * 0.3f);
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
