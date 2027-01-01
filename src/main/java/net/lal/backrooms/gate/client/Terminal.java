package net.lal.backrooms.gate.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.mojang.blaze3d.platform.InputConstants;

import net.lal.backrooms.gate.GateSim;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.nbt.CompoundTag;

/** Tier 1: a green phosphor terminal somebody wired up. You type at it; everything you can type can be clicked too. */
final class Terminal extends GateScreen {
    static final int INK = 0xFF66FF8A, DIM = 0xFF2C8A48, BRIGHT = 0xFFD6FFE0, BAD = 0xFFFFC05A, GLASS = 0xFF06140A;
    String typed = "";
    final List<String> said = new ArrayList<>();

    Terminal(CompoundTag d) { super(d); }

    @Override
    void page(GuiGraphicsExtractor g, double mx, double my, float pt) {
        g.fill(0, 0, W, H, 0xFF2E2824);                                            // a case that was something else once
        g.fill(0, 0, W, 2, 0xFF5A4E44);
        g.fill(0, H - 3, W, H, 0xFF1A1613);
        for (int[] q : new int[][]{{5, 5}, {W - 8, 5}, {5, H - 8}, {W - 8, H - 8}}) g.fill(q[0], q[1], q[0] + 3, q[1] + 3, 0xFFB0703E);
        g.fill(10, 9, W - 10, H - 12, 0xFF0A0806);
        g.fill(13, 12, W - 13, H - 15, GLASS);
        int x = 20, y = 17;
        text(g, tr("term.head"), x, y, DIM);
        right(g, state(), W - 20, y, wild() || strain() >= 80 ? BAD : BRIGHT);
        y += 14;
        for (int n = 0; n < 4; n++, y += 13) {
            boolean ok = live() && good(n);
            int c = !live() ? DIM : ok ? INK : BAD;
            text(g, (picked == n ? ">" : " ") + (n + 1) + " " + tr("needle." + NEEDLE[n]).toUpperCase(Locale.ROOT), x, y, c);
            int bx = 118, bw = 176;
            for (int i = 0; i < 44; i++) {                                         // one tick of the bar is a little over two on the needle
                double v = (i + .5) * 100 / 44;
                boolean in = Math.abs(v - band(n)) <= half();
                if (live() && in) g.fill(bx + i * 4, y + 7, bx + i * 4 + 3, y + 9, INK);
                g.fill(bx + i * 4, y + 1, bx + i * 4 + 3, y + 6, live() && v <= at(n) ? c : 0xFF0E2A16);
            }
            text(g, live() ? String.format("%2d", (int) at(n)) : "--", bx + bw + 6, y, c);
            final int q = n;
            key(g, "down" + n, "[-]", 322, y, mx, my, () -> push(q, false));
            key(g, "up" + n, "[+]", 346, y, mx, my, () -> push(q, true));
        }
        text(g, tr("strain").toUpperCase(Locale.ROOT), x + 12, y, strain() >= 50 ? BAD : DIM);
        g.fill(118, y + 2, 294, y + 5, 0xFF0E2A16);
        g.fill(118, y + 2, 118 + 176 * strain() / 100, y + 5, strain() >= 50 ? BAD : INK);
        text(g, strain() + "", 300, y, strain() >= 50 ? BAD : DIM);
        y += 14;
        text(g, tr("term.tanks", clock(d.getIntOr("fuel", -1)), clock(d.getIntOr("water", -1))), x, y, DIM);
        text(g, tr("term.to", place(d.getStringOr("dest", ""))), 200, y, INK);
        y += 11;
        text(g, tr("term.timer", timer(d.getIntOr("timer", 0))), x, y, DIM);
        String r = research().toUpperCase(Locale.ROOT);
        text(g, r, 200, y, DIM);
        for (int i = 0, a = 206 + font.width(r); a + i * 4 < W - 22; i++) g.fill(a + i * 4, y + 1, a + i * 4 + 3, y + 6, i * 4 < learnt() * (W - 22 - a) ? INK : 0xFF0E2A16);
        y += 12;
        y = wrap(g, "* " + hint(), x, y, W - 44, BRIGHT, 2) + 2;
        List<String> lines = new ArrayList<>(said);
        for (String s : list("log")) lines.add("  " + logLine(s));
        for (int i = 0; i < lines.size() && y < H - 50; i++, y += 10) text(g, cut(lines.get(i), W - 44), x, y, i < said.size() ? INK : DIM);
        y = H - 39;
        text(g, "] " + typed + (ticks % 12 < 7 ? "_" : ""), x, y, BRIGHT);
        int kx = x;
        for (String s : new String[]{"start", "open", "close", "off", "dest", "timer", "desk", "help"}) {
            String t = "<" + tr("cmd." + s).toUpperCase(Locale.ROOT) + ">";
            key(g, s, t, kx, H - 26, mx, my, () -> run(s));
            kx += font.width(t) + 5;
        }
        for (int i = 12; i < H - 15; i += 2) g.fill(13, i, W - 13, i + 1, 0x30000000);
        int roll = 12 + (ticks * 2) % (H + 20) - 14;
        g.fill(13, Math.clamp(roll, 12, H - 15), W - 13, Math.clamp(roll + 10, 12, H - 15), 0x0C9CFFB4);
    }

