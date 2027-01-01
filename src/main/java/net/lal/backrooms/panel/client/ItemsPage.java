package net.lal.backrooms.panel.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.panel.Rank;
import net.lal.backrooms.rdd.Rdd;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Everything there is to have: click to take one, shift-click to give it to somebody; papers to read, tapes to play, kits. */
final class ItemsPage extends Page {
    private static final String[][] KINDS = {{"", "Everything"}, {"block", "Blocks"}, {"item", "Items"}, {"paper", "Papers"}, {"tape", "Tapes"}, {"kit", "Kits"}};
    private static final int CELL = 44;
    private final Ui.Scroll s = new Ui.Scroll(), text = new Ui.Scroll();
    private final Field find = new Field("Find something…", s::top), name = new Field("A name for it", () -> {});
    private List<CompoundTag> all = List.of(), kits = List.of();
    private final Map<String, ItemStack> icons = new HashMap<>();
    private String kind = "", group = "";
    private CompoundTag one, paper;
    private int page;
    private double many;
    private boolean playing;

    ItemsPage() { super("items", "Items", "items", Rank.MODERATOR); }

    @Override
    public void open() {
        Link.ask("items", new CompoundTag(), d -> { all = d.getListOrEmpty("items").compoundStream().toList(); if (wanted != null) { pick(wanted[0], wanted[1]); wanted = null; } });
        kits();
    }

    private void kits() { Link.ask("kits", new CompoundTag(), d -> kits = d.getListOrEmpty("kits").compoundStream().toList(), e -> {}); }

    private String[] wanted;

    @Override
    public boolean show(String kind, String id) {
        if (!List.of("item", "block", "paper", "tape").contains(kind)) return false;
        if (all.isEmpty()) wanted = new String[]{kind, id}; else pick(kind, id);
        return true;
    }

    private void pick(String k, String id) {
        for (CompoundTag q : all) if (q.getStringOr("i", "").equals(id) && (q.getStringOr("k", "").equals(k) || k.equals("item") && q.getStringOr("k", "").equals("block"))) { choose(q); kind = q.getStringOr("k", ""); group = ""; find.set(q.getStringOr("t", "")); s.top(); }
    }

    private void choose(CompoundTag q) {
        one = q;
        page = 0;
        paper = null;
        text.top();
        if (q.getStringOr("k", "").equals("paper")) Link.ask("paper", Link.args("id", q.getStringOr("i", "")), d -> { if (one == q) paper = d; });
    }

