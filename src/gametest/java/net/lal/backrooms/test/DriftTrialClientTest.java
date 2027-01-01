package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Level1Blocks;
import net.lal.backrooms.level1.halls.Drift;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The distance trick: a plain stretch of hall, somebody moved a step of the grid each way, and the pictures before and after. */
public class DriftTrialClientTest implements FabricClientGameTest {
    static final int X = 48 * 400, Z = 40 * 500, Y = 64;

    static BlockState at(int x, int y, int z) {
        int mx = Math.floorMod(x, 48), mz = Math.floorMod(z, 40), px = Math.floorMod(x, 8), pz = Math.floorMod(z, 20);
        if (y < Y) return (pz >= 2 && pz <= 7 || pz >= 14) && px == 4 ? Level1Blocks.FLOOR_LINE.defaultBlockState() : Level1Blocks.CONCRETE.defaultBlockState();
        if (y > Y + 4) return Level1Blocks.CEILING.defaultBlockState();
        if (px < 2 && pz < 2) return Level1Blocks.PILLAR.defaultBlockState();
        if (mz == 20 && mx < 26 || mx == 32 && mz > 2 && mz < 18) return Level1Blocks.WALL.defaultBlockState();
        if (y == Y + 4 && px >= 3 && px <= 5 && (pz == 4 || pz == 10 || pz == 16)) return Level1Blocks.TUBE.defaultBlockState().setValue(Level1Blocks.Tube.AXIS, Direction.Axis.X).setValue(Level1Blocks.Tube.LIT, (mx * 7 + mz) % 11 > 2);
        return Blocks.AIR.defaultBlockState();
    }

