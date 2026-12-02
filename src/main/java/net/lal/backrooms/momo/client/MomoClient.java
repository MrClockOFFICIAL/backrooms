package net.lal.backrooms.momo.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.lal.backrooms.bacteria.BacteriaEntities;
import net.lal.backrooms.bacteria.client.BacteriaModel;
import net.lal.backrooms.bacteria.client.BacteriaRenderer;
import net.lal.backrooms.momo.MomoEntities;

/** Client setup: model layers and renderers for Momo and The Bacteria. */
public class MomoClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ModelLayerRegistry.registerModelLayer(MomoModel.LAYER, MomoModel::createLayer);
        ModelLayerRegistry.registerModelLayer(MomoClassicModel.LAYER, MomoClassicModel::createLayer);
        EntityRendererRegistry.register(MomoEntities.MOMO, MomoRenderer::new);
        EntityRendererRegistry.register(MomoEntities.MOMO_APPARITION, MomoRenderer::new);
        ModelLayerRegistry.registerModelLayer(MomolingModel.LAYER, MomolingModel::createLayer);
        EntityRendererRegistry.register(MomoEntities.MOMOLING, MomolingRenderer::new);
        ModelLayerRegistry.registerModelLayer(BlobModel.LAYER, BlobModel::createLayer);
        ModelLayerRegistry.registerModelLayer(SlimeWalkerModel.LAYER, SlimeWalkerModel::createLayer);
        EntityRendererRegistry.register(MomoEntities.SLIME_BLOB, BlobRenderer::new);
        EntityRendererRegistry.register(MomoEntities.SLIME_WALKER, SlimeWalkerRenderer::new);
        ModelLayerRegistry.registerModelLayer(BacteriaModel.LAYER, BacteriaModel::createLayer);
        ModelLayerRegistry.registerModelLayer(net.lal.backrooms.bacteria.client.SkittererModel.LAYER, net.lal.backrooms.bacteria.client.SkittererModel::createLayer);
        ModelLayerRegistry.registerModelLayer(net.lal.backrooms.bacteria.client.HulkModel.LAYER, net.lal.backrooms.bacteria.client.HulkModel::createLayer);
        ModelLayerRegistry.registerModelLayer(net.lal.backrooms.bacteria.client.ShadeModel.LAYER, net.lal.backrooms.bacteria.client.ShadeModel::createLayer);
        ModelLayerRegistry.registerModelLayer(net.lal.backrooms.bacteria.client.BlightModel.LAYER, net.lal.backrooms.bacteria.client.BlightModel::createLayer);
        EntityRendererRegistry.register(BacteriaEntities.BACTERIA, BacteriaRenderer::new);
    }
}
