package net.lal.backrooms.panel.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.CompoundTag;

/** A level from the side: its floors at their own heights, the ways between them, everybody where they are, and a cut through the plan if a line has been drawn. */
final class SideView {
    /** A floor as it's drawn: which level's and which one, its heights, its place across (floors that aren't over one another stand side by side), and where it is on the screen. */
    private static final class Band { CompoundTag level, floor; int n, y0, y1, col, top, bottom; }

    private final PanelScreen p;
    private final MapView m;
    private final Ui.Scroll scroll = new Ui.Scroll();
    private CompoundTag d = new CompoundTag();
    private int t;
    /** The line, {x0, z0, x1, z1}; and what the plan has along it. */
    private int[] line;
    private Map<String, CompoundTag> cut = Map.of();
    private int n;
    private String of = "";

    SideView(PanelScreen p, MapView m) { this.p = p; this.m = m; }

    void tick() {
        if (m.level == null) return;
        if (!of.equals(m.level.getStringOr("dim", ""))) { of = m.level.getStringOr("dim", ""); d = new CompoundTag(); t = 0; if (line != null) clear(); scroll.top(); }
        if (t++ % 10 == 0) Link.ask("side", Link.args("level", m.word()), q -> d = q, w -> {});
    }

    void clear() { line = null; cut = Map.of(); }
    boolean cut() { return line != null; }

    void cut(int[] l) {
        clear();
        of = m.level.getStringOr("dim", "");
        line = l;
        Link.ask("side.cut", Link.args("level", m.word(), "x0", l[0], "z0", l[1], "x1", l[2], "z1", l[3]), q -> {
            Map<String, CompoundTag> c = new HashMap<>();
            for (CompoundTag f : q.getListOrEmpty("floors").compoundStream().toList()) c.put(f.getStringOr("word", "") + "/" + f.getIntOr("floor", 0), f);
            cut = c;
            n = q.getIntOr("n", 0);
        });
    }

    boolean ready() { return !d.keySet().isEmpty() && (line == null || !cut.isEmpty()); }
    CompoundTag stair() { return d.getCompound("stair").orElse(null); }

    private List<Band> bands() {
        List<Band> l = new ArrayList<>();
        List<String> cols = new ArrayList<>();
        for (Object[] q : m.lift()) {
            Band b = new Band();
            b.level = (CompoundTag) q[0]; b.n = (int) q[1]; b.floor = (CompoundTag) q[2];
            b.y0 = b.floor.getIntOr("y0", 0); b.y1 = b.floor.getIntOr("y1", 0);
            String at = java.util.Arrays.toString(b.floor.getIntArray("at").orElse(new int[0]));
            if (!cols.contains(at)) cols.add(at);
            b.col = cols.indexOf(at);
            l.add(b);
        }
        return l;
    }

