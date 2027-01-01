package net.lal.backrooms.clock;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import net.lal.backrooms.clock.TownDay.Stop;
import net.lal.backrooms.clock.TownDay.Where;
import net.lal.backrooms.clock.TownFolk.Person;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

/** A resident getting on with their day: along the pavement, through the door (shutting it after them), up the stairs and into their chair. */
final class ResidentGoal extends Goal {
    private final ClockManEntity c;
    /** How far along the way they are; -1 still on the way to its beginning. */
    double far = 1e9;
    int index = -1;
    private Stop settled;
    private int stuck, wait;
    private final List<BlockPos> doors = new ArrayList<>();
    private BlockPos aim;

    ResidentGoal(ClockManEntity c) {
        this.c = c;
        setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
    }

    private boolean free() {
        long t = c.level().getGameTime();
        return c.resident >= 0 && !c.chasing && c.panicUntil <= t && c.worshipUntil <= t && c.level() == (TownLives.now == null ? null : TownLives.now.L);
    }

    @Override
    public boolean canUse() { return free(); }
    @Override
    public boolean canContinueToUse() { return free(); }
    @Override
    public boolean requiresUpdateEveryTick() { return true; }
    @Override
    public void stop() { up(); c.getNavigation().stop(); aim = null; }

    /** In their place: in the chair, in the bed, at the bench. */
    void settle(Stop s) {
        settled = s;
        boolean on = s.act() == ClockManEntity.SIT || s.act() == ClockManEntity.SLEEP;
        c.setNoGravity(on);
        c.noPhysics = on;
        boolean near = bedside(s) && c.distanceToSqr(Vec3.atBottomCenterOf(s.at())) < 5;
        if (!near) c.setPos(s.at().getX() + .5, s.at().getY() + (on && s.act() == ClockManEntity.SIT ? .02 : 0), s.at().getZ() + .5);
        c.setDeltaMovement(Vec3.ZERO);
        c.setYRot(s.face().toYRot());
        c.yBodyRot = c.yHeadRot = c.getYRot();
        c.act = s.act();
        stuck = 0;
        if (bedside(s) && !near && c.level() instanceof ServerLevel L) beside(L);
    }

    /** Up and about in their own room, with nowhere to sit: next to the bed, not on it. */
    private boolean bedside(Stop s) { return s.act() == ClockManEntity.IDLE && s.at().equals(c.home); }

    /** Up out of it, onto the floor beside it. */
    void up() {
        if (settled == null) return;
        boolean on = c.noPhysics;
        settled = null;
        c.act = ClockManEntity.IDLE;
        c.setNoGravity(false);
        c.noPhysics = false;
        if (!on || !(c.level() instanceof ServerLevel L)) return;
        beside(L);
    }

    /** Whether somebody else is in that place already. */
    boolean taken(ServerLevel L, BlockPos at) {
        for (ClockManEntity o : TownLives.now.live.values()) if (o != c && o.isAlive() && o.life.settled != null && o.life.settled.at().equals(at) && o.level() == L) return true;
        return false;
    }

