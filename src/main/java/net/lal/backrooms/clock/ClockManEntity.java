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
 * A clock guy, from the author's pencil sketch: a round body with an L on the front (shaded in on the back), thin straight arms and legs, a bar on a stem on top.
 * Three kinds, the three in the sketch; they are only looks [ANSWER 29 Dec].
 */
public class ClockManEntity extends PathfinderMob {
    private static final EntityDataAccessor<Integer> DATA_KIND = SynchedEntityData.defineId(ClockManEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Boolean> DATA_KNEEL = SynchedEntityData.defineId(ClockManEntity.class, EntityDataSerializers.BOOLEAN);

    /** What they're seen to be doing: the model has a pose for each. */
    public static final int IDLE = 0, WORK = 1, PANIC = 2, SIT = 3, SLEEP = 4, WAVE = 5, CARRY = 6, LOOK_UP = 7, STILL = 8;
    private static final EntityDataAccessor<Integer> DATA_MODE = SynchedEntityData.defineId(ClockManEntity.class, EntityDataSerializers.INT);

    private static final EntityDataAccessor<Integer> DATA_JOB = SynchedEntityData.defineId(ClockManEntity.class, EntityDataSerializers.INT);

    /** Which clock guy this is to look at: their wear, colour and lean, the same for life; -1 the Hourless. */
    private static final EntityDataAccessor<Integer> DATA_LOOK = SynchedEntityData.defineId(ClockManEntity.class, EntityDataSerializers.INT);
    /** What they do when nothing more urgent is going on. */
    public int act;

    /** Where this resident lives and works (null: unemployed / homeless), and how far their day is shifted from the town's (hours, -1 to 1). */
    public net.minecraft.core.BlockPos home, work;
    public float shift;
    public boolean patrols;
    /** Police: chasing a wanted player; everyone: panicking (tick it runs until), so the daily routine yields. */
    public boolean chasing, hasKey, tunnel;
    /** A second one of somebody who is somewhere else ({@link TownOdd}). */
    boolean twin;
    /** One of those stood up and stopped under the Base, and what the plate at their feet says. */
    boolean kept;
    String plate;
    public long panicUntil, worshipUntil, workUntil;
    /** Which of the town's people this is ({@link TownFolk}), or -1 for one who isn't from here; when they stop to talk, until when. */
    public int resident = -1;
    long talking;
    final ResidentGoal life = new ResidentGoal(this);

    /** Something more urgent than their day. */
    boolean busy(long now) { return panicUntil > now || worshipUntil > now || talking > now; }

    /** The town knows where everybody is; those who live here are never saved. */
    @Override
    public boolean shouldBeSaved() { return resident < 0 && !twin && !hourless() && !tunnel && !kept && super.shouldBeSaved(); }

    /** Opens what is just ahead, for one who is after somebody and hasn't the time for manners. */
    void openDoors(ServerLevel L) {
        for (net.minecraft.core.BlockPos b : net.minecraft.core.BlockPos.betweenClosed(blockPosition().offset(-1, 0, -1), blockPosition().offset(1, 0, 1))) {
            var s = L.getBlockState(b);
            if (s.getBlock() instanceof TownBlocks.Door && !s.getValue(TownBlocks.Door.OPEN)) TownDoors.swing(L, b.immutable(), true);
        }
    }

    private boolean own() { return resident < 0 && !hourless() && !twin && !(level() instanceof ServerLevel L && L.dimension() == ClockDimension.KEY && TownThirteen.on(L)); }

    @Override
    protected net.minecraft.world.InteractionResult mobInteract(Player p, net.minecraft.world.InteractionHand hand) {
        if (kept) {
            if (plate != null && p instanceof net.minecraft.server.level.ServerPlayer sp) sp.sendOverlayMessage(net.minecraft.network.chat.Component.literal(plate));
            return net.minecraft.world.InteractionResult.SUCCESS;
        }
        if (hand != net.minecraft.world.InteractionHand.MAIN_HAND || hourless()) return net.minecraft.world.InteractionResult.PASS;
        if (p instanceof net.minecraft.server.level.ServerPlayer sp && level().dimension() == ClockDimension.KEY) TownTalk.talk(sp, this, "hello");
        return net.minecraft.world.InteractionResult.SUCCESS;
    }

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
        b.define(DATA_LOOK, getRandom().nextInt(1 << 24));
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.OpenDoorGoal(this, true));
        goalSelector.addGoal(1, new ResidentGoal.Late(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.6) {
            @Override
            public boolean canUse() { return own() && super.canUse(); }
        });
        goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 10f) {
            @Override
            public boolean canUse() {
                return level().getGameTime() >= worshipUntil && own() && super.canUse();
            }
        });
        goalSelector.addGoal(3, new RandomLookAroundGoal(this) {
            @Override
            public boolean canUse() { return own() && super.canUse(); }
        });
    }

    /** 0, 1 or 2: the left, middle or right figure of the sketch. */
    public int kind() {
        int k = entityData.get(DATA_KIND);
        return k < 0 ? Math.floorMod(getId(), 3) : k;
    }

    public void setKind(int k) {
        entityData.set(DATA_KIND, Math.floorMod(k, 3));
    }

    public int look() {
        return Math.max(0, entityData.get(DATA_LOOK));
    }

    public void setLook(int look) {
        entityData.set(DATA_LOOK, look);
    }

    public boolean hourless() {
        return entityData.get(DATA_LOOK) < 0;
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
        if (!level().isClientSide() && tunnel && tickCount % 200 == 0 && level().getNearestPlayer(getX(), getY(), getZ(), 100, e -> true) == null) { discard(); return; }   // crews only exist near someone
        if (!level().isClientSide()) {
            long now = level().getGameTime();
            int mode = panicUntil > now ? 2 : workUntil > now ? 1 : act;
            if (!hourless() && level() instanceof ServerLevel L && L.dimension() == ClockDimension.KEY && mode != PANIC) {
                if (TownThirteen.on(L)) mode = tunnel ? STILL : freeze(L);
                else if (TownOdd.up > now && !tunnel && act != SLEEP) { mode = LOOK_UP; getNavigation().stop(); }
            }
            if (entityData.get(DATA_MODE) != mode) entityData.set(DATA_MODE, mode);
            if (mode == 2 && tickCount % 22 == 0) playSound(ClockMen.TICK, 1.0f, 2.0f);                                  // a high, fast ticking: the scream
            if (mode == 1 && tickCount % 40 == (getId() & 15)) playSound(ClockMen.TICK, 0.4f, 0.8f);
        }
        if (!level().isClientSide() && kneeling() && level().getGameTime() >= worshipUntil) setKneeling(false);   // the worship ended
    }

    /** The thirteenth hour: up out of the chair or the bed, to the window if there is one, and not a move after that. */
    private int freeze(ServerLevel L) {
        if (life.settled() != null) { life.up(); life.window(L); }
        getNavigation().stop();
        setDeltaMovement(0, getDeltaMovement().y, 0);
        float to = (float) (net.minecraft.util.Mth.atan2(-getZ(), -getX()) * net.minecraft.util.Mth.RAD_TO_DEG) - 90;
        setYRot(net.minecraft.util.Mth.approachDegrees(getYRot(), to, 14));
        yBodyRot = yHeadRot = getYRot();
        return STILL;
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
        out.putInt("Look", entityData.get(DATA_LOOK));
        out.putInt("Kind", entityData.get(DATA_KIND));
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
        entityData.set(DATA_LOOK, in.getIntOr("Look", entityData.get(DATA_LOOK)));
        entityData.set(DATA_KIND, in.getIntOr("Kind", entityData.get(DATA_KIND)));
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
        if (hurt) TownLaw.onHurt(level, this, source);
        return hurt;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level() instanceof ServerLevel L) {
            TownLaw.onDeath(L, this, source);
            if (resident >= 0 && TownLives.now != null && TownLives.now.folk != null) TownLives.now.died(this);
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
