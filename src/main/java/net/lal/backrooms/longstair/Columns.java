package net.lal.backrooms.longstair;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import com.mojang.serialization.Codec;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.lal.backrooms.Ahead;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.minecraft.world.phys.Vec3;

/**
 * Which stretch of the staircase each shaft is. A shaft has a base, the number of its step 0; every other step's number is that and a sum. The Starting Room's
 * own shaft is two: the stairs going up ({@link #UP}) and the stairs going down ({@link #DOWN}), which are real as they stand while their base is 0. The rest
 * stand far off to the east and are handed out as they're needed.
 *
 * <p><b>Going on for ever:</b> near the end of a shaft, everyone in it is moved whole turns back towards its middle and its base goes up (or down) by as much:
 * the same steps, with the same numbers, round them. <b>The same number is the same place:</b> anybody whose number comes within sight of somebody else's in
 * another shaft is moved to theirs.
 */
public final class Columns {
    private Columns() {}

    public static final int UP = -1, DOWN = -2;
    /** Blocks from a shaft's middle at which you're moved, and how far: whole turns. In the Starting Room's own shaft, the nearer edge too, once the base isn't 0. */
    public static final int EDGE = 850, SHIFT = 648, NEAR = 160;
    /** Steps within which two people see each other's stairs. */
    public static final int SIGHT = 260;

    /** Test hooks: how many times somebody has been moved within a shaft, and to another one. */
    public static int wraps, moves;

    public static final class Column {
        public final int id;
        public Num base;
        final Deco deco = new Deco(this);

        Column(int id, Num base) { this.id = id; this.base = base; }

        public int x() { return id < 0 ? 0 : LongStair.COLUMNS_X; }

        public int z() { return id < 0 ? 0 : id * LongStair.COLUMN_GAP; }

        /** The number of the step whose top is at or just under this height. */
        public Num number(double y) { return base.plus(LongStair.under(y)); }

        double low() { return id == UP ? base.equals(Num.ZERO) ? -1e9 : NEAR : -EDGE; }

        double high() { return id == DOWN ? base.equals(Num.ZERO) ? 1e9 : -NEAR : EDGE; }

        /** Whether this shaft has, or could have, that step without being moved. */
        boolean holds(Num n) {
            long k = n.minus(base);
            if (Math.abs((double) k) > 2 * EDGE) return false;
            double y = k / 2.;
            return y > low() + 4 && y < high() - 4 && (id != UP || y >= 0) && (id != DOWN || y < 0);
        }
    }

    private static final Map<UUID, StairNet.Where> TOLD = new HashMap<>();

