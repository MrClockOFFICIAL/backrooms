package net.lal.backrooms.level1.halls;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.SurvivorEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/** The Wayfinders' patrols: four or five of them, round about their settlement, looking for whoever's lost. They'll take you there if you like, and leave cloth where there wasn't any. */
public final class Patrols {
    private Patrols() {}

    private static final int COMING = 0, TALKING = 1, LEADING = 2, LEAVING = 3;

    private static final class Patrol {
        final UUID who;
        final List<SurvivorEntity> all = new ArrayList<>();
        final Bases.Base home;
        /** Where the first has just walked, newest first: the rest walk there after. */
        final ArrayDeque<Vec3> trail = new ArrayDeque<>();
        CompletableFuture<List<Vec3>> route;
        int doing = COMING, since, next, stuck, lost;
        /** How far off it was when last looked at. */
        double off = Double.MAX_VALUE;

        Patrol(UUID who, Bases.Base home) { this.who = who; this.home = home; }
        SurvivorEntity first() { return all.getFirst(); }
        void set(int d) { doing = d; since = 0; }
    }

    private static final List<Patrol> OUT = new ArrayList<>();
    private static final Map<UUID, Long> NEXT = new HashMap<>();
    /** Test hooks: how many there've been, and how many got somebody home. */
    public static int count, home;

    static void forget() { OUT.clear(); NEXT.clear(); }

    /** Whether one of them could take you home. */
    static boolean free(SurvivorEntity e) { return OUT.stream().anyMatch(a -> a.all.contains(e) && a.doing == TALKING); }

    static String come(ServerPlayer p, SurvivorEntity e) {
        for (Patrol a : OUT) if (a.all.contains(e) && a.doing == TALKING) {
            List<Vec3> way = a.route == null || !a.route.isDone() ? null : a.route.getNow(null);
            if (a.route != null && !a.route.isDone()) return "Give us a moment. We're working out the way.";
            if (way == null || way.isEmpty()) return Lines.LOST[p.getRandom().nextInt(Lines.LOST.length)];
            a.set(LEADING);
            a.next = 0;
            p.sendOverlayMessage(Component.literal("\"" + Lines.WAY[p.getRandom().nextInt(Lines.WAY.length)] + "\""));
            return null;
        }
        return "We're off home ourselves.";
    }

