package net.lal.backrooms.test;

import java.nio.file.Path;
import java.util.Locale;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.screenshot.TestScreenshotOptions;
import net.lal.backrooms.momo.MomoEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

/** Photographs of the Life Form and the momolings (into screenshots/lifeform/): front, side, back, close-up, crouching, momolings. */
public class LifeformLookClientTest implements FabricClientGameTest {
    private static final BlockPos B = BacteriaBrainClientTest.B;
    private int shot;

    @Override
    public void runTest(ClientGameTestContext ctx) {
        net.lal.backrooms.sanity.Sanity.paused = true;
        net.lal.backrooms.scare.client.Unreal.paused = true;
        net.lal.backrooms.momo.config.MomoConfig.get().spawnChance = 0;
        try (TestSingleplayerContext sp = ctx.worldBuilder().create()) {
            sp.getConnection().waitForChunksRender();
            TestServerContext server = sp.getServer();
            server.runCommand("gamerule doMobSpawning false");
            server.runCommand("gamerule doDaylightCycle false");
            server.runCommand("time set 6000");
            server.runCommand("gamemode creative @p");
            server.runOnServer(s -> { BacteriaBrainClientTest.serpentine(s.overworld()); });
            ctx.runOnClient(mc -> { if (!mc.gui.hud.isHidden()) mc.gui.hud.toggle(); });
            ctx.waitTicks(30);
            double x = B.getX() + 2.5, y = B.getY(), z = B.getZ();
            tp(ctx, server, x, y, z + 3.5, 0, 0);
            sp.getConnection().waitForChunksRender();
            ctx.waitTicks(40);

            Mob w = server.computeOnServer(s -> put(s, x, y, z + 12.5, 180, false));
            server.runOnServer(s -> w.setNoAi(true));
            ctx.waitTicks(10);
            look(ctx, server, x, y, z + 3.5, new Vec3(x, y + 2.2, z + 12.5)); snap(ctx, "lifeform_front_far");
            look(ctx, server, x, y, z + 8.0, new Vec3(x, y + 2.2, z + 12.5)); snap(ctx, "lifeform_front");
            look(ctx, server, x + 0.4, y, z + 10.2, new Vec3(x, y + 3.4, z + 12.5)); snap(ctx, "lifeform_head_closeup");
            look(ctx, server, x + 0.5, y, z + 10.6, new Vec3(x, y + 1.0, z + 12.5)); snap(ctx, "lifeform_hands_closeup");
            look(ctx, server, x, y, z + 10.2, new Vec3(x, y + 0.3, z + 12.5)); snap(ctx, "lifeform_feet_closeup");
            server.runOnServer(s -> { w.snapTo(x, y, z + 12.5, 90, 0); w.setYHeadRot(90); });
            ctx.waitTicks(5);
            look(ctx, server, x, y, z + 3.5, new Vec3(x, y + 2.2, z + 12.5)); snap(ctx, "lifeform_side");
            server.runOnServer(s -> { w.snapTo(x, y, z + 12.5, 0, 0); w.setYHeadRot(0); });
            ctx.waitTicks(5);
            look(ctx, server, x, y, z + 3.5, new Vec3(x, y + 2.2, z + 12.5)); snap(ctx, "lifeform_back");
            server.runOnServer(s -> { w.snapTo(x, y, z + 12.5, 180, 0); w.setYHeadRot(180); w.setPose(net.minecraft.world.entity.Pose.CROUCHING); });
            ctx.waitTicks(20);
            look(ctx, server, x + 1.6, y, z + 8.5, new Vec3(x, y + 0.9, z + 12.5)); snap(ctx, "lifeform_crouched");
            server.runOnServer(s -> w.discard());

            // the blob: whole, on a beat, and split open with the thing climbing out of it
            net.lal.backrooms.fisher_mill.SlimeBlobEntity blob = server.computeOnServer(s -> {
                var b = MomoEntities.SLIME_BLOB.create(s.overworld(), EntitySpawnReason.COMMAND);
                b.snapTo(x, y, z + 11.5, 0, 0);
                s.overworld().addFreshEntity(b);
                return b;
            });
            ctx.waitTicks(10);
            look(ctx, server, x + 1.4, y, z + 7.2, new Vec3(x, y + 0.3, z + 11.5)); snap(ctx, "blob");
            look(ctx, server, x - 1.2, y, z + 9.2, new Vec3(x, y + 0.2, z + 11.5)); snap(ctx, "blob_close");
            for (int i = 0; i < 6; i++) { ctx.waitTicks(4); ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%02d_film_blob_%02d", shot, i)).withSize(960, 540).disableCounterPrefix().withDestinationDir(Path.of("screenshots/lifeform"))); }
            look(ctx, server, x + 1.6, y, z + 5.6, new Vec3(x, y + 1.6, z + 11.5));
            server.runOnServer(s -> blob.burst(s.overworld(), s.getPlayerList().getPlayers().getFirst()));
            for (int i = 0; i < 24; i++) {
                ctx.waitTicks(2);
                ctx.takeScreenshot(TestScreenshotOptions.of(String.format("%02d_film_climb_%02d", shot, i)).withSize(960, 540).disableCounterPrefix().withDestinationDir(Path.of("screenshots/lifeform")));
                int n = i;
                var it = server.computeOnServer(s -> s.overworld().getEntitiesOfClass(net.lal.backrooms.fisher_mill.SlimeWalkerEntity.class, new net.minecraft.world.phys.AABB(BlockPos.containing(x, y, z + 11.5)).inflate(12)));
                if (it.size() != 1) throw new AssertionError("one Lifeform should have come out of the blob, not " + it.size());
                if (n < 16 && it.getFirst().position().distanceTo(new Vec3(x, y, z + 11.5)) > .6) throw new AssertionError("it went off before it had climbed out");
                if (n == 23 && it.getFirst().isClimbingOut()) throw new AssertionError("it never got out");
            }
            ctx.waitTicks(30);
            if (blob.isAlive()) throw new AssertionError("the burst blob should have sunk away");
            server.runCommand("kill @e[type=backrooms:slime_walker]");
            ctx.waitTicks(5);
            server.runCommand("kill @e[type=backrooms:slime_blob]");

            for (int i = 0; i < 3; i++) {
                final int k = i;
                server.runOnServer(s -> { var m = put(s, x - 0.9 + k * 0.9, y, z + 9.5 + (k == 1 ? 0.4 : 0), 180 + (k - 1) * 20, true); m.setNoAi(true); });
            }
            ctx.waitTicks(10);
            look(ctx, server, x, y, z + 5.5, new Vec3(x, y + 0.9, z + 9.5)); snap(ctx, "momolings_front");
            look(ctx, server, x + 0.4, y, z + 7.6, new Vec3(x, y + 1.1, z + 9.7)); snap(ctx, "momolings_closeup");
            look(ctx, server, x + 0.1, y, z + 8.1, new Vec3(x, y + 1.35, z + 9.9)); snap(ctx, "momoling_face");
        }
    }

    private static Mob put(net.minecraft.server.MinecraftServer s, double x, double y, double z, float yaw, boolean momoling) {
        Mob m = momoling ? MomoEntities.MOMOLING.create(s.overworld(), EntitySpawnReason.COMMAND)
                : MomoEntities.SLIME_WALKER.create(s.overworld(), EntitySpawnReason.COMMAND);
        m.snapTo(x, y, z, yaw, 0);
        m.setYHeadRot(yaw);
        s.overworld().addFreshEntity(m);
        return m;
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
                .disableCounterPrefix().withDestinationDir(Path.of("screenshots/lifeform")));
    }
}
