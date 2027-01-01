package net.lal.backrooms.panel.client;

import java.util.List;

import net.lal.backrooms.panel.Rank;
import net.lal.backrooms.panel.Settings;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

/** Every settings file the mod has, one at a time, and presets. */
final class SettingsPage extends Page {
    private final Ui.Scroll left = new Ui.Scroll(), body = new Ui.Scroll();
    private List<CompoundTag> files = List.of(), in = List.of(), presets = List.of();
    private String file = "", asked = "";
    /** Whether it's this computer's files, not the server's. */
    private boolean mine;
    private final Field find = new Field("Find a setting…", () -> { body.top(); in(); }), name = new Field("A name for it", () -> {});
    private final SettingRows rows = new SettingRows(this::set);

    SettingsPage() { super("settings", "Settings", "settings", Rank.MODERATOR); }

    @Override public void open() { ask(); }

    @Override
    public boolean show(String kind, String id) {
        if (kind.equals("setting")) { int dot = id.indexOf('.'); file = dot < 0 ? id : id.substring(0, dot); find.set(""); body.top(); in(); return true; }
        return kind.equals("preset");
    }

    private void ask() {
        if (mine) { files = Settings.files().getListOrEmpty("files").compoundStream().toList(); first(); in(); }
        else Link.ask("settings", new CompoundTag(), d -> { files = d.getListOrEmpty("files").compoundStream().toList(); first(); in(); });
        Link.ask("presets", new CompoundTag(), d -> presets = d.getListOrEmpty("presets").compoundStream().toList(), e -> {});
    }

    private void first() { if (file.isEmpty() && !files.isEmpty()) file = files.getFirst().getStringOr("id", ""); }

    private void in() {
        String q = find.text, want = asked = q.isEmpty() ? file : "?" + q;
        if (file.isEmpty()) return;
        java.util.function.Consumer<CompoundTag> got = d -> { if (want.equals(asked)) { in = d.getListOrEmpty("settings").compoundStream().toList(); } };
        if (mine) got.accept(Settings.list(q.isEmpty() ? file : "", q)); else Link.ask("settings", q.isEmpty() ? Link.args("file", file) : Link.args("find", q), got);
    }

    private void set(CompoundTag s, String v) {
        if (mine) { try { Settings.set(s.getStringOr("file", ""), s.getStringOr("path", ""), v); } catch (IllegalArgumentException e) { p.say(e.getMessage(), Ui.WARN); rows.forget(); } ask(); }
        else Link.ask("setting.set", Link.args("file", s.getStringOr("file", ""), "path", s.getStringOr("path", ""), "value", v), d -> ask(), e -> { p.say(e, Ui.WARN); rows.forget(); ask(); });
    }