    @Override
    public void runTest(ClientGameTestContext c) {
        Level1.noEvents = Level1.noSmilers = Level1.noWorkers = Level1.pauseBuilding = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.level1.halls.Crates.paused = true;
        net.lal.backrooms.level1.Thirst.paused = true;
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            w.getConnection().waitForChunksRender();
            w.getServer().runOnServer(s -> {
                ServerLevel L = s.getLevel(Level1.KEY);
                BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
                for (int x = X - 170; x < X + 170; x++) for (int z = Z - 150; z < Z + 150; z++) for (int y = Y - 1; y <= Y + 5; y++) L.setBlock(p.set(x, y, z), at(x, y, z), Block.UPDATE_CLIENTS);
                ServerPlayer q = s.getPlayerList().getPlayers().getFirst();
                q.setGameMode(GameType.SURVIVAL);
                q.teleportTo(L, X + 4.5, Y, Z + 10.5, java.util.Set.of(), -90, 0, false);
            });
            c.getInput().resizeWindow(1280, 800);
            c.runOnClient(mc -> mc.options.renderDistance().set(10));                              // (their game draws 10 chunks, and the server isn't told yet: it sends 5, as one set to little would)
            c.waitTicks(500);
            c.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            int[][] by = {{48, 0, -90}, {-48, 0, -90}, {0, 40, 0}, {0, -40, 0}, {48, 0, -40}, {-48, 0, 135}};
            StringBuilder bad = new StringBuilder();
            // twice: with the long views the trial's halls have, where a move that would leave a hole at the far end mustn't be made; then with every hall closed off, where all must
            int made = 0, held = 0;
            for (int n = 0; n < by.length * 2; n++) {
                int k = n;
                if (n == by.length) {
                    c.runOnClient(mc -> mc.options.broadcastOptions());                                       // and now all 10
                    w.getServer().runOnServer(s -> {
                        ServerLevel L = s.getLevel(Level1.KEY);
                        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
                        for (int x = X - 170; x < X + 170; x++) for (int z = Z - 150; z < Z + 150; z++) if (Math.floorMod(x, 48) == Math.floorMod(X + 32, 48) || Math.floorMod(z, 40) == Math.floorMod(Z + 20, 40))
                            for (int y = Y; y <= Y + 4; y++) L.setBlock(p.set(x, y, z), Level1Blocks.WALL.defaultBlockState(), Block.UPDATE_CLIENTS);
                    });
                    c.waitTicks(200);
                }
                int[] b = by[k % by.length];
                float yaw = b[2];
                w.getServer().runOnServer(s -> { ServerPlayer q = s.getPlayerList().getPlayers().getFirst(); q.teleportTo(q.level(), X + 4.5, Y, Z + 10.5, java.util.Set.of(), yaw, 0, false); });
                c.waitTicks(20);
                w.getServer().runOnServer(s -> net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(s.getPlayerList().getPlayers().getFirst(), new Drift.Soon(b[0], 0, b[1])));
                c.waitTicks(40);
                // how much the picture changes by itself, standing still: the game's light shimmers, by up to 1.3 (over 24 frames; the move may differ by no more than that)
                var before = c.takeScreenshot(TestScreenshotOptions.of("drift_" + k + "_still0").withSize(960, 600));
                double still = 0, shimmer = 0;
                for (int i = 1; i <= 24; i++) { c.waitTick(); var f = c.takeScreenshot(TestScreenshotOptions.of("drift_" + k + "_still" + i % 7).withSize(960, 600)); still = Math.max(still, LongStairClientTest.apart(before, f)); shimmer = Math.max(shimmer, jumped(before, f)); before = f; }
                System.out.printf("[drift] standing still, one frame to the next differs by up to %.3f, %.2f in 10,000 dots jump%n", still, shimmer);
                var was = c.takeScreenshot(TestScreenshotOptions.of("drift_" + k + "_before").withSize(960, 600));
                double x0 = c.computeOnClient(mc -> mc.player.getX()), z0 = c.computeOnClient(mc -> mc.player.getZ());
                String r = w.getServer().computeOnServer(s -> Drift.shift(s.getPlayerList().getPlayers().getFirst(), b[0], b[1]) ? "" : Drift.why);
                System.out.printf("[drift] %d,%d looked at in %.1f ms: %s%n", b[0], b[1], Drift.nanos / 1e6, r.isEmpty() ? "moved" : r);
                if (n < by.length && r.startsWith("sees further")) { held++; continue; }
                if (!r.isEmpty()) { bad.append("move ").append(k).append(": ").append(r).append("; "); continue; }
                made++;
                for (int i = 1; i <= 6; i++) {
                    c.waitTick();
                    var f = c.takeScreenshot(TestScreenshotOptions.of("drift_" + k + "_after" + i).withSize(960, 600));
                    double d = LongStairClientTest.apart(was, f), x1 = c.computeOnClient(mc -> mc.player.getX()), z1 = c.computeOnClient(mc -> mc.player.getZ());
                    double j = jumped(was, f);
                    was = f;
                    System.out.printf("[drift]   frame %d: differs by %.3f, %.2f in 10,000 dots jump, moved %.2f %.2f%n", i, d, j, x1 - x0, z1 - z0);
                    if (d > Math.max(2.5, still) || j > Math.max(JUMP, shimmer)) bad.append("move ").append(k).append(" frame ").append(i).append(" differs by ").append(d).append(", ").append(j).append(" in 10,000 dots jump; ");
                }
            }
            System.out.println("[drift] the server goes by " + w.getServer().computeOnServer(s -> Math.min(s.getPlayerList().getViewDistance(), s.getPlayerList().getPlayers().getFirst().requestedViewDistance())) + " chunks");
            System.out.println("[drift] made " + made + ", held back " + held);
            if (held == 0 || made < by.length + 1) bad.append("made ").append(made).append(", held back ").append(held).append("; ");
            // the measure itself: a move that lands an eighth of a block wrong must show in it
            w.getServer().runOnServer(s -> { ServerPlayer q = s.getPlayerList().getPlayers().getFirst(); q.teleportTo(q.level(), X + 4.5, Y, Z + 10.5, java.util.Set.of(), -90, 0, false); });
            c.waitTicks(40);
            var right = c.takeScreenshot(TestScreenshotOptions.of("drift_right").withSize(960, 600));
            w.getServer().runOnServer(s -> { ServerPlayer q = s.getPlayerList().getPlayers().getFirst(); q.teleportTo(q.level(), X + 4.5, Y, Z + 10.625, java.util.Set.of(), -90, 0, false); });
            c.waitTicks(5);
            double off = jumped(right, c.takeScreenshot(TestScreenshotOptions.of("drift_wrong").withSize(960, 600)));
            System.out.printf("[drift] an eighth of a block wrong: %.2f in 10,000 dots jump%n", off);
            if (off < JUMP * 5) bad.append("a wrong move would hardly show: ").append(off).append("; ");
            // and it must not happen when something would give it away
            boolean told = w.getServer().computeOnServer(s -> {
                ServerPlayer q = s.getPlayerList().getPlayers().getFirst();
                q.teleportTo(q.level(), X + 4.5, Y, Z + 10.5, java.util.Set.of(), -90, 0, false);
                q.level().setBlock(new BlockPos(X + 44, Y, Z + 11), Blocks.CRAFTING_TABLE.defaultBlockState(), 3);
                return Drift.shift(q, 48, 0);
            });
            if (told) bad.append("moved with a block of their own in view; ");
            System.out.println("[drift] with a crafting table in view: " + (told ? "moved" : "not moved, " + Drift.why));
            if (!bad.isEmpty()) throw new AssertionError(bad.toString());
        }
    }

    /** How many dots in 10,000 may jump. */
    private static final double JUMP = 5;

    /** Dots in 10,000 that change by far more (or less) than the picture as a whole does: a lamp's shimmer changes it all a little, a seen move shifts edges. */
    private static double jumped(java.nio.file.Path a, java.nio.file.Path b) {
        try {
            var p = javax.imageio.ImageIO.read(a.toFile());
            var q = javax.imageio.ImageIO.read(b.toFile());
            double top = 0, under = 0;
            for (int y = 0; y < p.getHeight(); y++) for (int x = 0; x < p.getWidth(); x++) { int u = p.getRGB(x, y) >> 8 & 255, v = q.getRGB(x, y) >> 8 & 255; top += u * v; under += u * u; }
            double by = under == 0 ? 1 : top / under;
            int n = 0;
            for (int y = 0; y < p.getHeight(); y++) for (int x = 0; x < p.getWidth(); x++) if (Math.abs((p.getRGB(x, y) >> 8 & 255) * by - (q.getRGB(x, y) >> 8 & 255)) > 12) n++;
            return n * 1e4 / (p.getWidth() * (double) p.getHeight());
        } catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }
}
