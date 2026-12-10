package net.lal.backrooms.clock;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.Random;

/**
 * A car in the Clockwork Suburbs (Beta 1.1, vehicles stage). It drives itself along the town's road grid (roads run on the cell edges, two
 * lanes, right-hand traffic), turns at crossings now and then, brakes for anyone in front of it, and exists only near a player. Variants 0-3
 * are family cars; 4 is a police car (its lights flash while a player nearby is wanted). Nobody drives them; they cannot be hurt or pushed.
 */
public class CarEntity extends Mob {
    private static final EntityDataAccessor<Integer> DATA_VARIANT = SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_FLASH = SynchedEntityData.defineId(CarEntity.class, EntityDataSerializers.BOOLEAN);
    public static final double CRUISE = 0.42;
    /** Travel axis (0 along x, 1 along z), direction (+1 or -1) and speed in blocks per tick. */
    private int axis, dir = 1, lastCross = Integer.MIN_VALUE;
    private double speed;
    /** Smooth turns: the yaw we are turning to, and the sideways jump of the last turn that is still being eased out. */
    private float targetYaw;
    private double offX, offZ;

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
    }

    public int variant() { return entityData.get(DATA_VARIANT); }
    public boolean flashing() { return entityData.get(DATA_FLASH); }

    /** Puts the car on a road lane: line is the road's index (cell edge), at is the position along it. */
    public void place(int axis, int dir, int line, double at, int variant) {
        this.axis = axis;
        this.dir = dir;
        entityData.set(DATA_VARIANT, variant);
        double[] p = lanePos(line, at);
        setPos(p[0], Suburb.GROUND + 1, p[1]);
        face();
    }

    /** World x, z for travelling on road number `line` at coordinate `at` along it. */
    private double[] lanePos(int line, double at) {
        double lane = (axis == 1 ? dir > 0 ? -1.5 : 1.5 : dir > 0 ? 1.5 : -1.5);
        return axis == 1 ? new double[]{line * (double) Suburb.CELL + lane, at} : new double[]{at, line * (double) Suburb.CELL + lane};
    }

    private void face() {
        targetYaw = axis == 1 ? (dir > 0 ? 0f : 180f) : (dir > 0 ? -90f : 90f);
        if (tickCount == 0) setYaw(targetYaw);                 // just placed: no turning to do
    }

    private void setYaw(float yaw) {
        setYRot(yaw);
        yRotO = yaw;
        setYHeadRot(yaw);
        setYBodyRot(yaw);
    }

    /** Turns the car a little each tick towards its heading, and eases out the sideways jump of a turn, so a corner is a curve and not a snap. */
    private void ease() {
        float d = net.minecraft.util.Mth.wrapDegrees(targetYaw - getYRot());
        if (Math.abs(d) > 0.5f) {
            float y = getYRot() + Math.max(-9f, Math.min(9f, d));
            yRotO = getYRot();
            setYRot(y);
            setYHeadRot(y);
            setYBodyRot(y);
        }
        offX *= 0.82;
        offZ *= 0.82;
        if (Math.abs(offX) < 0.02) offX = 0;
        if (Math.abs(offZ) < 0.02) offZ = 0;
    }

    @Override
    public void aiStep() {
        // no walking physics: tick() moves the car
    }

    @Override
    public boolean isPushable() { return false; }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }

    @Override
    public boolean shouldBeSaved() { return false; }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel L)) return;
        ServerPlayer near = (ServerPlayer) L.getNearestPlayer(this, 130);
        if (near == null) { discard(); return; }
        if (variant() == 4 && tickCount % 10 == 0) {
            boolean f = false;
            for (ServerPlayer p : L.players()) if (p.distanceTo(this) < 70 && ClockLaw.isWanted(p)) f = true;
            if (entityData.get(DATA_FLASH) != f) entityData.set(DATA_FLASH, f);
        }
        // brake for anything ahead
        double fx = axis == 0 ? dir : 0, fz = axis == 1 ? dir : 0;
        AABB ahead = new AABB(getX() + fx * 3.2 - 1.0, getY(), getZ() + fz * 3.2 - 1.0, getX() + fx * 3.2 + 1.0, getY() + 2.2, getZ() + fz * 3.2 + 1.0);
        boolean blocked = false;
        for (Entity e : L.getEntities(this, ahead, x -> x.isAlive() && !(x instanceof CarEntity c && c.dir == dir && c.axis == axis && false))) {
            if (e instanceof net.minecraft.world.entity.player.Player pl && (pl.isSpectator() || pl.isCreative() && false)) continue;
            blocked = true;
            if (e instanceof net.minecraft.world.entity.player.Player && tickCount % 40 == 0) L.playSound(null, blockPosition(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.NEUTRAL, 1.2f, 0.6f);
        }
        speed = blocked ? Math.max(0, speed - 0.08) : Math.min(CRUISE, speed + 0.02);
        if (speed <= 0.001) return;
        double nx = getX() + fx * speed, nz = getZ() + fz * speed;
        double along = axis == 1 ? nz : nx;
        boolean turned = false;
        // a crossing: the road across runs on the next multiple of the cell size
        int cross = (int) Math.round(along / Suburb.CELL);
        if (cross != lastCross && Math.abs(along - cross * (double) Suburb.CELL) < speed + 0.6) {
            lastCross = cross;
            int line = Math.round((float) ((axis == 1 ? getX() : getZ()) / Suburb.CELL));
            Random r = new Random(L.getGameTime() ^ getId() * 31L);
            int roll = r.nextInt(10);
            boolean edge = Math.abs(cross) >= Suburb.RADIUS || Math.abs(line) >= Suburb.RADIUS;
            if (roll < 4 || edge && roll < 8) {                       // turn left or right onto the crossing road (at the edge, turn away from it)
                int newDir = r.nextBoolean() ? 1 : -1;
                if (Math.abs(line) >= Suburb.RADIUS) newDir = line > 0 ? -1 : 1;
                int oldAxis = axis;
                axis = 1 - axis;
                dir = newDir;
                double[] p = lanePos(cross, oldAxis == 1 ? getX() : getZ());
                nx = p[0]; nz = p[1];
                if (oldAxis == 1) { nx = getX() + (dir > 0 ? 0 : 0); }
                face();
                turned = true;
            } else if (edge && Math.abs(cross) >= Suburb.RADIUS) {    // the end of the town: turn round
                dir = -dir;
                double[] p = lanePos(line, along);
                nx = p[0]; nz = p[1];
                face();
            }
        }
        BlockPos below = BlockPos.containing(nx, Suburb.GROUND, nz);
        if (!L.hasChunkAt(below) || L.getBlockState(below).isAir()) { dir = -dir; double[] p = lanePos(axis == 1 ? Math.round((float) (getX() / Suburb.CELL)) : Math.round((float) (getZ() / Suburb.CELL)), axis == 1 ? getZ() : getX()); setPos(p[0], getY(), p[1]); face(); return; }
        if (turned) { offX = getX() - nx; offZ = getZ() - nz; }
        ease();
        setPos(nx + offX, Suburb.GROUND + 1, nz + offZ);
    }
}
