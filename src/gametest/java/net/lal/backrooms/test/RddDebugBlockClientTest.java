package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.rdd.Rdd;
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
        net.lal.backrooms.scare.client.Unreal.paused = true;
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
                    var f = net.lal.backrooms.gate.GateFrame.look(L, computer(L, at));
                    StringBuilder sb = new StringBuilder();
                    for (var c : f.problems) sb.append(c.getString()).append("; ");
                    if (f.tier != tier) sb.append("tier ").append(f.tier);
                    int least = Math.min(((net.lal.backrooms.gate.GateBlocks.TankEntity) L.getBlockEntity(f.pump)).left, ((net.lal.backrooms.gate.GateBlocks.TankEntity) L.getBlockEntity(f.generator)).left);
                    return sb + "|" + least;
                });
                System.out.println("[rddDebug] tier " + t + ": " + res);
                String[] q = res.split("\\|");
                if (!q[0].isEmpty()) throw new AssertionError("tier " + t + " machine fails its check: " + q[0]);
                if (Integer.parseInt(q[1]) <= 0) throw new AssertionError("tier " + t + " tanks are empty");
                if (t == 1) {
                    server.runCommand(String.format("tp @p %d 102 %d facing %d 103 %d", at.getX() + 1, at.getZ() + 6, at.getX(), at.getZ() - 8));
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
        return computer(L, at) != null;
    }

    private static BlockPos computer(ServerLevel L, BlockPos at) {
        for (BlockPos q : BlockPos.betweenClosed(at.offset(-8, 0, -14), at.offset(12, 3, 2))) if (L.getBlockEntity(q) instanceof net.lal.backrooms.gate.GateMachine) return q.immutable();
        return null;
    }
}
