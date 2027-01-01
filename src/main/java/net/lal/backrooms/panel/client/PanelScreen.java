package net.lal.backrooms.panel.client;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.lal.backrooms.panel.Rank;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/** "Backrooms Control": the bar down the side, the top with its search, the tab that's open, and the cards that come up in front. */
public final class PanelScreen extends Screen {
    /** The tab it was last left on, and what it knew: so it opens where it was. */
    private static String last = "overview";
    private static CompoundTag hello = new CompoundTag();

    private record Said(String text, int colour, long until) {}

    /** Something that must be said yes to first. */
    private record Sure(String title, String what, String yes, boolean bad, Runnable go) {}

    /** A list that's dropped down: where, what's in it, which is chosen. */
    private record Menu(int x, int y, int w, List<String> names, int on, java.util.function.IntConsumer go, Ui.Scroll s) {}

    public final Ui u = new Ui();
    public final List<Page> pages = new ArrayList<>();
    private Page page;
    Field typing;
    private final Field search = new Field("Search players, places, creatures, papers, settings…", this::look);
    private List<CompoundTag> hits = List.of();
    private int hit, asked;
    private final List<Said> said = new ArrayList<>();
    private Sure sure;
    private Menu menu;
    private Ui.Zone held;
    private boolean ready;

    public PanelScreen() {
        super(Component.translatable("panel.backrooms.title"));
        for (var f : PanelClient.PAGES) { Page q = f.get(); q.p = this; pages.add(q); }
        page = named(last) != null ? named(last) : pages.getFirst();
        Link.ask("hello", new CompoundTag(), d -> { hello = d; ready = true; if (!allowed(page)) page = pages.getFirst(); page.open(); }, why -> { onClose(); PanelClient.tell(why); });
    }

    public static PanelScreen now() { return Minecraft.getInstance().gui.screen() instanceof PanelScreen s ? s : null; }

    /** Something didn't work: said in the corner. */
    static void trouble(String why) { PanelScreen s = now(); if (s != null) s.say(why, Ui.BAD); }

    public Rank rank() { return Rank.valueOf(hello.getStringOr("rank", "NONE")); }
    public boolean secrets() { return hello.getBooleanOr("secrets", false); }
    private boolean allowed(Page q) { return rank().atLeast(q.rank); }
    public Page named(String id) { for (Page q : pages) if (q.id.equals(id)) return q; return null; }
    public Page page() { return page; }

    public void say(String text, int colour) { said.add(new Said(text, colour, System.currentTimeMillis() + 4500)); while (said.size() > 4) said.removeFirst(); }

    /** Asks first: a card that says exactly what will happen. */
    public void sure(String title, String what, String yes, boolean bad, Runnable go) { sure = new Sure(title, what, yes, bad, go); }

    public void menu(int x, int y, int w, List<String> names, int on, java.util.function.IntConsumer go) { menu = new Menu(x, y, w, names, on, go, new Ui.Scroll()); }

    public void turn(String id) {
        Page q = named(id);
        if (q == null || q == page || !allowed(q)) return;
        page.close();
        page = q;
        last = id;
        typing = null;
        menu = null;
        page.open();
    }

    // ---------------------------------------------------------------- the search

    private void look() {
        int me = ++asked;
        hit = 0;
        if (search.text.isBlank()) { hits = List.of(); return; }
        Link.ask("search", Link.args("text", search.text), d -> { if (me == asked) hits = d.getListOrEmpty("hits").compoundStream().toList(); }, why -> {});
    }

    private void pick(CompoundTag h) {
        String kind = h.getStringOr("kind", ""), id = h.getStringOr("id", "");
        typing = null;
        search.set("");
        hits = List.of();
        asked++;
        for (Page q : pages) if (allowed(q) && q.show(kind, id)) { turn(q.id); return; }
        say(h.getStringOr("title", "") + ": " + h.getStringOr("more", ""), Ui.AC);
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float pt) { g.fill(0, 0, width, height, Ui.BG); }

