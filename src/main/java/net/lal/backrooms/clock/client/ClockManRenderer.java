package net.lal.backrooms.clock.client;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.clock.ClockManEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

public class ClockManRenderer extends MobRenderer<ClockManEntity, ClockManRenderState, ClockManModel> {
    private static final Identifier[] TEX = {tex("clock_man_0"), tex("clock_man_1"), tex("clock_man_2"), tex("clock_hourless")};
    /** What their paper has yellowed, greyed or paled to: tints over the whole body, so the dark lines stay dark. */
    private static final int[] TINTS = {0xFFFFFFFF, 0xFFFFFFFF, 0xFFFFF6E4, 0xFFF4EAD2, 0xFFE9EDF0, 0xFFF3E2C4, 0xFFE2E6DC, 0xFFEFDAD0, 0xFFDDE6EE, 0xFFE8D7AE};

    private static Identifier tex(String n) { return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/" + n + ".png"); }

    public ClockManRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new ClockManModel(ctx.bakeLayer(ClockManModel.LAYER)), 0.4f);
    }

    @Override
    public ClockManRenderState createRenderState() {
        return new ClockManRenderState();
    }

    @Override
    public void extractRenderState(ClockManEntity e, ClockManRenderState s, float pt) {
        super.extractRenderState(e, s, pt);
        s.kind = e.hourless() ? 3 : e.kind();
        int look = e.look();                                                    // the same for as long as they live
        s.seed = (look & 1023) * 0.37f;
        s.wear = (look >> 10) % 7 < 4 ? 0 : (look >> 10) % 7 < 6 ? 1 : 2;
        s.tint = e.hourless() ? 0xFFD9D9DC : TINTS[(look >> 13) % TINTS.length];
        s.lean = e.hourless() ? 0 : ((look >> 17) % 100 - 50) / 50f * 0.055f;
        s.hat = e.hourless() ? 0 : e.job().hat;
        s.kneel = e.kneeling();
        s.mode = e.mode();
    }

    @Override
    public Identifier getTextureLocation(ClockManRenderState s) {
        return TEX[s.kind == 3 ? 3 : s.wear];
    }

    @Override
    protected int getModelTint(ClockManRenderState s) {
        return s.tint;
    }
}
