package net.lal.backrooms.clock;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.lal.backrooms.clock.TownCanvas.Mark;
import net.lal.backrooms.clock.TownFolk.Person;
import net.lal.backrooms.clock.TownPlan.Lot;
import net.lal.backrooms.clock.TownPlan.Type;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** Where everybody is at any hour of any day: worked out, never remembered, so it is true whether anyone is there to see it or not. */
final class TownDay {
    /** From this hour on, here, doing this. {@code lot} is null out of doors; {@code why} is what they'd say they're doing. */
    record Stop(double from, BlockPos at, Direction face, int act, Lot lot, String why) {
        int doorX() { return lot == null ? at.getX() : lot.doorX(); }
        int doorZ() { return lot == null ? at.getZ() : lot.doorZ(); }
    }

    /** Right now: at a stop, or on the way to it (so far along the way), or on a bus somewhere between. */
    record Where(Stop stop, TownRoads.Way way, double far, boolean gone, double x, double y, double z, int index) {
        boolean walking() { return way != null; }
    }

    static final double PACE = .16, FAR = 420, WALK = 70;
    private final TownFolk f;
    private final TownPlan p;

    TownDay(TownFolk f) { this.f = f; p = f.plan; }

    private static Stop at(double h, Object[] o, int act, String why) { Mark m = (Mark) o[0]; return new Stop(h, m.at(), m.face(), act, (Lot) o[1], why); }

    private static Object[] pick(TownPlan p, List<Object[]> l, BlockPos near, int id, long day, int salt, int of) {
        if (l.isEmpty()) return null;
        List<Object[]> s = new ArrayList<>(l);
        s.sort(Comparator.comparingDouble(o -> ((Mark) o[0]).at().distSqr(near)));
        return s.get((int) Math.floorMod(p.hash(id, day, salt), Math.min(of, s.size())));
    }

    private Object[] own(Person q, int kind, long day, int salt) {
        List<Object[]> l = new ArrayList<>();
        if (q.home == null) return null;
        for (Mark m : f.marks.get(q.home.id())) if (m.kind() == kind && m.tag().isEmpty() && (q.home.type() != Type.FLATS || m.floor() == q.bed.floor())) l.add(new Object[]{m, q.home});
        return l.isEmpty() ? null : l.get((int) Math.floorMod(p.hash(q.id, day, salt), l.size()));
    }

    /** A bench or a bit of grass to spend an hour on. */
    private Stop out(Person q, double h, BlockPos near, long day, int salt) {
        TownPlan.Thing best = null;
        double bd = 1e18;
        int want = (int) Math.floorMod(p.hash(q.id, day, salt), 5);
        for (TownPlan.Thing t : p.things) if (t.kind() == 10) {
            double d = (t.x() - near.getX()) * (double) (t.x() - near.getX()) + (t.z() - near.getZ()) * (double) (t.z() - near.getZ()) + Math.floorMod(t.seed() * 31 + want * 977L, 7) * 900;
            if (d < bd) { bd = d; best = t; }
        }
        return best == null ? null : new Stop(h, new BlockPos(best.x(), TownPlan.Y, best.z()), best.face(), ClockManEntity.SIT, null, "bench");
    }

    private java.util.Map<Integer, Integer> gate;

    /** The four of the night police who stand at the gates, and which. */
    private java.util.Map<Integer, Integer> gates() {
        if (gate == null) {
            java.util.Map<Integer, Integer> m = new java.util.HashMap<>();
            for (Person q : f.all) if (q != null && q.job.equals("police") && q.night && m.size() < 4) m.put(q.id, m.size() * 3);
            gate = m;
        }
        return gate;
    }

