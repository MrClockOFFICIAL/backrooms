package net.lal.backrooms.mill;

import net.lal.backrooms.momo.MomoEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The thing inside the blob: about four blocks tall, faceless, coated head to toe in layer on
 * layer of slime, on three legs. It groans: slow, deep and sludgy.
 * Slower than Momo and weaker (60 health, 2.5 hearts a hit), but it doesn't give up easily.
 * Get away from it (out of sight, or 40 blocks off) for two minutes and it gives up and melts
 * back down into a blob where it stands. Kill it and a new blob slowly grows back where the
 * first one was.
 */
public class SlimeWalkerEntity extends Monster {
    /** Two minutes without you, and it melts. */
    public static final int GIVE_UP = 2400;
    /** How quickly it melts back into a blob. */
    public static final int MELT = 100;

    private BlockPos home;
    private int lostTicks;

    /** Test hooks: how many have melted, and been killed. */
    public static volatile int melted, killed;

    public SlimeWalkerEntity(EntityType<? extends SlimeWalkerEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        this.xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 60)                   // Momo: 150
                .add(Attributes.MOVEMENT_SPEED, 0.22)             // Momo: 0.32
                .add(Attributes.ATTACK_DAMAGE, 5)                 // Momo: 8
                .add(Attributes.FOLLOW_RANGE, 40)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public void setHome(BlockPos home) {
        this.home = home;
    }

    public BlockPos home() {
        return home != null ? home : blockPosition();
    }

    public int lostTicks() {
        return lostTicks;
    }

    /** Test hook: pretend it's been looking for you this long. */
    public void setLostTicks(int t) {
        lostTicks = t;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        LivingEntity t = getTarget();
        boolean onYou = t != null && t.isAlive() && !(t instanceof Player p && (p.isSpectator() || p.isCreative()))
                && distanceToSqr(t) < 40 * 40 && hasLineOfSight(t);
        lostTicks = onYou ? 0 : lostTicks + 1;
        if (lostTicks >= GIVE_UP) meltDown(level);
    }

    /** It's lost you: it sinks back into a blob, here. */
    public void meltDown(ServerLevel level) {
        SlimeBlobEntity blob = MomoEntities.SLIME_BLOB.create(level, EntitySpawnReason.EVENT);
        if (blob == null) return;
        blob.snapTo(getX(), getY(), getZ(), getYRot(), 0);
        blob.setHome(home());
        blob.startGrowing(MELT);
        level.addFreshEntity(blob);
        level.playSound(null, blockPosition(), BlobSounds.MELT, SoundSource.HOSTILE, 1.2f, 0.9f);
        level.sendParticles(ParticleTypes.ITEM_SLIME, getX(), getY() + 1.5, getZ(), 50, 0.5, 1.2, 0.5, 0.05);
        melted++;
        discard();
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel level) {
            // a new one, back where the first one was, a little at a time
            SlimeBlobEntity blob = MomoEntities.SLIME_BLOB.create(level, EntitySpawnReason.EVENT);
            if (blob != null) {
                BlockPos h = home();
                blob.snapTo(h.getX() + 0.5, h.getY(), h.getZ() + 0.5, random.nextFloat() * 360, 0);
                blob.setHome(h);
                blob.startGrowing(SlimeBlobEntity.REGROW);
                level.addFreshEntity(blob);
            }
            level.sendParticles(ParticleTypes.ITEM_SLIME, getX(), getY() + 1.5, getZ(), 80, 0.6, 1.4, 0.6, 0.1);
            killed++;
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return BlobSounds.WALKER_AMBIENT;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;            // long, slow groans, with a while between them
    }

    @Override
    public float getVoicePitch() {
        return 0.82f + random.nextFloat() * 0.12f;        // always deep
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return BlobSounds.WALKER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return BlobSounds.WALKER_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(BlobSounds.WALKER_STEP, 0.7f, 0.8f + random.nextFloat() * 0.3f);
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {
        super.addAdditionalSaveData(out);
        BlockPos h = home();
        out.putInt("HomeX", h.getX());
        out.putInt("HomeY", h.getY());
        out.putInt("HomeZ", h.getZ());
        out.putInt("Lost", lostTicks);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {
        super.readAdditionalSaveData(in);
        home = new BlockPos(in.getIntOr("HomeX", blockPosition().getX()), in.getIntOr("HomeY", blockPosition().getY()), in.getIntOr("HomeZ", blockPosition().getZ()));
        lostTicks = in.getIntOr("Lost", 0);
    }
}
