package net.lal.backrooms.panel.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import net.lal.backrooms.panel.Rank;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Everybody who's been here, and one of them at a time: their bars, what they carry, how far they've come, and what Momo thinks of them. */
final class PlayersPage extends Page {
    private final Field find = new Field("Find a player…", () -> {});
    private final Ui.Scroll s = new Ui.Scroll(), body = new Ui.Scroll();
    private List<CompoundTag> all = List.of();
    private String who = "", part = "Now";
    private CompoundTag d = new CompoundTag();
    private int t;

    PlayersPage() { super("players", "Players", "players", Rank.VIEWER); }

    @Override public void open() { t = 0; tick(); }
    @Override public void tick() { if (t++ % 20 == 0) ask(); }

    @Override
    public boolean show(String kind, String id) {
        if (!kind.equals("player")) return false;
        pick(id);
        return true;
    }

    private void pick(String id) { if (id.equals(who)) return; who = id; d = new CompoundTag(); body.top(); sheet(); }

    private void ask() {
        Link.ask("players", new CompoundTag(), a -> {
            all = a.getListOrEmpty("players").compoundStream().toList();
            if (who.isEmpty() && !all.isEmpty()) pick(all.getFirst().getStringOr("id", ""));
        }, w -> {});
        sheet();
    }

    private CompoundTag one() { for (CompoundTag q : all) if (q.getStringOr("id", "").equals(who)) return q; return null; }

    private void sheet() {
        CompoundTag q = one();
        if (who.isEmpty() || q != null && !q.getBooleanOr("on", false)) return;
        String me = who;
        Link.ask("player.sheet", Link.args("id", me), a -> { if (me.equals(who)) d = a; }, w -> {});
    }

    private Consumer<CompoundTag> then(String words) { return a -> { if (words != null) p.say(words, Ui.OK); ask(); }; }
    private void act(String op, CompoundTag a, String words) { Link.ask(op, a, then(words)); }

    private static String spent(long sec) { return sec < 60 ? sec + " s" : sec < 3600 ? sec / 60 + " min" : sec / 3600 + " h " + sec / 60 % 60 + " min"; }

    @Override
    public void draw(Ui u, int x, int y, int w, int h) {
        int lw = Math.clamp(w / 3, 230, 330);
        u.card(x, y, lw, h);
        find.draw(u, p, "players:find", "search", x + 12, y + 12, lw - 24, 30);
        int ly = y + 50, at = u.scroll("players:list", s, x, ly, lw, h - 58);
        String f = find.text.toLowerCase(Locale.ROOT);
        for (CompoundTag q : all) {
            String id = q.getStringOr("id", ""), name = q.getStringOr("name", "");
            if (!name.toLowerCase(Locale.ROOT).contains(f)) continue;
            boolean on = q.getBooleanOr("on", false), me = id.equals(who);
            if (me || u.over(x + 8, at, lw - 16, 52)) u.round(x + 8, at, lw - 16, 52, 9, me ? Ui.CARD2 : 0x40FFFFFF & Ui.LINE);
            MapView.face(u, id, x + 18, at + 12, 28);
            u.dot(x + 44, at + 38, 5, Ui.CARD);
            u.dot(x + 44, at + 38, 3, on ? Ui.OK : Ui.DIM);
            u.text(u.cut(name, lw - 150, "text", 13), x + 58, at + 10, on ? Ui.TX : Ui.DIM);
            u.small(u.cut(on ? q.getStringOr("title", "") : "seen " + OverviewPage.ago(q.getLongOr("seen", 0)) + " ago", lw - 150, "text", 11), x + 58, at + 29, Ui.DIM);
            if (on) u.spark(q.getIntArray("lately").orElse(new int[0]), 100, x + lw - 80, at + 14, 60, 22, 0xFFAB82D9);
            var z = u.zone("player:" + name, x + 8, at, lw - 16, 52, () -> pick(id));
            z.wheel = u.named.get("players:list").wheel;
            at += 56;
        }
        u.scrolled(s, x, ly, lw, h - 58, at);
        CompoundTag q = one();
        if (q != null) person(u, q, x + lw + Ui.GAP, y, w - lw - Ui.GAP, h);
    }

