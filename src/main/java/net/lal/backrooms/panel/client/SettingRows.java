package net.lal.backrooms.panel.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/** Settings, one under another, each with whatever suits it: a switch, a slider, a list to pick from, or a box to type in. */
final class SettingRows {
    interface Set { void to(CompoundTag setting, String value); }

    private final Map<String, Field> boxes = new HashMap<>();
    private final Set set;

    SettingRows(Set set) { this.set = set; }

    void forget() { boxes.clear(); }

    private static double num(String s) { try { return Double.parseDouble(s); } catch (NumberFormatException e) { return 0; } }

    static String show(double v, boolean whole) {
        if (whole) return "" + Math.round(v);
        String s = new java.math.BigDecimal(v).round(new java.math.MathContext(3)).stripTrailingZeros().toPlainString();
        return s.length() > 9 ? "" + (float) v : s;
    }

    /** Draws them from {@code at} down and returns where they end. {@code top} and {@code bottom}: what of it can be seen. */
    int draw(Ui u, PanelScreen p, List<CompoundTag> all, boolean may, int x, int at, int w, int top, int bottom) {
        String was = "";
        for (CompoundTag q : all) {
            String of = q.getStringOr("of", ""), group = (of.isEmpty() ? "" : of + "  ·  ") + q.getStringOr("group", ""), about = q.getStringOr("about", "");
            if (group.endsWith("  ·  ")) group = of;
            if (!group.equals(was)) { if (!group.isEmpty()) { u.bold(group, x, at + 10, 13, Ui.TX); at += 34; } was = group; }
            boolean re = q.getBooleanOr("restart", false);
            List<String> words = u.lines(about, w, "text", 11, 6);
            int h = 38 + words.size() * 15 + (re ? 15 : 0);
            if (at + h > top && at < bottom) row(u, p, q, may, words, re, x, at, w);
            at += h + 6;
        }
        return at;
    }

    private void row(Ui u, PanelScreen p, CompoundTag q, boolean may, List<String> words, boolean re, int x, int y, int w) {
        String type = q.getStringOr("type", ""), v = q.getStringOr("value", ""), usual = q.getStringOr("usual", ""), key = q.getStringOr("file", "") + "." + q.getStringOr("path", ""), name = "setting:" + key;
        boolean mine = !v.equals(usual);
        int half = Math.min(300, w / 2), cx = x + w - half;
        u.text(u.cut(q.getStringOr("title", ""), w - half - 34, "text", 13), x, y + 9, mine ? Ui.AC : Ui.TX);
        int right = x + w;
        if (mine && may) {
            u.icon("undo", cx - 24, y + 8, 14, u.over(cx - 28, y + 4, 22, 22) ? Ui.TX : Ui.DIM);
            u.zone(name + ":usual", cx - 28, y + 4, 22, 22, () -> set.to(q, usual));
            if (u.over(cx - 28, y + 4, 22, 22)) u.tip = "As usual: " + (type.equals("switch") ? usual.equals("true") ? "on" : "off" : usual.isEmpty() ? "nothing" : usual);
        }
        switch (type) {
            case "switch" -> u.toggle(name, right - 34, y + 6, v.equals("true"), may ? () -> set.to(q, v.equals("true") ? "false" : "true") : null);
            case "choice" -> {
                List<String> c = new ArrayList<>(q.getListOrEmpty("choices").stream().map(Tag::asString).map(s -> s.orElse("")).toList());
                int bw = Math.min(half, 180);
                u.button(name, (v.isEmpty() ? "None" : v) + "  ▾", right - bw, y + 2, bw, false, !may ? () -> {} : () -> p.menu(right - bw, y + 36, bw, c.stream().map(s -> s.isEmpty() ? "None" : s).toList(), c.indexOf(v), i -> set.to(q, c.get(i))));
            }
            default -> {
                boolean whole = type.equals("whole"), number = whole || type.equals("number");
                if (number && q.contains("to")) {
                    double lo = q.getDoubleOr("from", 0), hi = q.getDoubleOr("to", 1);
                    double at = u.slider(name, (num(v) - lo) / Math.max(1e-9, hi - lo), cx, y + 8, half - 70, mine ? Ui.AC : Ui.DIM, !may ? null : k -> set.to(q, show(lo + k * (hi - lo), whole)));
                    double now = lo + at * (hi - lo);
                    u.monoRight(Math.abs(now - num(v)) < (hi - lo) * 1e-6 ? show(num(v), whole) : show(now, whole), right, y + 9, Ui.TX);
                } else if (!may) u.right(u.cut(v, half, "text", 13), right, y + 9, Ui.TX);
                else {
                    Field f = boxes.get(name);
                    if (f == null) { f = new Field(number ? "A number" : "Nothing", () -> {}); f.set(v); boxes.put(name, f); }
                    Field b = f;
                    if (p.typing != b && !b.text.equals(v)) { if (b.was != null && b.was.equals(v)) set.to(q, b.text); else b.set(v); b.was = null; }   // (it's been left: what's in it counts)
                    if (p.typing == b && b.was == null) b.was = v;
                    int bw = number ? 110 : half;
                    b.draw(u, p, name, null, right - bw, y + 2, bw, 28);
                    if (number) {
                        double n = num(v), step = whole ? Math.max(1, Math.round(Math.pow(10, Math.floor(Math.log10(Math.max(1, Math.abs(n)))) - 1))) : Math.pow(10, Math.floor(Math.log10(Math.max(1e-6, Math.abs(n)))) - 1);
                        u.button(name + ":less", "−", right - bw - 72, y + 0, 32, false, () -> set.to(q, show(Math.max(num(usual) >= 0 ? 0 : -1e9, n - step), whole)));
                        u.button(name + ":more", "+", right - bw - 36, y + 0, 32, false, () -> set.to(q, show(n + step, whole)));
                    }
                }
            }
        }
        int at = y + 34;
        for (String s : words) { u.small(s, x, at, Ui.DIM); at += 15; }
        if (re) u.small("Needs the game restarted.", x, at, Ui.WARN);
    }
}
