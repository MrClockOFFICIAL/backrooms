package net.lal.backrooms.panel.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.CompoundTag;

/** The levels as boxes and the ways between them as lines. Drag a box to move it, drag the ground to move about, the wheel to look closer. */
final class GraphView {
    private static final class Node { String word, title; int colour, players; double sx, sy; double x, y; int w; }
    private record Way(Node a, Node b, List<CompoundTag> all) {}

    /** Where each box was left, for as long as the game's running. */
    private static final Map<String, double[]> LEFT = new HashMap<>();
    private final Map<String, Node> nodes = new java.util.LinkedHashMap<>();
    private final List<Way> ways = new ArrayList<>();
    double x, y, zoom = 1;
    private boolean fit = true;
    private final java.util.function.Consumer<String> open;
    /** Which two levels' ways are listed at the side, as "a b" (null: none). */
    String picked;

    GraphView(java.util.function.Consumer<String> open) { this.open = open; }

    void read(CompoundTag d) {
        boolean fresh = nodes.isEmpty();
        var had = new HashMap<>(nodes);
        nodes.clear();
        ways.clear();
        for (CompoundTag t : d.getListOrEmpty("nodes").compoundStream().toList()) {
            Node n = new Node();
            n.word = t.getStringOr("word", "");
            n.title = t.getStringOr("title", "");
            n.colour = t.getIntOr("colour", -1);
            n.players = t.getIntOr("players", 0);
            nodes.put(n.word, n);
            if (had.containsKey(n.word)) { n.x = had.get(n.word).x; n.y = had.get(n.word).y; }
        }
        Map<String, Way> by = new java.util.LinkedHashMap<>();
        for (CompoundTag t : d.getListOrEmpty("links").compoundStream().toList()) {
            String a = t.getStringOr("from", ""), b = t.getStringOr("to", ""), k = a.compareTo(b) < 0 ? a + " " + b : b + " " + a;
            Node na = nodes.get(k.substring(0, k.indexOf(' '))), nb = nodes.get(k.substring(k.indexOf(' ') + 1));
            if (na != null && nb != null) by.computeIfAbsent(k, q -> new Way(na, nb, new ArrayList<>())).all.add(t);
        }
        ways.addAll(by.values());
        if (fresh) settle();
    }

    /** Lays them out: joined ones pull together, all push apart, until they're still. The same every time. */
    private void settle() {
        int i = 0, n = nodes.size();
        for (Node q : nodes.values()) { double a = i++ * 2.399; q.x = Math.cos(a) * 60 * Math.sqrt(i); q.y = Math.sin(a) * 40 * Math.sqrt(i); }
        List<Node> l = new ArrayList<>(nodes.values());
        double K = 150;
        for (int t = 0; t < 1400; t++) {
            double cool = Math.max(.03, 1 - t / 1400.) * 24;
            double[][] f = new double[n][2];
            for (int a = 0; a < n; a++) {
                for (int b = 0; b < n; b++) if (a != b) {
                    double dx = (l.get(a).x - l.get(b).x) / 2.1, dy = l.get(a).y - l.get(b).y, d = Math.max(8, Math.hypot(dx, dy)), p = K * K / d;
                    f[a][0] += dx / d * p * 2.1;
                    f[a][1] += dy / d * p;
                }
                f[a][0] -= l.get(a).x * .35;                                                 // (nothing drifts off)
                f[a][1] -= l.get(a).y * .8;
            }
            for (Way w : ways) {
                int a = l.indexOf(w.a), b = l.indexOf(w.b);
                double dx = (w.b.x - w.a.x) / 2.1, dy = w.b.y - w.a.y, d = Math.hypot(dx, dy), p = d * d / K * .5;
                if (d < 1) continue;
                f[a][0] += dx / d * p * 2.1; f[a][1] += dy / d * p;
                f[b][0] -= dx / d * p * 2.1; f[b][1] -= dy / d * p;
            }
            for (int a = 0; a < n; a++) { double d = Math.max(.01, Math.hypot(f[a][0], f[a][1])), s = Math.min(d, cool) / d; l.get(a).x += f[a][0] * s; l.get(a).y += f[a][1] * s; }
        }
        for (int t = 0; t < 400; t++) for (int a = 0; a < n; a++) for (int b = 0; b < a; b++) {        // and no box on top of another, even in the little one
            Node p = l.get(a), q = l.get(b);
            double ox = (p.title.length() + q.title.length()) * 7.6 + 60 - Math.abs(p.x - q.x), oy = 74 - Math.abs(p.y - q.y);
            if (ox <= 0 || oy <= 0) continue;
            if (oy < ox) { double m = oy / 2 * (p.y >= q.y ? 1 : -1); p.y += m; q.y -= m; } else { double m = ox / 2 * (p.x >= q.x ? 1 : -1); p.x += m; q.x -= m; }
        }
        for (Node q : l) { double[] was = LEFT.get(q.word); if (was != null) { q.x = was[0]; q.y = was[1]; } }
    }

