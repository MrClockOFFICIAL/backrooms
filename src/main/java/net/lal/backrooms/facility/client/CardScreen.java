package net.lal.backrooms.facility.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.facility.BoxNet;
import net.lal.backrooms.facility.FacilityConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** The card programmer: a level, a name and a base for the card that's in your hand. */
public final class CardScreen extends Screen {
    private final BoxNet.Card was;
    private int level;
    private String name, base;
    private EditBox a, b;

    CardScreen(BoxNet.Card w) { super(tr("title")); was = w; level = w.level(); name = w.name(); base = w.base(); }

    private static Component tr(String k, Object... o) { return Component.translatable("programmer.backrooms." + k, o); }
    private int y0() { return Math.max(24, height / 2 - 72); }

    @Override
    protected void init() {
        int x = width / 2 - 100, y = y0(), n = Math.clamp(FacilityConfig.get().cardLevels, 1, 5), w = (200 - (n - 1) * 4) / n;
        for (int i = 1; i <= n; i++) { int l = i; addRenderableWidget(Button.builder(Component.literal("" + i), q -> level = l).bounds(x + (i - 1) * (w + 4), y, w, 20).build()); }
        a = addRenderableWidget(new EditBox(font, x, y + 46, 200, 18, tr("name")));
        b = addRenderableWidget(new EditBox(font, x, y + 80, 200, 18, tr("base")));
        a.setMaxLength(20);
        b.setMaxLength(20);
        a.setValue(name);
        b.setValue(base);
        a.setResponder(v -> name = v);
        b.setResponder(v -> base = v);
        addRenderableWidget(Button.builder(tr("write"), q -> { ClientPlayNetworking.send(new BoxNet.Card(was.pos(), level, name, base)); onClose(); }).bounds(x, y + 108, 200, 20).build());
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        super.extractRenderState(g, mx, my, pt);
        int x = width / 2 - 100, y = y0();
        g.text(font, title, (width - font.width(title)) / 2, y - 16, 0xFFFFFFFF, true);
        g.fill(x, y + 23, x + 200, y + 28, ReaderScreen.STRIPE[Math.clamp(level, 1, 5)]);
        g.text(font, tr("name"), x, y + 35, 0xFFB8B4AA, true);
        g.text(font, tr("base"), x, y + 69, 0xFFB8B4AA, true);
    }
}
