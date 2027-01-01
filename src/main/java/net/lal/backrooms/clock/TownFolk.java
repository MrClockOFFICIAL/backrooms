package net.lal.backrooms.clock;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.lal.backrooms.clock.TownCanvas.Mark;
import net.lal.backrooms.clock.TownPlan.Lot;
import net.lal.backrooms.clock.TownPlan.Type;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Everybody who lives in the town: names, homes, beds, families, jobs, friends. All of it follows from the seed, so it needs no saving; what
 * has happened since (deaths, births, newcomers) is in {@link TownData} and only says which soul now sleeps in a bed.
 */
public final class TownFolk {
    /** One bed's owner. {@code soul} is 0 for the first to live there, 1 for whoever came after. */
    public static final class Person {
        public int id, soul, household, kind, look;
        public String first, last, job;
        public Occupation hat;
        public Lot home, place;
        public boolean child, night, rich;
        /** The second to have a place of work or a school desk: afternoons, when the first has mornings; {@code half} says it is shared at all. */
        public boolean late, half;
        /** Their own small lateness, in town hours; and how they are by nature: 0 cheerful, 1 fussy, 2 shy, 3 grumpy, 4 dreamy, 5 nosy. */
        public float shift;
        public int nature;
        Mark bed, work;
        public String name() { return first + " " + last; }
        public BlockPos bedAt() { return bed.at(); }
        public BlockPos workAt() { return work == null ? null : work.at(); }
        public String nameKey() { return name().toLowerCase(java.util.Locale.ROOT); }
    }

    static final String[] FIRST = ("Odwin Marnie Pell Tamsin Hob Clementine Barnaby Isolde Fenwick Dilys Garnet Percival Wren Ottoline Silas Maud Thackeray Nell Ambrose Prudence Corwin Hester Linus Mabel Rufus Effie "
            + "Alaric Winifred Jasper Beatrix Cosmo Lettice Horace Agnes Leopold Dorothea Quentin Ivy Bertram Cordelia Edmund Fern Gideon Hazel Ignatius Josephine Kester Lavinia Montague Nettie Osbert Philippa Ralph "
            + "Sybil Tobias Ursula Victor Wilhelmina Xavier Yolanda Zachary Ada Basil Cecily Digby Enid Fergus Greta Humphrey Ida Jethro Kitty Lionel Minnie Norbert Olive Piers Queenie Rollo Sadie Tibbett Una Vernon Willa "
            + "Abel Blythe Crispin Della Elias Flora").split(" ");
    static final String[] LAST = ("Tockley Pendle Brasswell Winders Cogsworth Springett Dialby Hourigan Minchin Swingle Escott Pallet Verger Balance Fusee Arbor Pinion Ratchet Barrell Jewell Chimely Strike Gongson Bellwether "
            + "Noonan Dawnay Quarterman Halfpenny Morrow Eventide Sundial Gnomon Plumb Weights Crownover Bezel Stemwell Keyes Leverett Tickner Tarry Later Prompt Early Ambler Copperfield Oilcan Greasley Millward Hadley "
            + "Harker Lamb Tolliver Merriweather Featherby Garrick Holloway Inskip Jessop Kettering Lockwood Mudge Nibley Orchard Pocket Quill Rumbold Sedgwick Thimble Umber Vane Whitlock Yarrow Ashby Birtwistle Clegg "
            + "Dunnock Ellery Finch Grimshaw").split(" ");

    private static final Map<Long, TownFolk> KNOWN = new ConcurrentHashMap<>();

    public static TownFolk of(TownPlan p) { return KNOWN.computeIfAbsent(p.seed, s -> new TownFolk(p)); }

    /** Only if it's ready: it takes a second or two, so a server asks for it off the main thread first ({@link TownLives}). */
    static TownFolk ready(TownPlan p) { return KNOWN.get(p.seed); }