    static void init() {
        ServerTickEvents.END_SERVER_TICK.register(Columns::tick);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> clear());
    }

    public static void clear() { TOLD.clear(); HIDING.clear(); StairLifts.clear(); Perils.clear(); Restless.clear(); Doors.clear(); }

    /** The shaft a place is in, or null. (Everywhere in the Starting Room counts as the one its stairs are in.) */
    public static Column at(ServerLevel L, double x, double y, double z) {
        Data d = Data.get(L);
        if (x < LongStair.ROOM_END) return d.column(y >= 0 ? UP : DOWN);
        if (Math.abs(x - LongStair.COLUMNS_X) > 200) return null;
        int id = Math.floorDiv((int) Math.floor(z) + LongStair.COLUMN_GAP / 2, LongStair.COLUMN_GAP);
        return id < 0 ? null : d.columns.get(id);
    }

    public static Column of(ServerPlayer p) { return LongStair.in(p.level()) ? at((ServerLevel) p.level(), p.getX(), p.getY(), p.getZ()) : null; }

    /** The number of the step somebody is on or above, or null if they aren't in a shaft (or are out on the Starting Room's floor: that's 0). */
    public static Num number(ServerPlayer p) {
        Column c = of(p);
        if (c == null) return null;
        if (c.id < 0 && Math.hypot(p.getX(), p.getZ()) > LongStair.WALL) return Num.ZERO;
        return c.number(p.getY());
    }

    /** For {@code /backrooms where}. */
    public static String where(ServerPlayer p) {
        Num n = number(p);
        boolean room = p.getX() < LongStair.ROOM_END && p.getY() >= -3 && p.getY() < LongStair.ROOM_H && !LongStair.onStairs(p.getX(), p.getZ());
        return LongStair.NAME + ", " + LongStair.SHORT + ", " + (n == null ? "off the stairs" : room ? "the Starting Room" : "step " + n.text());
    }

    // ------------------------------------------------------------------ every tick

    private static void tick(MinecraftServer server) {
        ServerLevel L = LongStair.level(server);
        if (L == null) return;
        if (L.players().isEmpty()) { if (!TOLD.isEmpty()) TOLD.clear(); return; }
        Data d = Data.get(L);
        Map<Column, List<ServerPlayer>> in = new HashMap<>();
        for (ServerPlayer p : L.players()) { Column c = of(p); if (c != null) in.computeIfAbsent(c, k -> new ArrayList<>()).add(p); }
        for (var e : in.entrySet()) ends(L, d, e.getKey(), e.getValue());
        if (server.getTickCount() % 20 == 0) for (var e : in.entrySet()) ahead(L, e.getKey(), e.getValue());
        if (server.getTickCount() % 10 == 0) meet(L, in);
        for (ServerPlayer p : new ArrayList<>(L.players())) {
            Column c = of(p);
            if (c == null) continue;
            if (Math.hypot(p.getX() - c.x(), p.getZ() - c.z()) < 60) c.deco.around(L, p.getY());
            tell(p, c);
        }
    }

    /** Whoever is coming near an end: the landings on the stretch they'll be moved to are put there now, so that nothing appears round them when they are. */
    private static void ahead(ServerLevel L, Column c, List<ServerPlayer> who) {
        for (ServerPlayer p : who) {
            if (!near(c, p)) continue;
            for (int by : new int[]{-SHIFT, SHIFT}) {
                if (by < 0 ? p.getY() < c.high() - 90 : p.getY() > c.low() + 90) continue;
                double y = p.getY() + by;
                if (c.id == UP && y < 0 || c.id == DOWN && y >= 0) continue;
                boolean taken = false;
                for (ServerPlayer q : who) taken |= Math.abs(q.getY() - y) < 300;
                if (!taken) c.deco.around(L, y, c.base.plus(-2L * by));
            }
        }
    }

    static void tell(ServerPlayer p, Column c) {
        StairNet.Where w = new StairNet.Where(c.x(), c.z(), c.base.lap(), c.base.n());
        if (!w.equals(TOLD.put(p.getUUID(), w))) ServerPlayNetworking.send(p, w);
    }

    /** Near an end: everyone there together, if they'll all still fit; otherwise whoever is at the end goes to a shaft of their own. */
    private static void ends(ServerLevel L, Data d, Column c, List<ServerPlayer> who) {
        double hi = -1e9, lo = 1e9;
        for (ServerPlayer p : who) if (near(c, p)) { hi = Math.max(hi, p.getY()); lo = Math.min(lo, p.getY()); }
        boolean over = hi >= c.high(), under = lo <= c.low();
        if (!over && !under) return;
        int by = over ? -SHIFT : SHIFT;
        Num base = c.base.plus(-2L * by);
        Column to = new Column(c.id, base);                                              // (as it would be)
        boolean fits = true;
        for (ServerPlayer p : who) fits &= near(c, p) && p.getY() + by > to.low() + 2 && p.getY() + by < to.high() - 2 && (c.id != UP || p.getY() + by >= 0) && (c.id != DOWN || p.getY() + by < 0);
        if (fits) {
            c.base = base;
            d.setDirty();
            for (ServerPlayer p : who) c.deco.around(L, p.getY() + by);
            for (ServerPlayer p : who) { tell(p, c); shift(p, L, 0, by, 0); wraps++; }
            return;
        }
        for (ServerPlayer p : who) if (near(c, p) && (over ? p.getY() >= c.high() : p.getY() <= c.low())) across(L, p, c, false);
    }

    static boolean near(Column c, ServerPlayer p) { return c.id >= 0 || Math.hypot(p.getX(), p.getZ()) < 60; }

    /** Two shafts whose people have come within sight of each other's numbers: the later one's come over. */
    private static void meet(ServerLevel L, Map<Column, List<ServerPlayer>> in) {
        List<Column> cs = new ArrayList<>(in.keySet());
        cs.sort(java.util.Comparator.comparingInt(c -> c.id));
        for (int i = 1; i < cs.size(); i++) for (int j = 0; j < i; j++) {
            Column a = cs.get(j), b = cs.get(i);
            if (a.id < 0 && b.id < 0 && a.base.equals(Num.ZERO) && b.base.equals(Num.ZERO)) continue;     // the same stairs already
            for (ServerPlayer p : in.get(b)) for (ServerPlayer q : in.get(a)) {
                if (!near(b, p) || !near(a, q)) continue;
                Num n = b.number(p.getY());
                if (Math.abs((double) n.minus(a.number(q.getY()))) < SIGHT && a.holds(n)) { over(L, p, b, a); break; }
            }
        }
    }

    // ------------------------------------------------------------------ moving people

    /** Moved, but not so as you'd know: speed, view and everything else as they were. */
    private static void shift(ServerPlayer p, ServerLevel L, double dx, double dy, double dz) {
        double fell = p.fallDistance;
        p.teleportTo(L, dx, dy, dz, java.util.EnumSet.allOf(Relative.class), 0, 0, false);    // [links: stays in the level]
        p.fallDistance = fell;
    }

    /** To the same step (the same number) in another shaft, one that has it if there is one. */
    private static void across(ServerLevel L, ServerPlayer p, Column from, boolean own) {
        Column to = find(L, from.number(p.getY()), from, own);
        over(L, p, from, to);
    }

    /** Who is about to be moved to another shaft, and from which tick on: mist closes in round them first ({@link StairNet.Ride} 3), as the new shaft has to be drawn from nothing. */
    private static final Map<UUID, Integer> HIDING = new HashMap<>();
    private static final int HIDE = 34;

    /** Test hook: somebody put in a shaft of their own, as when others stay behind. */
    public static void apart(ServerPlayer p) { ServerLevel L = (ServerLevel) p.level(); Column c = of(p); across(L, p, c, true); }

    private static void over(ServerLevel L, ServerPlayer p, Column from, Column to) {
        if (Ahead.waiting(p)) return;
        int time = L.getServer().getTickCount();
        Integer due = HIDING.get(p.getUUID());
        if (due == null || time > due + 100) {
            HIDING.put(p.getUUID(), time + HIDE);
            ServerPlayNetworking.send(p, new StairNet.Ride(3, Num.ZERO, Num.ZERO, 0, 0));
            return;
        }
        if (time < due) return;
        HIDING.remove(p.getUUID());
        Ahead.when(p, L, Ahead.Area.around(to.x(), to.z(), 47), () -> {
            Column now = of(p);
            if (now == null || now == to) return;
            Num n = now.number(p.getY());
            if (!to.holds(n)) return;
            double by = to(n, to) - LongStair.under(p.getY()) / 2.;
            to.deco.around(L, p.getY() + by);
            tell(p, to);
            shift(p, L, to.x() - now.x(), by, to.z() - now.z());
            moves++;
        });
    }

    private static double to(Num n, Column c) { return n.minus(c.base) / 2.; }

    /** The shaft that has this step: the Starting Room's, one that's in use near it, or a spare one made to. */
    static Column find(ServerLevel L, Num n, Column not, boolean own) {
        Data d = Data.get(L);
        java.util.Set<Integer> used = new java.util.HashSet<>();
        for (ServerPlayer p : L.players()) { Column c = of(p); if (c != null) used.add(c.id); }
        used.addAll(d.held.keySet());
        if (!own) {
            for (int id : new int[]{UP, DOWN}) {
                Column c = d.column(id);
                if (c != not && !c.base.equals(Num.ZERO) && !used.contains(id)) { c.base = Num.ZERO; d.setDirty(); }      // (nobody there: it's the Starting Room's again)
                if (c != not && c.holds(n)) return c;
            }
            for (Column c : d.columns.values()) if (c != not && used.contains(c.id) && c.holds(n)) return c;
        }
        int id = 0;
        while (used.contains(id) || not != null && not.id == id) id++;
        Column c = d.column(id);
        c.base = n.plus(-n.inTurn());                                                    // so that its step 0 is the first of a turn
        d.held.put(id, L.getGameTime());
        d.setDirty();
        return c;
    }

    /** Somebody put on a step, whatever its number. */
    public static void go(ServerPlayer p, Num n, Consumer<ServerPlayer> then) {
        ServerLevel L = LongStair.level(p.level().getServer());
        Column c = find(L, n, null, false);
        Ahead.when(p, L, Ahead.Area.around(c.x(), c.z(), 47), () -> {
            int k = (int) n.minus(c.base);
            Vec3 at = LongStair.middle(k);
            c.deco.around(L, at.y);
            BackroomsDims.send(p, L, c.x() + at.x, at.y, c.z() + at.z, LongStair.uphill(k));    // [links: stays in the level]
            Data.get(L).held.remove(c.id);
            tell(p, c);
            if (then != null) then.accept(p);
        });
    }

    // ------------------------------------------------------------------ kept

    public static final class Data extends SavedData {
        private static final Codec<Data> CODEC = Codec.STRING.listOf().xmap(Data::new, Data::save);
        public static final SavedDataType<Data> TYPE = new SavedDataType<>(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "level_64bit"), Data::new, CODEC, null);
        final Map<Integer, Column> columns = new java.util.TreeMap<>();
        /** Shafts promised to somebody who is on their way. */
        final Map<Integer, Long> held = new HashMap<>();
        /** Whether the camp by the stairs has been put there. */
        boolean camped;
        /** Packs that have been emptied and doors somebody has gone through, by step; and who is behind a door, and which step they left. */
        final java.util.Set<String> gone = new java.util.HashSet<>();
        final Map<UUID, Num> behind = new HashMap<>();
        /** Those the Starting Room is gone for. */
        final java.util.Set<UUID> lost = new java.util.HashSet<>();

        public Data() {}

        private Data(List<String> in) {
            for (String s : in) {
                String[] p = s.split("\\|");
                if (s.equals("camp")) camped = true;
                else if (p[0].equals("g")) gone.add(p[1]);
                else if (p[0].equals("l")) lost.add(UUID.fromString(p[1]));
                else if (p[0].equals("b")) behind.put(UUID.fromString(p[1]), new Num(Integer.parseInt(p[2]), Long.parseLong(p[3])));
                else if (p[0].equals("c")) columns.put(Integer.parseInt(p[1]), new Column(Integer.parseInt(p[1]), new Num(Integer.parseInt(p[2]), Long.parseLong(p[3]))));
                else if (p[0].equals("d")) column(Integer.parseInt(p[1])).deco.load(p);
            }
        }

        private List<String> save() {
            List<String> out = new ArrayList<>();
            if (camped) out.add("camp");
            for (UUID u : lost) out.add("l|" + u);
            for (String g : gone) out.add("g|" + g);
            behind.forEach((u, n) -> out.add("b|" + u + "|" + n.lap() + "|" + n.n()));
            for (Column c : columns.values()) {
                out.add("c|" + c.id + "|" + c.base.lap() + "|" + c.base.n());
                c.deco.save(out);
            }
            return out;
        }

        Column column(int id) { return columns.computeIfAbsent(id, k -> new Column(k, Num.ZERO)); }

        public static Data get(ServerLevel L) {
            Data d = L.getDataStorage().computeIfAbsent(TYPE);
            long now = L.getGameTime();
            d.held.values().removeIf(t -> now - t > 1400);
            return d;
        }
    }
}
