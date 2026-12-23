package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.layers.Layers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** The layers under Level 0: the Basement and Water Damage build, you can stand in them, and they are joined by real stairs (a walk, no teleport). */
public class LayersClientTest implements FabricClientGameTest {
    private int shot = 1000;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("effect give @p resistance 99999 255 true");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });

            for (String where : new String[]{"basement", "water_damage"}) {
                server.runCommand("execute as @p at @p run backrooms go " + where);
                Trip.arrive(ctx, server);
                ctx.waitTicks(40);
                String res = server.computeOnServer(s -> {
                    ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                    ServerLevel L = (ServerLevel) p.level();
                    int layer = net.lal.backrooms.Strata.at(p.getY());
                    boolean solid = !L.getBlockState(p.blockPosition().below()).isAir();
                    return (L.dimension() == net.lal.backrooms.BackroomsDims.LEVEL0) + "|" + (layer == (where.equals("basement") ? net.lal.backrooms.Strata.BASEMENT : net.lal.backrooms.Strata.WATER))
                            + "|" + solid + "|" + L.getBlockState(p.blockPosition()).isAir() + "|" + Layers.Data.get(L, layer).tiles();
                });
                System.out.println("[layers] " + where + ": " + res);
                check(res.startsWith("true|true|true|true|"), where + ": " + res);
                snap(ctx, sp, where);
            }

            // the basement has no water at all
            int water = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0);
                int n = 0;
                for (int x = 0; x < 200; x++) for (int z = 0; z < 200; z++) for (int y = net.lal.backrooms.Strata.BASEMENT_FLOOR - 4; y < net.lal.backrooms.Strata.BASEMENT_FLOOR + 11; y++)
                    if (!L.getBlockState(new net.minecraft.core.BlockPos(x, y, z)).getFluidState().isEmpty()) n++;
                return n;
            });
            System.out.println("[layers] water blocks in the first basement section: " + water);
            check(water == 0, "the Basement has water in it: " + water);

            // the real way: from the open middle of Water Damage, on foot (floor and steps, nothing else), to the open middle of the Basement, and on up to the Studio's floor
            int[] steps = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0);
                int fw = net.lal.backrooms.Strata.WATER_FLOOR, fb = net.lal.backrooms.Strata.BASEMENT_FLOOR;
                int[] ws = Layers.Data.get(L, Layers.WATER).spot(0, 0), bs = Layers.Data.get(L, Layers.BASEMENT).spot(0, 0);
                if (ws == null || bs == null) return new int[]{-9, -9};
                var from = new net.minecraft.core.BlockPos(ws[0], fw + 1, ws[1]);
                var to = new net.minecraft.core.BlockPos(bs[0], fb + 1, bs[1]);
                return new int[]{StrataWalk.walk(L, from, to, -10, -10, 220, 220, fw, fb + 3), StrataWalk.walk(L, to, from, -10, -10, 220, 220, fw, fb + 3)};
            });
            System.out.println("[layers] on foot, Water to Basement: " + steps[0] + " steps; Basement to Water: " + steps[1]);
            check(steps[0] > 150 && steps[1] > 150, "no walk between Water Damage and the Basement: " + steps[0] + " / " + steps[1]);
            check(steps[0] < 3000, "the walk was too long: " + steps[0]);
        }
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private void snap(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        ctx.waitTicks(25);
        try { sp.getConnection().waitForChunksRender(); } catch (AssertionError e) { ctx.waitTicks(100); }
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%03d_layers_%s", shot++, name)).withSize(1280, 720).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