    public final TownPlan plan;
    public final TownRoads roads;
    /** By number; a bed nobody has is null. */
    public final List<Person> all = new ArrayList<>();
    /** Every bed in a home, taken or not, in the order of their numbers. */
    final List<Mark> beds = new ArrayList<>();
    private final List<Lot> bedLot = new ArrayList<>();
    private final List<Integer> bedHouse = new ArrayList<>();
    /** What each building has: seats, places to serve or be served, doors. By lot. */
    final Map<Integer, List<Mark>> marks = new HashMap<>();
    final List<Mark> tower = new ArrayList<>();
    final List<Object[]> lunch = new ArrayList<>(), shops = new ArrayList<>(), play = new ArrayList<>(), school = new ArrayList<>(), chapel = new ArrayList<>(), mourn = new ArrayList<>();

    private TownFolk(TownPlan p) {
        plan = p;
        roads = new TownRoads(p);
        TownCanvas rec = new TownCanvas();
        rec.plan = p;
        List<Object[]> jobs = new ArrayList<>();
        for (Lot l : p.lots) {
            rec.marks = new ArrayList<>();
            TownBuildings.draw(rec, l);
            marks.put(l.id(), rec.marks);
            boolean home = home(l.type());
            for (Mark m : rec.marks) {
                Object[] o = {m, l};
                switch (m.kind()) {
                    case TownCanvas.BED -> { if (home) { beds.add(m); bedLot.add(l); bedHouse.add(l.id() * 8 + (l.type() == Type.FLATS || l.type() == Type.BARRACKS ? Math.min(7, m.floor()) : 0)); } }
                    case TownCanvas.WORK -> { if (!m.tag().isEmpty()) jobs.add(o); }
                    case TownCanvas.SERVE -> shops.add(o);
                    case TownCanvas.SEAT -> {
                        switch (m.tag()) {
                            case "pupil" -> school.add(o);
                            case "chapel" -> chapel.add(o);
                            case "" -> { if (l.type() == Type.DINER || l.type() == Type.PUB || l.type() == Type.BAKERY || l.type() == Type.HOTEL) lunch.add(o); }
                            default -> { }
                        }
                    }
                    case TownCanvas.STAND -> { if (m.tag().equals("play")) play.add(o); else if (m.tag().equals("mourn")) mourn.add(o); }
                    default -> { }
                }
            }
        }
        rec.marks = new ArrayList<>();
        TownTower.draw(rec);
        for (Mark m : rec.marks) {
            tower.add(m);
            if (m.kind() == TownCanvas.BED) { beds.add(m); bedLot.add(null); bedHouse.add(-1); }
        }
        for (int i = 0; i < beds.size(); i++) all.add(lives(i) ? make(i, 0) : null);
        hire(jobs);
    }

    static boolean home(Type t) {
        return switch (t) { case TERRACE, COTTAGE, LODGE, CROOKED, CROOKED_LONG, CROOKED_WIDE, HOME, VILLA, FLATS, SHOP, CORNER_SHOP, BAKERY, PUB, DINER, BARRACKS -> true; default -> false; };
    }

    private boolean lives(int i) {
        if (bedLot.get(i) == null) return true;                                                         // the keeper
        if (bedLot.get(i).type() == Type.BARRACKS) return plan.unit(i, 0, 40) < .8;
        // the first bed of a home is nearly always somebody's, the rest by the setting
        boolean first = i == 0 || !bedHouse.get(i - 1).equals(bedHouse.get(i));
        double p = ClockConfig.get().population;
        return plan.unit(i, 0, 40) < (first ? Math.min(.96, p * 1.6) : p * .6);
    }

