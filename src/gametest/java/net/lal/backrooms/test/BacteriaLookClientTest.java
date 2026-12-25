package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.bacteria.BacteriaBrain;
import net.lal.backrooms.bacteria.BacteriaConfig;
import net.lal.backrooms.bacteria.BacteriaEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;

/** Photographs of The Bacteria (into screenshots/): lit and dark corridor, close-up, silhouette, crawling, corner watch, listening, sprinting. */
public class BacteriaLookClientTest implements FabricClientGameTest {
    private static final BlockPos B = BacteriaBrainClientTest.B;
    private int shot;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.client.MomoJumpscare.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        BacteriaConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("gamerule doDaylightCycle false");
            server.runCommand("time set 6000");
            server.runCommand("effect give @p resistance 99999 255 true");
            server.runCommand("gamemode creative @p");
            server.runOnServer(s -> { BacteriaBrainClientTest.serpentine(s.overworld()); BacteriaBrainClientTest.gaps(s.overworld()); });
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            ctx.waitTicks(30);
            tp(ctx, server, B.getX() + 2.5, B.getY(), B.getZ() + 3.5, 0, 0);
            sp.getConnection().waitForChunksRender();
            ctx.waitTicks(40);
            double x = B.getX(), y = B.getY(), z = B.getZ();

            // lit corridor, from down the hall; then close; then a distant silhouette
            BacteriaEntity b = server.computeOnServer(s -> BacteriaBrainClientTest.put(s, x + 2.5, y, z + 17.5, 180));
            server.runOnServer(s -> { b.setNoAi(true); });
            look(ctx, server, x + 2.5, y, z + 3.5, new Vec3(x + 2.5, y + 1.6, z + 17.5));
            snap(ctx, "bacteria_lit_corridor");
            look(ctx, server, x + 2.5, y, z + 12.5, new Vec3(x + 2.5, y + 2.0, z + 17.5));
            snap(ctx, "bacteria_closeup");
            ctx.runOnClient(mc -> mc.options.fov().set(40));                          // as in the author's picture: straight on, all of it
            look(ctx, server, x + 2.5, y, z + 12.0, new Vec3(x + 2.8, y + 1.5, z + 17.5));
            snap(ctx, "bacteria_front");
            server.runOnServer(s -> { b.setYRot(140); b.setYBodyRot(140); b.setYHeadRot(140); });
            ctx.waitTicks(20);
            snap(ctx, "bacteria_three_quarter");
            server.runOnServer(s -> { b.setYRot(180); b.setYBodyRot(180); b.setYHeadRot(180); });
            ctx.runOnClient(mc -> mc.options.fov().set(70));
            look(ctx, server, x + 2.2, y, z + 14.8, new Vec3(x + 2.5, y + 2.5, z + 17.5));
            snap(ctx, "bacteria_head_closeup");
            look(ctx, server, x + 2.5, y, z + 3.5, new Vec3(x + 2.5, y + 1.6, z + 17.5));
            server.runCommand("time set midnight");
            server.runOnServer(s -> { for (int zz = 4; zz < 26; zz += 6) s.overworld().setBlock(B.offset(2, 4, zz), net.minecraft.world.level.block.Blocks.SMOOTH_STONE.defaultBlockState(), 2); });
            ctx.waitTicks(10);
            snap(ctx, "bacteria_silhouette_unlit");
            server.runOnServer(s -> b.discard());

            // dark corridor (leg 4, no lights): it stands at the end; the player is at the other
            BacteriaEntity d = server.computeOnServer(s -> BacteriaBrainClientTest.put(s, x + 44.5, y, z + 50.5, 90));
            server.runOnServer(s -> d.setNoAi(true));
            look(ctx, server, x + 28.5, y, z + 50.5, new Vec3(x + 44.5, y + 1.8, z + 50.5));
            snap(ctx, "bacteria_dark_corridor");
            server.runOnServer(s -> d.discard());

            // listening, from three-quarters; and watching from a corner
            BacteriaEntity l = server.computeOnServer(s -> BacteriaBrainClientTest.put(s, x + 2.5, y, z + 20.5, 135));
            server.runOnServer(s -> { l.setNoAi(true); l.brain.forceMood(BacteriaBrain.Mood.LISTEN); });
            ctx.waitTicks(30);
            look(ctx, server, x + 1.6, y, z + 14.5, new Vec3(x + 2.5, y + 2.0, z + 20.5));
            snap(ctx, "bacteria_listening");
            server.runOnServer(s -> l.brain.forceMood(BacteriaBrain.Mood.NOTICE));
            ctx.waitTicks(20);
            snap(ctx, "bacteria_noticing");
            server.runOnServer(s -> l.discard());
            BacteriaEntity cw = server.computeOnServer(s -> BacteriaBrainClientTest.put(s, x + 3.7, y, z + 26.5, 180));
            server.runOnServer(s -> { cw.setNoAi(true); cw.brain.forceAct(BacteriaBrain.Act.CORNER_WATCH, null); });
            ctx.waitTicks(20);
            look(ctx, server, x + 2.5, y, z + 12.5, new Vec3(x + 3.6, y + 1.8, z + 26.5));
            snap(ctx, "bacteria_corner_watch");
            server.runOnServer(s -> cw.discard());

            // crawling in a 2-high gap
            BacteriaEntity c = server.computeOnServer(s -> BacteriaBrainClientTest.put(s, x + 102.5, y, z + 21.5, 0));
            server.runOnServer(s -> { c.setNoAi(true); c.setCrawlingForTest(true); });
            ctx.waitTicks(40);
            look(ctx, server, x + 102.5, y, z + 16.5, new Vec3(x + 102.5, y + 1.0, z + 21.5));
            snap(ctx, "bacteria_crawling");
            server.runOnServer(s -> { c.setYRot(130); c.setYBodyRot(130); c.setYHeadRot(130); });                // the same, coming at you
            ctx.waitTicks(20);
            look(ctx, server, x + 102.5, y, z + 18.3, new Vec3(x + 102.5, y + 0.8, z + 21.5));
            snap(ctx, "bacteria_crawling_front");
            server.runOnServer(s -> { c.setCrawlingForTest(false); c.discard(); });

            // running
            server.runCommand("gamemode survival @p");
            tp(ctx, server, x + 2.5, y, z + 3.5, 0, 0);
            BacteriaEntity r = server.computeOnServer(s -> BacteriaBrainClientTest.put(s, x + 2.5, y, z + 24.5, 180));
            server.runOnServer(s -> r.hunt(BacteriaBrainClientTest.player(s)));
            for (int i = 0; i < 200; i++) {
                ctx.waitTick();
                if (server.computeOnServer(s -> r.distanceTo(BacteriaBrainClientTest.player(s)) < 6.5f)) break;
            }
            snap(ctx, "bacteria_sprint");
            server.runOnServer(s -> r.discard());
        }
    }

    private void look(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, Vec3 target) {
        double dx = target.x - x, dy = target.y - (y + 1.62), dz = target.z - z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
        tp(ctx, server, x, y, z, yaw, pitch);
    }

    private static void tp(ClientGameTestContext ctx, TestServerContext server, double x, double y, double z, float yaw, float pitch) {
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", x, y, z, yaw, pitch));
        ctx.waitTicks(3);
    }

    private void snap(ClientGameTestContext ctx, String name) {
        ctx.waitTicks(6);
        ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%02d_%s", shot++, name)).withSize(1280, 720)
                .disableCounterPrefix().withDestinationDir(Path.of("screenshots/bacteria")));
    }
}