    void fit() { fit = true; }

    /** The little one fills whatever room there is, both ways, with nothing on top of anything else. */
    private void spread(int vx, int vy, int vw, int vh, int high) {
        double x0 = 1e9, x1 = -1e9, y0 = 1e9, y1 = -1e9;
        for (Node n : nodes.values()) { x0 = Math.min(x0, n.x); x1 = Math.max(x1, n.x); y0 = Math.min(y0, n.y); y1 = Math.max(y1, n.y); }
        List<Node> l = new ArrayList<>(nodes.values());
        for (Node n : l) { n.sx = vx + 80 + (n.x - x0) / Math.max(1, x1 - x0) * (vw - 160); n.sy = vy + 24 + (n.y - y0) / Math.max(1, y1 - y0) * (vh - 48); }
        for (int t = 0; t < 120; t++) {
            for (int a = 0; a < l.size(); a++) for (int b = 0; b < a; b++) {
                Node p = l.get(a), q = l.get(b);
                double ox = (p.w + q.w) / 2. + 14 - Math.abs(p.sx - q.sx), oy = high + 16 - Math.abs(p.sy - q.sy);
                if (ox <= 0 || oy <= 0) continue;
                if (oy < ox) { double m = oy / 2 * (p.sy >= q.sy ? 1 : -1); p.sy += m; q.sy -= m; } else { double m = ox / 2 * (p.sx >= q.sx ? 1 : -1); p.sx += m; q.sx -= m; }
            }
            for (Node n : l) { n.sx = Math.clamp(n.sx, vx + n.w / 2. + 6, Math.max(vx + n.w / 2. + 7, vx + vw - n.w / 2. - 8)); n.sy = Math.clamp(n.sy, vy + high / 2. + 8, vy + vh - high / 2. - 6.); }
        }
    }

