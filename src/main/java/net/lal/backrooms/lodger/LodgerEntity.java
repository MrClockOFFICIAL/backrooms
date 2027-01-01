package net.lal.backrooms.lodger;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.LightPanelBlock;
import net.lal.backrooms.lights.Lights;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Lodger (secret; the tiled ceilings of Level 0 and the Studio). It crawls on the underside of drop-ceiling tiles, shadows one player,
 * and drops on them if they linger. Every number is in {@link LodgerConfig}. See the README (spoilers) for the player's view.
 *
 * <p>States: 0 stalking, 1 creeping overhead, 2 the warning (hanging directly over you, jaw open), 3 falling, 4 on the floor (a miss, a
 * grab, or stunned), 5 climbing back, 6 fleeing (light or a blow). It only ever moves on tile ceilings, never under a lit panel, and
 * never drops through cover or from a ceiling too high.
 */
public class LodgerEntity extends Mob {
    public static final int STALK = 0, CREEP = 1, WARN = 2, FALL = 3, FLOOR = 4, CLIMB = 5, FLEE = 6;
    private static final EntityDataAccessor<Integer> DATA_STATE = SynchedEntityData.defineId(LodgerEntity.class, EntityDataSerializers.INT);
    public static final double SPEED = 0.06, CREEP_SPEED = 0.11;

    private java.util.UUID target;
    private Vec3 anchor = Vec3.ZERO;
    private int linger, lit, age2, blocked, stare, unstare, soundT = 40, fall, grabHold, warnLeft;
    private double vy, ceilY = Double.NaN;
    private boolean driven, grabbed;
    /** Test hooks. */
    public int grabs, misses, repelled, drops, ducts;
    /** The duct it's going along, and how far it's got. */
    private java.util.List<BlockPos> route = java.util.List.of();
    private int routeAt, routeWait;
    public boolean stareFrozen;
    /** Client-side animation drivers: distance crawled, a smoothed speed, ticks in this state. */
    public float crawl, crawlO, speedNow, speedO;
    public int stateAge;
    private int lastState = -1;
    /** The state it was in before the current one (-1 if none): the renderer melts the old pose into the new. */
    public int prevState = -1;
    private Vec3 lastPos = null;