    /** A whole day's stops, the first from midnight. */
    List<Stop> plan(Person q, long day, boolean funeral) {
        List<Stop> l = stops(q, day, funeral);
        if (!q.job.equals("police") || q.work == null) return l;
        Integer g = gates().get(q.id);
        if (g == null && Math.floorMod(q.id, 3) == 0) return l;                                     // one in three minds the station
        List<Stop> o = new ArrayList<>();
        for (int i = 0; i < l.size(); i++) {
            Stop s = l.get(i);
            if (!s.why().equals("work")) { o.add(s); continue; }
            double end = i + 1 < l.size() ? l.get(i + 1).from() : 24;
            if (g != null) { o.add(new Stop(s.from(), BlockPos.containing(TownPlan.px(g, 606) + (g % 6 == 0 ? 4 : 0), TownPlan.Y, TownPlan.pz(g, 606) + (g % 6 == 0 ? 0 : 4)), g == 0 ? Direction.SOUTH : g == 3 ? Direction.WEST : g == 6 ? Direction.NORTH : Direction.EAST, ClockManEntity.IDLE, null, "gate")); continue; }
            for (double h = s.from(); h < end - .1; h++) o.add(new Stop(h, beat(q, day, (int) Math.floor(h)), Direction.from2DDataValue((int) Math.floorMod(p.hash(q.id, day, 80 + (int) h), 4)), ClockManEntity.IDLE, null, "beat"));
        }
        return o;
    }

    /** Where on a beat at that hour: up and down a part of one avenue and the streets either side, a corner an hour. */
    private BlockPos beat(Person q, long day, int h) {
        int k = Math.floorMod((int) Math.floorMod(p.hash(q.id, day, 70), 12) + Math.floorMod(h, 4) / 2, 12), r = 1 + (int) Math.floorMod(p.hash(q.id, day, 71), 4) + Math.floorMod(h + 1, 4) / 2;
        if (k == TownPlan.BASE) k--;
        int f0 = TownPlan.RINGS[Math.min(r, TownPlan.RINGS.length - 1)][0] + 11;
        for (int t = 0; t < 40; t++) {
            int x = (int) Math.floor(TownPlan.px(k, f0 + t / 2) + Math.cos(Math.toRadians(k * 30)) * (8 + t % 3)), z = (int) Math.floor(TownPlan.pz(k, f0 + t / 2) + Math.sin(Math.toRadians(k * 30)) * (8 + t % 3));
            if (p.ground(x, z) == TownPlan.WALK) return new BlockPos(x, TownPlan.Y, z);
        }
        return q.work.at();
    }

