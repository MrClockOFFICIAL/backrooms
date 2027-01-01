package net.lal.backrooms.clock;

import java.util.List;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A car of the clock town, keeping to its lane round the ring roads and up and down the avenues ({@link TownCars}); it brakes for whatever is in front of it. Kinds 0 to 3 are cars, 4 the police's, 5 a bus, which goes by the clock and takes passengers. */
public class CarEntity extends Mob {
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_FLASH = SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.BOOLEAN);
    /** Lights: 0 off, 1 on. */
    private static final EntityDataAccessor<Boolean> DATA_LIT = SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.BOOLEAN);
    public static final double CRUISE = .42;
    public static final int BUS = 5;
    TownCars.Leg leg;
    double far, speed;
    /** Which of the buses, counted from the first. */
    int number = -1;
    private int horn;

    public CarEntity(EntityType<? extends CarEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
        setNoAi(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40).add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_VARIANT, 0);
        b.define(DATA_FLASH, false);
        b.define(DATA_LIT, false);
    }

    public int variant() { return entityData.get(DATA_VARIANT); }
    public boolean flashing() { return entityData.get(DATA_FLASH); }
    public boolean lit() { return entityData.get(DATA_LIT); }
    public boolean bus() { return variant() == BUS; }
    public double speed() { return speed; }

    void place(TownCars.Leg leg, double far, int variant) {
        this.leg = leg;
        this.far = far;
        entityData.set(DATA_VARIANT, variant);
        refreshDimensions();
        double[] q = leg.at(far);
        setPos(q[0], TownPlan.Y, q[1]);
        yaw((float) q[2], true);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> k) {
        super.onSyncedDataUpdated(k);
        if (DATA_VARIANT.equals(k)) refreshDimensions();
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) { return bus() ? EntityDimensions.fixed(2.9f, 3.4f) : super.getDefaultDimensions(pose); }

    private void yaw(float yaw, boolean now) {
        yRotO = now ? yaw : getYRot();
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
    }

    @Override
    public void aiStep() {}
    @Override
    public boolean isPushable() { return false; }
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override
    public boolean shouldBeSaved() { return false; }

    // ------------------------------------------------------------------ riding the bus

    @Override
    protected InteractionResult mobInteract(Player p, InteractionHand hand) {
        if (!bus() || p.isSecondaryUseActive()) return InteractionResult.PASS;
        if (!level().isClientSide()) p.startRiding(this);
        return InteractionResult.SUCCESS;
    }

    @Override
    protected boolean canAddPassenger(Entity e) { return bus() && getPassengers().size() < 6; }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity e, EntityDimensions d, float scale) {
        int i = Math.max(0, getPassengers().indexOf(e));
        return new Vec3(i % 2 == 0 ? .8 : -.8, 1.0, 1.5 - (i / 2) * 1.87).yRot(-getYRot() * Mth.DEG_TO_RAD);
    }

    /** Off onto the pavement, whichever side has one. */
    @Override
    public Vec3 getDismountLocationForPassenger(net.minecraft.world.entity.LivingEntity e) {
        Vec3 side = new Vec3(1, 0, 0).yRot(-getYRot() * Mth.DEG_TO_RAD);
        for (double d : new double[]{-3.4, -4.6, 3.4, 4.6}) {
            Vec3 at = position().add(side.scale(d));
            if (level().noCollision(e.getDimensions(Pose.STANDING).makeBoundingBox(at))) return at;
        }
        return position().add(side.scale(-3.4));
    }

    // ------------------------------------------------------------------ driving

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel L)) return;
        ServerPlayer near = (ServerPlayer) L.getNearestPlayer(getX(), getY(), getZ(), 150, e -> true);
        if (near == null || leg == null) { ejectPassengers(); discard(); return; }
        boolean stopped = TownThirteen.on(L), lit = stopped || TownNight.dark(TownTime.hour(L));
        if (entityData.get(DATA_LIT) != lit) entityData.set(DATA_LIT, lit);
        if (variant() == 4 && tickCount % 10 == 0) {
            boolean f = false;
            for (ServerPlayer p : L.players()) if (p.distanceTo(this) < 70 && TownLaw.isWanted(p)) f = true;
            if (entityData.get(DATA_FLASH) != f) entityData.set(DATA_FLASH, f);
        }
        if (stopped) { speed = 0; if ((tickCount + getId() * 7) % 30 == 0) L.playSound(null, this, ClockMen.TICK, SoundSource.NEUTRAL, .5f, .6f); return; }   // the engine, ticking
        if (tickCount % 40 == getId() % 40 && speed > .05) L.playSound(null, this, ClockAudio.ENGINE, SoundSource.NEUTRAL, .45f, bus() ? .7f : .95f + (getId() & 7) * .02f);
        double[] h = leg.at(far);
        double r = Math.toRadians(h[2]), fx = -Math.sin(r), fz = Math.cos(r), half = bus() ? 4.8 : 2.4;
        boolean blocked = false;
        for (double d = half; d < half + 3.4 && !blocked; d += 1.2) {
            AABB a = new AABB(getX() + fx * d - .9, getY(), getZ() + fz * d - .9, getX() + fx * d + .9, getY() + 2, getZ() + fz * d + .9);
            for (Entity e : L.getEntities(this, a, x -> x.isAlive() && !x.isSpectator() && x.getVehicle() != this)) {
                if (e instanceof CarEntity c && Mth.degreesDifferenceAbs(c.getYRot(), getYRot()) > 70 && c.getId() > getId()) continue;             // at a crossing the first there goes first
                blocked = true;
                if (e instanceof Player && horn-- <= 0) { horn = 50; L.playSound(null, this, ClockAudio.HORN, SoundSource.NEUTRAL, 1.2f, bus() ? .7f : 1); }
                if (e instanceof ClockManEntity c && speed < .02 && c.getNavigation().isDone() && c.resident < 0) blocked = false;
            }
        }
        if (bus()) { byTheClock(L, blocked); return; }
        speed = blocked ? Math.max(0, speed - .08) : Math.min(CRUISE * leg.pace(), speed + .02);
        move(speed);
    }

    private void move(double by) {
        far += by;
        while (far >= leg.length) {
            far -= leg.length;
            leg = leg.next(getRandom(), TownCars.busy((ServerLevel) level()));
        }
        double[] q = leg.at(far);
        yaw(Mth.approachDegrees(getYRot(), (float) q[2], 9), false);
        setPos(q[0], TownPlan.Y, q[1]);
    }

    /** A bus is where the timetable says; if something kept it, it makes up the time. */
    private void byTheClock(ServerLevel L, boolean blocked) {
        TownCars.Due d = TownCars.due(TownPlan.of(L), TownCars.clock(L), number);
        if (d == null) { if (getPassengers().isEmpty() && !TownLives.now.seen(position().add(0, 1.6, 0), 40)) discard(); else { ejectPassengers(); speed = 0; } return; }
        List<TownCars.Leg> round = TownCars.round(TownPlan.of(L));
        double all = TownCars.roundLength(TownPlan.of(L)), at = far;
        for (TownCars.Leg g : round) { if (g == leg) break; at += g.length; }
        double behind = d.far() - at;
        behind -= Math.floor(behind / all + .5) * all;
        double want = blocked ? 0 : Mth.clamp(behind, -.02, .95);
        speed += Mth.clamp(want - speed, -.09, .035);
        if (Math.abs(behind) < .02 || speed < 0) speed = Math.max(0, Math.min(speed, Math.max(0, behind)));
        if (speed <= 0) return;
        far += speed;
        while (far >= leg.length) { far -= leg.length; leg = round.get((round.indexOf(leg) + 1) % round.size()); }
        double[] q = leg.at(far);
        yaw(Mth.approachDegrees(getYRot(), (float) q[2], 7), false);
        setPos(q[0], TownPlan.Y, q[1]);
    }
}
