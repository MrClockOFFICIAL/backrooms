package net.lal.backrooms.achieve.client;

import java.util.List;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.achieve.AchievementsConfig;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** An achievement's box as a folded sheet of paper [ANSWER 30 Dec]: it opens out in three, then there's writing on it (tools/make_achievements.py draws the sheet). */
public final class PaperToast {
    private PaperToast() {}

    public static final SoundEvent UNFOLD = sound("ui.paper_toast");
    private static final Identifier SHEET = id("textures/gui/paper_toast.png");
    /** Milliseconds a fold takes to open; and when the writing's there. */
    private static final int FOLD = 170, READ = 2 * FOLD + 60;
    private static final int W = 160, H = 32, THIRD = 54;
    private static final int INK = 0xFF2E2922, FADED = 0xFF7A6F5A, RED = 0xFF7E1F18;

    private static Identifier id(String s) { return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, s); }
    private static SoundEvent sound(String s) { return Registry.register(BuiltInRegistries.SOUND_EVENT, id(s), SoundEvent.createVariableRangeEvent(id(s))); }

    public static void init() {}

    public static boolean ours(AdvancementHolder a) { return a.id().getNamespace().equals(BackroomsMod.MOD_ID) && AchievementsConfig.get().paperToast; }

    public static void draw(GuiGraphicsExtractor g, Font font, long age, AdvancementHolder a, ItemStack icon) {
        DisplayInfo d = a.value().display().orElse(null);
        if (d == null) return;
        // the left third is there from the start; the middle opens off it, and the last off that: each a flap that widens, darker while it's still turned away
        g.blit(RenderPipelines.GUI_TEXTURED, SHEET, 0, 0, 0, 0, THIRD, H, W, H);
        for (int k = 1; k < 3; k++) {
            float open = Mth.clamp((age - (k - 1) * FOLD) / (float) FOLD, 0, 1);
            int x = k * THIRD, full = Math.min(THIRD, W - x), w = Math.round(full * Mth.sin(open * Mth.HALF_PI));
            if (w <= 0) break;
            g.blit(RenderPipelines.GUI_TEXTURED, SHEET, x, 0, x, 0, w, H, full, H, W, H);
            if (open < 1) { g.fill(x, 1, x + w, H - 1, (int) (110 * (1 - open)) << 24); break; }
        }
        g.item(icon, 8, 8);
        if (age < READ) return;
        boolean big = d.type() == AdvancementType.CHALLENGE;
        List<FormattedCharSequence> title = font.split(d.title(), 122);
        if (title.size() == 1) {
            g.text(font, d.type().getDisplayName().copy().withStyle(s -> s.withColor((net.minecraft.network.chat.TextColor) null)), 30, 7, big ? RED : FADED, false);
            g.text(font, title.getFirst(), 30, 18, INK, false);
        } else for (int i = 0; i < Math.min(3, title.size()); i++) g.text(font, title.get(i), 30, H / 2 - title.size() * 9 / 2 + i * 9, INK, false);
    }
}
