package net.lal.backrooms.panel.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.lal.backrooms.panel.Rank;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** The mod's creatures: put one there, tell one what to do, take them away, keep a kind from turning up. */
final class CreaturesPage extends Page {
    private final Ui.Scroll s = new Ui.Scroll(), side = new Ui.Scroll(), here = new Ui.Scroll();
    private List<CompoundTag> kinds = List.of(), all = List.of();
    private final Map<String, Integer> chosen = new HashMap<>();
    private String kind = "", one = "";
    private int t;

    CreaturesPage() { super("creatures", "Creatures", "creatures", Rank.VIEWER); }

    @Override public void open() { t = 0; tick(); }
    @Override public void tick() { if (t++ % 20 == 0) ask(); }

    @Override
    public boolean show(String k, String id) {
        if (!k.equals("creature")) return false;
        kind = id;
        return true;
    }

    private void ask() {
        Link.ask("creatures", new CompoundTag(), a -> {
            kinds = a.getListOrEmpty("kinds").compoundStream().toList();
            all = a.getListOrEmpty("l").compoundStream().toList();
            if (kind.isEmpty() && !kinds.isEmpty()) kind = kinds.getFirst().getStringOr("id", "");
        }, w -> {});
    }

    private void act(String op, CompoundTag a, String words) { Link.ask(op, a, d -> { if (words != null) p.say(words, Ui.OK); ask(); }); }

    @Override
    public void draw(Ui u, int x, int y, int w, int h) {
        boolean admin = p.rank().atLeast(Rank.ADMIN);
        int lw = Math.clamp(w / 3, 230, 320), at;
        int in = u.card(x, y, lw, h, "Kinds"), room = h - 50 - (admin ? 44 : 0);
        at = u.scroll("creatures:kinds", s, x, in, lw, room);
        for (CompoundTag q : kinds) {
            String id = q.getStringOr("id", "");
            boolean me = id.equals(kind), on = q.getBooleanOr("on", true);
            if (me || u.over(x + 8, at, lw - 16, 32)) u.round(x + 8, at, lw - 16, 32, 8, me ? Ui.CARD2 : 0x40FFFFFF & Ui.LINE);
            u.text(u.cut(q.getStringOr("title", ""), lw - 130, "text", 13), x + 18, at + 9, on ? Ui.TX : Ui.DIM);
            int n = q.getIntOr("n", 0);
            if (n > 0) u.monoRight("" + n, x + lw - 66, at + 10, Ui.AC);
            u.zone("kind:" + id, x + 8, at, lw - 72, 32, () -> { kind = id; side.top(); }).wheel = u.named.get("creatures:kinds").wheel;
            u.toggle("allow:" + id, x + lw - 54, at + 7, on, !admin ? null : () -> act("creature.allow", Link.args("kind", id, "on", !on), q.getStringOr("title", "") + (on ? " won't turn up any more" : " may turn up again")));
            if (u.over(x + lw - 58, at + 3, 42, 26)) u.tip = on ? "May turn up by itself" : "Doesn't turn up by itself";
            at += 34;
        }
        u.scrolled(s, x, in, lw, room, at);
        if (admin) u.button("creatures:clear", "Remove every creature", x + 16, y + h - 42, lw - 32, false, () -> p.sure("Remove every creature?", "All " + all.size() + " that are loaded go, in every level. They can turn up again.", "Remove them all", true, () -> act("creature.clear", new CompoundTag(), "They're gone")));
        CompoundTag k = null;
        for (CompoundTag q : kinds) if (q.getStringOr("id", "").equals(kind)) k = q;
        int rx = x + lw + Ui.GAP, rw = w - lw - Ui.GAP;
        int top = k == null ? 0 : about(u, k, admin, rx, y, rw) + Ui.GAP;
        loaded(u, admin, rx, y + top, rw, h - top);
    }

    private int about(Ui u, CompoundTag k, boolean admin, int x, int y, int w) {
        List<CompoundTag> opts = k.getListOrEmpty("options").compoundStream().toList();
        int h = 98 + opts.size() * 36;
        u.card(x, y, w, h);
        String title = k.getStringOr("title", "");
        u.bold(title, x + 16, y + 14, 16, Ui.TX);
        int n = k.getIntOr("n", 0);
        u.right(n == 0 ? "None about" : n + " about", x + w - 16, y + 17, Ui.DIM);
        int at = y + 46;
        for (CompoundTag o : opts) {
            List<String> c = o.getListOrEmpty("choices").stream().map(Tag::asString).map(q -> q.orElse("")).toList();
            String key = kind + ":" + o.getStringOr("id", "");
            int is = chosen.getOrDefault(key, -1), my = at;
            u.text(o.getStringOr("title", ""), x + 16, at + 8, Ui.DIM);
            u.button("option:" + o.getStringOr("id", ""), is < 0 ? "As it comes" : c.get(is), x + 160, at, Math.min(200, w - 180), false, () -> {
                List<String> l = new java.util.ArrayList<>(List.of("As it comes"));
                l.addAll(c);
                p.menu(x + 160, my + 34, 220, l, is + 1, i -> { if (i == 0) chosen.remove(key); else chosen.put(key, i - 1); });
            });
            at += 36;
        }
        int bx = x + 16;
        if (admin) {
            bx = button(u, "creatures:spawn", "Put one here", bx, at, true, () -> {
                CompoundTag a = Link.args("kind", kind);
                for (CompoundTag o : opts) { Integer i = chosen.get(kind + ":" + o.getStringOr("id", "")); if (i != null) { a.putString("option", o.getStringOr("id", "")); a.putInt("choice", i); } }
                act("creature.spawn", a, title + " in front of you");
            });
            if (n > 0) bx = button(u, "creatures:clearkind", "Remove all " + n, bx, at, false, () -> p.sure("Remove every " + title + "?", "All " + n + " that are loaded go.", "Remove them", true, () -> act("creature.clear", Link.args("kind", kind), "They're gone")));
        }
        int v = chosen.getOrDefault(kind + ":variant", chosen.getOrDefault(kind + ":kind", 0));
        String scene = scene(kind, v);
        if (scene != null) {
            bx = button(u, "creatures:scare", "See its jumpscare", bx, at, false, () -> ScareFilm.play(kind, v, false));
            button(u, "creatures:steps", "Step through it", bx, at, false, () -> ScareFilm.play(kind, v, true));
        }
        return h;
    }

