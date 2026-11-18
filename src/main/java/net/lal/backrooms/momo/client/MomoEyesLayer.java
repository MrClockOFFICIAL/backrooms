package net.lal.backrooms.momo.client;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Her eyes, drawn fullbright: when the lights die, they're what you see first. */
public class MomoEyesLayer extends EyesLayer<MomoRenderState, MomoModel> {
    private static final RenderType EYES = RenderTypes.eyes(
            Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/momo_eyes.png"));

    public MomoEyesLayer(RenderLayerParent<MomoRenderState, MomoModel> parent) {
        super(parent);
    }

    @Override
    public RenderType renderType() {
        return EYES;
    }
}
