package net.lal.backrooms.gate.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.lal.backrooms.client.Renderers;
import net.lal.backrooms.gate.GateBlocks;
import net.lal.backrooms.gate.GateNet;
import net.minecraft.client.Minecraft;

public final class GateClient {
    private GateClient() {}

    public static void init() {
        Renderers.blockEntity(GateBlocks.MACHINE, c -> new GateRing());
        Renderers.blockEntity(GateBlocks.FAR_TYPE, c -> new GateRing.Far());
        Renderers.blockEntity(GateBlocks.TANK, c -> new GateParts.Tank());
        Renderers.blockEntity(net.lal.backrooms.clock.TownGate.POWERED, c -> new GateParts.Base());
        Renderers.blockEntity(GateBlocks.TOWER_TYPE, c -> new GateParts.Tower());
        ClientPlayNetworking.registerGlobalReceiver(GateNet.Status.TYPE, (p, ctx) -> {
            Minecraft mc = Minecraft.getInstance();
            var t = p.data();
            if (mc.gui.screen() instanceof GateScreen s && s.pos().asLong() == t.getLongOr("pos", 0)) s.update(t);
            else if (t.getBooleanOr("open", false)) mc.gui.setScreen(GateScreen.of(t));
        });
    }
}
