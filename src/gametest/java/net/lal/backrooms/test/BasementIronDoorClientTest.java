package net.lal.backrooms.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.layers.BasementConfig;
import net.lal.backrooms.layers.Layers;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The Basement's iron door opens onto the foot of the stair up, and shuts behind you for good: the door is wall afterwards. */
public class BasementIronDoorClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        BasementConfig.get().ironDoor = 1;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            var server = sp.getServer();
            server.runCommand("gamemode creative @p");
            server.runCommand("execute as @p at @p run backrooms go basement");
            Trip.arrive(ctx, server);
            ctx.waitTicks(40);
            BlockPos door = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0);
                for (int x = 0; x < 200; x++) for (int z = 0; z < 200; z++) {
                    BlockPos q = new BlockPos(x, net.lal.backrooms.Strata.BASEMENT_FLOOR + 1, z);
                    if (L.getBlockState(q).is(BackroomsMod.BASEMENT_IRON_DOOR)) return q;
                }
                return null;
            });
            System.out.println("[irondoor] door at " + door);
            if (door == null) throw new AssertionError("no iron door was built in the first section");
            server.runOnServer(s -> {
                ServerLevel L = s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0);
                ServerPlayer p = s.getPlayerList().getPlayers().get(0);
                var st = L.getBlockState(door);
                st.useWithoutItem(L, p, new BlockHitResult(Vec3.atCenterOf(door), net.minecraft.core.Direction.NORTH, door, false));
            });
            ctx.waitTicks(30);
            String dim = server.computeOnServer(s -> { var p = s.getPlayerList().getPlayers().get(0); return p.level().dimension().identifier() + "@" + p.getBlockX() + "," + p.getBlockY() + "," + p.getBlockZ(); });
            boolean sealed = server.computeOnServer(s -> !s.getLevel(net.lal.backrooms.BackroomsDims.LEVEL0).getBlockState(door).is(BackroomsMod.BASEMENT_IRON_DOOR));
            System.out.println("[irondoor] now in " + dim + ", door sealed " + sealed);
            if (!dim.startsWith("backrooms:level0@")) throw new AssertionError("the door took you out of Level 0: " + dim);
            String[] pos = dim.substring(dim.indexOf('@') + 1).split(",");
            if (Math.abs(Integer.parseInt(pos[0]) - door.getX()) > 3 || Math.abs(Integer.parseInt(pos[2]) - door.getZ()) > 3 || Integer.parseInt(pos[1]) < door.getY() - 1) throw new AssertionError("the door did not put you on the stair behind it: " + dim);
            if (!sealed) throw new AssertionError("the door stayed a door");
        }
    }
}
