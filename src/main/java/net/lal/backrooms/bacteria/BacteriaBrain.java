package net.lal.backrooms.bacteria;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.lal.backrooms.FlickeringLightBlock;
import net.lal.backrooms.LightPanelBlock;
import net.lal.backrooms.lights.Lights;
import net.lal.backrooms.momo.ai.LurkPointFinder;
import net.lal.backrooms.momo.ai.PlayerObservation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/**
 * The Bacteria's mind, all on the server. One state at a time ({@link Mood}); in the wandering
 * state it can also be in the middle of a rarer behaviour ({@link Act}). It builds up
 * {@code suspicion} from what it hears and what it half-sees, and it only starts hunting
 * once it has really taken you in: a single footstep never does it.
 *
 * <pre>
 * WANDER -> LISTEN -> INVESTIGATE -> NOTICE -> HUNT -> SEARCH -> WANDER ... -> LEAVE
 * </pre>
 *
 * Hearing is read every 5 ticks from {@link BacteriaNoise}; sight every 5 ticks; the route
 * ({@link FootRoute}) is only re-planned every half second or so. Nothing here scans the world.
 */
public final class BacteriaBrain extends Goal {
    public enum Mood {
        WANDER, LISTEN, INVESTIGATE, NOTICE, HUNT, SEARCH, LEAVE;
        public static Mood byId(int i) { Mood[] v = values(); return v[Math.floorMod(i, v.length)]; }
    }

    /** The rarer things it does while wandering; the client animates some of them. */
    public enum Act {
        NONE, CORNER_WATCH, OBSERVE, PAUSE, FALSE_RETREAT, MIMIC, VOCALISE, RETREAT;
        public static Act byId(int i) { Act[] v = values(); return v[Math.floorMod(i, v.length)]; }
    }

    private final BacteriaEntity e;
    private final FootRoute route = new FootRoute();
    private final RandomSource r;

    // ---- state
    Mood mood = Mood.WANDER;
    Act act = Act.NONE;
    int moodTicks, actTicks, actPhase;
    /** Suspicion 0..100. */
    double suspicion;
    /** Where it believes the noise came from (it can be wrong), and where it last really had you. */
    Vec3 guess, lastKnown;
    UUID target;
    Mood before = Mood.WANDER;
    /** Seconds of being seen so far toward "noticed", and how long it needs. */
    int noticeProgress, noticeNeeded = 40;
    int lastSeq;
    int lifeTicks, noPlayerTicks, huntTicks;
    final ArrayDeque<BlockPos> recent = new ArrayDeque<>();
    Vec3 wanderGoal, biasPoint;
    int biasTicks, idleLeft, listenLeft, searchLeft, giveUpLeft;
    final List<Vec3> searchPoints = new ArrayList<>();
    final ArrayDeque<Vec3> trail = new ArrayDeque<>();
    private Act lastAct = Act.NONE;
    private final Map<Act, Long> actReady = new EnumMap<>(Act.class);
    private int unseenTicks, scentLeft, burstLeft, burstCooldown, attackCooldown, farHowlIn, huntVoiceIn, panelIn, mimicWait;
    private double lastDist = 1e9;
    /** Test and debug hooks. */
    public int lostCount, stuckMax, stuckNow;
    public long lastNoiseTick = -1;

    // ---- movement
    private Vec3 goal;
    private double goalSpeed;
    private int repath, stuckTicks;
    private Vec3 stuckCheckAt;
    private int stuckCheckIn = 20;
    private boolean noRoute;

    BacteriaBrain(BacteriaEntity e) {
        this.e = e;
        this.r = e.getRandom();
        farHowlIn = secs(BacteriaConfig.get().farHowlMinSeconds, BacteriaConfig.get().farHowlMaxSeconds);
        idleLeft = secs(2, 8);
    }

    private int secs(int lo, int hi) {
        return (lo + r.nextInt(Math.max(1, hi - lo + 1))) * 20;
    }

    private ServerLevel level() {
        return (ServerLevel) e.level();
    }

    // ------------------------------------------------------------------ goal plumbing

    @Override
    public boolean canUse() {
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return true;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public java.util.EnumSet<Goal.Flag> getFlags() {
        return EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK);
    }

    @Override
    public void tick() {
        if (!(e.level() instanceof ServerLevel level)) return;
        BacteriaConfig cfg = BacteriaConfig.get();
        moodTicks++;
        lifeTicks++;
        if (attackCooldown > 0) attackCooldown--;
        if (e.tickCount % 20 == 0 && suspicion > 0 && mood != Mood.HUNT) suspicion = Math.max(0, suspicion - cfg.suspicionDecayPerSecond);
        if (biasTicks > 0) biasTicks--;
        if (e.tickCount % 5 == 0) {
            hear(level, cfg);
            see(level, cfg);
        }
        if (e.tickCount % 20 == 0) lifetime(level, cfg);
        if (e.isRemoved()) return;
        if (mood == Mood.HUNT && targetPlayer(level) instanceof Player hunted) net.lal.backrooms.achieve.Hunts.after(e, "bacteria", hunted);
        switch (mood) {
            case WANDER -> wander(level, cfg);
            case LISTEN -> listen(level, cfg);
            case INVESTIGATE -> investigate(level, cfg);
            case NOTICE -> notice(level, cfg);
            case HUNT -> hunt(level, cfg);
            case SEARCH -> search(level, cfg);
            case LEAVE -> leave(level, cfg);
        }
        checkStuck();
        if (goal == null) crouchIfCramped();
    }

