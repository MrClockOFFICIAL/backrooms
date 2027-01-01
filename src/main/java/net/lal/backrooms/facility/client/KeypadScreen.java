package net.lal.backrooms.facility.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.facility.BoxNet;
import net.lal.backrooms.facility.KeypadEntity;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/** A keypad, close up. It only says which buttons are pressed; the server knows the rest. */
public final class KeypadScreen extends Screen {
    private static final int W = 132, H = 204, K = 34, KH = 26;
    private CompoundTag d;
    private final BlockPos pos;
    private int since = 100, close, down = -1, downFor;

    KeypadScreen(CompoundTag d) {
        super(Component.translatable("keypad.backrooms.title"));
        this.d = d;
        pos = d.read("pos", BlockPos.CODEC).orElse(BlockPos.ZERO);
    }

    static void told(net.minecraft.client.Minecraft mc, CompoundTag t) {
        if (t.getBooleanOr("reader", false)) { mc.gui.setScreen(new ReaderScreen(t)); return; }
        if (mc.gui.screen() instanceof KeypadScreen s && s.pos.equals(t.read("pos", BlockPos.CODEC).orElse(null))) s.now(t);
        else if (t.getStringOr("say", "").equals("NONE") && !t.getStringOr("step", "").isEmpty()) mc.gui.setScreen(new KeypadScreen(t));
    }

    private void now(CompoundTag t) {
        d = t;
        if (!t.getStringOr("say", "NONE").equals("NONE")) since = 0;
        if (!t.getBooleanOr("stay", true)) close = 22;
    }

    /** The status under the display, as the door's own keypad has it. */
    String line() {
        String say = d.getStringOr("say", "NONE");
        int out = d.getIntOr("out", 0);
        if (out > 0) return BoxRenderer.tr("out") + " " + (out + 19) / 20;
        if (since < 30 && !say.equals("NONE")) return BoxRenderer.tr(say.toLowerCase(java.util.Locale.ROOT));
        int n = d.getIntOr("typed", 0);
        if (n > 0) return "•".repeat(n);
        String step = d.getStringOr("step", "");
        return step.isEmpty() ? "" : BoxRenderer.tr(step.toLowerCase(java.util.Locale.ROOT));
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void tick() {
        since++;
        if (downFor > 0) downFor--;
        if (d.getIntOr("out", 0) > 0) d.putInt("out", d.getIntOr("out", 0) - 1);
        if (close > 0 && --close == 0) onClose();
        if (minecraft.player == null || minecraft.player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) > 60) onClose();
    }

    private void press(int k) {
        down = k;
        downFor = 4;
        ClientPlayNetworking.send(new BoxNet.Key(pos, k));
    }

    private int x0() { return (width - W) / 2; }
    private int y0() { return Math.max(4, (height - H) / 2); }
    private boolean owner() { return d.getBooleanOr("owner", false) && d.getStringOr("step", "").equals("OLD") | d.getStringOr("step", "").equals("CODE"); }

    private static final int[] KEYS = {1, 2, 3, 4, 5, 6, 7, 8, 9, KeypadEntity.CLEAR, 0, KeypadEntity.ENTER};

