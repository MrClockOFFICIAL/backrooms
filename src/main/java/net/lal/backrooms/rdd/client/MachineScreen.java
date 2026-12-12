package net.lal.backrooms.rdd.client;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.rdd.Rdd;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * The machine's computer screen, in its computer's style: a green text terminal (rudimentary), an amber CRT with gauges
 * (intermediate), or a clean blue diagnostic display (advanced). Power, stability, synchronisation, heat, destination, progress,
 * the rift's time left, what's wrong with the build, the experiment log; switch on and emergency shutdown.
 */
public class MachineScreen extends Screen {
    private CompoundTag d;
    private int ticks;

    public MachineScreen(CompoundTag data) {
        super(Component.translatable("rdd.backrooms.screen.title"));
        this.d = data;
    }

    public long pos() {
        return d.getLongOr("pos", 0);
    }

    public void update(CompoundTag data) {
        d = data;
    }

    int style() {
        return Math.max(1, Math.min(3, d.getIntOr("screen", 1)));
    }

    int fg() { return switch (style()) { case 1 -> 0xFF4CFF6A; case 2 -> 0xFFFFB347; default -> 0xFF8FD3FF; }; }

    int dim() { return switch (style()) { case 1 -> 0xFF1F7A2E; case 2 -> 0xFF8A5A1E; default -> 0xFF2D5E86; }; }

    int bg() { return switch (style()) { case 1 -> 0xF0040A05; case 2 -> 0xF0140C04; default -> 0xF0060E18; }; }

    int W() { return style() == 1 ? 260 : 320; }

    int H() { return 200; }