    @Override
    public void tick() { if (ready) page.tick(); }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        u.begin(g);
        boolean dropped = typing == search && !search.text.isBlank();
        u.behind = sure != null || menu != null;
        int side = 84, x = side + 22, top = 70;
        side(side);
        top(x, dropped);
        if (ready) {
            boolean b = u.behind;
            if (dropped && overHits(x)) u.behind = true;
            page.draw(u, x, top, u.w - x - 22, u.h - top - 20);
            u.behind = b;
        }
        if (dropped) { g.nextStratum(); hits(x); }
        if (menu != null) { g.nextStratum(); u.behind = false; drawMenu(); }
        if (sure != null) { g.nextStratum(); u.behind = false; drawSure(); }
        g.nextStratum();
        saidSo();
        if (u.tip != null) tip();
        u.end();
    }

    private void side(int w) {
        u.rect(w, 0, 1, u.h, Ui.LINE);
        int n = 0;
        for (Page q : pages) if (!ready || allowed(q)) n++;
        int step = Math.clamp((u.h - 90) / Math.max(1, n), 40, 62), y = 14, tall = Math.min(54, step - 4);
        for (Page q : pages) {
            if (ready && !allowed(q)) continue;
            boolean on = q == page, o = u.over(12, y, w - 24, tall);
            if (on || o) u.round(12, y, w - 24, tall, 12, on ? Ui.AC : Ui.CARD);
            int c = on ? Ui.INK : o ? Ui.TX : Ui.DIM;
            u.icon(q.icon, w / 2 - 9, y + (tall >= 50 ? 8 : 4), 18, c);
            u.middle(q.title, w / 2, y + tall - 18, "text", 11, c);
            u.zone("tab:" + q.id, 12, y, w - 24, tall, () -> turn(q.id));
            y += step;
        }
        int cy = u.h - 62;
        boolean o = u.over(12, cy, w - 24, 50);
        if (o) u.round(12, cy, w - 24, 50, 12, Ui.CARD);
        u.icon("leave", w / 2 - 9, cy + 7, 18, Ui.BAD);
        u.middle("Close", w / 2, cy + 32, "text", 11, Ui.BAD);
        u.zone("close", 12, cy, w - 24, 50, this::onClose);
    }

    private int searchWidth(int x) { return Math.clamp((u.w - x) * 38 / 100, 220, 520); }
    private String pill() { return switch (rank()) { case ADMIN -> "Operator"; case MODERATOR -> "Moderator"; case VIEWER -> "Viewer"; default -> "…"; }; }
    private int searchLeft(int x) { return u.w - 22 - (u.width(pill(), "text", 13) + 42) - 12 - searchWidth(x); }

    private void top(int x, boolean dropped) {
        u.bold("Backrooms Control", x, 22, 24, Ui.TX);
        String who = pill();
        int w = u.width(who, "text", 13) + 42, px = u.w - 22 - w;
        u.edged(px, 20, w, 32, 16, Ui.BG, Ui.LINE);
        u.dot(px + 18, 36, 5, rank() == Rank.VIEWER ? Ui.BLUE : Ui.OK);
        u.text(who, px + 29, 29, Ui.TX);
        search.draw(u, this, "search", "search", searchLeft(x), 18, searchWidth(x), 36);
    }

    private boolean overHits(int x) { return u.over(searchLeft(x), 58, searchWidth(x), Math.max(1, hits.size()) * 40 + 12); }

    private static String iconOf(String kind) {
        return switch (kind) {
            case "player" -> "players"; case "creature" -> "creatures"; case "item" -> "items"; case "paper" -> "paper"; case "sound" -> "sounds"; case "setting", "preset" -> "settings";
            case "event" -> "events"; case "level" -> "graph"; case "tape" -> "tape"; default -> "place";
        };
    }

    private void hits(int x) {
        int sx = searchLeft(x), w = searchWidth(x), most = Math.max(1, (u.h - 90) / 40), n = Math.min(most, hits.size());
        u.edged(sx, 58, w, Math.max(1, n) * 40 + 12, 12, Ui.CARD2, Ui.LINE);
        u.zone("hits", sx, 58, w, Math.max(1, n) * 40 + 12, () -> {});
        if (n == 0) u.text("Nothing found", sx + 16, 77, Ui.DIM);
        for (int i = 0; i < n; i++) {
            CompoundTag h = hits.get(i);
            int y = 64 + i * 40;
            if (u.over(sx + 6, y, w - 12, 40)) hit = i;
            if (hit == i) u.round(sx + 6, y, w - 12, 40, 9, Ui.LINE);
            u.icon(iconOf(h.getStringOr("kind", "")), sx + 16, y + 12, 16, hit == i ? Ui.AC : Ui.DIM);
            u.text(u.cut(h.getStringOr("title", ""), w - 62, "text", 13), sx + 44, y + 6, Ui.TX);
            u.small(u.cut(h.getStringOr("more", ""), w - 62, "text", 11), sx + 44, y + 22, Ui.DIM);
            u.zone("hit:" + i, sx + 6, y, w - 12, 40, () -> pick(h));
        }
    }

    private void drawMenu() {
        Menu m = menu;
        int h = Math.min(m.names.size() * 28 + 10, u.h - 40), x = Math.clamp(m.x, 8, Math.max(8, u.w - m.w - 8)), y = Math.clamp(m.y, 8, Math.max(8, u.h - h - 8));
        u.zone("menu:away", 0, 0, u.w, u.h, (a, b, n) -> menu = null);
        u.edged(x, y, m.w, h, 11, Ui.CARD2, Ui.LINE);
        int at = u.scroll("menu", m.s, x + 5, y + 5, m.w - 10, h - 10), from = at;
        for (int i = 0; i < m.names.size(); i++) {
            int n = i;
            boolean o = u.over(x + 5, at, m.w - 10, 28);
            if (o) u.round(x + 5, at, m.w - 10, 28, 8, Ui.LINE);
            u.text(u.cut(m.names.get(i), m.w - 40, "text", 13), x + 15, at + 7, i == m.on ? Ui.AC : Ui.TX);
            u.zone("menu:" + i, x + 5, at, m.w - 10, 28, () -> { menu = null; m.go.accept(n); });
            at += 28;
        }
        u.scrolled(m.s, x + 5, y + 5, m.w - 10, h - 10, at);
    }

    private void drawSure() {
        Sure s = sure;
        u.zones.clear();
        u.rect(0, 0, u.w, u.h, 0xB0000000);
        int w = Math.min(420, u.w - 40);
        List<String> lines = u.lines(s.what, w - 44, "text", 13, 12);
        int h = 124 + lines.size() * 18, x = (u.w - w) / 2, y = (u.h - h) / 2;
        u.zone("sure:away", 0, 0, u.w, u.h, () -> sure = null);
        u.edged(x, y, w, h, 14, Ui.CARD, Ui.LINE);
        u.zone("sure:card", x, y, w, h, () -> {});
        u.bold(s.title, x + 22, y + 20, 16, Ui.TX);
        int ty = y + 50;
        for (String l : lines) { u.text(l, x + 22, ty, Ui.TX); ty += 18; }
        int by = y + h - 48, yw = u.buttonWidth(s.yes);
        int c = s.bad ? Ui.BAD : Ui.AC;
        u.round(x + w - 22 - yw, by, yw, 30, 9, c);
        u.middle(s.yes, x + w - 22 - yw / 2, by + 8, "text", 13, Ui.INK);
        u.zone("sure:yes", x + w - 22 - yw, by, yw, 30, () -> { sure = null; s.go.run(); });
        u.button("sure:no", "Cancel", x + w - 32 - yw - u.buttonWidth("Cancel"), by, u.buttonWidth("Cancel"), false, () -> sure = null);
    }

    private void saidSo() {
        long now = System.currentTimeMillis();
        said.removeIf(s -> s.until < now);
        int y = u.h - 24;
        for (Said s : said.reversed()) {
            int w = Math.min(u.width(s.text, "text", 13) + 44, u.w - 140);
            y -= 38;
            u.edged(u.w - 24 - w, y, w, 32, 10, Ui.CARD2, Ui.LINE);
            u.dot(u.w - 24 - w + 16, y + 16, 4, s.colour);
            u.text(u.cut(s.text, w - 40, "text", 13), u.w - 24 - w + 28, y + 9, Ui.TX);
        }
    }

    private void tip() {
        List<String> l = u.lines(u.tip, 280, "text", 11, 6);
        int w = 0;
        for (String s : l) w = Math.max(w, u.width(s, "text", 11));
        int x = (int) Math.min(u.mx + 14, u.w - w - 26), y = (int) Math.min(u.my + 16, u.h - l.size() * 16 - 18);
        u.edged(x, y, w + 18, l.size() * 16 + 10, 7, Ui.CARD2, Ui.LINE);
        for (String s : l) { u.small(s, x + 9, y + 7, Ui.TX); y += 16; }
    }

    // ---------------------------------------------------------------- hands

    private double ux(double x) { return x * u.w / Math.max(1, width); }
    private double uy(double y) { return y * u.h / Math.max(1, height); }

    private Ui.Zone at(double x, double y, java.util.function.Predicate<Ui.Zone> want) {
        for (int i = u.zones.size() - 1; i >= 0; i--) { Ui.Zone z = u.zones.get(i); if (z.has(x, y) && want.test(z)) return z; }
        return null;
    }

    /** 0 left, 1 right, 2 middle, whatever the game numbers them. */
    private static int button(MouseButtonEvent e) { return e.button() == InputConstants.MOUSE_BUTTON_LEFT ? 0 : e.button() == InputConstants.MOUSE_BUTTON_RIGHT ? 1 : 2; }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        double x = ux(e.x()), y = uy(e.y());
        Ui.Zone z = at(x, y, q -> true);
        if (typing != null && (z == null || !z.name.startsWith("hit"))) typing = null;
        held = z;
        if (z != null) z.click.at(x, y, button(e));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) { held = null; u.release(); page.letGo(); return true; }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (held != null && held.drag != null) held.drag.at(ux(dx), uy(dy), button(e));
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        Ui.Zone z = at(ux(x), uy(y), q -> q.wheel != null || q.name.equals("menu:away") || q.name.startsWith("sure"));
        if (z != null && z.wheel != null) z.wheel.accept(sy);
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent e) { return typing != null && typing.typed(e); }

    @Override
    public boolean keyPressed(KeyEvent e) {
        int key = e.key();
        boolean ctrl = e.hasControlDownWithQuirk();
        if (key == InputConstants.KEY_ESCAPE) {
            if (sure != null) sure = null;
            else if (menu != null) menu = null;
            else if (typing != null) typing = null;
            else onClose();
            return true;
        }
        if (sure != null) return true;
        if (typing == search && !hits.isEmpty()) {
            if (key == InputConstants.KEY_DOWN) { hit = Math.min(hits.size() - 1, hit + 1); return true; }
            if (key == InputConstants.KEY_UP) { hit = Math.max(0, hit - 1); return true; }
            if (key == InputConstants.KEY_RETURN || key == InputConstants.KEY_NUMPADENTER) { pick(hits.get(Math.min(hit, hits.size() - 1))); return true; }
        }
        if (ctrl && key == InputConstants.KEY_F) { typing = search; return true; }
        if (ctrl && (key == InputConstants.KEY_EQUALS || key == InputConstants.KEY_MINUS)) { Ui.bigger = Math.clamp(Ui.bigger + (key == InputConstants.KEY_MINUS ? -1 : 1), -3, 3); return true; }
        if (typing != null && typing.key(e)) return true;
        if (PanelClient.KEY.matches(e)) { onClose(); return true; }
        if (page.key(key)) return true;
        return super.keyPressed(e);
    }

    @Override
    public void removed() {
        page.close();
        if (Link.here()) Link.ask("bye", new CompoundTag(), null, w -> {});
    }

    // ---------------------------------------------------------------- for tests

    /** Where a named place is, in GUI units (tests click there with the real mouse). */
    public int[] where(String name) {
        Ui.Zone z = u.named.get(name);
        return z == null ? null : new int[]{(int) ((z.x + z.w / 2.0) * width / u.w), (int) ((z.y + z.h / 2.0) * height / u.h)};
    }

    public java.util.Set<String> names() { return u.named.keySet(); }
}
