package net.lal.backrooms.clock;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

/** The town's traffic: lanes on every ring road and avenue the plan has put road on, joined up at the crossings; cars near players; and the buses' timetable. They drive on the right. */
public final class TownCars {
    private TownCars() {}

    private static final double CORNER = 10;

    /** A stretch of lane from one crossing to the next, then the bend at the end of it into the one that follows. */
    static final class Leg {
        final TownPlan p;
        /** On ring {@code ring} from avenue {@code dial} going {@code way} (1 with the clock); or on avenue {@code dial} from ring {@code ring} going out (1) or in (-1). */
        final boolean round;
        final int ring, dial, way;
        final double length;
        final List<Leg> after = new ArrayList<>();
        /** For a bend: where it starts and ends. */
        private final double[] a, b;

        Leg(TownPlan p, boolean round, int ring, int dial, int way) {
            this.p = p; this.round = round; this.ring = ring; this.dial = dial; this.way = way;
            a = b = null;
            length = round ? Math.toRadians(30) * lane() - 2 * CORNER : TownPlan.RINGS[ring + (way > 0 ? 1 : 0)][0] - TownPlan.RINGS[ring - (way > 0 ? 0 : 1)][0] - 2 * CORNER;
        }

        private Leg(Leg from, Leg to) {
            p = from.p; round = to.round; ring = to.ring; dial = to.dial; way = to.way;
            a = from.at(from.length);
            b = to.at(0);
            double d = Math.hypot(b[0] - a[0], b[1] - a[1]), t = Mth.degreesDifferenceAbs((float) a[2], (float) b[2]);
            length = d * (t > 45 ? 1.13 : 1);
            after.add(to);
        }

        boolean bend() { return a != null; }
        double pace() { return bend() && Mth.degreesDifferenceAbs((float) a[2], (float) b[2]) > 45 ? .55 : 1; }

        private double lane() { return TownPlan.RINGS[ring][0] - way * (TownPlan.RINGS[ring][1] >= 11 ? 2.7 : TownPlan.RINGS[ring][1] >= 9 ? 2.2 : 1.75); }

        /** x, z and heading, so far along. */
        double[] at(double s) {
            if (a != null) {
                double k = Mth.clamp(s / length, 0, 1), d = Math.hypot(b[0] - a[0], b[1] - a[1]) * .4, ra = Math.toRadians(a[2]), rb = Math.toRadians(b[2]);
                double x1 = a[0] - Math.sin(ra) * d, z1 = a[1] + Math.cos(ra) * d, x2 = b[0] + Math.sin(rb) * d, z2 = b[1] - Math.cos(rb) * d, u = 1 - k;
                double x = u * u * u * a[0] + 3 * u * u * k * x1 + 3 * u * k * k * x2 + k * k * k * b[0], z = u * u * u * a[1] + 3 * u * u * k * z1 + 3 * u * k * k * z2 + k * k * k * b[1];
                return new double[]{x, z, a[2] + Mth.wrapDegrees(b[2] - a[2]) * (k * k * (3 - 2 * k))};
            }
            if (round) {
                double r = lane(), t = Math.toRadians(dial * 30) + way * (CORNER + s) / r;
                // heading: with the clock at XII is east (yaw -90), and round from there
                return new double[]{Math.sin(t) * r, -Math.cos(t) * r, Math.toDegrees(t) + (way > 0 ? -90 : 90)};
            }
            double r = TownPlan.RINGS[ring][0] + way * (CORNER + s), t = Math.toRadians(dial * 30), off = way * 2.9;                // on the right going the way it goes
            return new double[]{Math.sin(t) * r + Math.cos(t) * off, -Math.cos(t) * r + Math.sin(t) * off, Math.toDegrees(t) + (way > 0 ? 180 : 0)};
        }

        int from() { return ring * 12 + dial; }
        int to() { return round ? ring * 12 + Math.floorMod(dial + way, 12) : (ring + way) * 12 + dial; }

