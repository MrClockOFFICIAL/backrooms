package net.lal.backrooms.offices.client;

import net.lal.backrooms.client.Renderers;
import net.lal.backrooms.offices.OfficeLift;

/** The Office Floors' client side. */
public final class OfficeClient {
    private OfficeClient() {}

    public static void init() {
        Renderers.entity(OfficeLift.TYPE, OfficeLiftRenderer::new);
        Renderers.entity(OfficeLift.PANEL, net.minecraft.client.renderer.entity.NoopRenderer::new);
    }
}
