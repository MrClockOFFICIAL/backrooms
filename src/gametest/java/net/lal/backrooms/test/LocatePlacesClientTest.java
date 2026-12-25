package net.lal.backrooms.test;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/** Every word of /backrooms locate for the other levels built as you go finds its place, and you can stand in it. */
public class LocatePlacesClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        LocateAll.run(ctx, List.of("offices", "liminal_home", "studio", "basement", "water_damage", "parking_lot"));
    }
}
