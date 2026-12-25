package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Level1Builder;
import net.lal.backrooms.pipes.PipeArea;
import net.lal.backrooms.pipes.PipeDreams;
import net.lal.backrooms.pipes.client.HeldPicture;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** The Pipe Area in the Parking Lot: how rare it is, that its tunnel is the same block for block on both sides, and walking through and back without a loading screen. */
public class PipeWayClientTest implements FabricClientGameTest {
    private static PipeArea.Spot spot;

    @Override
    public void runTest(ClientGameTestContext c) {
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            w.getConnection().waitForChunksRender();
            w.getServer().runOnServer(s -> {
                ServerLevel L = s.getLevel(Level1.KEY);
                Level1Builder b = Level1.builder(L);
                int n = 0, all = 0;
                double best = 1e9;
                for (int i = -40; i < 40; i++) for (int j = -40; j < 40; j++) {
                    all++;
                    if (!b.pipes(i, j)) continue;
                    n++;
                    if (b.gild(i * 144, j * 144) || b.gothic(i * 144, j * 144) || i == 0 && j == 0) throw new AssertionError("a Pipe Area where there mustn't be one");
                    double d = Math.hypot(i, j);
                    if (d < best) { best = d; spot = PipeArea.spot(L.getSeed(), i, j); }
                }
                BackroomsMod.LOGGER.info("[pipes] {} Pipe Areas in {} regions: 1 in {}; the nearest {} regions away", n, all, all / Math.max(1., n), best);
                if (all / (double) n < 9 || all / (double) n > 16) throw new AssertionError("1 in " + all / (double) n + " regions, not 1 in 12");
                Level1.buildAround(L, (spot.ri() * 3 + 1) * 48 + 24, (spot.rj() * 3 + 1) * 48 + 24, 1);
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                p.setGameMode(GameType.CREATIVE);
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 0));
                BlockPos at = PipeArea.front(spot);
                p.teleportTo(L, at.getX() - 5.5, at.getY(), at.getZ() + .5, java.util.Set.of(), -90, 0, false);
            });
            c.waitTicks(200);
            w.getConnection().waitForChunksRender();
            c.getInput().resizeWindow(1280, 800);
            c.takeScreenshot("pipeway_garage");
            w.getServer().runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                ServerLevel L = s.getLevel(Level1.KEY), P = PipeDreams.level(s);
                int bad = 0, n = 0;
                for (int x = spot.mouth(); x <= spot.x1(); x++) for (int z = spot.z0(); z <= spot.z1(); z++) for (int y = 0; y < 4; y++) {
                    BlockPos q = new BlockPos(x, net.lal.backrooms.pipes.Maze.floorY(0) + y, z);
                    P.getChunk(q);
                    n++;
                    if (P.getBlockState(q).getBlock() != L.getBlockState(q.offset(spot.dx(), spot.dy(), spot.dz())).getBlock()) bad++;
                }
                if (bad > 0) throw new AssertionError(bad + " of " + n + " blocks differ between the two sides");
                p.teleportTo(L, spot.mouth() + spot.dx() + 1.5, p.getY(), p.getZ(), java.util.Set.of(), -90, 0, false);
            });
            c.waitTicks(40);
            c.takeScreenshot("pipeway_tunnel");
            step(c, w, 0, 2.2, 0);
            c.takeScreenshot("pipeway_before");
            int loading = walk(c, 0, true);
            c.waitTicks(1);
            c.takeScreenshot("pipeway_during");
            c.waitTicks(30);
            c.takeScreenshot("pipeway_after");
            boolean there = w.getServer().computeOnServer(s -> PipeDreams.in(s.getPlayerList().getPlayers().getFirst().level()));
            if (!there || PipeArea.in != 1) throw new AssertionError("walking round the bend doesn't bring you into Pipe Dreams");
            if (HeldPicture.stoodIn < 1) throw new AssertionError("the loading screen wasn't covered");
            BackroomsMod.LOGGER.info("[pipes] the picture was held for {} ms", HeldPicture.longest);
            step(c, w, 180, 6.6, 1);
            walk(c, 180, false);
            c.waitTicks(30);
            c.takeScreenshot("pipeway_back");
            if (PipeArea.back != 1 || !w.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().getFirst().level().dimension() == Level1.KEY)) throw new AssertionError("turning round doesn't bring you back");
            // from further along, coming towards the bend from the garage's end of Pipe Dreams, nothing happens
            w.getServer().runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
                p.teleportTo(PipeDreams.level(s), spot.mouth() + 2.5, net.lal.backrooms.pipes.Maze.floorY(0), spot.a().z + .5, java.util.Set.of(), -90, 0, false);
            });
            c.waitTicks(100);
            if (PipeArea.back != 1) throw new AssertionError("moved back from the wrong side of the bend");
        }
    }

    /** Puts the player so far past the bend. */
    private static void step(ClientGameTestContext c, TestSingleplayerContext w, float yaw, double past, int side) {
        w.getServer().runOnServer(s -> {
            ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
            int k = side == 0 ? 1 : 0;
            p.teleportTo((ServerLevel) p.level(), spot.a().x + .5 + k * spot.dx(), net.lal.backrooms.pipes.Maze.floorY(0) + k * spot.dy(), spot.a().z + spot.a().half + 1 + past + k * spot.dz(), java.util.Set.of(), yaw, 0, false);
        });
        c.waitTicks(40);
    }

    /** Walks until the move has happened. Counts the ticks a loading screen was up. */
    private static int walk(ClientGameTestContext c, float yaw, boolean in) {
        int n = 0;
        c.getInput().holdKey(o -> o.keyUp);
        for (int t = 0; t < 120 && (in ? PipeArea.in : PipeArea.back) == 0; t++) c.waitTick();
        c.getInput().releaseKey(o -> o.keyUp);
        for (int t = 0; t < 60; t++) { if (c.computeOnClient(m -> m.gui.screen() instanceof LevelLoadingScreen)) n++; else if (t > 5) break; if (in && t == 3) return n; c.waitTick(); }
        return n;
    }
}