    private ItemStack icon(CompoundTag q) {
        String k = q.getStringOr("k", ""), id = q.getStringOr("i", "");
        return icons.computeIfAbsent(k + ":" + id, z -> k.equals("paper") ? Rdd.document(Integer.parseInt(id)) : k.equals("tape") ? new ItemStack(net.lal.backrooms.cassette.Cassettes.CASSETTE)
                : new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, id))));
    }

    private void give(CompoundTag q, int n, String player, String who) {
        CompoundTag a = Link.args("kind", q.getStringOr("k", ""), "id", q.getStringOr("i", ""), "n", n);
        if (player != null) a.putString("player", player);
        Link.ask("item.give", a, d -> p.say((n > 1 ? n + " x " : "") + q.getStringOr("t", "") + (player == null ? ": yours" : ": given to " + who), Ui.OK));
    }

    private void whom(java.util.function.BiConsumer<String, String> then) {
        Link.ask("map.players", new CompoundTag(), d -> {
            List<CompoundTag> l = d.getListOrEmpty("players").compoundStream().toList();
            p.menu((int) p.u.mx, (int) p.u.my, 280, l.stream().map(q -> q.getStringOr("name", "") + "  ·  " + q.getStringOr("title", "")).toList(), -1, i -> then.accept(l.get(i).getStringOr("id", ""), l.get(i).getStringOr("name", "")));
        });
    }

    @Override public void close() { if (playing) Link.ask("tape.stop", new CompoundTag(), d -> {}, e -> {}); playing = false; }

    @Override
    public void draw(Ui u, int x, int y, int w, int h) {
        int rw = Math.clamp(w / 3, 260, 380), lw = w - rw - Ui.GAP, rx = x + lw + Ui.GAP;
        u.card(x, y, lw, h);
        int right = x + lw - 14;
        for (int i = KINDS.length - 1; i >= 0; i--) { String k = KINDS[i][0]; right = u.chip("items:" + (k.isEmpty() ? "all" : k), KINDS[i][1], right, y + 13, kind.equals(k), () -> { kind = k; group = ""; s.top(); }) - 6; }
        if (kind.equals("kit")) { kitsIn(u, x, y + 48, lw, h - 48); side(u, rx, y, rw, h); return; }
        int gw = Math.min(210, lw / 3);
        find.draw(u, p, "items:find", "search", x + 12, y + 46, lw - gw - 32, 32);
        List<CompoundTag> some = all.stream().filter(q -> kind.isEmpty() || q.getStringOr("k", "").equals(kind)).toList();
        u.button("items:group", (group.isEmpty() ? "From anywhere" : group) + "  ▾", x + lw - gw - 12, y + 46, gw, false, () -> {
            List<String> n = new ArrayList<>(List.of("From anywhere"));
            some.stream().map(q -> q.getStringOr("g", "")).distinct().sorted().forEach(n::add);
            p.menu(x + lw - gw - 12, y + 82, 260, n, group.isEmpty() ? 0 : n.indexOf(group), i -> { group = i == 0 ? "" : n.get(i); s.top(); });
        });
        String want = find.text.toLowerCase(Locale.ROOT).strip();
        List<CompoundTag> l = some.stream().filter(q -> (group.isEmpty() || q.getStringOr("g", "").equals(group)) && (want.isEmpty() || q.getStringOr("t", "").toLowerCase(Locale.ROOT).contains(want) || q.getStringOr("i", "").contains(want.replace(' ', '_')))).toList();
        u.small(l.size() + ". Click to take one, shift-click to give it to somebody. Papers and tapes open at the side.", x + 16, y + 86, Ui.DIM);
        int top = y + 106, room = h - 114, at = u.scroll("items:all", s, x, top, lw, room);
        if (kind.equals("paper") || kind.equals("tape")) {
            for (CompoundTag q : l) {
                if (at > top - 34 && at < top + room) {
                    boolean me = q == one;
                    if (me || u.over(x + 8, at, lw - 16, 32)) u.round(x + 8, at, lw - 16, 32, 8, me ? Ui.CARD2 : 0x40FFFFFF & Ui.LINE);
                    u.item(icon(q), x + 16, at + 6, 20);
                    String g = q.getStringOr("g", "");
                    int tw = Math.min(lw / 3, u.width(g, "text", 11));
                    u.text(u.cut(q.getStringOr("t", ""), lw - 80 - tw, "text", 13), x + 46, at + 9, Ui.TX);
                    u.small(u.cut(g, tw + 2, "text", 11), x + lw - 20 - tw, at + 10, Ui.DIM);
                    zone(u, q, x + 8, at, lw - 16, 32);
                }
                at += 34;
            }
        } else {
            int cols = Math.max(1, (lw - 24) / CELL), left = x + 12 + (lw - 24 - cols * CELL) / 2;
            for (int i = 0; i < l.size(); i++) {
                int cx = left + i % cols * CELL, cy = at + i / cols * CELL;
                if (cy < top - CELL || cy > top + room) continue;
                CompoundTag q = l.get(i);
                boolean o = u.over(cx, cy, CELL - 4, CELL - 4);
                u.edged(cx, cy, CELL - 4, CELL - 4, 8, q == one ? Ui.CARD2 : Ui.BG, q == one ? Ui.AC : o ? Ui.DIM : Ui.LINE);
                u.item(icon(q), cx + 6, cy + 6, 28);
                if (o && u.over(x, top, lw, room)) u.tip = q.getStringOr("t", "") + "  ·  " + q.getStringOr("g", "");
                zone(u, q, cx, cy, CELL - 4, CELL - 4);
            }
            at += Math.ceilDiv(l.size(), cols) * CELL;
        }
        u.scrolled(s, x, top, lw, room, at);
        side(u, rx, y, rw, h);
    }

    private void zone(Ui u, CompoundTag q, int x, int y, int w, int h) {
        String k = q.getStringOr("k", "");
        u.zone("item:" + k + ":" + q.getStringOr("i", ""), x, y, w, h, () -> {
            if (Minecraft.getInstance().hasShiftDown()) { choose(q); whom((id, n) -> give(q, 1, id, n)); return; }
            choose(q);
            if (!k.equals("paper") && !k.equals("tape")) give(q, 1, null, null);
        }).wheel = u.named.get("items:all").wheel;
    }

    private void side(Ui u, int x, int y, int w, int h) {
        u.card(x, y, w, h);
        if (one == null) { u.wrap("Pick something to see more of it.", x + 16, y + 18, w - 32, "text", 13, Ui.DIM, 2); return; }
        String k = one.getStringOr("k", ""), t = one.getStringOr("t", "");
        u.edged(x + 16, y + 16, 60, 60, 10, Ui.BG, Ui.LINE);
        u.item(icon(one), x + 22, y + 22, 48);
        u.wrap(t, x + 90, y + 18, w - 106, "bold", 14, Ui.TX, 2);
        u.small(u.cut(one.getStringOr("g", ""), w - 106, "text", 11), x + 90, y + 58, Ui.DIM);
        int at = y + 92, most = Math.max(1, icon(one).getMaxStackSize());
        int n = 1;
        if (most > 1) {
            u.text("How many", x + 16, at + 2, Ui.DIM);
            n = 1 + (int) Math.round(u.slider("items:many", many, x + 100, at, w - 160, Ui.AC, v -> many = v) * (most - 1));
            u.monoRight("" + n, x + w - 16, at + 2, Ui.TX);
            at += 32;
        }
        int m = n, bw = u.buttonWidth("Take"), gw = u.buttonWidth("Give to…"), bx = x + 16;
        u.button("items:take", "Take", bx, at, bw, true, () -> give(one, m, null, null));
        u.button("items:give", "Give to…", bx + bw + 8, at, gw, false, () -> { CompoundTag q = one; whom((id, who) -> give(q, m, id, who)); });
        if (k.equals("tape")) {
            int pw = u.buttonWidth(playing ? "Stop" : "Play");
            u.button("items:play", playing ? "Stop" : "Play", bx + bw + gw + 16, at, pw, false, () -> {
                if (playing) Link.ask("tape.stop", new CompoundTag(), d -> playing = false); else Link.ask("tape.play", Link.args("id", one.getStringOr("i", "")), d -> playing = true);
            });
        }
        at += 48;
        if (!k.equals("paper")) { u.small(u.cut(k.equals("tape") ? "Only you hear it here." : "backrooms:" + one.getStringOr("i", ""), w - 32, "text", 11), x + 16, at, Ui.DIM); return; }
        if (paper == null) { u.text("…", x + 16, at, Ui.DIM); return; }
        List<String> pages = paper.getListOrEmpty("pages").stream().map(Tag::asString).map(q -> q.orElse("")).toList();
        if (pages.isEmpty()) return;
        page = Math.clamp(page, 0, pages.size() - 1);
        int foot = pages.size() > 1 ? 44 : 8, room = y + h - at - foot;
        u.rect(x + 16, at - 8, w - 32, 1, Ui.LINE);
        int py = u.scroll("items:paper", text, x, at, w, room);
        for (String line : pages.get(page).split("\n", -1)) py = line.isEmpty() ? py + 12 : u.wrap(line, x + 16, py, w - 36, "text", 13, Ui.TX, 200) + 2;
        u.scrolled(text, x, at, w, room, py);
        if (pages.size() > 1) {
            int fy = y + h - 40;
            u.button("items:back", "Back", x + 16, fy, u.buttonWidth("Back"), false, () -> { page = Math.max(0, page - 1); text.top(); });
            u.middle("Page " + (page + 1) + " of " + pages.size(), x + w / 2, fy + 8, "text", 13, Ui.DIM);
            u.button("items:next", "Next", x + w - 16 - u.buttonWidth("Next"), fy, u.buttonWidth("Next"), false, () -> { page = Math.min(pages.size() - 1, page + 1); text.top(); });
        }
    }

    private void kitsIn(Ui u, int x, int y, int w, int h) {
        boolean admin = p.rank().atLeast(Rank.ADMIN);
        int foot = admin ? 52 : 0, at = u.scroll("kits:all", s, x, y, w, h - foot);
        for (CompoundTag q : kits) {
            String n = q.getStringOr("name", "");
            List<CompoundTag> in = q.getListOrEmpty("items").compoundStream().toList();
            int cols = Math.max(1, (w - 52) / 40), ih = Math.ceilDiv(in.size(), cols) * 40;
            u.edged(x + 12, at, w - 24, 56 + ih, 10, Ui.BG, Ui.LINE);
            u.bold(net.lal.backrooms.panel.Search.words(n), x + 26, at + 15, 14, Ui.TX);
            int right = x + w - 24;
            int tw = u.buttonWidth("Take"), gw = u.buttonWidth("Give to…");
            u.button("kit:" + n, "Take", right - tw, at + 7, tw, true, () -> Link.ask("kit.give", Link.args("name", n), d -> p.say("The kit's yours", Ui.OK)));
            u.button("kit:" + n + ":give", "Give to…", right - tw - gw - 8, at + 7, gw, false, () -> whom((id, who) -> Link.ask("kit.give", Link.args("name", n, "player", id), d -> p.say("Given to " + who, Ui.OK))));
            if (admin && q.getBooleanOr("own", false)) {
                int fw = u.buttonWidth("Forget…");
                u.button("kit:" + n + ":forget", "Forget…", right - tw - gw - fw - 16, at + 7, fw, false, () -> p.sure("Forget the kit " + n + "?", "What people have been given stays theirs.", "Forget it", true, () -> Link.ask("kit.delete", Link.args("name", n), d -> kits())));
            }
            for (int i = 0; i < in.size(); i++) {
                CompoundTag t = in.get(i);
                int ix = x + 26 + i % cols * 40, iy = at + 48 + i / cols * 40, c = t.getIntOr("n", 1);
                ItemStack st = icons.computeIfAbsent(t.getStringOr("id", ""), z -> new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(z))));
                u.item(st, ix, iy, 28);
                if (c > 1) u.monoRight("" + c, ix + 34, iy + 18, Ui.TX);
                if (u.over(ix, iy, 34, 34)) u.tip = (c > 1 ? c + " x " : "") + t.getStringOr("title", "");
            }
            at += 66 + ih;
        }
        u.scrolled(s, x, y, w, h - foot, at);
        if (admin) {
            int bw = u.buttonWidth("Keep what you're carrying"), nw = Math.min(260, w - bw - 44);
            name.draw(u, p, "kit:name", null, x + 14, y + h - 44, nw, 32);
            u.button("kit:save", "Keep what you're carrying", x + 22 + nw, y + h - 44, bw, false, () -> Link.ask("kit.save", Link.args("name", name.text), d -> { p.say("Kept", Ui.OK); name.set(""); kits(); }));
        }
    }
}
