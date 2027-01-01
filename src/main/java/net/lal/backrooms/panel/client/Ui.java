package net.lal.backrooms.panel.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

/**
 * What the panel is drawn with: its own units (so that it's the same whatever Minecraft's GUI scale is), cards with round corners, its own letters,
 * icons, and places that can be clicked. Drawn afresh every frame; a page says what's there and what clicking it does in the same line.
 */
public final class Ui {
    // The style: dark, yellow for what's chosen or can be done, colour only where it says something.
    public static final int BG = 0xFF111318, CARD = 0xFF1A1D24, CARD2 = 0xFF22262F, LINE = 0xFF2C313C, TX = 0xFFECEAE3, DIM = 0xFF969BA7, AC = 0xFFD9C35A, INK = 0xFF16150F,
            OK = 0xFF5FC07A, WARN = 0xFFE0A03C, BAD = 0xFFE0655C, BLUE = 0xFF74AEE8;
    /** Space between things, and how round a card is. */
    public static final int GAP = 14, R = 12;

    static final float[] SCALES = {.5f, .75f, 1, 1.25f, 1.5f, 2, 2.5f, 3, 4};
    static final String[] SUFFIX = {"050", "075", "100", "125", "150", "200", "250", "300", "400"};

    public interface Click { void at(double x, double y, int button); }

    /** Somewhere that does something. {@code wheel} and {@code drag} may be null. */
    static final class Zone {
        String name;
        int x, y, w, h;
        Click click;
        java.util.function.DoubleConsumer wheel;
        Click drag;
        boolean has(double a, double b) { return a >= x && a < x + w && b >= y && b < y + h; }
    }

    GuiGraphicsExtractor g;
    private final Font font = Minecraft.getInstance().font;
    private final Map<String, Style> styles = new HashMap<>();
    final List<Zone> zones = new ArrayList<>();
    final Map<String, Zone> named = new LinkedHashMap<>();
    /** Window pixels to a unit, the window in units, and the mouse. */
    float k = 1;
    int si = 2, w, h;
    public double mx, my;
    private float toGui = 1;
    private final java.util.ArrayDeque<int[]> clips = new java.util.ArrayDeque<>();
    /** What to say beside the mouse. */
    String tip;
    /** Set by the screen: hand over the mouse to nothing underneath (a card's in front). */
    boolean behind;
    /** The person's own choice of size: steps up or down from what fits. */
    static int bigger;

    void begin(GuiGraphicsExtractor g) {
        this.g = g;
        var win = Minecraft.getInstance().getWindow();
        int pw = win.getWidth(), ph = win.getHeight(), s = 1;
        for (int i = 0; i < SCALES.length; i++) if (pw / SCALES[i] >= 1080 && ph / SCALES[i] >= 610) s = i;
        si = Math.clamp(s + bigger, 1, SCALES.length - 1);
        k = SCALES[si];
        w = (int) Math.ceil(pw / k);
        h = (int) Math.ceil(ph / k);
        toGui = k / win.getGuiScale();                                         // (not by the width in GUI units, which is rounded up: letters would come off the pixels and lose a row)
        var mouse = Minecraft.getInstance().mouseHandler;
        mx = mouse.xpos() * pw / Math.max(1, win.getScreenWidth()) / k;
        my = mouse.ypos() * ph / Math.max(1, win.getScreenHeight()) / k;
        zones.clear();
        named.clear();
        clips.clear();
        tip = null;
        behind = false;
        g.pose().pushMatrix();
        g.pose().scale(toGui, toGui);
    }

    void end() { g.pose().popMatrix(); }

    // ---------------------------------------------------------------- shapes

    public void rect(int x, int y, int w, int h, int c) { if (w > 0 && h > 0) g.fill(x, y, x + w, y + h, c); }

