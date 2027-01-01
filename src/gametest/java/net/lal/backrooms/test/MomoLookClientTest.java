package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.BackroomsMod;
import net.lal.backrooms.momo.MomoEntities;
import net.lal.backrooms.momo.MomoEntity;
import net.lal.backrooms.momo.ai.MomoState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Momo's looks, photographed in a yellow hallway: the real one standing, from the side, her face up close, walking and mid-hunt; and the two older ones. */
public class MomoLookClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        net.lal.backrooms.momo.mind.Deception.legacy = true;
        net.lal.backrooms.momo.config.MomoConfig.get().look = "real";
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("time set 18000");
            server.runCommand("gamerule doDaylightCycle false");
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("effect give @p resistance 99999 255 true");
            BlockPos a = new BlockPos(800, -60, 800);
            server.runOnServer(s -> {
                var O = s.overworld();
                Block wall = BackroomsMod.WALLPAPERS.get(0);
                for (BlockPos q : BlockPos.betweenClosed(a.offset(-4, -1, -4), a.offset(4, 5, 40))) {
                    int x = q.getX() - a.getX(), y = q.getY() - a.getY();
                    var st = y == -1 ? BackroomsMod.LEVEL0_CARPET.defaultBlockState() : y == 5 ? (q.getZ() % 4 == 0 && x == 0 ? BackroomsMod.LEVEL0_LIGHT : BackroomsMod.LEVEL0_CEILING_TILE).defaultBlockState()
                            : Math.abs(x) >= 3 ? wall.defaultBlockState() : Blocks.AIR.defaultBlockState();
                    O.setBlock(q, st, Block.UPDATE_CLIENTS);
                }
            });
            ctx.getInput().pressKey(o -> o.keyToggleGui);
            server.runCommand(String.format(Locale.ROOT, "tp @p %d %d %d", a.getX(), a.getY(), a.getZ() + 2));
            ctx.waitTicks(20);
            // her apparition (the same model and texture), told to stay put however close the camera comes
            net.lal.backrooms.momo.MomoApparition m = server.computeOnServer(s -> {
                var e = MomoEntities.MOMO_APPARITION.create(s.overworld(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                e.snapTo(a.getX() + 0.5, a.getY(), a.getZ() + 8.5, 180, 0);
                e.bind(s.getPlayerList().getPlayers().getFirst(), 100000, 0);
                e.stays = true;
                e.syncState(MomoState.OBSERVING);
                s.overworld().addFreshEntity(e);
                return e;
            });
            ctx.waitTicks(10);
            System.out.println("[look-test] she's there: " + server.computeOnServer(s -> m.isAlive() && !m.isRemoved()));
            server.runOnServer(s -> { for (int z = 0; z < 16; z += 3) s.overworld().setBlock(a.offset(-2, 3, z), Blocks.LIGHT.defaultBlockState(), Block.UPDATE_ALL); });
            shot(ctx, sp, server, new Vec3(a.getX() + 0.5, a.getY(), a.getZ() + 5.3), m, 0.9, "momo_front");
            shot(ctx, sp, server, new Vec3(a.getX() - 2.3, a.getY(), a.getZ() + 6.4), m, 0.9, "momo_three_quarter");
            shot(ctx, sp, server, new Vec3(a.getX() + 2.4, a.getY(), a.getZ() + 10.6), m, 0.9, "momo_side");
            shot(ctx, sp, server, new Vec3(a.getX() + 0.5, a.getY() - 0.1, a.getZ() + 6.2), m, 1.3, "momo_face");
            shot(ctx, sp, server, new Vec3(a.getX() + 0.5, a.getY() - 0.25, a.getZ() + 6.2), m, 1.35, "momo_closeup");
            shot(ctx, sp, server, new Vec3(a.getX() + 2.3, a.getY() - 0.25, a.getZ() + 7.0), m, 1.35, "momo_eye_angle");
            shot(ctx, sp, server, new Vec3(a.getX() + 0.5, a.getY(), a.getZ() + 1.5), m, 1.0, "momo_hallway");
            shot(ctx, sp, server, new Vec3(a.getX() - 1.6, a.getY(), a.getZ() + 11.4), m, 0.9, "momo_behind");
            shot(ctx, sp, server, new Vec3(a.getX() - 0.4, a.getY(), a.getZ() + 6.4), m, 0.1, "momo_feet");
            // all the way round her, in each of her looks: she looks at one spot meanwhile, or she'd turn with the camera; close to, from the air
            server.runOnServer(t -> m.lookAt = new Vec3(a.getX() + 0.5, a.getY(), a.getZ() + 1));
            server.runCommand("gamemode spectator @p");
            int fov = ctx.computeOnClient(mc -> mc.options.fov().get());
            ctx.runOnClient(mc -> mc.options.fov().set(38));
            for (String look : new String[]{"real", "new", "classic"}) {
            net.lal.backrooms.momo.config.MomoConfig.get().look = look;
            String pre = look.equals("real") ? "momo" : look.equals("new") ? "momo_bird" : "momo_classic";
            server.runOnServer(t -> m.syncState(MomoState.OBSERVING));
            ctx.runOnClient(mc -> mc.options.fov().set(38));
            ctx.waitTicks(6);
            for (int d = 0; d < 360; d += 45) round(ctx, sp, server, m, d, 2.7, 1.1, .85, pre + "_round_" + d);
            round(ctx, sp, server, m, 30, 2.5, .15, .95, pre + "_from_below");
            round(ctx, sp, server, m, 30, 1.7, 2.9, .9, pre + "_from_above");
            ctx.runOnClient(mc -> mc.options.fov().set(30));
            round(ctx, sp, server, m, 0, 2.1, 1.35, 1.3, pre + "_head_front");
            round(ctx, sp, server, m, 50, 2.1, 1.35, 1.3, pre + "_head_turned");
            round(ctx, sp, server, m, 90, 2.1, 1.35, 1.3, pre + "_head_side");
            server.runOnServer(t -> m.syncState(MomoState.HUNTING));
            ctx.runOnClient(mc -> mc.options.fov().set(42));
            ctx.waitTicks(6);
            round(ctx, sp, server, m, 35, 2.8, .7, .65, pre + "_hunting_turned");
            round(ctx, sp, server, m, 90, 2.8, .7, .65, pre + "_hunting_side");
            }
            net.lal.backrooms.momo.config.MomoConfig.get().look = "real";
            server.runOnServer(t -> { m.syncState(MomoState.OBSERVING); m.lookAt = null; });
            ctx.runOnClient(mc -> mc.options.fov().set(fov));
            server.runCommand("gamemode survival @p");
            // and her two older looks, now and then
            net.lal.backrooms.momo.config.MomoConfig.get().look = "new";
            ctx.waitTicks(2);
            shot(ctx, sp, server, new Vec3(a.getX() + 0.5, a.getY(), a.getZ() + 5.3), m, 0.9, "momo_bird_front");
            net.lal.backrooms.momo.config.MomoConfig.get().look = "classic";
            ctx.waitTicks(2);
            shot(ctx, sp, server, new Vec3(a.getX() + 0.5, a.getY(), a.getZ() + 5.3), m, 0.9, "momo_classic_front");
            shot(ctx, sp, server, new Vec3(a.getX() - 2.3, a.getY(), a.getZ() + 6.4), m, 0.9, "momo_classic_three_quarter");
            net.lal.backrooms.momo.config.MomoConfig.get().look = "random";
            int[] looks = server.computeOnServer(s -> {
                int[] n = new int[3];
                for (int i = 0; i < 4000; i++) n[net.lal.backrooms.momo.config.MomoConfig.look(java.util.UUID.randomUUID()).ordinal()]++;
                return n;
            });
            System.out.println("[look-test] random looks, of 4000: " + looks[0] + " real, " + looks[1] + " bird, " + looks[2] + " classic");
            if (looks[0] < 3720 || looks[0] > 3880 || looks[1] < 50 || looks[2] < 50) throw new AssertionError("her looks aren't 95 in 100 real and the rest shared: " + java.util.Arrays.toString(looks));
            for (MomoState st : new MomoState[]{MomoState.OBSERVING, MomoState.STALKING, MomoState.HUNTING}) for (int w = 0; w < 40; w++) {      // on the floor, not in it, however she goes
                var pose = net.lal.backrooms.momo.client.MomoRig.pose(st, false, w * 3, w * .45f, 1, 0, 0, w % 5 == 4 ? .5f : 0, -1, 3);
                float[] raw = net.lal.backrooms.momo.client.MomoRig.MESH.pose(pose), v = net.lal.backrooms.momo.client.MomoRig.corners(pose);
                float low = 99, high = -99, deep = 99;
                for (int i = 1; i < raw.length; i += 6) if (!net.lal.backrooms.momo.client.MomoRig.MESH.mover(i / 6).startsWith("hair")) deep = Math.min(deep, raw[i]);
                if (deep < -.6f) throw new AssertionError(st + " at " + w + ": some of her that isn't hair is " + deep + " sixteenths into the floor");
                for (int i = 1; i < v.length; i += 6) { low = Math.min(low, v[i]); high = Math.max(high, v[i]); }
                if (low < 0 || low > 1 || high > 27) throw new AssertionError(st + " at " + w + ": from " + low + " to " + high + " sixteenths");
            }
            net.lal.backrooms.momo.config.MomoConfig.get().look = "real";
            server.runOnServer(s -> m.syncState(MomoState.HUNTING));
            ctx.waitTicks(6);
            shot(ctx, sp, server, new Vec3(a.getX() + 1.8, a.getY(), a.getZ() + 3.5), m, 0.8, "momo_hunting");
            shot(ctx, sp, server, new Vec3(a.getX() + 0.5, a.getY(), a.getZ() + 5.0), m, 0.7, "momo_hunting_front");
            System.out.println("[look-test] done");
        }
    }

    /** From this many degrees round her front, this far off, the lens at this height. */
    private static void round(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, net.minecraft.world.entity.Entity m, int degrees, double far, double lens, double h, String name) {
        double r = Math.toRadians(degrees);
        shot(ctx, sp, server, new Vec3(m.getX() + Math.sin(r) * far, m.getY() + lens - 1.62, m.getZ() - Math.cos(r) * far), m, h, name);
    }

    static void shot(ClientGameTestContext ctx, TestSingleplayerContext sp, TestServerContext server, Vec3 eye, net.minecraft.world.entity.Entity m, double h, String name) {
        Vec3 t = m.position().add(0, h, 0);
        double dx = t.x - eye.x, dy = t.y - (eye.y + 1.62), dz = t.z - eye.z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)), pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz)));
        server.runCommand(String.format(Locale.ROOT, "tp @p %.2f %.2f %.2f %.1f %.1f", eye.x, eye.y, eye.z, yaw, pitch));
        ctx.waitTicks(10);
        sp.getConnection().waitForChunksRender();
        ctx.takeScreenshot(TestScreenshotOptions.of(name).withSize(1600, 900).disableCounterPrefix().withDestinationDir(Path.of("screenshots/look")));
    }
}
