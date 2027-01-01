package net.lal.backrooms.gate.client;

import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;

/** Tier 2: a beige 1990s desktop: grey windows, sliders, buttons that go in when you press them. */
final class Desktop extends GateScreen {
    static final int GREY = 0xFFC6C4BC, LIGHT = 0xFFF4F2EA, DARK = 0xFF7A786F, INK = 0xFF1A1A1C, TITLE = 0xFF1C2E7E, TEAL = 0xFF1A686C;

    Desktop(CompoundTag d) { super(d); }

    private static void raised(GuiGraphicsExtractor g, int x, int y, int w, int h, boolean in) {
        g.fill(x, y, x + w, y + h, GREY);
        g.fill(x, y, x + w, y + 1, in ? DARK : LIGHT);
        g.fill(x, y, x + 1, y + h, in ? DARK : LIGHT);
        g.fill(x, y + h - 1, x + w, y + h, in ? LIGHT : DARK);
        g.fill(x + w - 1, y, x + w, y + h, in ? LIGHT : DARK);
    }

    private void window(GuiGraphicsExtractor g, int x, int y, int w, int h, String t) {
        g.fill(x + 3, y + 3, x + w + 3, y + h + 3, 0x50000000);
        raised(g, x, y, w, h, false);
        g.fill(x + 3, y + 3, x + w - 3, y + 14, TITLE);
        text(g, t, x + 7, y + 5, 0xFFFFFFFF);
    }

    private void button(GuiGraphicsExtractor g, String name, String t, int x, int y, int w, int h, boolean can, double mx, double my, Runnable go) {
        zone(name, x, y, w, h, can ? go : () -> {});
        boolean o = can && over(name, mx, my);
        raised(g, x, y, w, h, o && minecraft.mouseHandler.isLeftPressed());
        if (o) g.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0x28FFFFFF);
        middle(g, cut(t, w - 4), x + w / 2, y + (h - 8) / 2, can ? INK : 0xFF9A988F);
    }

    @Override
    void page(GuiGraphicsExtractor g, double mx, double my, float pt) {
        g.fill(0, 0, W, H, 0xFFB8AE92);
        g.fill(0, 0, W, 2, 0xFFDCD4BC);
        g.fill(0, H - 3, W, H, 0xFF8E866E);
        g.fill(8, 7, W - 8, H - 10, 0xFF3A3830);
        g.fill(10, 9, W - 10, H - 12, TEAL);
        g.fill(W - 26, H - 8, W - 16, H - 5, 0xFF76F05A);
        // the machine
        window(g, 16, 14, 238, 160, tr("title"));
        int y = 34;
        for (int n = 0; n < 4; n++, y += 22) {
            final int q = n;
            text(g, tr("needle." + NEEDLE[n]), 24, y + 1, picked == n ? TITLE : INK);
            int x = 86, w = 112;
            raised(g, x, y + 2, w, 7, true);
            if (live()) {
                int a = (int) Math.max(0, (band(n) - half()) * (w - 2) / 100), b = (int) Math.min(w - 2, (band(n) + half()) * (w - 2) / 100);
                g.fill(x + 1 + a, y + 3, x + 1 + b, y + 8, 0xFF58B45A);
                int p = x + 1 + (int) (at(n) * (w - 8) / 100);
                raised(g, p, y - 1, 7, 13, false);
                g.fill(p + 3, y + 1, p + 4, y + 9, good(n) ? 0xFF2A7A2E : 0xFFC02A1E);
            }
            button(g, "down" + n, "-", 204, y - 1, 18, 13, live(), mx, my, () -> push(q, false));
            button(g, "up" + n, "+", 225, y - 1, 18, 13, live(), mx, my, () -> push(q, true));
        }
        text(g, tr("strain"), 24, y + 1, INK);
        raised(g, 86, y, 157, 10, true);
        for (int i = 0; i < 15 * strain() / 100; i++) g.fill(88 + i * 10, y + 2, 96 + i * 10, y + 8, i >= 12 ? 0xFFC02A1E : i >= 7 ? 0xFFD89A1E : TITLE);
        y += 16;
        String m = mainKey();
        button(g, m.isEmpty() ? "main" : m, m.isEmpty() ? state() : tr("cmd." + (wild() && m.equals("close") ? "seal" : m)), 24, y, 104, 18, !m.isEmpty(), mx, my, () -> ask(m, 0));
        button(g, "off", tr("cmd.off"), 134, y, 109, 18, live(), mx, my, () -> ask("off", 0));
        // where to, for how long
        window(g, 260, 14, 124, 82, tr("desk.where"));
        List<String> l = list("dests");
        int i = l.indexOf(d.getStringOr("dest", ""));
        raised(g, 266, 33, 96, 14, true);
        g.fill(267, 34, 361, 46, 0xFFFFFFFF);
        text(g, cut(place(d.getStringOr("dest", "")), 90), 270, 36, INK);
        button(g, "dest", "v", 363, 33, 14, 14, l.size() > 1, mx, my, () -> nextDest(1));
        right(g, l.isEmpty() ? "" : i + 1 + " / " + l.size(), 377, 5 + 45, DARK);
        text(g, tr("desk.timer"), 266, 60, INK);
        button(g, "timer", timer(d.getIntOr("timer", 0)), 266, 72, 111, 16, true, mx, my, this::nextTimer);
        // the log
        window(g, 260, 102, 124, 72, tr("desk.log"));
        g.fill(265, 118, 379, 170, 0xFFFFFFFF);
        int ly = 120;
        for (String s : list("log")) { if (ly > 162) break; text(g, cut(logLine(s), 110), 267, ly, ly == 120 ? INK : DARK); ly += 10; }
        // the bar along the bottom
        raised(g, 10, H - 46, W - 20, 34, false);
        wrap(g, hint(), 16, H - 42, 262, wild() || strain() >= 80 ? 0xFFB01E14 : INK, 2);
        right(g, tr("desk.fuel", clock(d.getIntOr("fuel", -1))), W - 16, H - 43, INK);
        right(g, tr("desk.water", clock(d.getIntOr("water", -1))), W - 16, H - 34, INK);
        button(g, "desk", tr("cmd.desk"), 334, H - 25, 50, 12, true, mx, my, () -> ask("desk", 0));
        text(g, research(), 16, H - 22, DARK);
        raised(g, 150, H - 22, 128, 8, true);
        g.fill(151, H - 21, 151 + (int) (126 * learnt()), H - 15, TITLE);
        for (int q = 9; q < H - 12; q += 3) g.fill(10, q, W - 10, q + 1, 0x0C000000);
    }
}
