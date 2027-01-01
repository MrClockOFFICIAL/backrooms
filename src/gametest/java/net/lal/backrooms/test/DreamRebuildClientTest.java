package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.lal.backrooms.dreamworld.DreamLayout;
import net.lal.backrooms.dreamworld.Dreamworld;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

/** An old world's Dreamworld is cleared and built fresh once, the first time it's opened; nothing else in the world is touched. */
public class DreamRebuildClientTest implements FabricClientGameTest {
    private static final BlockPos DREAM = new BlockPos(20, DreamLayout.GROUND + 40, 20), HOME = new BlockPos(20, 200, 20);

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
                put(Dreamworld.level(s));
                Dreamworld.pretendOld(Dreamworld.level(s));
            });
            ctx.waitTicks(20);
        }
        Dreamworld.rebuilt = -1;
        try (TestSingleplayerContext sp = save.open()) {
            sp.getServer().runOnServer(s -> {
                check(Dreamworld.rebuilt > 0, "an old world's Dreamworld is cleared (" + Dreamworld.rebuilt + " files)");
                check(Dreamworld.level(s).getBlockState(DREAM).isAir(), "what was built in the old Dreamworld is gone");
                check(!Dreamworld.level(s).getBlockState(new BlockPos(20, DreamLayout.natural(20, 20), 20)).isAir(), "the new ground is there");
                check(s.overworld().getBlockState(HOME).is(Blocks.GOLD_BLOCK), "the rest of the world is as it was");
                put(Dreamworld.level(s));
            });
            ctx.waitTicks(20);
        }
        Dreamworld.rebuilt = -1;
        try (TestSingleplayerContext sp = save.open()) {
            sp.getServer().runOnServer(s -> {
                check(Dreamworld.rebuilt == -1, "it only happens once");
                check(Dreamworld.level(s).getBlockState(DREAM).is(Blocks.GOLD_BLOCK), "what's built in the new Dreamworld stays");
            });
        }
    }

    private static void put(ServerLevel L) {
        L.setBlockAndUpdate(L == L.getServer().overworld() ? HOME : DREAM, Blocks.GOLD_BLOCK.defaultBlockState());
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
        System.out.println("[dreamrebuild] " + msg);
    }
}
