package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.level1.Thirst;
import net.lal.backrooms.vitals.Vitals;
import net.lal.backrooms.vitals.client.VitalsHud;
import net.minecraft.server.level.ServerPlayer;

/** Thirst and stamina in every level: a rate for each level, thirst really falling in Level 0, stamina spent by sprinting and back when still, no sprint at 0, the bars. */
public class VitalsClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private static ServerPlayer player(net.minecraft.server.MinecraftServer s) {
        return s.getPlayerList().getPlayers().get(0);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode survival @p");
            // every level has a thirst rate (the Parking Lot has its own)
            String rates = server.computeOnServer(s -> {
                StringBuilder sb = new StringBuilder();
                for (var k : new net.minecraft.resources.ResourceKey[]{net.lal.backrooms.BackroomsDims.LEVEL0, net.lal.backrooms.pools.Poolrooms.KEY,
                        net.lal.backrooms.BackroomsDims.FISHER_MILL, net.lal.backrooms.potholes.PotholesData.DIMENSION, net.lal.backrooms.level94.Level94.KEY,
                        net.lal.backrooms.collective.Collective.KEY, net.lal.backrooms.dreamworld.Dreamworld.KEY, net.lal.backrooms.lattice.Lattice.KEY}) {
                    double r = Vitals.secondsPerPoint(k);
                    if (r <= 0) throw new AssertionError("no thirst rate for " + k);
                    sb.append(k.identifier().getPath()).append('=').append(r).append(' ');
                }
                return sb.toString();
            });
            System.out.println("[vitals-test] seconds per point: " + rates);
            check(Vitals.stillExhausted(false, 0) && Vitals.stillExhausted(false, 25) && Vitals.stillExhausted(true, 30) && !Vitals.stillExhausted(true, 35) && !Vitals.stillExhausted(false, 26),
                    "the exhausted rule is wrong");
            // in the Overworld: no bars
            ctx.waitTicks(10);
            check(!ctx.computeOnClient(c -> VitalsHud.visible()), "the bars show in the Overworld");
            // Level 0: bars, thirst falling
            server.runCommand("execute as @p at @p run backrooms go level0");
            Trip.arrive(ctx, server);
            ctx.waitTicks(80);
            check(ctx.computeOnClient(c -> VitalsHud.visible()), "no bars in Level 0");
            Thirst.paused = false;
            server.runOnServer(s -> Thirst.set(player(s), 50));
            ctx.waitTicks(20 * 62);
            float t = server.computeOnServer(s -> Thirst.get(player(s)));
            System.out.println("[vitals-test] Level 0 thirst after about 60 s from 50: " + t);
            check(t < 48.5f && t > 46.5f, "Level 0 thirst should be about 47.5 after a minute, got " + t);
            Thirst.paused = true;
            // stamina: sprinting spends it, standing still gives it back
            server.runOnServer(s -> Vitals.set(player(s), 100));
            Vitals.testSprint = true;
            ctx.waitTicks(40);
            float spent = server.computeOnServer(s -> Vitals.stamina(player(s)));
            Vitals.testSprint = false;
            check(spent < 94 && spent > 88, "sprinting for 2 seconds should leave about 92 (4 a second), got " + spent);
            ctx.waitTicks(40);
            float back = server.computeOnServer(s -> Vitals.stamina(player(s)));
            check(back > spent + 5, "stamina didn't come back: " + spent + " -> " + back);
            // at 0 you cannot sprint
            server.runOnServer(s -> Vitals.set(player(s), 0));
            ctx.waitTicks(5);
            check(ctx.computeOnClient(c -> VitalsHud.exhausted()), "the client doesn't know it's exhausted");
            // at 25 you can only walk, until it has come back to 35
            server.runOnServer(s -> Vitals.set(player(s), 25));
            ctx.waitTicks(5);
            check(ctx.computeOnClient(c -> VitalsHud.exhausted()), "at 25 you can still sprint");
            server.runOnServer(s -> Vitals.set(player(s), 60));
            ctx.waitTicks(5);
            check(!ctx.computeOnClient(c -> VitalsHud.exhausted()), "at 60 you still can't sprint");
            // thirsty: slower recovery
            server.runOnServer(s -> { Thirst.set(player(s), 10); Vitals.set(player(s), 30); });
            ctx.waitTicks(20);
            float slow = server.computeOnServer(s -> Vitals.stamina(player(s))) - 30;
            server.runOnServer(s -> { Thirst.set(player(s), 80); Vitals.set(player(s), 30); });
            ctx.waitTicks(20);
            float fast = server.computeOnServer(s -> Vitals.stamina(player(s))) - 30;
            check(slow < fast - 3, "thirst didn't slow stamina: " + slow + " vs " + fast);
            // the picture
            server.runOnServer(s -> { Thirst.set(player(s), 64); Vitals.set(player(s), 70); });
            ctx.waitTicks(12);
            ctx.takeScreenshot(TestScreenshotOptions.of("vitals_level0").withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
            check(Math.abs(ctx.computeOnClient(c -> Thirst.get(c.player)) - 64) < 3, "the client's thirst is " + ctx.computeOnClient(c -> Thirst.get(c.player)));
            // creative: no bars
            server.runCommand("gamemode creative @p");
            ctx.waitTicks(10);
            check(!ctx.computeOnClient(c -> VitalsHud.visible()), "the bars show in creative");
            // and the Dreamworld has them too
            server.runCommand("gamemode survival @p");
            server.runCommand("execute as @p at @p run backrooms go dreamworld");
            Trip.arrive(ctx, server);
            ctx.waitTicks(80);
            check(ctx.computeOnClient(c -> VitalsHud.visible()), "no bars in the Dreamworld");
        }
    }
}
