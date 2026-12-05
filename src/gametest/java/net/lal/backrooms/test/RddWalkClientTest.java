package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.rdd.Rdd;
import net.lal.backrooms.rdd.RddConfig;
import net.lal.backrooms.rdd.RddController;
import net.lal.backrooms.rdd.RddGenerator;
import net.lal.backrooms.rdd.RddMultiblock;
import net.lal.backrooms.rdd.RddPortals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Walking into a machine's opening, for real: a survival player, the movement keys held down, a rift that's open. (RddClientTest
 * puts the player straight into the opening; that never tests walking in.) Each way a player might build and approach it.
 */
public class RddWalkClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        RddConfig c = RddConfig.get();
        c.activationSeconds = new int[]{5, 5, 5};
        c.riftSeconds = new int[]{900, 900, 900};
        c.malfunctionChance = new double[]{0, 0, 0};
        c.destinations = java.util.List.of(new java.util.LinkedHashMap<>(java.util.Map.of("level0", 100.0)), new java.util.LinkedHashMap<>(java.util.Map.of("level0", 100.0)),
                new java.util.LinkedHashMap<>(java.util.Map.of("level0", 100.0)));
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 6000");
            server.runCommand("gamerule doDaylightCycle false");
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("gamemode survival @p");
            server.runCommand("effect give @p resistance 99999 255 true");
            ctx.waitTicks(10);

            String[] ways = {"flush floor, straight in from behind", "ring on the floor, jump in from behind", "standing in the opening when it opens",
                    "ring on the floor, jump in from the front (the lane beside the generator)", "flush floor, straight in, with the rift's blocks gone (only its record left)"};
            boolean[] sunk = {true, false, true, false, true}, fromBehind = {true, true, true, false, true}, standing = {false, false, true, false, false}, noBlocks = {false, false, false, false, true};
            int failures = 0;
            for (int v = 0; v < ways.length; v++) {
                BlockPos o = new BlockPos(1200 + v * 40, 100, 600);
                server.runCommand(String.format(Locale.ROOT, "tp @p %d %d %d", o.getX() + 4, o.getY() + 3, o.getZ() - 12));
                ctx.waitTicks(20);
                BlockPos comp = server.computeOnServer(s -> RddClientTest.build(s.overworld(), o, 1));
                if (sunk[v]) server.runOnServer(s -> flush(s.overworld(), o));
                ctx.waitTicks(10);
                server.runOnServer(s -> {
                    RddGenerator g = (RddGenerator) s.overworld().getBlockEntity(o.offset(4, 0, -2));
                    g.feed(new ItemStack(Items.COAL, 1), player(s));
                    g.charge(30000);
                });
                ctx.waitTicks(30);
                if (standing[v]) server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f 180 0", o.getX() + 4.5, o.getY() + 1.0, o.getZ() + 0.5));      // (in the middle of the opening, before it opens)
                server.runOnServer(s -> ((RddController) s.overworld().getBlockEntity(comp)).action(player(s), 0));
                for (int i = 0; i < 120 && server.computeOnServer(s -> ((RddController) s.overworld().getBlockEntity(comp)).stage()) != RddController.OPEN; i++) ctx.waitTicks(5);
                int stage = server.computeOnServer(s -> ((RddController) s.overworld().getBlockEntity(comp)).stage());
                check(stage == RddController.OPEN, "[" + ways[v] + "] the rift never opened (stage " + stage + ")");
                if (noBlocks[v])
                    server.runOnServer(s -> {
                        for (BlockPos q : RddMultiblock.openingCells(o, Direction.Axis.X)) if (s.overworld().getBlockState(q).is(Rdd.RIFT)) s.overworld().setBlock(q, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                    });
                int riftBlocks = server.computeOnServer(s -> {
                    int n = 0;
                    for (BlockPos q : RddMultiblock.openingCells(o, Direction.Axis.X)) if (s.overworld().getBlockState(q).is(Rdd.RIFT)) n++;
                    return n;
                });
                int cells = RddMultiblock.openingCells(o, Direction.Axis.X).size();
                System.out.println("[walk] " + ways[v] + ": rift open, " + riftBlocks + " of " + cells + " opening cells are rift blocks");

                // stand a few blocks off, on the floor, facing the opening; hold forward (and jump, if the ring's on the floor)
                double floorY = sunk[v] ? o.getY() + 1 : o.getY();
                double px = fromBehind[v] ? o.getX() + 4.5 : o.getX() + 5.5, pz = fromBehind[v] ? o.getZ() + 4.5 : o.getZ() - 4.5;
                float yaw = fromBehind[v] ? 180 : 0;
                if (!standing[v]) server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f 0", px, floorY, pz, yaw));
                ctx.waitTicks(15);
                if (v == 0) ctx.takeScreenshot(TestScreenshotOptions.of("walk_before").withSize(854, 480).disableCounterPrefix().withDestinationDir(Path.of("screenshots/walk")));
                if (!standing[v]) ctx.getInput().holdKey(opt -> opt.keyUp);
                boolean through = false;
                String where = "";
                for (int t = 0; t < 80 && !through; t++) {
                    if (!sunk[v] && !standing[v] && t == 12) ctx.getInput().holdKey(opt -> opt.keyJump);                // (a player holds jump to climb on)
                    ctx.waitTick();
                    where = server.computeOnServer(s -> {
                        ServerPlayer p = player(s);
                        return p.level().dimension().identifier() + String.format(Locale.ROOT, " %.2f %.2f %.2f", p.getX(), p.getY(), p.getZ());
                    });
                    through = where.startsWith("backrooms:level0");
                    if (!sunk[v] && t < 60 && t % 6 == 0) System.out.println("[walk]   t=" + t + " " + where);
                }
                if (!standing[v]) ctx.getInput().releaseKey(opt -> opt.keyUp);
                if (!sunk[v]) ctx.getInput().releaseKey(opt -> opt.keyJump);
                System.out.println("[walk] " + ways[v] + ": " + (through ? "TELEPORTED" : "NOT teleported") + ", player at " + where);
                if (!through) failures++;
                // back to the overworld for the next way
                server.runOnServer(s -> player(s).teleportTo(s.overworld(), o.getX() + 4.5, o.getY() + 5, o.getZ() - 12, java.util.Set.of(), 0, 0, false));
                ctx.waitTicks(80);                                                  // (past the cooldown, out of the way)
            }
            System.out.println("[walk] travels: " + RddPortals.travels);
            check(failures == 0, failures + " of " + ways.length + " ways of walking into the opening didn't teleport");
            System.out.println("[walk] all good");
        }
    }

    /** The ground raised to the ring's threshold: the bottom row of the ring is set into the floor, flush with it. */
    static void flush(ServerLevel L, BlockPos o) {
        for (BlockPos q : BlockPos.betweenClosed(o.offset(-6, 0, -15), o.offset(12, 0, 5)))
            if (L.getBlockState(q).isAir()) L.setBlock(q, Blocks.SMOOTH_STONE.defaultBlockState(), Block.UPDATE_ALL);
    }

    static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
