package net.lal.backrooms.panel.client;

import com.mojang.blaze3d.platform.InputConstants;

import net.lal.backrooms.scare.JumpscarePayload;
import net.lal.backrooms.scare.client.Scares;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** A death jumpscare, looked at: nobody dies. Played, or a step at a time. */
public final class ScareFilm extends Screen {
    private final boolean step;
    private float at;
    private boolean going, done;

    private ScareFilm(boolean step) { super(Component.empty()); this.step = step; }

    /** On yourself, from the panel; false if it has none. */
    static boolean play(String entity, int variant, boolean step) {
        Minecraft mc = Minecraft.getInstance();
        Scares.frozenAt = step ? 0 : -1;
        if (!Scares.pretend(new JumpscarePayload("backrooms:" + entity, variant))) { Scares.frozenAt = -1; return false; }
        mc.gui.setScreen(new ScareFilm(step));
        return true;
    }

    private void move(float by) { at = Math.clamp(at + by, 0, Scares.playing() == null ? 0 : Scares.playing().length() - 1); Scares.frozenAt = at; }

    /** (For the tests.) */
    public void to(float ms) { at = 0; move(ms); }

    @Override
    public void tick() {
        if (!Scares.active()) { onClose(); return; }
        if (step && going) move(50);
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float pt) {}

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        if (!step || Scares.playing() == null) return;
        String s = (int) at + " of " + (int) Scares.playing().length() + " ms    left and right: a step    space: " + (going ? "stop" : "play") + "    escape: back";
        int w = font.width(s), x = (width - w) / 2, y = height - 22;
        g.fill(x - 8, y - 6, x + w + 8, y + 14, 0xC0101116);
        g.text(font, s, x, y, 0xFFECEAE0);
        g.fill(x - 8, y + 13, x - 8 + (int) ((w + 16) * at / Scares.playing().length()), y + 14, Ui.AC);
    }

    @Override
    public boolean keyPressed(KeyEvent e) {
        if (step) switch (e.key()) {
            case InputConstants.KEY_RIGHT -> { going = false; move(50); return true; }
            case InputConstants.KEY_LEFT -> { going = false; move(-50); return true; }
            case InputConstants.KEY_SPACE -> { going = !going; return true; }
            default -> { }
        }
        return super.keyPressed(e);
    }

    @Override
    public void removed() {
        if (done) return;
        done = true;
        Scares.stop();
        Scares.frozenAt = -1;
    }

    @Override
    public void onClose() {
        removed();
        PanelClient.open();
    }
}
