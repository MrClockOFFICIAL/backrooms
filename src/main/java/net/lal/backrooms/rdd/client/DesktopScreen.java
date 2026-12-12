package net.lal.backrooms.rdd.client;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.cassette.TapeNet;
import net.lal.backrooms.rdd.Rdd;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * The research computer: an old beige CRT running the facility's operating system. It boots, then shows its desktop: program
 * icons, windows you can drag about, minimise and close, and a taskbar with a start menu, the programs open, and the tray (power,
 * the link to the device, its field, the clock). Programs: RDD CONTROL (switch, power, field, readings, emergency shutdown),
 * CASSETTE BURNER, CASSETTE INFO and DIAGNOSTICS. Everything it shows comes from the machine, on the server; everything it sets is
 * sent there.
 */
public class DesktopScreen extends Screen {
    CompoundTag d;
    int ticks;
    final List<Win> wins = new ArrayList<>();
    boolean startMenu;
    Win dragging;
    int dragDX, dragDY;
    /** Which slider is held (power or field), and its value while held. */
    String sliding;
    int slideValue;
    long lastSent;
    String selectedFile = "";
    boolean confirmOverwrite;
    long lastClick;
    int lastClickIcon = -1;
    EditBox source, title;
    /** CAMERAS: which camera's feed is up. */
    int camIndex;
    /** Test hook: where each thing was drawn last frame (x, y, w, h in GUI pixels), by name. Clicking there is what a player does. */
    final java.util.Map<String, int[]> drawn = new java.util.HashMap<>();

    /** Test hook: where something was drawn (null if it isn't on screen). */
    public int[] rect(String key) {
        int[] r = drawn.get(key);
        return r == null ? null : px(r[0], r[1], r[2], r[3]);
    }

    int[] px(int x, int y, int w, int h) {
        float k = k();
        return new int[]{Math.round(x * k), Math.round(y * k), Math.round(w * k), Math.round(h * k)};
    }

    /** Test hook: how much smaller than the GUI scale the desktop is drawn (1 = not at all). */
    public float uiScale() { return k(); }

    /** Test hooks. */
    public boolean startMenuOpen() { return startMenu; }

    public boolean isBooted() { return booted(); }

    public boolean hasWindow(String app) { return find(app) != null; }

    public boolean minimised(String app) { Win w = find(app); return w != null && w.min; }

    public String sourceText() { return source == null ? "" : source.getValue(); }

    public boolean sourceFocused() { return source != null && source.isFocused(); }

    public int[] sourceBox() { return source == null || !source.isVisible() ? null : px(source.getX(), source.getY(), source.getWidth(), source.getHeight()); }

    public boolean asking() { return confirmOverwrite; }
    public boolean hasHint() { return controlHint() != null; }

    /** Test hook: the overwrite question's "No" then its "Yes" (x, y, w, h each). */
    public int[] askButtons() {
        int w = 220, h = 70, x = sx() + (sw() - w) / 2, y = sy() + (sh() - h) / 2;
        int[] no = px(x + w - 56, y + h - 16, 50, 12), yes = px(x + w - 110, y + h - 16, 50, 12);
        return new int[]{no[0], no[1], no[2], no[3], yes[0], yes[1], yes[2], yes[3]};
    }

    // the facility's palette: CRT blacks, beige plastic, amber and hazard yellow
    static final int BEZEL = 0xFFCBBF9F, BEZEL_D = 0xFF8D8268, BEZEL_L = 0xFFE6DCC0, DESK_TOP = 0xFF1C2A26, DESK_BOT = 0xFF0E1614,
            WIN = 0xFFC8C4B4, WIN_D = 0xFF6E6A5E, WIN_L = 0xFFF2EFE4, TITLE = 0xFF3A3524, TITLE_ON = 0xFF7A5A14, AMBER = 0xFFFFC23A,
            YELLOW = 0xFFF2D43C, TEXT = 0xFF1A1812, DIM = 0xFF55503F, RED = 0xFFC8321E, GREEN = 0xFF3EA84A, SCREEN_BG = 0xFF0A0F0C;

    static final String[] APPS = {"control", "burner", "info", "diag", "cameras"};

    /** A window: which program, where, how big, minimised or not. */
    static final class Win {
        final String app;
        int x, y, w, h;
        boolean min;

        Win(String app, int x, int y, int w, int h) {
            this.app = app;
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }
    }

    public DesktopScreen(CompoundTag data) {
        super(Component.translatable("rdd.backrooms.os.title"));
        this.d = data;
    }

    public long pos() {
        return d.getLongOr("pos", 0);
    }

    public void update(CompoundTag data) {
        d = data;
    }

    // the CRT's screen area
    /**
     * The desktop is laid out for at least 390 x 210; on a smaller GUI (a small window, or a high GUI scale) the whole thing is drawn
     * smaller, to fit, rather than with its windows squeezed until the buttons fall off them. 1 = full size.
     */
    float k() {
        return Math.min(1f, Math.min((width - 28) / 390f, (height - 30) / 210f));
    }

    /** The screen's size in the desktop's own units (what everything is laid out in). */
    int vw() { return Math.round(width / k()); }

    int vh() { return Math.round(height / k()); }

    int sx() { return (vw() - sw()) / 2; }

    int sy() { return Math.max(8, (vh() - sh()) / 2 - 4); }

    int sw() { return Math.min(vw() - 28, 520); }

    int sh() { return Math.min(vh() - 30, 320); }

    int taskY() { return sy() + sh() - 14; }

    boolean booted() { return ticks > 34; }

    /** How far apart the desktop's icons are (closer on a small screen, so they all fit above the taskbar). */
    int iconGap() { return Math.min(44, (sh() - 24) / APPS.length); }

    @Override
    protected void init() {
        source = new EditBox(font, 0, 0, 200, 14, Component.translatable("rdd.backrooms.os.burner.source"));
        source.setMaxLength(500);
        source.setHint(Component.translatable("rdd.backrooms.os.burner.hint"));
        title = new EditBox(font, 0, 0, 200, 14, Component.translatable("rdd.backrooms.os.burner.title_field"));
        title.setMaxLength(48);
        title.setHint(Component.translatable("rdd.backrooms.os.burner.title_hint"));
        addRenderableWidget(source);
        addRenderableWidget(title);
        layoutWidgets();
    }

    void send(String cmd, String arg, int value) {
        ClientPlayNetworking.send(new TapeNet.Command(BlockPos.of(pos()), cmd, arg, value));
    }

    @Override
    public void removed() {
        ClientPlayNetworking.send(new Rdd.Action(BlockPos.of(pos()), 3));
    }

