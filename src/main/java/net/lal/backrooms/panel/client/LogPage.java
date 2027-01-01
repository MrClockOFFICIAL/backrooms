package net.lal.backrooms.panel.client;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

import net.lal.backrooms.panel.Rank;
import net.minecraft.nbt.CompoundTag;

/** What admins have done: who, when, what, what it was before; and taking it back. */
final class LogPage extends Page {
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("d MMM HH:mm:ss", java.util.Locale.ENGLISH).withZone(ZoneId.systemDefault());
    static final List<String> KINDS = List.of("", "player", "creature", "event", "world", "items", "setting");
    private final Field find = new Field("Filter by name or action…", this::ask);
    private final Ui.Scroll s = new Ui.Scroll();
    private List<CompoundTag> all = List.of();
    private int total, n = 60, t;
    /** Whether it shows what the mod has warned of, not what admins did. */
    private boolean warned;
    private List<CompoundTag> warnings = List.of();
    private String kind = "";

    LogPage() { super("log", "Log", "log", Rank.MODERATOR); }

    @Override
    public void open() { ask(); }

    @Override
    public void tick() { if (++t % 60 == 0) ask(); }

    @Override
    public boolean show(String kind, String id) { warned = kind.equals("warning"); return warned; }

    private void ask() {
        Link.ask("warnings", new CompoundTag(), d -> warnings = d.getListOrEmpty("l").compoundStream().toList(), e -> {});
        Link.ask("log", Link.args("kind", kind, "find", find.text, "n", n), d -> { all = d.getListOrEmpty("entries").compoundStream().toList(); total = d.getIntOr("total", 0); }, w -> {});
    }

    static String kindName(String k) { return k.isEmpty() ? "Everything" : Character.toUpperCase(k.charAt(0)) + k.substring(1); }

    @Override
    public void draw(Ui u, int x, int y, int w, int h) {
        u.card(x, y, w, h);
        int cx = u.chip("log:warnings", "Warnings" + (warnings.isEmpty() ? "" : "  " + warnings.size()), x + w - 16, y + 17, warned, () -> { warned = true; s.top(); });
        cx = u.chip("log:done", "What admins did", cx - 6, y + 17, !warned, () -> { warned = false; s.top(); });
        if (warned) { warnings(u, x, y, w, h); return; }
        find.draw(u, p, "log:find", "search", x + 16, y + 14, Math.min(280, w / 3), 30);
        int bx = x + 28 + Math.min(280, w / 3);
        u.button("log:kind", kindName(kind), bx, y + 14, 120, false, () -> p.menu(bx, y + 48, 140, KINDS.stream().map(LogPage::kindName).toList(), KINDS.indexOf(kind), i -> { kind = KINDS.get(i); s.top(); ask(); }));
        u.right(total + (total == 1 ? " entry" : " entries"), cx - 14, y + 22, Ui.DIM);
        int ly = y + 56, lh = h - 66;
        if (all.isEmpty()) { u.middle("Nothing has been done with the panel yet.", x + w / 2, y + h / 2, "text", 13, Ui.DIM); return; }
        int at = u.scroll("log:list", s, x + 8, ly, w - 16, lh);
        for (CompoundTag e : all) {
            String was = e.getStringOr("before", ""), is = e.getStringOr("after", "");
            boolean undone = e.getBooleanOr("undone", false);
            u.rect(x + 16, at, w - 32, 1, Ui.LINE);
            u.mono(WHEN.format(Instant.ofEpochMilli(e.getLongOr("at", 0))), x + 16, at + 13, Ui.DIM);
            u.text(u.cut(e.getStringOr("who", ""), 110, "text", 13), x + 140, at + 11, Ui.DIM);
            int tx = x + 260, room = x + w - 110 - tx;
            u.text(u.cut(e.getStringOr("what", "") + (undone ? " (undone)" : ""), room * 3 / 5, "text", 13), tx, at + 11, undone ? Ui.DIM : Ui.TX);
            if (!was.isEmpty() || !is.isEmpty()) u.mono(u.cut(was + " → " + is, room * 2 / 5 - 10, "mono", 11), tx + room * 3 / 5 + 10, at + 13, Ui.DIM);
            long id = e.getLongOr("id", 0);
            if (e.getBooleanOr("undo", false) && p.rank() == Rank.ADMIN) u.chip("log:undo:" + id, "Undo", x + w - 20, at + 9, false, () -> Link.ask("log.undo", Link.args("id", id), d -> { p.say("Undone.", Ui.OK); ask(); }));
            at += 38;
        }
        if (all.size() < total) { u.button("log:more", "Show more", x + w / 2 - 60, at + 6, 120, false, () -> { n = Math.min(200, n + 60); ask(); }); at += 44; }
        u.scrolled(s, x + 8, ly, w - 16, lh, at);
    }

    private void warnings(Ui u, int x, int y, int w, int h) {
        u.text("What the mod has warned of since the server started", x + 16, y + 21, Ui.DIM);
        int ly = y + 56, lh = h - 66;
        if (warnings.isEmpty()) { u.middle("Nothing. That's good.", x + w / 2, y + h / 2, "text", 13, Ui.DIM); return; }
        int at = u.scroll("log:list", s, x + 8, ly, w - 16, lh);
        for (CompoundTag e : warnings) {
            u.rect(x + 16, at, w - 32, 1, Ui.LINE);
            u.mono(WHEN.format(Instant.ofEpochMilli(e.getLongOr("at", 0))), x + 16, at + 13, Ui.DIM);
            int times = e.getIntOr("times", 1), end = u.wrap(e.getStringOr("what", ""), x + 140, at + 11, w - 220, "text", 13, Ui.TX, 4);
            if (times > 1) u.monoRight("x" + times, x + w - 24, at + 13, Ui.WARN);
            at = Math.max(at + 38, end + 10);
        }
        u.scrolled(s, x + 8, ly, w - 16, lh, at);
    }
}
