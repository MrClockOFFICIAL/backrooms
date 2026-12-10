package net.lal.backrooms.test;

import java.nio.file.Path;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.clock.*;
import net.lal.backrooms.lattice.OosnaEntity;
import net.lal.backrooms.rdd.Rdd;
import net.lal.backrooms.rdd.RddGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

/** The Clock RDD: the ring needs a computer and power, opens a crack 25 times as far in the overworld; Oosna comes through and breaks everything but the sealed blocks. */
public class ClockRddClientTest implements FabricClientGameTest {
    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        ClockDimension.pauseBuilding = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("effect give @p night_vision 99999 0 true");
            // 1. a ring with no computer and no power refuses; with both it opens
            String r1 = server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                var P = s.getPlayerList().getPlayers().get(0);
                BackroomsDims.send(P, L, 100.5, 64, 96.5, 0);
                L.getChunk(6, 6); L.getChunk(6, 5);
                for (int i = 0; i < 5; i++) for (int j = 0; j < 5; j++) {
                    boolean edge = i == 0 || i == 4 || j == 0 || j == 4;
                    L.setBlock(new BlockPos(100 + i, 64 + j, 100), edge ? ClockRdd.RING.defaultBlockState() : Blocks.AIR.defaultBlockState(), 3);
                }
                L.setBlock(new BlockPos(102, 68, 100), ClockRdd.CORE.defaultBlockState(), 3);
                ClockRdd.activate(L, new BlockPos(102, 68, 100), P);
                boolean refusedA = !ClockRdd.isOpen();
                L.setBlock(new BlockPos(102, 66, 97), Rdd.COMPUTER[0].defaultBlockState(), 3);
                ClockRdd.activate(L, new BlockPos(102, 68, 100), P);
                boolean refusedB = !ClockRdd.isOpen();
                L.setBlock(new BlockPos(97, 64, 100), Rdd.GENERATOR_BLOCK[0].defaultBlockState(), 3);
                if (L.getBlockEntity(new BlockPos(97, 64, 100)) instanceof RddGenerator g) g.charge(500);
                ClockRdd.activate(L, new BlockPos(102, 68, 100), P);
                int cracks = 0;
                for (int i = 1; i <= 3; i++) for (int j = 1; j <= 3; j++) if (L.getBlockState(new BlockPos(100 + i, 64 + j, 100)).is(ClockBlocks.CLOCK_CRACK)) cracks++;
                BlockPos far = ClockRdd.exitFor(new BlockPos(102, 66, 100));
                boolean farCrack = far != null && s.overworld().getBlockState(far).is(ClockBlocks.CLOCK_CRACK);
                return "noComputerRefused=" + refusedA + " noPowerRefused=" + refusedB + " open=" + ClockRdd.isOpen() + " saved=" + ClockRdd.savedCount(s) + " cracks=" + cracks + " far=" + far + " farCrack=" + farCrack;
            });
            System.out.println("RDD " + r1);
            check(r1.contains("noComputerRefused=true") && r1.contains("noPowerRefused=true") && r1.contains("open=true") && r1.contains("saved=1") && r1.contains("cracks=9") && r1.contains("farCrack=true") && r1.contains("far=BlockPos{x=2550"), "ring: " + r1);
            server.runCommand("execute in backrooms:clock run tp @p 102.5 65 106.5 180 -8");
            ctx.waitTicks(50);
            ctx.takeScreenshot(TestScreenshotOptions.of("996_clock_rdd").withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
            // 2. Oosna, walking the Clock Dimension, goes through
            String r2 = server.computeOnServer(s -> {
                var L = ClockDimension.level(s);
                OosnaEntity o = ClockRdd.spawnOosna(L, new BlockPos(110, 64, 108));
                return o == null ? "nospawn" : "spawned";
            });
            check(r2.equals("spawned"), "oosna: " + r2);
            ctx.waitTicks(260);
            server.computeOnServer(s -> { BackroomsDims.send(s.getPlayerList().getPlayers().get(0), s.overworld(), 2551.5, -59, 2503.5, 0); return 0; });
            ctx.waitTicks(40);
            String r3 = server.computeOnServer(s -> {
                var O = s.overworld();
                var list = O.getEntitiesOfClass(OosnaEntity.class, new net.minecraft.world.phys.AABB(2400, -64, 2400, 2700, 400, 2700));
                var inClock = ClockDimension.level(s).getEntitiesOfClass(OosnaEntity.class, new net.minecraft.world.phys.AABB(-300, -64, -300, 300, 400, 300));
                for (var oc : inClock) System.out.println("RDD debug oosna in clock at " + oc.blockPosition() + " phase=" + oc.phase + " ringTicks=" + oc.ringTicks + " rampage=" + oc.rampage + " alive=" + oc.isAlive());
                return "inOverworld=" + list.size() + (list.isEmpty() ? "" : " rampage=" + list.get(0).rampage + " at " + list.get(0).blockPosition());
            });
            System.out.println("RDD raid " + r3);
            check(r3.contains("inOverworld=1") && r3.contains("rampage=true"), "Oosna should come through and rampage: " + r3);
            // 3. he breaks planks and stone but not obsidian, bedrock or alloy blocks
            String r4 = server.computeOnServer(s -> {
                var O = s.overworld();
                var o = O.getEntitiesOfClass(OosnaEntity.class, new net.minecraft.world.phys.AABB(2400, -64, 2400, 2700, 400, 2700)).get(0);
                o.setPos(2600.5, 100, 2600.5);
                o.setYRot(0f);                                                               // facing south (+z)
                for (int dy = 0; dy < 4; dy++) for (int dx = -1; dx <= 1; dx++) {
                    O.setBlock(new BlockPos(2600 + dx, 100 + dy, 2602), dx == 0 ? Blocks.OBSIDIAN.defaultBlockState() : dx == 1 ? ClockBlocks.SHIELDED_ALLOY.defaultBlockState() : Blocks.OAK_PLANKS.defaultBlockState(), 3);
                    O.setBlock(new BlockPos(2600 + dx, 100 + dy, 2603), Blocks.STONE.defaultBlockState(), 3);
                }
                OosnaRaid.raid(O, o);
                int planks = 0, stone = 0, obs = 0, alloy = 0;
                for (int dy = 0; dy < 4; dy++) for (int dx = -1; dx <= 1; dx++) {
                    if (O.getBlockState(new BlockPos(2600 + dx, 100 + dy, 2602)).is(Blocks.OAK_PLANKS)) planks++;
                    if (O.getBlockState(new BlockPos(2600 + dx, 100 + dy, 2603)).is(Blocks.STONE)) stone++;
                    if (O.getBlockState(new BlockPos(2600 + dx, 100 + dy, 2602)).is(Blocks.OBSIDIAN)) obs++;
                    if (O.getBlockState(new BlockPos(2600 + dx, 100 + dy, 2602)).is(ClockBlocks.SHIELDED_ALLOY)) alloy++;
                }
                return "planks=" + planks + " stone=" + stone + " obsidian=" + obs + " alloy=" + alloy;
            });
            System.out.println("RDD break " + r4);
            check(r4.contains("obsidian=4") && r4.contains("alloy=4") && r4.contains("planks=0"), "protected blocks should stay and plain ones break: " + r4);
            // 4. the ring shuts after its time
            ctx.waitTicks(400);
            boolean closed = server.computeOnServer(s -> !ClockRdd.isOpen() && ClockDimension.level(s).getBlockState(new BlockPos(102, 66, 100)).isAir());
            System.out.println("RDD closed=" + closed);
            check(closed, "the ring should close after 30 seconds");
        }
    }
}
