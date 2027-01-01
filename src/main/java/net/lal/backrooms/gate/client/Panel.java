package net.lal.backrooms.gate.client;

import java.util.List;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.nbt.CompoundTag;

/** Tier 3: a flat dark screen, somewhat modern: four live graphs, one button that says what comes next. */
final class Panel extends GateScreen {
    static final int BG = 0xFF0B0D11, CARD = 0xFF14171D, LINE = 0xFF262B34, TEXT = 0xFFE6EAF0, SOFT = 0xFF8A93A2, GOOD = 0xFF7FD6A0, WARN = 0xFFFFB046, BAD = 0xFFFF5A44;

    Panel(CompoundTag d) { super(d); }

    private void button(GuiGraphicsExtractor g, String name, String t, int x, int y, int w, int h, int bg, int ink, boolean can, double mx, double my, Runnable go) {
        zone(name, x, y, w, h, can ? go : () -> {});
        boolean o = can && over(name, mx, my);
        g.fill(x + 1, y, x + w - 1, y + h, can ? bg : LINE);
        g.fill(x, y + 1, x + w, y + h - 1, can ? bg : LINE);
        if (o) g.fill(x, y, x + w, y + h, 0x28FFFFFF);
        middle(g, cut(t, w - 6), x + w / 2, y + (h - 8) / 2, can ? ink : SOFT);
    }

    @Override
    void page(GuiGraphicsExtractor g, double mx, double my, float pt) {
        g.fill(0, 0, W, H, 0xFF2A2E36);
        g.fill(2, 2, W - 2, H - 2, BG);
        text(g, tr("title"), 12, 10, TEXT);
        int sc = wild() || strain() >= 80 ? BAD : strain() >= 50 ? WARN : live() ? GOOD : SOFT;
        right(g, state(), W - 12, 10, sc);
        g.fill(W - 20 - font.width(state()), 12, W - 16 - font.width(state()), 16, sc);
        for (int n = 0; n < 4; n++) {                                              // the graphs, two by two
            final int q = n;
            int x = 10 + n % 2 * 128, y = 26 + n / 2 * 70, w = 122, h = 64;
            g.fill(x, y, x + w, y + h, picked == n ? 0xFF1A1E26 : CARD);
            boolean ok = good(n);
            int c = !live() ? SOFT : ok ? GOOD : Math.abs(at(n) - band(n)) > half() * 2 ? BAD : WARN;
            text(g, tr("needle." + NEEDLE[n]), x + 6, y + 5, TEXT);
            right(g, live() ? (int) at(n) + "" : "-", x + w - 6, y + 5, c);
            int gx = x + 6, gy = y + 17, gw = w - 34, gh = 41;
            g.fill(gx, gy, gx + gw, gy + gh, BG);
            if (live()) {
                int a = gy + gh - (int) (Math.min(100, band(n) + half()) * gh / 100), b = gy + gh - (int) (Math.max(0, band(n) - half()) * gh / 100);
                g.fill(gx, a, gx + gw, b, 0x3058C080);
                g.fill(gx, a, gx + gw, a + 1, 0x8058C080);
                g.fill(gx, b - 1, gx + gw, b, 0x8058C080);
                int last = -1;
                for (int i = 0; i < trail.size(); i++) {
                    int px = gx + gw - 2 - (trail.size() - 1 - i), py = gy + gh - 1 - Math.round(trail.get(i)[n] * (gh - 1) / 100);
                    if (px >= gx) g.fill(px, last < 0 ? py : Math.min(py, last), px + 1, (last < 0 ? py : Math.max(py, last)) + 1, c);
                    last = py;
                }
                if (last >= 0) g.fill(gx + gw - 3, last - 1, gx + gw, last + 2, 0xFFFFFFFF);
            }
            button(g, "up" + n, "+", x + w - 24, y + 17, 18, 19, LINE, TEXT, live(), mx, my, () -> push(q, true));
            button(g, "down" + n, "-", x + w - 24, y + 39, 18, 19, LINE, TEXT, live(), mx, my, () -> push(q, false));
        }
        int x = 268, w = 122;                                                       // the right side: where, how long, go
        text(g, tr("desk.where"), x, 27, SOFT);
        List<String> l = list("dests");
        int y = 39, shown = 0;
        for (String s : l) {
            final int i = shown;
            boolean on = s.equals(d.getStringOr("dest", ""));
            int cx = x + shown % 2 * 62, cy = y + shown / 2 * 14;
            button(g, "dest" + i, place(s), cx, cy, 60, 12, on ? 0xFFDCE4EE : LINE, on ? BG : TEXT, true, mx, my, () -> ask("dest", i));
            shown++;
        }
        y = 39 + (shown + 1) / 2 * 14 + 4;
        button(g, "timer", timer(d.getIntOr("timer", 0)), x, y, w, 14, LINE, TEXT, true, mx, my, this::nextTimer);
        y += 19;
        String m = mainKey();
        int left = d.getIntOr("left", -1);
        button(g, m.isEmpty() ? "main" : m, m.isEmpty() ? state() : tr("cmd." + (wild() && m.equals("close") ? "seal" : m)) + (left >= 0 ? "  " + left + "s" : ""), x, y, w, 20, wild() ? BAD : 0xFFE9EEF5, BG, !m.isEmpty(), mx, my, () -> ask(m, 0));
        y += 24;
        button(g, "desk", tr("cmd.desk"), x + 63, y, 59, 12, LINE, TEXT, true, mx, my, () -> ask("desk", 0));
        button(g, "off", tr("cmd.off"), x, y, 60, 12, LINE, TEXT, live(), mx, my, () -> ask("off", 0));
        y += 17;
        for (String s : list("log")) { if (y > 156) break; text(g, cut(logLine(s), w), x, y, SOFT); y += 10; }
        text(g, tr("strain"), 12, 170, SOFT);                                       // along the bottom
        g.fill(70, 172, 390, 176, LINE);
        g.fill(70, 172, 70 + 320 * strain() / 100, 176, sc);
        g.fill(70 + 160, 170, 71 + 160, 178, WARN);
        g.fill(70 + 256, 170, 71 + 256, 178, BAD);
        wrap(g, hint(), 12, 184, 290, wild() || strain() >= 80 ? BAD : TEXT, 2);
        right(g, tr("desk.fuel", clock(d.getIntOr("fuel", -1))), 390, 184, SOFT);
        right(g, tr("desk.water", clock(d.getIntOr("water", -1))), 390, 195, SOFT);
        text(g, research(), 12, 208, SOFT);
        g.fill(150, 210, 390, 213, LINE);
        g.fill(150, 210, 150 + (int) (240 * learnt()), 213, 0xFF7FA8D6);
    }
}
