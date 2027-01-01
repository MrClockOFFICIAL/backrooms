package net.lal.backrooms.rdd.client;

import java.util.List;

import net.lal.backrooms.rdd.RddDocs;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Reading a report, a log or a schematic: an old typed page (or, on a terminal, green text on black), a page at a time. */
public class DocumentScreen extends Screen {
    private final RddDocs.Doc doc;
    private static final net.minecraft.resources.Identifier STAINS = net.minecraft.resources.Identifier.fromNamespaceAndPath("backrooms", "textures/gui/wet_paper.png");
    private final boolean terminal, wet;
    private int page;

    public DocumentScreen(int index, boolean terminal) {
        super(Component.literal(RddDocs.get(index).title()));
        this.doc = RddDocs.get(index);
        this.terminal = terminal;
        this.wet = !terminal && WetPaper.wet(index);
    }

    @Override
    protected void init() {
        int w = 220, x = (width - w) / 2, y = (height + 180) / 2 + 6;
        addRenderableWidget(Button.builder(Component.literal("<"), b -> page = Math.max(0, page - 1)).bounds(x, y, 20, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(x + 70, y, 80, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> page = Math.max(0, Math.min(doc.pages().size() - 1, page + 1))).bounds(x + w - 20, y, 20, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
        super.extractRenderState(g, mx, my, pt);
        int w = 220, h = 180, x = (width - w) / 2, y = (height - h) / 2;
        int paper = terminal ? 0xF0080C08 : 0xFFE9E2CC, ink = terminal ? 0xFF59FF7A : 0xFF2A2620, edge = terminal ? 0xFF1E3A22 : 0xFFB8AE8E;
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, edge);
        g.fill(x, y, x + w, y + h, paper);
        if (wet) g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, STAINS, x - 2, y - 2, 0, 0, w + 4, h + 4, w + 4, h + 4);
        if (terminal) for (int sy = y; sy < y + h; sy += 2) g.fill(x, sy, x + w, sy + 1, 0x22000000);
        g.text(font, doc.title(), x + 8, y + 8, terminal ? 0xFFA8FFB8 : 0xFF5A2018, false);
        g.horizontalLine(x + 8, x + w - 8, y + 19, edge);
        page = Math.max(0, Math.min(page, doc.pages().size() - 1));
        String text = doc.pages().isEmpty() ? "" : doc.pages().get(page);
        if (text.startsWith("[img:") && text.endsWith("]")) {                       // a blueprint picture, filling the page
            net.minecraft.resources.Identifier img = net.minecraft.resources.Identifier.fromNamespaceAndPath("backrooms", "textures/gui/guide/" + text.substring(5, text.length() - 1) + ".png");
            int iw = w - 8, ih = iw * 384 / 512;
            g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, img, x + 4, y + 22, 0, 0, iw, ih, 512, 384, 512, 384, 0xFFFFFFFF);
            g.text(font, (page + 1) + " / " + doc.pages().size(), x + w - 34, y + h - 12, edge, false);
            return;
        }
        List<FormattedCharSequence> lines = doc.pages().isEmpty() ? List.of() : font.split(Component.literal(doc.pages().get(page)), w - 16);
        int ly = y + 26;
        for (FormattedCharSequence l : lines) {
            if (ly > y + h - 20) break;
            if (wet) { g.text(font, l, x + 8, ly + 2, 0x203A4A6A, false); g.text(font, l, x + 8, ly + 1, 0x483A4A6A, false); }         // (where the ink ran)
            g.text(font, l, x + 8, ly, ink, false);
            ly += 10;
        }
        g.text(font, (page + 1) + " / " + doc.pages().size(), x + w - 34, y + h - 12, edge, false);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
