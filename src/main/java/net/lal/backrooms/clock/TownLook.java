package net.lal.backrooms.clock;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import net.lal.backrooms.clock.TownFolk.Person;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Looks the town's people over for mistakes: for the tests. */
public final class TownLook {
    private TownLook() {}

    /** Everybody's name, home, job, and an hour-by-hour walk through a day for all of them. Returns what is wrong. */
    public static List<String> people(ServerLevel L, java.util.function.Consumer<String> say) {
        TownLives t = TownLives.must(L);
        List<String> bad = new java.util.ArrayList<>();
        Map<String, Integer> jobs = new TreeMap<>();
        Map<String, Integer> names = new HashMap<>();
        int n = 0, kids = 0;
        for (Person q : t.folk.all) if (q != null) {
            n++;
            if (q.child) kids++;
            names.merge(q.name(), 1, Integer::sum);
            jobs.merge(q.job.isEmpty() ? "(none)" : q.job, 1, Integer::sum);
            if (!q.child && !q.rich && !q.job.isEmpty() && q.work == null && !q.job.equals("soldier")) bad.add(q.name() + " is a " + q.job + " with nowhere to work");
            if (q.child && q.work == null) bad.add(q.name() + " has no desk at school");
        }
        say.accept(n + " residents, " + kids + " of them children, " + names.size() + " names; jobs " + jobs);
        int work = 0;
        for (var l : t.folk.marks.values()) for (var m : l) if (m.kind() == TownCanvas.WORK && !m.tag().isEmpty()) work++;
        say.accept("places of work " + work + ", shops " + t.folk.shops.size() + ", lunch " + t.folk.lunch.size() + ", play " + t.folk.play.size() + ", chapel " + t.folk.chapel.size());
        TownPlan p = t.plan;
        long day = 1;
        double longest = 0, sum = 0;
        int ways = 0, inside = 0, bus = 0;
        long t0 = System.nanoTime();
        StringBuilder street = new StringBuilder();
        TownDay.Books books = new TownDay.Books();
        Map<Integer, List<TownDay.Stop>> plans = new HashMap<>();
        for (Person q : t.folk.all) if (q != null) plans.put(q.id, t.days.book(q, t.days.plan(q, day, false), books));
        Map<BlockPos, List<double[]>> held = new HashMap<>();
        int shared = 0, stops = 0;
        for (Person q : t.folk.all) if (q != null) {
            List<TownDay.Stop> l = plans.get(q.id);
            for (int i = 0; i < l.size(); i++) {
                double a = l.get(i).from(), b = i + 1 < l.size() ? l.get(i + 1).from() : 24;
                List<double[]> h = held.computeIfAbsent(l.get(i).at(), k -> new java.util.ArrayList<>());
                stops++;
                if (l.get(i).why().equals("beat")) continue;
                for (double[] o : h) if (o[2] != q.id && o[0] < b - .01 && o[1] > a + .01) { if (shared++ < 6) bad.add(q.name() + " and " + t.folk.all.get((int) o[2]).name() + " in one place at " + l.get(i).at().toShortString() + " for " + l.get(i).why()); break; }
                h.add(new double[]{a, b, q.id});
            }
        }
        say.accept(stops + " stops, " + books.moved + " moved to the next place, " + books.none + " with no place left, " + shared + " shared");
        for (double h = 0; h < 24; h += .25) {
            int out = 0;
            for (Person q : t.folk.all) if (q != null) {
                TownDay.Where w = t.days.where(plans.get(q.id), h + .1, 3000);
                if (!w.walking() || w.gone()) { if (w.gone()) bus++; continue; }
                out++;
                byte g = p.ground((int) Math.floor(w.x()), (int) Math.floor(w.z()));
                if (g == TownPlan.HOUSE || g == TownPlan.WATER || g == TownPlan.RIM) {
                    StringBuilder path = new StringBuilder();
                    for (int k = 0; k < w.way().x().length; k++) if (Math.abs(w.way().at()[k] - w.far()) < 26) path.append(String.format("(%.1f %.1f @%.0f)", w.way().x()[k], w.way().z()[k], w.way().at()[k]));
                    if (inside < 3) say.accept("way: " + path); inside++; if (inside < 12) bad.add(q.name() + " walks through " + g + " at " + (int) w.x() + " " + (int) w.z() + " on the way to " + w.stop().why() + ", " + (int) w.far() + " of " + (int) w.way().length()); }
            }
            if (h % 1 == 0) street.append((int) h).append("h ").append(out).append("  ");
        }
        for (var l : plans.values()) for (int i = 1; i < l.size(); i++) {
            if (l.get(i).from() < l.get(i - 1).from()) bad.add("a day out of order: " + l.get(i - 1).why() + " then " + l.get(i).why());
            if (l.get(i).lot() != null && l.get(i).lot() == l.get(i - 1).lot()) continue;
            double d = t.folk.roads.way(l.get(i - 1).doorX(), l.get(i - 1).doorZ(), l.get(i).doorX(), l.get(i).doorZ()).length(), as = Math.hypot(l.get(i - 1).doorX() - l.get(i).doorX(), l.get(i - 1).doorZ() - l.get(i).doorZ());
            longest = Math.max(longest, d);
            sum += d / Math.max(20, as);
            ways++;
        }
        say.accept("out walking: " + street + " | " + ways + " ways, " + String.format("%.2f", sum / ways) + " times as far as the crow flies, longest " + (int) longest + ", through walls " + inside + ", on the bus " + bus + ", " + (System.nanoTime() - t0) / 1000000 + " ms");
        return bad;
    }