    @Override
    public void draw(Ui u, int x, int y, int w, int h) {
        boolean admin = p.rank().atLeast(Rank.ADMIN);
        int lw = Math.clamp(w / 4, 190, 270), rx = x + lw + Ui.GAP, rw = w - lw - Ui.GAP;
        int li = u.card(x, y, lw, h, "Files"), top = li, room = y + h - li - 8;
        if (!Minecraft.getInstance().hasSingleplayerServer()) {
            u.text("This computer's", x + 16, li + 4, Ui.DIM);
            u.toggle("settings:mine", x + lw - 50, li + 1, mine, () -> { mine = !mine; rows.forget(); ask(); });
            top += 32; room -= 32;
        }
        int at = u.scroll("settings:files", left, x, top, lw, room);
        for (CompoundTag q : files) {
            String id = q.getStringOr("id", "");
            boolean on = id.equals(file) && find.text.isEmpty();
            if (on || u.over(x + 8, at, lw - 16, 32)) u.round(x + 8, at, lw - 16, 32, 8, on ? Ui.CARD2 : 0x40FFFFFF & Ui.LINE);
            u.text(u.cut(q.getStringOr("title", ""), lw - 74, "text", 13), x + 18, at + 9, Ui.TX);
            int n = q.getIntOr("changed", 0);
            if (n > 0) u.monoRight("" + n, x + lw - 20, at + 10, Ui.AC);
            if (n > 0 && u.over(x + lw - 50, at, 40, 32)) u.tip = n + (n == 1 ? " setting isn't as usual" : " settings aren't as usual");
            u.zone("file:" + id, x + 8, at, lw - 16, 32, () -> { file = id; find.set(""); body.top(); rows.forget(); in(); }).wheel = u.named.get("settings:files").wheel;
            at += 34;
        }
        u.scrolled(left, x, top, lw, room, at);

        // presets, along the top
        int bx = rx + 16, by = y + 44, ph = 0;
        for (CompoundTag q : presets) { int bw = u.buttonWidth(q.getStringOr("title", "")) + (q.getBooleanOr("own", false) ? 24 : 0); if (bx + bw > rx + rw - 14) { bx = rx + 16; ph += 40; } bx += bw + 8; }
        int hp = admin ? 134 + ph : 92 + ph;
        u.card(rx, y, rw, hp, "Presets");
        bx = rx + 16;
        for (CompoundTag q : presets) {
            String id = q.getStringOr("id", ""), t = q.getStringOr("title", ""), about = q.getStringOr("about", "");
            boolean own = q.getBooleanOr("own", false);
            int bw = u.buttonWidth(t) + (own ? 24 : 0);
            if (bx + bw > rx + rw - 14) { bx = rx + 16; by += 40; }
            int cx = bx, cy = by;
            u.button("preset:" + id, t + (own ? "      " : ""), bx, by, bw, false, !admin || mine ? () -> p.say(mine ? "Presets are for the server's settings." : "Only an operator can do that.", Ui.WARN)
                    : () -> p.sure("Use \u201c" + t + "\u201d?", about + " This changes the settings for everybody. It can be undone in the log.", "Use it", false, () -> Link.ask("preset.use", Link.args("id", id), d -> {
                        p.say(t + ": set", Ui.OK);
                        if (d.contains("hud")) { var hud = Minecraft.getInstance().gui.hud; if (hud.isHidden() == d.getBooleanOr("hud", true)) hud.toggle(); }
                        rows.forget();
                        ask();
                    })));
            if (u.over(cx, cy, bw, 32)) u.tip = about;
            if (own && admin) {
                u.icon("close", bx + bw - 24, by + 10, 12, Ui.DIM);
                u.zone("preset:" + id + ":forget", bx + bw - 30, by, 28, 32, () -> p.sure("Forget \u201c" + t + "\u201d?", "The preset goes; the settings stay as they are.", "Forget it", true, () -> Link.ask("preset.delete", Link.args("id", id), d -> ask())));
            }
            bx += bw + 8;
        }
        if (admin && !mine) {
            int sy = y + hp - 44, bw = u.buttonWidth("Keep these settings");
            name.draw(u, p, "preset:name", null, rx + 16, sy, Math.min(240, rw - bw - 44), 32);
            u.button("preset:save", "Keep these settings", rx + 24 + Math.min(240, rw - bw - 44), sy, bw, false, () -> Link.ask("preset.save", Link.args("name", name.text), d -> { p.say("Kept", Ui.OK); name.set(""); ask(); }));
        }

        int sy = y + hp + Ui.GAP, sh = h - hp - Ui.GAP;
        CompoundTag f = files.stream().filter(q -> q.getStringOr("id", "").equals(file)).findFirst().orElse(null);
        u.card(rx, sy, rw, sh);
        int fw = Math.min(240, rw / 3);
        find.draw(u, p, "settings:find", "search", rx + rw - fw - 14, sy + 10, fw, 30);
        String t = !find.text.isEmpty() ? "Found" : f == null ? "" : f.getStringOr("title", "");
        u.bold(u.cut(t, rw - fw - 150, "bold", 14), rx + 16, sy + 17, 14, Ui.TX);
        int from = sy + 50;
        if (f != null && find.text.isEmpty()) {
            if (admin && f.getIntOr("changed", 0) > 0) {
                int bw = u.buttonWidth("All as usual"), tw = u.width(t, "bold", 14);
                if (rx + 32 + tw + bw < rx + rw - fw - 20) u.button("settings:reset", "All as usual", rx + 30 + tw, sy + 9, bw, false, () -> p.sure("Put it all back?", "Everything in " + f.getStringOr("file", "") + " goes back to how the mod comes.", "Put it back", true, () -> {
                    rows.forget();
                    if (mine) { in.stream().filter(q -> !q.getStringOr("value", "").equals(q.getStringOr("usual", ""))).forEach(q -> set(q, q.getStringOr("usual", ""))); }
                    else Link.ask("settings.reset", Link.args("file", file), d -> { p.say("Back as usual", Ui.OK); ask(); });
                }));
            }
            from = u.wrap(f.getStringOr("about", ""), rx + 16, from, rw - 32, "text", 11, Ui.DIM, 3) + 8;
        }
        int rh = sy + sh - from - 6;
        int end = rows.draw(u, p, in, admin || mine, rx + 16, u.scroll("settings:body", body, rx, from, rw, rh), rw - 36, from, from + rh);
        if (in.isEmpty()) u.text(find.text.isEmpty() ? "…" : "Nothing found", rx + 16, from + 6, Ui.DIM);
        u.scrolled(body, rx, from, rw, rh, end);
    }
}
