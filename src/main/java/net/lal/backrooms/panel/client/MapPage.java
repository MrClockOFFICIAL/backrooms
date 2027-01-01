package net.lal.backrooms.panel.client;

import java.util.ArrayList;
import java.util.List;

import net.lal.backrooms.panel.Rank;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

/** The maps: the graph of the levels, and each of them from above. */
public final class MapPage extends Page {
    private final GraphView graph = new GraphView(this::level);
    private MapView map;
    private final Ui.Scroll side = new Ui.Scroll(), lift = new Ui.Scroll();
    private String level;
    private boolean levels = true;
    private int t;
    /** Whom distances are from; null: whoever's looking. */
    private CompoundTag from;

    MapPage() { super("map", "Map", "map", Rank.VIEWER); }

    private SideView stack;
    /** The level's looked at from the side. */
    private boolean aside;

    SideView stack() { if (stack == null) { stack = new SideView(p, map()); stack.open = () -> { aside = false; stack.clear(); }; } return stack; }

    MapView map() { if (map == null) map = new MapView(p); return map; }

    @Override
    public void open() {
        t = 0;
        Link.on("map.live", d -> map().live(d));
        Link.ask("maps", new CompoundTag(), d -> {
            map().levels = d.getListOrEmpty("levels").compoundStream().toList();
            String was = map().word();
            if (!was.isEmpty()) map().open(was, map().floor);
        });
    }

    @Override
    public void close() { map().close(); }

    @Override
    public void tick() {
        if (levels) { if (t++ % 40 == 0) Link.ask("graph", new CompoundTag(), graph::read, w -> {}); }
        else { map().tick(); if (aside) stack().tick(); }
    }

    private void level(String word) { if (word.equals(level) && graph.picked == null && map().byWord(word) != null) { open(word); return; } level = word; graph.picked = null; side.top(); }

    /** A level's own map: where whoever's looking is, if they're in it. */
    private void open(String word) {
        levels = false;
        map().open(word, 0);
        map().follow = null;
        side.top();
        String me = Minecraft.getInstance().player.getUUID().toString();
        Link.ask("map.where", Link.args("id", me), d -> { if (d.getStringOr("level", "").equals(word)) map().find(me, true); });
    }

    @Override
    public void letGo() { if (levels) graph.letGo(); else map().letGo(); }

    @Override
    public boolean show(String kind, String id) {
        switch (kind) {
            case "level" -> { if (map().byWord(id) != null) open(id); else { levels = true; level(id); } return true; }
            case "place" -> {
                String[] q = id.split("/", 2);
                if (q.length < 2 || map().byWord(q[0]) == null) return false;
                levels = false;
                map().open(q[0], 0);
                map().nearest(q[1], q[1].replace('_', ' '), null);
                return true;
            }
            case "player.map" -> { levels = false; map().find(id, true); return true; }
            default -> { return false; }
        }
    }

    @Override
    public void draw(Ui u, int x, int y, int w, int h) {
        int sw = Math.clamp(w / 4, 230, 320), gw = w - sw - Ui.GAP;
        if (levels) graph(u, x, y, gw, h, sw); else map(u, x, y, gw, h, sw);
    }

    private void graph(Ui u, int x, int y, int gw, int h, int sw) {
        u.card(x, y, gw, h);
        graph.draw(u, x + 2, y + 2, gw - 4, h - 4, false);
        u.button("map:fit", "Fit", x + 14, y + 14, 54, false, graph::fit);
        int sx = x + gw + Ui.GAP;
        List<CompoundTag> l = graph.picked != null ? graph.pickedWays() : level != null ? graph.waysOf(level) : List.of();
        int in = u.card(sx, y, sw, h, level != null && graph.picked == null ? graph.title(level) : graph.picked != null ? "Between them" : "Ways");
        if (l.isEmpty()) { u.wrap("Click a level, or a line between two, to see every way there is. Click a level twice for its map.", sx + 16, in, sw - 32, "text", 13, Ui.DIM, 6); return; }
        if (graph.picked == null && map().byWord(level) != null) { u.button("map:open", "Open its map", sx + 16, in, sw - 32, true, () -> open(level)); in += 42; }
        int bottom = y + h - 12, tall = bottom - in, at = u.scroll("map:ways", side, sx, in, sw, tall);
        for (CompoundTag q : l) {
            u.rect(sx + 16, at, sw - 32, 1, Ui.LINE);
            at += 10;
            at = u.wrap(graph.title(q.getStringOr("from", "")) + (q.getBooleanOr("back", false) ? " ↔ " : " → ") + graph.title(q.getStringOr("to", "")), sx + 16, at, sw - 32, "text", 11, Ui.AC, 2);
            at = u.wrap(q.getStringOr("how", ""), sx + 16, at + 1, sw - 32, "text", 13, Ui.TX, 6);
            at = u.wrap(q.getStringOr("rarity", ""), sx + 16, at + 1, sw - 32, "text", 11, Ui.DIM, 4) + 6;
        }
        u.scrolled(side, sx, in, sw, tall, at);
    }

