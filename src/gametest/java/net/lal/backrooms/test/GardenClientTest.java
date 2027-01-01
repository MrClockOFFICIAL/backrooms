package net.lal.backrooms.test;

import java.util.Set;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.level1.Level1;
import net.lal.backrooms.level1.Thirst;
import net.lal.backrooms.level1.client.GardenClient;
import net.lal.backrooms.level1.halls.Garden;
import net.lal.backrooms.level1.halls.Halls;
import net.lal.backrooms.level1.halls.HallsConfig;
import net.lal.backrooms.level1.halls.Region;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

/** The Garden: that there is one to be found, what it looks like, and what staying does: slowly, in order, going again outside, and in the end for good. */
public class GardenClientTest implements FabricClientGameTest {
    private static ServerPlayer player(MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }
    private static void check(boolean b, String what) { if (!b) throw new AssertionError(what); }

    @Override
    public void runTest(ClientGameTestContext c) {
        try (TestSingleplayerContext w = c.worldBuilder().create()) {
            Level1.noEvents = Level1.noSmilers = Level1.noWorkers = true;
            Region.Shot h = w.getServer().computeOnServer(s -> {
                s.setDifficulty(net.minecraft.world.Difficulty.NORMAL, true);
                Level1.enter(player(s));
                return Level1.builder(Level1.level(s)).halls.picture("09", 0, 0);
            });
            check(h != null, "no Garden anywhere near");
            System.out.println("[garden] " + h);
            BlockPos at = BlockPos.containing(h.x(), h.y(), h.z());
            check(w.getServer().computeOnServer(s -> Level1.sector(Level1.level(s), at.getX(), at.getZ())) == 5, "not the Garden's sector");
            check(w.getServer().computeOnServer(s -> Level1.findSector(Level1.level(s), 5, at).isEmpty()) == false, "can't be located");
            w.getServer().runOnServer(s -> {
                ServerLevel L = Level1.level(s);
                Level1.buildAround(L, (int) (at.getX()), (int) (at.getZ()), 1);
                ServerPlayer p = player(s);
                p.setGameMode(GameType.CREATIVE);
                p.teleportTo(L, h.x(), h.y(), h.z(), Set.of(), h.yaw(), h.pitch(), false);
            });
            c.getInput().resizeWindow(1280, 716);
            c.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); mc.options.renderDistance().set(5); mc.options.fov().set(h.fov()); });
            c.waitTicks(160);
            c.takeScreenshot(TestScreenshotOptions.of("garden_09"));
            for (int k = 1; k < 4; k++) {
                float yaw = h.yaw() + 90 * k;
                w.getServer().runOnServer(s -> player(s).teleportTo(player(s).level(), h.x(), h.y(), h.z(), Set.of(), yaw, 0, false));
                c.waitTicks(12);
                c.takeScreenshot(TestScreenshotOptions.of("garden_look_" + k));
            }
            // in creative nothing happens; then quickly: a second here for a minute and a half there
            HallsConfig cfg = HallsConfig.get();
            cfg.gardenMinutes = 100 / 60.;
            cfg.gardenFadeMinutes = 10 / 60.;
            c.waitTicks(30);
            check(w.getServer().computeOnServer(s -> Garden.gone(player(s))) == 0, "it takes people in creative");
            Thirst.paused = false;
            w.getServer().runOnServer(s -> { player(s).setGameMode(GameType.SURVIVAL); player(s).getFoodData().setFoodLevel(14); });
            c.waitTicks(80);
            double a = w.getServer().computeOnServer(s -> Garden.gone(player(s)));
            check(a >= .02 && a <= .06, "four seconds of a hundred made " + a);
            check(c.computeOnClient(mc -> GardenClient.vines()) == 0, "vines at once");
            for (double v : new double[]{.4, .6, .75, .92}) {
                w.getServer().runOnServer(s -> Garden.set(player(s), v));
                c.waitTicks(60);
                float thirst = w.getServer().computeOnServer(s -> Thirst.get(player(s)));
                boolean slow = w.getServer().computeOnServer(s -> player(s).hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS));
                check(slow == v >= .5, "slow at " + v + ": " + slow);
                check(c.computeOnClient(mc -> GardenClient.vines()) > .1, "no vines at " + v);
                c.waitTicks(25);
                float after = w.getServer().computeOnServer(s -> Thirst.get(player(s)));
                check(after < thirst == v < .5, "thirst at " + v + ": " + thirst + " to " + after);
                c.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
                c.waitTicks(2);
                c.takeScreenshot(TestScreenshotOptions.of("garden_gone_" + (int) (v * 100)));
                c.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
                c.waitTicks(3);
                c.takeScreenshot(TestScreenshotOptions.of("garden_leaves_" + (int) (v * 100)));
                c.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
            }
            w.getServer().runOnServer(s -> Garden.set(player(s), .9));
            c.waitTicks(5);
            c.runOnClient(mc -> mc.player.setSprinting(true));
            c.waitTicks(3);
            check(!c.computeOnClient(mc -> mc.player.isSprinting()), "still running");
            // out of it: it goes; in Aquila, in ten seconds
            w.getServer().runOnServer(s -> player(s).teleportTo(Level1.level(s), 24.5, Halls.floorY(3), 26.5, Set.of(), 0, 0, false));
            w.getServer().runOnServer(s -> Garden.set(player(s), .5));
            c.waitTicks(140);
            check(w.getServer().computeOnServer(s -> Garden.gone(player(s))) == 0, "it doesn't go");
            w.getServer().runOnServer(s -> { Garden.set(player(s), .9); Garden.cure(player(s)); check(Garden.gone(player(s)) == 0, "not cured"); });
            // and the end of it
            w.getServer().runOnServer(s -> { player(s).teleportTo(Level1.level(s), h.x(), h.y(), h.z(), Set.of(), h.yaw() + 180, 0, false); Garden.set(player(s), .995); });
            c.waitTicks(45);
            check(w.getServer().computeOnServer(s -> player(s).isDeadOrDying()), "still alive");
            check(w.getServer().computeOnServer(s -> Level1.level(s).getBlockState(at).is(Garden.ROOTED) && Level1.level(s).getBlockEntity(at) instanceof Garden.Who q && q.of() != null), "nothing left standing");
            c.runOnClient(mc -> mc.player.respawn());
            c.waitTicks(20);
            c.runOnClient(mc -> { mc.gui.setScreen(null); if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            var back = net.minecraft.core.Direction.fromYRot(h.yaw() + 180);
            w.getServer().runOnServer(s -> {
                player(s).setGameMode(GameType.CREATIVE);
                check(Garden.gone(player(s)) == 0, "it's kept after dying");
                player(s).teleportTo(Level1.level(s), at.getX() + .5 + 2.4 * back.getStepX() + .8 * back.getStepZ(), h.y(), at.getZ() + .5 + 2.4 * back.getStepZ() + .8 * back.getStepX(), Set.of(), h.yaw(), 8, false);
            });
            c.waitTicks(120);
            c.takeScreenshot(TestScreenshotOptions.of("garden_rooted"));
        } finally { HallsConfig.set(new HallsConfig()); Level1.noEvents = Level1.noSmilers = Level1.noWorkers = false; }
    }
}
