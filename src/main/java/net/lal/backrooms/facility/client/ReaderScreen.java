package net.lal.backrooms.facility.client;

import java.util.List;

import com.mojang.serialization.Codec;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.facility.BoxNet;
import net.lal.backrooms.facility.ReaderEntity;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

/** A card reader's settings, for whoever put it up. */
public final class ReaderScreen extends Screen {
    static final int[] STRIPE = {0xFF9A9A94, 0xFFE8E4DA, 0xFF4E86C6, 0xFFE0B23A, 0xFFD9722E, 0xFFC23A34};
    private final CompoundTag d;
    private final BlockPos pos;

    ReaderScreen(CompoundTag d) {
        super(tr("title"));
        this.d = d;
        pos = d.read("pos", BlockPos.CODEC).orElse(BlockPos.ZERO);
    }

    private static Component tr(String k, Object... o) { return Component.translatable("reader.backrooms." + k, o); }
    private List<String> others() { return d.read("others", Codec.STRING.listOf()).orElse(List.of()); }
    private int y0() { return Math.max(24, height / 2 - 80); }

    private void button(Component c, int x, int y, int w, int key) { addRenderableWidget(Button.builder(c, q -> ClientPlayNetworking.send(new BoxNet.Key(pos, key))).bounds(x, y, w, 20).build()); }

    @Override
    protected void init() {
        int x = width / 2 - 100, y = y0();
        button(Component.literal("-"), x, y, 24, ReaderEntity.DOWN);
        button(Component.literal("+"), x + 176, y, 24, ReaderEntity.UP);
        button(tr(d.getBooleanOr("both", false) ? "both" : "card"), x, y + 26, 200, ReaderEntity.BOTH);
        button(tr(d.getBooleanOr("redstone", true) ? "redstone_on" : "redstone_off"), x, y + 50, 200, ReaderEntity.REDSTONE);
        List<String> l = others();
        for (int i = 0; i < Math.min(4, l.size()); i++) button(Component.literal("x"), x + 180, y + 88 + i * 22, 20, ReaderEntity.FORGET + i);
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        super.extractRenderState(g, mx, my, pt);
        int x = width / 2 - 100, y = y0(), least = d.getIntOr("least", 1);
        g.text(font, title, (width - font.width(title)) / 2, y - 16, 0xFFFFFFFF, true);
        g.fill(x + 28, y, x + 172, y + 20, 0xFF2A2C2D);
        g.fill(x + 28, y + 15, x + 172, y + 20, STRIPE[Math.clamp(least, 1, 5)]);
        Component t = tr("least", least);
        g.text(font, t, (width - font.width(t)) / 2, y + 4, 0xFFFFFFFF, true);
        List<String> l = others();
        g.text(font, tr(l.isEmpty() ? "nobody" : "others"), x, y + 76, 0xFFB8B4AA, true);
        for (int i = 0; i < Math.min(4, l.size()); i++) g.text(font, l.get(i), x + 4, y + 94 + i * 22, 0xFFFFFFFF, true);
    }
}
