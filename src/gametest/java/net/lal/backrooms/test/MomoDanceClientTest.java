package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.cassette.Broadcasts;
import net.lal.backrooms.cassette.Cassettes;
import net.lal.backrooms.cassette.IntercomInput;
import net.lal.backrooms.cassette.client.TapeClient;
import net.lal.backrooms.momo.MomoApparition;
import net.lal.backrooms.momo.MomoDance;
import net.lal.backrooms.momo.MomoEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Too Hood on the PA: she comes (here, always), at least five blocks off and in plain sight, harmless, nodding to the beat while
 * the lights pulse; she's gone when the tape comes out. And by chance, about one time in three.
 */
public class MomoDanceClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");
            // the odds, first: about one in three
            int came = server.computeOnServer(s -> {
                net.minecraft.util.RandomSource r = net.minecraft.util.RandomSource.create(7);
                int n = 0;
                for (int i = 0; i < 300; i++) if (MomoDance.roll(r)) n++;
                return n;
            });
            System.out.println("[dance-test] she'd come " + came + " times in 300");
            check(came > 70 && came < 130, "not about one in three: " + came);

            // a room of Level 0, lit, with an intercom input panel on the wall
            BlockPos o = new BlockPos(2000, 70, 2000);
            server.runCommand("execute in backrooms:level0 run tp @p 2004.5 71 2006.5 -90 0");
            ctx.waitTicks(30);
            server.runOnServer(s -> {
                ServerLevel L = s.getLevel(BackroomsDims.LEVEL0);
                for (int x = -1; x <= 22; x++) for (int z = -1; z <= 13; z++) for (int y = 0; y <= 5; y++) {
                    BlockPos q = o.offset(x, y, z);
                    boolean wall = x == -1 || x == 22 || z == -1 || z == 13;
                    Block b = y == 0 ? BackroomsMod.LEVEL0_CARPET : y == 5 ? ((x % 4 == 1 && z % 4 == 2) ? BackroomsMod.LEVEL0_LIGHT : BackroomsMod.LEVEL0_CEILING_TILE)
                            : wall ? BackroomsMod.WALLPAPER_DOTS : Blocks.AIR;
                    L.setBlock(q, b.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                // a PA speaker up on the wall, so the song comes through loud
                BlockPos spk = o.offset(6, 3, 12);
                L.setBlock(spk, net.lal.backrooms.Intercoms.SPEAKER.defaultBlockState().setValue(net.lal.backrooms.level94.DecorBlock.FACING, Direction.NORTH), Block.UPDATE_ALL);
                net.lal.backrooms.Intercoms.Data.get(L).add(spk);
                L.setBlock(o.offset(0, 2, 6), IntercomInput.PANEL.defaultBlockState().setValue(IntercomInput.Panel.FACING, Direction.EAST), Block.UPDATE_ALL);
            });
            ctx.waitTicks(20);
            // the tape in, looking down the room
            BlockPos panel = o.offset(0, 2, 6);
            server.runCommand("execute in backrooms:level0 run tp @p 2002.5 71 2006.5 -90 0");
            ctx.waitTicks(10);
            MomoDance.force = true;
            server.runOnServer(s -> {
                ServerLevel L = s.getLevel(BackroomsDims.LEVEL0);
                ItemStack tape = Cassettes.tapeOnly(Cassettes.tapeOnlyCount() - 1);
                check(MomoDance.isSong(Cassettes.tapeOf(tape)), "the last rare tape isn't Too Hood");
                IntercomInput.insert(L, panel, tape, player(s));
            });
            MomoDance.force = false;
            ctx.waitTicks(10);
            double[] seen = server.computeOnServer(s -> {
                ServerLevel L = s.getLevel(BackroomsDims.LEVEL0);
                List<? extends MomoApparition> ms = L.getEntities(MomoEntities.MOMO_APPARITION, e -> e.dancing());
                if (ms.isEmpty()) return new double[]{0, 0, 0};
                MomoApparition m = ms.getFirst();
                ServerPlayer p = player(s);
                boolean sight = p.hasLineOfSight(m);
                return new double[]{ms.size(), Math.hypot(m.getX() - p.getX(), m.getZ() - p.getZ()), sight ? 1 : 0};
            });
            System.out.printf(Locale.ROOT, "[dance-test] Too Hood on: %d of her, %.1f blocks off, in sight: %s%n", (int) seen[0], seen[1], seen[2] == 1);
            check(seen[0] == 1, "she didn't come");
            check(seen[1] >= 5, "she's too close: " + seen[1]);
            check(seen[2] == 1, "she isn't in sight");
            check(Broadcasts.panelPlaying(panel), "the panel isn't playing");
            // she nods to the beat, and the lights pulse (frames for a GIF)
            // closer, for a good look (she stays however near you come, short of touching)
            double[] her = server.computeOnServer(s -> {
                var m = s.getLevel(BackroomsDims.LEVEL0).getEntities(MomoEntities.MOMO_APPARITION, e -> e.dancing()).getFirst();
                return new double[]{m.getX(), m.getY(), m.getZ()};
            });
            server.runCommand(String.format(Locale.ROOT, "execute in backrooms:level0 run tp @p %.2f %.2f %.2f -90 8", her[0] - 3.6, her[1], her[2] + 0.4));
            ctx.waitTicks(60);
            float lo = 1, hi = 0;
            for (int i = 0; i < 24; i++) {
                ctx.takeScreenshot(TestScreenshotOptions.of(String.format(Locale.ROOT, "dance_%02d", i)).withSize(640, 360).disableCounterPrefix()
                        .withDestinationDir(Path.of("screenshots/dance")));
                float pulse = ctx.computeOnClient(c -> TapeClient.lastPulse);
                lo = Math.min(lo, pulse);
                hi = Math.max(hi, pulse);
                ctx.waitTicks(1);
            }
            float vol = server.computeOnServer(s -> net.lal.backrooms.Intercoms.volumeAt(net.lal.backrooms.Intercoms.Data.get(s.getLevel(BackroomsDims.LEVEL0)), player(s).blockPosition()));
            System.out.printf(Locale.ROOT, "[dance-test] PA volume here %.2f%n", vol);
            System.out.printf(Locale.ROOT, "[dance-test] the lights pulse between %.3f and %.3f%n", lo, hi);
            check(hi - lo > 0.05f, "the lights don't pulse");
            float beat = server.computeOnServer(s -> s.getLevel(BackroomsDims.LEVEL0).getEntities(MomoEntities.MOMO_APPARITION, e -> e.dancing()).getFirst().danceBeat(0));
            check(beat > 3, "she isn't keeping time: " + beat);
            // walking right up to her: nothing happens to you
            float hp = server.computeOnServer(s -> player(s).getHealth());
            ctx.waitTicks(40);
            check(server.computeOnServer(s -> player(s).getHealth()) >= hp, "she hurt someone");
            // the tape out: she's gone
            server.runOnServer(s -> IntercomInput.eject(s.getLevel(BackroomsDims.LEVEL0), panel, player(s)));
            ctx.waitTicks(5);
            int left = server.computeOnServer(s -> s.getLevel(BackroomsDims.LEVEL0).getEntities(MomoEntities.MOMO_APPARITION, e -> true).size());
            check(left == 0, "she's still there after the song");
            System.out.println("[dance-test] all good");
        }
    }

    static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
