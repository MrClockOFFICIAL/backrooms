package net.lal.backrooms.panel.client;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

import net.lal.backrooms.panel.Rank;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** Every sound there is, to be heard one at a time, and the settings that have to do with sound. */
final class SoundsPage extends Page {
    private final Ui.Scroll s = new Ui.Scroll(), low = new Ui.Scroll();
    private final Field find = new Field("Find a sound…", s::top);
    private List<CompoundTag> all = List.of(), set = List.of();
    private List<String> groups = List.of(), places = List.of();
    private String group = "", one = "";
    private double far, volume = .5, pitch = .5;
    private boolean wall;
    private final SettingRows rows = new SettingRows((q, v) -> Link.ask("setting.set", Link.args("file", q.getStringOr("file", ""), "path", q.getStringOr("path", ""), "value", v), d -> settings(), e -> { p.say(e, Ui.WARN); settings(); }));

    SoundsPage() { super("sounds", "Sounds", "sounds", Rank.MODERATOR); }

    @Override
    public void open() {
        Link.ask("sounds", new CompoundTag(), d -> {
            all = d.getListOrEmpty("sounds").compoundStream().toList();
            places = d.getListOrEmpty("places").stream().map(Tag::asString).map(q -> q.orElse("")).toList();
            var g = new LinkedHashSet<String>();
            for (CompoundTag q : all) g.add(q.getStringOr("g", ""));
            groups = g.stream().sorted().toList();
        });
        settings();
    }

    private void settings() {
        Link.ask("settings", Link.args("find", "sound"), d -> Link.ask("settings", Link.args("find", "volume"), e -> {
            List<CompoundTag> l = new ArrayList<>(d.getListOrEmpty("settings").compoundStream().toList());
            for (CompoundTag q : e.getListOrEmpty("settings").compoundStream().toList()) if (l.stream().noneMatch(o -> o.getStringOr("path", "").equals(q.getStringOr("path", "")) && o.getStringOr("file", "").equals(q.getStringOr("file", "")))) l.add(q);
            l.sort(java.util.Comparator.comparing(q -> q.getStringOr("of", "")));
            set = l;
        }));
    }

    @Override public void close() { Hearing.stop(); }

    @Override
    public boolean show(String kind, String id) {
        if (!kind.equals("sound")) return false;
        find.set(id);
        group = "";
        one = id;
        s.top();
        return true;
    }

    private void play(String id) {
        one = id;
        Link.ask("sound.play", Link.args("id", id, "far", far * 64, "wall", wall, "volume", (int) Math.max(1, volume * 200), "pitch", (int) (50 * Math.pow(4, pitch))), d -> {});
    }

