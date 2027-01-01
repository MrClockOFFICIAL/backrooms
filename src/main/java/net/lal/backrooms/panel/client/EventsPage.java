package net.lal.backrooms.panel.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.lal.backrooms.panel.Rank;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** Making things happen, and seeing to the levels themselves: their clocks, Level 0's style, holes, building a piece again, how rare the rare places are. */
final class EventsPage extends Page {
    private final Ui.Scroll s = new Ui.Scroll(), side = new Ui.Scroll(), low = new Ui.Scroll();
    private List<CompoundTag> all = List.of(), times = List.of(), weights = List.of();
    private List<String> styles = List.of();
    private int style, t, tab;
    private String one = "", who = "", whoName = "";
    private final Map<String, Integer> told = new HashMap<>();
    private Field find;
    private boolean looking;

    EventsPage() { super("events", "Events", "events", Rank.VIEWER); }

    @Override public void open() { t = 0; tick(); }
    @Override public void tick() { if (t++ % 20 == 0) ask(); }

    @Override
    public boolean show(String kind, String id) {
        if (!kind.equals("event")) return false;
        one = id;
        return true;
    }

    private void ask() {
        Link.ask("events", new CompoundTag(), a -> { all = a.getListOrEmpty("events").compoundStream().toList(); if (one.isEmpty() && !all.isEmpty()) one = all.getFirst().getStringOr("id", ""); }, e -> {});
        Link.ask("world", new CompoundTag(), a -> {
            times = a.getListOrEmpty("times").compoundStream().toList();
            styles = a.getListOrEmpty("styles").stream().map(Tag::asString).map(q -> q.orElse("")).toList();
            style = a.getIntOr("style", 0);
        }, e -> {});
        if (tab == 2 && p.rank().atLeast(Rank.ADMIN)) Link.ask("weights", new CompoundTag(), a -> weights = a.getListOrEmpty("l").compoundStream().toList(), e -> {});
    }

    private void act(String op, CompoundTag a, String words) { Link.ask(op, a, d -> { if (words != null) p.say(words, Ui.OK); ask(); }); }

    private static String clock(int ticks) { return ticks / 1200 + ":" + String.format("%02d", ticks / 20 % 60); }

    @Override
    public void draw(Ui u, int x, int y, int w, int h) {
        int lw = Math.clamp(w * 2 / 5, 230, 360);
        list(u, x, y, lw, h);
        CompoundTag e = null;
        for (CompoundTag q : all) if (q.getStringOr("id", "").equals(one)) e = q;
        int rx = x + lw + Ui.GAP, rw = w - lw - Ui.GAP, top = e == null ? 0 : event(u, e, rx, y, rw) + Ui.GAP;
        world(u, rx, y + top, rw, h - top);
    }

    private void list(Ui u, int x, int y, int w, int h) {
        int in = u.card(x, y, w, h, "Events"), at = u.scroll("events:all", s, x, in, w, h - 50);
        String was = null;
        for (CompoundTag q : all) {
            String id = q.getStringOr("id", ""), where = q.getStringOr("where", "");
            if (!where.equals(was)) { u.small(where, x + 16, at + 8, Ui.DIM); at += 26; was = where; }
            boolean me = id.equals(one);
            int left = q.getIntOr("left", 0);
            if (me || u.over(x + 8, at, w - 16, 32)) u.round(x + 8, at, w - 16, 32, 8, me ? Ui.CARD2 : 0x40FFFFFF & Ui.LINE);
            u.text(u.cut(q.getStringOr("title", ""), w - 120, "text", 13), x + 18, at + 9, Ui.TX);
            if (left != 0) { u.dot(x + w - 26, at + 16, 4, Ui.WARN); u.monoRight(left < 0 ? "on" : clock(left), x + w - 38, at + 10, Ui.WARN); }
            u.zone("event:" + id, x + 8, at, w - 16, 32, () -> { one = id; told.clear(); }).wheel = u.named.get("events:all").wheel;
            at += 34;
        }
        u.scrolled(s, x, in, w, h - 50, at);
    }