    private static Identifier tex(String n) { return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/gui/panel/" + n + ".png"); }

    /** A filled box with round corners. */
    public void round(int x, int y, int w, int h, int r, int c) {
        r = Math.min(r, Math.min(w, h) / 2);
        if (r <= 0) { rect(x, y, w, h, c); return; }
        Identifier t = tex("round");
        g.blit(RenderPipelines.GUI_TEXTURED, t, x, y, 0, 0, r, r, 32, 32, 64, 64, c);
        g.blit(RenderPipelines.GUI_TEXTURED, t, x + w - r, y, 32, 0, r, r, 32, 32, 64, 64, c);
        g.blit(RenderPipelines.GUI_TEXTURED, t, x, y + h - r, 0, 32, r, r, 32, 32, 64, 64, c);
        g.blit(RenderPipelines.GUI_TEXTURED, t, x + w - r, y + h - r, 32, 32, r, r, 32, 32, 64, 64, c);
        rect(x + r, y, w - 2 * r, r, c);
        rect(x + r, y + h - r, w - 2 * r, r, c);
        rect(x, y + r, w, h - 2 * r, c);
    }

    /** One with a line round it: {@code c} inside, {@code line} the edge. */
    public void edged(int x, int y, int w, int h, int r, int c, int line) {
        round(x, y, w, h, r, line);
        round(x + 1, y + 1, w - 2, h - 2, r - 1, c);
    }

    public void card(int x, int y, int w, int h) { round(x, y, w, h, R, CARD); }

    /** A card with a title; gives back where its inside begins. */
    public int card(int x, int y, int w, int h, String title) {
        card(x, y, w, h);
        bold(cut(title, w - 32, "bold", 13), x + 16, y + 14, 13, TX);
        return y + 38;
    }

    public void dot(int x, int y, int r, int c) { g.blit(RenderPipelines.GUI_TEXTURED, tex("round"), x - r, y - r, 0, 0, r * 2, r * 2, 64, 64, 64, 64, c); }
    public void hoop(int x, int y, int r, int c) { g.blit(RenderPipelines.GUI_TEXTURED, tex("hoop"), x - r, y - r, 0, 0, r * 2, r * 2, 64, 64, 64, 64, c); }
    public void icon(String n, int x, int y, int s, int c) { g.blit(RenderPipelines.GUI_TEXTURED, tex(n), x, y, 0, 0, s, s, 64, 64, 64, 64, c); }

    /** An icon turned (radians), about its middle. */
    public void turned(String n, double x, double y, int s, float turn, int c) {
        g.pose().pushMatrix();
        g.pose().translate((float) x, (float) y);
        g.pose().rotate(turn);
        icon(n, -s / 2, -s / 2, s, c);
        g.pose().popMatrix();
    }

    /** A straight line, any way, {@code t} thick. */
    public void line(double x0, double y0, double x1, double y1, float t, int c) {
        double dx = x1 - x0, dy = y1 - y0;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < .01f) return;
        g.pose().pushMatrix();
        g.pose().translate((float) x0, (float) y0);
        g.pose().rotate((float) Math.atan2(dy, dx));
        g.pose().scale(len / 256, t / 16);
        g.fill(0, -8, 256, 8, c);
        g.pose().popMatrix();
    }

    /** Many rectangles at once: x and z, width and depth (sixteen bits each), colour; moved and stretched to the screen's {@code x, y} at {@code s} units a block. */
    public void shapes(int[] l, double x, double y, double s) {
        if (l.length < 3) return;
        int[] c = clips.peek();
        g.pose().pushMatrix();
        var clip = c == null ? null : new net.minecraft.client.gui.navigation.ScreenRectangle(c[0], c[1], Math.max(0, c[2] - c[0]), Math.max(0, c[3] - c[1])).transformAxisAligned(g.pose());
        g.pose().translate((float) x, (float) y);
        g.pose().scale((float) s, (float) s);
        ((net.lal.backrooms.mixin.GuiStateAccessor) g).backrooms$state().addGuiElement(new Shapes(l, new org.joml.Matrix3x2f(g.pose()), clip, clip));
        g.pose().popMatrix();
    }

    private record Shapes(int[] l, org.joml.Matrix3x2f pose, net.minecraft.client.gui.navigation.ScreenRectangle scissorArea, net.minecraft.client.gui.navigation.ScreenRectangle bounds)
            implements net.minecraft.client.renderer.state.gui.GuiElementRenderState {
        @Override
        public void buildVertices(com.mojang.blaze3d.vertex.VertexConsumer v) {
            for (int i = 0; i + 2 < l.length; i += 3) {
                int x0 = l[i] >>> 16, y0 = l[i] & 0xFFFF, x1 = x0 + (l[i + 1] >>> 16), y1 = y0 + (l[i + 1] & 0xFFFF), c = l[i + 2];
                v.addVertexWith2DPose(pose, x0, y0).setColor(c);
                v.addVertexWith2DPose(pose, x0, y1).setColor(c);
                v.addVertexWith2DPose(pose, x1, y1).setColor(c);
                v.addVertexWith2DPose(pose, x1, y0).setColor(c);
            }
        }

        @Override public com.mojang.renderpearl.api.pipeline.RenderPipeline pipeline() { return RenderPipelines.GUI; }
        @Override public net.minecraft.client.gui.render.TextureSetup textureSetup() { return net.minecraft.client.gui.render.TextureSetup.noTexture(); }
    }

    // ---------------------------------------------------------------- letters

