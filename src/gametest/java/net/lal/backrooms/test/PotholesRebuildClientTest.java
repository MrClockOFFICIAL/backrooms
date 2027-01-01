package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;

import net.lal.backrooms.potholes.Potholes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

/** An old world's Potholes are cleared and built fresh once, the first time it's opened; whoever was in it is put somewhere they can stand; nothing else in the world is touched. */
public class PotholesRebuildClientTest implements FabricClientGameTest {
    private static final BlockPos IN = new BlockPos(20, 240, 6), HOME = new BlockPos(20, 200, 20);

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
                put(Potholes.level(s));
                Potholes.pretendOld(s);
                net.lal.backrooms.potholes.PotholesData.get(s).add(s.overworld().dimension(), HOME);
                var p = s.getPlayerList().getPlayers().get(0);
                p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                p.teleportTo(Potholes.level(s), 20.5, 241, 6.5, java.util.Set.of(), 0f, 0f, false);
            });
            ctx.waitTicks(20);
        }
        Potholes.cleared = -1;
        try (TestSingleplayerContext sp = save.open()) {
            sp.getServer().runOnServer(s -> {
                check(Potholes.cleared > 0, "an old world's Potholes is cleared (" + Potholes.cleared + " files)");
                check(!Potholes.level(s).getBlockState(IN).is(Blocks.GOLD_BLOCK), "what was built in the old Potholes is gone (" + Potholes.level(s).getBlockState(IN) + ")");   // (the new level may well have something of its own there)
                int solid = 0;
                for (int y = 1; y < 137; y++) if (!Potholes.level(s).getBlockState(new BlockPos(20, y, 6)).isAir()) solid++;
                check(solid > 40, "the new building is there");
                check(s.overworld().getBlockState(HOME).is(Blocks.GOLD_BLOCK), "the rest of the world is as it was");
            });
            ctx.waitTicks(20);
            sp.getServer().runOnServer(s -> {
                var p = s.getPlayerList().getPlayers().get(0);
                var L = Potholes.level(s);
                check(p.level() == L, "whoever was in it is still in it");
                BlockPos at = p.blockPosition();
                check(at.equals(Potholes.spawnOf(L, 0)) && L.getBlockState(at).getCollisionShape(L, at).isEmpty() && L.getBlockState(at.above()).getCollisionShape(L, at.above()).isEmpty()
                        && !L.getBlockState(at.below()).getCollisionShape(L, at.below()).isEmpty(), "where their way in comes out (" + at.toShortString() + ")");
                put(L);
            });
            ctx.waitTicks(20);
        }
        Potholes.cleared = -1;
        try (TestSingleplayerContext sp = save.open()) {
            sp.getServer().runOnServer(s -> {
                check(Potholes.cleared == -1, "it only happens once");
                check(Potholes.level(s).getBlockState(IN).is(Blocks.GOLD_BLOCK), "what's built in the new Potholes stays");
            });
        }
    }

    private static void put(ServerLevel L) {
        L.setBlockAndUpdate(L == L.getServer().overworld() ? HOME : IN, Blocks.GOLD_BLOCK.defaultBlockState());
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
        System.out.println("[phrebuild] " + msg);
    }
}