    void draw(Ui u, int x, int y, int w, int h) {
        u.card(x, y, w, h);
        if (stair() != null) { stair(u, stair(), x, y + 50, w, h - 60); return; }
        List<Band> all = bands();
        if (all.isEmpty()) return;
        int cols = 1 + all.stream().mapToInt(b -> b.col).max().orElse(0);
        // heights: every floor to scale, but never too thin to read, and the solid ground between them squeezed
        java.util.TreeSet<Integer> edge = new java.util.TreeSet<>();
        for (Band b : all) { edge.add(b.y0); edge.add(b.y1 + 1); }
        List<Integer> e = new ArrayList<>(edge.descendingSet());
        int room = h - 74, tall = 0;
        boolean[] in = new boolean[e.size()];
        int[] px = new int[e.size()];
        double sum = 0;
        for (int i = 0; i + 1 < e.size(); i++) { int lo = e.get(i + 1), hi = e.get(i); in[i] = all.stream().anyMatch(b -> b.y0 < hi && b.y1 + 1 > lo); if (in[i]) sum += hi - lo; }
        double k = Math.max(line == null ? .4 : 1.2, room * .8 / Math.max(1, sum));
        for (int i = 0; i + 1 < e.size(); i++) { int d = e.get(i) - e.get(i + 1); px[i + 1] = tall += in[i] ? Math.max(cols > 1 ? 4 : d < 4 ? 6 : 30, (int) (d * k)) : Math.min(24, Math.max(3, (int) (d * k))); }
        int under = line == null ? 60 : 78;                                       // (room for what it says of the line)
        int top = y + 54 + Math.max(0, (room - tall) / 2), off = u.scroll("side:scroll", scroll, x + 2, y + 50, w - 4, h - under) - (y + 50);
        int left = x + 64, wide = (w - 64 - 190) / cols;
        java.util.function.DoubleUnaryOperator at = v -> {
            for (int i = 0; i + 1 < e.size(); i++) if (v >= e.get(i + 1)) return px[i] + (px[i + 1] - px[i]) * Math.clamp((e.get(i) - v) / (e.get(i) - e.get(i + 1)), 0, 1);
            return px[e.size() - 1];
        };
        int o = top + off;
        for (int i = 0; i + 1 < e.size(); i++) if (!in[i] && e.get(i) - e.get(i + 1) > 12) u.small("⋮ " + (e.get(i) - e.get(i + 1)) + " blocks of nothing", left + 8, o + (px[i] + px[i + 1]) / 2 - 6, Ui.DIM);
        for (Band b : all) {
            b.top = o + (int) at.applyAsDouble(b.y1 + 1);
            b.bottom = o + (int) at.applyAsDouble(b.y0);
            band(u, b, left + b.col * wide, wide - 6);
            u.monoRight("" + b.y0, left - 8, b.bottom - 11, Ui.DIM);
        }
        ways(u, all, left + cols * wide, x + w - 10);
        who(u, all, left, wide, at, o);
        u.scrolled(scroll, x + 2, y + 50, w - 4, h - under, top + off + tall + 20);
        if (line != null) {
            double len = Math.hypot(line[2] - line[0], line[3] - line[1]);
            u.small("Cut from " + line[0] + ", " + line[1] + " to " + line[2] + ", " + line[3] + "  (" + (int) len + " blocks)", x + 16, y + h - 20, Ui.DIM);
        }
    }

    private void band(Ui u, Band b, int x, int w) {
        int c = b.level.getIntOr("colour", -1), h = Math.max(2, b.bottom - b.top - 1);
        boolean on = b.level == m.level && b.n == m.floor, o = u.over(x, b.top, w, h);
        CompoundTag q = cut.get(b.level.getStringOr("word", "") + "/" + b.n);
        u.rect(x, b.top, w, h, q == null ? shade(c, on ? .5 : o ? .42 : .3) : 0xFF0D0E12);
        if (q != null) slice(u, b, q, x, w, h, c);
        u.rect(x, b.bottom - 2, w, 2, q == null ? c : shade(c, .5));
        if (on || o) { u.rect(x, b.top, 3, h, on ? Ui.AC : c); }
        String t = b.floor.getStringOr("title", "");
        if (h >= 14) {
            int tw = u.width(u.cut(t, w - 20, "text", 11), "text", 11);
            if (q != null) u.round(x + 5, b.top + 1, tw + 10, 15, 4, 0xC8111318);
            u.small(u.cut(t, w - 20, "text", 11), x + 10, b.top + 3, on || q == null ? Ui.TX : 0xFFD8D5CC);
        }
        if (o) u.tip = t + "\nY " + b.y0 + " to " + b.y1 + "\nClick for its map";
        var z = u.zone("side:" + b.level.getStringOr("word", "") + ":" + b.n, x, b.top, w, h, () -> { m.open(b.level.getStringOr("word", ""), b.n); open.run(); });
        if (u.named.get("side:scroll") != null) z.wheel = u.named.get("side:scroll").wheel;
    }

    /** What to do when a floor is picked: the page goes back to the map. */
    Runnable open = () -> {};

