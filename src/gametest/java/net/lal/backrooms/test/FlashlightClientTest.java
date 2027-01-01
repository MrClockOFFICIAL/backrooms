package net.lal.backrooms.test;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import java.util.Locale;

import javax.imageio.ImageIO;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.camp.CampGear;
import net.lal.backrooms.camp.CampItems;
import net.lal.backrooms.lights.Lights;
import net.lal.backrooms.lights.LightsConfig;
import net.lal.backrooms.lights.client.BeamLights;
import net.lal.backrooms.lights.client.BeamShaders;
import net.lal.backrooms.sanity.Sanity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;

/**
 * Light you carry: in a pitch-dark room the view is swung round hard, and the very first frame after must be as bright in the middle
 * as one that has had time to settle. Also the fade of a dying battery, every other thing that glows, that no blocks are put down, and
 * the light blocks that stand in where the shaders can't be used.
 */
public class FlashlightClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext c) {
        Sanity.paused = true;
        net.lal.backrooms.Level0Dimension.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = c.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext s = sp.getServer();
            check(BeamShaders.fits() && BeamLights.beams(), "the game's shaders didn't take the light");
            s.runCommand("gamerule spawn_mobs false");
            s.runCommand("tp @p 112.5 -60 112.5 0 0");
            c.waitTicks(30);
            s.runCommand("fill 100 -61 100 124 -54 124 smooth_stone hollow");
            for (String w : new String[]{"100 -60 101 100 -55 123", "124 -60 101 124 -55 123", "101 -60 100 123 -55 100", "101 -60 124 123 -55 124"}) s.runCommand("fill " + w + " bricks");
            s.runCommand("fill 106 -60 120 106 -55 120 oak_log");
            s.runCommand("summon armor_stand 114.5 -60 119.5");
            s.runCommand("summon villager 110.5 -60 118.5 {NoAI:1b,Rotation:[180f,0f]}");
            c.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            c.waitTicks(40);
            double dark = bright(c, "flash_01_dark");
            hold(s, Lights.FLASHLIGHT, true, 0);
            c.waitTicks(15);
            double lit = bright(c, "flash_02_lit");
            say("the middle of the view: %.1f in the dark, %.1f with the flashlight on", dark, lit);
            check(lit > dark + 60, "the beam is too dim");
            check(c.computeOnClient(mc -> BeamLights.drawn()) == 1, "one light should be drawn");
            int blocks = s.computeOnServer(x -> { int n = 0; for (BlockPos q : BlockPos.betweenClosed(101, -60, 101, 123, -55, 123)) if (x.overworld().getBlockState(q).is(Lights.HELD_LIGHT)) n++; return n; });
            check(blocks == 0, "light blocks were put down: " + blocks);
            check(s.computeOnServer(x -> Lights.at(x.overworld(), new BlockPos(112, -59, 116)) >= 10 && x.overworld().getBrightness(LightLayer.BLOCK, new BlockPos(112, -59, 116)) == 0), "creatures don't notice the light");

            // the point of it all: swing the view, and look at the very next frame, before a tick has gone by
            float yaw = 0;
            double worst = 1;
            for (int i = 0; i < 24; i++) {
                yaw += i % 3 == 0 ? 90 : i % 3 == 1 ? -180 : 270;
                turn(c, yaw, 0);
                double now = bright(c, i < 2 ? "flash_03_swung_" + i : "flash_swing");
                c.waitTicks(8);
                double still = bright(c, "flash_swing");
                worst = Math.min(worst, now / still);
                check(now > still * .97 && now < still * 1.03, String.format(Locale.ROOT, "swing %d: %.1f at once, %.1f once settled", i, now, still));
            }
            say("24 hard swings: the first frame is never less than %.1f%% as bright as a settled one", worst * 100);

            // the battery: full until two minutes from the end, then dimmer and dimmer
            turn(c, 0, 0);
            double last = 999;
            for (int left : new int[]{300, 121, 80, 40, 5}) {
                hold(s, Lights.FLASHLIGHT, true, Lights.BATTERY_SECONDS - 1 - left);
                c.waitTicks(4);
                double b = bright(c, "flash_04_battery_" + left);
                say("%d s left: %.1f", left, b);
                check(left >= 120 ? Math.abs(b - lit) < 6 : b < last - 2, "the battery's fade: " + b + " after " + last);
                last = b;
            }
            check(last > dark + 12, "it should still give a little light at the end");