    /** The scene a creature has when it kills you, or null. */
    private static String scene(String kind, int variant) {
        var all = net.lal.backrooms.scare.client.Scares.all();
        return all.containsKey(kind) ? kind : all.containsKey(kind + "." + variant) ? kind + "." + variant : null;
    }

    private static int button(Ui u, String name, String words, int x, int y, boolean first, Runnable go) {
        int n = u.buttonWidth(words);
        u.button(name, words, x, y, n, first, go);
        return x + n + 8;
    }

    private void loaded(Ui u, boolean admin, int x, int y, int w, int h) {
        boolean mod = p.rank().atLeast(Rank.MODERATOR);
        List<CompoundTag> l = all.stream().filter(q -> q.getStringOr("kind", "").equals(kind)).toList(), rest = all.stream().filter(q -> !q.getStringOr("kind", "").equals(kind)).toList();
        List<CompoundTag> both = new java.util.ArrayList<>(l);
        both.addAll(rest);
        int in = u.card(x, y, w, h, "Loaded now"), at = u.scroll("creatures:loaded", here, x, in, w, h - 50);
        if (both.isEmpty()) u.text("There are none near anybody.", x + 16, at + 6, Ui.DIM);
        for (CompoundTag q : both) {
            String id = q.getStringOr("id", ""), say = q.getStringOr("say", ""), name = q.getStringOr("t", "");
            boolean me = id.equals(one), still = q.getBooleanOr("still", false);
            int tall = me && mod ? 78 : 40;
            if (me || u.over(x + 8, at, w - 16, tall)) u.round(x + 8, at, w - 16, tall, 8, me ? Ui.CARD2 : 0x40FFFFFF & Ui.LINE);
            u.dot(x + 24, at + 20, 5, q.getIntOr("ring", 0xFFB9BDC9));
            u.text(u.cut(name, w / 3, "text", 13), x + 38, at + 6, Ui.TX);
            u.small(u.cut(still ? "Stopped" : say, w / 3, "text", 11), x + 38, at + 23, still ? Ui.AC : Ui.DIM);
            u.right(u.cut(q.getStringOr("where", ""), w / 3, "text", 13), x + w - 20, at + 6, Ui.DIM);
            u.monoRight((int) q.getDoubleOr("x", 0) + ", " + (int) q.getDoubleOr("y", 0) + ", " + (int) q.getDoubleOr("z", 0), x + w - 20, at + 23, Ui.DIM);
            u.zone("loaded:" + id, x + 8, at, w - 16, 40, () -> one = me ? "" : id).wheel = u.named.get("creatures:loaded").wheel;
            if (me && mod) {
                CompoundTag a = Link.args("id", id);
                int bx = x + 38, b = at + 42;
                bx = button(u, "one:goto", "Go to it", bx, b, false, () -> act("creature.goto", a, "Off you go"));
                bx = button(u, "one:away", "Send away", bx, b, false, () -> act("creature.away", a, name + " sent away"));
                if (admin) {
                    bx = button(u, "one:still", still ? "Let go" : "Stop", bx, b, still, () -> act("creature.still", Link.args("id", id, "on", !still), null));
                    bx = button(u, "one:remove", "Remove", bx, b, false, () -> act("creature.remove", a, name + " removed"));
                    List<CompoundTag> o = List.of();
                    for (CompoundTag k : kinds) if (k.getStringOr("id", "").equals(q.getStringOr("kind", ""))) o = k.getListOrEmpty("options").compoundStream().toList();
                    for (CompoundTag v : o) {
                        List<String> c = v.getListOrEmpty("choices").stream().map(Tag::asString).map(z -> z.orElse("")).toList();
                        int mx = bx;
                        bx = button(u, "one:" + v.getStringOr("id", ""), v.getStringOr("title", "") + "…", bx, b, false, () -> p.menu(mx, b + 34, 220, c, -1, i -> act("creature.be", Link.args("id", id, "option", v.getStringOr("id", ""), "choice", i), c.get(i))));
                    }
                }
            }
            at += tall + 4;
        }
        u.scrolled(here, x, in, w, h - 50, at);
    }
}