    /** The plan along the line: solid rock and walls, water, holes in the floor, stairs, doors. */
    private void slice(Ui u, Band b, CompoundTag q, int x, int w, int h, int c) {
        byte[] what = q.getByteArray("w").orElse(new byte[0]);
        int[] top = q.getIntArray("h").orElse(null);
        int k = what.length;
        for (int i = 0; i < k; ) {
            int e = i + 1;
            while (e < k && what[e] == what[i] && (top == null || top[e] == top[i])) e++;
            int a = x + i * w / k, d = Math.max(1, x + e * w / k - a);
            if (top != null) {
                if (top[i] > -30000) { int v = (int) (h * Math.clamp((top[i] - b.y0 + 1.) / Math.max(1, b.y1 - b.y0), 0.02, 1)); u.rect(a, b.bottom - 1 - v, d, v, shade(c, .75)); }
            } else switch (what[i]) {
                case 2 -> u.rect(a, b.top, d, h, shade(c, .8));                                     // wall
                case 3, 9 -> u.rect(a, b.bottom - 1 - h / 3, d, h / 3, shade(c, .55));              // something standing there, a low wall
                case 4 -> u.rect(a, b.bottom - 1 - h / 4, d, h / 4, 0xFF2E6381);                    // water
                case 5 -> u.rect(a, b.bottom - 2, d, 3, 0xFF000000);                                // a hole in the floor
                case 6 -> u.rect(a, b.bottom - 1 - h / 2, d, h / 2, shade(c, 1));                   // stairs
                case 7 -> u.rect(a, b.top, d, h, 0xFF43616C);                                       // glass
                case 8 -> { u.rect(a, b.top, d, h / 3, shade(c, .8)); u.rect(a, b.top + h / 3, d, h - h / 3, 0xFF6B6040); }
                default -> { }
            }
            i = e;
        }
    }

    private static int shade(int c, double by) {
        return 0xFF000000 | (int) ((c >> 16 & 255) * by) << 16 | (int) ((c >> 8 & 255) * by) << 8 | (int) ((c & 255) * by);
    }

    /** The ways between floors, down the right hand side: within a level, and to the levels over and under it. */
    private void ways(Ui u, List<Band> all, int x, int end) {
        int at = x + 8, shown = 0;
        for (CompoundTag q : d.getListOrEmpty("climbs").compoundStream().toList()) {
            List<Band> of = all.stream().filter(b -> b.level.getStringOr("word", "").equals(q.getStringOr("word", "")) && b.col == 0).toList();
            if (of.size() < 2) continue;
            int c = q.getIntOr("colour", -1), a = mid(of.getFirst()), b = mid(of.getLast());
            u.line(at, a, at, b, 2, c);
            for (Band v : of) u.dot(at, mid(v), 4, c);
            u.icon("stairs", at - 6, (a + b) / 2 - 6, 12, c);
            if (u.over(at - 7, a, 14, b - a)) u.tip = q.getStringOr("title", "");
        }
        at += 18;
        for (CompoundTag q : d.getListOrEmpty("ways").compoundStream().toList()) {
            List<Band> f = all.stream().filter(b -> b.level.getStringOr("word", "").equals(q.getStringOr("from", ""))).toList(), g = all.stream().filter(b -> b.level.getStringOr("word", "").equals(q.getStringOr("to", ""))).toList();
            if (f.isEmpty() || g.isEmpty()) continue;
            boolean down = f.getFirst().y0 > g.getFirst().y0;
            Band p = down ? f.getLast() : f.getFirst(), r = down ? g.getFirst() : g.getLast();
            int c = r.level.getIntOr("colour", -1), a = mid(p), b = mid(r), v = at + shown++ * 11;
            if (v > end - 8) break;
            u.line(v, a, v, b, 2, c);
            u.dot(v, a, 3, p.level.getIntOr("colour", -1));
            u.dot(v, b, 4, c);
            if (u.over(v - 5, Math.min(a, b), 10, Math.abs(a - b))) u.tip = q.getStringOr("how", "") + (q.getBooleanOr("back", false) ? " (both ways)" : " (one way)") + "\n" + q.getStringOr("rarity", "");
        }
    }

    private static int mid(Band b) { return (b.top + b.bottom) / 2; }