    private List<Stop> stops(Person q, long day, boolean funeral) {
        List<Stop> l = new ArrayList<>();
        BlockPos bed = q.bed.at();
        double s = q.shift;
        Lot home = q.home;
        Object[] sleep = {q.bed, home}, seat = own(q, TownCanvas.SEAT, day, 50), seat2 = own(q, TownCanvas.SEAT, day, 51);
        Object[] work = q.work == null ? null : new Object[]{q.work, q.place};
        boolean rest = Math.floorMod(day, 7) == 6;                                                  // the seventh day: chapel, and no school or offices
        if (home == null) {                                                                        // the keeper never comes down
            l.add(at(0, sleep, ClockManEntity.SLEEP, "sleep"));
            if (work != null) l.add(at(5.7, work, ClockManEntity.WORK, "work"));
            l.add(at(12 + s, sleep, ClockManEntity.IDLE, "home"));
            if (work != null) { l.add(at(12.4, work, ClockManEntity.WORK, "work")); l.add(at(23.2, sleep, ClockManEntity.SLEEP, "sleep")); }
            return l;
        }
        if (q.night && work != null) {
            l.add(at(0, work, ClockManEntity.WORK, "work"));
            l.add(at(6 + s, seat == null ? sleep : seat, seat == null ? ClockManEntity.IDLE : ClockManEntity.SIT, "home"));
            l.add(at(7.5 + s, sleep, ClockManEntity.SLEEP, "sleep"));
            l.add(at(15 + s, seat2 == null ? sleep : seat2, seat2 == null ? ClockManEntity.IDLE : ClockManEntity.SIT, "home"));
            Stop o = out(q, 16.2 + s, bed, day, 52);
            if (o != null) l.add(o);
            if (funeral) mourn(q, l, day);
            l.add(at(19 + s, work, ClockManEntity.WORK, "work"));
            return l;
        }
        if (q.job.equals("barman")) {                                                              // opens at noon, shuts at eleven
            l.add(at(0, sleep, ClockManEntity.SLEEP, "sleep"));
            l.add(at(9 + s, seat == null ? sleep : seat, seat == null ? ClockManEntity.IDLE : ClockManEntity.SIT, "breakfast"));
            if (work != null) { l.add(at(11 + s, work, ClockManEntity.WORK, "work")); l.add(at(23 + s, sleep, ClockManEntity.SLEEP, "sleep")); }
            return l;
        }
        boolean early = q.job.equals("baker") || q.job.equals("driver") || q.job.equals("post") || q.job.equals("cook");
        double up = early ? 5 : q.job.isEmpty() || q.rich ? 7.6 : 7, go = early ? 6 : 8;
        l.add(at(0, sleep, ClockManEntity.SLEEP, "sleep"));
        l.add(at(up + s, seat == null ? sleep : seat, seat == null ? ClockManEntity.IDLE : ClockManEntity.SIT, "breakfast"));
        boolean off = rest && (q.child || switch (q.job) { case "clerk", "teacher", "clockmaker", "builder", "banker", "judge", "mayor", "foreman", "librarian" -> true; default -> false; });
        Object[] lunch = null;
        BlockPos base = work == null || off ? bed : q.work.at();
        if (p.unit(q.id, day, 53) < .3) lunch = pick(p, f.lunch, base, q.id, day, 54, 14);
        Stop noon = lunch != null ? at(12 + s, lunch, ClockManEntity.SIT, "lunch") : p.unit(q.id, day, 55) < .45 ? out(q, 12 + s, base, day, 56) : null;
        if (q.half && work != null && !off) {                                                      // a shared desk or till: mornings or afternoons
            int does = q.child ? ClockManEntity.SIT : ClockManEntity.WORK;
            String why = q.child ? "school" : "work";
            if (q.late) {
                Stop o = p.unit(q.id, day, 59) < .5 ? out(q, 9.5 + s * 4, bed, day, 60) : null;
                if (o != null) l.add(o);
                l.add(noon != null && !q.child ? at(11.5 + s, new Object[]{q.bed, home}, ClockManEntity.IDLE, "home") : at(11.5 + s, seat2 == null ? sleep : seat2, seat2 == null ? ClockManEntity.IDLE : ClockManEntity.SIT, "lunch"));
                l.add(at((q.child ? 12.5 : 13) + s, work, does, why));
                if (funeral) mourn(q, l, day);
            } else {
                l.add(at(go + s, work, does, why));
                l.add(noon != null ? new Stop(q.child ? 12.2 + s : 13 + s, noon.at(), noon.face(), noon.act(), noon.lot(), noon.why()) : at((q.child ? 12.2 : 13) + s, seat2 == null ? sleep : seat2, seat2 == null ? ClockManEntity.IDLE : ClockManEntity.SIT, "lunch"));
                if (funeral) mourn(q, l, day);
                else if (!q.child) { Stop o = out(q, 14.5 + s * 3, bed, day, 61); if (o != null) l.add(o); }
            }
        } else if (work != null && !off) {
            l.add(at(go + s, work, q.child ? ClockManEntity.SIT : q.job.equals("driver") ? ClockManEntity.SIT : ClockManEntity.WORK, q.child ? "school" : "work"));
            if (noon != null && !q.child) { l.add(noon); l.add(at(13 + s, work, ClockManEntity.WORK, "work")); }
            if (funeral) mourn(q, l, day);
        } else {
            Object[] ch = rest && p.unit(q.id, day, 57) < .5 ? pick(p, f.chapel, bed, q.id, day, 58, 200) : null;
            if (ch != null) l.add(at(10 + s, ch, ClockManEntity.SIT, "chapel"));
            else if (p.unit(q.id, day, 59) < .75 && !f.shops.isEmpty()) l.add(at(9.5 + s * 4, pick(p, f.shops, bed, q.id, day, 60, 24), ClockManEntity.IDLE, "shopping"));
            l.add(noon != null ? noon : at(12 + s, seat2 == null ? sleep : seat2, seat2 == null ? ClockManEntity.IDLE : ClockManEntity.SIT, "home"));
            Stop o = out(q, 14 + s * 3, bed, day, 61);
            if (o != null && !funeral) l.add(o);
            if (funeral) mourn(q, l, day);
        }
        double end = q.child ? q.late ? 16.5 : 14.5 : q.half && q.late ? 18.2 : early ? 16 : 17;
        if (q.child) {
            if (!f.play.isEmpty()) l.add(at(end + s, pick(p, f.play, bed, q.id, day, 62, 10), ClockManEntity.IDLE, "play"));
        } else {
            double r = q.half && q.late ? 1 : p.unit(q.id, day, 63);
            List<Person> fr = r < .3 ? f.friends(q) : List.of();
            if (!fr.isEmpty() && fr.get(0).home != null && fr.get(0).home.type() != Type.BARRACKS) {
                Person o = fr.get((int) Math.floorMod(p.hash(q.id, day, 64), fr.size()));
                Object[] at = o.home == null ? null : own(o, TownCanvas.SEAT, day, 65);
                if (at != null) l.add(at(end + s, at, ClockManEntity.SIT, "visit:" + o.id));
            } else if (r < .6 && !f.shops.isEmpty()) l.add(at(end + s, pick(p, f.shops, bed, q.id, day, 66, 20), ClockManEntity.IDLE, "shopping"));
            else if (r < .8) { Stop o = out(q, end + s, bed, day, 67); if (o != null) l.add(o); }
        }
        l.add(at(19 + s, seat == null ? sleep : seat, seat == null ? ClockManEntity.IDLE : ClockManEntity.SIT, "dinner"));
        l.add(at(21 + s, seat2 == null ? sleep : seat2, seat2 == null ? ClockManEntity.IDLE : ClockManEntity.SIT, "home"));
        l.add(at((q.child ? 20.5 : 22.5) + s, sleep, ClockManEntity.SLEEP, "sleep"));
        if (q.child) l.remove(l.size() - 2);
        return l;
    }

