package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.lal.backrooms.level94.MotionPlan;
import net.lal.backrooms.level94.Level94;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

/** An old world's Motion is cleared and built fresh once, the first time it's opened; nothing else in the world is touched. */
public class MotionRebuildClientTest implements FabricClientGameTest {
    private static final BlockPos MOTION = new BlockPos(20, MotionPlan.GROUND + 60, 20), HOME = new BlockPos(20, 200, 20);

    @Override
    public void runTest(ClientGameTestContext ctx) {
        ctx.getInput().resizeWindow(320, 180);
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        TestWorldSave save;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            save = sp.getWorldSave();
            sp.getServer().runOnServer(s -> {
                put(s.overworld());
                put(Level94.level(s));
                Level94.pretendOld(Level94.level(s));
            });
            ctx.waitTicks(20);
        }
        Level94.rebuilt = -1;
        try (TestSingleplayerContext sp = save.open()) {
            sp.getServer().runOnServer(s -> {
                check(Level94.rebuilt > 0, "an old world's Motion is cleared (" + Level94.rebuilt + " files)");
                check(Level94.level(s).getBlockState(MOTION).isAir(), "what was built in the old Motion is gone");
                check(!Level94.level(s).getBlockState(new BlockPos(20, MotionPlan.GROUND - 3, 20)).isAir(), "the new ground is there");
                check(s.overworld().getBlockState(HOME).is(Blocks.GOLD_BLOCK), "the rest of the world is as it was");
                put(Level94.level(s));
            });
            ctx.waitTicks(20);
        }
        Level94.rebuilt = -1;
        try (TestSingleplayerContext sp = save.open()) {
            sp.getServer().runOnServer(s -> {
                check(Level94.rebuilt == -1, "it only happens once");
                check(Level94.level(s).getBlockState(MOTION).is(Blocks.GOLD_BLOCK), "what's built in the new Motion stays");
            });
        }
    }

    private static void put(ServerLevel L) {
        L.setBlockAndUpdate(L == L.getServer().overworld() ? HOME : MOTION, Blocks.GOLD_BLOCK.defaultBlockState());
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
        System.out.println("[motionrebuild] " + msg);
    }
}
