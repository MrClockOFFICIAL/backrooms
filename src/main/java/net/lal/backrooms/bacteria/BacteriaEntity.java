package net.lal.backrooms.bacteria;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The Bacteria: a glossy black thing almost three blocks tall, a lumpy head-mass on a narrow
 * knot above four wire-thin braided limbs, with a shorter one hanging between. It has one
 * kind and one mind ({@link BacteriaBrain}): it wanders, listens, goes to look, takes you in,
 * hunts, searches, and leaves, and it hears ({@link BacteriaNoise}) more than it sees.
 *
 * <p>It walks everywhere (never teleports) and passes 2-high gaps in a crawl pose. It never
 * saves to disk and leaves once no one is near.
 */
public class BacteriaEntity extends Monster {
    private static final net.minecraft.resources.Identifier CRAWL_SLOW = net.minecraft.resources.Identifier.fromNamespaceAndPath(net.lal.backrooms.BackroomsMod.MOD_ID, "bacteria_crawl");
    public static final EntityDimensions CRAWLING = EntityDimensions.scalable(0.9f, 1.8f).withEyeHeight(1.55f);

    /** Synced for the client's animation: the mood (see {@link BacteriaBrain.Mood}), what it's doing (see {@link BacteriaBrain.Act}), and how long its mouth stays open. */
    private static final EntityDataAccessor<Integer> DATA_MOOD = SynchedEntityData.defineId(BacteriaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ACT = SynchedEntityData.defineId(BacteriaEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_HOWL = SynchedEntityData.defineId(BacteriaEntity.class, EntityDataSerializers.INT);

    /** Made in {@link #registerGoals()}, which the Mob constructor runs before this class's own fields are set. */
    public BacteriaBrain brain;
    /** Client: countdown for the lashing attack animation. */
    public int attackAnimTicks;
    /** Test hook: how many chases it has given up. */
    public int chasesLost;

    public BacteriaEntity(EntityType<? extends BacteriaEntity> type, Level level) {
        super(type, level);
        this.xpReward = 10;
    }

    public static AttributeSupplier.Builder createAttributes() {
        BacteriaConfig cfg = BacteriaConfig.get();
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, cfg.maxHealth)
                .add(Attributes.MOVEMENT_SPEED, cfg.movementSpeed)
                .add(Attributes.ATTACK_DAMAGE, cfg.attackDamage)
                .add(Attributes.FOLLOW_RANGE, cfg.followRange)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.ATTACK_KNOCKBACK, 0.0)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        brain = new BacteriaBrain(this);
        goalSelector.addGoal(1, brain);
    }