    private void setMood(Mood m) {
        if (m == mood) return;
        if (m == Mood.NOTICE) before = mood;
        mood = m;
        moodTicks = 0;
        e.setMood(m);
        if (m != Mood.WANDER) endAct(false);
        goal = null;
        route.reset();
        stopMoving();
        huntVoiceIn = 0;
    }

    private void setAct(Act a) {
        act = a;
        actTicks = 0;
        actPhase = 0;
        e.setAct(a);
        if (a != Act.NONE) lastAct = a;
    }

    private void endAct(boolean cooldown) {
        if (act == Act.NONE) return;
        if (cooldown && (act == Act.CORNER_WATCH || act == Act.OBSERVE))
            actReady.put(act, level().getGameTime() + 20L * (act == Act.CORNER_WATCH ? BacteriaConfig.get().cornerWatchCooldownSeconds : BacteriaConfig.get().observeCooldownSeconds));
        setAct(Act.NONE);
        trail.clear();
    }

    // ------------------------------------------------------------------ outside hooks

    void startHunt(Player p) {
        target = p.getUUID();
        lastKnown = p.position();
        scentLeft = 900;
        suspicion = 100;
        huntTicks = 0;
        setMood(Mood.HUNT);
    }

    /** Spawned out of sight: it ambles toward where the player is, as if it had simply wandered this way. */
    public void walkIn(Vec3 toward) {
        biasPoint = toward;
        biasTicks = 20 * 60 * 6;
        idleLeft = 20;
    }

    void loseTrack() {
        if (mood == Mood.HUNT) {
            e.chasesLost++;
            lostCount++;
            beginSearch();
        } else if (mood == Mood.NOTICE || mood == Mood.INVESTIGATE) beginWander(true);
    }

    void hurtBy(DamageSource source) {
        if (source.getEntity() instanceof Player p && !p.isCreative() && !p.isSpectator() && mood != Mood.HUNT) {
            target = p.getUUID();
            lastKnown = p.position();
            scentLeft = 300;
            setMood(Mood.HUNT);
        }
        BacteriaVoice.cue(e, BacteriaVoice.Cue.HURT, 1f);
    }

    void stepSound(BlockPos pos, BlockState state) {
        // its footfalls: quiet while stalking, heavy when it runs, per floor
        float vol = mood == Mood.HUNT ? 0.8f : act == Act.CORNER_WATCH || mood == Mood.NOTICE ? 0f : 0.35f;
        if (e.crawling()) {
            if (e.tickCount % 12 == 0) BacteriaVoice.cue(e, BacteriaVoice.Cue.CRAWL, 1f);
            return;
        }
        if (vol <= 0) return;
        var step = state.getSoundType().getStepSound();
        e.playSound(step, vol, 0.6f + r.nextFloat() * 0.15f);
    }

    // ------------------------------------------------------------------ the senses

    private List<Player> candidates(ServerLevel level, double range) {
        List<Player> out = new ArrayList<>(2);
        for (Player p : level.players())
            if (p.isAlive() && !p.isSpectator() && !p.isCreative() && p.distanceToSqr(e) <= range * range) out.add(p);
        return out;
    }

    private void hear(ServerLevel level, BacteriaConfig cfg) {
        int latest = BacteriaNoise.latestSeq();
        if (latest == lastSeq) return;
        for (BacteriaNoise.Event ev : BacteriaNoise.since(level, lastSeq)) {
            lastSeq = Math.max(lastSeq, ev.seq());
            if (ev.who() != null && ev.who().equals(e.getUUID())) continue;
            if (ev.kind() == BacteriaNoise.Kind.HOWL && ev.pos().distanceToSqr(e.position()) < 4) continue;
            BacteriaNoise.Heard h = BacteriaNoise.hear(level, ev, e.position().add(0, 2, 0), r);
            if (h == null) continue;
            lastNoiseTick = level.getGameTime();
            double strength = Math.min(1.0, h.clarity() * 0.8 + 0.2) * Math.min(1.0, ev.loudness() / 16.0);
            double add = 40 * strength;
            if (mood == Mood.WANDER && act != Act.NONE && act != Act.MIMIC) add *= 0.6;      // busy
            boolean close = h.distance() < 12;
            double cap = close ? 100 : 90;                    // sound alone starts a hunt only when it is high and close by
            if (mimicWait > 0 && ev.who() != null) { add *= 1.6; mimicWait = 0; }         // someone answered its knocking
            suspicion = Math.min(cap, suspicion + add);
            guess = h.guess();
            lastDist = h.distance();
            reactToSound(level, cfg, ev, h);
        }
        lastSeq = latest;
    }

    private void reactToSound(ServerLevel level, BacteriaConfig cfg, BacteriaNoise.Event ev, BacteriaNoise.Heard h) {
        switch (mood) {
            case WANDER -> {
                if (suspicion >= cfg.suspicionListen) {
                    endAct(false);
                    setMood(Mood.LISTEN);
                    listenLeft = secs(cfg.listenMinSeconds, cfg.listenMaxSeconds);
                }
            }
            case LISTEN -> { /* keeps listening; the end decides */ }
            case INVESTIGATE -> { goal = null; repath = 0; giveUpLeft = Math.max(giveUpLeft, 400); }
            case SEARCH -> {
                if (suspicion >= cfg.suspicionInvestigate) {
                    setMood(Mood.INVESTIGATE);
                    giveUpLeft = 1200;
                }
            }
            case HUNT -> {
                Player p = targetPlayer(level);
                if (p != null && ev.who() != null && ev.who().equals(p.getUUID()) && h.clarity() > 0.3) { lastKnown = ev.pos(); scentLeft = Math.max(scentLeft, cfg.scentTicks); }
            }
            default -> { }
        }
        if (mood != Mood.HUNT && suspicion >= cfg.suspicionHunt && h.distance() < 12 && ev.who() != null) {
            Player p = level.getPlayerByUUID(ev.who());
            if (p != null) { startHunt(p); lastKnown = ev.pos(); }
        }
    }

