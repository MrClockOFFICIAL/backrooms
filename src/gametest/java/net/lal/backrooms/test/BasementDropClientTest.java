package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.layers.Layers;
import net.lal.backrooms.level0.WaterBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** A rotten patch in the Basement's floor gives way when stood on, and you really fall (about 200 blocks, unhurt) onto the floor of Water Damage. */
public class BasementDropClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        net.lal.backrooms.layers.BasementConfig.get().rottenPatch = 1;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            var server = sp.getServer();
            server.runCommand("gamemode survival @p");
            server.runCommand("execute as @p at @p run backrooms go basement");
            Trip.arrive(ctx, server);
            ctx.waitTicks(40);
            int fb = net.lal.backrooms.Strata.BASEMENT_FLOOR, fw = net.lal.backrooms.Strata.WATER_FLOOR;
            BlockPos patch = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0);
                for (int x = 0; x < 200; x++) for (int z = 0; z < 200; z++)
                    if (L.getBlockState(new BlockPos(x, fb, z)).is(WaterBlocks.FLOOR_ROTTEN)) return new BlockPos(x, fb, z);
                return null;
            });
            System.out.println("[drop] a rotten patch at " + patch);
            if (patch == null) throw new AssertionError("no rotten patch in the first Basement section with rottenPatch = 1");
            server.runOnServer(s -> {
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                p.teleportTo(s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0), patch.getX() + 0.5, fb + 1, patch.getZ() + 0.5, java.util.Set.of(), 0, 0, false);
                p.setShiftKeyDown(false);
            });
            String where = "";
            float health = 0;
            for (int i = 0; i < 40; i++) {
                ctx.waitTicks(20);
                where = server.computeOnServer(s -> { var p = s.getPlayerList().getPlayers().get(0); return p.level().dimension().identifier() + " " + p.blockPosition() + " hp " + p.getHealth(); });
                if (server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getY() < fw + 4 && s.getPlayerList().getPlayers().get(0).onGround())) break;
            }
            System.out.println("[drop] after standing on rotten floor: " + where);
            boolean landed = server.computeOnServer(s -> { var p = s.getPlayerList().getPlayers().get(0); return p.getY() < fw + 4 && p.getY() > fw && p.isAlive() && p.getHealth() >= 19.9f; });
            if (!landed) throw new AssertionError("did not fall, whole, to the floor of Water Damage: " + where);
        }
    }
}
