package net.lal.backrooms.test;

import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.level1.Level1Entities;
import net.lal.backrooms.level1.SmilerEntity;
import net.lal.backrooms.scare.client.Unreal;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;

/** The Smiler: in a long black hall it stands and watches, never moving while it's looked at, and nearer every time it isn't; then it rushes, and hits. Struck, it comes at once. A flashlight still ends it. And its photos. */
public class SmilerClientTest implements FabricClientGameTest {
    private static final double Z0 = 4.5;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.mind.Director.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        Unreal.paused = true;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            for (String c : new String[]{"time set 18000", "gamerule advance_time false", "gamerule spawn_mobs false", "effect give @p resistance infinite 255 true", "tp @p 0.5 -59 4.5 0 0",
                    "fill -5 -60 0 5 -54 44 minecraft:gray_concrete", "fill -4 -59 1 4 -55 43 minecraft:air", "tp @p 0.5 -59 4.5 0 0"}) server.runCommand(c);
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            ctx.waitTicks(40);

            // photos: standing still, far off to right up close, and what's behind the face once there's light on it
            for (double[] d : new double[][]{{16, 0, 0}, {7, 0, 0}, {2.6, 0, 0}, {2.6, 1, 0}, {3.2, 0, 1}, {3.2, 1, 1}}) {
                boolean open = d[1] == 1, lamp = d[2] == 1;
                if (lamp) server.runCommand("setblock 3 -55 4 minecraft:sea_lantern");
                int id = put(server, d[0], true, open);
                look(server, 0, open ? 6 : 0);
                ctx.waitTicks(30);
                shot(ctx, "smiler_" + (int) (d[0] * 10) + (open ? "_open" : "") + (lamp ? "_lit" : ""));
                gone(server, id);
                server.runCommand("setblock 3 -55 4 minecraft:air");
            }
            int side = put(server, 2.6, true, false);                            // from the side
            server.runOnServer(s -> { var e = (SmilerEntity) level(s).getEntity(side); e.setYRot(130); e.setYBodyRot(130); e.setYHeadRot(130); });
            ctx.waitTicks(30);
            shot(ctx, "smiler_side");
            gone(server, side);

            // looked at, it doesn't move
            int id = put(server, 24, false, false);
            look(server, 0, 0);
            wait(ctx, server, 30);
            double a = far(server, id);
            wait(ctx, server, 100);
            double b = far(server, id);
            System.out.printf(Locale.ROOT, "[smiler] looked at for 5 s: %.2f then %.2f blocks off%n", a, b);
            check(Math.abs(a - b) < .3, "it moved while it was looked at");
            check(!chasing(server, id), "it rushed from far off");
            // look away: nearer, but only so far each time
            for (int i = 0; i < 2; i++) {
                look(server, 180, 0);
                wait(ctx, server, 70);
                double c = far(server, id);
                look(server, 0, 0);
                wait(ctx, server, 6);
                double e = far(server, id);
                wait(ctx, server, 40);
                double f = far(server, id);
                System.out.printf(Locale.ROOT, "[smiler] looked away: %.2f to %.2f; looked back: %.2f, still %.2f%n", b, c, e, f);
                check(b - c > 2 && b - c < 8.5, "it came " + (b - c) + " nearer");
                check(Math.abs(e - f) < .3, "it kept coming while it was looked at");
                check(!chasing(server, id), "it rushed too soon");
                shot(ctx, "smiler_watch" + i);
                b = f;
            }
            // near enough: it rushes
            boolean came = false;
            look(server, 180, 0);
            for (int i = 0; i < 60 && !came; i++) { wait(ctx, server, 10); came = chasing(server, id); }
            check(came, "it never rushed; " + far(server, id) + " off");
            look(server, 0, 0);
            wait(ctx, server, 50);
            double g = far(server, id);
            System.out.printf(Locale.ROOT, "[smiler] rushed: %.2f off%n", g);
            check(g < 3, "it rushed, and never got here");
            shot(ctx, "smiler_rush");
            gone(server, id);

            // never takes its eyes off you for ever: out of patience, it comes
            id = put(server, 12, false, false);
            look(server, 0, 0);
            int waited = 0;
            for (; waited < 1400 && !chasing(server, id); waited += 20) wait(ctx, server, 20);
            System.out.println("[smiler] stared at, it waited " + waited + " ticks");
            check(waited >= SmilerEntity.WAITS_LO - 20 && waited <= SmilerEntity.WAITS_HI + 60, "patience off: " + waited);
            gone(server, id);

            // struck, it comes at once
            id = put(server, 20, false, false);
            wait(ctx, server, 25);
            int hit = id;
            server.runOnServer(s -> { var e = (SmilerEntity) level(s).getEntity(hit); e.hurtServer(level(s), level(s).damageSources().playerAttack(player(s)), 1); });
            wait(ctx, server, 3);
            check(chasing(server, id), "struck, it only watched");
            gone(server, id);

            // and the flashlight
            int before = SmilerEntity.vanishedInBeam;
            put(server, 9, false, false);
            wait(ctx, server, 10);
            server.runOnServer(s -> {
                ItemStack fl = new ItemStack(net.lal.backrooms.lights.Lights.FLASHLIGHT);
                net.lal.backrooms.lights.Lights.setOn(fl, true);
                player(s).setItemInHand(InteractionHand.MAIN_HAND, fl);
            });
            wait(ctx, server, 40);
            check(SmilerEntity.vanishedInBeam > before, "it stood in the flashlight's beam");
            Ach.check(sp, "not_in_the_dark", "it_watched_first");
            System.out.println("[smiler] all OK");
        }
    }

    private static int put(TestServerContext server, double off, boolean still, boolean open) {
        return server.computeOnServer(s -> {
            SmilerEntity e = Level1Entities.SMILER.create(level(s), EntitySpawnReason.COMMAND);
            e.snapTo(.5, -59, Z0 + off, 180, 0);
            e.setYBodyRot(180);
            e.setYHeadRot(180);
            level(s).addFreshEntity(e);
            if (open) { e.setTarget(player(s)); e.rush(); }
            e.setNoAi(still);
            return e.getId();
        });
    }

    /** So many of the server's own ticks (the client's don't keep time with them). */
    private static void wait(ClientGameTestContext ctx, TestServerContext server, int ticks) {
        int from = server.computeOnServer(MinecraftServer::getTickCount);
        for (int i = 0; i < 20000 && server.computeOnServer(MinecraftServer::getTickCount) - from < ticks; i++) ctx.waitTick();
    }

    private static void look(TestServerContext server, float yaw, float pitch) { server.runCommand(String.format(Locale.ROOT, "tp @p 0.5 -59 %.1f %.0f %.0f", Z0, yaw, pitch)); }

    private static double far(TestServerContext server, int id) {
        return server.computeOnServer(s -> { var e = level(s).getEntity(id); check(e != null, "the Smiler's gone"); return (double) e.distanceTo(player(s)); });
    }

    private static boolean chasing(TestServerContext server, int id) { return server.computeOnServer(s -> level(s).getEntity(id) instanceof SmilerEntity e && e.isChasing()); }

    private static void gone(TestServerContext server, int id) { server.runOnServer(s -> { var e = level(s).getEntity(id); if (e != null) e.discard(); }); }

    private static ServerLevel level(MinecraftServer s) { return s.overworld(); }

    private static ServerPlayer player(MinecraftServer s) { return s.getPlayerList().getPlayers().get(0); }

    private static void shot(ClientGameTestContext ctx, String name) { ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(854, 480)); }

    private static void check(boolean ok, String msg) { if (!ok) throw new AssertionError("[smiler] " + msg); }
}