    @Override
    protected void init() {
        int x = (width - W()) / 2, y = (height - H()) / 2 + H() + 4;
        addRenderableWidget(Button.builder(Component.translatable("rdd.backrooms.screen.activate"), b -> act(0)).bounds(x, y, 90, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("rdd.backrooms.screen.shutdown"), b -> act(1)).bounds(x + W() / 2 - 45, y, 90, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(x + W() - 60, y, 60, 20).build());
    }

    void act(int a) {
        ClientPlayNetworking.send(new Rdd.Action(BlockPos.of(pos()), a));
    }

    @Override
    public void removed() {
        ClientPlayNetworking.send(new Rdd.Action(BlockPos.of(pos()), 3));
    }

    @Override
    public void tick() {
        ticks++;
    }

    static String stageName(int s) {
        return Component.translatable("rdd.backrooms.stage." + s).getString();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        final int mx = g.mouseX(), my = g.mouseY();
        final float pt = net.minecraft.client.Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
        super.extractRenderState(g);
        int w = W(), h = H(), x = (width - w) / 2, y = (height - h) / 2, fg = fg(), dim = dim();
        int style = style();
        g.fill(x - 3, y - 3, x + w + 3, y + h + 3, style == 3 ? 0xFF9AA6B2 : style == 2 ? 0xFF3A3026 : 0xFF2A2A24);
        g.fill(x, y, x + w, y + h, bg());
        if (style < 3) for (int sy = y + (ticks % 2); sy < y + h; sy += 2) g.fill(x, sy, x + w, sy + 1, 0x30000000);   // scanlines
        int tier = d.getIntOr("tier", 1), stage = d.getIntOr("stage", 0);
        String head = Component.translatable("rdd.backrooms.screen.head." + style).getString();
        g.text(font, head, x + 6, y + 5, fg, false);
        g.text(font, Component.translatable("rdd.backrooms.tier." + tier).getString(), x + w - 6 - font.width(Component.translatable("rdd.backrooms.tier." + tier).getString()), y + 5, dim, false);
        g.horizontalLine(x + 4, x + w - 4, y + 15, dim);
        int ly = y + 20;
        boolean valid = d.getBooleanOr("valid", false), allowed = d.getBooleanOr("allowed", true);
        String cursor = (ticks / 10) % 2 == 0 ? "_" : " ";
        // status line
        String status = !allowed ? Component.translatable("rdd.backrooms.incompatible").getString()
                : !valid ? Component.translatable("rdd.backrooms.screen.invalid").getString()
                : stage == 0 ? Component.translatable("rdd.backrooms.status." + d.getStringOr("status", "idle")).getString()
                : stageName(stage);
        g.text(font, "> " + status + (style == 1 ? cursor : ""), x + 6, ly, !allowed || !valid ? 0xFFFF6A5A : fg, false);
        ly += 12;
        if (!valid || !allowed) {
            List<String> probs = new ArrayList<>();
            for (Tag t : d.getListOrEmpty("problems")) probs.add(t.asString().orElse(""));
            for (String p : probs) {
                for (FormattedCharSequence l : font.split(Component.literal("- " + p), w - 14)) {
                    if (ly > y + h - 12) break;
                    g.text(font, l, x + 8, ly, dim, false);
                    ly += 10;
                }
            }
            return;
        }
        // readings
        int power = d.getIntOr("power", 0), cap = Math.max(1, d.getIntOr("powerCap", 1));
        ly = bar(g, x, ly, w, Component.translatable("rdd.backrooms.screen.power").getString(), power * 100 / cap, power + " / " + cap + (stage > 0 ? "  -" + d.getIntOr("draw", 0) + "/t" : ""), fg, dim, style);
        if (style >= 2 || stage > 0) {
            ly = bar(g, x, ly, w, Component.translatable("rdd.backrooms.screen.stability").getString(), d.getIntOr("stability", 100), d.getIntOr("stability", 100) + "%", fg, dim, style);
            ly = bar(g, x, ly, w, Component.translatable("rdd.backrooms.screen.sync").getString(), d.getIntOr("sync", 0), d.getIntOr("sync", 0) + "%", fg, dim, style);
        }
        int heat = d.getIntOr("heat", 0);
        ly = bar(g, x, ly, w, Component.translatable("rdd.backrooms.screen.heat").getString(), heat, heat + "%", heat > 75 ? 0xFFFF6A5A : fg, dim, style);
        ly = bar(g, x, ly, w, Component.translatable("rdd.backrooms.screen.progress").getString(), d.getIntOr("progress", 0), d.getIntOr("progress", 0) + "%", fg, dim, style);
        g.text(font, Component.translatable("rdd.backrooms.screen.dest", d.getStringOr("dest", "-")).getString(), x + 6, ly, fg, false);
        ly += 10;
        int left = d.getIntOr("riftLeft", 0);
        String timing = stage == 5 ? Component.translatable("rdd.backrooms.screen.rift_left", left / 60, String.format("%02d", left % 60)).getString()
                : Component.translatable("rdd.backrooms.screen.timings", d.getIntOr("activationSeconds", 0), d.getIntOr("riftSeconds", 0)).getString();
        g.text(font, timing, x + 6, ly, dim, false);
        ly += 10;
        StringBuilder mods = new StringBuilder();
        for (Tag t : d.getListOrEmpty("modules")) mods.append(mods.isEmpty() ? "" : ", ").append(Component.translatable("rdd.backrooms.module." + t.asString().orElse("")).getString());
        if (!mods.isEmpty()) {
            g.text(font, Component.translatable("rdd.backrooms.screen.modules", mods.toString()).getString(), x + 6, ly, dim, false);
            ly += 10;
        }
        // the experiment log
        g.horizontalLine(x + 4, x + w - 4, ly + 1, dim);
        ly += 4;
        g.text(font, Component.translatable("rdd.backrooms.screen.log").getString(), x + 6, ly, fg, false);
        ly += 10;
        for (Tag t : d.getListOrEmpty("log")) {
            String s = t.asString().orElse("");
            for (FormattedCharSequence l : font.split(Component.literal(s), w - 12)) {
                if (ly > y + h - 10) return;
                g.text(font, l, x + 6, ly, dim, false);
                ly += 9;
            }
        }
    }

    /** A labelled reading: a block bar (terminal), a needle-ish bar with ticks (CRT) or a smooth bar (advanced). */
    int bar(GuiGraphicsExtractor g, int x, int y, int w, String label, int pct, String value, int fg, int dim, int style) {
        pct = Math.max(0, Math.min(100, pct));
        g.text(font, label, x + 6, y, fg, false);
        int bx = x + 78, bw = w - 78 - 90;
        if (style == 1) {
            int cells = 16, on = pct * cells / 100;
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < cells; i++) sb.append(i < on ? '#' : '.');
            g.text(font, sb.append(']').toString(), bx, y, fg, false);
        } else {
            g.fill(bx, y + 1, bx + bw, y + 7, style == 2 ? 0xFF2A1C0C : 0xFF0E1C2C);
            g.fill(bx, y + 1, bx + bw * pct / 100, y + 7, fg);
            if (style == 2) for (int i = 1; i < 10; i++) g.fill(bx + bw * i / 10, y, bx + bw * i / 10 + 1, y + 8, dim);
            g.outline(bx - 1, y, bw + 2, 8, dim);
        }
        g.text(font, value, x + w - 6 - font.width(value), y, dim, false);
        return y + 11;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