    private void key(GuiGraphicsExtractor g, String name, String t, int x, int y, double mx, double my, Runnable go) {
        zone(name, x - 1, y - 2, font.width(t) + 2, 12, go);
        boolean o = over(name, mx, my);
        if (o) g.fill(x - 1, y - 1, x + font.width(t) + 1, y + 9, INK);
        text(g, t, x, y, o ? GLASS : INK);
    }

    private void say(String s) { said.clear(); said.add(s); }

    /** What was typed, or a word that was clicked. */
    void run(String line) {
        String[] w = line.trim().toLowerCase(Locale.ROOT).split("\\s+");
        said.clear();
        if (w[0].isEmpty()) return;
        int n = -1;
        for (int i = 0; i < 4; i++) if (NEEDLE[i].startsWith(w[0]) && w[0].length() >= 2 || w[0].equals("" + (i + 1))) n = i;
        if (n >= 0) {
            picked = n;
            if (w.length < 2) { say(tr("term.which")); return; }
            boolean up = w[1].startsWith("u") || w[1].startsWith("+");
            int times = 1;
            for (String s : w) if (s.matches("[+-]?\\d{1,2}") && !s.equals(w[0])) times = Math.clamp(Math.abs(Integer.parseInt(s)), 1, 10);
            for (int i = 0; i < times; i++) push(n, up);
            return;
        }
        switch (w[0]) {
            case "start", "on", "open", "close", "off" -> ask(w[0].equals("on") ? "start" : w[0], 0);
            case "dest", "goto" -> {
                List<String> l = list("dests");
                if (w.length < 2) {
                    if (l.size() < 2) say(l.isEmpty() ? tr("term.nowhere") : tr("term.only", place(l.getFirst()))); else nextDest(1);
                } else for (int i = 0; i < l.size(); i++) if (w[1].equals("" + (i + 1)) || place(l.get(i)).toLowerCase(Locale.ROOT).contains(w[1])) ask("dest", i);
            }
            case "timer" -> {
                int[] t = GateSim.TIMERS[tier() - 1];
                if (w.length < 2) nextTimer();
                else for (int i = 0; i < t.length; i++) if (w[1].equals("" + t[i]) || t[i] == 0 && w[1].startsWith("n")) ask("timer", i);
            }
            case "desk", "tapes", "tape" -> ask("desk", 0);
            case "help" -> { for (int i = 1; i <= 4; i++) said.add(tr("term.help" + i)); }
            case "exit", "quit" -> onClose();
            default -> say(tr("term.what", line.trim()));
        }
    }

    @Override
    public boolean charTyped(CharacterEvent e) {
        if (e.codepoint() < 32 || typed.length() > 32) return false;
        typed += e.codepointAsString();
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.key() == InputConstants.KEY_RETURN || e.key() == InputConstants.KEY_NUMPADENTER) { run(typed); typed = ""; return true; }
        if (e.key() == InputConstants.KEY_BACKSPACE) { if (!typed.isEmpty()) typed = typed.substring(0, typed.length() - 1); return true; }
        return super.keyPressed(e);
    }
}