    /** Who has which place, and from when to when: one to a chair, a bench or a spot at a counter. */
    static final class Books {
        final java.util.Map<BlockPos, List<double[]>> held = new java.util.HashMap<>();
        int moved, none;

        boolean free(BlockPos at, double from, double to, int id) {
            List<double[]> l = held.get(at);
            if (l != null) for (double[] b : l) if (b[2] != id && b[0] < to && b[1] > from) return false;
            return true;
        }
        void hold(BlockPos at, double from, double to, int id) { held.computeIfAbsent(at, k -> new ArrayList<>()).add(new double[]{from, to, id}); }
        void drop(int id) { for (List<double[]> l : held.values()) l.removeIf(b -> b[2] == id); }
        void clear() { held.clear(); moved = none = 0; }
    }

    /** The day's stops with every place in them made their own: the next one like it if somebody has it already, and their own room if there isn't one. */
    List<Stop> book(Person q, List<Stop> day, Books b) {
        List<Stop> o = new ArrayList<>(), l = new ArrayList<>(day);
        for (int i = 0; i < l.size(); i++) {                                                         // the bench at work first: whoever comes on waits for whoever goes off
            Stop s = l.get(i);
            if (q.work == null || !s.at().equals(q.work.at())) continue;
            double from = s.from(), to = i + 1 < l.size() ? l.get(i + 1).from() : 24;
            for (double[] h : b.held.getOrDefault(s.at(), List.of())) {
                if (h[2] == q.id || h[0] >= to || h[1] <= from) continue;
                if (h[0] <= from) from = Math.min(h[1], to);
                else to = h[0];
            }
            if (from != s.from()) l.set(i, new Stop(from, s.at(), s.face(), s.act(), s.lot(), s.why()));
            if (i + 1 < l.size() && to < l.get(i + 1).from()) { Stop n = l.get(i + 1); l.set(i + 1, new Stop(to, n.at(), n.face(), n.act(), n.lot(), n.why())); }
            b.hold(s.at(), from, to, q.id);
        }
        for (int i = 0; i < l.size(); i++) {
            Stop s = l.get(i);
            double to = i + 1 < l.size() ? l.get(i + 1).from() : 24;
            if (s.at().equals(q.bed.at()) || s.why().equals("beat") || s.why().equals("gate") || q.work != null && s.at().equals(q.work.at())) { o.add(s); continue; }
            if (!b.free(s.at(), s.from(), to, q.id)) {
                Stop n = another(q, s, to, b);
                if (n == null) { b.none++; n = new Stop(s.from(), q.bed.at(), q.bed.face(), ClockManEntity.IDLE, q.home, s.why().equals("dinner") || s.why().equals("breakfast") ? s.why() : "home"); }
                else b.moved++;
                s = n;
            }
            if (!s.at().equals(q.bed.at())) b.hold(s.at(), s.from(), to, q.id);
            o.add(s);
        }
        return o;
    }

