package net.lal.backrooms.fun;

import java.util.List;
import java.util.Random;
import java.util.UUID;

import net.lal.backrooms.fun.FunPlan.Kind;
import net.lal.backrooms.fun.FunPlan.Room;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A Partygoer. The {@link #GREETER} waves and walks ahead of you into a room, and the others come; the {@link #STALKER} moves only while nobody looks; the {@link #HUNTER} hears you, sees you and chases;
 * the {@link #BAKER} keeps the Kitchen. They can't be moved out of Level Fun.
 */
public class PartygoerEntity extends Monster {
    public static final int GREETER = 0, STALKER = 1, HUNTER = 2, BAKER = 3;
    public static final String[] KINDS = {"greeter", "stalker", "hunter", "baker"};
    public static final float[] HEALTH = {30, 24, 40, 80}, SPEED = {3f, 5f, 5.2f, 3.4f}, DAMAGE = {0, 6, 6, 4};
    /** What it is doing, for the model. */
    public static final int STAND = 0, WALK = 1, RUN = 2, WAVE = 3, BECKON = 4, PEEK_LEFT = 5, PEEK_RIGHT = 6, GRAB = 7, SING = 8, TILT = 9;

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(PartygoerEntity.class, EntityDataSerializers.INT), SEED = SynchedEntityData.defineId(PartygoerEntity.class, EntityDataSerializers.INT),
            ACT = SynchedEntityData.defineId(PartygoerEntity.class, EntityDataSerializers.INT);

    /** What Hunters and the Baker have on their minds. */
    public enum Mood { PATROL, LISTEN, AMBUSH, HUNT, SEARCH }

    public Mood mood = Mood.PATROL;
    public UUID prey;
    /** Where it last had you. */
    public Vec3 lastSeen;
    /** The room a Greeter is leading to; and since when it has been shut in there with somebody. */
    public BlockPos leadTo;
    public int trap = -1;
    private int unseen, watched, cooldown, wait, held, grabbed, alone, sinceSight, songFor, lingering;
    private BlockPos party;
    /** Test hooks. */
    public int hits, grabs, waves, moved;
    public boolean show;
    /** Client. */
    public int actAge;
    private int lastAct = -1;

    public PartygoerEntity(EntityType<? extends PartygoerEntity> t, Level l) {
        super(t, l);
        xpReward = 0;
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 30).add(Attributes.MOVEMENT_SPEED, 1).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.FOLLOW_RANGE, 72).add(Attributes.KNOCKBACK_RESISTANCE, .5).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(KIND, GREETER);
        b.define(SEED, 0);
        b.define(ACT, STAND);
    }

    public int kind() { return entityData.get(KIND); }
    public int seed() { return entityData.get(SEED); }
    public int act() { return entityData.get(ACT); }
    public void act(int a) { if (act() != a) entityData.set(ACT, a); }

    /** Makes it one of them: called once, before it is put into the world. */
    public PartygoerEntity be(int kind, int seed) {
        entityData.set(KIND, kind);
        entityData.set(SEED, seed);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH[kind]);
        setHealth(HEALTH[kind]);
        return this;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput o) { super.addAdditionalSaveData(o); o.putInt("kind", kind()); o.putInt("look", seed()); }

    @Override
    protected void readAdditionalSaveData(ValueInput i) { super.readAdditionalSaveData(i); entityData.set(KIND, Mth.clamp(i.getIntOr("kind", 0), 0, 3)); entityData.set(SEED, i.getIntOr("look", getId())); }

    // ------------------------------------------------------------------ the body

    /** What is different about this one: height, thinness, arms, smile, eyes, stains. Everything from its seed. */
    public record Look(float height, float thin, float arms, float gap, float eyes, int smile, int stain, float tilt, int hat) {}

    public static Look look(int kind, int seed) {
        Random r = new Random(seed * 0x9E3779B97F4A7C15L ^ 0xF01L);
        for (int q = 0; q < 3; q++) r.nextLong();
        float h = switch (kind) { case STALKER -> 1.03f + r.nextFloat() * .09f; case BAKER -> .91f + r.nextFloat() * .05f; default -> .91f + r.nextFloat() * .13f; };
        float thin = switch (kind) { case STALKER -> .66f + r.nextFloat() * .12f; case BAKER -> 1.45f + r.nextFloat() * .2f; default -> .86f + r.nextFloat() * .24f; };
        float arms = r.nextInt(9) == 0 ? .62f : .95f + r.nextFloat() * (kind == STALKER ? .4f : .25f);           // sometimes stubby
        int stain = switch (kind) { case GREETER -> r.nextInt(5) == 0 ? 1 : 0; case STALKER -> r.nextInt(3); case HUNTER -> 2 + r.nextInt(2); default -> 2; };
        return new Look(h, thin, arms, 2.2f + r.nextFloat() * 1.5f, .8f + r.nextFloat() * .7f, r.nextInt(3), stain, (r.nextFloat() - .5f) * .5f, r.nextInt(2));
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose p) { return EntityDimensions.scalable(.62f, stooped ? 1.9f : 2.65f).withEyeHeight(stooped ? 1.7f : 2.4f); }

    private boolean stooped;

    /** Bent double: under a doorway, or anywhere else with less than three blocks over the floor. */
    public boolean stooped() { return stooped; }

    private void stoop() {
        double r = .75;
        boolean low = false;
        for (int q = 0; q < 5 && !low; q++) {
            BlockPos b = BlockPos.containing(getX() + (q == 1 ? r : q == 2 ? -r : 0), getY() + 2.3, getZ() + (q == 3 ? r : q == 4 ? -r : 0));
            low = !level().getBlockState(b).getCollisionShape(level(), b).isEmpty() && level().getBlockState(b.below()).getCollisionShape(level(), b.below()).isEmpty();
        }
        if (low != stooped) { stooped = low; refreshDimensions(); }
    }

    @Override
    protected PathNavigation createNavigation(Level l) {
        GroundPathNavigation n = new GroundPathNavigation(this, l) {
            @Override
            protected PathFinder createPathFinder(int max) {
                nodeEvaluator = new WalkNodeEvaluator() {
                    @Override
                    public void prepare(PathNavigationRegion r, net.minecraft.world.entity.Mob m) { super.prepare(r, m); entityHeight = 2; entityWidth = 1; entityDepth = 1; }      // it stoops
                };
                nodeEvaluator.setCanOpenDoors(true);
                nodeEvaluator.setCanPassDoors(true);
                return new PathFinder(nodeEvaluator, 2400);
            }
        };
        return n;
    }

    @Override public boolean canUsePortal(boolean passengers) { return false; }

    @Override
    public Entity teleport(TeleportTransition t) { return t.newLevel() != level() ? null : super.teleport(t); }

    @Override public boolean removeWhenFarAway(double d) { return false; }

    @Override public boolean isPushable() { return kind() != BAKER; }

    @Override protected SoundEvent getHurtSound(DamageSource s) { return FunSounds.G_HURT; }

    @Override protected SoundEvent getDeathSound() { return FunSounds.G_DEATH; }

    @Override
    protected void playStepSound(BlockPos p, BlockState s) { playSound(FunSounds.G_STEP, act() == RUN ? .7f : .4f, .92f + random.nextFloat() * .16f); }

    @Override protected SoundEvent getAmbientSound() { return kind() == STALKER ? null : act() == RUN ? FunSounds.G_LAUGH : random.nextInt(3) == 0 ? FunSounds.G_BREATH : kind() == GREETER && random.nextInt(3) == 0 ? FunSounds.HORN : FunSounds.G_HUM; }

    @Override public int getAmbientSoundInterval() { return act() == RUN ? 70 : 260; }

    // ------------------------------------------------------------------ senses

    static boolean fair(Player p) { return p.isAlive() && !p.isSpectator() && !p.isCreative(); }

    /** Whether it has a line to somebody. */
    public boolean sees(Entity p) {
        if (p.level() != level()) return false;
        for (double h : new double[]{p.getEyeHeight(), .3}) {
            HitResult r = level().clip(new ClipContext(getEyePosition(), p.position().add(0, h, 0), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, this));
            if (r.getType() == HitResult.Type.MISS) return true;
        }
        return false;
    }

    /** Whether somebody is looking at it: it's in their view, and there's nothing between. */
    public boolean seenBy(Player p) {
        if (p.isSpectator() || p.level() != level()) return false;
        Vec3 eye = p.getEyePosition(), look = p.getViewVector(1);
        for (double h : new double[]{getBbHeight() * .92, getBbHeight() * .5}) {
            Vec3 to = position().add(0, h, 0), d = to.subtract(eye);
            double far = d.length();
            if (far > 72 || far > .1 && d.scale(1 / far).dot(look) < .5) continue;
            if (level().clip(new ClipContext(eye, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS) return true;
        }
        return false;
    }

    private boolean watchedNow() { for (Player p : level().players()) if (seenBy(p)) return true; return false; }

    private ServerPlayer near(double far) {
        ServerPlayer best = null;
        for (Player p : level().players()) if (p instanceof ServerPlayer sp && fair(sp) && !FunBody.disguised(sp) && distanceTo(sp) < far && (best == null || distanceTo(sp) < distanceTo(best))) best = sp;
        return best;
    }

    private ServerPlayer prey(ServerLevel L) { return prey != null && L.getPlayerByUUID(prey) instanceof ServerPlayer p && fair(p) && !FunBody.disguised(p) ? p : null; }

    /** Somebody has been noticed: by its own eyes, or somebody told it. */
    public void alert(Player p) {
        if (kind() == GREETER || p == null || !fair(p)) return;
        if (kind() == BAKER && !kitchen(p.blockPosition(), 14)) return;
        prey = p.getUUID();
        lastSeen = p.position();
        if (kind() == STALKER) { watched = 0; return; }
        if (mood != Mood.HUNT) { act(TILT); wait = 12; playSound(FunSounds.G_LAUGH, 1.4f, 1f); }
        mood = Mood.HUNT;
        sinceSight = 0;
    }

    /** It has gone somewhere to look and there was nobody. */
    public void lose() { prey = null; lastSeen = null; mood = Mood.PATROL; }

    /** Everybody who's having a party within so far of here gets told about somebody. */
    public static int call(ServerLevel L, Vec3 at, double far, Player p) {
        List<PartygoerEntity> all = L.getEntitiesOfClass(PartygoerEntity.class, new net.minecraft.world.phys.AABB(at, at).inflate(far));
        for (PartygoerEntity g : all) g.alert(p);
        return all.size();
    }

    // ------------------------------------------------------------------ what it does

    static double pace(double blocksPerSecond) { return Math.sqrt(blocksPerSecond * .0227); }

    private boolean go(Vec3 to, double speed) {
        if (tickCount % 8 != 0 && !getNavigation().isDone()) return true;
        return getNavigation().moveTo(to.x, to.y, to.z, 1, pace(speed));
    }

    private void halt() { getNavigation().stop(); setDeltaMovement(0, getDeltaMovement().y, 0); }

    private void face(Vec3 at) { getLookControl().setLookAt(at.x, at.y, at.z, 30, 40); }

    /** Turns on the spot, body and all. */
    private void turn(Vec3 at) { face(at); float y = (float) (Mth.atan2(at.z - getZ(), at.x - getX()) * Mth.RAD_TO_DEG) - 90; setYRot(Mth.approachDegrees(getYRot(), y, 14)); yBodyRot = getYRot(); }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) { stoop(); if (act() != lastAct) { lastAct = act(); actAge = 0; } else actAge++; return; }
        stoop();
        doors();
    }

    /** Through doors, and shut behind it if nobody's running. */
    private void doors() {
        if (tickCount % 3 != 0 || getNavigation().isDone() || !(level() instanceof ServerLevel L)) return;
        Vec3 v = getDeltaMovement();
        for (int q = 0; q < 2; q++) {
            BlockPos b = BlockPos.containing(getX() + Math.signum(Math.round(v.x * 20)) * q, getY() + .1, getZ() + Math.signum(Math.round(v.z * 20)) * q);
            BlockState s = L.getBlockState(b);
            if (s.getBlock() instanceof DoorBlock d && FunBlocks.inside(s) && !s.getValue(DoorBlock.OPEN)) { d.setOpen(this, L, s, b, true); L.scheduleTick(b, d, 60); }
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel L) {
        super.customServerAiStep(L);
        if (show) return;
        if (cooldown > 0) cooldown--;
        if (songFor > 0) { sing(L); return; }
        if (tickCount % 20 == 0) lonely(L);
        if (isRemoved()) return;
        if (grabbed > 0) { holding(L); return; }
        for (Player p : L.players()) if (FunBody.disguised(p) && distanceTo(p) < 12 && sees(p)) { if (mood == Mood.HUNT) mood = Mood.PATROL; prey = null; halt(); turn(p.getEyePosition()); act(WAVE); if (tickCount % 200 == 0) playSound(FunSounds.G_WAVE, .7f, 1); return; }
        switch (kind()) {
            case GREETER -> greet(L);
            case STALKER -> stalk(L);
            default -> hunt(L);
        }
    }

    /** Gone when nobody's near, or when it has been nowhere anybody could see for long enough. */
    private void lonely(ServerLevel L) {
        double d = 1e9;
        for (Player p : L.players()) if (!p.isSpectator()) d = Math.min(d, distanceTo(p));
        alone = d > 48 || !watchedNow() && d > 24 ? alone + 1 : 0;
        if (d > 96 || alone > (kind() == BAKER ? 240 : 90)) discard();
    }

    // ---- the Greeter

    private void greet(ServerLevel L) {
        ServerPlayer p = near(40);
        if (p == null) { act(getNavigation().isDone() ? STAND : WALK); stroll(L, 1.6); return; }
        double d = distanceTo(p);
        boolean sees = sees(p);
        if (trap >= 0) { trapped(L, p); return; }
        if (leadTo == null && (tickCount % 20 == 0)) leadTo = room(L, p);
        Room mine = Fun.room(L, blockPosition());
        if (mine != null && leadTo != null && Fun.room(L, leadTo) == mine && mine == Fun.room(L, p.blockPosition()) && d < 14) { trap = 0; return; }
        if (sees && d > 8 && d <= 16 || sees && getNavigation().isDone() && (leadTo == null || d > 5)) {        // near enough to be followed: wait for you, and wave
            halt();
            turn(p.getEyePosition());
            boolean beckon = lingering++ % 160 > 90;
            if (act() != WAVE && act() != BECKON) waves++;
            act(beckon ? BECKON : WAVE);
            if (lingering % 160 == 20) playSound(FunSounds.G_WAVE, .8f, 1f);
            if (d < 9.5) lingering += 2;
            if (d > 8.5) return;
        }
        if (leadTo != null && (d <= 9 || !sees && d < 24)) { act(WALK); if (blockPosition().closerThan(leadTo, 2)) { if (d > 6) { halt(); turn(p.getEyePosition()); act(BECKON); } else go(Vec3.atBottomCenterOf(leadTo), SPEED[0]); } else go(Vec3.atBottomCenterOf(leadTo), SPEED[0]); return; }
        if (sees) { halt(); turn(p.getEyePosition()); act(WAVE); } else { act(WALK); go(p.position(), SPEED[0]); }
    }

    /** A party room that isn't the one you're in, not too far. */
    private BlockPos room(ServerLevel L, Player p) {
        Room here = Fun.room(L, p.blockPosition());
        BlockPos best = null;
        double least = 1e9;
        int i = Math.floorDiv(getBlockX(), FunPlan.S), j = Math.floorDiv(getBlockZ(), FunPlan.S);
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
            FunPlan q = FunPlan.of(L.getSeed(), i + a, j + b);
            if (!Fun.Data.get(L).hasKey(q.i + "|" + q.j)) continue;
            for (Room m : q.rooms) if (m != here && (m.kind == Kind.PARTY || m.kind == Kind.LONG || m.kind == Kind.MURAL || m.kind == Kind.MUSIC || m.kind == Kind.DARK)) {
                double d = Math.hypot(q.i * FunPlan.S + (m.x0 + m.x1) / 2. - getX(), q.j * FunPlan.S + (m.z0 + m.z1) / 2. - getZ());
                if (d < least) { least = d; best = Fun.clear(q, m); }
            }
        }
        return best;
    }

    /** You came in after it. The door shuts, the lights come up, and four seconds later there are two more of them. */
    private void trapped(ServerLevel L, ServerPlayer p) {
        halt();
        turn(p.getEyePosition());
        act(trap < 40 ? STAND : WAVE);
        if (trap == 0) { FunThings.shut(L, blockPosition()); FunThings.lights(L, blockPosition(), true); playSound(FunSounds.HORN, 1.5f, 1f); FunMemory.worked(p, FunMemory.GREETER); }
        if (++trap == 80) for (int q = 0; q < 2; q++) { PartygoerEntity h = FunDirector.arrive(L, HUNTER, p, 7, 26); if (h != null) h.alert(p); }
        if (trap > 1200) { trap = -1; leadTo = null; }
    }

    // ---- the Stalker

    private void stalk(ServerLevel L) {
        ServerPlayer p = prey(L);
        if (p == null) { p = near(48); prey = p == null ? null : p.getUUID(); }
        if (watchedNow()) {
            unseen = 0;
            if (getNavigation().isInProgress() || getDeltaMovement().horizontalDistanceSqr() > 1e-4) halt();
            if (act() == WALK || act() == RUN || act() == GRAB) act(corner(p));
            if (p != null && distanceTo(p) > 3) watched++;
            return;
        }
        if (++unseen < 4) return;
        if (watched > 240) { discard(); return; }                                              // it has lost interest
        if (p == null) { act(WALK); stroll(L, 2); return; }
        turn(p.getEyePosition());
        double d = distanceTo(p);
        if (d < 1.9 && cooldown <= 0) { strike(L, p); watched += 120; return; }
        act(WALK);
        moved++;
        if (!go(p.position(), SPEED[1]) && getNavigation().isDone()) stroll(L, 3);
    }

    /** Standing by the end of a wall it leans out from behind it; otherwise it just stands. */
    private int corner(Player p) {
        if (p == null) return STAND;
        Vec3 to = p.position().subtract(position()).multiply(1, 0, 1).normalize(), right = new Vec3(-to.z, 0, to.x);
        boolean r = wall(right.scale(.9)), l = wall(right.scale(-.9));
        return r == l ? STAND : r ? PEEK_LEFT : PEEK_RIGHT;
    }

    private boolean wall(Vec3 by) { BlockPos b = BlockPos.containing(position().add(by).add(0, 1.2, 0)); return level().getBlockState(b).isCollisionShapeFullBlock(level(), b); }

    // ---- the Hunter, and the Baker

    private boolean kitchen(BlockPos at, int slack) {
        Room k = home();
        if (k == null) return true;
        int ox = Math.floorDiv(home.getX(), FunPlan.S) * FunPlan.S, oz = Math.floorDiv(home.getZ(), FunPlan.S) * FunPlan.S;
        return at.getX() > ox + k.x0 - slack && at.getX() < ox + k.x1 + slack && at.getZ() > oz + k.z0 - slack && at.getZ() < oz + k.z1 + slack;
    }

    private BlockPos home;

    private Room home() {
        if (!(level() instanceof ServerLevel L) || !Fun.in(L)) return null;
        if (home == null) home = blockPosition();
        Room m = Fun.room(L, home);
        return m != null && m.kind == Kind.KITCHEN ? m : null;
    }

    private void hunt(ServerLevel L) {
        boolean baker = kind() == BAKER;
        ServerPlayer p = prey(L);
        if (tickCount % 4 == 0 && mood != Mood.HUNT) {
            for (Player q : L.players()) {
                if (!(q instanceof ServerPlayer sp) || !fair(sp) || FunBody.disguised(sp) || baker && !kitchen(sp.blockPosition(), 3)) continue;
                double far = 24 * FunBody.found(sp), d = distanceTo(sp);
                Vec3 to = sp.position().subtract(position()).normalize();
                boolean front = d < 4 && !sp.isCrouching() || to.dot(Vec3.directionFromRotation(0, yHeadRot)) > .3;
                if (d < far * (sp.isCrouching() ? .6 : 1) && front && sees(sp)) { alert(sp); return; }
            }
            if (!baker && mood != Mood.AMBUSH) for (FunThings.Noise n : FunThings.noises(L)) {
                double d = Math.sqrt(blockPosition().distSqr(n.at()));
                if (d < n.reach() && d < n.reach() * net.lal.backrooms.facility.Tough.quiet(L, Vec3.atCenterOf(n.at()), getEyePosition())) { mood = Mood.LISTEN; lastSeen = Vec3.atBottomCenterOf(n.at()); wait = 10; prey = n.who(); act(TILT); face(lastSeen); halt(); break; }
            }
        }
        if (wait > 0) { wait--; if (p != null && mood == Mood.HUNT) turn(p.getEyePosition()); return; }
        switch (mood) {
            case HUNT -> {
                if (p == null || p.level() != L) { mood = Mood.PATROL; prey = null; return; }
                if (baker && !kitchen(p.blockPosition(), 14)) { mood = Mood.PATROL; prey = null; go(Vec3.atBottomCenterOf(home), 2); return; }
                if (sees(p)) { sinceSight = 0; lastSeen = p.position(); } else if (++sinceSight > 200) { mood = Mood.SEARCH; wait = 20; held = 0; return; }
                else if (sinceSight < 40) lastSeen = p.position();                                     // it guesses right for a moment: round the corner you went
                act(RUN);
                face(p.getEyePosition());
                double d = distanceTo(p);
                if (d < 1.9 + (stooped ? .2 : 0) && sees(p) && cooldown <= 0) { strike(L, p); if (random.nextInt(baker ? 2 : 3) == 0) seize(p); return; }
                boolean ok = go(lastSeen, SPEED[kind()]);
                if (!ok && position().distanceTo(lastSeen) < 3 && sinceSight > 40) sinceSight = 201;
            }
            case LISTEN -> {
                act(WALK);
                if (lastSeen == null || position().distanceTo(lastSeen) < 2.5 || held++ > 300) { mood = Mood.SEARCH; held = 0; return; }
                // now and then it doesn't come: it goes and stands round a corner you'll have to pass
                if (held == 2 && p != null && random.nextFloat() < .3f * FunMemory.weight(p, FunMemory.AMBUSH)) { BlockPos c = ambush(L, p); if (c != null) { lastSeen = Vec3.atBottomCenterOf(c); mood = Mood.AMBUSH; held = 0; } }
                go(lastSeen, 3.4);
            }
            case AMBUSH -> {
                if (position().distanceTo(lastSeen) > 1.5 && held < 200) { act(WALK); go(lastSeen, 4); }
                else { halt(); act(p == null ? STAND : corner(p)); if (p != null && distanceTo(p) < 4.5) { alert(p); if (p != null) FunMemory.worked(p, FunMemory.AMBUSH); } }
                if (held++ > 700) { mood = Mood.PATROL; held = 0; }
            }
            case SEARCH -> {
                act(getNavigation().isDone() ? TILT : WALK);
                if (held++ > 260) { mood = Mood.PATROL; prey = null; held = 0; return; }
                if (getNavigation().isDone() && held % 40 == 1) { BlockPos b = FunDirector.spot(L, lastSeen == null ? blockPosition() : BlockPos.containing(lastSeen), 3, 12, random); if (b != null) go(Vec3.atBottomCenterOf(b), 3); }
            }
            default -> {
                act(getNavigation().isDone() ? STAND : WALK);
                if (baker) { if (getNavigation().isDone() && random.nextInt(60) == 0 && home() != null) go(Vec3.atBottomCenterOf(FunDirector.within(L, home, home(), random)), 1.6); }
                else stroll(L, 2.4);
            }
        }
    }

    private BlockPos ambush(ServerLevel L, Player p) {
        for (int t = 0; t < 12; t++) {
            BlockPos b = FunDirector.spot(L, p.blockPosition(), 6, 14, random);
            if (b != null && !FunDirector.visible(L, p, b)) return b;
        }
        return null;
    }

    /** To somewhere in the halls, not in a hurry. */
    private void stroll(ServerLevel L, double speed) {
        if (!getNavigation().isDone() || random.nextInt(50) != 0) return;
        ServerPlayer p = near(64);
        BlockPos b = FunDirector.spot(L, p != null && random.nextInt(3) == 0 ? p.blockPosition() : blockPosition(), 6, 22, random);
        if (b != null) getNavigation().moveTo(b.getX() + .5, b.getY(), b.getZ() + .5, 1, pace(speed));
    }

    private void strike(ServerLevel L, ServerPlayer p) {
        cooldown = 24;
        act(GRAB);
        if (p.hurtServer(L, damageSources().mobAttack(this), DAMAGE[kind()])) hits++;
        playSound(FunSounds.G_SCREAM, 1f, kind() == BAKER ? .8f : 1f);
    }

    // ---- a grab: got out of by hitting it, or by getting up and down (or it lets go)

    private int struggle;
    private boolean crouched;

    private void seize(ServerPlayer p) { grabbed = 60; struggle = 0; grabs++; prey = p.getUUID(); crouched = p.isCrouching(); }

    private void holding(ServerLevel L) {
        ServerPlayer p = prey(L);
        if (p == null || distanceTo(p) > 4) { grabbed = 0; return; }
        act(GRAB);
        halt();
        turn(p.getEyePosition());
        if (p.isCrouching() != crouched) { crouched = p.isCrouching(); struggle++; }
        Vec3 to = position().add(getForward().multiply(1, 0, 1).normalize().scale(1.1));
        if (kind() == BAKER && home() != null && !kitchen(blockPosition(), -2)) { getNavigation().moveTo(home.getX() + .5, home.getY(), home.getZ() + .5, 1, pace(1.8)); }          // back to its Kitchen, and you with it
        p.setDeltaMovement(to.subtract(p.position()).scale(.35).add(0, -.05, 0));
        if (p instanceof net.minecraft.server.level.ServerPlayer z) z.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(z.getId(), z.getDeltaMovement()));
        if (struggle >= 8 || --grabbed <= 0) {
            boolean free = struggle >= 8;
            grabbed = 0;
            cooldown = free ? 50 : 30;
            if (!free) { strike(L, p); cooldown = 40; }
        }
    }

    public boolean holds(Player p) { return grabbed > 0 && p.getUUID().equals(prey); }

    @Override
    public boolean hurtServer(ServerLevel L, DamageSource s, float n) {
        if (holds0(s)) struggle += 2;
        boolean ok = super.hurtServer(L, s, n);
        if (ok && s.getEntity() instanceof Player p) {
            if (kind() == GREETER && fair(p)) { playSound(FunSounds.G_SCREAM, 2f, 1.1f); call(L, position(), 48, p); } else alert(p);
        }
        return ok;
    }

    private boolean holds0(DamageSource s) { return s.getEntity() instanceof Player p && holds(p); }

    // ---- the Party

    /** Off to a room to sing, for so long, whatever it was doing. */
    public void sing(BlockPos where, int ticks) { party = where; songFor = ticks; mood = Mood.PATROL; prey = null; trap = -1; }

    private void sing(ServerLevel L) {
        songFor--;
        if (songFor == 0) { discard(); return; }
        ServerPlayer p = near(20);
        if (p != null && Fun.room(L, p.blockPosition()) == Fun.room(L, party) && sees(p) && kind() != GREETER) { songFor = 0; alert(p); return; }
        if (position().distanceTo(Vec3.atBottomCenterOf(party)) > 3 + Math.floorMod(seed(), 3)) { act(WALK); go(Vec3.atBottomCenterOf(party), 4.2); }
        else { halt(); turn(Vec3.atCenterOf(party)); act(SING); if (random.nextInt(60) == 0) playSound(FunSounds.G_HUM, 1.2f, .9f + random.nextFloat() * .3f); }
    }

    public boolean singing() { return songFor > 0; }
}