    // ---------------------------------------------------------------- one level

    private void map(Ui u, int x, int y, int gw, int h, int sw) {
        MapView m = map();
        if (aside) stack().draw(u, x, y, gw, h); else m.draw(u, x, y, gw, h);
        // along the top
        int bx = x + 10, by = y + 10;
        u.button("map:levels", "All levels", bx, by, u.buttonWidth("All levels"), false, () -> { levels = true; m.close(); });
        bx += u.buttonWidth("All levels") + 6;
        String title = m.level == null ? "…" : m.level.getStringOr("title", "");
        int tw = Math.min(u.buttonWidth(title + "  ▾"), 220);
        int mx = bx;
        u.button("map:level", title + "  ▾", bx, by, tw, false, () -> p.menu(mx, by + 34, 240, m.levels.stream().map(q -> q.getStringOr("title", "")).toList(), m.levels.indexOf(m.level), i -> open(m.levels.get(i).getStringOr("word", ""))));
        bx += tw + 6;
        int vw = u.buttonWidth("From the side");
        u.button("map:side", aside ? "From above" : "From the side", bx, by, vw, aside, () -> { aside = !aside; stack().clear(); stack().tick(); });
        bx += vw + 6;
        int lw0 = u.buttonWidth("Draw a line…");
        u.button("map:cut", "Draw a line…", bx, by, lw0, m.cutting != null, () -> { aside = false; stack().clear(); m.cutting = m.cutting != null ? null : l -> { m.cutting = null; aside = true; stack().cut(l); }; if (m.cutting != null) p.say("Drag a line across the map to cut the level open along it", Ui.TX); });
        bx += lw0 + 6;
        if (aside) { asideCard(u, m, x + gw + Ui.GAP, y, sw, h); return; }
        u.button("map:nearest", "Nearest…", bx, by, u.buttonWidth("Nearest…"), false, () -> { var l = m.findable(); p.menu((int) u.mx, by + 34, 280, l.stream().map(q -> q[1]).toList(), -1, i -> nearest(l.get(i))); });
        bx += u.buttonWidth("Nearest…") + 6;
        String of = "From " + (from == null ? "you" : from.getStringOr("name", ""));
        if (bx + u.buttonWidth(of) < x + gw - 10) u.button("map:from", of, bx, by, u.buttonWidth(of), false, () -> m.players("You", q -> from = q));
        // zoom, bottom right
        u.button("map:in", "+", x + gw - 42, y + h - 112, 32, false, () -> m.zoom(1.6));
        u.button("map:out", "–", x + gw - 42, y + h - 78, 32, false, () -> m.zoom(1 / 1.6));
        // the lift
        List<Object[]> l = m.lift();
        if (l.size() > 1) {
            int lw = 156, lh = Math.min((l.getFirst()[0] == l.getLast()[0] ? 0 : (int) l.stream().map(q -> q[0]).distinct().count() * 20) + l.size() * 26 + 10, h - 190), lx = x + gw - lw - 10, ly = y + 50;
            u.edged(lx, ly, lw, lh, 11, 0xE81A1D24, Ui.LINE);
            int at = u.scroll("map:lift", lift, lx + 5, ly + 5, lw - 10, lh - 10);
            CompoundTag last = null;
            for (Object[] q : l) {
                CompoundTag f = (CompoundTag) q[2], v = (CompoundTag) q[0];
                if (v != last && l.getFirst()[0] != l.getLast()[0]) { u.small(u.cut(v.getStringOr("title", ""), lw - 24, "text", 11), lx + 12, at + 5, Ui.DIM); at += 20; }
                last = v;
                boolean on = v == m.level && (int) q[1] == m.floor, o = u.over(lx + 5, at, lw - 10, 24);
                if (on || o) u.round(lx + 5, at, lw - 10, 24, 7, on ? Ui.AC : Ui.LINE);
                u.dot(lx + 16, at + 12, 3, on ? Ui.INK : v.getIntOr("colour", -1));
                u.small(u.cut(f.getStringOr("title", ""), lw - 42, "text", 11), lx + 26, at + 7, on ? Ui.INK : Ui.TX);
                u.zone("floor:" + v.getStringOr("word", "") + ":" + q[1], lx + 5, at, lw - 10, 24, () -> m.open(v.getStringOr("word", ""), (int) q[1])).wheel = u.named.get("map:lift") == null ? null : u.named.get("map:lift").wheel;
                at += 26;
            }
            u.scrolled(lift, lx + 5, ly + 5, lw - 10, lh - 10, at);
        }
        beside(u, m, x + gw + Ui.GAP, y, sw, h);
    }