        /** The bend at the end, chosen: straight on most often, and the busy avenue draws them. */
        Leg next(RandomSource r, int busy) {
            if (after.isEmpty()) return this;
            if (bend()) return after.get(0);
            double all = 0;
            double[] w = new double[after.size()];
            for (int i = 0; i < w.length; i++) {
                Leg g = after.get(i);
                double turn = Mth.degreesDifferenceAbs((float) g.a[2], (float) g.b[2]);
                all += w[i] = (turn > 120 ? .02 : turn > 40 ? .8 : 2) * (!g.round && g.dial == busy ? 5 : 1);
            }
            double u = r.nextDouble() * all;
            for (int i = 0; i < w.length; i++) if ((u -= w[i]) <= 0) return after.get(i);
            return after.get(0);
        }
    }

    private record Net(TownPlan p, List<Leg> legs, List<Leg> round) {}
    private static volatile Net net;

    static Net net(TownPlan p) {
        Net n = net;
        if (n != null && n.p == p) return n;
        List<Leg> all = new ArrayList<>();
        for (int way : new int[]{1, -1}) for (int d = 0; d < 12; d++) for (int r = 0; r < TownPlan.RINGS.length; r++) {
            all.add(new Leg(p, true, r, d, way));
            if (r + way >= 0 && r + way < TownPlan.RINGS.length) all.add(new Leg(p, false, r, d, way));
        }
        all.removeIf(g -> !clear(g));
        // only what leads on to somewhere, whichever way you come
        for (boolean did = true; did; ) did = all.removeIf(g -> all.stream().noneMatch(o -> o.from() == g.to() && !back(g, o)));
        for (Leg g : all) for (Leg o : all) if (o.from() == g.to() && !back(g, o)) { Leg b = new Leg(g, o); if (clear(b)) g.after.add(b); }
        for (boolean did = true; did; ) { did = all.removeIf(g -> g.after.isEmpty()); for (Leg g : all) did |= g.after.removeIf(b -> !all.contains(b.after.get(0))); }
        // the buses go round the fourth ring with the clock
        List<Leg> round = new ArrayList<>();
        for (int d = 0; d < 12; d++) for (Leg g : all) if (g.round && g.ring == 3 && g.way == 1 && g.dial == d) { round.add(g); for (Leg b : g.after) if (b.round && b.ring == 3 && b.way == 1) round.add(b); }
        return net = new Net(p, List.copyOf(all), round.size() == 24 ? List.copyOf(round) : List.of());
    }

    private static boolean back(Leg a, Leg b) { return a.round == b.round && a.way != b.way && (a.round ? a.ring == b.ring : a.dial == b.dial); }

    private static boolean clear(Leg g) {
        for (double s = 0; s <= g.length; s += 1.5) {
            double[] q = g.at(s);
            double r = Math.toRadians(q[2]);
            for (double o : new double[]{-.9, 0, .9}) {
                byte k = g.p.ground((int) Math.floor(q[0] + Math.cos(r) * o), (int) Math.floor(q[1] + Math.sin(r) * o));
                if (k != TownPlan.ROAD && k != TownPlan.LINE && !(g.bend() && (k == TownPlan.KERB || k == TownPlan.PAVED))) return false;
            }
        }
        return true;
    }

    public static int legs(TownPlan p) { return net(p).legs.size(); }
    static List<Leg> round(TownPlan p) { return net(p).round; }
    private static double sum;
    private static Object summed;
    static double roundLength(TownPlan p) {
        List<Leg> l = round(p);
        if (summed != l) { double d = 0; for (Leg g : l) d += g.length; sum = d; summed = l; }
        return sum;
    }

    /** The avenue the hour hand lies along: the one everybody's driving on. */
    static int busy(ServerLevel L) { return Math.floorMod((int) Math.round(TownTime.hour(L)), 12); }

    // ------------------------------------------------------------------ the buses: once round in two hours of the town's, one every half hour

    static final int BUSES = 4;
    /** Where bus {@code n} should be: how far round, and whether it's standing at a stop. Null when it isn't running. */
    record Due(double far, boolean stop, int at) {}

    private static double smooth = -1;
    private static long tickOf = -1;
    /** The town's clock with its fractions: it moves on only every third tick. */
    static double clock(ServerLevel L) {
        long now = L.getGameTime(), t = L.getDefaultClockTime();
        if (now != tickOf) {
            smooth += TownTime.perTick() * Mth.clamp(now - tickOf, 0, 5);
            tickOf = now;
            if (smooth < t || smooth > t + 1.01) smooth = Mth.clamp(smooth, t, t + 1);
        }
        return smooth;
    }

