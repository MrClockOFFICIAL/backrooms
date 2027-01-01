package net.lal.backrooms.facility.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.facility.BoxNet;
import net.lal.backrooms.facility.SignBlock;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** A stencilled sign's words: three lines of your own, or one of the ready ones. */
public final class SignScreen extends Screen {
    private final BoxNet.Sign was;
    private final EditBox[] line = new EditBox[3];
    private int ready = -1;

    SignScreen(BoxNet.Sign w) { super(tr("title")); was = w; }

    private static Component tr(String k) { return Component.translatable("signwords.backrooms." + k); }

    private void fill(String t) {
        String[] a = t.split("\\|", 3);
        for (int i = 0; i < 3; i++) line[i].setValue(i < a.length ? a[i] : "");
    }

    private String words() { return line[0].getValue() + "|" + line[1].getValue() + "|" + line[2].getValue(); }

    private void next() {
        var l = minecraft.level == null ? null : minecraft.level.getBlockState(was.pos()).getBlock() instanceof SignBlock b ? SignBlock.READY.stream().filter(w -> w.style() == b.style).toList() : null;
        if (l != null && !l.isEmpty()) fill(l.get(ready = (ready + 1) % l.size()).text());
    }

    @Override
    protected void init() {
        int x = width / 2 - 100, y = Math.max(24, height / 2 - 66);
        String had = line[0] == null ? was.words() : words();
        for (int i = 0; i < 3; i++) { line[i] = addRenderableWidget(new EditBox(font, x, y + i * 22, 200, 18, tr("line"))); line[i].setMaxLength(20); }
        fill(had);
        addRenderableWidget(Button.builder(tr("ready"), q -> next()).bounds(x, y + 70, 200, 20).build());
        addRenderableWidget(Button.builder(tr("done"), q -> { ClientPlayNetworking.send(new BoxNet.Sign(was.pos(), words())); onClose(); }).bounds(x, y + 94, 200, 20).build());
        setInitialFocus(line[0]);
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        super.extractRenderState(g, mx, my, pt);
        g.text(font, title, (width - font.width(title)) / 2, line[0].getY() - 16, 0xFFFFFFFF, true);
    }
}
