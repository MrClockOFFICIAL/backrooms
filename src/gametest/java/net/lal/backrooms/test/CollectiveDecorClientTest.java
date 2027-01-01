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
        net.lal.backrooms.scare.client.Unreal.paused = true;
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
            parts(ctx, sp, server);
        }
    }

    /** The redone level's materials and parts, set out as a piece of hall: two pictures, straight on and from below. */
    static void parts(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server) {
        String in = "execute in backrooms:collective run ", b = "backrooms:col_";
        server.runCommand(in + "forceload add 5190 -3010 5215 -2985");
        for (String c : new String[]{"fill 5188 99 -3012 5214 112 -2986 air", "fill 5188 99 -3012 5214 99 -2986 " + b + "floor", "fill 5188 99 -3006 5214 99 -3003 " + b + "floor_slabs",
                "fill 5188 100 -3012 5193 109 -3012 " + b + "concrete", "fill 5194 100 -3012 5200 109 -3012 " + b + "concrete_board", "fill 5201 100 -3012 5205 109 -3012 " + b + "concrete_stained",
                "fill 5206 100 -3012 5209 109 -3012 " + b + "concrete_damp", "fill 5210 100 -3012 5214 109 -3012 " + b + "concrete_dark",
                "fill 5188 110 -3012 5214 110 -3006 " + b + "coffer", "fill 5188 105 -3011 5214 105 -3010 " + b + "ledge", "fill 5188 106 -3010 5205 106 -3010 " + b + "railing[facing=south]",
                "fill 5206 106 -3010 5214 106 -3010 " + b + "parapet[facing=south]",
                "setblock 5191 100 -3011 " + b + "steel_door[facing=south]", "setblock 5191 101 -3011 " + b + "steel_door_top[facing=south]",
                "setblock 5196 100 -3011 " + b + "dark_door[facing=south]", "setblock 5196 101 -3011 " + b + "dark_door[facing=south]",
                "fill 5198 100 -3011 5198 104 -3011 " + b + "fin[facing=south]", "fill 5203 100 -3011 5203 104 -3011 " + b + "fin[facing=south]",
                "fill 5204 103 -3011 5214 103 -3011 " + b + "pipes[facing=south]", "fill 5188 104 -3011 5197 104 -3011 " + b + "cable_run[facing=south]",
                "fill 5188 109 -3008 5214 109 -3008 " + b + "duct[facing=south]", "setblock 5193 102 -3011 " + b + "bulkhead_light[facing=south]", "setblock 5209 102 -3011 " + b + "emergency_light[facing=south]",
                "setblock 5200 101 -3011 " + b + "electrical_panel[facing=south]", "setblock 5212 101 -3011 " + b + "vent[facing=south]", "fill 5194 109 -3010 5196 109 -3010 " + b + "strip_light[axis=x]", "fill 5204 109 -3010 5206 109 -3010 " + b + "strip_light[axis=x]",
                "setblock 5201 101 -3011 " + b + "chalk[facing=south,way=1]", "setblock 5202 101 -3011 " + b + "chalk[facing=south,way=2]", "setblock 5206 101 -3011 " + b + "chalk[facing=south,way=3]", "setblock 5207 101 -3011 " + b + "chalk[facing=south,way=0]",
                "fill 5190 103 -3000 5212 103 -2999 " + b + "grating"}) server.runCommand(in + c);
        for (int x : new int[]{5195, 5201, 5208}) server.runCommand(in + "setblock " + x + " 109 -3006 " + b + "bulb");
        String[][] shots = {{"col_parts_front", "5201 100 -2996.5 180 -14"}, {"col_parts_left", "5194.5 100 -3005.5 180 -8"}, {"col_parts_right", "5208 100 -3005 180 -16"}};
        for (String[] sh : shots) {
            server.runCommand(in + "tp @p " + sh[1]);
            ctx.waitTicks(30);
            sp.getConnection().waitForChunksRender(false, 2400);
            ctx.takeScreenshot(TestScreenshotOptions.of(sh[0]).withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
        }
        server.runOnServer(s -> { for (net.minecraft.world.level.block.Block k : net.lal.backrooms.collective.CollectiveBlocks.ALL) for (var st : k.getStateDefinition().getPossibleStates()) st.getShape(s.overworld(), net.minecraft.core.BlockPos.ZERO); });
    }
}
