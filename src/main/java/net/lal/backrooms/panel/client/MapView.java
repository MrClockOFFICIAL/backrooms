package net.lal.backrooms.panel.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.lal.backrooms.panel.Rank;
import net.lal.backrooms.panel.map.Canvas;
import net.lal.backrooms.panel.map.Real;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.StringTag;

/** A level seen from above: as far as anybody likes in any direction, as close as they like. Draws whatever the server's map of it is made of, and knows nothing of any level. */
final class MapView {
    private static final class Tile { int[] shapes; List<CompoundTag> points = List.of(), labels = List.of(); long at; boolean asked; }

    /** Something that moves: where it was at the last word from the server, and the one before. */
    private static final class Mark { CompoundTag t; double x0, z0, x1, z1; long at; boolean here; }

    private final PanelScreen p;
    List<CompoundTag> levels = List.of();
    CompoundTag level;
    int floor;
    private double cx, cz, s = .25, toX, toZ, toS;
    private boolean flying;
    private int x, y, w, h;
    private double pressX, pressY, moved;
    private boolean pressed;
    private final Map<String, Tile> tiles = new LinkedHashMap<>(256, .75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, Tile> e) { return size() > 900; }
    };
    private int asking;
    private record Want(String key, String op, CompoundTag args, double far) {}
    private final List<Want> want = new ArrayList<>();
    private final Map<String, Mark> marks = new LinkedHashMap<>();
    /** What the wall checker found last, and on which level. */
    static List<CompoundTag> faults = List.of();
    static String faultsOf = "";
    private List<CompoundTag> things = List.of(), on = List.of();
    private String thingsOf = "";
    /** Kinds that aren't shown. */
    final Set<String> off = new HashSet<>();
    boolean explored, blocks, check;
    /** What's been clicked: a point, or somebody. */
    CompoundTag point;
    String who;
    String follow;
    private int[] trail = {};
    private int t;
    private double hx, hz;
    private boolean over;

    MapView(PanelScreen p) { this.p = p; }

    /** Being waited for: a line drawn across the map ({x0, z0, x1, z1}). And the one being drawn, on the screen. */
    java.util.function.Consumer<int[]> cutting;
    private double[] drawing;

    // ---------------------------------------------------------------- which map

    String word() { return level == null ? "" : level.getStringOr("word", ""); }
    List<CompoundTag> floors() { return level == null ? List.of() : level.getListOrEmpty("floors").compoundStream().toList(); }
    CompoundTag here() { var f = floors(); return f.isEmpty() ? new CompoundTag() : f.get(Math.min(floor, f.size() - 1)); }
    List<CompoundTag> kinds() { return level == null ? List.of() : level.getListOrEmpty("kinds").compoundStream().toList(); }
    private int size(int d) { return level.getIntArray("sizes").orElse(new int[]{1024, 128})[d]; }

    CompoundTag byWord(String word) { for (CompoundTag l : levels) if (l.getStringOr("word", "").equals(word)) return l; return null; }

    boolean open(String word, int f) {
        CompoundTag l = byWord(word);
        if (l == null) return false;
        if (l != level) { marks.clear(); who = null; }
        level = l;
        floor = Math.clamp(f, 0, Math.max(0, floors().size() - 1));
        point = null;
        want.clear();
        int[] at = at(here());
        if (at != null && away(at, cx, cz) > 2048) put(at[0], at[1], s);              // (this floor is somewhere else altogether)
        watch();
        return true;
    }

    /** Where a floor is that's off by itself in its dimension; null for one that's simply everywhere. */
    private static int[] at(CompoundTag f) { return f.getIntArray("at").orElse(null); }
    private static double away(int[] at, double x, double z) { return Math.max(Math.abs(at[0] - x), Math.abs(at[1] - z)); }

    /** Every floor of every level in the same place, the highest first: {level, floor number, floor}. */
    List<Object[]> lift() {
        List<Object[]> l = new ArrayList<>();
        if (level == null) return l;
        for (CompoundTag v : levels) if (v.getStringOr("dim", "").equals(level.getStringOr("dim", " "))) {
            int n = 0;
            for (CompoundTag f : v.getListOrEmpty("floors").compoundStream().toList()) l.add(new Object[]{v, n++, f});
        }
        l.sort(java.util.Comparator.comparingInt(q -> -((CompoundTag) q[2]).getIntOr("y0", 0)));
        return l;
    }

    /** The next floor up or down from this one, whatever level it's in. */
    void step(int up) {
        List<Object[]> l = lift();
        for (int i = 0; i < l.size(); i++) if (l.get(i)[0] == level && (int) l.get(i)[1] == floor) {
            int to = i - up;
            if (to >= 0 && to < l.size()) open(((CompoundTag) l.get(to)[0]).getStringOr("word", ""), (int) l.get(to)[1]);
            return;
        }
    }

    void fly(double x, double z, double scale) { toX = x; toZ = z; toS = scale; flying = true; }
    void put(double x, double z, double scale) { cx = x; cz = z; s = scale; flying = false; }
    double scale() { return s; }
    double[] middle() { return new double[]{cx, cz}; }

    void zoom(double by) { fly(cx, cz, Math.clamp((flying ? toS : s) * by, .07, 24)); }

    /** To wherever a player is, floor and all. */
    void find(String id, boolean close) {
        Link.ask("map.where", Link.args("id", id), d -> {
            if (!open(d.getStringOr("level", ""), d.getIntOr("floor", 0))) { p.say(d.getStringOr("name", "They") + " is in " + d.getStringOr("title", "a level without a map"), Ui.WARN); follow = null; return; }
            who = id;
            fly(d.getDoubleOr("x", 0), d.getDoubleOr("z", 0), close ? Math.max(s, 3) : s);
        });
    }

    // ---------------------------------------------------------------- twenty times a second

    void tick() {
        if (level == null) return;
        if (t++ % 10 == 0) watch();
        String of = word();
        if (t % 40 == 2 || !thingsOf.equals(of) && t % 5 == 0) Link.ask("map.things", Link.args("level", of), d -> { thingsOf = of; things = d.getListOrEmpty("l").compoundStream().toList(); on = d.getListOrEmpty("on").compoundStream().toList(); }, e -> {});
        if (t % 40 == 1) {
            Mark m = who == null ? null : marks.get(who);
            if (m != null && m.t.getBooleanOr("p", false)) Link.ask("map.trail", Link.args("id", who, "level", word()), d -> trail = d.getIntArray("p").orElse(new int[0]), q -> {});
            else trail = new int[0];
        }
        if (follow != null && t % 10 == 0 && (!marks.containsKey(follow) || !marks.get(follow).here)) find(follow, false);
        want.sort(java.util.Comparator.comparingDouble(Want::far));
        while (asking < 10 && !want.isEmpty()) {
            Want q = want.removeFirst();
            asking++;
            Link.ask(q.op, q.args, d -> { asking--; got(q.key, d); }, e -> { asking--; Tile l = tiles.get(q.key); if (l != null) { l.asked = false; l.at = System.currentTimeMillis() - (e.startsWith("Too many") ? 19000 : 0); } });
        }
    }

    private void got(String key, CompoundTag d) {
        Tile l = tiles.computeIfAbsent(key, k -> new Tile());
        l.asked = false;
        l.at = System.currentTimeMillis();
        switch (key.charAt(0)) {
            case 'm' -> {
                l.shapes = d.getIntArray("s").orElse(new int[0]);
                l.points = d.getListOrEmpty("p").compoundStream().toList();
                l.labels = d.getListOrEmpty("l").compoundStream().toList();
            }
            case 'r', 'c' -> {
                int[] c = d.getIntArray("c").orElse(null);
                if (c == null || c.length < Real.SIZE * Real.SIZE) { l.shapes = new int[0]; return; }
                Canvas v = new Canvas(0, 0, Real.SIZE);
                v.grid(0, 0, Real.SIZE, Real.SIZE, (a, b) -> c[b * Real.SIZE + a]);
                l.shapes = v.done().getIntArray("s").orElse(new int[0]);
            }
            default -> {                                                       // (dark over every chunk nobody has made)
                int[] b = d.getIntArray("b").orElse(new int[32]);
                Canvas v = new Canvas(0, 0, 32);
                v.grid(0, 0, 32, 32, (a, q) -> (b[q] >> a & 1) == 0 ? 0xB8111318 : 0);
                l.shapes = v.done().getIntArray("s").orElse(new int[0]);
            }
        }
    }

    private void watch() {
        if (level == null || w == 0) return;
        double a = w / 2. / s + 24, b = h / 2. / s + 24;
        CompoundTag f = here();
        Link.ask("map.watch", Link.args("level", word(), "x0", cx - a, "z0", cz - b, "x1", cx + a, "z1", cz + b, "y0", (double) f.getIntOr("low", 0), "y1", f.getIntOr("y1", 0) + 1.), null, e -> {});
    }

    void close() { Link.ask("map.watch", new CompoundTag(), null, e -> {}); }

    void live(CompoundTag d) {
        if (level == null || !d.getStringOr("dim", "").equals(level.getStringOr("dim", " "))) return;
        for (Mark m : marks.values()) m.here = false;
        long now = System.currentTimeMillis();
        for (CompoundTag q : d.getListOrEmpty("l").compoundStream().toList()) {
            Mark m = marks.get(q.getStringOr("id", ""));
            double nx = q.getDoubleOr("x", 0), nz = q.getDoubleOr("z", 0);
            if (m == null) { marks.put(q.getStringOr("id", ""), m = new Mark()); m.x1 = nx; m.z1 = nz; }
            double[] at = at(m, now);
            m.x0 = at[0]; m.z0 = at[1]; m.x1 = nx; m.z1 = nz;
            m.at = now;
            m.t = q;
            m.here = true;
        }
        marks.values().removeIf(m -> !m.here);
    }

    private static double[] at(Mark m, long now) {
        double k = m.at == 0 ? 1 : Math.clamp((now - m.at) / 260., 0, 1);
        if (Math.abs(m.x1 - m.x0) + Math.abs(m.z1 - m.z0) > 40) k = 1;
        return new double[]{m.x0 + (m.x1 - m.x0) * k, m.z0 + (m.z1 - m.z0) * k};
    }

    CompoundTag somebody() { Mark m = who == null ? null : marks.get(who); return m == null ? null : m.t; }
    int moving() { return marks.size(); }

    // ---------------------------------------------------------------- drawing

    private double sx(double bx) { return x + w / 2. + (bx - cx) * s; }
    private double sy(double bz) { return y + h / 2. + (bz - cz) * s; }

    private Tile tile(char what, int detail, int i, int j, int size, String op) {
        String key = what + "|" + word() + "|" + floor + "|" + detail + "|" + i + "|" + j;
        Tile l = tiles.computeIfAbsent(key, k -> new Tile());
        long now = System.currentTimeMillis();
        if (!l.asked && (l.at == 0 || now - l.at > 20000)) {
            l.asked = true;
            CompoundTag a = Link.args("level", word(), "floor", floor, "detail", detail, "i", i, "j", j);
            if (what == 'c') a.putBoolean("check", true);
            want.add(new Want(key, op, a, Math.hypot((i + .5) * size - cx, (j + .5) * size - cz) + (l.at > 0 ? 1e6 : 0)));
        }
        return l;
    }

    private interface Each { void at(int i, int j); }

    private void each(int size, Each go) {
        int i0 = (int) Math.floor((cx - w / 2. / s) / size), i1 = (int) Math.floor((cx + w / 2. / s) / size), j0 = (int) Math.floor((cz - h / 2. / s) / size), j1 = (int) Math.floor((cz + h / 2. / s) / size);
        for (int i = i0; i <= i1; i++) for (int j = j0; j <= j1; j++) go.at(i, j);
    }

    void draw(Ui u, int x, int y, int w, int h) {
        this.x = x; this.y = y; this.w = w; this.h = h;
        if (level == null) return;
        if (follow != null) { Mark m = marks.get(follow); if (m != null && !flying) { double[] a = at(m, System.currentTimeMillis()); cx = a[0]; cz = a[1]; } }
        if (flying) {
            double k = .22;
            cx += (toX - cx) * k; cz += (toZ - cz) * k; s *= Math.pow(toS / s, k);
            if (Math.abs(toX - cx) * s < .5 && Math.abs(toZ - cz) * s < .5 && Math.abs(toS / s - 1) < .01) { cx = toX; cz = toZ; s = toS; flying = false; }
        }
        // (what's no longer in sight isn't asked for)
        for (Want q : want) { Tile l = tiles.get(q.key); if (l != null) l.asked = false; }
        want.clear();
        u.clip(x, y, w, h);
        u.rect(x, y, w, h, 0xFF0D0E12);
        var z = u.zone("map:field", x, y, w, h, (a, b, n) -> { if (n == 0 && cutting != null) drawing = new double[]{a, b, a, b}; else if (n == 0) { pressed = true; pressX = a; pressY = b; moved = 0; } else if (n == 1) menu(a, b); });
        z.drag = (dx, dy, n) -> { if (drawing != null) { drawing[2] += dx; drawing[3] += dy; return; } moved += Math.abs(dx) + Math.abs(dy); if (moved > 3) { cx -= dx / s; cz -= dy / s; flying = false; follow = null; } };
        z.wheel = d -> {
            double was = s, bx = cx + (u.mx - x - w / 2.) / s, bz = cz + (u.my - y - h / 2.) / s;
            s = Math.clamp(s * Math.pow(1.2, d), .07, 24);
            flying = false;
            if (follow == null) { cx = bx - (bx - cx) * was / s; cz = bz - (bz - cz) * was / s; }
        };
        over = u.over(x, y, w, h);
        hx = cx + (u.mx - x - w / 2.) / s;
        hz = cz + (u.my - y - h / 2.) / s;
        int detail = s >= .8 ? 1 : 0, big = size(0), small = size(1);
        List<Tile> seen = new ArrayList<>();
        boolean[] missing = new boolean[1];
        if (detail == 1) each(small, (i, j) -> { Tile l = tile('m', 1, i, j, small, "map.tile"); seen.add(l); if (l.shapes == null) missing[0] = true; });
        if (detail == 0 || missing[0]) each(big, (i, j) -> { Tile l = tile('m', 0, i, j, big, "map.tile"); if (detail == 0) seen.add(l); if (l.shapes != null) u.shapes(l.shapes, sx(i * (double) big), sy(j * (double) big), s); });
        if (detail == 1) each(small, (i, j) -> {
            Tile l = tile('m', 1, i, j, small, "map.tile");
            if (l.shapes == null) return;
            double a = sx(i * (double) small), b = sy(j * (double) small);
            if (missing[0]) u.shapes(new int[]{0, small << 16 | small, 0xFF0D0E12}, a, b, s);
            u.shapes(l.shapes, a, b, s);
        });
        if (blocks && s >= 1) each(Real.SIZE, (i, j) -> { Tile l = tile('r', 1, i, j, Real.SIZE, "map.real"); if (l.shapes != null) u.shapes(l.shapes, sx(i * (double) Real.SIZE), sy(j * (double) Real.SIZE), s); });
        if (check && s >= 1) each(Real.SIZE, (i, j) -> { Tile l = tile('c', 1, i, j, Real.SIZE, "map.real"); if (l.shapes != null) u.shapes(l.shapes, sx(i * (double) Real.SIZE), sy(j * (double) Real.SIZE), s); });
        if (explored) each(512, (i, j) -> { Tile l = tile('e', 0, i, j, 512, "map.explored"); if (l.shapes != null) u.shapes(l.shapes, sx(i * 512.), sy(j * 512.), s * 16); });
        grid(u, small, big);
        for (Tile l : seen) for (CompoundTag q : l.labels) if (q.getIntOr("w", 0) * s > 90 && s >= 1.2)
            u.middle(u.cut(q.getStringOr("t", ""), (int) (q.getIntOr("w", 0) * s) - 8, "text", 11), (int) sx(q.getDoubleOr("x", 0)), (int) sy(q.getDoubleOr("z", 0)) - 6, "text", 11, 0xD0ECEAE3);
        trail(u);
        points(u, seen);
        things(u);
        movers(u);
        if (drawing != null) { u.line(drawing[0], drawing[1], drawing[2], drawing[3], 3, Ui.AC); u.dot((int) drawing[0], (int) drawing[1], 5, Ui.AC); u.dot((int) drawing[2], (int) drawing[3], 5, Ui.AC); }
        foot(u);
        u.unclip();
    }

    private void grid(Ui u, int small, int big) {
        int g = small * s >= 60 ? small : big;
        if (g * s < 60) return;
        int i0 = (int) Math.floor((cx - w / 2. / s) / g), i1 = (int) Math.floor((cx + w / 2. / s) / g), j0 = (int) Math.floor((cz - h / 2. / s) / g), j1 = (int) Math.floor((cz + h / 2. / s) / g);
        for (int i = i0; i <= i1 + 1; i++) { int a = (int) sx(i * (double) g); u.rect(a, y, 1, h, 0x38ECEAE3); if (s >= .25) u.mono("" + i * g, a + 4, y + h - 40, 0xA0969BA7); }
        for (int j = j0; j <= j1 + 1; j++) { int b = (int) sy(j * (double) g); u.rect(x, b, w, 1, 0x38ECEAE3); if (s >= .25 && b > y + 56) u.mono("" + j * g, x + 6, b + 3, 0xA0969BA7); }
        if (over && g == small) { int i = Math.floorDiv((int) Math.floor(hx), g), j = Math.floorDiv((int) Math.floor(hz), g); u.rect((int) sx(i * (double) g), (int) sy(j * (double) g), (int) (g * s), 1, 0x90D9C35A); u.rect((int) sx(i * (double) g), (int) sy(j * (double) g), 1, (int) (g * s), 0x90D9C35A); }
    }

    /** Beds, places where somebody died, holes in the walls; and what's going on, along the bottom. */
    private void things(Ui u) {
        CompoundTag f = here();
        if (thingsOf.equals(word())) for (CompoundTag q : things) {
            double y0 = q.getDoubleOr("y", 0);
            boolean bed = q.getStringOr("k", "").equals("bed");
            if (off.contains(bed ? "#beds" : "#deaths") || y0 < f.getIntOr("low", 0) - 1 || y0 > f.getIntOr("y1", 0) + 1) continue;
            pin(u, q, bed ? "bed" : "skull", bed ? 0xFFD98F4F : 0xFFE06C5B);
        }
        if (faultsOf.equals(word())) for (CompoundTag q : faults) if (q.getIntOr("y", 0) >= f.getIntOr("low", 0) - 1 && q.getIntOr("y", 0) <= f.getIntOr("y1", 0) + 1) pin(u, q, "warn", Ui.WARN);
        int b = y + h - 52;
        if (thingsOf.equals(word())) for (CompoundTag q : on) {
            int left = q.getIntOr("left", -1);
            String t = q.getStringOr("t", "") + (left < 0 ? ", until it's ended" : ", " + left / 1200 + ":" + String.format("%02d", left / 20 % 60));
            u.round(x + 8, b, u.width(t, "text", 13) + 36, 24, 8, 0xE0111318);
            u.dot(x + 22, b + 12, 4, Ui.WARN);
            u.text(t, x + 34, b + 6, Ui.TX);
            b -= 28;
        }
    }

    private void pin(Ui u, CompoundTag q, String icon, int c) {
        int a = (int) sx(q.getDoubleOr("x", 0)), b = (int) sy(q.getDoubleOr("z", 0));
        if (a < x - 12 || b < y - 12 || a > x + w + 12 || b > y + h + 12) return;
        boolean o = u.over(a - 10, b - 10, 20, 20);
        u.dot(a, b, 11, 0xFF0D0E12);
        u.dot(a, b, 10, c);
        u.icon(icon, a - 7, b - 7, 14, 0xFF16150F);
        if (o) u.tip = q.getStringOr("t", "") + "\n" + (int) Math.floor(q.getDoubleOr("x", 0)) + ", " + (int) q.getDoubleOr("y", 0) + ", " + (int) Math.floor(q.getDoubleOr("z", 0));
    }

    private void trail(Ui u) {
        for (int i = 0; i + 5 < trail.length; i += 3) {
            double ax = trail[i] + .5, az = trail[i + 2] + .5, bx = trail[i + 3] + .5, bz = trail[i + 5] + .5;
            if (Math.abs(ax - bx) + Math.abs(az - bz) < 48) u.line(sx(ax), sy(az), sx(bx), sy(bz), 2, 0xB074AEE8);
        }
    }

    CompoundTag kind(String id) { for (CompoundTag k : kinds()) if (k.getStringOr("id", "").equals(id)) return k; return null; }

    private void points(Ui u, List<Tile> seen) {
        List<int[]> put = new ArrayList<>(), names = new ArrayList<>();
        CompoundTag hover = null;
        List<CompoundTag> all = new ArrayList<>();
        Map<String, Integer> many = new HashMap<>();
        for (Tile l : seen) for (CompoundTag q : l.points) { all.add(q); many.merge(q.getStringOr("k", ""), 1, Integer::sum); }
        int apart = s >= .8 ? 12 : 34;                                         // from afar only as many as can be told apart, the rarest kinds first
        if (s < .8) all.sort(java.util.Comparator.comparingInt(q -> many.get(q.getStringOr("k", ""))));
        for (CompoundTag q : all) {
            String kind = q.getStringOr("k", "");
            CompoundTag k = kind(kind);
            if (k == null || off.contains(kind) || k.getBooleanOr("near", false) && s < .8) continue;
            int a = (int) sx(q.getDoubleOr("x", 0)), b = (int) sy(q.getDoubleOr("z", 0));
            if (a < x - 12 || b < y - 12 || a > x + w + 12 || b > y + h + 12) continue;
            if (kind.equals("room")) {                                                                  // a room's only its name, where there's room for one
                String t = q.getStringOr("t", "");
                int n = u.width(t, "text", 11) / 2 + 4;
                boolean full = s < 2.5;
                for (int[] r : names) if (Math.abs(r[0] - a) < r[2] + n && Math.abs(r[1] - b) < 14) { full = true; break; }
                if (full) continue;
                names.add(new int[]{a, b, n});
                u.middle(t, a + 1, b - 5, "text", 11, 0xC0101014);
                u.middle(t, a, b - 6, "text", 11, 0xE0ECEAE0);
                continue;
            }
            boolean me = q.equals(point), o = u.over(a - 11, b - 11, 22, 22), room = true;
            for (int[] r : put) if (Math.abs(r[0] - a) < apart && Math.abs(r[1] - b) < apart) { room = false; break; }
            if (!room && !me) { if (s >= .8) u.dot(a, b, 3, k.getIntOr("colour", -1)); if (s < .8 || !o) continue; }
            put.add(new int[]{a, b});
            if (o) hover = q;
            int c = k.getIntOr("colour", -1), r = me || o ? 12 : 10;
            u.dot(a, b, r + 1, me ? Ui.TX : 0xFF0D0E12);
            u.dot(a, b, r, c);
            u.icon(k.getStringOr("icon", "place"), a - 7, b - 7, 14, 0xFF16150F);
            if (me || s >= 2.5) name(u, q.getStringOr("t", ""), a, b + 14);
            CompoundTag pick = q;
            var z = u.zone("point:" + kind, a - 11, b - 11, 22, 22, () -> { point = pick; who = null; });
            pass(u, z);
        }
        if (hover != null) u.tip = hover.getStringOr("t", "");
    }

    /** (The wheel and a drag go through to the map under it.) */
    private void pass(Ui u, Ui.Zone z) { Ui.Zone f = u.named.get("map:field"); if (f != null) { z.wheel = f.wheel; z.drag = f.drag; } }

    private void name(Ui u, String t, int a, int b) {
        int n = u.width(t, "text", 11);
        u.round(a - n / 2 - 5, b, n + 10, 16, 5, 0xD0111318);
        u.small(t, a - n / 2, b + 3, Ui.TX);
    }

    private void movers(Ui u) {
        long now = System.currentTimeMillis();
        for (var e : marks.entrySet()) {
            Mark m = e.getValue();
            boolean pl = m.t.getBooleanOr("p", false);
            if (off.contains(pl ? "#players" : "#creatures")) continue;
            double[] at = at(m, now);
            int a = (int) sx(at[0]), b = (int) sy(at[1]), r = pl ? 13 : 10;
            boolean me = e.getKey().equals(who), o = u.over(a - r, b - r, r * 2, r * 2);
            double turn = Math.toRadians(m.t.getIntOr("r", 0));
            u.turned("arrow", a - Math.sin(turn) * (r + 6), b + Math.cos(turn) * (r + 6), 12, (float) (turn + Math.PI), pl ? Ui.AC : m.t.getIntOr("ring", 0xFFB9BDC9));
            u.dot(a, b, r + (me ? 3 : 2), me ? Ui.TX : pl ? Ui.AC : m.t.getIntOr("ring", 0xFFB9BDC9));
            u.dot(a, b, r, 0xFF16181E);
            if (pl) face(u, e.getKey(), a - 8, b - 8, 16);
            else u.icon("creatures", a - 7, b - 7, 14, m.t.getIntOr("ring", 0xFFB9BDC9));
            String say = m.t.getStringOr("say", "");
            if (pl || me || o || s >= 1.5) name(u, m.t.getStringOr("t", "") + (say.isEmpty() ? "" : " · " + say), a, b + r + 5);
            if (o) u.tip = pl ? m.t.getStringOr("t", "") + "\nHealth " + m.t.getIntOr("hp", 0) + " of " + m.t.getIntOr("hpMax", 20) + "\nSanity " + m.t.getIntOr("sanity", 0) + ", thirst " + m.t.getIntOr("thirst", 0) : m.t.getStringOr("t", "") + (say.isEmpty() ? "" : "\n" + say);
            var z = u.zone((pl ? "player:" : "creature:") + m.t.getStringOr(pl ? "t" : "k", ""), a - r, b - r, r * 2, r * 2, () -> { who = e.getKey(); point = null; t = 0; });
            pass(u, z);
        }
    }

    static void face(Ui u, String id, int x, int y, int size) {
        var c = Minecraft.getInstance().getConnection();
        var i = c == null ? null : c.getPlayerInfo(java.util.UUID.fromString(id));
        if (i != null) PlayerFaceExtractor.extractRenderState(u.g, i.getSkin(), x, y, size);
        else u.icon("players", x, y, size, Ui.AC);
    }

    private void foot(Ui u) {
        int n = size(1);
        String a = !over ? "" : (int) Math.floor(hx) + ", " + (int) Math.floor(hz) + "   section " + Math.floorDiv((int) Math.floor(hx), n) + ", " + Math.floorDiv((int) Math.floor(hz), n);
        double blocks = 100 / s;
        double step = Math.pow(10, Math.floor(Math.log10(blocks)));
        step *= blocks / step >= 5 ? 5 : blocks / step >= 2 ? 2 : 1;
        int bar = (int) (step * s), by = y + h - 22;
        String say = (int) step + (step == 1 ? " block" : " blocks");
        int all = bar + 14 + u.width(say, "mono", 11) + (a.isEmpty() ? 0 : u.width(a, "mono", 11) + 22);
        u.round(x + 8, by - 4, all + 20, 22, 8, 0xD0111318);
        u.rect(x + 18, by + 9, bar, 2, Ui.TX); u.rect(x + 18, by + 5, 1, 6, Ui.TX); u.rect(x + 17 + bar, by + 5, 1, 6, Ui.TX);
        u.mono(say, x + 28 + bar, by + 2, Ui.TX);
        if (!a.isEmpty()) u.mono(a, x + 48 + bar + u.width(say, "mono", 11), by + 2, Ui.DIM);
        if (asking > 0) u.monoRight("drawing…", x + w - 14, by + 2, Ui.DIM);
    }

    // ---------------------------------------------------------------- hands

    void letGo() {
        if (drawing != null) {
            double[] q = drawing;
            drawing = null;
            if (Math.hypot(q[2] - q[0], q[3] - q[1]) > 12 && cutting != null) cutting.accept(new int[]{(int) Math.floor(cx + (q[0] - x - w / 2.) / s), (int) Math.floor(cz + (q[1] - y - h / 2.) / s), (int) Math.floor(cx + (q[2] - x - w / 2.) / s), (int) Math.floor(cz + (q[3] - y - h / 2.) / s)});
            return;
        }
        if (pressed && moved <= 3) { point = null; who = null; follow = null; }
        pressed = false;
    }

    /** A right click: what can be done just there. */
    private void menu(double a, double b) {
        int bx = (int) Math.floor(cx + (a - x - w / 2.) / s), bz = (int) Math.floor(cz + (b - y - h / 2.) / s);
        CompoundTag to = Link.args("level", word(), "floor", floor, "x", bx, "z", bz);
        List<String> names = new ArrayList<>();
        List<Runnable> go = new ArrayList<>();
        if (p.rank().atLeast(Rank.MODERATOR)) {
            names.add("Teleport here"); go.add(() -> Link.ask("tp.here", to, d -> p.say("Off you go", Ui.OK)));
            names.add("Send a player here…"); go.add(() -> players("", q -> { CompoundTag c = to.copy(); c.putString("id", q.getStringOr("id", "")); Link.ask("tp.here", c, d -> p.say(q.getStringOr("name", "") + " sent there", Ui.OK)); }));
        }
        if (p.rank().atLeast(Rank.ADMIN)) {
            names.add("Spawn a creature here…"); go.add(() -> Link.ask("creatures.kinds", new CompoundTag(), d -> {
                List<CompoundTag> l = d.getListOrEmpty("kinds").compoundStream().toList();
                p.menu((int) p.u.mx, (int) p.u.my, 260, l.stream().map(q -> q.getStringOr("title", "")).toList(), -1, i -> {
                    CompoundTag c = to.copy(); c.putString("kind", l.get(i).getStringOr("id", ""));
                    Link.ask("creature.spawn", c, q -> p.say(l.get(i).getStringOr("title", "") + " put there", Ui.OK));
                });
            }));
            names.add("Look for holes here"); go.add(() -> { p.say("Looking…", Ui.DIM); Link.ask("walls.check", to.copy(), d -> { faultsOf = word(); faults = d.getListOrEmpty("l").compoundStream().toList(); p.say(d.getStringOr("said", "") + ": " + (d.getIntOr("n", 0) == 0 ? "nothing wrong" : d.getIntOr("n", 0) + " to look at"), faults.isEmpty() ? Ui.OK : Ui.WARN); }); });
            names.add("Build this piece again…"); go.add(() -> p.sure("Build this piece again?", "The " + level.getIntOr("piece", 64) + " by " + level.getIntOr("piece", 64) + " blocks round " + bx + ", " + bz + " are built over again as they were planned. Anything people built, dropped or left in chests there may be gone. It can't be undone.", "Build it again", true, () -> Link.ask("piece.rebuild", to.copy(), d -> { p.say("Built again", Ui.OK); tiles.keySet().removeIf(k -> k.charAt(0) == 'r' || k.charAt(0) == 'c'); })));
            names.add("Start an event here…"); go.add(() -> Link.ask("events", new CompoundTag(), d -> {
                List<CompoundTag> l = d.getListOrEmpty("events").compoundStream().filter(q -> q.getBooleanOr("place", false) && (q.getStringOr("level", "").isEmpty() || q.getStringOr("level", "").equals(word()))).toList();
                if (l.isEmpty()) { p.say("Nothing that happens in one place can be started on this level", Ui.WARN); return; }
                p.menu((int) p.u.mx, (int) p.u.my, 260, l.stream().map(q -> q.getStringOr("title", "")).toList(), -1, i -> {
                    CompoundTag c = to.copy(); c.putString("event", l.get(i).getStringOr("id", ""));
                    Link.ask("event.start", c, q -> p.say(l.get(i).getStringOr("title", "") + ": started", Ui.OK));
                });
            }));
        }
        names.add("Copy the coordinates"); go.add(() -> { Minecraft.getInstance().keyboardHandler.setClipboard(bx + " " + (here().getIntOr("y0", 0) + 1) + " " + bz); p.say("Copied", Ui.OK); });
        p.menu((int) a, (int) b, 230, names, -1, i -> go.get(i).run());
    }

    /** A list of who's on, to pick from. {@code first}: something to say before them (or ""). */
    void players(String first, java.util.function.Consumer<CompoundTag> then) {
        Link.ask("map.players", new CompoundTag(), d -> {
            List<CompoundTag> l = d.getListOrEmpty("players").compoundStream().toList();
            List<String> n = new ArrayList<>();
            if (!first.isEmpty()) n.add(first);
            for (CompoundTag q : l) n.add(q.getStringOr("name", "") + "  ·  " + q.getStringOr("title", ""));
            p.menu((int) p.u.mx, (int) p.u.my, 280, n, -1, i -> then.accept(first.isEmpty() ? l.get(i) : i == 0 ? null : l.get(i - 1)));
        });
    }

    void nearest(String what, String title, CompoundTag from) {
        CompoundTag a = Link.args("level", word(), "floor", floor, "what", what);
        if (from != null) for (String k : new String[]{"x", "y", "z"}) a.putDouble(k, from.getDoubleOr(k, 0));
        else { a.putDouble("x", cx); a.putDouble("y", here().getIntOr("y0", 0)); a.putDouble("z", cz); }
        if (from != null) a.putString("dim", from.getStringOr("dim", ""));
        p.say("Looking for " + title + "…", Ui.AC);
        Link.ask("map.nearest", a, d -> {
            double px = d.getDoubleOr("x", 0), py = d.getDoubleOr("y", 0), pz = d.getDoubleOr("z", 0);
            String of = from == null ? "the middle of the map" : from.getStringOr("name", "");
            p.say(d.getStringOr("t", title) + ": " + String.format(java.util.Locale.ROOT, "%,d", d.getIntOr("far", 0)) + " blocks " + d.getStringOr("way", "") + " of " + of, Ui.OK);
            follow = null;
            goTo(d.getStringOr("dim", ""), px, py, pz);
            CompoundTag q = new CompoundTag();
            q.putString("k", kind(what) != null ? what : ""); q.putString("t", d.getStringOr("t", title)); q.putDouble("x", px); q.putDouble("y", py); q.putDouble("z", pz);
            point = q;
        });
    }

    /** To the floor that height is on. */
    void goTo(String dim, double px, double py, double pz) {
        for (CompoundTag v : levels) if (v.getStringOr("dim", "").equals(dim)) {
            int n = 0, best = -1;
            double least = Double.MAX_VALUE;
            for (CompoundTag f : v.getListOrEmpty("floors").compoundStream().toList()) {
                double d = at(f) == null ? 0 : away(at(f), px, pz);
                if (py >= f.getIntOr("low", 0) && py <= f.getIntOr("y1", 0) + 1 && d < least) { best = n; least = d; }
                n++;
            }
            if (best >= 0) { open(v.getStringOr("word", ""), best); fly(px, pz, Math.max(s, 3)); return; }
        }
        fly(px, pz, Math.max(s, 3));
    }

    /** What can be looked for on this map: {id, words}. */
    List<String[]> findable() {
        List<String[]> l = new ArrayList<>();
        Set<String> had = new HashSet<>();
        for (CompoundTag k : kinds()) { l.add(new String[]{k.getStringOr("id", ""), k.getStringOr("title", "")}); had.add(k.getStringOr("id", "")); }
        if (level != null) for (var q : level.getListOrEmpty("find")) if (q instanceof StringTag g && had.add(g.value())) { String v = g.value().replace('_', ' '); l.add(new String[]{g.value(), Character.toUpperCase(v.charAt(0)) + v.substring(1)}); }
        return l;
    }

    /** For the tests: whether everything in sight has been drawn. */
    boolean drawn() {
        if (level == null || asking > 0 || flying) return false;
        for (Want q : want) { Tile l = tiles.get(q.key); if (l == null || l.at == 0) return false; }
        return true;
    }
}