    /** True if the (valid) player is in its view: in front, in range, nothing in the way. */
    private boolean seesPlayer(Player p, BacteriaConfig cfg) {
        double d = p.distanceTo(e);
        if (d > cfg.sightRange) return false;
        Vec3 to = p.getEyePosition().subtract(e.getEyePosition());
        Vec3 look = e.getViewVector(1f);
        if (look.dot(to.normalize()) < Math.cos(Math.toRadians(75))) return false;          // behind it
        if (p.hasEffect(net.minecraft.world.effect.MobEffects.INVISIBILITY) && d > 6) return false;
        return e.getSensing().hasLineOfSight(p);
    }

    /** How long, in seconds, this player has to stay in its view before it notices them. */
    public static double noticeSeconds(Player p, double dist, double sightRange, BacteriaConfig cfg) {
        double t = cfg.noticeMinSeconds + (cfg.noticeMaxSeconds - cfg.noticeMinSeconds) * Math.min(1, dist / Math.max(1, sightRange));
        double speed = p.getDeltaMovement().horizontalDistance();
        if (p.isShiftKeyDown()) t *= 1.6;
        if (speed < 0.02) t *= 1.4;                                      // standing still
        else if (p.isSprinting()) t *= 0.6;
        else if (speed > 0.08) t *= 0.85;
        int light = p.level().getMaxLocalRawBrightness(p.blockPosition());
        if (p.level() instanceof ServerLevel in) light = Math.max(light, Lights.carried(in, p.blockPosition()));
        if (light < 4) t *= 1.7;
        else if (light < 9) t *= 1.25;
        if (holdingFlashlight(p)) t *= 0.5;
        if (dist < 8) t *= 0.7;
        return Math.max(cfg.noticeMinSeconds, Math.min(cfg.noticeMaxSeconds * 1.5, t));
    }

    private static boolean holdingFlashlight(Player p) {
        for (ItemStack s : new ItemStack[]{p.getMainHandItem(), p.getOffhandItem()})
            if (s.is(Lights.FLASHLIGHT) && Lights.isOn(s)) return true;
        return false;
    }

    private void see(ServerLevel level, BacteriaConfig cfg) {
        if (mood == Mood.HUNT || mood == Mood.LEAVE) return;
        Player best = null;
        double bd = 1e9;
        for (Player p : candidates(level, cfg.sightRange))
            if (seesPlayer(p, cfg) && p.distanceTo(e) < bd) { best = p; bd = p.distanceTo(e); }
        boolean calm = act == Act.CORNER_WATCH || act == Act.OBSERVE;
        if (best == null || (calm && bd > 7)) {
            if (noticeProgress > 0) noticeProgress = Math.max(0, noticeProgress - 10);
            if (mood == Mood.NOTICE && noticeProgress == 0) {                      // lost them before it was sure
                suspicion = Math.min(100, suspicion + 25);
                guess = lastKnown;
                setMood(before == Mood.NOTICE ? Mood.WANDER : before == Mood.HUNT ? Mood.SEARCH : before);
                if (mood == Mood.WANDER && lastKnown != null) { setMood(Mood.INVESTIGATE); giveUpLeft = 800; }
            }
            return;
        }
        lastKnown = best.position();
        target = best.getUUID();
        noticeNeeded = (int) (noticeSeconds(best, bd, cfg.sightRange, cfg) * 20);
        noticeProgress += 5;
        if (mood != Mood.NOTICE && noticeProgress >= 5) setMood(Mood.NOTICE);       // it stops dead the moment it has you in view
        else if (mood == Mood.NOTICE && noticeProgress >= Math.max(noticeNeeded, 15)) noticed(best, level, cfg);
    }

    private void noticed(Player p, ServerLevel level, BacteriaConfig cfg) {
        noticeProgress = 0;
        suspicion = 100;
        if (act == Act.NONE && r.nextDouble() < cfg.falseRetreatChance && e.distanceTo(p) > 14 && actReady.getOrDefault(Act.FALSE_RETREAT, 0L) < level.getGameTime()) {
            actReady.put(Act.FALSE_RETREAT, level.getGameTime() + 20 * 120L);
            setMood(Mood.WANDER);
            setAct(Act.FALSE_RETREAT);
            guess = p.position();
            return;
        }
        startHunt(p);
    }

    private Player targetPlayer(ServerLevel level) {
        if (target == null) return null;
        Player p = level.getPlayerByUUID(target);
        return p != null && p.isAlive() && !p.isCreative() && !p.isSpectator() ? p : null;
    }

    // ------------------------------------------------------------------ states

    private void lifetime(ServerLevel level, BacteriaConfig cfg) {
        Player near = level.getNearestPlayer(e, cfg.leaveRange);
        noPlayerTicks = near == null ? noPlayerTicks + 20 : 0;
        if (noPlayerTicks > 600) { e.discard(); BacteriaVoice.forget(e.getUUID()); return; }
        if (mood != Mood.HUNT && mood != Mood.LEAVE && lifeTicks > cfg.leaveAfterSeconds * 20 && huntTicks == 0) beginLeave();
        else if (mood != Mood.HUNT && mood != Mood.LEAVE && lifeTicks > cfg.leaveAfterSeconds * 20 * 3) beginLeave();
        if (mood == Mood.HUNT && near != null) disturbLights(level);
        else if (near != null && e.distanceTo(near) < 40 && act != Act.CORNER_WATCH && mood != Mood.LISTEN && r.nextInt(Math.max(1, cfg.lightFlickerIntervalTicks / 20 * 3)) == 0) disturbLights(level);
    }

