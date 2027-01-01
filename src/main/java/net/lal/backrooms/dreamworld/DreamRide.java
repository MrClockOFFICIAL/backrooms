package net.lal.backrooms.dreamworld;

import java.util.HashMap;
import java.util.Map;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The two things in the Dreamworld that move, and that you can ride: the Cloud Railway's little train and the Balloon Fields' loose
 * balloons. Where each one is depends only on the time, so they're always somewhere on their way whether anybody's looking or not: one is
 * put in the world when a player's near, never saved, and the client works the way out for itself so that the ride is smooth.
 */
public abstract class DreamRide extends Entity {
    /** Which region a balloon belongs to and which of its balloons it is; when it was let go of the ground for good, or -1. */
    private static final EntityDataAccessor<Integer> DATA_I = SynchedEntityData.defineId(DreamRide.class, EntityDataSerializers.INT), DATA_J = SynchedEntityData.defineId(DreamRide.class, EntityDataSerializers.INT),
            DATA_K = SynchedEntityData.defineId(DreamRide.class, EntityDataSerializers.INT), DATA_AGO = SynchedEntityData.defineId(DreamRide.class, EntityDataSerializers.INT);
    /** The client's own clock, eased towards the world's so that its corrections don't show. */
    private double clock = Double.NaN;
    private boolean has;

    protected DreamRide(EntityType<? extends DreamRide> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    public int i() { return entityData.get(DATA_I); }
    public int j() { return entityData.get(DATA_J); }
    public int k() { return entityData.get(DATA_K); }
    /** How many ticks ago it set off upwards, or -1. */
    public int rising() { return entityData.get(DATA_AGO); }

    abstract Vec3 where(double time);
    abstract int seats();
    abstract Vec3 seat(int n);

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(DATA_I, 0);
        b.define(DATA_J, 0);
        b.define(DATA_K, 0);
        b.define(DATA_AGO, -1);
    }

    @Override
    public void tick() {
        super.tick();
        // (a player who left while riding comes back with a copy of what they rode: they start again at that place's beginning instead)
        if (level() instanceof ServerLevel && !OUT.containsValue(this)) {
            for (Entity e : java.util.List.copyOf(getPassengers())) if (e instanceof ServerPlayer p) Dreamworld.sendToArea(p, this instanceof Train ? DreamLayout.RAIL : DreamLayout.BALLOONS);
            discard();
            return;
        }
        double now = level().getGameTime();
        if (level().isClientSide()) {
            clock = Double.isNaN(clock) || Math.abs(now - clock) > 10 ? now : clock + 1 + (now - clock - 1) * 0.05;
            now = clock;
        }
        Vec3 to = where(now);
        if (!has) {
            has = true;
            snapTo(to);
        } else setPos(to);
    }

    @Override
    public InteractionResult interact(Player p, InteractionHand hand, Vec3 at) {
        if (p.isSecondaryUseActive() || p.isPassenger() || getPassengers().size() >= seats()) return InteractionResult.PASS;
        if (!level().isClientSide()) p.startRiding(this);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean canAddPassenger(Entity e) { return e instanceof Player && getPassengers().size() < seats(); }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity e, EntityDimensions d, float scale) { return seat(Math.max(0, getPassengers().indexOf(e))); }