    private void person(Ui u, CompoundTag q, int x, int y, int w, int h) {
        boolean on = q.getBooleanOr("on", false), mod = p.rank().atLeast(Rank.MODERATOR);
        String name = q.getStringOr("name", "");
        CompoundTag id = Link.args("id", who);
        u.card(x, y, w, h);
        MapView.face(u, who, x + 16, y + 16, 40);
        u.bold(u.cut(name, w - 90, "bold", 18), x + 68, y + 16, 18, Ui.TX);
        u.small(u.cut((on ? q.getStringOr("title", "") + ", " + q.getStringOr("mode", "") + ", " : q.getStringOr("title", "") + ", last seen " + OverviewPage.ago(q.getLongOr("seen", 0)) + " ago, ") + spent(q.getLongOr("time", 0)) + " in the backrooms", w - 90, "text", 11), x + 68, y + 41, Ui.DIM);
        if (!on) { u.text("They aren't on: there's nothing more to see or do until they are.", x + 16, y + 76, Ui.DIM); return; }
        if (d.isEmpty()) return;
        int by = y + 70, bx = x + 16;
        if (mod) {
            boolean ice = d.getBooleanOr("frozen", false);
            Object[][] l = {
                    {"Go to them", (Runnable) () -> act("player.goto", id, "Off you go")},
                    {"Bring here", (Runnable) () -> act("player.bring", id, name + " is with you")},
                    {"Spectate", (Runnable) () -> act("player.spectate", id, null)},
                    {"Send to…", (Runnable) () -> send(u, name)},
                    {"On the map", (Runnable) () -> { if (p.named("map").show("player", who)) p.turn("map"); }},
                    {"Heal", (Runnable) () -> act("player.heal", id, name + " healed")},
                    {"Feed", (Runnable) () -> act("player.feed", id, name + " fed")},
                    {"Clear effects", (Runnable) () -> act("player.clear", id, "Effects cleared")},
                    {ice ? "Let go" : "Freeze", (Runnable) () -> act("player.freeze", Link.args("id", who, "on", !ice), ice ? name + " can move" : name + " stopped")}};
            for (Object[] b : l) {
                int n = u.buttonWidth((String) b[0]);
                if (bx + n > x + w - 16) { bx = x + 16; by += 36; }
                u.button("person:" + b[0], (String) b[0], bx, by, n, b[0].equals("Let go"), (Runnable) b[1]);
                bx += n + 8;
            }
            by += 42;
        }
        bx = x + 16;
        for (String s : new String[]{"Now", "Carrying", "Progress", "Momo"}) {
            int n = u.buttonWidth(s), a = bx;
            boolean me = s.equals(part);
            u.text(s, bx + 6, by + 6, me ? Ui.TX : Ui.DIM);
            if (me) u.rect(bx + 4, by + 27, n - 20, 2, Ui.AC);
            u.zone("part:" + s, a, by, n - 8, 30, () -> { part = s; body.top(); });
            bx += n;
        }
        u.rect(x + 16, by + 29, w - 32, 1, Ui.LINE);
        int top = by + 38, room = y + h - top - 10, at = u.scroll("person:body", body, x, top, w, room);
        at = switch (part) { case "Carrying" -> carrying(u, x, at, w); case "Progress" -> progress(u, name, x, at, w); case "Momo" -> momo(u, name, x, at, w); default -> now(u, x, at, w); };
        u.scrolled(body, x, top, w, room, at + 6);
    }

    private void send(Ui u, String name) {
        Link.ask("maps", new CompoundTag(), a -> {
            List<CompoundTag> l = a.getListOrEmpty("levels").compoundStream().toList();
            p.menu((int) u.mx, (int) u.my + 10, 220, l.stream().map(q -> q.getStringOr("title", "")).toList(), -1, i -> act("player.send", Link.args("id", who, "level", l.get(i).getStringOr("word", "")), name + " sent to " + l.get(i).getStringOr("title", "")));
        });
    }

