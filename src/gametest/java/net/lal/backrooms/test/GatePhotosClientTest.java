package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.gate.GateBuild;
import net.lal.backrooms.gate.GateMachine;
import net.lal.backrooms.gate.GateSim;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;

/** Pictures of the new RDD: the three tiers, shut and open, by day and by night, and their computers. It checks that each is found whole. */
public class GatePhotosClientTest implements FabricClientGameTest {
    static GateMachine at(MinecraftServer s, BlockPos p) { return (GateMachine) s.overworld().getBlockEntity(p); }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            TestServerContext server = sp.getServer();
            server.runCommand("time set 6000");
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("gamemode spectator @p");
            BlockPos[] c = new BlockPos[3], o = new BlockPos[3];
            for (int t = 1; t <= 3; t++) {
                BlockPos q = o[t - 1] = new BlockPos(400 + t * 40, 120, 400);
                server.runCommand(String.format(Locale.ROOT, "tp @p %.1f %d %.1f 180 8", q.getX() + 6.5, q.getY() + 3, q.getZ() + 13.5));
                ctx.waitTicks(20);
                server.runCommand(String.format(Locale.ROOT, "fill %d %d %d %d %d %d %s", q.getX() - 8, q.getY() - 1, q.getZ() - 8, q.getX() + 18, q.getY() - 1, q.getZ() + 14, t == 1 ? "minecraft:spruce_planks" : t == 2 ? "minecraft:smooth_stone" : "minecraft:light_gray_concrete"));
                c[t - 1] = server.computeOnServer(s -> GateBuild.build(s.overworld(), q, q.getX() / 40 - 10, true));
            }
            for (int t = 1; t <= 3; t++) {
                BlockPos q = o[t - 1], k = c[t - 1];
                String to = String.format(Locale.ROOT, "tp @p %.1f %d %.1f 158 8", q.getX() + 1.5, q.getY() + 3, q.getZ() + 12.5), front = String.format(Locale.ROOT, "tp @p %.1f %d %.1f 180 -4", q.getX() + 4.5, q.getY() + 2, q.getZ() + 9.5);
                server.runCommand("time set 6000");
                server.runCommand(to);
                sp.getConnection().waitForChunksRender(false, 2400);
                ctx.waitTicks(45);
                boolean whole = server.computeOnServer(s -> at(s, k).frame.whole);
                String why = server.computeOnServer(s -> at(s, k).frame.problems.stream().map(x -> x.getString()).toList().toString());
                if (!whole) throw new AssertionError("tier " + t + " isn't whole: " + why);
                shot(ctx, "gate_" + t + "_day_off");
                if (t == 1) ctx.takeScreenshot(TestScreenshotOptions.of("gate_window").disableCounterPrefix().withDestinationDir(Path.of("screenshots/gate")));
                server.runOnServer(s -> { var m = at(s, k); m.sim.tier = m.frame.tier; m.sim.timer = 0; m.sim.phase = GateSim.Phase.OPEN; for (int n = 0; n < 4; n++) m.sim.at[n] = m.sim.band[n] = 50; });
                ctx.waitTicks(60);
                shot(ctx, "gate_" + t + "_day_open");
                server.runCommand("time set 18000");
                server.runCommand(front);
                ctx.waitTicks(30);
                shot(ctx, "gate_" + t + "_night_open");
                server.runCommand(String.format(Locale.ROOT, "tp @p %.1f %.1f %.1f 165 24", k.getX() + 1.8, k.getY() + .9, k.getZ() + 2.6));
                server.runCommand("time set 6000");
                ctx.waitTicks(20);
                shot(ctx, "gate_" + t + "_things");
                String[] near = {"generator 8 1.2 6.2 180 32", "pump 11 1.2 6.2 180 32", "tower 11.6 2.6 5 205 4", "bolted 0.6 1.4 4.2 158 14", "ramp 4.5 2.2 6.2 180 24", "back 10 5 -9 28 14"};
                for (String n : near) {
                    String[] w = n.split(" ");
                    server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %s %s", q.getX() + Double.parseDouble(w[1]), q.getY() + Double.parseDouble(w[2]), q.getZ() + Double.parseDouble(w[3]), w[4], w[5]));
                    ctx.waitTicks(12);
                    shot(ctx, "gate_" + t + "_near_" + w[0]);
                }
                server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f 172 24", q.getX() + 9.4, q.getY() + .9, q.getZ() + 5.6));
                ctx.waitTicks(20);
                for (int i = 0; i < 30; i++) { ctx.waitTicks(2); ctx.takeScreenshot(TestScreenshotOptions.of(String.format(Locale.ROOT, "run_%d_%02d", t, i)).disableCounterPrefix().withDestinationDir(Path.of("screenshots/gate"))); }
                server.runCommand("gamemode creative @p");
                server.runCommand(String.format(Locale.ROOT, "tp @p %.1f %.1f %.1f 180 45", k.getX() + .5, (double) k.getY(), k.getZ() + 1.9));
                ctx.waitTicks(10);
                ctx.getInput().pressKey(opt -> opt.keyUse);
                ctx.waitTicks(40);
                boolean open = ctx.computeOnClient(mc -> mc.gui.screen() != null && mc.gui.screen().getClass().getName().contains("gate"));
                if (!open) throw new AssertionError("tier " + t + ": using the computer opened nothing");
                shot(ctx, "gate_" + t + "_screen");
                ctx.setScreen(() -> null);
                server.runCommand("gamemode spectator @p");
                server.runOnServer(s -> { var m = at(s, k); m.sim.wild = true; m.sim.strain = 100; m.sim.phase = GateSim.Phase.WILD; var L = s.overworld(); int i = 0; for (int[] w : net.lal.backrooms.gate.GateRingShape.COILS) if (i++ < 2) { BlockPos b = m.frame.at(w[0], w[1]); L.setBlock(b, L.getBlockState(b).setValue(net.lal.backrooms.gate.GateBlocks.BURNT, true), 3); } });
                server.runCommand(to);
                ctx.waitTicks(40);
                shot(ctx, "gate_" + t + "_wild");
                server.runOnServer(s -> { var m = at(s, k); m.sim.wild = false; m.sim.phase = GateSim.Phase.OFF; });
            }
        }
    }

    static void shot(ClientGameTestContext ctx, String n) {
        boolean screen = ctx.computeOnClient(mc -> { mc.gui.hud.getChat().clearMessages(true); return mc.gui.screen() != null; });
        if (screen) { ctx.takeScreenshot(TestScreenshotOptions.of(n).disableCounterPrefix().withDestinationDir(Path.of("screenshots/gate"))); return; }
        ctx.takeScreenshot(TestScreenshotOptions.of(n).withSize(1280, 720).disableCounterPrefix().withDestinationDir(Path.of("screenshots/gate")));
    }
}
