package net.lal.backrooms.fisher_mill;

import net.lal.backrooms.momo.MomoEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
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
 * layer of slime, on three legs. It groans: slow, deep and sludgy. Where it can't stand up (a
 * ceiling two blocks high, or you somewhere that low) it crouches right down and comes in after
 * you; under a three-block ceiling it stoops.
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

    /** Crouched, it's under two blocks tall, and a bit slower. */
    public static final EntityDimensions CROUCHED = EntityDimensions.scalable(0.95f, 1.8f).withEyeHeight(1.5f);   // under a block wide: any wider and it plans its way two blocks at a time, and gets caught on stair rails
    private static final net.minecraft.resources.Identifier CROUCH_SLOW =
            net.minecraft.resources.Identifier.fromNamespaceAndPath(net.lal.backrooms.BackroomsMod.MOD_ID, "slime_walker_crouch");

    /** Ticks it takes to climb up out of its blob. */
    public static final int CLIMB = 40;
    private static final net.minecraft.network.syncher.EntityDataAccessor<Integer> DATA_CLIMB =
            net.minecraft.network.syncher.SynchedEntityData.defineId(SlimeWalkerEntity.class, net.minecraft.network.syncher.EntityDataSerializers.INT);

    private BlockPos home;
    private int lostTicks;
    /** Ticks left of trying it crouched, after finding it can't get to you standing up. */
    private int stuckCrouch;
    /** Client: 0 standing tall, 0.5 stooping (under a 3-high ceiling), 1 crouched; eased, and last tick's for smoothing. */
    public float crouchAnim, crouchAnimO;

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
                .add(Attributes.MOVEMENT_SPEED, 0.30)             // Momo: 0.32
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

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CLIMB, 0);
    }

    /** It starts under the floor and pulls itself up out of its blob; it can't do anything else until it's up. */
    public void climbOut() {
        entityData.set(DATA_CLIMB, CLIMB);
    }

    public boolean isClimbingOut() {
        return entityData.get(DATA_CLIMB) > 0;
    }

    /** 0 to 1: how far up out of its blob it is. */
    public float emerged(float partialTick) {
        int n = entityData.get(DATA_CLIMB);
        return n == 0 ? 1 : Math.clamp((CLIMB - n + partialTick) / CLIMB, 0, 1);
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isClimbingOut();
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
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return pose == Pose.CROUCHING ? CROUCHED : super.getDefaultDimensions(pose);
    }

    /** Blocks of open space above {@code pos} (counting up to 4). */
    public static int headroom(Level level, BlockPos pos) {
        for (int y = 0; y < 4; y++)
            if (!level.getBlockState(pos.above(y)).getCollisionShape(level, pos.above(y)).isEmpty()) return y;
        return 4;
    }

    /** Headroom here, and one step ahead the way it's going (so it ducks before it gets there). */
    private int headroomHereAndAhead() {
        BlockPos here = blockPosition();
        net.minecraft.world.phys.Vec3 dir = getDeltaMovement().horizontalDistanceSqr() > 1e-4 ? getDeltaMovement() : getLookAngle();
        BlockPos ahead = BlockPos.containing(getX() + Math.signum(dir.x) * 0.9, getY() + 0.1, getZ() + Math.signum(dir.z) * 0.9);
        return Math.min(headroom(level(), here), headroom(level(), ahead));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && isClimbingOut()) entityData.set(DATA_CLIMB, entityData.get(DATA_CLIMB) - 1);
        if (level().isClientSide()) {
            crouchAnimO = crouchAnim;
            float want = hasPose(Pose.CROUCHING) ? 1 : headroomHereAndAhead() < 4 ? 0.5f : 0;
            crouchAnim += Math.max(-0.12f, Math.min(0.12f, want - crouchAnim));
        }
    }

    /**
     * Crouches when the ceiling's low (two blocks or less here or just ahead), when the one it's
     * after is somewhere that low, or when it can't find a way to them standing up; stands back up
     * once there's room.
     */
    private void crouchOrStand(ServerLevel level, LivingEntity t) {
        boolean crouched = hasPose(Pose.CROUCHING);
        if (stuckCrouch > 0) stuckCrouch--;
        if (!crouched && t != null && tickCount % 20 == 0) {
            var path = getNavigation().createPath(t, 0);
            if ((path == null || !path.canReach()) && distanceToSqr(t) > 4) stuckCrouch = 100;
        }
        boolean want = headroomHereAndAhead() < 3 || stuckCrouch > 0
                || t != null && distanceToSqr(t) < 24 * 24 && headroom(level, t.blockPosition()) < 3;
        if (want && !crouched) setCrouched(true);
        else if (!want && crouched && level.noCollision(this, getDimensions(Pose.STANDING).makeBoundingBox(position()))) setCrouched(false);
    }

    private void setCrouched(boolean c) {
        setPose(c ? Pose.CROUCHING : Pose.STANDING);
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (c) speed.addOrUpdateTransientModifier(new AttributeModifier(CROUCH_SLOW, -0.15, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        else speed.removeModifier(CROUCH_SLOW);
        getNavigation().stop();                    // and find the way again at its new height
    }

    public boolean isCrouched() {
        return hasPose(Pose.CROUCHING);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        LivingEntity t = getTarget();
        crouchOrStand(level, t);
        boolean onYou = t != null && t.isAlive() && !(t instanceof Player p && (p.isSpectator() || p.isCreative()))
                && distanceToSqr(t) < 40 * 40 && hasLineOfSight(t);
        lostTicks = onYou ? 0 : lostTicks + 1;
        if (lostTicks >= GIVE_UP) meltDown(level);
    }

    /** It's lost you: it sinks back into a blob, here. */
    public void meltDown(ServerLevel level) {
        SlimeBlobEntity blob = MomoEntities.SLIME_BLOB.create(level, EntitySpawnReason.EVENT);
        if (blob == null) return;
        FisherMills mills = FisherMills.get(level);
        boolean upstairs = mills.origin(home()) != null && !mills.inBasement(getX(), getY(), getZ());
        if (upstairs) blob.snapTo(home().getX() + 0.5, home().getY(), home().getZ() + 0.5, getYRot(), 0);       // it followed you up the tower: the blobs stay in the mud
        else blob.snapTo(getX(), getY(), getZ(), getYRot(), 0);
        blob.setHome(home());
        blob.startGrowing(MELT);
        level.addFreshEntity(blob);
        level.playSound(null, blockPosition(), BlobSounds.MELT, SoundSource.HOSTILE, 1.2f, 0.9f);
        level.sendParticles(SlimeBlobEntity.BITS, getX(), getY() + 1.5, getZ(), 50, 0.5, 1.2, 0.5, 0.05);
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
            level.sendParticles(SlimeBlobEntity.BITS, getX(), getY() + 1.5, getZ(), 80, 0.6, 1.4, 0.6, 0.1);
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