    private void wander(ServerLevel level, BacteriaConfig cfg) {
        if (cfg.mould && e.tickCount % 400 == 0 && r.nextInt(3) == 0) BacteriaNests.place(level, e.blockPosition());   // it leaves black mould where it has been
        if (act != Act.NONE) { act(level, cfg); return; }
        if (e.tickCount % 20 == 0) maybeStartAct(level, cfg);
        if (--farHowlIn <= 0) {
            farHowlIn = secs(cfg.farHowlMinSeconds, cfg.farHowlMaxSeconds);
            if (!candidates(level, cfg.howlReach).isEmpty()) BacteriaVoice.cue(e, BacteriaVoice.Cue.FAR_HOWL, 1f);
        }
        if (goal != null) {
            if (arrived(1.8) || noRoute) {
                remember();
                goal = null;
                idleLeft = secs(cfg.idleMinSeconds, cfg.idleMaxSeconds) / (r.nextInt(3) == 0 ? 1 : 2);
                faceWallMaybe(level);
            } else if (stuckTicks > 80) { goal = null; idleLeft = 40; }
            else { driveTo(goal, goalSpeed); if (e.tickCount % 90 == 0 && r.nextInt(5) == 0) pauseNow(); }
            return;
        }
        if (--idleLeft <= 0) pickWanderGoal(level);
    }

    private void pauseNow() {
        if (act != Act.NONE || lastAct == Act.PAUSE) return;
        setAct(Act.PAUSE);
        actTicks = 0;
        stopMoving();
    }

