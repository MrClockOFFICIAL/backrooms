package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.rdd.Rdd;
import net.lal.backrooms.rdd.RddGenerator;
import net.lal.backrooms.rdd.RddMultiblock;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The three RDD debug blocks: used in creative each builds a complete machine of its tier (its check passes, the generator is charged); in survival nothing is built. */
public class RddDebugBlockClientTest implements FabricClientGameTest {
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
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            for (int t = 1; t <= 3; t++) {
                final int tier = t;
                BlockPos at = new BlockPos(1200 + t * 40, 100, 600);
                // survival first: nothing is built
                server.runCommand("gamemode survival @p");
                ctx.waitTicks(5);
                boolean builtInSurvival = server.computeOnServer(s -> use(s, at, tier, false));
                if (builtInSurvival) throw new AssertionError("tier " + t + ": built in survival");
                server.runCommand("gamemode creative @p");
                ctx.waitTicks(5);
                String res = server.computeOnServer(s -> {
                    ServerLevel L = s.overworld();
                    use(s, at, tier, true);
                    BlockPos comp = at.offset(-4, 0, -6).offset(-2, 0, -3);
                    var f = RddMultiblock.check(L, comp);
                    StringBuilder sb = new StringBuilder();
                    for (var c : f.problems) sb.append(c.getString()).append("; ");
                    RddGenerator g = (RddGenerator) L.getBlockEntity(at.offset(-4, 0, -6).offset(4, 0, -2));
                    return sb + "|" + (g == null ? -1 : g.buffer());
                });
                System.out.println("[rddDebug] tier " + t + ": " + res);
                String[] q = res.split("\\|");
                if (!q[0].isEmpty()) throw new AssertionError("tier " + t + " machine fails its check: " + q[0]);
                if (Integer.parseInt(q[1]) <= 0) throw new AssertionError("tier " + t + " generator is empty");
                if (t == 1) {
                    server.runCommand(String.format("tp @p %d 102 %d facing %d 103 %d", at.getX() + 1, at.getZ() - 20, at.getX(), at.getZ() - 12));
                    ctx.waitTicks(60);
                    try { sp.getConnection().waitForChunksRender(); } catch (AssertionError e) { ctx.waitTicks(100); }
                    ctx.takeScreenshot(TestScreenshotOptions.of("rdd_debug_tier1"));
                }
            }
        }
    }

    /** Places tier t's debug block at {@code at} and uses it as the first player; true if a machine appeared. */
    private static boolean use(net.minecraft.server.MinecraftServer s, BlockPos at, int t, boolean wantBuild) {
        ServerLevel L = s.overworld();
        ServerPlayer p = s.getPlayerList().getPlayers().get(0);
        L.getChunk(at);
        L.setBlock(at, Rdd.DEBUG[t - 1].defaultBlockState(), 3);
        L.getBlockState(at).useWithoutItem(L, p, new BlockHitResult(Vec3.atCenterOf(at), net.minecraft.core.Direction.UP, at, false));
        return !L.getBlockState(at.offset(-4, 0, -6).offset(2, 0, -1)).isAir();
    }
}
