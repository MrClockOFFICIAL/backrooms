package net.lal.backrooms.level1.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.level1.halls.Talk;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Somebody talking to you, or a note of theirs: what it says, and what you can say (or do). */
public class TalkScreen extends Screen {
    private static final int W = 260;
    private static final int[] COLOURS = {0xFFB9D43A, 0xFFD39A3C, 0xFFC8524A};
    private final Talk talk;
    private int top, high;

    public TalkScreen(Talk t) { super(Component.literal(t.name())); talk = t; }

    public Talk talk() { return talk; }

    @Override
    protected void init() {
        if (stood == null && minecraft.player != null) { stood = minecraft.player.position(); in = minecraft.player.level(); }
        int text = 30 + font.split(Component.literal(talk.words()), W - 24).size() * 10, rows = (talk.answers().size() + 1) / 2;
        high = text + 8 + rows * 24;
        top = Math.max(4, height - high - 46);
        int x = (width - W) / 2;
        for (int k = 0; k < talk.answers().size(); k++) {
            String a = talk.answers().get(k);
            int cut = a.indexOf(':');
            String what = a.substring(0, cut);
            boolean wide = k == talk.answers().size() - 1 && k % 2 == 0;
            addRenderableWidget(Button.builder(Component.literal(a.substring(cut + 1)), b -> {
                onClose();
                if (!what.equals("bye")) ClientPlayNetworking.send(new Talk.Say(talk.who(), talk.at(), what));
            }).bounds(x + 8 + k % 2 * 124, top + text + k / 2 * 24, wide ? 244 : 120, 20).build());
        }
    }

    private net.minecraft.world.phys.Vec3 stood;
    private net.minecraft.world.level.Level in;

    /** Carried off, or knocked away: that's the end of the conversation. */
    @Override
    public void tick() {
        super.tick();
        if (minecraft.player == null || stood == null) return;
        if (in != minecraft.player.level() || stood.distanceToSqr(minecraft.player.position()) > 36) onClose();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        int x = (width - W) / 2;
        g.fill(x - 1, top - 1, x + W + 1, top + high + 1, 0xFF0C0C0B);
        g.fill(x, top, x + W, top + high, 0xF01E1D1A);
        g.fill(x, top, x + 3, top + high, COLOURS[Math.clamp(talk.group(), 0, 2)]);
        super.extractRenderState(g, mx, my, pt);
        g.text(font, talk.name(), x + 12, top + 9, COLOURS[Math.clamp(talk.group(), 0, 2)], false);
        int y = top + 24;
        for (FormattedCharSequence l : font.split(Component.literal(talk.words()), W - 24)) { g.text(font, l, x + 12, y, 0xFFE8E4D8, false); y += 10; }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float pt) {}                         // (you can still see who you're talking to)

    @Override
    public boolean isPauseScreen() { return false; }
}