    private void nearest(String[] q) {
        if (from != null) { map().nearest(q[0], q[1], from); return; }
        Link.ask("map.where", Link.args("id", Minecraft.getInstance().player.getUUID().toString()), d -> {
            boolean same = d.getStringOr("dim", "").equals(map().level.getStringOr("dim", " "));
            if (same) d.putString("name", "you");
            map().nearest(q[0], q[1], same ? d : null);
        });
    }

    private void beside(Ui u, MapView m, int x, int y, int w, int h) {
        CompoundTag who = m.somebody();
        int top = y;
        if (who != null || m.point != null) { int c = who != null ? somebody(u, m, who, x, y, w) : point(u, m, m.point, x, y, w); top += c + Ui.GAP; }
        int left = h - (top - y);
        if (left < 80) return;
        int in = u.card(x, top, w, left, "Shown"), ih = left - 50, at = u.scroll("map:legend", side, x, in, w, ih);
        at = row(u, "The whole plan", !m.explored, x, at, w, "layer:plan", () -> m.explored = false);
        at = row(u, "Only what's been explored", m.explored, x, at, w, "layer:explored", () -> m.explored = !m.explored);
        at = row(u, "Real blocks, where there are any", m.blocks, x, at, w, "layer:blocks", () -> { m.blocks = !m.blocks; if (m.blocks && m.scale() < 1) m.fly(m.middle()[0], m.middle()[1], 1.5); });
        if (m.level != null && m.level.getBooleanOr("checks", false)) at = row(u, "Where the world isn't as planned", m.check, x, at, w, "layer:check", () -> { m.check = !m.check; if (m.check && m.scale() < 1) m.fly(m.middle()[0], m.middle()[1], 1.5); });
        u.rect(x + 16, at + 5, w - 32, 1, Ui.LINE);
        at += 14;
        at = kind(u, m, "#players", "Players", "players", Ui.AC, x, at, w);
        at = kind(u, m, "#creatures", "Creatures", "creatures", 0xFFB9BDC9, x, at, w);
        at = kind(u, m, "#beds", "Beds", "bed", 0xFFD98F4F, x, at, w);
        at = kind(u, m, "#deaths", "Where people died", "skull", 0xFFE06C5B, x, at, w);
        for (CompoundTag k : m.kinds()) at = kind(u, m, k.getStringOr("id", ""), k.getStringOr("title", ""), k.getStringOr("icon", "place"), k.getIntOr("colour", -1), x, at, w);
        String note = m.level == null ? "" : m.level.getStringOr("note", "");
        if (!note.isEmpty()) at = u.wrap(note, x + 16, at + 8, w - 32, "text", 11, Ui.DIM, 8);
        u.scrolled(side, x, in, w, ih, at + 6);
    }

    private void asideCard(Ui u, MapView m, int x, int y, int w, int h) {
        int in = u.card(x, y, w, h, m.level == null ? "" : m.level.getStringOr("title", "")), at = u.scroll("map:legend", side, x, in, w, h - 50);
        at = stack().beside(u, x + 16, at + 4, w - 32);
        at = kind(u, m, "#players", "Players", "players", Ui.AC, x, at, w);
        at = kind(u, m, "#creatures", "Creatures", "creatures", 0xFFB9BDC9, x, at, w);
        u.scrolled(side, x, in, w, h - 50, at + 6);
    }