    @Override
    public boolean isPickable() { return !isRemoved(); }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }

    @Override
    public boolean shouldBeSaved() { return false; }

    @Override
    protected void readAdditionalSaveData(ValueInput in) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput out) {}

    // ------------------------------------------------------------------ the train

    public static class Train extends DreamRide {
        /** Ticks from one station to the next, and standing at each. */
        public static final int GO = 240, STAND = 140;
        /** From its middle to either end. */
        public static final double HALF_LONG = 7;

        public Train(EntityType<? extends Train> type, Level level) { super(type, level); }

        /** How far along the line it is: there and back, stopping everywhere. */
        public static double along(double time) {
            int legs = 2 * (DreamPockets.LINE / DreamPockets.STOP), one = GO + STAND;
            double t = ((time % (legs * one)) + legs * one) % (legs * one);
            int leg = (int) (t / one);
            double u = Math.clamp((t - leg * one - STAND) / GO, 0, 1);
            u = u * u * u * (u * (u * 6 - 15) + 10) * 0.6 + u * u * (3 - 2 * u) * 0.4;
            double z = (leg + u) * DreamPockets.STOP;
            return z > DreamPockets.LINE ? 2 * DreamPockets.LINE - z : z;
        }

        static boolean standing(double time) { return Math.floorMod((long) time, GO + STAND) < STAND; }

        @Override
        Vec3 where(double time) { return new Vec3(DreamLayout.cx(DreamLayout.RAIL) + 0.5, DreamPockets.DECK + 1, along(time) + 0.5); }

        @Override
        int seats() { return 6; }

        @Override
        Vec3 seat(int n) { return new Vec3(n % 2 == 0 ? -0.5 : 0.5, 0.8, 1 - 2 * (n / 2)); }

        @Override
        public void tick() {
            super.tick();
            if (!(level() instanceof ServerLevel s) || isRemoved()) return;
            long in = Math.floorMod(s.getGameTime(), GO + STAND);
            if (in == STAND - 20 || in == STAND - 8) s.playSound(null, getX(), getY() + 2, getZ(), SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.6f, 1.2f);
            if (in > STAND + 6 && in % 9 == 0) s.playSound(null, getX(), getY(), getZ(), SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 0.5f, 0.6f);
        }

        @Override
        protected AABB makeBoundingBox(Vec3 p) { return new AABB(p.x - 1.5, p.y, p.z - HALF_LONG, p.x + 1.5, p.y + 3.6, p.z + HALF_LONG); }

        /** Onto the platform at a station, onto the white kerb between them. */
        @Override
        public Vec3 getDismountLocationForPassenger(LivingEntity e) {
            boolean station = Math.abs(getZ() - 0.5 - Math.round((getZ() - 0.5) / DreamPockets.STOP) * DreamPockets.STOP) < 6;
            double x = DreamLayout.cx(DreamLayout.RAIL) + 0.5;
            return station ? new Vec3(x - 3.6, DreamPockets.DECK + 2, e.getZ()) : new Vec3(x - 2, DreamPockets.DECK + 1.5, e.getZ());
        }
    }

    // ------------------------------------------------------------------ the balloons

    public static class Balloon extends DreamRide {
        /** Ticks from the ground until it's lost in the white, and how high that is. */
        public static final int UP = 300;
        static final int HOW_MANY = 3;
        /** They go round the middle of their fields this far out: nothing stands there (see DreamWilds.balloons). */
        static final double ROUND = 32;

        public Balloon(EntityType<? extends Balloon> type, Level level) { super(type, level); }

        public static Vec3 drift(int i, int j, int k, double time) {
            double a = time / 3600 * Math.PI * 2 + k * Math.PI * 2 / HOW_MANY + DreamLayout.unit(i, j, 451) * 6;
            double x = i * DreamLayout.REGION + 0.5 + Math.cos(a) * ROUND, z = j * DreamLayout.REGION + 0.5 + Math.sin(a) * ROUND;
            double hop = 11 * Math.max(0, Math.sin(time / 1300 * Math.PI * 2 + k * 2.1));                          // down on the grass half the time
            return new Vec3(x, DreamLayout.GROUND + 1.35 + DreamWilds.hills(x, z) + hop, z);
        }

        @Override
        Vec3 where(double time) {
            Vec3 p = drift(i(), j(), k(), time);
            double t = rising();
            return t < 0 ? p : p.add(0, 70 * (t / UP) * (t / UP), 0);
        }

        @Override
        int seats() { return 2; }

        @Override
        Vec3 seat(int n) { return new Vec3(n == 0 ? -0.35 : 0.35, 0.45, n == 0 ? -0.2 : 0.2); }

        @Override
        public void tick() {
            if (level() instanceof ServerLevel s) {
                int t = rising();
                if (t < 0 && !getPassengers().isEmpty()) t = 0;
                if (t >= 0) {
                    entityData.set(DATA_AGO, t + 1);
                    if (t % 60 == 0) s.playSound(null, getX(), getY() + 4, getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.4f, 0.5f);
                    if (t >= UP) {
                        int to = DreamLayout.somewhere(s.getRandom().nextDouble(), s.getRandom().nextDouble(), DreamLayout.BALLOONS);
                        for (Entity e : java.util.List.copyOf(getPassengers())) if (e instanceof ServerPlayer p) {
                            p.fallDistance = 0;
                            Dreamworld.sendToArea(p, to);
                            Dreamworld.hops++;
                        }
                        discard();
                        return;
                    }
                }
            }
            super.tick();
        }

        @Override
        protected AABB makeBoundingBox(Vec3 p) { return new AABB(p.x - 1.5, p.y, p.z - 1.5, p.x + 1.5, p.y + 1.6, p.z + 1.5); }
    }

    /** The balloon's shape, for whoever draws it. */
    public static int mouth() { return DreamWilds.MOUTH; }
    public static int layers() { return DreamWilds.LAYERS; }
    public static int cloth(int kind, int x, int y, int z) { return DreamWilds.cloth(kind, x, y, z); }

    // ------------------------------------------------------------------ putting them there

    public static final EntityType<Train> TRAIN = register("dream_train", Train::new, 3, 3.6f);
    public static final EntityType<Balloon> BALLOON = register("dream_balloon", Balloon::new, 3, 1.6f);

    private static <T extends DreamRide> EntityType<T> register(String name, EntityType.EntityFactory<T> make, float wide, float high) {
        ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, name));
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, EntityType.Builder.of(make, MobCategory.MISC).sized(wide, high).noSummon().fireImmune()
                .clientTrackingRange(12).updateInterval(1200).build(key));
    }

    /** The ones in the world now, by "train" or "i,j,k", and when each may come back after it's flown off. */
    private static final Map<String, DreamRide> OUT = new HashMap<>();
    private static final Map<String, Long> AWAY = new HashMap<>();
    private static final int REACH = 130;

    static void init() {}

    static void clear() {
        OUT.clear();
        AWAY.clear();
    }

    /** Has every ride within reach of a player there, and takes away the ones nobody's near. */
    static void keep(ServerLevel L, long now) {
        if (now % 10 != 0) return;
        for (ServerPlayer p : L.players()) {
            int area = DreamLayout.areaOf(p.getX(), p.getZ());
            if (area == DreamLayout.RAIL) put(L, "train", TRAIN, 0, 0, 0, p, now);
            else if (area == DreamLayout.BALLOONS) {
                DreamLayout.Region r = DreamLayout.region(p.getBlockX(), p.getBlockZ());
                for (int k = 0; k < Balloon.HOW_MANY; k++) put(L, r.i() + "," + r.j() + "," + k, BALLOON, r.i(), r.j(), k, p, now);
            }
        }
        OUT.entrySet().removeIf(e -> {
            DreamRide q = e.getValue();
            if (!q.isRemoved() && q.isVehicle()) return false;
            boolean near = !q.isRemoved() && q.level() == L && L.players().stream().anyMatch(p -> p.distanceToSqr(q.where(now)) < (REACH + 30) * (REACH + 30));
            if (near) return false;
            if (q.rising() >= 0) AWAY.put(e.getKey(), now + 1200);
            if (!q.isRemoved()) q.discard();
            return true;
        });
    }

    private static <T extends DreamRide> void put(ServerLevel L, String key, EntityType<T> type, int i, int j, int k, ServerPlayer near, long now) {
        if (OUT.containsKey(key) || AWAY.getOrDefault(key, 0L) > now) return;
        Vec3 at = type == TRAIN ? new Vec3(DreamLayout.cx(DreamLayout.RAIL) + 0.5, DreamPockets.DECK + 1, Train.along(now) + 0.5) : Balloon.drift(i, j, k, now);
        if (near.distanceToSqr(at) > REACH * REACH || !L.isPositionEntityTicking(net.minecraft.core.BlockPos.containing(at))) return;
        T e = type.create(L, net.minecraft.world.entity.EntitySpawnReason.EVENT);
        if (e == null) return;
        SynchedEntityData d = e.getEntityData();
        d.set(DATA_I, i);
        d.set(DATA_J, j);
        d.set(DATA_K, k);
        e.snapTo(at);
        if (L.addFreshEntity(e)) OUT.put(key, e);
    }
}