    private Component in(String s, String kind, int size) {
        return Component.literal(s).withStyle(styles.computeIfAbsent(kind + size + SUFFIX[si],
                q -> Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "panel/" + kind + "_" + size + "_" + SUFFIX[si])))));
    }

    public int width(String s, String kind, int size) { return font.width(in(s, kind, size)); }

    /** Letters, their top at {@code y}; put on whole pixels, so they're sharp at every size. */
    public void text(String s, int x, int y, String kind, int size, int c) {
        if (s.isEmpty()) return;
        g.pose().pushMatrix();
        g.pose().translate(Math.round(x * k) / k, Math.round((y + (size - 8) * .5f) * k) / k);
        g.text(font, in(s, kind, size), 0, 0, c, false);
        g.pose().popMatrix();
    }

    public void text(String s, int x, int y, int c) { text(s, x, y, "text", 13, c); }
    public void small(String s, int x, int y, int c) { text(s, x, y, "text", 11, c); }
    public void bold(String s, int x, int y, int size, int c) { text(s, x, y, "bold", size, c); }
    public void mono(String s, int x, int y, int c) { text(s, x, y, "mono", 11, c); }
    public void monoRight(String s, int x, int y, int c) { mono(s, x - width(s, "mono", 11), y, c); }
    public void right(String s, int x, int y, int c) { text(s, x - width(s, "text", 13), y, c); }
    public void middle(String s, int x, int y, String kind, int size, int c) { text(s, x - width(s, kind, size) / 2, y, kind, size, c); }

    /** Cut short with dots if it's too long. */
    public String cut(String s, int w, String kind, int size) {
        if (width(s, kind, size) <= w) return s;
        int a = 0, b = s.length();
        while (a < b) { int m = (a + b + 1) / 2; if (width(s.substring(0, m).stripTrailing() + "…", kind, size) <= w) a = m; else b = m - 1; }
        return s.substring(0, a).stripTrailing() + "…";
    }

    /** Several lines; gives back the y under the last. */
    public int wrap(String s, int x, int y, int w, String kind, int size, int c, int most) {
        for (String l : lines(s, w, kind, size, most)) { text(l, x, y, kind, size, c); y += size + 5; }
        return y;
    }

    public List<String> lines(String s, int w, String kind, int size, int most) {
        List<String> out = new ArrayList<>();
        for (String par : s.split("\n", -1)) {
            String l = "";
            for (String q : par.split(" ")) {
                String t = l.isEmpty() ? q : l + " " + q;
                if (l.isEmpty() || width(t, kind, size) <= w) l = t;
                else { out.add(l); l = q; }
            }
            out.add(l);
        }
        if (out.size() > most) { out = new ArrayList<>(out.subList(0, most)); out.set(most - 1, cut(out.get(most - 1) + " …", w, kind, size)); }
        return out;
    }

    // ---------------------------------------------------------------- what can be clicked

    public boolean over(int x, int y, int w, int h) {
        if (behind || mx < x || mx >= x + w || my < y || my >= y + h) return false;
        int[] c = clips.peek();
        return c == null || mx >= c[0] && mx < c[2] && my >= c[1] && my < c[3];
    }

    /** Somewhere to click (its part inside what's being shown). The last put down is on top. */
    public Zone zone(String name, int x, int y, int w, int h, Click click) {
        Zone z = new Zone();
        int[] c = clips.peek();
        int x1 = x + w, y1 = y + h;
        if (c != null) { x = Math.max(x, c[0]); y = Math.max(y, c[1]); x1 = Math.min(x1, c[2]); y1 = Math.min(y1, c[3]); }
        z.name = name;
        z.x = x;
        z.y = y;
        z.w = Math.max(0, x1 - x);
        z.h = Math.max(0, y1 - y);
        z.click = click;
        if (z.w > 0 && z.h > 0) { zones.add(z); named.put(name, z); }
        return z;
    }

    public Zone zone(String name, int x, int y, int w, int h, Runnable go) { return zone(name, x, y, w, h, (a, b, n) -> { if (n == 0) go.run(); }); }

    /** Everything until {@link #unclip} is cut off outside this. */
    public void clip(int x, int y, int w, int h) {
        int[] c = clips.peek();
        int x1 = x + w, y1 = y + h;
        if (c != null) { x = Math.max(x, c[0]); y = Math.max(y, c[1]); x1 = Math.min(x1, c[2]); y1 = Math.min(y1, c[3]); }
        clips.push(new int[]{x, y, Math.max(x, x1), Math.max(y, y1)});
        g.enableScissor(x, y, Math.max(x, x1), Math.max(y, y1));
    }

    public void unclip() { clips.pop(); g.disableScissor(); }

    /** A button as wide as {@code w}. */
    public void button(String name, String label, int x, int y, int w, boolean on, Runnable go) {
        boolean o = go != null && over(x, y, w, 30);
        edged(x, y, w, 30, 9, on ? AC : o ? CARD2 : CARD, on ? AC : o ? DIM : LINE);
        int c = on ? INK : go == null ? DIM : TX;
        boolean more = label.endsWith("▾");                                    // (the font hasn't got one)
        if (more) { label = label.substring(0, label.length() - 1).stripTrailing(); icon("down", x + w - 22, y + 10, 12, c); }
        middle(cut(label, w - (more ? 30 : 12), "text", 13), x + w / 2 - (more ? 7 : 0), y + 8, "text", 13, c);
        if (go != null) zone(name, x, y, w, 30, go);
    }

    public int buttonWidth(String label) { return width(label, "text", 13) + 28; }

    /** A little one, for the corner of a card; gives back its left edge. */
    public int chip(String name, String label, int right, int y, boolean on, Runnable go) {
        int w = width(label, "text", 11) + 18, x = right - w;
        boolean o = over(x, y, w, 20);
        edged(x, y, w, 20, 7, on ? AC : CARD, on ? AC : o ? DIM : LINE);
        small(label, x + 9, y + 5, on ? INK : o ? TX : DIM);
        zone(name, x, y, w, 20, go);
        return x;
    }

    public void toggle(String name, int x, int y, boolean on, Runnable go) {
        round(x, y, 34, 18, 9, on ? AC : LINE);
        dot(on ? x + 25 : x + 9, y + 9, 6, on ? INK : DIM);
        if (go != null) zone(name, x - 4, y - 4, 42, 26, go);
    }

    /** A thing as it looks in your hand. */
    public void item(net.minecraft.world.item.ItemStack s, int x, int y, int size) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(size / 16f, size / 16f);
        g.item(s, 0, 0);
        g.pose().popMatrix();
    }

    /** Numbers over time, 0 to {@code most}, the newest at the right. */
    public void spark(int[] v, int most, int x, int y, int w, int h, int c) {
        for (int i = 1; i < v.length; i++) line(x + w * (i - 1.0) / (v.length - 1), y + h - h * Math.min(v[i - 1], most) / (double) most, x + w * (double) i / (v.length - 1), y + h - h * Math.min(v[i], most) / (double) most, 2, c);
    }

    private String sliding;
    private double slid;
    private java.util.function.DoubleConsumer settled;

    /** Something to drag from 0 to 1; {@code set} is told once, when it's let go of. Gives back where it is now. */
    public double slider(String name, double v, int x, int y, int w, int c, java.util.function.DoubleConsumer set) {
        boolean me = name.equals(sliding);
        if (me) v = slid = Math.clamp((mx - x) / (double) w, 0, 1);
        v = Math.clamp(v, 0, 1);
        round(x, y + 6, w, 6, 3, LINE);
        if (v > .01) round(x, y + 6, Math.max(6, (int) (w * v)), 6, 3, c);
        if (set == null) return v;
        dot(x + (int) (w * v), y + 9, me || over(x - 6, y, w + 12, 18) ? 8 : 6, TX);
        Zone z = zone(name, x - 6, y, w + 12, 18, (a, b, n) -> { if (n == 0) { sliding = name; settled = set; slid = Math.clamp((a - x) / w, 0, 1); } });
        z.drag = (dx, dy, n) -> {};
        return v;
    }

    /** The mouse button's been let go of. */
    void release() {
        if (sliding == null) return;
        var s = settled;
        sliding = null;
        settled = null;
        s.accept(slid);
    }

    // ---------------------------------------------------------------- lists longer than their card

    /** How far down one's been scrolled. */
    public static final class Scroll { public double at; int most; public void top() { at = 0; } }

    /** Begins one: draw what's in it from the y this gives back, then {@link #scrolled}. */
    public int scroll(String name, Scroll s, int x, int y, int w, int h) {
        Zone z = zone(name, x, y, w, h, (a, b, n) -> {});
        z.wheel = d -> s.at = Math.clamp(s.at - d * 40, 0, s.most);
        clip(x, y, w, h);
        return y - (int) s.at;
    }

    /** Ends it: {@code bottom} is the y under the last thing drawn. */
    public void scrolled(Scroll s, int x, int y, int w, int h, int bottom) {
        unclip();
        int all = bottom + (int) s.at - y;
        s.most = Math.max(0, all - h);
        s.at = Math.min(s.at, s.most);
        if (s.most > 0) {
            int bar = Math.max(24, h * h / all);
            round(x + w - 4, y + (int) ((h - bar) * s.at / s.most), 3, bar, 1, over(x, y, w, h) ? DIM : LINE);
        }
    }
}