    @Override
    public void tick() {
        ticks++;
        if (ticks == 35 && wins.isEmpty()) open("control");
        layoutWidgets();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---------------------------------------------------------------- windows

    Win find(String app) {
        for (Win w : wins) if (w.app.equals(app)) return w;
        return null;
    }

    public void open(String app) {
        Win w = find(app);
        if (w == null) {
            int[] size = switch (app) {
                case "control" -> new int[]{310, 182};
                case "burner" -> new int[]{310, 220};
                case "info" -> new int[]{240, 150};
                case "cameras" -> new int[]{330, 196};
                default -> new int[]{280, 200};
            };
            int n = wins.size();
            w = new Win(app, sx() + 84 + n * 16, sy() + 16 + n * 12, Math.min(size[0], sw() - 80), Math.min(size[1], sh() - 40));
            clampWin(w);
            wins.add(w);
        }
        w.min = false;
        wins.remove(w);
        wins.add(w);                                                         // to the front
        startMenu = false;
    }

    void clampWin(Win w) {
        w.x = Math.clamp(w.x, sx(), sx() + sw() - w.w);
        w.y = Math.clamp(w.y, sy(), taskY() - w.h);
    }

    Win top() {
        for (int i = wins.size() - 1; i >= 0; i--) if (!wins.get(i).min) return wins.get(i);
        return null;
    }

    /** Where the burner's text boxes go (inside its window, if it's up front enough to see). */
    void layoutWidgets() {
        if (source == null) return;
        Win b = find("burner");
        boolean show = booted() && b != null && !b.min && top() == b && !confirmOverwrite;
        source.setVisible(show); title.setVisible(show);
        if (!show) {
            source.setFocused(false);
            title.setFocused(false);
            return;
        }
        int cx = b.x + 8, cy = b.y + 16;
        source.setX(cx + 58);
        source.setY(cy + 30);
        source.setWidth(b.w - 74);
        title.setX(cx + 58);
        title.setY(cy + 48);
        title.setWidth(b.w - 74);
    }

    // ---------------------------------------------------------------- drawing

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        final int mx = g.mouseX(), my = g.mouseY();
        final float pt = net.minecraft.client.Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float k = k();
        if (k >= 1f) {
            drawScreen(g, mx, my, pt);
            return;
        }
        g.pose().pushMatrix();
        g.pose().scale(k, k);
        drawScreen(g, Math.round(mx / k), Math.round(my / k), pt);
        g.pose().popMatrix();
    }

    void drawScreen(GuiGraphicsExtractor g, int mx, int my, float pt) {
        drawn.clear();
        int x = sx(), y = sy(), w = sw(), h = sh();
        // the monitor: a chunky beige bezel, a badge, a power lamp
        g.fill(x - 12, y - 10, x + w + 12, y + h + 18, BEZEL);
        g.fill(x - 12, y - 10, x + w + 12, y - 8, BEZEL_L);
        g.fill(x - 12, y + h + 16, x + w + 12, y + h + 18, BEZEL_D);
        g.fill(x - 3, y - 3, x + w + 3, y + h + 3, BEZEL_D);
        g.text(font, Component.translatable("rdd.backrooms.os.badge").getString(), x, y + h + 6, 0xFF6A604A, false);
        g.fill(x + w - 10, y + h + 7, x + w - 4, y + h + 11, booted() || ticks % 6 < 3 ? 0xFF7CFF5A : 0xFF2A4A22);
        g.fill(x, y, x + w, y + h, SCREEN_BG);
        if (!booted()) {
            boot(g, x, y, w, h);
        } else {
            desktop(g, x, y, w, h, mx, my);
        }
        super.extractRenderState(g);
        if (booted() && confirmOverwrite) confirm(g, mx, my);
        if (net.lal.backrooms.momo.mind.client.PerceptionClient.staticNow() || d.getIntOr("anomaly", -1) == 0 && ticks % 40 < 6) staticOver(g, x, y, w, h);
        // the glass: scanlines, a faint roll, a little vignette
        for (int sy = y; sy < y + h; sy += 2) g.fill(x, sy, x + w, sy + 1, 0x22000000);
        int roll = y + (ticks * 3) % (h + 40) - 20;
        g.fill(x, Math.max(y, roll), x + w, Math.min(y + h, roll + 12), 0x0CFFFFFF);
        g.fill(x, y, x + w, y + 3, 0x40000000);
        g.fill(x, y + h - 3, x + w, y + h, 0x40000000);
    }

    void boot(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        String[] lines = {"FACILITY OS  v2.1  (c) Dept. of Spatial Research", "", "Memory test ........ 4096K OK", "Display ............ CRT-14 mono-amber",
                "Bus ................ RDD link " + (d.getBooleanOr("valid", false) ? "ESTABLISHED" : "NO RESPONSE"), "Tape drive ......... " + d.getStringOr("drive", "empty").toUpperCase(),
                "Loading desktop" + ".".repeat(1 + ticks % 4)};
        int shown = Math.min(lines.length, ticks / 4);
        for (int i = 0; i < shown; i++) g.text(font, lines[i], x + 8, y + 8 + i * 11, AMBER, false);
        if (ticks % 10 < 5) g.fill(x + 8, y + 10 + shown * 11, x + 14, y + 18 + shown * 11, AMBER);
    }

    void desktop(GuiGraphicsExtractor g, int x, int y, int w, int h, int mx, int my) {
        // the wallpaper: a dark gradient, a fine dither, the facility's mark
        for (int i = 0; i < h - 14; i += 4) {
            float t = i / (float) (h - 14);
            g.fill(x, y + i, x + w, y + Math.min(h - 14, i + 4), lerp(DESK_TOP, DESK_BOT, t));
        }
        for (int i = 0; i < h - 14; i += 6) for (int j = (i / 6) % 2 * 3; j < w; j += 6) g.fill(x + j, y + i, x + j + 1, y + i + 1, 0x18FFFFFF);
        String mark = Component.translatable("rdd.backrooms.os.mark").getString();
        g.text(font, mark, x + w - font.width(mark) - 10, y + h - 30, 0x30F2D43C, false);
        // icons
        for (int i = 0; i < APPS.length; i++) icon(g, i, x + 10, y + 10 + i * iconGap(), mx, my);
        // windows, back to front
        for (Win win : wins) if (!win.min) window(g, win, mx, my, win == top());
        taskbar(g, x, y, w, h, mx, my);
        if (startMenu) startMenu(g, mx, my);
    }

