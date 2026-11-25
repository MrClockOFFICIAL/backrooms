package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsDims;
import net.lal.backrooms.BackroomsGenerator;
import net.lal.backrooms.Intercoms;
import net.lal.backrooms.client.IntercomClient;
import net.lal.backrooms.level94.DecorBlock;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Level 0's intercoms: about ten to a section; one track through all of them; loud by a speaker, a whisper far away. */
public class IntercomClientTest implements FabricClientGameTest {
    private static final int W = 854, H = 480;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.bacteria.BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");
            int[] counts = server.computeOnServer(s -> {
                ServerLevel L0 = s.getLevel(BackroomsDims.LEVEL0);
                int a = BackroomsGenerator.generate(L0, new BlockPos(100, 65, 100), RandomSource.create(5), false).speakers;
                int b = BackroomsGenerator.generate(L0, new BlockPos(300, 65, 100), RandomSource.create(6), false).speakers;
                return new int[]{a, b, Intercoms.Data.get(L0).count()};
            });
            System.out.printf(Locale.ROOT, "[intercom-test] speakers: %d and %d in two sections (%d on record)%n", counts[0], counts[1], counts[2]);
            check(counts[0] >= 6 && counts[1] >= 6, "too few speakers");
            BlockPos spk = server.computeOnServer(s -> Intercoms.Data.get(s.getLevel(BackroomsDims.LEVEL0)).first());
            Direction face = server.computeOnServer(s -> s.getLevel(BackroomsDims.LEVEL0).getBlockState(spk).getValue(DecorBlock.FACING));
            Vec3 eye = Vec3.atBottomCenterOf(spk.relative(face, 3)).add(0, -2, 0);
            look(server, eye, Vec3.atCenterOf(spk));
            server.runOnServer(Intercoms::next);
            ctx.waitTicks(80);
            float near = ctx.computeOnClient(c -> IntercomClient.volume());
            System.out.printf(Locale.ROOT, "[intercom-test] by a speaker: track %d, volume %.2f (server says %.2f)%n", Intercoms.track(), near, Intercoms.lastVolume);
            check(Intercoms.track() >= 0, "nothing playing");
            check(near > 0.6f, "not loud by the speaker: " + near);
            shot(ctx, sp, "intercom_speaker");
            // out of Level 0 and back in, mid-song: it picks up where the broadcast is, not from the top
            server.runOnServer(s -> player(s).teleportTo(s.overworld(), 0.5, 100, 0.5, java.util.Set.of(), 0, 0, false));
            ctx.waitTicks(160);
            check(ctx.computeOnClient(c -> IntercomClient.volume()) < 0, "still playing outside Level 0");
            server.runOnServer(s -> BackroomsDims.send(player(s), s.getLevel(BackroomsDims.LEVEL0), eye.x, eye.y, eye.z, 0));
            ctx.waitTicks(10);
            server.runOnServer(s -> System.out.println("[intercom-test] after send: in " + player(s).level().dimension().identifier() + " at " + player(s).blockPosition()));
            ctx.waitTicks(40);
            double at = ctx.computeOnClient(c -> IntercomClient.lastStartAt);
            server.runOnServer(s -> System.out.println("[intercom-test] server: track " + Intercoms.track() + ", " + Intercoms.elapsed(s) + " ticks in; player in " + player(s).level().dimension().identifier()));
            System.out.println("[intercom-test] client volume now " + ctx.computeOnClient(c -> IntercomClient.volume()));
            System.out.printf(Locale.ROOT, "[intercom-test] back in mid-song: started %.1f s in%n", at);
            check(at > 8, "rejoining started the song from the top: " + at);
            // far from every speaker: a whisper
            float far = server.computeOnServer(s -> Intercoms.volumeAt(Intercoms.Data.get(s.getLevel(BackroomsDims.LEVEL0)), new BlockPos(4000, 65, 4000)));
            float mid = server.computeOnServer(s -> Intercoms.volumeAt(Intercoms.Data.get(s.getLevel(BackroomsDims.LEVEL0)), spk.offset(40, -2, 0)));
            System.out.printf(Locale.ROOT, "[intercom-test] 40 blocks off: %.2f; far away: %.2f%n", mid, far);
            check(far <= Intercoms.WHISPER + 0.001f && far > 0, "not a whisper far away: " + far);
            System.out.println("[intercom-test] all done");
        }
    }

    private static void look(TestServerContext server, Vec3 eye, Vec3 at) {
        double dx = at.x - eye.x, dy = at.y - (eye.y + 1.62), dz = at.z - eye.z;
        float yaw = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))));
        server.runCommand(String.format(Locale.ROOT, "execute in backrooms:level0 run tp @p %.2f %.2f %.2f %.1f %.1f", eye.x, eye.y, eye.z, yaw, pitch));
    }

    private static void shot(ClientGameTestContext ctx, TestSingleplayerContext sp, String name) {
        ctx.waitTicks(25);
        try {
            sp.getConnection().waitForChunksRender();
        } catch (AssertionError e) {
            ctx.waitTicks(40);
        }
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots/intercom")));
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