            // somebody else's, from outside: the beam goes where they look and stops at a wall
            hold(s, null, false, 0);
            s.runOnServer(x -> {
                var z = net.minecraft.world.entity.EntityTypes.ARMOR_STAND.create(x.overworld(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                z.snapTo(104.5, -60, 114.5, -90, 0); z.setYHeadRot(-90);
                ItemStack f = new ItemStack(Lights.FLASHLIGHT); Lights.setOn(f, true);
                z.setItemSlot(EquipmentSlot.MAINHAND, f); x.overworld().addFreshEntity(z);
            });
            s.runCommand("tp @p 112.5 -60 103.5 0 8");
            c.waitTicks(20);
            shot(c, "flash_05_someone_elses");
            s.runCommand("kill @e[type=armor_stand]");

            // everything else that glows
            Object[][] rest = {{"lantern", Lights.LANTERN}, {"camp_lantern", CampGear.CAMP_LANTERN.asItem()}, {"candle", CampGear.JAR_CANDLE.asItem()}, {"chem_light", CampGear.CHEM_LIGHTS.get(1).asItem()},
                    {"glow_stick", net.lal.backrooms.level1.Level1Items.GLOW_STICK_LIT}};
            s.runCommand("tp @p 112.5 -60 115.5 0 14");
            hold(s, null, false, 0);
            c.waitTicks(20);
            double none = bright(c, "flash_swing");
            for (Object[] r : rest) {
                hold(s, (Item) r[1], false, 0);
                c.waitTicks(12);
                double b = bright(c, "flash_06_" + r[0]);
                say("%s: %.1f (dark %.1f)", r[0], b, none);
                check(b > none + 4, r[0] + " gives no light");
            }
            hold(s, null, false, 0);
            s.runOnServer(x -> p(x).setItemSlot(EquipmentSlot.HEAD, new ItemStack(CampItems.HEADLAMP)));
            c.waitTicks(12);
            check(bright(c, "flash_06_headlamp") > none + 40, "the headlamp gives no light");
            s.runOnServer(x -> p(x).setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY));

            // where another mod draws the world: light blocks, on this computer only, and never a gap between old and new
            LightsConfig.get().draw = "blocks";
            hold(s, Lights.FLASHLIGHT, true, 0);
            c.waitTicks(20);
            int down = c.computeOnClient(mc -> BeamLights.blocksDown());
            double b = bright(c, "flash_07_blocks");
            say("as light blocks: %d down, %.1f", down, b);
            check(down >= 2 && b > none + 20, "the light blocks don't light");
            check(s.computeOnServer(x -> { for (BlockPos q : BlockPos.betweenClosed(101, -60, 101, 123, -55, 123)) if (x.overworld().getBlockState(q).is(Lights.HELD_LIGHT)) return false; return true; }), "they got into the world");
            LightsConfig.get().draw = "auto";
            hold(s, null, false, 0);
            c.waitTicks(20);
            check(c.computeOnClient(mc -> BeamLights.blocksDown()) == 0, "light blocks left behind");

            // the thing itself
            c.runOnClient(mc -> { if (mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            s.runCommand("tp @p 112.5 -60 112.5 0 4");
            c.runOnClient(mc -> { mc.getWindow().setWindowed(1280, 720); });
            hold(s, Lights.FLASHLIGHT, true, 100);
            c.waitTicks(30);
            shot(c, "flash_08_in_hand_dark");
            for (int i = 0; i < 40; i++) {                        // a film of it: looking about, and whipping round
                double t = i / 40.0;
                turn(c, (float) (Math.sin(t * Math.PI * 2) * 70 + (i % 20 > 15 ? 60 : 0)), (float) (6 + Math.sin(t * Math.PI * 4) * 10));
                shot(c, String.format(Locale.ROOT, "flash_film_%02d", i));
                c.waitTicks(1);
            }
            turn(c, 0, 4);
            c.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
            c.waitTicks(10);
            shot(c, "flash_09_from_behind");
            c.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
            s.runCommand("fill 101 -55 101 123 -55 123 sea_lantern");
            for (boolean on : new boolean[]{false, true}) {
                hold(s, Lights.FLASHLIGHT, on, 100);
                c.waitTicks(20);
                shot(c, "flash_08_in_hand_" + (on ? "on" : "off"));
            }
            c.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            c.waitTicks(10);
            shot(c, "flash_09_outside");
            c.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
            say("all right");
        }
    }

    private static void hold(TestServerContext s, Item i, boolean on, int used) {
        s.runOnServer(x -> {
            ItemStack f = i == null ? ItemStack.EMPTY : new ItemStack(i);
            if (on) Lights.setOn(f, true);
            if (used > 0) f.setDamageValue(used);
            p(x).setItemSlot(EquipmentSlot.MAINHAND, f);
        });
    }

    private static void turn(ClientGameTestContext c, float yaw, float pitch) {
        c.runOnClient(mc -> { mc.player.setYRot(yaw); mc.player.yRotO = yaw; mc.player.setXRot(pitch); mc.player.xRotO = pitch; mc.player.setYHeadRot(yaw); mc.player.yHeadRotO = yaw; });
    }

    /** How bright the middle of the view is, 0 to 255. */
    private static double bright(ClientGameTestContext c, String name) {
        try {
            BufferedImage i = ImageIO.read(shot(c, name).toFile());
            double t = 0; int n = 0, w = i.getWidth(), h = i.getHeight();
            for (int y = h * 2 / 5; y < h * 3 / 5; y += 3) for (int x = w * 2 / 5; x < w * 3 / 5; x += 3) { int p = i.getRGB(x, y); t += (p >> 16 & 255) * .3 + (p >> 8 & 255) * .59 + (p & 255) * .11; n++; }
            return t / n;
        } catch (java.io.IOException e) { throw new AssertionError(e); }
    }

    private static Path shot(ClientGameTestContext c, String name) {
        return c.takeScreenshot(TestScreenshotOptions.of(name).withSize(1280, 720).disableCounterPrefix().withDestinationDir(Path.of("screenshots")));
    }

    private static ServerPlayer p(net.minecraft.server.MinecraftServer s) { return s.getPlayerList().getPlayers().getFirst(); }
    private static void say(String f, Object... a) { System.out.println("[flashlight] " + String.format(Locale.ROOT, f, a)); }
    private static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg); }
}