    private void faceWallMaybe(ServerLevel level) {
        if (r.nextInt(2) != 0) return;
        Direction best = null;
        double bd = 4;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            for (int i = 1; i <= 4; i++) {
                BlockPos p = e.blockPosition().relative(d, i).above();
                if (!level.getBlockState(p).getCollisionShape(level, p).isEmpty()) { if (i < bd) { bd = i; best = d; } break; }
            }
        }
        if (best != null) wanderLook = e.getEyePosition().add(best.getStepX() * 4, 0, best.getStepZ() * 4);
    }

    private Vec3 wanderLook;

    private void pickWanderGoal(ServerLevel level) {
        wanderLook = null;
        BlockPos centre = biasTicks > 0 && biasPoint != null ? BlockPos.containing(biasPoint) : e.blockPosition();
        for (int tries = 0; tries < 8; tries++) {
            double ang = r.nextDouble() * Math.PI * 2;
            double dist = biasTicks > 0 ? 6 + r.nextDouble() * 20 : 16 + r.nextDouble() * 30;
            BlockPos p = LurkPointFinder.settle(level, (int) (centre.getX() + Math.cos(ang) * dist), e.getBlockY(), (int) (centre.getZ() + Math.sin(ang) * dist));
            if (p == null) continue;
            boolean seen = false;
            for (BlockPos q : recent) if (q.distSqr(p) < 100) { seen = true; break; }
            if (seen) continue;
            Path path = e.getNavigation().createPath(p, 0);
            if (path == null || !path.canReach()) continue;
            goal = Vec3.atBottomCenterOf(p);
            goalSpeed = 0.5 + r.nextDouble() * 0.15;
            route.reset();
            noRoute = false;
            return;
        }
        idleLeft = secs(3, 10);
    }

    private void remember() {
        recent.addLast(e.blockPosition());
        while (recent.size() > 8) recent.pollFirst();
    }

    private void listen(ServerLevel level, BacteriaConfig cfg) {
        stopMoving();
        if (guess != null) e.getLookControl().setLookAt(guess.x, e.getEyeY(), guess.z, 20, 20);
        if (--listenLeft > 0) return;
        if (suspicion >= cfg.suspicionInvestigate && guess != null) {
            setMood(Mood.INVESTIGATE);
            giveUpLeft = 1200;
            BacteriaVoice.cue(e, BacteriaVoice.Cue.GROWL, 0.6f);
        } else beginWander(false);
    }

    private int junctionIn = 80;

    private void investigate(ServerLevel level, BacteriaConfig cfg) {
        if (guess == null || --giveUpLeft <= 0) { beginWander(true); return; }
        if (arrived(2.5)) {
            stopMoving();
            if (moodTicks % 40 == 0 && r.nextInt(3) == 0) BacteriaVoice.cue(e, BacteriaVoice.Cue.SNIFF, 0.5f);
            if (e.tickCount % 30 == 0) e.setYRot(e.getYRot() + (r.nextBoolean() ? 50 : -50));
            if (moodTicks > 160 || suspicion < cfg.suspicionListen) beginWander(true);
            return;
        }
        if (--junctionIn <= 0) {                                    // stops at junctions to listen
            junctionIn = 70 + r.nextInt(90);
            if (e.tickCount % 2 == 0) { listenLeft = secs(1, 3); pauseTicks = listenLeft; }
            if (r.nextInt(4) == 0) BacteriaVoice.cue(e, BacteriaVoice.Cue.CUT_HOWL, 0.7f);
            else if (r.nextBoolean()) BacteriaVoice.cue(e, BacteriaVoice.Cue.SNIFF, 0.6f);
        }
        if (pauseTicks > 0) { pauseTicks--; stopMoving(); return; }
        driveTo(guess, 0.55);
        if (stuckTicks > 100) { guess = null; }
    }

    private int pauseTicks;

    private void notice(ServerLevel level, BacteriaConfig cfg) {
        stopMoving();
        Player p = targetPlayer(level);
        if (p != null) {
            e.getLookControl().setLookAt(p, 30, 30);
            if (moodTicks == 4) BacteriaVoice.cue(e, BacteriaVoice.Cue.INTAKE, 0.8f);
        }
        if (moodTicks > 400) setMood(Mood.WANDER);                                   // never stuck in it
    }

    private void hunt(ServerLevel level, BacteriaConfig cfg) {
        Player p = targetPlayer(level);
        if (p == null) { beginSearch(); return; }
        huntTicks++;
        boolean sees = e.getSensing().hasLineOfSight(p) && e.distanceTo(p) < cfg.sightRange * 1.5;
        if (sees) { lastKnown = p.position(); unseenTicks = 0; scentLeft = cfg.scentTicks; }
        else { unseenTicks++; if (scentLeft > 0) { scentLeft--; lastKnown = p.position(); } }
        if (!sees && (unseenTicks > cfg.loseTrackTicks || e.distanceTo(p) > cfg.giveUpDistance && scentLeft <= 0)) { loseTrack(); return; }
        if (huntTicks > 20 * 600) { loseTrack(); return; }
        double d = e.distanceTo(p);
        // intensity: far = a first howl, nearer = a harder one, very near = the roar
        if (--huntVoiceIn <= 0) {
            huntVoiceIn = 60 + r.nextInt(120);
            var cue = d > 30 ? BacteriaVoice.Cue.HUNT_HOWL_1 : d > 12 ? BacteriaVoice.Cue.HUNT_HOWL_2 : BacteriaVoice.Cue.HUNT_HOWL_3;
            if (BacteriaVoice.cue(e, cue, 1.2f)) e.setHowlTicks(40);
            else BacteriaVoice.cue(e, BacteriaVoice.Cue.BREATH, 0.7f);
        }
        if (huntVoiceIn % 20 == 0 && e.getRandom().nextInt(4) == 0) BacteriaVoice.cue(e, BacteriaVoice.Cue.BREATH, 0.6f);
        // speed: in bursts, then a short recover
        double speed = 1.0;
        if (burstLeft > 0) { burstLeft--; speed = 1.35; }
        else if (--burstCooldown <= 0) { burstLeft = 25 + r.nextInt(20); burstCooldown = 60 + r.nextInt(100); }
        else speed = 1.05;
        e.getLookControl().setLookAt(p, 30, 30);
        if (attackCooldown <= 0 && e.isWithinMeleeAttackRange(p) && sees) {
            e.doHurtTarget(level, p);
            attackCooldown = 20;
        }
        Vec3 aim = sees ? p.position() : lastKnown;
        if (aim != null && (sees || e.position().distanceToSqr(aim) > 6)) driveTo(aim, speed);
        else { stopMoving(); if (e.tickCount % 20 == 0) e.setYRot(e.getYRot() + 60 + r.nextInt(120)); }
        if (stuckTicks > 40 && e.tickCount % 20 == 0) knockSomething(level);
    }

    private void beginSearch() {
        BacteriaConfig cfg = BacteriaConfig.get();
        searchLeft = secs(cfg.searchMinSeconds, cfg.searchMaxSeconds);
        searchPoints.clear();
        setMood(Mood.SEARCH);
        suspicion = Math.max(suspicion, cfg.suspicionInvestigate);
        BacteriaVoice.cue(e, BacteriaVoice.Cue.SEARCH_CALL, 1f);
    }

    private int searchWait;

    private void search(ServerLevel level, BacteriaConfig cfg) {
        if (--searchLeft <= 0) { beginWander(true); return; }
        if (searchPoints.isEmpty() && lastKnown != null && moodTicks < 5) searchPoints.add(lastKnown);
        if (goal == null && searchWait > 0) { searchWait--; stopMoving(); if (searchWait % 30 == 0) e.setYRot(e.getYRot() + (r.nextBoolean() ? 70 : -70)); return; }
        if (goal == null) {
            if (searchPoints.isEmpty() && moodTicks > 10) {
                Vec3 c = lastKnown != null ? lastKnown : e.position();
                for (int tries = 0; tries < 12 && searchPoints.size() < 3; tries++) {         // then the rooms around
                    double ang = r.nextDouble() * Math.PI * 2, dist = 6 + r.nextDouble() * 12;
                    BlockPos p = LurkPointFinder.settle(level, (int) (c.x + Math.cos(ang) * dist), (int) c.y, (int) (c.z + Math.sin(ang) * dist));
                    if (p != null) { Path path = e.getNavigation().createPath(p, 0); if (path != null && path.canReach()) searchPoints.add(Vec3.atBottomCenterOf(p)); }
                }
            }
            if (searchPoints.isEmpty()) { if (moodTicks > 20) searchLeft = Math.min(searchLeft, 100); return; }
            goal = searchPoints.remove(0);
            goalSpeed = 0.75;
            noRoute = false;
        }
        driveTo(goal, goalSpeed);
        if (arrived(2) || stuckTicks > 80 || noRoute) { goal = null; searchWait = 40 + r.nextInt(70); if (r.nextInt(3) == 0) BacteriaVoice.cue(e, BacteriaVoice.Cue.SEARCH_GROWL, 0.8f); }
    }

    void beginWander(boolean biasNearHere) {
        BacteriaConfig cfg = BacteriaConfig.get();
        if (biasNearHere) { biasPoint = lastKnown != null ? lastKnown : e.position(); biasTicks = 20 * 60 * 3; }
        suspicion = Math.min(suspicion, cfg.suspicionListen * 0.8);
        noticeProgress = 0;
        idleLeft = secs(4, 20);
        setMood(Mood.WANDER);
        goal = null;
    }

    private void beginLeave() {
        setMood(Mood.LEAVE);
        goal = null;
    }

    private void leave(ServerLevel level, BacteriaConfig cfg) {
        if (goal == null || arrived(2) || stuckTicks > 60) {
            // walk away from every player, out of sight
            Vec3 away = e.position();
            Player p = level.getNearestPlayer(e, 200);
            Vec3 dir = p == null ? new Vec3(r.nextDouble() - 0.5, 0, r.nextDouble() - 0.5) : e.position().subtract(p.position());
            dir = new Vec3(dir.x, 0, dir.z).normalize();
            for (int i = 0; i < 6 && goal == null; i++) {
                double ang = (r.nextDouble() - 0.5) * 2.0;
                Vec3 d = dir.yRot((float) ang).scale(20 + r.nextDouble() * 20);
                BlockPos q = LurkPointFinder.settle(level, (int) (away.x + d.x), e.getBlockY(), (int) (away.z + d.z));
                if (q != null) { Path path = e.getNavigation().createPath(q, 0); if (path != null && path.canReach()) goal = Vec3.atBottomCenterOf(q); }
            }
            goalSpeed = 0.6;
            stuckTicks = 0;
        }
        if (goal != null) driveTo(goal, goalSpeed);
        // gone once nobody can see it and nobody is near
        if (moodTicks > 40 && e.tickCount % 20 == 0) {
            boolean seen = false;
            for (Player p : level.players()) if (!p.isSpectator() && (PlayerObservation.couldSee(p, e.getEyePosition(), 70) || p.distanceTo(e) < 14)) seen = true;
            if (!seen || moodTicks > 20 * 90 && !seen) { e.discard(); BacteriaVoice.forget(e.getUUID()); }
        }
    }

    // ------------------------------------------------------------------ the rarer behaviours

    private boolean actReady(Act a, ServerLevel level) {
        return a != lastAct && actReady.getOrDefault(a, 0L) <= level.getGameTime();
    }

    private void maybeStartAct(ServerLevel level, BacteriaConfig cfg) {
        if (goal != null && r.nextInt(3) != 0) return;
        List<Player> near = candidates(level, 70);
        if (near.isEmpty()) return;
        Player p = near.get(0);
        double d = e.distanceTo(p);
        if (actReady(Act.CORNER_WATCH, level) && d > 8 && d < 45 && r.nextDouble() < cfg.cornerWatchPerMinute / 60) { setAct(Act.CORNER_WATCH); target = p.getUUID(); goal = null; route.reset(); trail.clear(); return; }
        if (actReady(Act.OBSERVE, level) && d > 18 && d < 60 && r.nextDouble() < cfg.observePerMinute / 60) { setAct(Act.OBSERVE); target = p.getUUID(); goal = null; route.reset(); trail.clear(); return; }
        if (cfg.mimicry && actReady(Act.MIMIC, level) && d > 14 && d < 50 && !PlayerObservation.couldSee(p, e.getEyePosition(), 70) && r.nextDouble() < 0.4 / 60) {
            actReady.put(Act.MIMIC, level.getGameTime() + 20 * 150L);
            setAct(Act.MIMIC);
            target = p.getUUID();
        }
    }

    private void act(ServerLevel level, BacteriaConfig cfg) {
        actTicks++;
        Player p = targetPlayer(level);
        switch (act) {
            case PAUSE -> { stopMoving(); if (actTicks > 40 + (e.getId() % 40)) setAct(Act.NONE); }
            case VOCALISE -> { stopMoving(); if (actTicks > 40) setAct(Act.NONE); }
            case MIMIC -> mimic(level, cfg, p);
            case CORNER_WATCH -> cornerWatch(level, cfg, p);
            case OBSERVE -> observe(level, cfg, p);
            case FALSE_RETREAT -> falseRetreat(level, cfg, p);
            case RETREAT -> retreat(level);
            default -> setAct(Act.NONE);
        }
    }

    /** How many of its head, middle and feet this player has a clear line to. */
    private int visibleParts(Player p) {
        int n = 0;
        double h = e.getBbHeight();
        for (double f : new double[]{0.95, 0.5, 0.08})
            if (PlayerObservation.clearLine(p.level(), p.getEyePosition(), e.position().add(0, h * f, 0), p)) n++;
        return n;
    }

    private void cornerWatch(ServerLevel level, BacteriaConfig cfg, Player p) {
        if (p == null || actTicks > 20 * 120) { setAct(Act.NONE); return; }
        double d = e.distanceTo(p);
        if (actPhase == 0) {                                                // approach, quietly, until it is half in view
            if (actTicks % 40 == 0) trail.addLast(e.position());
            while (trail.size() > 12) trail.pollFirst();
            if (d > 48 || d < 6 || actTicks > 20 * 50) { setAct(Act.NONE); return; }
            int parts = e.tickCount % 5 == 0 ? visibleParts(p) : -1;
            if (parts >= 1 && parts <= 2 && d >= 7 && d <= 24) { actPhase = 1; actTicks = 0; stopMoving(); watchStare = 0; return; }
            if (parts == 3) { actPhase = 2; actTicks = 0; return; }       // fully in view too soon: back out
            driveTo(p.position(), 0.45);
            return;
        }
        if (actPhase == 1) {                                                // watching: still and silent
            stopMoving();
            e.getLookControl().setLookAt(p, 12, 12);
            if (e.tickCount % 5 == 0) {
                if (PlayerObservation.isLookingAt(p, e, 40) || PlayerObservation.viewDot(p, e.position().add(0, 2, 0)) > 0.97) watchStare += 5; else watchStare = Math.max(0, watchStare - 2);
            }
            if (d < 9 || watchStare > 55 || actTicks > 20 * (20 + (e.getId() % 40))) { actPhase = 2; actTicks = 0; }
            return;
        }
        retreat(level);                                                      // steps back out of view
        if (act == Act.NONE) { actReady.put(Act.CORNER_WATCH, level.getGameTime() + 20L * cfg.cornerWatchCooldownSeconds); }
    }

    private int watchStare;

    /** Walks back along where it came from until the player can't see it. */
    private void retreat(ServerLevel level) {
        Player p = targetPlayer(level);
        if (act != Act.RETREAT && act != Act.CORNER_WATCH && act != Act.OBSERVE) return;
        Vec3 back = trail.isEmpty() ? null : trail.peekLast();
        boolean hidden = p == null || !PlayerObservation.couldSee(p, e.getEyePosition(), 70);
        if (hidden && actTicks > 20) {
            stopMoving();
            if (actTicks > 80) { if (act != Act.CORNER_WATCH && act != Act.OBSERVE) setAct(Act.NONE); else endAct(true); }
            return;
        }
        if (back != null && e.position().distanceToSqr(back) < 4) trail.pollLast();
        else if (back != null) driveTo(back, 0.6);
        else if (p != null) { Vec3 away = e.position().subtract(p.position()).normalize().scale(10); driveTo(e.position().add(away), 0.6); }
        if (actTicks > 20 * 25) endAct(true);
    }

    private void observe(ServerLevel level, BacteriaConfig cfg, Player p) {
        if (p == null || actTicks > 20 * 150) { setAct(Act.NONE); return; }
        double d = e.distanceTo(p);
        if (actPhase == 0) {
            if (actTicks % 40 == 0) trail.addLast(e.position());
            while (trail.size() > 16) trail.pollFirst();
            if (actTicks > 20 * 60 || d < 15) { setAct(Act.NONE); return; }
            int parts = e.tickCount % 5 == 0 ? visibleParts(p) : -1;
            if (parts == 3 && d >= 18 && d <= 48 && PlayerObservation.couldSee(p, e.getEyePosition(), 60)) { actPhase = 1; actTicks = 0; stopMoving(); return; }
            driveTo(p.position(), 0.5);
            return;
        }
        if (actPhase == 1) {
            stopMoving();
            e.getLookControl().setLookAt(p, 10, 10);
            if (d < 14 || actTicks > 20 * (8 + e.getId() % 17)) { actPhase = 2; actTicks = 0; }
            return;
        }
        retreat(level);
    }

    private void falseRetreat(ServerLevel level, BacteriaConfig cfg, Player p) {
        if (actPhase == 0) {                                                // turns and walks off, as if it hadn't noticed
            if (actTicks == 1) { Vec3 from = lastKnown != null ? lastKnown : e.position(); goal = null; fleeFrom = from; }
            Vec3 away = e.position().subtract(fleeFrom).normalize().scale(14);
            driveTo(e.position().add(away), 0.6);
            if (actTicks > 20 * 14 || stuckTicks > 60) { actPhase = 1; actTicks = 0; stopMoving(); }
        } else {                                                            // then it comes back round to where you were
            if (actTicks > 20 * 4) { setAct(Act.NONE); guess = p != null ? p.position() : fleeFrom; suspicion = 80; setMood(Mood.INVESTIGATE); giveUpLeft = 1600; }
        }
    }

    private Vec3 fleeFrom = Vec3.ZERO;

    private void mimic(ServerLevel level, BacteriaConfig cfg, Player p) {
        stopMoving();
        if (actTicks == 20) {
            mimicCry = r.nextDouble() < cfg.mimicChance;
            if (mimicCry) BacteriaVoice.cue(e, BacteriaVoice.Cue.MIMIC_CRY, 0.9f);
            mimicWait = 20 * 12;
            BacteriaNoise.emit(level, e.position(), 14, BacteriaNoise.Kind.MIMIC, e.getUUID());
        }
        if (!mimicCry && (actTicks == 20 || actTicks == 29 || actTicks == 36)) BacteriaVoice.cue(e, BacteriaVoice.Cue.KNOCK, 1f);   // three knocks, like a hand
        if (mimicWait > 0) mimicWait--;
        if (actTicks > 20 * 14) { mimicWait = 0; setAct(Act.NONE); }
    }

    private boolean mimicCry;

    private void knockSomething(ServerLevel level) {
        BacteriaVoice.cue(e, BacteriaVoice.Cue.PANEL_KNOCK, 1f);
        disturbLights(level);
    }

    private void disturbLights(ServerLevel level) {
        BlockPos at = e.blockPosition();
        int found = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int tries = 0; tries < 24 && found < 2; tries++) {
            p.set(at.getX() + r.nextInt(13) - 6, at.getY(), at.getZ() + r.nextInt(13) - 6);
            for (int dy = 2; dy <= 13; dy++) {
                p.setY(at.getY() + dy);
                BlockState s = level.getBlockState(p);
                if (s.getBlock() instanceof LightPanelBlock || s.getBlock() instanceof FlickeringLightBlock) {
                    if (LightPanelBlock.disturb(level, p.immutable(), 2 + r.nextInt(12))) found++;
                    break;
                }
                if (!s.isAir()) break;
            }
        }
    }

    // ------------------------------------------------------------------ moving

    private boolean arrived(double within) {
        Vec3 g = goal != null ? goal : guess;
        return g == null || e.position().distanceToSqr(g.x, e.getY(), g.z) < within * within;
    }

    private void stopMoving() {
        e.getNavigation().stop();
        goal = null;
        stuckTicks = 0;
        e.setSprinting(false);
    }

    /** True if the walker's body is somewhere with under three blocks of room. */
    private boolean cramped(ServerLevel level, BlockPos feet) {
        for (int dy = 0; dy < 3; dy++)
            if (!level.getBlockState(feet.above(dy)).getCollisionShape(level, feet.above(dy)).isEmpty()) return true;
        return false;
    }

    private void crouchIfCramped() {
        if (e.crawling() && e.tickCount % 10 == 0 && !cramped(level(), e.blockPosition().above(0).offset(0, 0, 0)) ) e.setCrawling(false);
    }

    /**
     * Walks toward {@code to}: the vanilla path when it can, {@link FootRoute} otherwise; drops into
     * the crawl pose before a 2-high gap and stands up after it.
     */
    void driveTo(Vec3 to, double speed) {
        ServerLevel level = level();
        BacteriaConfig cfg = BacteriaConfig.get();
        goal = goal == null ? to : goal;
        repath--;
        boolean needCrawl = e.crawling();
        if (repath <= 0) {
            repath = 8 + r.nextInt(5);
            BlockPos gp = BlockPos.containing(to);
            BlockPos w = route.nextTo(level, e, gp, FootRoute.STAND, 4);
            if (w == null) { noRoute = e.position().distanceToSqr(to) > 9 && stuckTicks > 20; w = gp; }
            else noRoute = false;
            needCrawl = routeTight(level, w);
            if (needCrawl != e.crawling()) e.setCrawling(needCrawl);
            double sp = speed;                                   // crawling slows it through e.setCrawling (an attribute modifier)
            Path direct = e.getNavigation().createPath(w.getX() + 0.5, w.getY(), w.getZ() + 0.5, 0);
            if (direct != null) e.getNavigation().moveTo(direct, sp);
            else e.getNavigation().moveTo(w.getX() + 0.5, w.getY(), w.getZ() + 0.5, sp);
        }
        if (wanderLook != null && mood == Mood.WANDER) wanderLook = null;
    }

    private boolean routeTight(ServerLevel level, BlockPos waypoint) {
        Vec3 a = e.position(), b = Vec3.atBottomCenterOf(waypoint);
        for (int i = 0; i <= 4; i++) {
            Vec3 q = a.lerp(b, i / 4.0);
            BlockPos f = BlockPos.containing(q.x, q.y + 0.1, q.z);
            if (cramped(level, f)) return true;
        }
        return route.tightAt(waypoint);
    }

    /** Never stays stuck for long: nudges, then re-routes, then crouches or picks another way. */
    private void checkStuck() {
        if (goal == null && e.getNavigation().isDone()) { stuckTicks = 0; stuckNow = 0; return; }
        if (--stuckCheckIn > 0) return;
        stuckCheckIn = 10;
        Vec3 here = e.position();
        if (stuckCheckAt != null && here.distanceToSqr(stuckCheckAt) < 0.04 && goal != null && !arrived(2.0)) stuckTicks += 10;
        else stuckTicks = 0;
        stuckCheckAt = here;
        stuckNow = stuckTicks;
        stuckMax = Math.max(stuckMax, stuckTicks);
        if (stuckTicks == 30) { repath = 0; route.reset(); }
        else if (stuckTicks == 50) {                                    // shuffle sideways
            Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            e.getNavigation().moveTo(e.getX() + side.getStepX() * 2, e.getY(), e.getZ() + side.getStepZ() * 2, 0.8);
        } else if (stuckTicks == 70) { e.setCrawling(!e.crawling()); repath = 0; route.reset(); }
        else if (stuckTicks == 90) { e.getNavigation().stop(); repath = 0; route.reset(); }
    }

    // ------------------------------------------------------------------ debug

    public String describe() {
        return mood + (act != Act.NONE ? "/" + act : "") + " s" + (int) suspicion;
    }

    public Vec3 guessPos() { return guess; }
    public Vec3 lastKnownPos() { return lastKnown; }
    public double suspicion() { return suspicion; }
    public Vec3 goalPos() { return goal; }

    /** Test hook: put it in a state directly. */
    public void forceMood(Mood m) {
        setMood(m);
    }

    /** Test hook: make it believe a noise at {@code pos}. */
    public void forceGuess(Vec3 pos, double suspicion) {
        this.guess = pos;
        this.suspicion = suspicion;
    }

    public Mood mood() { return mood; }
    public Act act() { return act; }

    /** Test hook: be in the middle of this behaviour. */
    public void forceAct(Act a, Player target) {
        setMood(Mood.WANDER);
        setAct(a);
        if (target != null) this.target = target.getUUID();
    }

    /** Test hook: stand still (wandering) for this long. */
    public void hold(int ticks) { idleLeft = ticks; goal = null; }

    public int noticeProgress() { return noticeProgress; }
    public int noticeNeeded() { return noticeNeeded; }
}