    /** Onto the floor next to where they are. */
    void beside(ServerLevel L) {
        BlockPos b = c.blockPosition();
        for (int r = 1; r <= 2; r++) for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            BlockPos p = b.offset(dx, 0, dz);
            if (Math.max(Math.abs(dx), Math.abs(dz)) == r && room(L, p) && !L.getBlockState(p.below()).getCollisionShape(L, p.below()).isEmpty()) { c.setPos(p.getX() + .5, p.getY(), p.getZ() + .5); return; }
        }
    }

    /** To the nearest window of the room, on this side of it. */
    void window(ServerLevel L) {
        BlockPos b = c.blockPosition();
        double best = 1e9;
        BlockPos at = null;
        for (BlockPos p : BlockPos.betweenClosed(b.offset(-6, 1, -6), b.offset(6, 1, 6))) {
            if (!TownCanvas.window(L.getBlockState(p))) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos q = p.relative(d).below();
                double e = q.distSqr(b);
                if (e >= best || !room(L, q) || L.getBlockState(q.below()).getCollisionShape(L, q.below()).isEmpty()) continue;
                if (L.clip(new net.minecraft.world.level.ClipContext(c.getEyePosition(), Vec3.atCenterOf(q.above()), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, c)).getType() != net.minecraft.world.phys.HitResult.Type.MISS) continue;
                best = e;
                at = q;
            }
        }
        if (at != null) c.setPos(at.getX() + .5, at.getY(), at.getZ() + .5);
    }

    private static boolean room(ServerLevel L, BlockPos p) {
        for (int k = 0; k < 3; k++) if (!L.getBlockState(p.above(k)).getCollisionShape(L, p.above(k)).isEmpty()) return false;
        return true;
    }

    @Override
    public void tick() {
        if (!(c.level() instanceof ServerLevel L)) return;
        TownLives lives = TownLives.now;
        Person q = lives.person(c);
        if (q == null) { c.discard(); return; }
        if (TownThirteen.on(L)) return;
        doors(L);
        if (wait > 0) { wait--; return; }
        if (c.talking > L.getGameTime()) { c.getNavigation().stop(); return; }
        if (c.tickCount % 5 != 0) return;
        Where w = lives.where(q);
        if (w.gone()) { if (!lives.seen(c.position().add(0, 1.2, 0), 20)) { c.discard(); lives.live.remove(q.id); } return; }
        if (w.index() != index) {                                                                   // something else to do now
            index = w.index();
            far = w.walking() ? -1 : 1e9;
            up();
            stuck = 0;
        }
        if (settled != null) {
            if (settled == w.stop() || settled.at().equals(w.stop().at()) && settled.act() == w.stop().act()) return;
            up();
        }
        if (w.walking() || far < 1e8) walk(L, lives, w);
        else inside(L, lives, w.stop());
    }

    private void walk(ServerLevel L, TownLives lives, Where w) {
        TownRoads.Way way = w.way();
        if (way == null) { far = 1e9; return; }                                                      // it's time to be there: straight in
        double late = w.far() - Math.max(0, far);
        if (late > 30 && !lives.seen(c.position().add(0, 1.2, 0), 30) && !lives.seen(new Vec3(w.x(), w.y() + 1.2, w.z()), 30)) {
            far = w.far();
            c.setPos(w.x(), w.y(), w.z());
        }
        if (far < 0) {
            double[] s = way.point(0);
            if (c.distanceToSqr(s[0], c.getY(), s[1]) < 5 && Math.abs(c.getY() - TownPlan.Y) < 1.2) far = 0;
            else { go(new BlockPos((int) Math.floor(s[0]), TownPlan.Y, (int) Math.floor(s[1])), 1.35); unstick(lives, s[0], s[1]); return; }
        }
        while (far < way.length()) { double[] n = way.point(far + 2); if (c.distanceToSqr(n[0], c.getY(), n[1]) > 9) break; far += 1; }
        if (far >= way.length() - .1) { far = 1e9; return; }
        double[] t = way.point(Math.min(way.length(), far + 7));
        go(new BlockPos((int) Math.floor(t[0]), TownPlan.Y, (int) Math.floor(t[1])), late > 12 ? 1.75 : late > -3 ? 1.38 : 1.0);
        unstick(lives, w.x(), w.z());
    }

    private void unstick(TownLives lives, double x, double z) {
        stuck = c.getDeltaMovement().horizontalDistanceSqr() < 4e-4 ? stuck + 5 : 0;
        if (stuck < 100) return;
        aim = null;
        if (stuck >= 160 && !lives.seen(c.position().add(0, 1.2, 0), 20)) { c.setPos(x, TownPlan.Y, z); stuck = 0; far = Math.max(0, far); }
    }

    private void inside(ServerLevel L, TownLives lives, Stop s) {
        BlockPos at = s.at();
        double d = c.distanceToSqr(at.getX() + .5, at.getY(), at.getZ() + .5);
        if (d < (bedside(s) || s.act() == ClockManEntity.SIT || s.act() == ClockManEntity.SLEEP ? 5 : .8)) {
            if (taken(L, at)) { c.act = ClockManEntity.IDLE; c.getNavigation().stop(); return; }              // stand by
            c.getNavigation().stop();
            settle(s);
            return;
        }
        go(at, 1.2);
        stuck = c.getDeltaMovement().horizontalDistanceSqr() < 4e-4 ? stuck + 5 : 0;
        if (stuck >= 120) {
            aim = null;
            if (!lives.seen(c.position().add(0, 1.2, 0), 16) && !lives.seen(Vec3.atCenterOf(at), 16) && !taken(L, at)) settle(s);
        }
    }

    private void go(BlockPos to, double speed) {
        if (to.equals(aim) && !c.getNavigation().isDone()) { c.getNavigation().setSpeedModifier(speed); return; }
        aim = to;
        c.getNavigation().moveTo(to.getX() + .5, to.getY(), to.getZ() + .5, speed);
    }

    /** Opens what is in the way and shuts it behind. */
    private void doors(ServerLevel L) {
        Path p = c.getNavigation().getPath();
        if (p != null && !p.isDone() && c.tickCount % 2 == 0) for (int k = 0; k < 2 && p.getNextNodeIndex() + k < p.getNodeCount(); k++) {
            BlockPos b = p.getNodePos(p.getNextNodeIndex() + k);
            BlockState s = L.getBlockState(b);
            if (s.getBlock() instanceof TownBlocks.Door && !s.getValue(TownBlocks.Door.OPEN) && c.distanceToSqr(Vec3.atBottomCenterOf(b)) < 7) {
                TownDoors.swing(L, b, true);
                doors.add(TownDoors.foot(b, s));
            }
        }
        if (doors.isEmpty() || c.tickCount % 5 != 0) return;
        doors.removeIf(b -> {
            if (c.distanceToSqr(Vec3.atBottomCenterOf(b)) < 4) return false;
            if (!L.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new net.minecraft.world.phys.AABB(b).inflate(.6, 1, .6)).isEmpty() && c.distanceToSqr(Vec3.atBottomCenterOf(b)) < 100) return false;
            TownDoors.swing(L, b, false);
            return true;
        });
    }

    Stop settled() { return settled; }

    /** Goals are asked for before the entity's own fields are made: this one finds the real one when it is needed. */
    static final class Late extends Goal {
        private final ClockManEntity c;
        Late(ClockManEntity c) { this.c = c; setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK)); }
        @Override
        public boolean canUse() { return c.life.canUse(); }
        @Override
        public boolean canContinueToUse() { return c.life.canContinueToUse(); }
        @Override
        public boolean requiresUpdateEveryTick() { return true; }
        @Override
        public void stop() { c.life.stop(); }
        @Override
        public void tick() { c.life.tick(); }
    }
}
