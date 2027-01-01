package net.lal.backrooms.panel.client;

import net.lal.backrooms.panel.Rank;
import net.minecraft.nbt.CompoundTag;

/** The first tab: how things are. */
final class OverviewPage extends Page {
    private CompoundTag d = new CompoundTag();
    private int t;
    private java.util.List<CompoundTag> doing = java.util.List.of(), warnings = java.util.List.of();
    private final Ui.Scroll s1 = new Ui.Scroll(), s2 = new Ui.Scroll();
    private final GraphView graph = new GraphView(this::level);

    OverviewPage() { super("overview", "Overview", "overview", Rank.VIEWER); }

    @Override
    public void open() { t = 0; tick(); }

    @Override
    public void tick() {
        if (t % 40 == 0) Link.ask("graph", new CompoundTag(), graph::read, w -> {});
        if (t % 40 == 5) {
            Link.ask("doings", Link.args("n", 40), a -> doing = a.getListOrEmpty("l").compoundStream().toList(), w -> {});
            if (p.rank().atLeast(Rank.MODERATOR)) Link.ask("warnings", new CompoundTag(), a -> warnings = a.getListOrEmpty("l").compoundStream().toList(), w -> {});
        }
        if (t++ % 20 == 0) Link.ask("overview", new CompoundTag(), a -> d = a, w -> {});
    }

    static String ago(long at) {
        long s = Math.max(0, (System.currentTimeMillis() - at) / 1000);
        return s < 60 ? s + " s" : s < 3600 ? s / 60 + " min" : s < 86400 ? s / 3600 + " h" : s / 86400 + " d";
    }

    private static void list(Ui u, java.util.List<CompoundTag> l, String title, String none, String name, Ui.Scroll s, int x, int y, int w, int h) {
        int in = u.card(x, y, w, h, title), at = u.scroll(name, s, x, in, w, h - 50);
        if (l.isEmpty()) u.small(none, x + 16, at + 4, Ui.DIM);
        for (CompoundTag q : l) {
            int c = switch (q.getStringOr("kind", "warning")) { case "death" -> 0xFFE0655C; case "hunt" -> 0xFFD98F4F; case "exit" -> Ui.OK; case "place" -> Ui.AC; case "warning" -> Ui.WARN; default -> 0xFF74AEE8; };
            u.dot(x + 20, at + 9, 4, c);
            u.right(ago(q.getLongOr("at", 0)), x + w - 16, at + 2, Ui.DIM);
            int n = q.getIntOr("times", 1);
            at = u.wrap(q.getStringOr("what", "") + (n > 1 ? " (" + n + " times)" : ""), x + 32, at + 2, w - 100, "text", 12, Ui.TX, 4) + 8;
        }
        u.scrolled(s, x, in, w, h - 50, at);
    }

    private void level(String word) { if (p.named("map").show("level", word)) p.turn("map"); }

    @Override
    public void draw(Ui u, int x, int y, int w, int h) {
        var cards = d.getListOrEmpty("cards");
        int n = Math.max(1, cards.size()), cw = (w - Ui.GAP * (n - 1)) / n;
        for (int i = 0; i < cards.size(); i++) {
            CompoundTag c = cards.getCompoundOrEmpty(i);
            int cx = x + i * (cw + Ui.GAP);
            u.card(cx, y, cw, 94);
            u.text(u.cut(c.getStringOr("name", ""), cw - 32, "text", 13), cx + 16, y + 14, Ui.DIM);
            u.bold(u.cut(c.getStringOr("value", ""), cw - 32, "bold", 24), cx + 16, y + 34, 24, Ui.TX);
            u.small(u.cut(c.getStringOr("more", ""), cw - 32, "text", 11), cx + 16, y + 70, Ui.DIM);
        }
        boolean warn = p.rank().atLeast(Rank.MODERATOR);
        int gy = y + 94 + Ui.GAP, gh = h - 94 - Ui.GAP, side = Math.clamp(w / 3, 240, 420), gw = w - side - Ui.GAP, sx = x + gw + Ui.GAP, up = warn ? gh * 3 / 5 : gh;
        list(u, doing, "What's been happening", "Nothing yet.", "overview:doings", s1, sx, gy, side, up);
        if (warn) list(u, warnings, "Warnings", "Nothing's wrong.", "overview:warnings", s2, sx, gy + up + Ui.GAP, side, gh - up - Ui.GAP);
        u.card(x, gy, gw, gh, "Levels");
        graph.draw(u, x + 4, gy + 34, gw - 8, gh - 38, true);
    }
}
