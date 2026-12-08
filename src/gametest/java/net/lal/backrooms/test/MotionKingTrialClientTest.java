package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.level94.KingEntity;
import net.lal.backrooms.level94.Level94;
import net.lal.backrooms.level94.Level94Town;
import net.lal.backrooms.level94.Level94Trial;
import net.lal.backrooms.scare.DeathJumpscares;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;

/** The Animated King and his three nightmare rooms: pass them all, and fail one. */
public class MotionKingTrialClientTest implements FabricClientGameTest {
    private static void shot(ClientGameTestContext ctx, String name) {
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        Level94.noSpawns = true;
        Level94.noMusic = true;
        Level94.pauseBuilding = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode survival @p");
            server.runCommand("gamerule advance_time false");
            server.runCommand("execute in backrooms:level94 run time set 2000");
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            int[] cc = server.computeOnServer(s -> {
                Level94.enter(s.getPlayerList().getPlayers().get(0));
                return Level94.buildAround(Level94.level(s), 0, -96, 1).castleCenter();
            });
            int y = Level94Town.GROUND + Level94Town.CONE_H;
            server.runCommand(String.format("execute in backrooms:level94 run tp @p %d %d %d facing %d %d %d", cc[0], y, cc[1] + 3, cc[0], y + 1, cc[1] - 2));
            ctx.waitTicks(80);
            try { sp.getConnection().waitForChunksRender(); } catch (AssertionError e) { ctx.waitTicks(100); }
            int kings = server.computeOnServer(s -> Level94.level(s).getEntitiesOfClass(KingEntity.class, new net.minecraft.world.phys.AABB(new BlockPos(cc[0], y, cc[1])).inflate(20)).size());
            System.out.println("[king] kings in the throne room: " + kings);
            check(kings == 1, "exactly one Animated King should sit in the throne room (found " + kings + ")");
            shot(ctx, "king_throne");
            // accept the game
            server.runOnServer(s -> Level94Trial.begin(s.getPlayerList().getPlayers().get(0)));
            ctx.waitTicks(40);
            shot(ctx, "trial_1_corridor");
            // forward only loops back
            int[] pos = server.computeOnServer(s -> new int[]{Level94Trial.roomX(Level94.level(s), 0), Level94Trial.origin(Level94.level(s))[1]});
            server.runCommand(String.format("execute in backrooms:level94 run tp @p %d %d %d", pos[0] + 8, 9, pos[1] + 2));
            ctx.waitTicks(10);
            double dz = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getZ()) - pos[1];
            System.out.println("[king] after walking to the far end, z in the corridor: " + dz);
            check(dz > 25, "the far end should send you back to the start (z " + dz + ")");
            // behind the start: the way out, into the copy room
            server.runCommand(String.format("execute in backrooms:level94 run tp @p %d %d %d", pos[0] + 8, 9, pos[1] + 42));
            ctx.waitTicks(20);
            double px = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getX());
            System.out.println("[king] x after leaving the corridor: " + (px - pos[0]));
            check(px - pos[0] > 20 && px - pos[0] < 30, "the first room should lead into the second (x " + (px - pos[0]) + ")");
            ctx.waitTicks(10);
            shot(ctx, "trial_2_copy");
            // walk along the edge to the door
            server.runCommand(String.format("execute in backrooms:level94 run tp @p %d %d %d", pos[0] + 24 + 14, 9, pos[1] + 14));
            ctx.waitTicks(15);
            px = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getX());
            System.out.println("[king] x after the copy room: " + (px - pos[0]));
            check(px - pos[0] > 44, "the second room should lead into the third (x " + (px - pos[0]) + ")");
            ctx.waitTicks(10);
            shot(ctx, "trial_3_dark");
            server.runCommand(String.format("execute in backrooms:level94 run tp @p %d %d %d", pos[0] + 48 + 15, 9, pos[1] + 15));
            ctx.waitTicks(30);
            boolean inTrial = server.computeOnServer(s -> Level94Trial.inTrial(s.getPlayerList().getPlayers().get(0)));
            boolean alive = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).isAlive());
            System.out.println("[king] passed: inTrial " + inTrial + " alive " + alive);
            check(!inTrial && alive, "passing the third room should end the trial, alive");
            // failing: forward six times in the corridor
            server.runCommand("execute in backrooms:level94 run tp @p " + cc[0] + " " + y + " " + (cc[1] + 3));
            ctx.waitTicks(10);
            server.runOnServer(s -> Level94Trial.begin(s.getPlayerList().getPlayers().get(0)));
            ctx.waitTicks(10);
            for (int k = 0; k < 7; k++) {
                server.runCommand(String.format("execute in backrooms:level94 run tp @p %d %d %d", pos[0] + 8, 9, pos[1] + 2));
                ctx.waitTicks(4);
            }
            ctx.waitTicks(20);
            String killer = DeathJumpscares.lastSent == null ? "none" : DeathJumpscares.lastSent.entity();
            System.out.println("[king] failed: jumpscare from " + killer);
            check(killer.equals("backrooms:animated_king"), "failing should end in the King's jumpscare (got " + killer + ")");
        } finally {
            Level94.pauseBuilding = false;
        }
    }
}
