package net.lal.backrooms.momo.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.lal.backrooms.momo.MomoEntities;

/** Client setup: Momo's model layer and renderers. */
public class MomoClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModelLayerRegistry.registerModelLayer(MomoModel.LAYER, MomoModel::createLayer);
        EntityRendererRegistry.register(MomoEntities.MOMO, MomoRenderer::new);
        EntityRendererRegistry.register(MomoEntities.MOMO_APPARITION, MomoRenderer::new);
    }
}