    @Override
    public void draw(Ui u, int x, int y, int w, int h) {
        int rw = Math.clamp(w * 2 / 5, 280, 430), lw = w - rw - Ui.GAP, rx = x + lw + Ui.GAP;
        u.card(x, y, lw, h);
        int gw = Math.min(170, lw / 3);
        find.draw(u, p, "sounds:find", "search", x + 12, y + 12, lw - gw - 32, 32);
        u.button("sounds:group", (group.isEmpty() ? "Every sort" : group) + "  ▾", x + lw - gw - 12, y + 12, gw, false, () -> {
            List<String> n = new ArrayList<>(List.of("Every sort"));
            for (String g : groups) n.add(g + "  ·  " + all.stream().filter(q -> q.getStringOr("g", "").equals(g)).count());
            p.menu(x + lw - gw - 12, y + 48, 220, n, group.isEmpty() ? 0 : groups.indexOf(group) + 1, i -> { group = i == 0 ? "" : groups.get(i - 1); s.top(); });
        });
        String want = find.text.toLowerCase(Locale.ROOT).strip().replace(' ', '_');
        List<CompoundTag> l = all.stream().filter(q -> (group.isEmpty() || q.getStringOr("g", "").equals(group)) && (want.isEmpty() || q.getStringOr("i", "").replace('.', '_').contains(want.replace('.', '_')))).toList();
        u.small(l.size() + " sounds. Click one to hear it: only you do.", x + 16, y + 54, Ui.DIM);
        int top = y + 76, room = h - 84, at = u.scroll("sounds:all", s, x, top, lw, room);
        for (CompoundTag q : l) {
            if (at > top - 30 && at < top + room) {
                String id = q.getStringOr("i", "");
                boolean me = id.equals(one), on = id.equals(Hearing.id), o = u.over(x + 8, at, lw - 16, 28);
                if (me || o) u.round(x + 8, at, lw - 16, 28, 8, me ? Ui.CARD2 : 0x40FFFFFF & Ui.LINE);
                u.icon(on ? "sounds" : "play", x + 18, at + 7, 14, on ? Ui.AC : o ? Ui.TX : Ui.DIM);
                String g = q.getStringOr("g", "");
                int tw = group.isEmpty() ? u.width(g, "text", 11) + 16 : 0;
                u.text(u.cut(id, lw - 70 - tw, "text", 13), x + 42, at + 7, on ? Ui.AC : Ui.TX);
                if (tw > 0) u.small(g, x + lw - 4 - tw, at + 8, Ui.DIM);
                u.zone("sound:" + id, x + 8, at, lw - 16, 28, () -> play(id)).wheel = u.named.get("sounds:all").wheel;
            }
            at += 30;
        }
        u.scrolled(s, x, top, lw, room, at);

        int in = u.card(rx, y, rw, 262, "How it's heard"), cx = rx + 100, sw = rw - 190;
        u.text("Distance", rx + 16, in + 4, Ui.DIM);
        double f = u.slider("sounds:far", far, cx, in + 2, sw, Ui.AC, v -> { far = v; again(); });
        u.right(f * 64 < .5 ? "All round" : Math.round(f * 64) + " blocks", rx + rw - 16, in + 4, Ui.TX);
        u.text("Loudness", rx + 16, in + 38, Ui.DIM);
        double a = u.slider("sounds:volume", volume, cx, in + 36, sw, Ui.AC, v -> { volume = v; again(); });
        u.monoRight(Math.max(1, Math.round(a * 200)) + "%", rx + rw - 16, in + 38, Ui.TX);
        u.text("Pitch", rx + 16, in + 72, Ui.DIM);
        double b = u.slider("sounds:pitch", pitch, cx, in + 70, sw, Ui.AC, v -> { pitch = v; again(); });
        u.monoRight(Math.round(50 * Math.pow(4, b)) + "%", rx + rw - 16, in + 72, Ui.TX);
        u.text("Behind a wall", rx + 16, in + 107, Ui.DIM);
        u.toggle("sounds:wall", rx + rw - 50, in + 104, wall, () -> { wall = !wall; again(); });
        int by = in + 142, bw = u.buttonWidth("Stop"), pw = u.buttonWidth("Again");
        u.button("sounds:again", "Again", rx + 16, by, pw, true, () -> { if (!one.isEmpty()) play(one); });
        u.button("sounds:stop", "Stop", rx + 24 + pw, by, bw, false, () -> Link.ask("sound.stop", new CompoundTag(), d -> {}));
        u.button("sounds:place", "A whole place  ▾", rx + 32 + pw + bw, by, Math.min(rw - 48 - pw - bw, 160), false, () -> p.menu(rx + 32 + pw + bw, by + 36, 200, places.stream().map(q -> net.lal.backrooms.panel.Search.words(q)).toList(), -1,
                i -> Link.ask("sound.test", Link.args("place", places.get(i)), d -> p.say(d.getIntOr("n", 0) + " sounds, eight seconds of each. Stop ends it.", Ui.OK))));
        u.small(u.cut(one, rw - 32, "text", 11), rx + 16, by + 42, Ui.DIM);

        int sy = y + 262 + Ui.GAP, sh = h - 262 - Ui.GAP;
        if (sh < 90) return;
        int si = u.card(rx, sy, rw, sh, "Settings for sound"), rh = sy + sh - si - 6;
        int end = rows.draw(u, p, set, p.rank().atLeast(Rank.ADMIN), rx + 16, u.scroll("sounds:settings", low, rx, si, rw, rh), rw - 36, si, si + rh);
        u.scrolled(low, rx, si, rw, rh, end);
    }

    private void again() { if (!Hearing.id.isEmpty()) play(Hearing.id); }
}
