package net.lal.backrooms.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** Client setup for the levels themselves (ambience). Entities are set up in MomoClient. */
public class BackroomsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        OldPaper.init();
        net.lal.backrooms.achieve.client.PaperToast.init();
        net.lal.backrooms.rdd.client.WetPaper.init();
        LaidRug.init();
        LaidFloor.init();
        StockedShelf.init();
        ClientTickEvents.END_CLIENT_TICK.register(LevelAmbience::tick);
        ClientTickEvents.END_CLIENT_TICK.register(DiseaseShake::tick);
        ClientTickEvents.END_CLIENT_TICK.register(SanityHud::tick);
        SanityHud.register();
        ToleranceHud.register();
        net.lal.backrooms.vitals.client.VitalsHud.init();
        net.lal.backrooms.level94.client.Level94Client.init();
        net.lal.backrooms.studio.client.StudioClient.init();
        net.lal.backrooms.offices.client.OfficeClient.init();
        net.lal.backrooms.home.client.HomeClient.init();
        net.lal.backrooms.fun.client.FunClient.init();
        net.lal.backrooms.shop.client.EndClient.init();
        net.lal.backrooms.longstair.client.StairClient.init();
        net.lal.backrooms.pipes.client.HeldPicture.init();
        net.lal.backrooms.fisher_mill.client.TornDark.init();
        net.lal.backrooms.pipes.client.PipeAmbience.init();
        net.lal.backrooms.stilllife.client.StillLifeClient.init();
        net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(net.lal.backrooms.collective.client.WallflowerModel.LAYER, net.lal.backrooms.collective.client.WallflowerModel::createLayer);
        net.lal.backrooms.client.Renderers.entity(net.lal.backrooms.collective.CollectiveEntities.WALLFLOWER, net.lal.backrooms.collective.client.WallflowerRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(net.lal.backrooms.lodger.client.LodgerModel.LAYER, net.lal.backrooms.lodger.client.LodgerModel::createLayer);
        net.lal.backrooms.client.Renderers.entity(net.lal.backrooms.lodger.LodgerEntities.LODGER, net.lal.backrooms.lodger.client.LodgerRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(net.lal.backrooms.baylin.client.BaylinRenderer.LAYER, net.lal.backrooms.baylin.client.BaylinRenderer::createLayer);
        net.lal.backrooms.client.Renderers.entity(net.lal.backrooms.baylin.BaylinEntities.BAYLIN, net.lal.backrooms.baylin.client.BaylinRenderer::new);
        net.lal.backrooms.client.Renderers.entity(net.lal.backrooms.nirvana.NirvanaEntities.THC_MINECART, c -> new net.minecraft.client.renderer.entity.MinecartRenderer(c, net.minecraft.client.model.geom.ModelLayers.TNT_MINECART));
        net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(net.lal.backrooms.lattice.client.LatticeCoreModel.LAYER, net.lal.backrooms.lattice.client.LatticeCoreModel::createLayer);
        net.lal.backrooms.lattice.client.OosnaClient.init();
        net.lal.backrooms.clock.client.TownSky.init();
        net.lal.backrooms.clock.client.TownMachines.init();
        net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(net.lal.backrooms.clock.client.ClockManModel.LAYER, net.lal.backrooms.clock.client.ClockManModel::createLayer);
        net.lal.backrooms.client.Renderers.entity(net.lal.backrooms.clock.ClockMen.TYPE, net.lal.backrooms.clock.client.ClockManRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(net.lal.backrooms.clock.client.CarModel.LAYER, net.lal.backrooms.clock.client.CarModel::createLayer);
        net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry.registerModelLayer(net.lal.backrooms.clock.client.CarModel.BUS, net.lal.backrooms.clock.client.CarModel::createBus);
        net.lal.backrooms.client.Renderers.entity(net.lal.backrooms.clock.ClockMen.CAR, net.lal.backrooms.clock.client.CarRenderer::new);
        net.lal.backrooms.client.Renderers.entity(net.lal.backrooms.lattice.Oosna.TYPE, net.lal.backrooms.lattice.client.OosnaRenderer::new);
        net.lal.backrooms.client.Renderers.entity(net.lal.backrooms.lattice.LatticeCore.TYPE, net.lal.backrooms.lattice.client.LatticeCoreRenderer::new);
        net.lal.backrooms.rdd.client.RddClient.init();
        net.lal.backrooms.gate.client.GateClient.init();
        net.lal.backrooms.facility.client.FacilityClient.init();
        net.lal.backrooms.panel.client.PanelClient.init();
        net.lal.backrooms.cassette.client.TapeClient.init();
        net.lal.backrooms.momo.mind.client.PerceptionClient.init();
        net.lal.backrooms.momo.mind.client.MomoDebugHud.init();
        net.lal.backrooms.momo.gift.client.GiftScreens.init();
        if (net.lal.backrooms.momo.phone.PhoneSupport.installed()) net.lal.backrooms.momo.phone.client.PhoneFxClient.init();
        net.lal.backrooms.rdd.client.RadioClient.init();
        StormClient.init();
        ClientTickEvents.END_CLIENT_TICK.register(StormClient::tick);
        ClientTickEvents.END_CLIENT_TICK.register(net.lal.backrooms.scare.client.Unreal::tick);
        net.lal.backrooms.scare.client.Scares.init();
        net.lal.backrooms.level1.client.Level1Client.init();
        net.lal.backrooms.pools.client.PoolClient.init();
        net.lal.backrooms.lights.client.BeamLights.init();
        net.lal.backrooms.pools.client.PoolWater.init();
        IntercomClient.init();
        net.lal.backrooms.client.Renderers.entity(net.lal.backrooms.camp.CampItems.THROWN, net.minecraft.client.renderer.entity.ThrownItemRenderer::new);
    }
}