    private void slide(Ui u, String name, String words, double v, double from, double to, int c, int x, int y, int w, java.util.function.DoubleConsumer set) {
        u.text(words, x, y + 2, Ui.TX);
        double k = u.slider(name, (v - from) / (to - from), x + 120, y, w - 190, c, set == null ? null : n -> set.accept(from + n * (to - from)));
        double is = from + k * (to - from);
        u.monoRight(to <= 2 ? String.format(Locale.ROOT, "%.2f", is) : Long.toString(Math.round(is)), x + w, y + 3, Ui.TX);
    }

    private int now(Ui u, int x, int at, int w) {
        boolean mod = p.rank().atLeast(Rank.MODERATOR);
        for (CompoundTag b : d.getListOrEmpty("bars").compoundStream().toList()) {
            String id = b.getStringOr("id", "");
            slide(u, "bar:" + id, b.getStringOr("title", ""), b.getFloatOr("v", 0), 0, b.getFloatOr("most", 1), b.getIntOr("colour", -1), x + 16, at + 4, w - 32,
                    !mod ? null : v -> { b.putFloat("v", (float) v); act("player.set", Link.args("id", who, "bar", id, "value", v), null); });
            at += 30;
        }
        int[] l = d.getIntArray("lately").orElse(new int[0]);
        at += 10;
        u.small("Sanity, the last " + Math.max(1, l.length / 6) + " min", x + 16, at, Ui.DIM);
        u.round(x + 16, at + 18, w - 32, 70, 8, Ui.CARD2);
        for (int i = 1; i < 4; i++) u.rect(x + 24, at + 23 + i * 15, w - 48, 1, Ui.LINE);
        u.spark(l, 100, x + 24, at + 24, w - 48, 58, 0xFFAB82D9);
        at += 100;
        CompoundTag c = d.getCompoundOrEmpty("clock");
        if (!c.isEmpty()) {
            boolean held = c.getBooleanOr("held", false), wanted = c.getBooleanOr("wanted", false);
            u.text(held ? "In a cell in the clock town" : wanted ? "Wanted in the clock town" : "Nobody in the clock town is after them", x + 16, at + 6, Ui.TX);
            if (mod && (held || wanted)) u.button("person:free", held ? "Let out" : "Call it off", x + w - 126, at, 110, false, () -> act("clock.free", Link.args("id", who), "Freed"));
            at += 38;
        }
        ListTag e = d.getListOrEmpty("effects");
        u.small(e.isEmpty() ? "No effects on them" : "Effects", x + 16, at, Ui.DIM);
        at += 20;
        for (CompoundTag q : e.compoundStream().toList()) {
            u.dot(x + 21, at + 8, 4, q.getBooleanOr("bad", false) ? 0xFFE0655C : Ui.OK);
            u.text(q.getStringOr("title", ""), x + 32, at, Ui.TX);
            int left = q.getIntOr("left", 0);
            u.right(left < 0 ? "for good" : spent(left), x + w - 16, at, Ui.DIM);
            at += 22;
        }
        return at;
    }

    private int carrying(Ui u, int x, int at, int w) {
        List<CompoundTag> l = d.getListOrEmpty("carries").compoundStream().toList();
        if (l.isEmpty()) { u.text("Nothing.", x + 16, at + 6, Ui.DIM); return at + 30; }
        int n = Math.max(1, (w - 32) / 44), i = 0;
        for (CompoundTag q : l) {
            int a = x + 16 + i % n * 44, b = at + 4 + i / n * 44;
            u.round(a, b, 40, 40, 7, Ui.CARD2);
            Identifier id = Identifier.tryParse(q.getStringOr("item", ""));
            if (id != null) u.item(new ItemStack(BuiltInRegistries.ITEM.getValue(id)), a + 6, b + 6, 28);
            int c = q.getIntOr("n", 1);
            if (c > 1) u.monoRight("" + c, a + 38, b + 27, Ui.TX);
            if (u.over(a, b, 40, 40)) u.tip = q.getStringOr("title", "");
            i++;
        }
        return at + 8 + (i + n - 1) / n * 44;
    }

