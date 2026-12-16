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

/** The layers under Level 0: the Basement and Water Damage build, you can stand in them, and their stairs lead to each other. */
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
                ctx.waitTicks(40);
                String res = server.computeOnServer(s -> {
                    ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                    boolean here = p.level().dimension() == (where.equals("basement") ? Layers.BASEMENT : Layers.WATER);
                    ServerLevel L = (ServerLevel) p.level();
                    boolean solid = !L.getBlockState(p.blockPosition().below()).isAir();
                    return here + "|" + solid + "|" + L.getBlockState(p.blockPosition()).isAir() + "|" + Layers.Data.get(L).tiles() + "|" + Layers.Data.get(L).flights().size();
                });
                System.out.println("[layers] " + where + ": " + res);
                check(res.startsWith("true|true|true|"), where + ": " + res);
                snap(ctx, sp, where);
            }

            // the basement has no water at all
            int water = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(Layers.BASEMENT);
                int n = 0;
                for (int x = 0; x < 200; x++) for (int z = 0; z < 200; z++) for (int y = 60; y < 75; y++)
                    if (!L.getBlockState(new net.minecraft.core.BlockPos(x, y, z)).getFluidState().isEmpty()) n++;
                return n;
            });
            System.out.println("[layers] water blocks in the first basement section: " + water);
            check(water == 0, "the Basement has water in it: " + water);

            // stairs: down from the Basement, up from Water Damage
            server.runCommand("execute as @p at @p run backrooms go basement");
            ctx.waitTicks(20);
            for (boolean down : new boolean[]{true, false}) {
                ResultFlight rf = server.computeOnServer(s -> {
                    ServerLevel L = s.getLevel(down ? Layers.BASEMENT : Layers.WATER);
                    for (Layers.Flight f : Layers.Data.get(L).flights())
                        if (f.down() == down && !f.toLevel0()) return new ResultFlight(f.x() + 0.5 + f.dir().getStepX() * (f.steps() + 0.2), f.floorY() - (down ? f.steps() - 1 : -f.steps()), f.z() + 0.5 + f.dir().getStepZ() * (f.steps() + 0.2), true);
                    return new ResultFlight(0, 0, 0, false);
                });
                check(rf.ok, (down ? "basement has no down flight" : "water damage has no up flight"));
                String dim = down ? "backrooms:basement" : "backrooms:water_damage";
                server.runCommand(String.format(Locale.ROOT, "execute in %s run tp @p %.2f %.2f %.2f", dim, rf.x, rf.y + 1, rf.z));
                ctx.waitTicks(30);
                String where = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).level().dimension().identifier().toString());
                System.out.println("[layers] end of the " + (down ? "down" : "up") + " flight -> " + where);
                check(where.equals(down ? "backrooms:water_damage" : "backrooms:basement"), "the flight led to " + where);
                snap(ctx, sp, down ? "after_down" : "after_up");
            }
        }
    }

    record ResultFlight(double x, double y, double z, boolean ok) {}

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private void snap(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        ctx.waitTicks(25);
        try { sp.getConnection().waitForChunksRender(); } catch (AssertionError e) { ctx.waitTicks(100); }
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%03d_layers_%s", shot++, name)).withSize(1280, 720).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
