package net.lal.backrooms.gate.client;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.gate.GateNet;
import net.lal.backrooms.gate.GateSim;
import net.lal.backrooms.gate.GateSim.Phase;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/**
 * The machine's computer. Each tier is a different one ({@link Terminal}, {@link Desktop}, {@link Panel}); what they share is here: what
 * the machine last said, what can be asked of it, and the places on the screen that can be clicked. Everything is laid out on a page of
 * {@link #W} by {@link #H} and drawn smaller if the window is small, so it's the same at every size and every GUI scale.
 */
public abstract class GateScreen extends Screen {
    static final int W = 400, H = 224;
    static final String[] NEEDLE = {"power", "field", "cooling", "alignment"};

    /** Somewhere to click: a place on the page, and what it does. */
    record Zone(int x, int y, int w, int h, Runnable go) {
        boolean has(double a, double b) { return a >= x && a < x + w && b >= y && b < y + h; }
    }

    final Map<String, Zone> zones = new LinkedHashMap<>();
    CompoundTag d;
    int ticks, picked;
    /** Where each needle has been (newest last), and when we last heard. */
    final List<float[]> trail = new ArrayList<>();

    GateScreen(CompoundTag d) {
        super(Component.translatable("gate.backrooms.title"));
        this.d = d;
    }

    static GateScreen of(CompoundTag d) {
        return switch (d.getIntOr("screen", 1)) { case 2 -> new Desktop(d); case 3 -> new Panel(d); default -> new Terminal(d); };
    }

    void update(CompoundTag t) {
        d = t;
        if (!live()) { trail.clear(); return; }
        trail.add(new float[]{(float) at(0), (float) at(1), (float) at(2), (float) at(3)});
        while (trail.size() > 80) trail.removeFirst();
    }

    // ---------------------------------------------------------------- what it says

    public BlockPos pos() { return BlockPos.of(d.getLongOr("pos", 0)); }
    int tier() { return Math.clamp(d.getIntOr("tier", 1), 1, 3); }
    public Phase phase() { return Phase.valueOf(d.getStringOr("phase", "OFF")); }
    boolean live() { Phase p = phase(); return p == Phase.RUNNING || p == Phase.OPENING || p == Phase.OPEN || p == Phase.CLOSING; }
    boolean wild() { return d.getBooleanOr("wild", false); }
    int strain() { return d.getIntOr("strain", 0); }
    double at(int n) { return d.getDoubleOr("at" + n, 0); }
    double band(int n) { return d.getDoubleOr("band" + n, 50); }
    double half() { return d.getDoubleOr("half", 8); }
    public double needle(int n) { return at(n); }
    public double green(int n) { return band(n); }
    boolean good(int n) { return Math.abs(at(n) - band(n)) <= half(); }
    List<String> list(String k) { return d.getListOrEmpty(k).stream().map(t -> t.asString().orElse("")).toList(); }
    static String tr(String k, Object... a) { return Component.translatable("gate.backrooms." + k, a).getString(); }
    String place(String id) { return tr("place." + id); }
    String state() { return tr((wild() ? "wild." : "state.") + phase().name().toLowerCase(java.util.Locale.ROOT)); }
    String logLine(String s) { int i = s.indexOf('|'); if (i < 0 && s.indexOf(' ') > 0) return s; return i < 0 ? tr("log." + s) : tr("log." + s.substring(0, i), s.substring(i + 1)); }
    static String clock(int s) { return s < 0 ? "--:--" : String.format("%d:%02d", s / 60, s % 60); }
    String timer(int s) { return s == 0 ? tr("timer.none") : s > GateSim.SAFE[tier() - 1] ? tr("timer.risky", s) : tr("timer.safe", s); }
    /** How far to the next tier's recipes, 0 to 1 (1: there's nothing more to learn), and the same in words. */
    float learnt() { int r = d.getIntOr("research", 0), a = d.getIntOr("research2", 100), b = d.getIntOr("research3", 300); return r >= b ? 1 : r >= a ? (r - a) / (float) (b - a) : r / (float) a; }
    String research() { int r = d.getIntOr("research", 0), a = d.getIntOr("research2", 100), b = d.getIntOr("research3", 300); return r >= b ? tr("desk.research_done") : tr("desk.research", r, r >= a ? b : a); }
    /** One line on what to do next. */
    String hint() {
        if (!d.getBooleanOr("allowed", true)) return tr("log.not_here");
        List<String> p = list("problems");
        if (!p.isEmpty()) return p.getFirst();
        return switch (phase()) {
            case OFF, WILD -> d.getIntOr("fuel", 0) <= 0 ? tr("log.no_fuel") : d.getIntOr("water", 0) <= 0 ? tr("log.no_water") : tr(wild() ? "hint.wild" : "hint.off");
            case RUNNING -> tr(wild() ? "hint.seal" : steady() ? "hint.steady" : "hint.running");
            case OPENING, CLOSING -> tr("hint.hold", d.getIntOr("held", 0), d.getIntOr("needed", 0));
            case OPEN -> d.getIntOr("left", -1) >= 0 ? tr("hint.open", d.getIntOr("left", 0)) : tr("hint.open_free");
            case ALARM -> tr("hint.alarm");
            default -> tr("hint.priming");
        };
    }
    boolean steady() { for (int n = 0; n < 4; n++) if (!good(n)) return false; return true; }

