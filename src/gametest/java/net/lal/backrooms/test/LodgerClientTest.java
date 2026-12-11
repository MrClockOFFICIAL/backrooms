package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.Level0Dimension;
import net.lal.backrooms.lodger.Lodger;
import net.lal.backrooms.lodger.LodgerEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;

/** The Lodger: shows up on the ceiling a few blocks off, follows, drops on a lingering player, and is driven off by a flashlight. */
public class LodgerClientTest implements FabricClientGameTest {
    private int shot = 1500;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("difficulty normal");
            server.runCommand("time set 6000");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            server.runCommand("effect give @p night_vision 99999 0 true");
            BlockPos spot = server.computeOnServer(s -> {
                var L0 = Level0Dimension.level(s);
                var p = s.getPlayerList().getPlayers().get(0);
                BlockPos at = Level0Dimension.randomSpot(L0, p.getRandom(), 3);
                net.lal.backrooms.BackroomsDims.send(p, L0, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0);
                return at;
            });
            ctx.waitTicks(80);
            server.runCommand("gamemode survival @p");
            ctx.waitTicks(10);
            System.out.println("[lodger] player at " + server.computeOnServer(s -> Level0Dimension.level(s).players().get(0).position()) + " spot " + spot);
            LodgerEntity l = server.computeOnServer(s -> {
                var L = Level0Dimension.level(s);
                var p = L.players().get(0);
                return Lodger.summon(L, p);
            });
            System.out.println("[lodger] noCeil " + Lodger.noCeil + " blocked " + Lodger.blocked + " player y " + server.computeOnServer(s -> Level0Dimension.level(s).players().get(0).getY()) + " spot " + spot);
            check(l != null, "no Lodger could be placed on the ceiling");
            ctx.waitTicks(30);
            // look up at it
            server.runOnServer(s -> {
                var p = Level0Dimension.level(s).players().get(0);
                var c = l.getBoundingBox().getCenter();
                p.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, c);
            });
            ctx.waitTicks(10);
            snap(ctx, sp, "lodger_on_ceiling");
            double h = server.computeOnServer(s -> l.getY());
            System.out.printf(Locale.ROOT, "[lodger] hangs at y %.2f, state %d, player at %s%n", h, l.state(), spot);
            check(l.isAlive() && l.hanging(), "the Lodger isn't hanging");
            // linger: stand still; it should creep over and grab
            server.runCommand("effect give @p resistance 99999 4 true");   // so the test player lives through the grab
            int waited = 0;
            while (waited < 900 && server.computeOnServer(s -> l.grabs) == 0) { ctx.waitTicks(20); waited += 20; }
            System.out.println("[lodger] pos " + l.position() + " player " + server.computeOnServer(s -> Level0Dimension.level(s).players().get(0).position()) + " alive " + l.isAlive());
            System.out.printf(Locale.ROOT, "[lodger] grab after %d ticks, state %d%n", waited, l.state());
            check(l.grabs > 0, "the Lodger never dropped on a player who stood still");
            snap(ctx, sp, "lodger_grabs");
            ctx.waitTicks(120);
            check(server.computeOnServer(s -> !l.isAlive() || l.state() == 3), "the Lodger didn't climb away after the grab");
            // a fresh one, driven off by a lit flashlight held on it
            server.runOnServer(s -> l.discard());
            LodgerEntity m = server.computeOnServer(s -> {
                var L = Level0Dimension.level(s);
                var p = L.players().get(0);
                return Lodger.summon(L, p);
            });
            check(m != null, "no second Lodger");
            server.runCommand("give @p backrooms:flashlight");
            ctx.waitTicks(5);
            server.runOnServer(s -> {
                var p = Level0Dimension.level(s).players().get(0);
                var st = p.getMainHandItem();
                if (!st.is(net.lal.backrooms.lights.Lights.FLASHLIGHT)) p.getInventory().setSelectedSlot(p.getInventory().findSlotMatchingItem(new net.minecraft.world.item.ItemStack(net.lal.backrooms.lights.Lights.FLASHLIGHT)));
                net.lal.backrooms.lights.Lights.setOn(p.getMainHandItem(), true);
            });
            int t = 0;
            while (t < 200 && server.computeOnServer(s -> m.repelled) == 0) {
                server.runOnServer(s -> Level0Dimension.level(s).players().get(0).lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, m.getBoundingBox().getCenter()));
                ctx.waitTicks(5); t += 5;
            }
            System.out.printf(Locale.ROOT, "[lodger] repelled after %d ticks%n", t);
            check(m.repelled > 0, "a flashlight beam didn't drive the Lodger off");
        }
    }

    private void snap(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%03d_%s", shot++, name)).withSize(1600, 900)
                .disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