    static int lerp(int a, int b, float t) {
        int r = (int) Mth.lerp(t, (a >> 16) & 255, (b >> 16) & 255), gg = (int) Mth.lerp(t, (a >> 8) & 255, (b >> 8) & 255), bb = (int) Mth.lerp(t, a & 255, b & 255);
        return 0xFF000000 | r << 16 | gg << 8 | bb;
    }

    String appName(String app) {
        return Component.translatable("rdd.backrooms.os.app." + app).getString();
    }

    /** A program's icon: a little pixel picture and its name underneath. */
    void icon(GuiGraphicsExtractor g, int i, int x, int y, int mx, int my) {
        boolean hover = mx >= x && mx < x + 48 && my >= y && my < y + 40;
        drawn.put("icon:" + APPS[i], new int[]{x, y, 48, 40});
        if (hover) g.fill(x - 2, y - 2, x + 50, y + 40, 0x30F2D43C);
        int ix = x + 14, iy = y;
        switch (APPS[i]) {
            case "control" -> {                                               // the ring, with its window glowing
                g.fill(ix + 2, iy, ix + 18, iy + 20, 0xFF5A5448);
                g.fill(ix + 5, iy + 3, ix + 15, iy + 17, YELLOW);
                g.fill(ix + 7, iy + 5, ix + 13, iy + 15, 0xFFE8A82A);
                g.fill(ix, iy + 18, ix + 20, iy + 20, 0xFF2A2820);
            }
            case "burner" -> {                                                // a cassette
                g.fill(ix, iy + 3, ix + 20, iy + 17, 0xFF262420);
                g.fill(ix + 2, iy + 5, ix + 18, iy + 10, 0xFFE9E2C8);
                g.fill(ix + 4, iy + 11, ix + 8, iy + 15, 0xFF8A8270);
                g.fill(ix + 12, iy + 11, ix + 16, iy + 15, 0xFF8A8270);
                g.fill(ix + 16, iy, ix + 20, iy + 4, RED);
            }
            case "info" -> {                                                  // a tape with an "i"
                g.fill(ix, iy + 3, ix + 20, iy + 17, 0xFF262420);
                g.fill(ix + 2, iy + 5, ix + 18, iy + 15, 0xFFE9E2C8);
                g.fill(ix + 9, iy + 6, ix + 11, iy + 8, TEXT);
                g.fill(ix + 9, iy + 9, ix + 11, iy + 14, TEXT);
            }
            case "cameras" -> {                                               // a security camera on its bracket
                g.fill(ix + 1, iy + 4, ix + 15, iy + 11, 0xFFB8BCBC);
                g.fill(ix + 15, iy + 5, ix + 19, iy + 10, 0xFF2A2C2C);
                g.fill(ix + 16, iy + 6, ix + 18, iy + 9, 0xFF6AA0C8);
                g.fill(ix + 4, iy + 11, ix + 7, iy + 17, 0xFF6A6E6E);
                g.fill(ix + 1, iy + 16, ix + 10, iy + 19, 0xFF6A6E6E);
                if (ticks % 30 < 15) g.fill(ix + 2, iy + 5, ix + 4, iy + 7, RED);
            }
            default -> {                                                      // an oscilloscope trace
                g.fill(ix, iy + 1, ix + 20, iy + 19, 0xFF102018);
                for (int k = 0; k < 18; k++) {
                    int yy = iy + 10 + (int) (Math.sin((k + ticks * 0.3) * 0.8) * 5);
                    g.fill(ix + 1 + k, yy, ix + 2 + k, yy + 1, 0xFF7CFF5A);
                }
            }
        }
        String n = appName(APPS[i]);
        g.text(font, n, x + 24 - font.width(n) / 2, y + 24, 0xFFE8E2CC, true);
    }

    /** A bevelled box, raised or sunken. */
    void bevel(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int face, boolean sunken) {
        g.fill(x0, y0, x1, y1, face);
        int hi = sunken ? WIN_D : WIN_L, lo = sunken ? WIN_L : WIN_D;
        g.fill(x0, y0, x1, y0 + 1, hi);
        g.fill(x0, y0, x0 + 1, y1, hi);
        g.fill(x0, y1 - 1, x1, y1, lo);
        g.fill(x1 - 1, y0, x1, y1, lo);
    }

