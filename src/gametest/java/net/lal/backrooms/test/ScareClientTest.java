package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.client.MomoJumpscare;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.ai.MomoState;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;

/**
 * Low-sanity jumpscares (none at full sanity; under 25 they come on their own, sooner the lower
 * it is), filmed frame by frame; and Momo chasing down a Level 0 hallway, filmed, to see her head
 * only wobbles a little now.
 */
public class ScareClientTest implements FabricClientGameTest {
    private static final int W = 854, H = 480;          // the window's own size, so the overlay covers the whole picture

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.momo.mind.Deception.legacy = true;          // her old, predictable answers: these check her basics
        net.lal.backrooms.momo.mind.Director.paused = true;
        Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        MomoJumpscare.paused = false;

        // the waits: shorter the lower sanity is
        RandomSource r = RandomSource.create(1);
        int lo25 = Integer.MAX_VALUE, hi25 = 0, lo0 = Integer.MAX_VALUE, hi0 = 0;
        for (int i = 0; i < 2000; i++) {
            int a = callWait(24.9f, r), b = callWait(0, r);
            lo25 = Math.min(lo25, a); hi25 = Math.max(hi25, a); lo0 = Math.min(lo0, b); hi0 = Math.max(hi0, b);
        }
        System.out.printf(Locale.ROOT, "[scare-test] waits at sanity 25: %d..%d ticks; at 0: %d..%d ticks%n", lo25, hi25, lo0, hi0);
        check(lo25 >= 580 && hi25 <= 2400 && lo0 >= 300 && hi0 <= 1200, "waits off");

        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 18000");
            server.runCommand("gamerule doDaylightCycle false");
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 9999 255 true");
            server.runCommand("effect give @p regeneration 9999 5 true");
            buildHall(server);
            server.runCommand("tp @p 3.5 -60 2.5 180 0");
            ctx.waitTicks(40);
            sp.getConnection().waitForChunksRender();

            // 1. steady: no scares
            server.runOnServer(s -> Sanity.set(player(s), 80));
            int before = MomoJumpscare.shown;
            MomoJumpscare.hurry = 20;
            ctx.waitTicks(200);
            check(MomoJumpscare.shown == before, "a scare at sanity 80");

            // 2. under 25: they come by themselves (hurried along for the test)
            server.runOnServer(s -> Sanity.set(player(s), 12));
            ctx.waitTicks(10);
            int t = 0;
            while (MomoJumpscare.shown == before && t < 200) { ctx.waitTick(); t++; }
            System.out.println("[scare-test] first scare after " + t + " ticks under 25");
            check(MomoJumpscare.shown > before, "no scare under 25");
            ctx.waitTicks(MomoJumpscare.LENGTH + 2);
            MomoJumpscare.paused = true;
            ctx.waitTicks(5);

            // 3. one filmed, frame by frame
            shot(ctx, "scare_00_before");
            ctx.runOnClient(c -> MomoJumpscare.trigger());
            ctx.waitTicks(MomoJumpscare.LENGTH + 2);
            for (int f = 1; f <= 2 * MomoJumpscare.LENGTH; f++) {          // half a tick apart, held still for each picture
                final float age = f / 2f;
                ctx.runOnClient(c -> MomoJumpscare.film = age);
                shot(ctx, String.format(Locale.ROOT, "scare_%02d", f));
            }
            ctx.runOnClient(c -> MomoJumpscare.film = -1);
            server.runOnServer(s -> Sanity.set(player(s), 100));

            // 4. Momo chasing down the hall: her head wobbles only a little now
            server.runCommand("effect give @p night_vision 9999 0 true");
            server.runCommand("tp @p 3.5 -60 2.5 180 4");
            ctx.waitTicks(10);
            server.runOnServer(s -> {
                MomoEntity m = MomoEntities.MOMO.create(s.overworld(), EntitySpawnReason.COMMAND);
                m.snapTo(3.5, -60, -26.5, 0, 0);
                s.overworld().addFreshEntity(m);
                m.begin(player(s), MomoState.HUNTING);
            });
            for (int f = 0; f < 60; f++) {
                ctx.waitTicks(2);
                shot(ctx, String.format(Locale.ROOT, "chase_%02d", f));
                server.runCommand("tp @p 3.5 -60 2.5 180 4");
            }
            System.out.println("[scare-test] scares OK");
        }
    }

    private static int callWait(float sanity, RandomSource r) {
        try {
            var m = MomoJumpscare.class.getDeclaredMethod("nextWait", float.class, RandomSource.class);
            m.setAccessible(true);
            return (int) m.invoke(null, sanity, r);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    /** A Level 0 hallway, 3 wide and 32 long, lit, running north from the player. */
    private static void buildHall(TestServerContext server) {
        server.runOnServer(s -> {
            ServerLevel lv = s.overworld();
            for (int z = -30; z <= 4; z++)
                for (int x = 0; x <= 6; x++) {
                    lv.setBlock(new BlockPos(x, -61, z), BackroomsMod.LEVEL0_CARPET.defaultBlockState(), 2);
                    boolean wall = x <= 1 || x >= 5 || z == -30 || z == 4;
                    for (int y = -60; y <= -56; y++)
                        lv.setBlock(new BlockPos(x, y, z), wall ? (y == -60 ? BackroomsMod.BASEBOARDS.get(0) : BackroomsMod.WALLPAPERS.get(0)).defaultBlockState()
                                : net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                    lv.setBlock(new BlockPos(x, -55, z), (x == 3 && Math.floorMod(z, 5) == 0 ? BackroomsMod.LEVEL0_LIGHT : BackroomsMod.LEVEL0_CEILING_TILE).defaultBlockState(), 2);
                }
        });
    }

    private static ServerPlayer player(MinecraftServer s) {
        return s.getPlayerList().getPlayers().getFirst();
    }

    private static void shot(ClientGameTestContext ctx, String name) {
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(W, H).disableCounterPrefix().withDestinationDir(Path.of("screenshots/scare")));
    }

    private static void check(boolean ok, String msg) {
        if (!ok) throw new AssertionError(msg);
    }
}
