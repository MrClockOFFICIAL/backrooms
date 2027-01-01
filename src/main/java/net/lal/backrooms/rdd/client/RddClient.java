package net.lal.backrooms.rdd.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.rdd.Rdd;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

/** The device's client side: its computer screens and the document reader. */
public final class RddClient {
    private RddClient() {}

    public static void init() {
        Rdd.client = new Rdd.Client() {
            @Override
            public void openDocument(int doc, boolean terminal) {
                Minecraft.getInstance().gui.setScreen(new DocumentScreen(doc, terminal));
            }

            @Override
            public void status(CompoundTag data) {
                Minecraft mc = Minecraft.getInstance();
                if (data.getBooleanOr("open", false)) {
                    if (mc.gui.screen() instanceof DesktopScreen ds && ds.pos() == data.getLongOr("pos", 0)) ds.update(data);
                    else mc.gui.setScreen(new DesktopScreen(data));
                } else if (mc.gui.screen() instanceof DesktopScreen m && m.pos() == data.getLongOr("pos", 0)) m.update(data);
            }
        };
        net.lal.backrooms.client.Renderers.blockEntity(net.lal.backrooms.studio.StudioProps.TURNER, net.lal.backrooms.studio.client.TurnerRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry.register(java.util.List.of(net.minecraft.client.color.block.BlockTintSources.constant(net.lal.backrooms.fisher_mill.MillBones.AGED)), net.lal.backrooms.fisher_mill.MillBlocks.BONES);
        net.lal.backrooms.client.Renderers.blockEntity(net.lal.backrooms.fisher_mill.MillPlant.WORKS, net.lal.backrooms.fisher_mill.client.WorksRenderer::new);
        net.lal.backrooms.client.Renderers.blockEntity(net.lal.backrooms.fisher_mill.MillAreas.MOVING, net.lal.backrooms.fisher_mill.client.MovingRenderer::new);
        net.lal.backrooms.client.Renderers.blockEntity(net.lal.backrooms.fisher_mill.MillRooms.SACKS, net.lal.backrooms.fisher_mill.client.SacksRenderer::new);
        net.lal.backrooms.client.Renderers.blockEntity(net.lal.backrooms.rdd.RddInstall.TOWER_ENTITY, TowerRenderer::new);
        net.lal.backrooms.client.Renderers.blockEntity(net.lal.backrooms.rdd.Cameras.CAMERA_ENTITY, CameraRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(Rdd.Status.TYPE, (p, ctx) -> Rdd.client.status(p.data()));
    }
}