    // ------------------------------------------------------------------ synced state

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_MOOD, 0);
        builder.define(DATA_ACT, 0);
        builder.define(DATA_HOWL, 0);
    }

    public BacteriaBrain.Mood mood() {
        return BacteriaBrain.Mood.byId(entityData.get(DATA_MOOD));
    }

    public BacteriaBrain.Act act() {
        return BacteriaBrain.Act.byId(entityData.get(DATA_ACT));
    }

    void setMood(BacteriaBrain.Mood m) {
        entityData.set(DATA_MOOD, m.ordinal());
    }

    void setAct(BacteriaBrain.Act a) {
        entityData.set(DATA_ACT, a.ordinal());
    }

    /** Ticks left of the mouth being open (a hollow growth on the head), for the client. */
    public int howlTicks() {
        return entityData.get(DATA_HOWL);
    }

    void setHowlTicks(int t) {
        entityData.set(DATA_HOWL, t);
    }

    // ------------------------------------------------------------------ crawling

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return pose == Pose.CROUCHING ? CRAWLING : super.getDefaultDimensions(pose);
    }

    public boolean crawling() {
        return hasPose(Pose.CROUCHING);
    }

    /** Drops into the crawl pose, or stands up (only if there is room for it: it never stands inside a ceiling). */
    void setCrawling(boolean c) {
        if (c == crawling()) return;
        if (!c && !level().noCollision(this, getDimensions(Pose.STANDING).makeBoundingBox(position()))) return;
        setPose(c ? Pose.CROUCHING : Pose.STANDING);
        refreshDimensions();
        var speed = getAttribute(Attributes.MOVEMENT_SPEED);
        speed.removeModifier(CRAWL_SLOW);
        if (c) speed.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(CRAWL_SLOW,
                BacteriaConfig.get().crawlSpeedFactor / 0.57 - 1,   // measured: the crouch pose costs about 0.57 of its speed on top, divided out so 0.4 comes out as about 40%
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    /** Test hook: pose it crawling (or not) with no AI running. */
    public void setCrawlingForTest(boolean c) {
        setCrawling(c);
    }

    public boolean canStandHere() {
        return level().noCollision(this, getDimensions(Pose.STANDING).makeBoundingBox(position()));
    }

    // ------------------------------------------------------------------ the mind, from outside

    /** Spawned for a player: it already knows where they are and goes straight for them (the op shortcut). */
    public void hunt(net.minecraft.world.entity.player.Player player) {
        brain.startHunt(player);
    }

    /** Out of sight too long, or whistled off: it gives the chase up and starts searching. */
    public void loseTrack() {
        brain.loseTrack();
    }

    public boolean chasing() {
        return mood() == BacteriaBrain.Mood.HUNT;
    }

    // ------------------------------------------------------------------ boilerplate

    /** Client: smoothed animation amounts (see BacteriaRenderState) and last tick's, for interpolation. */
    public final float[] anim = new float[8], animOld = new float[8];

    private void tickAnim() {
        var m = mood();
        var a = act();
        float[] want = new float[8];
        want[0] = crawling() ? 1 : 0;
        want[1] = m == BacteriaBrain.Mood.LISTEN ? 1 : 0;
        want[2] = m == BacteriaBrain.Mood.NOTICE ? 1 : 0;
        want[3] = a == BacteriaBrain.Act.PAUSE || a == BacteriaBrain.Act.CORNER_WATCH || a == BacteriaBrain.Act.OBSERVE ? 1 : 0;
        want[4] = m == BacteriaBrain.Mood.SEARCH ? 1 : 0;
        want[5] = m == BacteriaBrain.Mood.INVESTIGATE ? 1 : 0;
        want[6] = howlTicks() > 0 ? Math.min(1f, howlTicks() / 6f) : 0;
        // lean toward whichever side is closer to a wall (it hugs corridors)
        float lean = 0;
        double yaw = Math.toRadians(yBodyRot);
        double sx = Math.cos(yaw), sz = Math.sin(yaw);
        boolean left = !level().getBlockState(BlockPos.containing(getX() - sx * 1.4, getY() + 1, getZ() - sz * 1.4)).getCollisionShape(level(), BlockPos.containing(getX() - sx * 1.4, getY() + 1, getZ() - sz * 1.4)).isEmpty();
        boolean right = !level().getBlockState(BlockPos.containing(getX() + sx * 1.4, getY() + 1, getZ() + sz * 1.4)).getCollisionShape(level(), BlockPos.containing(getX() + sx * 1.4, getY() + 1, getZ() + sz * 1.4)).isEmpty();
        if (left != right) lean = left ? -1 : 1;
        want[7] = lean;
        for (int i = 0; i < 8; i++) {
            animOld[i] = anim[i];
            anim[i] += (want[i] - anim[i]) * (i == 2 ? 0.45f : i == 6 ? 0.5f : 0.18f);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) tickAnim();
        if (level().isClientSide() && attackAnimTicks > 0) attackAnimTicks--;
        if (!level().isClientSide() && howlTicks() > 0) setHowlTicks(howlTicks() - 1);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 4) attackAnimTicks = 12;
        else super.handleEntityEvent(id);
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean hit = super.doHurtTarget(level, target);
        if (hit) {
            level.broadcastEntityEvent(this, (byte) 4);
            BacteriaVoice.cue(this, BacteriaVoice.Cue.ATTACK, 1f);
        }
        return hit;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean r = super.hurtServer(level, source, amount);
        if (r) brain.hurtBy(source);
        return r;
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return false;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return null;          // the brain decides when it makes a sound, and which
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return null;          // BacteriaVoice plays it (one voice at a time, its own takes)
    }

    @Override
    protected SoundEvent getDeathSound() {
        return null;
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide()) BacteriaVoice.cue(this, BacteriaVoice.Cue.DEATH, 1f);
        super.die(source);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (!level().isClientSide()) brain.stepSound(pos, state);
    }

    @Override
    public int getMaxHeadXRot() {
        return 30;
    }
}