    static Due due(TownPlan p, double clock, int n) {
        double hour = Mth.positiveModulo(clock + 6000, 24000) / 1000;
        List<Leg> l = round(p);
        if (hour < 6 || hour >= 21 || l.isEmpty()) return null;
        double t = Mth.positiveModulo(hour / 2 + (double) n / BUSES, 1) * 12;                          // in stops from the XII's
        int i = (int) t;
        double k = t - i, stand = .24, far = 0;
        for (int j = 0; j < i * 2; j++) far += l.get(j).length;
        double leg = l.get(i * 2).length + l.get(i * 2 + 1).length;
        // the stop is a third of the way along; off gently and in gently
        double q = Mth.clamp((k - stand) / (1 - stand), 0, 1), e = q * q * (3 - 2 * q) * .35 + q * .65;
        return new Due(far + STOP * l.get(i * 2).length + e * leg, k < stand, i);
    }

    static final double STOP = .3;

    // ------------------------------------------------------------------ cars near players

    static void tick(ServerLevel L) {
        long now = L.getGameTime();
        clock(L);
        TownLives t = TownLives.now;
        if (t == null || t.folk == null || now % 10 != 0) return;
        TownPlan p = TownPlan.of(L);
        Net n = net(p);
        if (n.legs.isEmpty()) return;
        double h = TownTime.hour(L);
        boolean thirteen = TownThirteen.on(L);
        for (ServerPlayer q : L.players()) {
            if (TownPlan.far(q.getX(), q.getZ()) > TownPlan.WALL || q.getY() < TownPlan.Y - 5) continue;
            List<CarEntity> here = L.getEntitiesOfClass(CarEntity.class, q.getBoundingBox().inflate(140, 60, 140), c -> c.isAlive());
            // the buses
            Set<Integer> out = new HashSet<>();
            for (CarEntity c : here) if (c.number >= 0) out.add(c.number);
            for (int b = 0; b < BUSES && !thirteen; b++) {
                if (out.contains(b)) continue;
                Due d = due(p, clock(L), b);
                if (d == null) continue;
                double f = d.far % roundLength(p);
                for (Leg g : n.round) {
                    if (f >= g.length) { f -= g.length; continue; }
                    double[] at = g.at(f);
                    double dist = Math.hypot(at[0] - q.getX(), at[1] - q.getZ());
                    if (dist < 120 && (dist > 80 || !TownLives.now.seen(new Vec3(at[0], TownPlan.Y + 1.6, at[1]), 60)) && L.hasChunkAt(BlockPos.containing(at[0], TownPlan.Y, at[1]))) {
                        CarEntity c = make(L, g, f, CarEntity.BUS);
                        if (c != null) c.number = b;
                    }
                    break;
                }
            }
            double busy = h < 5.5 ? .1 : h < 7 ? .5 : h < 9.5 ? 1 : h < 16 ? .75 : h < 18.5 ? 1 : h < 21.5 ? .5 : .15;
            int want = (int) Math.round(11 * busy), have = (int) here.stream().filter(c -> c.number < 0).count();
            if (have >= want || thirteen) continue;
            int av = busy(L);
            for (int k = 0; k < 24; k++) {
                Leg g = n.legs.get(L.getRandom().nextInt(n.legs.size()));
                if (k < 10 && (g.round || g.dial != av)) continue;
                double f = L.getRandom().nextDouble() * g.length;
                double[] at = g.at(f);
                double d = Math.hypot(at[0] - q.getX(), at[1] - q.getZ());
                Vec3 v = new Vec3(at[0], TownPlan.Y + 1, at[1]);
                if (d < 34 || d > 118 || !L.hasChunkAt(BlockPos.containing(v)) || d < 95 && TownLives.now.seen(v, 40) || here.stream().anyMatch(c -> c.position().distanceTo(v) < 12)) continue;
                CarEntity c = make(L, g, f, L.getRandom().nextInt(9) == 0 ? 4 : L.getRandom().nextInt(4));
                if (c != null) c.speed = CarEntity.CRUISE * .8;
                break;
            }
        }
    }

    static CarEntity make(ServerLevel L, Leg g, double far, int variant) {
        CarEntity c = ClockMen.CAR.create(L, EntitySpawnReason.EVENT);
        if (c == null) return null;
        c.place(g, far, variant);
        L.addFreshEntity(c);
        return c;
    }
}
