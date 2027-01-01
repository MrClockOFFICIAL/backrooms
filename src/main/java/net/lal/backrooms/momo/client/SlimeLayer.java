package net.lal.backrooms.momo.client;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

import com.mojang.blaze3d.vertex.PoseStack;

import net.lal.backrooms.BackroomsMod;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Draws a {@link BoxMesh} for a creature whose own model has nothing in it: its boxes, the half-clear slime ones over them, and what of it glimmers. */
public final class SlimeLayer<S extends LivingEntityRenderState> extends RenderLayer<S, SlimeLayer.Nothing<S>> {
    /** A model with no parts. */
    public static final class Nothing<S extends LivingEntityRenderState> extends EntityModel<S> {
        public Nothing() { super(new ModelPart(List.of(), Map.of())); }
    }

    private static final int WHITE = 0xFFFFFFFF;
    private final BoxMesh mesh;
    private final Function<S, float[]> shape;
    private final Identifier skin, film, glow;

    public SlimeLayer(RenderLayerParent<S, Nothing<S>> parent, BoxMesh mesh, String name, boolean glows, Function<S, float[]> shape) {
        super(parent);
        this.mesh = mesh;
        this.shape = shape;
        skin = texture(name);
        film = texture(name + "_film");
        glow = glows ? texture(name + "_glow") : null;
    }

    public static Identifier texture(String name) { return Identifier.fromNamespaceAndPath(BackroomsMod.MOD_ID, "textures/entity/" + name + ".png"); }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector out, int light, S s, float yRot, float xRot) {
        if (s.isInvisible) return;
        float[] v = shape.apply(s);
        int overlay = LivingEntityRenderer.getOverlayCoords(s, 0);
        out.submitCustomGeometry(pose, RenderTypes.entityCutout(skin), (p, vc) -> mesh.draw(v, p, vc, light, overlay, WHITE, false, 0));
        out.submitCustomGeometry(pose, RenderTypes.entityTranslucentCull(film), (p, vc) -> mesh.draw(v, p, vc, light, overlay, WHITE, true, 0));
        if (glow != null) out.submitCustomGeometry(pose, RenderTypes.eyes(glow), (p, vc) -> mesh.draw(v, p, vc, 0xF000F0, overlay, WHITE, false, .05f));
    }
}