    private void who(Ui u, List<Band> all, int left, int wide, java.util.function.DoubleUnaryOperator at, int o) {
        List<int[]> put = new ArrayList<>();
        List<CompoundTag> l = new ArrayList<>(d.getListOrEmpty("l").compoundStream().toList());
        l.sort(java.util.Comparator.comparing(q -> !q.getBooleanOr("p", false)));
        for (CompoundTag q : l) {
            boolean pl = q.getBooleanOr("p", false);
            if (m.off.contains(pl ? "#players" : "#creatures")) continue;
            double y = q.getDoubleOr("y", 0), px = q.getDoubleOr("x", 0), pz = q.getDoubleOr("z", 0);
            Band b = null;
            for (Band v : all) if (y >= v.y0 - 1.5 && y <= v.y1 + 1 && (b == null || off(v, px, pz) < off(b, px, pz))) b = v;
            int a = left + (b == null ? 0 : b.col) * wide + wide / 3, r = pl ? 9 : 6, h = o + (int) at.applyAsDouble(y) - r;
            if (line != null) {                                                               // (as far along the line as they are, if they're anywhere near it)
                double lx = line[2] - line[0], lz = line[3] - line[1], n = lx * lx + lz * lz, k = n == 0 ? 0 : ((px - line[0]) * lx + (pz - line[1]) * lz) / n;
                if (k < 0 || k > 1 || Math.hypot(line[0] + lx * k - px, line[1] + lz * k - pz) > 24) continue;
                a = left + (int) ((wide - 6) * k);
            } else for (int g = 0; g < 60; g++) { boolean free = true; for (int[] v : put) if (Math.abs(v[0] - a) < 20 && Math.abs(v[1] - h) < 18) { free = false; break; } if (free) break; a += 20; }
            if (a > left + ((b == null ? 0 : b.col) + 1) * wide - 12) continue;
            put.add(new int[]{a, h});
            u.dot(a, h, r + 2, pl ? Ui.AC : q.getIntOr("ring", 0xFFB9BDC9));
            u.dot(a, h, r, 0xFF16181E);
            if (pl) MapView.face(u, q.getStringOr("id", ""), a - 6, h - 6, 12); else u.icon("creatures", a - 5, h - 5, 10, q.getIntOr("ring", 0xFFB9BDC9));
            if (u.over(a - r, h - r, r * 2, r * 2)) u.tip = q.getStringOr("t", "") + "\nY " + (int) Math.floor(y);
            u.zone("side:" + (pl ? "player:" : "creature:") + q.getStringOr(pl ? "t" : "k", ""), a - r, h - r, r * 2, r * 2, () -> { m.find(q.getStringOr("id", ""), true); open.run(); });
        }
    }

    private static double off(Band b, double x, double z) { int[] at = b.floor.getIntArray("at").orElse(null); return at == null ? 0 : Math.max(Math.abs(at[0] - x), Math.abs(at[1] - z)); }

    // ---------------------------------------------------------------- the endless staircase

