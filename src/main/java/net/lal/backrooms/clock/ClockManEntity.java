package net.lal.backrooms.clock;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * A clock guy, from the author's pencil sketch: a round body with an L on the front (shaded in on the back) on two long thin legs, a bar
 * on a stem above it. Three kinds (the three in the sketch). In this first version they only wander the Clock Dimension's plane, and
 * turn to look at a player; they never hurt anyone and cannot be hurt. Real behaviour is for update 1.1.01 or 1.2.
 */
public class ClockManEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(ClockManEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Boolean> DATA_KNEEL = SynchedEntityData.defineId(ClockManEntity.class, EntityDataSerializers.BOOLEAN);

    /** 0 idle/walking, 1 working, 2 panicking: the model draws the arms to match. */
    private static final EntityDataAccessor<Integer> DATA_MODE = SynchedEntityData.defineId(ClockManEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Integer> DATA_JOB = SynchedEntityData.defineId(ClockManEntity.class, EntityDataSerializers.INT);

    /** Where this resident lives and works (null: unemployed / homeless), and how far their day is shifted from the town's (hours, -1 to 1). */
    public net.minecraft.core.BlockPos home, work;
    public float shift;
    public boolean patrols;
    /** Police: chasing a wanted player; everyone: panicking (tick it runs until), so the daily routine yields. */
    public boolean chasing, hasKey, tunnel;
    public long panicUntil, worshipUntil, workUntil;

    public ClockManEntity(EntityType<? extends ClockManEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        if (getNavigation() instanceof net.minecraft.world.entity.ai.navigation.GroundPathNavigation g) g.setCanOpenDoors(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FOLLOW_RANGE, 16);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_KIND, -1);
        b.define(DATA_JOB, 0);
        b.define(DATA_MODE, 0);
        b.define(DATA_KNEEL, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.OpenDoorGoal(this, true));
        goalSelector.addGoal(1, new ClockSchedule.DayGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 10f) {
            @Override
            public boolean canUse() {
                return level().getGameTime() >= worshipUntil && super.canUse();      // worshippers ignore the player
            }
        });
        goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    /** 0, 1 or 2: the left, middle or right figure of the sketch. */
    public int kind() {
        int k = entityData.get(DATA_KIND);
        return k < 0 ? Math.floorMod(getId(), 3) : k;
    }

    public void setKind(int k) {
        entityData.set(DATA_KIND, Math.floorMod(k, 3));
    }

    public boolean kneeling() {
        return entityData.get(DATA_KNEEL);
    }

    public void setKneeling(boolean k) {
        if (entityData.get(DATA_KNEEL) != k) entityData.set(DATA_KNEEL, k);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide() && tunnel && tickCount % 200 == 0 && level().getNearestPlayer(this, 100) == null) { discard(); return; }   // crews only exist near someone
        if (!level().isClientSide()) {
            long now = level().getGameTime();
            int mode = panicUntil > now ? 2 : workUntil > now ? 1 : 0;
            if (entityData.get(DATA_MODE) != mode) entityData.set(DATA_MODE, mode);
            if (mode == 2 && tickCount % 22 == 0) playSound(ClockMen.TICK, 1.0f, 2.0f);                                  // a high, fast ticking: the scream
            if (mode == 1 && tickCount % 40 == (getId() & 15)) playSound(ClockMen.TICK, 0.4f, 0.8f);
        }
        if (!level().isClientSide() && kneeling() && level().getGameTime() >= worshipUntil) setKneeling(false);   // the worship ended
    }

    public int mode() {
        return entityData.get(DATA_MODE);
    }

    public Occupation job() {
        return Occupation.byId(entityData.get(DATA_JOB));
    }

    public void setJob(Occupation o) {
        entityData.set(DATA_JOB, o.ordinal());
    }

    @Override
    protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput out) {
        super.addAdditionalSaveData(out);
        out.putInt("Job", entityData.get(DATA_JOB));
        if (home != null) { out.putInt("HomeX", home.getX()); out.putInt("HomeY", home.getY()); out.putInt("HomeZ", home.getZ()); }
        if (work != null) { out.putInt("WorkX", work.getX()); out.putInt("WorkY", work.getY()); out.putInt("WorkZ", work.getZ()); }
        out.putFloat("Shift", shift);
        out.putInt("Key", hasKey ? 1 : 0);
        out.putInt("Tunnel", tunnel ? 1 : 0);
    }

    @Override
    protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput in) {
        super.readAdditionalSaveData(in);
        entityData.set(DATA_JOB, in.getIntOr("Job", 0));
        if (in.getInt("HomeX").isPresent()) home = new net.minecraft.core.BlockPos(in.getIntOr("HomeX", 0), in.getIntOr("HomeY", 0), in.getIntOr("HomeZ", 0));
        if (in.getInt("WorkX").isPresent()) work = new net.minecraft.core.BlockPos(in.getIntOr("WorkX", 0), in.getIntOr("WorkY", 0), in.getIntOr("WorkZ", 0));
        shift = in.getFloatOr("Shift", 0f);
        hasKey = in.getIntOr("Key", 0) == 1;
        tunnel = in.getIntOr("Tunnel", 0) == 1;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt) ClockLaw.onHurt(level, this, source);
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel L) {
            ClockLaw.onDeath(L, this, source);
            int n = getRandom().nextInt(3);                                   // clock parts: nought to two, for the Clock RDD
            if (n > 0) spawnAtLocation(L, new net.minecraft.world.item.ItemStack(ClockRdd.PART, n));
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return ClockMen.TICK;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 160;
    }

    @Override
    protected float getSoundVolume() {
        return 0.5f;
    }
}