    /** Whoever sleeps in bed {@code i}, the {@code soul}-th to do so. */
    Person make(int i, int soul) {
        Person o = new Person();
        o.id = i;
        o.soul = soul;
        o.bed = beds.get(i);
        o.home = bedLot.get(i);
        o.household = bedHouse.get(i);
        long h = plan.hash(i, soul, 41);
        boolean barracks = o.home != null && o.home.type() == Type.BARRACKS;
        o.first = FIRST[(int) Math.floorMod(h, FIRST.length)];
        o.last = LAST[(int) Math.floorMod(plan.hash(barracks || soul > 0 ? 100000 + i : o.household, soul, 42), LAST.length)];
        o.kind = (int) Math.floorMod(h >> 9, 3);
        o.look = (int) (h >> 12 & 0xFFFFFF);
        o.shift = (float) (plan.unit(i, soul, 43) * .12);
        o.nature = (int) Math.floorMod(h >> 40, 6);
        o.rich = o.home != null && o.home.type() == Type.VILLA;
        boolean first = i == 0 || !bedHouse.get(i - 1).equals(bedHouse.get(i));
        o.child = !barracks && !first && soul == 0 && plan.unit(i, 0, 44) < .32;
        o.hat = Occupation.RESIDENT;
        if (o.home == null) { o.job = "keeper"; o.work = tower.stream().filter(m -> m.kind() == TownCanvas.WORK).findFirst().orElse(null); }
        if (barracks) { o.job = "soldier"; o.hat = Occupation.SOLDIER; }
        return o;
    }

    /** Every place of work finds the nearest who has none: the base its soldiers, a villa its servants from next door, the rest their neighbours. */
    private void hire(List<Object[]> jobs) {
        jobs.sort(java.util.Comparator.comparingInt((Object[] o) -> rank(((Mark) o[0]).tag())).thenComparingLong(o -> plan.hash(((Mark) o[0]).at().asLong(), 0, 45)));
        Map<BlockPos, Person> first = new HashMap<>();
        for (int round = 0; round < 2; round++) for (Object[] o : jobs) {
            Mark m = (Mark) o[0];
            boolean soldier = m.tag().equals("soldier"), watch = watch(m.tag());
            if (round == 1 && !watch && !m.tag().equals("cashier") && !m.tag().equals("barber")) continue;
            Person best = null;
            double bd = 1e18;
            for (Person q : all) {
                if (q == null || q.work != null || q.child || q.rich || soldier != "soldier".equals(q.job)) continue;
                double d = q.bed.at().distSqr(m.at());
                if (d < bd) { bd = d; best = q; }
            }
            if (best == null) continue;
            best.work = m;
            best.place = (Lot) o[1];
            best.job = m.tag();
            best.hat = hat(m.tag());
            if (round == 0) { first.put(m.at(), best); continue; }
            if (watch) best.night = true;                                                          // the station, the wards and the gate are never left
            else { best.late = best.half = true; first.get(m.at()).half = true; }
        }
        int n = 0, desks = school.size();
        for (Person q : all) if (q != null) {
            if (q.child) {
                q.job = "pupil";
                if (n < desks * 2) { Object[] s = school.get(n % desks); q.work = (Mark) s[0]; q.place = (Lot) s[1]; q.half = true; q.late = n >= desks; n++; }   // half of them mornings, half afternoons
            } else if (q.job == null) q.job = "";
        }
    }

    private static boolean watch(String job) { return switch (job) { case "police", "medic", "soldier", "fire" -> true; default -> false; }; }

    private static int rank(String t) {
        return switch (t) { case "mayor", "judge", "keeper" -> 0; case "medic", "police", "teacher", "fire", "driver", "post", "librarian", "foreman" -> 1; case "baker", "cook", "clockmaker", "builder", "gardener", "butler", "actor", "banker" -> 2; case "cashier" -> 3; default -> 4; };
    }

