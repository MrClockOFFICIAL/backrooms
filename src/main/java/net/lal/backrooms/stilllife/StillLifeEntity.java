package net.lal.backrooms.stilllife;

import java.util.UUID;
import net.lal.backrooms.Strata;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A copy of a person, made badly. One of four kinds, and nothing about how it looks or stands says which: the {@link #POSER} never moves
 * while anybody looks, the {@link #FOLLOWER} walks after you and never does anything else, the {@link #MIMIC} acts out a life and does
 * as you do, the {@link #RUSHER} stands like the first until it doesn't. (The kind is never sent to a client.) They know where you are
 * without seeing or hearing you, but a shut door stops them and they never leave their level.
 */
public class StillLifeEntity extends Monster {
    public static final int POSER = 0, FOLLOWER = 1, MIMIC = 2, RUSHER = 3;
    public static final String[] KINDS = {"poser", "follower", "mimic", "rusher"};
    /** What it is doing. */
    public static final int STILL = 0, WALK = 1, RUSH = 2, GRAB = 3, DORMANT = 4, DEAD = 5;
    /** How it stands. The first eight are what any of them may be standing in; the rest are a Mimic's work. */
    public static final int PLAIN = 0, WAVE = 1, REACH = 2, BOTH_OUT = 3, BELLY = 4, BOW = 5, SIT = 6, DANCE = 7, TYPE = 8, POUR = 9, DRAWER = 10, MOP = 11, PACE = 12;

    private static final EntityDataAccessor<String> SKIN = SynchedEntityData.defineId(StillLifeEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> SCARS = SynchedEntityData.defineId(StillLifeEntity.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> SEED = SynchedEntityData.defineId(StillLifeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACT = SynchedEntityData.defineId(StillLifeEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STANCE = SynchedEntityData.defineId(StillLifeEntity.class, EntityDataSerializers.INT);
    /** Which way its body is turned: the game works that out for itself on each screen, from how a thing moves, and these don't go by that. */
    private static final EntityDataAccessor<Float> BODY = SynchedEntityData.defineId(StillLifeEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> TILT = SynchedEntityData.defineId(StillLifeEntity.class, EntityDataSerializers.FLOAT);

    private int kind = POSER, task = PLAIN, unwatched, rest, lingered, near, angry, copying, stood, deadFor, faced, strideAt;
    private UUID who;
    private Vec3 home, lastAt, walkTo;
    private double lastDist = -1, stride;
    private boolean tape, show, hunter;
    /** Client: how long it has been doing what it does. */
    public int actAge;
    private int lastAct = -1, lastStance = -1;
    private float tiltO, tiltNow;
    private StillTraits traits;
    /** Test hooks. */
    public String why = "";
    public int rushes, hits, grabs, moved;

    public StillLifeEntity(EntityType<? extends StillLifeEntity> type, Level level) {
        super(type, level);
        xpReward = 0;
        setPersistenceRequired();
        rest = 60;
        // the game's own head control turns a head back to the front whenever nothing asks otherwise; these hold theirs
        lookControl = new net.minecraft.world.entity.ai.control.LookControl(this) { @Override public void tick() {} };
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.MOVEMENT_SPEED, 1).add(Attributes.ATTACK_DAMAGE, 7).add(Attributes.FOLLOW_RANGE, 64)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.7).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(SKIN, StillSkins.SHIP + "office_shirt_tie");
        b.define(SCARS, "");
        b.define(SEED, 0);
        b.define(ACT, STILL);
        b.define(STANCE, PLAIN);
        b.define(TILT, 0f);
        b.define(BODY, 0f);
    }

    @Override
    protected void registerGoals() {}

    // ------------------------------------------------------------------ who it is

    public String skin() { return entityData.get(SKIN); }
    public int seed() { return entityData.get(SEED); }
    public int act() { return entityData.get(ACT); }
    public int stance() { return entityData.get(STANCE); }
    public String scars() { return entityData.get(SCARS); }
    public int kind() { return kind; }
    public boolean dead() { return act() == DEAD; }
    public boolean impostor() { return skin().startsWith(StillSkins.PLAYER); }
    /** Whom it copies, or null. */
    public UUID copied() {
        try { return impostor() ? UUID.fromString(skin().substring(StillSkins.PLAYER.length()).split("/")[0]) : null; } catch (IllegalArgumentException e) { return null; }
    }

    /** Makes it somebody: called once, before it is put into the world. */
    public StillLifeEntity be(int kind, String skin, int seed) {
        this.kind = kind;
        entityData.set(SKIN, skin);
        entityData.set(SEED, seed);
        StillLifeConfig c = StillLifeConfig.get();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(switch (kind) { case FOLLOWER -> c.followerHealth; case MIMIC -> c.mimicHealth; case RUSHER -> c.rusherHealth; default -> c.poserHealth; });
        setHealth(getMaxHealth());
        java.util.Random r = new java.util.Random(seed * 31L + 7);
        int[] usual = {PLAIN, PLAIN, PLAIN, WAVE, REACH, BOTH_OUT, BELLY, BOW};
        stand(usual[r.nextInt(usual.length)]);
        if (kind == MIMIC) task(new int[]{TYPE, POUR, DRAWER, WAVE, PACE, PACE}[r.nextInt(6)]);
        refreshDimensions();
        return this;
    }

    public void stand(int stance) { entityData.set(STANCE, stance); }

    /** A Mimic's work (or, for any of them, how it stands). */
    public void task(int t) {
        task = t;
        stand(t == PACE ? PLAIN : t);
    }

    /** Only to look at: it does nothing at all. */
    public void show() { show = true; stand(PLAIN); setPermanentlyInvulnerable(true); }
    public boolean shown() { return show; }

    /** It is the one in black in a tape room: the picture tears when it moves. */
    public void tape() { tape = true; }

    /** One of those that come while the song plays (see {@link net.lal.backrooms.studio.StudioSong}): it opens doors, and it comes for you. */
    public StillLifeEntity hunt() {
        hunter = true;
        stand(PLAIN);
        getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(112);
        getNavigation().setCanOpenDoors(true);
        return this;
    }

    public boolean hunter() { return hunter; }

    public StillTraits traits() {
        if (traits == null || traits.seed != seed()) traits = seed() == 0 ? StillTraits.plain() : StillTraits.of(seed(), skin().equals(StillSkins.SHIP + "solid_black"), StillLifeConfig.get().extremeness);
        return traits;
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        float h = seed() == 0 ? 1.9f : Math.clamp(traits().height() / 16f, 1.62f, 1.95f);
        if (pose == Pose.CROUCHING) h -= 0.3f;
        if (stance() == SIT) h -= 0.5f;
        return EntityDimensions.scalable(0.6f, h).withEyeHeight(h - 0.25f);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> d) {
        super.onSyncedDataUpdated(d);
        if (SEED.equals(d) || STANCE.equals(d)) refreshDimensions();
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance diff, EntitySpawnReason why, SpawnGroupData data) {
        if (seed() == 0) be(roll(random), StillSkins.pick(random, StillSkins.Place.OFFICE), random.nextInt(1 << 30) + 1);     // from the egg, or /summon
        return super.finalizeSpawn(level, diff, why, data);
    }

    public static int roll(RandomSource r) {
        StillLifeConfig.Types t = StillLifeConfig.get().types;
        double[] w = {Math.max(0, t.poser), Math.max(0, t.follower), Math.max(0, t.mimic), Math.max(0, t.rusher)};
        double x = r.nextDouble() * (w[0] + w[1] + w[2] + w[3]);
        for (int i = 0; i < 4; i++) if ((x -= w[i]) < 0) return i;
        return POSER;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput o) {
        super.addAdditionalSaveData(o);
        o.putString("Skin", skin());
        o.putInt("Seed", seed());
        o.putInt("Kind", kind);
        o.putString("Scars", scars());
        o.putInt("Task", task);
        o.putInt("Stance", stance());
        o.putBoolean("Dead", dead());
        o.putBoolean("Tape", tape);
        o.putBoolean("Show", show);
        o.putBoolean("Hunter", hunter);
        if (home != null) { o.putDouble("HomeX", home.x); o.putDouble("HomeY", home.y); o.putDouble("HomeZ", home.z); }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput i) {
        super.readAdditionalSaveData(i);
        int s = i.getIntOr("Seed", 0);
        show = i.getBooleanOr("Show", false);
        if (s == 0 && !show) return;
        kind = Math.clamp(i.getIntOr("Kind", POSER), 0, 3);
        entityData.set(SKIN, i.getStringOr("Skin", StillSkins.SHIP + "office_shirt_tie"));
        entityData.set(SEED, s);
        entityData.set(SCARS, i.getStringOr("Scars", ""));
        task = i.getIntOr("Task", PLAIN);
        entityData.set(STANCE, i.getIntOr("Stance", PLAIN));
        tape = i.getBooleanOr("Tape", false);
        if (i.getBooleanOr("Hunter", false)) hunt();
        if (i.getBooleanOr("Dead", false)) { entityData.set(ACT, DEAD); deadFor = 1; }
        if (i.getDoubleOr("HomeY", -9999) > -9000) home = new Vec3(i.getDoubleOr("HomeX", 0), i.getDoubleOr("HomeY", 0), i.getDoubleOr("HomeZ", 0));
    }

    // ------------------------------------------------------------------ what it knows

    private boolean fair(ServerPlayer p) {
        return p != null && p.isAlive() && !p.isSpectator() && !p.isCreative() && p.level() == level() && Strata.of(level(), p.getY()) == Strata.of(level(), getY()) && !p.getUUID().equals(StillLifeDirector.alone(p) ? null : copied());
    }

    private double giveUp() {
        StillLifeConfig c = StillLifeConfig.get();
        return kind == MIMIC ? c.mimicGiveUp : kind == RUSHER ? c.rusherGiveUp : c.followerGiveUp;
    }

    /** Whoever it has noticed. Walls, darkness and quiet make no difference; only how far off they are. */
    private ServerPlayer target(ServerLevel L) {
        ServerPlayer p = who == null ? null : L.getServer().getPlayerList().getPlayer(who);
        if (p != null && (!fair(p) || p.distanceTo(this) > giveUp())) { p = null; who = null; lingered = 0; lastDist = -1; }
        if (p == null) {
            double best = StillLifeConfig.get().noticeRange;
            for (ServerPlayer o : L.players()) if (fair(o) && o.distanceTo(this) < best) { best = o.distanceTo(this); p = o; }
            if (p != null) { who = p.getUUID(); rest = Math.max(rest, 60); }
        }
        return p;
    }

    public UUID noticed() { return who; }

    /** Coming for this player, and not just standing there. */
    public boolean after(ServerPlayer p) { return !show && !dead() && p.getUUID().equals(who) && (hunter || kind == RUSHER || kind == MIMIC || act() == WALK); }

    /** From somebody's eyes to its head or its middle, with nothing solid between. */
    public boolean seenFrom(Player p) {
        for (double h : new double[]{getBbHeight() * 0.9, getBbHeight() * 0.5, 0.2})
            if (level().clip(new ClipContext(p.getEyePosition(), position().add(0, h, 0), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS) return true;
        return false;
    }

    private static double facing(Player p, Vec3 at) { return at.subtract(p.getEyePosition()).normalize().dot(p.getLookAngle()); }

    /** Somebody could be looking at it. */
    public boolean watched() {
        for (Player p : level().players()) if (!p.isSpectator() && p.isAlive() && p.distanceTo(this) < 64 && facing(p, getBoundingBox().getCenter()) > 0.35 && seenFrom(p)) return true;
        return false;
    }

    // ------------------------------------------------------------------ what it does

    private void act(int a) { if (act() != a) entityData.set(ACT, a); }

    /** Walking backwards, so not to be turned the way it goes. */
    private boolean backing;

    private void halt() {
        getNavigation().stop();
        setDeltaMovement(0, getDeltaMovement().y, 0);
        walkTo = null;
        backing = false;
        if (act() == WALK || act() == RUSH) act(STILL);
    }

    /** Blocks a second, as this game's walking works it out (speed goes with the square). */
    private static double pace(double bps) { return Math.sqrt(Math.max(0.01, bps) / 20 * 0.454); }

    private boolean go(Vec3 to, double bps) {
        boolean ok = getNavigation().moveTo(to.x, to.y, to.z, pace(bps));
        if (ok) { walkTo = to; if (act() != RUSH) act(WALK); }
        return ok;
    }

    /** Turns, slowly, and never quite naturally: the head first. */
    private void look(Vec3 at, float turn, boolean body) {
        double dx = at.x - getX(), dz = at.z - getZ(), dy = at.y - getEyeY();
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
        yHeadRot = Mth.approachDegrees(yHeadRot, yaw, turn);
        float off = Mth.wrapDegrees(yHeadRot - yBodyRot);
        if (Math.abs(off) > 75) yHeadRot = yBodyRot + Math.clamp(off, -75, 75);
        setXRot(Mth.approach(getXRot(), Math.clamp(pitch, -40, 40), turn));
        if (body && Math.abs(Mth.wrapDegrees(yaw - yBodyRot)) > 40) turnBody(Mth.approachDegrees(yBodyRot, yaw, turn));
    }

    private void turnBody(float yaw) { yBodyRot = yaw; setYRot(yaw); }

    /** It holds itself; the game's own habit of turning a body to its head is not wanted. */
    @Override
    protected void tickHeadTurn(float f) {
        if (!level().isClientSide() && (act() == WALK || act() == RUSH) && !backing) super.tickHeadTurn(f);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            if (act() != lastAct || stance() != lastStance) { lastAct = act(); lastStance = stance(); actAge = 0; } else actAge++;
            float to = entityData.get(BODY);
            yBodyRot = tickCount < 3 ? to : Mth.rotLerp(0.4f, yBodyRot, to);
            tiltO = tiltNow;
            tiltNow += (entityData.get(TILT) - tiltNow) * 0.06f;
            return;
        }
        if (level() instanceof ServerLevel L && isAlive()) mind(L);
        if (Math.abs(Mth.wrapDegrees(entityData.get(BODY) - yBodyRot)) > 1) entityData.set(BODY, Mth.wrapDegrees(yBodyRot));
    }

    public float tilt(float pt) { return Mth.lerp(pt, tiltO, tiltNow); }

    private void mind(ServerLevel L) {
        if (show) return;
        if (seed() == 0) be(roll(random), StillSkins.pick(random, StillSkins.Place.OFFICE), random.nextInt(1 << 30) + 1);
        if (home == null) home = position();
        if (hunter && !net.lal.backrooms.studio.StudioSong.playing()) {                                                         // it is over: wherever it is, it stands, until nobody sees it
            if (!dead() && act() != STILL) { halt(); act(STILL); }
            setDeltaMovement(0, getDeltaMovement().y, 0);
            if (tickCount % 5 == 0 && !watched()) discard();
            return;
        }
        if (dead()) { statue(L); return; }
        if (net.lal.backrooms.fisher_mill.MillWhistle.called(this)) {                                                          // a whistle: it goes there, looked at or not
            act(getNavigation().isDone() ? STILL : WALK);
            yHeadRot = yBodyRot;
            return;
        }
        if (hunter) { hunting(L); return; }
        faces(L);
        sounds();
        if (tickCount % 10 == 0) {
            boolean it = !L.getEntitiesOfClass(net.lal.backrooms.bacteria.BacteriaEntity.class, getBoundingBox().inflate(24)).isEmpty();
            if (it && act() != DORMANT) { halt(); setPose(Pose.STANDING); act(DORMANT); }
            else if (!it && act() == DORMANT) act(STILL);
        }
        if (act() == DORMANT) return;
        if (tickCount < calledTill) { answer(); return; }
        ServerPlayer p = target(L);
        if (rest > 0) rest--;
        switch (kind) {
            case FOLLOWER -> follow(L, p);
            case MIMIC -> mimic(L, p);
            case RUSHER -> rusher(L, p);
            default -> pose(L, p);
        }
        if (p != null && kind != POSER && (act() == RUSH || act() == WALK && after(p))) net.lal.backrooms.achieve.Hunts.after(this, "still_life", p, 400);        // (it can stand there a good while and not have given up)
        if (act() == WALK && getNavigation().isDone()) halt();
        lastDist = p == null ? -1 : p.distanceTo(this);
    }

    private Vec3 calledTo;
    private int calledTill;

    /** A noise came out of the loudspeakers: it goes to where it was made. False if it is not one that would. */
    public boolean hear(Vec3 booth) {
        if (show || hunter || dead() || seed() == 0 || act() == DORMANT || act() == RUSH) return false;
        boolean fresh = tickCount >= calledTill;
        calledTo = booth;
        calledTill = tickCount + 500;
        return fresh;
    }

    /** On its way to the booth, but only while nobody looks. */
    private void answer() {
        doors((ServerLevel) level());
        if (watched()) { halt(); return; }
        if (position().distanceTo(calledTo) < 3) { calledTill = 0; home = position(); halt(); return; }
        if (tickCount % 10 == 0 || getNavigation().isDone()) go(calledTo, 2.2);
        yHeadRot = yBodyRot;
    }

    /** Its head goes after you. Its feet don't, until you have looked somewhere else for a while. */
    private void pose(ServerLevel L, ServerPlayer p) {
        halt();
        if (p == null) { unwatched = 0; return; }
        if (tickCount > 40) look(p.getEyePosition(), 1.6f, false);
        if (watched()) { unwatched = 0; return; }
        if (++unwatched < StillLifeConfig.get().poserUnwatched * 20) return;
        unwatched = -random.nextInt(80);
        Vec3 to = p.position().subtract(position()).multiply(1, 0, 1);
        double d = to.length();
        int what = random.nextInt(4);
        if (what < 2 && d > 4) {                                                       // a little closer
            Vec3 step = to.normalize().scale(Math.min(d - 3, 0.8 + random.nextDouble() * 1.4));
            Vec3 at = position().add(step);
            boolean open = L.noCollision(this, getBoundingBox().inflate(-0.02, 0, -0.02).move(step.x, 0.02, step.z)) && L.noCollision(this, getBoundingBox().inflate(-0.02, 0, -0.02).move(step.x / 2, 0.02, step.z / 2))
                    && !L.noCollision(this, getBoundingBox().move(step.x, -0.3, step.z));
            if (open && !seenAt(L, at)) { snapTo(at.x, getY(), at.z, getYRot(), getXRot()); moved++; play(StillLifeSounds.RUSTLE, 0.35f); }
        } else if (what == 2) {
            int[] s = {PLAIN, WAVE, REACH, BOTH_OUT, BELLY, BOW};
            stand(s[random.nextInt(s.length)]);
            moved++;
            play(StillLifeSounds.CREAK, 0.4f);
        }
        turnBody((float) Math.toDegrees(Math.atan2(-to.x, to.z)));                      // and whatever else: facing you
        yHeadRot = yBodyRot;
    }

    private boolean seenAt(ServerLevel L, Vec3 at) {
        for (ServerPlayer p : L.players()) if (!p.isSpectator() && facing(p, at.add(0, 1, 0)) > 0.35 && L.clip(new ClipContext(p.getEyePosition(), at.add(0, 1.5, 0), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS) return true;
        return false;
    }

    /** Curious, and that is all. */
    private void follow(ServerLevel L, ServerPlayer p) {
        if (p == null) { if (act() == WALK) halt(); entityData.set(TILT, 0f); return; }
        StillLifeConfig c = StillLifeConfig.get();
        double d = p.distanceTo(this);
        look(p.getEyePosition(), 3, act() == STILL || backing);
        boolean coming = lastDist >= 0 && lastDist - d > 0.03 && facing(p, getBoundingBox().getCenter()) > 0.5;
        if (d < c.followNear) {
            if (act() == WALK && walkTo != null && walkTo.distanceTo(p.position()) < distanceTo(p)) halt();
            if (coming && act() == STILL && rest <= 0) { back(L, p, 1.6); rest = 24; }                             // a slow step back
            return;
        }
        boolean moving = p.getKnownMovement().horizontalDistance() > 0.02;
        if (act() == WALK) {
            stood = 0;
            if (d <= c.followNear + 2 || !moving && d < c.followFar && random.nextInt(8) == 0) { halt(); return; }
            if (tickCount % 10 == 0 && !go(p.position(), c.followSpeed)) halt();
        } else {
            if (++stood % 90 == 40) entityData.set(TILT, (random.nextFloat() - 0.5f) * 0.9f);                           // trying to make you out
            if (rest <= 0 && (d > c.followFar || moving && d > c.followNear + 3) && tickCount % 10 == 0) {
                entityData.set(TILT, 0f);
                if (stance() != PLAIN) stand(PLAIN);
                go(p.position(), c.followSpeed);
            }
        }
    }

    private void back(ServerLevel L, ServerPlayer p, double how) {
        Vec3 away = position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(how + 1);              // (a path ends about a block short of where it was sent)
        if (go(position().add(away), 1.6)) backing = true;                                                     // backwards: it goes on facing you
    }

    /** Its own life, over and over; or, for a while, yours, a few seconds late. */
    private void mimic(ServerLevel L, ServerPlayer p) {
        StillLifeConfig c = StillLifeConfig.get();
        double d = p == null ? 99 : p.distanceTo(this);
        if (act() == GRAB) {
            if (p == null) { act(STILL); return; }
            look(p.getEyePosition(), 6, true);
            if (++near >= 22) {
                if (d < c.mimicTouch + 0.7 && seenFrom(p)) { hits++; p.hurtServer(L, damageSources().mobAttack(this), (float) c.mimicDamage); play(StillLifeSounds.THUD, 0.8f); }
                near = 0;
                rest = 45;
                act(STILL);
            }
            return;
        }
        if (p != null && rest <= 0 && (d < c.mimicTouch || angry > 0 && d < c.mimicTouch + 0.3) && seenFrom(p)) {
            if (++near > (angry > 0 ? 2 : 16)) { near = 0; grabs++; halt(); setPose(Pose.STANDING); act(GRAB); play(StillLifeSounds.RUSTLE, 0.9f); }
            return;
        }
        near = 0;
        if (angry > 0) {
            angry = d > c.mimicTouch + 5 ? angry - 3 : angry - 1;
            if (p != null) { look(p.getEyePosition(), 5, true); if (tickCount % 10 == 0) go(p.position(), 2.6); }
            if (angry <= 0) { halt(); copying = 0; }
            return;
        }
        ServerPlayer of = impostor() && !StillLifeDirector.alone(p) ? L.getServer().getPlayerList().getPlayer(copied()) : null;
        if (of != null && of != p) {                                                                                // it does what its original has just done
            copy(of, false);
            return;
        }
        if (copying > 0) {
            copying--;
            if (p == null || copying == 0) { copying = 0; setPose(Pose.STANDING); halt(); rest = 200 + random.nextInt(300); stand(task == PACE ? PLAIN : task); return; }
            copy(p, true);
            return;
        }
        if (p != null && rest <= 0 && d < 12 && seenFrom(p)) { copying = 260 + random.nextInt(240); halt(); stand(PLAIN); return; }
        // the routine
        if (home.distanceTo(position()) > (task == PACE ? 5 : 0.8)) { if (tickCount % 20 == 0) go(home, 2); return; }
        if (task == PACE) {
            if (act() == STILL && ++stood > 50) {
                stood = 0;
                double a = Math.toRadians(new java.util.Random(seed()).nextInt(4) * 90);
                boolean out = home.distanceTo(position()) < 1.2;
                if (!go(out ? home.add(Math.cos(a) * 3.5, 0, Math.sin(a) * 3.5) : home, 2)) turnBody(yBodyRot + 180);
            }
        } else if (act() == STILL && home.distanceTo(position()) > 0.3 && tickCount % 40 == 0) halt();
        if (tickCount % 220 == 0 && (task == DRAWER || task == POUR)) play(StillLifeSounds.CREAK, 0.3f);
    }

    private void copy(ServerPlayer of, boolean walk) {
        StillLifeDirector.Was w = StillLifeDirector.was(of, (int) (StillLifeConfig.get().mimicDelay * 20));
        if (w == null) return;
        setPose(w.crouch() ? Pose.CROUCHING : Pose.STANDING);
        yHeadRot = Mth.approachDegrees(yHeadRot, w.yaw(), 14);
        setXRot(Mth.approach(getXRot(), w.pitch(), 10));
        if (w.swing()) swing(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
        double m = Math.hypot(w.dx(), w.dz());
        if (walk && m > 0.03) {
            Vec3 to = position().add(w.dx() / m * 1.2, 0, w.dz() / m * 1.2);
            if (tickCount % 5 == 0 && level().noCollision(this, getBoundingBox().move(w.dx() / m * 0.7, 0.1, w.dz() / m * 0.7))) go(to, Math.min(3, m * 20));
        } else {
            if (act() == WALK) halt();
            if (Math.abs(Mth.wrapDegrees(yHeadRot - yBodyRot)) > 45) turnBody(Mth.approachDegrees(yBodyRot, yHeadRot, 8));
        }
    }

    private void rusher(ServerLevel L, ServerPlayer p) {
        StillLifeConfig c = StillLifeConfig.get();
        if (act() == RUSH) {
            stood++;
            if (p == null || stood > c.rushSeconds * 20) { stop(c, "time"); return; }
            if (tape && stood % 7 == 1) for (ServerPlayer o : L.players()) if (o.distanceTo(this) < 24) net.lal.backrooms.studio.StudioVisitors.tear(o);
            if (p.distanceTo(this) < 1.35) {
                hits++;
                p.hurtServer(L, damageSources().mobAttack(this), (float) c.rusherDamage);
                play(StillLifeSounds.THUD, 1);
                stop(c, "hit");
                return;
            }
            yHeadRot = yBodyRot;
            if (stood % 4 == 0 && !go(p.position(), c.rushSpeed)) stop(c, "no way");
            else if (stood > 12 && getNavigation().isDone()) stop(c, "stopped");
            return;
        }
        halt();
        if (p == null) return;
        look(p.getEyePosition(), 1.6f, false);
        double d = p.distanceTo(this);
        boolean see = seenFrom(p);
        if (see && d < 20) lingered++;
        if (rest > 0) return;
        double at = c.rushMin + new java.util.Random(seed()).nextDouble() * Math.max(0, c.rushMax - c.rushMin);
        boolean back = d < 20 && see && facing(p, getBoundingBox().getCenter()) < -0.3 && lingered > 50;
        if (d <= at || back || lingered > c.rushLinger * 20) {
            if (tickCount % 5 != 0) return;
            Path path = getNavigation().createPath(p, 0);
            if (path == null || !path.canReach() || path.getNodeCount() > 34) { why = "no way"; return; }                       // a shut door, or a long way round
            why = back ? "back turned" : d <= at ? "near" : "lingered";
            stood = 0;
            lingered = 0;
            rushes++;
            stand(PLAIN);
            act(RUSH);
            getNavigation().moveTo(path, pace(c.rushSpeed));
            play(StillLifeSounds.RUSH, 1.3f);
            for (ServerPlayer o : L.players()) if (fair(o) && o.distanceTo(this) < 20) Sanity.add(o, (float) -(c.rushSanity * (friend(o) ? c.friendSanity : 1)));
        }
    }

    private Vec3 stuckAt;

    /** After whoever is nearest, through every door that opens, and round if there's no way through. */
    private void hunting(ServerLevel L) {
        sounds();
        ServerPlayer p = null;
        for (ServerPlayer o : L.players()) if (fair(o) && o.distanceTo(this) < 160 && (p == null || o.distanceTo(this) < p.distanceTo(this))) p = o;
        if (p == null) { halt(); return; }
        who = p.getUUID();
        var c = net.lal.backrooms.studio.StudioConfig.get();
        double d = p.distanceTo(this);
        if (rest > 0) {                                                                                                         // it has just hit somebody, or has only just come
            if (--rest > 30) rest = 30;
            look(p.getEyePosition(), 12, true);
            return;
        }
        if (d < 1.45 && seenFrom(p)) {
            hits++;
            p.hurtServer(L, damageSources().mobAttack(this), (float) c.songDamage);
            play(StillLifeSounds.THUD, 1);
            halt();
            act(STILL);
            rest = 22;
            return;
        }
        if ((tickCount + getId()) % (d < 16 ? 6 : 16) == 0 || getNavigation().isDone()) {
            act(RUSH);
            if (tickCount % 3 == 0) go(p.position(), c.songSpeed);
        }
        yHeadRot = yBodyRot;
        doors(L);
        if ((tickCount + getId()) % 60 != 0) return;
        boolean going = stuckAt == null || stuckAt.distanceTo(position()) > 1.5;
        stuckAt = position();
        if ((!going || d > 70) && d > 4 && !watched()) {                                                                        // no way from here: out of another room, then
            Vec3 at = net.lal.backrooms.studio.StudioSong.spot(L, p, random);
            if (at == null) return;
            getNavigation().stop();
            snapTo(at.x, at.y, at.z, getYRot(), 0);
            lastAt = stuckAt = null;
            net.lal.backrooms.studio.StudioSong.moved++;
        }
    }

    /** Any door in its way that a hand could open. */
    private void doors(ServerLevel L) {
        Path path = getNavigation().getPath();
        BlockPos[] near = path == null || path.isDone() ? new BlockPos[]{blockPosition()} : new BlockPos[]{blockPosition(), path.getNextNodePos(), path.getNodePos(Math.min(path.getNodeCount() - 1, path.getNextNodeIndex() + 1))};
        for (BlockPos b : near) {
            BlockState s = L.getBlockState(b);
            if (b.distToCenterSqr(getX(), b.getY() + 0.5, getZ()) < 6 && net.minecraft.world.level.block.DoorBlock.isWoodenDoor(s) && s.getBlock() instanceof net.minecraft.world.level.block.DoorBlock door && !door.isOpen(s))
                door.setOpen(this, L, s, b, true);
        }
    }

    /** Dead still, wherever it is. */
    private void stop(StillLifeConfig c, String how) {
        why = how;
        halt();
        act(STILL);
        rest = (int) (20 * (c.rushRestMin + random.nextDouble() * Math.max(0, c.rushRestMax - c.rushRestMin)));
        stood = 0;
        home = position();
    }

    private boolean friend(ServerPlayer p) { UUID u = copied(); return u != null && !u.equals(p.getUUID()); }

    /** Its face, close to. */
    private void faces(ServerLevel L) {
        StillLifeConfig c = StillLifeConfig.get();
        if (faced > 0) faced--;
        if (faced > 0 || tickCount % 10 != 0) return;
        Vec3 face = getEyePosition();
        for (ServerPlayer p : L.players()) if (fair(p) && p.getEyePosition().distanceTo(face) < c.faceRange && facing(p, face) > 0.93 && seenFrom(p)
                && Math.abs(Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-(p.getX() - getX()), p.getZ() - getZ())) - yHeadRot)) < 80) {
            Sanity.add(p, (float) -(c.faceSanity * (friend(p) ? c.friendSanity : 1)));
            faced = (int) (c.faceEvery * 20);
        }
    }

    // ------------------------------------------------------------------ what can be heard: clothes, shoes, clay

    private void play(SoundEvent e, float volume) {
        level().playSound(null, getX(), getY() + 0.9, getZ(), e, SoundSource.HOSTILE, volume, 0.92f + random.nextFloat() * 0.16f);
    }

    private void sounds() {
        Vec3 now = position();
        double d = lastAt == null ? 0 : now.subtract(lastAt).horizontalDistance();
        lastAt = now;
        if (act() != WALK && act() != RUSH || d > 1.5) return;
        stride += d;
        if (stride < (act() == RUSH ? 0.95 : 0.68)) return;
        stride = 0;
        strideAt++;
        StillTraits t = traits();
        boolean big = t.boot[strideAt % 2] > 1.3f;
        level().playSound(null, getX(), getY(), getZ(), big || act() == RUSH ? StillLifeSounds.HEAVY : StillLifeSounds.STEP, SoundSource.HOSTILE, act() == RUSH ? 0.9f : big ? 0.6f : 0.4f, 0.9f + random.nextFloat() * 0.2f);
        if (strideAt % 2 == 0) play(StillLifeSounds.RUSTLE, 0.3f);
        int k = random.nextInt(40);
        if (k == 0) play(StillLifeSounds.ZIP, 0.35f);
        if (k == 1) play(StillLifeSounds.BUCKLE, 0.35f);
        if (k == 2) play(StillLifeSounds.CREAK, 0.4f);
    }

    @Override
    protected void playStepSound(BlockPos p, BlockState s) {}

    @Override
    protected SoundEvent getAmbientSound() { return null; }

    @Override
    protected SoundEvent getHurtSound(DamageSource s) { return StillLifeSounds.THUD; }

    @Override
    protected SoundEvent getDeathSound() { return null; }

    // ------------------------------------------------------------------ hurting it

    @Override
    public boolean isInvulnerableTo(ServerLevel L, DamageSource s) {
        return dead() && !s.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(L, s);
    }

    @Override
    public boolean hurtServer(ServerLevel L, DamageSource s, float amount) {
        if (s.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) { discard(); return true; }                                 // /kill, and falling out of the world: just gone, never toppling over
        if (dead()) return false;
        float hurt = (float) (amount * StillLifeConfig.get().damageTaken);
        if (hurt > 0 && getHealth() - hurt <= 0.01f && !isInvulnerableTo(L, s) && !(getInvulnerableTime() > 10 && hurt <= lastHurt)) {
            scar(s);
            play(StillLifeSounds.THUD, 1);
            die(L);
            return true;
        }
        boolean did = super.hurtServer(L, s, hurt);
        if (did) {
            scar(s);
            if (s.getEntity() instanceof ServerPlayer p) {
                if (fair(p)) who = p.getUUID();
                if (kind == POSER) { kind = FOLLOWER; rest = 40; }
                if (kind == FOLLOWER) { halt(); back(L, p, 3); rest = 50; }
                if (kind == MIMIC) { angry = 200; rest = Math.min(rest, 10); copying = 0; setPose(Pose.STANDING); stand(PLAIN); }
                if (kind == RUSHER && act() != RUSH) rest = Math.min(rest, 20);
            }
        }
        return did;
    }

    /** Where it was hit stays open to the end of its days: a pale line, sealed over. */
    private void scar(DamageSource s) {
        String[] old = scars().isEmpty() ? new String[0] : scars().split(";");
        double h = 0.55 + random.nextDouble() * 0.3;
        int side = random.nextInt(4);
        if (s.getEntity() instanceof net.minecraft.world.entity.LivingEntity e) {
            Vec3 eye = e.getEyePosition(), aim = eye.add(e.getLookAngle().scale(6));
            var hit = getBoundingBox().inflate(0.25).clip(eye, aim);
            if (hit.isPresent()) h = Math.clamp((hit.get().y - getY()) / getBbHeight(), 0.02, 0.98);
            float a = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-(e.getX() - getX()), e.getZ() - getZ())) - yBodyRot);
            side = Math.abs(a) < 45 ? 1 : Math.abs(a) > 135 ? 3 : a > 0 ? 0 : 2;                                          // front, back, its right, its left
        }
        int part = h > 0.76 ? 0 : h > 0.38 ? side == 0 ? 2 : side == 2 ? 3 : random.nextInt(5) == 0 ? 2 + random.nextInt(2) : 1 : side == 0 ? 4 : side == 2 ? 5 : 4 + random.nextInt(2);
        double lo = part == 0 ? 0.76 : part < 4 ? 0.38 : 0, hi = part == 0 ? 1 : part < 4 ? 0.76 : 0.38;
        String one = part + "," + side + "," + (int) (100 * Math.clamp((hi - h) / (hi - lo), 0.05, 0.95)) + "," + random.nextInt(10000);
        StringBuilder b = new StringBuilder();
        for (int i = Math.max(0, old.length - 23); i < old.length; i++) b.append(old[i]).append(';');
        entityData.set(SCARS, b.append(one).toString());
    }

    /** It stops. It does not fall down. Its clothes do: they were never part of it. */
    @Override
    public void kill(ServerLevel L) { discard(); }

    private void die(ServerLevel L) {
        halt();
        setHealth(1);
        act(DEAD);
        deadFor = 1;
        for (net.minecraft.world.entity.EquipmentSlot s : net.minecraft.world.entity.EquipmentSlot.values()) if (!getItemBySlot(s).isEmpty()) setItemSlot(s, net.minecraft.world.item.ItemStack.EMPTY);
        if (StillLifeConfig.get().dropClothes) spawnAtLocation(L, StillLives.clothes(skin()));
        L.playSound(null, getX(), getY(), getZ(), StillLifeSounds.CLOTHES, SoundSource.HOSTILE, 0.8f, 1);
    }

    private void statue(ServerLevel L) {
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (++deadFor > StillLifeConfig.get().statueSeconds * 20 && tickCount % 10 == 0 && !watched()) discard();
    }

    @Override
    public boolean isPushable() { return false; }

    @Override
    protected void doPush(net.minecraft.world.entity.Entity e) {}

    @Override
    public boolean removeWhenFarAway(double d) { return false; }

    @Override
    protected void dropCustomDeathLoot(ServerLevel L, DamageSource s, boolean player) {}
}
