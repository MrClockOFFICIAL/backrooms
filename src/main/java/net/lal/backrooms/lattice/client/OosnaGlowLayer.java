package net.lal.backrooms.lattice.client;

import com.mojang.blaze3d.vertex.PoseStack;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/** The slit on his belly, drawn fullbright from its own texture: faint at rest, brighter the nearer someone comes. */
public class OosnaGlowLayer extends RenderLayer<OosnaRenderState, OosnaModel> {
    private static final Identifier GLOW = Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/oosna_glow.png");

    public OosnaGlowLayer(RenderLayerParent<OosnaRenderState, OosnaModel> parent) {
        super(parent);
    }

    @Override
    public void submit(PoseStack ps, SubmitNodeCollector out, int light, OosnaRenderState s, float yRot, float xRot) {
        int v = (int) (70 + 185 * Math.min(1f, s.glow));
        int tint = 0xFF000000 | v << 16 | v << 8 | v;
        out.order(1).submitModel(getParentModel(), s, ps, RenderTypes.eyes(GLOW), 0xF000F0, OverlayTexture.NO_OVERLAY, tint, null, s.outlineColor);
    }
}