    /** One shaft for the Starting Room and one for each the world has handed out: to scale, with the bands where you're moved, and everybody on their step. */
    private void stair(Ui u, CompoundTag s, int x, int y, int w, int h) {
        List<CompoundTag> cols = s.getListOrEmpty("columns").compoundStream().toList(), who = s.getListOrEmpty("players").compoundStream().toList();
        int low = s.getIntOr("low", -1024), high = s.getIntOr("high", 1024), edge = s.getIntOr("edge", 850), shift = s.getIntOr("shift", 648);
        double k = (h - 40) / (double) (high - low);
        int o = y + 24;
        List<Integer> ids = new ArrayList<>(List.of(-1));
        for (CompoundTag c : cols) if (c.getIntOr("id", 0) >= 0) ids.add(c.getIntOr("id", 0));
        int cw = Math.clamp((w - 90) / Math.max(1, ids.size()), 96, 260), left = x + 60;
        for (int v = low; v <= high; v += 256) { int b = o + (int) ((high - v) * k); u.monoRight("" + v, left - 10, b - 6, Ui.DIM); u.rect(left - 6, b, w - 80, 1, 0x20ECEAE3); }
        for (int i = 0; i < ids.size(); i++) {
            int id = ids.get(i), a = left + i * cw, sw = Math.min(cw - 24, 120);
            if (a + sw > x + w - 10) break;
            CompoundTag c = cols.stream().filter(q -> q.getIntOr("id", 0) == id).findFirst().orElse(new CompoundTag());
            u.small(u.cut(id < 0 ? "The Starting Room" : "Shaft " + (id + 1), cw - 8, "text", 11), a, y + 4, Ui.TX);
            u.rect(a, o, sw, (int) ((high - low) * k), 0xFF1B1D23);
            // the two bands that are the same steps: from where you're moved, and to where
            for (int side = -1; side <= 1; side += 2) {
                if (id < 0) continue;
                int from = o + (int) ((high - side * edge) * k), to = o + (int) ((high - side * (edge - shift)) * k), tall = Math.max(4, (int) (130 * k));
                u.rect(a, from - tall / 2, sw, tall, side > 0 ? 0xFF6E5B22 : 0xFF33507A);
                u.rect(a, to - tall / 2, sw, tall, side > 0 ? 0x506E5B22 : 0x5033507A);
                u.rect(a, from, sw, 2, side > 0 ? Ui.AC : 0xFF74AEE8);
                int lx = a + sw + (side > 0 ? 5 : 10);
                u.line(lx, from, lx, to, 1, side > 0 ? Ui.AC : 0xFF74AEE8);
                u.dot(lx, to, 3, side > 0 ? Ui.AC : 0xFF74AEE8);
                if (u.over(a, from - tall / 2, sw + 14, tall)) u.tip = "At " + side * edge + " you're moved " + shift + " blocks back,\nto the same steps with the same numbers";
            }
            // the void down the middle, and the turns of the stair round it
            u.rect(a + sw / 2 - 9, o, 18, (int) ((high - low) * k), 0xFF08090C);
            for (int v = low, q = 0; v < high; v += 36, q++) { int b = o + (int) ((high - v) * k), b2 = o + (int) ((high - v - 18) * k), b3 = o + (int) ((high - v - 36) * k); u.line(a + 6, b, a + sw - 6, b2, 1, 0xFF8D8A80); u.line(a + sw - 6, b2, a + 6, b3, 1, 0xFF4B4A46); }
            if (id < 0) { int b = o + (int) ((high - s.getIntOr("room", 34)) * k), e = o + (int) (high * k); u.rect(a, b, sw, Math.max(5, e - b), 0xFFE8E4DA); if (u.over(a, b, sw, Math.max(8, e - b))) u.tip = "The Starting Room: step 0"; }
            for (CompoundTag q : who) {
                int c2 = q.getIntOr("column", 0);
                if ((id < 0) != (c2 < 0) || id >= 0 && c2 != id) continue;
                int b = o + (int) ((high - q.getDoubleOr("y", 0)) * k);
                u.dot(a + sw / 2 + 18, b, 11, Ui.AC);
                u.dot(a + sw / 2 + 18, b, 9, 0xFF16181E);
                MapView.face(u, q.getStringOr("id", ""), a + sw / 2 + 12, b - 6, 12);
                if (u.over(a + sw / 2 + 7, b - 11, 22, 22)) u.tip = q.getStringOr("name", "") + "\nStep " + q.getStringOr("step", "");
                u.zone("side:player:" + q.getStringOr("name", ""), a + sw / 2 + 7, b - 11, 22, 22, () -> { m.find(q.getStringOr("id", ""), true); open.run(); });
            }
            if (id >= 0 && u.over(a, y + 2, cw - 8, 14)) u.tip = "Its middle is step " + c.getStringOr("base", "0") + "\nGone round " + c.getStringOr("round", "0") + " times";
        }
    }

    /** What's said beside the picture. */
    int beside(Ui u, int x, int y, int w) {
        CompoundTag s = stair();
        if (s == null) {
            y = u.wrap(line == null ? "Every floor at its own height. Click one for its map; click somebody to find them there." : "The plan along the line you drew. What's been built there since isn't in it.", x, y, w, "text", 12, Ui.DIM, 6) + 8;
            return y;
        }
        for (CompoundTag q : s.getListOrEmpty("players").compoundStream().toList()) {
            u.bold(u.cut(q.getStringOr("name", ""), w, "bold", 13), x, y, 13, Ui.TX);
            y = line(u, "Step", q.getStringOr("step", "").isEmpty() ? "off the stairs" : q.getStringOr("step", ""), x, y + 20, w);
            y = line(u, "Turns", q.getStringOr("turns", ""), x, y, w);
            y = line(u, "Gone round", q.getStringOr("rounds", "") + " times", x, y, w);
            y = line(u, "The Starting Room", q.getBooleanOr("lost", false) ? "gone for them" : "still there", x, y, w);
            if (q.getBooleanOr("over", false)) y = line(u, "The number", "has run over", x, y, w);
            y += 10;
        }
        return u.wrap("The Starting Room is gone for somebody once they're " + String.format(java.util.Locale.ROOT, "%,.0f", s.getDoubleOr("noReturn", 0)) + " steps from it.", x, y, w, "text", 11, Ui.DIM, 4) + 6;
    }

    private static int line(Ui u, String a, String b, int x, int y, int w) { u.small(a, x, y, Ui.DIM); u.monoRight(b, x + w, y, Ui.TX); return y + 17; }
}