    public LodgerEntity(EntityType<? extends LodgerEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.MOVEMENT_SPEED, 0.2);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(DATA_STATE, STALK);
    }

    public int state() { return entityData.get(DATA_STATE); }

    public void setState(int s) {
        if (s == state()) return;
        entityData.set(DATA_STATE, s);
        refreshDimensions();
    }

    @Override
    public void onSyncedDataUpdated(net.minecraft.network.syncher.EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_STATE.equals(key)) refreshDimensions();
    }

    /** Drawn upside down on the ceiling: every state but falling and lying on the floor. */
    public boolean hanging() { int s = state(); return s != FALL && s != FLOOR; }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        int s = state();
        EntityDimensions d = s == FALL ? EntityDimensions.scalable(0.6f, 1.9f) : s == FLOOR ? EntityDimensions.scalable(0.8f, 1.1f) : EntityDimensions.scalable(0.8f, 0.9f);
        return d.withEyeHeight(d.height() * 0.8f);
    }

    private int orphan;
    /** Set for a Lodger that nobody's director sent: it may hang from any full solid block. */
    private boolean anyCeiling;
    private float lastPress;

    /** A Lodger made by a spawn egg or /summon: take the nearest player (any gamemode but spectator) within 64 blocks and get onto the ceiling over its spot, or lie on the floor where there is none. [ANSWER 16 Dec] */
    private void adopt(ServerLevel sl) {
        ServerPlayer best = null;
        for (ServerPlayer q : sl.players()) if (!q.isSpectator() && q.distanceToSqr(this) < 64 * 64 && (best == null || q.distanceToSqr(this) < best.distanceToSqr(this))) best = q;
        if (best == null) return;
        setTarget(best);
        orphan = 0;
        anyCeiling = true;
        if (state() == FALL || state() == FLOOR) return;
        for (int r = 0; r <= 6; r++)
            for (int dx = -r; dx <= r; dx++)
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    double x = getX() + dx, z = getZ() + dz;
                    double c = ceilingAt(sl, x, z, getY());
                    if (Double.isNaN(c)) continue;
                    setPos(x, c - getBbHeight(), z);
                    if (!Double.isNaN(ceilingFor(x, z)) && sl.noCollision(this, getBoundingBox())) { ceilY = c; return; }
                }
        setState(FLOOR);                                                  // no ceiling to hang from here: it stalks along the floor
    }

    public boolean after(ServerPlayer p) { return p.getUUID().equals(target) && state() != FLEE; }
    /** The mill's whistle: it can't come down to look, so it goes. */
    public void whistled() { if (state() == FLOOR) setState(CLIMB); else if (state() < FALL) setState(FLEE); }
    public void setTarget(ServerPlayer p) { target = p.getUUID(); anchor = p.position(); }

    @Override
    public boolean isPushable() { return false; }

    @Override
    public boolean removeWhenFarAway(double d) { return true; }

    /** Marks whether being driven off (and not merely giving up) should keep it away from this player a good while. */
    public boolean wasDrivenOff() { return driven; }

    public java.util.UUID targetId() { return target; }

    // ------------------------------------------------------------------------------------------------------------ the world it moves on

    public static boolean isTile(BlockState s) {
        return s.is(BackroomsMod.LEVEL0_CEILING_TILE) || s.is(BackroomsMod.LEVEL0_LIGHT) || s.is(BackroomsMod.LEVEL0_FLICKERING_LIGHT)
                || s.is(net.lal.backrooms.studio.StudioBlocks.CEILING)
                || s.is(net.lal.backrooms.offices.OfficeBlocks.CEILING) || s.is(net.lal.backrooms.offices.OfficeBlocks.CEILING_STAINED) || s.is(net.lal.backrooms.offices.OfficeBlocks.TROFFER) || s.is(net.lal.backrooms.offices.OfficeBlocks.TROFFER_FLICKER)
                || s.is(net.lal.backrooms.studio.StudioBlocks.TILE_WHITE) || s.is(net.lal.backrooms.studio.StudioBlocks.TILE_MISSING);
    }

    public static boolean isLit(BlockState s) {
        return (s.is(BackroomsMod.LEVEL0_LIGHT) || s.is(BackroomsMod.LEVEL0_FLICKERING_LIGHT) || s.is(net.lal.backrooms.offices.OfficeBlocks.TROFFER) || s.is(net.lal.backrooms.offices.OfficeBlocks.TROFFER_FLICKER)) && s.getValue(LightPanelBlock.LIT);
    }

    /** The y of the lowest solid block above {@code fromY} in this column, within a few blocks; NaN if none. */
    public static double ceilingAt(Level level, double x, double z, double fromY) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int y0 = (int) Math.floor(fromY);
        for (int dy = 0; dy <= 9; dy++) {
            m.set(Math.floor(x), y0 + dy, Math.floor(z));
            if (!level.getBlockState(m).getCollisionShape(level, m).isEmpty()) return y0 + dy;
        }
        return Double.NaN;
    }

    /** Whether it may hang at (x, z): every corner of its body under a tile, none under a lit panel, no wall in the way. Returns the ceiling y there, or NaN. */
    public double ceilingFor(double x, double z) {
        double hw = getBbWidth() * 0.5 + 0.02;
        double c = Double.NaN;
        double[][] pts = {{0, 0}, {hw, hw}, {-hw, hw}, {hw, -hw}, {-hw, -hw}};
        for (double[] o : pts) {
            double cy = ceilingAt(level(), x + o[0], z + o[1], getY() + getBbHeight() - 3.0);
            if (Double.isNaN(cy)) return Double.NaN;
            BlockState st = level().getBlockState(BlockPos.containing(x + o[0], cy, z + o[1]));
            if (!(isTile(st) || anyCeiling && st.canOcclude()) || isLit(st)) return Double.NaN;      // [ANSWER 16 Dec] one made by egg or /summon hangs from any solid ceiling; the director's keep to tiles
            if (o[0] == 0 && o[1] == 0) c = cy;
            else if (Math.abs(cy - c) > 3.01) return Double.NaN;
        }
        return c;
    }

    private boolean step(Vec3 want, double speed) {
        Vec3 d = want.subtract(position());
        double len = Math.hypot(d.x, d.z);
        if (len < 1e-3) return false;
        double k = Math.min(1, speed / len);
        double dx = d.x * k, dz = d.z * k;
        double[][] tries = {{dx, dz}, {dx, 0}, {0, dz}, {dx * 0.7 - dz * 0.7, dz * 0.7 + dx * 0.7}, {dx * 0.7 + dz * 0.7, dz * 0.7 - dx * 0.7}};
        for (double[] t : tries) {
            if (Math.abs(t[0]) + Math.abs(t[1]) < 1e-4) continue;
            double nx = getX() + t[0], nz = getZ() + t[1];
            double c = ceilingFor(nx, nz);
            if (Double.isNaN(c)) continue;
            double ny = c - getBbHeight();
            if (!level().noCollision(this, getBoundingBox().move(t[0], Math.max(ny, getY()) - getY(), t[1]))) continue;
            setPos(nx, getY(), nz);
            setYRot((float) Math.toDegrees(Math.atan2(-t[0], t[1])));
            yBodyRot = getYRot();
            return true;
        }
        return false;
    }

    /** Settles its height onto the ceiling over it, climbing a step rather than jumping it. */
    private void cling() {
        double c = ceilingFor(getX(), getZ());
        if (Double.isNaN(c)) return;
        double want = c - getBbHeight();
        double dy = Mth_clamp(want - getY(), -0.2, 0.2);
        setPos(getX(), getY() + dy, getZ());
        ceilY = c;
    }

    private static double Mth_clamp(double v, double lo, double hi) { return Math.max(lo, Math.min(hi, v)); }

    private boolean coverBetween(ServerPlayer p) {
        double top = ceilY - 0.01;
        double bottom = p.getY() + 1.9;
        for (int i = 0; i < 2; i++) {
            double x = i == 0 ? getX() : p.getX(), z = i == 0 ? getZ() : p.getZ();
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (double y = bottom; y < top - 0.6; y += 0.5) {
                m.set(Math.floor(x), Math.floor(y), Math.floor(z));
                if (!level().getBlockState(m).getCollisionShape(level(), m).isEmpty()) return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------------------------------------------------ sound and dust

    private void sound(SoundEvent e, float vol) {
        level().playSound(null, getX(), getY() + getBbHeight() * 0.5, getZ(), e, SoundSource.HOSTILE, vol, 1f);
    }

    private void dust(int n, double spread) {
        if (!(level() instanceof ServerLevel sl)) return;
        BlockPos above = BlockPos.containing(getX(), getY() + getBbHeight() + 0.1, getZ());
        sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, sl.getBlockState(above).isAir() ? BackroomsMod.LEVEL0_CEILING_TILE.defaultBlockState() : sl.getBlockState(above)),
                getX(), getY() + getBbHeight() - 0.05, getZ(), n, spread, 0.05, spread, 0.02);
    }

    private void ambientSounds(boolean moving) {
        if (--soundT > 0) return;
        var r = getRandom();
        if (moving) {
            switch (r.nextInt(4)) {
                case 0 -> sound(LodgerSounds.CLICK, 0.45f);
                case 1 -> sound(LodgerSounds.CREAK, 0.4f);
                default -> sound(LodgerSounds.TAP, 0.4f);
            }
            soundT = 8 + r.nextInt(18);
        } else {
            if (r.nextInt(3) == 0) sound(LodgerSounds.BREATH, 0.3f); else if (r.nextInt(3) == 0) sound(LodgerSounds.TAP, 0.3f); else sound(LodgerSounds.CREAK, 0.25f);
            soundT = 50 + r.nextInt(80);
        }
    }

    // ------------------------------------------------------------------------------------------------------------ being hurt

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurtServer(level, source, amount);
        int s = state();
        if (s == FALL || s == CLIMB || s == FLEE) return false;
        level.broadcastEntityEvent(this, (byte) 2);                         // the flinch
        sound(LodgerSounds.SHRIEK, 0.7f);
        driven = true;
        if (s == FLOOR) { setState(CLIMB); vy = 0; } else { setState(FLEE); blocked = 0; }
        return false;
    }

    // ------------------------------------------------------------------------------------------------------------ the tick

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        crawlO = crawl;
        speedO = speedNow;
        if (lastPos != null) {
            double mv = Math.hypot(getX() - lastPos.x, getZ() - lastPos.z);
            if (mv < 2) { crawl += (float) mv; speedNow += ((float) mv - speedNow) * 0.25f; }
        }
        lastPos = position();
        if (state() != lastState) { prevState = lastState; lastState = state(); stateAge = 0; } else stateAge++;
        if (!(level() instanceof ServerLevel sl)) return;
        LodgerConfig cfg = LodgerConfig.get();
        if (hanging() && crawl - lastPress >= 0.34f) {                      // a fingertip lands on the tile at every stride; now and then a hand drags
            lastPress = crawl;
            sound(random.nextInt(6) == 0 ? LodgerSounds.SCRAPE : LodgerSounds.PRESS, random.nextInt(6) == 0 ? 0.4f : 0.5f);
        }
        if (target == null) adopt(sl);                                   // spawned by egg or /summon: no director sent it, so it picks the nearest player itself
        ServerPlayer p = target == null ? null : (sl.getPlayerByUUID(target) instanceof ServerPlayer sp ? sp : null);
        if (target == null && cfg.enabled && ++orphan < 1200) return;      // nobody near yet: wait a minute before giving up
        if (p == null || p.isSpectator() || p.level() != sl || !cfg.enabled) { discard(); return; }
        if (tickCount % 10 == 0 && hanging() && net.lal.backrooms.achieve.Feats.sees(p, this, 24)) net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.HAPPENED, p, "above_you");
        int st = state();
        if (++age2 > cfg.ticks(cfg.giveUpMinutes * 60) && st <= CREEP) setState(FLEE);
        double dist = Math.hypot(p.getX() - getX(), p.getZ() - getZ());

        if (!route.isEmpty() && st <= CREEP) { along(sl, p, cfg); return; }
        switch (st) {
            case FALL -> fall(sl, p, cfg);
            case FLOOR -> floor(sl, p, cfg);
            case CLIMB -> climb(sl, p);
            case FLEE -> flee(sl, p, dist);
            default -> ceiling(sl, p, cfg, dist);
        }
    }

    private void fall(ServerLevel sl, ServerPlayer p, LodgerConfig cfg) {
        vy -= 0.085;
        double ny = getY() + vy;
        if (!sl.noCollision(this, getBoundingBox().move(0, vy, 0))) {                    // landed
            while (sl.noCollision(this, getBoundingBox().move(0, -0.05, 0))) setPos(getX(), getY() - 0.05, getZ());
            setState(FLOOR);
            vy = 0;
            sound(LodgerSounds.THUD, 1f);
            sound(LodgerSounds.DEBRIS, 0.7f);
            sound(LodgerSounds.GASP, 0.6f);
            dust(24, 0.5);
            double d = Math.hypot(p.getX() - getX(), p.getZ() - getZ());
            if (d < cfg.dodgeDistance && Math.abs(p.getY() - getY()) < 2.5) {           // it has you
                grabs++;
                grabbed = true;
                grabHold = 16;
                setPos(p.getX(), getY(), p.getZ());
                p.hurtServer(sl, damageSources().mobAttack(this), cfg.dropDamage);
                p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, cfg.ticks(cfg.slownessSeconds), 2));
            } else {
                misses++;
                grabbed = false;
                grabHold = cfg.ticks(cfg.floorSeconds);
            }
            return;
        }
        setPos(getX(), ny, getZ());
    }

    private void floor(ServerLevel sl, ServerPlayer p, LodgerConfig cfg) {
        if (grabbed) setPos(p.getX(), getY(), p.getZ());
        if (--grabHold <= 0) { setState(CLIMB); vy = 0; sound(LodgerSounds.SCRAMBLE, 0.8f); }
    }

    private void climb(ServerLevel sl, ServerPlayer p) {
        vy = Math.min(0.5, vy + 0.06);
        double top = Double.isNaN(ceilY) ? getY() + getBbHeight() + 1 : ceilY;
        double ny = getY() + vy;
        if (ny + getBbHeight() >= top - 0.02 || !sl.noCollision(this, getBoundingBox().move(0, vy, 0))) {
            sound(LodgerSounds.CLACK, 0.9f);
            dust(16, 0.4);
            leave(sl);
            return;
        }
        setPos(getX(), ny, getZ());
        if (tickCount % 3 == 0) sound(LodgerSounds.SCRAMBLE, 0.4f);
    }

    private void flee(ServerLevel sl, ServerPlayer p, double dist) {
        int age = stateAge;
        if (age == 1) { sound(LodgerSounds.HISS, 0.7f); sound(LodgerSounds.FLEE, 0.6f); }
        if (age < 12) return;                                                   // the recoil, one arm over its face
        Vec3 away = position().subtract(p.position());
        Vec3 goal = position().add(away.x, 0, away.z).add(random.nextGaussian() * 2, 0, random.nextGaussian() * 2);
        if (age % 4 < 2) {                                                        // fast, broken bursts
            boolean moved = step(goal, 0.38);
            if (moved && age % 4 == 0) sound(LodgerSounds.FLEE, 0.45f);
            if (!moved) blocked++;
        }
        cling();
        if (age > 110 || dist > 34 || blocked > 30) { dust(10, 0.3); leave(sl); }
    }

    private void leave(ServerLevel sl) {
        if (net.lal.backrooms.facility.CellEntity.kept(this)) return;
        if (driven && target != null) Lodger.drivenOff(sl, target);
        discard();
    }

    private boolean staring(ServerPlayer p, double range) {
        Vec3 to = getBoundingBox().getCenter().subtract(p.getEyePosition());
        double d = to.length();
        return d < range && d > 0.5 && to.normalize().dot(p.getLookAngle()) > 0.965 && p.hasLineOfSight(this);
    }

    private void ceiling(ServerLevel sl, ServerPlayer p, LodgerConfig cfg, double dist) {
        int st = state();
        // light on it, from any player
        boolean lightHit = false;
        for (ServerPlayer q : sl.players()) {
            if (q.isSpectator()) continue;
            boolean beam = false;
            for (ItemStack s : new ItemStack[]{q.getMainHandItem(), q.getOffhandItem()}) if (s.is(Lights.FLASHLIGHT) && Lights.isOn(s)) beam = true;
            Vec3 to = getBoundingBox().getCenter().subtract(q.getEyePosition());
            if (beam && to.length() < Lights.BEAM && to.normalize().dot(q.getLookAngle()) > 0.93) { lightHit = true; break; }
        }
        if (lightHit) lit++; else lit = Math.max(0, lit - 2);
        if (lit > cfg.ticks(cfg.flashlightSeconds)) {
            repelled++;
            driven = true;
            setState(FLEE);
            lit = 0;
            return;
        }
        // being stared at
        stareFrozen = false;
        if (st != WARN && staring(p, 30)) {
            unstare = 0;
            stare++;
            Sanity.add(p, (float) (-cfg.stareSanityPerSecond / 20.0));
            if (stare < cfg.ticks(cfg.stareLimitSeconds)) { stareFrozen = true; cling(); return; }
        } else if (++unstare > 60) stare = Math.max(0, stare - 2);
        cling();
        // lingering under one spot
        if (p.position().distanceToSqr(anchor.x, p.getY(), anchor.z) > cfg.lingerRadius * cfg.lingerRadius) { anchor = p.position(); linger = 0; }
        else linger++;
        boolean moved = false;
        if (LodgerDucts.duct(sl, p.blockPosition()) && tickCount % 40 == 0 && intoDuct(p)) return;      // nobody's by themselves in there
        if (st == STALK) {
            if (linger > cfg.ticks(cfg.lingerSeconds)) setState(CREEP);
            else if (dist > cfg.followDistance + 1.5) moved = step(p.position(), SPEED);
            else if (dist < cfg.followDistance - 1.5) moved = step(position().add(position().subtract(p.position())), SPEED * 0.8);
            ambientSounds(moved);
            return;
        }
        if (st == CREEP) {
            if (dist > 0.55) {
                moved = step(p.position(), CREEP_SPEED);
                blocked = moved ? 0 : blocked + 1;
                if (blocked > 60) { if (!intoDuct(p)) crossOver(p); blocked = 0; }                       // hesitates at the wall, then finds its way over
                ambientSounds(moved);
                return;
            }
            blocked = 0;
            if (Double.isNaN(ceilY)) return;
            boolean tooHigh = ceilY - p.getY() > cfg.maxDropCeiling;
            if (tooHigh || coverBetween(p)) { ambientSounds(false); return; }           // it hangs above and waits
            setState(WARN);
            warnLeft = cfg.ticks(cfg.warnSeconds);
            sound(LodgerSounds.JAW, 0.8f);
            return;
        }
        // WARN
        if (stateAge % 6 == 0) { dust(4, 0.25); sound(stateAge % 12 == 0 ? LodgerSounds.CREAK : LodgerSounds.DUST, 0.7f); }
        if (coverBetween(p)) { setState(CREEP); return; }                                // it stepped under cover: no drop
        if (--warnLeft <= 0) {
            drops++;
            setState(FALL);
            setPos(getX(), getY() - (1.9 - 0.9), getZ());                              // the taller body hangs down from the same ceiling
            vy = 0;
        }
    }

    /** In a duct it's in a block, and none the worse for it. */
    @Override public boolean isInWall() { return route.isEmpty() && super.isInWall(); }

    /** Into a duct near it, if one leads nearer to them. */
    private boolean intoDuct(ServerPlayer p) {
        route = LodgerDucts.route(level(), position(), p.position());
        routeAt = 0;
        routeWait = 0;
        if (route.isEmpty()) return false;
        ducts++;
        BlockPos in = route.getFirst();
        setPos(in.getX() + .5, in.getY() + .07, in.getZ() + .5);
        sound(LodgerSounds.SCRAMBLE, .6f);
        return true;
    }

    /** Along the duct in bursts, knocking on the metal; out at the other end, onto whatever ceiling's there. */
    private void along(ServerLevel sl, ServerPlayer p, LodgerConfig cfg) {
        if (LodgerDucts.duct(sl, p.blockPosition()) && p.distanceToSqr(this) < 1.7) {                    // it has you, in there
            grabs++;
            p.hurtServer(sl, damageSources().mobAttack(this), cfg.dropDamage);
            p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, cfg.ticks(cfg.slownessSeconds), 2));
            sound(LodgerSounds.HISS, .9f);
            leave(sl);
            return;
        }
        if (routeAt >= route.size() - 1) {
            BlockPos end = route.getLast();
            if (LodgerDucts.duct(sl, p.blockPosition())) { if (++routeWait > 20 && !intoDuct(p)) leave(sl); return; }
            for (int r = 0; r <= 2; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                double x = end.getX() + .5 + dx, z = end.getZ() + .5 + dz, c = ceilingFor(x, z);
                if (Double.isNaN(c) || c < end.getY()) continue;
                if (!sl.noCollision(this, getBoundingBox().move(x - getX(), c - getBbHeight() - getY(), z - getZ()))) continue;
                setPos(x, c - getBbHeight(), z);
                ceilY = c;
                route = java.util.List.of();
                sound(LodgerSounds.SCRAMBLE, .5f);
                return;
            }
            if (++routeWait > 200) leave(sl);                                                             // nothing out there to hang from: it watches from the end, then goes
            return;
        }
        if (tickCount % 26 > 19) return;
        BlockPos to = route.get(routeAt + 1);
        if (!LodgerDucts.duct(sl, to)) { route = route.subList(0, routeAt + 1); return; }                 // somebody's taken a piece out
        Vec3 t = new Vec3(to.getX() + .5, to.getY() + .07, to.getZ() + .5), d = t.subtract(position());
        double k = Math.min(1, CREEP_SPEED / Math.max(1e-6, d.length()));
        setPos(position().add(d.scale(k)));
        if (d.horizontalDistanceSqr() > 1e-4) { setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z))); yBodyRot = getYRot(); }
        if (k == 1) routeAt++;
        if (tickCount % 13 == 0) net.lal.backrooms.facility.Facility.sound(sl, position(), "duct_crawl", .7f);
    }

    /** After hesitating at a wall: find the next stretch of tile ceiling on the player's side and be there. */
    private void crossOver(ServerPlayer p) {
        Vec3 d = p.position().subtract(position());
        double len = Math.hypot(d.x, d.z);
        if (len < 1) return;
        double ux = d.x / len, uz = d.z / len;
        for (int k = 2; k <= 9; k++) for (int off : new int[]{0, 1, -1, 2, -2}) {
            double nx = getX() + ux * k - uz * off, nz = getZ() + uz * k + ux * off;
            double c = ceilingFor(nx, nz);
            if (Double.isNaN(c)) continue;
            double ny = c - getBbHeight();
            if (!level().noCollision(this, getBoundingBox().move(nx - getX(), ny - getY(), nz - getZ()))) continue;
            setPos(nx, ny, nz);
            sound(LodgerSounds.SCRAMBLE, 0.5f);
            return;
        }
    }
}
