package net.lal.backrooms.clock;

import java.util.EnumSet;
import java.util.List;
import java.util.Random;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.AABB;

/**
 * The Clockwork Suburbs' day and its residents (Beta 1.1, stage 4). One town day is 40 minutes (48000 ticks, 2000 a "hour"; it starts at
 * 07:00). Residents are made near players, one per unclaimed home point, with a job and a workplace chosen from what stands near their
 * home; they sleep indoors at night, go to work, work, spend the evening in a park (or near home) and go home, each shifted up to an hour
 * from the town clock. Police and soldiers patrol near their post, security stands at their gate.
 */
public final class ClockSchedule {
    private ClockSchedule() {}

    public static final int TICKS_PER_HOUR = 2000;
    public static final int NEAR_MIN = 20, NEAR_MAX = 80, WANT = 14;

    /** Test hook: a fixed hour (negative: off). */
    public static volatile float hourOverride = -1f;

    /** Town time in hours, 0 to 24. */
    public static float hour(ServerLevel L) {
        if (hourOverride >= 0f) return hourOverride;
        return ((L.getGameTime() / (float) TICKS_PER_HOUR) + 7f) % 24f;
    }

    public static void tick(ServerLevel L) {
        net.lal.backrooms.baylin.BaylinDirector.suburbs(L);
        if (L.getGameTime() % 100 == 51) tunnelCrew(L, SuburbData.get(L));
        if (L.getGameTime() % 60 == 7) traffic(L);
        if (L.getGameTime() % 30 != 0) return;
        SuburbData data = SuburbData.get(L);
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator()) continue;
            BlockPos at = p.blockPosition();
            AABB box = new AABB(at).inflate(NEAR_MAX, 30, NEAR_MAX);
            if (L.getEntitiesOfClass(ClockManEntity.class, box).size() >= WANT) continue;
            List<SuburbData.Point> homes = data.near("home", at, NEAR_MAX);
            if (homes.isEmpty()) continue;
            Random r = new Random(L.getGameTime() * 31 + p.getId());
            SuburbData.Point h = homes.get(r.nextInt(homes.size()));
            double d = Math.sqrt(h.pos().distSqr(at));
            if (d < NEAR_MIN || data.claimed(h.pos())) continue;
            data.claim(h.pos());
            spawn(L, data, h.pos(), r);
        }
    }

    /** Cars: up to six near each player, put on a road lane 36 to 70 blocks off (a fifth of them police cars). */
    private static void traffic(ServerLevel L) {
        SuburbData data = SuburbData.get(L);
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator() || p.getY() < Suburb.GROUND - 4) continue;
            BlockPos at = p.blockPosition();
            if (L.getEntitiesOfClass(CarEntity.class, new AABB(at).inflate(130, 20, 130)).size() >= 6) continue;
            Random r = new Random(L.getGameTime() * 13 + p.getId());
            int axis = r.nextInt(2), dir = r.nextBoolean() ? 1 : -1;
            double ang = r.nextDouble() * Math.PI * 2, dist = 36 + r.nextDouble() * 34;
            double wx = p.getX() + Math.cos(ang) * dist, wz = p.getZ() + Math.sin(ang) * dist;
            int line = Math.round((float) ((axis == 1 ? wx : wz) / Suburb.CELL));                 // the nearest road of that direction
            double along = axis == 1 ? wz : wx;
            if (Math.abs(line) > Suburb.RADIUS || Math.abs(along) > (Suburb.RADIUS + 1) * Suburb.CELL) continue;
            int ci = Suburb.cellOf(axis == 1 ? line * Suburb.CELL : along), cj = Suburb.cellOf(axis == 1 ? along : line * Suburb.CELL);
            if (!data.has(ci, cj)) continue;
            CarEntity c = ClockMen.CAR.create(L, EntitySpawnReason.NATURAL);
            if (c == null) continue;
            c.place(axis, dir, line, along, r.nextInt(5) == 0 ? 4 : r.nextInt(4));
            if (!L.getEntitiesOfClass(CarEntity.class, c.getBoundingBox().inflate(6)).isEmpty() || L.getBlockState(c.blockPosition().below()).isAir()) continue;
            L.addFreshEntity(c);
        }
    }

    /** Maintenance crews (hard hats) and security guards in the utility tunnels, only near a player who is down there. */
    private static void tunnelCrew(ServerLevel L, SuburbData data) {
        for (ServerPlayer p : L.players()) {
            if (p.isSpectator() || p.getY() > Suburb.GROUND - 4) continue;
            BlockPos at = p.blockPosition();
            if (L.getEntitiesOfClass(ClockManEntity.class, new AABB(at).inflate(60, 12, 60), x -> x.tunnel).size() >= 3) continue;
            List<SuburbData.Point> pts = data.near("tunnelpt", at, 70);
            List<SuburbData.Point> mil = data.near("milpt", at, 40);
            if (pts.isEmpty() && mil.isEmpty()) continue;
            Random r = new Random(L.getGameTime() * 17 + p.getId());
            boolean soldier = !mil.isEmpty() && (pts.isEmpty() || r.nextInt(3) > 0);          // the military tunnels are held by soldiers
            SuburbData.Point pt = soldier ? mil.get(r.nextInt(mil.size())) : pts.get(r.nextInt(pts.size()));
            if (pt.pos().distSqr(at) < (soldier ? 5 : 18) * (soldier ? 5 : 18)) continue;
            if (soldier && !L.getEntitiesOfClass(ClockManEntity.class, new AABB(pt.pos()).inflate(8), x -> x.tunnel).isEmpty()) continue;
            ClockManEntity e = ClockMen.TYPE.create(L, EntitySpawnReason.NATURAL);
            if (e == null) continue;
            e.tunnel = true;
            e.setKind(r.nextInt(3));
            e.setJob(soldier ? Occupation.SOLDIER : r.nextInt(3) == 0 ? Occupation.SECURITY : new Occupation[]{Occupation.ELECTRICIAN, Occupation.PLUMBER, Occupation.TECHNICIAN}[r.nextInt(3)]);
            e.setPos(pt.pos().getX() + 0.5, pt.pos().getY(), pt.pos().getZ() + 0.5);
            L.addFreshEntity(e);
        }
    }

    private static void spawn(ServerLevel L, SuburbData data, BlockPos home, Random r) {
        ClockManEntity e = ClockMen.TYPE.create(L, EntitySpawnReason.NATURAL);
        if (e == null) return;
        e.home = home;
        e.shift = r.nextFloat() * 2f - 1f;
        e.setKind(r.nextInt(3));
        Occupation job = Occupation.RESIDENT;
        BlockPos work = null;
        int roll = r.nextInt(100);
        String kind = roll < 35 ? "shop" : roll < 40 ? "police" : roll < 45 ? "basegate" : roll < 48 ? "gate" : roll < 58 ? "park"
                : roll < 62 ? "hospital" : roll < 66 ? "school" : roll < 69 ? "firestation" : roll < 72 ? "postoffice" : roll < 75 ? "library" : roll < 78 ? "townhall" : "";
        if (!kind.isEmpty()) {
            List<SuburbData.Point> w = data.near(kind, home, 200);
            if (!w.isEmpty()) {
                work = w.get(r.nextInt(w.size())).pos();
                job = switch (kind) {
                    case "shop" -> new Occupation[]{Occupation.CASHIER, Occupation.GROCER, Occupation.SHOP_MANAGER, Occupation.STOCKROOM, Occupation.COOK, Occupation.WAITER, Occupation.CLERK, Occupation.OFFICE, Occupation.ACCOUNTANT}[r.nextInt(9)];
                    case "police" -> r.nextInt(5) == 0 ? Occupation.ADMIN : Occupation.POLICE;
                    case "basegate" -> Occupation.SOLDIER;
                    case "gate" -> Occupation.SECURITY;
                    case "hospital" -> r.nextInt(4) == 0 ? Occupation.RECEPTIONIST : Occupation.MEDIC;
                    case "school" -> new Occupation[]{Occupation.TEACHER, Occupation.TEACHER, Occupation.SCHOOL_ADMIN, Occupation.JANITOR}[r.nextInt(4)];
                    case "firestation" -> Occupation.FIREFIGHTER;
                    case "postoffice" -> r.nextInt(5) == 0 ? Occupation.CLERK : Occupation.POSTAL;
                    case "library" -> Occupation.LIBRARIAN;
                    case "townhall" -> new Occupation[]{Occupation.MUNICIPAL, Occupation.ADMIN, Occupation.OFFICE}[r.nextInt(3)];
                    default -> new Occupation[]{Occupation.LANDSCAPER, Occupation.GARDENER, Occupation.PARK_WORKER}[r.nextInt(3)];
                };
            }
        }
        e.work = work;
        e.setJob(job);
        e.hasKey = job == Occupation.SOLDIER && r.nextInt(4) == 0;       // one soldier in four carries the base locker key
        e.patrols = job.law() && job != Occupation.SECURITY || job == Occupation.PARK_WORKER;
        e.setPos(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
        e.setYRot(r.nextFloat() * 360f);
        L.addFreshEntity(e);
    }

    /** What a resident does with the hours of the day. */
    public static class DayGoal extends Goal {
        private final ClockManEntity e;
        private BlockPos target;
        private int next, stuck;
        private net.minecraft.world.phys.Vec3 lastPos = net.minecraft.world.phys.Vec3.ZERO;

        public DayGoal(ClockManEntity e) {
            this.e = e;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return e.home != null && !e.chasing && e.level().getGameTime() >= e.panicUntil && e.level().getGameTime() >= e.worshipUntil;
        }

        @Override
        public boolean canContinueToUse() {
            return canUse();
        }

        @Override
        public void tick() {
            if (--next > 0) return;
            next = 40;
            ServerLevel L = (ServerLevel) e.level();
            float h = (hour(L) + e.shift + 24f) % 24f;
            BlockPos dest;
            boolean linger = false;
            if (h < 6.5f || h >= 20.5f) dest = e.home;
            else if (h < 8f) dest = e.work != null ? e.work : e.home;
            else if (h < 17f) { dest = e.work != null ? e.work : e.home; linger = e.work != null; }
            else {
                SuburbData d = SuburbData.get(L);
                List<SuburbData.Point> parks = d.near("park", e.home, 150);
                dest = (!parks.isEmpty() && (e.getId() % 2 == 0)) ? parks.get(0).pos() : e.home;
            }
            if (e.patrols && e.work != null && h >= 8f && h < 17f && e.getRandom().nextInt(3) == 0)      // police, soldiers and park crews walk a round
                dest = e.work.offset(e.getRandom().nextInt(25) - 12, 0, e.getRandom().nextInt(25) - 12);
            target = dest;
            double dist = e.position().distanceTo(net.minecraft.world.phys.Vec3.atBottomCenterOf(dest));
            if (dist > 3.0) {
                e.getNavigation().moveTo(dest.getX() + 0.5, dest.getY(), dest.getZ() + 0.5, 0.9);
                // stuck? after a few checks without moving, step them to the target when nobody is looking
                if (e.position().distanceToSqr(lastPos) < 0.6) stuck++; else stuck = 0;
                lastPos = e.position();
                if (stuck >= 6 && L.getNearestPlayer(e, 24) == null) { e.teleportTo(dest.getX() + 0.5, dest.getY(), dest.getZ() + 0.5); stuck = 0; }
            } else if (linger || h >= 20.5f || h < 6.5f) {
                if (linger && !e.patrols) {                                      // at their post: busy, and shuffling about the room now and then
                    e.workUntil = L.getGameTime() + 80;
                    if (e.getRandom().nextInt(3) == 0) {
                        BlockPos s = dest.offset(e.getRandom().nextInt(7) - 3, 0, e.getRandom().nextInt(7) - 3);
                        e.getNavigation().moveTo(s.getX() + 0.5, s.getY(), s.getZ() + 0.5, 0.45);
                    } else e.getNavigation().stop();
                } else e.getNavigation().stop();
            }
        }
    }
}