    /** Which button is there, or -1. */
    private int at(double mx, double my) {
        int x = x0() + 11, y = y0() + 44;
        for (int i = 0; i < 12; i++) {
            int a = x + i % 3 * (K + 4), b = y + i / 3 * (KH + 4);
            if (mx >= a && mx < a + K && my >= b && my < b + KH) return KEYS[i];
        }
        if (owner() && mx >= x0() + 8 && mx < x0() + W - 8) for (int i = 0; i < 2; i++) if (my >= y0() + 168 + i * 15 && my < y0() + 181 + i * 15) return i == 0 ? KeypadEntity.MODE : KeypadEntity.REDSTONE;
        return -1;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        super.extractRenderState(g, mx, my, pt);
        int x = x0(), y = y0(), h = owner() ? H : H - 34, over = at(mx, my);
        g.fill(x, y, x + W, y + h, 0xFF3C3E3F);
        g.fill(x + 1, y + 1, x + W - 1, y + h - 1, 0xFF8D8F8F);
        g.fill(x + 2, y + 2, x + W - 1, y + h - 1, 0xFF6E7071);
        for (int i = 0; i < 4; i++) { int a = i % 2 == 0 ? x + 4 : x + W - 7, b = i < 2 ? y + 4 : y + h - 7; g.fill(a, b, a + 3, b + 3, 0xFF45484A); }
        g.fill(x + 10, y + 10, x + W - 28, y + 34, 0xFF15180F);
        g.fill(x + 11, y + 11, x + W - 29, y + 33, 0xFF1E2316);
        String t = line();
        int w = font.width(t);
        float k = Math.min(1, (W - 44f) / Math.max(1, w));
        g.pose().pushMatrix();
        g.pose().translate(x + 10 + (W - 38) / 2f, y + 22);
        g.pose().scale(k);
        g.text(font, t, -w / 2, -4, 0xFFFFC247, false);
        g.pose().popMatrix();
        String say = d.getStringOr("say", "NONE");
        boolean bad = d.getIntOr("out", 0) > 0 || since < 30 && (say.equals("DENIED") || say.equals("LOCKED") || say.equals("OUT")), good = since < 30 && (say.equals("GRANTED") || say.equals("SET"));
        g.fill(x + W - 23, y + 15, x + W - 9, y + 29, 0xFF2A2C2D);
        g.fill(x + W - 21, y + 17, x + W - 11, y + 27, good ? 0xFF5CE86E : bad ? since / 3 % 2 == 0 ? 0xFFFF3E2C : 0xFF3A1A16 : 0xFF7A2A20);
        for (int i = 0; i < 12; i++) {
            int q = KEYS[i], a = x + 11 + i % 3 * (K + 4), b = y + 44 + i / 3 * (KH + 4);
            boolean in = q == down && downFor > 0;
            int c = q == KeypadEntity.CLEAR ? 0xFFA23A2E : q == KeypadEntity.ENTER ? 0xFF3F7A4C : 0xFFBDBBB2, ink = q >= 10 ? 0xFFF0EADA : 0xFF232324;
            g.fill(a, b, a + K, b + KH, 0xFF2B2D2E);
            int e = in ? 1 : 0;
            g.fill(a + 1, b + 1 + e, a + K - 1, b + KH - 2 + e, in ? 0xFFFFF0C8 : c);
            if (!in) { g.fill(a + 1, b + 1, a + K - 1, b + 2, 0x50FFFFFF); g.fill(a + 1, b + KH - 4, a + K - 1, b + KH - 2, 0x40000000); }
            if (q == over && !in) g.fill(a + 1, b + 1, a + K - 1, b + KH - 2, 0x28FFFFFF);
            String s = q == KeypadEntity.CLEAR ? "C" : q == KeypadEntity.ENTER ? "↵" : "" + q;
            g.text(font, s, a + (K - font.width(s)) / 2 + (q == 10 ? 1 : 0), b + 9 + e, in ? 0xFF232324 : ink, false);
        }
        if (owner()) {
            for (int i = 0; i < 2; i++) {
                boolean on = d.getBooleanOr(i == 0 ? "toggle" : "redstone", false);
                String s = Component.translatable("keypad.backrooms." + (i == 0 ? "mode" : "redstone"), BoxRenderer.tr(i == 0 ? on ? "toggle" : "timed" : on ? "on" : "off")).getString();
                int b = y + 168 + i * 15;
                g.fill(x + 8, b, x + W - 8, b + 13, over == (i == 0 ? KeypadEntity.MODE : KeypadEntity.REDSTONE) ? 0xFF5A5E60 : 0xFF43474A);
                float z = Math.min(1, (W - 22f) / font.width(s));
                g.pose().pushMatrix();
                g.pose().translate(x + W / 2f, b + 6.5f);
                g.pose().scale(z);
                g.text(font, s, -font.width(s) / 2, -4, 0xFFE8E6DE, false);
                g.pose().popMatrix();
            }
        }
        if (d.getStringOr("step", "").equals("NEW") && y + h + 14 < height) {
            String s = Component.translatable("keypad.backrooms.hint", d.getIntOr("min", 4), d.getIntOr("max", 8)).getString();
            g.text(font, s, (width - font.width(s)) / 2, y + h + 5, 0xFFD8D4C8, true);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean twice) {
        int k = close > 0 ? -1 : at(e.x(), e.y());
        if (k < 0) return super.mouseClicked(e, twice);
        press(k);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        int k = e.key(), n = -1;
        for (int i = 0; i < 10; i++) if (k == InputConstants.getKey("key.keyboard." + i).getValue() || k == InputConstants.getKey("key.keyboard.keypad." + i).getValue()) n = i;
        if (k == InputConstants.KEY_BACKSPACE || k == InputConstants.KEY_DELETE) n = KeypadEntity.CLEAR;
        if (k == InputConstants.KEY_RETURN || k == InputConstants.KEY_NUMPADENTER) n = KeypadEntity.ENTER;
        if (n < 0 && d.getBooleanOr("letters", false)) for (char c = 'A'; c <= 'Z'; c++) if (k == InputConstants.getKey("key.keyboard." + Character.toLowerCase(c)).getValue()) n = c;
        if (n < 0) return super.keyPressed(e);
        if (close == 0) press(n);
        return true;
    }

    @Override
    public void removed() {
        super.removed();
        if (minecraft.getConnection() != null) ClientPlayNetworking.send(new BoxNet.Key(pos, KeypadEntity.LEAVE));
    }
}
