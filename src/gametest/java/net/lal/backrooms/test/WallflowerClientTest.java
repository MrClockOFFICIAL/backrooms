package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.collective.Collective;
import net.lal.backrooms.collective.Wallflowers;
import net.lal.backrooms.collective.WallflowerEntity;
import net.lal.backrooms.collective.CollectiveBuilder;
import net.lal.backrooms.collective.CollectiveConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/**
 * The Wallflower: it hides as a block (a wall's pillar or a framed photograph), wakes when someone comes close, and its touch kills with a jumpscare.
 */
public class WallflowerClientTest implements FabricClientGameTest {
    private int shot = 970;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        Collective.pauseBuilding = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("gamemode survival @p");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            int cx = 40, cz = 40;
            server.runOnServer(s -> Collective.ensure(Collective.level(s), cx, cz));
            // stand somewhere in the cell
            BlockPos spot = server.computeOnServer(s -> Collective.spotNear(Collective.level(s), cx * 32 + 16, cz * 32 + 16));
            check(spot != null, "no floor found in the cell");
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:collective run tp @p %d %d %d", spot.getX(), spot.getY(), spot.getZ()));
            ctx.waitTicks(20);
            // the spawn roll: it comes disguised, far off
            int before = Wallflowers.spawned;
            server.runOnServer(s -> { Wallflowers.spawnNow = true; Wallflowers.tick(Collective.level(s)); });
            check(Wallflowers.spawned == before + 1, "no Wallflower was placed");
            WallflowerEntity w = server.computeOnServer(s -> Collective.level(s).getEntitiesOfClass(WallflowerEntity.class, new net.minecraft.world.phys.AABB(spot).inflate(80)).stream().findFirst().orElse(null));
            check(w != null, "no Wallflower entity");
            BlockPos at = server.computeOnServer(s -> w.placed().get(0));
            check(w.isDisguised(), "it was not disguised");
            boolean there = server.computeOnServer(s -> !Collective.level(s).getBlockState(at).isAir());
            check(there, "its disguise block is not in the world");
            System.out.println("[wallflower] hiding at " + at + " as " + server.computeOnServer(s -> Collective.level(s).getBlockState(at)));
            // a photo of it as a wall, then close up
            shotAt(ctx, sp, server, at.getX() + 0.5, at.getY(), at.getZ() + 0.5 - 3, new Vec3(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5), "wallflower_hiding");
            server.runCommand("effect give @p night_vision 99999 0 true");
            server.runCommand("effect give @p resistance 99999 255 true");
            // it wakes when you come close and the block goes
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:collective run tp @p %d %d %d", at.getX(), at.getY(), at.getZ() + 2));
            ctx.waitTicks(10);
            check(!server.computeOnServer(s -> w.isDisguised()), "it did not wake when someone stood next to it");
            check(server.computeOnServer(s -> Collective.level(s).getBlockState(at).isAir()), "its disguise stayed behind when it woke");
            ctx.waitTicks(10);
            shotAt(ctx, sp, server, at.getX() + 0.5, at.getY(), at.getZ() + 0.5 - 2.5, new Vec3(w.getX(), w.getY() + 1.2, w.getZ()), "wallflower_awake");
            // and it kills
            server.runCommand("effect clear @p resistance");
            ctx.waitTicks(200);
            boolean dead = server.computeOnServer(s -> !s.getPlayerList().getPlayers().get(0).isAlive());
            System.out.println("[wallflower] player dead after 10 s: " + dead + ", jumpscare " + net.lal.backrooms.scare.DeathJumpscares.lastSent
                    + ", message " + server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getCombatTracker().getDeathMessage().getString()));
        }
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    private void shotAt(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, double x, double y, double z, Vec3 at, String name) {
        double dx = at.x - x, dy = at.y - (y + 1.62), dz = at.z - z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:collective run tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(25);
        try {
            sp.getConnection().waitForChunksRender();
        } catch (AssertionError e) {
            ctx.waitTicks(100);
        }
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%03d_%s", shot++, name)).withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }
}
