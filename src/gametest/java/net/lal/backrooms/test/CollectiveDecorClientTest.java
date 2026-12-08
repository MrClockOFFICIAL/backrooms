package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;

/** The Collective's Christmas tree (two blocks tall) and an emergency light sitting flush on a wall. */
public class CollectiveDecorClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode creative @p");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            String in = "execute in backrooms:collective run ";
            server.runCommand(in + "forceload add 5000 -3000");
            server.runCommand(in + "fill 4990 99 -3010 5010 110 -2990 air");
            server.runCommand(in + "fill 4990 99 -3010 5010 99 -2990 backrooms:col_concrete");
            server.runCommand(in + "fill 4994 100 -3004 5006 106 -3004 backrooms:col_concrete");
            server.runCommand(in + "setblock 5000 100 -3000 backrooms:col_potted_tree");
            server.runCommand(in + "setblock 5000 101 -3000 backrooms:col_potted_tree_mid");
            server.runCommand(in + "setblock 5000 102 -3000 backrooms:col_potted_tree_top");
            // emergency light on the wall at z=-3004: the wall is north of it, so the light faces south
            server.runCommand(in + "setblock 5004 104 -3003 backrooms:col_emergency_light[facing=south]");
            ctx.waitTicks(20);
            server.runCommand(in + "tp @p 5003.5 100 -2995.5 160 -10");
            ctx.waitTicks(40);
            sp.getConnection().waitForChunksRender();
            ctx.takeScreenshot(TestScreenshotOptions.of("col_decor").withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
        }
    }
}