    private int event(Ui u, CompoundTag e, int x, int y, int w) {
        boolean mod = p.rank().atLeast(Rank.MODERATOR);
        List<CompoundTag> opts = e.getListOrEmpty("opts").compoundStream().toList();
        String id = e.getStringOr("id", ""), of = e.getStringOr("of", "level"), title = e.getStringOr("title", ""), about = e.getStringOr("about", "");
        int lines = u.lines(about, w - 32, "text", 13, 4).size(), h = 62 + lines * 18 + (mod ? 44 + opts.size() * 36 + (of.equals("level") ? 0 : 36) : 0);
        u.card(x, y, w, h);
        u.bold(title, x + 16, y + 14, 16, Ui.TX);
        int left = e.getIntOr("left", 0);
        if (left != 0) u.right(left < 0 ? "On, until it's ended" : "On, " + clock(left) + " left", x + w - 16, y + 17, Ui.WARN);
        int at = u.wrap(about, x + 16, y + 42, w - 32, "text", 13, Ui.DIM, 4) + 10;
        if (!mod) return h;
        CompoundTag a = Link.args("event", id);
        int cx = x + Math.min(160, w / 3);
        for (CompoundTag o : opts) {
            String k = o.getStringOr("id", "");
            List<String> c = o.getListOrEmpty("choices").stream().map(Tag::asString).map(q -> q.orElse("")).toList();
            int lo = o.getIntOr("least", 0), hi = o.getIntOr("most", 1), v = told.getOrDefault(k, o.getIntOr("usual", lo)), my = at;
            u.text(o.getStringOr("title", ""), x + 16, at + 8, Ui.DIM);
            if (c.isEmpty()) {
                double now = u.slider("event:" + k, (v - lo) / (double) Math.max(1, hi - lo), cx, at + 6, Math.max(60, x + w - cx - 100), Ui.AC, q -> told.put(k, (int) Math.round(lo + q * (hi - lo))));
                int secs = (int) Math.round(lo + now * (hi - lo));
                u.monoRight(secs >= 60 ? secs / 60 + " m " + secs % 60 + " s" : secs + " s", x + w - 16, at + 8, Ui.TX);
            } else u.button("event:" + k, c.get(Math.clamp(v, 0, c.size() - 1)) + "  ▾", cx, at, Math.min(220, x + w - cx - 16), false, () -> p.menu(cx, my + 34, 220, c, v, i -> told.put(k, i)));
            a.putInt(k, v);
            at += 36;
        }
        if (!of.equals("level")) {
            u.text(of.equals("player") ? "To whom" : "Where", x + 16, at + 8, Ui.DIM);
            u.button("event:who", (who.isEmpty() ? of.equals("player") ? "You" : "Where you are" : of.equals("player") ? whoName : "Where " + whoName + " is") + "  ▾", cx, at, Math.min(220, x + w - cx - 16), false, () -> players(q -> { who = q == null ? "" : q.getStringOr("id", ""); whoName = q == null ? "" : q.getStringOr("name", ""); }));
            if (!who.isEmpty()) a.putString("player", who);
            at += 36;
        }
        int bw = u.buttonWidth("Start it");
        u.button("event:start", "Start it", x + 16, at, bw, true, () -> act("event.start", a, title + ": started"));
        if (left != 0 && e.getBooleanOr("stops", false)) u.button("event:stop", "End it", x + 24 + bw, at, u.buttonWidth("End it"), false, () -> act("event.stop", Link.args("event", id), title + ": ended"));
        return h;
    }

    private void players(java.util.function.Consumer<CompoundTag> then) {
        Link.ask("map.players", new CompoundTag(), d -> {
            List<CompoundTag> l = d.getListOrEmpty("players").compoundStream().toList();
            List<String> n = new ArrayList<>(List.of("You"));
            for (CompoundTag q : l) n.add(q.getStringOr("name", "") + "  ·  " + q.getStringOr("title", ""));
            p.menu((int) p.u.mx, (int) p.u.my, 280, n, -1, i -> then.accept(i == 0 ? null : l.get(i - 1)));
        });
    }

