package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.layers.BasementConfig;
import net.lal.backrooms.layers.Layers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

/** Basement service passages and numbered Vault piers; Water Damage's bedrooms, drips and Hydrolitis from wading. */
public class LayerExtrasClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        BasementConfig c = BasementConfig.get();
        c.passages = 12; c.bedrooms = 1; c.vaults = 100;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            var server = sp.getServer();
            server.runCommand("gamemode survival @p");
            server.runCommand("execute as @p at @p run backrooms go basement");
            Trip.arrive(ctx, server);
            ctx.waitTicks(60);
            String b = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0);
                int pipes = 0, signs = 0;
                java.util.Set<String> nums = new java.util.TreeSet<>();
                for (int x = 0; x < 200; x++) for (int z = 0; z < 200; z++) {
                    if (L.getBlockState(new BlockPos(x, net.lal.backrooms.Strata.BASEMENT_FLOOR + 3, z)).is(BackroomsMod.YELLOW_PIPE)) pipes++;
                    var st = L.getBlockState(new BlockPos(x, net.lal.backrooms.Strata.BASEMENT_FLOOR + 2, z));
                    if (st.is(Blocks.OAK_WALL_SIGN) && L.getBlockEntity(new BlockPos(x, net.lal.backrooms.Strata.BASEMENT_FLOOR + 2, z)) instanceof net.minecraft.world.level.block.entity.SignBlockEntity sb) {
                        signs++;
                        nums.add(sb.getText(net.minecraft.world.level.block.entity.SignTextSlot.FRONT).getMessages(false).get(1).getString());
                    }
                }
                return pipes + "," + signs + "," + nums;
            });
            System.out.println("[extras] basement pipes,signs,numbers: " + b);
            String[] f = b.split(",", 3);
            if (Integer.parseInt(f[0]) == 0) throw new AssertionError("no service passage pipes: " + b);
            if (Integer.parseInt(f[1]) == 0) throw new AssertionError("no numbers on the Vault piers: " + b);

            server.runCommand("execute as @p at @p run backrooms go water_damage");
            Trip.arrive(ctx, server);
            ctx.waitTicks(60);
            int beds = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0);
                int n = 0;
                for (int x = 0; x < 200; x++) for (int z = 0; z < 200; z++)
                    if (L.getBlockState(new BlockPos(x, net.lal.backrooms.Strata.WATER_FLOOR + 1, z)).is(Blocks.STRAW_BED)) n++;
                return n;
            });
            System.out.println("[extras] water damage bed blocks: " + beds);
            if (beds == 0) throw new AssertionError("no sodden bedroom with bedrooms = 1");
            // wade: a 3-deep pool around the player
            server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0);
                var p = s.getPlayerList().getPlayers().get(0);
                BlockPos at = new BlockPos(100, net.lal.backrooms.Strata.WATER_FLOOR + 1, 100);
                for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                    L.setBlock(at.offset(dx, -1, dz), Blocks.STONE.defaultBlockState(), 3);
                    for (int dy = 0; dy < 3; dy++) L.setBlock(at.offset(dx, dy, dz), Blocks.WATER.defaultBlockState(), 3);
                    for (int dy = 3; dy < 6; dy++) L.setBlock(at.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                }
                p.teleportTo(L, 100.5, net.lal.backrooms.Strata.WATER_FLOOR + 1, 100.5, java.util.Set.of(), 0f, 0f, true);
                return null;
            });
            ctx.waitTicks(470);
            boolean sick = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).hasEffect(net.lal.backrooms.level1.Level1Items.HYDROLITIS));
            if (!sick) throw new AssertionError("wading in deep water for 20 s gave no Hydrolitis");
        }
    }
}
