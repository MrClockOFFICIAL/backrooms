package net.lal.backrooms.momo.mind;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.ai.LurkPointFinder;
import net.lal.backrooms.momo.ai.MomoState;
import net.lal.backrooms.momo.ai.PlayerObservation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Carrying out what the deception engine chose. A tactic runs on top of her state: while one is under way her state's own
 * behaviour waits; when it ends it says what happens next (often: she goes the moment nobody's looking).
 */
public final class Tactics {
    private Tactics() {}

    /** Starts a tactic. */
    public static void start(MomoEntity momo, ServerPlayer target, Tactic t) {
        RandomSource r = momo.getRandom();
        momo.tactic = t;
        momo.tacticTicks = 0;
        momo.tacticPos = null;
        momo.tacticEntity = null;
        momo.getNavigation().stop();
        switch (t) {
            case HOLD -> { momo.tacticLength = 80 + r.nextInt(200); momo.setFrozen(true); }
            case STEP_TOWARD -> { momo.tacticLength = 60 + r.nextInt(80); momo.setFrozen(false);
                Vec3 to = momo.position().add(target.position().subtract(momo.position()).normalize().scale(Math.min(6, momo.distanceTo(target) - 3)));
                momo.tacticPos = to; }
            case TURN_AWAY -> { momo.tacticLength = 100 + r.nextInt(220); momo.setFrozen(true); }
            case WALK_OFF -> { momo.tacticLength = 300; momo.setFrozen(false);
                BlockPos away = LurkPointFinder.find((ServerLevel) momo.level(), target, momo.position(), 10, 22, LurkPointFinder.Visibility.HIDDEN, null, r);
                momo.tacticPos = away == null ? null : Vec3.atBottomCenterOf(away); }
            case WATCH_ELSE -> { momo.tacticLength = 120 + r.nextInt(260); momo.setFrozen(true); focus(momo, target, r); }
            case STAND_STILL -> { momo.tacticLength = 40 + r.nextInt(120); momo.setFrozen(true); }
            case TURN_AROUND -> { momo.tacticLength = 200; momo.setFrozen(false);
                Vec3 back = momo.position().add(momo.position().subtract(target.position()).normalize().scale(10));
                momo.tacticPos = back; }
            case INVESTIGATE -> { momo.tacticLength = 400; momo.setFrozen(false); }
            case SILENCE_IT -> { momo.tacticLength = 600; momo.setFrozen(false); }
            default -> momo.tactic = null;
        }
    }

    /** Runs the tactic under way: the state to switch to, or null to carry on with the state's own behaviour (the tactic is over). */
    public static MomoState tick(MomoEntity momo, ServerPlayer target) {
        Tactic t = momo.tactic;
        if (t == null) return null;
        int tt = ++momo.tacticTicks;
        double d = momo.distanceTo(target);
        boolean seen = momo.isObservedNow();
        switch (t) {
            case HOLD -> {
                momo.getNavigation().stop();
                momo.getLookControl().setLookAt(target, 30, 30);
                if (d < 2.2) return end(momo, "held_close", MomoState.VANISHING);
                if (tt >= momo.tacticLength && !seen) return end(momo, "held", MomoState.VANISHING);   // gone the moment you look away
            }
            case STEP_TOWARD -> {
                momo.getLookControl().setLookAt(target, 30, 30);
                if (tt % 10 == 1 && momo.tacticPos != null && d > 3.5) momo.getNavigation().moveTo(momo.tacticPos.x, momo.tacticPos.y, momo.tacticPos.z, 0.35);
                if (d <= 3.5 || momo.getNavigation().isDone() && tt > 20) { momo.getNavigation().stop(); momo.setFrozen(true); }
                if (tt >= momo.tacticLength && !seen) return end(momo, "stepped_closer", MomoState.VANISHING);
            }
            case TURN_AWAY -> {
                momo.getNavigation().stop();
                Vec3 away = momo.position().add(momo.position().subtract(target.position()).normalize().scale(5));
                momo.getLookControl().setLookAt(away.x, momo.getEyeY(), away.z);
                momo.setYBodyRot(yawTo(momo.position(), away));
                if (d < 2.5) return end(momo, "turned_away_close", MomoState.VANISHING);
                if (tt >= momo.tacticLength && !seen) return end(momo, "turned_away", MomoState.VANISHING);
            }
            case WALK_OFF, TURN_AROUND -> {
                if (momo.tacticPos == null) return end(momo, "walked_off", MomoState.VANISHING);
                if (tt % 20 == 1) momo.getNavigation().moveTo(momo.tacticPos.x, momo.tacticPos.y, momo.tacticPos.z, t == Tactic.TURN_AROUND ? 0.7 : 0.55);
                boolean out = !PlayerObservation.couldSee(target, momo.getEyePosition(), 64);
                if (out && tt > 30 || momo.getNavigation().isDone() && tt > 40 || tt >= momo.tacticLength)
                    return end(momo, t == Tactic.TURN_AROUND ? "hunt_turned_around" : "walked_off", MomoState.VANISHING);
            }
            case WATCH_ELSE -> {
                momo.getNavigation().stop();
                Entity e = momo.tacticEntity;
                if (e != null && e.isAlive()) momo.getLookControl().setLookAt(e, 20, 20);
                else if (momo.tacticPos != null) momo.getLookControl().setLookAt(momo.tacticPos.x, momo.tacticPos.y, momo.tacticPos.z);
                if (d < 3) return end(momo, "watched_elsewhere_close", MomoState.VANISHING);
                if (tt >= momo.tacticLength) { momo.tactic = null; return null; }   // and back to whatever she was doing
            }
            case STAND_STILL -> {
                momo.getNavigation().stop();
                momo.getLookControl().setLookAt(target, 30, 30);
                if (tt >= momo.tacticLength) {
                    momo.tactic = null;
                    momo.setFrozen(false);
                    // she might simply go on with it, or not
                    return momo.getRandom().nextFloat() < 0.5f ? end(momo, "hunt_stood_still", MomoState.VANISHING) : null;
                }
            }
            case SILENCE_IT -> {
                var b = momo.silencing;
                if (b == null || tt >= momo.tacticLength) return end(momo, "phonk", MomoState.VANISHING);
                Vec3 at = b.panel() != null ? b.at() : target.position();
                momo.getLookControl().setLookAt(b.panel() != null ? at : target.getEyePosition());
                if (tt % 10 == 1) momo.getNavigation().moveTo(at.x, at.y, at.z, 0.7);
                double r = b.panel() != null ? 3.2 : 2.6;
                if (momo.position().distanceTo(at) < r || momo.getEyePosition().distanceTo(at) < r) {
                    PhonkRage.breakIt((ServerLevel) momo.level(), momo, b);
                    momo.silencing = null;
                    return end(momo, "phonk", MomoState.VANISHING);
                }
                if (net.lal.backrooms.cassette.Broadcasts.near(target, 32) == null && tt > 40) return end(momo, "phonk", MomoState.VANISHING);      // they turned it off
            }
            case INVESTIGATE -> {
                if (momo.tacticPos == null) return end(momo, "hunt_lost", MomoState.VANISHING);
                if (tt % 20 == 1) momo.getNavigation().moveTo(momo.tacticPos.x, momo.tacticPos.y, momo.tacticPos.z, 0.9);
                if (momo.hasLineOfSight(target) && d < 16) {                       // found them: the hunt goes on
                    momo.tactic = null;
                    momo.lostSightTicks = 0;
                    momo.outcome = "hunt_found_again";
                    investigationsThatFound++;
                    return null;
                }
                if (momo.position().distanceTo(momo.tacticPos) < 2 && tt > 60 || tt >= momo.tacticLength) return end(momo, "hunt_lost", MomoState.VANISHING);
            }
            default -> momo.tactic = null;
        }
        return momo.tactic == null ? null : momo.brainState();
    }

    /** How long (ticks) someone has kept still or low, out of her sight, before she thinks of it; and test hooks. */
    static final int HIDDEN_FOR = 100;
    public static int rungOut;

    /** Once a second from her brain: someone she's after is hiding close by. In a sly, searching or angry mood she sometimes makes their phone give them away. */
    public static void ringOut(MomoEntity momo, ServerPlayer p) {
        var cfg = net.lal.backrooms.momo.config.MomoConfig.get().phone;
        boolean hidden = momo.brainState() != MomoState.OBSERVING && !momo.hasLineOfSight(p) && momo.distanceTo(p) <= cfg.buzzHearing
                && (p.isCrouching() || p.getKnownMovement().horizontalDistanceSqr() < 1e-4);
        momo.hiddenTicks = hidden ? momo.hiddenTicks + 20 : 0;
        if (momo.hiddenTicks != HIDDEN_FOR) return;                                           // once each time they hide
        Personality.Disposition d = momo.personality().now;
        if (d != Personality.Disposition.DECEPTIVE && d != Personality.Disposition.INVESTIGATIVE && d != Personality.Disposition.AGGRESSIVE) return;
        if (!cfg.buzz || momo.getRandom().nextDouble() >= cfg.buzzTacticChance) return;
        if (net.lal.backrooms.momo.phone.PhoneSupport.ringOut(p)) {
            rungOut++;
            BehavioralMemory.get(((ServerLevel) momo.level()).getServer()).did(p.getUUID(), "hiding:" + Tactic.RING_OUT.name());
        }
    }

    static MomoState end(MomoEntity momo, String outcome, MomoState next) {
        momo.outcome = outcome;
        momo.tactic = null;
        return next;
    }

    /** Test hook. */
    public static int investigationsThatFound;

    static float yawTo(Vec3 from, Vec3 to) {
        return (float) (Mth.atan2(to.z - from.z, to.x - from.x) * Mth.RAD_TO_DEG) - 90f;
    }

    // ---------------------------------------------------------------- what else she might watch

    /** Picks something other than her target to watch: another creature or player, a computer, a doorway, a bare wall, an empty corridor. */
    static void focus(MomoEntity momo, ServerPlayer target, RandomSource r) {
        ServerLevel level = (ServerLevel) momo.level();
        Personality.Disposition disp = momo.personality().now;
        List<Entity> others = level.getEntities(momo, new AABB(momo.blockPosition()).inflate(20), e -> e instanceof LivingEntity && e != target && e.isAlive());
        BlockPos here = momo.blockPosition();
        BlockPos computer = null, door = null;
        for (BlockPos q : BlockPos.betweenClosed(here.offset(-12, -2, -12), here.offset(12, 3, 12))) {
            var st = level.getBlockState(q);
            if (computer == null && (st.is(net.lal.backrooms.rdd.RddInstall.MONITOR) || st.getBlock() instanceof net.lal.backrooms.rdd.RddBlocks.Computer || st.getBlock() instanceof net.lal.backrooms.gate.GateBlocks.Computer)) computer = q.immutable();
            if (door == null && BackroomsMod.DOOR_FRAMES.contains(st.getBlock())) door = q.immutable();
            if (computer != null && door != null) break;
        }
        List<Runnable> options = new ArrayList<>();
        List<Double> weights = new ArrayList<>();
        if (!others.isEmpty()) {
            Entity e = others.get(r.nextInt(others.size()));
            options.add(() -> momo.tacticEntity = e);
            weights.add(disp == Personality.Disposition.CURIOUS || disp == Personality.Disposition.INVESTIGATIVE ? 3.0 : 1.5);
        }
        if (computer != null) {
            BlockPos c = computer;
            options.add(() -> momo.tacticPos = Vec3.atCenterOf(c));
            weights.add(disp == Personality.Disposition.CURIOUS ? 2.5 : 1.2);
        }
        if (door != null) {
            BlockPos dd = door;
            options.add(() -> momo.tacticPos = Vec3.atCenterOf(dd).add(0, 0.8, 0));
            weights.add(1.2);
        }
        // a bare wall close by, or straight down an empty corridor
        Direction dir = Direction.Plane.HORIZONTAL.getRandomDirection(r);
        BlockPos wall = here.above();
        for (int k = 1; k < 7; k++) {
            wall = here.above().relative(dir, k);
            if (!level.getBlockState(wall).getCollisionShape(level, wall).isEmpty()) break;
        }
        BlockPos w = wall;
        options.add(() -> momo.tacticPos = Vec3.atCenterOf(w));
        weights.add(disp == Personality.Disposition.DETACHED ? 3.0 : 1.0);
        Vec3 down = momo.getEyePosition().add(Vec3.atLowerCornerOf(dir.getUnitVec3i()).scale(14));
        options.add(() -> momo.tacticPos = down);
        weights.add(disp == Personality.Disposition.WATCHFUL || disp == Personality.Disposition.DETACHED ? 2.0 : 1.0);
        double sum = 0;
        for (double x : weights) sum += x;
        double x = r.nextDouble() * sum;
        for (int i = 0; i < options.size(); i++) {
            x -= weights.get(i);
            if (x < 0) { options.get(i).run(); return; }
        }
        options.getLast().run();
    }

    // ---------------------------------------------------------------- how you got away, and where she'll look next time

    /** How this player just got away from her (from where they are now against where she lost them). */
    public static String escapeKind(ServerLevel level, ServerPlayer target, MomoEntity momo) {
        Vec3 lost = momo.memory.lastKnownPlayerPos != null ? momo.memory.lastKnownPlayerPos : momo.position();
        if (Math.abs(target.getY() - momo.getY()) >= 3) return "floors";
        int solid = 0, n = 0;
        BlockPos p = target.blockPosition();
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-3, 0, -3), p.offset(3, 2, 3))) {
            n++;
            if (!level.getBlockState(q).getCollisionShape(level, q).isEmpty()) solid++;
        }
        if (solid > n * 0.45) return "small_room";
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-3, 0, -3), p.offset(3, 2, 3)))
            if (BackroomsMod.DOOR_FRAMES.contains(level.getBlockState(q).getBlock())) return "doorway";
        if (target.position().distanceTo(lost) > 20) return "distance";
        return "corners";
    }

    /**
     * Where to look, having lost them: if the way they're getting away now is their habit, she knows it (she's seen it before), and
     * goes straight for where they've gone; if not, she only has where she last saw them.
     */
    public static Vec3 searchSpot(ServerLevel level, ServerPlayer target, MomoEntity momo, String habit, String now) {
        if (habit != null && habit.equals(now)) {
            BlockPos near = LurkPointFinder.hiddenNearby(level, target, 3, 9, 3, momo.getRandom());
            if (near != null) return Vec3.atBottomCenterOf(near);
        }
        return momo.memory.lastKnownPlayerPos;
    }
}