    boolean button(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, int mx, int my, int face) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
        bevel(g, x, y, x + w, y + h, hover ? lighten(face) : face, false);
        g.text(font, label, x + (w - font.width(label)) / 2, y + (h - 8) / 2, face == RED ? 0xFFFFFFFF : TEXT, false);
        return hover;
    }

    static int lighten(int c) {
        return lerp(c, 0xFFFFFFFF, 0.15f);
    }

    void window(GuiGraphicsExtractor g, Win w, int mx, int my, boolean focused) {
        g.fill(w.x + 3, w.y + 3, w.x + w.w + 3, w.y + w.h + 3, 0x60000000);   // shadow
        bevel(g, w.x, w.y, w.x + w.w, w.y + w.h, WIN, false);
        drawn.put("win:" + w.app, new int[]{w.x, w.y, w.w, w.h});
        drawn.put("title:" + w.app, new int[]{w.x, w.y, w.w - 26, 14});
        drawn.put("min:" + w.app, new int[]{w.x + w.w - 24, w.y + 3, 10, 9});
        drawn.put("close:" + w.app, new int[]{w.x + w.w - 13, w.y + 3, 10, 9});
        g.fill(w.x + 2, w.y + 2, w.x + w.w - 2, w.y + 13, focused ? TITLE_ON : TITLE);
        if (focused) for (int k = w.x + w.w - 60; k < w.x + w.w - 28; k += 6) g.fill(k, w.y + 4, k + 3, w.y + 11, 0x40F2D43C);   // hazard ticks
        g.text(font, appName(w.app), w.x + 5, w.y + 4, focused ? 0xFFFFF4C8 : 0xFFB8B09A, false);
        button(g, w.x + w.w - 24, w.y + 3, 10, 9, "_", mx, my, WIN);
        button(g, w.x + w.w - 13, w.y + 3, 10, 9, "x", mx, my, WIN);
        int cx = w.x + 6, cy = w.y + 17, cw = w.w - 12, ch = w.h - 22;
        switch (w.app) {
            case "control" -> control(g, cx, cy, cw, ch, mx, my);
            case "burner" -> burner(g, cx, cy, cw, ch, mx, my);
            case "info" -> info(g, cx, cy, cw, ch);
            case "cameras" -> cameras(g, cx, cy, cw, ch, mx, my);
            default -> diag(g, cx, cy, cw, ch);
        }
    }

    void taskbar(GuiGraphicsExtractor g, int x, int y, int w, int h, int mx, int my) {
        int ty = taskY();
        bevel(g, x, ty, x + w, y + h, WIN, false);
        drawn.put("start", new int[]{x + 2, ty + 2, 40, 10});
        button(g, x + 2, ty + 2, 40, 10, Component.translatable("rdd.backrooms.os.start").getString(), mx, my, startMenu ? 0xFFB8A87A : WIN);
        int bx = x + 46;
        for (Win win : wins) {
            String n = appName(win.app);
            int bw = Math.min(70, font.width(n) + 10);
            drawn.put("task:" + win.app, new int[]{bx, ty + 2, bw, 10});
            bevel(g, bx, ty + 2, bx + bw, ty + 12, win == top() ? 0xFFDAD4C0 : WIN, win == top());
            g.text(font, font.plainSubstrByWidth(n, bw - 6), bx + 3, ty + 3, TEXT, false);
            bx += bw + 2;
        }
        // the tray: power, the device's link, its field, and the clock
        int tx = x + w - 110;
        bevel(g, tx, ty + 2, x + w - 2, ty + 12, WIN, true);
        boolean on = d.getBooleanOr("on", false), valid = d.getBooleanOr("valid", false);
        lamp(g, tx + 4, ty + 4, on ? (d.getBooleanOr("overdrive", false) ? RED : GREEN) : 0xFF555044);
        lamp(g, tx + 14, ty + 4, valid ? GREEN : d.getIntOr("towers", 0) > 0 ? AMBER : RED);
        int field = d.getIntOr("fieldPct", 0);
        g.fill(tx + 24, ty + 9, tx + 24 + Math.max(1, field * 20 / 100), ty + 10, field > 0 ? YELLOW : 0xFF555044);
        g.fill(tx + 24, ty + 4, tx + 26, ty + 9, YELLOW);
        long time = minecraft != null && minecraft.level != null ? minecraft.level.getDefaultClockTime() : 0;
        long day = (time + 6000) % 24000;
        String clock = String.format("%02d:%02d", day / 1000, (day % 1000) * 60 / 1000);
        g.text(font, clock, x + w - 6 - font.width(clock), ty + 3, TEXT, false);
    }

    void lamp(GuiGraphicsExtractor g, int x, int y, int col) {
        g.fill(x, y, x + 6, y + 6, 0xFF2A2820);
        g.fill(x + 1, y + 1, x + 5, y + 5, col);
    }

    void startMenu(GuiGraphicsExtractor g, int mx, int my) {
        int x = sx() + 2, h = (APPS.length + 1) * 12 + 6, y = taskY() - h;
        bevel(g, x, y, x + 120, taskY(), WIN, false);
        g.fill(x + 2, y + 2, x + 12, taskY() - 2, TITLE_ON);
        for (int i = 0; i < APPS.length; i++) {
            int yy = y + 4 + i * 12;
            boolean hover = mx >= x + 14 && mx < x + 118 && my >= yy && my < yy + 12;
            drawn.put("menu:" + APPS[i], new int[]{x + 14, yy, 104, 12});
            if (hover) g.fill(x + 14, yy, x + 118, yy + 12, 0xFF7A5A14);
            g.text(font, appName(APPS[i]), x + 17, yy + 2, hover ? 0xFFFFF4C8 : TEXT, false);
        }
        int yy = y + 4 + APPS.length * 12;
        boolean hover = mx >= x + 14 && mx < x + 118 && my >= yy && my < yy + 12;
        drawn.put("menu:shutdown", new int[]{x + 14, yy, 104, 12});
        if (hover) g.fill(x + 14, yy, x + 118, yy + 12, 0xFF7A5A14);
        g.text(font, Component.translatable("rdd.backrooms.os.shutdown").getString(), x + 17, yy + 2, hover ? 0xFFFFF4C8 : TEXT, false);
    }

    // ---------------------------------------------------------------- the programs

    String stageName() {
        int st = d.getIntOr("stage", 0);
        if (!d.getBooleanOr("valid", false)) return Component.translatable("rdd.backrooms.screen.invalid").getString();
        if (st == 0) return Component.translatable("rdd.backrooms.status." + d.getStringOr("status", "idle")).getString();
        return Component.translatable("rdd.backrooms.stage." + st).getString();
    }

    /** A meter: label, a sunken bar, the value. */
    int meter(GuiGraphicsExtractor g, int x, int y, int w, String label, int pct, String value, int col) {
        g.text(font, label, x, y, TEXT, false);
        int bx = x + 70, bw = w - 70 - 46;
        bevel(g, bx, y, bx + bw, y + 8, 0xFF1A1812, true);
        g.fill(bx + 1, y + 1, bx + 1 + Math.max(0, Math.min(bw - 2, (bw - 2) * pct / 100)), y + 7, col);
        g.text(font, value, x + w - font.width(value), y, DIM, false);
        return y + 11;
    }

    /** A slider (0..max), with its track ticks; the knob follows the mouse while held. */
    int slider(GuiGraphicsExtractor g, int x, int y, int w, String key, String label, int value, int max, int mx, int my) {
        if (key.equals(sliding)) value = slideValue;
        g.text(font, label, x, y + 1, TEXT, false);
        int bx = x + 70, bw = w - 70 - 46;
        bevel(g, bx, y + 3, bx + bw, y + 7, 0xFF2A2820, true);
        if (max > 100) {                                                     // the overdrive zone, past 100
            int ox = bx + bw * 100 / max;
            g.fill(ox, y + 3, bx + bw, y + 7, 0xFF7A1E14);
        }
        for (int k = 0; k <= 10; k++) g.fill(bx + bw * k / 10, y + 8, bx + bw * k / 10 + 1, y + 10, DIM);
        int kx = bx + bw * value / max;
        drawn.put("slider:" + key, new int[]{bx, y, bw, 11});
        bevel(g, kx - 3, y, kx + 4, y + 11, key.equals(sliding) ? 0xFFF2D43C : 0xFFDAD4C0, false);
        g.text(font, value + "%", x + w - font.width(value + "%"), y + 1, value > 100 ? RED : TEXT, false);
        return y + 15;
    }

    int[] sliderTrack(Win w, int row) {
        int cx = w.x + 6, cw = w.w - 12;
        return new int[]{cx + 70, w.y + 17 + CTL_SLIDERS + row * 15, cw - 70 - 46};
    }

    /** Why nothing seems to be happening in RDD CONTROL (no power set, or a stage held short of the power it needs), or null. */
    Component controlHint() {
        if (!d.getBooleanOr("valid", false)) return null;
        int st = d.getIntOr("stage", 0), pw = d.getIntOr("powerPct", 0);
        if (d.getBooleanOr("on", false) && pw <= 0) return Component.translatable("rdd.backrooms.os.control.hint_power");
        if (st >= 1 && st < net.lal.backrooms.rdd.RddController.OPEN) {
            int need = net.lal.backrooms.rdd.RddController.powerFor(st + 1);
            if (pw < need) return Component.translatable("rdd.backrooms.os.control.hint_hold", st, need);
        }
        return null;
    }

    void control(GuiGraphicsExtractor g, int x, int y, int w, int h, int mx, int my) {
        boolean on = d.getBooleanOr("on", false);
        // the switch, and what it's doing
        bevel(g, x, y, x + 34, y + 16, 0xFF2A2820, true);
        drawn.put("ctl:switch", new int[]{x, y, 34, 16});
        g.fill(on ? x + 17 : x + 2, y + 2, on ? x + 32 : x + 17, y + 14, on ? GREEN : 0xFF8A8270);
        g.text(font, on ? "ON" : "OFF", on ? x + 19 : x + 4, y + 4, 0xFFFFFFFF, false);
        g.text(font, "> " + stageName(), x + 40, y + 4, d.getBooleanOr("valid", false) ? TEXT : RED, false);
        int y0 = y;
        y = y0 + 20;
        Component hint = controlHint();
        Component note = hint != null ? hint : Component.translatable("rdd.backrooms.os.control.drive");
        for (FormattedCharSequence l : font.split(note, w).subList(0, Math.min(2, font.split(note, w).size()))) {
            g.text(font, l, x, y, hint != null ? AMBER : DIM, false);
            y += 10;
        }
        y = y0 + CTL_SLIDERS;
        y = slider(g, x, y, w, "power", Component.translatable("rdd.backrooms.os.control.power").getString(), d.getIntOr("powerPct", 0), 120, mx, my);
        y = slider(g, x, y, w, "field", Component.translatable("rdd.backrooms.os.control.field").getString(), d.getIntOr("fieldPct", 0), 100, mx, my);
        int ideal = d.getIntOr("idealField", 0);
        g.text(font, Component.translatable("rdd.backrooms.os.control.match", ideal).getString(), x + 70, y - 2, d.getIntOr("mismatch", 0) > 20 ? RED : DIM, false);
        y += 10;
        int stab = d.getIntOr("stability", 100), heat = d.getIntOr("heat", 0);
        y = meter(g, x, y, w, Component.translatable("rdd.backrooms.screen.stability").getString(), stab, stab + "%", stab < 30 ? RED : stab < 60 ? AMBER : GREEN);
        int input = d.getIntOr("input", 0), cap = Math.max(1, d.getIntOr("powerCap", 1));
        y = meter(g, x, y, w, Component.translatable("rdd.backrooms.os.control.input").getString(), Math.min(100, input * 5), input + " /t", AMBER);
        y = meter(g, x, y, w, Component.translatable("rdd.backrooms.os.control.buffer").getString(), d.getIntOr("power", 0) * 100 / cap, d.getIntOr("power", 0) + "", YELLOW);
        y = meter(g, x, y, w, Component.translatable("rdd.backrooms.os.control.temp").getString(), heat, d.getIntOr("temperature", 18) + " C", heat > 75 ? RED : AMBER);
        String link = Component.translatable("rdd.backrooms.os.control.link", d.getIntOr("wiredTowers", 0), d.getBooleanOr("generator", false) ? "OK" : "-").getString();
        g.text(font, font.plainSubstrByWidth(link, w), x, y + 1, d.getBooleanOr("valid", false) ? GREEN : RED, false);
        // emergency shutdown, and diagnostics
        int by = y0 + CTL_BUTTONS;
        drawn.put("ctl:emergency", new int[]{x + w - 88, by, 88, 12});
        drawn.put("ctl:diag", new int[]{x + w - 150, by, 58, 12});
        button(g, x + w - 88, by, 88, 12, Component.translatable("rdd.backrooms.os.control.emergency").getString(), mx, my, RED);
        button(g, x + w - 150, by, 58, 12, Component.translatable("rdd.backrooms.os.control.diag").getString(), mx, my, WIN);
        g.text(font, Component.translatable("rdd.backrooms.os.control.keys").getString(), x, by + 2, DIM, false);
    }

    /** RDD CONTROL's rows (from the top of its contents): the sliders, and the buttons along the bottom. */
    static final int CTL_SLIDERS = 42, CTL_BUTTONS = 140;

    void burner(GuiGraphicsExtractor g, int x, int y, int w, int h, int mx, int my) {
        String drive = d.getStringOr("drive", "empty");
        int burnTick = d.getIntOr("burnTick", 0), burnLength = d.getIntOr("burnLength", 0);
        // the drive
        bevel(g, x, y, x + 52, y + 26, 0xFF2A2820, true);
        if (!drive.equals("empty")) {
            g.fill(x + 6, y + 5, x + 46, y + 21, 0xFF262420);
            g.fill(x + 8, y + 7, x + 44, y + 12, drive.equals("blank") ? 0xFFE9E2C8 : 0xFFF2D43C);
            int spin = burnLength > 0 ? (ticks % 4) : 0;
            g.fill(x + 12 + spin % 2, y + 14, x + 18, y + 19, 0xFF8A8270);
            g.fill(x + 34, y + 14 + spin / 2, x + 40, y + 19, 0xFF8A8270);
        }
        String status = Component.translatable("rdd.backrooms.os.burner.drive." + drive).getString();
        g.text(font, status, x + 58, y + 2, drive.equals("empty") ? RED : TEXT, false);
        if (drive.equals("burned")) g.text(font, font.plainSubstrByWidth("\"" + d.getStringOr("tape_title", "") + "\"", w - 60), x + 58, y + 13, DIM, false);
        // the inputs (EditBoxes, drawn by the screen) and their labels
        g.text(font, Component.translatable("rdd.backrooms.os.burner.source").getString(), x, y + 33, TEXT, false);
        g.text(font, Component.translatable("rdd.backrooms.os.burner.title_field").getString(), x, y + 51, TEXT, false);
        // the folder's files
        int ly = y + 68;
        g.text(font, Component.translatable("rdd.backrooms.os.burner.files").getString(), x, ly, DIM, false);
        ly += 10;
        int listH = h - (ly - y) - 30;
        bevel(g, x, ly, x + w, ly + listH, 0xFFF4F0E2, true);
        List<? extends Tag> lib = d.getListOrEmpty("library");
        if (lib.isEmpty()) {
            for (FormattedCharSequence l : font.split(Component.translatable("rdd.backrooms.os.burner.no_files"), w - 6))
                if (ly + 3 < ly + listH - 8) { g.text(font, l, x + 3, ly + 3, DIM, false); ly += 9; }
        } else {
            int row = 0;
            for (Tag t : lib) {
                if (!(t instanceof CompoundTag c)) continue;
                int ry = ly + 2 + row * 10;
                if (ry > ly + listH - 10) break;
                String name = c.getStringOr("name", "") + "." + c.getStringOr("ext", "");
                int secs = c.getIntOr("seconds", 0);
                boolean sel = name.equals(selectedFile);
                drawn.put("burner:file:" + row, new int[]{x, ry - 1, w, 10});
                if (sel) g.fill(x + 1, ry - 1, x + w - 1, ry + 9, 0xFF7A5A14);
                g.text(font, font.plainSubstrByWidth(name, w - 60), x + 3, ry, sel ? 0xFFFFF4C8 : TEXT, false);
                String len = secs > 0 ? String.format("%d:%02d", secs / 60, secs % 60) : (c.getLongOr("size", 0) / 1024) + "K";
                g.text(font, len, x + w - 4 - font.width(len), ry, sel ? 0xFFFFF4C8 : DIM, false);
                row++;
            }
        }
        // progress, the message, burn and eject
        int by = y + h - 26;
        int pct = burnLength > 0 ? burnTick * 100 / burnLength : 0;
        bevel(g, x, by, x + w - 104, by + 10, 0xFF1A1812, true);
        for (int k = 0; k < (w - 106) * pct / 100; k += 5) g.fill(x + 1 + k, by + 1, x + 1 + Math.min(k + 4, w - 106), by + 9, AMBER);
        String msg = d.getStringOr("burnMsg", "");
        String shown = burnLength > 0 ? Component.translatable("rdd.backrooms.os.burner.burning", d.getStringOr("burning", ""), pct).getString()
                : msg.isEmpty() ? "" : Component.translatable(msg).getString();
        g.text(font, font.plainSubstrByWidth(shown, w), x, by + 13, msg.contains(".err.") ? RED : msg.endsWith("done") ? GREEN : DIM, false);
        drawn.put("burner:burn", new int[]{x + w - 100, by - 1, 48, 12});
        drawn.put("burner:eject", new int[]{x + w - 48, by - 1, 48, 12});
        button(g, x + w - 100, by - 1, 48, 12, Component.translatable("rdd.backrooms.os.burner.burn").getString(), mx, my, burnLength > 0 ? 0xFF9A9480 : YELLOW);
        button(g, x + w - 48, by - 1, 48, 12, Component.translatable("rdd.backrooms.os.burner.eject").getString(), mx, my, WIN);
    }

    void info(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        String drive = d.getStringOr("drive", "empty");
        if (!drive.equals("burned")) {
            g.text(font, Component.translatable("rdd.backrooms.os.burner.drive." + drive).getString(), x, y, DIM, false);
            return;
        }
        String svc = Component.translatable("cassette.backrooms.service." + d.getStringOr("tape_service", "file")).getString();
        int secs = d.getIntOr("tape_seconds", 0);
        long burned = d.getLongOr("tape_burned", 0);
        String[][] rows = {
                {"rdd.backrooms.os.info.title", d.getStringOr("tape_title", "")},
                {"rdd.backrooms.os.info.artist", d.getStringOr("tape_artist", "").isEmpty() ? "-" : d.getStringOr("tape_artist", "")},
                {"rdd.backrooms.os.info.id", "#" + d.getStringOr("tape_id", "")},
                {"rdd.backrooms.os.info.source", svc},
                {"rdd.backrooms.os.info.link", d.getStringOr("tape_source", "")},
                {"rdd.backrooms.os.info.length", secs > 0 ? String.format("%d:%02d", secs / 60, secs % 60) : "-"},
                {"rdd.backrooms.os.info.size", d.getLongOr("tape_size", 0) > 0 ? d.getLongOr("tape_size", 0) / 1024 + " KB" : "-"},
                {"rdd.backrooms.os.info.burned", burned > 0 ? new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm").format(new java.util.Date(burned)) : "-"}};
        for (String[] r : rows) {
            g.text(font, Component.translatable(r[0]).getString(), x, y, DIM, false);
            g.text(font, font.plainSubstrByWidth(r[1], w - 62), x + 62, y, TEXT, false);
            y += 11;
        }
        if (d.getStringOr("tape_kind", "").equals("link"))
            for (FormattedCharSequence l : font.split(Component.translatable("rdd.backrooms.os.info.link_note"), w)) { g.text(font, l, x, y + 2, DIM, false); y += 9; }
    }

    void diag(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        int end = y + h;
        String[][] checks = {
                {"rdd.backrooms.os.diag.frame", d.getBooleanOr("valid", false) ? "OK" : "FAULT"},
                {"rdd.backrooms.os.diag.towers", d.getIntOr("towers", 0) + "/2, " + d.getIntOr("wiredTowers", 0) + " wired"},
                {"rdd.backrooms.os.diag.generator", d.getBooleanOr("generator", false) ? "OK" : "NONE"},
                {"rdd.backrooms.os.diag.cradle", d.getIntOr("cradle", 0) + "/8" + (d.getIntOr("cradle", 0) == 8 ? " OK" : "")},
                {"rdd.backrooms.os.diag.heat", d.getIntOr("heat", 0) + "%"},
                {"rdd.backrooms.os.diag.sync", d.getIntOr("sync", 0) + "%"},
                {"rdd.backrooms.os.diag.dest", d.getStringOr("dest", "-")}};
        for (String[] c : checks) {
            g.text(font, Component.translatable(c[0]).getString(), x, y, DIM, false);
            g.text(font, c[1], x + 90, y, c[1].equals("FAULT") || c[1].equals("NONE") ? RED : TEXT, false);
            y += 10;
        }
        y += 2;
        var cm = d.getListOrEmpty("cradleMissing");
        if (!cm.isEmpty() && cm.size() < 8) {                                // part of a cradle built: where the rest go
            StringBuilder sb = new StringBuilder(Component.translatable("rdd.backrooms.os.diag.cradle_missing").getString());
            for (Tag t : cm) sb.append(" [").append(t.asString().orElse("")).append("]");
            for (FormattedCharSequence l : font.split(Component.literal(sb.toString()), w)) {
                if (y > end - 9) return;
                g.text(font, l, x, y, DIM, false);
                y += 9;
            }
        }
        for (Tag t : d.getListOrEmpty("problems"))
            for (FormattedCharSequence l : font.split(Component.literal("! " + t.asString().orElse("")), w)) {
                if (y > end - 9) return;
                g.text(font, l, x, y, RED, false);
                y += 9;
            }
        String presence = d.getStringOr("presence", "");
        if (!presence.isEmpty() && ticks % 20 < 14) {
            g.text(font, font.plainSubstrByWidth(presence, w), x, y, RED, false);
            y += 10;
        }
        g.horizontalLine(x, x + w, y + 1, WIN_D);
        y += 4;
        for (Tag t : d.getListOrEmpty("log"))
            for (FormattedCharSequence l : font.split(Component.literal(t.asString().orElse("")), w)) {
                if (y > end - 9) return;
                g.text(font, l, x, y, TEXT, false);
                y += 9;
            }
    }

    /** Static over the whole screen: snow, torn lines. */
    void staticOver(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        java.util.Random r = new java.util.Random(ticks * 7919L);
        for (int k = 0; k < 900; k++) {
            int px = x + r.nextInt(w), py = y + r.nextInt(h), c = r.nextInt(256);
            g.fill(px, py, px + 2, py + 1, 0xA0000000 | c << 16 | c << 8 | c);
        }
        for (int k = 0; k < 4; k++) {
            int ly = y + r.nextInt(h);
            g.fill(x, ly, x + w, ly + 1 + r.nextInt(3), 0x50FFFFFF);
        }
    }

    /** The cameras linked to this computer, as the machine reports them. */
    List<BlockPos> cameraList() {
        List<BlockPos> out = new ArrayList<>();
        for (Tag t : d.getListOrEmpty("cameras")) t.asLong().ifPresent(l -> out.add(BlockPos.of(l)));
        return out;
    }

    /** Someone (she) has put a camera on: the program opens on it. */
    public void showCamera(BlockPos cam) {
        if (!booted()) return;
        int i = cameraList().indexOf(cam);
        if (i >= 0) camIndex = i;
        open("cameras");
    }

    /** Test hook: cameras the computer reports. */
    public int cameraCount() {
        return cameraList().size();
    }

    /** Test hook: the program in front. */
    public String topApp() {
        Win w = top();
        return w == null ? "" : w.app;
    }

    /** Test hook. */
    public int camIndex() {
        return camIndex;
    }

    void cameras(GuiGraphicsExtractor g, int x, int y, int w, int h, int mx, int my) {
        List<BlockPos> cams = cameraList();
        if (cams.isEmpty()) {
            for (FormattedCharSequence l : font.split(Component.translatable("rdd.backrooms.os.cameras.none"), w)) { g.text(font, l, x, y, DIM, false); y += 9; }
            return;
        }
        camIndex = Math.clamp(camIndex, 0, cams.size() - 1);
        int lw = 44;
        for (int i = 0; i < cams.size(); i++) {
            int by = y + i * 14;
            if (by + 12 > y + h) break;
            button(g, x, by, lw, 12, "CAM " + (i + 1), mx, my, i == camIndex ? YELLOW : WIN);
        }
        BlockPos cam = cams.get(camIndex);
        bevel(g, x + lw + 4, y, x + w, y + h, 0xFF050605, true);
        CameraFeed.draw(g, font, x + lw + 5, y + 1, w - lw - 6, h - 2, cam, "CAM " + (camIndex + 1), d.getIntOr("anomaly", -1) == 0, ticks);
    }

    void confirm(GuiGraphicsExtractor g, int mx, int my) {
        int w = 220, h = 70, x = sx() + (sw() - w) / 2, y = sy() + (sh() - h) / 2;
        g.fill(x + 3, y + 3, x + w + 3, y + h + 3, 0x80000000);
        bevel(g, x, y, x + w, y + h, WIN, false);
        g.fill(x + 2, y + 2, x + w - 2, y + 13, RED);
        g.text(font, Component.translatable("rdd.backrooms.os.burner.confirm_title").getString(), x + 5, y + 4, 0xFFFFFFFF, false);
        int ty = y + 18;
        for (FormattedCharSequence l : font.split(Component.translatable("rdd.backrooms.os.burner.confirm", d.getStringOr("tape_title", "")), w - 10)) {
            g.text(font, l, x + 5, ty, TEXT, false);
            ty += 9;
        }
        button(g, x + w - 110, y + h - 16, 50, 12, Component.translatable("gui.yes").getString(), mx, my, RED);
        button(g, x + w - 56, y + h - 16, 50, 12, Component.translatable("gui.no").getString(), mx, my, WIN);
    }

    // ---------------------------------------------------------------- input

    static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** A mouse event in the desktop's own units. */
    MouseButtonEvent scaled(MouseButtonEvent e) {
        float k = k();
        return k >= 1f ? e : new MouseButtonEvent(e.x() / k, e.y() / k, e.buttonInfo());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent raw, boolean doubled) {
        MouseButtonEvent e = scaled(raw);
        double mx = e.x(), my = e.y();
        if (!booted() || e.button() != 0) return super.mouseClicked(e, doubled);
        if (confirmOverwrite) {
            int w = 220, h = 70, x = sx() + (sw() - w) / 2, y = sy() + (sh() - h) / 2;
            if (in(mx, my, x + w - 110, y + h - 16, 50, 12)) { burn(1); confirmOverwrite = false; }
            else if (in(mx, my, x + w - 56, y + h - 16, 50, 12)) confirmOverwrite = false;
            return true;
        }
        // the start menu
        int ty = taskY();
        boolean menuWasOpen = startMenu;
        if (startMenu) {
            int x = sx() + 2, h = (APPS.length + 1) * 12 + 6, y = ty - h;
            if (in(mx, my, x, y, 120, h)) {
                int i = (int) ((my - y - 4) / 12);
                if (i >= 0 && i < APPS.length) open(APPS[i]);
                else if (i == APPS.length) onClose();
                startMenu = false;
                return true;
            }
            startMenu = false;
        }
        // the taskbar
        if (in(mx, my, sx(), ty, sw(), 14)) {
            if (in(mx, my, sx() + 2, ty + 2, 40, 10)) startMenu = !menuWasOpen;                // (the menu's already been closed above: clicking Start with it up shuts it)
            int bx = sx() + 46;
            for (Win win : new ArrayList<>(wins)) {
                int bw = Math.min(70, font.width(appName(win.app)) + 10);
                if (in(mx, my, bx, ty + 2, bw, 10)) {
                    if (win == top()) win.min = true;
                    else open(win.app);
                }
                bx += bw + 2;
            }
            return true;
        }
        // windows, front first
        for (int i = wins.size() - 1; i >= 0; i--) {
            Win w = wins.get(i);
            if (w.min || !in(mx, my, w.x, w.y, w.w, w.h)) continue;
            if (w != top()) open(w.app);
            if (in(mx, my, w.x + w.w - 13, w.y + 3, 10, 9)) { wins.remove(w); return true; }
            if (in(mx, my, w.x + w.w - 24, w.y + 3, 10, 9)) { w.min = true; return true; }
            if (my < w.y + 14) {
                dragging = w;
                dragDX = (int) mx - w.x;
                dragDY = (int) my - w.y;
                return true;
            }
            if (clickIn(w, mx, my)) return true;
            for (EditBox box : new EditBox[]{source, title})                    // the text boxes (focused here: the widgets' own click wants a different button than the left one)
                if (box.isVisible() && box.isMouseOver(mx, my)) {
                    setFocused(box);
                    box.onClick(e, doubled);
                    return true;
                }
            setFocused(null);
            return true;
        }
        // icons: double-click to open
        for (int i = 0; i < APPS.length; i++) {
            if (in(mx, my, sx() + 10, sy() + 10 + i * iconGap(), 48, 40)) {
                long now = System.currentTimeMillis();
                if (lastClickIcon == i && (now - lastClick < 450 || doubled)) open(APPS[i]);                // (two clicks on the same icon; a quick click elsewhere before it isn't half of one)
                lastClick = now;
                lastClickIcon = i;
                return true;
            }
        }
        return super.mouseClicked(e, doubled);
    }

    /** A click inside a program. */
    boolean clickIn(Win w, double mx, double my) {
        int x = w.x + 6, y = w.y + 17, cw = w.w - 12, ch = w.h - 22;
        switch (w.app) {
            case "control" -> {
                if (in(mx, my, x, y, 34, 16)) { send("set", "on", d.getBooleanOr("on", false) ? 0 : 1); return true; }
                for (int row = 0; row < 2; row++) {
                    int[] t = sliderTrack(w, row);
                    if (in(mx, my, t[0] - 4, t[1], t[2] + 8, 12)) {
                        sliding = row == 0 ? "power" : "field";
                        slide(mx, w);
                        return true;
                    }
                }
                int by = y + CTL_BUTTONS;
                if (in(mx, my, x + cw - 88, by, 88, 12)) { ClientPlayNetworking.send(new Rdd.Action(BlockPos.of(pos()), 1)); return true; }
                if (in(mx, my, x + cw - 150, by, 58, 12)) { open("diag"); return true; }
            }
            case "burner" -> {
                int by = y + ch - 26;
                if (in(mx, my, x + cw - 100, by - 1, 48, 12)) { burn(0); return true; }
                if (in(mx, my, x + cw - 48, by - 1, 48, 12)) { send("eject", "", 0); return true; }
                int ly = y + 78;
                List<? extends Tag> lib = d.getListOrEmpty("library");
                if (my >= ly + 2 && mx >= x && mx < x + cw) {
                    int row = (int) ((my - ly - 2) / 10);
                    if (row >= 0 && row < lib.size() && lib.get(row) instanceof CompoundTag c) {
                        selectedFile = c.getStringOr("name", "") + "." + c.getStringOr("ext", "");
                        source.setValue(selectedFile);
                        return true;
                    }
                }
            }
            case "cameras" -> {
                List<BlockPos> cams = cameraList();
                for (int i = 0; i < cams.size(); i++)
                    if (in(mx, my, x, y + i * 14, 44, 12)) { camIndex = i; return true; }
            }
            default -> {}
        }
        return false;
    }

    void burn(int flags) {
        String src = source.getValue().trim();
        if (src.isEmpty()) return;
        if (flags == 0 && d.getStringOr("drive", "").equals("burned")) {        // a tape with something on it already: ask first
            confirmOverwrite = true;
            return;
        }
        send("burn", src + "\n" + title.getValue().trim(), flags);
    }

    void slide(double mx, Win w) {
        int[] t = sliderTrack(w, sliding.equals("power") ? 0 : 1);
        int max = sliding.equals("power") ? 120 : 100;
        slideValue = Math.clamp((int) Math.round((mx - t[0]) / t[2] * max), 0, max);
        long now = System.currentTimeMillis();
        if (now - lastSent > 150) {
            send("set", sliding, slideValue);
            lastSent = now;
        }
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent raw, double rdx, double rdy) {
        MouseButtonEvent e = scaled(raw);
        double dx = rdx / (k() >= 1f ? 1 : k()), dy = rdy / (k() >= 1f ? 1 : k());
        if (dragging != null) {
            dragging.x = (int) e.x() - dragDX;
            dragging.y = (int) e.y() - dragDY;
            clampWin(dragging);
            layoutWidgets();
            return true;
        }
        if (sliding != null) {
            Win w = find("control");
            if (w != null) slide(e.x(), w);
            return true;
        }
        return super.mouseDragged(e, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent raw) {
        MouseButtonEvent e = scaled(raw);
        if (sliding != null) {
            send("set", sliding, slideValue);
            sliding = null;
        }
        dragging = null;
        return super.mouseReleased(e);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (confirmOverwrite && e.key() == 256) {                             // escape closes the question first
            confirmOverwrite = false;
            return true;
        }
        if (e.key() == 256) {                                                 // escape closes the computer (even with a text box focused)
            onClose();
            return true;
        }
        // RDD CONTROL from the keyboard (as well as the mouse): O switches it on and off, the arrows move POWER (up, down) and FIELD (right, left)
        if (booted() && !confirmOverwrite && find("control") != null && !(source != null && source.isFocused()) && !(title != null && title.isFocused())) {
            int pw = d.getIntOr("powerPct", 0), fd = d.getIntOr("fieldPct", 0);
            switch (e.key()) {
                case 79 -> { send("set", "on", d.getBooleanOr("on", false) ? 0 : 1); return true; }
                case 265 -> { send("set", "power", Math.min(net.lal.backrooms.rdd.RddController.MAX_POWER, pw + 5)); return true; }
                case 264 -> { send("set", "power", Math.max(0, pw - 5)); return true; }
                case 262 -> { send("set", "field", Math.min(100, fd + 5)); return true; }
                case 263 -> { send("set", "field", Math.max(0, fd - 5)); return true; }
                default -> {}
            }
        }
        return super.keyPressed(e);
    }

    @Override
    public boolean charTyped(CharacterEvent e) {
        return super.charTyped(e);
    }
}