    private Stop another(Person q, Stop s, double to, Books b) {
        if (s.why().equals("bench")) {
            TownPlan.Thing best = null;
            double bd = 300 * 300;
            for (TownPlan.Thing t : p.things) if (t.kind() == 10) {
                double d = s.at().distSqr(new BlockPos(t.x(), TownPlan.Y, t.z()));
                if (d < bd && b.free(new BlockPos(t.x(), TownPlan.Y, t.z()), s.from(), to, q.id)) { bd = d; best = t; }
            }
            return best == null ? null : new Stop(s.from(), new BlockPos(best.x(), TownPlan.Y, best.z()), best.face(), s.act(), null, s.why());
        }
        List<Object[]> l = switch (s.why()) { case "lunch" -> f.lunch; case "chapel" -> f.chapel; case "shopping" -> f.shops; case "play" -> f.play; case "funeral" -> f.mourn; default -> null; };
        if (l == null) {
            if (s.lot() == null) return null;
            l = new ArrayList<>();
            for (Mark m : f.marks.get(s.lot().id())) if (m.kind() == TownCanvas.SEAT && m.tag().isEmpty() && (s.lot().type() != Type.FLATS || Math.abs(m.at().getY() - s.at().getY()) < 3)) l.add(new Object[]{m, s.lot()});
        }
        Object[] best = null;
        double bd = 1e18;
        for (Object[] o : l) {
            double d = ((Mark) o[0]).at().distSqr(s.at());
            if (d < bd && b.free(((Mark) o[0]).at(), s.from(), to, q.id)) { bd = d; best = o; }
        }
        return best == null ? null : at(s.from(), best, s.act(), s.why());
    }

    private void mourn(Person q, List<Stop> l, long day) {
        if (f.mourn.isEmpty()) return;
        l.removeIf(x -> x.from() >= 13.5);
        l.add(at(14, f.mourn.get((int) Math.floorMod(p.hash(q.id, day, 68), f.mourn.size())), ClockManEntity.IDLE, "funeral"));
        if (q.work != null && q.night) return;
        l.add(new Stop(15.5, q.bed.at(), q.bed.face(), ClockManEntity.IDLE, q.home, "home"));
    }

    /** At this hour of the day, given its stops and how many real ticks an hour takes. */
    Where where(List<Stop> l, double hour, double hourTicks) {
        int i = l.size() - 1;
        while (i > 0 && l.get(i).from() > hour) i--;
        Stop s = l.get(i), was = i > 0 ? l.get(i - 1) : s;
        if (i > 0 && !(s.lot() != null && s.lot() == was.lot())) {
            TownRoads.Way w = f.roads.way(was.doorX(), was.doorZ(), s.doorX(), s.doorZ());
            double len = w.length(), t = (hour - s.from()) * hourTicks, need = len > FAR ? WALK * 2 / PACE + (len - WALK * 2) / .55 : len / PACE;
            double k = Math.min(1, .85 * hourTicks / need);                                           // a town on a very short day hurries
            t /= k;
            if (t < need) {
                double far = t * PACE;
                boolean gone = false;
                if (len > FAR && far > WALK) {
                    double back = (t - WALK / PACE - (len - WALK * 2) / .55) * PACE;
                    gone = back < 0;
                    far = gone ? WALK + (t - WALK / PACE) * .55 : len - WALK + back;
                }
                double[] q = w.point(far);
                return new Where(s, w, far, gone, q[0], TownPlan.Y, q[1], i);
            }
        }
        return new Where(s, null, 0, false, s.at().getX() + .5, s.at().getY(), s.at().getZ() + .5, i);
    }
}