    private int progress(Ui u, String name, int x, int at, int w) {
        boolean admin = p.rank().atLeast(Rank.ADMIN);
        int have = d.getIntOr("papers", 0), of = d.getIntOr("papersOf", 0);
        u.text("Papers read", x + 16, at + 6, Ui.TX);
        u.mono(have + " of " + of, x + 140, at + 7, Ui.DIM);
        if (admin) {
            u.chip("papers:none", "None", x + w - 20, at + 5, false, () -> p.sure("Forget every paper?", name + " will have read none. It can be undone from the log.", "Forget them", true, () -> act("player.papers", Link.args("id", who, "on", false), "Papers forgotten")));
            u.chip("papers:all", "All", x + w - 80, at + 5, false, () -> p.sure("Every paper read?", name + " will have read all " + of + ". It can be undone from the log.", "Yes", false, () -> act("player.papers", Link.args("id", who, "on", true), "Papers read")));
        }
        at += 32;
        CompoundTag sets = d.getCompoundOrEmpty("sets");
        for (String k : sets.keySet()) {
            u.text(Character.toUpperCase(k.charAt(0)) + k.substring(1).replace('_', ' '), x + 16, at, Ui.DIM);
            u.mono(sets.getStringOr(k, ""), x + 140, at + 1, Ui.DIM);
            at += 20;
        }
        List<CompoundTag> l = d.getListOrEmpty("feats").compoundStream().toList();
        at += 10;
        u.small("Achievements: " + l.stream().filter(q -> q.getBooleanOr("done", false)).count() + " of " + l.size(), x + 16, at, Ui.DIM);
        at += 20;
        for (CompoundTag q : l) {
            boolean on = q.getBooleanOr("done", false);
            u.dot(x + 21, at + 9, 4, on ? Ui.AC : Ui.LINE);
            u.text(u.cut(q.getStringOr("title", ""), w - 130, "text", 13), x + 32, at + 1, on ? Ui.TX : Ui.DIM);
            if (u.over(x + 16, at, w - 110, 22)) u.tip = q.getStringOr("what", "");
            String id = q.getStringOr("id", "");
            if (admin) u.chip("feat:" + id, on ? "Take away" : "Give", x + w - 20, at, false, () -> act("player.feat", Link.args("id", who, "feat", id, "on", !on), null));
            at += 26;
        }
        return at;
    }

    private int momo(Ui u, String name, int x, int at, int w) {
        boolean admin = p.rank().atLeast(Rank.ADMIN);
        CompoundTag m = d.getCompoundOrEmpty("momo");
        u.text("To her, " + name + " is a " + m.getStringOr("type", "stranger") + ".", x + 16, at + 4, Ui.TX);
        at += 32;
        for (String s : new String[]{"affection", "fear", "respect", "interest", "grudge"}) {
            boolean g = s.equals("grudge");
            slide(u, "momo:" + s, Character.toUpperCase(s.charAt(0)) + s.substring(1), m.getDoubleOr(s, 0), g ? 0 : -100, 100, g ? 0xFFE0655C : Ui.AC, x + 16, at, w - 32,
                    !admin ? null : v -> { m.putDouble(s, v); act("momo.set", Link.args("id", who, "score", s, "value", v), null); });
            at += 30;
        }
        String why = m.getStringOr("why", ""), gift = m.getStringOr("gift", ""), last = m.getStringOr("recent", "");
        if (!why.isEmpty()) at = u.wrap("The grudge: " + why.replace('_', ' '), x + 16, at + 4, w - 32, "text", 12, Ui.DIM, 2);
        at = u.wrap(gift.isEmpty() ? "They've never given her anything." : "The first thing they gave her: " + gift.replace('_', ' '), x + 16, at + 4, w - 32, "text", 12, Ui.DIM, 2);
        if (!last.isEmpty()) {
            u.small("What moved her lately", x + 16, at + 10, Ui.DIM);
            at += 28;
            for (String q : last.split("\n")) { u.small(u.cut(q.replace('_', ' '), w - 32, "text", 11), x + 16, at, Ui.TX); at += 17; }
        }
        if (admin) { u.button("momo:forget", "Make her forget", x + 16, at + 12, u.buttonWidth("Make her forget"), false, () -> p.sure("Make Momo forget " + name + "?", "Everything she knows and feels about them goes. It can't be undone.", "Forget", true, () -> act("momo.forget", Link.args("id", who), "She doesn't know them"))); at += 48; }
        return at;
    }
}
