package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.bacteria.BacteriaConfig;
import net.lal.backrooms.bacteria.BacteriaEntity;
import net.lal.backrooms.bacteria.BacteriaNests;
import net.lal.backrooms.bacteria.BacteriaSpawner;
import net.lal.backrooms.bacteria.BlackMouldBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;

/**
 * Black mould and nests: a nest scatters mould on the floor, a second nest within 12 blocks merges into the first,
 * mould fades through its four ages and then is gone, and a spawn can come out of a nest (out of the player's sight).
 * Photographs the nest into screenshots/bacteria/.
 */
public class BacteriaNestClientTest implements FabricClientGameTest {
    private static final BlockPos B = BacteriaBrainClientTest.B;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        BacteriaConfig cfg = BacteriaConfig.get();
        cfg.spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("time set 6000");
            server.runCommand("gamemode creative @p");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runOnServer(s -> { BacteriaBrainClientTest.serpentine(s.overworld()); BacteriaBrainClientTest.gaps(s.overworld()); });
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            ctx.waitTicks(30);
            double x = B.getX(), y = B.getY(), z = B.getZ();
            tp(ctx, server, x + 2.5, y, z + 3.5, 0, 0);
            ctx.waitTicks(30);

            // a nest in the far corridor: mould on the floor round it
            BlockPos nest = B.offset(44, 0, 50);
            int[] placed = new int[1];
            boolean[] added = new boolean[3];
            server.runOnServer(s -> {
                var level = s.overworld();
                BacteriaNests.get(level).clearAll();
                added[0] = BacteriaNests.get(level).add(nest);
                added[1] = BacteriaNests.get(level).add(nest.offset(5, 0, 0));          // within 12: merged
                placed[0] = BacteriaNests.scatter(level, nest, 2, 6);
            });
            if (!added[0] || added[1]) throw new AssertionError("nest merge wrong: " + added[0] + " " + added[1]);
            if (placed[0] < 2) throw new AssertionError("only " + placed[0] + " mould patches placed round the nest");
            System.out.println("BACTERIA_NEST: nest recorded, merged; mould patches " + placed[0]);

            // fading: ages 0..3 then gone
            BlockPos fade = nest.offset(0, 0, -1);
            int[] ageSeen = new int[4];
            boolean[] gone = new boolean[1];
            server.runOnServer(s -> {
                var level = s.overworld();
                level.setBlock(fade, Blocks.AIR.defaultBlockState(), 2);
                level.setBlock(fade, BackroomsMod.BLACK_MOULD.defaultBlockState(), 2);
                var rnd = net.minecraft.util.RandomSource.create(3);
                for (int i = 0; i < 400; i++) {
                    var st = level.getBlockState(fade);
                    if (!st.is(BackroomsMod.BLACK_MOULD)) { gone[0] = true; break; }
                    ageSeen[st.getValue(BlackMouldBlock.AGE)]++;
                    st.randomTick(level, fade, rnd);
                }
            });
            if (!gone[0] || ageSeen[0] == 0 || ageSeen[1] == 0 || ageSeen[2] == 0 || ageSeen[3] == 0)
                throw new AssertionError("mould did not fade through its ages: " + java.util.Arrays.toString(ageSeen) + " gone " + gone[0]);
            System.out.println("BACTERIA_NEST: mould faded through all four ages and vanished");

            // a spawn can come out of the nest
            cfg.nestSpawnChance = 1.0;
            BacteriaEntity[] b = new BacteriaEntity[1];
            for (int tries = 0; tries < 5 && b[0] == null; tries++)
                b[0] = server.computeOnServer(s -> BacteriaSpawner.spawnFor(s.overworld(), BacteriaBrainClientTest.player(s), false));
            if (b[0] == null) throw new AssertionError("no spawn at all");
            double dist = Math.sqrt(b[0].blockPosition().distSqr(nest));
            if (dist > 3) throw new AssertionError("spawned " + dist + " blocks from the nest");
            System.out.println("BACTERIA_NEST: spawned " + String.format(Locale.ROOT, "%.1f", dist) + " blocks from the nest");
            server.runOnServer(s -> b[0].discard());

            // a photograph of the nest
            double nx = nest.getX() + 0.5, nz = nest.getZ() + 0.5;
            tp(ctx, server, nx - 6, y, nz, -90, 35);
            sp.getConnection().waitForChunksRender();
            ctx.waitTicks(20);
            ctx.takeScreenshot(TestScreenshotOptions.of("10_bacteria_nest").withSize(1280, 720)
                    .disableCounterPrefix().withDestinationDir(Path.of("screenshots/bacteria")));
        }
    }

    private static void tp(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, float yaw, float pitch) {
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(3);
    }
}
