package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.level94.Level94;
import net.minecraft.core.BlockPos;

/** The odd doors in Motion's houses: about one in eight leads to the Parking Lot or the poolrooms, the rest go back the way you came. */
public class MotionExitsClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        Level94.noSpawns = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode creative @p");
            int[] counts = new int[3];
            for (int i = 0; i < 4000; i++) counts[Level94.exitKind(new BlockPos(100 + i * 7, 65, 300 - i * 3))]++;
            System.out.println("[exits] of 4000 doors: ordinary " + counts[0] + ", Parking Lot " + counts[1] + ", poolrooms " + counts[2]);
            if (counts[1] < 100 || counts[2] < 100 || counts[0] < 3000) throw new AssertionError("odd rates: " + counts[0] + "/" + counts[1] + "/" + counts[2]);
            for (int want = 1; want <= 2; want++) {
                final int kind = want;
                String where = server.computeOnServer(s -> {
                    var p = s.getPlayerList().getPlayers().get(0);
                    Level94.enter(p);
                    BlockPos door = null;
                    for (int i = 0; door == null; i++) { BlockPos q = new BlockPos(50 + i, 64, 50); if (Level94.exitKind(q) == kind) door = q; }
                    var L = Level94.level(s);
                    Level94.useDoor(L, p, door, net.lal.backrooms.level94.Level94Blocks.DOOR.defaultBlockState());
                    return p.level().dimension().identifier().toString();
                });
                ctx.waitTicks(20);
                // all drawn before the server is kept busy again: the test holds the drawing thread meanwhile, and the workers, full of sections that wait for it, could make no ground for the next door (it hung for an hour once)
                sp.getConnection().waitForChunksRender();
                System.out.println("[exits] kind " + kind + " led to " + where);
                String expect = kind == 1 ? "backrooms:level1" : "backrooms:pools";
                if (!where.equals(expect) && !where.contains(kind == 1 ? "level1" : "pool")) throw new AssertionError("kind " + kind + " led to " + where);
            }
        } finally {
        }
    }
}