    /** {@code small}: the one on the first tab: no wheel, no dragging. */
    void draw(Ui u, int vx, int vy, int vw, int vh, boolean small) {
        if (nodes.isEmpty()) return;
        int size = small ? 11 : 13, high = small ? 24 : 32;
        for (Node n : nodes.values()) n.w = u.width(n.title, "text", size) + (small ? 18 : 28);
        if (fit || small) {
            double x0 = 1e9, x1 = -1e9, y0 = 1e9, y1 = -1e9;
            for (Node n : nodes.values()) { x0 = Math.min(x0, n.x); x1 = Math.max(x1, n.x); y0 = Math.min(y0, n.y); y1 = Math.max(y1, n.y); }
            x = (x0 + x1) / 2;
            y = (y0 + y1) / 2;
            zoom = Math.clamp(Math.min((vw - 170) / (x1 - x0), (vh - 64) / (y1 - y0)), .2, 1.6);
            fit = false;
        }
        u.clip(vx, vy, vw, vh);
        if (!small) {
            var z = u.zone("graph:ground", vx, vy, vw, vh, (a, b, k) -> {});
            z.drag = (dx, dy, k) -> { x -= dx / zoom; y -= dy / zoom; };
            z.wheel = d -> zoom = Math.clamp(zoom * Math.pow(1.15, d), .3, 3);
        }
        double ox = vx + vw / 2. - x * zoom, oy = vy + vh / 2. - y * zoom;
        for (Node n : nodes.values()) { n.sx = ox + n.x * zoom; n.sy = oy + n.y * zoom; }
        if (small) spread(vx, vy, vw, vh, high);
        Way near = null;
        double best = 7;
        if (!small && u.over(vx, vy, vw, vh)) for (Way w : ways) {
            double d = away(u.mx, u.my, w.a.sx, w.a.sy, w.b.sx, w.b.sy);
            if (d < best) { best = d; near = w; }
        }
        for (Node n : nodes.values()) if (u.over((int) (n.sx - n.w / 2.), (int) (n.sy - high / 2.), n.w, high)) near = null;
        for (Way w : ways) {
            boolean on = w == near || (w.a.word + " " + w.b.word).equals(picked);
            double ax = w.a.sx, ay = w.a.sy, bx = w.b.sx, by = w.b.sy;
            u.line(ax, ay, bx, by, on ? 2.4f : 1.4f, on ? Ui.AC : 0xFF454C5B);
            boolean ab = false, ba = false;
            for (CompoundTag t : w.all) { boolean f = t.getStringOr("from", "").equals(w.a.word), b = t.getBooleanOr("back", false); ab |= f || b; ba |= !f || b; }
            if (!small && ab != ba) {                                                        // one way only: an arrow
                double tx = ab ? .62 : .38, a = Math.atan2(by - ay, bx - ax) + Math.PI / 2 + (ab ? 0 : Math.PI);
                u.turned("arrow", ax + (bx - ax) * tx, ay + (by - ay) * tx, 11, (float) a, on ? Ui.AC : 0xFF7A8293);
            }
        }
        if (near != null) {
            String k = near.a.word + " " + near.b.word;
            u.zone("graph:way", (int) u.mx - 4, (int) u.my - 4, 8, 8, () -> picked = k);
            StringBuilder s = new StringBuilder();
            for (CompoundTag t : near.all) s.append(s.isEmpty() ? "" : "\n").append(t.getStringOr("how", ""));
            u.tip = s.toString();
        }
        for (Node n : nodes.values()) {
            int nx = (int) Math.round(n.sx - n.w / 2.), ny = (int) Math.round(n.sy - high / 2.);
            boolean o = u.over(nx, ny, n.w, high);
            u.edged(nx, ny, n.w, high, small ? 8 : 10, o ? Ui.LINE : Ui.CARD2, n.colour);
            u.text(n.title, nx + (n.w - u.width(n.title, "text", size)) / 2, ny + (high - 14) / 2 + (small ? 0 : -1), "text", size, Ui.TX);
            if (n.players > 0) { u.dot(nx + n.w - 3, ny + 2, 9, Ui.AC); u.middle("" + n.players, nx + n.w - 3, ny - 5, "bold", 11, Ui.INK); }
            var z = u.zone("graph:" + n.word, nx, ny, n.w, high, () -> {});
            z.click = (a, b, k) -> { if (k == 1 || small) open.accept(n.word); else grabbed = n.word; };
            if (!small) z.drag = (dx, dy, k) -> { Node m = nodes.get(n.word); m.x += dx / zoom; m.y += dy / zoom; dragged = true; LEFT.put(n.word, new double[]{m.x, m.y}); };
        }
        u.unclip();
    }

    private String grabbed;
    private boolean dragged;

    /** The mouse has been let go: a box that wasn't dragged was clicked. */
    void letGo() {
        String g = grabbed;
        boolean d = dragged;
        grabbed = null;
        dragged = false;
        if (g != null && !d) open.accept(g);
    }

    /** The ways between the two that are picked. */
    List<CompoundTag> pickedWays() { for (Way w : ways) if ((w.a.word + " " + w.b.word).equals(picked)) return w.all; return List.of(); }
    String title(String word) { Node n = nodes.get(word); return n == null ? word : n.title; }
    /** Every way in or out of one. */
    List<CompoundTag> waysOf(String word) { List<CompoundTag> l = new ArrayList<>(); for (Way w : ways) if (w.a.word.equals(word) || w.b.word.equals(word)) l.addAll(w.all); return l; }

    private static double away(double px, double py, double ax, double ay, double bx, double by) {
        double dx = bx - ax, dy = by - ay, t = Math.clamp(((px - ax) * dx + (py - ay) * dy) / Math.max(1, dx * dx + dy * dy), 0, 1);
        return Math.hypot(px - ax - t * dx, py - ay - t * dy);
    }
}
