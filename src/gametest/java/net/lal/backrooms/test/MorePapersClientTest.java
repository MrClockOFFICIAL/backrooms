package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.dreamworld.DreamBlocks;
import net.lal.backrooms.dreamworld.Dreamworld;
import net.lal.backrooms.rdd.Lore;

/** The extra level papers (15 or more for each of Level 0, the poolrooms, the Parking Lot, the Fisher Mill, the Potholes, Motion, the Dreamworld and the Collective),
 *  and the paper that lies on the Dreamworld's ground. */
public class MorePapersClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            String report = server.computeOnServer(s -> {
                StringBuilder sb = new StringBuilder();
                for (String place : new String[]{Lore.LEVEL0, Lore.POOLS, Lore.LEVEL1, Lore.MILL, Lore.POTHOLES, Lore.MOTION, Lore.DREAM, Lore.COLLECTIVE, Lore.CLOCK, Lore.LATTICE}) {
                    int n = 0;
                    for (int i = 0; i < Lore.count(); i++) if (place.equals(Lore.placeOf(Lore.FIRST + i))) n++;
                    sb.append(place).append('=').append(n).append(' ');
                    if (n < 15) throw new AssertionError(place + " has only " + n + " papers");
                }
                // 30 Dec: every new story is there, whole, and a place nobody has told you about isn't named until you've read something from it
                for (String story : new String[]{"Round the Dial", "The Late Shift", "Night Turn", "The Milk Round", "All Stations", "The Long Walk", "Eleven Bays", "The Open Part", "The Shed Machine"})
                    check(Lore.SERIES.containsKey(story) && Lore.SERIES.get(story).size() >= 4, "the story " + story + " is missing or short");
                var p = s.getPlayerList().getPlayers().get(0);
                String before = net.lal.backrooms.rdd.Papers.summary(p).getString();
                check(!before.contains("Clock Dimension") && !before.contains("Lattice") && !before.contains("clock:") && !before.contains("Collective"), "the list of papers gives a secret place away: " + before);
                net.lal.backrooms.rdd.Papers.opened(p, Lore.SERIES.get("The Late Shift").get(0));
                check(net.lal.backrooms.rdd.Papers.summary(p).getString().contains("The Clock Dimension: 1/"), "a paper read in the clock town isn't counted there");
                return sb.toString();
            });
            System.out.println("[papers-test] per place: " + report);
            // a paper on the ground: use it and you hold a Dreamworld paper, and it's gone
            int got = server.computeOnServer(s -> {
                var level = s.getLevel(Dreamworld.KEY);
                var p = s.getPlayerList().getPlayers().get(0);
                var pos = new net.minecraft.core.BlockPos(0, 100, 0);
                level.getChunk(pos);
                level.setBlock(pos.below(), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(), 3);
                level.setBlock(pos, DreamBlocks.PAPER.defaultBlockState(), 3);
                int before = Lore.found;
                DreamBlocks.PAPER.defaultBlockState().useWithoutItem(level, p, new net.minecraft.world.phys.BlockHitResult(
                        net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false));
                check(level.getBlockState(pos).isAir(), "the paper was not taken");
                return Lore.found - before;
            });
            check(got == 1, "taking the ground paper gave " + got + " papers");
        }
    }
}