    /** Those near now: who, where, and what about; and who isn't where they should be. */
    public static String near(ServerLevel L) {
        TownLives t = TownLives.now;
        if (t == null || t.folk == null) return "nobody yet";
        StringBuilder s = new StringBuilder(t.live.size() + " here: ");
        int out = 0;
        double worst = 0;
        Map<String, Integer> acts = new TreeMap<>();
        for (ClockManEntity c : t.live.values()) {
            Person q = t.person(c);
            if (q == null) continue;
            TownDay.Where w = t.where(q);
            double d = Math.sqrt(c.distanceToSqr(w.x(), w.y(), w.z()));
            if (d > 6) { out++; if (out < 9) s.append("\n   ").append(q.name()).append(' ').append(w.walking() ? "walking" : w.stop().why()).append(' ').append((int) d).append(" off at ").append(c.blockPosition().toShortString()).append(" should be ").append(BlockPos.containing(w.x(), w.y(), w.z()).toShortString()).append(" way ").append((int) c.life.far); }
            worst = Math.max(worst, d);
            acts.merge((w.walking() ? "walk/" : w.stop().why().split(":")[0] + "/") + c.mode(), 1, Integer::sum);
        }
        return s.append("\n   ").append(out).append(" out of place, worst ").append((int) worst).append(' ').append(acts).toString();
    }

    /** A place to stand and see somebody walking (or, if nobody is, anybody), and where to look from there: {x, y, z, x, y, z}. */
    public static double[] beside(ServerLevel L, boolean walking) {
        TownLives t = TownLives.now;
        double[] best = null;
        double most = -1;
        for (ClockManEntity c : t.live.values()) {
            Person q = t.person(c);
            if (q == null) continue;
            boolean w = t.where(q).walking();
            if (w != walking) continue;
            int n = 0;
            for (ClockManEntity o : t.live.values()) if (o.distanceTo(c) < 14 && Math.abs(o.getY() - c.getY()) < 2) n++;
            if (n <= most) continue;
            for (int k = 0; k < 16; k++) for (double r = 7; r > 2; r -= 1) {
                double a = k * Math.PI / 8;
                net.minecraft.world.phys.Vec3 e = c.position().add(Math.sin(a) * r, 1.9, Math.cos(a) * r);
                if (L.getBlockState(BlockPos.containing(e)).isAir() && c.hasLineOfSight(c) && L.clip(new net.minecraft.world.level.ClipContext(e, c.position().add(0, 1.4, 0), net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, c)).getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
                    most = n;
                    best = new double[]{e.x, e.y - 1.62, e.z, c.getX(), c.getY() + 1.1, c.getZ()};
                    k = 99;
                    break;
                }
            }
        }
        return best;
    }

    /** Ahead of the biggest group out walking, beside the way they're coming: x, y, z, and x, y, z to look at. */
    public static double[] ahead(ServerLevel L) {
        TownLives t = TownLives.now;
        double[] best = null;
        double most = -1;
        for (ClockManEntity c : t.live.values()) {
            Person q = t.person(c);
            if (q == null) continue;
            TownDay.Where w = t.where(q);
            if (!w.walking() || w.gone() || w.far() + 20 > w.way().length() || c.distanceToSqr(w.x(), w.y(), w.z()) > 16) continue;
            int n = 0;
            for (ClockManEntity o : t.live.values()) if (o.distanceTo(c) < 16) n++;
            if (n <= most) continue;
            double[] a = w.way().point(w.far() + 15), b = w.way().point(w.far() + 13);
            double dx = a[0] - b[0], dz = a[1] - b[1], d = Math.max(.01, Math.hypot(dx, dz));
            for (int side = -1; side <= 1; side += 2) {
                net.minecraft.world.phys.Vec3 e = new net.minecraft.world.phys.Vec3(a[0] - dz / d * 2.6 * side, TownPlan.Y + 2, a[1] + dx / d * 2.6 * side);
                if (!L.getBlockState(BlockPos.containing(e)).isAir() || L.clip(new net.minecraft.world.level.ClipContext(e, c.position().add(0, 1.2, 0), net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, c)).getType() != net.minecraft.world.phys.HitResult.Type.MISS) continue;
                most = n;
                best = new double[]{e.x, e.y - 1.62, e.z, c.getX(), c.getY() + 1.1, c.getZ()};
                break;
            }
        }
        return best;
    }

    /** The locked chest in the Base's stores. */
    public static net.minecraft.core.BlockPos stores(net.minecraft.server.level.ServerLevel L) { return TownLaw.marks(L, TownPlan.Type.STORES, "locker").getFirst().at(); }
}
