package net.lal.backrooms.longstair.client;

import com.mojang.math.Transformation;
import net.lal.backrooms.longstair.Columns;
import net.lal.backrooms.longstair.LongStair;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The number of the step you're standing on, cut into it under your feet: dark in the light, and glowing a little where it's dark. Only your own game knows of it, and only while you stand there. */
final class StepNumber {
    private StepNumber() {}

    private static final int ID = -640_064;
    private static Display.TextDisplay cut;
    private static int at = Integer.MIN_VALUE;
    private static String says = "";

    static void clear(Minecraft mc) {
        if (cut != null && mc.level != null && cut.level() == mc.level) mc.level.removeEntity(ID, Entity.RemovalReason.DISCARDED);
        cut = null;
        at = Integer.MIN_VALUE;
        says = "";
    }

    /** Which one, on which step of the shaft's own count, and how light it is there. */
    static void show(Minecraft mc, double x, double z, int k, String text, float light) {
        if (cut != null && cut.level() == mc.level && !cut.isRemoved() && at == k && says.equals(text)) return;
        if (cut == null || cut.level() != mc.level || cut.isRemoved() || at != k) {
            clear(mc);
            cut = new Display.TextDisplay(EntityTypes.TEXT_DISPLAY, mc.level);
            cut.setId(ID);
            var m = LongStair.middle(k);
            cut.setPos(x + m.x, m.y + .006, z + m.z);
            cut.setBackgroundColor(0);
            cut.setLineWidth(2000);
            // flat on the step, to be read by somebody on their way up
            float wide = Math.min(1.1f, 2.5f * 40 / Math.max(1, mc.font.width(text)));
            Quaternionf turn = new Quaternionf().rotateY((float) Math.toRadians(180 - LongStair.uphill(k))).rotateX((float) -Math.PI / 2);
            cut.setTransformation(new Transformation(turn.transform(new Vector3f(0, -.14f * wide, 0)), turn, new Vector3f(wide, wide, wide), new Quaternionf()));
            at = k;
            mc.level.addEntity(cut);
        }
        says = text;
        boolean dark = light < .5f;
        cut.setText(Component.literal(text).withStyle(s -> s.withColor(dark ? 0xDCE4DC : 0x34342F)));
        cut.setBrightnessOverride(dark ? new Brightness(11, 0) : Brightness.FULL_BRIGHT);
    }
}