    static void tick(ServerLevel L) {
        for (var it = OUT.iterator(); it.hasNext(); ) if (step(L, it.next())) it.remove();
        HallsConfig c = HallsConfig.get();
        long now = L.getGameTime();
        if (now % 40 != 11 || c.patrolMinutes <= 0 || !c.settlements || Level1.noEvents) return;
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator() || Level1.inCorridors(p) || Bases.in(p) != null) continue;
            Bases.Base a = Bases.of(L).nearest(Bases.WAYFINDERS, p.getX(), p.getZ());
            if (a == null || a.far(p.getX(), p.getZ()) > c.patrolReach || a.far(p.getX(), p.getZ()) < 90) continue;
            long due = NEXT.computeIfAbsent(p.getUUID(), q -> now + soon(c, L.getRandom()));
            if (due - now > c.patrolMinutes * 1200 * 2) NEXT.put(p.getUUID(), due = now + soon(c, L.getRandom()));   // (another world's clock)
            if (now < due || Level1.blackout() || Settlements.standing(p, Bases.WAYFINDERS) <= Settlements.SHUNNED || OUT.stream().anyMatch(o -> o.who.equals(p.getUUID()))) continue;
            if (send(L, p, a)) NEXT.put(p.getUUID(), now + soon(c, L.getRandom()));
        }
    }

    private static long soon(HallsConfig c, RandomSource r) { return (long) (c.patrolMinutes * 1200 * (.6 + .8 * r.nextDouble())); }

    /** One sets out for somebody, from out of their sight. */
    public static boolean send(ServerLevel L, ServerPlayer p, Bases.Base home) {
        RandomSource r = L.getRandom();
        int y = Halls.floorY(Halls.floorOf(p.getY() + .5));
        for (int t = 0; t < 40; t++) {
            double a = r.nextDouble() * Math.PI * 2, d = 40 + r.nextDouble() * 20;
            BlockPos at = BlockPos.containing(p.getX() + Math.cos(a) * d, y, p.getZ() + Math.sin(a) * d);
            if (!room(L, at) || seen(p, Vec3.atCenterOf(at))) continue;
            Patrol o = new Patrol(p.getUUID(), home);
            int n = HallsConfig.get().patrolLeast + r.nextInt(HallsConfig.get().patrolMost - HallsConfig.get().patrolLeast + 1), q = r.nextInt(100);
            for (int k = 0; k < n; k++) {
                BlockPos b = at;
                for (int s = 0; k > 0 && s < 20; s++) { b = at.offset(r.nextInt(7) - 3, 0, r.nextInt(7) - 3); if (room(L, b)) break; b = at; }
                SurvivorEntity e = Settlements.make(L, Bases.WAYFINDERS, SurvivorEntity.PATROL, q + k, b);
                if (e == null) return false;
                e.led = true;
                o.all.add(e);
                L.addFreshEntity(e);
            }
            OUT.add(o);
            count++;
            return true;
        }
        return false;
    }

    private static boolean room(ServerLevel L, BlockPos q) {
        return L.isLoaded(q) && L.isPositionEntityTicking(q) && Level1.hall(L, q) && L.getBlockState(q).getCollisionShape(L, q).isEmpty() && L.getBlockState(q.above()).getCollisionShape(L, q.above()).isEmpty() && !L.getBlockState(q.below()).getCollisionShape(L, q.below()).isEmpty();
    }

    private static boolean seen(ServerPlayer p, Vec3 at) {
        return L(p).clip(new net.minecraft.world.level.ClipContext(p.getEyePosition(), at.add(0, 1, 0), net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, p)).getType() == net.minecraft.world.phys.HitResult.Type.MISS;
    }
    private static ServerLevel L(ServerPlayer p) { return p.level(); }

    /** One tick of one. True: it's over. */
    private static boolean step(ServerLevel L, Patrol a) {
        a.all.removeIf(e -> !e.isAlive() || e.isRemoved());
        if (a.all.isEmpty()) return true;
        a.since++;
        ServerPlayer p = L.getServer().getPlayerList().getPlayer(a.who);
        SurvivorEntity f = a.first();
        boolean gone = p == null || p.level() != L || !p.isAlive() || f.distanceTo(p) > 100;
        if (gone && (p == null || p.level() != L || ++a.lost > 100)) { a.all.forEach(e -> e.discard()); return true; }
        if (!gone) a.lost = 0;
        if (gone || a.all.stream().anyMatch(SurvivorEntity::angry)) return false;                              // (they're busy)
        boolean flat = f.distanceToSqr(p) < 36 && f.hasLineOfSight(p);
        switch (a.doing) {
            case COMING -> {
                if (flat) {
                    a.set(TALKING);
                    f.getNavigation().stop();
                    p.sendOverlayMessage(Component.literal(Lines.MET[L.getRandom().nextInt(Lines.MET.length)]));
                    a.route = Route.find(L, p.blockPosition(), a.home.gate().south(4));
                    break;
                }
                double off = f.distanceTo(p);
                if (a.since % 100 == 0) {                                                                     // (no nearer than five seconds ago: something's between them that the short way can't see round)
                    if (a.route == null && off > a.off - 2 && p.onGround()) { a.route = Route.find(L, f.blockPosition(), p.blockPosition()); a.next = 0; a.stuck = 0; }
                    a.off = off;
                }
                List<Vec3> way = a.route == null ? List.of() : a.route.getNow(List.of());
                if (a.next < way.size()) {
                    along(a, f, way, .6);
                    if (off < 12 && a.since % 20 == 1 && f.hasLineOfSight(p)) {                                 // (seen across a drop isn't the same as there)
                        var near = f.getNavigation().createPath(p, 0);
                        if (near != null && near.canReach()) { a.route = null; a.off = Double.MAX_VALUE; f.getNavigation().moveTo(near, .6); }
                    }
                }
                else {
                    if (a.route != null && a.route.isDone()) { a.route = null; a.off = Double.MAX_VALUE; }
                    if (a.since % 20 == 1) f.getNavigation().moveTo(p, .6);
                }
                follow(a, f.position(), .7);
                if (a.since > 1800) a.set(LEAVING);
            }
            case TALKING -> {
                f.getLookControl().setLookAt(p);
                if (f.distanceTo(p) > 12 && a.since > 100 || a.since > 1800) { cloth(L, f.blockPosition()); a.set(LEAVING); }
            }
            case LEADING -> {
                List<Vec3> way = a.route.getNow(List.of());
                if (a.home.has(p.getX(), p.getY(), p.getZ(), 0) || a.next >= way.size() && f.distanceToSqr(p) < 64) {
                    Settlements.add(p, Bases.WAYFINDERS, Settlements.ESCORTED);
                    p.sendOverlayMessage(Component.literal(Lines.HERE[L.getRandom().nextInt(Lines.HERE.length)]));
                    home++;
                    net.lal.backrooms.achieve.Feats.fire(net.lal.backrooms.achieve.Feats.HAPPENED, p, "escorted");
                    a.set(LEAVING);
                    break;
                }
                double behind = f.distanceTo(p);
                if (behind > 14 || Math.abs(f.getY() - p.getY()) > 8) {
                    f.getLookControl().setLookAt(p);
                    if (a.since % 300 == 0 && behind < 40) p.sendOverlayMessage(Component.literal(Lines.WAIT[L.getRandom().nextInt(Lines.WAIT.length)]));
                    if (behind > 30 && a.since % 20 == 0) a.lost += 2;
                } else if (a.next < way.size()) along(a, f, way, .62);
                follow(a, f.position(), .75);
            }
            default -> {
                if (a.since % 40 == 1) { Vec3 d = f.position().subtract(p.position()).multiply(1, 0, 1).normalize(); f.getNavigation().moveTo(f.getX() + d.x * 20, f.getY(), f.getZ() + d.z * 20, .55); }
                follow(a, f.position(), .7);
                if (a.since > 60 && a.all.stream().noneMatch(e -> e.distanceTo(p) < 24 || seen(p, e.position())) || a.since > 1200 && f.distanceTo(p) > 20) { a.all.forEach(e -> e.discard()); return true; }
            }
        }
        return false;
    }

    /** The first of them, along a way that's been worked out. */
    private static void along(Patrol a, SurvivorEntity f, List<Vec3> way, double speed) {
        Vec3 to = way.get(a.next);
        double over = Math.hypot(to.x - f.getX(), to.z - f.getZ());
        if (over < .5 && Math.abs(to.y - f.getY()) < 1.3) { a.next++; a.stuck = 0; return; }
        f.step(to, speed);
        if (++a.stuck > 100 + over * 12) { f.snapTo(to.x, to.y, to.z, f.getYRot(), 0); a.next++; a.stuck = 0; }                                   // (whatever it caught on)
    }

    /** The rest walk where the first did, a few steps apart. */
    private static void follow(Patrol a, Vec3 at, double speed) {
        if (a.trail.isEmpty() || a.trail.peekFirst().distanceToSqr(at) > .36) a.trail.addFirst(at);
        while (a.trail.size() > 40) a.trail.removeLast();
        List<Vec3> l = new ArrayList<>(a.trail);
        for (int k = 1; k < a.all.size(); k++) {
            SurvivorEntity e = a.all.get(k);
            int want = Math.min(l.size() - 1, k * 3 + 1), near = 0;
            for (int q = 0; q < l.size(); q++) if (l.get(q).distanceToSqr(e.position()) < l.get(near).distanceToSqr(e.position())) near = q;
            if (near <= want) continue;
            Vec3 to = l.get(Math.max(want, near - 2));
            if (e.distanceToSqr(l.get(near)) > 16) { if (e.tickCount % 20 == 0) e.getNavigation().moveTo(to.x, to.y, to.z, speed); }
            else e.step(to, speed);
        }
    }

    /** A piece of cloth tied to the nearest pillar that has none, and something left under it. */
    private static void cloth(ServerLevel L, BlockPos by) {
        int y = Halls.floorY(Halls.floorOf(by.getY() + .5));
        BlockPos best = null;
        Direction way = Direction.NORTH;
        for (BlockPos q : BlockPos.betweenClosed(by.getX() - 10, y + 1, by.getZ() - 10, by.getX() + 10, y + 1, by.getZ() + 10)) {
            if (L.getBlockState(q).is(HallBlocks.CLOTH)) return;
            if (!L.getBlockState(q).is(HallBlocks.PILLAR)) continue;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos n = q.relative(d);
                if (L.getBlockState(n).isAir() && L.getBlockState(n.below()).isAir() && L.getBlockState(n.above()).isAir() && (best == null || n.distSqr(by) < best.distSqr(by))) { best = n.immutable(); way = d; }
            }
        }
        if (best == null) return;
        L.setBlock(best, Halls.facing(HallBlocks.CLOTH, way).setValue(HallBlocks.GROUP, Bases.WAYFINDERS), Block.UPDATE_ALL);
        L.setBlock(best.below(), Halls.facing(HallBlocks.PARCEL, way).setValue(HallBlocks.GROUP, Bases.WAYFINDERS).setValue(HallBlocks.FULL, true), Block.UPDATE_ALL);
    }

    /** Test hooks. */
    public static void dismiss() { OUT.forEach(a -> a.all.forEach(e -> e.discard())); OUT.clear(); }
    public static SurvivorEntity first(ServerPlayer p) { return OUT.stream().filter(a -> a.who.equals(p.getUUID())).map(Patrol::first).findFirst().orElse(null); }
    public static String reach(ServerPlayer p) {
        SurvivorEntity f = first(p);
        if (f == null) return "nobody";
        StringBuilder b = new StringBuilder();
        b.append("\n").append(Route.reach(L(p), f.blockPosition(), p.blockPosition())).append("\n").append(Route.reach(L(p), p.blockPosition(), f.blockPosition()));
        return b.toString();
    }
    public static String tell(ServerPlayer p) {
        return OUT.stream().filter(a -> a.who.equals(p.getUUID())).map(a -> { var f = a.first(); var n = f.getNavigation().getPath(); return "since " + a.since + ", lost " + a.lost + ", " + f.position() + ", " + (int) f.distanceTo(p) + " from " + p.position() + (p.onGround() ? "" : " (in the air)") + ", angry " + a.all.stream().filter(SurvivorEntity::angry).count() + ", ticks " + f.tickCount + ", path " + (n == null ? "none" : n.getNextNodeIndex() + "/" + n.getNodeCount() + " to " + n.getTarget().toShortString() + (n.canReach() ? "" : " (part of the way)")); }).findFirst().orElse("none");
    }
    public static String state(ServerPlayer p) { return OUT.stream().filter(a -> a.who.equals(p.getUUID())).map(a -> a.doing + " " + a.next + "/" + (a.route == null ? "-" : !a.route.isDone() ? "?" : a.route.getNow(List.of()).size()) + " of " + a.all.size()).findFirst().orElse("none"); }
}