    private void world(Ui u, int x, int y, int w, int h) {
        if (h < 90) return;
        boolean admin = p.rank().atLeast(Rank.ADMIN);
        u.card(x, y, w, h);
        int right = x + w - 14;
        if (admin) right = u.chip("world:rare", "Rare places", right, y + 13, tab == 2, () -> { tab = 2; ask(); }) - 6;
        right = u.chip("world:building", "Building", right, y + 13, tab == 1, () -> tab = 1) - 6;
        u.chip("world:time", "Time", right, y + 13, tab == 0, () -> tab = 0);
        u.bold(tab == 0 ? "Time" : tab == 1 ? "Building" : "Rare places", x + 16, y + 14, 14, Ui.TX);
        int in = y + 44, room = h - 52;
        if (tab == 2 && admin) rare(u, x, in, w, room); else {
            int at = u.scroll("world:body", side, x, in, w, room);
            u.scrolled(side, x, in, w, room, tab == 0 ? time(u, admin, x, at, w) : building(u, admin, x, at, w));
        }
    }

    private int time(Ui u, boolean admin, int x, int at, int w) {
        if (times.isEmpty()) return u.wrap("No level you can see has days and nights.", x + 16, at + 4, w - 32, "text", 13, Ui.DIM, 3);
        for (CompoundTag q : times) {
            String word = q.getStringOr("word", "");
            boolean paused = q.getBooleanOr("paused", false);
            u.text(q.getStringOr("title", ""), x + 16, at + 6, Ui.TX);
            // (the slider goes from midnight to midnight)
            double v = u.slider("time:" + word, (q.getIntOr("time", 0) + 6000) % 24000 / 24000., x + 16, at + 30, w - 32, Ui.AC, !admin ? null : n -> act("time.set", Link.args("level", word, "time", (int) Math.round(n * 23999 + 18000) % 24000), null));
            int m = (int) (v * 1440) % 1440;
            u.monoRight(m / 60 + ":" + String.format("%02d", m % 60) + (paused ? ", stopped" : ""), x + w - 16, at + 6, paused ? Ui.AC : Ui.TX);
            at += 54;
            if (admin) {
                int bx = x + 16;
                for (Object[] b : new Object[][]{{"Morning", 1000}, {"Noon", 6000}, {"Evening", 12000}, {"Midnight", 18000}}) bx = button(u, "time:" + word + ":" + b[0], (String) b[0], bx, at, w, x, () -> act("time.set", Link.args("level", word, "time", (int) b[1]), null));
                button(u, "time:" + word + ":stop", paused ? "Let it go on" : "Stop the clock", bx, at, w, x, () -> act("time.stop", Link.args("level", word, "on", !paused), null));
                at += 44;
            }
        }
        return at;
    }

    private static int button(Ui u, String name, String words, int bx, int y, int w, int x, Runnable go) {
        int n = u.buttonWidth(words);
        if (bx + n > x + w - 10) return bx;
        u.button(name, words, bx, y, n, false, go);
        return bx + n + 6;
    }

    private int building(Ui u, boolean admin, int x, int at, int w) {
        if (!styles.isEmpty()) {
            u.text("New parts of Level 0", x + 16, at + 8, Ui.DIM);
            int bx = x + 170;
            for (int i = 0; i < styles.size(); i++) {
                String n = styles.get(i), t = n.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + n.substring(1);
                int bw = u.buttonWidth(t);
                u.button("style:" + n, t, bx, at, bw, i == style, !admin ? () -> {} : () -> act("style.set", Link.args("style", n), "New parts will be built like that. What's there already stays."));
                bx += bw + 6;
            }
            at += 46;
        }
        u.text("Show where pieces of the level meet", x + 16, at + 3, Ui.TX);
        u.toggle("lines:borders", x + w - 50, at, Lines.borders, () -> Lines.borders = !Lines.borders);
        at += 30;
        u.text("Show what the places round you are called", x + 16, at + 3, Ui.TX);
        u.toggle("lines:names", x + w - 50, at, Lines.names, () -> Lines.names = !Lines.names);
        at += 38;
        if (p.rank().atLeast(Rank.MODERATOR)) {
            int bx = x + 16;
            bx = button(u, "walls:check", looking ? "Looking…" : "Look for holes round you", bx, at, w, x, () -> check());
            if (admin) button(u, "piece:rebuild", "Build this piece again…", bx, at, w, x, () -> here(d -> p.sure("Build this piece again?", "The piece of " + d.getStringOr("title", "the level") + " you're standing in is built over again as it was planned. Anything people built, dropped or left in chests there may be gone. It can't be undone.", "Build it again", true, () -> act("piece.rebuild", d, "Built again"))));
            at += 44;
            if (!MapView.faultsOf.isEmpty()) {
                List<CompoundTag> l = MapView.faults;
                u.text(l.isEmpty() ? "Nothing wrong" : l.size() + " to look at (they're on the map too)", x + 16, at + 4, l.isEmpty() ? Ui.OK : Ui.WARN);
                at += 26;
                for (int i = 0; i < Math.min(40, l.size()); i++) {
                    CompoundTag q = l.get(i);
                    u.text(u.cut(q.getStringOr("t", ""), w - 220, "text", 13), x + 16, at + 4, Ui.TX);
                    u.monoRight(q.getIntOr("x", 0) + ", " + q.getIntOr("y", 0) + ", " + q.getIntOr("z", 0), x + w - 16, at + 5, Ui.DIM);
                    at += 24;
                }
            }
        }
        return at;
    }