    private int row(Ui u, String words, boolean on, int x, int y, int w, String name, Runnable go) {
        u.text(u.cut(words, w - 80, "text", 13), x + 16, y + 6, on ? Ui.TX : Ui.DIM);
        u.toggle(name, x + w - 52, y + 4, on, go);
        return y + 28;
    }

    private int kind(Ui u, MapView m, String id, String title, String icon, int colour, int x, int y, int w) {
        boolean on = !m.off.contains(id);
        if (u.over(x + 8, y, w - 16, 26)) u.round(x + 8, y, w - 16, 26, 7, Ui.CARD2);
        u.dot(x + 26, y + 13, 9, on ? colour : Ui.LINE);
        u.icon(icon, x + 20, y + 7, 12, 0xFF16150F);
        u.text(u.cut(title, w - 60, "text", 13), x + 43, y + 6, on ? Ui.TX : Ui.DIM);
        var z = u.zone("legend:" + id, x + 8, y, w - 16, 26, () -> { if (!m.off.remove(id)) m.off.add(id); });
        if (u.named.get("map:legend") != null) z.wheel = u.named.get("map:legend").wheel;
        return y + 27;
    }

    /** Buttons, two in a row; gives back the y under them. */
    private int buttons(Ui u, List<Object[]> l, int x, int y, int w) {
        int bw = (w - 32 - 8) / 2;
        for (int i = 0; i < l.size(); i++) u.button("card:" + l.get(i)[0], (String) l.get(i)[0], x + 16 + i % 2 * (bw + 8), y + i / 2 * 36, bw, l.get(i).length > 2, (Runnable) l.get(i)[1]);
        return y + (l.size() + 1) / 2 * 36;
    }

    private static String at(CompoundTag q) { return (int) Math.floor(q.getDoubleOr("x", 0)) + ", " + (int) Math.floor(q.getDoubleOr("y", 0)) + ", " + (int) Math.floor(q.getDoubleOr("z", 0)); }

    private int point(Ui u, MapView m, CompoundTag q, int x, int y, int w) {
        CompoundTag k = m.kind(q.getStringOr("k", ""));
        List<Object[]> l = new ArrayList<>();
        if (p.rank().atLeast(Rank.MODERATOR)) l.add(new Object[]{"Teleport to it", (Runnable) () -> Link.ask("tp.here", Link.args("level", m.word(), "floor", m.floor, "x", (int) Math.floor(q.getDoubleOr("x", 0)), "z", (int) Math.floor(q.getDoubleOr("z", 0)), "near", true), d -> p.say("Off you go", Ui.OK))});
        String icon = k == null ? "" : k.getStringOr("icon", "");
        if (icon.equals("up")) l.add(new Object[]{"Floor above", (Runnable) () -> m.step(1)});
        if (icon.equals("down")) l.add(new Object[]{"Floor below", (Runnable) () -> m.step(-1)});
        int n = u.lines(q.getStringOr("t", ""), w - 32, "bold", 13, 3).size(), h = 16 + n * 18 + 46 + (l.size() + 1) / 2 * 36 + 8;
        u.card(x, y, w, h);
        int b = u.wrap(q.getStringOr("t", ""), x + 16, y + 14, w - 32, "bold", 13, Ui.TX, 3);
        if (k != null) u.small(k.getStringOr("title", ""), x + 16, b + 2, Ui.DIM);
        u.mono(at(q), x + 16, b + 20, Ui.DIM);
        buttons(u, l, x, b + 44, w);
        return h;
    }

