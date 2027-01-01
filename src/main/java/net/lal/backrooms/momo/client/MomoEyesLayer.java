package net.lal.backrooms.momo.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Her eyes, drawn fullbright, in her original look: when the lights die, they're what you see first. (Not in the other two.) */
public class MomoEyesLayer extends EyesLayer<MomoRenderState, EntityModel<MomoRenderState>> {
    private static final RenderType EYES = RenderTypes.eyes(
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/momo_classic_eyes.png"));

    public MomoEyesLayer(RenderLayerParent<MomoRenderState, EntityModel<MomoRenderState>> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector out, int light, MomoRenderState state, float yRot, float xRot) {
        if (state.look == net.lal.backrooms.momo.config.MomoConfig.Look.CLASSIC) super.submit(pose, out, light, state, yRot, xRot);
    }

    @Override
    public RenderType renderType() {
        return EYES;
    }
}