    /** Where whoever's looking is: level, floor, x, z. */
    private void here(java.util.function.Consumer<CompoundTag> then) {
        Link.ask("map.where", Link.args("id", Minecraft.getInstance().player.getUUID().toString()), d -> {
            CompoundTag a = Link.args("level", d.getStringOr("level", ""), "floor", d.getIntOr("floor", 0), "x", (int) Math.floor(d.getDoubleOr("x", 0)), "z", (int) Math.floor(d.getDoubleOr("z", 0)));
            a.putString("title", d.getStringOr("title", ""));
            then.accept(a);
        });
    }

    private void check() {
        if (looking) return;
        here(a -> {
            looking = true;
            Link.ask("walls.check", a, d -> {
                looking = false;
                MapView.faultsOf = d.getStringOr("level", "");
                MapView.faults = d.getListOrEmpty("l").compoundStream().toList();
                p.say(d.getStringOr("said", ""), Ui.OK);
            }, e -> { looking = false; p.say(e, Ui.WARN); });
        });
    }

    private void rare(Ui u, int x, int y, int w, int h) {
        if (find == null) find = new Field("Find one", low::top);
        int at = u.wrap("Testing: this changes ground that's not been built yet, and lasts until the world is closed.", x + 16, y, w - 32, "text", 11, Ui.WARN, 2) + 6;
        int bw = u.buttonWidth("As usual");
        find.draw(u, p, "rare:find", "search", x + 16, at, w - 44 - bw, 30);
        u.button("rare:back", "As usual", x + w - 16 - bw, at, bw, false, () -> act("weight.set", new CompoundTag(), "Everything's as rare as usual"));
        at += 42;
        int room = y + h - at, top = at;
        at = u.scroll("rare:all", low, x, top, w, room);
        String want = find.text.toLowerCase(java.util.Locale.ROOT), was = null;
        for (CompoundTag q : weights) {
            String place = q.getStringOr("place", ""), title = q.getStringOr("title", ""), id = q.getStringOr("id", "");
            if (!want.isEmpty() && !(place + " " + title).toLowerCase(java.util.Locale.ROOT).contains(want)) continue;
            if (!place.equals(was)) { u.small(place, x + 16, at + 6, Ui.DIM); at += 22; was = place; }
            double usual = q.getDoubleOr("usual", 1), now = q.getDoubleOr("now", 1), most = Math.max(100, usual * 10);
            u.text(u.cut(title, w / 3 - 20, "text", 13), x + 16, at + 6, now == usual ? Ui.TX : Ui.AC);
            double v = u.slider("rare:" + id, Math.log(now) / Math.log(most), x + w / 3, at + 4, w * 2 / 3 - 130, now == usual ? Ui.DIM : Ui.AC, n -> act("weight.set", Link.args("id", id, "n", (double) Math.round(Math.pow(most, n))), null));
            u.monoRight("1 in " + Math.round(Math.pow(most, v)), x + w - 16, at + 6, Ui.TX);
            at += 28;
        }
        u.scrolled(low, x, top, w, room, at);
    }
}