    private int somebody(Ui u, MapView m, CompoundTag q, int x, int y, int w) {
        boolean pl = q.getBooleanOr("p", false);
        String id = q.getStringOr("id", ""), name = q.getStringOr("t", "");
        CompoundTag of = Link.args("id", id);
        List<Object[]> l = new ArrayList<>();
        l.add(id.equals(m.follow) ? new Object[]{"Following", (Runnable) () -> m.follow = null, true} : new Object[]{"Follow", (Runnable) () -> m.follow = id});
        boolean mod = p.rank().atLeast(Rank.MODERATOR), admin = p.rank().atLeast(Rank.ADMIN);
        if (pl && mod) {
            l.add(new Object[]{"Go to them", (Runnable) () -> Link.ask("player.goto", of, d -> p.say("Off you go", Ui.OK))});
            l.add(new Object[]{"Bring here", (Runnable) () -> Link.ask("player.bring", of, d -> p.say(name + " brought to you", Ui.OK))});
            l.add(new Object[]{"Spectate", (Runnable) () -> { Link.ask("player.spectate", of, d -> {}); p.onClose(); }});
            l.add(new Object[]{"Heal", (Runnable) () -> Link.ask("player.heal", of, d -> p.say(name + " healed", Ui.OK))});
            l.add(new Object[]{q.getBooleanOr("frozen", false) ? "Unfreeze" : "Freeze", (Runnable) () -> Link.ask("player.freeze", of, d -> p.say(name + (d.getBooleanOr("frozen", false) ? " frozen" : " let go"), Ui.OK))});
            if (p.named("players") != null) l.add(new Object[]{"Open their page", (Runnable) () -> { p.named("players").show("player", id); p.turn("players"); }});
        } else if (!pl && mod) {
            l.add(new Object[]{"Go to it", (Runnable) () -> Link.ask("creature.goto", of, d -> p.say("Off you go", Ui.OK))});
            l.add(new Object[]{"Send away", (Runnable) () -> Link.ask("creature.away", of, d -> p.say(name + " sent away", Ui.OK))});
            if (admin) {
                l.add(new Object[]{"Remove", (Runnable) () -> p.sure("Remove " + name + "?", "It's taken out of the world. Its kind can still turn up again.", "Remove", true, () -> Link.ask("creature.remove", of, d -> p.say(name + " removed", Ui.OK)))});
                l.add(new Object[]{"Hunt a player…", (Runnable) () -> m.players("", v -> p.sure("Set " + name + " on " + v.getStringOr("name", "") + "?", "It goes after them now. They could die.", "Do it", true, () -> { CompoundTag c = of.copy(); c.putString("player", v.getStringOr("id", "")); Link.ask("creature.hunt", c, d -> p.say(name + " is after " + v.getStringOr("name", ""), Ui.WARN)); }))});
            }
        }
        int h = (pl ? 116 : 78) + (l.size() + 1) / 2 * 36 + 8;
        u.card(x, y, w, h);
        if (pl) MapView.face(u, id, x + 16, y + 14, 24); else u.icon("creatures", x + 16, y + 14, 24, q.getIntOr("ring", 0xFFB9BDC9));
        u.bold(u.cut(name, w - 70, "bold", 13), x + 50, y + 13, 13, Ui.TX);
        u.mono(at(q), x + 50, y + 30, Ui.DIM);
        int b = y + 50;
        String say = q.getStringOr("say", "");
        if (!pl && !say.isEmpty()) u.small(say, x + 16, b, q.getIntOr("ring", Ui.TX));
        if (pl) {
            bar(u, "Health", q.getIntOr("hp", 0), q.getIntOr("hpMax", 20), 0xFFE0655C, x + 16, b, w - 32);
            bar(u, "Sanity", q.getIntOr("sanity", 0), 100, 0xFFAB82D9, x + 16, b + 18, w - 32);
            bar(u, "Water", q.getIntOr("thirst", 0), 100, 0xFF74AEE8, x + 16, b + 36, w - 32);
            b += 38;
        }
        buttons(u, l, x, b + 24, w);
        return h;
    }

    static void bar(Ui u, String words, int v, int most, int colour, int x, int y, int w) {
        u.small(words, x, y, Ui.DIM);
        int bx = x + 50, bw = w - 50 - 34;
        u.round(bx, y + 4, bw, 6, 3, Ui.LINE);
        if (v > 0) u.round(bx, y + 4, Math.max(6, bw * Math.min(v, most) / Math.max(1, most)), 6, 3, colour);
        u.monoRight("" + v, x + w, y, Ui.TX);
    }

    /** For the tests: whether all that's in sight has come. */
    public boolean drawn() { return levels || (aside ? stack().ready() : map().drawn()); }
    public void side(boolean on) { aside = on; stack().clear(); }
    public void cut(int[] line) { aside = true; stack().cut(line); }
    public CompoundTag stair() { return stack().stair(); }
    public void put(String word, int floor, double x, double z, double scale) { levels = false; map().open(word, floor); map().put(x, z, scale); }
    public double[] seen() { return new double[]{map().middle()[0], map().middle()[1], map().scale(), map().floor, map().moving()}; }
    public void layers(boolean explored, boolean blocks, boolean check) { map().explored = explored; map().blocks = blocks; map().check = check; }
    public String atLevel() { return levels ? "" : map().word(); }
}
