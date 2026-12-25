package net.lal.backrooms.momo.gift.client;

import java.util.List;

import net.lal.backrooms.momo.gift.GiftItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/** Reading one of Momo's notes (a torn sheet of lined paper, in her hand), and looking at the photo. */
public final class GiftScreens {
    private GiftScreens() {}

    public static void init() {
        GiftItems.client = new GiftItems.Client() {
            @Override
            public void note(String text) {
                Minecraft.getInstance().gui.setScreen(new Note(text));
            }

            @Override
            public void photo() {
                Minecraft.getInstance().gui.setScreen(new Photo());
            }
        };
    }

    public static final class Note extends Screen {
        private final String text;

        public Note(String text) {
            super(Component.translatable("item.backrooms.momo_note"));
            this.text = text;
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
            super.extractRenderState(g, mx, my, pt);
            int w = 190, line = 13;
            List<FormattedCharSequence> lines = font.split(Component.literal(text), w - 46);
            int h = Math.max(110, 44 + lines.size() * line + 26), x = (width - w) / 2, y = (height - h) / 2;
            g.fill(x + 2, y + 3, x + w + 3, y + h + 3, 0x66000000);
            g.fill(x, y, x + w, y + h, 0xFFEAE4D0);
            java.util.Random r = new java.util.Random(text.hashCode());
            for (int i = 0; i < w; i += 3) g.fill(x + i, y + h, x + i + 3, y + h + r.nextInt(3), 0xFFEAE4D0);      // torn off along the bottom
            for (int ly = y + 28; ly < y + h - 6; ly += line) g.horizontalLine(x, x + w - 1, ly, 0xFFB4C4D4);
            g.fill(x + 26, y, x + 27, y + h, 0xFFD49A94);
            int ly = y + 28 - 9;
            for (FormattedCharSequence l : lines) {
                g.text(font, l, x + 32 + r.nextInt(4), ly + r.nextInt(3) - 1, 0xFF2A2838, false);                   // she doesn't keep to the lines
                ly += line;
            }
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }

    public static final class Photo extends Screen {
        private static final Identifier PICTURE = Identifier.fromNamespaceAndPath("backrooms", "textures/gui/sleeping_photo.png");

        public Photo() {
            super(Component.translatable("item.backrooms.sleeping_photo"));
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float pt) {
            super.extractRenderState(g, mx, my, pt);
            int w = Math.min(256, width - 40), h = w * 192 / 256, x = (width - w) / 2, y = (height - h) / 2 - 6;
            g.fill(x - 8, y - 7, x + w + 11, y + h + 27, 0x66000000);
            g.fill(x - 10, y - 10, x + w + 10, y + h + 26, 0xFFECEAE4);
            g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED, PICTURE, x, y, 0, 0, w, h, 256, 192, 256, 192, 0xFFFFFFFF);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }
    }
}
