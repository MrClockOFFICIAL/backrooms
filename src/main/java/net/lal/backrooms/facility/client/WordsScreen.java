package net.lal.backrooms.facility.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.facility.BoxNet;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** What's stencilled on a door; and, until it's first been opened, whether it goes up. */
public final class WordsScreen extends Screen {
    private final BoxNet.Write was;
    private EditBox a, b;
    private boolean lift;

    WordsScreen(BoxNet.Write w) { super(tr("title")); was = w; lift = w.lift(); }

    private static Component tr(String k, Object... o) { return Component.translatable("doorwords.backrooms." + k, o); }
    private Component way() { return tr("lift", tr(lift ? "up" : "aside")); }

    @Override
    protected void init() {
        int x = width / 2 - 100, y = Math.max(24, height / 2 - 62);
        a = addRenderableWidget(new EditBox(font, x, y + 14, 200, 18, tr("first")));
        b = addRenderableWidget(new EditBox(font, x, y + 48, 200, 18, tr("second")));
        a.setMaxLength(20);
        b.setMaxLength(20);
        a.setValue(was.a());
        b.setValue(was.b());
        if (was.canLift()) addRenderableWidget(Button.builder(way(), q -> { lift = !lift; q.setMessage(way()); }).bounds(x, y + 72, 200, 20).build());
        addRenderableWidget(Button.builder(tr("done"), q -> { ClientPlayNetworking.send(new BoxNet.Write(was.pos(), a.getValue(), b.getValue(), lift, false)); onClose(); }).bounds(x, y + 98, 200, 20).build());
        setInitialFocus(a);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        super.extractRenderState(g, mx, my, pt);
        g.text(font, title, (width - font.width(title)) / 2, a.getY() - 30, 0xFFFFFFFF, true);
        g.text(font, tr("first"), a.getX(), a.getY() - 11, 0xFFB8B4AA, true);
        g.text(font, tr("second"), b.getX(), b.getY() - 11, 0xFFB8B4AA, true);
    }
}
