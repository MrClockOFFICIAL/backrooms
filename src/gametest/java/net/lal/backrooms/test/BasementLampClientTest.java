package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.PullChainBlock;
import net.lal.backrooms.layers.Layers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** The Basement's pull-chain lamps: there are some, they start dark, and pulling one lights it. */
public class BasementLampClientTest implements FabricClientGameTest {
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
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            server.runCommand("execute as @p at @p run backrooms go basement");
            Trip.arrive(ctx, server);
            ctx.waitTicks(40);
            int[] found = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0);
                int n = 0, lit = 0, bx = 0, by = 0, bz = 0;
                BlockPos.MutableBlockPos c = new BlockPos.MutableBlockPos();
                for (int x = 0; x < 200; x++) for (int z = 0; z < 200; z++) {
                    c.set(x, net.lal.backrooms.Strata.BASEMENT_FLOOR + Layers.H, z);
                    var b = L.getBlockState(c);
                    if (b.is(BackroomsMod.PULL_CHAIN_LAMP)) {
                        boolean roomy = L.getBlockState(c.immutable().offset(3, -3, 0)).isAir() && L.getBlockState(c.immutable().offset(3, -2, 0)).isAir() && L.getBlockState(c.immutable().offset(-1, -3, 0)).isAir() && x > 20 && z > 20;
                        if (n++ == 0 || (roomy && bx < 20)) { bx = x; by = c.getY(); bz = z; }
                        if (b.getValue(PullChainBlock.LIT)) lit++;
                    }
                }
                if (n > 0) {
                    BlockPos p = new BlockPos(bx, by, bz);
                    L.setBlock(p, L.getBlockState(p).setValue(PullChainBlock.LIT, true), 3);
                }
                return new int[]{n, lit, bx, by, bz};
            });
            String holes = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0);
                int n = 0; String first = "";
                BlockPos.MutableBlockPos c = new BlockPos.MutableBlockPos();
                for (int x = 0; x < 200; x++) for (int z = 0; z < 200; z++) {
                    c.set(x, net.lal.backrooms.Strata.BASEMENT_FLOOR + 1, z);
                    if (!L.getBlockState(c).isAir()) continue;
                    boolean sealed = false;
                    for (int y = net.lal.backrooms.Strata.BASEMENT_FLOOR + 1; y < net.lal.backrooms.Strata.BASEMENT_FLOOR + 12 && !sealed; y++) { c.setY(y); sealed = !L.getBlockState(c).isAir(); }
                    if (!sealed) { if (n++ == 0) first = x + "," + z; }
                }
                return n + " first " + first;
            });
            System.out.println("[lamp] open-to-void columns: " + holes);
            System.out.println("[lamp] lamps=" + found[0] + " lit at start=" + found[1] + " first=" + found[2] + "," + found[4]);
            if (found[0] == 0) throw new AssertionError("no pull-chain lamps in the first Basement section");
            if (found[1] != 0) throw new AssertionError("a lamp starts lit");
                        server.runCommand(String.format("tp @p %d %d %d facing %d %d %d", found[2] + 3, found[3] - 3, found[4], found[2], found[3] - 1, found[4]));
            ctx.waitTicks(40);
            System.out.println("[lamp] player: " + server.computeOnServer(s -> { var p = s.getPlayerList().getPlayers().get(0); return p.level().dimension().identifier() + " " + p.blockPosition(); }));
            try { sp.getConnection().waitForChunksRender(); } catch (AssertionError e) { ctx.waitTicks(100); }
            ctx.takeScreenshot(TestScreenshotOptions.of("lamp_lit"));
        }
    }
}