    static Occupation hat(String job) {
        return switch (job) {
            case "police" -> Occupation.POLICE;
            case "soldier" -> Occupation.SOLDIER;
            case "medic" -> Occupation.MEDIC;
            case "fire" -> Occupation.FIREFIGHTER;
            case "post" -> Occupation.POSTAL;
            case "teacher" -> Occupation.TEACHER;
            case "librarian" -> Occupation.LIBRARIAN;
            case "cook", "baker" -> Occupation.COOK;
            case "waiter", "barman" -> Occupation.WAITER;
            case "cashier" -> Occupation.CASHIER;
            case "builder" -> Occupation.BUILDER;
            case "clockmaker" -> Occupation.TECHNICIAN;
            case "gardener" -> Occupation.GARDENER;
            case "driver" -> Occupation.MECHANIC;
            case "keeper", "foreman" -> Occupation.MUNICIPAL;
            case "clerk" -> Occupation.CLERK;
            default -> Occupation.RESIDENT;
        };
    }

    /** What somebody is, in words. */
    public static String trade(Person q) {
        return switch (q.job) {
            case "" -> q.rich ? "of independent means" : "retired";
            case "pupil" -> "at school";
            case "post" -> "postal worker";
            case "fire" -> "firefighter";
            case "clockmaker" -> "clock-parts worker";
            case "keeper" -> "keeper of the tower";
            case "driver" -> "bus driver";
            case "police" -> "police officer";
            default -> q.job;
        };
    }

    /** Somebody as they'd be if they took the nearest place of work nobody has: only the work of it is meant. Null when every place is filled. */
    static Person vacant(TownFolk f, Person q, net.minecraft.server.level.ServerLevel L) {
        java.util.Set<BlockPos> taken = new java.util.HashSet<>();
        for (Person o : f.all) if (o != null && o.work != null) taken.add(o.work.at());
        Mark best = null;
        Lot at = null;
        double bd = 1e18;
        for (Lot l : f.plan.lots) if (l.type() != Type.BARRACKS) for (Mark m : f.marks.get(l.id())) {
            if (m.kind() != TownCanvas.WORK || m.tag().isEmpty() || m.tag().equals("soldier") || taken.contains(m.at())) continue;
            double d = m.at().distSqr(q.bed.at());
            if (d < bd) { bd = d; best = m; at = l; }
        }
        if (best == null) return null;
        Person o = new Person();
        o.work = best;
        o.place = at;
        o.job = best.tag();
        o.hat = hat(o.job);
        o.night = o.job.equals("barman");
        return o;
    }

    // ------------------------------------------------------------------ who is what to whom

    public List<Person> family(Person q) {
        List<Person> l = new ArrayList<>();
        for (int i = Math.max(0, q.id - 14); i < Math.min(all.size(), q.id + 15); i++) if (i != q.id && bedHouse.get(i) == q.household && all.get(i) != null) l.add(all.get(i));
        return l;
    }

    /** Three they like, always the same three: from the same work, or from near home. */
    public List<Person> friends(Person q) {
        List<Person> l = new ArrayList<>();
        for (int k = 0; k < 12 && l.size() < 3; k++) {
            int i = q.id + (int) Math.floorMod(plan.hash(q.id, k, 47), 160) - 80;
            if (i < 0 || i >= all.size()) continue;
            Person o = all.get(i);
            if (o != null && o != q && o.child == q.child && o.household != q.household && !l.contains(o)) l.add(o);
        }
        return l;
    }

    public Person find(String name) {
        String n = name.toLowerCase(java.util.Locale.ROOT).trim();
        Person part = null;
        for (Person q : all) if (q != null) {
            if (q.nameKey().equals(n)) return q;
            if (part == null && (q.first.equalsIgnoreCase(n) || q.last.equalsIgnoreCase(n))) part = q;
        }
        return part;
    }

    /** The empty beds of a household, for a newcomer or a small one. */
    List<Integer> empty(int household) {
        List<Integer> l = new ArrayList<>();
        for (int i = 0; i < beds.size(); i++) if (bedHouse.get(i) == household && all.get(i) == null) l.add(i);
        return l;
    }

    /** The building a bed is in; null for the tower's. */
    Lot lotOf(int i) { return bedLot.get(i); }

    Direction bedFace(int i) { return beds.get(i).face(); }
}