    // ---------------------------------------------------------------- what can be asked

    void ask(String what, int v) { ClientPlayNetworking.send(new GateNet.Command(pos(), what, v)); }
    void push(int n, boolean up) { picked = n; ask("push", n * 2 + (up ? 1 : 0)); }
    void nextDest(int by) { List<String> l = list("dests"); if (!l.isEmpty()) ask("dest", Math.floorMod(l.indexOf(d.getStringOr("dest", "")) + by, l.size())); }
    void nextTimer() { int[] t = GateSim.TIMERS[tier() - 1]; int i = 0; for (int k = 0; k < t.length; k++) if (t[k] == d.getIntOr("timer", 0)) i = k; ask("timer", (i + 1) % t.length); }
    /** The big button: whatever comes next. */
    String mainKey() {
        return switch (phase()) { case OFF, WILD -> "start"; case RUNNING -> wild() ? "close" : "open"; case OPEN -> "close"; default -> ""; };
    }

    // ---------------------------------------------------------------- the page

    float k() { return Math.min(1.5f, Math.min((width - 8) / (float) W, (height - 8) / (float) H)); }
    float left() { return (width - W * k()) / 2; }
    float top() { return (height - H * k()) / 2; }

    /** Where a named place is on the window, in GUI units (tests click there with the real mouse). */
    public int[] where(String name) {
        Zone z = zones.get(name);
        return z == null ? null : new int[]{Math.round(left() + (z.x + z.w / 2f) * k()), Math.round(top() + (z.y + z.h / 2f) * k())};
    }

    public java.util.Set<String> names() { return zones.keySet(); }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float pt) { g.fill(0, 0, width, height, 0xB0000000); }

    @Override
    public void tick() { ticks++; }

    @Override
    public void removed() { ask("closed", 0); }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        zones.clear();
        g.pose().pushMatrix();
        g.pose().translate(left(), top());
        g.pose().scale(k(), k());
        page(g, (mx - left()) / k(), (my - top()) / k(), pt);
        g.pose().popMatrix();
        long t = System.currentTimeMillis() / 50;
        if (net.lal.backrooms.momo.mind.client.PerceptionClient.staticNow() || d.getIntOr("anomaly", -1) == 0 && t % 40 < 6) {
            java.util.Random r = new java.util.Random(t * 7919);
            for (int i = 0; i < 900; i++) { int px = r.nextInt(width), py = r.nextInt(height), c = r.nextInt(256); g.fill(px, py, px + 2, py + 1, 0xA0000000 | c * 0x10101); }
        }
    }

    abstract void page(GuiGraphicsExtractor g, double mx, double my, float pt);

    void zone(String name, int x, int y, int w, int h, Runnable go) { zones.put(name, new Zone(x, y, w, h, go)); }
    boolean over(String name, double mx, double my) { Zone z = zones.get(name); return z != null && z.has(mx, my); }
    void text(GuiGraphicsExtractor g, String s, int x, int y, int c) { g.text(font, s, x, y, c, false); }
    void right(GuiGraphicsExtractor g, String s, int x, int y, int c) { text(g, s, x - font.width(s), y, c); }
    void middle(GuiGraphicsExtractor g, String s, int x, int y, int c) { text(g, s, x - font.width(s) / 2, y, c); }
    String cut(String s, int w) { return font.width(s) <= w ? s : font.plainSubstrByWidth(s, w - font.width("..")) + ".."; }
    /** Wrapped; returns the line under it. */
    int wrap(GuiGraphicsExtractor g, String s, int x, int y, int w, int c, int most) {
        for (var line : font.getSplitter().splitLines(s, w, net.minecraft.network.chat.Style.EMPTY)) { if (most-- <= 0) break; text(g, line.getString(), x, y, c); y += 10; }
        return y;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        if (e.button() != InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(e, twice);
        double x = (e.x() - left()) / k(), y = (e.y() - top()) / k();
        Zone hit = null;
        for (Zone z : zones.values()) if (z.has(x, y)) hit = z;                    // (the last drawn is on top)
        if (hit == null) return super.mouseClicked(e, twice);
        hit.go.run();
        click();
        return true;
    }

    void click() { minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK.value(), 1.6f, .3f)); }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (e.isEscape()) { onClose(); return true; }
        if (e.isUp() || e.isDown()) { push(picked, e.isUp()); return true; }
        if (e.isLeft() || e.isRight()) { picked = Math.floorMod(picked + (e.isRight() ? 1 : -1), 4); return true; }
        return super.keyPressed(e);
    }
}
