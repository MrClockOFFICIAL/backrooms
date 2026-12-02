package net.lal.backrooms.momo.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.momo.AbstractMomo;
import net.lal.backrooms.momo.config.MomoConfig;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

/**
 * Renders Momo and her apparitions identically (an apparition must be indistinguishable), in one of her two looks: the new
 * bird-human hybrid, or her original one from Alpha and Beta 1.0. Which is hers is decided by who she is (her UUID), half and
 * half, unless her config says otherwise.
 */
public class MomoRenderer extends MobRenderer<AbstractMomo, MomoRenderState, EntityModel<MomoRenderState>> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/momo.png");
    private static final Identifier CLASSIC = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/momo_classic.png");
    private final EntityModel<MomoRenderState> modern, classic;

    public MomoRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new MomoModel(ctx.bakeLayer(MomoModel.LAYER)), 0.3f);
        modern = model;
        classic = new MomoClassicModel(ctx.bakeLayer(MomoClassicModel.LAYER));
        addLayer(new MomoEyesLayer(this));
    }

    /** Whether this Momo wears her original look. */
    public static boolean classic(AbstractMomo momo) {
        return switch (MomoConfig.get().look) {
            case "classic" -> true;
            case "new" -> false;
            default -> (momo.getUUID().getLeastSignificantBits() & 1) == 0;
        };
    }

    @Override
    public MomoRenderState createRenderState() {
        return new MomoRenderState();
    }

    @Override
    public void extractRenderState(AbstractMomo momo, MomoRenderState state, float partialTick) {
        super.extractRenderState(momo, state, partialTick);
        state.momoState = momo.getMomoState();
        state.frozen = momo.isFrozen();
        state.seed = momo.getId();
        state.attack = momo.attackAnimTicks > 0 ? (momo.attackAnimTicks - partialTick) / 10f : 0;
        state.classic = classic(momo);
        state.dance = momo instanceof net.lal.backrooms.momo.MomoApparition a && a.dancing() ? Math.max(0, a.danceBeat(partialTick)) : -1;
    }

    @Override
    public void submit(MomoRenderState state, PoseStack pose, SubmitNodeCollector out, CameraRenderState camera) {
        model = state.classic ? classic : modern;
        super.submit(state, pose, out, camera);
    }

    @Override
    public Identifier getTextureLocation(MomoRenderState state) {
        return state.classic ? CLASSIC : TEXTURE;
    }
}
